package com.example.media

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class ScreenRecorderState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0L,
    val lastRecordedUriString: String? = null,
    val lastRecordedDisplayName: String? = null,
    val errorMessage: String? = null
)

/**
 * Play-Policy compliant MediaProjection screen recorder backed by [ScreenRecorderForegroundService]
 * (`foregroundServiceType="mediaProjection"`). Records directly to app-private filesDir so no broad
 * storage permissions are required.
 */
object ScreenRecorderEngine {

    private val _state = MutableStateFlow(ScreenRecorderState())
    val state: StateFlow<ScreenRecorderState> = _state.asStateFlow()

    internal const val ACTION_START = "com.example.action.SCREEN_REC_START"
    internal const val ACTION_STOP = "com.example.action.SCREEN_REC_STOP"
    internal const val EXTRA_RESULT_CODE = "extra_result_code"
    internal const val EXTRA_RESULT_DATA = "extra_result_data"
    internal const val EXTRA_RECORD_MIC = "extra_record_mic"

    fun startRecording(
        context: Context,
        resultCode: Int,
        resultData: Intent,
        recordMic: Boolean
    ) {
        _state.update { it.copy(errorMessage = null, lastRecordedUriString = null) }
        val intent = Intent(context, ScreenRecorderForegroundService::class.java).apply {
            action = ACTION_START
            putExtra(EXTRA_RESULT_CODE, resultCode)
            putExtra(EXTRA_RESULT_DATA, resultData)
            putExtra(EXTRA_RECORD_MIC, recordMic)
        }
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }.onFailure { err ->
            _state.update {
                it.copy(
                    isRecording = false,
                    errorMessage = "Screen recorder failed to start: ${err.message ?: "unknown error"}"
                )
            }
        }
    }

    fun stopRecording(context: Context) {
        val intent = Intent(context, ScreenRecorderForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        runCatching {
            context.startService(intent)
        }
    }

    fun consumeLastRecording(): Pair<String, String>? {
        val snapshot = _state.value
        val uri = snapshot.lastRecordedUriString ?: return null
        val name = snapshot.lastRecordedDisplayName ?: "Screen Recording"
        _state.update { it.copy(lastRecordedUriString = null, lastRecordedDisplayName = null) }
        return uri to name
    }

    internal fun onStarted() {
        _state.update { it.copy(isRecording = true, elapsedMs = 0L, errorMessage = null) }
    }

    internal fun onTick(elapsedMs: Long) {
        _state.update { it.copy(elapsedMs = elapsedMs) }
    }

    internal fun onFinished(outputFile: File?) {
        val validFile = outputFile?.takeIf { it.exists() && it.length() > 1024L }
        _state.update {
            it.copy(
                isRecording = false,
                elapsedMs = 0L,
                lastRecordedUriString = validFile?.let { file -> "file://${file.absolutePath}" },
                lastRecordedDisplayName = validFile?.name,
                errorMessage = if (validFile == null) "Screen recording was empty or interrupted." else null
            )
        }
    }

    internal fun onError(message: String) {
        _state.update {
            it.copy(
                isRecording = false,
                elapsedMs = 0L,
                errorMessage = message
            )
        }
    }
}

class ScreenRecorderForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L
    private var isActiveSession: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ScreenRecorderEngine.ACTION_START -> {
                if (isActiveSession) return START_NOT_STICKY
                ensureNotificationChannel()
                val notification = buildNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                val resultCode = intent.getIntExtra(ScreenRecorderEngine.EXTRA_RESULT_CODE, -1)
                val resultData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(ScreenRecorderEngine.EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(ScreenRecorderEngine.EXTRA_RESULT_DATA)
                }
                val recordMic = intent.getBooleanExtra(ScreenRecorderEngine.EXTRA_RECORD_MIC, false)
                if (resultCode != android.app.Activity.RESULT_OK || resultData == null) {
                    ScreenRecorderEngine.onError("Screen capture permission missing.")
                    stopSelf()
                    return START_NOT_STICKY
                }
                beginCapture(resultCode, resultData, recordMic)
            }
            ScreenRecorderEngine.ACTION_STOP -> {
                finishCapture(emitResult = true)
            }
        }
        return START_NOT_STICKY
    }

    private fun beginCapture(resultCode: Int, resultData: Intent, recordMic: Boolean) {
        runCatching {
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = mgr.getMediaProjection(resultCode, resultData)
                ?: throw IllegalStateException("Could not create MediaProjection.")
            mediaProjection = projection
            projection.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    if (isActiveSession) finishCapture(emitResult = true)
                }
            }, null)

            val metrics = resources.displayMetrics
            val width = (metrics.widthPixels.coerceIn(720, 1080) / 2) * 2
            val height = (metrics.heightPixels.coerceIn(1280, 1920) / 2) * 2
            val density = metrics.densityDpi

            val outDir = File(filesDir, "screen_recordings").apply { mkdirs() }
            val file = File(outDir, "screen_rec_${System.currentTimeMillis()}.mp4")
            outputFile = file

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            if (recordMic) {
                recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            }
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setOutputFile(file.absolutePath)
            recorder.setVideoSize(width, height)
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            recorder.setVideoEncodingBitRate(6_000_000)
            recorder.setVideoFrameRate(30)
            if (recordMic) {
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                recorder.setAudioEncodingBitRate(128_000)
                recorder.setAudioSamplingRate(44_100)
            }
            recorder.prepare()
            mediaRecorder = recorder

            virtualDisplay = projection.createVirtualDisplay(
                "CreateEditScreenRecorder",
                width,
                height,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                recorder.surface,
                null,
                null
            )
            recorder.start()
            isActiveSession = true
            startedAtMs = System.currentTimeMillis()
            ScreenRecorderEngine.onStarted()

            timerJob = scope.launch {
                while (isActive && isActiveSession) {
                    ScreenRecorderEngine.onTick(System.currentTimeMillis() - startedAtMs)
                    delay(250L)
                }
            }
        }.onFailure { err ->
            cleanupHardware()
            ScreenRecorderEngine.onError("Screen recording failed: ${err.message ?: "unsupported device"}")
            stopSelf()
        }
    }

    private fun finishCapture(emitResult: Boolean) {
        if (!isActiveSession) {
            stopSelf()
            return
        }
        isActiveSession = false
        timerJob?.cancel()
        timerJob = null
        val file = outputFile
        runCatching { mediaRecorder?.stop() }
        cleanupHardware()
        if (emitResult) {
            ScreenRecorderEngine.onFinished(file)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun cleanupHardware() {
        runCatching { mediaRecorder?.reset() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
    }

    override fun onDestroy() {
        if (isActiveSession) {
            finishCapture(emitResult = true)
        } else {
            cleanupHardware()
        }
        scope.cancel()
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Screen Recording",
                        NotificationManager.IMPORTANCE_LOW
                    )
                )
            }
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Recording screen")
            .setContentText("Tap Stop & Import in Create Edit when finished")
            .setOngoing(true)
            .build()
    }

    private companion object {
        const val CHANNEL_ID = "screen_recorder_channel"
        const val NOTIFICATION_ID = 4208
    }
}
