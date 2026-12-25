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
import com.example.model.QualityEnhanceConfig
import kotlin.math.roundToInt

/**
 * Pure Kotlin math utilities for combining per-clip quality enhancements with
 * CapCut-style automatic export enhancement without clipping or over-sharpening.
 */
object QualityEnhanceMath {

    fun mergeForExport(
        clipConfig: QualityEnhanceConfig,
        autoEnhanceOnExport: Boolean
    ): QualityEnhanceConfig {
        if (!autoEnhanceOnExport) return clipConfig
        if (!clipConfig.isActive) return QualityEnhanceConfig.CAPCUT_AUTO_EXPORT_BOOST

        val boost = QualityEnhanceConfig.CAPCUT_AUTO_EXPORT_BOOST
        return clipConfig.copy(
            enabled = true,
            sharpness = blendSoft(clipConfig.sharpness, boost.sharpness * 0.55f),
            clarity = blendSoft(clipConfig.clarity, boost.clarity * 0.55f),
            hdrRange = blendSoft(clipConfig.hdrRange, boost.hdrRange * 0.50f),
            vibrancy = blendSoft(clipConfig.vibrancy, boost.vibrancy * 0.45f),
            denoise = blendSoft(clipConfig.denoise, boost.denoise * 0.50f)
        )
    }

    fun computeBoostScorePercent(config: QualityEnhanceConfig): Int {
        if (!config.isActive) return 0
        val weighted = config.sharpness * 0.28f +
            config.clarity * 0.24f +
            config.hdrRange * 0.22f +
            config.vibrancy * 0.14f +
            config.denoise * 0.12f
        return (weighted.coerceIn(0f, 1f) * 100f).roundToInt()
    }

    private fun blendSoft(base: Float, extra: Float): Float {
        val clampedBase = base.coerceIn(0f, 1f)
        val clampedExtra = extra.coerceIn(0f, 1f)
        return (clampedBase + clampedExtra * (1f - clampedBase * 0.7f)).coerceIn(0f, 1f)
    }
}

/**
 * Real-time Media3 OpenGL ES 2.0 quality enhancement shader for both photos and videos.
 * Performs bilateral edge-preserving denoise, 4-tap unsharp mask detail reconstruction,
 * micro-contrast clarity, filmic HDR shadow/highlight recovery, and natural vibrancy lift.
 */
@UnstableApi
class QualityEnhanceGlEffect(
    private val config: QualityEnhanceConfig
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return QualityEnhanceShaderProgram(useHdr, config)
    }
}

@UnstableApi
private class QualityEnhanceShaderProgram(
    useHdr: Boolean,
    private val config: QualityEnhanceConfig
) : BaseGlShaderProgram(useHdr, 1) {

    private var frameWidth = 1920
    private var frameHeight = 1080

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

    private val texelSizeUniform = floatArrayOf(1f / 1080f, 1f / 1920f)

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        frameWidth = inputWidth.coerceAtLeast(1)
        frameHeight = inputHeight.coerceAtLeast(1)
        texelSizeUniform[0] = 1.0f / frameWidth.toFloat()
        texelSizeUniform[1] = 1.0f / frameHeight.toFloat()
        return Size(frameWidth, frameHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        glProgram.use()
        glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
        glProgram.setFloatsUniform("uTexelSize", texelSizeUniform)
        glProgram.setFloatUniform("uSharpness", config.sharpness.coerceIn(0f, 1f))
        glProgram.setFloatUniform("uClarity", config.clarity.coerceIn(0f, 1f))
        glProgram.setFloatUniform("uHdrRange", config.hdrRange.coerceIn(0f, 1f))
        glProgram.setFloatUniform("uVibrancy", config.vibrancy.coerceIn(0f, 1f))
        glProgram.setFloatUniform("uDenoise", config.denoise.coerceIn(0f, 1f))
        glProgram.bindAttributesAndUniforms()
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    override fun release() {
        runCatching { super.release() }
        glProgram.deleteSafely()
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            attribute vec4 aTexSamplingCoord;
            varying vec2 vTexSamplingCoord;
            void main() {
              gl_Position = aFramePosition;
              vTexSamplingCoord = aTexSamplingCoord.xy;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform vec2 uTexelSize;
            uniform float uSharpness;
            uniform float uClarity;
            uniform float uHdrRange;
            uniform float uVibrancy;
            uniform float uDenoise;
            varying vec2 vTexSamplingCoord;

            float luma(vec3 c) {
              return dot(c, vec3(0.2126, 0.7152, 0.0722));
            }

            void main() {
              vec2 uv = vTexSamplingCoord;
              vec4 src = texture2D(uTexSampler, uv);
              vec3 center = src.rgb;

              vec3 n = texture2D(uTexSampler, clamp(uv + vec2(0.0, -uTexelSize.y), 0.0, 1.0)).rgb;
              vec3 s = texture2D(uTexSampler, clamp(uv + vec2(0.0,  uTexelSize.y), 0.0, 1.0)).rgb;
              vec3 e = texture2D(uTexSampler, clamp(uv + vec2( uTexelSize.x, 0.0), 0.0, 1.0)).rgb;
              vec3 w = texture2D(uTexSampler, clamp(uv + vec2(-uTexelSize.x, 0.0), 0.0, 1.0)).rgb;

              // 1. Edge-preserving bilateral denoise (smooths flat low-light grain, keeps edges sharp)
              vec3 color = center;
              if (uDenoise > 0.01) {
                float sigma = 0.055 + uDenoise * 0.095;
                float wn = exp(-dot(n - center, n - center) / (sigma * sigma));
                float ws = exp(-dot(s - center, s - center) / (sigma * sigma));
                float we = exp(-dot(e - center, e - center) / (sigma * sigma));
                float ww = exp(-dot(w - center, w - center) / (sigma * sigma));
                float totalW = 1.0 + wn + ws + we + ww;
                vec3 denoised = (center + n * wn + s * ws + e * we + w * ww) / totalW;
                color = mix(center, denoised, uDenoise * 0.78);
              }

              // 2. Unsharp mask detail sharpening (with soft halo clamp)
              vec3 blur = (n + s + e + w) * 0.25;
              vec3 detail = color - blur;
              float sharpAmt = uSharpness * 1.35 + uClarity * 0.35;
              vec3 clampedDetail = clamp(detail * sharpAmt, vec3(-0.22), vec3(0.22));
              color = clamp(color + clampedDetail, 0.0, 1.0);

              // 3. Dynamic HDR shadow recovery + highlight roll-off
              if (uHdrRange > 0.01) {
                float y = luma(color);
                float shadowLift = pow(1.0 - y, 2.2) * uHdrRange * 0.24;
                float highlightPull = pow(y, 2.6) * uHdrRange * 0.08;
                color = clamp(color + vec3(shadowLift - highlightPull), 0.0, 1.0);
              }

              // 4. Micro-contrast S-curve clarity
              if (uClarity > 0.01) {
                vec3 scurve = color * color * (3.0 - 2.0 * color);
                color = mix(color, scurve, uClarity * 0.36);
              }

              // 5. Natural skin-safe vibrancy boost
              if (uVibrancy > 0.01) {
                float maxC = max(color.r, max(color.g, color.b));
                float minC = min(color.r, min(color.g, color.b));
                float sat = maxC - minC;
                float vibWeight = (1.0 - sat) * uVibrancy * 0.58;
                float y = luma(color);
                color = clamp(mix(vec3(y), color, 1.0 + vibWeight), 0.0, 1.0);
              }

              gl_FragColor = vec4(clamp(color, 0.0, 1.0), src.a);
            }
        """
    }
}
