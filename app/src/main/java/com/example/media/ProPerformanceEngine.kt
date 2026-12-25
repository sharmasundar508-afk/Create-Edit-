package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.example.model.ClipSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/**
 * Pro NLE Performance, Memory Pooling & Proxy Engine:
 * 1. Bounded 16MB LRU Bitmap cache so 50+ clips never trigger OutOfMemoryError.
 * 2. Smart background 480p proxy video generator for high-res/large source clips (zero-lag scrubbing,
 *    while final export ALWAYS renders from full-resolution native source files).
 * 3. Safe Storage & Cache Auditor / Cleaner so media_cache, proxies, and temp files never fill storage.
 */
object ProPerformanceEngine {

    private const val DEFAULT_THUMB_CACHE_KB = 16 * 1024 // 16 MB default cap

    @Volatile
    var targetProxyHeight: Int = 480

    private val thumbnailLruCache = object : LruCache<String, Bitmap>(DEFAULT_THUMB_CACHE_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    fun applyDeviceProfile(profile: DeviceHardwareProfile) {
        targetProxyHeight = profile.recommendedProxyHeight.coerceIn(360, 540)
        runCatching {
            thumbnailLruCache.resize(profile.recommendedThumbCacheKb.coerceIn(6 * 1024, 48 * 1024))
        }
    }

    fun getCachedThumbnail(cacheKey: String): Bitmap? = thumbnailLruCache.get(cacheKey)

    fun putCachedThumbnail(cacheKey: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            thumbnailLruCache.put(cacheKey, bitmap)
        }
    }

    fun evictThumbnailCache() {
        thumbnailLruCache.evictAll()
    }

    /**
     * Releases thumbnail bitmap memory proportionally under Android memory pressure
     * so budget and mid-range phones never crash with OutOfMemoryError during editing/export.
     */
    fun trimForMemoryPressure(aggressive: Boolean) {
        runCatching {
            if (aggressive) {
                thumbnailLruCache.evictAll()
            } else {
                thumbnailLruCache.trimToSize((thumbnailLruCache.maxSize() / 2).coerceAtLeast(2 * 1024))
            }
        }
        runCatching { AiSubjectMatteService.trimMemory(aggressive = aggressive) }
        runCatching { TransitionBoundaryFrameCache.trimMemory(aggressive = aggressive) }
        if (aggressive) {
            runCatching { com.example.model.vault.MegaStickerCatalog.clearCache() }
            runCatching { com.example.model.vault.ThumbnailMaterialCatalog.clearCache() }
        }
    }

    /**
     * Checks whether a video clip is large enough (resolution > 720p or size > 35MB) to benefit
     * from a lightweight 480p preview proxy.
     */
    suspend fun shouldGenerateProxy(context: Context, clip: ClipSegment): Boolean = withContext(Dispatchers.IO) {
        if (clip.isImage || !clip.proxyUriString.isNullOrBlank()) return@withContext false
        val uri = Uri.parse(clip.uriString)
        val filePath = uri.path
        val fileSizeBytes = if (uri.scheme == "file" && !filePath.isNullOrEmpty()) {
            File(filePath).length()
        } else 0L
        if (fileSizeBytes >= 35L * 1024L * 1024L) return@withContext true

        val retriever = MediaMetadataRetriever()
        try {
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            maxOf(w, h) > 1280
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { retriever.release() }
        }
    }

    /**
     * Generates a lightweight 480p proxy MP4 in app-private storage using hardware Media3 Transformer.
     * Never alters or overwrites the original high-res source file.
     */
    @UnstableApi
    suspend fun generatePreviewProxy(
        context: Context,
        clip: ClipSegment,
        proxyHeight: Int = targetProxyHeight
    ): String? = withContext(Dispatchers.Main) {
        if (clip.isImage) return@withContext null
        val safeProxyH = proxyHeight.coerceIn(360, 540)
        val proxyDir = File(context.cacheDir, "video_proxies").apply { mkdirs() }
        val outFile = File(proxyDir, "proxy_${clip.id}_${safeProxyH}p.mp4")
        if (outFile.exists() && outFile.length() > 8_192L) {
            return@withContext Uri.fromFile(outFile).toString()
        }

        val mediaItem = MediaItem.fromUri(Uri.parse(clip.uriString))
        val edited = EditedMediaItem.Builder(mediaItem)
            .setEffects(Effects(emptyList(), listOf(Presentation.createForHeight(safeProxyH))))
            .build()

        suspendCancellableCoroutine { cont ->
            val transformer = Transformer.Builder(context.applicationContext)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) {
                            val valid = outFile.exists() && outFile.length() > 4096L
                            cont.resume(if (valid) Uri.fromFile(outFile).toString() else null)
                        }
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        runCatching { outFile.delete() }
                        if (cont.isActive) cont.resume(null)
                    }
                })
                .build()

            cont.invokeOnCancellation {
                runCatching { transformer.cancel() }
                runCatching { outFile.delete() }
            }

            runCatching {
                transformer.start(edited, outFile.absolutePath)
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    data class StorageAuditSummary(
        val proxyBytes: Long,
        val reverseCacheBytes: Long,
        val aiAssetsBytes: Long,
        val importedMediaBytes: Long,
        val tempExportBytes: Long
    ) {
        val tempCacheBytes: Long
            get() = tempExportBytes

        val totalBytes: Long
            get() = proxyBytes + reverseCacheBytes + aiAssetsBytes + importedMediaBytes + tempExportBytes

        val safeCleanableBytes: Long
            get() = proxyBytes + tempExportBytes
    }

    suspend fun auditStorage(context: Context): StorageAuditSummary = withContext(Dispatchers.IO) {
        StorageAuditSummary(
            proxyBytes = dirSizeBytes(File(context.cacheDir, "video_proxies")),
            reverseCacheBytes = dirSizeBytes(File(context.filesDir, "reversed_clips")),
            aiAssetsBytes = dirSizeBytes(File(context.filesDir, "ai_studio_assets")),
            importedMediaBytes = dirSizeBytes(File(context.filesDir, "media_cache")),
            tempExportBytes = dirSizeBytes(File(context.cacheDir, "exports")) +
                dirSizeBytes(File(context.cacheDir, "voice_temp"))
        )
    }

    /**
     * Safely clears temporary proxy/cache files and evicts RAM thumbnail cache without touching
     * user's saved project media clips or AI Studio assets.
     */
    suspend fun clearSafeTemporaryCache(context: Context, includeProxies: Boolean = true): Long = withContext(Dispatchers.IO) {
        evictThumbnailCache()
        val targets = buildList {
            if (includeProxies) add(File(context.cacheDir, "video_proxies"))
            add(File(context.cacheDir, "exports"))
            add(File(context.cacheDir, "voice_temp"))
        }
        var freed = 0L
        targets.forEach { dir ->
            freed += dirSizeBytes(dir)
            runCatching { dir.deleteRecursively() }
        }
        freed
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1_073_741_824L -> String.format(java.util.Locale.US, "%.2f GB", safe / 1_073_741_824.0)
            safe >= 1_048_576L -> String.format(java.util.Locale.US, "%.1f MB", safe / 1_048_576.0)
            safe >= 1024L -> String.format(java.util.Locale.US, "%.0f KB", safe / 1024.0)
            else -> "$safe B"
        }
    }

    private fun dirSizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
