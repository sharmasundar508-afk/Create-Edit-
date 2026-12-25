package com.example.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Pure JVM-testable audio waveform DSP utilities for downsampling PCM samples into
 * normalized peak envelopes, slicing waveforms to clip trim ranges, and detecting
 * beat/transient peaks for precision timeline syncing.
 */
object AudioWaveformMath {

    const val DEFAULT_BAR_COUNT = 96

    /**
     * Downsamples 16-bit signed PCM samples into [barCount] normalized amplitude bars in [0f..1f]
     * using a blended RMS + Peak envelope so both steady vocals and sharp percussive beats are clear.
     */
    fun computeNormalizedPeaks(
        pcm16Samples: ShortArray,
        barCount: Int = DEFAULT_BAR_COUNT
    ): List<Float> {
        val count = barCount.coerceIn(8, 256)
        if (pcm16Samples.isEmpty()) return emptyList()

        val rawBuckets = FloatArray(count)
        val totalSamples = pcm16Samples.size
        var maxEnergy = 0f

        for (b in 0 until count) {
            val start = ((b.toLong() * totalSamples) / count).toInt().coerceIn(0, totalSamples - 1)
            val end = (((b + 1L) * totalSamples) / count).toInt().coerceIn(start + 1, totalSamples)
            var sumSq = 0.0
            var peak = 0f
            val step = max(1, (end - start) / 128)
            var visited = 0
            var i = start
            while (i < end) {
                val norm = abs(pcm16Samples[i].toInt()) / 32768f
                if (norm > peak) peak = norm
                sumSq += (norm * norm).toDouble()
                visited++
                i += step
            }
            val rms = if (visited > 0) sqrt(sumSq / visited).toFloat() else 0f
            val blended = (rms * 0.65f + peak * 0.35f).coerceIn(0f, 1f)
            rawBuckets[b] = blended
            if (blended > maxEnergy) maxEnergy = blended
        }

        if (maxEnergy < 0.001f) {
            return List(count) { 0f }
        }

        val normScale = 1f / maxEnergy
        return List(count) { idx ->
            (rawBuckets[idx] * normScale).coerceIn(0.04f, 1f)
        }
    }

    /**
     * Extracts the sub-window of waveform bars corresponding to [trimStartMs..trimEndMs]
     * out of [sourceDurationMs], resampled to [targetBarCount] bars.
     */
    fun slicePeaksForRange(
        fullPeaks: List<Float>,
        sourceDurationMs: Long,
        trimStartMs: Long,
        trimEndMs: Long,
        targetBarCount: Int = fullPeaks.size.coerceIn(16, 120)
    ): List<Float> {
        if (fullPeaks.isEmpty() || sourceDurationMs <= 0L) return emptyList()
        val safeStart = trimStartMs.coerceIn(0L, (sourceDurationMs - 1L).coerceAtLeast(0L))
        val safeEnd = trimEndMs.coerceIn((safeStart + 1L).coerceAtMost(sourceDurationMs), sourceDurationMs)
        val startFrac = safeStart.toFloat() / sourceDurationMs.toFloat()
        val endFrac = safeEnd.toFloat() / sourceDurationMs.toFloat()
        val outCount = targetBarCount.coerceIn(8, 256)
        val maxIdx = (fullPeaks.size - 1).coerceAtLeast(0)

        return List(outCount) { i ->
            val t = if (outCount <= 1) 0f else i.toFloat() / (outCount - 1).toFloat()
            val posFrac = startFrac + (endFrac - startFrac) * t
            val exactIdx = (posFrac * maxIdx).coerceIn(0f, maxIdx.toFloat())
            val low = exactIdx.toInt()
            val high = (low + 1).coerceAtMost(maxIdx)
            val frac = exactIdx - low
            (fullPeaks[low] * (1f - frac) + fullPeaks[high] * frac).coerceIn(0f, 1f)
        }
    }

    /**
     * Tiles or crops a BGM waveform across [timelineDurationMs], honoring [audioStartOffsetMs]
     * and [looping], so the timeline BGM strip aligns accurately with video clip audio.
     */
    fun mapBgmPeaksToTimeline(
        bgmPeaks: List<Float>,
        bgmDurationMs: Long,
        timelineDurationMs: Long,
        audioStartOffsetMs: Long,
        looping: Boolean,
        targetBarCount: Int = 96
    ): List<Float> {
        if (bgmPeaks.isEmpty() || bgmDurationMs <= 0L || timelineDurationMs <= 0L) return emptyList()
        val outCount = targetBarCount.coerceIn(16, 256)
        val maxIdx = (bgmPeaks.size - 1).coerceAtLeast(0)
        return List(outCount) { i ->
            val timelineMs = (i.toDouble() / outCount.toDouble()) * timelineDurationMs.toDouble()
            val localMs = timelineMs - audioStartOffsetMs.toDouble()
            if (localMs < 0.0) {
                0f
            } else if (!looping && localMs > bgmDurationMs.toDouble()) {
                0f
            } else {
                val wrappedMs = localMs % bgmDurationMs.toDouble()
                val frac = (wrappedMs / bgmDurationMs.toDouble()).toFloat().coerceIn(0f, 1f)
                val idx = (frac * maxIdx).toInt().coerceIn(0, maxIdx)
                bgmPeaks[idx].coerceIn(0f, 1f)
            }
        }
    }

    /**
     * Detects salient transient/beat timestamps (ms) from a normalized peak array for snap-to-beat syncing.
     */
    fun detectBeatPeakTimesMs(
        peaks: List<Float>,
        durationMs: Long,
        minThreshold: Float = 0.68f,
        minSpacingMs: Long = 350L
    ): List<Long> {
        if (peaks.size < 3 || durationMs <= 0L) return emptyList()
        val result = mutableListOf<Long>()
        var lastBeatMs = -minSpacingMs
        for (i in 1 until peaks.lastIndex) {
            val v = peaks[i]
            if (v >= minThreshold && v >= peaks[i - 1] && v >= peaks[i + 1]) {
                val tMs = ((i.toDouble() / (peaks.size - 1).toDouble()) * durationMs).toLong()
                if (tMs - lastBeatMs >= minSpacingMs) {
                    result.add(tMs)
                    lastBeatMs = tMs
                }
            }
        }
        return result
    }
}

/**
 * On-device audio waveform extractor supporting both uncompressed WAV files (instant PCM parsing)
 * and compressed media containers (MP4/M4A/AAC/MP3 via Android MediaExtractor + MediaCodec).
 */
object AudioWaveformExtractor {

    suspend fun extractWaveform(
        context: Context,
        uriString: String,
        barCount: Int = AudioWaveformMath.DEFAULT_BAR_COUNT
    ): List<Float> = withContext(Dispatchers.IO) {
        if (uriString.isBlank()) return@withContext emptyList()
        val uri = Uri.parse(uriString)

        // Fast path: local uncompressed 16-bit WAV (including all built-in offline synth tracks)
        val filePath = uri.path
        if (uri.scheme == "file" && filePath != null && filePath.endsWith(".wav", ignoreCase = true)) {
            val wavPeaks = runCatching { extractFromWavFile(File(filePath), barCount) }.getOrNull()
            if (!wavPeaks.isNullOrEmpty()) return@withContext wavPeaks
        }

        // General path: decode audio track from MP4 / M4A / MP3 / AAC via MediaExtractor + MediaCodec
        runCatching {
            extractWithMediaCodec(context, uri, barCount)
        }.getOrElse { emptyList() }
    }

    private fun extractFromWavFile(file: File, barCount: Int): List<Float> {
        if (!file.exists() || file.length() <= 44L) return emptyList()
        val totalDataBytes = (file.length() - 44L).coerceAtLeast(2L)
        val totalSamples = (totalDataBytes / 2L).toInt().coerceAtLeast(1)
        val count = barCount.coerceIn(8, 256)
        val rawBuckets = FloatArray(count)
        var maxEnergy = 0f

        FileInputStream(file).use { fis ->
            // Skip standard 44-byte RIFF/WAVE header
            var skipped = 0L
            while (skipped < 44L) {
                val n = fis.skip(44L - skipped)
                if (n <= 0L) break
                skipped += n
            }

            val bytesPerBucket = max(2L, totalDataBytes / count)
            val chunkBuf = ByteArray(16_384)
            var currentBucket = 0
            var bytesInBucket = 0L
            var sumSq = 0.0
            var peak = 0f
            var samplesInBucket = 0

            while (currentBucket < count) {
                val read = fis.read(chunkBuf)
                if (read <= 0) break
                var offset = 0
                while (offset + 1 < read && currentBucket < count) {
                    val lo = chunkBuf[offset].toInt() and 0xFF
                    val hi = chunkBuf[offset + 1].toInt()
                    val sample = (hi shl 8) or lo
                    val norm = abs(sample) / 32768f
                    if (norm > peak) peak = norm
                    sumSq += (norm * norm).toDouble()
                    samplesInBucket++
                    bytesInBucket += 2L
                    offset += 2

                    if (bytesInBucket >= bytesPerBucket && currentBucket < count - 1) {
                        val rms = if (samplesInBucket > 0) sqrt(sumSq / samplesInBucket).toFloat() else 0f
                        val blended = (rms * 0.65f + peak * 0.35f).coerceIn(0f, 1f)
                        rawBuckets[currentBucket] = blended
                        if (blended > maxEnergy) maxEnergy = blended
                        currentBucket++
                        bytesInBucket = 0L
                        sumSq = 0.0
                        peak = 0f
                        samplesInBucket = 0
                    }
                }
            }
            if (currentBucket < count && samplesInBucket > 0) {
                val rms = sqrt(sumSq / samplesInBucket).toFloat()
                val blended = (rms * 0.65f + peak * 0.35f).coerceIn(0f, 1f)
                rawBuckets[currentBucket] = blended
                if (blended > maxEnergy) maxEnergy = blended
            }
        }

        if (maxEnergy < 0.001f || totalSamples <= 0) return List(count) { 0f }
        val inv = 1f / maxEnergy
        return List(count) { i -> (rawBuckets[i] * inv).coerceIn(0.05f, 1f) }
    }

    private fun extractWithMediaCodec(
        context: Context,
        uri: Uri,
        barCount: Int
    ): List<Float> {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            val localPath = uri.path
            if (uri.scheme == "file" && localPath != null) {
                extractor.setDataSource(localPath)
            } else {
                extractor.setDataSource(context, uri, null)
            }

            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return emptyList()

            extractor.selectTrack(audioTrackIndex)
            val durationUs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                audioFormat.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(500_000L)
            } else {
                10_000_000L
            }
            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: return emptyList()

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(audioFormat, null, null, 0)
                start()
            }

            val count = barCount.coerceIn(8, 256)
            val bucketPeak = FloatArray(count)
            val bucketSumSq = DoubleArray(count)
            val bucketCount = IntArray(count)

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var decodedFrames = 0
            // Cap decoding work to keep UI responsive even on very long clips
            val maxDecodedBuffers = 2400

            while (!outputDone && decodedFrames < maxDecodedBuffers) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                val ptsUs = extractor.sampleTime.coerceAtLeast(0L)
                                codec.queueInputBuffer(inIdx, 0, sampleSize, ptsUs, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        val bucketIdx = (((bufferInfo.presentationTimeUs.toDouble() / durationUs.toDouble()) * count)
                            .toInt()).coerceIn(0, count - 1)
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val remaining = shortBuf.remaining()
                        val step = max(1, remaining / 64)
                        var s = 0
                        while (s < remaining) {
                            val norm = abs(shortBuf.get(s).toInt()) / 32768f
                            if (norm > bucketPeak[bucketIdx]) bucketPeak[bucketIdx] = norm
                            bucketSumSq[bucketIdx] += (norm * norm).toDouble()
                            bucketCount[bucketIdx]++
                            s += step
                        }
                        decodedFrames++
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                    decodedFrames++
                }
            }

            val combined = FloatArray(count)
            var maxVal = 0f
            for (i in 0 until count) {
                val rms = if (bucketCount[i] > 0) sqrt(bucketSumSq[i] / bucketCount[i]).toFloat() else 0f
                val v = (rms * 0.65f + bucketPeak[i] * 0.35f).coerceIn(0f, 1f)
                combined[i] = v
                if (v > maxVal) maxVal = v
            }
            if (maxVal < 0.001f) return emptyList()
            val inv = 1f / maxVal
            return List(count) { i -> (combined[i] * inv).coerceIn(0.05f, 1f) }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
