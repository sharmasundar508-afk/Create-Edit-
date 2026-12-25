package com.example.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Pure JVM-testable Silence / Pause detection & Word-level filler cleanup math
 * (CapCut / Edits / Premiere "Auto Cut Silences" equivalent).
 */
object SilenceDetectionMath {

    data class SpeechInterval(
        val startMs: Long,
        val endMs: Long
    ) {
        val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
    }

    /**
     * Given per-window RMS energy in dBFS (window size = [windowMs]), returns active speech intervals
     * removing pauses longer than [minPauseMs] below [silenceThresholdDb], keeping [paddingMs] around words.
     */
    fun detectSpeechIntervals(
        rmsDbWindows: FloatArray,
        windowMs: Long = 40L,
        silenceThresholdDb: Float = -34f,
        minPauseMs: Long = 400L,
        paddingMs: Long = 80L,
        totalDurationMs: Long
    ): List<SpeechInterval> {
        if (totalDurationMs <= 300L) return listOf(SpeechInterval(0L, totalDurationMs.coerceAtLeast(300L)))
        if (rmsDbWindows.isEmpty()) return listOf(SpeechInterval(0L, totalDurationMs))

        val isVoice = BooleanArray(rmsDbWindows.size) { idx ->
            rmsDbWindows[idx] >= silenceThresholdDb
        }

        // Fill short micro-dips inside speech shorter than minPauseMs
        val minPauseWindows = max(1, (minPauseMs / windowMs).toInt())
        var i = 0
        while (i < isVoice.size) {
            if (!isVoice[i]) {
                var j = i
                while (j < isVoice.size && !isVoice[j]) j++
                val gapLen = j - i
                val boundedInsideSpeech = i > 0 && j < isVoice.size
                if (boundedInsideSpeech && gapLen < minPauseWindows) {
                    for (k in i until j) isVoice[k] = true
                }
                i = j
            } else {
                i++
            }
        }

        val padWindows = max(0, (paddingMs / windowMs).toInt())
        val expanded = BooleanArray(isVoice.size)
        for (idx in isVoice.indices) {
            if (isVoice[idx]) {
                val lo = max(0, idx - padWindows)
                val hi = min(isVoice.lastIndex, idx + padWindows)
                for (k in lo..hi) expanded[k] = true
            }
        }

        val out = mutableListOf<SpeechInterval>()
        var idx = 0
        while (idx < expanded.size) {
            if (expanded[idx]) {
                val startIdx = idx
                while (idx < expanded.size && expanded[idx]) idx++
                val sMs = (startIdx * windowMs).coerceIn(0L, totalDurationMs)
                val eMs = min(totalDurationMs, idx * windowMs)
                if (eMs - sMs >= 260L) {
                    if (out.isNotEmpty() && sMs - out.last().endMs <= 120L) {
                        val prev = out.removeAt(out.lastIndex)
                        out.add(SpeechInterval(prev.startMs, eMs))
                    } else {
                        out.add(SpeechInterval(sMs, eMs))
                    }
                }
            } else {
                idx++
            }
        }
        return if (out.isEmpty()) listOf(SpeechInterval(0L, totalDurationMs)) else out
    }

    private val FILLER_REGEX = Regex(
        pattern = "\\b(um+|uh+|er+|ah+|hmm+|haan+|matlab uh)\\b[, ]*",
        option = RegexOption.IGNORE_CASE
    )

    fun cleanTranscriptFillerWords(rawText: String): String {
        val cleaned = rawText
            .replace(FILLER_REGEX, " ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
        return cleaned.ifBlank { rawText.trim() }
    }
}

enum class LoudnessTargetStandard(val label: String, val targetLufs: Float) {
    OFF("Off (Raw)", 0f),
    YOUTUBE_14("YouTube (-14 LUFS)", -14f),
    REELS_16("Reels / TikTok (-16 LUFS)", -16f),
    BROADCAST_23("Cinema (-23 LUFS)", -23f)
}

/**
 * Pure JVM-testable Broadcast LUFS integrated loudness & gain calculator.
 */
object LoudnessNormalizationMath {

    fun estimateIntegratedLufs(rmsWindowsLinear: FloatArray): Float {
        if (rmsWindowsLinear.isEmpty()) return -24f
        var sumSq = 0.0
        var activeCount = 0
        // Gated loudness: ignore near-silent frames below -55 dBFS
        for (rms in rmsWindowsLinear) {
            if (rms > 0.0018f) {
                sumSq += rms * rms
                activeCount++
            }
        }
        if (activeCount == 0) return -48f
        val meanRms = sqrt(sumSq / activeCount)
        return (20.0 * log10(meanRms.coerceAtLeast(1e-5)) - 0.691).toFloat().coerceIn(-60f, 0f)
    }

    fun computeTargetGainLinear(measuredLufs: Float, targetLufs: Float): Float {
        if (targetLufs >= -1f) return 1.0f
        val deltaDb = (targetLufs - measuredLufs).coerceIn(-12f, 12f)
        val linear = Math.pow(10.0, deltaDb / 20.0).toFloat()
        return linear.coerceIn(0.35f, 2.5f)
    }
}

/**
 * Pure JVM-testable Normalized Cross-Correlation Audio Sync for Multi-Cam editing
 * (LumaFusion / Premiere Pro audio waveform auto-align).
 */
object MultiCamAudioSyncMath {

    data class SyncResult(
        val offsetMs: Long,
        val confidence: Float
    )

    /**
     * Finds the lag (in ms) such that aligning Cam B at [offsetMs] relative to Cam A maximizes
     * zero-mean normalized cross-correlation of their audio RMS envelopes.
     */
    fun findBestLagMs(
        refEnvelope: FloatArray,
        targetEnvelope: FloatArray,
        binMs: Long = 20L,
        maxLagMs: Long = 15_000L
    ): SyncResult {
        if (refEnvelope.size < 8 || targetEnvelope.size < 8) return SyncResult(0L, 0f)

        val refMean = refEnvelope.average().toFloat()
        val tgtMean = targetEnvelope.average().toFloat()
        var refTotalVar = 0.0
        for (v in refEnvelope) {
            val d = v - refMean
            refTotalVar += d * d
        }
        var tgtTotalVar = 0.0
        for (v in targetEnvelope) {
            val d = v - tgtMean
            tgtTotalVar += d * d
        }
        if (refTotalVar < 1e-6 || tgtTotalVar < 1e-6) return SyncResult(0L, 0f)

        val minOverlap = max(12, min(refEnvelope.size, targetEnvelope.size) / 3)
        val maxLagBins = min(
            max(refEnvelope.size, targetEnvelope.size) - minOverlap,
            (maxLagMs / binMs).toInt()
        ).coerceAtLeast(1)

        var bestLagBins = 0
        var bestScore = -1f

        for (lag in -maxLagBins..maxLagBins) {
            var num = 0.0
            var denA = 0.0
            var denB = 0.0
            var overlap = 0

            val iStart = max(0, lag)
            val iEnd = min(refEnvelope.size, targetEnvelope.size + lag)
            if (iEnd - iStart < minOverlap) continue

            for (i in iStart until iEnd) {
                val j = i - lag
                val a = refEnvelope[i] - refMean
                val b = targetEnvelope[j] - tgtMean
                num += a * b
                denA += a * a
                denB += b * b
                overlap++
            }
            if (overlap >= minOverlap && denA >= refTotalVar * 0.25 && denB >= tgtTotalVar * 0.25) {
                val corr = (num / sqrt(denA * denB)).toFloat()
                if (corr > bestScore) {
                    bestScore = corr
                    bestLagBins = lag
                }
            }
        }
        return SyncResult(
            offsetMs = bestLagBins * binMs,
            confidence = bestScore.coerceIn(0f, 1f)
        )
    }
}

data class VoiceTimbreCloneProfile(
    val detectedPitchHz: Float,
    val recommendedSemitones: Float,
    val recommendedFormantShift: Float,
    val brightnessScore: Float,
    val label: String
)

/**
 * Pure JVM-testable Voice Timbre / F0 Matcher for creator voice cloning calibration.
 */
object VoiceCloningTimbreMath {

    fun estimateTimbreFromPcm(pcmSamples: FloatArray, sampleRateHz: Int): VoiceTimbreCloneProfile {
        if (pcmSamples.size < 256 || sampleRateHz <= 0) {
            return VoiceTimbreCloneProfile(145f, 0f, 0f, 0.5f, "Balanced Natural")
        }
        var crossings = 0
        var energySum = 0.0
        var diffSum = 0.0
        for (i in 1 until pcmSamples.size) {
            val prev = pcmSamples[i - 1]
            val cur = pcmSamples[i]
            if ((prev < 0f && cur >= 0f) || (prev >= 0f && cur < 0f)) crossings++
            energySum += cur * cur
            val d = cur - prev
            diffSum += d * d
        }
        val durationSec = pcmSamples.size.toFloat() / sampleRateHz.toFloat()
        val zcrHz = (crossings / 2f) / durationSec.coerceAtLeast(0.05f)
        val estimatedF0 = (85f + (zcrHz / 12f)).coerceIn(85f, 265f)
        val semitones = (12.0 * log10((estimatedF0 / 155f).toDouble()) / log10(2.0)).toFloat().coerceIn(-6f, 6f)
        val brightness = (sqrt(diffSum / energySum.coerceAtLeast(1e-6)) * 0.65).toFloat().coerceIn(0f, 1f)
        val formant = ((brightness - 0.5f) * 0.8f).coerceIn(-0.45f, 0.45f)
        val label = when {
            estimatedF0 < 125f -> "Deep Baritone Clone"
            estimatedF0 > 190f -> "Crisp Soprano Clone"
            else -> "Studio Creator Clone"
        }
        return VoiceTimbreCloneProfile(
            detectedPitchHz = estimatedF0,
            recommendedSemitones = semitones,
            recommendedFormantShift = formant,
            brightnessScore = brightness,
            label = label
        )
    }
}

/**
 * Android hardware MediaExtractor + MediaCodec PCM scanner backing:
 * - VideoAutoSilenceEngine (1-tap jump cuts)
 * - BroadcastLoudnessEngine (-14 / -16 / -23 LUFS gain matching)
 * - MultiCamAudioSyncEngine (Cam A vs Cam B millisecond alignment)
 * - VoiceCloningTimbreMatcher (creator vocal profile analysis)
 */
object ProAudioMasterSyncEngine {

    data class DecodedAudioAnalysis(
        val windowRmsLinear: FloatArray,
        val windowRmsDb: FloatArray,
        val sampleRateHz: Int,
        val durationMs: Long,
        val previewMonoSamples: FloatArray
    )

    suspend fun analyzeAudioFile(
        context: Context,
        uriString: String,
        trimStartMs: Long = 0L,
        trimEndMs: Long = Long.MAX_VALUE,
        windowMs: Long = 40L
    ): DecodedAudioAnalysis? = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            val uri = Uri.parse(uriString)
            val filePath = uri.path
            if (uri.scheme == "file" && !filePath.isNullOrEmpty()) {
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
            if (audioTrackIndex < 0 || format == null) return@withContext null

            extractor.selectTrack(audioTrackIndex)
            if (trimStartMs > 0L) {
                extractor.seekTo(trimStartMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext null
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            } else 44100
            val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
            } else 2
            val rawDurationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else 0L

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val samplesPerWindow = max(64, ((sampleRate * windowMs) / 1000L).toInt())
            var windowSqSum = 0.0
            var windowSampleCount = 0
            val linearBins = ArrayList<Float>(1024)
            val dbBins = ArrayList<Float>(1024)
            val previewSamples = ArrayList<Float>(8192)

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val endLimitUs = if (trimEndMs < Long.MAX_VALUE / 2000L) trimEndMs * 1000L else Long.MAX_VALUE

            while (!outputDone && linearBins.size < 18_000) {
                coroutineContext.ensureActive()
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(8_000L)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        val sampleSize = if (buf != null) extractor.readSampleData(buf, 0) else -1
                        val ptsUs = extractor.sampleTime
                        if (sampleSize < 0 || ptsUs > endLimitUs) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, ptsUs, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 8_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0 && info.presentationTimeUs >= trimStartMs * 1000L) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        while (shortBuf.remaining() >= channels) {
                            var mono = 0f
                            for (c in 0 until channels) {
                                mono += shortBuf.get() / 32768f
                            }
                            mono /= channels.toFloat()
                            windowSqSum += mono * mono
                            windowSampleCount++
                            if (previewSamples.size < 8192) {
                                previewSamples.add(mono)
                            }
                            if (windowSampleCount >= samplesPerWindow) {
                                val rms = sqrt(windowSqSum / windowSampleCount).toFloat().coerceIn(0f, 1f)
                                val db = (20.0 * log10(rms.coerceAtLeast(1e-5f).toDouble())).toFloat().coerceIn(-96f, 0f)
                                linearBins.add(rms)
                                dbBins.add(db)
                                windowSqSum = 0.0
                                windowSampleCount = 0
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }
            if (windowSampleCount > 0) {
                val rms = sqrt(windowSqSum / windowSampleCount).toFloat().coerceIn(0f, 1f)
                val db = (20.0 * log10(rms.coerceAtLeast(1e-5f).toDouble())).toFloat().coerceIn(-96f, 0f)
                linearBins.add(rms)
                dbBins.add(db)
            }

            val analyzedDurMs = if (rawDurationUs > 0L) {
                min(rawDurationUs / 1000L, trimEndMs) - trimStartMs
            } else {
                linearBins.size * windowMs
            }

            DecodedAudioAnalysis(
                windowRmsLinear = linearBins.toFloatArray(),
                windowRmsDb = dbBins.toFloatArray(),
                sampleRateHz = sampleRate,
                durationMs = analyzedDurMs.coerceAtLeast(300L),
                previewMonoSamples = previewSamples.toFloatArray()
            )
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
