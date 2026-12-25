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
import com.example.model.VideoEffectClip
import com.example.model.VideoEffectKeyframeMath

/**
 * Composition-level GPU OpenGL ES 2.0 GlEffect supporting stacked, time-ranged CapCut-style
 * Video Effects across all 190+ real-time effects via 60+ parameterized GPU shader families +
 * per-effect variants AND smoothstep timeline keyframing (Intensity, Speed, Frequency, Radius, Mix).
 * Stacks up to 4 simultaneously active effects at the current timeline timestamp in a single pass.
 */
@UnstableApi
class StackedEffectsGlEffect(
    private val effectClips: List<VideoEffectClip>,
    private val bypassAll: Boolean = false
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return StackedEffectsShaderProgram(
            useHdr = useHdr,
            effectClips = effectClips.filter { !it.isHidden }.sortedBy { it.orderIndex },
            bypassAll = bypassAll
        )
    }

    private class StackedEffectsShaderProgram(
        useHdr: Boolean,
        private val effectClips: List<VideoEffectClip>,
        private val bypassAll: Boolean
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

        private val texelSizeUniform = floatArrayOf(1f / 1080f, 1f / 1920f)
        private val sortedKeyframesPerClip = effectClips.map { it.keyframes.sortedBy { kf -> kf.timeMs } }

        // Pre-allocated buffers to avoid per-frame GC churn at 60fps
        private val fxTypes = IntArray(MAX_STACKED)
        private val fxVariants = IntArray(MAX_STACKED)
        private val fxProgress = FloatArray(MAX_STACKED)
        private val fxParamsA = Array(MAX_STACKED) { FloatArray(4) } // intensity, speed, frequency, radius
        private val fxParamsB = Array(MAX_STACKED) { FloatArray(4) } // tintR, tintG, tintB, mix
        private val kfScratch = FloatArray(5)

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            val w = inputWidth.coerceAtLeast(2)
            val h = inputHeight.coerceAtLeast(2)
            texelSizeUniform[0] = 1f / w.toFloat()
            texelSizeUniform[1] = 1f / h.toFloat()
            return Size(w, h)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            val timeMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
            var activeCount = 0

            if (!bypassAll) {
                for (cIdx in effectClips.indices) {
                    val clip = effectClips[cIdx]
                    if (timeMs in clip.startTimeMs..clip.endTimeMs && activeCount < MAX_STACKED) {
                        val idx = activeCount
                        fxTypes[idx] = clip.type.shaderId
                        fxVariants[idx] = clip.type.shaderVariant
                        val dur = (clip.endTimeMs - clip.startTimeMs).coerceAtLeast(1L)
                        val localMs = (timeMs - clip.startTimeMs).coerceAtLeast(0L)
                        fxProgress[idx] = (localMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)

                        VideoEffectKeyframeMath.evaluateSortedInto(
                            clip = clip,
                            sortedKeyframes = sortedKeyframesPerClip[cIdx],
                            localTimeMs = localMs,
                            out5 = kfScratch
                        )

                        val pA = fxParamsA[idx]
                        pA[0] = kfScratch[0]
                        pA[1] = kfScratch[1]
                        pA[2] = kfScratch[2]
                        pA[3] = kfScratch[3]

                        val tint = clip.tintColorHex.toInt()
                        val pB = fxParamsB[idx]
                        pB[0] = Color.red(tint) / 255f
                        pB[1] = Color.green(tint) / 255f
                        pB[2] = Color.blue(tint) / 255f
                        pB[3] = kfScratch[4]
                        activeCount++
                    }
                }
            }

            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatsUniform("uTexelSize", texelSizeUniform)
            glProgram.setFloatUniform("uTimeSec", (presentationTimeUs / 1_000_000.0).toFloat())
            glProgram.setIntUniform("uActiveCount", activeCount)
            glProgram.setIntUniform("uType0", if (activeCount > 0) fxTypes[0] else 0)
            glProgram.setIntUniform("uType1", if (activeCount > 1) fxTypes[1] else 0)
            glProgram.setIntUniform("uType2", if (activeCount > 2) fxTypes[2] else 0)
            glProgram.setIntUniform("uType3", if (activeCount > 3) fxTypes[3] else 0)
            glProgram.setIntUniform("uVar0", if (activeCount > 0) fxVariants[0] else 0)
            glProgram.setIntUniform("uVar1", if (activeCount > 1) fxVariants[1] else 0)
            glProgram.setIntUniform("uVar2", if (activeCount > 2) fxVariants[2] else 0)
            glProgram.setIntUniform("uVar3", if (activeCount > 3) fxVariants[3] else 0)
            glProgram.setFloatsUniform("uProg", fxProgress)
            glProgram.setFloatsUniform("uParamsA0", fxParamsA[0])
            glProgram.setFloatsUniform("uParamsA1", fxParamsA[1])
            glProgram.setFloatsUniform("uParamsA2", fxParamsA[2])
            glProgram.setFloatsUniform("uParamsA3", fxParamsA[3])
            glProgram.setFloatsUniform("uParamsB0", fxParamsB[0])
            glProgram.setFloatsUniform("uParamsB1", fxParamsB[1])
            glProgram.setFloatsUniform("uParamsB2", fxParamsB[2])
            glProgram.setFloatsUniform("uParamsB3", fxParamsB[3])
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }

        override fun release() {
            runCatching { super.release() }
            glProgram.deleteSafely()
        }
    }

    private companion object {
        const val MAX_STACKED = 4

        const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            attribute vec4 aTexSamplingCoord;
            varying vec2 vTexSamplingCoord;
            void main() {
              gl_Position = aFramePosition;
              vTexSamplingCoord = aTexSamplingCoord.xy;
            }
        """

        val FRAGMENT_SHADER: String by lazy { FRAGMENT_SHADER_PART_1 + FRAGMENT_SHADER_PART_2 }

        private const val FRAGMENT_SHADER_PART_1 = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform vec2 uTexelSize;
            uniform float uTimeSec;
            uniform int uActiveCount;
            uniform int uType0;
            uniform int uType1;
            uniform int uType2;
            uniform int uType3;
            uniform int uVar0;
            uniform int uVar1;
            uniform int uVar2;
            uniform int uVar3;
            uniform vec4 uProg;
            uniform vec4 uParamsA0; // intensity, speed, freq, radius
            uniform vec4 uParamsA1;
            uniform vec4 uParamsA2;
            uniform vec4 uParamsA3;
            uniform vec4 uParamsB0; // tintR, tintG, tintB, mix
            uniform vec4 uParamsB1;
            uniform vec4 uParamsB2;
            uniform vec4 uParamsB3;
            varying vec2 vTexSamplingCoord;

            float hash(vec2 p) {
              return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
            }

            float vnoise(vec2 p) {
              vec2 i = floor(p);
              vec2 f = fract(p);
              vec2 u = f * f * (3.0 - 2.0 * f);
              return mix(
                mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
                mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x),
                u.y
              );
            }

            vec2 rotateUv(vec2 uv, float ang) {
              vec2 c = uv - 0.5;
              float s = sin(ang);
              float co = cos(ang);
              return vec2(c.x * co - c.y * s, c.x * s + c.y * co) + 0.5;
            }

            vec3 sampleSoftBlur(vec2 uv, float spread) {
              vec2 d = uTexelSize * spread;
              vec3 s = texture2D(uTexSampler, uv).rgb * 0.24;
              s += texture2D(uTexSampler, clamp(uv + vec2(d.x, 0.0), 0.0, 1.0)).rgb * 0.12;
              s += texture2D(uTexSampler, clamp(uv - vec2(d.x, 0.0), 0.0, 1.0)).rgb * 0.12;
              s += texture2D(uTexSampler, clamp(uv + vec2(0.0, d.y), 0.0, 1.0)).rgb * 0.12;
              s += texture2D(uTexSampler, clamp(uv - vec2(0.0, d.y), 0.0, 1.0)).rgb * 0.12;
              s += texture2D(uTexSampler, clamp(uv + d, 0.0, 1.0)).rgb * 0.07;
              s += texture2D(uTexSampler, clamp(uv - d, 0.0, 1.0)).rgb * 0.07;
              s += texture2D(uTexSampler, clamp(uv + vec2(d.x, -d.y), 0.0, 1.0)).rgb * 0.07;
              s += texture2D(uTexSampler, clamp(uv + vec2(-d.x, d.y), 0.0, 1.0)).rgb * 0.07;
              return s;
            }

            vec3 sampleDirBlur(vec2 uv, vec2 dir) {
              vec3 acc = texture2D(uTexSampler, uv).rgb * 0.24;
              acc += texture2D(uTexSampler, clamp(uv + dir, 0.0, 1.0)).rgb * 0.20;
              acc += texture2D(uTexSampler, clamp(uv - dir, 0.0, 1.0)).rgb * 0.20;
              acc += texture2D(uTexSampler, clamp(uv + dir * 2.0, 0.0, 1.0)).rgb * 0.18;
              acc += texture2D(uTexSampler, clamp(uv - dir * 2.0, 0.0, 1.0)).rgb * 0.18;
              return acc;
            }

            vec3 rainbowColor(float x) {
              return vec3(
                0.5 + 0.5 * sin(x),
                0.5 + 0.5 * sin(x + 2.094),
                0.5 + 0.5 * sin(x + 4.188)
              );
            }

            vec2 warpUvForEffect(int fxType, int vr, vec2 uv, vec4 pA, float t, float prog) {
              float inten = pA.x;
              float spd = 1.0 + pA.y * 8.0;
              float freq = 1.0 + pA.z * 8.0;
              float rad = pA.w;

              if (fxType == 6) {
                // Fisheye (0), Wide Angle (1), TV Angle (2), Starlight Fisheye (3), Multi Angle (4), Zoom Lens (5), Mini Zoom (6)
                vec2 p = uv * 2.0 - 1.0;
                float r2 = dot(p, p);
                if (vr == 1) {
                  p *= 1.0 - inten * 0.22 * (1.0 - r2);
                } else if (vr == 2) {
                  p *= 1.0 + inten * 0.35 * r2;
                } else if (vr == 4) {
                  float ang = sin(t * spd * 1.4) * 0.14 * inten;
                  return clamp(rotateUv(fract(uv * vec2(2.0, 1.0)), ang), 0.0, 1.0);
                } else if (vr == 5) {
                  float z = 1.0 - (0.14 + 0.22 * inten) * (0.5 + 0.5 * sin(t * spd * 1.5));
                  return clamp((uv - 0.5) * z + 0.5, 0.0, 1.0);
                } else if (vr == 6) {
                  float z = 1.0 - 0.10 * inten * (0.5 + 0.5 * sin(t * spd * 2.0));
                  return clamp((uv - 0.5) * z + 0.5, 0.0, 1.0);
                } else {
                  p *= 1.0 + inten * 0.55 * r2;
                }
                return clamp(p * 0.5 + 0.5, 0.0, 1.0);
              } else if (fxType == 8 && vr == 1) {
                // Diamond Zoom
                float z = 1.0 - (0.08 + 0.22 * abs(sin(t * spd * 2.0))) * inten;
                return clamp((uv - 0.5) * z + 0.5, 0.0, 1.0);
              } else if (fxType == 9) {
                // Camera Shake (0), Shake (1), Vertical (2), Horizontal (3), Mild (4), Vibration Flash (5), Rock V (6), Rock H (7)
                float amp = (vr == 4) ? 0.011 : (vr == 1 || vr == 5 ? 0.036 : 0.025);
                float mult = (vr == 5) ? 9.5 : 3.2;
                vec2 off = vec2(sin(t * spd * mult), cos(t * spd * (mult - 0.5) + 1.2)) * amp * inten;
                if (vr == 2 || vr == 6) off.x = 0.0;
                if (vr == 3 || vr == 7) off.y = 0.0;
                float tilt = (vr == 6 || vr == 7) ? sin(t * spd * 2.4) * 0.09 * inten : 0.0;
                vec2 u2 = (uv - 0.5) * (1.0 - 0.08 * inten) + 0.5 + off;
                return clamp(rotateUv(u2, tilt), 0.0, 1.0);
              } else if (fxType == 10) {
                // Beat Impact (0), Beat Shots (1), Flickery Shots (2)
                float beat = pow(max(0.0, sin(t * spd * 3.14159)), 6.0);
                float zoom = 1.0 - beat * (vr == 1 ? 0.22 : 0.14) * inten;
                vec2 j = vec2(sin(t * 48.0), cos(t * 53.0)) * beat * 0.03 * inten;
                return clamp((uv - 0.5) * zoom + 0.5 + j, 0.0, 1.0);
              } else if (fxType == 11) {
                // Bounce Motion (0), Rebound Swing (1)
                float bounce = abs(sin(t * spd * 2.2)) * 0.08 * inten;
                if (vr == 1) {
                  float swing = sin(t * spd * 2.6) * 0.15 * inten;
                  return clamp(rotateUv(vec2(uv.x, uv.y - bounce * 0.6), swing), 0.0, 1.0);
                }
                return clamp(vec2(uv.x, uv.y - bounce + 0.04 * inten), 0.0, 1.0);
              } else if (fxType == 12) {
                // Pendulum Sway (0), Play Pendulum (1)
                float ang = sin(t * spd * (vr == 1 ? 2.2 : 1.6)) * (vr == 1 ? 0.24 : 0.16) * inten;
                return clamp(rotateUv((uv - 0.5) * (1.0 - 0.12 * inten) + 0.5, ang), 0.0, 1.0);
              } else if (fxType == 14) {
                // Zoom Pulse (0), 3D Zoom (1), Astral (2)
                float z = 1.0 - (0.05 + 0.18 * (0.5 + 0.5 * sin(t * spd * 2.4))) * inten;
                return clamp((uv - 0.5) * z + 0.5, 0.0, 1.0);
              } else if (fxType == 19) {
                // Pixelate / Mosaic / Pixel Blur
                float blocks = mix(150.0, vr == 1 ? 42.0 : 18.0, inten * rad);
                return floor(uv * blocks) / blocks;
              } else if (fxType == 28) {
                return vec2(fract(uv.x * 2.0), uv.y);
              } else if (fxType == 29) {
                return vec2(uv.x, fract(uv.y * 3.0));
              } else if (fxType == 30) {
                return fract(uv * 2.0);
              } else if (fxType == 31) {
                return fract(uv * 3.0);
              } else if (fxType == 32) {
                vec2 m = uv;
                if (m.x > 0.5) m.x = 1.0 - m.x;
                if (inten > 0.65 && m.y > 0.5) m.y = 1.0 - m.y;
                return m;
              } else if (fxType == 33) {
                // Kaleidoscope (0) & Kaleidoscope Zoom (1)
                vec2 p = uv - 0.5;
                if (vr == 1) {
                  float z = 1.0 - 0.22 * (0.5 + 0.5 * sin(t * spd * 2.2)) * inten;
                  p *= z;
                }
                float r = length(p);
                float segs = max(4.0, floor(4.0 + freq * 1.2));
                float a = atan(p.y, p.x) + t * pA.y * 0.9;
                float sector = 6.28318 / segs;
                a = abs(mod(a, sector) - sector * 0.5);
                return clamp(vec2(cos(a), sin(a)) * r + 0.5, 0.0, 1.0);
              } else if (fxType == 40 && vr == 1) {
                // Shockwave expanding radial distortion
                vec2 p = uv - 0.5;
                float d = length(p);
                float waveR = fract(t * pA.y * 0.9);
                float band = exp(-abs(d - waveR) * 26.0);
                vec2 dir = normalize(p + vec2(0.0001));
                return clamp(uv + dir * band * 0.055 * inten, 0.0, 1.0);
              } else if (fxType == 57) {
                // Ripple Distortion (0), Water Ripple (1), Turbulence (2), Swirl (3)
                if (vr == 0) {
                  vec2 w = vec2(sin(uv.y * (18.0 + freq * 5.0) + t * spd * 3.0), cos(uv.x * (18.0 + freq * 5.0) + t * spd * 2.5));
                  return clamp(uv + w * 0.022 * inten, 0.0, 1.0);
                } else if (vr == 1) {
                  vec2 p = uv - 0.5;
                  float d = length(p);
                  float r = sin(d * (28.0 + freq * 6.0) - t * spd * 4.0) * 0.024 * inten * exp(-d * 1.5);
                  return clamp(uv + normalize(p + vec2(0.0001)) * r, 0.0, 1.0);
                } else if (vr == 2) {
                  float nx = vnoise(uv * (6.0 + freq * 2.0) + vec2(t * spd * 0.8, 0.0)) - 0.5;
                  float ny = vnoise(uv * (6.0 + freq * 2.0) + vec2(0.0, t * spd * 0.8 + 4.3)) - 0.5;
                  return clamp(uv + vec2(nx, ny) * 0.06 * inten, 0.0, 1.0);
                } else {
                  vec2 p = uv - 0.5;
                  float d = length(p);
                  float ang = (0.55 - d) * 4.5 * inten * sin(t * pA.y * 1.5 + 1.0);
                  if (d < 0.55) {
                    float s = sin(ang);
                    float c = cos(ang);
                    p = vec2(p.x * c - p.y * s, p.x * s + p.y * c);
                  }
                  return clamp(p + 0.5, 0.0, 1.0);
                }
              } else if (fxType == 59) {
                if (vr == 1) {
                  float beat = pow(max(0.0, sin(t * spd * 3.14159)), 6.0);
                  vec2 p = uv - 0.5;
                  float r = length(p);
                  float shock = sin(r * 24.0 - t * spd * 8.0) * 0.025 * beat * inten;
                  return clamp(uv + normalize(p + vec2(0.0001)) * shock, 0.0, 1.0);
                } else if (vr == 2) {
                  float d = length(uv - 0.5);
                  vec2 drift = vec2(sin(t * spd * 1.4), cos(t * spd * 1.1)) * 0.032 * inten * (0.4 + d);
                  float z = 1.0 - 0.08 * inten;
                  return clamp((uv - 0.5) * z + 0.5 + drift, 0.0, 1.0);
                }
              } else if (fxType == 63) {
                if (vr == 0) {
                  vec2 p = uv * 2.0 - 1.0;
                  p *= 1.0 + 0.24 * inten * dot(p, p);
                  return clamp(p * 0.5 + 0.5, 0.0, 1.0);
                } else if (vr == 1) {
                  vec2 p = uv - 0.5;
                  float r = length(p);
                  float a = atan(p.y, p.x) + (0.65 - r) * 3.6 * inten * sin(t * pA.y * 1.6 + 0.5);
                  float z = 1.0 - fract(t * pA.y * 0.6) * 0.28 * inten;
                  return clamp(vec2(cos(a), sin(a)) * r * z + 0.5, 0.0, 1.0);
                } else {
                  float col = floor(uv.x * (28.0 + freq * 6.0));
                  float drip = hash(vec2(col, 3.7)) * 0.14 * inten * (0.5 + 0.5 * sin(t * spd + col));
                  return clamp(vec2(uv.x, uv.y - drip), 0.0, 1.0);
                }
              } else if (fxType == 64) {
                return fract(uv * vec2(3.0, 2.0));
              } else if (fxType == 67) {
                // Analog Glitch UV Warp: horizontal sync tear bands + vertical hold roll jitter
                float bandId = floor(uv.y * (10.0 + freq * 4.5));
                float nBand = hash(vec2(bandId, floor(t * spd * 3.8)));
                float tearMask = step(1.0 - inten * 0.42, nBand);
                float tearDx = (nBand - 0.5) * (0.08 + rad * 0.16) * inten * tearMask;
                float tapeWave = sin(uv.y * (26.0 + freq * 8.0) + t * spd * 4.2) * 0.008 * inten;
                float rollHold = step(0.92, hash(vec2(floor(t * spd * 2.0), 7.7))) * sin(t * 19.0) * 0.03 * inten;
                return vec2(fract(uv.x + tearDx + tapeWave), fract(uv.y + rollHold));
              } else if (fxType == 70 && vr == 0) {
                // Datamosh block smear warp
                vec2 cell = floor(uv * (12.0 + freq * 4.0));
                float mv = (hash(cell + floor(t * spd * 2.5)) - 0.5) * 0.08 * inten;
                return clamp(uv + vec2(mv, mv * 0.45), 0.0, 1.0);
              } else if (fxType == 71) {
                // Liquid Chrome (0) & Heat Mirage (1) UV warp
                float wFreq = (vr == 1) ? 38.0 : 14.0;
                float wAmp = (vr == 1 ? 0.012 : 0.026) * inten;
                vec2 wOff = vec2(sin(uv.y * wFreq + t * spd * 4.2), cos(uv.x * wFreq - t * spd * 3.1)) * wAmp;
                return clamp(uv + wOff, 0.0, 1.0);
              }
              return uv;
            }

            vec3 applyColorEffect(int fxType, int vr, vec3 baseCol, vec2 uv, vec4 pA, vec4 pB, float t, float prog) {
              float inten = pA.x;
              float spd = 1.0 + pA.y * 8.0;
              float freq = 1.0 + pA.z * 8.0;
              float rad = pA.w;
              vec3 tint = pB.rgb;
              float fxMix = pB.a;
              vec3 outCol = baseCol;

              if (fxType == 1) {
                // Gaussian/Basic (0), Vertical (1), Horizontal (2), Oblique (3), Chrome (4), Fuzzy (5), Lens (6), Soft (7)
                float sp = 2.5 + inten * rad * 18.0;
                if (vr == 1) {
                  outCol = sampleDirBlur(uv, vec2(0.0, uTexelSize.y * sp));
                } else if (vr == 2) {
                  outCol = sampleDirBlur(uv, vec2(uTexelSize.x * sp, 0.0));
                } else if (vr == 3) {
                  outCol = sampleDirBlur(uv, uTexelSize * sp * 0.8);
                } else if (vr == 4) {
                  vec3 b = sampleSoftBlur(uv, sp);
                  float sh = 0.012 * inten;
                  float rC = texture2D(uTexSampler, clamp(uv + vec2(sh, 0.0), 0.0, 1.0)).r;
                  float bC = texture2D(uTexSampler, clamp(uv - vec2(sh, 0.0), 0.0, 1.0)).b;
                  outCol = mix(b, vec3(rC, b.g, bC), 0.65);
                } else if (vr == 5) {
                  float j = (hash(uv * 160.0 + t) - 0.5) * 0.008 * inten;
                  outCol = sampleSoftBlur(clamp(uv + vec2(j), 0.0, 1.0), sp * 0.85);
                } else if (vr == 6) {
                  float edgeMask = smoothstep(0.18, 0.58, distance(uv, vec2(0.5)));
                  outCol = mix(baseCol, sampleSoftBlur(uv, sp * 1.25), edgeMask * inten);
                } else if (vr == 7) {
                  vec3 softB = sampleSoftBlur(uv, 4.0 + rad * 10.0);
                  outCol = mix(baseCol, softB * 1.04 + vec3(0.02), inten * 0.65);
                } else {
                  outCol = sampleSoftBlur(uv, sp);
                }
              } else if (fxType == 2) {
                float stepX = uTexelSize.x * (3.0 + inten * rad * 22.0);
                outCol = sampleDirBlur(uv, vec2(stepX, 0.0));
              } else if (fxType == 3) {
                vec2 dir = (uv - 0.5) * inten * rad * (vr == 1 ? 0.045 : 0.065);
                vec3 acc = baseCol * 0.34;
                acc += texture2D(uTexSampler, clamp(uv - dir, 0.0, 1.0)).rgb * 0.26;
                acc += texture2D(uTexSampler, clamp(uv - dir * 2.0, 0.0, 1.0)).rgb * 0.22;
                acc += texture2D(uTexSampler, clamp(uv - dir * 3.0, 0.0, 1.0)).rgb * 0.18;
                outCol = acc;
              } else if (fxType == 4) {
                // Halo Blur (0), Glow (1), Bloom (2), Soft Glow (3), Creamy Glow (4), Hazy (5), Angel (6), Edge Glow (7)
                vec3 blur = sampleSoftBlur(uv, 4.0 + rad * 16.0);
                if (vr == 2) {
                  vec3 bright = max(blur - vec3(0.32), vec3(0.0));
                  outCol = clamp(baseCol + bright * inten * 1.7, 0.0, 1.0);
                } else if (vr == 3) {
                  outCol = clamp(mix(baseCol, blur * 1.12 + vec3(0.04, 0.03, 0.05), inten * 0.65), 0.0, 1.0);
                } else if (vr == 4) {
                  outCol = clamp(mix(baseCol, blur * vec3(1.10, 1.06, 0.96) + vec3(0.05, 0.04, 0.02), inten * 0.68), 0.0, 1.0);
                } else if (vr == 5) {
                  outCol = mix(baseCol, blur * 0.88 + vec3(0.14, 0.15, 0.17), inten * 0.62);
                } else if (vr == 6) {
                  float topGlow = smoothstep(0.95, 0.0, uv.y);
                  vec3 bright = max(blur - vec3(0.35), vec3(0.0));
                  outCol = clamp(baseCol + bright * inten * 1.3 + vec3(1.0, 0.97, 0.88) * topGlow * inten * 0.32, 0.0, 1.0);
                } else if (vr == 7) {
                  vec2 e = uTexelSize * 2.5;
                  vec3 gx = texture2D(uTexSampler, clamp(uv + vec2(e.x, 0.0), 0.0, 1.0)).rgb - texture2D(uTexSampler, clamp(uv - vec2(e.x, 0.0), 0.0, 1.0)).rgb;
                  vec3 gy = texture2D(uTexSampler, clamp(uv + vec2(0.0, e.y), 0.0, 1.0)).rgb - texture2D(uTexSampler, clamp(uv - vec2(0.0, e.y), 0.0, 1.0)).rgb;
                  float edge = clamp(length(gx) + length(gy), 0.0, 1.0);
                  outCol = clamp(baseCol + tint * edge * (1.0 + inten * 2.0), 0.0, 1.0);
                } else {
                  vec3 bright = max(blur - vec3(vr == 1 ? 0.38 : 0.45), vec3(0.0));
                  outCol = clamp(baseCol + bright * inten * (vr == 1 ? 1.55 : 1.4), 0.0, 1.0);
                }
              } else if (fxType == 5 || fxType == 18) {
                // Chromatic (0), Chromatic Quirk (1), RGB Split (2), Prism (3), RGB Shift (18/0), Double Vision (18/1)
                if (fxType == 18 && vr == 1) {
                  vec2 dOff = vec2(sin(t * spd * 2.2), cos(t * spd * 1.8)) * 0.032 * inten;
                  vec3 twin = texture2D(uTexSampler, clamp(uv + dOff, 0.0, 1.0)).rgb;
                  outCol = mix(baseCol, twin, 0.48 * inten);
                } else {
                  vec2 radialDir = uv - 0.5;
                  float edgeBias = 0.6 + length(radialDir) * 1.1;
                  float pulse = (vr == 1) ? sin(t * spd * 5.0) : (vr == 2 ? (0.85 + 0.35 * sin(t * spd * 3.0 + uv.y * freq * 2.0)) : (fxType == 18 ? sin(t * spd * 4.0) : 1.0));
                  float shift = (0.005 + inten * rad * 0.032) * pulse * (vr == 2 ? edgeBias : 1.0);
                  vec2 rOff = (vr == 2) ? vec2(shift, shift * 0.35) : vec2(shift, 0.0);
                  vec2 bOff = (vr == 2) ? vec2(-shift, -shift * 0.35) : vec2(-shift, 0.0);
                  float r = texture2D(uTexSampler, clamp(uv + rOff, 0.0, 1.0)).r;
                  float g = (vr == 2) ? texture2D(uTexSampler, clamp(uv + vec2(0.0, shift * 0.25), 0.0, 1.0)).g : baseCol.g;
                  float b = texture2D(uTexSampler, clamp(uv + bOff, 0.0, 1.0)).b;
                  outCol = vec3(r, g, b);
                  if (fxType == 5 && vr == 3) {
                    vec3 pr = rainbowColor(uv.x * 8.0 + uv.y * 4.0 + t * spd);
                    outCol = clamp(outCol + pr * 0.22 * inten, 0.0, 1.0);
                  }
                }
              } else if (fxType == 6 && vr == 3) {
                // Starlight Fisheye sparkle overlay
                vec2 g = floor(uv * 14.0);
                vec2 l = fract(uv * 14.0) - 0.5;
                float seed = hash(g);
                float tw = pow(max(0.0, sin(t * spd * 3.5 + seed * 24.0)), 8.0) * step(0.70, seed);
                float star = max(0.0, 1.0 - (abs(l.x) * 14.0 + abs(l.y) * 14.0));
                outCol = clamp(baseCol + vec3(1.0, 0.96, 0.78) * star * tw * inten * 1.5, 0.0, 1.0);
              } else if (fxType == 7) {
                // Tilt-Shift (0), Camera Focus (1), Back to Focus (2), Focus (3)
                float sp = 3.0 + inten * rad * 18.0;
                if (vr == 1) {
                  float focusAmt = 1.0 - smoothstep(0.0, 0.65, prog);
                  outCol = mix(baseCol, sampleSoftBlur(uv, sp), focusAmt * inten);
                } else if (vr == 2) {
                  float focusAmt = abs(sin(t * spd * 1.8));
                  outCol = mix(baseCol, sampleSoftBlur(uv, sp), focusAmt * inten * 0.85);
                } else if (vr == 3) {
                  float mask = smoothstep(0.16, 0.55, distance(uv, vec2(0.5)));
                  outCol = mix(baseCol, sampleSoftBlur(uv, sp), mask * inten);
                } else {
                  float blurMask = smoothstep(0.12, 0.45, abs(uv.y - 0.5));
                  outCol = mix(baseCol, sampleSoftBlur(uv, sp), blurMask * inten);
                }
              } else if (fxType == 8) {
                vec2 d = uTexelSize * (4.0 + inten * rad * 18.0);
                vec3 acc = baseCol * 0.2;
                acc += texture2D(uTexSampler, clamp(uv + vec2(d.x, 0.0), 0.0, 1.0)).rgb * 0.2;
                acc += texture2D(uTexSampler, clamp(uv - vec2(d.x, 0.0), 0.0, 1.0)).rgb * 0.2;
                acc += texture2D(uTexSampler, clamp(uv + vec2(0.0, d.y), 0.0, 1.0)).rgb * 0.2;
                acc += texture2D(uTexSampler, clamp(uv - vec2(0.0, d.y), 0.0, 1.0)).rgb * 0.2;
                outCol = acc;
              } else if (fxType == 9 && vr == 5) {
                // Vibration Flash brightness spike
                float pulse = pow(max(0.0, sin(t * spd * 9.0)), 6.0) * inten;
                outCol = clamp(baseCol + vec3(0.85) * pulse, 0.0, 1.0);
              } else if (fxType == 10 && (vr == 1 || vr == 2)) {
                // Beat Shots (1) & Flickery Shots (2)
                float beat = pow(max(0.0, sin(t * spd * (vr == 2 ? 7.5 : 3.14159))), vr == 2 ? 4.0 : 6.0);
                outCol = mix(baseCol, vr == 2 ? vec3(0.05) : vec3(1.0), beat * inten * 0.55);
              } else if (fxType == 13) {
                // Flash Strobe (0), Black Flash (1), Black Flash II (2), White Flash (3), Flash Flicker (4), Flash Light (5), Color Flash/Club (6), Strobe/Light (7)
                if (vr == 1 || vr == 2) {
                  float f = pow(max(0.0, sin(t * spd * (vr == 2 ? 9.0 : 5.0))), 6.0) * inten;
                  outCol = mix(baseCol, vec3(0.0), f * 0.92);
                } else if (vr == 4) {
                  float fl = step(0.55, hash(vec2(floor(t * spd * 14.0), 2.1))) * inten;
                  outCol = mix(baseCol, vec3(1.0), fl * 0.55);
                } else if (vr == 5) {
                  float beam = exp(-distance(uv, vec2(0.5, 0.2)) * 2.2) * (0.5 + 0.5 * sin(t * spd * 4.0));
                  outCol = clamp(baseCol + vec3(1.0, 0.96, 0.80) * beam * inten, 0.0, 1.0);
                } else if (vr == 6) {
                  vec3 clubCol = rainbowColor(floor(t * spd * 4.0) * 1.7);
                  float beat = 0.35 + 0.65 * pow(max(0.0, sin(t * spd * 5.0)), 4.0);
                  outCol = mix(baseCol, clamp(baseCol * 0.65 + clubCol * 0.7, 0.0, 1.0), beat * inten * 0.72);
                } else if (vr == 7) {
                  float st = step(0.62, fract(t * spd * 2.6)) * inten;
                  outCol = mix(baseCol, mix(vec3(1.0), tint, 0.35), st * 0.78);
                } else {
                  float strobe = pow(max(0.0, sin(t * spd * 6.0)), 8.0) * inten;
                  outCol = mix(baseCol, vec3(1.0), strobe * 0.78);
                }
              } else if (fxType == 14 && vr == 2) {
                // Astral dreamy chromatic echo + purple glow
                vec2 aOff = (uv - 0.5) * 0.04 * inten;
                vec3 ghost = texture2D(uTexSampler, clamp(uv - aOff, 0.0, 1.0)).rgb;
                outCol = clamp(baseCol * 0.65 + ghost * vec3(0.55, 0.30, 0.90) + tint * 0.14 * inten, 0.0, 1.0);
              } else if (fxType == 15) {
                // Digital Glitch (0), Glitch (1), RGB Glitch (2), Glitch Glow (3), Grid Glitch (4), Bad Signal (5)
                float band = floor(uv.y * (14.0 + freq * 8.0));
                float n = hash(vec2(band, floor(t * spd * 6.5)));
                float tear = step(1.0 - inten * 0.48, n) * (n - 0.5) * (vr == 5 ? 0.24 : 0.15);
                vec2 gUv = vec2(fract(uv.x + tear), uv.y);
                float shift = (vr == 2 ? 0.026 : 0.013) * inten;
                float r = texture2D(uTexSampler, clamp(gUv + vec2(shift, 0.0), 0.0, 1.0)).r;
                float g = texture2D(uTexSampler, gUv).g;
                float b = texture2D(uTexSampler, clamp(gUv - vec2(shift, 0.0), 0.0, 1.0)).b;
                outCol = vec3(r, g, b);
                if (vr == 3) {
                  outCol = clamp(outCol + tint * step(0.75, n) * 0.45 * inten, 0.0, 1.0);
                } else if (vr == 4) {
                  float gx = step(0.92, fract(uv.x * 12.0));
                  float gy = step(0.92, fract(uv.y * 12.0));
                  outCol = clamp(outCol + tint * max(gx, gy) * inten * 0.55, 0.0, 1.0);
                } else if (vr == 5) {
                  float snow = hash(uv * 320.0 + t * 20.0);
                  outCol = mix(outCol, vec3(snow), step(0.72, n) * inten * 0.65);
                }
              } else if (fxType == 16) {
                // VHS (0), VHS II (1), VHS III (2), White Wave VHS (3), Fault Cassette (4), Retro DV (5), DV (6), REC/1998 (7)
                float headBar = smoothstep(0.84, 0.96, uv.y);
                float waveAmp = ((vr == 1 || vr == 4) ? 0.013 : 0.006) + headBar * 0.025;
                float wave = sin(uv.y * (75.0 + freq * 12.0) + t * spd * 6.0) * waveAmp * inten;
                float tracking = smoothstep(0.88, 1.0, sin(uv.y * 5.0 - t * spd * 1.4)) * (vr == 3 ? 0.05 : 0.032) * inten;
                vec2 vUv = clamp(vec2(uv.x + wave + tracking, uv.y), 0.0, 1.0);
                // Analog VHS chroma phase bleed (low-bandwidth horizontal U/V smear)
                float cLag = (0.006 + rad * 0.014) * inten;
                vec3 vhsCenter = texture2D(uTexSampler, vUv).rgb;
                vec3 vhsLeft = texture2D(uTexSampler, clamp(vUv - vec2(cLag, 0.0), 0.0, 1.0)).rgb;
                vec3 vhsRight = texture2D(uTexSampler, clamp(vUv + vec2(cLag, 0.0), 0.0, 1.0)).rgb;
                vec3 vhs = vec3(vhsRight.r, vhsCenter.g, vhsLeft.b);
                float scanline = 0.88 + 0.12 * sin(uv.y * 240.0 + t * 8.0);
                float noise = (hash(uv * 220.0 + t) - 0.5) * (0.20 + headBar * 0.35) * inten;
                vec3 grade = (vr == 5 || vr == 6) ? vec3(0.98, 1.02, 1.06) : (vr == 2 ? vec3(1.12, 0.94, 1.08) : vec3(1.06, 0.98, 1.06));
                outCol = clamp(vhs * grade * mix(1.0, scanline, inten * 0.7) + noise, 0.0, 1.0);
                if (vr == 3) {
                  float whiteBand = smoothstep(0.92, 1.0, sin(uv.y * 9.0 - t * spd * 3.0));
                  outCol = mix(outCol, vec3(0.96), whiteBand * inten * 0.72);
                } else if (vr == 4 || vr == 0 || vr == 1) {
                  float dropBand = step(0.88, sin(uv.y * 22.0 + t * spd * 9.0)) * (vr == 4 ? 0.65 : 0.32 * headBar);
                  outCol = mix(outCol, vec3(hash(uv * 180.0 + t)), dropBand * inten);
                } else if (vr == 7) {
                  // Subtle viewfinder corner frame & warm 1998/REC glow
                  bool recDot = distance(uv, vec2(0.10, 0.10)) < 0.018 && sin(t * 6.0) > 0.0;
                  bool corner = (uv.x < 0.05 || uv.x > 0.95) && (uv.y < 0.05 || uv.y > 0.95);
                  if (recDot) outCol = tint;
                  else if (corner) outCol = mix(outCol, vec3(1.0), 0.55);
                }
              } else if (fxType == 17) {
                // CRT Scanlines (0), Scan Line (1), Old TV (2), Player 2 (3)
                float lines = 0.70 + 0.30 * sin(uv.y * (260.0 + freq * 90.0));
                outCol = baseCol * mix(1.0, lines, inten);
                if (vr == 1) {
                  float beam = exp(-abs(uv.y - fract(t * spd * 0.5)) * 34.0);
                  outCol = clamp(outCol + tint * beam * inten * 0.9, 0.0, 1.0);
                } else if (vr == 2) {
                  float vig = smoothstep(0.86, 0.34, distance(uv, vec2(0.5)));
                  outCol = outCol * mix(0.35, 1.08, vig) * vec3(0.95, 1.02, 0.96);
                } else if (vr == 3) {
                  float luma = dot(outCol, vec3(0.299, 0.587, 0.114));
                  outCol = mix(outCol, vec3(0.10, 0.95, 0.55) * (0.35 + luma * 0.95), inten * 0.72);
                }
              } else if (fxType == 19 && vr == 2) {
                // Mosaic crisp tile border lines
                float blocks = mix(140.0, 18.0, inten * rad);
                vec2 cell = fract(uv * blocks);
                float edge = step(0.92, cell.x) + step(0.92, cell.y);
                outCol = mix(baseCol, baseCol * 0.65, clamp(edge, 0.0, 1.0) * 0.55);
        """

        private const val FRAGMENT_SHADER_PART_2 = """
              } else if (fxType == 20) {
                // Bad TV Static (0), Bad TV (1), TV Static (2), Noise (3)
                float staticN = hash(uv * 420.0 + fract(t * 23.0));
                if (vr == 3) {
                  outCol = clamp(baseCol + (staticN - 0.5) * 0.35 * inten, 0.0, 1.0);
                } else if (vr == 2) {
                  outCol = mix(baseCol, vec3(staticN), inten * 0.52);
                } else {
                  float bar = smoothstep(0.84, 1.0, sin(uv.y * 14.0 + t * spd * 4.0));
                  outCol = mix(baseCol, vec3(staticN), inten * (0.28 + 0.45 * bar));
                }
              } else if (fxType == 21) {
                // Neon Edge Glow (0), Neon Glow (1), Glowing Lines (2), Stroke (3)
                vec2 e = uTexelSize * (vr == 3 ? 2.8 : 2.0);
                vec3 gx = texture2D(uTexSampler, clamp(uv + vec2(e.x, 0.0), 0.0, 1.0)).rgb - texture2D(uTexSampler, clamp(uv - vec2(e.x, 0.0), 0.0, 1.0)).rgb;
                vec3 gy = texture2D(uTexSampler, clamp(uv + vec2(0.0, e.y), 0.0, 1.0)).rgb - texture2D(uTexSampler, clamp(uv - vec2(0.0, e.y), 0.0, 1.0)).rgb;
                float edge = clamp(length(gx) + length(gy), 0.0, 1.0);
                if (vr == 2) {
                  float scan = 0.65 + 0.35 * sin(uv.y * 40.0 - t * spd * 6.0);
                  outCol = clamp(baseCol * 0.62 + tint * smoothstep(0.12, 0.45, edge) * scan * (1.4 + inten * 1.8), 0.0, 1.0);
                } else if (vr == 3) {
                  outCol = clamp(mix(baseCol, tint, smoothstep(0.18, 0.42, edge) * inten), 0.0, 1.0);
                } else {
                  outCol = clamp(baseCol * (1.0 - inten * 0.50) + tint * edge * (1.2 + inten * 2.2), 0.0, 1.0);
                }
              } else if (fxType == 22) {
                // 8mm Film (0), Old Film (1), Film Grain (2), Film Frame (3), Cinema (4), Vintage Flash (5)
                float grain = (hash(uv * 320.0 + fract(t * 19.0)) - 0.5) * 0.22 * inten;
                if (vr == 2) {
                  outCol = clamp(baseCol + grain, 0.0, 1.0);
                } else if (vr == 3) {
                  bool sprocket = (uv.x < 0.07 || uv.x > 0.93) && fract(uv.y * 10.0) > 0.35 && fract(uv.y * 10.0) < 0.72;
                  bool sideBar = (uv.x < 0.09 || uv.x > 0.91);
                  outCol = sprocket ? vec3(0.92, 0.88, 0.78) : (sideBar ? vec3(0.05) : clamp(baseCol * vec3(1.04, 1.0, 0.92) + grain * 0.5, 0.0, 1.0));
                } else if (vr == 4) {
                  bool letterbox = uv.y < 0.12 || uv.y > 0.88;
                  vec3 cine = baseCol * vec3(1.06, 1.02, 0.96);
                  outCol = letterbox ? vec3(0.0) : mix(baseCol, cine, inten);
                } else if (vr == 5) {
                  float vf = pow(max(0.0, sin(t * spd * 4.5)), 6.0) * inten;
                  outCol = clamp(baseCol * vec3(1.10, 0.98, 0.82) + tint * vf * 0.72 + grain * 0.5, 0.0, 1.0);
                } else {
                  float scratchX = hash(vec2(floor(t * 14.0), 3.1));
                  float scratch = smoothstep(0.004, 0.0, abs(uv.x - scratchX)) * 0.65 * inten;
                  float flicker = 1.0 + (hash(vec2(floor(t * 18.0), 1.0)) - 0.5) * 0.14 * inten;
                  float vig = smoothstep(0.88, 0.30, distance(uv, vec2(0.5)));
                  vec3 sepia = (vr == 1) ? vec3(dot(baseCol, vec3(0.39, 0.77, 0.19)), dot(baseCol, vec3(0.35, 0.69, 0.17)), dot(baseCol, vec3(0.27, 0.53, 0.13))) : baseCol * vec3(1.08, 0.99, 0.85);
                  outCol = clamp(mix(baseCol, sepia, inten) * flicker * mix(0.55, 1.0, vig) + scratch + grain * 0.5, 0.0, 1.0);
                }
              } else if (fxType == 23) {
                // Light Leaks (0), Lens Flare (1), Sun Rays (2), Tree Shade (3), Tree Shade 2 (4)
                if (vr == 1) {
                  vec2 src = vec2(0.25 + 0.5 * sin(t * pA.y * 0.9), 0.30);
                  float streak = exp(-abs(uv.y - src.y) * 28.0) * exp(-abs(uv.x - src.x) * 2.2);
                  float ring = smoothstep(0.06, 0.0, abs(distance(uv, vec2(1.0) - src) - 0.16));
                  outCol = clamp(baseCol + tint * (streak * 1.1 + ring * 0.55) * inten, 0.0, 1.0);
                } else if (vr == 2) {
                  float angle = atan(uv.y - 0.0, uv.x - 0.85);
                  float rays = pow(0.5 + 0.5 * sin(angle * 16.0 + t * pA.y * 1.5), 3.0) * smoothstep(1.2, 0.05, distance(uv, vec2(0.85, 0.0)));
                  outCol = clamp(baseCol + vec3(1.0, 0.92, 0.65) * rays * inten * 0.72, 0.0, 1.0);
                } else if (vr == 3 || vr == 4) {
                  vec2 drift = vec2(sin(t * pA.y * (vr == 4 ? 1.8 : 0.7)) * 0.08, cos(t * pA.y * 0.6) * 0.05);
                  float canopy = vnoise((uv + drift) * (vr == 4 ? 10.0 : 7.0));
                  float shadow = smoothstep(0.32, 0.68, canopy);
                  outCol = baseCol * mix(1.0 - inten * 0.52, 1.10, shadow);
                } else {
                  vec2 center = vec2(0.15 + 0.25 * sin(t * spd * 0.6), 0.25 + 0.2 * cos(t * spd * 0.5));
                  float leak = exp(-distance(uv, center) * 2.4) * inten;
                  vec3 leakCol = mix(vec3(1.0, 0.42, 0.10), vec3(1.0, 0.82, 0.25), uv.x);
                  outCol = clamp(baseCol + leakCol * leak * 0.85, 0.0, 1.0);
                }
              } else if (fxType == 24) {
                // Sparkle (0), Sparkling (1), Spark (2), Star (3), Starlight (4), Bling (5), Into Stardust (6), Fairy Wand (7)
                float density = (vr == 1 || vr == 6) ? 22.0 : 15.0;
                vec2 pUv = uv;
                if (vr == 6) pUv.y += t * pA.y * 0.25;
                if (vr == 7) pUv.x -= t * pA.y * 0.30;
                vec2 grid = floor(pUv * density);
                vec2 local = fract(pUv * density) - 0.5;
                float seed = hash(grid);
                float thresh = (vr == 1 || vr == 6) ? 0.60 : 0.72;
                float tw = pow(max(0.0, sin(t * spd * 3.2 + seed * 30.0)), vr == 5 ? 6.0 : 9.0) * step(thresh, seed);
                float star = max(0.0, 1.0 - (abs(local.x) * 9.0 + abs(local.y) * 9.0)) +
                             max(0.0, 1.0 - (abs(local.x) * 24.0)) * max(0.0, 1.0 - abs(local.y) * 3.0) +
                             max(0.0, 1.0 - (abs(local.y) * 24.0)) * max(0.0, 1.0 - abs(local.x) * 3.0);
                vec3 sCol = (vr == 0) ? vec3(1.0, 0.96, 0.78) : mix(vec3(1.0), tint, 0.55);
                outCol = clamp(baseCol + sCol * star * tw * inten * 1.15, 0.0, 1.0);
              } else if (fxType == 25) {
                // Bokeh (0/1), Fireflies (2), Bubble (3), Dust (4), Confetti (5), Hearts (6), Fireworks (7)
                if (vr == 7) {
                  vec2 c1 = vec2(0.32 + 0.15 * sin(t * 0.8), 0.35);
                  vec2 c2 = vec2(0.70 + 0.12 * cos(t * 0.9), 0.42);
                  float p1 = fract(t * pA.y * 0.8);
                  float p2 = fract(t * pA.y * 0.8 + 0.5);
                  float d1 = distance(uv, c1);
                  float d2 = distance(uv, c2);
                  float a1 = atan(uv.y - c1.y, uv.x - c1.x);
                  float a2 = atan(uv.y - c2.y, uv.x - c2.x);
                  float fw1 = exp(-abs(d1 - p1 * 0.36) * 34.0) * (0.5 + 0.5 * cos(a1 * 18.0)) * (1.0 - p1);
                  float fw2 = exp(-abs(d2 - p2 * 0.34) * 34.0) * (0.5 + 0.5 * cos(a2 * 16.0)) * (1.0 - p2);
                  outCol = clamp(baseCol + (vec3(1.0, 0.65, 0.15) * fw1 + vec3(0.2, 0.85, 1.0) * fw2) * inten * 1.8, 0.0, 1.0);
                } else {
                  float cells = (vr == 4 || vr == 5) ? 14.0 : 7.0;
                  vec2 fallUv = uv;
                  if (vr == 5) fallUv.y -= t * pA.y * 0.45;
                  else if (vr == 3 || vr == 6) fallUv.y += t * pA.y * 0.32;
                  vec2 g = floor(fallUv * cells);
                  vec2 l = fract(fallUv * cells) - 0.5;
                  float s = hash(g);
                  vec2 drift = vec2(sin(t * pA.y * 2.0 + s * 10.0), cos(t * pA.y * 1.4 + s * 12.0)) * 0.18;
                  vec2 lp = l - drift;
                  float shape = 0.0;
                  vec3 pCol = tint;
                  if (vr == 3) {
                    float d = length(lp);
                    shape = (smoothstep(0.32, 0.25, d) - smoothstep(0.24, 0.18, d) * 0.72) * step(0.55, s);
                    pCol = rainbowColor(s * 6.28 + d * 8.0);
                  } else if (vr == 5) {
                    shape = step(abs(lp.x), 0.16) * step(abs(lp.y), 0.10) * step(0.62, s);
                    pCol = rainbowColor(s * 12.0);
                  } else if (vr == 6) {
                    vec2 hp = lp * 3.4;
                    hp.y = -hp.y - 0.15;
                    float hEq = pow(hp.x * hp.x + hp.y * hp.y - 0.55, 3.0) - hp.x * hp.x * hp.y * hp.y * hp.y;
                    shape = step(hEq, 0.0) * step(0.60, s);
                    pCol = vec3(1.0, 0.22, 0.48);
                  } else if (vr == 2) {
                    float blink = 0.4 + 0.6 * sin(t * spd * 3.0 + s * 20.0);
                    shape = smoothstep(0.22, 0.04, length(lp)) * step(0.58, s) * blink;
                    pCol = vec3(1.0, 0.92, 0.35);
                  } else {
                    shape = smoothstep(vr == 4 ? 0.12 : 0.28, vr == 4 ? 0.03 : 0.14, length(lp)) * step(0.55, s);
                  }
                  outCol = clamp(baseCol + pCol * shape * inten * 0.65, 0.0, 1.0);
                }
              } else if (fxType == 26) {
                // Comic Halftone (0), Comic (1), Manga (2), Cartoon (3), 3D Cartoon (4), Anime (5), JP Anime (6)
                vec2 e = uTexelSize * 2.0;
                float luma = dot(baseCol, vec3(0.2126, 0.7152, 0.0722));
                vec3 gx = texture2D(uTexSampler, clamp(uv + vec2(e.x, 0.0), 0.0, 1.0)).rgb - texture2D(uTexSampler, clamp(uv - vec2(e.x, 0.0), 0.0, 1.0)).rgb;
                vec3 gy = texture2D(uTexSampler, clamp(uv + vec2(0.0, e.y), 0.0, 1.0)).rgb - texture2D(uTexSampler, clamp(uv - vec2(0.0, e.y), 0.0, 1.0)).rgb;
                float inkEdge = smoothstep(0.18, 0.42, length(gx) + length(gy));
                if (vr == 2) {
                  float dots = step(0.0, sin(uv.x * 180.0) * sin(uv.y * 180.0));
                  float tone = (luma > 0.65) ? 0.98 : ((luma > 0.32) ? (0.45 + 0.45 * dots) : 0.08);
                  outCol = mix(baseCol, vec3(tone * (1.0 - inkEdge * 0.85)), inten);
                } else if (vr == 3 || vr == 4) {
                  vec3 cel = floor(baseCol * (vr == 4 ? 7.0 : 5.0) + 0.5) / (vr == 4 ? 7.0 : 5.0);
                  cel = mix(vec3(luma), cel, 1.35);
                  if (vr == 4) cel = clamp(cel + vec3(pow(luma, 4.0) * 0.25), 0.0, 1.0);
                  outCol = mix(baseCol, cel * (1.0 - inkEdge * 0.78), inten);
                } else if (vr == 5 || vr == 6) {
                  vec3 sat = mix(vec3(luma), baseCol, vr == 6 ? 1.52 : 1.42);
                  vec3 cel = floor(sat * 6.0 + 0.5) / 6.0;
                  vec3 pastel = (vr == 6) ? vec3(0.06, 0.05, 0.10) : vec3(0.03, 0.02, 0.05);
                  outCol = mix(baseCol, clamp(cel * (1.0 - inkEdge * 0.65) + pastel, 0.0, 1.0), inten);
                } else {
                  float dots = sin(uv.x * 160.0) * sin(uv.y * 160.0);
                  vec3 poster = floor(baseCol * 5.0 + 0.5) / 5.0;
                  float ink = step(dots * 0.35 + 0.25, luma);
                  outCol = mix(baseCol, poster * (0.65 + 0.35 * ink) * (1.0 - inkEdge * (vr == 1 ? 0.6 : 0.2)), inten);
                }
              } else if (fxType == 27) {
                // Night Vision (0), Color Negative (1), Spectrum Scan (2), Rainbow (3)
                if (vr == 1) {
                  outCol = mix(baseCol, vec3(1.0) - baseCol, inten);
                } else if (vr == 2) {
                  float scan = fract(t * spd * 0.55);
                  float band = exp(-abs(uv.x - scan) * 14.0);
                  vec3 spec = rainbowColor(uv.y * 8.0 + t * 5.0);
                  outCol = clamp(baseCol + spec * band * inten * 0.95, 0.0, 1.0);
                } else if (vr == 3) {
                  vec3 rb = rainbowColor((uv.x + uv.y) * 5.0 + t * pA.y * 2.0);
                  outCol = clamp(mix(baseCol, baseCol * 0.7 + rb * 0.55, inten * 0.65), 0.0, 1.0);
                } else {
                  float luma = dot(baseCol, vec3(0.299, 0.587, 0.114));
                  float grain = (hash(uv * 300.0 + fract(t * 17.0)) - 0.5) * 0.16;
                  float vig = smoothstep(0.84, 0.25, distance(uv, vec2(0.5)));
                  vec3 nv = vec3(0.08, 0.98, 0.24) * clamp(luma * 1.45 + grain, 0.0, 1.0) * vig;
                  outCol = mix(baseCol, nv, inten);
                }
              } else if (fxType == 34) {
                // Motion Trail (0/1), Ghost (2), Shadow Clone (3)
                vec2 drift = vec2(cos(t * spd * 2.0), sin(t * spd * 1.5)) * (vr == 3 ? 0.05 : 0.032) * inten;
                vec3 ghost1 = texture2D(uTexSampler, clamp(uv - drift, 0.0, 1.0)).rgb;
                vec3 ghost2 = texture2D(uTexSampler, clamp(uv - drift * 2.0, 0.0, 1.0)).rgb;
                if (vr == 2) {
                  outCol = clamp(baseCol * 0.55 + ghost1 * vec3(0.45, 0.85, 1.0) * 0.55, 0.0, 1.0);
                } else if (vr == 3) {
                  outCol = clamp(baseCol * 0.60 + ghost1 * vec3(0.50, 0.18, 0.85) * 0.50 + ghost2 * vec3(0.25, 0.10, 0.55) * 0.30, 0.0, 1.0);
                } else {
                  outCol = baseCol * 0.54 + ghost1 * 0.28 + ghost2 * 0.18;
                }
              } else if (fxType == 35) {
                // Spotlight (0), Vignette (1), Damaged Vignette (2)
                if (vr == 1 || vr == 2) {
                  float d = distance(uv, vec2(0.5));
                  float dmg = (vr == 2) ? (vnoise(uv * 16.0 + t * 2.0) - 0.5) * 0.18 : 0.0;
                  float vig = smoothstep(0.82 - rad * 0.25, 0.24, d + dmg);
                  outCol = baseCol * mix(1.0 - inten * 0.88, 1.0, vig);
                } else {
                  vec2 spotCenter = vec2(0.5 + 0.15 * sin(t * pA.y * 1.5), 0.5 + 0.1 * cos(t * pA.y * 1.2));
                  float spot = smoothstep(0.18 + rad * 0.45, 0.08, distance(uv, spotCenter));
                  outCol = baseCol * mix(1.0 - inten * 0.82, 1.15, spot);
                }
              } else if (fxType == 36 || fxType == 37 || fxType == 43) {
                // Electric/Lightning/Lightning Eye (36), Neon Outline/Body Clones/Flashing Body (37), Rainbow Aura/Wings/Halo (43)
                vec2 e = uTexelSize * (2.0 + rad * 4.0);
                vec3 gx = texture2D(uTexSampler, clamp(uv + vec2(e.x, 0.0), 0.0, 1.0)).rgb - texture2D(uTexSampler, clamp(uv - vec2(e.x, 0.0), 0.0, 1.0)).rgb;
                vec3 gy = texture2D(uTexSampler, clamp(uv + vec2(0.0, e.y), 0.0, 1.0)).rgb - texture2D(uTexSampler, clamp(uv - vec2(0.0, e.y), 0.0, 1.0)).rgb;
                float silhouette = smoothstep(0.12, 0.48, length(gx) + length(gy));

                if (fxType == 36 && vr == 3) {
                  // Lightning Eye (dual glowing eye bolts)
                  float eL = exp(-distance(uv, vec2(0.42, 0.38)) * 22.0);
                  float eR = exp(-distance(uv, vec2(0.58, 0.38)) * 22.0);
                  float spark = 0.7 + 0.3 * sin(t * 28.0 + uv.x * 40.0);
                  outCol = clamp(baseCol + vec3(0.35, 0.90, 1.0) * (eL + eR) * spark * (1.2 + inten * 1.5), 0.0, 1.0);
                } else if (fxType == 36 && vr == 2) {
                  // Lightning jagged vertical bolt
                  float boltX = 0.5 + (vnoise(vec2(uv.y * 14.0, floor(t * spd * 8.0))) - 0.5) * 0.25;
                  float bolt = exp(-abs(uv.x - boltX) * 48.0) * step(0.35, sin(t * spd * 10.0));
                  outCol = clamp(baseCol + vec3(0.65, 0.92, 1.0) * (bolt * 1.6 + silhouette * 0.7) * inten, 0.0, 1.0);
                } else if (fxType == 37 && vr == 1) {
                  // Body Outline Clones (offset neon silhouettes)
                  vec2 off = vec2(0.055 * inten * sin(t * spd * 2.6), 0.0);
                  vec3 gL = texture2D(uTexSampler, clamp(uv - off, 0.0, 1.0)).rgb - texture2D(uTexSampler, clamp(uv - off + vec2(e.x, 0.0), 0.0, 1.0)).rgb;
                  vec3 gR = texture2D(uTexSampler, clamp(uv + off, 0.0, 1.0)).rgb - texture2D(uTexSampler, clamp(uv + off + vec2(e.x, 0.0), 0.0, 1.0)).rgb;
                  float sL = smoothstep(0.10, 0.35, length(gL));
                  float sR = smoothstep(0.10, 0.35, length(gR));
                  outCol = clamp(baseCol + vec3(0.0, 0.9, 1.0) * sL * inten + vec3(1.0, 0.2, 0.7) * sR * inten + tint * silhouette * inten, 0.0, 1.0);
                } else if (fxType == 37 && vr == 2) {
                  // Flashing Body
                  float flash = pow(0.5 + 0.5 * sin(t * spd * 10.0), 3.0);
                  outCol = clamp(baseCol + tint * silhouette * flash * (1.5 + inten * 2.0), 0.0, 1.0);
                } else if (fxType == 43 && vr == 1) {
                  // Wings (glowing angelic symmetrical wing arcs behind subject)
                  vec2 wp = vec2(abs(uv.x - 0.5), uv.y - 0.50);
                  float wing = exp(-abs(wp.y + sin(wp.x * 7.0) * 0.16) * 16.0) * smoothstep(0.06, 0.16, wp.x) * smoothstep(0.48, 0.22, wp.x);
                  float flap = 0.75 + 0.25 * sin(t * spd * 3.0);
                  outCol = clamp(baseCol + vec3(1.0, 0.96, 0.85) * wing * flap * inten * 1.4, 0.0, 1.0);
                } else if (fxType == 43 && vr == 2) {
                  // Halo (golden floating ring above head)
                  vec2 hp = vec2((uv.x - 0.5) * 1.0, (uv.y - 0.22) * 3.2);
                  float ring = exp(-abs(length(hp) - 0.16) * 36.0);
                  outCol = clamp(baseCol + vec3(1.0, 0.88, 0.25) * ring * (1.2 + inten * 1.4), 0.0, 1.0);
                } else {
                  vec3 auraCol = (fxType == 43)
                    ? rainbowColor(t * 4.0 + uv.y * 6.0)
                    : (fxType == 36 ? vec3(0.1, 0.88, 1.0) : tint);
                  float pulse = (fxType == 36) ? (0.75 + 0.35 * sin(t * spd * 14.0 + uv.y * 28.0)) : 1.0;
                  outCol = clamp(baseCol * (fxType == 37 ? (1.0 - inten * 0.45) : 1.0) + auraCol * silhouette * pulse * (1.2 + inten * 1.8), 0.0, 1.0);
                }
              } else if (fxType == 38) {
                vec2 d1 = vec2((vr == 1 ? 0.075 : 0.045) * inten * (vr == 1 ? 1.0 : sin(t * spd * 3.0)), 0.0);
                vec3 cL = texture2D(uTexSampler, clamp(uv - d1, 0.0, 1.0)).rgb;
                vec3 cR = texture2D(uTexSampler, clamp(uv + d1, 0.0, 1.0)).rgb;
                outCol = baseCol * 0.55 + cL * vec3(0.25, 0.4, 0.5) + cR * vec3(0.5, 0.25, 0.35);
              } else if (fxType == 39) {
                // Fire Halo (0), Fire (1), Superpower (2)
                if (vr == 1) {
                  float n = vnoise(vec2(uv.x * 12.0, uv.y * 8.0 + t * spd * 2.5));
                  float flames = smoothstep(0.35, 0.98, uv.y + n * 0.42 - 0.28);
                  vec3 fCol = mix(vec3(1.0, 0.20, 0.02), vec3(1.0, 0.88, 0.20), n);
                  outCol = clamp(baseCol + fCol * flames * inten * 0.85, 0.0, 1.0);
                } else if (vr == 2) {
                  float d = distance(uv, vec2(0.5, 0.55));
                  float n = vnoise(vec2(uv.x * 14.0, uv.y * 10.0 + t * spd * 3.5));
                  float aura = smoothstep(0.52, 0.16, d) * (0.5 + 0.5 * n);
                  vec3 spCol = mix(tint, vec3(0.1, 0.9, 1.0), n);
                  outCol = clamp(baseCol + spCol * aura * inten * 0.95, 0.0, 1.0);
                } else {
                  float d = distance(uv, vec2(0.5, 0.52));
                  float flame = sin(uv.x * 24.0 + t * 8.0) * 0.04 + cos(uv.y * 18.0 - t * 10.0) * 0.04;
                  float ring = smoothstep(0.46, 0.24, abs(d - 0.32 + flame));
                  vec3 fire = mix(vec3(1.0, 0.22, 0.02), vec3(1.0, 0.85, 0.15), ring);
                  outCol = clamp(baseCol + fire * ring * inten * 0.72, 0.0, 1.0);
                }
              } else if (fxType == 40) {
                // Energy Pulse (0), Shockwave (1), Aura (2)
                float d = distance(uv, vec2(0.5, 0.5));
                if (vr == 2) {
                  float halo = smoothstep(0.52, 0.20, d) - smoothstep(0.26, 0.12, d) * 0.6;
                  float pulse = 0.7 + 0.3 * sin(t * spd * 4.0);
                  outCol = clamp(baseCol + tint * halo * pulse * inten * 0.95, 0.0, 1.0);
                } else {
                  float wave = fract(d * 3.2 - t * spd * 1.4);
                  float ring = smoothstep(0.14, 0.0, abs(wave - 0.5));
                  outCol = clamp(baseCol + tint * ring * inten * 0.9, 0.0, 1.0);
                }
              } else if (fxType == 41) {
                float band = step(0.65, hash(vec2(floor(uv.y * 32.0), floor(t * 14.0))));
                float sx = (band * 0.04 - 0.01) * inten;
                vec3 sCol = texture2D(uTexSampler, clamp(vec2(uv.x + sx, uv.y), 0.0, 1.0)).rgb;
                outCol = mix(baseCol, vec3(sCol.r, baseCol.g, sCol.b) + tint * band * 0.35, inten);
              } else if (fxType == 42) {
                if (vr == 1) {
                  // Laser Eyes twin bright beams
                  float bL = exp(-abs((uv.y - 0.38) - (uv.x - 0.42) * 0.35) * 38.0) * step(0.42, uv.x);
                  float bR = exp(-abs((uv.y - 0.38) - (uv.x - 0.58) * 0.28) * 38.0) * step(0.58, uv.x);
                  float eyeGlow = exp(-distance(uv, vec2(0.42, 0.38)) * 26.0) + exp(-distance(uv, vec2(0.58, 0.38)) * 26.0);
                  outCol = clamp(baseCol + vec3(1.0, 0.12, 0.18) * (bL + bR + eyeGlow * 1.4) * (1.0 + inten), 0.0, 1.0);
                } else {
                  float scanY = fract(t * spd * 0.65);
                  float line = exp(-abs(uv.y - scanY) * 42.0);
                  outCol = clamp(baseCol + vec3(0.0, 0.95, 1.0) * line * (1.0 + inten), 0.0, 1.0);
                }
              } else if (fxType == 44 || fxType == 45) {
                float phase = sin(t * spd * 2.2);
                vec2 pUv = (uv - 0.5) / (1.0 + 0.16 * inten * (0.5 + 0.5 * phase)) + 0.5;
                if (fxType == 45) pUv.x += phase * 0.03 * inten;
                vec2 clamped = clamp(pUv, 0.0, 1.0);
                float shift = 0.006 * inten * abs(phase);
                outCol = vec3(
                  texture2D(uTexSampler, clamp(clamped + vec2(shift, 0.0), 0.0, 1.0)).r,
                  texture2D(uTexSampler, clamped).g,
                  texture2D(uTexSampler, clamp(clamped - vec2(shift, 0.0), 0.0, 1.0)).b
                );
              } else if (fxType == 46) {
                // Comic Sketch (0), B&W Sketch (1), Sketch (2)
                vec2 e = uTexelSize * 2.0;
                float g1 = dot(texture2D(uTexSampler, clamp(uv + vec2(e.x, 0.0), 0.0, 1.0)).rgb, vec3(0.3, 0.59, 0.11));
                float g2 = dot(texture2D(uTexSampler, clamp(uv - vec2(e.x, 0.0), 0.0, 1.0)).rgb, vec3(0.3, 0.59, 0.11));
                float g3 = dot(texture2D(uTexSampler, clamp(uv + vec2(0.0, e.y), 0.0, 1.0)).rgb, vec3(0.3, 0.59, 0.11));
                float g4 = dot(texture2D(uTexSampler, clamp(uv - vec2(0.0, e.y), 0.0, 1.0)).rgb, vec3(0.3, 0.59, 0.11));
                float edge = clamp((abs(g1 - g2) + abs(g3 - g4)) * 5.2, 0.0, 1.0);
                vec3 sketchCol = (vr == 2) ? mix(vec3(0.96, 0.94, 0.90), baseCol * 1.1, 0.35) * (1.0 - edge) : vec3(1.0 - edge);
                outCol = mix(baseCol, sketchCol, inten);
              } else if (fxType == 47) {
                vec3 p = floor(baseCol * 6.0 + 0.5) / 6.0;
                outCol = mix(baseCol, p * 1.06, inten);
              } else if (fxType == 48) {
                bool border = uv.x < 0.06 || uv.x > 0.94 || uv.y < 0.06 || uv.y > 0.84;
                vec3 warm = baseCol * vec3(1.06, 1.02, 0.92);
                outCol = border ? vec3(0.96, 0.95, 0.92) : mix(baseCol, warm, inten);
              } else if (fxType == 49) {
                vec2 qUv = fract(uv * 2.0);
                vec3 qCol = texture2D(uTexSampler, qUv).rgb;
                float l = dot(qCol, vec3(0.299, 0.587, 0.114));
                vec3 tintQ = (uv.x < 0.5 && uv.y < 0.5) ? vec3(1.0, 0.25, 0.55)
                  : (uv.x >= 0.5 && uv.y < 0.5) ? vec3(0.1, 0.9, 1.0)
                  : (uv.x < 0.5) ? vec3(1.0, 0.85, 0.1) : vec3(0.6, 0.3, 1.0);
                outCol = mix(baseCol, mix(tintQ * 0.3, tintQ * 1.25, l), inten);
              } else if (fxType == 50) {
                float l = dot(baseCol, vec3(0.299, 0.587, 0.114));
                vec3 duo = mix(vec3(0.08, 0.12, 0.38), tint, smoothstep(0.12, 0.88, l));
                outCol = mix(baseCol, duo, inten);
              } else if (fxType == 51) {
                vec2 o = uTexelSize * 5.0;
                vec3 b = (texture2D(uTexSampler, clamp(uv + o, 0.0, 1.0)).rgb +
                          texture2D(uTexSampler, clamp(uv - o, 0.0, 1.0)).rgb + baseCol) / 3.0;
                outCol = clamp(mix(baseCol, baseCol * 0.72 + b * 0.45 + vec3(0.05, 0.03, 0.06), inten), 0.0, 1.0);
              } else if (fxType == 52) {
                // Opening / Closing: Horizontal Open (0), Vertical Open (1), Blur Open (2), Curtain Open (3), TV Off (4)
                float openP = smoothstep(0.0, 0.75, prog);
                if (vr == 0) {
                  float mask = step(abs(uv.x - 0.5), openP * 0.5);
                  outCol = baseCol * mix(1.0, mask, inten);
                } else if (vr == 1) {
                  float mask = step(abs(uv.y - 0.5), openP * 0.5);
                  outCol = baseCol * mix(1.0, mask, inten);
                } else if (vr == 2) {
                  float bAmt = (1.0 - openP) * inten;
                  outCol = mix(baseCol, sampleSoftBlur(uv, 4.0 + bAmt * 18.0), bAmt);
                } else if (vr == 3) {
                  float fold = abs(uv.x - 0.5);
                  float curtain = smoothstep(openP * 0.5 - 0.04, openP * 0.5 + 0.02, fold);
                  vec3 velvet = vec3(0.28, 0.04, 0.08) * (0.75 + 0.25 * sin(uv.x * 60.0));
                  outCol = mix(baseCol, velvet, curtain * inten);
                } else {
                  float closeP = smoothstep(0.15, 0.92, prog);
                  float hMask = smoothstep(0.008, 0.002, abs(uv.y - 0.5) - (1.0 - closeP) * 0.5);
                  float flashLine = exp(-abs(uv.y - 0.5) * 65.0) * smoothstep(0.45, 0.85, closeP) * (1.0 - smoothstep(0.85, 1.0, closeP));
                  outCol = baseCol * hMask + vec3(0.85, 0.96, 1.0) * flashLine * 1.4;
                }
              } else if (fxType == 53) {
                // Smart Sharpen (0) & HDR (1)
                vec3 blur = sampleSoftBlur(uv, 1.8 + rad * 2.5);
                if (vr == 1) {
                  float l = dot(baseCol, vec3(0.299, 0.587, 0.114));
                  vec3 detail = baseCol + (baseCol - blur) * 1.15 * inten;
                  vec3 sat = mix(vec3(l), detail, 1.0 + 0.45 * inten);
                  outCol = clamp((sat - 0.5) * (1.0 + 0.25 * inten) + 0.52, 0.0, 1.0);
                } else {
                  outCol = clamp(baseCol + (baseCol - blur) * (1.4 + inten * 2.2), 0.0, 1.0);
                }
              } else if (fxType == 54) {
                // FPS Lag (stutter ghosting)
                float q = floor(t * (4.0 + (1.0 - inten) * 6.0));
                vec2 jitter = vec2(hash(vec2(q, 1.0)) - 0.5, hash(vec2(q, 2.0)) - 0.5) * 0.025 * inten;
                vec3 lagCol = texture2D(uTexSampler, clamp(uv + jitter, 0.0, 1.0)).rgb;
                outCol = mix(baseCol, lagCol, 0.72);
              } else if (fxType == 55) {
                // Weather: Rain (0) & Snow (1)
                if (vr == 0) {
                  vec2 rUv = vec2(uv.x * 28.0 + uv.y * 4.0, uv.y * 6.0 - t * spd * 3.8);
                  float colId = floor(rUv.x);
                  float seed = hash(vec2(colId, floor(rUv.y)));
                  vec2 lc = fract(rUv);
                  float drop = smoothstep(0.08, 0.0, abs(lc.x - 0.5)) * smoothstep(0.0, 0.6, lc.y) * step(0.55, seed);
                  outCol = clamp(baseCol + tint * drop * inten * 0.75, 0.0, 1.0);
                } else {
                  vec2 sUv = vec2(uv.x * 12.0 + sin(uv.y * 5.0 + t * 2.0) * 0.4, uv.y * 12.0 - t * spd * 1.1);
                  float seed = hash(floor(sUv));
                  vec2 lc = fract(sUv) - 0.5;
                  float flake = smoothstep(0.24, 0.05, length(lc)) * step(0.58, seed);
                  outCol = clamp(baseCol + vec3(0.96, 0.98, 1.0) * flake * inten * 0.88, 0.0, 1.0);
                }
              } else if (fxType == 56) {
                // Atmosphere: Fog (0) & Smoke (1)
                vec2 mUv = (vr == 1)
                  ? vec2(uv.x * 4.5 + sin(uv.y * 5.0 + t) * 0.25, uv.y * 4.5 + t * pA.y * 1.1)
                  : vec2(uv.x * 3.0 + t * pA.y * 0.4, uv.y * 2.5);
                float f1 = vnoise(mUv);
                float f2 = vnoise(mUv * 2.1 + vec2(3.1, 1.7));
                float cloud = (f1 * 0.65 + f2 * 0.35);
                float mask = (vr == 1) ? smoothstep(0.25, 0.85, cloud) * smoothstep(0.10, 0.95, uv.y) : smoothstep(0.25, 0.80, cloud);
                outCol = mix(baseCol, mix(tint, vec3(0.92), 0.5), mask * inten * (vr == 1 ? 0.62 : 0.55));
              } else if (fxType == 58) {
                // Butterflies: Butterfly (0) & Dizzy Butterfly (1)
                vec2 bCenter = (vr == 1)
                  ? vec2(0.5 + 0.28 * cos(t * spd * 1.8), 0.45 + 0.18 * sin(t * spd * 2.4))
                  : vec2(fract(0.25 + t * pA.y * 0.35), 0.38 + 0.16 * sin(t * spd * 2.0));
                vec2 bp = (uv - bCenter) * 7.5;
                float flap = 0.55 + 0.45 * abs(sin(t * spd * 9.0));
                float leftW = exp(-distance(vec2(bp.x + 0.28 * flap, bp.y), vec2(0.0, 0.0)) * 5.5);
                float rightW = exp(-distance(vec2(bp.x - 0.28 * flap, bp.y), vec2(0.0, 0.0)) * 5.5);
                float wings = clamp(leftW + rightW, 0.0, 1.0);
                outCol = clamp(baseCol + tint * wings * inten * 1.25, 0.0, 1.0);
              } else if (fxType == 59) {
                // 4D FX: Time Echo (0), Seismic Bass (1), Parallax Depth (2), Holo Matrix (3)
                if (vr == 0) {
                  vec2 eOff1 = vec2(sin(t * spd * 1.8), cos(t * spd * 1.5)) * 0.036 * inten;
                  vec2 eOff2 = eOff1 * 2.1;
                  vec3 g1 = texture2D(uTexSampler, clamp(uv - eOff1, 0.0, 1.0)).rgb;
                  vec3 g2 = texture2D(uTexSampler, clamp(uv - eOff2, 0.0, 1.0)).rgb;
                  outCol = clamp(baseCol * 0.58 + g1 * vec3(0.0, 0.90, 1.0) * 0.42 + g2 * vec3(1.0, 0.22, 0.65) * 0.34, 0.0, 1.0);
                } else if (vr == 1) {
                  float beat = pow(max(0.0, sin(t * spd * 3.14159)), 6.0);
                  float shift = 0.024 * inten * beat;
                  float r = texture2D(uTexSampler, clamp(uv + vec2(shift, 0.0), 0.0, 1.0)).r;
                  float b = texture2D(uTexSampler, clamp(uv - vec2(shift, 0.0), 0.0, 1.0)).b;
                  float ring = exp(-abs(distance(uv, vec2(0.5)) - fract(t * pA.y * 1.8) * 0.65) * 28.0) * beat;
                  outCol = clamp(vec3(r, baseCol.g, b) + tint * ring * inten * 0.95, 0.0, 1.0);
                } else if (vr == 2) {
                  float edge = smoothstep(0.20, 0.56, distance(uv, vec2(0.5)));
                  vec3 bgBlur = sampleSoftBlur(uv, 4.0 + inten * 12.0);
                  outCol = clamp(mix(baseCol * 1.06, bgBlur * 0.85 + tint * 0.10, edge * inten * 0.85), 0.0, 1.0);
                } else {
                  float gx = step(0.93, fract(uv.x * 16.0));
                  float gy = step(0.93, fract(uv.y * 10.0 + t * pA.y * 0.5));
                  float scan = exp(-abs(uv.y - fract(t * pA.y * 0.7)) * 22.0);
                  vec3 holo = vec3(baseCol.r * 0.65, baseCol.g * 1.08, baseCol.b * 1.25);
                  outCol = clamp(mix(baseCol, holo, inten * 0.75) + (vec3(0.0, 0.9, 1.0) * max(gx, gy) * 0.45 + tint * scan * 0.65) * inten, 0.0, 1.0);
                }
              } else if (fxType == 60) {
                // Anamorphic Streak (0) & Cinema Halation (1)
                if (vr == 0) {
                  vec3 s1 = texture2D(uTexSampler, clamp(uv + vec2(0.04 * inten, 0.0), 0.0, 1.0)).rgb;
                  vec3 s2 = texture2D(uTexSampler, clamp(uv - vec2(0.04 * inten, 0.0), 0.0, 1.0)).rgb;
                  vec3 s3 = texture2D(uTexSampler, clamp(uv + vec2(0.08 * inten, 0.0), 0.0, 1.0)).rgb;
                  vec3 s4 = texture2D(uTexSampler, clamp(uv - vec2(0.08 * inten, 0.0), 0.0, 1.0)).rgb;
                  vec3 hi = max((s1 + s2 + s3 + s4) * 0.25 - vec3(0.52), vec3(0.0));
                  float flareAmp = dot(hi, vec3(0.333));
                  outCol = clamp(baseCol + tint * flareAmp * (1.8 + inten * 1.6), 0.0, 1.0);
                } else {
                  vec3 b = sampleSoftBlur(uv, 6.0 + inten * 12.0);
                  vec3 warmHi = max(b - vec3(0.50), vec3(0.0));
                  float halo = dot(warmHi, vec3(0.333));
                  outCol = clamp(baseCol + vec3(1.0, 0.24, 0.06) * halo * (1.4 + inten * 1.5), 0.0, 1.0);
                }
              } else if (fxType == 61) {
                // Thermal Infrared (0) & IR Night Stalker (1)
                float luma = dot(baseCol, vec3(0.299, 0.587, 0.114));
                if (vr == 0) {
                  vec3 therm = (luma < 0.28)
                    ? mix(vec3(0.04, 0.02, 0.28), vec3(0.52, 0.05, 0.68), luma / 0.28)
                    : (luma < 0.62)
                      ? mix(vec3(0.52, 0.05, 0.68), vec3(1.0, 0.25, 0.02), (luma - 0.28) / 0.34)
                      : mix(vec3(1.0, 0.25, 0.02), vec3(1.0, 0.98, 0.72), (luma - 0.62) / 0.38);
                  outCol = mix(baseCol, therm, inten);
                } else {
                  float grain = (hash(uv * 280.0 + t * 13.0) - 0.5) * 0.16;
                  float vig = smoothstep(0.86, 0.24, distance(uv, vec2(0.5)));
                  vec3 irCol = vec3(1.0, 0.14, 0.18) * clamp(luma * 1.55 + grain, 0.0, 1.0) * vig;
                  outCol = mix(baseCol, irCol, inten);
                }
              } else if (fxType == 62) {
                // Blueprint Wire (0), ASCII Terminal (1), Matrix Rain (2)
                if (vr == 0) {
                  vec2 e = uTexelSize * 2.2;
                  float g1 = dot(texture2D(uTexSampler, clamp(uv + vec2(e.x, 0.0), 0.0, 1.0)).rgb, vec3(0.3, 0.59, 0.11));
                  float g2 = dot(texture2D(uTexSampler, clamp(uv - vec2(e.x, 0.0), 0.0, 1.0)).rgb, vec3(0.3, 0.59, 0.11));
                  float g3 = dot(texture2D(uTexSampler, clamp(uv + vec2(0.0, e.y), 0.0, 1.0)).rgb, vec3(0.3, 0.59, 0.11));
                  float g4 = dot(texture2D(uTexSampler, clamp(uv - vec2(0.0, e.y), 0.0, 1.0)).rgb, vec3(0.3, 0.59, 0.11));
                  float edge = clamp((abs(g1 - g2) + abs(g3 - g4)) * 5.5, 0.0, 1.0);
                  float grid = max(step(0.95, fract(uv.x * 16.0)), step(0.95, fract(uv.y * 16.0))) * 0.25;
                  vec3 bp = vec3(0.04, 0.15, 0.42) + vec3(0.35, 0.88, 1.0) * (edge + grid);
                  outCol = mix(baseCol, clamp(bp, 0.0, 1.0), inten);
                } else if (vr == 1) {
                  float cells = 38.0;
                  vec2 qUv = floor(uv * cells) / cells;
                  vec2 l = fract(uv * cells) - 0.5;
                  float lum = dot(texture2D(uTexSampler, clamp(qUv, 0.0, 1.0)).rgb, vec3(0.299, 0.587, 0.114));
                  float glyph = step(max(abs(l.x), abs(l.y)), 0.12 + 0.34 * lum);
                  vec3 term = vec3(0.03, 0.07, 0.04) + tint * glyph * (0.35 + 0.85 * lum);
                  outCol = mix(baseCol, clamp(term, 0.0, 1.0), inten);
                } else {
                  float colId = floor(uv.x * 36.0);
                  float speedM = 0.6 + hash(vec2(colId, 1.3)) * 1.4;
                  float dropY = fract(uv.y + t * spd * 0.25 * speedM + hash(vec2(colId, 9.1)));
                  float rain = smoothstep(0.35, 0.0, dropY) * step(0.35, hash(vec2(colId, floor(uv.y * 36.0))));
                  vec3 dark = baseCol * vec3(0.25, 0.65, 0.35);
                  outCol = mix(baseCol, clamp(dark + vec3(0.18, 1.0, 0.42) * rain * 1.25, 0.0, 1.0), inten);
                }
              } else if (fxType == 63) {
                if (vr == 0) {
                  float grill = 0.78 + 0.22 * sin(uv.x * 320.0) * sin(uv.y * 240.0);
                  float vig = smoothstep(0.95, 0.48, distance(uv, vec2(0.5)));
                  outCol = baseCol * mix(1.0, grill * vig, inten);
                } else if (vr == 1) {
                  float r = distance(uv, vec2(0.5));
                  float ring = pow(0.5 + 0.5 * sin(r * 28.0 - t * spd * 5.0), 3.0);
                  outCol = clamp(baseCol * 0.82 + tint * ring * inten * 0.65, 0.0, 1.0);
                } else {
                  outCol = clamp(baseCol + tint * 0.14 * inten * smoothstep(0.35, 0.85, uv.y), 0.0, 1.0);
                }
              } else if (fxType == 64) {
                float bx = step(0.96, fract(uv.x * 3.0));
                float by = step(0.96, fract(uv.y * 2.0));
                outCol = clamp(baseCol + tint * max(bx, by) * 0.45 * inten, 0.0, 1.0);
              } else if (fxType == 65) {
                vec2 p = uv - 0.5;
                float ang = atan(p.y, p.x);
                float rays = pow(max(0.0, sin(ang * 44.0 + floor(t * spd * 8.0) * 1.9)), 8.0);
                float mask = smoothstep(0.16, 0.52, length(p));
                outCol = clamp(baseCol + tint * rays * mask * inten * 1.35, 0.0, 1.0);
              } else if (fxType == 66) {
                float lum = dot(baseCol, vec3(0.299, 0.587, 0.114));
                if (vr == 0) {
                  vec3 gold = mix(vec3(0.05, 0.04, 0.03), vec3(1.0, 0.84, 0.24), smoothstep(0.10, 0.88, lum));
                  outCol = mix(baseCol, gold, inten);
                } else {
                  vec3 synth = mix(vec3(0.12, 0.04, 0.35), vec3(1.0, 0.24, 0.68), smoothstep(0.15, 0.65, lum));
                  synth = mix(synth, vec3(0.0, 0.92, 1.0), smoothstep(0.65, 0.98, lum));
                  float horiz = step(0.93, fract(uv.y * 14.0)) * smoothstep(0.45, 0.95, uv.y);
                  outCol = mix(baseCol, clamp(synth + vec3(0.0, 0.9, 1.0) * horiz * 0.45, 0.0, 1.0), inten);
                }
              } else if (fxType == 67) {
                // Dedicated Analog Glitch: Y/C carrier smear + phosphor scanlines + RF snow burst + tint phase shift
                float yBand = floor(uv.y * (16.0 + freq * 5.0));
                float nBand = hash(vec2(yBand, floor(t * spd * 4.5)));
                float cShift = (0.010 + rad * 0.026) * inten * (0.6 + 0.8 * nBand);
                float rC = texture2D(uTexSampler, clamp(uv + vec2(cShift, 0.0), 0.0, 1.0)).r;
                float gC = baseCol.g;
                float bC = texture2D(uTexSampler, clamp(uv - vec2(cShift * 1.15, 0.0), 0.0, 1.0)).b;
                vec3 colSplit = vec3(rC, gC, bC);
                float crtLines = 0.82 + 0.18 * sin(uv.y * 280.0);
                float rfSnow = (hash(uv * 310.0 + t * 29.0) - 0.5) * 0.34 * inten * step(0.62, nBand);
                vec3 burstTint = mix(vec3(0.0, 0.95, 1.0), tint, 0.5) * step(0.84, nBand) * 0.35 * inten;
                outCol = clamp(colSplit * mix(1.0, crtLines, inten * 0.8) + vec3(rfSnow) + burstTint, 0.0, 1.0);
              } else if (fxType == 68) {
                // Dedicated Cyberpunk Laser: dual sweeping volumetric beams + floor cyber-grid + neon bloom
                vec3 cyanCol = vec3(0.0, 0.94, 1.0);
                float s1 = 0.25 + 0.50 * sin(t * spd * 1.6);
                float s2 = 0.75 - 0.50 * cos(t * spd * 1.9);
                float slope1 = 0.42 * sin(t * spd * 0.8);
                float slope2 = -0.38 * cos(t * spd * 0.7);
                float dBeam1 = abs((uv.x - s1) - (uv.y - 0.5) * slope1);
                float dBeam2 = abs((uv.x - s2) - (uv.y - 0.5) * slope2);
                float wScale = mix(65.0, 26.0, rad);
                float beam1 = exp(-dBeam1 * wScale) + 0.45 * exp(-dBeam1 * wScale * 0.22);
                float beam2 = exp(-dBeam2 * wScale) + 0.45 * exp(-dBeam2 * wScale * 0.22);
                float strobe = 0.75 + 0.25 * sin(t * spd * 8.0);
                // Horizon cyber laser floor reflection on bottom 35%
                float floorMask = smoothstep(0.58, 0.95, uv.y);
                float perspZ = max(0.08, uv.y - 0.52);
                float gridX = step(0.92, fract(((uv.x - 0.5) / perspZ) * (1.8 + freq * 0.6)));
                float gridY = step(0.88, fract((1.0 / perspZ) * 0.45 - t * spd * 1.1));
                float cyberGrid = max(gridX, gridY) * floorMask * 0.55;
                vec3 laserLight = (tint * beam1 + cyanCol * beam2) * strobe * (0.9 + inten * 1.45) + mix(cyanCol, tint, 0.45) * cyberGrid * inten;
                outCol = clamp(baseCol * (1.0 - inten * 0.22) + laserLight, 0.0, 1.0);
              } else if (fxType == 69) {
                // Split Diopter (0) & Velocity Radial Blur (1)
                if (vr == 0) {
                  float halfMask = smoothstep(0.45, 0.55, uv.x);
                  vec3 blurSide = sampleSoftBlur(uv, 5.0 + inten * 10.0);
                  outCol = mix(baseCol, blurSide, halfMask * inten);
                } else {
                  vec2 d = (uv - 0.5) * (0.04 * inten);
                  vec3 acc = baseCol;
                  for (int s = 1; s <= 4; s++) {
                    acc += texture2D(uTexSampler, clamp(uv - d * float(s) * 0.35, 0.0, 1.0)).rgb;
                  }
                  outCol = acc * 0.2;
                }
              } else if (fxType == 70) {
                // Datamosh Drift (0) & Pixel Sort (1)
                if (vr == 0) {
                  float block = hash(floor(uv * 16.0) + floor(t * spd * 3.0));
                  vec3 shiftCol = texture2D(uTexSampler, clamp(uv + vec2(0.03 * inten, 0.0), 0.0, 1.0)).rgb;
                  outCol = mix(baseCol, mix(shiftCol, tint, 0.22), step(0.45, block) * inten);
                } else {
                  float lum = dot(baseCol, vec3(0.299, 0.587, 0.114));
                  float streak = smoothstep(0.42, 0.92, lum);
                  vec3 sortSample = texture2D(uTexSampler, clamp(vec2(uv.x, uv.y - streak * 0.16 * inten), 0.0, 1.0)).rgb;
                  outCol = mix(baseCol, sortSample, streak * inten);
                }
              } else if (fxType == 71) {
                // Liquid Chrome (0) & Heat Mirage (1)
                if (vr == 0) {
                  float lum = dot(baseCol, vec3(0.299, 0.587, 0.114));
                  vec3 chrome = mix(vec3(0.12, 0.16, 0.24), vec3(0.95, 0.98, 1.0), 0.5 + 0.5 * sin(lum * 10.0 + t * spd * 2.0));
                  outCol = mix(baseCol, chrome, inten * 0.85);
                } else {
                  outCol = clamp(baseCol + tint * 0.18 * inten * smoothstep(0.35, 1.0, uv.y), 0.0, 1.0);
                }
              } else if (fxType == 72) {
                // Prism Rainbow Leak (0) & Gold Bokeh Orbs (1)
                if (vr == 0) {
                  vec3 prism = vec3(
                    0.5 + 0.5 * sin(uv.x * 8.0 + t * spd),
                    0.5 + 0.5 * sin(uv.x * 8.0 + t * spd + 2.094),
                    0.5 + 0.5 * sin(uv.x * 8.0 + t * spd + 4.188)
                  );
                  float mask = smoothstep(0.2, 0.85, uv.x + sin(uv.y * 4.0) * 0.18);
                  outCol = clamp(baseCol + prism * mask * inten * 0.55, 0.0, 1.0);
                } else {
                  vec2 gUv = uv * 8.0 + vec2(0.0, -t * spd * 0.45);
                  vec2 lc = fract(gUv) - 0.5;
                  float seed = hash(floor(gUv));
                  float orb = smoothstep(0.36, 0.18, length(lc)) * step(0.62, seed);
                  outCol = clamp(baseCol + tint * orb * inten * 0.90, 0.0, 1.0);
                }
              } else if (fxType == 73) {
                // 2.35:1 Cinema Letterbox (0) & VHS Tracking Tear (1)
                if (vr == 0) {
                  float bar = 0.125 * inten;
                  outCol = (uv.y < bar || uv.y > 1.0 - bar) ? vec3(0.0) : baseCol;
                } else {
                  float tearLine = exp(-abs(uv.y - fract(t * spd * 0.35)) * 45.0);
                  float snow = (hash(uv * 240.0 + t * 23.0) - 0.5) * 0.55 * tearLine;
                  outCol = clamp(baseCol + vec3(snow) + tint * tearLine * 0.45 * inten, 0.0, 1.0);
                }
              } else if (fxType == 74) {
                // X-Ray Neon Edge (0) & Flashbang Strobe (1)
                if (vr == 0) {
                  vec2 e = uTexelSize * 2.5;
                  float g1 = dot(texture2D(uTexSampler, clamp(uv + vec2(e.x, 0.0), 0.0, 1.0)).rgb, vec3(0.3, 0.59, 0.11));
                  float g2 = dot(texture2D(uTexSampler, clamp(uv - vec2(e.x, 0.0), 0.0, 1.0)).rgb, vec3(0.3, 0.59, 0.11));
                  float edge = clamp(abs(g1 - g2) * 7.0, 0.0, 1.0);
                  outCol = mix(baseCol, vec3(0.04, 0.06, 0.12) + tint * edge * 1.6, inten);
                } else {
                  float pulse = pow(max(0.0, sin(t * spd * 7.5)), 8.0);
                  outCol = mix(baseCol, vec3(1.0), pulse * inten * 0.85);
                }
              }

              return mix(baseCol, clamp(outCol, 0.0, 1.0), fxMix);
            }

            void main() {
              vec2 uv = vTexSamplingCoord;
              if (uActiveCount <= 0) {
                gl_FragColor = texture2D(uTexSampler, uv);
                return;
              }

              // First pass: accumulate geometric UV warps from all stacked effects
              if (uActiveCount > 0) uv = warpUvForEffect(uType0, uVar0, uv, uParamsA0, uTimeSec, uProg.x);
              if (uActiveCount > 1) uv = warpUvForEffect(uType1, uVar1, uv, uParamsA1, uTimeSec, uProg.y);
              if (uActiveCount > 2) uv = warpUvForEffect(uType2, uVar2, uv, uParamsA2, uTimeSec, uProg.z);
              if (uActiveCount > 3) uv = warpUvForEffect(uType3, uVar3, uv, uParamsA3, uTimeSec, uProg.w);

              vec4 baseSample = texture2D(uTexSampler, uv);
              vec3 col = baseSample.rgb;

              // Second pass: sequentially apply color/blur/glitch/light/weather/body effects
              if (uActiveCount > 0) col = applyColorEffect(uType0, uVar0, col, uv, uParamsA0, uParamsB0, uTimeSec, uProg.x);
              if (uActiveCount > 1) col = applyColorEffect(uType1, uVar1, col, uv, uParamsA1, uParamsB1, uTimeSec, uProg.y);
              if (uActiveCount > 2) col = applyColorEffect(uType2, uVar2, col, uv, uParamsA2, uParamsB2, uTimeSec, uProg.z);
              if (uActiveCount > 3) col = applyColorEffect(uType3, uVar3, col, uv, uParamsA3, uParamsB3, uTimeSec, uProg.w);

              gl_FragColor = vec4(col, baseSample.a);
            }
        """
    }
}
