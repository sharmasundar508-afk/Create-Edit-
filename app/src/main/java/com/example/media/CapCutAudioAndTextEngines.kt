package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.opengl.GLES20
import android.opengl.GLUtils
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.model.BeatMarker
import com.example.model.DrawBrushStyle
import com.example.model.DrawingStroke
import com.example.model.TextAnimationPreset
import com.example.model.TextBubblePreset
import com.example.model.TextCaseOption
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import com.example.model.TtsVoiceStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure JVM-testable beat-onset detector operating on normalized waveform peaks (0f..1f).
 */
object BeatDetectorEngine {

    fun detectBeats(
        waveformPeaks: List<Float>,
        totalDurationMs: Long,
        minIntervalMs: Long = 380L,
        sensitivity: Float = 0.55f
    ): List<BeatMarker> {
        val safeDur = totalDurationMs.coerceAtLeast(1_000L)
        if (waveformPeaks.size < 4) {
            // Fallback steady 120 BPM rhythmic beat grid when no waveform peaks are available
            val stepMs = 500L
            val list = mutableListOf<BeatMarker>()
            var t = 250L
            while (t < safeDur && list.size < 64) {
                list.add(BeatMarker(timeMs = t, strength = 0.85f))
                t += stepMs
            }
            return list
        }

        val mean = waveformPeaks.average().toFloat().coerceAtLeast(0.05f)
        val thresh = (mean * (1.55f - sensitivity.coerceIn(0.1f, 0.95f) * 0.7f)).coerceIn(0.12f, 0.92f)
        val markers = mutableListOf<BeatMarker>()
        var lastBeatMs = -minIntervalMs

        for (i in 1 until waveformPeaks.lastIndex) {
            val prev = waveformPeaks[i - 1]
            val curr = waveformPeaks[i]
            val next = waveformPeaks[i + 1]
            if (curr >= thresh && curr >= prev && curr >= next) {
                val tMs = ((i.toFloat() / waveformPeaks.lastIndex.toFloat()) * safeDur).toLong()
                if (tMs - lastBeatMs >= minIntervalMs) {
                    markers.add(BeatMarker(timeMs = tMs, strength = curr.coerceIn(0.2f, 1.0f)))
                    lastBeatMs = tMs
                    if (markers.size >= 80) break
                }
            }
        }
        return markers
    }
}

/**
 * Pure JVM-testable generator for Auto Captions and Beat-Synced Auto Lyrics overlays.
 */
object AutoCaptionsAndLyricsEngine {

    fun generateTimedCaptions(
        scriptText: String,
        projectId: String,
        startOrderIndex: Int,
        totalDurationMs: Long,
        wordsPerCaption: Int = 4,
        bubblePreset: TextBubblePreset = TextBubblePreset.NONE,
        wordHighlight: Boolean = false
    ): List<TextOverlayItem> {
        val safeDur = totalDurationMs.coerceAtLeast(1_500L)
        val clean = scriptText.trim()
        val words = if (clean.isNotEmpty()) {
            clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        } else {
            listOf("Watch", "this", "moment", "come", "alive", "in", "studio", "quality")
        }
        val chunkSize = wordsPerCaption.coerceIn(2, 8)
        val chunks = words.chunked(chunkSize).map { it.joinToString(" ") }
        if (chunks.isEmpty()) return emptyList()

        val sliceMs = (safeDur / chunks.size.toLong()).coerceIn(650L, 4_000L)
        return chunks.mapIndexed { idx, line ->
            val start = (idx * sliceMs).coerceAtMost((safeDur - 500L).coerceAtLeast(0L))
            val dur = (sliceMs - 60L).coerceAtLeast(500L)
            TextOverlayItem(
                projectId = projectId,
                orderIndex = startOrderIndex + idx,
                text = line,
                font = TextTitleFont.POPPINS,
                fontSizeSp = 40f,
                fontWeight = 800,
                textCase = TextCaseOption.UPPERCASE,
                textColorHex = if (wordHighlight) 0xFFFFFFFFL else 0xFFFACC15L,
                wordHighlightEnabled = wordHighlight,
                highlightColorHex = 0xFFFACC15L,
                outlineColorHex = 0xFF090D16,
                outlineWidthDp = 5.0f,
                shadowColorHex = 0xFF000000,
                shadowBlur = 8f,
                shadowOffsetY = 4f,
                shadowOpacity = 0.72f,
                backgroundColorHex = if (bubblePreset == TextBubblePreset.NONE) 0xCC090D16 else 0x00000000,
                backgroundOpacity = 0.78f,
                backgroundCornerRadiusDp = 12f,
                bubblePreset = bubblePreset,
                positionX = 0f,
                positionY = -0.62f,
                startTimeMs = start,
                durationMs = dur,
                entryAnimation = TextAnimationPreset.POP_SCALE,
                exitAnimation = TextAnimationPreset.FADE,
                animationDurationMs = 220L
            )
        }
    }

    fun generateBeatSyncedLyrics(
        lyricsText: String,
        beatMarkers: List<BeatMarker>,
        projectId: String,
        startOrderIndex: Int,
        totalDurationMs: Long
    ): List<TextOverlayItem> {
        val safeDur = totalDurationMs.coerceAtLeast(2_000L)
        val rawLines = lyricsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val lines = if (rawLines.isNotEmpty()) rawLines else listOf(
            "Feel the rhythm drop",
            "Lights across the sky",
            "Every frame in motion",
            "Turn the volume high"
        )
        val sortedBeats = beatMarkers.map { it.timeMs }.sorted()
        val defaultStep = (safeDur / lines.size.toLong()).coerceAtLeast(900L)

        return lines.mapIndexed { idx, lyric ->
            val start = if (idx < sortedBeats.size) {
                sortedBeats[idx].coerceIn(0L, (safeDur - 600L).coerceAtLeast(0L))
            } else {
                (idx * defaultStep).coerceAtMost((safeDur - 600L).coerceAtLeast(0L))
            }
            val nextStart = if (idx + 1 < sortedBeats.size) {
                sortedBeats[idx + 1]
            } else {
                start + defaultStep
            }
            val dur = (nextStart - start - 40L).coerceIn(650L, 4_500L)
            TextOverlayItem(
                projectId = projectId,
                orderIndex = startOrderIndex + idx,
                text = lyric,
                font = TextTitleFont.MONTSERRAT,
                fontSizeSp = 44f,
                fontWeight = 800,
                textColorHex = 0xFFFFFFFF,
                useGradient = true,
                gradientEndColorHex = 0xFF00E5FF,
                outlineColorHex = 0xFF090D16,
                outlineWidthDp = 4.0f,
                glowColorHex = 0xFF00E5FF,
                glowIntensity = 0.65f,
                positionX = 0f,
                positionY = -0.45f,
                startTimeMs = start,
                durationMs = dur,
                entryAnimation = TextAnimationPreset.SLIDE_UP,
                exitAnimation = TextAnimationPreset.FADE,
                animationDurationMs = 300L
            )
        }
    }
}

/**
 * Real on-device Android Text-to-Speech WAV synthesizer using android.speech.tts.TextToSpeech.
 */
object TextToSpeechSynthesizer {

    suspend fun synthesizeToWav(
        context: Context,
        text: String,
        voiceStyle: TtsVoiceStyle
    ): File? = withContext(Dispatchers.IO) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return@withContext null

        val outDir = runCatching { File(context.filesDir, "tts_audio").apply { mkdirs() } }
            .getOrNull() ?: return@withContext null
        val outFile = File(outDir, "tts_${voiceStyle.id}_${System.currentTimeMillis()}.wav")

        val synthesized = withTimeoutOrNull(12_000L) {
            withContext(Dispatchers.Main) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    var tts: TextToSpeech? = null
                    val utteranceId = "tts_${UUID.randomUUID()}"
                    runCatching {
                        tts = TextToSpeech(context.applicationContext) { status ->
                            val engine = tts
                            if (status != TextToSpeech.SUCCESS || engine == null) {
                                runCatching { engine?.shutdown() }
                                if (cont.isActive) cont.resume(false)
                                return@TextToSpeech
                            }
                            runCatching {
                                engine.language = Locale.getDefault()
                                engine.setPitch(voiceStyle.pitch)
                                engine.setSpeechRate(voiceStyle.speechRate)
                                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                    override fun onStart(id: String?) = Unit
                                    override fun onDone(id: String?) {
                                        runCatching { engine.shutdown() }
                                        if (cont.isActive) cont.resume(outFile.exists() && outFile.length() > 128L)
                                    }
                                    @Deprecated("Deprecated in Java")
                                    override fun onError(id: String?) {
                                        runCatching { engine.shutdown() }
                                        if (cont.isActive) cont.resume(false)
                                    }
                                })
                                val res = engine.synthesizeToFile(cleanText, null, outFile, utteranceId)
                                if (res != TextToSpeech.SUCCESS) {
                                    runCatching { engine.shutdown() }
                                    if (cont.isActive) cont.resume(false)
                                }
                            }.onFailure {
                                runCatching { engine.shutdown() }
                                if (cont.isActive) cont.resume(false)
                            }
                        }
                    }.onFailure {
                        runCatching { tts?.shutdown() }
                        if (cont.isActive) cont.resume(false)
                    }
                    cont.invokeOnCancellation {
                        runCatching { tts?.stop(); tts?.shutdown() }
                    }
                }
            }
        } ?: false

        if (synthesized && outFile.exists() && outFile.length() > 128L) outFile else null
    }
}

/**
 * Extracts the real audio track from any video clip into a standalone 16-bit PCM WAV file
 * using MediaExtractor + MediaCodec so Extracted Audio can be edited, keyframed, and mixed independently.
 */
object AudioExtractorEngine {

    suspend fun extractAudioToWav(
        context: Context,
        sourceUri: Uri,
        clipTitle: String,
        maxDurationMs: Long = 90_000L
    ): File? = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, sourceUri, null)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return@withContext null

            extractor.selectTrack(audioTrackIndex)
            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: return@withContext null
            var sampleRate = audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channelCount = audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(audioFormat, null, null, 0)
                start()
            }

            val pcmStream = ByteArrayOutputStream()
            val info = MediaCodec.BufferInfo()
            var sawInputEos = false
            var sawOutputEos = false
            val maxUs = maxDurationMs * 1000L

            while (!sawOutputEos) {
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(8_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx) ?: continue
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        val pts = extractor.sampleTime
                        if (sampleSize < 0 || pts > maxUs) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, pts, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 8_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            val chunk = ByteArray(info.size)
                            outBuf.position(info.offset)
                            outBuf.get(chunk)
                            pcmStream.write(chunk)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                }
            }

            val pcmData = pcmStream.toByteArray()
            if (pcmData.size < 256) return@withContext null

            val outDir = File(context.filesDir, "extracted_audio").apply { mkdirs() }
            val safeName = clipTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)
            val outFile = File(outDir, "extracted_${safeName}_${System.currentTimeMillis()}.wav")
            FileOutputStream(outFile).use { fos ->
                fos.write(buildWavHeader(pcmData.size, sampleRate, channelCount, 16))
                fos.write(pcmData)
            }
            outFile
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop(); codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun buildWavHeader(pcmBytes: Int, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val totalDataLen = pcmBytes + 36
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val buf = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray())
        buf.putInt(totalDataLen)
        buf.put("WAVE".toByteArray())
        buf.put("fmt ".toByteArray())
        buf.putInt(16)
        buf.putShort(1)
        buf.putShort(channels.toShort())
        buf.putInt(sampleRate)
        buf.putInt(byteRate)
        buf.putShort((channels * bitsPerSample / 8).toShort())
        buf.putShort(bitsPerSample.toShort())
        buf.put("data".toByteArray())
        buf.putInt(pcmBytes)
        return buf.array()
    }
}

/**
 * Composition-level GPU OpenGL ES 2.0 GlEffect that composites user freehand Draw / Doodle strokes
 * seamlessly onto both live CompositionPlayer preview and Transformer MP4 export.
 */
@UnstableApi
class DrawingOverlayGlEffect(
    private val strokes: List<DrawingStroke>,
    private val maxCanvasResolution: Int = 960,
    private val vectorShapes: List<com.example.model.VectorTrimShapeItem> = emptyList(),
    private val models3D: List<com.example.model.Obj3DLayerItem> = emptyList(),
    private val camera3D: com.example.model.Camera3DConfig = com.example.model.Camera3DConfig()
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return DrawingOverlayShaderProgram(
            appContext = context.applicationContext,
            useHdr = useHdr,
            strokes = strokes,
            maxCanvasResolution = maxCanvasResolution,
            vectorShapes = vectorShapes,
            models3D = models3D,
            camera3D = camera3D
        )
    }

    private class DrawingOverlayShaderProgram(
        private val appContext: Context,
        useHdr: Boolean,
        private val strokes: List<DrawingStroke>,
        private val maxCanvasResolution: Int,
        private val vectorShapes: List<com.example.model.VectorTrimShapeItem>,
        private val models3D: List<com.example.model.Obj3DLayerItem>,
        private val camera3D: com.example.model.Camera3DConfig
    ) : BaseGlShaderProgram(useHdr, 1) {

        private val glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER).apply {
            setBufferAttribute(
                "aFramePosition",
                GlUtil.getNormalizedCoordinateBounds(),
                GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
            )
            setBufferAttribute(
                "aTexSamplingCoord",
                GlUtil.getTextureCoordinateBounds(),
                GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
            )
        }

        private var overlayBitmap: Bitmap? = null
        private var overlayCanvas: Canvas? = null
        private var overlayTexId: Int = 0
        private var renderedOnce = false

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            val w = inputWidth.coerceAtLeast(2)
            val h = inputHeight.coerceAtLeast(2)
            val scale = (maxCanvasResolution.toFloat() / max(w, h).toFloat()).coerceAtMost(1f)
            val bw = (w * scale).roundToInt().coerceAtLeast(320)
            val bh = (h * scale).roundToInt().coerceAtLeast(240)
            overlayBitmap?.recycle()
            overlayBitmap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
            overlayCanvas = overlayBitmap?.let { Canvas(it) }
            renderedOnce = false

            if (overlayTexId == 0) {
                val ids = IntArray(1)
                GLES20.glGenTextures(1, ids, 0)
                overlayTexId = ids[0]
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTexId)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            }
            return Size(w, h)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            val hasVectors = vectorShapes.isNotEmpty()
            val hasModels3D = models3D.any { !it.isHidden }
            val hasAnimatedVectors = vectorShapes.any { it.animateDrawOn }
            val anyContent = strokes.isNotEmpty() || hasVectors || hasModels3D
            if (anyContent && (!renderedOnce || hasAnimatedVectors || hasModels3D)) {
                renderStrokesToTexture(presentationTimeUs / 1000L)
                renderedOnce = true
            }
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setSamplerTexIdUniform("uDrawSampler", overlayTexId, 1)
            glProgram.setIntUniform("uHasDraw", if (anyContent) 1 else 0)
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }

        private fun renderStrokesToTexture(timeMs: Long) {
            val bmp = overlayBitmap ?: return
            val canvas = overlayCanvas ?: return
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            val cw = bmp.width.toFloat()
            val ch = bmp.height.toFloat()
            val refUnit = minOf(cw, ch) / 400f

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }

            strokes.forEach { stroke ->
                if (stroke.points.size < 2) return@forEach
                val path = Path().apply {
                    val p0 = stroke.points.first()
                    moveTo(p0.x * cw, p0.y * ch)
                    for (i in 1 until stroke.points.size) {
                        val p = stroke.points[i]
                        lineTo(p.x * cw, p.y * ch)
                    }
                }
                val baseColor = stroke.colorHex.toInt()
                val widthPx = (stroke.strokeWidthDp * refUnit * 0.9f).coerceAtLeast(2f)
                when (stroke.brushStyle) {
                    DrawBrushStyle.PEN -> {
                        paint.color = baseColor
                        paint.alpha = 255
                        paint.strokeWidth = widthPx
                        paint.maskFilter = null
                        canvas.drawPath(path, paint)
                    }
                    DrawBrushStyle.NEON -> {
                        glowPaint.color = baseColor
                        glowPaint.alpha = 175
                        glowPaint.strokeWidth = widthPx * 1.7f
                        glowPaint.maskFilter = BlurMaskFilter(widthPx * 0.9f, BlurMaskFilter.Blur.NORMAL)
                        canvas.drawPath(path, glowPaint)
                        paint.color = Color.WHITE
                        paint.alpha = 245
                        paint.strokeWidth = widthPx * 0.5f
                        paint.maskFilter = null
                        canvas.drawPath(path, paint)
                    }
                    DrawBrushStyle.MARKER -> {
                        paint.color = baseColor
                        paint.alpha = 220
                        paint.strokeWidth = widthPx * 1.35f
                        paint.maskFilter = null
                        canvas.drawPath(path, paint)
                    }
                    DrawBrushStyle.HIGHLIGHTER -> {
                        paint.color = baseColor
                        paint.alpha = 110
                        paint.strokeWidth = widthPx * 1.75f
                        paint.maskFilter = null
                        canvas.drawPath(path, paint)
                    }
                }
            }

            // Animated Vector Trim Paths (Circle, Box, Arrow, Star, Heart, Underline)
            vectorShapes.forEach { shape ->
                val endMs = shape.startTimeMs + shape.durationMs
                if (timeMs < shape.startTimeMs || timeMs > endMs) return@forEach
                val cx = shape.centerX.coerceIn(0.05f, 0.95f) * cw
                val cy = shape.centerY.coerceIn(0.05f, 0.95f) * ch
                val r = shape.size.coerceIn(0.05f, 0.45f) * minOf(cw, ch)
                val fullPath = buildVectorShapePath(shape.kind, cx, cy, r)
                val pm = android.graphics.PathMeasure(fullPath, false)
                val totalLen = pm.length
                if (totalLen > 1f) {
                    val drawProgress = if (shape.animateDrawOn) {
                        val elapsed = (timeMs - shape.startTimeMs).coerceAtLeast(0L).toFloat()
                        val dDur = shape.drawDurationMs.coerceAtLeast(150L).toFloat()
                        val p = (elapsed / dDur).coerceIn(0f, 1f)
                        p * p * (3f - 2f * p)
                    } else 1f
                    val startFrac = shape.trimStart.coerceIn(0f, 0.98f)
                    val endFrac = (shape.trimStart + (shape.trimEnd - shape.trimStart) * drawProgress).coerceIn(startFrac, 1f)
                    val segPath = Path()
                    pm.getSegment(totalLen * startFrac, totalLen * endFrac, segPath, true)
                    val wPx = (shape.strokeWidthDp * refUnit).coerceAtLeast(3f)
                    canvas.save()
                    if (kotlin.math.abs(shape.rotationDegrees) > 0.2f) {
                        canvas.rotate(shape.rotationDegrees, cx, cy)
                    }
                    glowPaint.color = shape.colorHex.toInt()
                    glowPaint.alpha = 90
                    glowPaint.strokeWidth = wPx * 2.1f
                    glowPaint.maskFilter = BlurMaskFilter(wPx * 0.8f, BlurMaskFilter.Blur.NORMAL)
                    canvas.drawPath(segPath, glowPaint)

                    paint.color = shape.colorHex.toInt()
                    paint.alpha = 255
                    paint.strokeWidth = wPx
                    paint.maskFilter = null
                    canvas.drawPath(segPath, paint)
                    canvas.restore()
                }
            }

            if (models3D.isNotEmpty()) {
                Obj3DMeshEngine.renderModelsToCanvas(
                    context = appContext,
                    canvas = canvas,
                    models = models3D,
                    timeMs = timeMs,
                    cw = cw,
                    ch = ch,
                    camera3D = camera3D
                )
            }

            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTexId)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        }

        private fun buildVectorShapePath(kind: com.example.model.VectorShapeKind, cx: Float, cy: Float, r: Float): Path {
            return Path().apply {
                when (kind) {
                    com.example.model.VectorShapeKind.CIRCLE -> addCircle(cx, cy, r, Path.Direction.CW)
                    com.example.model.VectorShapeKind.RECTANGLE -> addRoundRect(
                        cx - r, cy - r * 0.72f, cx + r, cy + r * 0.72f, r * 0.18f, r * 0.18f, Path.Direction.CW
                    )
                    com.example.model.VectorShapeKind.ARROW -> {
                        moveTo(cx - r, cy)
                        lineTo(cx + r * 0.85f, cy)
                        moveTo(cx + r * 0.35f, cy - r * 0.48f)
                        lineTo(cx + r, cy)
                        lineTo(cx + r * 0.35f, cy + r * 0.48f)
                    }
                    com.example.model.VectorShapeKind.STAR -> {
                        for (i in 0..10) {
                            val ang = -Math.PI / 2.0 + i * Math.PI / 5.0
                            val rad = if (i % 2 == 0) r else r * 0.42f
                            val px = cx + (kotlin.math.cos(ang) * rad).toFloat()
                            val py = cy + (kotlin.math.sin(ang) * rad).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    com.example.model.VectorShapeKind.HEART -> {
                        moveTo(cx, cy + r * 0.65f)
                        cubicTo(cx - r * 1.15f, cy + r * 0.05f, cx - r * 0.85f, cy - r * 0.85f, cx, cy - r * 0.25f)
                        cubicTo(cx + r * 0.85f, cy - r * 0.85f, cx + r * 1.15f, cy + r * 0.05f, cx, cy + r * 0.65f)
                    }
                    com.example.model.VectorShapeKind.UNDERLINE -> {
                        moveTo(cx - r, cy + r * 0.2f)
                        quadTo(cx, cy - r * 0.12f, cx + r, cy + r * 0.12f)
                    }
                }
            }
        }

        override fun release() {
            runCatching { super.release() }
            if (overlayTexId != 0) {
                GLES20.glDeleteTextures(1, intArrayOf(overlayTexId), 0)
                overlayTexId = 0
            }
            overlayBitmap?.recycle()
            overlayBitmap = null
            overlayCanvas = null
            glProgram.deleteSafely()
        }
    }

    private companion object {
        const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            attribute vec4 aTexSamplingCoord;
            varying vec2 vTexSamplingCoord;
            void main() {
              gl_Position = aFramePosition;
              vTexSamplingCoord = aTexSamplingCoord.xy;
            }
        """

        const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform sampler2D uDrawSampler;
            uniform int uHasDraw;
            varying vec2 vTexSamplingCoord;
            void main() {
              vec4 base = texture2D(uTexSampler, vTexSamplingCoord);
              if (uHasDraw == 0) {
                gl_FragColor = base;
                return;
              }
              vec2 ovUv = vec2(vTexSamplingCoord.x, 1.0 - vTexSamplingCoord.y);
              vec4 draw = texture2D(uDrawSampler, ovUv);
              vec3 outRgb = mix(base.rgb, draw.rgb, draw.a);
              gl_FragColor = vec4(outRgb, base.a);
            }
        """
    }
}
