package com.example.media

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.resume

enum class CompressionProfile(
    val id: String,
    val label: String,
    val subtitle: String,
    val targetHeight: Int,
    val bitrateBps: Int
) {
    WHATSAPP_ULTRA("wa_480", "WhatsApp Ultra-Light", "480p • ~1.2 Mbps • Tiny size", 480, 1_200_000),
    SOCIAL_BALANCED("social_720", "Social 720p Compact", "720p • ~2.8 Mbps • Crisp & fast", 720, 2_800_000),
    HD_EFFICIENT("hd_1080", "1080p Smart Compress", "1080p • ~5.5 Mbps • High detail", 1080, 5_500_000)
}

data class CompressionOutcome(
    val outputUriString: String,
    val outputFileName: String,
    val compressedBytes: Long
)

/**
 * Real Media3 Transformer Video Compressor & Batch Processor (YouCut / InShot style).
 * Hardware-encodes to H.264 MP4 at target bitrate/resolution and saves to Movies/CreateEdit.
 */
@UnstableApi
object VideoCompressorEngine {

    suspend fun compressSingleVideo(
        context: Context,
        inputUri: Uri,
        profile: CompressionProfile,
        onProgress: (Int) -> Unit = {}
    ): Result<CompressionOutcome> = withContext(Dispatchers.Main) {
        val outFile = File(
            context.cacheDir,
            "create_edit_compressed_${System.currentTimeMillis()}.mp4"
        )
        runCatching {
            val encoderFactory = DefaultEncoderFactory.Builder(context)
                .setRequestedVideoEncoderSettings(
                    VideoEncoderSettings.Builder()
                        .setBitrate(profile.bitrateBps)
                        .build()
                )
                .build()

            val videoEffects = listOf(Presentation.createForHeight(profile.targetHeight))
            val edited = EditedMediaItem.Builder(MediaItem.fromUri(inputUri))
                .setEffects(Effects(emptyList(), videoEffects))
                .build()

            val success = suspendCancellableCoroutine<Result<Unit>> { cont ->
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setEncoderFactory(encoderFactory)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            if (cont.isActive) cont.resume(Result.success(Unit))
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            if (cont.isActive) cont.resume(Result.failure(exportException))
                        }
                    })
                    .build()

                transformer.start(edited, outFile.absolutePath)

                // Poll progress smoothly on main looper
                val holder = ProgressHolder()
                val handler = android.os.Handler(android.os.Looper.getMainLooper())
                val poller = object : Runnable {
                    override fun run() {
                        if (!cont.isActive) return
                        val state = transformer.getProgress(holder)
                        if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                            onProgress(holder.progress.coerceIn(0, 99))
                        }
                        handler.postDelayed(this, 180L)
                    }
                }
                handler.post(poller)

                cont.invokeOnCancellation {
                    handler.removeCallbacks(poller)
                    runCatching { transformer.cancel() }
                }
            }

            if (success.isFailure) {
                throw success.exceptionOrNull() ?: IllegalStateException("Compression failed.")
            }

            onProgress(100)
            val saved = saveToGallery(context, outFile, "CreateEdit_${profile.id}_${System.currentTimeMillis()}.mp4")
            val sizeBytes = outFile.length()
            runCatching { outFile.delete() }
            CompressionOutcome(
                outputUriString = saved.first,
                outputFileName = saved.second,
                compressedBytes = sizeBytes
            )
        }
    }

    private suspend fun saveToGallery(
        context: Context,
        sourceFile: File,
        displayName: String
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/CreateEdit")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Could not create MediaStore entry for compressed video.")
        resolver.openOutputStream(uri)?.use { out ->
            FileInputStream(sourceFile).use { input ->
                input.copyTo(out)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        }
        uri.toString() to displayName
    }
}
