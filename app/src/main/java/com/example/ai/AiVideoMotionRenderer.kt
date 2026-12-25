package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

enum class MotionCameraPreset(
    val id: String,
    val label: String,
    val startZoom: Float,
    val endZoom: Float,
    val startPanX: Float,
    val endPanX: Float,
    val startPanY: Float,
    val endPanY: Float,
    val startRot: Float,
    val endRot: Float
) {
    PUSH_IN("push_in", "Slow Push-In", 1.04f, 1.32f, 0f, 0f, 0f, 0f, 0f, 0f),
    PULL_OUT("pull_out", "Epic Pull-Out", 1.34f, 1.04f, 0f, 0f, 0f, 0f, 0f, 0f),
    PAN_LEFT("pan_left", "Pan Left", 1.24f, 1.24f, 0.14f, -0.14f, 0f, 0f, 0f, 0f),
    PAN_RIGHT("pan_right", "Pan Right", 1.24f, 1.24f, -0.14f, 0.14f, 0f, 0f, 0f, 0f),
    DRONE_RISE("drone_rise", "Drone Rise", 1.20f, 1.32f, -0.04f, 0.04f, 0.12f, -0.12f, 0f, 0f),
    DUTCH_TILT("dutch_tilt", "Cinematic Tilt", 1.16f, 1.30f, 0f, 0f, 0f, 0f, -4f, 4f),
    BULLET_ORBIT("orbit", "Dynamic Orbit", 1.12f, 1.38f, -0.10f, 0.10f, -0.06f, 0.06f, -3f, 3f)
}

enum class MotionEasingType(val id: String, val label: String) {
    LINEAR("linear", "Linear"),
    EASE_IN_OUT("ease_in_out", "Ease In-Out"),
    CINEMATIC_SLOW("cinematic_slow", "Cinematic Decel");

    fun apply(rawT: Float): Float {
        val t = rawT.coerceIn(0f, 1f)
        return when (this) {
            LINEAR -> t
            EASE_IN_OUT -> (t * t * (3f - 2f * t))
            CINEMATIC_SLOW -> 1f - (1f - t).pow(3)
        }
    }
}

data class MotionKeyframePlan(
    val durationSec: Int = 4,
    val startZoom: Float = 1.05f,
    val endZoom: Float = 1.28f,
    val startPanX: Float = 0f,
    val endPanX: Float = 0f,
    val startPanY: Float = 0f,
    val endPanY: Float = 0f,
    val startRotationDeg: Float = 0f,
    val endRotationDeg: Float = 0f,
    val easing: MotionEasingType = MotionEasingType.EASE_IN_OUT,
    val cameraShake: Float = 0f,
    val lightLeak: Boolean = false,
    val aspectRatio: AiImageAspectRatio = AiImageAspectRatio.VERTICAL
)

/**
 * Hardware-accelerated MediaCodec H.264 + MediaMuxer MP4 Motion Renderer for:
 * - Feature 3 (High-Accuracy Text-to-Video): Gemini structured motion director + Nano Banana master scene -> H.264 MP4
 * - Feature 4 (High-Accuracy Image-to-Video): Mode A (Gemini multimodal vision Smart Motion Director)
 *   + Mode B (100% Offline Deterministic Keyframe & Parallax Animator).
 */
object AiVideoMotionRenderer {

    private val motionPlanSchema = Schema.obj(
        mapOf(
            "startZoom" to Schema.double("Start camera scale between 1.02 and 1.45"),
            "endZoom" to Schema.double("End camera scale between 1.02 and 1.48"),
            "startPanX" to Schema.double("Horizontal pan start between -0.18 and 0.18"),
            "endPanX" to Schema.double("Horizontal pan end between -0.18 and 0.18"),
            "startPanY" to Schema.double("Vertical pan start between -0.18 and 0.18"),
            "endPanY" to Schema.double("Vertical pan end between -0.18 and 0.18"),
            "startRotationDeg" to Schema.double("Start Dutch tilt degrees between -6 and 6"),
            "endRotationDeg" to Schema.double("End Dutch tilt degrees between -6 and 6"),
            "cameraShake" to Schema.double("Subtle handheld shake between 0.0 and 0.35"),
            "lightLeak" to Schema.boolean("True for warm cinematic lens flare sweep")
        )
    )

    suspend fun planSmartMotionFromImage(
        bitmap: Bitmap,
        motionPrompt: String,
        motionStrength: Int, // 1..10
        subjectLock: Boolean,
        durationSec: Int,
        aspectRatio: AiImageAspectRatio
    ): MotionKeyframePlan = withContext(Dispatchers.IO) {
        val strengthMult = (motionStrength.coerceIn(1, 10) / 10f).coerceIn(0.15f, 1.0f)
        val scaledForVision = scaleBitmapMaxDim(bitmap, 768)
        val instruction = """
            Analyze this still frame as a Hollywood cinematographer.
            User motion direction: "${motionPrompt.ifBlank { "Smooth cinematic documentary camera motion" }}".
            Motion intensity: $motionStrength/10. Subject lock: $subjectLock (if true, keep main subject centered and stable).
            Return a JSON object with exact smooth camera keyframes.
        """.trimIndent()

        val parsed = runCatching {
            val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = "gemini-4-hydrogen",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = motionPlanSchema
                    maxOutputTokens = 1024
                    thinkingConfig = ThinkingConfig.Builder()
                        .setThinkingLevel(ThinkingLevel.LOW)
                        .build()
                }
            )
            val sb = StringBuilder()
            withTimeout(25_000L) {
                model.generateContentStream(
                    content {
                        image(scaledForVision)
                        text(instruction)
                    }
                ).collect { chunk -> chunk.text?.let { sb.append(it) } }
            }
            JSONObject(sb.toString().trim())
        }.getOrNull()

        if (parsed != null) {
            val panCap = if (subjectLock) 0.06f else 0.16f
            MotionKeyframePlan(
                durationSec = durationSec.coerceIn(2, 15),
                startZoom = parsed.optDouble("startZoom", 1.06).toFloat().coerceIn(1.02f, 1.45f),
                endZoom = parsed.optDouble("endZoom", (1.10 + 0.24 * strengthMult)).toFloat().coerceIn(1.02f, 1.48f),
                startPanX = (parsed.optDouble("startPanX", -0.06).toFloat() * strengthMult).coerceIn(-panCap, panCap),
                endPanX = (parsed.optDouble("endPanX", 0.06).toFloat() * strengthMult).coerceIn(-panCap, panCap),
                startPanY = (parsed.optDouble("startPanY", 0.0).toFloat() * strengthMult).coerceIn(-panCap, panCap),
                endPanY = (parsed.optDouble("endPanY", 0.0).toFloat() * strengthMult).coerceIn(-panCap, panCap),
                startRotationDeg = (parsed.optDouble("startRotationDeg", 0.0).toFloat() * strengthMult).coerceIn(-6f, 6f),
                endRotationDeg = (parsed.optDouble("endRotationDeg", 0.0).toFloat() * strengthMult).coerceIn(-6f, 6f),
                easing = MotionEasingType.CINEMATIC_SLOW,
                cameraShake = (parsed.optDouble("cameraShake", 0.0).toFloat() * strengthMult).coerceIn(0f, 0.35f),
                lightLeak = parsed.optBoolean("lightLeak", false),
                aspectRatio = aspectRatio
            )
        } else {
            // Deterministic cinematic motion if vision JSON times out
            MotionKeyframePlan(
                durationSec = durationSec.coerceIn(2, 15),
                startZoom = 1.06f,
                endZoom = 1.06f + 0.28f * strengthMult,
                startPanX = if (subjectLock) 0f else -0.08f * strengthMult,
                endPanX = if (subjectLock) 0f else 0.08f * strengthMult,
                easing = MotionEasingType.CINEMATIC_SLOW,
                cameraShake = if (motionStrength >= 7) 0.10f else 0f,
                aspectRatio = aspectRatio
            )
        }
    }

    /**
     * Feature 3: High-Accuracy Text-to-Video
     * Step 1: Generates high-resolution cinematic keyframe via real Firebase AI Logic (`gemini-nano-banana-2.1`).
     * Step 2: Encodes real H.264 MP4 camera motion sequence with selected camera movement & lighting mood.
     */
    suspend fun generateTextToVideo(
        context: Context,
        subjectPrompt: String,
        cameraPreset: MotionCameraPreset,
        lightingMood: String,
        durationSec: Int,
        aspectRatio: AiImageAspectRatio,
        onProgress: (String) -> Unit = {}
    ): Result<AiStudioAsset> = withContext(Dispatchers.IO) {
        val clean = subjectPrompt.trim()
        if (clean.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Describe the scene & action first."))

        val combinedPrompt = "$clean. Lighting & atmosphere: $lightingMood. Wide cinematic framing suitable for smooth camera motion."
        val imgResult = AiStudioEngine.generateHighAccuracyImage(
            context = context,
            request = AiImageRequest(
                prompt = combinedPrompt,
                aspectRatio = aspectRatio,
                style = AiImageStylePreset.CINEMATIC,
                enhancePromptWithAi = true
            ),
            onProgress = onProgress
        )
        val imgAsset = imgResult.getOrElse { return@withContext Result.failure(it) }
        val masterBmp = android.graphics.BitmapFactory.decodeFile(imgAsset.filePath)
            ?: return@withContext Result.failure(IllegalStateException("Could not decode generated keyframe."))

        try {
            val plan = MotionKeyframePlan(
                durationSec = durationSec.coerceIn(2, 15),
                startZoom = cameraPreset.startZoom,
                endZoom = cameraPreset.endZoom,
                startPanX = cameraPreset.startPanX,
                endPanX = cameraPreset.endPanX,
                startPanY = cameraPreset.startPanY,
                endPanY = cameraPreset.endPanY,
                startRotationDeg = cameraPreset.startRot,
                endRotationDeg = cameraPreset.endRot,
                easing = MotionEasingType.CINEMATIC_SLOW,
                cameraShake = if (cameraPreset == MotionCameraPreset.BULLET_ORBIT) 0.08f else 0.02f,
                lightLeak = lightingMood.contains("Warm", ignoreCase = true) || lightingMood.contains("Golden", ignoreCase = true),
                aspectRatio = aspectRatio
            )
            renderBitmapToMotionMp4(
                context = context,
                sourceBitmap = masterBmp,
                plan = plan,
                title = "AI Video: ${clean.take(26)}",
                promptSummary = "$clean • ${cameraPreset.label} • $lightingMood",
                onProgress = onProgress
            )
        } finally {
            masterBmp.recycle()
        }
    }

    /**
     * Real hardware MediaCodec H.264 Surface encoder producing a crisp, lag-free MP4 clip
     * ready to drop directly onto the Create Edit multi-track timeline.
     */
    suspend fun renderBitmapToMotionMp4(
        context: Context,
        sourceBitmap: Bitmap,
        plan: MotionKeyframePlan,
        title: String,
        promptSummary: String,
        onProgress: (String) -> Unit = {}
    ): Result<AiStudioAsset> = withContext(Dispatchers.IO) {
        val (outW, outH) = when (plan.aspectRatio) {
            AiImageAspectRatio.LANDSCAPE -> 1280 to 720
            AiImageAspectRatio.SQUARE -> 720 to 720
            AiImageAspectRatio.CLASSIC -> 960 to 720
            AiImageAspectRatio.PORTRAIT -> 720 to 960
            AiImageAspectRatio.VERTICAL -> 720 to 1280
        }
        val fps = 30
        val durSec = plan.durationSec.coerceIn(2, 15)
        val totalFrames = durSec * fps
        val outFile = AiStudioStorage.createOutputFile(context, "ai_video", "mp4")

        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            onProgress("Encoding ${outW}x${outH} H.264 MP4 (${durSec}s)...")
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outW, outH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 6_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            val bufferInfo = MediaCodec.BufferInfo()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val matrix = Matrix()
            val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG)

            // Center-crop base scale so bitmap always fills frame cleanly even during pan/rotate
            val baseScale = maxOf(
                outW.toFloat() / sourceBitmap.width.coerceAtLeast(1),
                outH.toFloat() / sourceBitmap.height.coerceAtLeast(1)
            )

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) encoder.signalEndOfInputStream()
                while (true) {
                    val outIdx = encoder.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
                    if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (!endOfStream) break
                    } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        trackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    } else if (outIdx >= 0) {
                        val encoded = encoder.getOutputBuffer(outIdx)
                        if (encoded != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                            encoded.position(bufferInfo.offset)
                            encoded.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, encoded, bufferInfo)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }

            for (frame in 0 until totalFrames) {
                currentCoroutineContext().ensureActive()
                if (frame % 15 == 0) {
                    val pct = ((frame * 100) / totalFrames).coerceIn(0, 99)
                    onProgress("Rendering cinema motion... $pct%")
                }
                val rawT = frame.toFloat() / (totalFrames - 1).coerceAtLeast(1)
                val t = plan.easing.apply(rawT)

                val zoom = lerp(plan.startZoom, plan.endZoom, t)
                val shakeX = if (plan.cameraShake > 0.005f) sin(frame * 0.43) * outW * 0.012 * plan.cameraShake else 0.0
                val shakeY = if (plan.cameraShake > 0.005f) cos(frame * 0.37) * outH * 0.012 * plan.cameraShake else 0.0
                val panX = lerp(plan.startPanX, plan.endPanX, t) * outW + shakeX.toFloat()
                val panY = lerp(plan.startPanY, plan.endPanY, t) * outH + shakeY.toFloat()
                val rot = lerp(plan.startRotationDeg, plan.endRotationDeg, t)

                val canvas: Canvas = inputSurface.lockHardwareCanvas()
                try {
                    canvas.drawColor(Color.BLACK)
                    matrix.reset()
                    matrix.postTranslate(-sourceBitmap.width * 0.5f, -sourceBitmap.height * 0.5f)
                    val s = baseScale * zoom
                    matrix.postScale(s, s)
                    if (kotlin.math.abs(rot) > 0.05f) matrix.postRotate(rot)
                    matrix.postTranslate(outW * 0.5f + panX, outH * 0.5f + panY)
                    canvas.drawBitmap(sourceBitmap, matrix, paint)

                    if (plan.lightLeak) {
                        val sweepX = (-0.25f + rawT * 1.5f) * outW
                        val alpha = (sin(rawT * PI) * 82.0).toInt().coerceIn(0, 90)
                        lightPaint.shader = LinearGradient(
                            sweepX - outW * 0.35f, 0f,
                            sweepX + outW * 0.35f, outH.toFloat(),
                            intArrayOf(Color.TRANSPARENT, Color.argb(alpha, 255, 168, 76), Color.TRANSPARENT),
                            floatArrayOf(0f, 0.5f, 1f),
                            Shader.TileMode.CLAMP
                        )
                        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), lightPaint)
                    }
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }
                drainEncoder(endOfStream = false)
            }
            drainEncoder(endOfStream = true)

            val asset = AiStudioAsset(
                kind = AiAssetKind.VIDEO,
                title = title,
                promptSummary = promptSummary,
                filePath = outFile.absolutePath,
                durationMs = durSec * 1000L,
                width = outW,
                height = outH
            )
            AiStudioStorage.saveAsset(context, asset)
            Result.success(asset)
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            runCatching { outFile.delete() }
            throw e
        } catch (e: Throwable) {
            runCatching { outFile.delete() }
            Result.failure(e)
        } finally {
            runCatching { encoder?.stop(); encoder?.release() }
            runCatching { if (muxerStarted) muxer?.stop(); muxer?.release() }
        }
    }

    private fun scaleBitmapMaxDim(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        val largest = maxOf(w, h)
        if (largest <= maxDim) return src
        val ratio = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(src, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
