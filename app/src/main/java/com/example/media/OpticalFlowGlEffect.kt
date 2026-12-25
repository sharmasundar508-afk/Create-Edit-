package com.example.media

import android.content.Context
import android.opengl.GLES20
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.model.OpticalFlowConfig

/**
 * Real-time & Export Optical Flow Frame Interpolation GLSL Effect.
 * Maintains a previous-frame GPU FBO texture, estimates local 2D motion vectors via
 * spatio-temporal luminance gradients (Lucas-Kanade optical flow approximation), and
 * motion-compensates temporal blending for silky-smooth slow-motion playback and export.
 */
@UnstableApi
class OpticalFlowGlEffect(
    private val config: OpticalFlowConfig,
    private val playbackSpeed: Float
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return OpticalFlowShaderProgram(config, playbackSpeed, useHdr)
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean = !config.isActive
}

@UnstableApi
private class OpticalFlowShaderProgram(
    private val config: OpticalFlowConfig,
    private val playbackSpeed: Float,
    useHdr: Boolean
) : BaseGlShaderProgram(useHdr, 1) {

    private val blendProgram = GlProgram(VERTEX_SHADER, OPTICAL_FLOW_FRAGMENT_SHADER)
    private val copyProgram = GlProgram(VERTEX_SHADER, COPY_FRAGMENT_SHADER)

    private var prevTexId: Int = 0
    private var prevFboId: Int = 0
    private var texWidth: Int = 0
    private var texHeight: Int = 0
    private var hasPrevFrame: Boolean = false

    init {
        val quad = GlUtil.getNormalizedCoordinateBounds()
        blendProgram.setBufferAttribute("aFramePosition", quad, GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE)
        copyProgram.setBufferAttribute("aFramePosition", quad, GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE)
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        ensurePrevBuffer(inputWidth, inputHeight)
        return Size(inputWidth, inputHeight)
    }

    private fun ensurePrevBuffer(width: Int, height: Int) {
        if (prevTexId != 0 && texWidth == width && texHeight == height) return
        releasePrevBuffer()
        texWidth = width
        texHeight = height
        val tex = IntArray(1)
        GLES20.glGenTextures(1, tex, 0)
        prevTexId = tex[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, prevTexId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, width, height, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null)

        val fbo = IntArray(1)
        GLES20.glGenFramebuffers(1, fbo, 0)
        prevFboId = fbo[0]
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, prevFboId)
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, prevTexId, 0)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        hasPrevFrame = false
    }

    private fun releasePrevBuffer() {
        if (prevFboId != 0) {
            GLES20.glDeleteFramebuffers(1, intArrayOf(prevFboId), 0)
            prevFboId = 0
        }
        if (prevTexId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(prevTexId), 0)
            prevTexId = 0
        }
        hasPrevFrame = false
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        // Save current output FBO binding so we can update prevFbo cleanly after rendering
        val outFbo = IntArray(1)
        val outViewport = IntArray(4)
        GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, outFbo, 0)
        GLES20.glGetIntegerv(GLES20.GL_VIEWPORT, outViewport, 0)

        // Strength increases smoothly for slow-mo (<1x) and stays tasteful at 1x
        val slowFactor = if (playbackSpeed < 1.0f) (1.0f - playbackSpeed).coerceIn(0.15f, 0.75f) else 0.30f
        val effectiveBlend = (config.smoothness * (0.45f + slowFactor * 0.55f)).coerceIn(0.05f, 0.65f)

        blendProgram.use()
        blendProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
        blendProgram.setSamplerTexIdUniform("uPrevTexSampler", if (hasPrevFrame) prevTexId else inputTexId, 1)
        blendProgram.setFloatUniform("uHasPrev", if (hasPrevFrame) 1f else 0f)
        blendProgram.setFloatUniform("uStrength", effectiveBlend)
        blendProgram.setFloatsUniform("uTexelSize", floatArrayOf(1f / texWidth.coerceAtLeast(1), 1f / texHeight.coerceAtLeast(1)))
        blendProgram.bindAttributesAndUniforms()
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        // Snapshot current frame into prevFbo for the next frame's optical flow vector estimation
        if (prevFboId != 0) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, prevFboId)
            GLES20.glViewport(0, 0, texWidth, texHeight)
            copyProgram.use()
            copyProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            copyProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            hasPrevFrame = true

            // Restore Media3 output FBO & viewport
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, outFbo[0])
            GLES20.glViewport(outViewport[0], outViewport[1], outViewport[2], outViewport[3])
        }
    }

    override fun release() {
        super.release()
        releasePrevBuffer()
        blendProgram.delete()
        copyProgram.delete()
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

        private const val COPY_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_FragColor = texture2D(uTexSampler, vTexSamplingCoord);
            }
        """

        private const val OPTICAL_FLOW_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform sampler2D uPrevTexSampler;
            uniform float uHasPrev;
            uniform float uStrength;
            uniform vec2 uTexelSize;
            varying vec2 vTexSamplingCoord;

            float luma(vec3 c) {
                return dot(c, vec3(0.299, 0.587, 0.114));
            }

            vec2 estimateFlow(vec2 uv, vec2 stepUv, float lCurr, float lPrev) {
                float lR = luma(texture2D(uTexSampler, clamp(uv + vec2(stepUv.x, 0.0), 0.0, 1.0)).rgb);
                float lL = luma(texture2D(uTexSampler, clamp(uv - vec2(stepUv.x, 0.0), 0.0, 1.0)).rgb);
                float lU = luma(texture2D(uTexSampler, clamp(uv + vec2(0.0, stepUv.y), 0.0, 1.0)).rgb);
                float lD = luma(texture2D(uTexSampler, clamp(uv - vec2(0.0, stepUv.y), 0.0, 1.0)).rgb);
                float ix = (lR - lL) * 0.5;
                float iy = (lU - lD) * 0.5;
                float it = lCurr - lPrev;
                float denom = ix * ix + iy * iy + 0.014;
                return vec2(-it * ix / denom, -it * iy / denom) * stepUv * 2.0;
            }

            void main() {
                vec2 uv = vTexSamplingCoord;
                vec4 curr = texture2D(uTexSampler, uv);
                if (uHasPrev < 0.5 || uStrength < 0.01) {
                    gl_FragColor = curr;
                    return;
                }
                vec4 prev = texture2D(uPrevTexSampler, uv);
                float lCurr = luma(curr.rgb);
                float lPrev = luma(prev.rgb);
                float itRaw = lCurr - lPrev;

                // Scene-cut guard: skip temporal blending across hard cuts
                if (abs(itRaw) > 0.42) {
                    gl_FragColor = curr;
                    return;
                }

                // Scale 1: Coarse motion vector (7-texel radius)
                vec2 coarseFlow = clamp(estimateFlow(uv, uTexelSize * 7.0, lCurr, lPrev), -vec2(0.032), vec2(0.032));
                // Scale 2: Fine motion refinement around coarse estimate (2.2-texel radius)
                vec2 fineUv = clamp(uv + coarseFlow * 0.45, 0.0, 1.0);
                float lPrevWarped = luma(texture2D(uPrevTexSampler, fineUv).rgb);
                vec2 fineFlow = clamp(estimateFlow(uv, uTexelSize * 2.2, lCurr, lPrevWarped), -vec2(0.016), vec2(0.016));
                vec2 flow = clamp(coarseFlow * 0.65 + fineFlow, -vec2(0.035), vec2(0.035));

                // Bidirectional motion-compensated frame warp
                vec4 warpedCurr = texture2D(uTexSampler, clamp(uv - flow * 0.45, 0.0, 1.0));
                vec4 warpedPrev = texture2D(uPrevTexSampler, clamp(uv + flow * 0.55, 0.0, 1.0));

                // Occlusion / ghosting confidence guard: suppress temporal blend where patches disagree strongly
                float residual = abs(luma(warpedCurr.rgb) - luma(warpedPrev.rgb));
                float confidence = smoothstep(0.32, 0.06, residual);
                vec4 blended = mix(warpedCurr, warpedPrev, 0.48);

                float finalMix = clamp(uStrength * confidence, 0.0, 0.85);
                gl_FragColor = vec4(mix(curr.rgb, blended.rgb, finalMix), curr.a);
            }
        """
    }
}
