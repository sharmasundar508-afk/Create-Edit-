package com.example.media

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.model.AudioEqTenBandConfig
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Sample-accurate 10-Band Peaking Parametric Equalizer AudioProcessor (31Hz – 16kHz)
 * implementing RBJ 2nd-order peaking biquad filters for both live Media3 CompositionPlayer
 * preview and Transformer hardware MP4 export.
 */
@UnstableApi
class TenBandEqualizerAudioProcessor(
    private val config: AudioEqTenBandConfig
) : BaseAudioProcessor() {

    private var bank: BandFilterBank? = null

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        val enc = inputAudioFormat.encoding
        if (enc != C.ENCODING_PCM_16BIT && enc != C.ENCODING_PCM_FLOAT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        bank = BandFilterBank(
            sampleRateHz = inputAudioFormat.sampleRate.coerceAtLeast(8_000),
            channelCount = inputAudioFormat.channelCount.coerceIn(1, 8),
            bandsDb = config.bandsDb
        )
        return inputAudioFormat
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        bank?.reset()
    }

    override fun onReset() {
        bank?.reset()
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val encoding = inputAudioFormat.encoding
        val isFloat = encoding == C.ENCODING_PCM_FLOAT
        val channelCount = inputAudioFormat.channelCount.coerceIn(1, 8)
        val bytesPerSample = if (isFloat) 4 else 2
        val bytesPerFrame = bytesPerSample * channelCount
        val totalFrames = remaining / bytesPerFrame
        if (totalFrames <= 0) {
            inputBuffer.position(inputBuffer.limit())
            return
        }

        val out = replaceOutputBuffer(totalFrames * bytesPerFrame)
        val filterBank = bank

        if (filterBank == null || !filterBank.hasActiveBands) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        for (f in 0 until totalFrames) {
            for (ch in 0 until channelCount) {
                val dry = if (isFloat) {
                    inputBuffer.float
                } else {
                    inputBuffer.short.toFloat() / 32768.0f
                }
                val shaped = filterBank.processSample(ch, dry)
                // Gentle soft limiter prevents clipping when boosting multiple bass/treble bands
                val safe = if (abs(shaped) > 0.90f) tanh(shaped.toDouble()).toFloat() else shaped
                if (isFloat) {
                    out.putFloat(safe.coerceIn(-0.99f, 0.99f))
                } else {
                    val s = (safe * 32767.0f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    out.putShort(s.toShort())
                }
            }
        }
        out.flip()
    }

    /**
     * Pure JVM-testable 10-band biquad filter bank (Transposed Direct Form II).
     */
    class BandFilterBank(
        sampleRateHz: Int,
        private val channelCount: Int,
        bandsDb: List<Float>
    ) {
        private data class BiquadCoeffs(
            val b0: Double,
            val b1: Double,
            val b2: Double,
            val a1: Double,
            val a2: Double
        )

        private val coeffs: List<BiquadCoeffs>
        private val activeIndices: IntArray
        private val z1: DoubleArray
        private val z2: DoubleArray

        val hasActiveBands: Boolean get() = activeIndices.isNotEmpty()

        init {
            val sr = sampleRateHz.coerceAtLeast(8_000).toDouble()
            val nyquistSafeMax = sr * 0.44
            val built = mutableListOf<BiquadCoeffs>()
            val active = mutableListOf<Int>()

            BAND_FREQUENCIES_HZ.forEachIndexed { idx, rawFc ->
                val gainDb = bandsDb.getOrElse(idx) { 0f }.coerceIn(-12f, 12f)
                if (abs(gainDb) > 0.25f) {
                    val fc = rawFc.toDouble().coerceAtMost(nyquistSafeMax).coerceAtLeast(20.0)
                    val a = 10.0.pow(gainDb.toDouble() / 40.0)
                    val w0 = 2.0 * PI * fc / sr
                    val alpha = sin(w0) / (2.0 * Q_FACTOR)
                    val cosW0 = cos(w0)

                    val a0 = 1.0 + alpha / a
                    built.add(
                        BiquadCoeffs(
                            b0 = (1.0 + alpha * a) / a0,
                            b1 = (-2.0 * cosW0) / a0,
                            b2 = (1.0 - alpha * a) / a0,
                            a1 = (-2.0 * cosW0) / a0,
                            a2 = (1.0 - alpha / a) / a0
                        )
                    )
                    active.add(built.lastIndex)
                }
            }

            coeffs = built
            activeIndices = active.toIntArray()
            val stateSize = built.size * channelCount.coerceAtLeast(1)
            z1 = DoubleArray(stateSize)
            z2 = DoubleArray(stateSize)
        }

        fun reset() {
            z1.fill(0.0)
            z2.fill(0.0)
        }

        fun processSample(channel: Int, inputSample: Float): Float {
            if (activeIndices.isEmpty()) return inputSample
            val ch = channel.coerceIn(0, channelCount - 1)
            var x = inputSample.toDouble()
            for (bIdx in activeIndices) {
                val c = coeffs[bIdx]
                val sIdx = bIdx * channelCount + ch
                val y = c.b0 * x + z1[sIdx]
                z1[sIdx] = c.b1 * x - c.a1 * y + z2[sIdx]
                z2[sIdx] = c.b2 * x - c.a2 * y
                x = y
            }
            return x.toFloat()
        }
    }

    companion object {
        val BAND_FREQUENCIES_HZ = floatArrayOf(
            31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f
        )
        private const val Q_FACTOR = 1.414
    }
}
