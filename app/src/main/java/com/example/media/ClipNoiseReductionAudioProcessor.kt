package com.example.media

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.model.ClipAudioCleanupConfig
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Pure-Kotlin real-time DSP math for per-clip Reduce Noise, Hum/Rumble Removal, and Vocal Clarity.
 * Used both by [ClipNoiseReductionAudioProcessor] and unit tests.
 */
object ClipNoiseReductionMath {

    fun highPassAlpha(cutoffHz: Float, sampleRate: Int): Float {
        val sr = sampleRate.coerceAtLeast(8_000).toFloat()
        val rc = 1.0f / (2.0f * PI.toFloat() * cutoffHz.coerceIn(20f, 400f))
        val dt = 1.0f / sr
        return rc / (rc + dt)
    }

    /**
     * Computes smooth soft-knee expander gain for background noise reduction.
     * Signals well below the adaptive threshold are attenuated smoothly; speech stays transparent.
     */
    fun computeNoiseGateGain(envelope: Float, strength: Float): Float {
        val s = strength.coerceIn(0f, 1f)
        if (s <= 0.01f) return 1.0f
        // Threshold scales between -46 dB (0.005) and -26 dB (0.05) based on strength
        val threshold = 0.006f + s * 0.042f
        val floorGain = (1.0f - s * 0.88f).coerceIn(0.08f, 1.0f)
        if (envelope >= threshold) return 1.0f
        val ratio = (envelope / threshold).coerceIn(0f, 1f)
        // Smooth cubic soft-knee curve avoids harsh clipping artifacts
        val knee = ratio * ratio * (3f - 2f * ratio)
        return floorGain + (1.0f - floorGain) * knee
    }
}

/**
 * Real-time Media3 AudioProcessor providing CapCut-style per-clip "Reduce Noise",
 * low-frequency hum/rumble cut, and vocal clarity enhancement during both live preview
 * and MP4 export.
 */
@UnstableApi
class ClipNoiseReductionAudioProcessor(
    private val config: ClipAudioCleanupConfig
) : BaseAudioProcessor() {

    private var prevInput = FloatArray(2)
    private var prevHighPass = FloatArray(2)
    private var prevLowPass = FloatArray(2)
    private var prevVocalLowPass = FloatArray(2)
    private var frameSamples = FloatArray(2)
    private var envFollower = 0f
    private var currentGain = 1f
    private var hpAlpha = 0.985f
    private var presenceAlpha = 0.35f
    private var vocalLpAlpha = 0.45f
    private var attackCoeff = 0.01f
    private var releaseCoeff = 0.001f

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        val encoding = inputAudioFormat.encoding
        if (encoding != C.ENCODING_PCM_16BIT && encoding != C.ENCODING_PCM_FLOAT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val sr = inputAudioFormat.sampleRate.coerceAtLeast(8_000)
        prevInput = FloatArray(channels)
        prevHighPass = FloatArray(channels)
        prevLowPass = FloatArray(channels)
        prevVocalLowPass = FloatArray(channels)
        frameSamples = FloatArray(channels)
        val cutoffHz = when {
            config.vocalIsolationEnabled -> 240f
            config.deHumEnabled -> 115f
            else -> 65f
        }
        hpAlpha = ClipNoiseReductionMath.highPassAlpha(cutoffHz = cutoffHz, sampleRate = sr)
        // Simple 1-pole split around ~2.2kHz to gently lift vocal consonants when clarity > 0
        presenceAlpha = exp(-2.0 * PI * 2200.0 / sr).toFloat().coerceIn(0.05f, 0.95f)
        // Speech upper ceiling ~4.2kHz for Vocal Isolation mode
        vocalLpAlpha = exp(-2.0 * PI * 4200.0 / sr).toFloat().coerceIn(0.05f, 0.95f)
        attackCoeff = 1f - exp(-1.0 / (0.006 * sr)).toFloat()
        releaseCoeff = 1f - exp(-1.0 / (0.095 * sr)).toFloat()
        envFollower = 0f
        currentGain = 1f
        return inputAudioFormat
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        prevInput.fill(0f)
        prevHighPass.fill(0f)
        prevLowPass.fill(0f)
        prevVocalLowPass.fill(0f)
        envFollower = 0f
        currentGain = 1f
    }

    override fun onReset() {
        prevInput.fill(0f)
        prevHighPass.fill(0f)
        prevLowPass.fill(0f)
        prevVocalLowPass.fill(0f)
        envFollower = 0f
        currentGain = 1f
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val encoding = inputAudioFormat.encoding
        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val bytesPerFrame = bytesPerSample * channels
        val totalFrames = remaining / bytesPerFrame
        if (totalFrames <= 0) {
            inputBuffer.position(inputBuffer.limit())
            return
        }

        val out = replaceOutputBuffer(totalFrames * bytesPerFrame)
        val reduceNoise = config.reduceNoiseEnabled
        val vocalIso = config.vocalIsolationEnabled
        val strength = config.noiseReductionStrength.coerceIn(0f, 1f)
        val deHum = config.deHumEnabled || reduceNoise || vocalIso
        val clarityBoost = (config.voiceClarityBoost.coerceIn(0f, 1f) + if (vocalIso) 0.35f else 0f)
            .coerceAtMost(1.2f) * 0.45f
        if (frameSamples.size < channels) {
            frameSamples = FloatArray(channels)
        }

        for (f in 0 until totalFrames) {
            var peakAbs = 0f
            for (ch in 0 until channels) {
                val raw = if (encoding == C.ENCODING_PCM_FLOAT) {
                    inputBuffer.getFloat()
                } else {
                    inputBuffer.getShort() / 32768f
                }

                // 1. High-pass rumble, AC hum & sub-bass music removal
                var sample = if (deHum) {
                    val hp = hpAlpha * (prevHighPass[ch] + raw - prevInput[ch])
                    prevInput[ch] = raw
                    prevHighPass[ch] = hp
                    hp
                } else {
                    raw
                }

                // 2. Vocal Isolation speech-band upper ceiling (~4.2kHz trims harsh cymbal/hiss)
                if (vocalIso) {
                    val vlp = (1f - vocalLpAlpha) * sample + vocalLpAlpha * prevVocalLowPass[ch]
                    prevVocalLowPass[ch] = vlp
                    sample = vlp * 1.18f
                }

                // 3. Optional vocal presence boost (high-shelf clarity)
                if (clarityBoost > 0.01f) {
                    val lp = (1f - presenceAlpha) * sample + presenceAlpha * prevLowPass[ch]
                    prevLowPass[ch] = lp
                    val highBand = sample - lp
                    sample += highBand * clarityBoost
                }

                frameSamples[ch] = sample
                val a = abs(sample)
                if (a > peakAbs) peakAbs = a
            }

            // 3b. Center-channel Mid/Side extraction for stereo Vocal Isolation (attenuates panned instruments)
            if (vocalIso && channels >= 2) {
                val mid = (frameSamples[0] + frameSamples[1]) * 0.5f
                val side = (frameSamples[0] - frameSamples[1]) * 0.5f
                frameSamples[0] = mid + side * 0.16f
                frameSamples[1] = mid - side * 0.16f
            }

            // 4. Smooth envelope follower + adaptive soft noise gate
            val coeff = if (peakAbs > envFollower) attackCoeff else releaseCoeff
            envFollower += coeff * (peakAbs - envFollower)

            val targetGain = if (reduceNoise || vocalIso) {
                ClipNoiseReductionMath.computeNoiseGateGain(
                    envFollower,
                    if (vocalIso) maxOf(strength, 0.58f) else strength
                )
            } else {
                1.0f
            }
            val gainCoeff = if (targetGain > currentGain) attackCoeff * 1.5f else releaseCoeff
            currentGain += gainCoeff.coerceAtMost(1f) * (targetGain - currentGain)

            for (ch in 0 until channels) {
                val processed = (frameSamples[ch] * currentGain).coerceIn(-0.99f, 0.99f)
                if (encoding == C.ENCODING_PCM_FLOAT) {
                    out.putFloat(processed)
                } else {
                    val s16 = (processed * 32767f).roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    out.putShort(s16.toShort())
                }
            }
        }

        out.flip()
    }
}
