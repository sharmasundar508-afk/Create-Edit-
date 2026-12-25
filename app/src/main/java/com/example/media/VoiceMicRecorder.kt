package com.example.media

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import com.example.model.VoiceDspSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Real-time 44.1kHz PCM microphone voice recorder for Create Edit Studio & Voiceover.
 * Supports studio wide-band capture (UNPROCESSED fallback to VOICE_RECOGNITION/MIC),
 * optional hardware NoiseSuppressor + AcousticEchoCanceler, capsule DC-offset blocking,
 * headphone-only zero-lag live DSP monitoring, and 2-second ambient room noise fingerprinting.
 * Caller MUST verify/request Manifest.permission.RECORD_AUDIO at runtime before calling startRecording()
 * or captureRoomNoiseSample().
 */
class VoiceMicRecorder(private val sampleRate: Int = 44100) {

    @Volatile
    private var isRecordingFlag = false
    private var recordJob: Job? = null
    private val capturedChunks = mutableListOf<FloatArray>()
    private var totalCapturedSamples = 0

    @SuppressLint("MissingPermission")
    fun startRecording(
        scope: CoroutineScope,
        onMeterUpdate: (rmsLevel: Float, elapsedMs: Long) -> Unit,
        onError: (String) -> Unit,
        hardwareNoiseSuppressor: Boolean = true,
        studioUnprocessedPreferred: Boolean = true,
        liveMonitorEnabledProvider: (() -> Boolean)? = null,
        liveMonitorSettingsProvider: (() -> VoiceDspSettings)? = null
    ) {
        stopAndDiscard()
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            onError("Microphone hardware is unavailable on this device.")
            return
        }

        val recorder = openAudioRecord(studioUnprocessedPreferred, minBuf)
        if (recorder == null) {
            onError("Microphone failed to initialize. Check audio permissions.")
            return
        }

        var noiseSuppressor: NoiseSuppressor? = null
        var echoCanceler: AcousticEchoCanceler? = null
        if (hardwareNoiseSuppressor) {
            val sessionId = recorder.audioSessionId
            runCatching {
                if (NoiseSuppressor.isAvailable()) {
                    noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply { enabled = true }
                }
            }
            runCatching {
                if (AcousticEchoCanceler.isAvailable()) {
                    echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
                }
            }
        }

        capturedChunks.clear()
        totalCapturedSamples = 0
        isRecordingFlag = true

        recordJob = scope.launch(Dispatchers.IO) {
            val readBuf = ShortArray(1024)
            var dcPrevX = 0f
            var dcPrevY = 0f

            // Lazy-initialized low-latency headphone DSP monitor track
            var monitorTrack: AudioTrack? = null
            var monitorChain: VoiceDspChain? = null
            var monitorPcmBytes: ByteArray? = null
            var wasMonitorActive = false

            fun ensureMonitorTrack(): AudioTrack? {
                if (monitorTrack != null) return monitorTrack
                val minOut = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minOut <= 0) return null
                return runCatching {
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
                        .setBufferSizeInBytes(maxOf(minOut, 2048 * 2))
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .apply {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                            }
                        }
                        .build()
                    track.play()
                    monitorChain = VoiceDspChain(sampleRate)
                    monitorTrack = track
                    track
                }.getOrNull()
            }

            try {
                recorder.startRecording()
                while (isActive && isRecordingFlag) {
                    val read = recorder.read(readBuf, 0, readBuf.size)
                    if (read < 0) {
                        isRecordingFlag = false
                        withContext(Dispatchers.Main) {
                            onError("Microphone recording stopped unexpectedly.")
                        }
                        break
                    }
                    if (read > 0) {
                        val floatChunk = FloatArray(read)
                        var sumSq = 0.0
                        for (i in 0 until read) {
                            val raw = readBuf[i] / 32768f
                            // Clean 1-pole DC blocker removes mobile mic capsule sub-10Hz offset
                            val clean = (raw - dcPrevX + 0.995f * dcPrevY).coerceIn(-1f, 1f)
                            dcPrevX = raw
                            dcPrevY = clean
                            floatChunk[i] = clean
                            sumSq += clean * clean
                        }
                        synchronized(capturedChunks) {
                            capturedChunks.add(floatChunk)
                            totalCapturedSamples += read
                        }

                        // Real-time DSP live headphone monitor (never blocks recording loop)
                        val monitorOn = liveMonitorEnabledProvider?.invoke() == true
                        if (monitorOn) {
                            val track = ensureMonitorTrack()
                            val chain = monitorChain
                            val dspSettings = liveMonitorSettingsProvider?.invoke() ?: VoiceDspSettings.studioVoiceoverDefault()
                            if (track != null && chain != null) {
                                val neededBytes = read * 2
                                val bytes = monitorPcmBytes?.takeIf { it.size >= neededBytes }
                                    ?: ByteArray(neededBytes).also { monitorPcmBytes = it }
                                val bb = ByteBuffer.wrap(bytes, 0, neededBytes).order(ByteOrder.LITTLE_ENDIAN)
                                val monSettings = dspSettings.copy(bgmVolume = 0f, autoDuckingEnabled = false)
                                for (i in 0 until read) {
                                    val wet = chain.processSample(floatChunk[i], 0f, monSettings)
                                    val pcm = (wet.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                                    bb.putShort(pcm)
                                }
                                runCatching {
                                    track.write(bytes, 0, neededBytes, AudioTrack.WRITE_NON_BLOCKING)
                                }
                            }
                            wasMonitorActive = true
                        } else if (wasMonitorActive) {
                            runCatching { monitorTrack?.pause(); monitorTrack?.flush() }
                            wasMonitorActive = false
                        }

                        val rms = sqrt(sumSq / read).toFloat().coerceIn(0f, 1f)
                        val elapsedMs = (totalCapturedSamples * 1000L) / sampleRate
                        withContext(Dispatchers.Main) {
                            onMeterUpdate((rms * 2.8f).coerceIn(0f, 1f), elapsedMs)
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError(e.localizedMessage ?: "Microphone recording interrupted.")
                }
            } finally {
                runCatching {
                    monitorTrack?.stop()
                    monitorTrack?.release()
                }
                runCatching { noiseSuppressor?.release() }
                runCatching { echoCanceler?.release() }
                runCatching {
                    recorder.stop()
                    recorder.release()
                }
            }
        }
    }

    /**
     * Captures a short [durationMs] ambient silence window (unprocessed capture) to build
     * a real-world noise profile for this device and room.
     */
    @SuppressLint("MissingPermission")
    suspend fun captureRoomNoiseSample(
        durationMs: Long = 2000L,
        onLevelUpdate: (Float) -> Unit = {}
    ): Result<Pair<FloatArray, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) error("Microphone unavailable.")
            val recorder = openAudioRecord(studioUnprocessedPreferred = true, minBuf = minBuf)
                ?: error("Could not initialize microphone for room noise print.")

            val targetSamples = ((sampleRate * durationMs.coerceIn(800L, 4000L)) / 1000L).toInt()
            val collected = FloatArray(targetSamples)
            var written = 0
            val readBuf = ShortArray(1024)
            var dcPrevX = 0f
            var dcPrevY = 0f

            try {
                recorder.startRecording()
                while (written < targetSamples && coroutineContext.let { kotlinx.coroutines.currentCoroutineContext()[Job]?.isActive != false }) {
                    val read = recorder.read(readBuf, 0, minOf(readBuf.size, targetSamples - written))
                    if (read <= 0) break
                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val raw = readBuf[i] / 32768f
                        val clean = (raw - dcPrevX + 0.995f * dcPrevY).coerceIn(-1f, 1f)
                        dcPrevX = raw
                        dcPrevY = clean
                        collected[written + i] = clean
                        sumSq += clean * clean
                    }
                    written += read
                    val rms = sqrt(sumSq / read).toFloat().coerceIn(0f, 1f)
                    withContext(Dispatchers.Main) {
                        onLevelUpdate((rms * 2.8f).coerceIn(0f, 1f))
                    }
                }
            } finally {
                runCatching {
                    recorder.stop()
                    recorder.release()
                }
            }
            if (written < sampleRate / 3) error("Room noise capture ended early.")
            collected.copyOf(written) to sampleRate
        }
    }

    @SuppressLint("MissingPermission")
    private fun openAudioRecord(studioUnprocessedPreferred: Boolean, minBuf: Int): AudioRecord? {
        val candidateSources = buildList {
            if (studioUnprocessedPreferred && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                add(MediaRecorder.AudioSource.UNPROCESSED)
            }
            add(MediaRecorder.AudioSource.VOICE_RECOGNITION)
            add(MediaRecorder.AudioSource.MIC)
        }
        for (source in candidateSources) {
            val candidate = try {
                AudioRecord(
                    source,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2
                )
            } catch (_: Exception) {
                null
            }
            if (candidate != null && candidate.state == AudioRecord.STATE_INITIALIZED) {
                return candidate
            }
            runCatching { candidate?.release() }
        }
        return null
    }

    suspend fun stopAndCollectSamples(): Pair<FloatArray, Int> = withContext(Dispatchers.Default) {
        isRecordingFlag = false
        recordJob?.join()
        recordJob = null
        val combined = synchronized(capturedChunks) {
            val out = FloatArray(totalCapturedSamples)
            var offset = 0
            for (chunk in capturedChunks) {
                System.arraycopy(chunk, 0, out, offset, chunk.size)
                offset += chunk.size
            }
            capturedChunks.clear()
            totalCapturedSamples = 0
            out
        }
        combined to sampleRate
    }

    fun stopAndDiscard() {
        isRecordingFlag = false
        recordJob?.cancel()
        recordJob = null
        synchronized(capturedChunks) {
            capturedChunks.clear()
            totalCapturedSamples = 0
        }
    }

    companion object {
        /**
         * Returns true when wired headphones/headset, Bluetooth A2DP/SCO/BLE headset,
         * or USB headset/DAC is actively connected so live DSP monitoring won't cause speaker howl.
         */
        fun isHeadphoneOrExternalOutputConnected(context: Context): Boolean {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            return outputs.any { dev ->
                when (dev.type) {
                    AudioDeviceInfo.TYPE_WIRED_HEADSET,
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                    AudioDeviceInfo.TYPE_USB_HEADSET,
                    AudioDeviceInfo.TYPE_USB_DEVICE -> true
                    else -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET || dev.type == AudioDeviceInfo.TYPE_BLE_BROADCAST)
                }
            }
        }
    }
}
