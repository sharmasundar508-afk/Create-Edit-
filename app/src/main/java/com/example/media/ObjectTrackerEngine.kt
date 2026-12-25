package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.opengl.GLES20
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.model.AdjustmentLayerClip
import com.example.model.AspectRatioOption
import com.example.model.AutoReframeConfig
import com.example.model.ClipSegment
import com.example.model.ColorFilterPreset
import com.example.model.ObjectTrackConfig
import com.example.model.ObjectTrackKeyframe
import com.example.model.TrackedAttachmentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.math.abs

/**
 * Real frame-by-frame Computer Vision Object Tracker (SAD template block matching)
 * and Auto Reframe Subject Tracker (edge/saliency centroid tracking for 16:9 <-> 9:16).
 */
object ObjectTrackerEngine {

    /**
     * Evaluates a smooth interpolated (x, y, scale) point along tracked keyframes at [timeMs].
     * Coordinates are normalized to [-1, 1] where (0,0) is frame center.
     */
    fun evaluateTrackAtMs(
        keyframes: List<ObjectTrackKeyframe>,
        timeMs: Long,
        fallbackX: Float = 0f,
        fallbackY: Float = 0f
    ): ObjectTrackKeyframe {
        if (keyframes.isEmpty()) return ObjectTrackKeyframe(timeMs, fallbackX, fallbackY, 1f)
        if (keyframes.size == 1 || timeMs <= keyframes.first().timeMs) return keyframes.first()
        if (timeMs >= keyframes.last().timeMs) return keyframes.last()

        for (i in 0 until keyframes.lastIndex) {
            val a = keyframes[i]
            val b = keyframes[i + 1]
            if (timeMs in a.timeMs..b.timeMs) {
                val span = (b.timeMs - a.timeMs).coerceAtLeast(1L).toFloat()
                val t = ((timeMs - a.timeMs) / span).coerceIn(0f, 1f)
                val smoothT = t * t * (3f - 2f * t)
                return ObjectTrackKeyframe(
                    timeMs = timeMs,
                    x = a.x + (b.x - a.x) * smoothT,
                    y = a.y + (b.y - a.y) * smoothT,
                    scale = a.scale + (b.scale - a.scale) * smoothT
                )
            }
        }
        return keyframes.last()
    }

    /**
     * Tracks a user-selected target box across [clip] frames using normalized grayscale
     * Sum-of-Absolute-Differences (SAD) block matching with exponential smoothing.
     */
    suspend fun trackObjectAcrossClip(
        context: Context,
        clip: ClipSegment,
        initialAnchorX: Float,
        initialAnchorY: Float,
        boxSize: Float,
        onProgress: (Int) -> Unit = {}
    ): List<ObjectTrackKeyframe> = withContext(Dispatchers.IO) {
        if (clip.isImage) {
            onProgress(100)
            return@withContext listOf(
                ObjectTrackKeyframe(0L, initialAnchorX, initialAnchorY, 1f),
                ObjectTrackKeyframe(clip.editedDurationMs, initialAnchorX, initialAnchorY, 1f)
            )
        }
        val retriever = MediaMetadataRetriever()
        val keyframes = mutableListOf<ObjectTrackKeyframe>()
        try {
            val uri = Uri.parse(clip.playbackUriString)
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }

            val startMs = clip.trimStartMs.coerceAtLeast(0L)
            val endMs = clip.trimEndMs.coerceAtLeast(startMs + 300L)
            val spanMs = (endMs - startMs).coerceAtLeast(300L)
            val sampleCount = (spanMs / 220L).toInt().coerceIn(8, 36)

            val analysisW = 96
            val analysisH = 96
            val patchRadius = ((boxSize * 0.5f) * analysisW).toInt().coerceIn(5, 16)
            val searchRadius = 12

            var curPx = (((initialAnchorX + 1f) * 0.5f) * analysisW).toInt().coerceIn(patchRadius, analysisW - patchRadius - 1)
            var curPy = (((initialAnchorY + 1f) * 0.5f) * analysisH).toInt().coerceIn(patchRadius, analysisH - patchRadius - 1)
            var templateLuma: IntArray? = null
            var smoothX = initialAnchorX
            var smoothY = initialAnchorY

            for (i in 0..sampleCount) {
                coroutineContext.ensureActive()
                val frac = i.toFloat() / sampleCount.toFloat()
                val sourceTimeMs = startMs + (spanMs * frac).toLong()
                val localTimeMs = (clip.editedDurationMs * frac).toLong()

                val rawBmp = runCatching {
                    retriever.getFrameAtTime(sourceTimeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
                        ?: retriever.getFrameAtTime(sourceTimeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }.getOrNull()

                if (rawBmp != null) {
                    val scaled = Bitmap.createScaledBitmap(rawBmp, analysisW, analysisH, true)
                    rawBmp.recycle()
                    val luma = bitmapToLuma(scaled)
                    scaled.recycle()

                    if (templateLuma == null) {
                        templateLuma = extractPatch(luma, analysisW, curPx, curPy, patchRadius)
                    } else {
                        val (bestX, bestY, bestSad) = findBestSadMatchOffset(
                            templateLuma = templateLuma,
                            currLuma = luma,
                            width = analysisW,
                            height = analysisH,
                            prevCx = curPx,
                            prevCy = curPy,
                            patchRadius = patchRadius,
                            searchRadius = searchRadius
                        )
                        val patchPixels = ((patchRadius * 2 + 1) * (patchRadius * 2 + 1)).coerceAtLeast(1)
                        val meanAbsErr = bestSad.toFloat() / patchPixels.toFloat()
                        if (meanAbsErr < 42f) {
                            curPx = bestX
                            curPy = bestY
                            val freshPatch = extractPatch(luma, analysisW, curPx, curPy, patchRadius)
                            for (k in templateLuma.indices) {
                                templateLuma[k] = (templateLuma[k] * 3 + freshPatch[k]) / 4
                            }
                        } else {
                            // Partial occlusion damping: move halfway toward best candidate
                            curPx = (curPx + bestX) / 2
                            curPy = (curPy + bestY) / 2
                        }
                    }

                    val normX = ((curPx.toFloat() / analysisW) * 2f - 1f).coerceIn(-0.88f, 0.88f)
                    val normY = ((curPy.toFloat() / analysisH) * 2f - 1f).coerceIn(-0.88f, 0.88f)
                    smoothX = if (i == 0) normX else smoothX * 0.42f + normX * 0.58f
                    smoothY = if (i == 0) normY else smoothY * 0.42f + normY * 0.58f
                }

                keyframes.add(ObjectTrackKeyframe(localTimeMs, smoothX, smoothY, 1f))
                onProgress(((i + 1) * 100 / (sampleCount + 1)).coerceIn(1, 100))
            }
        } catch (_: Throwable) {
            if (keyframes.isEmpty()) {
                keyframes.add(ObjectTrackKeyframe(0L, initialAnchorX, initialAnchorY, 1f))
                keyframes.add(ObjectTrackKeyframe(clip.editedDurationMs, initialAnchorX, initialAnchorY, 1f))
            }
        } finally {
            runCatching { retriever.release() }
        }
        keyframes
    }

    /**
     * Analyzes visual saliency/edge energy across clip frames to locate the main subject's
     * horizontal & vertical center of mass, generating smooth Auto Reframe pan keyframes.
     */
    suspend fun analyzeAutoReframe(
        context: Context,
        clip: ClipSegment,
        targetRatio: AspectRatioOption,
        smoothing: Float = 0.72f,
        onProgress: (Int) -> Unit = {}
    ): AutoReframeConfig = withContext(Dispatchers.IO) {
        val keyframes = mutableListOf<ObjectTrackKeyframe>()
        if (clip.isImage) {
            onProgress(100)
            return@withContext AutoReframeConfig(
                enabled = true,
                targetRatio = targetRatio,
                smoothing = smoothing,
                zoomPadding = 1.12f,
                keyframes = listOf(
                    ObjectTrackKeyframe(0L, 0f, 0f, 1.12f),
                    ObjectTrackKeyframe(clip.editedDurationMs, 0f, 0f, 1.12f)
                )
            )
        }
        val retriever = MediaMetadataRetriever()
        try {
            val uri = Uri.parse(clip.playbackUriString)
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }

            val startMs = clip.trimStartMs.coerceAtLeast(0L)
            val endMs = clip.trimEndMs.coerceAtLeast(startMs + 300L)
            val spanMs = (endMs - startMs).coerceAtLeast(300L)
            val sampleCount = (spanMs / 350L).toInt().coerceIn(6, 24)
            val w = 72
            val h = 72
            var smoothX = 0f
            var smoothY = 0f
            val alpha = (1f - smoothing.coerceIn(0.1f, 0.92f))

            for (i in 0..sampleCount) {
                coroutineContext.ensureActive()
                val frac = i.toFloat() / sampleCount.toFloat()
                val srcMs = startMs + (spanMs * frac).toLong()
                val localMs = (clip.editedDurationMs * frac).toLong()

                val rawBmp = runCatching {
                    retriever.getFrameAtTime(srcMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }.getOrNull()

                if (rawBmp != null) {
                    val small = Bitmap.createScaledBitmap(rawBmp, w, h, true)
                    rawBmp.recycle()
                    val luma = bitmapToLuma(small)
                    small.recycle()

                    var weightSum = 0.0
                    var sumX = 0.0
                    var sumY = 0.0
                    for (y in 2 until h - 2) {
                        for (x in 2 until w - 2) {
                            val gx = abs(luma[y * w + (x + 1)] - luma[y * w + (x - 1)])
                            val gy = abs(luma[(y + 1) * w + x] - luma[(y - 1) * w + x])
                            val edge = gx + gy
                            if (edge > 26) {
                                // Subtle center-prior favors foreground subjects over frame borders
                                val dx = (x.toFloat() / w) - 0.5f
                                val dy = (y.toFloat() / h) - 0.5f
                                val centerPrior = (1.15 - (dx * dx + dy * dy) * 1.4).coerceAtLeast(0.25)
                                val weight = edge * centerPrior
                                weightSum += weight
                                sumX += x * weight
                                sumY += y * weight
                            }
                        }
                    }
                    if (weightSum > 10.0) {
                        val cx = (((sumX / weightSum) / w) * 2.0 - 1.0).toFloat().coerceIn(-0.45f, 0.45f)
                        val cy = (((sumY / weightSum) / h) * 2.0 - 1.0).toFloat().coerceIn(-0.35f, 0.35f)
                        smoothX = if (i == 0) cx else smoothX + (cx - smoothX) * alpha
                        smoothY = if (i == 0) cy else smoothY + (cy - smoothY) * alpha
                    }
                }
                keyframes.add(ObjectTrackKeyframe(localMs, smoothX, smoothY, 1.12f))
                onProgress(((i + 1) * 100 / (sampleCount + 1)).coerceIn(1, 100))
            }
        } catch (_: Throwable) {
            if (keyframes.isEmpty()) {
                keyframes.add(ObjectTrackKeyframe(0L, 0f, 0f, 1.12f))
                keyframes.add(ObjectTrackKeyframe(clip.editedDurationMs, 0f, 0f, 1.12f))
            }
        } finally {
            runCatching { retriever.release() }
        }
        AutoReframeConfig(
            enabled = true,
            targetRatio = targetRatio,
            smoothing = smoothing,
            zoomPadding = 1.12f,
            keyframes = keyframes
        )
    }

    private fun bitmapToLuma(bmp: Bitmap): IntArray {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            out[i] = (r * 77 + g * 150 + b * 29) shr 8
        }
        return out
    }

    /**
     * Pure-Kotlin coarse-to-fine SAD optical block matcher over grayscale [currLuma].
     * Returns Triple(bestCenterX, bestCenterY, minSadScore).
     */
    fun findBestSadMatchOffset(
        templateLuma: IntArray,
        currLuma: IntArray,
        width: Int,
        height: Int,
        prevCx: Int,
        prevCy: Int,
        patchRadius: Int,
        searchRadius: Int
    ): Triple<Int, Int, Long> {
        val safeMinX = patchRadius.coerceAtLeast(0)
        val safeMaxX = (width - patchRadius - 1).coerceAtLeast(safeMinX)
        val safeMinY = patchRadius.coerceAtLeast(0)
        val safeMaxY = (height - patchRadius - 1).coerceAtLeast(safeMinY)

        val minX = (prevCx - searchRadius).coerceIn(safeMinX, safeMaxX)
        val maxX = (prevCx + searchRadius).coerceIn(safeMinX, safeMaxX)
        val minY = (prevCy - searchRadius).coerceIn(safeMinY, safeMaxY)
        val maxY = (prevCy + searchRadius).coerceIn(safeMinY, safeMaxY)

        var bestSad = Long.MAX_VALUE
        var coarseX = prevCx.coerceIn(safeMinX, safeMaxX)
        var coarseY = prevCy.coerceIn(safeMinY, safeMaxY)

        var cy = minY
        while (cy <= maxY) {
            var cx = minX
            while (cx <= maxX) {
                val sad = computeSad(currLuma, width, cx, cy, patchRadius, templateLuma)
                if (sad < bestSad) {
                    bestSad = sad
                    coarseX = cx
                    coarseY = cy
                }
                cx += 2
            }
            cy += 2
        }

        var fineX = coarseX
        var fineY = coarseY
        for (ry in (coarseY - 1).coerceIn(safeMinY, safeMaxY)..(coarseY + 1).coerceIn(safeMinY, safeMaxY)) {
            for (rx in (coarseX - 1).coerceIn(safeMinX, safeMaxX)..(coarseX + 1).coerceIn(safeMinX, safeMaxX)) {
                val sad = computeSad(currLuma, width, rx, ry, patchRadius, templateLuma)
                if (sad < bestSad) {
                    bestSad = sad
                    fineX = rx
                    fineY = ry
                }
            }
        }
        return Triple(fineX, fineY, bestSad)
    }

    fun extractPatch(luma: IntArray, width: Int, cx: Int, cy: Int, radius: Int): IntArray {
        val size = radius * 2 + 1
        val patch = IntArray(size * size)
        var idx = 0
        for (dy in -radius..radius) {
            val row = (cy + dy) * width
            for (dx in -radius..radius) {
                patch[idx++] = luma[row + (cx + dx)]
            }
        }
        return patch
    }

    private fun computeSad(
        luma: IntArray,
        width: Int,
        cx: Int,
        cy: Int,
        radius: Int,
        template: IntArray
    ): Long {
        var sad = 0L
        var idx = 0
        for (dy in -radius..radius) {
            val row = (cy + dy) * width
            for (dx in -radius..radius) {
                sad += abs(luma[row + (cx + dx)] - template[idx++])
            }
        }
        return sad
    }
}

/**
 * GPU Auto Reframe + Tracked Object Mosaic Censor Shader.
 * Applies smooth subject-following pan/zoom for Auto Reframe AND optional tracked mosaic blur
 * when the user attaches a "Blur Censor" to an Object Track target!
 */
@UnstableApi
class AutoReframeAndTrackGlEffect(
    private val reframe: AutoReframeConfig,
    private val objectTrack: ObjectTrackConfig,
    private val clipSpeed: Float = 1.0f
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return AutoReframeAndTrackShaderProgram(reframe, objectTrack, clipSpeed, useHdr)
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        val hasMosaic = objectTrack.isActive && objectTrack.attachmentType == TrackedAttachmentType.MOSAIC_BLUR
        return !reframe.isActive && !hasMosaic
    }
}

@UnstableApi
private class AutoReframeAndTrackShaderProgram(
    private val reframe: AutoReframeConfig,
    private val objectTrack: ObjectTrackConfig,
    private val clipSpeed: Float,
    useHdr: Boolean
) : BaseGlShaderProgram(useHdr, 1) {

    private val glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)

    init {
        glProgram.setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
        )
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size = Size(inputWidth, inputHeight)

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val timeMs = ((presentationTimeUs / 1000L) / clipSpeed.coerceIn(0.25f, 4f)).toLong().coerceAtLeast(0L)
        val rfPt = if (reframe.isActive) {
            ObjectTrackerEngine.evaluateTrackAtMs(reframe.keyframes, timeMs)
        } else {
            ObjectTrackKeyframe(timeMs, 0f, 0f, 1f)
        }
        val hasMosaic = objectTrack.isActive && objectTrack.attachmentType == TrackedAttachmentType.MOSAIC_BLUR
        val trPt = if (hasMosaic) {
            ObjectTrackerEngine.evaluateTrackAtMs(objectTrack.keyframes, timeMs, objectTrack.anchorX, objectTrack.anchorY)
        } else {
            ObjectTrackKeyframe(timeMs, 0f, 0f, 1f)
        }

        glProgram.use()
        glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
        glProgram.setFloatUniform("uReframeEn", if (reframe.isActive) 1f else 0f)
        glProgram.setFloatsUniform("uReframeCenter", floatArrayOf(rfPt.x * 0.35f, -rfPt.y * 0.25f))
        glProgram.setFloatUniform("uReframeZoom", reframe.zoomPadding.coerceIn(1.02f, 1.85f))
        glProgram.setFloatUniform("uMosaicEn", if (hasMosaic) 1f else 0f)
        glProgram.setFloatsUniform("uMosaicCenter", floatArrayOf(trPt.x * 0.5f + 0.5f, 0.5f - trPt.y * 0.5f))
        glProgram.setFloatUniform("uMosaicRadius", (objectTrack.boxSize * 0.55f).coerceIn(0.05f, 0.35f))
        glProgram.bindAttributesAndUniforms()
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    override fun release() {
        super.release()
        glProgram.delete()
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vTexSamplingCoord = vec2(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform float uReframeEn;
            uniform vec2 uReframeCenter;
            uniform float uReframeZoom;
            uniform float uMosaicEn;
            uniform vec2 uMosaicCenter;
            uniform float uMosaicRadius;
            varying vec2 vTexSamplingCoord;

            void main() {
                vec2 uv = vTexSamplingCoord;
                if (uReframeEn > 0.5) {
                    vec2 centered = (uv - vec2(0.5)) / max(uReframeZoom, 1.0);
                    uv = clamp(centered + vec2(0.5) + uReframeCenter, 0.0, 1.0);
                }
                if (uMosaicEn > 0.5) {
                    float d = distance(uv, uMosaicCenter);
                    if (d < uMosaicRadius) {
                        vec2 cell = vec2(0.022, 0.022);
                        uv = floor(uv / cell) * cell + cell * 0.5;
                    }
                }
                gl_FragColor = texture2D(uTexSampler, uv);
            }
        """
    }
}

/**
 * Composition-level Adjustment Layer GPU Effect.
 * Applies global color grading, filter tone, exposure, contrast, saturation, warmth, and vignette
 * across all timeline clips underneath active [AdjustmentLayerClip] time ranges!
 */
@UnstableApi
class AdjustmentLayerGlEffect(
    private val layers: List<AdjustmentLayerClip>
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return AdjustmentLayerShaderProgram(layers, useHdr)
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean = layers.none { !it.isHidden }
}

@UnstableApi
private class AdjustmentLayerShaderProgram(
    private val layers: List<AdjustmentLayerClip>,
    useHdr: Boolean
) : BaseGlShaderProgram(useHdr, 1) {

    private val glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)

    init {
        glProgram.setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
        )
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size = Size(inputWidth, inputHeight)

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val timeMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
        val active = layers.filter { !it.isHidden && timeMs in it.startTimeMs..it.endTimeMs }

        var exposure = 0f
        var contrast = 0f
        var saturation = 0f
        var warmth = 0f
        var vignette = 0f
        var tintR = 1f
        var tintG = 1f
        var tintB = 1f

        active.forEach { layer ->
            val op = layer.opacity.coerceIn(0f, 1f)
            exposure += layer.exposure * op
            contrast += layer.contrast * op
            saturation += layer.saturation * op
            warmth += layer.warmth * op
            vignette = maxOf(vignette, layer.vignette * op)

            val fi = layer.filterIntensity.coerceIn(0f, 1f) * op
            when (layer.filterPreset) {
                ColorFilterPreset.ORIGINAL -> Unit
                ColorFilterPreset.CINEMATIC -> {
                    contrast += 0.22f * fi
                    warmth += 0.14f * fi
                    vignette = maxOf(vignette, 0.25f * fi)
                }
                ColorFilterPreset.TEAL_ORANGE -> {
                    contrast += 0.20f * fi
                    saturation += 0.18f * fi
                    tintR += 0.08f * fi
                    tintB += 0.06f * fi
                }
                ColorFilterPreset.NOIR -> {
                    saturation -= 0.95f * fi
                    contrast += 0.30f * fi
                }
                ColorFilterPreset.VINTAGE -> {
                    warmth += 0.28f * fi
                    saturation -= 0.22f * fi
                    vignette = maxOf(vignette, 0.32f * fi)
                }
                ColorFilterPreset.VIBRANT -> {
                    saturation += 0.42f * fi
                    contrast += 0.12f * fi
                }
                ColorFilterPreset.WARM_SUNSET -> {
                    warmth += 0.40f * fi
                    exposure += 0.06f * fi
                }
                ColorFilterPreset.CYBER_NEON -> {
                    tintR += 0.10f * fi
                    tintB += 0.18f * fi
                    saturation += 0.30f * fi
                }
                ColorFilterPreset.COOL_SLATE -> {
                    warmth -= 0.32f * fi
                    contrast += 0.14f * fi
                }
            }
        }

        glProgram.use()
        glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
        glProgram.setFloatUniform("uActive", if (active.isNotEmpty()) 1f else 0f)
        glProgram.setFloatsUniform(
            "uGrade",
            floatArrayOf(
                exposure.coerceIn(-0.8f, 0.8f),
                contrast.coerceIn(-0.6f, 0.8f),
                saturation.coerceIn(-1f, 1f),
                warmth.coerceIn(-0.8f, 0.8f)
            )
        )
        glProgram.setFloatsUniform("uTintVig", floatArrayOf(tintR, tintG, tintB, vignette.coerceIn(0f, 0.9f)))
        glProgram.bindAttributesAndUniforms()
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    override fun release() {
        super.release()
        glProgram.delete()
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vTexSamplingCoord = vec2(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform float uActive;
            uniform vec4 uGrade;
            uniform vec4 uTintVig;
            varying vec2 vTexSamplingCoord;

            void main() {
                vec4 src = texture2D(uTexSampler, vTexSamplingCoord);
                if (uActive < 0.5) {
                    gl_FragColor = src;
                    return;
                }
                vec3 c = src.rgb;
                c *= pow(2.0, uGrade.x);
                c = (c - 0.5) * (1.0 + uGrade.y) + 0.5;
                float luma = dot(c, vec3(0.299, 0.587, 0.114));
                c = mix(vec3(luma), c, 1.0 + uGrade.z);
                c.r += uGrade.w * 0.14;
                c.b -= uGrade.w * 0.14;
                c *= uTintVig.rgb;
                float d = distance(vTexSamplingCoord, vec2(0.5));
                float vig = 1.0 - smoothstep(0.32, 0.86, d) * uTintVig.a;
                gl_FragColor = vec4(clamp(c * vig, 0.0, 1.0), src.a);
            }
        """
    }
}
