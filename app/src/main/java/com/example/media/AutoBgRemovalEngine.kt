package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.opengl.GLES20
import android.opengl.GLUtils
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.model.BgRemovalConfig
import com.example.model.BgRemovalMode
import com.example.model.TextOverlayItem
import com.example.model.Transform3DConfig
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.Segmenter
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure JVM-testable Refine Edge & Matte Choke math for Automatic AI BG Removal,
 * Pro Chroma Key, and Luma Key.
 */
object AutoBgRemovalMath {

    data class MatteEdgeParams(
        val edgeLow: Float,
        val edgeHigh: Float,
        val chokeShift: Float,
        val featherRadiusPx: Float
    )

    fun computeRefineEdge(config: BgRemovalConfig): MatteEdgeParams {
        val threshold = config.sensitivity.coerceIn(0.05f, 0.95f)
        val smoothness = config.edgeSmoothness.coerceIn(0.01f, 1.0f)
        val feather = config.feather.coerceIn(0.0f, 0.40f)
        val choke = config.matteChoke.coerceIn(-1.0f, 1.0f)

        // Matte choke shifts threshold inward (positive shrinks matte) or outward (negative expands matte)
        val chokeShift = choke * 0.24f
        val effectiveCenter = (threshold + chokeShift).coerceIn(0.04f, 0.96f)
        val halfSpread = (smoothness * 0.22f + feather * 0.35f).coerceIn(0.015f, 0.45f)
        val edgeLow = (effectiveCenter - halfSpread).coerceIn(0.0f, 0.95f)
        val edgeHigh = (effectiveCenter + halfSpread).coerceIn(edgeLow + 0.01f, 1.0f)
        val featherRadiusPx = (feather * 14.0f + smoothness * 4.0f).coerceIn(0.0f, 10.0f)
        return MatteEdgeParams(edgeLow, edgeHigh, chokeShift, featherRadiusPx)
    }

    /**
     * Evaluates a soft alpha matte value [0..1] for a given score (ML Kit confidence, chroma dist, or luma).
     */
    fun evaluateSoftMatte(score: Float, params: MatteEdgeParams, invert: Boolean): Float {
        val span = (params.edgeHigh - params.edgeLow).coerceAtLeast(0.005f)
        val t = ((score - params.edgeLow) / span).coerceIn(0f, 1f)
        val smooth = t * t * (3f - 2f * t)
        return if (invert) 1f - smooth else smooth
    }

    /**
     * Computes joint color-guided bilateral mask weight so low-res AI masks snap cleanly
     * onto high-resolution RGB subject edges without haloing. Pure JVM-testable.
     */
    fun computeGuidedMaskWeight(colorDistSq: Float, sharpness: Float = 18.0f): Float {
        return kotlin.math.exp(-colorDistSq.coerceAtLeast(0f) * sharpness).coerceIn(0.05f, 1.0f)
    }

    /**
     * Computes temporal interpolation fraction between floor/ceil mask timestamps. Pure JVM-testable.
     */
    fun computeTemporalMaskBlend(floorMs: Long, ceilMs: Long, currentMs: Long): Float {
        if (ceilMs <= floorMs) return 0f
        return ((currentMs - floorMs).toFloat() / (ceilMs - floorMs).toFloat()).coerceIn(0f, 1f)
    }
}

/**
 * On-device ML Kit Selfie Segmentation service with:
 * - Downscaled offscreen buffer (max 384px) for fast non-blocking inference
 * - Overlapping inference guard (AtomicBoolean) so rapid scrubbing never freezes the UI
 * - LRU-style cached alpha matte per clip so playback & export stay locked at 60fps
 * - Automatic safe fallback if ML Kit TFLite is unavailable on an emulator
 */
object AiSubjectMatteService {

    private const val MAX_INFERENCE_DIM = 288
    private val isProcessing = AtomicBoolean(false)
    private val maskCache = ConcurrentHashMap<String, Bitmap>()
    private val maskTrackCache = ConcurrentHashMap<String, java.util.TreeMap<Long, Bitmap>>()

    @Volatile
    private var segmenter: Segmenter? = null

    private fun getOrCreateSegmenter(): Segmenter? {
        segmenter?.let { return it }
        return runCatching {
            val options = SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.STREAM_MODE)
                .enableRawSizeMask()
                .build()
            Segmentation.getClient(options).also { segmenter = it }
        }.getOrNull()
    }

    fun getCachedMask(clipId: String): Bitmap? {
        val bmp = maskCache[clipId]
        return if (bmp != null && !bmp.isRecycled) bmp else null
    }

    data class TemporalMaskPair(
        val floorMask: Bitmap,
        val ceilMask: Bitmap,
        val blendFactor: Float
    )

    /**
     * Returns the closest per-frame ML Kit subject mask for [clipLocalTimeMs].
     */
    fun getMaskForTime(clipId: String, clipLocalTimeMs: Long): Bitmap? {
        return getTemporalMaskPair(clipId, clipLocalTimeMs)?.let { pair ->
            if (pair.blendFactor >= 0.5f) pair.ceilMask else pair.floorMask
        } ?: getCachedMask(clipId)
    }

    /**
     * Returns both surrounding sampled masks and a normalized [0..1] blend weight so
     * GPU shaders interpolate subject silhouettes smoothly between frames with zero flicker.
     */
    fun getTemporalMaskPair(clipId: String, clipLocalTimeMs: Long): TemporalMaskPair? {
        val track = maskTrackCache[clipId]
        if (track != null && track.isNotEmpty()) {
            val floor = track.floorEntry(clipLocalTimeMs)
            val ceil = track.ceilingEntry(clipLocalTimeMs)
            val fBmp = floor?.value?.takeIf { !it.isRecycled }
            val cBmp = ceil?.value?.takeIf { !it.isRecycled }
            when {
                fBmp != null && cBmp != null -> {
                    val blend = AutoBgRemovalMath.computeTemporalMaskBlend(floor.key, ceil.key, clipLocalTimeMs)
                    return TemporalMaskPair(fBmp, cBmp, blend)
                }
                fBmp != null -> return TemporalMaskPair(fBmp, fBmp, 0f)
                cBmp != null -> return TemporalMaskPair(cBmp, cBmp, 0f)
            }
        }
        val fallback = getCachedMask(clipId) ?: return null
        return TemporalMaskPair(fallback, fallback, 0f)
    }

    fun clearCachedMask(clipId: String) {
        maskCache.remove(clipId)?.takeIf { !it.isRecycled }?.recycle()
        maskTrackCache.remove(clipId)?.values?.forEach { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    /**
     * Releases cached subject-matte bitmaps under Android memory pressure.
     * Aggressive mode clears all cached masks; moderate mode trims temporal track frames first.
     */
    fun trimMemory(aggressive: Boolean) {
        maskTrackCache.values.forEach { track ->
            track.values.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
            track.clear()
        }
        maskTrackCache.clear()
        if (aggressive) {
            maskCache.values.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
            maskCache.clear()
        }
    }

    /**
     * Runs ML Kit Selfie Segmentation asynchronously across sampled frames of [uriString]
     * (every ~350ms for videos, single frame for images) so moving subjects remain accurately
     * masked throughout playback and export without blocking the main thread.
     */
    suspend fun generateMaskForClip(
        context: Context,
        clipId: String,
        uriString: String,
        isImage: Boolean,
        sampleTimeMs: Long,
        trimStartMs: Long = 0L,
        trimEndMs: Long = 0L
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (!isProcessing.compareAndSet(false, true)) {
            return@withContext getCachedMask(clipId)
        }
        try {
            // 1. Immediate fast anchor frame so preview responds right away
            val firstFrame = extractDownscaledFrame(context, uriString, isImage, sampleTimeMs)
                ?: return@withContext getCachedMask(clipId)
            val anchorMask = runMlKitSegmentation(firstFrame)
            if (firstFrame !== anchorMask && !firstFrame.isRecycled) firstFrame.recycle()
            if (anchorMask != null) {
                val prev = maskCache.put(clipId, anchorMask)
                if (prev != null && prev !== anchorMask && !prev.isRecycled) prev.recycle()
            }

            // 2. For video clips, build a dense moving per-frame mask track (up to 48 keyframes, >=160ms step)
            if (!isImage) {
                val track = java.util.TreeMap<Long, Bitmap>()
                val spanStart = trimStartMs.coerceAtLeast(0L)
                val spanDur = (trimEndMs - spanStart).coerceAtLeast(1_000L)
                val maxSamples = 48
                val stepMs = (spanDur / maxSamples).coerceAtLeast(160L)
                val retriever = MediaMetadataRetriever()
                try {
                    val uri = Uri.parse(uriString)
                    if (uri.scheme == "file" && uri.path != null) {
                        retriever.setDataSource(uri.path)
                    } else {
                        retriever.setDataSource(context, uri)
                    }
                    var localMs = 0L
                    var count = 0
                    while (localMs <= spanDur && count < maxSamples) {
                        val raw = retriever.getFrameAtTime(
                            (spanStart + localMs) * 1000L,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                        )
                        if (raw != null) {
                            val downscaled = downscaleBitmap(raw, MAX_INFERENCE_DIM)
                            val frameMask = runMlKitSegmentation(downscaled)
                            if (downscaled !== frameMask && !downscaled.isRecycled) downscaled.recycle()
                            if (frameMask != null) {
                                track[localMs] = frameMask
                            }
                        }
                        localMs += stepMs
                        count++
                    }
                } catch (_: Throwable) {
                    // Fallback gracefully to anchorMask
                } finally {
                    runCatching { retriever.release() }
                }
                if (track.isNotEmpty()) {
                    val oldTrack = maskTrackCache.put(clipId, track)
                    oldTrack?.values?.forEach { if (!it.isRecycled) it.recycle() }
                }
            }

            anchorMask ?: getCachedMask(clipId)
        } catch (_: Throwable) {
            getCachedMask(clipId)
        } finally {
            isProcessing.set(false)
        }
    }

    private fun downscaleBitmap(raw: Bitmap, maxDimTarget: Int): Bitmap {
        val maxDim = maxOf(raw.width, raw.height).coerceAtLeast(1)
        if (maxDim <= maxDimTarget) return raw
        val scale = maxDimTarget.toFloat() / maxDim.toFloat()
        val nw = (raw.width * scale).roundToInt().coerceAtLeast(32)
        val nh = (raw.height * scale).roundToInt().coerceAtLeast(32)
        val scaled = Bitmap.createScaledBitmap(raw, nw, nh, true)
        if (scaled !== raw && !raw.isRecycled) raw.recycle()
        return scaled
    }

    private suspend fun runMlKitSegmentation(frame: Bitmap): Bitmap? {
        val seg = getOrCreateSegmenter() ?: return null
        return suspendCancellableCoroutine { cont ->
            runCatching {
                val image = InputImage.fromBitmap(frame, 0)
                seg.process(image)
                    .addOnSuccessListener { segmentationMask ->
                        val maskBmp = runCatching {
                            val mw = segmentationMask.width.coerceAtLeast(2)
                            val mh = segmentationMask.height.coerceAtLeast(2)
                            val buf: ByteBuffer = segmentationMask.buffer
                            buf.rewind()
                            val pixels = IntArray(mw * mh)
                            for (i in 0 until mw * mh) {
                                val conf = if (buf.remaining() >= 4) buf.float.coerceIn(0f, 1f) else 0f
                                val c = (conf * 255f).roundToInt().coerceIn(0, 255)
                                pixels[i] = Color.argb(255, c, c, c)
                            }
                            Bitmap.createBitmap(pixels, mw, mh, Bitmap.Config.ARGB_8888)
                        }.getOrNull()
                        if (cont.isActive) cont.resume(maskBmp)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    private fun extractDownscaledFrame(
        context: Context,
        uriString: String,
        isImage: Boolean,
        sampleTimeMs: Long
    ): Bitmap? {
        return runCatching {
            val raw: Bitmap? = if (isImage) {
                val uri = Uri.parse(uriString)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    android.graphics.BitmapFactory.decodeStream(stream)
                }
            } else {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, Uri.parse(uriString))
                    retriever.getFrameAtTime(
                        sampleTimeMs.coerceAtLeast(0L) * 1000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    )
                } finally {
                    runCatching { retriever.release() }
                }
            }
            if (raw == null) return@runCatching null
            val maxDim = maxOf(raw.width, raw.height).coerceAtLeast(1)
            if (maxDim <= MAX_INFERENCE_DIM) {
                raw
            } else {
                val scale = MAX_INFERENCE_DIM.toFloat() / maxDim.toFloat()
                val nw = (raw.width * scale).roundToInt().coerceAtLeast(32)
                val nh = (raw.height * scale).roundToInt().coerceAtLeast(32)
                val scaled = Bitmap.createScaledBitmap(raw, nw, nh, true)
                if (scaled !== raw && !raw.isRecycled) raw.recycle()
                scaled
            }
        }.getOrNull()
    }
}

/**
 * Dedicated Premiere Pro / After Effects style GPU Background Removal & Z-Depth Compositor.
 * Supports:
 * 1. AI Auto Person/Subject Cutout (uses ML Kit SelfieSegmentation cached mask + GPU edge refinement)
 * 2. Pro Chroma Key (Green / Blue / Custom color + YCbCr spill suppression)
 * 3. Luma Key (key dark or bright backgrounds)
 * 4. Custom Focus Removal
 * 5. Full Refine Edge pipeline (Threshold, Edge Smoothness, Feather, Matte Choke, Invert Mask)
 * 6. Z-Depth Text Behind Subject: renders behind-subject 3D/AE text layers cleanly between the
 *    background backdrop and the foreground subject cutout!
 */
@UnstableApi
class AutoBgRemovalGlEffect(
    private val clipId: String,
    private val config: BgRemovalConfig,
    private val behindSubjectTexts: List<TextOverlayItem> = emptyList(),
    private val clipTimelineOffsetMs: Long = 0L,
    private val maxTextResolution: Int = 960,
    private val parentLookup: Map<String, Transform3DConfig> = emptyMap(),
    private val allowLiveOverrides: Boolean = true
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return AutoBgRemovalShaderProgram(
            context = context.applicationContext,
            useHdr = useHdr,
            clipId = clipId,
            config = config,
            behindSubjectTexts = behindSubjectTexts.filter { !it.isHidden }.sortedBy { it.orderIndex },
            clipTimelineOffsetMs = clipTimelineOffsetMs,
            maxTextResolution = maxTextResolution,
            parentLookup = parentLookup,
            allowLiveOverrides = allowLiveOverrides
        )
    }

    private class AutoBgRemovalShaderProgram(
        private val context: Context,
        useHdr: Boolean,
        private val clipId: String,
        private val config: BgRemovalConfig,
        private val behindSubjectTexts: List<TextOverlayItem>,
        private val clipTimelineOffsetMs: Long,
        private val maxTextResolution: Int,
        private val parentLookup: Map<String, Transform3DConfig>,
        private val allowLiveOverrides: Boolean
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

        private val edgeParams = AutoBgRemovalMath.computeRefineEdge(config)
        private val texelSizeUniform = floatArrayOf(1f / 1080f, 1f / 1920f)
        private val refineUniform = floatArrayOf(
            edgeParams.edgeLow,
            edgeParams.edgeHigh,
            edgeParams.featherRadiusPx,
            if (config.invertSelection) 1f else 0f
        )
        private val customUniform = floatArrayOf(
            config.customCenterX,
            config.customCenterY,
            config.customRadius.coerceIn(0.08f, 0.85f),
            if (config.blurBackdrop) 1f else 0f
        )
        private val chromaColorUniform = config.chromaColorHex.toInt().let { argb ->
            floatArrayOf(Color.red(argb) / 255f, Color.green(argb) / 255f, Color.blue(argb) / 255f)
        }
        private val bgColorUniform = config.backdropColorHex.toInt().let { argb ->
            floatArrayOf(Color.red(argb) / 255f, Color.green(argb) / 255f, Color.blue(argb) / 255f)
        }
        private val outlineColorUniform = config.subjectOutlineColorHex.toInt().let { argb ->
            floatArrayOf(Color.red(argb) / 255f, Color.green(argb) / 255f, Color.blue(argb) / 255f)
        }
        private val bgFxUniform = floatArrayOf(
            config.subjectOutlineWidth.coerceIn(0f, 1f),
            config.bgDesaturate.coerceIn(0f, 1f),
            config.bgDim.coerceIn(0f, 1f),
            0f
        )

        private var mlMaskTexId: Int = 0
        private var mlMaskNextTexId: Int = 0
        private var hasMlMask: Boolean = false
        private var mlMaskBlend: Float = 0f
        private var uploadedMaskGen: Int = 0
        private var uploadedNextMaskGen: Int = 0

        // Optional behind-subject text layer texture (Z-depth compositing!)
        private var behindTextTexId: Int = 0
        private var behindTextBitmap: Bitmap? = null
        private var behindTextCanvas: Canvas? = null
        private var lastBehindTextSig: String = ""
        private var hasBehindText: Boolean = false
        private var frameW: Int = 0
        private var frameH: Int = 0

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            val w = inputWidth.coerceAtLeast(2)
            val h = inputHeight.coerceAtLeast(2)
            frameW = w
            frameH = h
            texelSizeUniform[0] = 1f / w.toFloat()
            texelSizeUniform[1] = 1f / h.toFloat()

            if (mlMaskTexId == 0) {
                mlMaskTexId = createLinearTexture()
            }
            if (mlMaskNextTexId == 0) {
                mlMaskNextTexId = createLinearTexture()
            }
            if (behindTextTexId == 0) {
                behindTextTexId = createLinearTexture()
            }
            if (behindSubjectTexts.isNotEmpty() && behindTextBitmap == null) {
                val scale = (maxTextResolution.toFloat() / maxOf(w, h).toFloat()).coerceAtMost(1f)
                val bw = (w * scale).roundToInt().coerceAtLeast(320)
                val bh = (h * scale).roundToInt().coerceAtLeast(240)
                val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
                behindTextBitmap = bmp
                behindTextCanvas = Canvas(bmp)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, behindTextTexId)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            }
            uploadMlMaskIfAvailable()
            return Size(w, h)
        }

        private fun createLinearTexture(): Int {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            return ids[0]
        }

        private fun uploadMlMaskIfAvailable(clipLocalTimeMs: Long = 0L) {
            if (config.mode != BgRemovalMode.AUTO_REMOVAL) {
                hasMlMask = false
                mlMaskBlend = 0f
                return
            }
            val pair = AiSubjectMatteService.getTemporalMaskPair(clipId, clipLocalTimeMs)
            if (pair != null && !pair.floorMask.isRecycled && !pair.ceilMask.isRecycled) {
                val genFloor = System.identityHashCode(pair.floorMask)
                if (genFloor != uploadedMaskGen) {
                    uploadedMaskGen = genFloor
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mlMaskTexId)
                    GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, pair.floorMask, 0)
                }
                val genCeil = System.identityHashCode(pair.ceilMask)
                if (genCeil != uploadedNextMaskGen) {
                    uploadedNextMaskGen = genCeil
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mlMaskNextTexId)
                    GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, pair.ceilMask, 0)
                }
                mlMaskBlend = pair.blendFactor
                hasMlMask = true
            } else {
                hasMlMask = false
                mlMaskBlend = 0f
            }
        }

        private fun updateBehindSubjectTextIfNeeded(timelineMs: Long) {
            if (behindSubjectTexts.isEmpty()) {
                hasBehindText = false
                return
            }
            val bmp = behindTextBitmap ?: return
            val canvas = behindTextCanvas ?: return
            val rendered = AePremiumTextRenderer.renderOverlaysToCanvasIfDirty(
                context = context,
                overlays = behindSubjectTexts,
                timelineMs = timelineMs,
                bitmap = bmp,
                canvas = canvas,
                lastSignature = lastBehindTextSig,
                parentLookup = parentLookup,
                readLiveOverrides = allowLiveOverrides
            )
            hasBehindText = rendered.hasVisibleContent
            if (rendered.didRedraw) {
                lastBehindTextSig = rendered.signature
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, behindTextTexId)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            }
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            val localMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
            uploadMlMaskIfAvailable(localMs)
            val timelineMs = clipTimelineOffsetMs + localMs
            updateBehindSubjectTextIfNeeded(timelineMs)

            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setSamplerTexIdUniform("uMlMaskSampler", mlMaskTexId, 1)
            glProgram.setSamplerTexIdUniform("uBehindTextSampler", behindTextTexId, 2)
            glProgram.setSamplerTexIdUniform("uMlMaskNextSampler", mlMaskNextTexId, 3)
            glProgram.setFloatUniform("uMlMaskBlend", mlMaskBlend)
            glProgram.setFloatsUniform("uTexelSize", texelSizeUniform)
            glProgram.setIntUniform("uMode", config.mode.shaderId)
            glProgram.setIntUniform("uHasMlMask", if (hasMlMask) 1 else 0)
            glProgram.setIntUniform("uHasBehindText", if (hasBehindText) 1 else 0)
            glProgram.setFloatsUniform("uRefine", refineUniform)
            glProgram.setFloatsUniform("uCustom", customUniform)
            glProgram.setFloatsUniform("uChromaKeyColor", chromaColorUniform)
            glProgram.setFloatUniform("uSpillSuppression", config.spillSuppression.coerceIn(0f, 1f))
            glProgram.setIntUniform("uLumaInvert", if (config.lumaInvert) 1 else 0)
            glProgram.setFloatsUniform("uBackdropColor", bgColorUniform)
            bgFxUniform[3] = (presentationTimeUs / 1_000_000.0).toFloat()
            glProgram.setFloatsUniform("uBgFx", bgFxUniform)
            glProgram.setFloatsUniform("uOutlineColor", outlineColorUniform)
            glProgram.setIntUniform("uOutlinePulse", if (config.subjectOutlinePulse) 1 else 0)
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }

        override fun release() {
            runCatching { super.release() }
            glProgram.deleteSafely()
            if (mlMaskTexId != 0) {
                runCatching { GLES20.glDeleteTextures(1, intArrayOf(mlMaskTexId), 0) }
                mlMaskTexId = 0
            }
            if (mlMaskNextTexId != 0) {
                runCatching { GLES20.glDeleteTextures(1, intArrayOf(mlMaskNextTexId), 0) }
                mlMaskNextTexId = 0
            }
            if (behindTextTexId != 0) {
                runCatching { GLES20.glDeleteTextures(1, intArrayOf(behindTextTexId), 0) }
                behindTextTexId = 0
            }
            behindTextBitmap?.takeIf { !it.isRecycled }?.recycle()
            behindTextBitmap = null
            behindTextCanvas = null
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
            uniform sampler2D uMlMaskSampler;
            uniform sampler2D uMlMaskNextSampler;
            uniform sampler2D uBehindTextSampler;
            uniform float uMlMaskBlend;
            uniform vec2 uTexelSize;
            uniform int uMode;
            uniform int uHasMlMask;
            uniform int uHasBehindText;
            uniform vec4 uRefine;        // x=edgeLow, y=edgeHigh, z=featherPx, w=invert
            uniform vec4 uCustom;        // x=cx, y=cy, z=radius, w=blurBackdrop
            uniform vec3 uChromaKeyColor;
            uniform float uSpillSuppression;
            uniform int uLumaInvert;
            uniform vec3 uBackdropColor;
            uniform vec4 uBgFx;          // x=outlineWidth, y=bgDesaturate, z=bgDim, w=timeSec
            uniform vec3 uOutlineColor;
            uniform int uOutlinePulse;
            varying vec2 vTexSamplingCoord;

            float calcLuma(vec3 c) {
              return dot(c, vec3(0.2126, 0.7152, 0.0722));
            }

            vec2 rgbToCbCr(vec3 c) {
              float cb = -0.1146 * c.r - 0.3854 * c.g + 0.5000 * c.b;
              float cr =  0.5000 * c.r - 0.4542 * c.g - 0.0458 * c.b;
              return vec2(cb, cr);
            }

            float sampleTemporalMask(vec2 mUv) {
              float m0 = texture2D(uMlMaskSampler, mUv).r;
              float m1 = texture2D(uMlMaskNextSampler, mUv).r;
              return mix(m0, m1, clamp(uMlMaskBlend, 0.0, 1.0));
            }

            float guidedWeight(vec3 centerRgb, vec2 offsetUv) {
              vec3 nRgb = texture2D(uTexSampler, clamp(offsetUv, 0.0, 1.0)).rgb;
              vec3 d = centerRgb - nRgb;
              return exp(-dot(d, d) * 18.0);
            }

            float evalFgMaskAt(vec2 sampleUv, float edgeLow, float edgeHigh, float feathPx) {
              vec3 cSample = texture2D(uTexSampler, sampleUv).rgb;
              if (uMode == 1 && uHasMlMask == 1) {
                vec2 mUv = vec2(sampleUv.x, 1.0 - sampleUv.y);
                vec2 sOff = uTexelSize * max(1.0, feathPx);
                vec2 fOff = vec2(sOff.x, -sOff.y);
                float mC = sampleTemporalMask(mUv);
                float mL = sampleTemporalMask(clamp(mUv - vec2(fOff.x, 0.0), 0.0, 1.0));
                float mR = sampleTemporalMask(clamp(mUv + vec2(fOff.x, 0.0), 0.0, 1.0));
                float mT = sampleTemporalMask(clamp(mUv + vec2(0.0, fOff.y), 0.0, 1.0));
                float mB = sampleTemporalMask(clamp(mUv - vec2(0.0, fOff.y), 0.0, 1.0));

                // Joint bilateral RGB-edge weights snap 288px ML mask crisply onto 1080p/4K edges
                float wC = 1.0;
                float wL = guidedWeight(cSample, sampleUv - vec2(sOff.x, 0.0));
                float wR = guidedWeight(cSample, sampleUv + vec2(sOff.x, 0.0));
                float wT = guidedWeight(cSample, sampleUv - vec2(0.0, sOff.y));
                float wB = guidedWeight(cSample, sampleUv + vec2(0.0, sOff.y));
                float wSum = wC + wL + wR + wT + wB;
                float smoothed = (mC * wC + mL * wL + mR * wR + mT * wT + mB * wB) / max(wSum, 0.001);
                return smoothstep(edgeLow, edgeHigh, smoothed);
              }
              if (uMode == 1) {
                vec3 cA = texture2D(uTexSampler, vec2(0.04, 0.04)).rgb;
                vec3 cB = texture2D(uTexSampler, vec2(0.96, 0.04)).rgb;
                vec3 cC = texture2D(uTexSampler, vec2(0.04, 0.92)).rgb;
                vec3 cD = texture2D(uTexSampler, vec2(0.96, 0.92)).rgb;
                vec3 bgEst = (cA + cB + cC + cD) * 0.25;
                float colDist = distance(cSample, bgEst);
                float radial = distance((sampleUv - vec2(0.5, 0.54)) * vec2(1.15, 0.85), vec2(0.0));
                float centerPrior = smoothstep(0.68, 0.24, radial);
                return smoothstep(edgeLow, edgeHigh, clamp(colDist * 1.25 + centerPrior * 0.42, 0.0, 1.0));
              }
              return 1.0;
            }

            void main() {
              vec2 uv = vTexSamplingCoord;
              vec4 src = texture2D(uTexSampler, uv);
              vec3 fgColor = src.rgb;
              float edgeLow = uRefine.x;
              float edgeHigh = max(edgeLow + 0.01, uRefine.y);
              float feathPx = uRefine.z;
              float maskFg = 1.0;

              if (uMode == 1) {
                // Mode 1: AI Auto Person/Subject Cutout
                maskFg = evalFgMaskAt(uv, edgeLow, edgeHigh, feathPx);
              } else if (uMode == 3) {
                // Mode 2: Pro Chroma Key + Spill Suppression
                vec2 srcCbCr = rgbToCbCr(fgColor);
                vec2 keyCbCr = rgbToCbCr(uChromaKeyColor);
                float chromaDist = distance(srcCbCr, keyCbCr);
                float srcY = calcLuma(fgColor);
                float keyY = calcLuma(uChromaKeyColor);
                float dist = chromaDist * 1.45 + abs(srcY - keyY) * 0.18;
                maskFg = smoothstep(edgeLow, edgeHigh, dist);
                float spillWeight = (1.0 - smoothstep(edgeLow, edgeHigh + 0.24, dist)) * uSpillSuppression;
                fgColor = mix(fgColor, vec3(srcY), clamp(spillWeight, 0.0, 0.88));
              } else if (uMode == 4) {
                // Mode 3: Luma Key
                float y = calcLuma(fgColor);
                float score = (uLumaInvert == 1) ? (1.0 - y) : y;
                maskFg = smoothstep(edgeLow, edgeHigh, score);
              } else if (uMode == 2) {
                // Mode 4: Custom Focus Removal
                vec2 center = vec2(0.5 + uCustom.x * 0.5, 0.5 + uCustom.y * 0.5);
                float d = distance(uv, center);
                float rad = uCustom.z;
                float fw = max(0.02, (edgeHigh - edgeLow) * 0.5);
                maskFg = 1.0 - smoothstep(rad - fw, rad + fw, d);
              }

              if (uRefine.w > 0.5) {
                maskFg = 1.0 - maskFg;
              }
              maskFg = clamp(maskFg, 0.0, 1.0);

              // Background layer: Bokeh Blur, Color-Pop/Spotlight original, or Solid Backdrop color
              float hasColorPopOrDim = (uBgFx.y > 0.01 || uBgFx.z > 0.01) ? 1.0 : 0.0;
              vec3 bgLayer = (hasColorPopOrDim > 0.5) ? src.rgb : uBackdropColor;
              if (uCustom.w > 0.5) {
                vec2 bo = uTexelSize * 8.0;
                bgLayer = (
                  texture2D(uTexSampler, clamp(uv + vec2(bo.x, bo.y), 0.0, 1.0)).rgb +
                  texture2D(uTexSampler, clamp(uv + vec2(-bo.x, bo.y), 0.0, 1.0)).rgb +
                  texture2D(uTexSampler, clamp(uv + vec2(bo.x, -bo.y), 0.0, 1.0)).rgb +
                  texture2D(uTexSampler, clamp(uv + vec2(-bo.x, -bo.y), 0.0, 1.0)).rgb
                ) * 0.25;
              }

              if (uBgFx.y > 0.01) {
                float bgLuma = calcLuma(bgLayer);
                bgLayer = mix(bgLayer, vec3(bgLuma), uBgFx.y);
              }
              if (uBgFx.z > 0.01) {
                bgLayer *= (1.0 - uBgFx.z * 0.85);
              }

              // Glowing Subject Saber Aura around cutout border (between background & behind-text / subject)
              float outW = uBgFx.x;
              if (outW > 0.02 && uMode == 1) {
                vec2 ao = uTexelSize * (4.0 + outW * 26.0);
                float n1 = evalFgMaskAt(clamp(uv + vec2(ao.x, 0.0), 0.0, 1.0), edgeLow, edgeHigh, feathPx);
                float n2 = evalFgMaskAt(clamp(uv - vec2(ao.x, 0.0), 0.0, 1.0), edgeLow, edgeHigh, feathPx);
                float n3 = evalFgMaskAt(clamp(uv + vec2(0.0, ao.y), 0.0, 1.0), edgeLow, edgeHigh, feathPx);
                float n4 = evalFgMaskAt(clamp(uv - vec2(0.0, ao.y), 0.0, 1.0), edgeLow, edgeHigh, feathPx);
                float halo = max(max(n1, n2), max(n3, n4));
                float auraBand = clamp((halo - maskFg) * 1.35, 0.0, 1.0);
                float pulse = (uOutlinePulse == 1) ? (0.55 + 0.45 * sin(uBgFx.w * 6.5)) : 1.0;
                bgLayer = clamp(bgLayer + uOutlineColor * auraBand * pulse * (0.85 + outW * 0.9), 0.0, 1.0);
              }

              // Z-Depth Compositing: place behind-subject 3D/AE Text BETWEEN background and foreground cutout!
              if (uHasBehindText == 1) {
                vec2 tUv = vec2(uv.x, 1.0 - uv.y);
                vec4 txt = texture2D(uBehindTextSampler, tUv);
                if (txt.a > 0.005) {
                  vec3 txtRgb = clamp(txt.rgb / max(txt.a, 0.001), 0.0, 1.0);
                  bgLayer = mix(bgLayer, txtRgb, txt.a);
                }
              }

              vec3 finalColor = mix(bgLayer, fgColor, maskFg);
              gl_FragColor = vec4(clamp(finalColor, 0.0, 1.0), src.a);
            }
        """
    }
}
