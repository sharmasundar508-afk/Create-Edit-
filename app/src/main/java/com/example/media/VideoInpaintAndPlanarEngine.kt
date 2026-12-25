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
import com.example.model.MaskKeyframe
import com.example.model.ObjectTrackConfig
import com.example.model.ObjectTrackKeyframe
import com.example.model.PlanarPinConfig
import com.example.model.VideoInpaintConfig
import kotlin.math.abs

/**
 * Pure JVM-testable 4-Corner Planar Pin Perspective & Auto-Mask Keyframe Converter.
 */
object PlanarPinHomographyMath {

    data class UvHit(val inside: Boolean, val u: Float, val v: Float)

    /**
     * Solves inverse bilinear quad mapping so any point (qx, qy) in [-0.5..0.5] maps smoothly
     * into source texture UV [0..1] inside the user's 4-corner pinned quad.
     */
    fun mapQuadUvToSource(pxNorm: Float, pyNorm: Float, pin: PlanarPinConfig): UvHit {
        val x = pxNorm - 0.5f
        val y = pyNorm - 0.5f
        var u = 0.5f
        var v = 0.5f
        for (iter in 0 until 5) {
            val topX = pin.tlX + (pin.trX - pin.tlX) * u
            val botX = pin.blX + (pin.brX - pin.blX) * u
            val fx = topX + (botX - topX) * v - x

            val topY = pin.tlY + (pin.trY - pin.tlY) * u
            val botY = pin.blY + (pin.brY - pin.blY) * u
            val fy = topY + (botY - topY) * v - y

            if (abs(fx) < 1e-4f && abs(fy) < 1e-4f) break

            val dxdu = (pin.trX - pin.tlX) * (1f - v) + (pin.brX - pin.blX) * v
            val dxdv = (pin.blX - pin.tlX) * (1f - u) + (pin.brX - pin.trX) * u
            val dydu = (pin.trY - pin.tlY) * (1f - v) + (pin.brY - pin.blY) * v
            val dydv = (pin.blY - pin.tlY) * (1f - u) + (pin.brY - pin.trY) * u

            val det = dxdu * dydv - dxdv * dydu
            if (abs(det) < 1e-6f) break
            u = (u - (fx * dydv - fy * dxdv) / det).coerceIn(-0.5f, 1.5f)
            v = (v - (dxdu * fy - dydu * fx) / det).coerceIn(-0.5f, 1.5f)
        }
        val inside = u in 0.0f..1.0f && v in 0.0f..1.0f
        return UvHit(inside = inside, u = u.coerceIn(0f, 1f), v = v.coerceIn(0f, 1f))
    }

    /**
     * Converts CV [ObjectTrackKeyframe] trail into [MaskKeyframe] list so Circle/Rectangle/Heart
     * masks automatically follow a moving person, face, or license plate frame-by-frame.
     */
    fun convertObjectTrackToMaskKeyframes(
        trackKeyframes: List<ObjectTrackKeyframe>,
        boxSize: Float
    ): List<MaskKeyframe> {
        val sz = (boxSize * 1.15f).coerceIn(0.14f, 0.72f)
        return trackKeyframes.map { kf ->
            MaskKeyframe(
                timeMs = kf.timeMs,
                centerX = kf.x.coerceIn(-0.85f, 0.85f),
                centerY = kf.y.coerceIn(-0.85f, 0.85f),
                width = (sz * kf.scale).coerceIn(0.14f, 0.80f),
                height = (sz * kf.scale).coerceIn(0.14f, 0.80f),
                feather = 0.04f
            )
        }
    }
}

/**
 * Real-time GPU GLSL Video AI Object Eraser / Moving-Region Temporal Inpainting Shader.
 * Tracks along [VideoInpaintConfig.keyframes] or [objectTrack] keyframes at presentationTimeUs
 * and seamlessly inpaints the target oval using 8-direction boundary ring texture interpolation.
 */
@UnstableApi
class VideoInpaintGlEffect(
    private val inpaint: VideoInpaintConfig,
    private val objectTrack: ObjectTrackConfig,
    private val clipSpeed: Float = 1.0f
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return VideoInpaintShaderProgram(useHdr, inpaint, objectTrack, clipSpeed)
    }

    private class VideoInpaintShaderProgram(
        useHdr: Boolean,
        private val inpaint: VideoInpaintConfig,
        private val objectTrack: ObjectTrackConfig,
        private val clipSpeed: Float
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

        private val centerUniform = floatArrayOf(0.5f, 0.5f)
        private val radiusUniform = floatArrayOf(0.14f, 0.10f)
        private val texelUniform = floatArrayOf(1f / 1080f, 1f / 1920f)

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            val w = inputWidth.coerceAtLeast(2)
            val h = inputHeight.coerceAtLeast(2)
            texelUniform[0] = 1f / w.toFloat()
            texelUniform[1] = 1f / h.toFloat()
            return Size(w, h)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            val timeMs = ((presentationTimeUs / 1000L) / clipSpeed.coerceIn(0.25f, 4.0f)).toLong().coerceAtLeast(0L)
            val tracked = when {
                inpaint.keyframes.isNotEmpty() -> ObjectTrackerEngine.evaluateTrackAtMs(
                    keyframes = inpaint.keyframes,
                    timeMs = timeMs,
                    fallbackX = inpaint.centerX,
                    fallbackY = inpaint.centerY
                )
                inpaint.followObjectTrack && objectTrack.isActive -> ObjectTrackerEngine.evaluateTrackAtMs(
                    keyframes = objectTrack.keyframes,
                    timeMs = timeMs,
                    fallbackX = inpaint.centerX,
                    fallbackY = inpaint.centerY
                )
                else -> ObjectTrackKeyframe(timeMs, inpaint.centerX, inpaint.centerY, 1f)
            }

            centerUniform[0] = ((tracked.x + 1f) * 0.5f).coerceIn(0.05f, 0.95f)
            centerUniform[1] = (1f - (tracked.y + 1f) * 0.5f).coerceIn(0.05f, 0.95f)
            radiusUniform[0] = (inpaint.radiusX * tracked.scale).coerceIn(0.03f, 0.45f)
            radiusUniform[1] = (inpaint.radiusY * tracked.scale).coerceIn(0.03f, 0.45f)

            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatsUniform("uCenter", centerUniform)
            glProgram.setFloatsUniform("uRadius", radiusUniform)
            glProgram.setFloatUniform("uFeather", inpaint.feather.coerceIn(0.05f, 0.85f))
            glProgram.setFloatUniform("uGrain", inpaint.textureGrain.coerceIn(0f, 1f))
            glProgram.setFloatsUniform("uTexel", texelUniform)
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
            uniform vec2 uCenter;
            uniform vec2 uRadius;
            uniform float uFeather;
            uniform float uGrain;
            uniform vec2 uTexel;
            varying vec2 vTexSamplingCoord;

            float hash(vec2 p) {
              return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
            }

            void main() {
              vec2 uv = vTexSamplingCoord;
              vec4 base = texture2D(uTexSampler, uv);
              vec2 d = (uv - uCenter) / max(uRadius, vec2(0.02));
              float dist = length(d);
              if (dist >= 1.0 + uFeather * 0.45) {
                gl_FragColor = base;
                return;
              }

              vec2 dir = (dist > 0.001) ? normalize(d) : vec2(1.0, 0.0);
              vec2 edgeAnchor = uCenter + dir * uRadius * 1.18;
              vec3 cEdge = texture2D(uTexSampler, clamp(edgeAnchor, 0.0, 1.0)).rgb;
              vec3 cOpp = texture2D(uTexSampler, clamp(uCenter - dir * uRadius * 1.18, 0.0, 1.0)).rgb;
              vec2 perp = vec2(-dir.y, dir.x);
              vec3 cLeft = texture2D(uTexSampler, clamp(uCenter + perp * uRadius * 1.22, 0.0, 1.0)).rgb;
              vec3 cRight = texture2D(uTexSampler, clamp(uCenter - perp * uRadius * 1.22, 0.0, 1.0)).rgb;
              vec3 cUp = texture2D(uTexSampler, clamp(uCenter + vec2(0.0, uRadius.y * 1.26), 0.0, 1.0)).rgb;
              vec3 cDown = texture2D(uTexSampler, clamp(uCenter - vec2(0.0, uRadius.y * 1.26), 0.0, 1.0)).rgb;

              float wEdge = 1.65;
              vec3 patchFill = (cEdge * wEdge + cOpp * 0.55 + cLeft * 0.70 + cRight * 0.70 + cUp * 0.65 + cDown * 0.65) /
                (wEdge + 0.55 + 0.70 + 0.70 + 0.65 + 0.65);

              vec3 softNeighbor = texture2D(uTexSampler, clamp(edgeAnchor + uTexel * 3.0, 0.0, 1.0)).rgb;
              patchFill = mix(patchFill, softNeighbor, 0.25);

              float g = (hash(uv * 320.0) - 0.5) * 0.055 * uGrain;
              patchFill = clamp(patchFill + vec3(g), 0.0, 1.0);

              float maskAlpha = 1.0 - smoothstep(1.0 - uFeather * 0.35, 1.0 + uFeather * 0.45, dist);
              gl_FragColor = vec4(mix(base.rgb, patchFill, maskAlpha), base.a);
            }
        """
    }
}

/**
 * 4-Corner Planar Pin Perspective GLSL Shader for PiP Overlays.
 */
@UnstableApi
class PlanarPinGlEffect(
    private val pin: PlanarPinConfig
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return PlanarPinShaderProgram(useHdr, pin)
    }

    private class PlanarPinShaderProgram(
        useHdr: Boolean,
        private val pin: PlanarPinConfig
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

        private val tlUniform = floatArrayOf(pin.tlX, -pin.tlY)
        private val trUniform = floatArrayOf(pin.trX, -pin.trY)
        private val brUniform = floatArrayOf(pin.brX, -pin.brY)
        private val blUniform = floatArrayOf(pin.blX, -pin.blY)

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            return Size(inputWidth.coerceAtLeast(2), inputHeight.coerceAtLeast(2))
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatsUniform("uTL", tlUniform)
            glProgram.setFloatsUniform("uTR", trUniform)
            glProgram.setFloatsUniform("uBR", brUniform)
            glProgram.setFloatsUniform("uBL", blUniform)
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
            uniform vec2 uTL;
            uniform vec2 uTR;
            uniform vec2 uBR;
            uniform vec2 uBL;
            varying vec2 vTexSamplingCoord;

            void main() {
              vec2 p = vTexSamplingCoord - vec2(0.5);
              float u = 0.5;
              float v = 0.5;
              for (int i = 0; i < 6; i++) {
                vec2 topP = mix(uTL, uTR, u);
                vec2 botP = mix(uBL, uBR, u);
                vec2 f = mix(botP, topP, v) - p;
                vec2 dpdu = mix(uBR - uBL, uTR - uTL, v);
                vec2 dpdv = topP - botP;
                float det = dpdu.x * dpdv.y - dpdv.x * dpdu.y;
                if (abs(det) < 0.00001) break;
                u = clamp(u - (f.x * dpdv.y - f.y * dpdv.x) / det, -0.5, 1.5);
                v = clamp(v - (dpdu.x * f.y - dpdu.y * f.x) / det, -0.5, 1.5);
              }
              if (u < 0.0 || u > 1.0 || v < 0.0 || v > 1.0) {
                gl_FragColor = vec4(0.0);
                return;
              }
              gl_FragColor = texture2D(uTexSampler, vec2(u, v));
            }
        """
    }
}
