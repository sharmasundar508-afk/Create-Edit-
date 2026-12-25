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
import com.example.model.ColorGradingConfig
import com.example.model.ColorLutPreset
import com.example.model.HslColorChannel
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Real-time 60fps OpenGL ES 2.0 Color Grading & LUT Studio GlEffect.
 * Runs in a single GPU pass for both live preview and 4K 60fps export:
 * - Basic Light & Color & Detail/Finish (18 sliders)
 * - 8-Channel HSL Color Mixer (Red..Magenta)
 * - RGB & Luma 5-Point Tone Curves
 * - 3-Way Color Wheels (Lift / Gamma / Gain)
 * - 7 Cinematic LUT presets + Custom .cube LUT profile
 * - Real-time Before/After Split-Screen Wipe and Hold-to-Compare bypass
 */
@UnstableApi
class ColorGradingGlEffect(
    private val config: ColorGradingConfig,
    private val compareBypass: Boolean = false,
    private val splitCompareX: Float? = null,
    private val clipSpeed: Float = 1.0f
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return ColorGradingShaderProgram(
            useHdr = useHdr,
            config = config,
            compareBypass = compareBypass,
            splitCompareX = splitCompareX,
            clipSpeed = clipSpeed.coerceIn(0.25f, 4.0f)
        )
    }

    private class ColorGradingShaderProgram(
        useHdr: Boolean,
        private val config: ColorGradingConfig,
        private val compareBypass: Boolean,
        private val splitCompareX: Float?,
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

        private var texelW = 1f / 1080f
        private var texelH = 1f / 1920f

        // Precompute flat uniform arrays once per shader instance (zero per-frame allocations)
        private val hslHue = FloatArray(8)
        private val hslSat = FloatArray(8)
        private val hslLum = FloatArray(8)
        private val masterPts = config.masterCurve.asList().toFloatArray()
        private val redPts = config.redCurve.asList().toFloatArray()
        private val greenPts = config.greenCurve.asList().toFloatArray()
        private val bluePts = config.blueCurve.asList().toFloatArray()
        private val customLutR = (config.customCubeLut?.redCurve?.asList() ?: listOf(0f, 0.25f, 0.5f, 0.75f, 1f)).toFloatArray()
        private val customLutG = (config.customCubeLut?.greenCurve?.asList() ?: listOf(0f, 0.25f, 0.5f, 0.75f, 1f)).toFloatArray()
        private val customLutB = (config.customCubeLut?.blueCurve?.asList() ?: listOf(0f, 0.25f, 0.5f, 0.75f, 1f)).toFloatArray()

        init {
            HslColorChannel.entries.forEachIndexed { idx, ch ->
                val adj = config.hslFor(ch)
                hslHue[idx] = adj.hueShift
                hslSat[idx] = adj.saturation
                hslLum[idx] = adj.luminance
            }
        }

        // Pre-allocated uniform arrays (eliminates 22 heap allocations per video frame at 60fps)
        private val texelSizeUniform = floatArrayOf(1f / 1080f, 1f / 1920f)
        private val lightAUniform = floatArrayOf(config.brightness, config.contrast, config.exposure, config.brilliance)
        private val lightBUniform = floatArrayOf(config.highlights, config.shadows, config.whites, config.blacks)
        private val colorAUniform = floatArrayOf(config.saturation, config.vibrance, config.temperature, config.tint)
        private val colorBUniform = floatArrayOf(config.hue, config.sharpen, config.clarity, config.fade)
        private val finishUniform = floatArrayOf(config.vignette, config.filmGrain)
        private val beautyUniform = floatArrayOf(
            config.skinSmooth.coerceIn(0f, 1f),
            config.skinBrighten.coerceIn(0f, 1f),
            config.faceRelight.coerceIn(0f, 1f),
            config.teethWhiten.coerceIn(0f, 1f)
        )
        private val hslHue0Uniform = floatArrayOf(hslHue[0], hslHue[1], hslHue[2], hslHue[3])
        private val hslHue1Uniform = floatArrayOf(hslHue[4], hslHue[5], hslHue[6], hslHue[7])
        private val hslSat0Uniform = floatArrayOf(hslSat[0], hslSat[1], hslSat[2], hslSat[3])
        private val hslSat1Uniform = floatArrayOf(hslSat[4], hslSat[5], hslSat[6], hslSat[7])
        private val hslLum0Uniform = floatArrayOf(hslLum[0], hslLum[1], hslLum[2], hslLum[3])
        private val hslLum1Uniform = floatArrayOf(hslLum[4], hslLum[5], hslLum[6], hslLum[7])
        private val curveM0Uniform = floatArrayOf(masterPts[0], masterPts[1], masterPts[2], masterPts[3])
        private val curveR0Uniform = floatArrayOf(redPts[0], redPts[1], redPts[2], redPts[3])
        private val curveG0Uniform = floatArrayOf(greenPts[0], greenPts[1], greenPts[2], greenPts[3])
        private val curveB0Uniform = floatArrayOf(bluePts[0], bluePts[1], bluePts[2], bluePts[3])
        private val liftUniform = floatArrayOf(config.liftWheel.r, config.liftWheel.g, config.liftWheel.b, config.liftWheel.luma)
        private val gammaUniform = floatArrayOf(config.gammaWheel.r, config.gammaWheel.g, config.gammaWheel.b, config.gammaWheel.luma)
        private val gainUniform = floatArrayOf(config.gainWheel.r, config.gainWheel.g, config.gainWheel.b, config.gainWheel.luma)
        private val customLutR0Uniform = floatArrayOf(customLutR[0], customLutR[1], customLutR[2], customLutR[3])
        private val customLutG0Uniform = floatArrayOf(customLutG[0], customLutG[1], customLutG[2], customLutG[3])
        private val customLutB0Uniform = floatArrayOf(customLutB[0], customLutB[1], customLutB[2], customLutB[3])
        private val customLutScaleUniform = floatArrayOf(
            config.customCubeLut?.matrixScaleR ?: 1f,
            config.customCubeLut?.matrixScaleG ?: 1f,
            config.customCubeLut?.matrixScaleB ?: 1f,
            config.customCubeLut?.saturationBoost ?: 0f
        )

        private var customLutTexId: Int = 0
        private var customLutCubeSize: Float = 0f

        init {
            if (config.lutPreset == ColorLutPreset.CUSTOM_CUBE) {
                val atlas = CubeLut3dAtlasCache.getOrLoad(config.customCubeLut?.cubeFilePath)
                if (atlas != null) {
                    val texIds = IntArray(1)
                    GLES20.glGenTextures(1, texIds, 0)
                    if (texIds[0] != 0) {
                        customLutTexId = texIds[0]
                        customLutCubeSize = atlas.cubeSize.toFloat()
                        val buf = ByteBuffer.allocateDirect(atlas.rgbaBytes.size)
                            .order(ByteOrder.nativeOrder())
                            .put(atlas.rgbaBytes)
                        buf.position(0)
                        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, customLutTexId)
                        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
                        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
                        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
                        GLES20.glTexImage2D(
                            GLES20.GL_TEXTURE_2D,
                            0,
                            GLES20.GL_RGBA,
                            atlas.textureWidth,
                            atlas.textureHeight,
                            0,
                            GLES20.GL_RGBA,
                            GLES20.GL_UNSIGNED_BYTE,
                            buf
                        )
                    }
                }
            }
        }

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            val w = inputWidth.coerceAtLeast(2)
            val h = inputHeight.coerceAtLeast(2)
            texelSizeUniform[0] = 1f / w.toFloat()
            texelSizeUniform[1] = 1f / h.toFloat()
            return Size(w, h)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            if (config.keyframes.isNotEmpty()) {
                val evaluated = config.evaluateAtTime(((presentationTimeUs / 1000.0) * clipSpeed).toLong())
                lightAUniform[0] = evaluated.brightness
                lightAUniform[1] = evaluated.contrast
                lightAUniform[2] = evaluated.exposure
                lightBUniform[0] = evaluated.highlights
                lightBUniform[1] = evaluated.shadows
                colorAUniform[0] = evaluated.saturation
                colorAUniform[1] = evaluated.vibrance
                colorAUniform[2] = evaluated.temperature
                colorAUniform[3] = evaluated.tint
                glProgram.use()
                glProgram.setFloatUniform("uLutIntensity", evaluated.lutIntensity.coerceIn(0f, 1f))
            } else {
                glProgram.use()
                glProgram.setFloatUniform("uLutIntensity", config.lutIntensity.coerceIn(0f, 1f))
            }
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatsUniform("uTexelSize", texelSizeUniform)
            glProgram.setFloatUniform("uTimeSec", (presentationTimeUs / 1_000_000.0).toFloat())
            glProgram.setIntUniform("uBypass", if (compareBypass) 1 else 0)
            glProgram.setFloatUniform("uSplitX", splitCompareX ?: -1f)

            glProgram.setFloatsUniform("uLightA", lightAUniform)
            glProgram.setFloatsUniform("uLightB", lightBUniform)
            glProgram.setFloatsUniform("uColorA", colorAUniform)
            glProgram.setFloatsUniform("uColorB", colorBUniform)
            glProgram.setFloatsUniform("uFinish", finishUniform)
            glProgram.setFloatsUniform("uBeauty", beautyUniform)

            glProgram.setFloatsUniform("uHslHue0", hslHue0Uniform)
            glProgram.setFloatsUniform("uHslHue1", hslHue1Uniform)
            glProgram.setFloatsUniform("uHslSat0", hslSat0Uniform)
            glProgram.setFloatsUniform("uHslSat1", hslSat1Uniform)
            glProgram.setFloatsUniform("uHslLum0", hslLum0Uniform)
            glProgram.setFloatsUniform("uHslLum1", hslLum1Uniform)

            glProgram.setFloatsUniform("uCurveM0", curveM0Uniform)
            glProgram.setFloatUniform("uCurveM4", masterPts[4])
            glProgram.setFloatsUniform("uCurveR0", curveR0Uniform)
            glProgram.setFloatUniform("uCurveR4", redPts[4])
            glProgram.setFloatsUniform("uCurveG0", curveG0Uniform)
            glProgram.setFloatUniform("uCurveG4", greenPts[4])
            glProgram.setFloatsUniform("uCurveB0", curveB0Uniform)
            glProgram.setFloatUniform("uCurveB4", bluePts[4])

            glProgram.setFloatsUniform("uLift", liftUniform)
            glProgram.setFloatsUniform("uGamma", gammaUniform)
            glProgram.setFloatsUniform("uGain", gainUniform)

            glProgram.setIntUniform("uLutId", config.lutPreset.shaderId)
            glProgram.setFloatsUniform("uCustomLutR0", customLutR0Uniform)
            glProgram.setFloatUniform("uCustomLutR4", customLutR[4])
            glProgram.setFloatsUniform("uCustomLutG0", customLutG0Uniform)
            glProgram.setFloatUniform("uCustomLutG4", customLutG[4])
            glProgram.setFloatsUniform("uCustomLutB0", customLutB0Uniform)
            glProgram.setFloatUniform("uCustomLutB4", customLutB[4])
            glProgram.setFloatsUniform("uCustomLutScale", customLutScaleUniform)
            val has3dLut = customLutTexId != 0 && customLutCubeSize >= 2f
            glProgram.setIntUniform("uHas3dLutTex", if (has3dLut) 1 else 0)
            glProgram.setFloatUniform("uLutAtlasSize", if (has3dLut) customLutCubeSize else 16f)
            glProgram.setSamplerTexIdUniform("uCustomLutTex", if (has3dLut) customLutTexId else inputTexId, 1)

            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }

        override fun release() {
            runCatching { super.release() }
            if (customLutTexId != 0) {
                runCatching { GLES20.glDeleteTextures(1, intArrayOf(customLutTexId), 0) }
                customLutTexId = 0
            }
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
            uniform vec2 uTexelSize;
            uniform float uTimeSec;
            uniform int uBypass;
            uniform float uSplitX;

            uniform vec4 uLightA; // brightness, contrast, exposure, brilliance
            uniform vec4 uLightB; // highlights, shadows, whites, blacks
            uniform vec4 uColorA; // saturation, vibrance, temperature, tint
            uniform vec4 uColorB; // hue, sharpen, clarity, fade
            uniform vec2 uFinish; // vignette, filmGrain
            uniform vec4 uBeauty; // skinSmooth, skinBrighten, faceRelight, teethWhiten

            uniform vec4 uHslHue0;
            uniform vec4 uHslHue1;
            uniform vec4 uHslSat0;
            uniform vec4 uHslSat1;
            uniform vec4 uHslLum0;
            uniform vec4 uHslLum1;

            uniform vec4 uCurveM0;
            uniform float uCurveM4;
            uniform vec4 uCurveR0;
            uniform float uCurveR4;
            uniform vec4 uCurveG0;
            uniform float uCurveG4;
            uniform vec4 uCurveB0;
            uniform float uCurveB4;

            uniform vec4 uLift;
            uniform vec4 uGamma;
            uniform vec4 uGain;

            uniform int uLutId;
            uniform float uLutIntensity;
            uniform vec4 uCustomLutR0;
            uniform float uCustomLutR4;
            uniform vec4 uCustomLutG0;
            uniform float uCustomLutG4;
            uniform vec4 uCustomLutB0;
            uniform float uCustomLutB4;
            uniform vec4 uCustomLutScale;
            uniform sampler2D uCustomLutTex;
            uniform int uHas3dLutTex;
            uniform float uLutAtlasSize;

            varying vec2 vTexSamplingCoord;

            vec3 sample3dLutAtlas(vec3 col) {
              vec3 c = clamp(col, 0.0, 1.0);
              float n = max(uLutAtlasSize, 2.0);
              float maxIdx = n - 1.0;
              float bScaled = c.b * maxIdx;
              float b0 = floor(bScaled);
              float b1 = min(b0 + 1.0, maxIdx);
              float bf = bScaled - b0;

              float atlasW = n * n;
              float rCoord = c.r * maxIdx + 0.5;
              float gCoord = (c.g * maxIdx + 0.5) / n;
              vec2 uv0 = vec2((b0 * n + rCoord) / atlasW, gCoord);
              vec2 uv1 = vec2((b1 * n + rCoord) / atlasW, gCoord);

              vec3 s0 = texture2D(uCustomLutTex, uv0).rgb;
              vec3 s1 = texture2D(uCustomLutTex, uv1).rgb;
              return mix(s0, s1, bf);
            }

            float rand(vec2 co) {
              return fract(sin(dot(co.xy, vec2(12.9898, 78.233))) * 43758.5453);
            }

            float evalCurve5(float x, float c0, float c1, float c2, float c3, float c4) {
              float cx = clamp(x, 0.0, 1.0) * 4.0;
              if (cx < 1.0) return mix(c0, c1, smoothstep(0.0, 1.0, cx));
              if (cx < 2.0) return mix(c1, c2, smoothstep(0.0, 1.0, cx - 1.0));
              if (cx < 3.0) return mix(c2, c3, smoothstep(0.0, 1.0, cx - 2.0));
              return mix(c3, c4, smoothstep(0.0, 1.0, cx - 3.0));
            }

            vec3 rgb2hsv(vec3 c) {
              vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
              vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
              vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
              float d = q.x - min(q.w, q.y);
              float e = 1.0e-5;
              return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
            }

            vec3 hsv2rgb(vec3 c) {
              vec3 p = abs(fract(c.xxx + vec3(1.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0);
              return c.z * mix(vec3(1.0), clamp(p - 1.0, 0.0, 1.0), c.y);
            }

            float hueWeight(float h, float center, float width) {
              float d = abs(h - center);
              d = min(d, 1.0 - d);
              return smoothstep(width, 0.0, d);
            }

            vec3 applyLutPreset(vec3 col, int lutId) {
              float luma = dot(col, vec3(0.2126, 0.7152, 0.0722));
              if (lutId == 1) {
                // Cinematic Teal & Orange
                vec3 shadowsTint = vec3(0.0, 0.16, 0.22);
                vec3 highsTint = vec3(0.24, 0.10, -0.04);
                vec3 graded = col + mix(shadowsTint, highsTint, smoothstep(0.15, 0.85, luma)) * 0.65;
                graded = (graded - 0.5) * 1.16 + 0.5;
                return clamp(graded, 0.0, 1.0);
              } else if (lutId == 2) {
                // Moody Dark
                vec3 graded = pow(clamp(col, 0.0, 1.0), vec3(1.18)) * vec3(0.92, 0.96, 1.04);
                graded = mix(vec3(luma), graded, 0.72);
                return clamp(graded - 0.03, 0.0, 1.0);
              } else if (lutId == 3) {
                // Warm Vintage
                vec3 graded = col * vec3(1.10, 1.02, 0.84) + vec3(0.04, 0.02, 0.01);
                graded = mix(vec3(luma), graded, 0.78);
                return clamp(graded, 0.0, 1.0);
              } else if (lutId == 4) {
                // Crisp Vlog
                vec3 graded = (col - 0.5) * 1.12 + 0.52;
                graded = mix(vec3(luma), graded, 1.18) * vec3(1.01, 1.02, 1.04);
                return clamp(graded, 0.0, 1.0);
              } else if (lutId == 5) {
                // B&W Noir
                float bw = smoothstep(0.06, 0.94, luma);
                bw = (bw - 0.5) * 1.32 + 0.5;
                return vec3(clamp(bw, 0.0, 1.0));
              } else if (lutId == 6) {
                // Anime Vibrant
                vec3 graded = mix(vec3(luma), col, 1.42) * vec3(1.04, 1.03, 1.08);
                graded = (graded - 0.5) * 1.14 + 0.51;
                return clamp(graded, 0.0, 1.0);
              } else if (lutId == 7) {
                // Golden Hour
                vec3 graded = col * vec3(1.16, 1.03, 0.80) + vec3(0.03, 0.015, 0.0);
                graded = mix(vec3(luma), graded, 1.15);
                return clamp(graded, 0.0, 1.0);
              } else if (lutId == 8) {
                // Custom .cube 3D LUT (trilinear GPU texture atlas when present, else 5-point RGB curve fallback)
                if (uHas3dLutTex == 1) {
                  return sample3dLutAtlas(col);
                }
                vec3 mapped;
                mapped.r = evalCurve5(col.r, uCustomLutR0.x, uCustomLutR0.y, uCustomLutR0.z, uCustomLutR0.w, uCustomLutR4);
                mapped.g = evalCurve5(col.g, uCustomLutG0.x, uCustomLutG0.y, uCustomLutG0.z, uCustomLutG0.w, uCustomLutG4);
                mapped.b = evalCurve5(col.b, uCustomLutB0.x, uCustomLutB0.y, uCustomLutB0.z, uCustomLutB0.w, uCustomLutB4);
                mapped *= uCustomLutScale.rgb;
                float ml = dot(mapped, vec3(0.2126, 0.7152, 0.0722));
                mapped = mix(vec3(ml), mapped, 1.0 + uCustomLutScale.a);
                return clamp(mapped, 0.0, 1.0);
              } else if (lutId == 9) {
                // Kodak 2383 35mm Print Film (rich S-curve contrast, emerald-teal shadows, creamy warm highlights)
                vec3 film = smoothstep(0.03, 0.97, col);
                film = mix(col, film, 0.68);
                vec3 shTint = vec3(0.0, 0.07, 0.09);
                vec3 hiTint = vec3(0.11, 0.05, -0.04);
                film += mix(shTint, hiTint, smoothstep(0.18, 0.82, luma));
                return clamp((film - 0.5) * 1.14 + 0.5, 0.0, 1.0);
              } else if (lutId == 10) {
                // ARRI Alexa Rec.709 (filmic highlight roll-off + balanced organic skin midtones)
                vec3 lifted = pow(clamp(col, 0.0, 1.0), vec3(0.94));
                vec3 roll = lifted / (1.0 + max(vec3(0.0), lifted - 0.72) * 0.55);
                roll *= vec3(1.03, 1.01, 0.96);
                float rl = dot(roll, vec3(0.2126, 0.7152, 0.0722));
                return clamp(mix(vec3(rl), roll, 1.10), 0.0, 1.0);
              } else if (lutId == 11) {
                // Bleach Bypass (gritty high-contrast silver-retained cinema look)
                vec3 desat = mix(vec3(luma), col, 0.36);
                vec3 contrasty = (desat - 0.5) * 1.38 + 0.49;
                vec3 steel = contrasty * vec3(0.96, 0.99, 1.04);
                return clamp(steel, 0.0, 1.0);
              } else if (lutId == 12) {
                // Cyberpunk 2099 (deep indigo-cyan shadows, electric magenta-amber highlights)
                vec3 shTint = vec3(0.02, 0.14, 0.28);
                vec3 hiTint = vec3(0.26, -0.02, 0.18);
                vec3 graded = col + mix(shTint, hiTint, smoothstep(0.22, 0.78, luma)) * 0.72;
                float gl = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                graded = mix(vec3(gl), graded, 1.28);
                return clamp((graded - 0.5) * 1.18 + 0.5, 0.0, 1.0);
              } else if (lutId == 13) {
                // A24 Matte Film (creamy lifted blacks, organic warm earth midtones, gentle shoulder)
                vec3 mat = col * 0.88 + vec3(0.055, 0.048, 0.042);
                mat *= vec3(1.05, 1.01, 0.93);
                float ml = dot(mat, vec3(0.2126, 0.7152, 0.0722));
                return clamp(mix(vec3(ml), mat, 0.86), 0.0, 1.0);
              }
              return col;
            }

            void main() {
              vec2 uv = vTexSamplingCoord;
              vec4 src = texture2D(uTexSampler, uv);

              if (uBypass == 1) {
                gl_FragColor = src;
                return;
              }
              // Split-screen Before/After comparison (left = original, right = graded)
              if (uSplitX >= 0.0) {
                if (abs(uv.x - uSplitX) < 0.003) {
                  gl_FragColor = vec4(0.0, 0.90, 1.0, 1.0);
                  return;
                }
                if (uv.x < uSplitX) {
                  gl_FragColor = src;
                  return;
                }
              }

              vec3 col = src.rgb;

              // 1. Sharpen & Clarity (local unsharp contrast)
              float sharpenAmt = uColorB.y;
              float clarityAmt = uColorB.z;
              if (sharpenAmt > 0.01 || abs(clarityAmt) > 0.01) {
                vec3 n1 = texture2D(uTexSampler, uv + vec2(uTexelSize.x, 0.0)).rgb;
                vec3 n2 = texture2D(uTexSampler, uv - vec2(uTexelSize.x, 0.0)).rgb;
                vec3 n3 = texture2D(uTexSampler, uv + vec2(0.0, uTexelSize.y)).rgb;
                vec3 n4 = texture2D(uTexSampler, uv - vec2(0.0, uTexelSize.y)).rgb;
                vec3 blur = (n1 + n2 + n3 + n4) * 0.25;
                vec3 detail = col - blur;
                col += detail * (sharpenAmt * 1.45 + clarityAmt * 0.75);
              }

              // 2. Photographic Exposure (EV with soft highlight shoulder), Brightness, Contrast, Brilliance
              float evMult = pow(2.0, uLightA.z * 1.5);
              col *= evMult;
              if (uLightA.z > 0.02) {
                vec3 excess = max(vec3(0.0), col - vec3(0.82));
                col = min(col, vec3(0.82)) + excess / (1.0 + excess * 1.15);
              }
              col += uLightA.x * 0.35;
              col = (col - 0.5) * (1.0 + uLightA.y * 0.85) + 0.5;
              float luma = dot(clamp(col, 0.0, 1.0), vec3(0.2126, 0.7152, 0.0722));
              // Brilliance lifts mid-shadows and adds sparkle
              col += uLightA.w * 0.22 * (1.0 - abs(luma - 0.42) * 1.6);

              // 3. Highlights, Shadows, Whites, Blacks
              float shadowMask = pow(clamp(1.0 - luma, 0.0, 1.0), 2.0);
              float highMask = pow(clamp(luma, 0.0, 1.0), 2.0);
              col += uLightB.y * 0.32 * shadowMask;
              col += uLightB.x * 0.32 * highMask;
              col += uLightB.z * 0.22 * smoothstep(0.65, 1.0, luma);
              col += uLightB.w * 0.22 * (1.0 - smoothstep(0.0, 0.35, luma));

              // 4. Temperature & Tint
              col.r += uColorA.z * 0.14;
              col.b -= uColorA.z * 0.14;
              col.g -= uColorA.w * 0.12;
              col.r += uColorA.w * 0.06;
              col.b += uColorA.w * 0.06;

              col = clamp(col, 0.0, 1.0);

              // 5. Saturation, Vibrance, Global Hue + 8-Channel HSL Mixer
              vec3 hsv = rgb2hsv(col);
              hsv.x = fract(hsv.x + uColorB.x * 0.5);
              // Vibrance boosts muted tones more than already-saturated tones
              float vibBoost = uColorA.y * (1.0 - hsv.y) * 0.85;
              hsv.y = clamp(hsv.y * (1.0 + uColorA.x) + vibBoost, 0.0, 1.0);

              // 8-Channel HSL centers: Red(0), Orange(0.083), Yellow(0.167), Green(0.333), Cyan(0.5), Blue(0.667), Purple(0.778), Magenta(0.889)
              float satGate = smoothstep(0.05, 0.25, hsv.y);
              vec4 w0 = vec4(
                hueWeight(hsv.x, 0.000, 0.11),
                hueWeight(hsv.x, 0.083, 0.11),
                hueWeight(hsv.x, 0.167, 0.11),
                hueWeight(hsv.x, 0.333, 0.11)
              ) * satGate;
              vec4 w1 = vec4(
                hueWeight(hsv.x, 0.500, 0.11),
                hueWeight(hsv.x, 0.667, 0.11),
                hueWeight(hsv.x, 0.778, 0.11),
                hueWeight(hsv.x, 0.889, 0.11)
              ) * satGate;
              float dH = dot(uHslHue0, w0) + dot(uHslHue1, w1);
              float dS = dot(uHslSat0, w0) + dot(uHslSat1, w1);
              float dL = dot(uHslLum0, w0) + dot(uHslLum1, w1);
              hsv.x = fract(hsv.x + dH * 0.12);
              hsv.y = clamp(hsv.y * (1.0 + dS), 0.0, 1.0);
              hsv.z = clamp(hsv.z + dL * 0.28, 0.0, 1.0);
              col = hsv2rgb(hsv);

              // 6. RGB & Luma 5-Point Tone Curves
              col.r = evalCurve5(col.r, uCurveR0.x, uCurveR0.y, uCurveR0.z, uCurveR0.w, uCurveR4);
              col.g = evalCurve5(col.g, uCurveG0.x, uCurveG0.y, uCurveG0.z, uCurveG0.w, uCurveG4);
              col.b = evalCurve5(col.b, uCurveB0.x, uCurveB0.y, uCurveB0.z, uCurveB0.w, uCurveB4);
              col.r = evalCurve5(col.r, uCurveM0.x, uCurveM0.y, uCurveM0.z, uCurveM0.w, uCurveM4);
              col.g = evalCurve5(col.g, uCurveM0.x, uCurveM0.y, uCurveM0.z, uCurveM0.w, uCurveM4);
              col.b = evalCurve5(col.b, uCurveM0.x, uCurveM0.y, uCurveM0.z, uCurveM0.w, uCurveM4);

              // 7. 3-Way Color Wheels (Lift / Gamma / Gain)
              float wl = dot(col, vec3(0.2126, 0.7152, 0.0722));
              float liftW = pow(1.0 - wl, 2.0);
              float midW = 1.0 - abs(wl - 0.5) * 2.0;
              float gainW = pow(wl, 2.0);
              col += (uLift.rgb * 0.26 + uLift.a * 0.18) * liftW;
              col += (uGamma.rgb * 0.26 + uGamma.a * 0.18) * max(midW, 0.0);
              col += (uGain.rgb * 0.28 + uGain.a * 0.18) * gainW;
              col = clamp(col, 0.0, 1.0);

              // 8. Cinematic LUTs & Custom .cube LUT
              if (uLutId > 0 && uLutIntensity > 0.01) {
                vec3 lutCol = applyLutPreset(col, uLutId);
                col = mix(col, lutCol, uLutIntensity);
              }

              // 9. Fade, Vignette & Film Grain
              if (uColorB.w > 0.01) {
                col = mix(col, col * 0.82 + vec3(0.12), uColorB.w);
              }
              if (uFinish.x > 0.01) {
                float d = distance(uv, vec2(0.5, 0.5));
                float vig = smoothstep(0.82, 0.26, d);
                col *= mix(1.0 - uFinish.x * 0.78, 1.0, vig);
              }
              if (uFinish.y > 0.01) {
                float grain = (rand(uv + fract(uTimeSec * 0.37)) - 0.5) * uFinish.y * 0.26;
                col = clamp(col + grain, 0.0, 1.0);
              }

              // 10. Portrait Face Beauty & Studio Relight (Skin-Tone-Aware GPU Pass)
              if (uBeauty.x > 0.01 || uBeauty.y > 0.01 || uBeauty.z > 0.01 || uBeauty.w > 0.01) {
                // YCbCr skin-tone probability mask
                float cbSkin = -0.1687 * col.r - 0.3313 * col.g + 0.5000 * col.b + 0.5;
                float crSkin =  0.5000 * col.r - 0.4187 * col.g - 0.0813 * col.b + 0.5;
                float skinProb = smoothstep(0.30, 0.38, cbSkin) * (1.0 - smoothstep(0.49, 0.55, cbSkin))
                               * smoothstep(0.51, 0.56, crSkin) * (1.0 - smoothstep(0.68, 0.74, crSkin));
                if (uBeauty.x > 0.01 && skinProb > 0.02) {
                  vec2 off = uTexelSize * (1.5 + uBeauty.x * 2.5);
                  vec3 s1 = texture2D(uTexSampler, uv + vec2(off.x, 0.0)).rgb;
                  vec3 s2 = texture2D(uTexSampler, uv - vec2(off.x, 0.0)).rgb;
                  vec3 s3 = texture2D(uTexSampler, uv + vec2(0.0, off.y)).rgb;
                  vec3 s4 = texture2D(uTexSampler, uv - vec2(0.0, off.y)).rgb;
                  vec3 avgSkin = (s1 + s2 + s3 + s4) * 0.25;
                  // Edge-preserving bilateral weight so eyes/brows stay sharp
                  float edgeDiff = length(col - avgSkin);
                  float bilat = smoothstep(0.18, 0.02, edgeDiff) * skinProb * uBeauty.x * 0.72;
                  col = mix(col, avgSkin, bilat);
                }
                if (uBeauty.y > 0.01 && skinProb > 0.02) {
                  col = mix(col, col + vec3(0.09, 0.075, 0.065) * uBeauty.y, skinProb);
                }
                if (uBeauty.z > 0.01) {
                  float centerDist = distance(uv, vec2(0.5, 0.42));
                  float keyLight = smoothstep(0.62, 0.10, centerDist) * uBeauty.z;
                  col += vec3(0.14, 0.13, 0.12) * keyLight;
                }
                if (uBeauty.w > 0.01) {
                  float lumW = dot(col, vec3(0.2126, 0.7152, 0.0722));
                  float satW = max(col.r, max(col.g, col.b)) - min(col.r, min(col.g, col.b));
                  float brightNeutral = smoothstep(0.55, 0.85, lumW) * (1.0 - smoothstep(0.10, 0.30, satW));
                  vec3 whiter = mix(col, vec3(lumW + 0.08), brightNeutral * uBeauty.w * 0.65);
                  col = whiter;
                }
              }

              gl_FragColor = vec4(clamp(col, 0.0, 1.0), src.a);
            }
        """
    }
}
