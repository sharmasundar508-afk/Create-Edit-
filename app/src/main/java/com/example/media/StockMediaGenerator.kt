package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin

enum class StockMediaPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val previewColorHex: Long,
    val isAnimatedVideo: Boolean = false,
    val durationMs: Long = 4_000L
) {
    OBSIDIAN_CINEMA("obsidian_cinema", "Obsidian Cinema", "Deep slate radial gradient", "Backdrops", 0xFF0F172A),
    CYBERPUNK_GRID("cyberpunk_grid", "Cyberpunk Neon Grid", "Synthwave cyan/pink horizon", "Backdrops", 0xFF1E1B4B),
    CHROMA_GREEN("chroma_green", "Studio Green Screen", "Broadcast #00B140 matte", "Chroma", 0xFF00B140),
    SUNSET_BOKEH("sunset_bokeh", "Golden Sunset Bokeh", "Warm creator intro card", "Backdrops", 0xFF9A3412),
    FILM_COUNTDOWN("film_countdown", "Film Leader 3-2-1", "Retro cinema intro slate", "Intros", 0xFF334155),
    PURE_WHITE("pure_white", "Clean Studio White", "Minimalist product backdrop", "Backdrops", 0xFFF8FAFC),
    NEON_TUNNEL_LOOP(
        "neon_tunnel_loop",
        "Neon Tunnel Motion",
        "Animated 3D synth rings B-Roll",
        "Motion B-Roll",
        0xFF00E5FF,
        isAnimatedVideo = true,
        durationMs = 3_000L
    ),
    GOLDEN_PARTICLES_LOOP(
        "golden_particles_loop",
        "Golden Spark Particles",
        "Floating luxury bokeh motion",
        "Motion B-Roll",
        0xFFF59E0B,
        isAnimatedVideo = true,
        durationMs = 3_000L
    ),
    COUNTDOWN_LEADER_MP4(
        "countdown_leader_mp4",
        "Motion Countdown 3-2-1",
        "Animated cinema leader loop",
        "Intros",
        0xFF475569,
        isAnimatedVideo = true,
        durationMs = 3_000L
    ),
    CHROMA_SUBSCRIBE_POPUP(
        "chroma_subscribe_popup",
        "Green Subscribe Overlay",
        "Animated green-screen CTA pill",
        "Chroma",
        0xFF00B140,
        isAnimatedVideo = true,
        durationMs = 3_500L
    ),
    REELS_VIGNETTE_OUTRO(
        "reels_vignette_outro",
        "Reels End-Screen Pulse",
        "Animated creator follow outro",
        "Intros",
        0xFF6366F1,
        isAnimatedVideo = true,
        durationMs = 3_000L
    )
}

data class StockMediaAsset(
    val uri: Uri,
    val isAnimatedVideo: Boolean,
    val durationMs: Long
)

/**
 * Generates crisp built-in stock backdrops, green-screen mattes, intro slates, and real
 * hardware-encoded MP4 motion B-Roll loops on-device with zero network delay.
 */
object StockMediaGenerator {

    suspend fun ensureStockAssetUri(context: Context, preset: StockMediaPreset): Uri =
        ensureStockMediaAsset(context, preset).uri

    suspend fun ensureStockMediaAsset(context: Context, preset: StockMediaPreset): StockMediaAsset =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "stock_media").apply { mkdirs() }
            if (preset.isAnimatedVideo) {
                val mp4File = File(dir, "stock_${preset.id}.mp4")
                if (mp4File.exists() && mp4File.length() > 8192L) {
                    return@withContext StockMediaAsset(
                        uri = Uri.fromFile(mp4File),
                        isAnimatedVideo = true,
                        durationMs = preset.durationMs
                    )
                }
                val encodedOk = runCatching { encodeAnimatedPresetMp4(preset, mp4File) }.getOrDefault(false)
                if (encodedOk && mp4File.exists() && mp4File.length() > 8192L) {
                    return@withContext StockMediaAsset(
                        uri = Uri.fromFile(mp4File),
                        isAnimatedVideo = true,
                        durationMs = preset.durationMs
                    )
                }
            }

            val pngFile = File(dir, "stock_${preset.id}.png")
            if (!pngFile.exists() || pngFile.length() < 4096L) {
                val bmp = renderPresetBitmap(preset, 1080, 1920)
                try {
                    FileOutputStream(pngFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
                        fos.flush()
                    }
                } finally {
                    bmp.recycle()
                }
            }
            StockMediaAsset(
                uri = Uri.fromFile(pngFile),
                isAnimatedVideo = false,
                durationMs = preset.durationMs
            )
        }

    private fun encodeAnimatedPresetMp4(preset: StockMediaPreset, outFile: File): Boolean {
        val encW = 720
        val encH = 1280
        val fps = 24
        val totalFrames = ((preset.durationMs / 1000.0) * fps).toInt().coerceIn(24, 120)
        val tmpFile = File(outFile.parentFile, "${outFile.name}.tmp")
        if (tmpFile.exists()) tmpFile.delete()

        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        return try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, encW, encH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 3_600_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            val activeEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder = activeEncoder
            activeEncoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = activeEncoder.createInputSurface()
            activeEncoder.start()

            val activeMuxer = MediaMuxer(tmpFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = activeMuxer
            var trackIndex = -1

            fun drain(endOfStream: Boolean) {
                if (endOfStream) {
                    runCatching { activeEncoder.signalEndOfInputStream() }
                }
                val info = MediaCodec.BufferInfo()
                while (true) {
                    val outIdx = activeEncoder.dequeueOutputBuffer(info, if (endOfStream) 10_000L else 0L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = activeMuxer.addTrack(activeEncoder.outputFormat)
                                activeMuxer.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val buf = activeEncoder.getOutputBuffer(outIdx)
                            if (buf != null && muxerStarted && trackIndex >= 0 &&
                                (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && info.size > 0
                            ) {
                                buf.position(info.offset)
                                buf.limit(info.offset + info.size)
                                activeMuxer.writeSampleData(trackIndex, buf, info)
                            }
                            activeEncoder.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            for (frameIdx in 0 until totalFrames) {
                val progress = if (totalFrames <= 1) 0f else frameIdx.toFloat() / (totalFrames - 1).toFloat()
                val canvas = surface.lockHardwareCanvas()
                try {
                    drawAnimatedPresetFrame(preset, canvas, encW, encH, progress)
                } finally {
                    surface.unlockCanvasAndPost(canvas)
                }
                drain(endOfStream = false)
            }
            drain(endOfStream = true)

            if (muxerStarted) {
                runCatching { activeMuxer.stop() }
            }
            runCatching { activeMuxer.release() }
            muxer = null
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            encoder = null
            runCatching { surface.release() }

            if (tmpFile.exists() && tmpFile.length() > 8192L) {
                if (outFile.exists()) outFile.delete()
                tmpFile.renameTo(outFile)
            } else {
                tmpFile.delete()
                false
            }
        } catch (_: Throwable) {
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { tmpFile.delete() }
            false
        }
    }

    private fun renderPresetBitmap(preset: StockMediaPreset, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        if (preset.isAnimatedVideo) {
            drawAnimatedPresetFrame(preset, canvas, w, h, 0.5f)
            return bmp
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (preset) {
            StockMediaPreset.OBSIDIAN_CINEMA -> {
                paint.shader = RadialGradient(
                    w * 0.5f, h * 0.42f, w * 1.15f,
                    intArrayOf(Color.rgb(30, 41, 59), Color.rgb(11, 15, 25), Color.rgb(4, 6, 12)),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
                paint.color = Color.argb(38, 0, 229, 255)
                canvas.drawCircle(w * 0.2f, h * 0.25f, w * 0.45f, paint)
            }
            StockMediaPreset.CYBERPUNK_GRID -> {
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(Color.rgb(15, 10, 40), Color.rgb(49, 16, 86), Color.rgb(12, 18, 36)),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
                paint.color = Color.argb(115, 0, 229, 255)
                paint.strokeWidth = 3f
                val horizonY = h * 0.56f
                for (i in 0..14) {
                    val y = horizonY + (i * i) * 5.2f
                    if (y < h) canvas.drawLine(0f, y, w.toFloat(), y, paint)
                }
                for (i in -8..8) {
                    canvas.drawLine(w * 0.5f + i * 32f, horizonY, w * 0.5f + i * 195f, h.toFloat(), paint)
                }
                paint.color = Color.argb(165, 236, 72, 153)
                canvas.drawCircle(w * 0.5f, horizonY - 120f, 170f, paint)
            }
            StockMediaPreset.CHROMA_GREEN -> {
                canvas.drawColor(Color.rgb(0, 177, 64))
            }
            StockMediaPreset.SUNSET_BOKEH -> {
                paint.shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(Color.rgb(124, 45, 18), Color.rgb(194, 65, 12), Color.rgb(15, 23, 42)),
                    floatArrayOf(0f, 0.48f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
                val spots = listOf(
                    Triple(0.22f, 0.24f, 120f),
                    Triple(0.76f, 0.34f, 150f),
                    Triple(0.38f, 0.66f, 180f),
                    Triple(0.80f, 0.78f, 110f)
                )
                spots.forEach { (fx, fy, r) ->
                    paint.color = Color.argb(46, 254, 240, 138)
                    canvas.drawCircle(w * fx, h * fy, r, paint)
                }
            }
            StockMediaPreset.FILM_COUNTDOWN -> {
                canvas.drawColor(Color.rgb(30, 34, 42))
                paint.style = Paint.Style.STROKE
                paint.color = Color.argb(200, 226, 232, 240)
                paint.strokeWidth = 6f
                canvas.drawCircle(w * 0.5f, h * 0.5f, 340f, paint)
                canvas.drawCircle(w * 0.5f, h * 0.5f, 270f, paint)
                canvas.drawLine(0f, h * 0.5f, w.toFloat(), h * 0.5f, paint)
                canvas.drawLine(w * 0.5f, 0f, w * 0.5f, h.toFloat(), paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.WHITE
                paint.textAlign = Paint.Align.CENTER
                paint.typeface = Typeface.DEFAULT_BOLD
                paint.textSize = 310f
                canvas.drawText("3", w * 0.5f, h * 0.5f + 108f, paint)
            }
            StockMediaPreset.PURE_WHITE -> {
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    Color.rgb(252, 253, 255), Color.rgb(236, 240, 246),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            else -> Unit
        }
        return bmp
    }

    private fun drawAnimatedPresetFrame(
        preset: StockMediaPreset,
        canvas: Canvas,
        w: Int,
        h: Int,
        progress: Float
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = w * 0.5f
        val cy = h * 0.5f

        when (preset) {
            StockMediaPreset.NEON_TUNNEL_LOOP -> {
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    Color.rgb(8, 12, 32),
                    Color.rgb(22, 10, 44),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
                paint.style = Paint.Style.STROKE

                val ringCount = 9
                for (i in 0 until ringCount) {
                    val phase = (i.toFloat() / ringCount + progress * 2f) % 1f
                    val radius = (0.08f + phase * 0.85f) * w * 0.65f
                    val alpha = (sin(phase * Math.PI) * 230).toInt().coerceIn(20, 235)
                    paint.color = if (i % 2 == 0) Color.argb(alpha, 0, 229, 255) else Color.argb(alpha, 236, 72, 153)
                    paint.strokeWidth = 3f + phase * 7f
                    val halfBox = radius
                    canvas.drawRoundRect(
                        RectF(cx - halfBox, cy - halfBox * 1.35f, cx + halfBox, cy + halfBox * 1.35f),
                        32f, 32f, paint
                    )
                }
            }

            StockMediaPreset.GOLDEN_PARTICLES_LOOP -> {
                paint.shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(Color.rgb(16, 12, 8), Color.rgb(42, 24, 6), Color.rgb(12, 16, 26)),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
                for (i in 0 until 24) {
                    val seed = i * 1.618f
                    val x = ((seed * 0.37f + sin(progress * 6.283f + seed) * 0.05f) % 1f) * w
                    val y = ((1f - ((seed * 0.23f + progress) % 1f))) * h
                    val r = 10f + (i % 5) * 9f
                    val glowAlpha = (90 + 110 * absSin(progress * 3.14f + seed)).toInt().coerceIn(40, 210)
                    paint.color = if (i % 3 == 0) Color.argb(glowAlpha, 251, 191, 36) else Color.argb(glowAlpha, 254, 240, 138)
                    canvas.drawCircle(if (x < 0f) x + w else x, y, r, paint)
                }
            }

            StockMediaPreset.COUNTDOWN_LEADER_MP4 -> {
                canvas.drawColor(Color.rgb(24, 28, 36))
                paint.style = Paint.Style.STROKE
                paint.color = Color.argb(180, 148, 163, 184)
                paint.strokeWidth = 5f
                canvas.drawCircle(cx, cy, w * 0.34f, paint)
                canvas.drawCircle(cx, cy, w * 0.27f, paint)
                canvas.drawLine(0f, cy, w.toFloat(), cy, paint)
                canvas.drawLine(cx, 0f, cx, h.toFloat(), paint)

                // Radar sweep arm
                val sweepAngle = ((progress * 3f) % 1f) * 6.28318f - 1.5708f
                paint.color = Color.argb(230, 0, 229, 255)
                paint.strokeWidth = 7f
                canvas.drawLine(cx, cy, cx + cos(sweepAngle) * w * 0.36f, cy + sin(sweepAngle) * w * 0.36f, paint)

                val digit = when {
                    progress < 0.333f -> "3"
                    progress < 0.666f -> "2"
                    else -> "1"
                }
                paint.style = Paint.Style.FILL
                paint.color = Color.WHITE
                paint.textAlign = Paint.Align.CENTER
                paint.typeface = Typeface.DEFAULT_BOLD
                paint.textSize = w * 0.30f
                canvas.drawText(digit, cx, cy + w * 0.105f, paint)
            }

            StockMediaPreset.CHROMA_SUBSCRIBE_POPUP -> {
                canvas.drawColor(Color.rgb(0, 177, 64))
                val slideFrac = when {
                    progress < 0.2f -> progress / 0.2f
                    progress > 0.85f -> (1f - progress) / 0.15f
                    else -> 1f
                }.coerceIn(0f, 1f)
                val pulse = 1f + 0.04f * sin(progress * 18.84f)
                val cardW = w * 0.68f * pulse
                val cardH = 128f * pulse
                val targetY = h * 0.78f
                val animY = h + 150f - (h + 150f - targetY) * slideFrac
                val rect = RectF(cx - cardW * 0.5f, animY - cardH * 0.5f, cx + cardW * 0.5f, animY + cardH * 0.5f)

                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(220, 38, 38)
                canvas.drawRoundRect(rect, 34f, 34f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 5f
                paint.color = Color.WHITE
                canvas.drawRoundRect(rect, 34f, 34f, paint)

                paint.style = Paint.Style.FILL
                paint.color = Color.WHITE
                paint.textAlign = Paint.Align.CENTER
                paint.typeface = Typeface.DEFAULT_BOLD
                paint.textSize = 44f * pulse
                canvas.drawText("SUBSCRIBE +", cx, animY + 15f, paint)
            }

            StockMediaPreset.REELS_VIGNETTE_OUTRO -> {
                paint.shader = RadialGradient(
                    cx, cy, w * 0.9f,
                    intArrayOf(Color.rgb(49, 46, 129), Color.rgb(15, 23, 42), Color.rgb(5, 7, 15)),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
                val boxScale = 0.96f + 0.04f * sin(progress * 12.56f)
                val rect = RectF(
                    cx - w * 0.38f * boxScale,
                    cy - 140f * boxScale,
                    cx + w * 0.38f * boxScale,
                    cy + 140f * boxScale
                )
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 6f
                paint.color = Color.rgb(0, 229, 255)
                canvas.drawRoundRect(rect, 32f, 32f, paint)

                paint.style = Paint.Style.FILL
                paint.color = Color.WHITE
                paint.textAlign = Paint.Align.CENTER
                paint.typeface = Typeface.DEFAULT_BOLD
                paint.textSize = 42f
                canvas.drawText("FOLLOW FOR MORE", cx, cy - 8f, paint)
                paint.color = Color.rgb(56, 189, 248)
                paint.textSize = 26f
                canvas.drawText("LIKE • COMMENT • SHARE", cx, cy + 44f, paint)
            }

            else -> {
                canvas.drawColor(Color.rgb(15, 23, 42))
            }
        }
    }

    private fun absSin(v: Float): Float = kotlin.math.abs(sin(v.toDouble())).toFloat()
}
