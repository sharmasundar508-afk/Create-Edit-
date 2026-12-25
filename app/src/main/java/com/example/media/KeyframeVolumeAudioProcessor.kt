package com.example.media

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.model.VolumeKeyframe
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/**
 * Sample-accurate Media3 AudioProcessor that applies smoothstep keyframed volume automation
 * (fade-ins, fade-outs, and background music ducking) to PCM_16BIT and PCM_FLOAT audio streams.
 */
@UnstableApi
class KeyframeVolumeAudioProcessor(
    keyframes: List<VolumeKeyframe>,
    private val fallbackVolume: Float,
    private val isMuted: Boolean = false,
    private val timeScale: Float = 1.0f,
    private val timelineOffsetMs: Long = 0L
) : BaseAudioProcessor() {

    // Pre-sorted once at construction for zero-allocation O(log N) lookup on the real-time audio thread
    private val sortedKeyframes: List<VolumeKeyframe> = keyframes.sortedBy { it.timeMs }
    private var processedFrames: Long = 0L
    private var seekOffsetMs: Long = 0L

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        val encoding = inputAudioFormat.encoding
        if (encoding != C.ENCODING_PCM_16BIT && encoding != C.ENCODING_PCM_FLOAT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        processedFrames = 0L
        val offsetUs = streamMetadata.positionOffsetUs
        seekOffsetMs = if (offsetUs != C.TIME_UNSET && offsetUs >= 0L) offsetUs / 1_000L else 0L
    }

    override fun onReset() {
        processedFrames = 0L
        seekOffsetMs = 0L
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val encoding = inputAudioFormat.encoding
        val channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(1)
        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val bytesPerFrame = bytesPerSample * channelCount
        val totalFrames = remaining / bytesPerFrame
        if (totalFrames <= 0) {
            inputBuffer.position(inputBuffer.limit())
            return
        }

        val out = replaceOutputBuffer(totalFrames * bytesPerFrame)
        val blockSize = 16
        var frameIdx = 0

        while (frameIdx < totalFrames) {
            val step = (totalFrames - frameIdx).coerceAtMost(blockSize)
            val startGain = if (isMuted) 0f else gainAtFrame(processedFrames, sampleRate)
            val endGain = if (isMuted) 0f else gainAtFrame(processedFrames + step, sampleRate)
            val gainDelta = if (step > 1) (endGain - startGain) / step.toFloat() else 0f

            for (s in 0 until step) {
                val gain = startGain + gainDelta * s
                if (encoding == C.ENCODING_PCM_FLOAT) {
                    for (ch in 0 until channelCount) {
                        val scaled = (inputBuffer.getFloat() * gain).coerceIn(-1.0f, 1.0f)
                        out.putFloat(scaled)
                    }
                } else {
                    for (ch in 0 until channelCount) {
                        val rawSample = inputBuffer.getShort().toInt()
                        val scaled = (rawSample * gain).roundToInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        out.putShort(scaled.toShort())
                    }
                }
                processedFrames++
            }
            frameIdx += step
        }

        out.flip()
    }

    private fun gainAtFrame(frameIndex: Long, sampleRate: Int): Float {
        // Double precision prevents cumulative rounding drift over long timelines
        val localRawMs = seekOffsetMs.toDouble() + (frameIndex.toDouble() * 1000.0) / sampleRate.toDouble()
        val effectiveTimeMs = timelineOffsetMs + (localRawMs * timeScale.toDouble()).toLong()
        return AudioVolumeEnvelope.evaluateGain(
            keyframes = sortedKeyframes,
            timeMs = effectiveTimeMs,
            fallbackVolume = fallbackVolume
        )
    }
}
