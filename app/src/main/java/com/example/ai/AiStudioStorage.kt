package com.example.ai

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.util.UUID

enum class AiAssetKind(val id: String, val label: String) {
    TTS_AUDIO("tts_audio", "AI Voice"),
    IMAGE("image", "AI Image"),
    VIDEO("video", "AI Video"),
    VOICE_FX("voice_fx", "Voice FX")
}

data class AiStudioAsset(
    val id: String = UUID.randomUUID().toString(),
    val kind: AiAssetKind,
    val title: String,
    val promptSummary: String,
    val filePath: String,
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val seed: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val fileUriString: String get() = Uri.fromFile(File(filePath)).toString()
}

/**
 * Persistent local disk manager for AI Studio generated assets (Voice TTS WAV, Images PNG,
 * Motion Videos MP4, and Studio Voice Changer WAV) with MediaStore gallery/download export.
 */
object AiStudioStorage {

    private const val DIR_NAME = "ai_studio_assets"
    private const val INDEX_FILE = "assets_index.json"

    fun assetsDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    fun createOutputFile(context: Context, prefix: String, extension: String): File {
        val cleanExt = extension.trimStart('.')
        return File(assetsDir(context), "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$cleanExt")
    }

    fun loadAssets(context: Context): List<AiStudioAsset> {
        val indexFile = File(assetsDir(context), INDEX_FILE)
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(indexFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val path = o.optString("filePath", "")
                    if (path.isBlank() || !File(path).exists()) continue
                    val kind = AiAssetKind.entries.find { it.id == o.optString("kind") } ?: continue
                    add(
                        AiStudioAsset(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            kind = kind,
                            title = o.optString("title", kind.label),
                            promptSummary = o.optString("promptSummary", ""),
                            filePath = path,
                            durationMs = o.optLong("durationMs", 0L),
                            width = o.optInt("width", 0),
                            height = o.optInt("height", 0),
                            seed = o.optLong("seed", 0L),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }

    fun saveAsset(context: Context, asset: AiStudioAsset): List<AiStudioAsset> {
        val existing = loadAssets(context).filterNot { it.id == asset.id }
        val updated = (listOf(asset) + existing).take(80)
        persistIndex(context, updated)
        return updated
    }

    fun deleteAsset(context: Context, assetId: String): List<AiStudioAsset> {
        val existing = loadAssets(context)
        val target = existing.firstOrNull { it.id == assetId }
        if (target != null) {
            runCatching { File(target.filePath).delete() }
        }
        val remaining = existing.filterNot { it.id == assetId }
        persistIndex(context, remaining)
        return remaining
    }

    private fun persistIndex(context: Context, assets: List<AiStudioAsset>) {
        val arr = JSONArray()
        assets.forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("kind", a.kind.id)
                put("title", a.title)
                put("promptSummary", a.promptSummary)
                put("filePath", a.filePath)
                put("durationMs", a.durationMs)
                put("width", a.width)
                put("height", a.height)
                put("seed", a.seed)
                put("createdAtMs", a.createdAtMs)
            })
        }
        runCatching {
            File(assetsDir(context), INDEX_FILE).writeText(arr.toString())
        }
    }

    /**
     * Exports an AI Studio file cleanly into Android MediaStore (Pictures / Movies / Music).
     */
    fun exportToDeviceGallery(context: Context, asset: AiStudioAsset): Result<String> = runCatching {
        val srcFile = File(asset.filePath)
        require(srcFile.exists() && srcFile.length() > 0L) { "Asset file not found on disk." }

        val resolver = context.contentResolver
        val (collection, mime, relDir, ext) = when (asset.kind) {
            AiAssetKind.IMAGE -> Quad(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                "image/png",
                "${Environment.DIRECTORY_PICTURES}/CreateEditAI",
                "png"
            )
            AiAssetKind.VIDEO -> Quad(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                "video/mp4",
                "${Environment.DIRECTORY_MOVIES}/CreateEditAI",
                "mp4"
            )
            AiAssetKind.TTS_AUDIO, AiAssetKind.VOICE_FX -> Quad(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                "audio/wav",
                "${Environment.DIRECTORY_MUSIC}/CreateEditAI",
                "wav"
            )
        }

        val safeName = asset.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "CreateEdit_AI" }
        val displayName = "${safeName}_${System.currentTimeMillis() % 10000}.$ext"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, relDir)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(collection, values)
            ?: error("Could not create MediaStore entry.")
        resolver.openOutputStream(uri)?.use { out ->
            FileInputStream(srcFile).use { input -> input.copyTo(out) }
        } ?: error("Could not write to device storage.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        }
        "Saved $displayName to $relDir"
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
