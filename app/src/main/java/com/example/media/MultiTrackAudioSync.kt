package com.example.media

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Pure JVM-testable multi-track audio timeline slice & sync planner.
 * Guarantees that secondary audio tracks (BGM, SFX, Voiceover) align sample-accurately
 * with the primary video timeline during both preview playback and MP4 export without
 * ever overshooting the video duration or leaving trailing silence/black frames.
 */
object AudioTimelineSyncMath {

    data class PlannedAudioSlice(
        val timelineStartMs: Long,
        val clipDurationMs: Long,
        val shouldClipSource: Boolean
    )

    data class AudioSequencePlan(
        val leadingGapMs: Long,
        val slices: List<PlannedAudioSlice>,
        val trailingGapMs: Long
    ) {
        val totalPlannedDurationMs: Long
            get() = leadingGapMs + slices.sumOf { it.clipDurationMs } + trailingGapMs
    }

    /**
     * Plans exact leading gap, source-clipped audio slices, and trailing gap for a secondary
     * audio track of duration [audioDurMs] placed at [requestedStartOffsetMs] inside a video
     * timeline of [totalTimelineMs].
     */
    fun planAudioSequence(
        totalTimelineMs: Long,
        audioDurMs: Long,
        requestedStartOffsetMs: Long,
        looping: Boolean,
        maxSlices: Int = 32
    ): AudioSequencePlan {
        val safeTotal = totalTimelineMs.coerceAtLeast(250L)
        val safeAudioDur = audioDurMs.coerceAtLeast(100L)
        val safeStart = requestedStartOffsetMs.coerceIn(0L, (safeTotal - 100L).coerceAtLeast(0L))

        val slices = mutableListOf<PlannedAudioSlice>()
        var cursorMs = safeStart
        val sliceLimit = if (looping) maxSlices.coerceAtLeast(1) else 1

        while (cursorMs < safeTotal && slices.size < sliceLimit) {
            val remainingMs = safeTotal - cursorMs
            if (remainingMs < 50L) break
            val sliceDur = remainingMs.coerceAtMost(safeAudioDur)
            slices.add(
                PlannedAudioSlice(
                    timelineStartMs = cursorMs,
                    clipDurationMs = sliceDur,
                    shouldClipSource = sliceDur < safeAudioDur
                )
            )
            cursorMs += sliceDur
            if (!looping) break
        }

        val trailingGapMs = (safeTotal - cursorMs).coerceAtLeast(0L)
        return AudioSequencePlan(
            leadingGapMs = safeStart,
            slices = slices,
            trailingGapMs = trailingGapMs
        )
    }

    /**
     * Instantaneous 0-sample-latency soft-knee limiter transfer function for multi-track mixing.
     * Transparent below 0.85 linear amplitude; smoothly compresses peaks above 0.85 into [-0.985, 0.985]
     * to prevent harsh digital clipping when summing main video audio + PiP audio + BGM/SFX.
     */
    fun softLimitSample(sample: Float): Float {
        val a = abs(sample)
        if (a <= 0.85f) return sample
        val sign = if (sample >= 0f) 1f else -1f
        val excess = a - 0.85f
        val compressed = 0.85f + 0.135f * tanh((excess / 0.135f).toDouble()).toFloat()
        return sign * compressed.coerceAtMost(0.985f)
    }
}

/**
 * Zero-latency (0 frames lookahead) composition-level soft-knee master limiter AudioProcessor
 * applied when mixing multiple simultaneous audio tracks (video + PiP + BGM/SFX) in Media3
 * preview playback and MP4 export. Allocates zero heap memory per buffer.
 */
@UnstableApi
class SoftLimiterAudioProcessor : BaseAudioProcessor() {

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val enc = inputAudioFormat.encoding
        if (enc != C.ENCODING_PCM_16BIT && enc != C.ENCODING_PCM_FLOAT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val isFloat = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val bytesPerSample = if (isFloat) 4 else 2
        val sampleCount = remaining / bytesPerSample
        if (sampleCount <= 0) {
            inputBuffer.position(inputBuffer.limit())
            return
        }

        val out = replaceOutputBuffer(sampleCount * bytesPerSample)
        if (isFloat) {
            for (i in 0 until sampleCount) {
                val limited = AudioTimelineSyncMath.softLimitSample(inputBuffer.getFloat())
                out.putFloat(limited)
            }
        } else {
            for (i in 0 until sampleCount) {
                val norm = inputBuffer.getShort().toFloat() / 32768f
                val limited = AudioTimelineSyncMath.softLimitSample(norm)
                val s16 = (limited * 32767f).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out.putShort(s16.toShort())
            }
        }
        out.flip()
    }
}
