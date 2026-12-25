package com.example.media

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.model.AudioIsolationMode
import com.example.model.ClipVoiceFxConfig
import com.example.model.VoiceEffectPreset
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Real-time Media3 AudioProcessor delivering CapCut-style Voice Effects (Chipmunk, Deep, Robot,
 * Megaphone, Echo, Cave, Radio, Lo-Fi, Tremolo) AND Audio Isolation (Keep Voice / Remove Voice)
 * during both live playback preview and MP4 export.
 */
@UnstableApi
class ClipVoiceFxAudioProcessor(
    private val config: ClipVoiceFxConfig
) : BaseAudioProcessor() {

    private var sampleRateHz = 44100
    private var channelCount = 2
    private var sampleIndex = 0L

    // Compact delay ring buffer for Echo / Cave (up to 450ms @ 48kHz)
    private var delayBuffer = FloatArray(1)
    private var delayPos = 0

    // Simple 1-pole high-pass and low-pass filter states per channel
    private var hpPrevIn = FloatArray(8)
    private var hpPrevOut = FloatArray(8)
    private var lpPrevOut = FloatArray(8)

    // 3-band State-Variable Crossover states per channel for mono/stereo vocal stem separation
    private var subLpState = FloatArray(8)
    private var airLpState = FloatArray(8)
    private var vocalEnv = 0f

    // Formant filter states (two resonant peaking bands per channel for timbre shift)
    private var f1Low = FloatArray(8)
    private var f1Band = FloatArray(8)
    private var f2Low = FloatArray(8)
    private var f2Band = FloatArray(8)

    // Pre-allocated scratch buffer (zero per-buffer GC allocation on audio thread)
    private var frameSamples = FloatArray(8)

    // Smooth dual-tap Hann-windowed fractional delay line for click-free Chipmunk / Deep
    private var pitchBuffer = FloatArray(1)
    private var pitchWritePos = 0
    private var pitchPhase = 0.0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val enc = inputAudioFormat.encoding
        if (enc != C.ENCODING_PCM_16BIT && enc != C.ENCODING_PCM_FLOAT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        sampleRateHz = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        channelCount = inputAudioFormat.channelCount.coerceIn(1, 8)
        frameSamples = FloatArray(channelCount)
        val delaySamples = (sampleRateHz * 0.32f).toInt().coerceAtLeast(1024)
        delayBuffer = FloatArray(delaySamples * channelCount)
        delayPos = 0
        val pitchWindow = (sampleRateHz * 0.045f).toInt().coerceIn(1024, 4096)
        pitchBuffer = FloatArray(pitchWindow * channelCount)
        pitchWritePos = 0
        pitchPhase = 0.0
        hpPrevIn = FloatArray(channelCount)
        hpPrevOut = FloatArray(channelCount)
        lpPrevOut = FloatArray(channelCount)
        subLpState = FloatArray(channelCount)
        airLpState = FloatArray(channelCount)
        vocalEnv = 0f
        f1Low = FloatArray(channelCount)
        f1Band = FloatArray(channelCount)
        f2Low = FloatArray(channelCount)
        f2Band = FloatArray(channelCount)
        sampleIndex = 0L
        return inputAudioFormat
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        clearDspState()
    }

    override fun onReset() {
        clearDspState()
    }

    private fun clearDspState() {
        delayBuffer.fill(0f)
        delayPos = 0
        pitchBuffer.fill(0f)
        pitchWritePos = 0
        pitchPhase = 0.0
        hpPrevIn.fill(0f)
        hpPrevOut.fill(0f)
        lpPrevOut.fill(0f)
        subLpState.fill(0f)
        airLpState.fill(0f)
        vocalEnv = 0f
        f1Low.fill(0f)
        f1Band.fill(0f)
        f2Low.fill(0f)
        f2Band.fill(0f)
        sampleIndex = 0L
    }

    private fun readPitchLinear(delayOffsetFrames: Double, ch: Int, pitchFrames: Int): Float {
        var pos = pitchWritePos.toDouble() - delayOffsetFrames
        while (pos < 0.0) pos += pitchFrames
        while (pos >= pitchFrames) pos -= pitchFrames
        val idx0 = pos.toInt() % pitchFrames
        val idx1 = (idx0 + 1) % pitchFrames
        val frac = (pos - idx0.toDouble()).toFloat()
        val s0 = pitchBuffer[idx0 * channelCount + ch]
        val s1 = pitchBuffer[idx1 * channelCount + ch]
        return s0 + (s1 - s0) * frac
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val isFloat = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val bytesPerSample = if (isFloat) 4 else 2
        val bytesPerFrame = bytesPerSample * channelCount
        val frameCount = remaining / bytesPerFrame
        if (frameCount <= 0) {
            inputBuffer.position(inputBuffer.limit())
            return
        }

        val outputBuffer = replaceOutputBuffer(frameCount * bytesPerFrame)
        val intensity = config.effectIntensity.coerceIn(0f, 1f)
        val voiceFx = config.voiceEffect
        val isoMode = config.isolationMode
        val delayFrames = (delayBuffer.size / channelCount).coerceAtLeast(1)
        val pitchFrames = (pitchBuffer.size / channelCount).coerceAtLeast(1)
        val targetPitchFactor = config.effectivePitchFactor()
        val hasPitchShift = kotlin.math.abs(targetPitchFactor - 1.0f) > 0.015f
        val hasManualPitch = kotlin.math.abs(config.pitchSemitones) > 0.05f
        val phaseStep = if (hasPitchShift) {
            (1.0 - targetPitchFactor.toDouble()) / pitchFrames.toDouble()
        } else 0.0

        // Crossover coefficients (~220Hz sub split & ~3.8kHz air split) for 3-band vocal stem isolation
        val subCutoffAlpha = (1.0 - kotlin.math.exp(-2.0 * PI * 220.0 / sampleRateHz)).toFloat().coerceIn(0.01f, 0.4f)
        val airCutoffAlpha = (1.0 - kotlin.math.exp(-2.0 * PI * 3800.0 / sampleRateHz)).toFloat().coerceIn(0.15f, 0.85f)
        val hpAlpha = 0.94f
        val lpAlpha = when (voiceFx) {
            VoiceEffectPreset.MEGAPHONE, VoiceEffectPreset.RADIO -> 0.28f
            VoiceEffectPreset.LOFI -> 0.18f
            else -> 0.42f
        }

        if (frameSamples.size < channelCount) {
            frameSamples = FloatArray(channelCount)
        }

        for (f in 0 until frameCount) {
            for (ch in 0 until channelCount) {
                frameSamples[ch] = if (isFloat) inputBuffer.float else (inputBuffer.short.toFloat() / 32768f)
            }

            // 1. Hybrid Stereo Mid-Side + 3-Band Mono/Stereo Vocal Stem Separator
            if (isoMode != AudioIsolationMode.OFF) {
                if (channelCount >= 2) {
                    val mid = (frameSamples[0] + frameSamples[1]) * 0.5f
                    val side = (frameSamples[0] - frameSamples[1]) * 0.5f
                    if (isoMode == AudioIsolationMode.KEEP_VOICE) {
                        frameSamples[0] = mid * 1.18f + side * 0.10f
                        frameSamples[1] = mid * 1.18f - side * 0.10f
                    } else if (isoMode == AudioIsolationMode.REMOVE_VOICE) {
                        // Keep stereo side energy + blend low/high outside the center vocal band so drums/bass remain full
                        val lowL = subLpState[0] + subCutoffAlpha * (frameSamples[0] - subLpState[0])
                        val lowR = subLpState[1] + subCutoffAlpha * (frameSamples[1] - subLpState[1])
                        frameSamples[0] = side * 1.38f + lowL * 0.55f
                        frameSamples[1] = -side * 1.38f + lowR * 0.55f
                    }
                }
            }

            val tSec = sampleIndex.toDouble() / sampleRateHz.toDouble()
            val phaseA = pitchPhase
            val phaseB = (pitchPhase + 0.5).let { if (it >= 1.0) it - 1.0 else it }
            val delayA = phaseA * (pitchFrames - 2) + 1.0
            val delayB = phaseB * (pitchFrames - 2) + 1.0
            // Smooth Hann window crossfade eliminates wraparound pops completely
            val winA = (0.5 - 0.5 * kotlin.math.cos(2.0 * PI * phaseA)).toFloat()
            val winB = 1.0f - winA

            for (ch in 0 until channelCount) {
                var x = frameSamples[ch]

                // Apply 3-band spectral stem shaping (works for BOTH Mono and Stereo tracks)
                if (isoMode != AudioIsolationMode.OFF) {
                    val sub = subLpState[ch] + subCutoffAlpha * (x - subLpState[ch])
                    subLpState[ch] = sub
                    val midPlusLow = airLpState[ch] + airCutoffAlpha * (x - airLpState[ch])
                    airLpState[ch] = midPlusLow
                    val vocalCore = midPlusLow - sub
                    val air = x - midPlusLow
                    if (ch == 0) {
                        val absV = kotlin.math.abs(vocalCore)
                        val coeff = if (absV > vocalEnv) 0.04f else 0.002f
                        vocalEnv += coeff * (absV - vocalEnv)
                    }
                    val presenceGate = (0.45f + (vocalEnv * 8.0f).coerceIn(0f, 0.55f))
                    x = VocalStemIsolationMath.mixBandsForMode(
                        mode = isoMode,
                        sub = sub,
                        vocalCore = vocalCore,
                        air = air,
                        presenceGate = presenceGate,
                        isMono = channelCount == 1
                    )
                }

                // 1.5. Continuous Hann-windowed Pitch Shift (runs cleanly for manual slider & Chipmunk/Deep/Cave)
                if (hasPitchShift) {
                    val writeIdx = pitchWritePos * channelCount + ch
                    pitchBuffer[writeIdx] = x
                    val tapA = readPitchLinear(delayA, ch, pitchFrames)
                    val tapB = readPitchLinear(delayB, ch, pitchFrames)
                    val pitched = tapA * winA + tapB * winB
                    val pitchBlend = if (hasManualPitch) 1.0f else intensity
                    x = x + (pitched - x) * pitchBlend
                }

                // 2. Voice Effect DSP (layered cleanly after pitch stage)
                val dry = x
                var wet = x
                when (voiceFx) {
                    VoiceEffectPreset.ORIGINAL,
                    VoiceEffectPreset.CHIPMUNK,
                    VoiceEffectPreset.DEEP_BASS -> Unit
                    VoiceEffectPreset.ROBOT -> {
                        val carrier = sin(2.0 * PI * 92.0 * tSec).toFloat()
                        wet = x * (0.25f + 0.95f * carrier)
                    }
                    VoiceEffectPreset.MEGAPHONE, VoiceEffectPreset.RADIO -> {
                        val hp = hpAlpha * (hpPrevOut[ch] + x - hpPrevIn[ch])
                        hpPrevIn[ch] = x
                        hpPrevOut[ch] = hp
                        val lp = lpPrevOut[ch] + lpAlpha * (hp - lpPrevOut[ch])
                        lpPrevOut[ch] = lp
                        val drive = if (voiceFx == VoiceEffectPreset.MEGAPHONE) 3.4f else 2.0f
                        wet = tanh((lp * drive).toDouble()).toFloat() * 0.88f
                    }
                    VoiceEffectPreset.ECHO, VoiceEffectPreset.CAVE -> {
                        val tapOffset = if (voiceFx == VoiceEffectPreset.CAVE) (delayFrames * 3) / 4 else delayFrames / 2
                        val readPos = ((delayPos - tapOffset) % delayFrames + delayFrames) % delayFrames
                        val delayed = delayBuffer[readPos * channelCount + ch]
                        val fb = if (voiceFx == VoiceEffectPreset.CAVE) 0.56f else 0.42f
                        delayBuffer[delayPos * channelCount + ch] = (x + delayed * fb).coerceIn(-1f, 1f)
                        wet = x * 0.85f + delayed * 0.65f
                    }
                    VoiceEffectPreset.LOFI -> {
                        val steps = 22f
                        val crushed = kotlin.math.round(x * steps) / steps
                        val lp = lpPrevOut[ch] + lpAlpha * (crushed - lpPrevOut[ch])
                        lpPrevOut[ch] = lp
                        wet = lp
                    }
                    VoiceEffectPreset.TREMOLO -> {
                        val mod = 0.52f + 0.48f * sin(2.0 * PI * 7.5 * tSec).toFloat()
                        wet = x * mod
                    }
                }

                val rawOut = dry + (wet - dry) * intensity

                // 3. Independent Formant Shift (-1.0 deep/masculine throat .. +1.0 bright/high timbre)
                val formantAmt = config.formantShift.coerceIn(-1f, 1f)
                val shapedOut = if (kotlin.math.abs(formantAmt) > 0.03f) {
                    val f1Hz = (520.0 + formantAmt * 260.0).coerceIn(240.0, 920.0)
                    val f2Hz = (1450.0 + formantAmt * 720.0).coerceIn(720.0, 2600.0)
                    val g1 = (2.0 * sin(PI * f1Hz / sampleRateHz)).toFloat().coerceIn(0.01f, 0.7f)
                    val g2 = (2.0 * sin(PI * f2Hz / sampleRateHz)).toFloat().coerceIn(0.01f, 0.85f)
                    val q = 0.42f

                    val hp1 = rawOut - f1Low[ch] - q * f1Band[ch]
                    f1Band[ch] += g1 * hp1
                    f1Low[ch] += g1 * f1Band[ch]

                    val hp2 = rawOut - f2Low[ch] - q * f2Band[ch]
                    f2Band[ch] += g2 * hp2
                    f2Low[ch] += g2 * f2Band[ch]

                    val formantResonance = (f1Band[ch] * 0.55f + f2Band[ch] * 0.45f) * 1.15f
                    rawOut * (1f - kotlin.math.abs(formantAmt) * 0.35f) + formantResonance * kotlin.math.abs(formantAmt)
                } else rawOut

                val out = shapedOut.coerceIn(-0.98f, 0.98f)
                if (isFloat) {
                    outputBuffer.putFloat(out)
                } else {
                    outputBuffer.putShort((out * 32767f).toInt().toShort())
                }
            }

            if (hasPitchShift) {
                pitchWritePos = (pitchWritePos + 1) % pitchFrames
                pitchPhase += phaseStep
                if (pitchPhase >= 1.0) pitchPhase -= 1.0
                if (pitchPhase < 0.0) pitchPhase += 1.0
            }
            delayPos = (delayPos + 1) % delayFrames
            sampleIndex++
        }

        outputBuffer.flip()
    }
}

object VocalStemIsolationMath {
    /**
     * Mixes 3 spectral bands (sub <220Hz, vocal core 220Hz-3.8kHz, air >3.8kHz)
     * cleanly for both mono and stereo audio stems. Pure JVM-testable.
     */
    fun mixBandsForMode(
        mode: AudioIsolationMode,
        sub: Float,
        vocalCore: Float,
        air: Float,
        presenceGate: Float,
        isMono: Boolean
    ): Float {
        return when (mode) {
            AudioIsolationMode.OFF -> sub + vocalCore + air
            AudioIsolationMode.KEEP_VOICE -> {
                val gate = presenceGate.coerceIn(0.25f, 1.0f)
                val subAtten = if (isMono) 0.14f else 0.20f
                val coreBoost = if (isMono) 1.32f else 1.24f
                val airWeight = if (isMono) 0.42f else 0.48f
                sub * subAtten + vocalCore * coreBoost * gate + air * airWeight * gate
            }
            AudioIsolationMode.REMOVE_VOICE -> {
                val coreRemain = if (isMono) 0.20f else 0.34f
                sub * 0.94f + vocalCore * coreRemain + air * 0.92f
            }
        }
    }
}
