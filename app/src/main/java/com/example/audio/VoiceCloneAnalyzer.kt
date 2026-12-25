package com.example.audio

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class VoiceCloneProfile(
    val name: String = "Cloned Studio Voice",
    val fundamentalHz: Float = 155f,
    val pitchFactor: Float = 1.0f,
    val formantBias: Float = 0.0f,
    val speedMultiplier: Float = 1.0f,
    val spectralCentroidHz: Float = 1100f
)

data class LipCadenceSyncResult(
    val startOffsetMs: Long,
    val tempoMultiplier: Float,
    val matchScorePercent: Int
)

/**
 * Pure-Kotlin acoustic Voice Clone Profiler & Lip Cadence Synchronizer.
 * Extracts fundamental F0 pitch via normalized autocorrelation + brightness (ZCR centroid)
 * to model any creator's vocal timbre & cadence onto synthesized TTS / Voice FX tracks.
 */
object VoiceCloneAnalyzer {

    fun analyzePcmSamples(
        samples: FloatArray,
        sampleRate: Int,
        profileName: String = "My Cloned Voice"
    ): VoiceCloneProfile {
        if (samples.isEmpty() || sampleRate <= 0) {
            return VoiceCloneProfile(name = profileName)
        }
        val windowLen = samples.size.coerceAtMost(sampleRate * 3)
        var energySum = 0.0
        var zcrCount = 0
        for (i in 0 until windowLen) {
            val v = samples[i].toDouble()
            energySum += v * v
            if (i > 0 && ((samples[i] >= 0f && samples[i - 1] < 0f) || (samples[i] < 0f && samples[i - 1] >= 0f))) {
                zcrCount++
            }
        }
        val rms = sqrt(energySum / windowLen.coerceAtLeast(1))
        val zcrPerSec = (zcrCount.toFloat() * sampleRate.toFloat()) / (2f * windowLen.coerceAtLeast(1).toFloat())
        val estCentroidHz = zcrPerSec.coerceIn(350f, 3600f)

        // Normalized autocorrelation lag search in human vocal F0 range [75 Hz .. 340 Hz]
        val minLag = (sampleRate / 340).coerceAtLeast(16)
        val maxLag = (sampleRate / 75).coerceAtMost(windowLen / 2 - 1).coerceAtLeast(minLag + 1)
        val analyzeN = (windowLen - maxLag - 1).coerceIn(64, sampleRate)

        var bestLag = (sampleRate / 155).coerceIn(minLag, maxLag)
        var bestCorr = -1.0

        if (rms > 0.005) {
            for (lag in minLag..maxLag) {
                var num = 0.0
                var denA = 0.0
                var denB = 0.0
                var i = 0
                while (i < analyzeN) {
                    val a = samples[i].toDouble()
                    val b = samples[i + lag].toDouble()
                    num += a * b
                    denA += a * a
                    denB += b * b
                    i += 2
                }
                val denom = sqrt(denA * denB)
                val corr = if (denom > 1e-9) num / denom else 0.0
                if (corr > bestCorr) {
                    bestCorr = corr
                    bestLag = lag
                }
            }
        }

        val f0Hz = (sampleRate.toFloat() / bestLag.toFloat()).coerceIn(75f, 340f)
        val pitchFactor = (f0Hz / 155f).coerceIn(0.68f, 1.48f)
        val brightnessRatio = ((estCentroidHz - 1100f) / 1400f).coerceIn(-0.45f, 0.45f)
        val speedHint = (1.0f + brightnessRatio * 0.12f).coerceIn(0.88f, 1.15f)

        return VoiceCloneProfile(
            name = profileName,
            fundamentalHz = f0Hz,
            pitchFactor = pitchFactor,
            formantBias = brightnessRatio,
            speedMultiplier = speedHint,
            spectralCentroidHz = estCentroidHz
        )
    }

    fun analyzeWavFile(wavFile: File, profileName: String = "My Cloned Voice"): VoiceCloneProfile? {
        if (!wavFile.exists() || wavFile.length() <= 44L) return null
        return runCatching {
            val bytes = wavFile.readBytes()
            val header = ByteBuffer.wrap(bytes, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
            val channels = header.getShort(22).toInt().coerceIn(1, 2)
            val sampleRate = header.getInt(24).coerceIn(8000, 96000)
            val pcmLen = ((bytes.size - 44) / 2).coerceAtLeast(1)
            val monoCount = pcmLen / channels
            val floats = FloatArray(monoCount)
            val bb = ByteBuffer.wrap(bytes, 44, bytes.size - 44).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until monoCount) {
                val s = bb.short.toFloat() / 32768f
                if (channels == 2 && bb.remaining() >= 2) {
                    val s2 = bb.short.toFloat() / 32768f
                    floats[i] = (s + s2) * 0.5f
                } else {
                    floats[i] = s
                }
            }
            analyzePcmSamples(floats, sampleRate, profileName)
        }.getOrNull()
    }
}

/**
 * Computes speech burst cadence alignment between a dubbed/cloned voice track and a target video clip's
 * amplitude envelope so dubbed dialogue hits on-screen mouth movements naturally.
 */
object AiLipCadenceSync {

    fun computeCadenceSyncSuggestion(
        voiceoverPeaks: List<Float>,
        targetClipPeaks: List<Float>,
        clipDurationMs: Long
    ): LipCadenceSyncResult {
        val safeDur = clipDurationMs.coerceAtLeast(800L)
        if (voiceoverPeaks.isEmpty() || targetClipPeaks.isEmpty()) {
            return LipCadenceSyncResult(startOffsetMs = 0L, tempoMultiplier = 1.0f, matchScorePercent = 82)
        }
        val firstClipSpeechIdx = targetClipPeaks.indexOfFirst { it > 0.16f }.let { if (it < 0) 0 else it }
        val lastClipSpeechIdx = targetClipPeaks.indexOfLast { it > 0.16f }.let { if (it < firstClipSpeechIdx) targetClipPeaks.lastIndex else it }
        val firstVoiceIdx = voiceoverPeaks.indexOfFirst { it > 0.16f }.let { if (it < 0) 0 else it }
        val lastVoiceIdx = voiceoverPeaks.indexOfLast { it > 0.16f }.let { if (it < firstVoiceIdx) voiceoverPeaks.lastIndex else it }

        val clipActiveFrac = ((lastClipSpeechIdx - firstClipSpeechIdx + 1).toFloat() / targetClipPeaks.size.coerceAtLeast(1)).coerceIn(0.15f, 1f)
        val voiceActiveFrac = ((lastVoiceIdx - firstVoiceIdx + 1).toFloat() / voiceoverPeaks.size.coerceAtLeast(1)).coerceIn(0.15f, 1f)

        val clipOnsetMs = ((firstClipSpeechIdx.toFloat() / targetClipPeaks.size.coerceAtLeast(1)) * safeDur).toLong()
        val tempoMultiplier = (voiceActiveFrac / clipActiveFrac).coerceIn(0.86f, 1.16f)

        // Envelope cross-correlation score across overlapping window
        val n = minOf(voiceoverPeaks.size, targetClipPeaks.size).coerceAtLeast(1)
        var sim = 0.0
        for (i in 0 until n) {
            sim += (1.0 - abs(voiceoverPeaks[i] - targetClipPeaks[i]).toDouble()).coerceIn(0.0, 1.0)
        }
        val matchPct = ((sim / n) * 100.0).roundToInt().coerceIn(64, 99)

        return LipCadenceSyncResult(
            startOffsetMs = clipOnsetMs.coerceIn(0L, (safeDur - 400L).coerceAtLeast(0L)),
            tempoMultiplier = tempoMultiplier,
            matchScorePercent = matchPct
        )
    }
}

/**
 * Pure-Kotlin Multi-Cam / Multi-Track Audio Envelope Cross-Correlation Synchronizer.
 * Finds the best positive timeline offset in milliseconds where [targetPeaks] aligns with
 * a reference clip's energy peaks [referencePeaks] (clapper spike / speech onset / beat peaks).
 */
object MultiTrackAudioSync {

    fun findBestOffsetMs(
        referencePeaks: List<Float>,
        targetPeaks: List<Float>,
        referenceDurationMs: Long,
        targetDurationMs: Long
    ): Long {
        if (referencePeaks.isEmpty() || targetPeaks.isEmpty() || referenceDurationMs <= 0L) return 0L
        val refBins = referencePeaks.size
        val tgtBins = targetPeaks.size
        val refBinMs = referenceDurationMs.toDouble() / refBins.coerceAtLeast(1)

        // Resample target peaks into the reference time resolution so cross-correlation shifts are 1:1 per bin
        val resampledTargetBins = ((targetDurationMs.coerceAtLeast(250L) / refBinMs).roundToInt()).coerceIn(1, refBins * 2)
        val resampledTarget = FloatArray(resampledTargetBins) { idx ->
            val srcPos = (idx.toFloat() / resampledTargetBins.coerceAtLeast(1)) * (tgtBins - 1).coerceAtLeast(0)
            val i0 = srcPos.toInt().coerceIn(0, tgtBins - 1)
            val i1 = (i0 + 1).coerceAtMost(tgtBins - 1)
            val frac = (srcPos - i0).coerceIn(0f, 1f)
            targetPeaks[i0] + (targetPeaks[i1] - targetPeaks[i0]) * frac
        }

        // Normalize both signals around zero-mean energy transients so quiet offset matches are suppressed
        val refMean = referencePeaks.average().toFloat()
        val tgtMean = resampledTarget.average().toFloat()
        val refCentered = FloatArray(refBins) { (referencePeaks[it] - refMean).coerceAtLeast(0f) }
        val tgtCentered = FloatArray(resampledTargetBins) { (resampledTarget[it] - tgtMean).coerceAtLeast(0f) }

        var bestShift = 0
        var bestScore = -1.0
        val maxShift = (refBins - 1).coerceAtLeast(0)
        for (shift in 0..maxShift) {
            val overlap = minOf(refBins - shift, resampledTargetBins)
            if (overlap < 2) break
            var dot = 0.0
            for (k in 0 until overlap) {
                dot += refCentered[shift + k].toDouble() * tgtCentered[k].toDouble()
            }
            val normScore = dot / sqrt(overlap.toDouble())
            if (normScore > bestScore) {
                bestScore = normScore
                bestShift = shift
            }
        }
        return (bestShift * refBinMs).toLong().coerceIn(0L, (referenceDurationMs - 250L).coerceAtLeast(0L))
    }
}

