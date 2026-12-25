package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.model.BrandWatermarkConfig
import com.example.model.ProUltraClipEffects
import com.example.model.WatermarkCorner
import kotlin.math.roundToInt

/**
 * Real-time Media3 OpenGL ES 2.0 GPU shader implementing competitor flagship visual engines:
 * - Node Video-style 3D Particles (Rain, Snow, Fire Sparks, Gold Confetti, Fog, Neon Bokeh)
 * - Liquid Morph / Glass Shatter / Mesh Wave / Swirl Portal Warp VFX
 * - Freehand Pen Polygon Masking with soft feather & invert
 * - Face & Portrait Beauty Pro (bilateral skin smooth, face slim, eye brighten, lip tint, body elongate)
 * - Split-Screen & Collage Grid Layouts (2-Split, 3-Panel, 2x2 Quad, Diagonal)
 * - Live Audio Spectrum Visualizer Bars / Mirror Wave / Neon Ring / Pulse Line
 */
@UnstableApi
class ProUltraGlEffect(
    private val config: ProUltraClipEffects,
    private val audioEnergyPeaks: List<Float> = emptyList(),
    private val clipDurationMs: Long = 5_000L
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return ProUltraShaderProgram(config, audioEnergyPeaks, clipDurationMs, useHdr)
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return !config.hasVisualGpuEffect
    }
}

@UnstableApi
private class ProUltraShaderProgram(
    private val config: ProUltraClipEffects,
    private val audioEnergyPeaks: List<Float>,
    private val clipDurationMs: Long,
    useHdr: Boolean
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity= */ 1) {

    private var smoothedBeat = 0.35f

    private val glProgram: GlProgram

    init {
        try {
            glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)
            glProgram.setBufferAttribute(
                "aFramePosition",
                GlUtil.getNormalizedCoordinateBounds(),
                GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
            )
        } catch (e: Exception) {
            throw VideoFrameProcessingException("Failed to compile ProUltraGlEffect shaders", e)
        }
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)

            val timeSec = (presentationTimeUs / 1_000_000.0).toFloat()
            glProgram.setFloatUniform("uTime", timeSec)

            val p = config.particleVfx
            glProgram.setIntUniform("uParticleType", p.particleType.shaderId)
            glProgram.setFloatUniform("uParticleIntensity", p.particleIntensity.coerceIn(0f, 1f))
            glProgram.setFloatUniform("uParticleSpeed", p.particleSpeed.coerceIn(0.2f, 3f))
            glProgram.setIntUniform("uWarpType", p.warpType.shaderId)
            glProgram.setFloatUniform("uWarpStrength", p.warpStrength.coerceIn(0f, 1f))

            // Pen polygon mask (up to 12 points packed in 24 floats)
            val pts = p.penMaskPoints.take(12)
            val penFlat = FloatArray(24)
            pts.forEachIndexed { idx, pt ->
                penFlat[idx * 2] = pt.x.coerceIn(0f, 1f)
                penFlat[idx * 2 + 1] = 1f - pt.y.coerceIn(0f, 1f) // OpenGL Y-flip
            }
            glProgram.setIntUniform("uPenCount", if (pts.size >= 3) pts.size else 0)
            glProgram.setFloatsUniform("uPenPts", penFlat)
            glProgram.setFloatUniform("uPenFeather", p.penMaskFeather.coerceIn(0.005f, 0.25f))
            glProgram.setFloatUniform("uPenInvert", if (p.penMaskInvert) 1f else 0f)

            // Face Beauty Pro
            val b = config.faceBeauty
            glProgram.setFloatUniform("uSkinSmooth", b.skinSmooth.coerceIn(0f, 1f))
            glProgram.setFloatUniform("uFaceSlim", b.faceSlim.coerceIn(0f, 1f))
            glProgram.setFloatUniform("uEyeBrighten", b.eyeBrighten.coerceIn(0f, 1f))
            glProgram.setFloatUniform("uTeethWhiten", b.teethWhiten.coerceIn(0f, 1f))
            glProgram.setFloatUniform("uLipTint", b.lipTint.coerceIn(0f, 1f))
            glProgram.setFloatUniform("uBodyElongate", b.bodyElongate.coerceIn(0f, 1f))

            // Collage Grid
            val col = config.collageLayout
            glProgram.setIntUniform("uCollageMode", col.mode.shaderId)
            glProgram.setFloatUniform("uCollageBorder", col.borderWidth.coerceIn(0f, 0.05f))
            glProgram.setFloatsUniform("uCollageBorderColor", hexToRgb(col.borderColorHex))

            // Audio Spectrum Visualizer with real beat-reactive envelope
            val viz = config.audioVisualizer
            glProgram.setIntUniform("uVizStyle", viz.style.shaderId)
            glProgram.setFloatUniform("uVizSens", viz.sensitivity.coerceIn(0.1f, 1.5f))
            glProgram.setFloatUniform("uVizPosY", 1f - viz.verticalPosition.coerceIn(0.1f, 0.95f))
            glProgram.setFloatsUniform("uVizColorA", hexToRgb(viz.colorHex))
            glProgram.setFloatsUniform("uVizColorB", hexToRgb(viz.accentColorHex))

            val rawBeat = sampleAudioEnergy(presentationTimeUs)
            smoothedBeat = (smoothedBeat * 0.48f + rawBeat * 0.52f).coerceIn(0.12f, 1.25f)
            glProgram.setFloatUniform("uBeatLevel", smoothedBeat)

            // Beat-Reactive Zero-Keyframe VFX
            val br = config.beatReactive
            glProgram.setIntUniform("uBeatMode", br.mode.shaderId)
            glProgram.setFloatUniform("uBeatSens", br.sensitivity.coerceIn(0.1f, 1.5f))
            glProgram.setFloatUniform("uBeatThresh", br.threshold.coerceIn(0.15f, 0.90f))
            glProgram.setFloatsUniform("uBeatColor", hexToRgb(br.accentColorHex))
            glProgram.setFloatUniform("uBeatFlash", br.beatFlashAmount.coerceIn(0f, 1f))

            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (e: Exception) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        try {
            glProgram.delete()
        } catch (_: Exception) {
        }
    }

    private fun hexToRgb(argb: Long): FloatArray {
        val c = argb.toInt()
        return floatArrayOf(
            ((c shr 16) and 0xFF) / 255f,
            ((c shr 8) and 0xFF) / 255f,
            (c and 0xFF) / 255f
        )
    }

    private fun sampleAudioEnergy(presentationTimeUs: Long): Float {
        if (audioEnergyPeaks.isEmpty()) {
            val sec = presentationTimeUs / 1_000_000.0
            return (0.35 + 0.55 * kotlin.math.abs(kotlin.math.sin(sec * kotlin.math.PI * 2.1))).toFloat()
        }
        val durUs = (clipDurationMs.coerceAtLeast(300L) * 1000L).toFloat()
        val frac = ((presentationTimeUs.toFloat() / durUs).coerceIn(0f, 1f)) * audioEnergyPeaks.lastIndex
        val i0 = frac.toInt().coerceIn(0, audioEnergyPeaks.lastIndex)
        val i1 = (i0 + 1).coerceAtMost(audioEnergyPeaks.lastIndex)
        val alpha = (frac - i0).coerceIn(0f, 1f)
        val p0 = audioEnergyPeaks[i0]
        val p1 = audioEnergyPeaks[i1]
        return (0.18f + (p0 + (p1 - p0) * alpha).coerceIn(0f, 1f) * 1.05f)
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
            uniform float uTime;

            uniform int uParticleType;
            uniform float uParticleIntensity;
            uniform float uParticleSpeed;
            uniform int uWarpType;
            uniform float uWarpStrength;

            uniform int uPenCount;
            uniform float uPenPts[24];
            uniform float uPenFeather;
            uniform float uPenInvert;

            uniform float uSkinSmooth;
            uniform float uFaceSlim;
            uniform float uEyeBrighten;
            uniform float uTeethWhiten;
            uniform float uLipTint;
            uniform float uBodyElongate;

            uniform int uCollageMode;
            uniform float uCollageBorder;
            uniform vec3 uCollageBorderColor;

            uniform int uVizStyle;
            uniform float uVizSens;
            uniform float uVizPosY;
            uniform vec3 uVizColorA;
            uniform vec3 uVizColorB;
            uniform float uBeatLevel;

            uniform int uBeatMode;
            uniform float uBeatSens;
            uniform float uBeatThresh;
            uniform vec3 uBeatColor;
            uniform float uBeatFlash;

            varying vec2 vTexSamplingCoord;

            float hash12(vec2 p) {
                vec3 p3 = fract(vec3(p.xyx) * 0.1031);
                p3 += dot(p3, p3.yzx + 33.33);
                return fract((p3.x + p3.y) * p3.z);
            }

            vec2 applyCollageUv(vec2 uv, out float isBorder) {
                isBorder = 0.0;
                float bw = uCollageBorder;
                if (uCollageMode == 1) { // 2-Split Vertical
                    if (abs(uv.x - 0.5) < bw) isBorder = 1.0;
                    float sx = uv.x < 0.5 ? uv.x * 2.0 : (uv.x - 0.5) * 2.0;
                    return vec2(sx, uv.y);
                } else if (uCollageMode == 2) { // 2-Split Horizontal
                    if (abs(uv.y - 0.5) < bw) isBorder = 1.0;
                    float sy = uv.y < 0.5 ? uv.y * 2.0 : (uv.y - 0.5) * 2.0;
                    return vec2(uv.x, sy);
                } else if (uCollageMode == 3) { // 3-Panel Vertical Grid
                    if (abs(uv.x - 0.3333) < bw || abs(uv.x - 0.6666) < bw) isBorder = 1.0;
                    float sx = fract(uv.x * 3.0);
                    return vec2(sx, uv.y);
                } else if (uCollageMode == 4) { // 2x2 Quad
                    if (abs(uv.x - 0.5) < bw || abs(uv.y - 0.5) < bw) isBorder = 1.0;
                    return fract(uv * 2.0);
                } else if (uCollageMode == 5) { // Diagonal Cut
                    float d = (uv.x + uv.y) - 1.0;
                    if (abs(d) < bw * 1.4) isBorder = 1.0;
                    return d > 0.0 ? uv : vec2(1.0 - uv.x, uv.y);
                }
                return uv;
            }

            vec2 applyWarpUv(vec2 uv) {
                if (uWarpType == 0 || uWarpStrength <= 0.001) return uv;
                float s = uWarpStrength * 0.06;
                if (uWarpType == 1) { // Liquid Morph
                    uv.x += sin(uv.y * 12.0 + uTime * 3.2) * s;
                    uv.y += cos(uv.x * 12.0 + uTime * 2.7) * s;
                } else if (uWarpType == 2) { // Shatter Glass facets
                    vec2 cell = floor(uv * 10.0);
                    float rnd = hash12(cell) - 0.5;
                    float rnd2 = hash12(cell + 7.1) - 0.5;
                    uv += vec2(rnd, rnd2) * uWarpStrength * 0.09;
                } else if (uWarpType == 3) { // Mesh Wave
                    uv.y += sin(uv.x * 16.0 - uTime * 4.0) * s * 1.1;
                } else if (uWarpType == 4) { // Swirl Portal
                    vec2 c = uv - 0.5;
                    float r = length(c);
                    float angle = (0.5 - r) * uWarpStrength * 3.5 * smoothstep(0.55, 0.0, r);
                    float cs = cos(angle);
                    float sn = sin(angle);
                    uv = vec2(c.x * cs - c.y * sn, c.x * sn + c.y * cs) + 0.5;
                }
                return clamp(uv, 0.001, 0.999);
            }

            float computePenMask(vec2 p) {
                if (uPenCount < 3) return 1.0;
                bool inside = false;
                float minDist = 10.0;
                for (int i = 0; i < 12; i++) {
                    if (i >= uPenCount) break;
                    int j = (i + uPenCount - 1) - ((i + uPenCount - 1) / uPenCount) * uPenCount;
                    vec2 pi = vec2(uPenPts[i * 2], uPenPts[i * 2 + 1]);
                    vec2 pj = vec2(uPenPts[j * 2], uPenPts[j * 2 + 1]);

                    bool cond = ((pi.y > p.y) != (pj.y > p.y)) &&
                        (p.x < (pj.x - pi.x) * (p.y - pi.y) / (pj.y - pi.y + 0.0001) + pi.x);
                    if (cond) inside = !inside;

                    vec2 e = pj - pi;
                    vec2 w = p - pi;
                    float t = clamp(dot(w, e) / max(dot(e, e), 0.0001), 0.0, 1.0);
                    minDist = min(minDist, length(w - e * t));
                }
                float signedD = inside ? minDist : -minDist;
                float mask = smoothstep(-uPenFeather, uPenFeather, signedD);
                return uPenInvert > 0.5 ? (1.0 - mask) : mask;
            }

            vec3 renderParticles(vec3 baseCol, vec2 uv) {
                if (uParticleType == 0 || uParticleIntensity <= 0.01) return baseCol;
                float t = uTime * uParticleSpeed;
                float inten = uParticleIntensity;

                if (uParticleType == 1) { // Cinema Rain
                    vec2 ruv = uv * vec2(26.0, 6.0);
                    ruv.x += uv.y * 4.5;
                    ruv.y += t * 9.0;
                    vec2 id = floor(ruv);
                    vec2 f = fract(ruv);
                    float rnd = hash12(id);
                    float drop = smoothstep(0.08, 0.0, abs(f.x - rnd)) * smoothstep(0.0, 0.3, f.y) * smoothstep(1.0, 0.5, f.y);
                    return mix(baseCol, vec3(0.75, 0.90, 1.0), drop * inten * 0.55);
                } else if (uParticleType == 2) { // Soft Snow
                    float snow = 0.0;
                    for (int l = 0; l < 2; l++) {
                        float scale = l == 0 ? 14.0 : 24.0;
                        vec2 suv = uv * scale + vec2(sin(t + uv.y * 4.0) * 0.35, t * (1.2 + float(l) * 0.5));
                        vec2 id = floor(suv);
                        vec2 f = fract(suv) - 0.5;
                        float rnd = hash12(id + float(l) * 19.0);
                        if (rnd > 0.45) {
                            float d = length(f - (vec2(rnd, fract(rnd * 7.3)) - 0.5) * 0.45);
                            snow += smoothstep(0.18, 0.03, d);
                        }
                    }
                    return baseCol + vec3(0.95, 0.98, 1.0) * clamp(snow, 0.0, 1.0) * inten * 0.75;
                } else if (uParticleType == 3) { // Fire Sparks rising
                    vec2 suv = uv * vec2(18.0, 12.0);
                    suv.y -= t * 3.8;
                    suv.x += sin(t * 2.5 + uv.y * 8.0) * 0.4;
                    vec2 id = floor(suv);
                    vec2 f = fract(suv) - 0.5;
                    float rnd = hash12(id);
                    float spark = rnd > 0.62 ? smoothstep(0.16, 0.02, length(f)) : 0.0;
                    return baseCol + vec3(1.0, 0.48, 0.10) * spark * inten * 1.15;
                } else if (uParticleType == 4) { // Gold / Neon Confetti
                    vec2 cuv = uv * vec2(15.0, 10.0) + vec2(sin(t * 2.0 + uv.y * 5.0) * 0.3, t * 2.6);
                    vec2 id = floor(cuv);
                    vec2 f = fract(cuv) - 0.5;
                    float rnd = hash12(id);
                    if (rnd > 0.68) {
                        float rect = step(abs(f.x), 0.14) * step(abs(f.y), 0.07 + 0.06 * sin(t * 6.0 + rnd * 12.0));
                        vec3 cCol = mix(vec3(1.0, 0.84, 0.2), vec3(0.0, 0.90, 1.0), fract(rnd * 9.7));
                        return mix(baseCol, cCol, rect * inten * 0.85);
                    }
                    return baseCol;
                } else if (uParticleType == 5) { // Atmospheric Cinema Fog
                    float fog = 0.5 + 0.5 * sin(uv.x * 4.0 + t * 0.7) * cos(uv.y * 3.0 - t * 0.5);
                    float bottomMask = smoothstep(0.75, 0.0, uv.y);
                    return mix(baseCol, vec3(0.78, 0.86, 0.96), fog * bottomMask * inten * 0.38);
                } else if (uParticleType == 6) { // Neon Bokeh Orbs
                    vec2 buv = uv * vec2(7.0, 5.0) + vec2(t * 0.25, -t * 0.18);
                    vec2 id = floor(buv);
                    vec2 f = fract(buv) - 0.5;
                    float rnd = hash12(id);
                    float orb = rnd > 0.55 ? smoothstep(0.38, 0.12, length(f)) : 0.0;
                    vec3 bCol = mix(vec3(0.0, 0.88, 1.0), vec3(0.88, 0.32, 1.0), fract(rnd * 5.3));
                    return baseCol + bCol * orb * inten * 0.42;
                }
                return baseCol;
            }

            vec3 renderVisualizer(vec3 baseCol, vec2 uv) {
                if (uVizStyle == 0) return baseCol;
                float t = uTime;
                float s = uVizSens * clamp(uBeatLevel, 0.20, 1.30);

                if (uVizStyle == 1) { // Beat-Driven Spectrum Bars
                    float bars = 24.0;
                    float idx = floor(uv.x * bars);
                    float cellX = fract(uv.x * bars);
                    float bandShape = 0.30 + 0.70 * abs(sin(t * 4.2 + idx * 0.65) * cos(t * 2.1 - idx * 0.31));
                    float energy = bandShape * 0.25 * s;
                    float dy = uv.y - uVizPosY;
                    if (dy >= 0.0 && dy <= energy && cellX > 0.18 && cellX < 0.82) {
                        vec3 barCol = mix(uVizColorA, uVizColorB, dy / max(energy, 0.001));
                        return mix(baseCol, barCol, 0.90);
                    }
                } else if (uVizStyle == 2) { // Beat-Driven Mirror Wave
                    float bars = 32.0;
                    float idx = floor(uv.x * bars);
                    float cellX = fract(uv.x * bars);
                    float energy = (0.24 + 0.76 * abs(sin(t * 5.0 + idx * 0.5) * sin(t * 1.9 + idx * 0.9))) * 0.16 * s;
                    float dy = abs(uv.y - uVizPosY);
                    if (dy <= energy && cellX > 0.22 && cellX < 0.78) {
                        vec3 col = mix(uVizColorA, uVizColorB, dy / max(energy, 0.001));
                        return mix(baseCol, col, 0.88);
                    }
                } else if (uVizStyle == 3) { // Beat-Driven Neon Ring
                    vec2 c = uv - vec2(0.5, 0.5);
                    float ang = atan(c.y, c.x);
                    float r = length(c);
                    float pulse = 0.20 + (0.04 + 0.06 * abs(sin(ang * 8.0 + t * 4.5))) * s;
                    float ring = smoothstep(0.020, 0.002, abs(r - pulse));
                    vec3 rCol = mix(uVizColorA, uVizColorB, 0.5 + 0.5 * sin(ang * 2.0 + t));
                    return baseCol + rCol * ring * 0.98;
                } else if (uVizStyle == 4) { // Beat-Driven Pulse Line
                    float wave = uVizPosY + sin(uv.x * 24.0 + t * 7.0) * 0.055 * s * sin(uv.x * 3.14159);
                    float line = smoothstep(0.015, 0.002, abs(uv.y - wave));
                    return mix(baseCol, uVizColorA, line * 0.92);
                }
                return baseCol;
            }

            void main() {
                vec2 uv = vTexSamplingCoord;

                // 1. Face Slim & Body Elongation portrait geometry warp
                if (uFaceSlim > 0.005) {
                    vec2 fc = uv - vec2(0.5, 0.58);
                    float d = length(fc);
                    float pinch = smoothstep(0.36, 0.0, d) * uFaceSlim * 0.09;
                    uv.x = 0.5 + (uv.x - 0.5) * (1.0 + pinch);
                }
                if (uBodyElongate > 0.005) {
                    float factor = 1.0 - uBodyElongate * 0.12;
                    uv.y = clamp(0.5 + (uv.y - 0.5) * factor, 0.001, 0.999);
                }

                // 2. Collage Grid Layout UV mapping
                float isBorder = 0.0;
                if (uCollageMode > 0) {
                    uv = applyCollageUv(uv, isBorder);
                }

                // 3. Node Warp VFX + Zero-Keyframe Beat-Reactive UV Warp
                uv = applyWarpUv(uv);
                float rawBeatEnergy = clamp(uBeatLevel * uBeatSens, 0.0, 1.5);
                float beatHit = smoothstep(uBeatThresh, min(1.40, uBeatThresh + 0.30), rawBeatEnergy);
                if (uBeatMode > 0 && beatHit > 0.005) {
                    if (uBeatMode == 1 || uBeatMode == 6) {
                        // Beat Zoom Punch & Attitude 4D Zoom
                        float z = 1.0 - beatHit * (uBeatMode == 6 ? 0.14 : 0.16);
                        uv = clamp((uv - 0.5) * z + 0.5, 0.001, 0.999);
                    }
                    if (uBeatMode == 2 || uBeatMode == 6) {
                        // Bass Shockwave radial ripple
                        vec2 c = uv - 0.5;
                        float d = length(c);
                        float ring = sin(d * 28.0 - uTime * 10.0) * 0.018 * beatHit * exp(-d * 1.4);
                        uv = clamp(uv + normalize(c + vec2(0.0001)) * ring, 0.001, 0.999);
                    }
                    if (uBeatMode == 4 || uBeatMode == 6) {
                        // Seismic Kick directional jitter
                        vec2 kick = vec2(sin(uTime * 46.0), cos(uTime * 39.0)) * 0.024 * beatHit;
                        uv = clamp(uv + kick, 0.001, 0.999);
                    }
                    if (uBeatMode == 5) {
                        // Beat-triggered Glitch scanline tear
                        float band = floor(uv.y * 18.0);
                        float n = hash12(vec2(band, floor(uTime * 16.0)));
                        float tear = step(0.62, n) * (n - 0.5) * 0.14 * beatHit;
                        uv = vec2(fract(uv.x + tear), uv.y);
                    }
                }

                vec4 tex = texture2D(uTexSampler, uv);
                vec3 col = tex.rgb;

                // Beat-Reactive RGB Split & Neon Edge Pulse
                if (uBeatMode > 0 && beatHit > 0.01) {
                    if (uBeatMode == 2 || uBeatMode == 5 || uBeatMode == 6) {
                        float split = 0.014 * beatHit;
                        float rB = texture2D(uTexSampler, clamp(uv + vec2(split, 0.0), 0.0, 1.0)).r;
                        float bB = texture2D(uTexSampler, clamp(uv - vec2(split, 0.0), 0.0, 1.0)).b;
                        col = mix(col, vec3(rB, col.g, bB), 0.80);
                    }
                    if (uBeatMode == 3 || uBeatMode == 6) {
                        vec2 e = vec2(0.0035, 0.0035);
                        vec3 gx = texture2D(uTexSampler, clamp(uv + vec2(e.x, 0.0), 0.0, 1.0)).rgb -
                                  texture2D(uTexSampler, clamp(uv - vec2(e.x, 0.0), 0.0, 1.0)).rgb;
                        vec3 gy = texture2D(uTexSampler, clamp(uv + vec2(0.0, e.y), 0.0, 1.0)).rgb -
                                  texture2D(uTexSampler, clamp(uv - vec2(0.0, e.y), 0.0, 1.0)).rgb;
                        float edge = smoothstep(0.14, 0.45, length(gx) + length(gy));
                        col = clamp(col + uBeatColor * edge * beatHit * 1.45, 0.0, 1.0);
                    }
                    if (uBeatFlash > 0.01) {
                        float flAmt = (uBeatMode == 4 || uBeatMode == 6 || uBeatMode == 3) ? 0.42 : 0.25;
                        col = mix(col, vec3(1.0), beatHit * uBeatFlash * flAmt);
                    }
                }

                // 4. Face Beauty Pro (Bilateral skin smooth + eye brighten + teeth whiten + lip tint)
                if (uSkinSmooth > 0.01) {
                    vec2 px = vec2(0.0035, 0.0035);
                    vec3 s1 = texture2D(uTexSampler, clamp(uv + vec2(px.x, 0.0), 0.0, 1.0)).rgb;
                    vec3 s2 = texture2D(uTexSampler, clamp(uv - vec2(px.x, 0.0), 0.0, 1.0)).rgb;
                    vec3 s3 = texture2D(uTexSampler, clamp(uv + vec2(0.0, px.y), 0.0, 1.0)).rgb;
                    vec3 s4 = texture2D(uTexSampler, clamp(uv - vec2(0.0, px.y), 0.0, 1.0)).rgb;
                    vec3 avg = (col + s1 + s2 + s3 + s4) * 0.2;
                    float edge = clamp(length(col - avg) * 4.5, 0.0, 1.0);
                    // Skin tone mask approximation (warm red-dominant tones)
                    float skinMask = smoothstep(0.02, 0.14, col.r - col.b) * smoothstep(0.18, 0.45, col.r);
                    col = mix(col, avg, uSkinSmooth * 0.72 * (1.0 - edge) * (0.35 + 0.65 * skinMask));
                }
                if (uEyeBrighten > 0.01) {
                    float lum = dot(col, vec3(0.299, 0.587, 0.114));
                    float highlightLift = smoothstep(0.35, 0.85, lum) * uEyeBrighten * 0.16;
                    col += vec3(highlightLift * 0.95, highlightLift, highlightLift * 1.05);
                }
                if (uTeethWhiten > 0.01) {
                    float brightWarm = smoothstep(0.55, 0.88, col.r) * smoothstep(0.50, 0.82, col.g);
                    col.b = mix(col.b, max(col.b, col.r * 0.97), brightWarm * uTeethWhiten * 0.45);
                }
                if (uLipTint > 0.01) {
                    float redRich = smoothstep(0.08, 0.28, col.r - max(col.g, col.b));
                    col = mix(col, col * vec3(1.16, 0.92, 0.96), redRich * uLipTint * 0.55);
                }

                // Collage grid crisp border overlay
                if (isBorder > 0.5) {
                    col = uCollageBorderColor;
                }

                // 5. 3D Particles overlay
                col = renderParticles(col, vTexSamplingCoord);

                // 6. Audio Spectrum Visualizer overlay
                col = renderVisualizer(col, vTexSamplingCoord);

                // 7. Freehand Pen Polygon Masking
                float penAlpha = computePenMask(vTexSamplingCoord);
                col *= penAlpha;

                gl_FragColor = vec4(clamp(col, 0.0, 1.0), tex.a * penAlpha);
            }
        """
    }
}

/**
 * Optional composition-level OpenGL GlEffect that burns the creator's own @handle badge
 * into the selected video corner during MP4 export ONLY when [BrandWatermarkConfig.enabled]
 * is true and [BrandWatermarkConfig.handleText] is non-blank. Disabled by default so exports
 * carry zero forced app watermarks.
 */
@UnstableApi
class BrandWatermarkGlEffect(
    private val watermark: BrandWatermarkConfig
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return BrandWatermarkShaderProgram(watermark, useHdr)
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return !watermark.enabled || (watermark.handleText.isBlank() && watermark.logoUriString.isNullOrBlank())
    }
}

@UnstableApi
private class BrandWatermarkShaderProgram(
    private val watermark: BrandWatermarkConfig,
    useHdr: Boolean
) : BaseGlShaderProgram(useHdr, 1) {

    private val glProgram = GlProgram(WM_VERTEX_SHADER, WM_FRAGMENT_SHADER).apply {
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

    private var badgeBitmap: Bitmap? = null
    private var badgeTexId: Int = 0
    private var uploaded = false

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        val w = inputWidth.coerceAtLeast(320)
        val h = inputHeight.coerceAtLeast(240)
        val maxDim = 960f
        val downscale = (maxDim / maxOf(w, h).toFloat()).coerceAtMost(1f)
        val bw = (w * downscale).roundToInt().coerceAtLeast(320)
        val bh = (h * downscale).roundToInt().coerceAtLeast(240)

        badgeBitmap?.recycle()
        badgeBitmap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        uploaded = false

        if (badgeTexId == 0) {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            badgeTexId = ids[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, badgeTexId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        }
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        if (!uploaded) {
            uploadBadgeBitmapToTexture()
            uploaded = true
        }
        val hasBadge = watermark.enabled && (watermark.handleText.isNotBlank() || !watermark.logoUriString.isNullOrBlank())
        glProgram.use()
        glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
        glProgram.setSamplerTexIdUniform("uBadgeSampler", badgeTexId, 1)
        glProgram.setIntUniform("uHasBadge", if (hasBadge) 1 else 0)
        glProgram.bindAttributesAndUniforms()
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    private fun decodeCustomLogoBitmap(): Bitmap? {
        val rawUri = watermark.logoUriString?.takeIf { it.isNotBlank() } ?: return null
        val path = runCatching { android.net.Uri.parse(rawUri).path }.getOrNull() ?: rawUri
        val file = java.io.File(path)
        if (!file.exists()) return null
        return runCatching {
            val opts = android.graphics.BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            android.graphics.BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    private fun uploadBadgeBitmapToTexture() {
        val bmp = badgeBitmap ?: return
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        val hasHandle = watermark.handleText.isNotBlank()
        val logoBmp = if (watermark.enabled) decodeCustomLogoBitmap() else null
        if (!watermark.enabled || (!hasHandle && logoBmp == null)) {
            logoBmp?.recycle()
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, badgeTexId)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            return
        }

        val cw = bmp.width.toFloat()
        val ch = bmp.height.toFloat()
        val unit = minOf(cw, ch) / 480f
        val userScale = watermark.scale.coerceIn(0.6f, 1.8f)
        val opacity = watermark.opacity.coerceIn(0.15f, 1f)
        val margin = 16f * unit

        val label = watermark.handleText.trim().take(36)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = (opacity * 255f).roundToInt().coerceIn(40, 255)
            textSize = (17f * unit * userScale).coerceIn(13f, 54f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(4f * unit, 0f, 1.5f * unit, Color.argb((opacity * 170f).roundToInt(), 0, 0, 0))
        }
        val textW = if (hasHandle) textPaint.measureText(label) else 0f
        val fm = textPaint.fontMetrics
        val textH = (fm.descent - fm.ascent)

        val logoDim = if (logoBmp != null) {
            (40f * unit * watermark.logoScale.coerceIn(0.5f, 2.2f)).coerceIn(22f, cw * 0.25f)
        } else 0f
        val logoAspect = if (logoBmp != null && logoBmp.height > 0) {
            (logoBmp.width.toFloat() / logoBmp.height.toFloat()).coerceIn(0.4f, 2.5f)
        } else 1f
        val logoW = logoDim * logoAspect
        val logoH = logoDim

        val padH = 12f * unit * userScale
        val padV = 6f * unit * userScale
        val gap = if (logoBmp != null && hasHandle) 8f * unit else 0f
        val contentW = logoW + gap + textW
        val contentH = maxOf(logoH, if (hasHandle) textH else 0f)
        val pillW = if (hasHandle) contentW + padH * 2f else logoW + padH
        val pillH = if (hasHandle) contentH + padV * 2f else logoH + padV

        val left = when (watermark.corner) {
            WatermarkCorner.TOP_LEFT, WatermarkCorner.BOTTOM_LEFT -> margin
            WatermarkCorner.TOP_RIGHT, WatermarkCorner.BOTTOM_RIGHT -> (cw - pillW - margin).coerceAtLeast(margin)
        }
        val top = when (watermark.corner) {
            WatermarkCorner.TOP_LEFT, WatermarkCorner.TOP_RIGHT -> margin
            WatermarkCorner.BOTTOM_LEFT, WatermarkCorner.BOTTOM_RIGHT -> (ch - pillH - margin).coerceAtLeast(margin)
        }
        val rect = RectF(left, top, left + pillW, top + pillH)
        val radius = 10f * unit * userScale

        if (hasHandle) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.BLACK
                alpha = (0.45f * opacity * 255f).roundToInt().coerceIn(20, 220)
            }
            canvas.drawRoundRect(rect, radius, radius, bgPaint)

            val accentInt = watermark.accentColorHex.toInt()
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (1.5f * unit * userScale).coerceIn(1f, 4f)
                color = Color.argb(
                    (0.75f * opacity * 255f).roundToInt().coerceIn(20, 240),
                    Color.red(accentInt),
                    Color.green(accentInt),
                    Color.blue(accentInt)
                )
            }
            canvas.drawRoundRect(rect, radius, radius, borderPaint)
        }

        var cursorX = rect.left + if (hasHandle) padH else padH * 0.5f
        if (logoBmp != null) {
            val logoTop = rect.top + (pillH - logoH) * 0.5f
            val dstRect = RectF(cursorX, logoTop, cursorX + logoW, logoTop + logoH)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (opacity * 255f).roundToInt().coerceIn(30, 255)
            }
            canvas.drawBitmap(logoBmp, null, dstRect, bmpPaint)
            logoBmp.recycle()
            cursorX += logoW + gap
        }

        if (hasHandle) {
            val textBaselineY = rect.top + (pillH - textH) * 0.5f - fm.ascent
            canvas.drawText(label, cursorX, textBaselineY, textPaint)
        }

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, badgeTexId)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
    }

    override fun release() {
        runCatching { super.release() }
        if (badgeTexId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(badgeTexId), 0)
            badgeTexId = 0
        }
        badgeBitmap?.recycle()
        badgeBitmap = null
        glProgram.deleteSafely()
    }

    private companion object {
        const val WM_VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            attribute vec4 aTexSamplingCoord;
            varying vec2 vTexSamplingCoord;
            void main() {
              gl_Position = aFramePosition;
              vTexSamplingCoord = aTexSamplingCoord.xy;
            }
        """

        const val WM_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform sampler2D uBadgeSampler;
            uniform int uHasBadge;
            varying vec2 vTexSamplingCoord;
            void main() {
              vec4 base = texture2D(uTexSampler, vTexSamplingCoord);
              if (uHasBadge == 0) {
                gl_FragColor = base;
                return;
              }
              vec2 ovUv = vec2(vTexSamplingCoord.x, 1.0 - vTexSamplingCoord.y);
              vec4 badge = texture2D(uBadgeSampler, ovUv);
              vec3 outRgb = mix(base.rgb, badge.rgb, badge.a);
              gl_FragColor = vec4(outRgb, base.a);
            }
        """
    }
}
