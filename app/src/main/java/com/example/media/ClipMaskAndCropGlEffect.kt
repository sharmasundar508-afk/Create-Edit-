package com.example.media

import android.content.Context
import android.graphics.Color
import android.opengl.GLES20
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.model.CanvasBackgroundMode
import com.example.model.ClipCropTransformConfig
import com.example.model.ClipMaskConfig
import com.example.model.CropAspectPreset
import com.example.model.MaskShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin geometry and Signed Distance Field (SDF) math for the CapCut-style Mask
 * and Crop/Transform system. Mirrors the GLSL fragment shader for unit-testable accuracy
 * and interactive on-canvas overlays.
 */
object ClipMaskAndCropMath {

    fun isEffectRequired(
        mask: ClipMaskConfig,
        crop: ClipCropTransformConfig,
        opacity: Float,
        canvasBgMode: CanvasBackgroundMode
    ): Boolean {
        return mask.isActive ||
            crop.isActive ||
            opacity < 0.995f ||
            canvasBgMode != CanvasBackgroundMode.BLACK
    }

    /**
     * Computes balanced crop insets [left, top, right, bottom] to fit a target aspect ratio preset
     * given a reference source aspect ratio (defaults to 16:9 if unknown).
     */
    fun computePresetCropInsets(
        preset: CropAspectPreset,
        sourceAspectRatio: Float = 16f / 9f
    ): ClipCropTransformConfig {
        val target = preset.ratio ?: return ClipCropTransformConfig(preset = CropAspectPreset.FREE)
        val src = sourceAspectRatio.coerceIn(0.25f, 4.0f)
        return if (src > target) {
            val keepWidthFrac = (target / src).coerceIn(0.2f, 1.0f)
            val sideInset = ((1f - keepWidthFrac) * 0.5f).coerceIn(0f, 0.42f)
            ClipCropTransformConfig(
                preset = preset,
                cropLeft = sideInset,
                cropRight = sideInset,
                cropTop = 0f,
                cropBottom = 0f
            )
        } else {
            val keepHeightFrac = (src / target).coerceIn(0.2f, 1.0f)
            val vertInset = ((1f - keepHeightFrac) * 0.5f).coerceIn(0f, 0.42f)
            ClipCropTransformConfig(
                preset = preset,
                cropLeft = 0f,
                cropRight = 0f,
                cropTop = vertInset,
                cropBottom = vertInset
            )
        }
    }

    /**
     * Evaluates mask alpha in [0f..1f] at normalized UV coordinate (u, v) in [0..1].
     * Positive alpha keeps the video visible; 0 reveals the background/transparent layer.
     */
    fun evaluateMaskAlpha(
        u: Float,
        v: Float,
        config: ClipMaskConfig,
        aspectRatio: Float = 1.0f
    ): Float {
        if (!config.isActive) return 1.0f

        val cx = 0.5f + config.centerX.coerceIn(-1f, 1f) * 0.5f
        val cy = 0.5f + config.centerY.coerceIn(-1f, 1f) * 0.5f
        val dx = (u - cx) * aspectRatio.coerceIn(0.25f, 4.0f)
        val dy = v - cy

        val rad = (-config.rotationDegrees * PI / 180.0).toFloat()
        val c = cos(rad)
        val s = sin(rad)
        val rx = dx * c - dy * s
        val ry = dx * s + dy * c

        val hw = (config.width.coerceIn(0.05f, 1.5f) * 0.5f) * aspectRatio.coerceIn(0.25f, 4.0f)
        val hh = config.height.coerceIn(0.05f, 1.5f) * 0.5f

        val sdf = when (config.shape) {
            MaskShape.NONE -> -1f
            MaskShape.SPLIT -> -ry // Keep upper half (ry >= 0 -> sdf <= 0)
            MaskShape.FILMSTRIP -> abs(ry) - hh // Horizontal mirror band around center
            MaskShape.CIRCLE -> {
                val nx = rx / max(hw, 0.001f)
                val ny = ry / max(hh, 0.001f)
                (hypot(nx, ny) - 1.0f) * min(hw, hh)
            }
            MaskShape.RECTANGLE -> {
                val r = config.cornerRadius.coerceIn(0f, 0.5f) * min(hw, hh) * 2f
                val bx = max(hw - r, 0.001f)
                val by = max(hh - r, 0.001f)
                val qx = abs(rx) - bx
                val qy = abs(ry) - by
                hypot(max(qx, 0f), max(qy, 0f)) + min(max(qx, qy), 0f) - r
            }
            MaskShape.HEART -> {
                val scale = max(min(hw, hh), 0.001f)
                val px = abs(rx / scale) * 1.15f
                val py = (ry / scale) * 1.15f + 0.30f
                val a = px * px + py * py - 0.55f
                (a * a * a - px * px * py * py * py) * 0.35f
            }
            MaskShape.STAR -> {
                val scale = max(min(hw, hh), 0.001f)
                val px = rx / scale
                val py = ry / scale
                val angle = atan2(py.toDouble(), px.toDouble())
                val radius = hypot(px, py)
                val starR = 0.68f + 0.32f * cos(5.0 * angle - PI / 2.0).toFloat()
                (radius - starR) * scale
            }
        }

        val feather = config.feather.coerceIn(0.003f, 0.35f)
        val rawAlpha = 1f - smoothstep(-feather, feather, sdf)
        return if (config.inverted) 1f - rawAlpha else rawAlpha
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun evaluateMaskAtTime(mask: ClipMaskConfig, timeMs: Long): ClipMaskConfig {
        if (!mask.isActive || mask.keyframes.isEmpty()) return mask
        val sorted = mask.keyframes.sortedBy { it.timeMs }
        if (sorted.size == 1 || timeMs <= sorted.first().timeMs) {
            val k = sorted.first()
            return mask.copy(
                centerX = k.centerX,
                centerY = k.centerY,
                width = k.width,
                height = k.height,
                rotationDegrees = k.rotationDegrees,
                feather = k.feather
            )
        }
        if (timeMs >= sorted.last().timeMs) {
            val k = sorted.last()
            return mask.copy(
                centerX = k.centerX,
                centerY = k.centerY,
                width = k.width,
                height = k.height,
                rotationDegrees = k.rotationDegrees,
                feather = k.feather
            )
        }
        var prev = sorted.first()
        var next = sorted.last()
        for (i in 0 until sorted.lastIndex) {
            if (timeMs >= sorted[i].timeMs && timeMs <= sorted[i + 1].timeMs) {
                prev = sorted[i]
                next = sorted[i + 1]
                break
            }
        }
        val span = (next.timeMs - prev.timeMs).coerceAtLeast(1L).toFloat()
        val rawT = ((timeMs - prev.timeMs) / span).coerceIn(0f, 1f)
        val t = rawT * rawT * (3f - 2f * rawT)
        fun lerp(a: Float, b: Float) = a + (b - a) * t
        return mask.copy(
            centerX = lerp(prev.centerX, next.centerX),
            centerY = lerp(prev.centerY, next.centerY),
            width = lerp(prev.width, next.width),
            height = lerp(prev.height, next.height),
            rotationDegrees = lerp(prev.rotationDegrees, next.rotationDegrees),
            feather = lerp(prev.feather, next.feather)
        )
    }

    fun normalizeRotationSteps(degrees: Int): Int {
        val mod = ((degrees % 360) + 360) % 360
        return when {
            mod < 45 -> 0
            mod < 135 -> 90
            mod < 225 -> 180
            mod < 315 -> 270
            else -> 0
        }
    }
}

/**
 * Single-pass Media3 GPU GlEffect combining:
 * 1. CapCut-style Crop, 90-degree Rotate, Straighten, Flip H/V, and Zoom
 * 2. Canvas Background fill (Black, Solid Color, or Soft Blurred Video Backdrop)
 * 3. CapCut-style Mask Shapes (Split, Filmstrip, Circle, Rectangle, Heart, Star)
 *    with Position, Width/Height, Rotation, Feather, Corner Radius & Invert
 * 4. Master Clip Opacity
 *
 * Combining all four into one GPU shader pass ensures locked 60fps preview and
 * zero extra framebuffer overhead during 4K MP4 export.
 */
@UnstableApi
class ClipMaskAndCropGlEffect(
    private val mask: ClipMaskConfig,
    private val crop: ClipCropTransformConfig,
    private val opacity: Float = 1.0f,
    private val canvasBgMode: CanvasBackgroundMode = CanvasBackgroundMode.BLACK,
    private val canvasBgColorHex: Long = 0xFF000000,
    private val clipSpeed: Float = 1.0f
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return ClipMaskAndCropShaderProgram(
            useHdr = useHdr,
            mask = mask,
            crop = crop,
            opacity = opacity.coerceIn(0f, 1f),
            canvasBgMode = canvasBgMode,
            canvasBgColorHex = canvasBgColorHex,
            clipSpeed = clipSpeed.coerceIn(0.25f, 4.0f)
        )
    }

    private class ClipMaskAndCropShaderProgram(
        useHdr: Boolean,
        private val mask: ClipMaskConfig,
        private val crop: ClipCropTransformConfig,
        private val opacity: Float,
        private val canvasBgMode: CanvasBackgroundMode,
        private val canvasBgColorHex: Long,
        private val clipSpeed: Float
    ) : BaseGlShaderProgram(useHdr, 1) {

        private var inputAspectRatio: Float = 16f / 9f
        private val cropLeftUniform = crop.cropLeft.coerceIn(0f, 0.45f)
        private val cropRightUniform = crop.cropRight.coerceIn(0f, 0.45f)
        private val cropTopUniform = crop.cropTop.coerceIn(0f, 0.45f)
        private val cropBottomUniform = crop.cropBottom.coerceIn(0f, 0.45f)
        private val cropRad = ((crop.rotation90Steps + crop.straightenDegrees) * PI / 180.0).toFloat()
        private val cropCosUniform = cos(cropRad)
        private val cropSinUniform = sin(cropRad)
        private val flipXUniform = if (crop.flipHorizontal) -1f else 1f
        private val flipYUniform = if (crop.flipVertical) -1f else 1f
        private val zoomUniform = crop.zoom.coerceIn(0.5f, 3.0f)
        private val maskShapeUniform = mask.shape.shaderId
        private val maskCxUniform = 0.5f + mask.centerX.coerceIn(-1f, 1f) * 0.5f
        private val maskCyUniform = 0.5f + mask.centerY.coerceIn(-1f, 1f) * 0.5f
        private val maskWUniform = mask.width.coerceIn(0.05f, 1.5f) * 0.5f
        private val maskHUniform = mask.height.coerceIn(0.05f, 1.5f) * 0.5f
        private val maskRad = (-mask.rotationDegrees * PI / 180.0).toFloat()
        private val maskCosUniform = cos(maskRad)
        private val maskSinUniform = sin(maskRad)
        private val maskFeatherUniform = mask.feather.coerceIn(0.003f, 0.35f)
        private val maskCornerUniform = mask.cornerRadius.coerceIn(0f, 0.5f)
        private val maskInvertUniform = if (mask.inverted) 1 else 0
        private val bgModeUniform = canvasBgMode.shaderId
        private val bgColorUniform = canvasBgColorHex.toInt().let { argb ->
            floatArrayOf(Color.red(argb) / 255f, Color.green(argb) / 255f, Color.blue(argb) / 255f)
        }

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

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            val w = inputWidth.coerceAtLeast(1)
            val h = inputHeight.coerceAtLeast(1)
            inputAspectRatio = w.toFloat() / h.toFloat()
            return Size(w, h)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatUniform("uAspect", inputAspectRatio)

            glProgram.setFloatUniform("uCropLeft", cropLeftUniform)
            glProgram.setFloatUniform("uCropRight", cropRightUniform)
            glProgram.setFloatUniform("uCropTop", cropTopUniform)
            glProgram.setFloatUniform("uCropBottom", cropBottomUniform)
            glProgram.setFloatUniform("uCropCos", cropCosUniform)
            glProgram.setFloatUniform("uCropSin", cropSinUniform)
            glProgram.setFloatUniform("uFlipX", flipXUniform)
            glProgram.setFloatUniform("uFlipY", flipYUniform)
            glProgram.setFloatUniform("uZoom", zoomUniform)

            val animMask = if (mask.keyframes.isNotEmpty()) {
                ClipMaskAndCropMath.evaluateMaskAtTime(
                    mask = mask,
                    timeMs = ((presentationTimeUs / 1000.0) * clipSpeed).toLong()
                )
            } else null

            glProgram.setIntUniform("uMaskShape", maskShapeUniform)
            if (animMask != null) {
                val animRad = (-animMask.rotationDegrees * PI / 180.0).toFloat()
                glProgram.setFloatUniform("uMaskCx", 0.5f + animMask.centerX.coerceIn(-1f, 1f) * 0.5f)
                glProgram.setFloatUniform("uMaskCy", 0.5f + animMask.centerY.coerceIn(-1f, 1f) * 0.5f)
                glProgram.setFloatUniform("uMaskW", animMask.width.coerceIn(0.05f, 1.5f) * 0.5f)
                glProgram.setFloatUniform("uMaskH", animMask.height.coerceIn(0.05f, 1.5f) * 0.5f)
                glProgram.setFloatUniform("uMaskCos", cos(animRad))
                glProgram.setFloatUniform("uMaskSin", sin(animRad))
                glProgram.setFloatUniform("uMaskFeather", animMask.feather.coerceIn(0.003f, 0.35f))
            } else {
                glProgram.setFloatUniform("uMaskCx", maskCxUniform)
                glProgram.setFloatUniform("uMaskCy", maskCyUniform)
                glProgram.setFloatUniform("uMaskW", maskWUniform)
                glProgram.setFloatUniform("uMaskH", maskHUniform)
                glProgram.setFloatUniform("uMaskCos", maskCosUniform)
                glProgram.setFloatUniform("uMaskSin", maskSinUniform)
                glProgram.setFloatUniform("uMaskFeather", maskFeatherUniform)
            }
            glProgram.setFloatUniform("uMaskCorner", maskCornerUniform)
            glProgram.setIntUniform("uMaskInvert", maskInvertUniform)

            glProgram.setFloatUniform("uOpacity", opacity)
            glProgram.setIntUniform("uBgMode", bgModeUniform)
            glProgram.setFloatsUniform("uBgColor", bgColorUniform)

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
            uniform float uAspect;

            uniform float uCropLeft;
            uniform float uCropRight;
            uniform float uCropTop;
            uniform float uCropBottom;
            uniform float uCropCos;
            uniform float uCropSin;
            uniform float uFlipX;
            uniform float uFlipY;
            uniform float uZoom;

            uniform int uMaskShape;
            uniform float uMaskCx;
            uniform float uMaskCy;
            uniform float uMaskW;
            uniform float uMaskH;
            uniform float uMaskCos;
            uniform float uMaskSin;
            uniform float uMaskFeather;
            uniform float uMaskCorner;
            uniform int uMaskInvert;

            uniform float uOpacity;
            uniform int uBgMode;
            uniform vec3 uBgColor;

            varying vec2 vTexSamplingCoord;

            vec3 sampleBackground(vec2 uv) {
              if (uBgMode == 1) {
                return uBgColor;
              } else if (uBgMode == 2) {
                // Fast 9-tap soft gaussian-like blurred canvas backdrop
                vec2 o = vec2(0.014, 0.014 * uAspect);
                vec3 acc = texture2D(uTexSampler, uv).rgb * 0.24;
                acc += texture2D(uTexSampler, clamp(uv + vec2(o.x, 0.0), 0.0, 1.0)).rgb * 0.11;
                acc += texture2D(uTexSampler, clamp(uv - vec2(o.x, 0.0), 0.0, 1.0)).rgb * 0.11;
                acc += texture2D(uTexSampler, clamp(uv + vec2(0.0, o.y), 0.0, 1.0)).rgb * 0.11;
                acc += texture2D(uTexSampler, clamp(uv - vec2(0.0, o.y), 0.0, 1.0)).rgb * 0.11;
                acc += texture2D(uTexSampler, clamp(uv + o, 0.0, 1.0)).rgb * 0.08;
                acc += texture2D(uTexSampler, clamp(uv - o, 0.0, 1.0)).rgb * 0.08;
                acc += texture2D(uTexSampler, clamp(uv + vec2(o.x, -o.y), 0.0, 1.0)).rgb * 0.08;
                acc += texture2D(uTexSampler, clamp(uv + vec2(-o.x, o.y), 0.0, 1.0)).rgb * 0.08;
                return acc * 0.72;
              }
              return vec3(0.0);
            }

            float evaluateMaskAlpha(vec2 uv) {
              if (uMaskShape == 0) return 1.0;

              vec2 d = uv - vec2(uMaskCx, uMaskCy);
              d.x *= uAspect;
              vec2 r = vec2(
                d.x * uMaskCos - d.y * uMaskSin,
                d.x * uMaskSin + d.y * uMaskCos
              );

              float hw = max(uMaskW * uAspect, 0.001);
              float hh = max(uMaskH, 0.001);
              float sdf = -1.0;

              if (uMaskShape == 1) {
                // Split (Horizontal divider)
                sdf = -r.y;
              } else if (uMaskShape == 2) {
                // Filmstrip (Parallel mirror band)
                sdf = abs(r.y) - hh;
              } else if (uMaskShape == 3) {
                // Circle / Ellipse
                vec2 n = vec2(r.x / hw, r.y / hh);
                sdf = (length(n) - 1.0) * min(hw, hh);
              } else if (uMaskShape == 4) {
                // Rounded Rectangle
                float rad = uMaskCorner * min(hw, hh) * 2.0;
                vec2 b = max(vec2(hw - rad, hh - rad), vec2(0.001));
                vec2 q = abs(r) - b;
                sdf = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - rad;
              } else if (uMaskShape == 5) {
                // Heart
                float sc = max(min(hw, hh), 0.001);
                vec2 p = vec2(abs(r.x / sc) * 1.15, (r.y / sc) * 1.15 + 0.30);
                float a = p.x * p.x + p.y * p.y - 0.55;
                sdf = (a * a * a - p.x * p.x * p.y * p.y * p.y) * 0.35;
              } else if (uMaskShape == 6) {
                // 5-Point Star
                float sc = max(min(hw, hh), 0.001);
                vec2 p = r / sc;
                float ang = atan(p.y, p.x);
                float rad = length(p);
                float starR = 0.68 + 0.32 * cos(5.0 * ang - 1.5707963);
                sdf = (rad - starR) * sc;
              }

              float alpha = 1.0 - smoothstep(-uMaskFeather, uMaskFeather, sdf);
              if (uMaskInvert == 1) {
                alpha = 1.0 - alpha;
              }
              return clamp(alpha, 0.0, 1.0);
            }

            void main() {
              vec2 uv = vTexSamplingCoord;

              // 1. Apply Flip H/V, Zoom, and Rotation (90-step + straighten) around center
              vec2 p = uv - vec2(0.5, 0.5);
              p.x *= uFlipX;
              p.y *= uFlipY;
              p /= max(uZoom, 0.2);

              vec2 aspectP = vec2(p.x * uAspect, p.y);
              vec2 rotP = vec2(
                aspectP.x * uCropCos + aspectP.y * uCropSin,
                -aspectP.x * uCropSin + aspectP.y * uCropCos
              );
              vec2 sampleUv = vec2(rotP.x / max(uAspect, 0.01), rotP.y) + vec2(0.5, 0.5);

              // 2. Map cropped sub-rectangle to fill output cleanly
              float spanX = max(1.0 - uCropLeft - uCropRight, 0.10);
              float spanY = max(1.0 - uCropTop - uCropBottom, 0.10);
              vec2 croppedUv = vec2(
                uCropLeft + sampleUv.x * spanX,
                uCropBottom + sampleUv.y * spanY
              );

              vec3 bg = sampleBackground(uv);
              bool inBounds = croppedUv.x >= 0.0 && croppedUv.x <= 1.0 &&
                              croppedUv.y >= 0.0 && croppedUv.y <= 1.0;

              if (!inBounds) {
                gl_FragColor = vec4(bg, 1.0);
                return;
              }

              vec4 src = texture2D(uTexSampler, croppedUv);
              float maskAlpha = evaluateMaskAlpha(uv) * clamp(uOpacity, 0.0, 1.0);
              vec3 finalRgb = mix(bg, src.rgb, maskAlpha);
              gl_FragColor = vec4(finalRgb, src.a);
            }
        """
    }
}
