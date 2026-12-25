package com.example.media

import android.content.ContentValues
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.RoomNoiseProfileResult
import com.example.model.StudioMicModel
import com.example.model.StudioVoiceAnalysis
import com.example.model.VoiceDspSettings
import com.example.model.VoiceExportFormat
import com.example.model.VoiceSilenceConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Pure Kotlin studio-grade Biquad filter (RBJ Audio EQ Cookbook).
 */
class BiquadFilter {
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var z1 = 0f
    private var z2 = 0f

    fun reset() {
        z1 = 0f
        z2 = 0f
    }

    fun setHighPass(sampleRate: Float, freqHz: Float, q: Float = 0.707f) {
        val w0 = (2.0 * PI * freqHz / sampleRate).coerceIn(0.001, PI * 0.95)
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val a0 = 1.0 + alpha
        b0 = ((1.0 + cosW0) / 2.0 / a0).toFloat()
        b1 = (-(1.0 + cosW0) / a0).toFloat()
        b2 = ((1.0 + cosW0) / 2.0 / a0).toFloat()
        a1 = (-2.0 * cosW0 / a0).toFloat()
        a2 = ((1.0 - alpha) / a0).toFloat()
    }

    fun setLowPass(sampleRate: Float, freqHz: Float, q: Float = 0.707f) {
        val w0 = (2.0 * PI * freqHz / sampleRate).coerceIn(0.001, PI * 0.95)
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val a0 = 1.0 + alpha
        b0 = ((1.0 - cosW0) / 2.0 / a0).toFloat()
        b1 = ((1.0 - cosW0) / a0).toFloat()
        b2 = ((1.0 - cosW0) / 2.0 / a0).toFloat()
        a1 = (-2.0 * cosW0 / a0).toFloat()
        a2 = ((1.0 - alpha) / a0).toFloat()
    }

    fun setBandPass(sampleRate: Float, freqHz: Float, q: Float = 1.4f) {
        val w0 = (2.0 * PI * freqHz / sampleRate).coerceIn(0.001, PI * 0.95)
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val a0 = 1.0 + alpha
        b0 = (alpha / a0).toFloat()
        b1 = 0f
        b2 = (-alpha / a0).toFloat()
        a1 = (-2.0 * cosW0 / a0).toFloat()
        a2 = ((1.0 - alpha) / a0).toFloat()
    }

    fun setPeakingEq(sampleRate: Float, freqHz: Float, q: Float, gainDb: Float) {
        if (abs(gainDb) < 0.05f) {
            b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
            return
        }
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = (2.0 * PI * freqHz / sampleRate).coerceIn(0.001, PI * 0.95)
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val a0 = 1.0 + alpha / a
        b0 = ((1.0 + alpha * a) / a0).toFloat()
        b1 = (-2.0 * cosW0 / a0).toFloat()
        b2 = ((1.0 - alpha * a) / a0).toFloat()
        a1 = (-2.0 * cosW0 / a0).toFloat()
        a2 = ((1.0 - alpha / a) / a0).toFloat()
    }

    fun setLowShelf(sampleRate: Float, freqHz: Float, gainDb: Float) {
        if (abs(gainDb) < 0.05f) {
            b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
            return
        }
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = (2.0 * PI * freqHz / sampleRate).coerceIn(0.001, PI * 0.95)
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val beta = sqrt(a) * sinW0
        val a0 = (a + 1.0) + (a - 1.0) * cosW0 + beta
        b0 = (a * ((a + 1.0) - (a - 1.0) * cosW0 + beta) / a0).toFloat()
        b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0) / a0).toFloat()
        b2 = (a * ((a + 1.0) - (a - 1.0) * cosW0 - beta) / a0).toFloat()
        a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW0) / a0).toFloat()
        a2 = (((a + 1.0) + (a - 1.0) * cosW0 - beta) / a0).toFloat()
    }

    fun setHighShelf(sampleRate: Float, freqHz: Float, gainDb: Float) {
        if (abs(gainDb) < 0.05f) {
            b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
            return
        }
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = (2.0 * PI * freqHz / sampleRate).coerceIn(0.001, PI * 0.95)
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val beta = sqrt(a) * sinW0
        val a0 = (a + 1.0) - (a - 1.0) * cosW0 + beta
        b0 = (a * ((a + 1.0) + (a - 1.0) * cosW0 + beta) / a0).toFloat()
        b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0) / a0).toFloat()
        b2 = (a * ((a + 1.0) + (a - 1.0) * cosW0 - beta) / a0).toFloat()
        a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW0) / a0).toFloat()
        a2 = (((a + 1.0) - (a - 1.0) * cosW0 - beta) / a0).toFloat()
    }

    fun process(x: Float): Float {
        val y = b0 * x + z1
        z1 = b1 * x - a1 * y + z2
        z2 = b2 * x - a2 * y
        return if (y.isFinite()) y else 0f
    }
}

/**
 * Stateful real-time & offline studio Voice DSP chain.
 * Runs sample-by-sample with zero per-sample allocations so both live playback and offline render
 * match identically with zero glitches or AudioTrack recreation.
 */
class VoiceDspChain(private val sampleRate: Int = 44100) {
    private val sr = sampleRate.toFloat()
    private val hpf = BiquadFilter()
    private val humCutHpf = BiquadFilter()
    private val eqBass = BiquadFilter()
    private val eqLowMid = BiquadFilter()
    private val eqMid = BiquadFilter()
    private val eqHighMid = BiquadFilter()
    private val eqTreble = BiquadFilter()
    private val sibilanceDetect = BiquadFilter()
    private val chestWarmthBand = BiquadFilter()
    private val airExciterBand = BiquadFilter()
    private val condenserAirShelf = BiquadFilter()

    private var gateEnvelope = 0f
    private var gateGain = 1f
    private var deEssEnvelope = 0f
    private var fastEnv = 0f
    private var slowEnv = 0f
    private var compEnvDb = -96f
    private var duckGain = 1f

    // Multi-tap Schroeder Reverb combs
    private val combDelays = intArrayOf(
        (sampleRate * 0.0297f).toInt(),
        (sampleRate * 0.0371f).toInt(),
        (sampleRate * 0.0411f).toInt(),
        (sampleRate * 0.0437f).toInt()
    )
    private val combBuffers = Array(combDelays.size) { FloatArray(combDelays[it]) }
    private val combIndices = IntArray(combDelays.size)

    // Echo delay buffer (up to 750ms)
    private val echoBuffer = FloatArray((sampleRate * 0.75f).toInt().coerceAtLeast(1024))
    private var echoWriteIdx = 0

    private var lastAppliedSettings: VoiceDspSettings? = null

    init {
        sibilanceDetect.setBandPass(sr, 6500f, 1.5f)
        hpf.setHighPass(sr, 80f, 0.707f)
        humCutHpf.setHighPass(sr, 98f, 0.80f)
        chestWarmthBand.setLowPass(sr, 250f, 0.707f)
        airExciterBand.setBandPass(sr, 4200f, 1.1f)
        condenserAirShelf.setHighShelf(sr, 11500f, 0f)
    }

    fun reset() {
        hpf.reset()
        humCutHpf.reset()
        eqBass.reset()
        eqLowMid.reset()
        eqMid.reset()
        eqHighMid.reset()
        eqTreble.reset()
        sibilanceDetect.reset()
        chestWarmthBand.reset()
        airExciterBand.reset()
        condenserAirShelf.reset()
        gateEnvelope = 0f
        gateGain = 1f
        deEssEnvelope = 0f
        fastEnv = 0f
        slowEnv = 0f
        compEnvDb = -96f
        duckGain = 1f
        combBuffers.forEach { it.fill(0f) }
        combIndices.fill(0)
        echoBuffer.fill(0f)
        echoWriteIdx = 0
    }

    fun updateFiltersIfNeeded(settings: VoiceDspSettings) {
        val prev = lastAppliedSettings
        if (prev == null ||
            prev.eqBassDb != settings.eqBassDb ||
            prev.eqLowMidDb != settings.eqLowMidDb ||
            prev.eqMidDb != settings.eqMidDb ||
            prev.eqHighMidDb != settings.eqHighMidDb ||
            prev.eqTrebleDb != settings.eqTrebleDb ||
            prev.noiseReductionAmount != settings.noiseReductionAmount ||
            prev.airPresence != settings.airPresence
        ) {
            val hpfFreq = 65f + settings.noiseReductionAmount.coerceIn(0f, 1f) * 75f
            hpf.setHighPass(sr, hpfFreq, 0.707f)
            eqBass.setLowShelf(sr, 100f, settings.eqBassDb.coerceIn(-12f, 12f))
            eqLowMid.setPeakingEq(sr, 350f, 1.1f, settings.eqLowMidDb.coerceIn(-12f, 12f))
            eqMid.setPeakingEq(sr, 1000f, 1.1f, settings.eqMidDb.coerceIn(-12f, 12f))
            eqHighMid.setPeakingEq(sr, 3500f, 1.2f, settings.eqHighMidDb.coerceIn(-12f, 12f))
            eqTreble.setHighShelf(sr, 10000f, settings.eqTrebleDb.coerceIn(-12f, 12f))
            condenserAirShelf.setHighShelf(sr, 11500f, settings.airPresence.coerceIn(0f, 1f) * 5.2f)
            lastAppliedSettings = settings
        }
    }

    /**
     * Processes one mono voice sample and mixes an optional BGM sample with Auto-Ducking.
     */
    fun processSample(voiceIn: Float, bgmIn: Float, settings: VoiceDspSettings): Float {
        if (settings.bypassOriginal) {
            val rawMix = voiceIn * settings.voiceVolume + bgmIn * settings.bgmVolume
            return rawMix.coerceIn(-1f, 1f)
        }

        updateFiltersIfNeeded(settings)

        // 1. 98Hz AC/Fan Low Hum Cut + Adaptive High-Pass Rumble Filter
        var x = if (settings.lowHumCutEnabled) humCutHpf.process(voiceIn) else voiceIn
        if (settings.noiseReductionAmount > 0.02f) {
            val filtered = hpf.process(x)
            x = x * (1f - settings.noiseReductionAmount) + filtered * settings.noiseReductionAmount
        }

        // 2. Noise Gate + Learned Room Floor Attenuation
        val absX = abs(x)
        val envCoeff = if (absX > gateEnvelope) 0.08f else 0.0012f
        gateEnvelope += envCoeff * (absX - gateEnvelope)
        val envDb = linearToDb(gateEnvelope)
        val gateThresh = if (settings.roomNoiseLearned) {
            maxOf(settings.noiseGateThresholdDb, (settings.learnedNoiseFloorDb + 5.5f).coerceIn(-62f, -26f))
        } else {
            settings.noiseGateThresholdDb
        }
        val nrStrength = settings.noiseReductionAmount.coerceIn(0f, 1f)
        val targetGateGain = when {
            envDb >= gateThresh -> 1f
            envDb <= gateThresh - 14f -> (1f - nrStrength * 0.94f).coerceIn(0.03f, 1f)
            else -> {
                val t = (envDb - (gateThresh - 14f)) / 14f
                val floor = (1f - nrStrength * 0.94f).coerceIn(0.03f, 1f)
                floor + t * (1f - floor)
            }
        }
        gateGain += (if (targetGateGain > gateGain) 0.06f else 0.0025f) * (targetGateGain - gateGain)
        x *= gateGain

        // 3. De-Reverb (transient-preserving tail attenuator)
        if (settings.deReverbEnabled) {
            val ax = abs(x)
            fastEnv += (if (ax > fastEnv) 0.05f else 0.004f) * (ax - fastEnv)
            slowEnv += (if (ax > slowEnv) 0.002f else 0.0005f) * (ax - slowEnv)
            val tailRatio = (fastEnv / (slowEnv + 1e-5f)).coerceIn(0.25f, 1.0f)
            val deRevGain = 0.45f + 0.55f * tailRatio
            x *= deRevGain
        }

        // 4. De-Esser (5kHz–8kHz sibilance dynamic attenuation)
        if (settings.deEsserAmount > 0.02f) {
            val sibBand = sibilanceDetect.process(x)
            val absSib = abs(sibBand)
            deEssEnvelope += (if (absSib > deEssEnvelope) 0.12f else 0.005f) * (absSib - deEssEnvelope)
            val sibThreshold = 0.035f
            if (deEssEnvelope > sibThreshold) {
                val excess = ((deEssEnvelope - sibThreshold) / (deEssEnvelope + 1e-5f)).coerceIn(0f, 1f)
                val reduction = excess * settings.deEsserAmount.coerceIn(0f, 1f) * 0.85f
                x -= sibBand * reduction
            }
        }

        // 5. Analog Tube / Transformer Chest Warmth (even+odd harmonic proximity body)
        val warmth = settings.warmthSaturation.coerceIn(0f, 1f)
        if (warmth > 0.01f) {
            val chest = chestWarmthBand.process(x)
            val driven = tanh((chest * 2.4f).toDouble()).toFloat()
            val evenHarmonic = (chest * chest).coerceAtMost(0.25f) * 0.16f
            x += (driven * 0.34f + evenHarmonic) * warmth
        }

        // 6. 5-Band Equalizer
        x = eqBass.process(x)
        x = eqLowMid.process(x)
        x = eqMid.process(x)
        x = eqHighMid.process(x)
        x = eqTreble.process(x)

        // 7. Dynamics Compressor (Threshold, Ratio, Attack, Release)
        val inDb = linearToDb(abs(x))
        val attackCoeff = exp(-1.0 / (settings.compAttackMs.coerceIn(1f, 80f) * 0.001 * sr)).toFloat()
        val releaseCoeff = exp(-1.0 / (settings.compReleaseMs.coerceIn(20f, 500f) * 0.001 * sr)).toFloat()
        compEnvDb = if (inDb > compEnvDb) {
            attackCoeff * compEnvDb + (1f - attackCoeff) * inDb
        } else {
            releaseCoeff * compEnvDb + (1f - releaseCoeff) * inDb
        }
        val thresh = settings.compThresholdDb.coerceIn(-40f, 0f)
        val ratio = settings.compRatio.coerceIn(1f, 12f)
        val overDb = (compEnvDb - thresh).coerceAtLeast(0f)
        val gainReductionDb = overDb * (1f - 1f / ratio)
        val makeupDb = (abs(thresh) * (1f - 1f / ratio) * 0.28f).coerceIn(0f, 8f)
        val compGain = dbToLinear(makeupDb - gainReductionDb)
        x *= compGain

        // 8. Studio Condenser Air & Presence Exciter
        val air = settings.airPresence.coerceIn(0f, 1f)
        if (air > 0.01f) {
            val pres = airExciterBand.process(x)
            val sheen = tanh((pres * 1.9f).toDouble()).toFloat() * 0.22f
            x = condenserAirShelf.process(x + sheen * air)
        }

        // 7. Schroeder Reverb
        if (settings.reverbWet > 0.01f) {
            val feedback = 0.45f + settings.reverbRoomSize.coerceIn(0f, 1f) * 0.42f
            var revSum = 0f
            for (c in combDelays.indices) {
                val buf = combBuffers[c]
                val idx = combIndices[c]
                val delayed = buf[idx]
                buf[idx] = x + delayed * feedback
                combIndices[c] = (idx + 1) % buf.size
                revSum += delayed
            }
            val wet = settings.reverbWet.coerceIn(0f, 1f)
            x = x * (1f - wet * 0.45f) + (revSum * 0.25f) * wet
        }

        // 8. Echo / Delay
        if (settings.echoWet > 0.01f) {
            val delaySamples = (settings.echoDelayMs.coerceIn(60f, 650f) * 0.001f * sr)
                .toInt()
                .coerceIn(1, echoBuffer.size - 1)
            val readIdx = (echoWriteIdx - delaySamples + echoBuffer.size) % echoBuffer.size
            val delayed = echoBuffer[readIdx]
            echoBuffer[echoWriteIdx] = (x + delayed * settings.echoFeedback.coerceIn(0f, 0.75f)).coerceIn(-2f, 2f)
            echoWriteIdx = (echoWriteIdx + 1) % echoBuffer.size
            val wet = settings.echoWet.coerceIn(0f, 1f)
            x = x * (1f - wet * 0.35f) + delayed * wet
        }

        // 9. Voice level + Multi-Track BGM with Auto-Ducking
        val voiceScaled = x * settings.voiceVolume.coerceIn(0f, 2f)
        val targetDuck = if (settings.autoDuckingEnabled && envDb > -36f) 0.24f else 1.0f
        duckGain += (if (targetDuck < duckGain) 0.015f else 0.0008f) * (targetDuck - duckGain)
        val bgmScaled = bgmIn * settings.bgmVolume.coerceIn(0f, 1.5f) * duckGain

        val mixed = voiceScaled + bgmScaled

        // 10. Master Limiter / Soft-Clip saturation protection
        return if (settings.limiterNormalizeEnabled) {
            tanh((mixed * 1.12f).toDouble()).toFloat().coerceIn(-0.98f, 0.98f)
        } else {
            mixed.coerceIn(-1f, 1f)
        }
    }

    companion object {
        fun linearToDb(amp: Float): Float {
            return if (amp <= 1e-6f) -120f else (20.0 * log10(amp.toDouble())).toFloat()
        }

        fun dbToLinear(db: Float): Float {
            return 10.0.pow(db / 20.0).toFloat()
        }
    }
}

/**
 * Pure JVM-testable audio editing, waveform extraction, silence removal, pitch/speed resampling,
 * offline full-mix rendering, and WAV encoding utilities.
 */
object VoiceStudioAudioMath {

    fun computeWaveformPeaks(samples: FloatArray, bucketCount: Int = 180): List<Float> {
        if (samples.isEmpty() || bucketCount <= 0) return emptyList()
        val result = ArrayList<Float>(bucketCount)
        val samplesPerBucket = max(1, samples.size / bucketCount)
        for (i in 0 until bucketCount) {
            val start = i * samplesPerBucket
            val end = min(samples.size, start + samplesPerBucket)
            var peak = 0f
            var sumSq = 0f
            var count = 0
            var idx = start
            val step = max(1, (end - start) / 48)
            while (idx < end) {
                val v = abs(samples[idx])
                if (v > peak) peak = v
                sumSq += v * v
                count++
                idx += step
            }
            val rms = if (count > 0) sqrt(sumSq / count) else 0f
            val combined = (peak * 0.65f + rms * 0.35f).coerceIn(0.03f, 1.0f)
            result.add(combined)
        }
        return result
    }

    fun trimRegion(samples: FloatArray, startFraction: Float, endFraction: Float): FloatArray {
        if (samples.isEmpty()) return samples
        val startIdx = (min(startFraction, endFraction).coerceIn(0f, 1f) * samples.size).toInt()
        val endIdx = (max(startFraction, endFraction).coerceIn(0f, 1f) * samples.size).toInt()
            .coerceAtLeast(startIdx + 1)
            .coerceAtMost(samples.size)
        return samples.copyOfRange(startIdx, endIdx)
    }

    fun deleteRegion(samples: FloatArray, startFraction: Float, endFraction: Float): FloatArray {
        if (samples.isEmpty()) return samples
        val startIdx = (min(startFraction, endFraction).coerceIn(0f, 1f) * samples.size).toInt()
        val endIdx = (max(startFraction, endFraction).coerceIn(0f, 1f) * samples.size).toInt()
            .coerceIn(startIdx, samples.size)
        val newSize = samples.size - (endIdx - startIdx)
        if (newSize <= 0) return FloatArray(0)
        val out = FloatArray(newSize)
        System.arraycopy(samples, 0, out, 0, startIdx)
        System.arraycopy(samples, endIdx, out, startIdx, samples.size - endIdx)
        applyCrossfadeAtBoundary(out, startIdx, 220)
        return out
    }

    /**
     * Automatically detects pauses quieter than [config.thresholdDb] lasting >= [config.minPauseMs]
     * and splices them out cleanly with micro-fades to eliminate clicks.
     */
    fun autoRemoveSilence(
        samples: FloatArray,
        sampleRate: Int,
        config: VoiceSilenceConfig
    ): Pair<FloatArray, Int> {
        if (samples.isEmpty() || sampleRate <= 0) return samples to 0
        val frameSize = max(1, (sampleRate * 0.02f).toInt()) // 20ms analysis window
        val minSilentFrames = max(1, config.minPauseMs / 20)
        val thresholdLinear = VoiceDspChain.dbToLinear(config.thresholdDb)
        val totalFrames = (samples.size + frameSize - 1) / frameSize
        val isSilentFrame = BooleanArray(totalFrames)

        for (f in 0 until totalFrames) {
            val start = f * frameSize
            val end = min(samples.size, start + frameSize)
            var sumSq = 0.0
            for (i in start until end) {
                val s = samples[i].toDouble()
                sumSq += s * s
            }
            val rms = sqrt(sumSq / max(1, end - start)).toFloat()
            isSilentFrame[f] = rms < thresholdLinear
        }

        // Keep frames unless part of a silent run >= minSilentFrames
        val keepFrame = BooleanArray(totalFrames) { true }
        var removedRegions = 0
        var runStart = -1
        for (f in 0..totalFrames) {
            val silent = f < totalFrames && isSilentFrame[f]
            if (silent && runStart == -1) {
                runStart = f
            } else if (!silent && runStart != -1) {
                val runLen = f - runStart
                if (runLen >= minSilentFrames) {
                    // Leave 2 frames (40ms) natural breath padding on each edge
                    val cutStart = runStart + 2
                    val cutEnd = f - 2
                    if (cutEnd > cutStart) {
                        for (k in cutStart until cutEnd) {
                            keepFrame[k] = false
                        }
                        removedRegions++
                    }
                }
                runStart = -1
            }
        }

        if (removedRegions == 0) return samples to 0

        val keepCount = keepFrame.count { it }
        if (keepCount == 0) return samples to 0

        val outList = FloatArray(min(samples.size, keepCount * frameSize))
        var writePos = 0
        val fadeSamples = min(180, frameSize / 2)
        var prevKept = true

        for (f in 0 until totalFrames) {
            if (!keepFrame[f]) {
                prevKept = false
                continue
            }
            val start = f * frameSize
            val end = min(samples.size, start + frameSize)
            val len = end - start
            if (writePos + len > outList.size) break
            System.arraycopy(samples, start, outList, writePos, len)
            if (!prevKept) {
                // Smooth fade-in after cut
                for (i in 0 until min(fadeSamples, len)) {
                    outList[writePos + i] *= i.toFloat() / fadeSamples
                }
            }
            val nextDropped = (f + 1 < totalFrames && !keepFrame[f + 1])
            if (nextDropped) {
                for (i in 0 until min(fadeSamples, len)) {
                    outList[writePos + len - 1 - i] *= i.toFloat() / fadeSamples
                }
            }
            writePos += len
            prevKept = true
        }
        return outList.copyOf(writePos) to removedRegions
    }

    /**
     * Offline full-mix DSP render (equivalent to Web Audio OfflineAudioContext).
     * Applies Speed, Pitch Shift, full DSP chain (Noise Gate, De-Esser, De-Reverb, 5-Band EQ,
     * Dynamics Compressor, Reverb, Echo), BGM Auto-Ducking mix, and Peak Normalization.
     */
    fun renderOfflineMix(
        voiceSamples: FloatArray,
        bgmSamples: FloatArray?,
        sampleRate: Int,
        settings: VoiceDspSettings,
        onProgress: (Int) -> Unit = {}
    ): FloatArray {
        if (voiceSamples.isEmpty()) return FloatArray(0)
        val speed = settings.playbackSpeed.coerceIn(0.5f, 2.0f)
        val pitchFactor = 2.0.pow(settings.pitchSemitones.coerceIn(-12f, 12f) / 12.0).toFloat()
        val combinedRate = (speed * pitchFactor).coerceIn(0.35f, 3.0f)
        val outLength = max(1, (voiceSamples.size / speed).toInt())

        val chain = VoiceDspChain(sampleRate)
        val out = FloatArray(outLength)
        var maxPeak = 0.001f

        val progressStep = max(1, outLength / 25)
        for (i in 0 until outLength) {
            val voiceIdxFloat = if (abs(pitchFactor - 1f) < 0.01f) {
                i * speed
            } else {
                // Pitch-shifted granular read aligned to output speed timeline
                val grainLen = 1024
                val basePos = i * speed
                val phase = (i % grainLen) * combinedRate
                (basePos - (i % grainLen) * speed + phase).coerceIn(0f, (voiceSamples.size - 1).toFloat())
            }
            val vSample = sampleLinear(voiceSamples, voiceIdxFloat)
            val bSample = if (bgmSamples != null && bgmSamples.isNotEmpty()) {
                bgmSamples[i % bgmSamples.size]
            } else {
                0f
            }
            val processed = chain.processSample(vSample, bSample, settings)
            out[i] = processed
            val ap = abs(processed)
            if (ap > maxPeak) maxPeak = ap
            if (i % progressStep == 0) {
                onProgress(((i * 75) / outLength).coerceIn(1, 75))
            }
        }

        // Peak Normalize to -1.0 dBFS when Master Limiter / Normalize is active & not bypassed
        if (settings.limiterNormalizeEnabled && !settings.bypassOriginal && maxPeak > 0.02f) {
            val targetPeak = 0.89f
            val normGain = (targetPeak / maxPeak).coerceIn(0.5f, 2.8f)
            for (i in out.indices) {
                out[i] = (out[i] * normGain).coerceIn(-0.98f, 0.98f)
            }
        }
        onProgress(85)
        return out
    }

    fun encodeWavBytes(samples: FloatArray, sampleRate: Int): ByteArray {
        val dataBytes = samples.size * 2
        val totalFileSize = 44 + dataBytes
        val buf = ByteBuffer.allocate(totalFileSize).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(36 + dataBytes)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16) // PCM chunk size
        buf.putShort(1) // AudioFormat = 1 (PCM)
        buf.putShort(1) // Mono
        buf.putInt(sampleRate)
        buf.putInt(sampleRate * 2) // ByteRate
        buf.putShort(2) // BlockAlign
        buf.putShort(16) // BitsPerSample
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(dataBytes)
        for (s in samples) {
            val pcm = (s.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
            buf.putShort(pcm)
        }
        return buf.array()
    }

    fun decodeWavBytes(wavBytes: ByteArray): Pair<FloatArray, Int>? {
        if (wavBytes.size < 44) return null
        val buf = ByteBuffer.wrap(wavBytes).order(ByteOrder.LITTLE_ENDIAN)
        val riff = ByteArray(4).also { buf.get(it) }.toString(Charsets.US_ASCII)
        if (riff != "RIFF") return null
        buf.int // chunk size
        val wave = ByteArray(4).also { buf.get(it) }.toString(Charsets.US_ASCII)
        if (wave != "WAVE") return null
        var sampleRate = 44100
        var channels = 1
        var bitsPerSample = 16
        while (buf.remaining() >= 8) {
            val id = ByteArray(4).also { buf.get(it) }.toString(Charsets.US_ASCII)
            val size = buf.int
            if (size < 0 || size > buf.remaining()) break
            when (id) {
                "fmt " -> {
                    val fmtStart = buf.position()
                    buf.short // format
                    channels = buf.short.toInt().coerceAtLeast(1)
                    sampleRate = buf.int.coerceAtLeast(8000)
                    buf.int // byte rate
                    buf.short // block align
                    bitsPerSample = buf.short.toInt().coerceAtLeast(8)
                    buf.position(fmtStart + size)
                }
                "data" -> {
                    if (bitsPerSample == 16) {
                        val frameCount = size / (2 * channels)
                        val out = FloatArray(frameCount)
                        for (i in 0 until frameCount) {
                            var sum = 0f
                            for (c in 0 until channels) {
                                sum += buf.short / 32768f
                            }
                            out[i] = (sum / channels).coerceIn(-1f, 1f)
                        }
                        return out to sampleRate
                    }
                    buf.position(buf.position() + size)
                }
                else -> buf.position(buf.position() + size)
            }
        }
        return null
    }

    private fun sampleLinear(samples: FloatArray, indexFloat: Float): Float {
        if (samples.isEmpty()) return 0f
        val idx0 = indexFloat.toInt().coerceIn(0, samples.lastIndex)
        val idx1 = (idx0 + 1).coerceAtMost(samples.lastIndex)
        val frac = (indexFloat - idx0).coerceIn(0f, 1f)
        return samples[idx0] * (1f - frac) + samples[idx1] * frac
    }

    private fun applyCrossfadeAtBoundary(samples: FloatArray, boundary: Int, halfWidth: Int) {
        if (boundary <= 0 || boundary >= samples.size) return
        val w = min(halfWidth, min(boundary, samples.size - boundary))
        for (i in 0 until w) {
            val gain = i.toFloat() / w
            samples[boundary - w + i] *= (1f - gain * 0.5f)
            samples[boundary + i] *= (0.5f + gain * 0.5f)
        }
    }

    /**
     * Pure JVM-testable 2-second ambient room noise profiler ("Learn Noise").
     * Measures RMS floor and low-frequency AC/fan hum energy (<135Hz) to calibrate adaptive gating.
     */
    fun analyzeRoomNoisePrint(
        samples: FloatArray,
        sampleRate: Int = 44100
    ): RoomNoiseProfileResult {
        if (samples.isEmpty() || sampleRate <= 0) {
            return RoomNoiseProfileResult(
                measuredFloorDb = -54f,
                recommendedGateThresholdDb = -48.5f,
                recommendedNoiseReduction = 0.55f,
                lowHumRatio = 0.18f,
                lowHumCutRecommended = true,
                summary = "Ambient baseline ready (-54dB • 98Hz hum cut armed)"
            )
        }
        val lowHumFilter = BiquadFilter().apply { setLowPass(sampleRate.toFloat(), 135f, 0.707f) }
        var totalSq = 0.0
        var lowHumSq = 0.0
        for (s in samples) {
            val lh = lowHumFilter.process(s)
            totalSq += s * s
            lowHumSq += lh * lh
        }
        val rms = sqrt(totalSq / samples.size).toFloat().coerceAtLeast(1e-5f)
        val floorDb = VoiceDspChain.linearToDb(rms).coerceIn(-80f, -20f)
        val lowHumRatio = (sqrt(lowHumSq / max(1e-9, totalSq))).toFloat().coerceIn(0f, 1.2f)
        val humCutNeeded = lowHumRatio >= 0.34f || floorDb > -48f
        val recGate = (floorDb + 5.5f).coerceIn(-62f, -26f)
        val recNr = ((floorDb + 64f) / 34f).coerceIn(0.40f, 0.94f)
        val humText = if (humCutNeeded) "98Hz Hum Cut ON" else "Clean low end"
        val summary = "Room Floor ${floorDb.roundToInt()}dB • Gate ${recGate.roundToInt()}dB • NR ${(recNr * 100).roundToInt()}% • $humText"
        return RoomNoiseProfileResult(
            measuredFloorDb = floorDb,
            recommendedGateThresholdDb = recGate,
            recommendedNoiseReduction = recNr,
            lowHumRatio = lowHumRatio,
            lowHumCutRecommended = humCutNeeded,
            summary = summary
        )
    }

    /**
     * Acoustic Studio AI Analyzer ("Auto-Adjust"):
     * Inspects mobile microphone audio frame-by-frame to measure real room noise floor,
     * dynamic crest factor, boxy 320Hz room resonance, thin capsule bass deficit, and sibilance,
     * then calibrates [VoiceDspSettings] anchored around [baseModel] (Neumann U87 / Sony C-800G / SM7B).
     */
    fun analyzeAndAutoAdjustVoice(
        samples: FloatArray,
        sampleRate: Int,
        baseModel: StudioMicModel = StudioMicModel.NEUMANN_U87,
        currentSettings: VoiceDspSettings = VoiceDspSettings.studioVoiceoverDefault(baseModel)
    ): Pair<VoiceDspSettings, StudioVoiceAnalysis> {
        val activeModel = if (baseModel == StudioMicModel.RAW_PHONE_MIC) {
            StudioMicModel.NEUMANN_U87
        } else baseModel
        val anchored = currentSettings.withMicModel(activeModel)
        if (samples.isEmpty() || sampleRate <= 0) {
            val analysis = StudioVoiceAnalysis(
                noiseFloorDb = -52f,
                speechPeakDb = -10f,
                dynamicRangeDb = 18f,
                boxyMudRatio = 0.22f,
                sibilanceRatio = 0.14f,
                summary = "${activeModel.displayName} calibrated • Ready to record studio voiceover"
            )
            return anchored to analysis
        }

        val frameSize = max(1, (sampleRate * 0.02f).toInt())
        val totalFrames = max(1, samples.size / frameSize)
        val frameRmsList = ArrayList<Float>(totalFrames)
        var peakLinear = 1e-4f

        val lowFilter = BiquadFilter().apply { setLowPass(sampleRate.toFloat(), 200f, 0.707f) }
        val boxyFilter = BiquadFilter().apply { setBandPass(sampleRate.toFloat(), 320f, 1.3f) }
        val presFilter = BiquadFilter().apply { setBandPass(sampleRate.toFloat(), 3600f, 1.2f) }
        val sibFilter = BiquadFilter().apply { setBandPass(sampleRate.toFloat(), 6800f, 1.6f) }

        var totalE = 0.0
        var lowE = 0.0
        var boxyE = 0.0
        var presE = 0.0
        var sibE = 0.0

        val stepSample = if (samples.size > sampleRate * 45) 2 else 1
        for (f in 0 until totalFrames) {
            val start = f * frameSize
            val end = min(samples.size, start + frameSize)
            var sumSq = 0.0
            for (i in start until end) {
                val s = samples[i]
                val ax = abs(s)
                if (ax > peakLinear) peakLinear = ax
                sumSq += s * s
            }
            frameRmsList.add(sqrt(sumSq / max(1, end - start)).toFloat())
        }

        var idx = 0
        while (idx < samples.size) {
            val s = samples[idx]
            val l = lowFilter.process(s)
            val b = boxyFilter.process(s)
            val p = presFilter.process(s)
            val sb = sibFilter.process(s)
            totalE += s * s
            lowE += l * l
            boxyE += b * b
            presE += p * p
            sibE += sb * sb
            idx += stepSample
        }

        val sortedRms = frameRmsList.sorted()
        val floorIdx = (sortedRms.size * 0.15f).toInt().coerceIn(0, sortedRms.lastIndex)
        val speechIdx = (sortedRms.size * 0.80f).toInt().coerceIn(0, sortedRms.lastIndex)
        val noiseFloorDb = VoiceDspChain.linearToDb(sortedRms[floorIdx].coerceAtLeast(1e-5f)).coerceIn(-80f, -18f)
        val speechRmsDb = VoiceDspChain.linearToDb(sortedRms[speechIdx].coerceAtLeast(1e-4f)).coerceIn(-55f, -1f)
        val speechPeakDb = VoiceDspChain.linearToDb(peakLinear).coerceIn(-45f, 0f)
        val dynamicRangeDb = (speechPeakDb - speechRmsDb).coerceIn(3f, 32f)

        val safeTotal = max(1e-6, totalE)
        val lowRatio = (sqrt(lowE / safeTotal)).toFloat().coerceIn(0f, 1.5f)
        val boxyMudRatio = (sqrt(boxyE / safeTotal)).toFloat().coerceIn(0f, 1.5f)
        val presRatio = (sqrt(presE / safeTotal)).toFloat().coerceIn(0f, 1.5f)
        val sibilanceRatio = (sqrt(sibE / safeTotal)).toFloat().coerceIn(0f, 1.5f)

        // Dynamic gate sits ~6.5dB above measured room floor, never choking quiet speech
        val tunedGateDb = (noiseFloorDb + 6.5f).coerceIn(-62f, (speechRmsDb - 8f).coerceIn(-60f, -24f))
        val nrNeed = ((noiseFloorDb + 62f) / 34f).coerceIn(0.28f, 0.92f)
        val tunedDeNoise = maxOf(activeModel.noiseReduction, nrNeed).coerceIn(0f, 0.95f)

        // Thin phone mics have lowRatio < 0.30; add chest body + warmth saturation
        val bassBoostDelta = if (lowRatio < 0.32f) ((0.32f - lowRatio) * 8.5f).coerceIn(0f, 3.2f) else -0.6f
        val tunedBassDb = (activeModel.bassDb + bassBoostDelta).coerceIn(-4f, 8.5f)
        val tunedWarmth = (activeModel.warmthSaturation + if (lowRatio < 0.30f) 0.14f else 0f).coerceIn(0.18f, 0.85f)

        // Cut boxy 320Hz room mud proportional to boxyMudRatio
        val mudCutDelta = if (boxyMudRatio > 0.28f) -((boxyMudRatio - 0.28f) * 8.0f).coerceIn(0f, 3.2f) else 0f
        val tunedLowMidDb = (activeModel.lowMidDb + mudCutDelta).coerceIn(-7.5f, 2f)

        // Dull phone capsule needs presence lift; harsh sibilant mic needs stronger de-esser
        val dullLift = if (presRatio < 0.24f) ((0.24f - presRatio) * 9.0f).coerceIn(0f, 2.8f) else 0f
        val tunedHighMidDb = (activeModel.highMidDb + dullLift).coerceIn(-2f, 7.5f)
        val tunedTrebleDb = (activeModel.trebleDb + dullLift * 0.7f - if (sibilanceRatio > 0.32f) 1.0f else 0f).coerceIn(-2f, 7.5f)
        val tunedAir = (activeModel.airPresence + dullLift * 0.06f).coerceIn(0.18f, 0.88f)
        val tunedDeEsser = maxOf(activeModel.deEsser, (sibilanceRatio * 1.45f).coerceIn(0.20f, 0.78f))

        // Tighten compression when dynamic crest factor is uneven
        val crestBoost = if (dynamicRangeDb > 13f) ((dynamicRangeDb - 13f) * 0.16f).coerceIn(0f, 2.2f) else 0f
        val tunedCompRatio = (activeModel.compRatio + crestBoost).coerceIn(2.2f, 7.0f)
        val tunedCompThresh = (speechRmsDb - 6.5f).coerceIn(-30f, -14f)

        val autoDeReverb = activeModel.deReverbEnabled || boxyMudRatio > 0.30f || noiseFloorDb > -48f

        val calibrated = anchored.copy(
            noiseGateThresholdDb = tunedGateDb,
            noiseReductionAmount = tunedDeNoise,
            deEsserAmount = tunedDeEsser,
            deReverbEnabled = autoDeReverb,
            eqBassDb = tunedBassDb,
            eqLowMidDb = tunedLowMidDb,
            eqHighMidDb = tunedHighMidDb,
            eqTrebleDb = tunedTrebleDb,
            warmthSaturation = tunedWarmth,
            airPresence = tunedAir,
            compThresholdDb = tunedCompThresh,
            compRatio = tunedCompRatio,
            limiterNormalizeEnabled = true,
            studioMicActive = true,
            bypassOriginal = false
        )

        val summary = buildString {
            append("${activeModel.displayName}: ")
            append("Noise ${noiseFloorDb.roundToInt()}dB -> Clean ${(tunedDeNoise * 100).roundToInt()}%")
            append(" • Boxy Cut ${"%.1f".format(Locale.US, tunedLowMidDb)}dB")
            append(" • Warmth ${(tunedWarmth * 100).roundToInt()}%")
            append(" • Clarity ${(tunedAir * 100).roundToInt()}%")
        }

        val analysis = StudioVoiceAnalysis(
            noiseFloorDb = noiseFloorDb,
            speechPeakDb = speechPeakDb,
            dynamicRangeDb = dynamicRangeDb,
            boxyMudRatio = boxyMudRatio,
            sibilanceRatio = sibilanceRatio,
            summary = summary
        )
        return calibrated to analysis
    }
}

/**
 * Android media decoder, real-time AudioTrack streamer (zero recreation on DSP changes),
 * and offline WAV / M4A studio exporter.
 */
class VoiceStudioAudioEngine(private val context: Context) {

    @Volatile
    private var liveSettings: VoiceDspSettings = VoiceDspSettings()

    @Volatile
    private var isPlayingFlag: Boolean = false

    @Volatile
    private var currentSampleCursor: Float = 0f

    private var playbackJob: Job? = null
    private var audioTrack: AudioTrack? = null

    fun updateLiveSettings(settings: VoiceDspSettings) {
        liveSettings = settings
    }

    fun seekToFraction(fraction: Float, totalSamples: Int) {
        currentSampleCursor = (fraction.coerceIn(0f, 1f) * totalSamples)
    }

    fun startRealTimePreview(
        scope: CoroutineScope,
        voiceSamples: FloatArray,
        bgmSamples: FloatArray?,
        sampleRate: Int,
        startFraction: Float,
        onPositionUpdate: (fraction: Float, vuLevel: Float) -> Unit,
        onCompleted: () -> Unit
    ) {
        stopPlayback()
        if (voiceSamples.isEmpty()) return
        currentSampleCursor = (startFraction.coerceIn(0f, 1f) * voiceSamples.size)
        isPlayingFlag = true

        playbackJob = scope.launch(Dispatchers.Default) {
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBufBytes * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            val dspChain = VoiceDspChain(sampleRate)
            val chunkSize = 1024
            val pcmShortChunk = ShortArray(chunkSize)
            var bgmIdx = 0

            try {
                track.play()
                while (isActive && isPlayingFlag) {
                    val settings = liveSettings
                    val speed = settings.playbackSpeed.coerceIn(0.5f, 2.0f)
                    val pitchFactor = 2.0.pow(settings.pitchSemitones.coerceIn(-12f, 12f) / 12.0).toFloat()
                    var chunkPeak = 0f
                    var reachedEnd = false

                    for (i in 0 until chunkSize) {
                        val pos = currentSampleCursor
                        if (pos >= voiceSamples.lastIndex) {
                            pcmShortChunk[i] = 0
                            reachedEnd = true
                            continue
                        }
                        val readPos = if (abs(pitchFactor - 1f) < 0.01f) {
                            pos
                        } else {
                            val grain = 1024
                            val grainOffset = (i % grain)
                            val base = pos - grainOffset * speed
                            (base + grainOffset * speed * pitchFactor)
                                .coerceIn(0f, voiceSamples.lastIndex.toFloat())
                        }
                        val i0 = readPos.toInt().coerceIn(0, voiceSamples.lastIndex)
                        val i1 = (i0 + 1).coerceAtMost(voiceSamples.lastIndex)
                        val frac = (readPos - i0).coerceIn(0f, 1f)
                        val vSample = voiceSamples[i0] * (1f - frac) + voiceSamples[i1] * frac

                        val bSample = if (bgmSamples != null && bgmSamples.isNotEmpty()) {
                            bgmSamples[bgmIdx % bgmSamples.size].also { bgmIdx++ }
                        } else {
                            0f
                        }

                        val outSample = dspChain.processSample(vSample, bSample, settings)
                        val ap = abs(outSample)
                        if (ap > chunkPeak) chunkPeak = ap
                        pcmShortChunk[i] = (outSample.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                        currentSampleCursor += speed
                    }

                    track.write(pcmShortChunk, 0, chunkSize)
                    val progressFrac = (currentSampleCursor / voiceSamples.size.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onPositionUpdate(progressFrac, chunkPeak)

                    if (reachedEnd) {
                        isPlayingFlag = false
                        withContext(Dispatchers.Main) { onCompleted() }
                        break
                    }
                }
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.release()
                }
                if (audioTrack === track) audioTrack = null
            }
        }
    }

    fun stopPlayback() {
        isPlayingFlag = false
        playbackJob?.cancel()
        playbackJob = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
    }

    /**
     * Decodes any Android-supported audio URI (MP3, WAV, M4A, OGG, AAC) to mono FloatArray PCM at 44100Hz.
     */
    suspend fun decodeAudioUriToMonoPcm(uri: Uri, targetSampleRate: Int = 44100): Pair<FloatArray, Int>? =
        withContext(Dispatchers.IO) {
            // Fast path for moderately sized WAV files (capped to 32 MB to prevent OOM on large media)
            val rawBytes = runCatching {
                val maxWavBytes = 32 * 1024 * 1024
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val n = stream.read(buf)
                        if (n <= 0) break
                        total += n
                        if (total > maxWavBytes) return@use null
                        out.write(buf, 0, n)
                    }
                    out.toByteArray()
                }
            }.getOrNull()
            if (rawBytes != null && rawBytes.size > 44) {
                val decodedWav = VoiceStudioAudioMath.decodeWavBytes(rawBytes)
                if (decodedWav != null) {
                    val (samples, sr) = decodedWav
                    return@withContext if (sr != targetSampleRate) {
                        resampleMono(samples, sr, targetSampleRate) to targetSampleRate
                    } else {
                        samples to sr
                    }
                }
            }

            // General MediaExtractor + MediaCodec decode for MP3 / M4A / OGG / AAC
            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            try {
                val filePath = uri.path
                if (uri.scheme == "file" && filePath != null) {
                    extractor.setDataSource(filePath)
                } else {
                    extractor.setDataSource(context, uri, null)
                }
                var audioTrackIndex = -1
                var format: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val f = extractor.getTrackFormat(i)
                    val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        format = f
                        break
                    }
                }
                if (audioTrackIndex == -1 || format == null) return@withContext null
                extractor.selectTrack(audioTrackIndex)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext null
                val srcSampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                val srcChannels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                    format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                } else 1

                codec = MediaCodec.createDecoderByType(mime).apply {
                    configure(format, null, null, 0)
                    start()
                }

                val pcmOut = ByteArrayOutputStream()
                val bufferInfo = MediaCodec.BufferInfo()
                var inputDone = false
                var outputDone = false
                val maxSamplesBytes = targetSampleRate * 2 * srcChannels * 300 // cap 5 min for RAM safety

                while (!outputDone && pcmOut.size() < maxSamplesBytes) {
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(10_000L)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                val readSize = extractor.readSampleData(inBuf, 0)
                                if (readSize < 0) {
                                    codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, readSize, extractor.sampleTime, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }
                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val chunk = ByteArray(bufferInfo.size)
                            outBuf.get(chunk)
                            pcmOut.write(chunk)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }

                val rawPcm = pcmOut.toByteArray()
                if (rawPcm.isEmpty()) return@withContext null
                val bb = ByteBuffer.wrap(rawPcm).order(ByteOrder.LITTLE_ENDIAN)
                val frameCount = rawPcm.size / (2 * srcChannels)
                val mono = FloatArray(frameCount)
                for (i in 0 until frameCount) {
                    var sum = 0f
                    for (c in 0 until srcChannels) {
                        sum += bb.short / 32768f
                    }
                    mono[i] = (sum / srcChannels).coerceIn(-1f, 1f)
                }
                val resampled = if (srcSampleRate != targetSampleRate) {
                    resampleMono(mono, srcSampleRate, targetSampleRate)
                } else mono
                resampled to targetSampleRate
            } catch (_: Exception) {
                null
            } finally {
                runCatching { codec?.stop(); codec?.release() }
                runCatching { extractor.release() }
            }
        }

    suspend fun exportMasterAudio(
        voiceSamples: FloatArray,
        bgmSamples: FloatArray?,
        sampleRate: Int,
        settings: VoiceDspSettings,
        format: VoiceExportFormat,
        title: String,
        onProgress: (Int, String) -> Unit
    ): Result<ExportedVoiceResult> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(5, "Rendering studio DSP mix...")
            val mixed = VoiceStudioAudioMath.renderOfflineMix(
                voiceSamples = voiceSamples,
                bgmSamples = bgmSamples,
                sampleRate = sampleRate,
                settings = settings,
                onProgress = { pct -> onProgress(pct, "Applying EQ, Compressor & FX...") }
            )

            val exportsDir = File(context.filesDir, "voice_exports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeTitle = title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "CreateEdit_Voice" }
            val fileName = "${safeTitle}_$stamp.${format.extension}"
            val outFile = File(exportsDir, fileName)

            when (format) {
                VoiceExportFormat.WAV_PCM -> {
                    onProgress(88, "Encoding 16-bit lossless WAV...")
                    val wavBytes = VoiceStudioAudioMath.encodeWavBytes(mixed, sampleRate)
                    FileOutputStream(outFile).use { it.write(wavBytes) }
                }
                VoiceExportFormat.M4A_AAC -> {
                    onProgress(88, "Encoding studio AAC (256 kbps) M4A...")
                    encodeAacM4a(mixed, sampleRate, outFile)
                }
            }

            onProgress(96, "Saving to Music/CreateEdit...")
            saveAudioToMediaStore(outFile, fileName, format.mimeType)
            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            onProgress(100, "Master export complete!")
            ExportedVoiceResult(
                fileUriString = Uri.fromFile(outFile).toString(),
                shareUriString = shareUri.toString(),
                fileName = fileName,
                sizeBytes = outFile.length()
            )
        }
    }

    private fun encodeAacM4a(samples: FloatArray, sampleRate: Int, outFile: File) {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 256_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        encoder.start()

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()

        val pcmBytes = ByteArray(samples.size * 2)
        val bb = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            bb.putShort((s.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort())
        }

        var readOffset = 0
        var inputDone = false
        var outputDone = false
        var totalSamplesFed = 0L
        var stalledIterations = 0

        try {
            while (!outputDone && stalledIterations < 500) {
                var madeProgress = false
                if (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = encoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            madeProgress = true
                            inBuf.clear()
                            val remaining = pcmBytes.size - readOffset
                            if (remaining <= 0) {
                                encoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val toCopy = min(remaining, inBuf.capacity())
                                inBuf.put(pcmBytes, readOffset, toCopy)
                                val ptsUs = (totalSamplesFed * 1_000_000L) / sampleRate
                                encoder.queueInputBuffer(inIdx, 0, toCopy, ptsUs, 0)
                                readOffset += toCopy
                                totalSamplesFed += toCopy / 2
                            }
                        }
                    }
                }
                val outIdx = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        madeProgress = true
                        trackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outIdx >= 0 -> {
                        madeProgress = true
                        val outBuf = encoder.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0 && muxerStarted &&
                            (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                        ) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
                stalledIterations = if (madeProgress) 0 else stalledIterations + 1
            }
        } finally {
            runCatching { encoder.stop(); encoder.release() }
            runCatching { if (muxerStarted) muxer.stop(); muxer.release() }
        }
    }

    private fun saveAudioToMediaStore(sourceFile: File, displayName: String, mimeType: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/CreateEdit")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Audio.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
    }

    private fun resampleMono(input: FloatArray, fromRate: Int, toRate: Int): FloatArray {
        if (input.isEmpty() || fromRate == toRate) return input
        val ratio = fromRate.toDouble() / toRate.toDouble()
        val outLen = max(1, (input.size / ratio).toInt())
        val out = FloatArray(outLen)
        for (i in 0 until outLen) {
            val pos = i * ratio
            val i0 = pos.toInt().coerceIn(0, input.lastIndex)
            val i1 = (i0 + 1).coerceAtMost(input.lastIndex)
            val frac = (pos - i0).toFloat()
            out[i] = input[i0] * (1f - frac) + input[i1] * frac
        }
        return out
    }
}

data class ExportedVoiceResult(
    val fileUriString: String,
    val shareUriString: String,
    val fileName: String,
    val sizeBytes: Long
)
