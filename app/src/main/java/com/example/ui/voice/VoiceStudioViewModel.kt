package com.example.ui.voice

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.media.VoiceMicRecorder
import com.example.media.VoiceStudioAudioEngine
import com.example.media.VoiceStudioAudioMath
import com.example.model.StudioMicModel
import com.example.model.StudioVoiceAnalysis
import com.example.model.VoiceBufferSnapshot
import com.example.model.VoiceDspSettings
import com.example.model.VoiceEqPreset
import com.example.model.VoiceExportFormat
import com.example.model.VoiceExportState
import com.example.model.VoiceRegionSelection
import com.example.model.VoiceSilenceConfig
import com.example.model.VoiceStudioTab
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.ArrayDeque
import java.util.Locale

data class VoiceStudioUiState(
    val trackTitle: String = "No Voice Loaded",
    val hasVoiceLoaded: Boolean = false,
    val sampleRate: Int = 44100,
    val durationMs: Long = 0L,
    val waveformPeaks: List<Float> = emptyList(),
    val splitMarkersFraction: List<Float> = emptyList(),
    val selectedRegion: VoiceRegionSelection? = null,
    val waveformZoom: Float = 1.0f,
    val isPlaying: Boolean = false,
    val isRecording: Boolean = false,
    val isLearningRoomNoise: Boolean = false,
    val liveMonitorEnabled: Boolean = false,
    val isHeadsetConnected: Boolean = false,
    val roomNoiseSummary: String? = null,
    val recordingElapsedMs: Long = 0L,
    val liveVuLevel: Float = 0f,
    val bgmTitle: String? = null,
    val bgmDurationMs: Long = 0L,
    val settings: VoiceDspSettings = VoiceDspSettings.studioVoiceoverDefault(),
    val silenceConfig: VoiceSilenceConfig = VoiceSilenceConfig(),
    val activeTab: VoiceStudioTab = VoiceStudioTab.PRO_VOICEOVER,
    val autoMasterOnStop: Boolean = true,
    val lastAutoAnalysis: StudioVoiceAnalysis? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val exportFormat: VoiceExportFormat = VoiceExportFormat.WAV_PCM,
    val exportState: VoiceExportState = VoiceExportState.Idle,
    val isBusy: Boolean = false,
    val statusBanner: String? = null
)

class VoiceStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val audioEngine = VoiceStudioAudioEngine(application)
    private val micRecorder = VoiceMicRecorder(44100)
    private val safeCoroutineHandler = CoroutineExceptionHandler { _, throwable ->
        _uiState.update {
            it.copy(
                isBusy = false,
                isPlaying = false,
                isRecording = false,
                statusBanner = throwable.localizedMessage ?: "Audio operation encountered an issue."
            )
        }
    }

    private var voiceSamples: FloatArray = FloatArray(0)
    private var bgmSamples: FloatArray? = null

    private val undoStack = ArrayDeque<VoiceBufferSnapshot>()
    private val redoStack = ArrayDeque<VoiceBufferSnapshot>()
    private val maxHistory = 16

    private val _uiState = MutableStateFlow(VoiceStudioUiState())
    val uiState: StateFlow<VoiceStudioUiState> = _uiState.asStateFlow()

    // Decoupled high-frequency playhead flow (0f..1f) so 60fps playhead scrub never recomposes DSP sliders
    private val _playheadFractionFlow = MutableStateFlow(0f)
    val playheadFractionFlow: StateFlow<Float> = _playheadFractionFlow.asStateFlow()

    private val _vuMeterFlow = MutableStateFlow(0f)
    val vuMeterFlow: StateFlow<Float> = _vuMeterFlow.asStateFlow()

    fun selectTab(tab: VoiceStudioTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun updateSettings(transform: (VoiceDspSettings) -> VoiceDspSettings) {
        _uiState.update { state ->
            val updated = transform(state.settings)
            audioEngine.updateLiveSettings(updated)
            state.copy(settings = updated)
        }
    }

    fun applyEqPreset(preset: VoiceEqPreset) {
        updateSettings { it.withPreset(preset) }
        showStatus("Applied \"${preset.displayName}\" voice preset")
    }

    fun selectMicModel(model: StudioMicModel) {
        updateSettings { it.withMicModel(model) }
        showStatus("Studio Mic switched to ${model.displayName}")
    }

    fun toggleAutoMasterOnStop(enabled: Boolean) {
        _uiState.update { it.copy(autoMasterOnStop = enabled) }
    }

    fun refreshHeadsetStatus() {
        val connected = VoiceMicRecorder.isHeadphoneOrExternalOutputConnected(getApplication())
        _uiState.update { state ->
            state.copy(
                isHeadsetConnected = connected,
                liveMonitorEnabled = if (connected) state.liveMonitorEnabled else false
            )
        }
    }

    fun toggleLiveMonitor(enabled: Boolean) {
        val connected = VoiceMicRecorder.isHeadphoneOrExternalOutputConnected(getApplication())
        if (enabled && !connected) {
            _uiState.update { it.copy(isHeadsetConnected = false, liveMonitorEnabled = false) }
            showStatus("Connect wired/Bluetooth headphones first to avoid mic feedback!")
            return
        }
        _uiState.update { it.copy(isHeadsetConnected = connected, liveMonitorEnabled = enabled) }
        showStatus(if (enabled) "Live Studio Monitor ON (Headphones)" else "Live Monitor OFF")
    }

    fun learnRoomNoise() {
        val state = _uiState.value
        if (state.isRecording || state.isLearningRoomNoise || state.isBusy) return
        stopPlayback()
        _uiState.update {
            it.copy(
                isLearningRoomNoise = true,
                statusBanner = "Listening for 2s of silent room noise… Stay quiet!"
            )
        }
        viewModelScope.launch(safeCoroutineHandler) {
            val captureResult = micRecorder.captureRoomNoiseSample(durationMs = 2000L) { level ->
                _vuMeterFlow.value = level
            }
            _vuMeterFlow.value = 0f
            captureResult
                .onSuccess { (samples, sr) ->
                    val profile = withContext(Dispatchers.Default) {
                        VoiceStudioAudioMath.analyzeRoomNoisePrint(samples, sr)
                    }
                    _uiState.update { cur ->
                        val nextSettings = cur.settings.copy(
                            learnedNoiseFloorDb = profile.measuredFloorDb,
                            roomNoiseLearned = true,
                            noiseGateThresholdDb = profile.recommendedGateThresholdDb,
                            noiseReductionAmount = maxOf(cur.settings.noiseReductionAmount, profile.recommendedNoiseReduction),
                            lowHumCutEnabled = cur.settings.lowHumCutEnabled || profile.lowHumCutRecommended
                        )
                        audioEngine.updateLiveSettings(nextSettings)
                        cur.copy(
                            isLearningRoomNoise = false,
                            settings = nextSettings,
                            roomNoiseSummary = profile.summary,
                            statusBanner = "Room Noise Learned • ${profile.summary}"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLearningRoomNoise = false,
                            statusBanner = err.localizedMessage ?: "Unable to capture 2s room noise."
                        )
                    }
                }
        }
    }

    fun runAutoAdjustStudioMic() {
        val current = _uiState.value
        val targetModel = if (current.settings.studioMicModel == StudioMicModel.RAW_PHONE_MIC) {
            StudioMicModel.NEUMANN_U87
        } else current.settings.studioMicModel

        if (voiceSamples.isEmpty()) {
            val tuned = current.settings.withMicModel(targetModel)
            audioEngine.updateLiveSettings(tuned)
            _uiState.update {
                it.copy(
                    settings = tuned,
                    statusBanner = "${targetModel.displayName} Auto-Adjust armed — record or upload voice"
                )
            }
            return
        }

        viewModelScope.launch(Dispatchers.Default + safeCoroutineHandler) {
            val (calibrated, analysis) = VoiceStudioAudioMath.analyzeAndAutoAdjustVoice(
                samples = voiceSamples,
                sampleRate = current.sampleRate,
                baseModel = targetModel,
                currentSettings = current.settings
            )
            audioEngine.updateLiveSettings(calibrated)
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        settings = calibrated,
                        lastAutoAnalysis = analysis,
                        statusBanner = "Auto-Adjusted (${targetModel.displayName}): ${analysis.summary}"
                    )
                }
            }
        }
    }

    fun toggleBypassCompare() {
        updateSettings { it.copy(bypassOriginal = !it.bypassOriginal) }
    }

    fun setZoom(zoom: Float) {
        _uiState.update { it.copy(waveformZoom = zoom.coerceIn(1f, 12f)) }
    }

    fun setRegionSelection(selection: VoiceRegionSelection?) {
        _uiState.update { it.copy(selectedRegion = selection) }
    }

    fun updateSilenceConfig(transform: (VoiceSilenceConfig) -> VoiceSilenceConfig) {
        _uiState.update { it.copy(silenceConfig = transform(it.silenceConfig)) }
    }

    fun setExportFormat(format: VoiceExportFormat) {
        _uiState.update { it.copy(exportFormat = format) }
    }

    fun resetExportState() {
        _uiState.update { it.copy(exportState = VoiceExportState.Idle) }
    }

    fun seekToFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _playheadFractionFlow.value = clamped
        audioEngine.seekToFraction(clamped, voiceSamples.size)
    }

    fun importVoiceUri(uri: Uri) {
        stopPlayback()
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isBusy = true, statusBanner = "Decoding studio audio track...") }
            val title = resolveFileName(uri) ?: "Imported Voice"
            val decoded = audioEngine.decodeAudioUriToMonoPcm(uri, 44100)
            if (decoded == null || decoded.first.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusBanner = "Could not decode audio file. Supported formats: MP3, WAV, M4A, OGG."
                    )
                }
                return@launch
            }
            val (samples, sr) = decoded
            undoStack.clear()
            redoStack.clear()
            applyVoiceBuffer(samples, sr, title, emptyList(), recordUndo = false)
            _playheadFractionFlow.value = 0f
            _uiState.update { it.copy(isBusy = false, statusBanner = "Loaded \"$title\"") }
        }
    }

    fun importBgmUri(uri: Uri) {
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isBusy = true, statusBanner = "Loading BGM / SFX track...") }
            val title = resolveFileName(uri) ?: "Background Music"
            val decoded = audioEngine.decodeAudioUriToMonoPcm(uri, _uiState.value.sampleRate)
            if (decoded == null || decoded.first.isEmpty()) {
                _uiState.update { it.copy(isBusy = false, statusBanner = "Failed to decode BGM track.") }
                return@launch
            }
            bgmSamples = decoded.first
            val bgmDurMs = (decoded.first.size * 1000L) / decoded.second.coerceAtLeast(1)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    bgmTitle = title,
                    bgmDurationMs = bgmDurMs,
                    statusBanner = "BGM \"$title\" attached (${if (it.settings.autoDuckingEnabled) "Auto-Ducking ON" else "Ready"})"
                )
            }
        }
    }

    fun clearBgmTrack() {
        bgmSamples = null
        _uiState.update { it.copy(bgmTitle = null, bgmDurationMs = 0L, statusBanner = "BGM track removed") }
    }

    fun startMicRecording() {
        stopPlayback()
        val settings = _uiState.value.settings
        _uiState.update {
            it.copy(
                isRecording = true,
                recordingElapsedMs = 0L,
                statusBanner = if (settings.studioMicActive) {
                    "Recording with ${settings.studioMicModel.displayName} Studio Chain..."
                } else {
                    "Recording microphone..."
                }
            )
        }
        refreshHeadsetStatus()
        micRecorder.startRecording(
            scope = viewModelScope,
            onMeterUpdate = { rms, elapsed ->
                _vuMeterFlow.value = rms
                _uiState.update { it.copy(recordingElapsedMs = elapsed, liveVuLevel = rms) }
            },
            onError = { err ->
                _uiState.update { it.copy(isRecording = false, statusBanner = err) }
            },
            hardwareNoiseSuppressor = settings.hardwareNoiseSuppression,
            studioUnprocessedPreferred = settings.studioMicActive,
            liveMonitorEnabledProvider = {
                _uiState.value.liveMonitorEnabled && VoiceMicRecorder.isHeadphoneOrExternalOutputConnected(getApplication())
            },
            liveMonitorSettingsProvider = { _uiState.value.settings }
        )
    }

    fun stopMicRecording() {
        if (!_uiState.value.isRecording) return
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isRecording = false, isBusy = true, statusBanner = "Analyzing & mastering studio voiceover...") }
            val (samples, sr) = micRecorder.stopAndCollectSamples()
            _vuMeterFlow.value = 0f
            if (samples.isEmpty()) {
                _uiState.update { it.copy(isBusy = false, statusBanner = "Recording was too short.") }
                return@launch
            }
            pushUndoSnapshot("Before Recording")
            val stateBefore = _uiState.value
            val title = if (stateBefore.settings.studioMicActive) {
                "Studio Voiceover (${stateBefore.settings.studioMicModel.displayName})"
            } else {
                "Mic Recording"
            }
            applyVoiceBuffer(samples, sr, title, emptyList(), recordUndo = false)
            _playheadFractionFlow.value = 0f

            if (stateBefore.autoMasterOnStop && stateBefore.settings.studioMicModel != StudioMicModel.RAW_PHONE_MIC) {
                val (calibrated, analysis) = withContext(Dispatchers.Default) {
                    VoiceStudioAudioMath.analyzeAndAutoAdjustVoice(
                        samples = samples,
                        sampleRate = sr,
                        baseModel = stateBefore.settings.studioMicModel,
                        currentSettings = stateBefore.settings
                    )
                }
                audioEngine.updateLiveSettings(calibrated)
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        settings = calibrated,
                        lastAutoAnalysis = analysis,
                        statusBanner = "Studio Master Ready • ${analysis.summary}"
                    )
                }
            } else {
                audioEngine.updateLiveSettings(stateBefore.settings)
                _uiState.update { it.copy(isBusy = false, statusBanner = "Voice recording saved") }
            }
        }
    }

    fun renderAndSendToVideoTimeline(onSend: (uriString: String, title: String) -> Unit) {
        if (voiceSamples.isEmpty()) {
            showStatus("Record or upload a voiceover first.")
            return
        }
        stopPlayback()
        val state = _uiState.value
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isBusy = true, statusBanner = "Mastering & sending voiceover to timeline...") }
            val result = audioEngine.exportMasterAudio(
                voiceSamples = voiceSamples,
                bgmSamples = bgmSamples,
                sampleRate = state.sampleRate,
                settings = state.settings,
                format = VoiceExportFormat.WAV_PCM,
                title = state.trackTitle.ifBlank { "Studio_Voiceover" },
                onProgress = { _, _ -> }
            )
            result.fold(
                onSuccess = { exported ->
                    _uiState.update { it.copy(isBusy = false, statusBanner = "Sent ${exported.fileName} to timeline") }
                    onSend(exported.fileUriString, exported.fileName)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusBanner = err.localizedMessage ?: "Failed to render studio voiceover."
                        )
                    }
                }
            )
        }
    }

    fun togglePlayPause() {
        if (_uiState.value.isPlaying) {
            stopPlayback()
        } else {
            if (voiceSamples.isEmpty()) {
                showStatus("Upload an audio file or record your voice first.")
                return
            }
            val startFrac = if (_playheadFractionFlow.value >= 0.99f) 0f else _playheadFractionFlow.value
            audioEngine.updateLiveSettings(_uiState.value.settings)
            _uiState.update { it.copy(isPlaying = true) }
            audioEngine.startRealTimePreview(
                scope = viewModelScope,
                voiceSamples = voiceSamples,
                bgmSamples = bgmSamples,
                sampleRate = _uiState.value.sampleRate,
                startFraction = startFrac,
                onPositionUpdate = { frac, vu ->
                    _playheadFractionFlow.value = frac
                    _vuMeterFlow.value = vu
                },
                onCompleted = {
                    _vuMeterFlow.value = 0f
                    _uiState.update { it.copy(isPlaying = false) }
                }
            )
        }
    }

    fun stopPlayback() {
        audioEngine.stopPlayback()
        _vuMeterFlow.value = 0f
        _uiState.update { it.copy(isPlaying = false) }
    }

    fun trimToSelectedRegion() {
        val region = _uiState.value.selectedRegion ?: run {
            showStatus("Drag across the waveform first to select a region to keep.")
            return
        }
        if (!region.isValid || voiceSamples.isEmpty()) return
        stopPlayback()
        viewModelScope.launch(Dispatchers.Default + safeCoroutineHandler) {
            val trimmed = VoiceStudioAudioMath.trimRegion(voiceSamples, region.minFraction, region.maxFraction)
            withContext(Dispatchers.Main) {
                if (trimmed.isEmpty()) {
                    showStatus("Selected region is too short to trim.")
                    return@withContext
                }
                pushUndoSnapshot("Trim Region")
                applyVoiceBuffer(trimmed, _uiState.value.sampleRate, _uiState.value.trackTitle, emptyList(), recordUndo = false)
                _playheadFractionFlow.value = 0f
                _uiState.update { it.copy(selectedRegion = null, statusBanner = "Trimmed to selected region") }
            }
        }
    }

    fun deleteSelectedRegion(label: String = "Deleted region") {
        val region = _uiState.value.selectedRegion ?: run {
            showStatus("Highlight a region on the waveform to cut or delete.")
            return
        }
        if (!region.isValid || voiceSamples.isEmpty()) return
        stopPlayback()
        viewModelScope.launch(Dispatchers.Default + safeCoroutineHandler) {
            val remaining = VoiceStudioAudioMath.deleteRegion(voiceSamples, region.minFraction, region.maxFraction)
            withContext(Dispatchers.Main) {
                if (remaining.isEmpty()) {
                    showStatus("Cannot delete the entire clip.")
                    return@withContext
                }
                pushUndoSnapshot(label)
                applyVoiceBuffer(remaining, _uiState.value.sampleRate, _uiState.value.trackTitle, emptyList(), recordUndo = false)
                _playheadFractionFlow.value = region.minFraction.coerceIn(0f, 1f)
                _uiState.update { it.copy(selectedRegion = null, statusBanner = label) }
            }
        }
    }

    fun splitAtPlayhead() {
        if (voiceSamples.isEmpty()) return
        val frac = _playheadFractionFlow.value.coerceIn(0.02f, 0.98f)
        pushUndoSnapshot("Split Marker")
        val updatedMarkers = (_uiState.value.splitMarkersFraction + frac).distinct().sorted()
        _uiState.update {
            it.copy(
                splitMarkersFraction = updatedMarkers,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusBanner = "Split marker added"
            )
        }
    }

    fun autoRemoveSilence() {
        if (voiceSamples.isEmpty()) {
            showStatus("Load or record voice audio first.")
            return
        }
        stopPlayback()
        val cfg = _uiState.value.silenceConfig
        val sr = _uiState.value.sampleRate
        viewModelScope.launch(Dispatchers.Default + safeCoroutineHandler) {
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(isBusy = true, statusBanner = "Scanning dead air & pauses...") }
            }
            val (cleaned, removedCount) = VoiceStudioAudioMath.autoRemoveSilence(voiceSamples, sr, cfg)
            withContext(Dispatchers.Main) {
                if (removedCount == 0) {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusBanner = "No silent pauses found."
                        )
                    }
                    return@withContext
                }
                pushUndoSnapshot("Auto-Remove Silence")
                applyVoiceBuffer(cleaned, sr, _uiState.value.trackTitle, emptyList(), recordUndo = false)
                _playheadFractionFlow.value = 0f
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        selectedRegion = null,
                        statusBanner = "Silent pauses removed"
                    )
                }
            }
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        stopPlayback()
        val current = VoiceBufferSnapshot(
            samples = voiceSamples.copyOf(),
            sampleRate = _uiState.value.sampleRate,
            splitMarkersFraction = _uiState.value.splitMarkersFraction,
            actionLabel = "Redo"
        )
        redoStack.push(current)
        val prev = undoStack.pop()
        applyVoiceBuffer(prev.samples, prev.sampleRate, _uiState.value.trackTitle, prev.splitMarkersFraction, recordUndo = false)
        _uiState.update { it.copy(statusBanner = "Undid ${prev.actionLabel}") }
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        stopPlayback()
        val current = VoiceBufferSnapshot(
            samples = voiceSamples.copyOf(),
            sampleRate = _uiState.value.sampleRate,
            splitMarkersFraction = _uiState.value.splitMarkersFraction,
            actionLabel = "Undo"
        )
        undoStack.push(current)
        val next = redoStack.pop()
        applyVoiceBuffer(next.samples, next.sampleRate, _uiState.value.trackTitle, next.splitMarkersFraction, recordUndo = false)
        _uiState.update { it.copy(statusBanner = "Redid edit") }
    }

    fun startMasterExport() {
        if (voiceSamples.isEmpty()) {
            showStatus("Load or record voice audio before exporting.")
            return
        }
        stopPlayback()
        val state = _uiState.value
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(exportState = VoiceExportState.Exporting(1, "Preparing studio render...")) }
            val result = audioEngine.exportMasterAudio(
                voiceSamples = voiceSamples,
                bgmSamples = bgmSamples,
                sampleRate = state.sampleRate,
                settings = state.settings,
                format = state.exportFormat,
                title = state.trackTitle,
                onProgress = { pct, stage ->
                    _uiState.update { it.copy(exportState = VoiceExportState.Exporting(pct, stage)) }
                }
            )
            result.fold(
                onSuccess = { exported ->
                    _uiState.update {
                        it.copy(
                            exportState = VoiceExportState.Success(
                                fileUriString = exported.fileUriString,
                                shareUriString = exported.shareUriString,
                                fileName = exported.fileName,
                                sizeBytes = exported.sizeBytes
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            exportState = VoiceExportState.Error(
                                err.localizedMessage ?: "Audio export failed."
                            )
                        )
                    }
                }
            )
        }
    }

    private fun pushUndoSnapshot(actionLabel: String) {
        if (voiceSamples.isEmpty()) return
        undoStack.push(
            VoiceBufferSnapshot(
                samples = voiceSamples.copyOf(),
                sampleRate = _uiState.value.sampleRate,
                splitMarkersFraction = _uiState.value.splitMarkersFraction,
                actionLabel = actionLabel
            )
        )
        while (undoStack.size > maxHistory) {
            undoStack.removeLast()
        }
        redoStack.clear()
    }

    private fun applyVoiceBuffer(
        samples: FloatArray,
        sampleRate: Int,
        title: String,
        splitMarkers: List<Float>,
        recordUndo: Boolean
    ) {
        if (recordUndo) pushUndoSnapshot("Edit")
        voiceSamples = samples
        val peaks = VoiceStudioAudioMath.computeWaveformPeaks(samples, 220)
        val durMs = if (sampleRate > 0) (samples.size * 1000L) / sampleRate else 0L
        _uiState.update {
            it.copy(
                trackTitle = title,
                hasVoiceLoaded = samples.isNotEmpty(),
                sampleRate = sampleRate,
                durationMs = durMs,
                waveformPeaks = peaks,
                splitMarkersFraction = splitMarkers,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    private fun showStatus(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
    }

    private fun resolveFileName(uri: Uri): String? {
        return runCatching {
            getApplication<Application>().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stopPlayback()
        micRecorder.stopAndDiscard()
    }
}
