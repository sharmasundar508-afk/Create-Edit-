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
import com.example.model.TransformKeyframe

/**
 * Media3 GPU GlEffect that smoothly animates a clip's Scale, Position (X/Y), and Opacity
 * over time using [TransformKeyframeEngine]. Works identically in real-time CompositionPlayer
 * preview and Transformer MP4 export.
 */
@UnstableApi
class TransformKeyframeGlEffect(
    private val keyframes: List<TransformKeyframe>,
    private val clipSpeed: Float = 1.0f,
    private val easing: com.example.model.KeyframeEasingGraph = com.example.model.KeyframeEasingGraph.EASE_IN_OUT,
    private val customGraph: com.example.model.CustomBezierGraph? = null
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return TransformKeyframeShaderProgram(
            useHdr = useHdr,
            keyframes = keyframes.sortedBy { it.timeMs },
            clipSpeed = clipSpeed.coerceIn(0.25f, 4.0f),
            easing = easing,
            customGraph = customGraph
        )
    }

    private class TransformKeyframeShaderProgram(
        useHdr: Boolean,
        private val keyframes: List<TransformKeyframe>,
        private val clipSpeed: Float,
        private val easing: com.example.model.KeyframeEasingGraph,
        private val customGraph: com.example.model.CustomBezierGraph?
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

        private var aspectRatio: Float = 16f / 9f

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            aspectRatio = (inputWidth.toFloat() / inputHeight.coerceAtLeast(1).toFloat()).coerceIn(0.25f, 4.0f)
            return Size(inputWidth, inputHeight)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            val rawMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
            val editedTimeMs = (rawMs / clipSpeed).toLong()
            val evaluated = TransformKeyframeEngine.evaluateTransform(
                keyframes, editedTimeMs, easing = easing, customGraph = customGraph
            )

            // Instantaneous frame-to-frame motion velocity for realistic GPU keyframe motion blur
            val prevEval = TransformKeyframeEngine.evaluateTransform(
                keyframes, (editedTimeMs - 16L).coerceAtLeast(0L), easing = easing, customGraph = customGraph
            )
            val nextEval = TransformKeyframeEngine.evaluateTransform(
                keyframes, editedTimeMs + 16L, easing = easing, customGraph = customGraph
            )
            val velX = ((nextEval.positionX - prevEval.positionX) * 0.45f).coerceIn(-0.045f, 0.045f)
            val velY = ((nextEval.positionY - prevEval.positionY) * 0.45f).coerceIn(-0.045f, 0.045f)
            val velZoom = ((nextEval.scale - prevEval.scale) * 0.35f).coerceIn(-0.04f, 0.04f)

            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatUniform("uScale", evaluated.scale.coerceIn(0.25f, 2.5f))
            glProgram.setFloatUniform("uOffsetX", evaluated.positionX.coerceIn(-1.0f, 1.0f))
            glProgram.setFloatUniform("uOffsetY", evaluated.positionY.coerceIn(-1.0f, 1.0f))
            glProgram.setFloatUniform("uOpacity", evaluated.opacity.coerceIn(0.0f, 1.0f))
            glProgram.setFloatUniform(
                "uRotationRad",
                Math.toRadians(evaluated.rotationDegrees.coerceIn(-180f, 180f).toDouble()).toFloat()
            )
            glProgram.setFloatUniform("uAspectRatio", aspectRatio)
            glProgram.setFloatUniform("uVelX", velX)
            glProgram.setFloatUniform("uVelY", velY)
            glProgram.setFloatUniform("uVelZoom", velZoom)
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }

        override fun release() {
            runCatching { super.release() }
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
            uniform float uScale;
            uniform float uOffsetX;
            uniform float uOffsetY;
            uniform float uOpacity;
            uniform float uRotationRad;
            uniform float uAspectRatio;
            uniform float uVelX;
            uniform float uVelY;
            uniform float uVelZoom;
            varying vec2 vTexSamplingCoord;

            void main() {
              vec2 shifted = vTexSamplingCoord - vec2(0.5, 0.5) - vec2(uOffsetX * 0.5, uOffsetY * 0.5);
              // Aspect-corrected inverse 2D rotation so non-square frames rotate cleanly without shearing
              vec2 aspectP = vec2(shifted.x * uAspectRatio, shifted.y);
              float c = cos(-uRotationRad);
              float s = sin(-uRotationRad);
              vec2 rotP = vec2(aspectP.x * c - aspectP.y * s, aspectP.x * s + aspectP.y * c);
              vec2 unAspect = vec2(rotP.x / max(uAspectRatio, 0.1), rotP.y);
              vec2 uv = unAspect / max(uScale, 0.05) + vec2(0.5, 0.5);

              if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) {
                gl_FragColor = vec4(0.0, 0.0, 0.0, 0.0);
                return;
              }

              float edgeX = min(smoothstep(0.0, 0.004, uv.x), smoothstep(0.0, 0.004, 1.0 - uv.x));
              float edgeY = min(smoothstep(0.0, 0.004, uv.y), smoothstep(0.0, 0.004, 1.0 - uv.y));
              float mask = edgeX * edgeY * clamp(uOpacity, 0.0, 1.0);

              vec2 radialDir = (uv - vec2(0.5, 0.5)) * uVelZoom;
              vec2 blurVec = vec2(uVelX, uVelY) + radialDir;
              float blurMag = length(blurVec);

              vec4 src;
              if (blurMag > 0.0025) {
                vec4 acc = texture2D(uTexSampler, uv) * 0.30;
                acc += texture2D(uTexSampler, clamp(uv - blurVec * 0.5, 0.001, 0.999)) * 0.22;
                acc += texture2D(uTexSampler, clamp(uv + blurVec * 0.5, 0.001, 0.999)) * 0.22;
                acc += texture2D(uTexSampler, clamp(uv - blurVec, 0.001, 0.999)) * 0.13;
                acc += texture2D(uTexSampler, clamp(uv + blurVec, 0.001, 0.999)) * 0.13;
                src = acc;
              } else {
                src = texture2D(uTexSampler, uv);
              }
              gl_FragColor = vec4(src.rgb * mask, src.a * mask);
            }
        """
    }
}
