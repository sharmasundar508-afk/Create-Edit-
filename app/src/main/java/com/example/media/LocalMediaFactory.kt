package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.ClipSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object LocalMediaFactory {

    /**
     * Copies a picked media URI into app-local cache/files so offline Room projects
     * remain playable across restarts even when Photo Picker temporary grants expire.
     */
    suspend fun importMediaUri(
        context: Context,
        sourceUri: Uri,
        projectId: String,
        orderIndex: Int
    ): ClipSegment? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(sourceUri) ?: ""
        val isImage = mimeType.startsWith("image/")
        val displayName = queryDisplayName(context, sourceUri)
            ?: if (isImage) "Photo_${orderIndex + 1}" else "Clip_${orderIndex + 1}"

        val ext = when {
            mimeType.contains("png") -> "png"
            mimeType.contains("webp") -> "webp"
            isImage -> "jpg"
            mimeType.contains("webm") -> "webm"
            mimeType.contains("matroska") || mimeType.contains("mkv") -> "mkv"
            mimeType.contains("quicktime") || mimeType.contains("mov") -> "mov"
            mimeType.contains("3gpp") -> "3gp"
            else -> displayName.substringAfterLast('.', "mp4")
                .lowercase()
                .takeIf { it in setOf("mp4", "mov", "mkv", "webm", "3gp", "m4v") } ?: "mp4"
        }

        val mediaDir = File(context.filesDir, "media_cache").apply { mkdirs() }
        val localFile = File(mediaDir, "${UUID.randomUUID()}.$ext")

        val copied = runCatching {
            resolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(localFile).use { output ->
                    input.copyTo(output)
                }
            }
            localFile.exists() && localFile.length() > 0L
        }.getOrDefault(false)

        if (!copied) return@withContext null

        val localUri = Uri.fromFile(localFile)
        if (isImage) {
            val thumbs = loadImageThumbnails(localFile)
            ClipSegment(
                projectId = projectId,
                orderIndex = orderIndex,
                uriString = localUri.toString(),
                displayName = displayName,
                isImage = true,
                sourceDurationMs = 5000L,
                trimStartMs = 0L,
                trimEndMs = 5000L,
                thumbnails = thumbs
            )
        } else {
            val durationMs = extractVideoDurationMs(localFile).coerceAtLeast(1000L)
            val thumbs = extractVideoThumbnails(localFile, durationMs, count = 6)
            ClipSegment(
                projectId = projectId,
                orderIndex = orderIndex,
                uriString = localUri.toString(),
                displayName = displayName,
                isImage = false,
                sourceDurationMs = durationMs,
                trimStartMs = 0L,
                trimEndMs = durationMs,
                thumbnails = thumbs
            )
        }
    }

    suspend fun importAudioUri(context: Context, sourceUri: Uri): Pair<String, String>? =
        withContext(Dispatchers.IO) {
            val displayName = queryDisplayName(context, sourceUri) ?: "Custom Audio"
            val audioDir = File(context.filesDir, "imported_audio").apply { mkdirs() }
            val ext = displayName.substringAfterLast('.', "m4a").take(5)
            val localFile = File(audioDir, "${UUID.randomUUID()}.$ext")
            val copied = runCatching {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(localFile).use { output ->
                        input.copyTo(output)
                    }
                }
                localFile.exists() && localFile.length() > 0L
            }.getOrDefault(false)

            if (!copied) return@withContext null
            displayName to Uri.fromFile(localFile).toString()
        }

    /**
     * Generates a real 1080x1920 PNG title/color slate on-device that Media3 Composition
     * treats as a full video clip (supports Split, Speed, Chroma Key, Effects, Filters, Export).
     */
    suspend fun createTitleSlateClip(
        context: Context,
        projectId: String,
        orderIndex: Int,
        headline: String,
        subtitle: String,
        accentColorInt: Int,
        durationMs: Long = 5000L
    ): ClipSegment = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 1080
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF090D16.toInt(), accentColorInt, 0xFF0F172A.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle studio frame guides
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x44FFFFFF
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRect(64f, 64f, width - 64f, height - 64f, framePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 86f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFCBD5E1.toInt()
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        val cleanTitle = headline.ifBlank { "CREATE EDIT" }
        canvas.drawText(cleanTitle, width / 2f, height / 2f - 10f, titlePaint)
        if (subtitle.isNotBlank()) {
            canvas.drawText(subtitle, width / 2f, height / 2f + 62f, subPaint)
        }

        val mediaDir = File(context.filesDir, "media_cache").apply { mkdirs() }
        val file = File(mediaDir, "slate_${UUID.randomUUID()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val thumb = Bitmap.createScaledBitmap(bitmap, 120, 120, true)
        bitmap.recycle()

        ClipSegment(
            projectId = projectId,
            orderIndex = orderIndex,
            uriString = Uri.fromFile(file).toString(),
            displayName = cleanTitle,
            isImage = true,
            sourceDurationMs = durationMs,
            trimStartMs = 0L,
            trimEndMs = durationMs,
            thumbnails = listOf(thumb, thumb, thumb, thumb)
        )
    }

    /**
     * Generates an aspect-ratio-matched studio scene slate for pre-made starter templates
     * with multi-stop atmospheric gradients, geometric studio guides, and crisp scene typography.
     */
    suspend fun createTemplateSceneClip(
        context: Context,
        projectId: String,
        orderIndex: Int,
        aspectRatio: com.example.model.AspectRatioOption,
        sceneTag: String,
        headline: String,
        subtitle: String,
        startColorInt: Int,
        midColorInt: Int,
        endColorInt: Int,
        durationMs: Long
    ): ClipSegment = withContext(Dispatchers.IO) {
        val (width, height) = when (aspectRatio) {
            com.example.model.AspectRatioOption.RATIO_9_16 -> 1080 to 1920
            com.example.model.AspectRatioOption.RATIO_4_5 -> 1080 to 1350
            com.example.model.AspectRatioOption.RATIO_1_1 -> 1080 to 1080
            else -> 1920 to 1080
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(startColorInt, midColorInt, endColorInt),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Atmospheric accent glow orb
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(
                width * 0.72f,
                height * 0.28f,
                width.coerceAtLeast(height) * 0.55f,
                intArrayOf(0x4400E5FF, 0x0000E5FF),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), orbPaint)

        // Subtle studio safe-area corner brackets
        val pad = (width.coerceAtMost(height) * 0.06f)
        val arm = pad * 0.9f
        val bracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x55FFFFFF
            style = Paint.Style.STROKE
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        // Top-left
        canvas.drawLine(pad, pad, pad + arm, pad, bracketPaint)
        canvas.drawLine(pad, pad, pad, pad + arm, bracketPaint)
        // Top-right
        canvas.drawLine(width - pad, pad, width - pad - arm, pad, bracketPaint)
        canvas.drawLine(width - pad, pad, width - pad, pad + arm, bracketPaint)
        // Bottom-left
        canvas.drawLine(pad, height - pad, pad + arm, height - pad, bracketPaint)
        canvas.drawLine(pad, height - pad, pad, height - pad - arm, bracketPaint)
        // Bottom-right
        canvas.drawLine(width - pad, height - pad, width - pad - arm, height - pad, bracketPaint)
        canvas.drawLine(width - pad, height - pad, width - pad, height - pad - arm, bracketPaint)

        // Scene badge pill
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF00E5FF.toInt()
            textSize = (width.coerceAtMost(height) * 0.032f).coerceIn(28f, 44f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = (width.coerceAtMost(height) * 0.072f).coerceIn(58f, 98f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2E8F0.toInt()
            textSize = (width.coerceAtMost(height) * 0.033f).coerceIn(28f, 44f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        val cx = width * 0.5f
        val cy = height * 0.5f
        if (sceneTag.isNotBlank()) {
            canvas.drawText(sceneTag, cx, cy - titlePaint.textSize * 1.15f, tagPaint)
        }
        val cleanHeadline = headline.ifBlank { "SCENE ${orderIndex + 1}" }
        canvas.drawText(cleanHeadline, cx, cy, titlePaint)
        if (subtitle.isNotBlank()) {
            canvas.drawText(subtitle, cx, cy + subPaint.textSize * 1.75f, subPaint)
        }

        val mediaDir = File(context.filesDir, "media_cache").apply { mkdirs() }
        val file = File(mediaDir, "tpl_scene_${UUID.randomUUID()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        val thumbW = if (width >= height) 144 else 88
        val thumbH = if (width >= height) 88 else 144
        val thumb = Bitmap.createScaledBitmap(bitmap, thumbW, thumbH, true)
        bitmap.recycle()

        ClipSegment(
            projectId = projectId,
            orderIndex = orderIndex,
            uriString = Uri.fromFile(file).toString(),
            displayName = cleanHeadline,
            isImage = true,
            sourceDurationMs = durationMs,
            trimStartMs = 0L,
            trimEndMs = durationMs,
            thumbnails = listOf(thumb, thumb, thumb, thumb)
        )
    }

    suspend fun loadThumbnailsForClip(clip: ClipSegment): List<Bitmap> = withContext(Dispatchers.IO) {
        val uri = Uri.parse(clip.uriString)
        val path = uri.path ?: return@withContext emptyList()
        val file = File(path)
        if (!file.exists()) return@withContext emptyList()
        if (clip.isImage) {
            loadImageThumbnails(file)
        } else {
            extractVideoThumbnails(file, clip.sourceDurationMs, count = 6)
        }
    }

    private fun loadImageThumbnails(file: File): List<Bitmap> {
        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return emptyList()
        val thumb = Bitmap.createScaledBitmap(decoded, 120, 120, true)
        if (decoded != thumb) decoded.recycle()
        return listOf(thumb, thumb, thumb, thumb)
    }

    private fun extractVideoDurationMs(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 5000L
        } catch (_: Exception) {
            5000L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractVideoThumbnails(file: File, durationMs: Long, count: Int): List<Bitmap> {
        val retriever = MediaMetadataRetriever()
        val list = mutableListOf<Bitmap>()
        try {
            retriever.setDataSource(file.absolutePath)
            val safeDur = durationMs.coerceAtLeast(1000L)
            for (i in 0 until count) {
                val timeUs = ((safeDur * i) / count.coerceAtLeast(1)) * 1000L
                val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    val scaled = Bitmap.createScaledBitmap(frame, 120, 96, true)
                    if (scaled != frame) frame.recycle()
                    list.add(scaled)
                }
            }
        } catch (_: Exception) {
            // Return whatever frames succeeded
        } finally {
            runCatching { retriever.release() }
        }
        return list
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }
}
