package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.opengl.GLES20
import android.opengl.GLUtils
import android.util.LruCache
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.model.ClipSegment
import com.example.model.TransitionConfig
import com.example.model.TransitionEasing
import com.example.model.TransitionPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.pow

/**
 * Pure Kotlin timing specification for a clip's incoming and outgoing transition windows
 * in item-local presentation microseconds, including customizable easing, intensity, and softness.
 */
data class ClipTransitionWindowUs(
    val itemDurationUs: Long,
    val incomingPreset: TransitionPreset = TransitionPreset.NONE,
    val incomingHalfDurationUs: Long = 0L,
    val incomingEasing: TransitionEasing = TransitionEasing.SMOOTH,
    val incomingIntensity: Float = 1.0f,
    val incomingEdgeSoftness: Float = 0.06f,
    val outgoingPreset: TransitionPreset = TransitionPreset.NONE,
    val outgoingHalfDurationUs: Long = 0L,
    val outgoingEasing: TransitionEasing = TransitionEasing.SMOOTH,
    val outgoingIntensity: Float = 1.0f,
    val outgoingEdgeSoftness: Float = 0.06f
) {
    val hasAnyTransition: Boolean
        get() = (incomingPreset != TransitionPreset.NONE && incomingHalfDurationUs > 0L) ||
            (outgoingPreset != TransitionPreset.NONE && outgoingHalfDurationUs > 0L)
}

data class TransitionFrameState(
    val preset: TransitionPreset,
    val progress: Float,
    val isIncoming: Boolean,
    val easedProgress: Float = progress,
    val easing: TransitionEasing = TransitionEasing.SMOOTH,
    val intensity: Float = 1.0f,
    val edgeSoftness: Float = 0.06f
)

/**
 * Pure JVM-testable timing & easing calculations for customizable boundary transitions
 * across adjacent timeline clips.
 */
object TransitionTimingMath {

    fun applyEasing(linearProgress: Float, easing: TransitionEasing): Float {
        val x = linearProgress.coerceIn(0f, 1f)
        return when (easing) {
            TransitionEasing.LINEAR -> x
            TransitionEasing.SMOOTH -> x * x * (3f - 2f * x)
            TransitionEasing.EASE_IN -> x * x * x
            TransitionEasing.EASE_OUT -> 1f - (1f - x).pow(3)
            TransitionEasing.PUNCH -> {
                // Fast exponential punch towards the cut boundary
                if (x < 0.5f) {
                    4f * x * x * x
                } else {
                    1f - ((-2f * x + 2f).pow(3) / 2f)
                }
            }
        }.coerceIn(0f, 1f)
    }

    fun computeItemDurationUs(clip: ClipSegment): Long {
        val ms = if (clip.isImage) {
            clip.editedDurationMs.coerceAtLeast(500L)
        } else {
            (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(300L)
        }
        return ms * 1_000L
    }

    fun computeClipTransitionWindow(
        clip: ClipSegment,
        incomingConfig: TransitionConfig?,
        outgoingConfig: TransitionConfig?
    ): ClipTransitionWindowUs {
        val itemDurUs = computeItemDurationUs(clip)
        // Cap each half-transition at 45% of clip length so head and tail never collide
        val maxHalfUs = (itemDurUs * 0.45).toLong().coerceAtLeast(0L)
        val speedScale = if (clip.isImage) 1.0f else clip.speed.coerceIn(0.25f, 4.0f)

        val inPreset = incomingConfig?.takeIf { it.isActive }?.preset ?: TransitionPreset.NONE
        val inHalfUs = if (inPreset != TransitionPreset.NONE && incomingConfig != null) {
            ((incomingConfig.durationMs * 500L) * speedScale).toLong().coerceIn(0L, maxHalfUs)
        } else 0L

        val outPreset = outgoingConfig?.takeIf { it.isActive }?.preset ?: TransitionPreset.NONE
        val outHalfUs = if (outPreset != TransitionPreset.NONE && outgoingConfig != null) {
            ((outgoingConfig.durationMs * 500L) * speedScale).toLong().coerceIn(0L, maxHalfUs)
        } else 0L

        return ClipTransitionWindowUs(
            itemDurationUs = itemDurUs,
            incomingPreset = inPreset,
            incomingHalfDurationUs = inHalfUs,
            incomingEasing = incomingConfig?.easing ?: TransitionEasing.SMOOTH,
            incomingIntensity = (incomingConfig?.intensity ?: 1.0f).coerceIn(0.25f, 1.50f),
            incomingEdgeSoftness = (incomingConfig?.edgeSoftness ?: 0.06f).coerceIn(0.01f, 0.22f),
            outgoingPreset = outPreset,
            outgoingHalfDurationUs = outHalfUs,
            outgoingEasing = outgoingConfig?.easing ?: TransitionEasing.SMOOTH,
            outgoingIntensity = (outgoingConfig?.intensity ?: 1.0f).coerceIn(0.25f, 1.50f),
            outgoingEdgeSoftness = (outgoingConfig?.edgeSoftness ?: 0.06f).coerceIn(0.01f, 0.22f)
        )
    }

    /**
     * Computes the active transition preset, linear progress, eased progress, intensity,
     * and edge softness (0f = normal frame, 1f = peak transition right at the clip boundary seam).
     */
    fun evaluateFrame(
        window: ClipTransitionWindowUs,
        presentationTimeUs: Long
    ): TransitionFrameState {
        val pts = presentationTimeUs.coerceIn(0L, window.itemDurationUs)

        // Incoming half at head of clip: progress ramps 1.0 -> 0.0 over [0 .. incomingHalfDurationUs]
        if (window.incomingPreset != TransitionPreset.NONE &&
            window.incomingHalfDurationUs > 0L &&
            pts < window.incomingHalfDurationUs
        ) {
            val linear = (1f - (pts.toFloat() / window.incomingHalfDurationUs.toFloat())).coerceIn(0f, 1f)
            val eased = applyEasing(linear, window.incomingEasing)
            return TransitionFrameState(
                preset = window.incomingPreset,
                progress = linear,
                isIncoming = true,
                easedProgress = eased,
                easing = window.incomingEasing,
                intensity = window.incomingIntensity,
                edgeSoftness = window.incomingEdgeSoftness
            )
        }

        // Outgoing half at tail of clip: progress ramps 0.0 -> 1.0 over [dur - outHalf .. dur]
        if (window.outgoingPreset != TransitionPreset.NONE &&
            window.outgoingHalfDurationUs > 0L
        ) {
            val outStart = (window.itemDurationUs - window.outgoingHalfDurationUs).coerceAtLeast(0L)
            if (pts > outStart) {
                val linear = ((pts - outStart).toFloat() / window.outgoingHalfDurationUs.toFloat()).coerceIn(0f, 1f)
                val eased = applyEasing(linear, window.outgoingEasing)
                return TransitionFrameState(
                    preset = window.outgoingPreset,
                    progress = linear,
                    isIncoming = false,
                    easedProgress = eased,
                    easing = window.outgoingEasing,
                    intensity = window.outgoingIntensity,
                    edgeSoftness = window.outgoingEdgeSoftness
                )
            }
        }

        return TransitionFrameState(
            preset = TransitionPreset.NONE,
            progress = 0f,
            isIncoming = false,
            easedProgress = 0f
        )
    }

    /**
     * Maps half-clip progress (`0..1` towards seam) into continuous full-cut progress (`0.0 -> 1.0`)
     * so Clip A outgoing spans `[0.0 .. 0.5]` and Clip B incoming spans `[0.5 .. 1.0]`.
     */
    fun computeCutProgress(frameState: TransitionFrameState): Float {
        if (frameState.preset == TransitionPreset.NONE) return 0f
        val e = frameState.easedProgress.coerceIn(0f, 1f)
        return if (frameState.isIncoming) {
            (1f - e * 0.5f).coerceIn(0.5f, 1f)
        } else {
            (e * 0.5f).coerceIn(0f, 0.5f)
        }
    }

    /**
     * Maps current transition progress to the forward-advancing partner frame index
     * so adjacent clips animate smoothly during crossfade/slide/zoom transitions.
     * Pure JVM-testable.
     */
    fun selectPartnerFrameIndex(progress: Float, isIncoming: Boolean, frameCount: Int): Int {
        if (frameCount <= 1) return 0
        val p = progress.coerceIn(0f, 1f)
        val forwardNorm = if (isIncoming) (1f - p) else p
        return (forwardNorm * (frameCount - 1)).toInt().coerceIn(0, frameCount - 1)
    }
}

/**
 * Thread-safe LRU cache holding crisp boundary frames (640px max edge) for active transition
 * junctions so crossfades, wipes, and zoom cuts blend directly between outgoing and incoming clips
 * instead of dipping to a blank background. Falls back immediately to clip thumbnails with zero UI hitch.
 */
object TransitionBoundaryFrameCache {
    private const val SEQUENCE_FRAME_COUNT = 6
    private const val SEQUENCE_SPAN_MS = 540L
    private val cache = object : LruCache<String, Bitmap>(24) {}
    private val seqCache = object : LruCache<String, List<Bitmap>>(16) {}

    private fun cacheKey(clip: ClipSegment, isTail: Boolean): String {
        val posMs = if (isTail) clip.trimEndMs else clip.trimStartMs
        return "${clip.playbackUriString}|$posMs|${if (isTail) "tail" else "head"}"
    }

    fun getBoundaryBitmap(clip: ClipSegment?, isTail: Boolean): Bitmap? {
        if (clip == null) return null
        val key = cacheKey(clip, isTail)
        synchronized(cache) {
            cache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        }
        return if (isTail) clip.thumbnails.lastOrNull() else clip.thumbnails.firstOrNull()
    }

    fun getBoundarySequence(clip: ClipSegment?, isTail: Boolean): List<Bitmap> {
        if (clip == null) return emptyList()
        val key = cacheKey(clip, isTail)
        synchronized(seqCache) {
            val cached = seqCache.get(key)?.filter { !it.isRecycled }.orEmpty()
            if (cached.isNotEmpty()) return cached
        }
        return getBoundaryBitmap(clip, isTail)?.let { listOf(it) } ?: emptyList()
    }

    fun trimMemory(aggressive: Boolean) {
        synchronized(seqCache) {
            if (aggressive) {
                seqCache.evictAll()
            } else {
                seqCache.trimToSize((seqCache.maxSize() / 2).coerceAtLeast(4))
            }
        }
        synchronized(cache) {
            if (aggressive) {
                cache.evictAll()
            } else {
                cache.trimToSize((cache.maxSize() / 2).coerceAtLeast(6))
            }
        }
    }

    suspend fun warmForClips(context: Context, clips: List<ClipSegment>) = withContext(Dispatchers.IO) {
        for (i in 0 until clips.lastIndex) {
            val outgoing = clips[i]
            val incoming = clips[i + 1]
            if (!outgoing.transitionOut.isActive) continue
            ensureCached(context, outgoing, isTail = true)
            ensureCached(context, incoming, isTail = false)
            ensureSequenceCached(context, outgoing, isTail = true)
            ensureSequenceCached(context, incoming, isTail = false)
        }
    }

    private fun ensureCached(context: Context, clip: ClipSegment, isTail: Boolean) {
        val key = cacheKey(clip, isTail)
        synchronized(cache) {
            if (cache.get(key)?.isRecycled == false) return
        }
        val bmp = extractBoundaryBitmap(context, clip, isTail) ?: return
        synchronized(cache) {
            cache.put(key, bmp)
        }
    }

    private fun ensureSequenceCached(context: Context, clip: ClipSegment, isTail: Boolean) {
        if (clip.isImage) return
        val key = cacheKey(clip, isTail)
        synchronized(seqCache) {
            val existing = seqCache.get(key)
            if (existing != null && existing.size >= 2 && existing.all { !it.isRecycled }) return
        }
        val frames = extractBoundarySequence(context, clip, isTail)
        if (frames.isNotEmpty()) {
            synchronized(seqCache) {
                seqCache.put(key, frames)
            }
        }
    }

    private fun extractBoundarySequence(context: Context, clip: ClipSegment, isTail: Boolean): List<Bitmap> {
        val uri = runCatching { Uri.parse(clip.playbackUriString) }.getOrNull() ?: return emptyList()
        val retriever = MediaMetadataRetriever()
        val out = mutableListOf<Bitmap>()
        try {
            val seqPath = uri.path
            if (uri.scheme == "file" && !seqPath.isNullOrEmpty() && File(seqPath).exists()) {
                retriever.setDataSource(seqPath)
            } else {
                retriever.setDataSource(context, uri)
            }
            val clipStart = clip.trimStartMs.coerceAtLeast(0L)
            val clipEnd = clip.trimEndMs.coerceAtLeast(clipStart + 300L)
            val windowStart = if (isTail) {
                (clipEnd - SEQUENCE_SPAN_MS).coerceAtLeast(clipStart)
            } else {
                clipStart
            }
            val windowEnd = if (isTail) {
                (clipEnd - 40L).coerceAtLeast(windowStart)
            } else {
                (clipStart + SEQUENCE_SPAN_MS).coerceAtMost(clipEnd)
            }
            val span = (windowEnd - windowStart).coerceAtLeast(0L)
            for (i in 0 until SEQUENCE_FRAME_COUNT) {
                val frac = i.toFloat() / (SEQUENCE_FRAME_COUNT - 1).toFloat()
                val tMs = windowStart + (span * frac).toLong()
                val frame = retriever.getFrameAtTime(
                    tMs * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST
                ) ?: retriever.getFrameAtTime(tMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    out.add(scaleDownMaxEdge(frame, maxEdge = 480))
                }
            }
        } catch (_: Throwable) {
            // Fallback gracefully to single boundary frame
        } finally {
            runCatching { retriever.release() }
        }
        return out
    }

    private fun extractBoundaryBitmap(context: Context, clip: ClipSegment, isTail: Boolean): Bitmap? {
        val uri = runCatching { Uri.parse(clip.playbackUriString) }.getOrNull() ?: return null
        if (clip.isImage) {
            return runCatching {
                val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }
                val imgPath = uri.path
                val raw = if (uri.scheme == "file" && !imgPath.isNullOrEmpty()) {
                    android.graphics.BitmapFactory.decodeFile(imgPath, opts)
                } else {
                    context.contentResolver.openInputStream(uri)?.use {
                        android.graphics.BitmapFactory.decodeStream(it, null, opts)
                    }
                } ?: return@runCatching null
                scaleDownMaxEdge(raw, maxEdge = 640)
            }.getOrNull()
        }

        val retriever = MediaMetadataRetriever()
        return try {
            val vidPath = uri.path
            if (uri.scheme == "file" && !vidPath.isNullOrEmpty() && File(vidPath).exists()) {
                retriever.setDataSource(vidPath)
            } else {
                retriever.setDataSource(context, uri)
            }
            val targetMs = if (isTail) {
                (clip.trimEndMs - 120L).coerceAtLeast(clip.trimStartMs)
            } else {
                clip.trimStartMs.coerceAtLeast(0L)
            }
            val frame = retriever.getFrameAtTime(
                targetMs * 1000L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            ) ?: return null
            scaleDownMaxEdge(frame, maxEdge = 640)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun scaleDownMaxEdge(src: Bitmap, maxEdge: Int): Bitmap {
        val w = src.width.coerceAtLeast(1)
        val h = src.height.coerceAtLeast(1)
        val maxDim = maxOf(w, h)
        if (maxDim <= maxEdge) return src
        val ratio = maxEdge.toFloat() / maxDim.toFloat()
        val dstW = (w * ratio).toInt().coerceAtLeast(64)
        val dstH = (h * ratio).toInt().coerceAtLeast(64)
        val scaled = Bitmap.createScaledBitmap(src, dstW, dstH, true)
        if (scaled != src) src.recycle()
        return scaled
    }
}

@UnstableApi
class TransitionGlEffect(
    private val window: ClipTransitionWindowUs,
    private val incomingPartnerBitmap: Bitmap? = null,
    private val outgoingPartnerBitmap: Bitmap? = null,
    private val incomingPartnerFrames: List<Bitmap> = emptyList(),
    private val outgoingPartnerFrames: List<Bitmap> = emptyList()
) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return TransitionShaderProgram(
            useHdr = useHdr,
            window = window,
            incomingPartnerBitmap = incomingPartnerBitmap,
            outgoingPartnerBitmap = outgoingPartnerBitmap,
            incomingPartnerFrames = incomingPartnerFrames,
            outgoingPartnerFrames = outgoingPartnerFrames
        )
    }
}

@UnstableApi
private class TransitionShaderProgram(
    useHdr: Boolean,
    private val window: ClipTransitionWindowUs,
    private val incomingPartnerBitmap: Bitmap?,
    private val outgoingPartnerBitmap: Bitmap?,
    private val incomingPartnerFrames: List<Bitmap>,
    private val outgoingPartnerFrames: List<Bitmap>
) : BaseGlShaderProgram(useHdr, 1) {

    private var inPartnerTexIds: List<Int> = emptyList()
    private var outPartnerTexIds: List<Int> = emptyList()
    private var fallbackPartnerTexId: Int = 0

    private val glProgram = GlProgram(TRANSITION_VERTEX_SHADER, TRANSITION_FRAGMENT_SHADER).apply {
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

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        if (inPartnerTexIds.isEmpty()) {
            val sources = incomingPartnerFrames.filter { !it.isRecycled }.ifEmpty {
                listOfNotNull(incomingPartnerBitmap?.takeIf { !it.isRecycled })
            }
            inPartnerTexIds = sources.map { uploadBitmapTexture(it) }.filter { it != 0 }
        }
        if (outPartnerTexIds.isEmpty()) {
            val sources = outgoingPartnerFrames.filter { !it.isRecycled }.ifEmpty {
                listOfNotNull(outgoingPartnerBitmap?.takeIf { !it.isRecycled })
            }
            outPartnerTexIds = sources.map { uploadBitmapTexture(it) }.filter { it != 0 }
        }
        if (fallbackPartnerTexId == 0) {
            val tiny = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888).apply {
                eraseColor(android.graphics.Color.rgb(6, 9, 14))
            }
            fallbackPartnerTexId = uploadBitmapTexture(tiny)
            tiny.recycle()
        }
        return Size(inputWidth, inputHeight)
    }

    private fun uploadBitmapTexture(bitmap: Bitmap): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val texId = ids[0]
        if (texId == 0) return 0
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        return texId
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val frameState = TransitionTimingMath.evaluateFrame(window, presentationTimeUs)
        val texList = if (frameState.isIncoming) inPartnerTexIds else outPartnerTexIds
        val partnerTex = if (texList.isNotEmpty()) {
            val idx = TransitionTimingMath.selectPartnerFrameIndex(
                progress = frameState.progress,
                isIncoming = frameState.isIncoming,
                frameCount = texList.size
            )
            texList[idx]
        } else 0
        val hasPartner = if (partnerTex != 0) 1 else 0
        val cutProgress = TransitionTimingMath.computeCutProgress(frameState)

        glProgram.use()
        glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
        glProgram.setSamplerTexIdUniform(
            "uPartnerTex",
            if (partnerTex != 0) partnerTex else fallbackPartnerTexId,
            1
        )
        glProgram.setIntUniform("uHasPartner", hasPartner)
        glProgram.setIntUniform("uMode", frameState.preset.shaderModeId)
        glProgram.setFloatUniform("uProgress", frameState.easedProgress)
        glProgram.setFloatUniform("uCutProgress", cutProgress)
        glProgram.setIntUniform("uIsIncoming", if (frameState.isIncoming) 1 else 0)
        glProgram.setFloatUniform("uIntensity", frameState.intensity)
        glProgram.setFloatUniform("uSoftness", frameState.edgeSoftness)
        glProgram.bindAttributesAndUniforms()
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    override fun release() {
        val toDelete = (inPartnerTexIds + outPartnerTexIds + fallbackPartnerTexId).filter { it != 0 }
        if (toDelete.isNotEmpty()) {
            GLES20.glDeleteTextures(toDelete.size, toDelete.toIntArray(), 0)
        }
        inPartnerTexIds = emptyList()
        outPartnerTexIds = emptyList()
        fallbackPartnerTexId = 0
        runCatching { super.release() }
        glProgram.deleteSafely()
    }
}

private const val TRANSITION_VERTEX_SHADER = """
    attribute vec4 aFramePosition;
    attribute vec4 aTexSamplingCoord;
    varying vec2 vTexSamplingCoord;
    void main() {
      gl_Position = aFramePosition;
      vTexSamplingCoord = aTexSamplingCoord.xy;
    }
"""

private const val TRANSITION_FRAGMENT_SHADER = """
    precision mediump float;
    uniform sampler2D uTexSampler;
    uniform sampler2D uPartnerTex;
    uniform int uHasPartner;
    uniform int uMode;
    uniform float uProgress;
    uniform float uCutProgress;
    uniform int uIsIncoming;
    uniform float uIntensity;
    uniform float uSoftness;
    varying vec2 vTexSamplingCoord;

    float rand(vec2 co) {
      return fract(sin(dot(co.xy, vec2(12.9898, 78.233))) * 43758.5453);
    }

    vec4 sampleLive(vec2 uv) {
      if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) {
        return vec4(0.02, 0.03, 0.05, 1.0);
      }
      return texture2D(uTexSampler, uv);
    }

    vec4 samplePartner(vec2 uv) {
      if (uHasPartner == 0) {
        return vec4(0.02, 0.03, 0.05, 1.0);
      }
      vec2 clamped = clamp(uv, 0.0, 1.0);
      return texture2D(uPartnerTex, vec2(clamped.x, 1.0 - clamped.y));
    }

    vec4 sampleClipA(vec2 uv) {
      if (uIsIncoming == 0) {
        return sampleLive(uv);
      }
      return samplePartner(uv);
    }

    vec4 sampleClipB(vec2 uv) {
      if (uIsIncoming == 0) {
        return samplePartner(uv);
      }
      return sampleLive(uv);
    }

    void main() {
      vec2 uv = vTexSamplingCoord;
      vec4 src = texture2D(uTexSampler, uv);

      if (uMode == 0 || uProgress <= 0.001) {
        gl_FragColor = src;
        return;
      }

      float e = clamp(uProgress, 0.0, 1.0);
      float t = clamp(uCutProgress, 0.0, 1.0);
      float k = clamp(uIntensity, 0.25, 1.50);
      float soft = clamp(uSoftness, 0.01, 0.22);

      if (uMode == 1) {
        // Fade Black (dip cleanly to black at the seam)
        gl_FragColor = vec4(src.rgb * (1.0 - e), src.a);
      } else if (uMode == 2) {
        // Flash White (bright flash peak right across the seam)
        gl_FragColor = vec4(mix(src.rgb, vec3(1.0), clamp(e * k, 0.0, 1.0)), src.a);
      } else if (uMode == 3) {
        // Soft Filmic Dissolve directly from Clip A -> Clip B
        float d = 0.008 * sin(t * 3.1415926) * k;
        vec3 colA = (
          sampleClipA(uv + vec2(d, d)).rgb +
          sampleClipA(uv - vec2(d, d)).rgb +
          sampleClipA(uv).rgb
        ) / 3.0;
        vec3 colB = (
          sampleClipB(uv + vec2(-d, d)).rgb +
          sampleClipB(uv + vec2(d, -d)).rgb +
          sampleClipB(uv).rgb
        ) / 3.0;
        float grain = (rand(uv * 280.0 + vec2(t * 17.0, t * 31.0)) - 0.5) * 0.04 * sin(t * 3.1415926) * k;
        gl_FragColor = vec4(clamp(mix(colA, colB, t) + grain, 0.0, 1.0), src.a);
      } else if (uMode == 4) {
        // Slide Left (Clip A slides left, Clip B enters from right with soft motion seam)
        float seam = 1.0 - t;
        float distSeam = abs(uv.x - seam);
        float shadow = 1.0 - 0.28 * k * sin(t * 3.1415926) * (1.0 - smoothstep(0.0, 0.045, distSeam));
        vec4 c = (uv.x < seam)
          ? sampleClipA(vec2(uv.x + t, uv.y))
          : sampleClipB(vec2(uv.x - (1.0 - t), uv.y));
        gl_FragColor = vec4(c.rgb * shadow, src.a);
      } else if (uMode == 5) {
        // Slide Right (Clip A slides right, Clip B enters from left with soft motion seam)
        float seam = t;
        float distSeam = abs(uv.x - seam);
        float shadow = 1.0 - 0.28 * k * sin(t * 3.1415926) * (1.0 - smoothstep(0.0, 0.045, distSeam));
        vec4 c = (uv.x > seam)
          ? sampleClipA(vec2(uv.x - t, uv.y))
          : sampleClipB(vec2(uv.x + (1.0 - t), uv.y));
        gl_FragColor = vec4(c.rgb * shadow, src.a);
      } else if (uMode == 6) {
        // Slide Up (Clip A pushes up, Clip B rises from bottom with soft motion seam)
        float seam = t;
        float distSeam = abs(uv.y - seam);
        float shadow = 1.0 - 0.28 * k * sin(t * 3.1415926) * (1.0 - smoothstep(0.0, 0.045, distSeam));
        vec4 c = (uv.y > seam)
          ? sampleClipA(vec2(uv.x, uv.y - t))
          : sampleClipB(vec2(uv.x, uv.y + (1.0 - t)));
        gl_FragColor = vec4(c.rgb * shadow, src.a);
      } else if (uMode == 7) {
        // Slide Down (Clip A pushes down, Clip B drops from top with soft motion seam)
        float seam = 1.0 - t;
        float distSeam = abs(uv.y - seam);
        float shadow = 1.0 - 0.28 * k * sin(t * 3.1415926) * (1.0 - smoothstep(0.0, 0.045, distSeam));
        vec4 c = (uv.y < seam)
          ? sampleClipA(vec2(uv.x, uv.y + t))
          : sampleClipB(vec2(uv.x, uv.y - (1.0 - t)));
        gl_FragColor = vec4(c.rgb * shadow, src.a);
      } else if (uMode == 8) {
        // Linear Wipe Left (Clip B wipes in from right to left over Clip A)
        float edge = 1.0 - t;
        float revealB = smoothstep(edge - soft, edge + soft, uv.x);
        vec3 col = mix(sampleClipA(uv).rgb, sampleClipB(uv).rgb, revealB);
        gl_FragColor = vec4(col, src.a);
      } else if (uMode == 9) {
        // Circle Iris Reveal (Clip B expands radially from center over Clip A)
        float radius = t * 0.78;
        float dist = distance(uv, vec2(0.5, 0.5));
        float revealB = 1.0 - smoothstep(radius - soft, radius + soft, dist);
        vec3 col = mix(sampleClipA(uv).rgb, sampleClipB(uv).rgb, revealB);
        gl_FragColor = vec4(col, src.a);
      } else if (uMode == 10) {
        // Zoom In Cut (Clip A zooms into lens while seamlessly morphing into Clip B settling from wide)
        float scaleA = mix(1.0, 1.0 + 0.85 * k, t);
        float scaleB = mix(1.0 + 0.48 * k, 1.0, t);
        vec2 uvA = (uv - vec2(0.5)) / scaleA + vec2(0.5);
        vec2 uvB = (uv - vec2(0.5)) / scaleB + vec2(0.5);
        vec3 colA = sampleClipA(clamp(uvA, 0.0, 1.0)).rgb;
        vec3 colB = sampleClipB(clamp(uvB, 0.0, 1.0)).rgb;
        float crossMix = smoothstep(0.15, 0.85, t);
        gl_FragColor = vec4(mix(colA, colB, crossMix), src.a);
      } else if (uMode == 11) {
        // RGB Glitch Cut
        float band = floor(uv.y * 24.0);
        float pulse = sin(t * 3.1415926);
        float tear = (rand(vec2(band, floor(t * 24.0))) - 0.5) * 0.14 * pulse * k;
        float shift = 0.04 * pulse * k;
        vec4 baseA = sampleClipA(uv);
        vec4 baseB = sampleClipB(uv);
        vec3 mixed = mix(baseA.rgb, baseB.rgb, smoothstep(0.35, 0.65, t));
        float r = mix(sampleClipA(vec2(clamp(uv.x + tear + shift, 0.0, 1.0), uv.y)).r, sampleClipB(vec2(clamp(uv.x + tear + shift, 0.0, 1.0), uv.y)).r, t);
        float b = mix(sampleClipA(vec2(clamp(uv.x + tear - shift, 0.0, 1.0), uv.y)).b, sampleClipB(vec2(clamp(uv.x + tear - shift, 0.0, 1.0), uv.y)).b, t);
        gl_FragColor = vec4(vec3(r, mixed.g, b), src.a);
      } else if (uMode == 12) {
        // Cross-Fade (silky perceptual Clip A -> Clip B crossfade shaped by intensity)
        vec3 colA = sampleClipA(uv).rgb;
        vec3 colB = sampleClipB(uv).rgb;
        float mixT = clamp(t, 0.0, 1.0);
        float gamma = mix(1.0, 1.45, clamp(k - 0.4, 0.0, 1.1) / 1.1);
        vec3 blended = pow(mix(pow(max(colA, vec3(0.0)), vec3(gamma)), pow(max(colB, vec3(0.0)), vec3(gamma)), mixT), vec3(1.0 / gamma));
        gl_FragColor = vec4(clamp(blended, 0.0, 1.0), src.a);
      } else if (uMode == 13) {
        // Linear Wipe Right (Clip B wipes in from left to right over Clip A)
        float revealB = 1.0 - smoothstep(t - soft, t + soft, uv.x);
        vec3 col = mix(sampleClipA(uv).rgb, sampleClipB(uv).rgb, revealB);
        gl_FragColor = vec4(col, src.a);
      } else if (uMode == 14) {
        // Linear Wipe Up (Clip B wipes in from bottom to top in GL UV space where y=0 is bottom)
        float revealB = 1.0 - smoothstep(t - soft, t + soft, uv.y);
        vec3 col = mix(sampleClipA(uv).rgb, sampleClipB(uv).rgb, revealB);
        gl_FragColor = vec4(col, src.a);
      } else if (uMode == 15) {
        // Linear Wipe Down (Clip B wipes in from top to bottom)
        float edge = 1.0 - t;
        float revealB = smoothstep(edge - soft, edge + soft, uv.y);
        vec3 col = mix(sampleClipA(uv).rgb, sampleClipB(uv).rgb, revealB);
        gl_FragColor = vec4(col, src.a);
      } else if (uMode == 16) {
        // Zoom Out (Clip A pulls back while blending into Clip B pulling into place)
        float scaleA = mix(1.0, max(0.45, 1.0 - 0.42 * k), t);
        float scaleB = mix(max(0.55, 1.0 - 0.35 * k), 1.0, t);
        vec2 uvA = (uv - vec2(0.5)) / scaleA + vec2(0.5);
        vec2 uvB = (uv - vec2(0.5)) / scaleB + vec2(0.5);
        vec3 colA = sampleClipA(clamp(uvA, 0.0, 1.0)).rgb;
        vec3 colB = sampleClipB(clamp(uvB, 0.0, 1.0)).rgb;
        float crossMix = smoothstep(0.15, 0.85, t);
        gl_FragColor = vec4(mix(colA, colB, crossMix), src.a);
      } else if (uMode == 17) {
        // 3D Cube Spin (horizontal foreshortened perspective squeeze A -> B)
        float fovA = max(1.0 - t * 0.72, 0.14);
        float fovB = max(0.28 + t * 0.72, 0.14);
        vec4 cA = sampleClipA(vec2((uv.x - 0.5) / fovA + 0.5 + t * 0.35, uv.y));
        vec4 cB = sampleClipB(vec2((uv.x - 0.5) / fovB + 0.5 - (1.0 - t) * 0.35, uv.y));
        gl_FragColor = vec4(mix(cA.rgb, cB.rgb, smoothstep(0.25, 0.75, t)), src.a);
      } else if (uMode == 18) {
        // 3D Page Flip
        float curl = 1.0 - t;
        float shadowBand = exp(-abs(uv.x - curl) * 18.0) * 0.45 * sin(t * 3.1415926);
        vec3 baseCol = (uv.x < curl) ? sampleClipA(uv).rgb : sampleClipB(uv).rgb;
        gl_FragColor = vec4(max(baseCol - shadowBand, 0.0), src.a);
      } else if (uMode == 19) {
        // Swirl Spin Vortex
        vec2 d = uv - vec2(0.5);
        float r = length(d);
        float pulse = sin(t * 3.1415926);
        float ang = pulse * 3.6 * k * smoothstep(0.85, 0.0, r);
        float cs = cos(ang);
        float sn = sin(ang);
        vec2 rotUv = clamp(vec2(d.x * cs - d.y * sn, d.x * sn + d.y * cs) + 0.5, 0.0, 1.0);
        vec3 col = mix(sampleClipA(rotUv).rgb, sampleClipB(rotUv).rgb, t);
        gl_FragColor = vec4(col, src.a);
      } else if (uMode == 20) {
        // Whip Pan Directional Blur
        float pulse = sin(t * 3.1415926);
        float shift = t * 0.24 * k;
        vec3 accA = vec3(0.0);
        vec3 accB = vec3(0.0);
        for (int s = 0; s < 4; s++) {
          float f = (float(s) - 1.5) * 0.018 * pulse * k;
          accA += sampleClipA(clamp(vec2(uv.x + shift + f, uv.y), 0.0, 1.0)).rgb;
          accB += sampleClipB(clamp(vec2(uv.x - (0.24 * k - shift) + f, uv.y), 0.0, 1.0)).rgb;
        }
        gl_FragColor = vec4(mix(accA * 0.25, accB * 0.25, t), src.a);
      } else if (uMode == 21) {
        // Luma Matte Fade
        vec3 colA = sampleClipA(uv).rgb;
        vec3 colB = sampleClipB(uv).rgb;
        float luma = dot(colA, vec3(0.299, 0.587, 0.114));
        float revealB = 1.0 - smoothstep(t - soft, t + soft, luma);
        gl_FragColor = vec4(mix(colA, colB, revealB), src.a);
      } else if (uMode == 22) {
        // Organic Ink Bleed
        float n = sin(uv.x * 16.0) * cos(uv.y * 16.0) * 0.08 + (rand(floor(uv * 32.0)) - 0.5) * 0.05;
        float dist = length(uv - vec2(0.5)) + n * k;
        float revealB = 1.0 - smoothstep(t * 0.85 - soft, t * 0.85 + soft, dist);
        gl_FragColor = vec4(mix(sampleClipA(uv).rgb, sampleClipB(uv).rgb, revealB), src.a);
      } else if (uMode == 23) {
        // Anamorphic Light Leak Burn
        float pulse = sin(t * 3.1415926);
        float beam = exp(-abs(uv.x - (1.0 - t)) * 4.5) * (0.6 + 0.4 * sin(uv.y * 5.0));
        vec3 warm = vec3(1.0, 0.58, 0.18) * beam * pulse * k * 1.2;
        vec3 base = mix(sampleClipA(uv).rgb, sampleClipB(uv).rgb, t);
        gl_FragColor = vec4(clamp(base + warm, 0.0, 1.0), src.a);
      } else if (uMode == 24) {
        // 35mm Vertical Film Roll
        float travel = fract(uv.y + t);
        vec3 col = mix(sampleClipA(vec2(uv.x, travel)).rgb, sampleClipB(vec2(uv.x, travel)).rgb, t);
        gl_FragColor = vec4(col, src.a);
      } else if (uMode == 25) {
        // Heart Iris Wipe
        vec2 p = (uv - vec2(0.5, 0.46)) * 2.6;
        p.y = -p.y;
        float hEq = pow(p.x * p.x + p.y * p.y - 1.0, 3.0) - p.x * p.x * p.y * p.y * p.y;
        float thresh = t * 2.2 - 0.25;
        float revealB = 1.0 - smoothstep(thresh - soft * 3.0, thresh + soft * 3.0, hEq);
        gl_FragColor = vec4(mix(sampleClipA(uv).rgb, sampleClipB(uv).rgb, revealB), src.a);
      } else if (uMode == 26) {
        // 5-Point Star Wipe
        vec2 p = uv - vec2(0.5);
        float a = atan(p.y, p.x);
        float starR = t * (0.55 + 0.24 * cos(a * 5.0));
        float revealB = 1.0 - smoothstep(starR - soft, starR + soft, length(p));
        gl_FragColor = vec4(mix(sampleClipA(uv).rgb, sampleClipB(uv).rgb, revealB), src.a);
      } else if (uMode == 27) {
        // Crystal Glass Shatter
        float pulse = sin(t * 3.1415926);
        vec2 cell = floor(uv * 11.0);
        vec2 offset = vec2(rand(cell) - 0.5, rand(cell + 13.7) - 0.5) * pulse * 0.18 * k;
        vec3 colA = sampleClipA(clamp(uv + offset, 0.0, 1.0)).rgb;
        vec3 colB = sampleClipB(clamp(uv - offset * 0.5, 0.0, 1.0)).rgb;
        float crack = smoothstep(0.04, 0.0, min(fract(uv.x * 11.0), fract(uv.y * 11.0))) * pulse;
        gl_FragColor = vec4(clamp(mix(colA, colB, t) + vec3(crack * 0.45), 0.0, 1.0), src.a);
      } else if (uMode == 28) {
        // Optical Rack Defocus Pull-Out Blur
        float pulse = sin(t * 3.1415926);
        float r = 0.016 * pulse * k;
        vec3 accA = sampleClipA(uv).rgb +
          sampleClipA(clamp(uv + vec2(r, 0.0), 0.0, 1.0)).rgb +
          sampleClipA(clamp(uv - vec2(r, 0.0), 0.0, 1.0)).rgb +
          sampleClipA(clamp(uv + vec2(0.0, r), 0.0, 1.0)).rgb +
          sampleClipA(clamp(uv - vec2(0.0, r), 0.0, 1.0)).rgb;
        vec3 accB = sampleClipB(uv).rgb +
          sampleClipB(clamp(uv + vec2(r, 0.0), 0.0, 1.0)).rgb +
          sampleClipB(clamp(uv - vec2(r, 0.0), 0.0, 1.0)).rgb +
          sampleClipB(clamp(uv + vec2(0.0, r), 0.0, 1.0)).rgb +
          sampleClipB(clamp(uv - vec2(0.0, r), 0.0, 1.0)).rgb;
        gl_FragColor = vec4(mix(accA * 0.2, accB * 0.2, t), src.a);
      } else if (uMode == 29) {
        // Anamorphic Sweep Flare Cut
        float pulse = sin(t * 3.1415926);
        float beam = exp(-abs(uv.y - 0.5) * 6.5) * exp(-abs(uv.x - t) * 4.2);
        vec3 base = mix(sampleClipA(uv).rgb, sampleClipB(uv).rgb, smoothstep(0.25, 0.75, t));
        gl_FragColor = vec4(clamp(base + vec3(0.05, 0.88, 1.0) * beam * pulse * k * 1.45, 0.0, 1.0), src.a);
      } else if (uMode == 30) {
        // Liquid Wave Warp Morph
        float pulse = sin(t * 3.1415926);
        vec2 w = vec2(sin(uv.y * 14.0 + t * 8.0), cos(uv.x * 14.0 - t * 8.0)) * 0.065 * pulse * k;
        vec3 col = mix(sampleClipA(clamp(uv + w, 0.0, 1.0)).rgb, sampleClipB(clamp(uv - w, 0.0, 1.0)).rgb, t);
        gl_FragColor = vec4(col, src.a);
      } else if (uMode == 31) {
        // High-Velocity Radial Spin Zoom
        float pulse = sin(t * 3.1415926);
        vec2 d = uv - vec2(0.5);
        float ang = pulse * 0.42 * k;
        float cs = cos(ang);
        float sn = sin(ang);
        vec2 rUv = vec2(d.x * cs - d.y * sn, d.x * sn + d.y * cs) * (1.0 - 0.22 * pulse * k) + vec2(0.5);
        vec3 col = mix(sampleClipA(clamp(rUv, 0.0, 1.0)).rgb, sampleClipB(clamp(rUv, 0.0, 1.0)).rgb, t);
        gl_FragColor = vec4(col, src.a);
      } else if (uMode == 32) {
        // Multi-Slat Vertical Shutter Wipe
        float slat = fract(uv.x * 8.0);
        float revealB = step(slat, t);
        gl_FragColor = vec4(mix(sampleClipA(uv).rgb, sampleClipB(uv).rgb, revealB), src.a);
      } else if (uMode == 33) {
        // RGB Pixel Stretch Smear
        float pulse = sin(t * 3.1415926);
        float smear = 0.09 * pulse * k;
        float r = mix(sampleClipA(clamp(uv + vec2(smear, 0.0), 0.0, 1.0)).r, sampleClipB(clamp(uv - vec2(smear, 0.0), 0.0, 1.0)).r, t);
        float g = mix(sampleClipA(uv).g, sampleClipB(uv).g, t);
        float b = mix(sampleClipA(clamp(uv - vec2(smear, 0.0), 0.0, 1.0)).b, sampleClipB(clamp(uv + vec2(smear, 0.0), 0.0, 1.0)).b, t);
        gl_FragColor = vec4(vec3(r, g, b), src.a);
      } else {
        gl_FragColor = src;
      }
    }
"""
