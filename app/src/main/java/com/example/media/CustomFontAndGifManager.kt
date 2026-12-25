package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Movie
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.CustomFontEntry
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages user-imported custom fonts (.ttf / .otf) and multi-frame animated GIF stickers
 * with thread-safe in-memory caching for zero-jank real-time Preview & MP4 Export rendering.
 */
object CustomFontAndGifManager {

    private val typefaceCache = ConcurrentHashMap<String, Typeface>()
    private val gifCache = ConcurrentHashMap<String, DecodedGifAnimation>()

    data class DecodedGifAnimation(
        val width: Int,
        val height: Int,
        val totalDurationMs: Int,
        val frames: List<Pair<Int, Bitmap>> // (cumulativeEndTimeMs, bitmap)
    ) {
        fun frameAt(timeMs: Long): Bitmap? {
            if (frames.isEmpty()) return null
            val dur = totalDurationMs.coerceAtLeast(100)
            val loopMs = (timeMs % dur).toInt().coerceAtLeast(0)
            return frames.firstOrNull { loopMs <= it.first }?.second ?: frames.last().second
        }
    }

    /**
     * Imports a user-selected .ttf or .otf font URI into app-private storage, validates it
     * via [Typeface.createFromFile], and returns a persistable [CustomFontEntry].
     */
    fun importCustomFont(context: Context, uri: Uri): Result<CustomFontEntry> = runCatching {
        val rawName = queryDisplayName(context, uri) ?: "CustomFont_${System.currentTimeMillis()}.ttf"
        val cleanName = rawName.substringBeforeLast('.').replace('_', ' ').trim().ifBlank { "Custom Font" }
        val ext = rawName.substringAfterLast('.', "ttf").lowercase().takeIf { it == "ttf" || it == "otf" } ?: "ttf"

        val dir = File(context.filesDir, "custom_fonts").apply { mkdirs() }
        val outFile = File(dir, "font_${System.currentTimeMillis()}_${cleanName.replace(Regex("[^A-Za-z0-9]"), "_")}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            outFile.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Could not read selected font file.")

        val typeface = Typeface.createFromFile(outFile)
            ?: error("Unsupported font format. Select a valid .TTF or .OTF file.")
        typefaceCache[outFile.absolutePath] = typeface

        CustomFontEntry(
            displayName = cleanName.take(28),
            filePath = outFile.absolutePath
        )
    }

    /**
     * Resolves a previously imported custom font [Typeface] from cache or disk.
     */
    fun resolveCustomTypeface(filePath: String?): Typeface? {
        if (filePath.isNullOrBlank()) return null
        typefaceCache[filePath]?.let { return it }
        val file = File(filePath)
        if (!file.exists() || file.length() < 128L) return null
        return runCatching {
            Typeface.createFromFile(file)?.also { typefaceCache[filePath] = it }
        }.getOrNull()
    }

    /**
     * Copies a selected animated GIF URI into app-private storage so playback & export
     * remain valid across sessions even after temporary SAF permissions expire.
     */
    fun importAnimatedGif(context: Context, uri: Uri): Result<Pair<String, String>> = runCatching {
        val rawName = queryDisplayName(context, uri) ?: "Animated_${System.currentTimeMillis()}.gif"
        val cleanName = rawName.substringBeforeLast('.').trim().ifBlank { "GIF Sticker" }
        val dir = File(context.filesDir, "custom_gifs").apply { mkdirs() }
        val outFile = File(dir, "gif_${System.currentTimeMillis()}.gif")
        context.contentResolver.openInputStream(uri)?.use { input ->
            outFile.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Could not read GIF file.")
        val fileUri = Uri.fromFile(outFile).toString()
        // Pre-warm animation frames in cache
        decodeAnimatedGif(context, fileUri)
        fileUri to cleanName.take(24)
    }

    /**
     * Decodes an animated GIF URI into a bounded sequence of ARGB_8888 frames (max 36 frames,
     * max 320px dimension) for silky 60fps overlay compositing without excessive memory usage.
     */
    @Suppress("DEPRECATION")
    fun decodeAnimatedGif(context: Context, uriString: String): DecodedGifAnimation? {
        gifCache[uriString]?.let { return it }
        return runCatching {
            val uri = Uri.parse(uriString)
            val gifPath = uri.path
            val bytes = if (uri.scheme == "file" && !gifPath.isNullOrEmpty()) {
                val f = File(gifPath)
                if (!f.exists() || f.length() > 12L * 1024L * 1024L) return null
                f.readBytes()
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val raw = stream.readBytes()
                    if (raw.size > 12 * 1024 * 1024) null else raw
                }
            } ?: return null

            val movie = Movie.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val rawW = movie.width().coerceAtLeast(1)
            val rawH = movie.height().coerceAtLeast(1)
            val scale = minOf(1f, 320f / maxOf(rawW, rawH))
            val outW = (rawW * scale).toInt().coerceAtLeast(32)
            val outH = (rawH * scale).toInt().coerceAtLeast(32)

            val duration = movie.duration().takeIf { it > 0 } ?: 1000
            val frameCount = (duration / 65).coerceIn(6, 36)
            val stepMs = (duration / frameCount).coerceAtLeast(40)
            val frames = ArrayList<Pair<Int, Bitmap>>(frameCount)

            for (i in 0 until frameCount) {
                val sampleMs = (i * stepMs).coerceIn(0, duration - 1)
                movie.setTime(sampleMs)
                val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.TRANSPARENT)
                canvas.scale(scale, scale)
                movie.draw(canvas, 0f, 0f)
                frames.add(((i + 1) * stepMs) to bmp)
            }
            val anim = DecodedGifAnimation(outW, outH, frameCount * stepMs, frames)
            if (gifCache.size >= 8) {
                gifCache.clear()
            }
            gifCache[uriString] = anim
            anim
        }.getOrNull()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}
