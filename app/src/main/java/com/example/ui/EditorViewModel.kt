package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.DefaultVideoFrameProcessor
import androidx.media3.effect.MultipleInputVideoGraph
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.CompositionPlayer
import com.example.data.LocalPreferencesStore
import com.example.data.ProjectRepository
import com.example.data.RaistarDatabase
import com.example.media.AiSubjectMatteService
import com.example.media.AudioExtractorEngine
import com.example.media.AudioVolumeEnvelope
import com.example.media.AudioWaveformExtractor
import com.example.media.AudioWaveformMath
import com.example.media.AutoCaptionsAndLyricsEngine
import com.example.media.BeatDetectorEngine
import com.example.media.ChromaKeyMath
import com.example.media.CubeLutParser
import com.example.media.LiveTransform3DStore
import com.example.media.LocalMediaFactory
import com.example.media.Obj3DMeshEngine
import com.example.media.OfflineAudioSynthesizer
import com.example.media.SafeSdrGlObjectsProvider
import com.example.media.StabilizationTrajectoryMath
import com.example.media.StarterTemplateBuilder
import com.example.media.StickerOverlayEngine
import com.example.media.TextOverlayEngine
import com.example.media.TextToSpeechSynthesizer
import com.example.media.TimelineScaleMath
import com.example.media.Transform3DEngine
import com.example.media.TransformKeyframeEngine
import com.example.media.VideoExportManager
import com.example.media.VideoFrameColorSampler
import com.example.media.VideoStabilizationAnalyzer
import com.example.media.VoiceMicRecorder
import com.example.media.VoiceStudioAudioMath
import com.example.media.ClipMaskAndCropMath
import com.example.ui.components.GizmoAxis
import com.example.model.AspectRatioOption
import com.example.model.Assistants3DState
import com.example.model.AudioAutomationTarget
import com.example.model.AudioTrackItem
import com.example.model.BeatMarker
import com.example.model.BgRemovalConfig
import com.example.model.BgRemovalMode
import com.example.model.CameraTrackingConfig
import com.example.model.CameraTrackingTarget
import com.example.model.CanvasBackgroundMode
import com.example.model.ChromaKeyColor
import com.example.model.ChromaKeyConfig
import com.example.model.ClipAnimationConfig
import com.example.model.ClipAudioCleanupConfig
import com.example.model.ClipCropTransformConfig
import com.example.model.ClipMaskConfig
import com.example.model.ClipSegment
import com.example.model.ClipStyleConfig
import com.example.model.ClipVoiceFxConfig
import com.example.model.ColorFilterPreset
import com.example.model.ColorGradeKeyframe
import com.example.model.ColorGradingConfig
import com.example.model.ColorLutPreset
import com.example.model.CropAspectPreset
import com.example.model.DrawBrushStyle
import com.example.model.DrawingStroke
import com.example.model.EditorTool
import com.example.model.StudioMicModel
import com.example.model.VoiceDspSettings
import com.example.model.GizmoMode
import com.example.model.KeyframeEasingGraph
import com.example.model.MaskKeyframe
import com.example.model.MaskShape
import com.example.model.MotionBlurConfig
import com.example.model.BuiltIn3DProp
import com.example.model.Material3DStyle
import com.example.model.NullObjectLayer
import com.example.model.Obj3DLayerItem
import com.example.model.OverlayBlendMode
import com.example.model.ExportConfig
import com.example.model.ExportState
import com.example.model.OverlayClipSegment
import com.example.model.PreviewQualityMode
import com.example.model.ProjectSaveStatus
import com.example.model.QualityEnhanceConfig
import com.example.model.QualityEnhancePreset
import com.example.model.RelightConfig
import com.example.model.RetouchConfig
import com.example.model.SpeedCurveConfig
import com.example.model.StabilizationConfig
import com.example.model.StabilizationPreset
import com.example.model.VideoInpaintConfig
import com.example.model.StarterProjectTemplate
import com.example.model.StickerOverlayItem
import com.example.model.StickerPreset
import com.example.model.StudioProject
import com.example.model.AeKineticAnimator
import com.example.model.AeTextPreset
import com.example.model.SocialSafeZonePlatform
import com.example.model.TextAnimationPreset
import com.example.model.TextBubblePreset
import com.example.model.TextDepthLayer
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import com.example.model.Transform3DConfig
import com.example.model.TransformKeyframe
import com.example.model.TransitionConfig
import com.example.model.TransitionEasing
import com.example.model.TransitionPreset
import com.example.model.TtsVoiceStyle
import com.example.model.VideoEffectClip
import com.example.model.VideoEffectType
import com.example.model.VisualEffectPreset
import com.example.model.VoiceEffectPreset
import com.example.ui.history.EditHistoryManager
import com.example.ui.history.EditOperationCategory
import com.example.ui.history.HistoryEntrySummary
import com.example.ui.history.HistoryMeta
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

enum class StudioDestination {
    HOME_HUB,
    EDITOR,
    VOICE_STUDIO
}

data class EditorUiState(
    val destination: StudioDestination = StudioDestination.HOME_HUB,
    val previousDestination: StudioDestination = StudioDestination.HOME_HUB,
    val project: StudioProject = StudioProject(),
    val defaultExportConfig: ExportConfig = ExportConfig(),
    val selectedClipId: String? = null,
    val selectedOverlayId: String? = null,
    val selectedTextOverlayId: String? = null,
    val selectedEffectClipId: String? = null,
    val selectedStickerId: String? = null,
    val selectedModel3DId: String? = null,
    val isChromaEyedropperActive: Boolean = false,
    val eyedropperFrameBitmap: Bitmap? = null,
    val activeTool: EditorTool? = null,
    val isPlaying: Boolean = false,
    val usingFallbackPlayer: Boolean = false,
    val playheadMs: Long = 0L,
    val isFullscreenPreview: Boolean = false,
    val showExportSheet: Boolean = false,
    val showProjectsSheet: Boolean = false,
    val showTemplatesSheet: Boolean = false,
    val showTitleSlateDialog: Boolean = false,
    val showHistorySheet: Boolean = false,
    val effectSearchQuery: String = "",
    val effectCategory: String = "All",
    val transitionCategory: String = "All",
    val selectedTransitionAfterClipId: String? = null,
    val audioAutomationTarget: AudioAutomationTarget = AudioAutomationTarget.BGM,
    val selectedExtraAudioTrackId: String? = null,
    val audioSearchQuery: String = "",
    val projectSearchQuery: String = "",
    val audioLibrary: List<AudioTrackItem> = emptyList(),
    val previewingAudioId: String? = null,
    val previewQuality: PreviewQualityMode = PreviewQualityMode.AUTO,
    val bypassAllEffects: Boolean = false,
    val showFpsHud: Boolean = false,
    val showRgbHistogram: Boolean = false,
    val colorCompareHold: Boolean = false,
    val colorSplitWipePos: Float? = null,
    val timelineZoomDpPerSec: Float = 52f,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val undoCount: Int = 0,
    val redoCount: Int = 0,
    val nextUndoLabel: String? = null,
    val nextRedoLabel: String? = null,
    val undoEntries: List<HistoryEntrySummary> = emptyList(),
    val redoEntries: List<HistoryEntrySummary> = emptyList(),
    val isImportingMedia: Boolean = false,
    val isLoadingTemplate: Boolean = false,
    val liveTrendingTemplates: List<StarterProjectTemplate> = emptyList(),
    val isRefreshingTrendingTemplates: Boolean = false,
    val liveTrendingError: String? = null,
    val autoTrendingSyncEnabled: Boolean = true,
    val lastTrendingSyncTimeMs: Long = 0L,
    val trendingTopicsBanner: List<String> = emptyList(),
    val stabilizingClipId: String? = null,
    val stabilizationProgress: Float = 0f,
    val saveStatus: ProjectSaveStatus = ProjectSaveStatus.SAVED,
    val isProjectsLoading: Boolean = true,
    val copiedClip: ClipSegment? = null,
    val drawBrushStyle: DrawBrushStyle = DrawBrushStyle.PEN,
    val drawColorHex: Long = 0xFF00E5FFL,
    val drawStrokeWidthDp: Float = 4f,
    val isRecordingVoiceover: Boolean = false,
    val isLearningRoomNoise: Boolean = false,
    val voiceoverLiveMonitorEnabled: Boolean = false,
    val isHeadsetConnectedForMonitor: Boolean = false,
    val voiceoverDurationMs: Long = 0L,
    val voiceoverMicLevel: Float = 0f,
    val voiceoverStudioSettings: VoiceDspSettings = VoiceDspSettings.studioVoiceoverDefault(),
    val voiceoverAutoMaster: Boolean = true,
    val voiceoverLastRawWavPath: String? = null,
    val voiceoverLastTrackId: String? = null,
    val voiceoverAnalysisSummary: String? = null,
    val voiceoverRawCompareActive: Boolean = false,
    val isProcessingVoiceoverMaster: Boolean = false,
    val isSynthesizingTts: Boolean = false,
    val assistants3D: Assistants3DState = Assistants3DState(),
    val transform3DTargetIsText: Boolean = false,
    val isReversingClip: Boolean = false,
    val reverseProgressPercent: Int? = null,
    val autoReframeProgress: Int? = null,
    val objectTrackProgress: Int? = null,
    val selectedAdjustmentLayerId: String? = null,
    val showTeleprompterCamera: Boolean = false,
    val showCloudSyncSheet: Boolean = false,
    val cloudSyncInitialTab: Int = 0,
    val deviceHardwareProfile: com.example.media.DeviceHardwareProfile? = null,
    val isSpeechListening: Boolean = false,
    val speechPartialText: String = "",
    val speechLanguage: com.example.model.SpeechCaptionLanguage = com.example.model.SpeechCaptionLanguage.HINGLISH,
    val isTranscribingVideo: Boolean = false,
    val captionProgressLabel: String? = null,
    val isTranslatingCaptions: Boolean = false,
    val showAiStudio: Boolean = false,
    val aiStudioInitialTabIndex: Int = 0,
    val showImageToVideoSheet: Boolean = false,
    val showAiAssistant: Boolean = false,
    val showCacheManager: Boolean = false,
    val showCoverEditorDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showStockMediaDialog: Boolean = false,
    val showOnboardingDialog: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val autoSaveEnabled: Boolean = true,
    val exportHistory: List<com.example.data.ExportHistoryEntry> = emptyList(),
    val timelineMarkersMs: List<Long> = emptyList(),
    val isTextTrackLocked: Boolean = false,
    val isTextTrackHidden: Boolean = false,
    val magneticSnapEnabled: Boolean = true,
    val isGeneratingProxy: Boolean = false,
    val showProCreatorSuite: Boolean = false,
    val proCreatorSuiteInitialTab: Int = 0,
    val isRunningAiDirector: Boolean = false,
    val lastDirectorBlueprintSummary: String? = null,
    val isRunningBeatSync: Boolean = false,
    val beatSyncSensitivity: Float = 0.65f,
    val beatSyncAutoTransitions: Boolean = true,
    val estimatedBpm: Int? = null,
    val lastBeatSyncSummary: String? = null,
    val isProcessingProjectBundle: Boolean = false,
    val pinnedToolIds: List<String> = LocalPreferencesStore.DEFAULT_PINNED_TOOL_IDS,
    val recentToolIds: List<String> = emptyList(),
    val editingCompoundGroupId: String? = null,
    val isAnalyzingSilence: Boolean = false,
    val silenceCutSummary: String? = null,
    val cleanCaptionFillers: Boolean = true,
    val trimMode: com.example.model.TrimMode = com.example.model.TrimMode.TRIM,
    val loudnessAnalysisSummary: String? = null,
    val voiceCloneProfile: com.example.media.VoiceTimbreCloneProfile? = null,
    val statusMessage: String? = null
) {
    val selectedClip: ClipSegment?
        get() = project.clips.find { it.id == selectedClipId } ?: project.clips.firstOrNull()

    val selectedOverlay: OverlayClipSegment?
        get() = project.overlayClips.find { it.id == selectedOverlayId }
            ?: project.overlayClips.lastOrNull()

    val selectedTextOverlay: TextOverlayItem?
        get() = project.textOverlays.find { it.id == selectedTextOverlayId }
            ?: project.textOverlays.lastOrNull()

    val selectedEffectClip: VideoEffectClip?
        get() = project.effectClips.find { it.id == selectedEffectClipId }
            ?: project.effectClips.lastOrNull()

    val selectedSticker: StickerOverlayItem?
        get() = project.stickerOverlays.find { it.id == selectedStickerId }
            ?: project.stickerOverlays.lastOrNull()

    val selectedModel3D: Obj3DLayerItem?
        get() = project.models3D.find { it.id == selectedModel3DId }
            ?: project.models3D.lastOrNull()

    val activeTransitionAfterClipId: String?
        get() {
            if (project.clips.size < 2) return null
            val validIds = project.clips.dropLast(1).map { it.id }
            return selectedTransitionAfterClipId?.takeIf { it in validIds }
                ?: selectedClipId?.takeIf { it in validIds }
                ?: validIds.firstOrNull()
        }

    val selectedExtraAudioTrack: com.example.model.AdditionalAudioTrack?
        get() = project.extraAudioTracks.find { it.id == selectedExtraAudioTrackId }
            ?: project.extraAudioTracks.firstOrNull()

    val totalDurationMs: Long
        get() = project.totalDurationMs
}

@UnstableApi
@androidx.annotation.OptIn(ExperimentalApi::class)
class EditorViewModel(
    application: Application,
    private val repository: ProjectRepository,
    private val preferencesStore: LocalPreferencesStore
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val exportManager = VideoExportManager(appContext)

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    // Decoupled 60fps high-frequency playhead flow to avoid full-tree recompositions during playback
    private val _playheadMsFlow = MutableStateFlow(0L)
    val playheadMsFlow: StateFlow<Long> = _playheadMsFlow.asStateFlow()

    private val _savedProjects = MutableStateFlow<List<StudioProject>>(emptyList())
    val savedProjects: StateFlow<List<StudioProject>> = _savedProjects.asStateFlow()

    val exportState: StateFlow<ExportState> = exportManager.exportState

    private val editHistory = EditHistoryManager(maxStackSize = 50)
    private var stabilizationJob: Job? = null
    private var projectsObserverJob: Job? = null
    private var compositionRebuildJob: Job? = null
    private var lastPlayerSeekRealtimeMs: Long = 0L

    private var activeRepository: ProjectRepository = repository
    private var dbRecoveryAttempted: Boolean = false

    private val safeCoroutineHandler = CoroutineExceptionHandler { _, _ ->
        _uiState.update {
            it.copy(
                isImportingMedia = false,
                isLoadingTemplate = false,
                isSynthesizingTts = false,
                isProjectsLoading = false
            )
        }
    }

    private var _compositionPlayer: CompositionPlayer? = null
    private var _fallbackExoPlayer: ExoPlayer? = null
    private var pendingAutoPlayAfterRebuild: Boolean = false
    private var compositionClipStartOffsets: List<Long> = emptyList()
    @Volatile
    private var compositionRenderedFirstFrame: Boolean = false
    private var firstFrameWatchdogJob: Job? = null
    private var forceFallbackForSession: Boolean = false

    val compositionPlayer: Player?
        get() = activePreviewPlayer

    val activePreviewPlayer: Player?
        get() = if (_uiState.value.usingFallbackPlayer) {
            getOrCreateFallbackExoPlayer()
        } else {
            getOrCreateCompositionPlayer() ?: getOrCreateFallbackExoPlayer()
        }

    private fun getOrCreateFallbackExoPlayer(): ExoPlayer? {
        val existing = _fallbackExoPlayer
        if (existing != null) return existing
        val created = runCatching {
            val renderersFactory = androidx.media3.exoplayer.DefaultRenderersFactory(appContext)
                .setEnableDecoderFallback(true)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build()
            ExoPlayer.Builder(appContext, renderersFactory)
                .setAudioAttributes(audioAttrs, true)
                .build()
        }.getOrNull() ?: return null

        return created.apply {
            repeatMode = Player.REPEAT_MODE_OFF
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (!_uiState.value.usingFallbackPlayer) return
                    val syncedPos = _playheadMsFlow.value
                    _uiState.update {
                        if (!isPlaying) it.copy(isPlaying = false, playheadMs = syncedPos)
                        else it.copy(isPlaying = true)
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (!_uiState.value.usingFallbackPlayer) return
                    if (playbackState == Player.STATE_ENDED) {
                        runCatching {
                            seekTo(0, 0L)
                            pause()
                        }
                        _playheadMsFlow.value = 0L
                        _uiState.update { it.copy(isPlaying = false, playheadMs = 0L) }
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (!_uiState.value.usingFallbackPlayer) return
                    _uiState.update { it.copy(isPlaying = false) }
                    showMessage("Playback error: ${error.localizedMessage ?: "Unsupported clip format"}")
                }
            })
        }.also { _fallbackExoPlayer = it }
    }

    private fun activateFallbackExoPlayer(
        project: StudioProject,
        targetPlayheadMs: Long,
        autoPlay: Boolean
    ) {
        if (project.clips.isEmpty()) return
        runCatching { _compositionPlayer?.pause() }
        val exo = getOrCreateFallbackExoPlayer() ?: run {
            _uiState.update { it.copy(isPlaying = false) }
            showMessage("Video preview player is unavailable on this device.")
            return
        }
        val mediaItems = mutableListOf<MediaItem>()
        val offsets = mutableListOf<Long>()
        var cursor = 0L
        project.clips.forEach { clip ->
            offsets.add(cursor)
            val uriStr = clip.playbackUriString
            val builder = MediaItem.Builder().setUri(Uri.parse(uriStr))
            if (clip.isImage) {
                builder.setImageDurationMs(clip.editedDurationMs.coerceAtLeast(500L))
            } else {
                val safeStart = clip.trimStartMs.coerceAtLeast(0L)
                val safeEnd = clip.trimEndMs.coerceAtLeast(safeStart + 300L)
                val isTrimmed = safeStart > 20L || (clip.sourceDurationMs > 300L && safeEnd < clip.sourceDurationMs - 80L)
                if (isTrimmed) {
                    builder.setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(safeStart)
                            .setEndPositionMs(safeEnd)
                            .build()
                    )
                }
            }
            mediaItems.add(builder.build())
            cursor += clip.editedDurationMs.coerceAtLeast(1L)
        }
        compositionClipStartOffsets = offsets
        var targetIndex = 0
        var targetLocalMs = 0L
        val clamped = targetPlayheadMs.coerceIn(0L, project.totalDurationMs.coerceAtLeast(0L))
        for (i in offsets.indices) {
            val start = offsets[i]
            val end = if (i + 1 < offsets.size) offsets[i + 1] else Long.MAX_VALUE
            if (clamped in start until end) {
                targetIndex = i
                targetLocalMs = (clamped - start).coerceAtLeast(0L)
                break
            }
        }
        _uiState.update { it.copy(usingFallbackPlayer = true) }
        runCatching {
            exo.setMediaItems(mediaItems, targetIndex, targetLocalMs)
            val selClip = project.clips.getOrNull(targetIndex)
            exo.volume = if (selClip?.isMuted == true) 0f else (selClip?.volume ?: 1f).coerceIn(0f, 1f)
            exo.prepare()
            exo.playWhenReady = autoPlay
        }.onFailure { err ->
            _uiState.update { it.copy(isPlaying = false) }
            showMessage("Could not play video: ${err.localizedMessage ?: "Unsupported format"}")
        }
    }

    private fun getOrCreateCompositionPlayer(): CompositionPlayer? {
        val existing = _compositionPlayer
        if (existing != null) return existing

        val created = runCatching {
            val videoFrameProcessorFactory = DefaultVideoFrameProcessor.Factory.Builder()
                .setGlObjectsProvider(SafeSdrGlObjectsProvider())
                .build()
            val videoGraphFactory = MultipleInputVideoGraph.Factory(videoFrameProcessorFactory)
            CompositionPlayer.Builder(appContext)
                .setVideoGraphFactory(videoGraphFactory)
                .build()
        }.getOrElse {
            runCatching {
                CompositionPlayer.Builder(appContext).build()
            }.getOrNull()
        } ?: return null

        return created.apply {
            repeatMode = Player.REPEAT_MODE_OFF
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (_uiState.value.usingFallbackPlayer) return
                    val syncedPos = _playheadMsFlow.value
                    _uiState.update {
                        if (!isPlaying) it.copy(isPlaying = false, playheadMs = syncedPos)
                        else it.copy(isPlaying = true)
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (_uiState.value.usingFallbackPlayer) return
                    if (playbackState == Player.STATE_ENDED) {
                        runCatching {
                            seekTo(0L)
                            pause()
                        }
                        _playheadMsFlow.value = 0L
                        _uiState.update { it.copy(isPlaying = false, playheadMs = 0L) }
                    }
                }

                override fun onRenderedFirstFrame() {
                    if (_uiState.value.usingFallbackPlayer) return
                    compositionRenderedFirstFrame = true
                    firstFrameWatchdogJob?.cancel()
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (_uiState.value.usingFallbackPlayer) return
                    firstFrameWatchdogJob?.cancel()
                    forceFallbackForSession = true
                    // Seamless automatic fallback to standard hardware-compatible ExoPlayer on real phones!
                    val state = _uiState.value
                    if (state.project.clips.isNotEmpty()) {
                        activateFallbackExoPlayer(
                            project = state.project,
                            targetPlayheadMs = _playheadMsFlow.value,
                            autoPlay = state.isPlaying || pendingAutoPlayAfterRebuild
                        )
                        pendingAutoPlayAfterRebuild = false
                    } else {
                        _uiState.update { it.copy(isPlaying = false) }
                        showMessage("Playback error: ${error.localizedMessage ?: "Unsupported clip format"}")
                    }
                }
            })
        }.also { _compositionPlayer = it }
    }

    private var audioPreviewPlayer: ExoPlayer? = null
    private val voiceoverRecorder = VoiceMicRecorder()
    private var playheadPollingJob: Job? = null
    private var saveDebounceJob: Job? = null
    private var resumeStateDebounceJob: Job? = null

    init {
        val savedExportPrefs = runCatching { preferencesStore.loadExportConfig() }
            .getOrDefault(ExportConfig())
        val savedCaptionLang = runCatching { preferencesStore.loadDefaultCaptionLanguage() }
            .getOrDefault(com.example.model.SpeechCaptionLanguage.HINGLISH)
        val savedHaptics = runCatching { preferencesStore.isHapticEnabled() }.getOrDefault(true)
        val savedAutoSave = runCatching { preferencesStore.isAutoSaveEnabled() }.getOrDefault(true)
        val savedHistory = runCatching { preferencesStore.loadExportHistory() }.getOrDefault(emptyList())
        val showGuide = runCatching { !preferencesStore.isOnboardingSeen() }.getOrDefault(false)
        val savedAutoTrendSync = runCatching { preferencesStore.isAutoTrendingSyncEnabled() }.getOrDefault(true)
        val savedLastTrendSyncMs = runCatching { preferencesStore.getLastTrendingSyncEpochMs() }.getOrDefault(0L)
        val savedPinnedTools = runCatching { preferencesStore.loadPinnedToolIds() }
            .getOrDefault(LocalPreferencesStore.DEFAULT_PINNED_TOOL_IDS)
        val savedRecentTools = runCatching { preferencesStore.loadRecentToolIds() }
            .getOrDefault(emptyList())
        val savedSafeZoneId = runCatching { preferencesStore.loadDefaultSafeZoneId() }.getOrDefault("none")
        val savedSafeZone = SocialSafeZonePlatform.entries.find { it.id == savedSafeZoneId }
            ?: SocialSafeZonePlatform.NONE
        _uiState.update {
            it.copy(
                defaultExportConfig = savedExportPrefs,
                speechLanguage = savedCaptionLang,
                hapticsEnabled = savedHaptics,
                autoSaveEnabled = savedAutoSave,
                exportHistory = savedHistory,
                showOnboardingDialog = showGuide,
                autoTrendingSyncEnabled = savedAutoTrendSync,
                lastTrendingSyncTimeMs = savedLastTrendSyncMs,
                pinnedToolIds = savedPinnedTools,
                recentToolIds = savedRecentTools,
                assistants3D = it.assistants3D.copy(socialSafeZone = savedSafeZone)
            )
        }
        viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
            val library = runCatching { OfflineAudioSynthesizer.getOrCreateLibrary(appContext) }
                .getOrDefault(emptyList())
            val cachedTrends = runCatching {
                com.example.data.AutoTrendingTemplateSyncManager.loadCachedSnapshot(appContext)
            }.getOrDefault(com.example.data.TrendingCacheSnapshot())
            cachedLiveTemplates = cachedTrends.templates
            runCatching {
                com.example.data.AutoTrendingTemplateSyncManager.scheduleBackgroundSync(appContext, savedAutoTrendSync)
            }
            val hwProfile = runCatching {
                com.example.media.DevicePerformanceTuner.probeDevice(appContext)
            }.getOrNull()
            hwProfile?.let { com.example.media.ProPerformanceEngine.applyDeviceProfile(it) }
            _uiState.update { state ->
                val tunedQuality = if (hwProfile != null &&
                    (hwProfile.tier == com.example.media.DeviceTier.ENTRY_BUDGET ||
                        hwProfile.thermalHealth == com.example.media.ThermalHealth.THROTTLING)
                ) {
                    hwProfile.recommendedPreviewQuality
                } else {
                    state.previewQuality
                }
                val tunedExport = if (hwProfile != null && state.exportHistory.isEmpty()) {
                    com.example.media.DevicePerformanceTuner.sanitizeExportConfig(
                        state.defaultExportConfig.copy(
                            resolutionHeight = hwProfile.recommendedMaxExportHeight,
                            fps = hwProfile.recommendedMaxExportFps,
                            useHevc = hwProfile.preferHevc
                        ),
                        hwProfile
                    )
                } else {
                    state.defaultExportConfig
                }
                val effectiveSyncedAt = cachedTrends.syncedAtMs.coerceAtLeast(state.lastTrendingSyncTimeMs)
                state.copy(
                    audioLibrary = library,
                    deviceHardwareProfile = hwProfile,
                    previewQuality = tunedQuality,
                    assistants3D = state.assistants3D.copy(previewQuality = tunedQuality),
                    defaultExportConfig = tunedExport,
                    lastTrendingSyncTimeMs = effectiveSyncedAt,
                    trendingTopicsBanner = cachedTrends.topics
                )
            }
            mergeLiveAndCloudTemplates()
            if (isOnlineNow && savedAutoTrendSync &&
                (cachedTrends.templates.isEmpty() ||
                    com.example.data.AutoTrendingTemplateSyncManager.isCacheStale(cachedTrends.syncedAtMs))
            ) {
                syncTrendingTemplatesIfNeeded()
            }
        }
        observeLocalProjects()
        observeCloudBrandKit()
        observeCloudTrendingTemplates()
        startPlayheadPolling()
        observeExportProgressForService()
    }

    private val cloudSyncRepository by lazy { com.example.data.CloudSyncRepository(appContext) }

    private var brandKitObserverJob: Job? = null
    private var authBrandKitListener: com.google.firebase.auth.FirebaseAuth.AuthStateListener? = null
    private var trendingObserverJob: Job? = null
    private var authTrendingListener: com.google.firebase.auth.FirebaseAuth.AuthStateListener? = null
    private val templateMergeLock = Any()
    @Volatile
    private var isOnlineNow: Boolean = false
    @Volatile
    private var cachedLiveTemplates: List<StarterProjectTemplate> = emptyList()
    @Volatile
    private var cloudTrendingTemplates: List<StarterProjectTemplate> = emptyList()

    private fun mergeLiveAndCloudTemplates() {
        val merged = synchronized(templateMergeLock) {
            (cloudTrendingTemplates + cachedLiveTemplates)
                .distinctBy { it.id }
                .take(24)
        }
        _uiState.update { it.copy(liveTrendingTemplates = merged) }
    }

    private fun safeFirebaseAuthOrNull(): com.google.firebase.auth.FirebaseAuth? {
        return runCatching {
            if (com.google.firebase.FirebaseApp.getApps(appContext).isNotEmpty()) {
                com.google.firebase.auth.FirebaseAuth.getInstance()
            } else null
        }.getOrNull()
    }

    private fun observeCloudTrendingTemplates() {
        val auth = safeFirebaseAuthOrNull() ?: return
        val attachIfSignedIn: (com.google.firebase.auth.FirebaseUser?) -> Unit = { user ->
            trendingObserverJob?.cancel()
            if (user != null) {
                trendingObserverJob = viewModelScope.launch(safeCoroutineHandler) {
                    cloudSyncRepository.observeTrendingTemplates().collect { records ->
                        cloudTrendingTemplates = records.mapIndexed { idx, rec ->
                            com.example.data.AutoTrendingTemplateSyncManager.fromTrendingRecord(rec, idx)
                        }
                        mergeLiveAndCloudTemplates()
                    }
                }
            } else {
                cloudTrendingTemplates = emptyList()
                mergeLiveAndCloudTemplates()
            }
        }
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { firebaseAuth ->
            attachIfSignedIn(firebaseAuth.currentUser)
        }
        authTrendingListener = listener
        runCatching {
            auth.addAuthStateListener(listener)
            attachIfSignedIn(auth.currentUser)
        }
    }

    private fun observeCloudBrandKit() {
        val auth = safeFirebaseAuthOrNull() ?: return
        val attachIfSignedIn: (com.google.firebase.auth.FirebaseUser?) -> Unit = { user ->
            brandKitObserverJob?.cancel()
            if (user != null) {
                brandKitObserverJob = viewModelScope.launch(safeCoroutineHandler) {
                    cloudSyncRepository.observeDefaultBrandKit().collect { kit ->
                        if (kit != null) {
                            val corner = com.example.model.WatermarkCorner.entries.firstOrNull {
                                it.name == kit.cornerPosition
                            } ?: com.example.model.WatermarkCorner.BOTTOM_RIGHT
                            _uiState.update { state ->
                                val existingWm = state.project.brandWatermark
                                val wm = com.example.model.BrandWatermarkConfig(
                                    enabled = kit.watermarkEnabled,
                                    brandName = kit.brandName.ifBlank { existingWm.brandName },
                                    handleText = kit.watermarkHandle,
                                    logoUriString = existingWm.logoUriString,
                                    logoScale = kit.scale.toFloat().coerceIn(0.5f, 2.0f),
                                    primaryColorHex = kit.primaryColorHex,
                                    accentColorHex = kit.accentColorHex,
                                    corner = corner,
                                    opacity = kit.opacity.toFloat().coerceIn(0.15f, 1f),
                                    scale = kit.scale.toFloat().coerceIn(0.5f, 2.0f)
                                )
                                if (existingWm != wm) {
                                    state.copy(project = state.project.copy(brandWatermark = wm))
                                } else state
                            }
                        }
                    }
                }
            }
        }
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { firebaseAuth ->
            attachIfSignedIn(firebaseAuth.currentUser)
        }
        authBrandKitListener = listener
        runCatching {
            auth.addAuthStateListener(listener)
            attachIfSignedIn(auth.currentUser)
        }
    }

    private fun observeExportProgressForService() {
        viewModelScope.launch(safeCoroutineHandler) {
            var wasExporting = false
            exportState.collect { st ->
                when (st) {
                    is ExportState.Exporting -> {
                        wasExporting = true
                        com.example.media.ExportForegroundService.updateProgress(
                            context = appContext,
                            title = "Exporting ${_uiState.value.project.title}",
                            progress = st.progressPercent
                        )
                    }
                    is ExportState.Success -> {
                        wasExporting = false
                        com.example.media.ExportForegroundService.notifyComplete(
                            context = appContext,
                            title = "Export Complete • ${st.resolutionLabel}"
                        )
                        val entry = com.example.data.ExportHistoryEntry(
                            fileName = st.fileName,
                            shareUriString = st.shareUriString,
                            resolutionLabel = "${st.resolutionLabel} ${st.fps}fps",
                            sizeMb = st.sizeBytes / (1024f * 1024f),
                            exportedAtMs = System.currentTimeMillis()
                        )
                        val updatedHistory = preferencesStore.addExportHistory(entry)
                        _uiState.update { it.copy(exportHistory = updatedHistory) }
                    }
                    is ExportState.Error, ExportState.Idle -> {
                        if (wasExporting) {
                            wasExporting = false
                            com.example.media.ExportForegroundService.stop(appContext)
                        }
                    }
                }
            }
        }
    }

    private fun observeLocalProjects() {
        projectsObserverJob?.cancel()
        projectsObserverJob = viewModelScope.launch(safeCoroutineHandler) {
            activeRepository.observeAllProjects()
                .catch {
                    if (!dbRecoveryAttempted) {
                        dbRecoveryAttempted = true
                        val freshDb = withContext(Dispatchers.IO) {
                            runCatching { RaistarDatabase.resetDatabase(appContext) }.getOrNull()
                        }
                        if (freshDb != null) {
                            activeRepository = ProjectRepository(freshDb.projectDao())
                            observeLocalProjects()
                            return@catch
                        }
                    }
                    _savedProjects.value = emptyList()
                    _uiState.update { it.copy(isProjectsLoading = false) }
                }
                .collect { localList ->
                    _savedProjects.value = localList
                    _uiState.update { it.copy(isProjectsLoading = false) }
                }
        }
    }

    fun openHomeHub() {
        _compositionPlayer?.pause()
        stopAudioPreview()
        flushActiveProjectAsync()
        _uiState.update {
            it.copy(
                destination = StudioDestination.HOME_HUB,
                activeTool = null,
                isFullscreenPreview = false,
                isChromaEyedropperActive = false,
                eyedropperFrameBitmap = null
            )
        }
    }

    fun openVoiceStudio() {
        _compositionPlayer?.pause()
        stopAudioPreview()
        _uiState.update {
            it.copy(
                previousDestination = if (it.destination == StudioDestination.VOICE_STUDIO) it.previousDestination else it.destination,
                destination = StudioDestination.VOICE_STUDIO,
                isFullscreenPreview = false
            )
        }
    }

    fun closeVoiceStudio() {
        _uiState.update {
            it.copy(destination = it.previousDestination)
        }
    }

    fun attachRenderedVoiceFromStudio(uriString: String, title: String) {
        val state = _uiState.value
        if (state.project.clips.isEmpty()) {
            attachAudioTrack(title = title, uriString = uriString)
            _uiState.update {
                it.copy(
                    destination = StudioDestination.EDITOR,
                    activeTool = EditorTool.AUDIO
                )
            }
            showMessage("Voice Studio track attached: $title")
            return
        }
        val startOffset = _playheadMsFlow.value
        viewModelScope.launch(safeCoroutineHandler) {
            val durMs = withContext(Dispatchers.IO) {
                val parsedUri = runCatching { Uri.parse(uriString) }.getOrNull()
                val wavDuration = parsedUri?.let { u ->
                    runCatching {
                        appContext.contentResolver.openInputStream(u)?.use { ins ->
                            VoiceStudioAudioMath.decodeWavBytes(ins.readBytes())
                        }
                    }.getOrNull()?.let { (samples, sr) ->
                        ((samples.size * 1000L) / sr.coerceAtLeast(8000)).coerceAtLeast(500L)
                    }
                }
                if (wavDuration != null) {
                    wavDuration
                } else {
                    val mmr = android.media.MediaMetadataRetriever()
                    runCatching {
                        mmr.setDataSource(appContext, Uri.parse(uriString))
                        mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                            ?.toLongOrNull()?.coerceAtLeast(500L) ?: 5000L
                    }.getOrDefault(5000L).also { runCatching { mmr.release() } }
                }
            }
            val trackId = layerAudioStem(
                title = title,
                uriString = uriString,
                startOffsetMs = startOffset,
                durationMs = durMs,
                volume = 1.0f,
                isVoiceover = true
            )
            _uiState.update {
                it.copy(
                    destination = StudioDestination.EDITOR,
                    activeTool = EditorTool.AUDIO,
                    voiceoverLastTrackId = trackId ?: it.voiceoverLastTrackId
                )
            }
            showMessage("Studio Voiceover layered: $title")
        }
    }

    fun openEditorWithNewProject(initialTool: EditorTool? = null) {
        if (initialTool == EditorTool.VOICE_STUDIO) {
            openVoiceStudio()
            return
        }
        if (initialTool == EditorTool.TELEPROMPTER_CAMERA) {
            createNewBlankProject()
            _uiState.update {
                it.copy(
                    destination = StudioDestination.EDITOR,
                    activeTool = null,
                    showTeleprompterCamera = true
                )
            }
            return
        }
        if (initialTool == EditorTool.AI_STUDIO) {
            createNewBlankProject()
            _uiState.update {
                it.copy(
                    destination = StudioDestination.EDITOR,
                    activeTool = null,
                    showAiStudio = true
                )
            }
            return
        }
        if (initialTool == EditorTool.AI_ASSISTANT) {
            createNewBlankProject()
            _uiState.update {
                it.copy(
                    destination = StudioDestination.EDITOR,
                    activeTool = null,
                    showAiAssistant = true
                )
            }
            return
        }
        createNewBlankProject()
        _uiState.update {
            it.copy(
                destination = StudioDestination.EDITOR,
                activeTool = initialTool
            )
        }
    }

    fun openEditorWithProject(project: StudioProject) {
        loadProject(project)
        _uiState.update { it.copy(destination = StudioDestination.EDITOR) }
    }

    private fun startPlayheadPolling() {
        playheadPollingJob?.cancel()
        playheadPollingJob = viewModelScope.launch(safeCoroutineHandler) {
            var lastEmittedPos = -1L
            while (isActive) {
                val usingFallback = _uiState.value.usingFallbackPlayer
                val player: Player? = if (usingFallback) _fallbackExoPlayer else _compositionPlayer
                val clips = _uiState.value.project.clips
                val isPlayingNow = runCatching { player != null && player.isPlaying }.getOrDefault(false)
                if (player != null && isPlayingNow && clips.isNotEmpty()) {
                    runCatching {
                        val pos = if (usingFallback) {
                            val idx = player.currentMediaItemIndex.coerceIn(0, (compositionClipStartOffsets.size - 1).coerceAtLeast(0))
                            val baseOffset = compositionClipStartOffsets.getOrNull(idx) ?: 0L
                            (baseOffset + player.currentPosition.coerceAtLeast(0L)).coerceAtLeast(0L)
                        } else {
                            player.currentPosition.coerceAtLeast(0L)
                        }
                        var cursor = 0L
                        var targetSpeed = 1.0f
                        for (clip in clips) {
                            val dur = clip.editedDurationMs.coerceAtLeast(1L)
                            val end = cursor + dur
                            if (pos in cursor..end) {
                                if (usingFallback) {
                                    targetSpeed = if (clip.isImage) 1.0f else clip.effectivePlaybackSpeed.coerceIn(0.25f, 4.0f)
                                    val targetVol = if (clip.isMuted) 0f else clip.volume.coerceIn(0f, 1f)
                                    if (kotlin.math.abs(player.volume - targetVol) > 0.02f) {
                                        runCatching { player.volume = targetVol }
                                    }
                                } else if (clip.speedCurve.isActive && !clip.isImage) {
                                    val progress = ((pos - cursor).toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                                    val curveSpeed = clip.speedCurve.evaluateAt(progress)
                                    val baseSpeed = clip.effectivePlaybackSpeed.coerceIn(0.25f, 4.0f)
                                    targetSpeed = (curveSpeed / baseSpeed).coerceIn(0.25f, 4.0f)
                                }
                                break
                            }
                            cursor = end
                        }
                        if (player.isCommandAvailable(Player.COMMAND_SET_SPEED_AND_PITCH) &&
                            kotlin.math.abs(player.playbackParameters.speed - targetSpeed) > 0.03f
                        ) {
                            runCatching { player.setPlaybackSpeed(targetSpeed) }
                        }
                        val clamped = pos.coerceAtMost(_uiState.value.totalDurationMs.coerceAtLeast(0L))
                        if (clamped != lastEmittedPos) {
                            lastEmittedPos = clamped
                            // Zero-lag 60fps emission ONLY to isolated playhead observers (never mutates root uiState)
                            _playheadMsFlow.value = clamped
                        }
                    }
                    delay(16L)
                } else {
                    delay(120L)
                }
            }
        }
    }

    fun importMediaUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isImportingMedia = true) }
            val currentProject = _uiState.value.project
            val newClips = mutableListOf<ClipSegment>()
            var nextIndex = currentProject.clips.size

            for (uri in uris) {
                val clip = LocalMediaFactory.importMediaUri(
                    context = appContext,
                    sourceUri = uri,
                    projectId = currentProject.id,
                    orderIndex = nextIndex
                )
                if (clip != null) {
                    newClips.add(clip)
                    nextIndex++
                }
            }

            if (newClips.isNotEmpty()) {
                val label = if (newClips.size == 1) "Add clip" else "Add ${newClips.size} clips"
                recordHistory(actionLabel = label)
                val updated = currentProject.copy(
                    clips = currentProject.clips + newClips,
                    title = if (currentProject.clips.isEmpty()) {
                        newClips.first().displayName.substringBeforeLast('.').take(22).ifBlank { "Create Edit" }
                    } else currentProject.title,
                    updatedAtMs = System.currentTimeMillis()
                )
                applyProjectUpdate(updated, selectClipId = newClips.first().id, rebuildPlayer = true)
                extractWaveformsForClipsAsync(updated.id, newClips)
            } else {
                showMessage("Could not read selected media file.")
            }
            _uiState.update { it.copy(isImportingMedia = false) }
        }
    }

    fun setShowImageToVideoSheet(show: Boolean) {
        if (show) pausePlayback()
        _uiState.update { it.copy(showImageToVideoSheet = show) }
    }

    fun openAiStudioAtTab(tabIndex: Int) {
        pausePlayback()
        _uiState.update { it.copy(aiStudioInitialTabIndex = tabIndex, showAiStudio = true) }
    }

    fun createVideoFromImages(request: com.example.ui.components.ImageToVideoRequest) {
        if (request.uris.isEmpty()) return
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isImportingMedia = true) }
            val newProjectId = UUID.randomUUID().toString()
            val clips = mutableListOf<ClipSegment>()
            request.uris.forEachIndexed { idx, uri ->
                val raw = LocalMediaFactory.importMediaUri(
                    context = appContext,
                    sourceUri = uri,
                    projectId = newProjectId,
                    orderIndex = idx
                )
                if (raw != null) {
                    val dur = request.durationPerPhotoMs.coerceIn(1000L, 12000L)
                    val motion = if (request.motionStyle == com.example.ui.components.PhotoMotionStyle.MIX) {
                        when (idx % 4) {
                            0 -> com.example.ui.components.PhotoMotionStyle.ZOOM_IN
                            1 -> com.example.ui.components.PhotoMotionStyle.PAN_LEFT
                            2 -> com.example.ui.components.PhotoMotionStyle.ZOOM_OUT
                            else -> com.example.ui.components.PhotoMotionStyle.PAN_RIGHT
                        }
                    } else {
                        request.motionStyle
                    }
                    val keyframes = when (motion) {
                        com.example.ui.components.PhotoMotionStyle.ZOOM_IN -> listOf(
                            TransformKeyframe(timeMs = 0L, scale = 1.0f, positionX = 0f, positionY = 0f),
                            TransformKeyframe(timeMs = dur, scale = 1.16f, positionX = 0f, positionY = 0f)
                        )
                        com.example.ui.components.PhotoMotionStyle.ZOOM_OUT -> listOf(
                            TransformKeyframe(timeMs = 0L, scale = 1.16f, positionX = 0f, positionY = 0f),
                            TransformKeyframe(timeMs = dur, scale = 1.0f, positionX = 0f, positionY = 0f)
                        )
                        com.example.ui.components.PhotoMotionStyle.PAN_LEFT -> listOf(
                            TransformKeyframe(timeMs = 0L, scale = 1.14f, positionX = -0.06f, positionY = 0f),
                            TransformKeyframe(timeMs = dur, scale = 1.14f, positionX = 0.06f, positionY = 0f)
                        )
                        com.example.ui.components.PhotoMotionStyle.PAN_RIGHT -> listOf(
                            TransformKeyframe(timeMs = 0L, scale = 1.14f, positionX = 0.06f, positionY = 0f),
                            TransformKeyframe(timeMs = dur, scale = 1.14f, positionX = -0.06f, positionY = 0f)
                        )
                        else -> emptyList()
                    }
                    val transition = if (idx < request.uris.lastIndex && request.transitionPreset != TransitionPreset.NONE) {
                        TransitionConfig(
                            preset = request.transitionPreset,
                            durationMs = 500L.coerceAtMost(dur / 2L)
                        )
                    } else {
                        TransitionConfig()
                    }
                    clips.add(
                        raw.copy(
                            isImage = true,
                            sourceDurationMs = dur,
                            trimStartMs = 0L,
                            trimEndMs = dur,
                            transformKeyframes = keyframes,
                            transitionOut = transition
                        )
                    )
                }
            }

            if (clips.isEmpty()) {
                _uiState.update { it.copy(isImportingMedia = false) }
                showMessage("Could not read selected photos.")
                return@launch
            }

            var readyBgmTitle: String? = null
            var readyBgmUri: String? = null
            request.bgmTrack?.let { bgm ->
                val ready = runCatching { OfflineAudioSynthesizer.ensureTrackFileReady(appContext, bgm) }.getOrNull()
                if (ready != null) {
                    readyBgmTitle = ready.title
                    readyBgmUri = ready.uriString
                }
            }

            val project = StudioProject(
                id = newProjectId,
                title = "Photo Video (${clips.size})",
                aspectRatio = request.aspectRatio,
                audioTrackTitle = readyBgmTitle,
                audioTrackUriString = readyBgmUri,
                audioVolume = 0.72f,
                clips = clips,
                updatedAtMs = System.currentTimeMillis()
            )
            recordHistory(actionLabel = "Create Photo Video")
            pendingAutoPlayAfterRebuild = true
            _uiState.update {
                it.copy(
                    destination = StudioDestination.EDITOR,
                    showImageToVideoSheet = false,
                    isImportingMedia = false
                )
            }
            applyProjectUpdate(project, selectClipId = clips.first().id, rebuildPlayer = true)
            showMessage("Created ${clips.size}-photo video! Press Export to save MP4.")
        }
    }

    fun addTitleSlateClip(headline: String, subtitle: String, accentColorInt: Int) {
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isImportingMedia = true, showTitleSlateDialog = false) }
            val currentProject = _uiState.value.project
            val clip = LocalMediaFactory.createTitleSlateClip(
                context = appContext,
                projectId = currentProject.id,
                orderIndex = currentProject.clips.size,
                headline = headline,
                subtitle = subtitle,
                accentColorInt = accentColorInt
            )
            recordHistory(actionLabel = "Add title card")
            val updated = currentProject.copy(
                clips = currentProject.clips + clip,
                title = if (currentProject.clips.isEmpty()) headline.take(22).ifBlank { "Create Edit" } else currentProject.title,
                updatedAtMs = System.currentTimeMillis()
            )
            applyProjectUpdate(updated, selectClipId = clip.id, rebuildPlayer = true)
            _uiState.update { it.copy(isImportingMedia = false) }
        }
    }

    fun importCustomAudio(uri: Uri) {
        viewModelScope.launch(safeCoroutineHandler) {
            val imported = LocalMediaFactory.importAudioUri(appContext, uri)
            if (imported != null) {
                val (title, localUri) = imported
                attachAudioTrack(title, localUri)
                showMessage("Added audio: $title")
            } else {
                showMessage("Unable to import selected audio file.")
            }
        }
    }

    fun attachAudioTrackItem(track: AudioTrackItem) {
        viewModelScope.launch(safeCoroutineHandler) {
            val readyTrack = OfflineAudioSynthesizer.ensureTrackFileReady(appContext, track)
            if (readyTrack.isSoundFx) {
                val current = _uiState.value.project
                val maxOffset = (current.totalDurationMs - 250L).coerceAtLeast(0L)
                val startOffsetMs = _playheadMsFlow.value.coerceIn(0L, maxOffset)
                layerAudioStem(
                    title = "SFX: ${readyTrack.title}",
                    uriString = readyTrack.uriString,
                    startOffsetMs = startOffsetMs,
                    durationMs = readyTrack.durationMs.coerceAtLeast(500L),
                    volume = 0.95f,
                    isVoiceover = false
                )
            } else {
                attachAudioTrack(
                    title = readyTrack.title,
                    uriString = readyTrack.uriString,
                    startOffsetMs = 0L,
                    looping = true
                )
            }
        }
    }

    fun attachAudioTrack(
        title: String,
        uriString: String,
        startOffsetMs: Long = 0L,
        looping: Boolean = true
    ) {
        stopAudioPreview()
        val current = _uiState.value.project
        if (current.audioTrackUriString == uriString &&
            current.audioTrackTitle == title &&
            current.audioStartOffsetMs == startOffsetMs &&
            current.audioLooping == looping
        ) return
        recordHistory(actionLabel = "Add audio")
        val updated = current.copy(
            audioTrackTitle = title,
            audioTrackUriString = uriString,
            audioStartOffsetMs = startOffsetMs.coerceAtLeast(0L),
            audioLooping = looping,
            bgmWaveformPeaks = emptyList(),
            updatedAtMs = System.currentTimeMillis()
        )
        applyProjectUpdate(updated, rebuildPlayer = true)
        extractBgmWaveformAsync(updated.id, uriString)
    }

    fun removeBackgroundAudio() {
        stopAudioPreview()
        val current = _uiState.value.project
        if (current.audioTrackUriString == null) return
        recordHistory(actionLabel = "Remove audio")
        val updated = current.copy(
            audioTrackTitle = null,
            audioTrackUriString = null,
            audioStartOffsetMs = 0L,
            bgmVolumeKeyframes = emptyList(),
            bgmWaveformPeaks = emptyList(),
            updatedAtMs = System.currentTimeMillis()
        )
        applyProjectUpdate(updated, rebuildPlayer = true)
    }

    fun updateBackgroundAudioVolume(volume: Float) {
        val current = _uiState.value.project
        val clamped = volume.coerceIn(0f, 1.5f)
        if (kotlin.math.abs(current.audioVolume - clamped) < 0.001f) return
        recordHistory(actionLabel = "Audio volume", coalesceKey = "bgm_volume")
        val updated = current.copy(
            audioVolume = clamped,
            updatedAtMs = System.currentTimeMillis()
        )
        applyProjectUpdate(updated, rebuildPlayer = true)
    }

    fun updateAudioStartOffset(offsetMs: Long, fromSlider: Boolean = false) {
        val current = _uiState.value.project
        if (current.audioTrackUriString.isNullOrBlank()) return
        val maxOffset = (current.totalDurationMs - 400L).coerceAtLeast(0L)
        val clamped = offsetMs.coerceIn(0L, maxOffset)
        if (current.audioStartOffsetMs == clamped) return
        val secLabel = String.format(java.util.Locale.US, "%.1fs", clamped / 1000.0)
        recordHistory(
            actionLabel = "Sync BGM @ $secLabel",
            coalesceKey = if (fromSlider) "bgm_offset" else null,
            category = EditOperationCategory.AUDIO
        )
        applyProjectUpdate(
            updated = current.copy(
                audioStartOffsetMs = clamped,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
    }

    fun nudgeAudioStartOffset(deltaMs: Long) {
        val current = _uiState.value.project
        updateAudioStartOffset(current.audioStartOffsetMs + deltaMs, fromSlider = false)
    }

    fun snapAudioOffsetToPlayhead() {
        val state = _uiState.value
        if (state.project.audioTrackUriString.isNullOrBlank()) return
        updateAudioStartOffset(_playheadMsFlow.value, fromSlider = false)
        showMessage("Synced BGM start to playhead")
    }

    private fun extractWaveformsForClipsAsync(projectId: String, clipsToAnalyze: List<ClipSegment>) {
        val videoClips = clipsToAnalyze.filter { !it.isImage && it.waveformPeaks.isEmpty() }
        if (videoClips.isEmpty()) return
        viewModelScope.launch(safeCoroutineHandler) {
            val extracted = mutableMapOf<String, List<Float>>()
            for (clip in videoClips) {
                val peaks = AudioWaveformExtractor.extractWaveform(appContext, clip.uriString)
                if (peaks.isNotEmpty()) {
                    extracted[clip.id] = peaks
                }
            }
            if (extracted.isNotEmpty()) {
                _uiState.update { state ->
                    if (state.project.id != projectId) state
                    else {
                        val updatedClips = state.project.clips.map { c ->
                            extracted[c.id]?.let { p -> c.copy(waveformPeaks = p) } ?: c
                        }
                        state.copy(project = state.project.copy(clips = updatedClips))
                    }
                }
            }
        }
    }

    private fun extractBgmWaveformAsync(projectId: String, audioUriString: String) {
        viewModelScope.launch(safeCoroutineHandler) {
            val peaks = AudioWaveformExtractor.extractWaveform(appContext, audioUriString)
            if (peaks.isNotEmpty()) {
                _uiState.update { state ->
                    if (state.project.id == projectId && state.project.audioTrackUriString == audioUriString) {
                        state.copy(project = state.project.copy(bgmWaveformPeaks = peaks))
                    } else state
                }
            }
        }
    }

    private fun getOrCreateAudioPreviewPlayer(): ExoPlayer? {
        audioPreviewPlayer?.let { return it }
        val created = runCatching {
            // Ultra-low-latency local WAV buffer profile (~32ms start) reused across all SFX auditions
            val lowLatencyLoadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(120, 350, 32, 64)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION)
                .build()
            ExoPlayer.Builder(appContext)
                .setLoadControl(lowLatencyLoadControl)
                .setAudioAttributes(audioAttrs, false)
                .build()
                .apply {
                    addListener(object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_ENDED) {
                                _uiState.update { it.copy(previewingAudioId = null) }
                            }
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            _uiState.update { it.copy(previewingAudioId = null) }
                            showMessage("Could not preview audio track.")
                        }
                    })
                }
        }.getOrNull()
        audioPreviewPlayer = created
        return created
    }

    fun togglePreviewAudioTrack(track: AudioTrackItem) {
        if (_uiState.value.previewingAudioId == track.id) {
            stopAudioPreview()
            return
        }
        stopAudioPreview()
        _uiState.update { it.copy(previewingAudioId = track.id) }
        viewModelScope.launch(safeCoroutineHandler) {
            val readyTrack = OfflineAudioSynthesizer.ensureTrackFileReady(appContext, track)
            if (_uiState.value.previewingAudioId != track.id) return@launch
            val player = getOrCreateAudioPreviewPlayer()
            if (player == null) {
                _uiState.update { it.copy(previewingAudioId = null) }
                showMessage("Could not preview audio track.")
                return@launch
            }
            val started = runCatching {
                player.stop()
                player.clearMediaItems()
                player.setMediaItem(MediaItem.fromUri(Uri.parse(readyTrack.uriString)))
                player.prepare()
                player.playWhenReady = true
            }.isSuccess
            if (!started) {
                _uiState.update { it.copy(previewingAudioId = null) }
                showMessage("Could not preview audio track.")
            }
        }
    }

    fun stopAudioPreview() {
        runCatching {
            audioPreviewPlayer?.let { p ->
                p.playWhenReady = false
                p.stop()
            }
        }
        _uiState.update { it.copy(previewingAudioId = null) }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        if (state.project.clips.isEmpty()) return
        val player = activePreviewPlayer ?: run {
            activateFallbackExoPlayer(state.project, _playheadMsFlow.value, autoPlay = true)
            return
        }
        runCatching {
            if (player.isPlaying) {
                pendingAutoPlayAfterRebuild = false
                player.pause()
            } else {
                if (player.playbackState == Player.STATE_IDLE) {
                    // Build & prepare immediately instead of leaving Play dead on IDLE state
                    pendingAutoPlayAfterRebuild = true
                    if (state.usingFallbackPlayer) {
                        activateFallbackExoPlayer(state.project, _playheadMsFlow.value, autoPlay = true)
                    } else {
                        compositionRebuildJob?.cancel()
                        compositionRebuildJob = viewModelScope.launch(safeCoroutineHandler) {
                            rebuildPlayerCompositionAsync(state.project, targetPlayheadMs = _playheadMsFlow.value)
                        }
                    }
                    return
                }
                if (player.playbackState == Player.STATE_ENDED) {
                    if (state.usingFallbackPlayer) {
                        player.seekTo(0, 0L)
                    } else {
                        player.seekTo(0L)
                    }
                    _playheadMsFlow.value = 0L
                }
                player.playWhenReady = true
                player.play()
            }
        }.onFailure {
            if (!state.usingFallbackPlayer) {
                activateFallbackExoPlayer(state.project, _playheadMsFlow.value, autoPlay = true)
            } else {
                _uiState.update { it.copy(isPlaying = false) }
                showMessage("Could not start playback.")
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val totalDur = _uiState.value.totalDurationMs.coerceAtLeast(0L)
        val clamped = positionMs.coerceIn(0L, totalDur)
        if (clamped == _playheadMsFlow.value) return
        // Emit ONLY to _playheadMsFlow so scrubbing runs at 60fps with zero root UI recomposition
        _playheadMsFlow.value = clamped
        if (_uiState.value.project.clips.isNotEmpty()) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastPlayerSeekRealtimeMs >= 33L || clamped == 0L || clamped >= totalDur) {
                lastPlayerSeekRealtimeMs = now
                if (_uiState.value.usingFallbackPlayer) {
                    val offsets = compositionClipStartOffsets
                    var idx = 0
                    var localMs = clamped
                    for (i in offsets.indices) {
                        val s = offsets[i]
                        val e = if (i + 1 < offsets.size) offsets[i + 1] else Long.MAX_VALUE
                        if (clamped in s until e) {
                            idx = i
                            localMs = (clamped - s).coerceAtLeast(0L)
                            break
                        }
                    }
                    runCatching { _fallbackExoPlayer?.seekTo(idx, localMs) }
                } else {
                    runCatching { _compositionPlayer?.seekTo(clamped) }
                }
            }
            scheduleResumeStateSave()
        }
    }

    // --- 60fps Performance HUD, Preview Quality & Timeline Zoom ---

    fun toggleFpsHud() {
        _uiState.update { it.copy(showFpsHud = !it.showFpsHud) }
    }

    fun cyclePreviewQuality() {
        val modes = PreviewQualityMode.entries
        val next = modes[(modes.indexOf(_uiState.value.previewQuality) + 1) % modes.size]
        _uiState.update { it.copy(previewQuality = next) }
        if (_uiState.value.project.clips.isNotEmpty()) {
            scheduleCompositionRebuild(_uiState.value.project, _playheadMsFlow.value)
        }
        showMessage("Preview quality: ${next.label}")
    }

    fun toggleBypassAllEffects() {
        val next = !_uiState.value.bypassAllEffects
        _uiState.update { it.copy(bypassAllEffects = next) }
        if (_uiState.value.project.clips.isNotEmpty()) {
            scheduleCompositionRebuild(_uiState.value.project, _playheadMsFlow.value)
        }
        showMessage(if (next) "Effects paused for preview" else "Effects restored")
    }

    fun setTimelineZoom(dpPerSec: Float) {
        _uiState.update { it.copy(timelineZoomDpPerSec = TimelineScaleMath.clampZoom(dpPerSec)) }
    }

    // --- CapCut-Style Pro Color Grading & LUT Studio ---

    fun updateSelectedClipColorGrading(
        coalesceKeySuffix: String? = null,
        actionLabel: String = "Color grade",
        transform: (ColorGradingConfig) -> ColorGradingConfig
    ) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = actionLabel,
            coalesceKeyForClip = { clip -> coalesceKeySuffix?.let { "grade_${clip.id}_$it" } }
        ) { clip ->
            clip.copy(colorGrading = transform(clip.colorGrading))
        }
    }

    fun resetSelectedClipColorGrading() {
        _uiState.update { it.copy(colorCompareHold = false, colorSplitWipePos = null) }
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Reset color grade"
        ) { clip ->
            clip.copy(colorGrading = ColorGradingConfig())
        }
        showMessage("Color grading reset to neutral")
    }

    fun addOrUpdateColorGradeKeyframeAtPlayhead() {
        val state = _uiState.value
        val clip = state.selectedClip ?: return
        val range = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, clip.id) ?: return
        val localTimeMs = (_playheadMsFlow.value - range.first).coerceIn(0L, clip.editedDurationMs)
        val cfg = clip.colorGrading
        val updatedKfs = cfg.keyframes.filterNot { kotlin.math.abs(it.timeMs - localTimeMs) <= 120L } +
            ColorGradeKeyframe(
                timeMs = localTimeMs,
                brightness = cfg.brightness,
                contrast = cfg.contrast,
                exposure = cfg.exposure,
                highlights = cfg.highlights,
                shadows = cfg.shadows,
                saturation = cfg.saturation,
                vibrance = cfg.vibrance,
                temperature = cfg.temperature,
                tint = cfg.tint,
                lutIntensity = cfg.lutIntensity
            )
        updateSelectedClipColorGrading(null, "Add color keyframe") {
            it.copy(keyframes = updatedKfs.sortedBy { k -> k.timeMs })
        }
        showMessage("Color keyframe saved (${updatedKfs.size})")
    }

    fun clearColorGradeKeyframes() {
        updateSelectedClipColorGrading(null, "Clear color keyframes") {
            it.copy(keyframes = emptyList())
        }
        showMessage("Color keyframes cleared")
    }

    fun setColorCompareHold(active: Boolean) {
        if (_uiState.value.colorCompareHold == active) return
        _uiState.update { it.copy(colorCompareHold = active) }
        if (_uiState.value.project.clips.isNotEmpty()) {
            rebuildPlayerComposition(_uiState.value.project, _playheadMsFlow.value)
        }
    }

    fun setColorSplitWipe(position: Float?) {
        val clamped = position?.coerceIn(0.05f, 0.95f)
        if (_uiState.value.colorSplitWipePos == clamped) return
        _uiState.update { it.copy(colorSplitWipePos = clamped) }
        if (_uiState.value.project.clips.isNotEmpty()) {
            scheduleCompositionRebuild(_uiState.value.project, _playheadMsFlow.value)
        }
    }

    fun toggleRgbHistogram() {
        _uiState.update { it.copy(showRgbHistogram = !it.showRgbHistogram) }
    }

    fun importCubeLutUri(uri: Uri) {
        viewModelScope.launch(safeCoroutineHandler) {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val fileName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
                        ?: "Custom LUT"
                    val rawText = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: return@runCatching null
                    val lutDir = java.io.File(appContext.filesDir, "luts").apply { mkdirs() }
                    val safeSlug = fileName.replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(32).ifBlank { "custom" }
                    val outFile = java.io.File(lutDir, "lut_${safeSlug}_${System.currentTimeMillis()}.cube")
                    outFile.writeText(rawText)
                    val atlas = CubeLutParser.parseCubeTo3dAtlasRgba(rawText)
                    if (atlas != null) {
                        com.example.media.CubeLut3dAtlasCache.put(outFile.absolutePath, atlas)
                    }
                    CubeLutParser.parseCubeText(
                        rawText = rawText,
                        fallbackName = fileName,
                        cubeFilePath = outFile.absolutePath
                    )
                }.getOrNull()
            }
            if (parsed != null) {
                updateSelectedClipColorGrading(null, "Apply LUT ${parsed.title}") { cfg ->
                    cfg.copy(
                        lutPreset = ColorLutPreset.CUSTOM_CUBE,
                        customCubeLut = parsed,
                        lutIntensity = 0.85f
                    )
                }
                val dimBadge = if (parsed.lut3dSize > 0) " (${parsed.lut3dSize}³ 3D)" else ""
                showMessage("Loaded .cube LUT: ${parsed.title}$dimBadge")
            } else {
                showMessage("Could not parse .cube LUT file.")
            }
        }
    }

    fun selectClipQualityEnhancePreset(preset: QualityEnhancePreset) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = if (preset == QualityEnhancePreset.OFF) "Reset Quality Enhance" else "Enhance: ${preset.displayName}"
        ) { clip ->
            clip.copy(qualityEnhance = QualityEnhanceConfig.fromPreset(preset))
        }
        if (preset != QualityEnhancePreset.OFF) {
            showMessage("${preset.displayName} quality enhancement applied")
        }
    }

    fun updateSelectedClipQualityEnhance(transform: (QualityEnhanceConfig) -> QualityEnhanceConfig) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Adjust Quality Enhance",
            coalesceKeyForClip = { "quality_enhance_${it.id}" }
        ) { clip ->
            clip.copy(qualityEnhance = transform(clip.qualityEnhance))
        }
    }

    fun applyQualityEnhanceToAllClips() {
        val state = _uiState.value
        val sourceCfg = state.selectedClip?.qualityEnhance ?: return
        if (state.project.clips.size <= 1) return
        recordHistory(actionLabel = "Enhance all clips")
        val updatedClips = state.project.clips.map { it.copy(qualityEnhance = sourceCfg) }
        applyProjectUpdate(
            updated = state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage("Enhancement applied to all clips")
    }

    fun toggleProjectAutoEnhanceExport(enabled: Boolean) {
        val state = _uiState.value
        if (state.project.autoEnhanceExport == enabled) return
        val updated = state.project.copy(
            autoEnhanceExport = enabled,
            updatedAtMs = System.currentTimeMillis()
        )
        _uiState.update {
            it.copy(
                defaultExportConfig = it.defaultExportConfig.copy(autoEnhanceQuality = enabled)
            )
        }
        applyProjectUpdate(updated, rebuildPlayer = false)
        viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
            preferencesStore.saveExportConfig(_uiState.value.defaultExportConfig)
        }
        showMessage(
            if (enabled) "Auto Quality Enhance on Export enabled"
            else "Auto Quality Enhance on Export turned off"
        )
    }

    fun selectClip(clipId: String) {
        _uiState.update {
            it.copy(
                selectedClipId = clipId,
                project = it.project.copy(selectedClipId = clipId)
            )
        }
        if (_uiState.value.project.clips.isNotEmpty()) {
            scheduleResumeStateSave()
        }
    }

    fun selectTool(tool: EditorTool?) {
        val current = _uiState.value.activeTool
        if (tool != null) {
            recordRecentToolUse(tool)
        }
        if (tool == EditorTool.SPLIT) {
            splitAtPlayhead()
            return
        }
        if (tool == EditorTool.FREEZE) {
            freezeFrameAtPlayhead()
            return
        }
        if (tool == EditorTool.VOICE_STUDIO) {
            openVoiceStudio()
            return
        }
        if (tool == EditorTool.TELEPROMPTER_CAMERA) {
            openTeleprompterCamera()
            return
        }
        if (tool == EditorTool.CLOUD_SYNC) {
            setShowCloudSyncSheet(true)
            return
        }
        if (tool == EditorTool.AI_STUDIO) {
            setShowAiStudio(true)
            return
        }
        if (tool == EditorTool.AI_ASSISTANT) {
            setShowAiAssistant(true)
            return
        }
        val nextTool = if (current == tool) null else tool
        _uiState.update { state ->
            val autoTarget = if (nextTool == EditorTool.AUDIO_KEYFRAMES) {
                when {
                    !state.project.audioTrackUriString.isNullOrBlank() -> AudioAutomationTarget.BGM
                    state.project.extraAudioTracks.isNotEmpty() -> AudioAutomationTarget.EXTRA_TRACK
                    else -> AudioAutomationTarget.CLIP
                }
            } else state.audioAutomationTarget

            state.copy(
                activeTool = nextTool,
                transform3DTargetIsText = if (nextTool == EditorTool.TRANSFORM_3D) {
                    current == EditorTool.TEXT_OVERLAY && state.selectedTextOverlay != null
                } else false,
                isChromaEyedropperActive = if (nextTool == EditorTool.CHROMA_KEY) state.isChromaEyedropperActive else false,
                eyedropperFrameBitmap = if (nextTool == EditorTool.CHROMA_KEY) state.eyedropperFrameBitmap else null,
                colorCompareHold = if (nextTool == EditorTool.COLOR_GRADE) state.colorCompareHold else false,
                colorSplitWipePos = if (nextTool == EditorTool.COLOR_GRADE) state.colorSplitWipePos else null,
                audioAutomationTarget = autoTarget,
                selectedTransitionAfterClipId = if (nextTool == EditorTool.TRANSITIONS) {
                    state.activeTransitionAfterClipId
                } else state.selectedTransitionAfterClipId
            )
        }
    }

    fun setAudioAutomationTarget(target: AudioAutomationTarget) {
        _uiState.update { it.copy(audioAutomationTarget = target) }
    }

    fun selectExtraAudioTrack(trackId: String) {
        _uiState.update { it.copy(selectedExtraAudioTrackId = trackId) }
    }

    fun openExtraTrackKeyframes(trackId: String) {
        val state = _uiState.value
        val track = state.project.extraAudioTracks.find { it.id == trackId }
        _uiState.update {
            it.copy(
                activeTool = EditorTool.AUDIO_KEYFRAMES,
                audioAutomationTarget = AudioAutomationTarget.EXTRA_TRACK,
                selectedExtraAudioTrackId = trackId
            )
        }
        if (track != null) {
            seekTo(track.startOffsetMs.coerceIn(0L, state.totalDurationMs.coerceAtLeast(0L)))
        }
    }

    fun openAudioKeyframes(
        target: AudioAutomationTarget? = null,
        seekToMs: Long? = null
    ) {
        val state = _uiState.value
        val resolvedTarget = target ?: when {
            !state.project.audioTrackUriString.isNullOrBlank() -> AudioAutomationTarget.BGM
            state.project.extraAudioTracks.isNotEmpty() -> AudioAutomationTarget.EXTRA_TRACK
            else -> AudioAutomationTarget.CLIP
        }
        _uiState.update {
            it.copy(
                activeTool = EditorTool.AUDIO_KEYFRAMES,
                audioAutomationTarget = resolvedTarget
            )
        }
        if (seekToMs != null) {
            seekTo(seekToMs)
        }
    }

    fun upsertVolumeKeyframeAtPlayhead(volume: Float, fromSlider: Boolean = false) {
        val state = _uiState.value
        val clampedVol = volume.coerceIn(AudioVolumeEnvelope.MIN_VOLUME, AudioVolumeEnvelope.MAX_VOLUME)
        when (state.audioAutomationTarget) {
            AudioAutomationTarget.BGM -> {
                if (state.project.audioTrackUriString.isNullOrBlank()) {
                    showMessage("Attach a background music track first.")
                    return
                }
                val totalDur = state.totalDurationMs.coerceAtLeast(1_000L)
                val targetTime = _playheadMsFlow.value.coerceIn(0L, totalDur)
                val updatedKfs = AudioVolumeEnvelope.upsertKeyframe(
                    keyframes = state.project.bgmVolumeKeyframes,
                    timeMs = targetTime,
                    volume = clampedVol,
                    maxDurationMs = totalDur
                )
                if (updatedKfs == state.project.bgmVolumeKeyframes) return
                recordHistory(
                    actionLabel = "BGM keyframe",
                    coalesceKey = if (fromSlider) "bgm_kf_${targetTime / 200L}" else null
                )
                applyProjectUpdate(
                    updated = state.project.copy(
                        bgmVolumeKeyframes = updatedKfs,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
            }
            AudioAutomationTarget.CLIP -> {
                val clip = state.selectedClip ?: run {
                    showMessage("Select a clip first.")
                    return
                }
                val range = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, clip.id) ?: return
                val localTime = (_playheadMsFlow.value - range.first).coerceIn(0L, clip.editedDurationMs)
                val updatedKfs = AudioVolumeEnvelope.upsertKeyframe(
                    keyframes = clip.volumeKeyframes,
                    timeMs = localTime,
                    volume = clampedVol,
                    maxDurationMs = clip.editedDurationMs
                )
                if (updatedKfs == clip.volumeKeyframes) return
                recordHistory(
                    actionLabel = "Clip keyframe",
                    coalesceKey = if (fromSlider) "clip_kf_${clip.id}_${localTime / 200L}" else null
                )
                val updatedClips = state.project.clips.map { c ->
                    if (c.id == clip.id) c.copy(volumeKeyframes = updatedKfs, isMuted = false) else c
                }
                applyProjectUpdate(
                    updated = state.project.copy(
                        clips = updatedClips,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    selectClipId = clip.id,
                    rebuildPlayer = true
                )
            }
            AudioAutomationTarget.EXTRA_TRACK -> {
                val track = state.selectedExtraAudioTrack ?: run {
                    showMessage("Add a voiceover or audio stem first.")
                    return
                }
                val trackDur = track.durationMs.coerceAtLeast(300L)
                val localTime = (_playheadMsFlow.value - track.startOffsetMs).coerceIn(0L, trackDur)
                val updatedKfs = AudioVolumeEnvelope.upsertKeyframe(
                    keyframes = track.volumeKeyframes,
                    timeMs = localTime,
                    volume = clampedVol,
                    maxDurationMs = trackDur
                )
                if (updatedKfs == track.volumeKeyframes) return
                recordHistory(
                    actionLabel = "Audio stem keyframe",
                    coalesceKey = if (fromSlider) "extra_kf_${track.id}_${localTime / 200L}" else null
                )
                val updatedTracks = state.project.extraAudioTracks.map { tr ->
                    if (tr.id == track.id) tr.copy(volumeKeyframes = updatedKfs, isMuted = false) else tr
                }
                applyProjectUpdate(
                    updated = state.project.copy(
                        extraAudioTracks = updatedTracks,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
            }
        }
    }

    fun deleteVolumeKeyframeAtPlayhead() {
        val state = _uiState.value
        val curPlayhead = _playheadMsFlow.value
        when (state.audioAutomationTarget) {
            AudioAutomationTarget.BGM -> {
                val next = AudioVolumeEnvelope.removeKeyframeAt(
                    keyframes = state.project.bgmVolumeKeyframes,
                    timeMs = curPlayhead
                )
                if (next.size == state.project.bgmVolumeKeyframes.size) return
                recordHistory(actionLabel = "Delete BGM keyframe")
                applyProjectUpdate(
                    updated = state.project.copy(
                        bgmVolumeKeyframes = next,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
            }
            AudioAutomationTarget.CLIP -> {
                val clip = state.selectedClip ?: return
                val range = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, clip.id) ?: return
                val localTime = (curPlayhead - range.first).coerceIn(0L, clip.editedDurationMs)
                val next = AudioVolumeEnvelope.removeKeyframeAt(
                    keyframes = clip.volumeKeyframes,
                    timeMs = localTime
                )
                if (next.size == clip.volumeKeyframes.size) return
                recordHistory(actionLabel = "Delete clip keyframe")
                val updatedClips = state.project.clips.map { c ->
                    if (c.id == clip.id) c.copy(volumeKeyframes = next) else c
                }
                applyProjectUpdate(
                    updated = state.project.copy(
                        clips = updatedClips,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    selectClipId = clip.id,
                    rebuildPlayer = true
                )
            }
            AudioAutomationTarget.EXTRA_TRACK -> {
                val track = state.selectedExtraAudioTrack ?: return
                val localTime = (curPlayhead - track.startOffsetMs).coerceIn(0L, track.durationMs)
                val next = AudioVolumeEnvelope.removeKeyframeAt(
                    keyframes = track.volumeKeyframes,
                    timeMs = localTime
                )
                if (next.size == track.volumeKeyframes.size) return
                recordHistory(actionLabel = "Delete audio stem keyframe")
                val updatedTracks = state.project.extraAudioTracks.map { tr ->
                    if (tr.id == track.id) tr.copy(volumeKeyframes = next) else tr
                }
                applyProjectUpdate(
                    updated = state.project.copy(
                        extraAudioTracks = updatedTracks,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
            }
        }
    }

    fun jumpToVolumeKeyframe(previous: Boolean) {
        val state = _uiState.value
        val curPlayhead = _playheadMsFlow.value
        when (state.audioAutomationTarget) {
            AudioAutomationTarget.BGM -> {
                val targetMs = if (previous) {
                    AudioVolumeEnvelope.findPreviousKeyframeTime(state.project.bgmVolumeKeyframes, curPlayhead)
                } else {
                    AudioVolumeEnvelope.findNextKeyframeTime(state.project.bgmVolumeKeyframes, curPlayhead)
                }
                if (targetMs != null) seekTo(targetMs)
            }
            AudioAutomationTarget.CLIP -> {
                val clip = state.selectedClip ?: return
                val range = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, clip.id) ?: return
                val localTime = (curPlayhead - range.first).coerceIn(0L, clip.editedDurationMs)
                val nextLocal = if (previous) {
                    AudioVolumeEnvelope.findPreviousKeyframeTime(clip.volumeKeyframes, localTime)
                } else {
                    AudioVolumeEnvelope.findNextKeyframeTime(clip.volumeKeyframes, localTime)
                }
                if (nextLocal != null) seekTo(range.first + nextLocal)
            }
            AudioAutomationTarget.EXTRA_TRACK -> {
                val track = state.selectedExtraAudioTrack ?: return
                val localTime = (curPlayhead - track.startOffsetMs).coerceIn(0L, track.durationMs)
                val nextLocal = if (previous) {
                    AudioVolumeEnvelope.findPreviousKeyframeTime(track.volumeKeyframes, localTime)
                } else {
                    AudioVolumeEnvelope.findNextKeyframeTime(track.volumeKeyframes, localTime)
                }
                if (nextLocal != null) seekTo(track.startOffsetMs + nextLocal)
            }
        }
    }

    fun applyAudioFadeDurations(
        fadeInMs: Long,
        fadeOutMs: Long,
        fromSlider: Boolean = false
    ) {
        val state = _uiState.value
        val safeIn = fadeInMs.coerceIn(0L, 4_000L)
        val safeOut = fadeOutMs.coerceIn(0L, 4_000L)
        when (state.audioAutomationTarget) {
            AudioAutomationTarget.BGM -> {
                if (state.project.audioTrackUriString.isNullOrBlank()) return
                val totalDur = state.totalDurationMs.coerceAtLeast(600L)
                val baseVol = state.project.audioVolume.coerceIn(0.1f, AudioVolumeEnvelope.MAX_VOLUME)
                val nextKfs = AudioVolumeEnvelope.applyFadeDurations(
                    existing = state.project.bgmVolumeKeyframes,
                    durationMs = totalDur,
                    baseVolume = baseVol,
                    fadeInMs = safeIn,
                    fadeOutMs = safeOut
                )
                recordHistory(
                    actionLabel = "BGM Fades",
                    coalesceKey = if (fromSlider) "bgm_fades" else null
                )
                applyProjectUpdate(
                    updated = state.project.copy(
                        bgmVolumeKeyframes = nextKfs,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
            }
            AudioAutomationTarget.CLIP -> {
                val clip = state.selectedClip ?: return
                val dur = clip.editedDurationMs.coerceAtLeast(400L)
                val baseVol = clip.volume.coerceIn(0.1f, AudioVolumeEnvelope.MAX_VOLUME)
                val nextKfs = AudioVolumeEnvelope.applyFadeDurations(
                    existing = clip.volumeKeyframes,
                    durationMs = dur,
                    baseVolume = baseVol,
                    fadeInMs = safeIn,
                    fadeOutMs = safeOut
                )
                recordHistory(
                    actionLabel = "Clip Fades",
                    coalesceKey = if (fromSlider) "clip_fades_${clip.id}" else null
                )
                val updatedClips = state.project.clips.map { c ->
                    if (c.id == clip.id) {
                        c.copy(
                            volumeKeyframes = nextKfs,
                            fadeInEnabled = safeIn > 0L,
                            fadeOutEnabled = safeOut > 0L,
                            isMuted = false
                        )
                    } else c
                }
                applyProjectUpdate(
                    updated = state.project.copy(
                        clips = updatedClips,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    selectClipId = clip.id,
                    rebuildPlayer = true
                )
            }
            AudioAutomationTarget.EXTRA_TRACK -> {
                val track = state.selectedExtraAudioTrack ?: return
                val dur = track.durationMs.coerceAtLeast(300L)
                val maxFade = (dur * 0.48).toLong().coerceAtLeast(100L)
                val clampedIn = safeIn.coerceIn(0L, maxFade)
                val clampedOut = safeOut.coerceIn(0L, maxFade)
                recordHistory(
                    actionLabel = "Audio Layer Fades",
                    coalesceKey = if (fromSlider) "extra_fades_${track.id}" else null
                )
                val updatedTracks = state.project.extraAudioTracks.map { tr ->
                    if (tr.id == track.id) {
                        tr.copy(fadeInMs = clampedIn, fadeOutMs = clampedOut, isMuted = false)
                    } else tr
                }
                applyProjectUpdate(
                    updated = state.project.copy(
                        extraAudioTracks = updatedTracks,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
            }
        }
    }

    fun applyVolumePreset(presetName: String) {
        val state = _uiState.value
        when (state.audioAutomationTarget) {
            AudioAutomationTarget.BGM -> {
                if (state.project.audioTrackUriString.isNullOrBlank()) {
                    showMessage("Attach a background music track first.")
                    return
                }
                val totalDur = state.totalDurationMs.coerceAtLeast(1_000L)
                val baseVol = state.project.audioVolume.coerceIn(0.2f, 1.5f)
                val newKeyframes = when (presetName) {
                    "fade_in" -> AudioVolumeEnvelope.buildFadeInPreset(totalDur, baseVol)
                    "fade_out" -> AudioVolumeEnvelope.buildFadeOutPreset(totalDur, baseVol)
                    "fade_both" -> AudioVolumeEnvelope.buildFadeInOutPreset(totalDur, baseVol)
                    "auto_duck_voice" -> {
                        val voiceRanges = buildList {
                            state.project.extraAudioTracks.filter { !it.isMuted }.forEach { tr ->
                                val s = tr.startOffsetMs.coerceAtLeast(0L)
                                val e = (s + tr.durationMs.coerceAtLeast(500L)).coerceAtMost(totalDur)
                                if (e > s) add(s..e)
                            }
                            if (isEmpty()) {
                                // Fall back to unmuted video clip segments so 1-tap Auto-Duck always helps dialogue clips
                                var cursor = 0L
                                state.project.clips.forEach { clip ->
                                    val end = (cursor + clip.editedDurationMs).coerceAtMost(totalDur)
                                    if (!clip.isImage && !clip.isMuted && end > cursor) {
                                        add(cursor..end)
                                    }
                                    cursor = end
                                }
                            }
                        }
                        AudioVolumeEnvelope.buildAutoDuckKeyframes(
                            voiceRanges = voiceRanges,
                            totalDurationMs = totalDur,
                            normalVolume = baseVol,
                            duckVolume = (baseVol * 0.24f).coerceIn(0.10f, 0.28f)
                        )
                    }
                    "duck_clip" -> {
                        val selected = state.selectedClip
                        val range = selected?.let { AudioVolumeEnvelope.clipTimelineRangeMs(state.project, it.id) }
                        val (duckStart, duckEnd) = if (range != null && (range.last - range.first) < totalDur - 600L) {
                            range.first to range.last
                        } else {
                            val center = _playheadMsFlow.value.coerceIn(600L, (totalDur - 600L).coerceAtLeast(600L))
                            val halfWin = (totalDur / 5L).coerceIn(600L, 1_500L)
                            (center - halfWin).coerceAtLeast(300L) to (center + halfWin).coerceAtMost((totalDur - 300L).coerceAtLeast(600L))
                        }
                        AudioVolumeEnvelope.buildDuckingPreset(
                            existing = state.project.bgmVolumeKeyframes,
                            duckStartMs = duckStart,
                            duckEndMs = duckEnd,
                            normalVolume = baseVol,
                            duckVolume = (baseVol * 0.28f).coerceIn(0.12f, 0.30f),
                            totalDurationMs = totalDur
                        )
                    }
                    else -> emptyList()
                }
                val label = when (presetName) {
                    "fade_in" -> "BGM Fade In"
                    "fade_out" -> "BGM Fade Out"
                    "fade_both" -> "BGM Fade In & Out"
                    "auto_duck_voice" -> "Auto-Duck Under Voice"
                    "duck_clip" -> "BGM Ducking"
                    else -> "Reset BGM curve"
                }
                recordHistory(actionLabel = label)
                applyProjectUpdate(
                    updated = state.project.copy(
                        bgmVolumeKeyframes = newKeyframes,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
                showMessage("Applied $label")
            }
            AudioAutomationTarget.CLIP -> {
                val clip = state.selectedClip ?: return
                val dur = clip.editedDurationMs.coerceAtLeast(600L)
                val baseVol = clip.volume.coerceIn(0.2f, 1.5f)
                val newKeyframes = when (presetName) {
                    "fade_in" -> AudioVolumeEnvelope.buildFadeInPreset(dur, baseVol)
                    "fade_out" -> AudioVolumeEnvelope.buildFadeOutPreset(dur, baseVol)
                    "fade_both" -> AudioVolumeEnvelope.buildFadeInOutPreset(dur, baseVol)
                    "duck_clip" -> AudioVolumeEnvelope.buildDuckingPreset(
                        existing = clip.volumeKeyframes,
                        duckStartMs = (dur * 0.25).toLong(),
                        duckEndMs = (dur * 0.75).toLong(),
                        normalVolume = baseVol,
                        duckVolume = (baseVol * 0.25f).coerceIn(0.12f, 0.30f),
                        totalDurationMs = dur
                    )
                    else -> emptyList()
                }
                val label = when (presetName) {
                    "fade_in" -> "Clip Fade In"
                    "fade_out" -> "Clip Fade Out"
                    "fade_both" -> "Clip Fade In & Out"
                    "duck_clip" -> "Clip Audio Dip"
                    else -> "Reset clip curve"
                }
                recordHistory(actionLabel = label)
                val updatedClips = state.project.clips.map { c ->
                    if (c.id == clip.id) {
                        c.copy(
                            volumeKeyframes = newKeyframes,
                            isMuted = false,
                            fadeInEnabled = presetName == "fade_in" || presetName == "fade_both",
                            fadeOutEnabled = presetName == "fade_out" || presetName == "fade_both"
                        )
                    } else c
                }
                applyProjectUpdate(
                    updated = state.project.copy(
                        clips = updatedClips,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    selectClipId = clip.id,
                    rebuildPlayer = true
                )
                showMessage("Applied $label")
            }
            AudioAutomationTarget.EXTRA_TRACK -> {
                val track = state.selectedExtraAudioTrack ?: return
                val dur = track.durationMs.coerceAtLeast(400L)
                val baseVol = track.volume.coerceIn(0.2f, 1.5f)
                val defaultFade = (dur / 3L).coerceIn(250L, 1_200L)
                var nextFadeIn = track.fadeInMs
                var nextFadeOut = track.fadeOutMs
                var nextKeyframes = track.volumeKeyframes
                when (presetName) {
                    "fade_in" -> {
                        nextFadeIn = defaultFade
                        nextFadeOut = 0L
                    }
                    "fade_out" -> {
                        nextFadeIn = 0L
                        nextFadeOut = defaultFade
                    }
                    "fade_both" -> {
                        nextFadeIn = defaultFade
                        nextFadeOut = defaultFade
                    }
                    "duck_clip" -> {
                        nextKeyframes = AudioVolumeEnvelope.buildDuckingPreset(
                            existing = track.volumeKeyframes,
                            duckStartMs = (dur * 0.25).toLong(),
                            duckEndMs = (dur * 0.75).toLong(),
                            normalVolume = baseVol,
                            duckVolume = (baseVol * 0.28f).coerceIn(0.12f, 0.30f),
                            totalDurationMs = dur
                        )
                    }
                    else -> {
                        nextFadeIn = 0L
                        nextFadeOut = 0L
                        nextKeyframes = emptyList()
                    }
                }
                val label = when (presetName) {
                    "fade_in" -> "Audio Layer Fade In"
                    "fade_out" -> "Audio Layer Fade Out"
                    "fade_both" -> "Audio Layer Fade In & Out"
                    "duck_clip" -> "Audio Layer Dip"
                    else -> "Reset Audio Layer Curve"
                }
                recordHistory(actionLabel = label)
                val updatedTracks = state.project.extraAudioTracks.map { tr ->
                    if (tr.id == track.id) {
                        tr.copy(
                            fadeInMs = nextFadeIn,
                            fadeOutMs = nextFadeOut,
                            volumeKeyframes = nextKeyframes,
                            isMuted = false
                        )
                    } else tr
                }
                applyProjectUpdate(
                    updated = state.project.copy(
                        extraAudioTracks = updatedTracks,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
                showMessage("Applied $label")
            }
        }
    }

    fun openTransitionEditor(afterClipId: String) {
        val seamMs = computeSeamPositionMs(afterClipId)
        _uiState.update {
            it.copy(
                activeTool = EditorTool.TRANSITIONS,
                selectedTransitionAfterClipId = afterClipId,
                selectedClipId = afterClipId,
                project = it.project.copy(selectedClipId = afterClipId)
            )
        }
        if (seamMs != null) {
            seekTo(seamMs)
        }
    }

    fun selectTransitionJunction(afterClipId: String) {
        val seamMs = computeSeamPositionMs(afterClipId)
        _uiState.update {
            it.copy(
                selectedTransitionAfterClipId = afterClipId,
                selectedClipId = afterClipId,
                project = it.project.copy(selectedClipId = afterClipId)
            )
        }
        if (seamMs != null) {
            seekTo(seamMs)
        }
    }

    fun setTransitionCategory(category: String) {
        _uiState.update { it.copy(transitionCategory = category) }
    }

    fun updateTransition(
        afterClipId: String,
        preset: TransitionPreset,
        durationMs: Long? = null,
        easing: TransitionEasing? = null,
        intensity: Float? = null,
        edgeSoftness: Float? = null
    ) {
        val state = _uiState.value
        val clips = state.project.clips
        val idx = clips.indexOfFirst { it.id == afterClipId }
        if (idx < 0 || idx >= clips.lastIndex) return

        val targetClip = clips[idx]
        val prev = targetClip.transitionOut
        val clampedDuration = (durationMs ?: prev.durationMs).coerceIn(200L, 2000L)
        val resolvedEasing = easing ?: prev.easing
        val resolvedIntensity = (intensity ?: prev.intensity).coerceIn(0.25f, 1.50f)
        val resolvedSoftness = (edgeSoftness ?: prev.edgeSoftness).coerceIn(0.01f, 0.22f)
        val newConfig = TransitionConfig(
            preset = preset,
            durationMs = clampedDuration,
            easing = resolvedEasing,
            intensity = resolvedIntensity,
            edgeSoftness = resolvedSoftness
        )
        if (newConfig == prev) return

        val isSliderTweak = preset == prev.preset && (durationMs != null || intensity != null || edgeSoftness != null)
        val durSec = String.format(java.util.Locale.US, "%.1fs", clampedDuration / 1000.0)
        val label = if (preset == TransitionPreset.NONE) {
            "Remove transition (Cut ${idx + 1})"
        } else {
            "Transition ${preset.displayName} ($durSec)"
        }
        recordHistory(
            actionLabel = label,
            coalesceKey = if (isSliderTweak) "transition_tweak_$afterClipId" else null,
            category = EditOperationCategory.TRANSITION
        )

        val updatedClips = clips.mapIndexed { i, clip ->
            if (i == idx) clip.copy(transitionOut = newConfig) else clip
        }
        applyProjectUpdate(
            updated = state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            selectClipId = afterClipId,
            rebuildPlayer = true
        )
        if (newConfig.isActive) {
            viewModelScope.launch(safeCoroutineHandler) {
                com.example.media.TransitionBoundaryFrameCache.warmForClips(appContext, updatedClips)
            }
        }
    }

    fun applyTransitionToAll(preset: TransitionPreset, durationMs: Long) {
        val activeIdx = _uiState.value.project.clips.indexOfFirst { it.id == _uiState.value.activeTransitionAfterClipId }
        val activeCfg = _uiState.value.project.clips.getOrNull(activeIdx)?.transitionOut
        applyTransitionConfigToAll(
            TransitionConfig(
                preset = preset,
                durationMs = durationMs.coerceIn(200L, 2000L),
                easing = activeCfg?.easing ?: TransitionEasing.SMOOTH,
                intensity = activeCfg?.intensity ?: 1.0f,
                edgeSoftness = activeCfg?.edgeSoftness ?: 0.06f
            )
        )
    }

    fun applyTransitionConfigToAll(config: TransitionConfig) {
        val state = _uiState.value
        val clips = state.project.clips
        if (clips.size < 2) return
        val clamped = config.copy(
            durationMs = config.durationMs.coerceIn(200L, 2000L),
            intensity = config.intensity.coerceIn(0.25f, 1.50f),
            edgeSoftness = config.edgeSoftness.coerceIn(0.01f, 0.22f)
        )
        val label = if (clamped.preset == TransitionPreset.NONE) {
            "Clear all transitions"
        } else {
            "Transition all (${clamped.preset.displayName})"
        }
        recordHistory(actionLabel = label, category = EditOperationCategory.TRANSITION)
        val updatedClips = clips.mapIndexed { i, clip ->
            if (i < clips.lastIndex) clip.copy(transitionOut = clamped)
            else clip.copy(transitionOut = TransitionConfig())
        }
        applyProjectUpdate(
            updated = state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        if (clamped.isActive) {
            viewModelScope.launch(safeCoroutineHandler) {
                com.example.media.TransitionBoundaryFrameCache.warmForClips(appContext, updatedClips)
            }
        }
        showMessage(
            if (clamped.preset == TransitionPreset.NONE) "Cleared transitions on all cuts"
            else "Applied ${clamped.preset.displayName} to all cuts"
        )
    }

    fun previewTransitionAt(afterClipId: String) {
        val clips = _uiState.value.project.clips
        val idx = clips.indexOfFirst { it.id == afterClipId }
        if (idx < 0 || idx >= clips.lastIndex) return
        val seamMs = computeSeamPositionMs(afterClipId) ?: return
        val halfDur = (clips[idx].transitionOut.durationMs / 2L).coerceAtLeast(300L)
        val startMs = (seamMs - halfDur - 400L).coerceAtLeast(0L)
        seekTo(startMs)
        val player = compositionPlayer ?: return
        runCatching {
            player.seekTo(startMs)
            player.play()
        }
    }

    private fun computeSeamPositionMs(afterClipId: String): Long? {
        val clips = _uiState.value.project.clips
        var cursor = 0L
        for (i in 0 until clips.lastIndex) {
            cursor += clips[i].editedDurationMs
            if (clips[i].id == afterClipId) return cursor
        }
        return null
    }

    fun splitAtPlayhead() {
        val state = _uiState.value
        val clips = state.project.clips
        if (clips.isEmpty()) {
            showMessage("Add a video clip first to split.")
            return
        }

        val playhead = _playheadMsFlow.value
        var cursor = 0L
        var targetIndex = -1
        var offsetInClipEdited = 0L

        for (i in clips.indices) {
            val dur = clips[i].editedDurationMs
            if (playhead >= cursor && playhead <= cursor + dur) {
                targetIndex = i
                offsetInClipEdited = playhead - cursor
                break
            }
            cursor += dur
        }

        if (targetIndex == -1) {
            targetIndex = clips.lastIndex
            offsetInClipEdited = clips[targetIndex].editedDurationMs / 2L
        }

        val targetClip = clips[targetIndex]
        val rawOffset = (offsetInClipEdited * targetClip.effectivePlaybackSpeed).toLong()
        val splitPointRaw = (targetClip.trimStartMs + rawOffset)
            .coerceIn(targetClip.trimStartMs, targetClip.trimEndMs)

        // Ensure both halves have at least 350ms
        val minMargin = 350L
        if (splitPointRaw - targetClip.trimStartMs < minMargin ||
            targetClip.trimEndMs - splitPointRaw < minMargin
        ) {
            showMessage("Move playhead further inside the clip to split.")
            return
        }

        val splitSec = String.format(java.util.Locale.US, "%.1fs", playhead / 1000.0)
        recordHistory(
            actionLabel = "Split clip @ $splitSec",
            category = EditOperationCategory.SPLIT
        )

        val (firstKfs, secondKfs) = AudioVolumeEnvelope.splitClipKeyframes(
            keyframes = targetClip.volumeKeyframes,
            splitOffsetEditedMs = offsetInClipEdited,
            fallbackVolume = targetClip.volume
        )
        val (firstTransformKfs, secondTransformKfs) = TransformKeyframeEngine.splitClipKeyframes(
            keyframes = targetClip.transformKeyframes,
            splitOffsetEditedMs = offsetInClipEdited
        )
        val (firstStabSamples, secondStabSamples) = StabilizationTrajectoryMath.splitSamples(
            samples = targetClip.stabilization.samples,
            splitPointRawMs = splitPointRaw
        )

        val firstHalf = targetClip.copy(
            trimEndMs = splitPointRaw,
            transitionOut = TransitionConfig(),
            volumeKeyframes = firstKfs,
            transformKeyframes = firstTransformKfs,
            stabilization = targetClip.stabilization.copy(samples = firstStabSamples)
        )
        val secondHalf = targetClip.copy(
            id = UUID.randomUUID().toString(),
            trimStartMs = splitPointRaw,
            trimEndMs = targetClip.trimEndMs,
            volumeKeyframes = secondKfs,
            transformKeyframes = secondTransformKfs,
            stabilization = targetClip.stabilization.copy(samples = secondStabSamples)
        )

        val newClips = clips.toMutableList().apply {
            removeAt(targetIndex)
            add(targetIndex, firstHalf)
            add(targetIndex + 1, secondHalf)
        }.mapIndexed { idx, c -> c.copy(orderIndex = idx) }

        val updated = state.project.copy(
            clips = newClips,
            updatedAtMs = System.currentTimeMillis()
        )
        applyProjectUpdate(updated, selectClipId = secondHalf.id, rebuildPlayer = true)
        showMessage("Clip split")
    }

    // --- Transform Keyframe Animation (Scale, Position X/Y, Opacity, Rotation) ---

    fun upsertTransformKeyframeAtPlayhead(
        scale: Float,
        positionX: Float,
        positionY: Float,
        opacity: Float,
        rotationDegrees: Float = 0.0f,
        fromSlider: Boolean = false
    ) {
        val state = _uiState.value
        val clip = state.selectedClip ?: run {
            showMessage("Select a clip first.")
            return
        }
        val range = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, clip.id) ?: return
        val localTime = (_playheadMsFlow.value - range.first).coerceIn(0L, clip.editedDurationMs)
        val updatedKfs = TransformKeyframeEngine.upsertKeyframe(
            keyframes = clip.transformKeyframes,
            timeMs = localTime,
            scale = scale,
            positionX = positionX,
            positionY = positionY,
            opacity = opacity,
            maxDurationMs = clip.editedDurationMs,
            rotationDegrees = rotationDegrees
        )
        if (updatedKfs == clip.transformKeyframes) return
        recordHistory(
            actionLabel = "Motion keyframe",
            coalesceKey = if (fromSlider) "tf_kf_${clip.id}_${localTime / 200L}" else null,
            category = EditOperationCategory.EFFECT
        )
        val updatedClips = state.project.clips.map { c ->
            if (c.id == clip.id) c.copy(transformKeyframes = updatedKfs) else c
        }
        applyProjectUpdate(
            updated = state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            selectClipId = clip.id,
            rebuildPlayer = true
        )
    }

    fun deleteTransformKeyframeAtPlayhead() {
        val state = _uiState.value
        val clip = state.selectedClip ?: return
        val range = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, clip.id) ?: return
        val localTime = (_playheadMsFlow.value - range.first).coerceIn(0L, clip.editedDurationMs)
        val next = TransformKeyframeEngine.removeKeyframeAt(clip.transformKeyframes, localTime)
        if (next.size == clip.transformKeyframes.size) return
        recordHistory(actionLabel = "Delete motion keyframe", category = EditOperationCategory.EFFECT)
        val updatedClips = state.project.clips.map { c ->
            if (c.id == clip.id) c.copy(transformKeyframes = next) else c
        }
        applyProjectUpdate(
            updated = state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            selectClipId = clip.id,
            rebuildPlayer = true
        )
    }

    fun jumpToTransformKeyframe(previous: Boolean) {
        val state = _uiState.value
        val clip = state.selectedClip ?: return
        val range = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, clip.id) ?: return
        val localTime = (_playheadMsFlow.value - range.first).coerceIn(0L, clip.editedDurationMs)
        val targetLocal = if (previous) {
            TransformKeyframeEngine.findPreviousKeyframeTime(clip.transformKeyframes, localTime)
        } else {
            TransformKeyframeEngine.findNextKeyframeTime(clip.transformKeyframes, localTime)
        }
        if (targetLocal != null) {
            seekTo(range.first + targetLocal)
        }
    }

    fun applyTransformPreset(presetId: String) {
        val state = _uiState.value
        val clip = state.selectedClip ?: return
        val dur = clip.editedDurationMs.coerceAtLeast(600L)
        val newKfs = when (presetId) {
            "zoom_in" -> TransformKeyframeEngine.buildZoomInPreset(dur)
            "ken_burns" -> TransformKeyframeEngine.buildKenBurnsPanPreset(dur)
            "fade_reveal" -> TransformKeyframeEngine.buildFadeRevealPreset(dur)
            "pop_in" -> TransformKeyframeEngine.buildPopInPreset(dur)
            "spin_reveal" -> TransformKeyframeEngine.buildSpinRevealPreset(dur)
            else -> emptyList()
        }
        val label = when (presetId) {
            "zoom_in" -> "Zoom In motion"
            "ken_burns" -> "Ken Burns pan"
            "fade_reveal" -> "Fade Reveal motion"
            "pop_in" -> "Pop In motion"
            "spin_reveal" -> "Spin Reveal motion"
            else -> "Reset motion keyframes"
        }
        recordHistory(actionLabel = label, category = EditOperationCategory.EFFECT)
        val updatedClips = state.project.clips.map { c ->
            if (c.id == clip.id) c.copy(transformKeyframes = newKfs) else c
        }
        applyProjectUpdate(
            updated = state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            selectClipId = clip.id,
            rebuildPlayer = true
        )
        showMessage("Applied $label")
    }

    // --- Picture-in-Picture (PiP) Overlay Track ---

    fun importOverlayMediaUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val currentProject = _uiState.value.project
        if (currentProject.clips.isEmpty()) {
            showMessage("Add a main timeline clip first, then add PiP overlays.")
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isImportingMedia = true) }
            val startAtMs = _playheadMsFlow.value.coerceIn(
                0L,
                (currentProject.totalDurationMs - 400L).coerceAtLeast(0L)
            )
            val newOverlays = mutableListOf<OverlayClipSegment>()
            var nextIndex = currentProject.overlayClips.size

            // Cascade default positions when stacking multiple PiP overlays simultaneously
            val cornerOffsets = listOf(
                0.46f to 0.46f,
                -0.46f to 0.46f,
                0.46f to -0.46f,
                -0.46f to -0.46f
            )

            for (uri in uris) {
                val clip = LocalMediaFactory.importMediaUri(
                    context = appContext,
                    sourceUri = uri,
                    projectId = currentProject.id,
                    orderIndex = nextIndex
                )
                if (clip != null) {
                    val (posX, posY) = cornerOffsets[nextIndex % cornerOffsets.size]
                    val maxDur = (currentProject.totalDurationMs - startAtMs).coerceAtLeast(500L)
                    val trimEnd = clip.sourceDurationMs.coerceAtMost(maxDur).coerceAtLeast(400L)
                    newOverlays.add(
                        OverlayClipSegment(
                            id = UUID.randomUUID().toString(),
                            projectId = currentProject.id,
                            orderIndex = nextIndex,
                            uriString = clip.uriString,
                            displayName = clip.displayName,
                            isImage = clip.isImage,
                            sourceDurationMs = clip.sourceDurationMs,
                            trimStartMs = 0L,
                            trimEndMs = trimEnd,
                            timelineStartMs = startAtMs,
                            scale = 0.42f,
                            positionX = posX,
                            positionY = posY,
                            opacity = 1.0f,
                            isMuted = true,
                            thumbnails = clip.thumbnails
                        )
                    )
                    nextIndex++
                }
            }

            if (newOverlays.isNotEmpty()) {
                val label = if (newOverlays.size == 1) "Add PiP overlay" else "Add ${newOverlays.size} PiP overlays"
                recordHistory(actionLabel = label, category = EditOperationCategory.CLIP)
                val updated = _uiState.value.project.copy(
                    overlayClips = _uiState.value.project.overlayClips + newOverlays,
                    updatedAtMs = System.currentTimeMillis()
                )
                val newestId = newOverlays.last().id
                _uiState.update { it.copy(selectedOverlayId = newestId, activeTool = EditorTool.PIP_OVERLAY) }
                applyProjectUpdate(updated, rebuildPlayer = true)
                showMessage(if (newOverlays.size == 1) "Overlay added" else "Overlays added")
            } else {
                showMessage("Could not read selected PiP media.")
            }
            _uiState.update { it.copy(isImportingMedia = false) }
        }
    }

    fun addOverlayFromSelectedClip() {
        val state = _uiState.value
        val clip = state.selectedClip ?: run {
            showMessage("Add a timeline clip first.")
            return
        }
        val current = state.project
        val nextIndex = current.overlayClips.size
        val cornerOffsets = listOf(
            0.46f to 0.46f,
            -0.46f to 0.46f,
            0.46f to -0.46f,
            -0.46f to -0.46f
        )
        val (posX, posY) = cornerOffsets[nextIndex % cornerOffsets.size]
        val startAtMs = _playheadMsFlow.value.coerceIn(0L, (current.totalDurationMs - 400L).coerceAtLeast(0L))
        val overlay = OverlayClipSegment(
            id = UUID.randomUUID().toString(),
            projectId = current.id,
            orderIndex = nextIndex,
            uriString = clip.uriString,
            displayName = "PiP ${clip.displayName}",
            isImage = clip.isImage,
            sourceDurationMs = clip.sourceDurationMs,
            trimStartMs = clip.trimStartMs,
            trimEndMs = clip.trimEndMs,
            timelineStartMs = startAtMs,
            scale = 0.42f,
            positionX = posX,
            positionY = posY,
            opacity = 1.0f,
            isMuted = true,
            thumbnails = clip.thumbnails,
            waveformPeaks = clip.waveformPeaks
        )
        recordHistory(actionLabel = "Stack clip as PiP", category = EditOperationCategory.CLIP)
        val updated = current.copy(
            overlayClips = current.overlayClips + overlay,
            updatedAtMs = System.currentTimeMillis()
        )
        _uiState.update { it.copy(selectedOverlayId = overlay.id, activeTool = EditorTool.PIP_OVERLAY) }
        applyProjectUpdate(updated, rebuildPlayer = true)
        showMessage("Stacked ${clip.displayName} on PiP track")
    }

    fun selectOverlayClip(overlayId: String?) {
        _uiState.update {
            it.copy(
                selectedOverlayId = overlayId,
                activeTool = if (overlayId != null && it.activeTool == null) EditorTool.PIP_OVERLAY else it.activeTool
            )
        }
    }

    fun updateSelectedOverlayTransform(
        scale: Float? = null,
        positionX: Float? = null,
        positionY: Float? = null,
        opacity: Float? = null,
        fromGestureOrSlider: Boolean = true
    ) {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        val next = target.copy(
            scale = (scale ?: target.scale).coerceIn(0.18f, 1.0f),
            positionX = (positionX ?: target.positionX).coerceIn(-0.92f, 0.92f),
            positionY = (positionY ?: target.positionY).coerceIn(-0.92f, 0.92f),
            opacity = (opacity ?: target.opacity).coerceIn(0.05f, 1.0f)
        )
        if (next == target) return
        recordHistory(
            actionLabel = "Resize / Move PiP",
            coalesceKey = if (fromGestureOrSlider) "pip_tf_${target.id}" else null,
            category = EditOperationCategory.EFFECT
        )
        val updatedOverlays = state.project.overlayClips.map { ov ->
            if (ov.id == target.id) next else ov
        }
        applyProjectUpdate(
            updated = state.project.copy(overlayClips = updatedOverlays, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun applyOverlayLayoutPreset(presetId: String) {
        val target = _uiState.value.selectedOverlay ?: return
        val (s, px, py) = when (presetId) {
            "top_right" -> Triple(0.40f, 0.50f, 0.50f)
            "top_left" -> Triple(0.40f, -0.50f, 0.50f)
            "bottom_right" -> Triple(0.40f, 0.50f, -0.50f)
            "bottom_left" -> Triple(0.40f, -0.50f, -0.50f)
            "split_right" -> Triple(0.50f, 0.50f, 0.0f)
            "split_left" -> Triple(0.50f, -0.50f, 0.0f)
            "split_top" -> Triple(0.50f, 0.0f, 0.50f)
            else -> Triple(0.55f, 0.0f, 0.0f)
        }
        updateSelectedOverlayTransform(
            scale = s,
            positionX = px,
            positionY = py,
            opacity = target.opacity,
            fromGestureOrSlider = false
        )
    }

    /**
     * Multi-Cam B-Cam Audio Sync: cross-correlates selected PiP/B-Cam overlay waveform
     * against the primary A-Cam timeline clip to align camera angles cleanly.
     */
    fun autoSyncSelectedOverlayWithMainAudio() {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        val refClip = state.project.clips.firstOrNull() ?: run {
            showMessage("Add a main video clip first to sync B-Cam.")
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            val refPeaks = if (refClip.waveformPeaks.isNotEmpty()) {
                refClip.waveformPeaks
            } else {
                AudioWaveformExtractor.extractWaveform(appContext, refClip.playbackUriString)
            }
            val tgtPeaks = AudioWaveformExtractor.extractWaveform(appContext, target.uriString)
            val offsetMs = com.example.audio.MultiTrackAudioSync.findBestOffsetMs(
                referencePeaks = refPeaks,
                targetPeaks = tgtPeaks,
                referenceDurationMs = state.project.totalDurationMs.coerceAtLeast(refClip.editedDurationMs),
                targetDurationMs = target.editedDurationMs
            )
            updateSelectedOverlayTiming(timelineStartMs = offsetMs, fromSlider = false)
            showMessage("Multi-Cam B-Cam synced at ${offsetMs}ms")
        }
    }

    fun updateSelectedOverlayTiming(
        timelineStartMs: Long? = null,
        durationMs: Long? = null,
        fromSlider: Boolean = true
    ) {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        val totalDur = state.totalDurationMs.coerceAtLeast(1_000L)
        val safeStart = (timelineStartMs ?: target.timelineStartMs).coerceIn(0L, (totalDur - 400L).coerceAtLeast(0L))
        val maxClipSpan = (target.sourceDurationMs - target.trimStartMs).coerceAtLeast(400L)
        val desiredDur = (durationMs ?: target.editedDurationMs).coerceIn(400L, maxClipSpan)
        val nextTrimEnd = (target.trimStartMs + desiredDur).coerceAtMost(target.sourceDurationMs)
        val next = target.copy(
            timelineStartMs = safeStart,
            trimEndMs = nextTrimEnd
        )
        if (next == target) return
        recordHistory(
            actionLabel = "Move PiP timing",
            coalesceKey = if (fromSlider) "pip_time_${target.id}" else null,
            category = EditOperationCategory.TRIM
        )
        val updatedOverlays = state.project.overlayClips.map { ov ->
            if (ov.id == target.id) next else ov
        }
        applyProjectUpdate(
            updated = state.project.copy(overlayClips = updatedOverlays, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun toggleSelectedOverlayMute() {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        recordHistory(
            actionLabel = if (target.isMuted) "Unmute PiP" else "Mute PiP",
            category = EditOperationCategory.AUDIO
        )
        val updatedOverlays = state.project.overlayClips.map { ov ->
            if (ov.id == target.id) ov.copy(isMuted = !ov.isMuted) else ov
        }
        applyProjectUpdate(
            updated = state.project.copy(overlayClips = updatedOverlays, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun bringSelectedOverlayToFront() {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        val others = state.project.overlayClips.filterNot { it.id == target.id }
        val reordered = (others + target).mapIndexed { idx, ov -> ov.copy(orderIndex = idx) }
        recordHistory(actionLabel = "Bring PiP to front", category = EditOperationCategory.CLIP)
        applyProjectUpdate(
            updated = state.project.copy(overlayClips = reordered, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage("Brought ${target.displayName} to top layer")
    }

    fun deleteSelectedOverlayClip() {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        recordHistory(actionLabel = "Remove PiP overlay", category = EditOperationCategory.CLIP)
        val remaining = state.project.overlayClips
            .filterNot { it.id == target.id }
            .mapIndexed { idx, ov -> ov.copy(orderIndex = idx) }
        _uiState.update { it.copy(selectedOverlayId = remaining.lastOrNull()?.id) }
        applyProjectUpdate(
            updated = state.project.copy(overlayClips = remaining, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage("Removed PiP overlay")
    }

    fun updateSelectedClipSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 4.0f)
        val formatted = String.format(java.util.Locale.US, "%.2fx", clamped)
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Speed $formatted",
            coalesceKeyForClip = { "speed_${it.id}" }
        ) { clip ->
            clip.copy(speed = clamped)
        }
    }

    fun updateSelectedClipTrim(trimStartMs: Long, trimEndMs: Long) {
        val selected = _uiState.value.selectedClip ?: return
        val srcDur = selected.sourceDurationMs.coerceAtLeast(400L)
        val safeStart = trimStartMs.coerceIn(0L, (srcDur - 400L).coerceAtLeast(0L))
        val safeEnd = trimEndMs.coerceIn((safeStart + 400L).coerceAtMost(srcDur), srcDur)
        val rangeLabel = String.format(
            java.util.Locale.US,
            "Trim clip (%.1fs–%.1fs)",
            safeStart / 1000.0,
            safeEnd / 1000.0
        )
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = rangeLabel,
            coalesceKeyForClip = { "trim_${it.id}" }
        ) { clip ->
            clip.copy(trimStartMs = safeStart, trimEndMs = safeEnd)
        }
    }

    fun updateSelectedClipFilter(preset: ColorFilterPreset, intensity: Float? = null) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Filter ${preset.displayName}",
            coalesceKeyForClip = { clip ->
                if (intensity != null && preset == clip.filterPreset) "filter_intensity_${clip.id}" else null
            }
        ) { clip ->
            clip.copy(
                filterPreset = preset,
                filterIntensity = intensity ?: clip.filterIntensity
            )
        }
    }

    fun updateSelectedClipEffect(effect: VisualEffectPreset) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Effect ${effect.displayName}"
        ) { clip ->
            clip.copy(effectPreset = effect)
        }
    }

    fun updateSelectedClipChromaKey(transform: (ChromaKeyConfig) -> ChromaKeyConfig) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Chroma Key",
            coalesceKeyForClip = { "chroma_${it.id}" }
        ) { clip ->
            clip.copy(chromaKey = transform(clip.chromaKey))
        }
    }

    fun toggleChromaEyedropper(active: Boolean) {
        if (!active) {
            _uiState.update { it.copy(isChromaEyedropperActive = false, eyedropperFrameBitmap = null) }
            return
        }
        val state = _uiState.value
        val clip = state.selectedClip ?: run {
            showMessage("Select a clip first to sample a key color.")
            return
        }
        _compositionPlayer?.pause()
        val range = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, clip.id)
        val curPlayhead = _playheadMsFlow.value
        val editedOffsetMs = if (range != null && curPlayhead in range) {
            (curPlayhead - range.first).coerceAtLeast(0L)
        } else {
            clip.editedDurationMs / 2L
        }
        val safeTrimStart = clip.trimStartMs.coerceAtLeast(0L)
        val safeTrimEnd = clip.trimEndMs.coerceAtLeast(safeTrimStart)
        val rawFrameMs = (safeTrimStart + (editedOffsetMs * clip.speed).toLong())
            .coerceIn(safeTrimStart, safeTrimEnd)

        _uiState.update { it.copy(isChromaEyedropperActive = true) }
        viewModelScope.launch(safeCoroutineHandler) {
            val frame = VideoFrameColorSampler.extractFrameAtMs(
                context = appContext,
                uriString = clip.uriString,
                isImage = clip.isImage,
                frameTimeMs = rawFrameMs
            ) ?: clip.thumbnails.firstOrNull()
            _uiState.update { cur ->
                if (cur.isChromaEyedropperActive) cur.copy(eyedropperFrameBitmap = frame) else cur
            }
            if (frame == null) {
                showMessage("Could not grab frame; use the color wheel below.")
                _uiState.update { it.copy(isChromaEyedropperActive = false) }
            }
        }
    }

    fun pickChromaKeyColorHex(argbHex: Long, closeEyedropper: Boolean = true) {
        val opaqueHex = (0xFF000000L or (argbHex and 0x00FFFFFFL))
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Pick key color ${ChromaKeyMath.formatHexRgb(opaqueHex)}",
            coalesceKeyForClip = { if (closeEyedropper) null else "chroma_pick_${it.id}" }
        ) { clip ->
            clip.copy(
                chromaKey = clip.chromaKey.copy(
                    enabled = true,
                    keyColor = ChromaKeyColor.CUSTOM,
                    customKeyColorHex = opaqueHex
                )
            )
        }
        if (closeEyedropper) {
            _uiState.update { it.copy(isChromaEyedropperActive = false, eyedropperFrameBitmap = null) }
            showMessage("Key color updated")
        }
    }

    // --- Text Overlay Title Generator (Fonts, Colors, Outlines, Entry/Exit Animations) ---

    fun addTextOverlay(templateId: String = "default") {
        val state = _uiState.value
        val project = state.project
        if (project.clips.isEmpty()) {
            showMessage("Add a video or photo clip first to place a title.")
            return
        }
        val totalDur = project.totalDurationMs.coerceAtLeast(1_000L)
        val startMs = _playheadMsFlow.value.coerceIn(0L, (totalDur - 500L).coerceAtLeast(0L))
        val newItem = TextOverlayEngine.buildTemplate(
            templateId = templateId,
            projectId = project.id,
            orderIndex = project.textOverlays.size,
            startTimeMs = startMs,
            maxTimelineMs = totalDur
        )
        recordHistory(actionLabel = "Add title overlay", category = EditOperationCategory.EFFECT)
        val updated = project.copy(
            textOverlays = project.textOverlays + newItem,
            updatedAtMs = System.currentTimeMillis()
        )
        _uiState.update {
            it.copy(
                selectedTextOverlayId = newItem.id,
                activeTool = EditorTool.TEXT_OVERLAY
            )
        }
        applyProjectUpdate(updated, rebuildPlayer = true)
        showMessage("Added title \"${newItem.text.take(18)}\"")
    }

    fun selectTextOverlay(textOverlayId: String?) {
        _uiState.update {
            it.copy(
                selectedTextOverlayId = textOverlayId,
                activeTool = if (textOverlayId != null && it.activeTool == null) EditorTool.TEXT_OVERLAY else it.activeTool
            )
        }
    }

    fun updateSelectedTextOverlay(
        coalesceKeySuffix: String? = null,
        actionLabel: String = "Edit title",
        transform: (TextOverlayItem) -> TextOverlayItem
    ) {
        val state = _uiState.value
        val target = state.selectedTextOverlay ?: return
        val next = transform(target)
        if (next == target) return
        recordHistory(
            actionLabel = actionLabel,
            coalesceKey = coalesceKeySuffix?.let { "text_${target.id}_$it" },
            category = EditOperationCategory.EFFECT
        )
        val updatedList = state.project.textOverlays.map { item ->
            if (item.id == target.id) next else item
        }
        applyProjectUpdate(
            updated = state.project.copy(textOverlays = updatedList, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun updateTextOverlayTiming(
        textOverlayId: String,
        startTimeMs: Long? = null,
        durationMs: Long? = null,
        fromSlider: Boolean = true
    ) {
        val state = _uiState.value
        val target = state.project.textOverlays.find { it.id == textOverlayId } ?: return
        val totalDur = state.totalDurationMs.coerceAtLeast(1_000L)
        val safeStart = (startTimeMs ?: target.startTimeMs).coerceIn(0L, (totalDur - 400L).coerceAtLeast(0L))
        val maxSpan = (totalDur - safeStart).coerceAtLeast(400L)
        val safeDur = (durationMs ?: target.durationMs).coerceIn(400L, maxSpan)
        val next = target.copy(startTimeMs = safeStart, durationMs = safeDur)
        if (next == target) return
        recordHistory(
            actionLabel = "Move title timing",
            coalesceKey = if (fromSlider) "text_time_${target.id}" else null,
            category = EditOperationCategory.TRIM
        )
        val updatedList = state.project.textOverlays.map { item ->
            if (item.id == target.id) next else item
        }
        _uiState.update { it.copy(selectedTextOverlayId = target.id) }
        applyProjectUpdate(
            updated = state.project.copy(textOverlays = updatedList, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun duplicateSelectedTextOverlay() {
        val state = _uiState.value
        val target = state.selectedTextOverlay ?: return
        val totalDur = state.totalDurationMs.coerceAtLeast(1_000L)
        val shiftedStart = (target.startTimeMs + 500L).coerceIn(0L, (totalDur - 400L).coerceAtLeast(0L))
        val clone = target.copy(
            id = UUID.randomUUID().toString(),
            orderIndex = state.project.textOverlays.size,
            startTimeMs = shiftedStart,
            positionY = (target.positionY - 0.16f).coerceIn(-0.80f, 0.80f)
        )
        recordHistory(actionLabel = "Duplicate title", category = EditOperationCategory.EFFECT)
        _uiState.update { it.copy(selectedTextOverlayId = clone.id) }
        applyProjectUpdate(
            updated = state.project.copy(
                textOverlays = state.project.textOverlays + clone,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Duplicated title overlay")
    }

    fun splitSelectedTextOverlay() {
        val state = _uiState.value
        val target = state.selectedTextOverlay ?: return
        val splitMs = _playheadMsFlow.value
        val minPart = 350L
        val cutMs = if (splitMs in (target.startTimeMs + minPart)..(target.endTimeMs - minPart)) {
            splitMs
        } else {
            target.startTimeMs + target.durationMs / 2L
        }
        val firstDur = (cutMs - target.startTimeMs).coerceAtLeast(minPart)
        val secondDur = (target.endTimeMs - cutMs).coerceAtLeast(minPart)
        if (target.durationMs < minPart * 2) {
            showMessage("Title clip is too short to split.")
            return
        }
        val first = target.copy(durationMs = firstDur)
        val second = target.copy(
            id = UUID.randomUUID().toString(),
            startTimeMs = target.startTimeMs + firstDur,
            durationMs = secondDur
        )
        recordHistory(actionLabel = "Split title", category = EditOperationCategory.SPLIT)
        val updatedList = state.project.textOverlays.flatMap { item ->
            if (item.id == target.id) listOf(first, second) else listOf(item)
        }.mapIndexed { idx, it -> it.copy(orderIndex = idx) }
        _uiState.update { it.copy(selectedTextOverlayId = second.id) }
        applyProjectUpdate(
            updated = state.project.copy(textOverlays = updatedList, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage("Title split")
    }

    fun deleteSelectedTextOverlay() {
        val state = _uiState.value
        val target = state.selectedTextOverlay ?: return
        recordHistory(actionLabel = "Delete title", category = EditOperationCategory.EFFECT)
        val remaining = state.project.textOverlays
            .filterNot { it.id == target.id }
            .mapIndexed { idx, item -> item.copy(orderIndex = idx) }
        val cleaned = clearDanglingParentLinks(
            project = state.project.copy(textOverlays = remaining, updatedAtMs = System.currentTimeMillis()),
            removedLayerId = target.id
        )
        _uiState.update { it.copy(selectedTextOverlayId = remaining.lastOrNull()?.id) }
        applyProjectUpdate(
            updated = cleaned,
            rebuildPlayer = true
        )
        showMessage("Removed title overlay")
    }

    // --- CapCut-Style Video Effects Track (35+ GPU Shaders, Multi-Layer Stacking) ---

    fun addVideoEffectClip(type: VideoEffectType) {
        val state = _uiState.value
        val project = state.project
        if (project.clips.isEmpty()) {
            showMessage("Add a video or photo clip first.")
            return
        }
        val totalDur = project.totalDurationMs.coerceAtLeast(1_000L)
        val startMs = _playheadMsFlow.value.coerceIn(0L, (totalDur - 500L).coerceAtLeast(0L))
        val durMs = (totalDur - startMs).coerceIn(500L, 4_000L)
        val newFx = VideoEffectClip(
            orderIndex = project.effectClips.size,
            type = type,
            startTimeMs = startMs,
            durationMs = durMs
        )
        recordHistory(actionLabel = "Add FX ${type.displayName}", category = EditOperationCategory.EFFECT)
        _uiState.update {
            it.copy(
                selectedEffectClipId = newFx.id,
                activeTool = EditorTool.EFFECTS
            )
        }
        applyProjectUpdate(
            updated = project.copy(
                effectClips = project.effectClips + newFx,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Added ${type.displayName} to FX track")
    }

    fun selectEffectClip(effectId: String?) {
        _uiState.update {
            it.copy(
                selectedEffectClipId = effectId,
                activeTool = if (effectId != null && it.activeTool == null) EditorTool.EFFECTS else it.activeTool
            )
        }
    }

    fun updateSelectedEffectClip(
        coalesceKeySuffix: String? = null,
        actionLabel: String = "Edit video FX",
        transform: (VideoEffectClip) -> VideoEffectClip
    ) {
        val state = _uiState.value
        val target = state.selectedEffectClip ?: return
        val next = transform(target)
        if (next == target) return
        recordHistory(
            actionLabel = actionLabel,
            coalesceKey = coalesceKeySuffix?.let { "fx_${target.id}_$it" },
            category = EditOperationCategory.EFFECT
        )
        val updated = state.project.effectClips.map { if (it.id == target.id) next else it }
        applyProjectUpdate(
            updated = state.project.copy(effectClips = updated, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun updateEffectClipTiming(
        effectId: String,
        startTimeMs: Long? = null,
        durationMs: Long? = null,
        fromSlider: Boolean = true
    ) {
        val state = _uiState.value
        val target = state.project.effectClips.find { it.id == effectId } ?: return
        if (target.isLocked) return
        val totalDur = state.totalDurationMs.coerceAtLeast(1_000L)
        val safeStart = (startTimeMs ?: target.startTimeMs).coerceIn(0L, (totalDur - 400L).coerceAtLeast(0L))
        val maxSpan = (totalDur - safeStart).coerceAtLeast(400L)
        val safeDur = (durationMs ?: target.durationMs).coerceIn(400L, maxSpan)
        val next = target.copy(startTimeMs = safeStart, durationMs = safeDur)
        if (next == target) return
        recordHistory(
            actionLabel = "Move FX timing",
            coalesceKey = if (fromSlider) "fx_time_${target.id}" else null,
            category = EditOperationCategory.TRIM
        )
        val updated = state.project.effectClips.map { if (it.id == target.id) next else it }
        _uiState.update { it.copy(selectedEffectClipId = target.id) }
        applyProjectUpdate(
            updated = state.project.copy(effectClips = updated, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun duplicateSelectedEffectClip() {
        val state = _uiState.value
        val target = state.selectedEffectClip ?: return
        val totalDur = state.totalDurationMs.coerceAtLeast(1_000L)
        val shiftedStart = (target.startTimeMs + 500L).coerceIn(0L, (totalDur - 400L).coerceAtLeast(0L))
        val clone = target.copy(
            id = UUID.randomUUID().toString(),
            orderIndex = state.project.effectClips.size,
            startTimeMs = shiftedStart
        )
        recordHistory(actionLabel = "Duplicate FX", category = EditOperationCategory.EFFECT)
        _uiState.update { it.copy(selectedEffectClipId = clone.id) }
        applyProjectUpdate(
            updated = state.project.copy(
                effectClips = state.project.effectClips + clone,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Duplicated ${target.type.displayName}")
    }

    fun splitSelectedEffectClip() {
        val state = _uiState.value
        val target = state.selectedEffectClip ?: return
        val minPart = 350L
        if (target.durationMs < minPart * 2) {
            showMessage("FX clip is too short to split.")
            return
        }
        val splitMs = _playheadMsFlow.value
        val cutMs = if (splitMs in (target.startTimeMs + minPart)..(target.endTimeMs - minPart)) {
            splitMs
        } else {
            target.startTimeMs + target.durationMs / 2L
        }
        val firstDur = (cutMs - target.startTimeMs).coerceAtLeast(minPart)
        val secondDur = (target.endTimeMs - cutMs).coerceAtLeast(minPart)
        val first = target.copy(durationMs = firstDur)
        val second = target.copy(
            id = UUID.randomUUID().toString(),
            startTimeMs = target.startTimeMs + firstDur,
            durationMs = secondDur
        )
        recordHistory(actionLabel = "Split FX", category = EditOperationCategory.SPLIT)
        val updated = state.project.effectClips.flatMap {
            if (it.id == target.id) listOf(first, second) else listOf(it)
        }.mapIndexed { idx, it -> it.copy(orderIndex = idx) }
        _uiState.update { it.copy(selectedEffectClipId = second.id) }
        applyProjectUpdate(
            updated = state.project.copy(effectClips = updated, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun deleteSelectedEffectClip() {
        val state = _uiState.value
        val target = state.selectedEffectClip ?: return
        recordHistory(actionLabel = "Delete FX", category = EditOperationCategory.EFFECT)
        val remaining = state.project.effectClips
            .filterNot { it.id == target.id }
            .mapIndexed { idx, item -> item.copy(orderIndex = idx) }
        _uiState.update { it.copy(selectedEffectClipId = remaining.lastOrNull()?.id) }
        applyProjectUpdate(
            updated = state.project.copy(effectClips = remaining, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage("Removed ${target.type.displayName}")
    }

    fun upsertEffectKeyframeAtPlayhead() {
        val state = _uiState.value
        val target = state.selectedEffectClip ?: return
        val localMs = (_playheadMsFlow.value - target.startTimeMs).coerceIn(0L, target.durationMs.coerceAtLeast(300L))
        val nextKfs = com.example.model.VideoEffectKeyframeMath.upsertKeyframe(target, localMs)
        updateSelectedEffectClip(actionLabel = "Add FX Keyframe") {
            it.copy(keyframes = nextKfs)
        }
        showMessage("Added FX keyframe @ ${localMs / 1000f}s")
    }

    fun deleteEffectKeyframeAtPlayhead() {
        val state = _uiState.value
        val target = state.selectedEffectClip ?: return
        val localMs = (_playheadMsFlow.value - target.startTimeMs).coerceIn(0L, target.durationMs.coerceAtLeast(300L))
        val nextKfs = com.example.model.VideoEffectKeyframeMath.removeKeyframeNear(target.keyframes, localMs)
        if (nextKfs.size == target.keyframes.size) return
        updateSelectedEffectClip(actionLabel = "Delete FX Keyframe") {
            it.copy(keyframes = nextKfs)
        }
        showMessage("Removed FX keyframe")
    }

    fun jumpToEffectKeyframe(next: Boolean) {
        val state = _uiState.value
        val target = state.selectedEffectClip ?: return
        val sorted = target.keyframes.sortedBy { it.timeMs }
        if (sorted.isEmpty()) return
        val localMs = (_playheadMsFlow.value - target.startTimeMs).coerceAtLeast(0L)
        val destLocal = if (next) {
            sorted.firstOrNull { it.timeMs > localMs + 40L }?.timeMs ?: sorted.first().timeMs
        } else {
            sorted.lastOrNull { it.timeMs < localMs - 40L }?.timeMs ?: sorted.last().timeMs
        }
        seekTo((target.startTimeMs + destLocal).coerceIn(0L, state.totalDurationMs.coerceAtLeast(1_000L)))
    }

    fun applyEffectKeyframePreset(presetId: String) {
        val target = _uiState.value.selectedEffectClip ?: return
        val presetKfs = com.example.model.VideoEffectKeyframeMath.buildPresetKeyframes(presetId, target)
        updateSelectedEffectClip(actionLabel = "FX Keyframe Curve") {
            it.copy(keyframes = presetKfs)
        }
        showMessage("Applied $presetId curve (${presetKfs.size} keyframes)")
    }

    fun clearEffectKeyframes() {
        updateSelectedEffectClip(actionLabel = "Clear FX Keyframes") {
            it.copy(keyframes = emptyList())
        }
        showMessage("Cleared FX keyframes")
    }

    // --- Animated Stickers & Custom Overlays Studio (Canvas Drag/Scale/Rotate + Keyframe Tracking) ---

    fun addPresetSticker(preset: StickerPreset) {
        val state = _uiState.value
        val project = state.project
        if (project.clips.isEmpty()) {
            showMessage("Add a video or photo clip first.")
            return
        }
        val totalDur = project.totalDurationMs.coerceAtLeast(1_000L)
        val startMs = _playheadMsFlow.value.coerceIn(0L, (totalDur - 500L).coerceAtLeast(0L))
        val durMs = (totalDur - startMs).coerceIn(600L, 4_000L)
        val newSticker = StickerOverlayItem(
            orderIndex = project.stickerOverlays.size,
            preset = preset,
            customLabel = preset.displayName,
            startTimeMs = startMs,
            durationMs = durMs,
            inAnimation = com.example.model.StickerAnimPreset.NONE
        )
        recordHistory(actionLabel = "Add sticker ${preset.displayName}", category = EditOperationCategory.EFFECT)
        _uiState.update {
            it.copy(
                selectedStickerId = newSticker.id,
                activeTool = EditorTool.STICKERS
            )
        }
        applyProjectUpdate(
            updated = project.copy(
                stickerOverlays = project.stickerOverlays + newSticker,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Added sticker: ${preset.displayName}")
    }

    fun importCustomStickerUri(uri: Uri) {
        val state = _uiState.value
        val project = state.project
        if (project.clips.isEmpty()) {
            showMessage("Add a video or photo clip first.")
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = java.io.File(appContext.filesDir, "stickers").apply { mkdirs() }
                    val outFile = java.io.File(dir, "sticker_${System.currentTimeMillis()}.png")
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    Uri.fromFile(outFile).toString()
                }.getOrNull()
            }
            if (savedPath != null) {
                val totalDur = project.totalDurationMs.coerceAtLeast(1_000L)
                val startMs = _playheadMsFlow.value.coerceIn(0L, (totalDur - 500L).coerceAtLeast(0L))
                val durMs = (totalDur - startMs).coerceIn(600L, 4_000L)
                val custom = StickerOverlayItem(
                    orderIndex = project.stickerOverlays.size,
                    preset = StickerPreset.CUSTOM_IMAGE,
                    customImageUriString = savedPath,
                    customLabel = "Custom PNG",
                    startTimeMs = startMs,
                    durationMs = durMs,
                    inAnimation = com.example.model.StickerAnimPreset.NONE
                )
                recordHistory(actionLabel = "Import custom sticker", category = EditOperationCategory.EFFECT)
                _uiState.update {
                    it.copy(
                        selectedStickerId = custom.id,
                        activeTool = EditorTool.STICKERS
                    )
                }
                applyProjectUpdate(
                    updated = _uiState.value.project.copy(
                        stickerOverlays = _uiState.value.project.stickerOverlays + custom,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
                showMessage("Custom sticker added to canvas")
            } else {
                showMessage("Unable to import sticker image.")
            }
        }
    }

    fun selectSticker(stickerId: String?) {
        _uiState.update {
            it.copy(
                selectedStickerId = stickerId,
                activeTool = if (stickerId != null && it.activeTool == null) EditorTool.STICKERS else it.activeTool
            )
        }
    }

    fun updateSelectedSticker(
        coalesceKeySuffix: String? = null,
        actionLabel: String = "Edit sticker",
        transform: (StickerOverlayItem) -> StickerOverlayItem
    ) {
        val state = _uiState.value
        val target = state.selectedSticker ?: return
        val next = transform(target)
        if (next == target) return
        recordHistory(
            actionLabel = actionLabel,
            coalesceKey = coalesceKeySuffix?.let { "st_${target.id}_$it" },
            category = EditOperationCategory.EFFECT
        )
        val updated = state.project.stickerOverlays.map { if (it.id == target.id) next else it }
        applyProjectUpdate(
            updated = state.project.copy(stickerOverlays = updated, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun updateStickerTiming(
        stickerId: String,
        startTimeMs: Long? = null,
        durationMs: Long? = null,
        fromSlider: Boolean = true
    ) {
        val state = _uiState.value
        val target = state.project.stickerOverlays.find { it.id == stickerId } ?: return
        if (target.isLocked) return
        val totalDur = state.totalDurationMs.coerceAtLeast(1_000L)
        val safeStart = (startTimeMs ?: target.startTimeMs).coerceIn(0L, (totalDur - 400L).coerceAtLeast(0L))
        val maxSpan = (totalDur - safeStart).coerceAtLeast(400L)
        val safeDur = (durationMs ?: target.durationMs).coerceIn(400L, maxSpan)
        val next = target.copy(startTimeMs = safeStart, durationMs = safeDur)
        if (next == target) return
        recordHistory(
            actionLabel = "Move sticker timing",
            coalesceKey = if (fromSlider) "st_time_${target.id}" else null,
            category = EditOperationCategory.TRIM
        )
        val updated = state.project.stickerOverlays.map { if (it.id == target.id) next else it }
        _uiState.update { it.copy(selectedStickerId = target.id) }
        applyProjectUpdate(
            updated = state.project.copy(stickerOverlays = updated, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun addStickerKeyframeAtPlayhead() {
        val target = _uiState.value.selectedSticker ?: return
        val localMs = (_playheadMsFlow.value - target.startTimeMs).coerceIn(0L, target.durationMs)
        updateSelectedSticker(null, "Add sticker keyframe") { st ->
            st.copy(
                keyframes = StickerOverlayEngine.upsertKeyframe(
                    existing = st.keyframes,
                    timeMs = localMs,
                    posX = st.positionX,
                    posY = st.positionY,
                    scale = st.scale,
                    rotationDeg = st.rotationDegrees
                )
            )
        }
        showMessage("Sticker keyframe added")
    }

    fun clearStickerKeyframes() {
        updateSelectedSticker(null, "Clear sticker keyframes") { it.copy(keyframes = emptyList()) }
        showMessage("Cleared sticker keyframes")
    }

    fun bringSelectedStickerForward() {
        val state = _uiState.value
        val list = state.project.stickerOverlays.sortedBy { it.orderIndex }.toMutableList()
        val target = state.selectedSticker ?: return
        val idx = list.indexOfFirst { it.id == target.id }
        if (idx in 0 until list.lastIndex) {
            val item = list.removeAt(idx)
            list.add(idx + 1, item)
            val reindexed = list.mapIndexed { i, s -> s.copy(orderIndex = i) }
            recordHistory("Bring sticker forward", category = EditOperationCategory.EFFECT)
            applyProjectUpdate(
                updated = state.project.copy(stickerOverlays = reindexed, updatedAtMs = System.currentTimeMillis()),
                rebuildPlayer = true
            )
        }
    }

    fun sendSelectedStickerBackward() {
        val state = _uiState.value
        val list = state.project.stickerOverlays.sortedBy { it.orderIndex }.toMutableList()
        val target = state.selectedSticker ?: return
        val idx = list.indexOfFirst { it.id == target.id }
        if (idx > 0) {
            val item = list.removeAt(idx)
            list.add(idx - 1, item)
            val reindexed = list.mapIndexed { i, s -> s.copy(orderIndex = i) }
            recordHistory("Send sticker backward", category = EditOperationCategory.EFFECT)
            applyProjectUpdate(
                updated = state.project.copy(stickerOverlays = reindexed, updatedAtMs = System.currentTimeMillis()),
                rebuildPlayer = true
            )
        }
    }

    fun duplicateSelectedSticker() {
        val state = _uiState.value
        val target = state.selectedSticker ?: return
        val totalDur = state.totalDurationMs.coerceAtLeast(1_000L)
        val shiftedStart = (target.startTimeMs + 500L).coerceIn(0L, (totalDur - 400L).coerceAtLeast(0L))
        val clone = target.copy(
            id = UUID.randomUUID().toString(),
            orderIndex = state.project.stickerOverlays.size,
            startTimeMs = shiftedStart,
            positionX = (target.positionX + 0.14f).coerceIn(-0.85f, 0.85f)
        )
        recordHistory(actionLabel = "Duplicate sticker", category = EditOperationCategory.EFFECT)
        _uiState.update { it.copy(selectedStickerId = clone.id) }
        applyProjectUpdate(
            updated = state.project.copy(
                stickerOverlays = state.project.stickerOverlays + clone,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
    }

    fun splitSelectedSticker() {
        val state = _uiState.value
        val target = state.selectedSticker ?: return
        val minPart = 350L
        if (target.durationMs < minPart * 2) {
            showMessage("Sticker clip is too short to split.")
            return
        }
        val splitMs = _playheadMsFlow.value
        val cutMs = if (splitMs in (target.startTimeMs + minPart)..(target.endTimeMs - minPart)) {
            splitMs
        } else {
            target.startTimeMs + target.durationMs / 2L
        }
        val firstDur = (cutMs - target.startTimeMs).coerceAtLeast(minPart)
        val secondDur = (target.endTimeMs - cutMs).coerceAtLeast(minPart)
        val first = target.copy(durationMs = firstDur)
        val second = target.copy(
            id = UUID.randomUUID().toString(),
            startTimeMs = target.startTimeMs + firstDur,
            durationMs = secondDur
        )
        recordHistory(actionLabel = "Split sticker", category = EditOperationCategory.SPLIT)
        val updated = state.project.stickerOverlays.flatMap {
            if (it.id == target.id) listOf(first, second) else listOf(it)
        }.mapIndexed { idx, it -> it.copy(orderIndex = idx) }
        _uiState.update { it.copy(selectedStickerId = second.id) }
        applyProjectUpdate(
            updated = state.project.copy(stickerOverlays = updated, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun deleteSelectedSticker() {
        val state = _uiState.value
        val target = state.selectedSticker ?: return
        recordHistory(actionLabel = "Delete sticker", category = EditOperationCategory.EFFECT)
        val remaining = state.project.stickerOverlays
            .filterNot { it.id == target.id }
            .mapIndexed { idx, item -> item.copy(orderIndex = idx) }
        _uiState.update { it.copy(selectedStickerId = remaining.lastOrNull()?.id) }
        applyProjectUpdate(
            updated = state.project.copy(stickerOverlays = remaining, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage("Removed sticker")
    }

    fun toggleSelectedClipStabilization(enabled: Boolean) {
        val clip = _uiState.value.selectedClip ?: return
        if (clip.isImage) {
            showMessage("Video stabilization applies to video clips.")
            return
        }
        if (clip.stabilization.enabled == enabled) return

        if (!enabled) {
            stabilizationJob?.cancel()
            _uiState.update { it.copy(stabilizingClipId = null, stabilizationProgress = 0f) }
            updateSelectedClip(
                rebuildPlayer = true,
                actionLabel = "Disable stabilization"
            ) { c ->
                c.copy(stabilization = c.stabilization.copy(enabled = false))
            }
            showMessage("Stabilization disabled for ${clip.displayName}")
            return
        }

        // Turning ON: enable immediately and run optical frame analysis if not yet analyzed
        val existingSamples = clip.stabilization.samples
        val immediateCfg = clip.stabilization.copy(
            enabled = true,
            shakeReductionPercent = StabilizationTrajectoryMath.estimateShakeReductionPercent(
                clip.stabilization.copy(enabled = true)
            )
        )
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Enable stabilization"
        ) { c ->
            c.copy(stabilization = immediateCfg)
        }

        if (existingSamples.isEmpty()) {
            analyzeStabilizationForClip(clip.id)
        } else {
            showMessage("Stabilization enabled")
        }
    }

    fun selectStabilizationPreset(preset: StabilizationPreset) {
        val clip = _uiState.value.selectedClip ?: return
        if (clip.isImage) return
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Stabilize ${preset.label}"
        ) { c ->
            val next = c.stabilization.copy(
                enabled = true,
                preset = preset,
                strength = preset.strength,
                maxCropFraction = preset.maxCropFraction
            )
            c.copy(
                stabilization = next.copy(
                    shakeReductionPercent = StabilizationTrajectoryMath.estimateShakeReductionPercent(next)
                )
            )
        }
        if (clip.stabilization.samples.isEmpty()) {
            analyzeStabilizationForClip(clip.id)
        }
    }

    fun updateStabilizationStrength(strength: Float) {
        val clamped = strength.coerceIn(0.10f, 1.0f)
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Stabilize strength ${(clamped * 100).toInt()}%",
            coalesceKeyForClip = { "stab_str_${it.id}" }
        ) { c ->
            val next = c.stabilization.copy(strength = clamped)
            c.copy(
                stabilization = next.copy(
                    shakeReductionPercent = StabilizationTrajectoryMath.estimateShakeReductionPercent(next)
                )
            )
        }
    }

    fun updateStabilizationCropMargin(cropFraction: Float) {
        val clamped = cropFraction.coerceIn(0.04f, 0.20f)
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Stabilize crop ${(clamped * 100).toInt()}%",
            coalesceKeyForClip = { "stab_crop_${it.id}" }
        ) { c ->
            val next = c.stabilization.copy(maxCropFraction = clamped)
            c.copy(
                stabilization = next.copy(
                    shakeReductionPercent = StabilizationTrajectoryMath.estimateShakeReductionPercent(next)
                )
            )
        }
    }

    fun toggleStabilizationHorizonLock(lockHorizon: Boolean) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = if (lockHorizon) "Lock horizon" else "Unlock horizon"
        ) { c ->
            val next = c.stabilization.copy(lockHorizon = lockHorizon)
            c.copy(
                stabilization = next.copy(
                    shakeReductionPercent = StabilizationTrajectoryMath.estimateShakeReductionPercent(next)
                )
            )
        }
    }

    fun reanalyzeSelectedClipStabilization() {
        val clip = _uiState.value.selectedClip ?: return
        if (clip.isImage) return
        analyzeStabilizationForClip(clip.id)
    }

    private fun analyzeStabilizationForClip(clipId: String) {
        val targetClip = _uiState.value.project.clips.find { it.id == clipId } ?: return
        if (targetClip.isImage) return

        stabilizationJob?.cancel()
        stabilizationJob = viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update {
                it.copy(stabilizingClipId = clipId, stabilizationProgress = 0.08f)
            }
            val result = VideoStabilizationAnalyzer.analyzeClipMotion(
                context = appContext,
                clip = targetClip,
                onProgress = { progress ->
                    _uiState.update { state ->
                        if (state.stabilizingClipId == clipId) {
                            state.copy(stabilizationProgress = progress)
                        } else state
                    }
                }
            )

            val currentState = _uiState.value
            val updatedClips = currentState.project.clips.map { clip ->
                if (clip.id == clipId) {
                    val updatedCfg = clip.stabilization.copy(
                        enabled = true,
                        samples = result.samples
                    )
                    clip.copy(
                        stabilization = updatedCfg.copy(
                            shakeReductionPercent = StabilizationTrajectoryMath.estimateShakeReductionPercent(updatedCfg)
                        )
                    )
                } else clip
            }
            val updatedClip = updatedClips.find { it.id == clipId }
            val updatedProject = currentState.project.copy(
                clips = updatedClips,
                updatedAtMs = System.currentTimeMillis()
            )
            _uiState.update {
                it.copy(stabilizingClipId = null, stabilizationProgress = 1f)
            }
            applyProjectUpdate(updatedProject, rebuildPlayer = true)
            showMessage("Stabilization ready")
        }
    }

    fun updateSelectedClipAudio(
        volume: Float? = null,
        isMuted: Boolean? = null,
        fadeIn: Boolean? = null,
        fadeOut: Boolean? = null
    ) {
        val label = when {
            isMuted != null -> if (isMuted) "Mute clip" else "Unmute clip"
            fadeIn != null -> "Audio fade in"
            fadeOut != null -> "Audio fade out"
            else -> "Clip volume"
        }
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = label,
            coalesceKeyForClip = { clip ->
                if (volume != null && isMuted == null && fadeIn == null && fadeOut == null) {
                    "clip_vol_${clip.id}"
                } else null
            }
        ) { clip ->
            clip.copy(
                volume = volume ?: clip.volume,
                isMuted = isMuted ?: clip.isMuted,
                fadeInEnabled = fadeIn ?: clip.fadeInEnabled,
                fadeOutEnabled = fadeOut ?: clip.fadeOutEnabled
            )
        }
    }

    fun duplicateSelectedClip() {
        val state = _uiState.value
        val selected = state.selectedClip ?: return
        val idx = state.project.clips.indexOfFirst { it.id == selected.id }.coerceAtLeast(0)
        recordHistory(actionLabel = "Duplicate clip")
        val clone = selected.copy(id = UUID.randomUUID().toString())
        val updatedClips = state.project.clips.toMutableList().apply {
            add(idx + 1, clone)
        }.mapIndexed { i, c -> c.copy(orderIndex = i) }
        applyProjectUpdate(
            state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            selectClipId = clone.id,
            rebuildPlayer = true
        )
    }

    fun deleteSelectedClip() {
        val state = _uiState.value
        val selected = state.selectedClip ?: return
        recordHistory(actionLabel = "Delete clip")
        AiSubjectMatteService.clearCachedMask(selected.id)
        val remaining = state.project.clips
            .filterNot { it.id == selected.id }
            .mapIndexed { i, c -> c.copy(orderIndex = i) }
        val cleaned = clearDanglingParentLinks(
            project = state.project.copy(clips = remaining, updatedAtMs = System.currentTimeMillis()),
            removedLayerId = selected.id
        )
        applyProjectUpdate(
            cleaned,
            selectClipId = remaining.firstOrNull()?.id,
            rebuildPlayer = true
        )
    }

    fun setAspectRatio(option: AspectRatioOption) {
        val current = _uiState.value.project
        if (current.aspectRatio == option) return
        recordHistory(actionLabel = "Aspect ${option.label}")
        applyProjectUpdate(
            current.copy(aspectRatio = option, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun renameProject(newTitle: String, notes: String? = null) {
        val trimmed = newTitle.trim().ifBlank { "Untitled Edit" }
        val current = _uiState.value.project
        val updated = current.copy(
            title = trimmed,
            notes = notes?.trim() ?: current.notes,
            lastPlayheadMs = _playheadMsFlow.value,
            selectedClipId = _uiState.value.selectedClip?.id,
            updatedAtMs = System.currentTimeMillis()
        )
        applyProjectUpdate(updated, rebuildPlayer = false)
        saveCurrentProjectNow(showConfirmation = true)
    }

    fun saveCurrentProjectNow(showConfirmation: Boolean = true) {
        val state = _uiState.value
        val snapshot = state.project.copy(
            lastPlayheadMs = _playheadMsFlow.value,
            selectedClipId = state.selectedClip?.id,
            updatedAtMs = System.currentTimeMillis()
        )
        if (snapshot.clips.isEmpty() && snapshot.title == "New Project") {
            if (showConfirmation) showMessage("Add a clip before saving.")
            return
        }
        saveDebounceJob?.cancel()
        resumeStateDebounceJob?.cancel()
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(saveStatus = ProjectSaveStatus.SAVING) }
            val result = withContext(Dispatchers.IO) { runCatching { activeRepository.saveProject(snapshot) } }
            result
                .onSuccess { persisted ->
                    _uiState.update { current ->
                        if (current.project.id == persisted.id) {
                            current.copy(
                                project = current.project.copy(
                                    createdAtMs = persisted.createdAtMs,
                                    updatedAtMs = persisted.updatedAtMs
                                ),
                                saveStatus = ProjectSaveStatus.SAVED
                            )
                        } else current
                    }
                    if (showConfirmation) {
                        showMessage("Saved & synced \"${persisted.title}\" to Cloud")
                    }
                    // Real-time online cloud auto-sync whenever authenticated
                    if (safeFirebaseAuthOrNull()?.currentUser != null) {
                        viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
                            runCatching { cloudSyncRepository.backupProject(persisted) }
                        }
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(saveStatus = ProjectSaveStatus.ERROR) }
                    if (showConfirmation) {
                        showMessage("Could not save project right now.")
                    }
                }
        }
    }

    fun duplicateProject(source: StudioProject = _uiState.value.project) {
        val toDuplicate = if (source.id == _uiState.value.project.id) {
            source.copy(
                lastPlayheadMs = _playheadMsFlow.value,
                selectedClipId = _uiState.value.selectedClip?.id
            )
        } else {
            source
        }
        if (toDuplicate.clips.isEmpty()) {
            showMessage("Add a clip before saving a copy.")
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(saveStatus = ProjectSaveStatus.SAVING) }
            val result = withContext(Dispatchers.IO) { runCatching { activeRepository.duplicateProject(toDuplicate) } }
            result
                .onSuccess { copy ->
                    applyLoadedProject(copy, showResumeToast = false)
                    _uiState.update { it.copy(saveStatus = ProjectSaveStatus.SAVED, destination = StudioDestination.EDITOR) }
                    showMessage("Saved copy: \"${copy.title}\"")
                }
                .onFailure {
                    _uiState.update { it.copy(saveStatus = ProjectSaveStatus.ERROR) }
                    showMessage("Could not duplicate project right now.")
                }
        }
    }

    fun exportProjectBundle(
        targetProject: StudioProject = _uiState.value.project,
        onShareReady: (Uri, String) -> Unit
    ) {
        if (_uiState.value.isProcessingProjectBundle) return
        val source = if (targetProject.id == _uiState.value.project.id) {
            targetProject.copy(
                lastPlayheadMs = _playheadMsFlow.value,
                selectedClipId = _uiState.value.selectedClip?.id
            )
        } else {
            targetProject
        }
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isProcessingProjectBundle = true) }
            val result = withContext(Dispatchers.IO) {
                com.example.data.ProjectBundleManager.exportProjectBundle(appContext, source)
            }
            _uiState.update { it.copy(isProcessingProjectBundle = false) }
            result
                .onSuccess { exported ->
                    showMessage("Backup ready: ${exported.fileName} (${exported.bundledMediaCount} media files)")
                    onShareReady(exported.shareUri, exported.fileName)
                }
                .onFailure { err ->
                    showMessage("Backup failed: ${err.message ?: "Unable to zip project"}")
                }
        }
    }

    fun importProjectBundleUri(uri: Uri) {
        if (_uiState.value.isProcessingProjectBundle) return
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isProcessingProjectBundle = true, saveStatus = ProjectSaveStatus.SAVING) }
            val result = withContext(Dispatchers.IO) {
                com.example.data.ProjectBundleManager.importProjectBundle(appContext, uri)
                    .mapCatching { imported -> activeRepository.saveProject(imported) }
            }
            _uiState.update { it.copy(isProcessingProjectBundle = false) }
            result
                .onSuccess { restored ->
                    _uiState.update { it.copy(showProjectsSheet = false, saveStatus = ProjectSaveStatus.SAVED) }
                    openEditorWithProject(restored)
                    showMessage("Restored \"${restored.title}\" (${restored.clips.size} clips)")
                }
                .onFailure { err ->
                    _uiState.update { it.copy(saveStatus = ProjectSaveStatus.ERROR) }
                    showMessage("Import failed: ${err.message ?: "Invalid project .zip"}")
                }
        }
    }

    fun createNewBlankProject() {
        flushActiveProjectAsync()
        stopAudioPreview()
        LiveTransform3DStore.clear()
        editHistory.clear()
        val fresh = StudioProject(title = "New Project")
        _uiState.update {
            it.copy(
                project = fresh,
                selectedClipId = null,
                selectedOverlayId = null,
                selectedTextOverlayId = null,
                selectedEffectClipId = null,
                selectedStickerId = null,
                isChromaEyedropperActive = false,
                eyedropperFrameBitmap = null,
                colorCompareHold = false,
                colorSplitWipePos = null,
                selectedTransitionAfterClipId = null,
                activeTool = null,
                playheadMs = 0L,
                isPlaying = false,
                saveStatus = ProjectSaveStatus.IDLE,
                showProjectsSheet = false
            ).withHistory(editHistory.meta())
        }
        _playheadMsFlow.value = 0L
        runCatching { _compositionPlayer?.stop() }
    }

    fun loadProject(project: StudioProject) {
        if (project.id == _uiState.value.project.id && _uiState.value.project.clips.isNotEmpty()) {
            _uiState.update { it.copy(showProjectsSheet = false) }
            return
        }
        flushActiveProjectAsync()
        applyLoadedProject(project, showResumeToast = true)
    }

    private fun applyLoadedProject(project: StudioProject, showResumeToast: Boolean) {
        stopAudioPreview()
        LiveTransform3DStore.clear()
        editHistory.clear()
        val restoredPlayhead = project.lastPlayheadMs.coerceIn(0L, project.totalDurationMs.coerceAtLeast(0L))
        val restoredSelectedClipId = project.selectedClipId?.takeIf { id ->
            project.clips.any { it.id == id }
        } ?: project.clips.firstOrNull()?.id

        _playheadMsFlow.value = restoredPlayhead
        _uiState.update {
            it.copy(
                project = project,
                selectedClipId = restoredSelectedClipId,
                selectedOverlayId = project.overlayClips.lastOrNull()?.id,
                selectedTextOverlayId = project.textOverlays.lastOrNull()?.id,
                selectedEffectClipId = project.effectClips.lastOrNull()?.id,
                selectedStickerId = project.stickerOverlays.lastOrNull()?.id,
                isChromaEyedropperActive = false,
                eyedropperFrameBitmap = null,
                colorCompareHold = false,
                colorSplitWipePos = null,
                selectedTransitionAfterClipId = null,
                activeTool = null,
                playheadMs = restoredPlayhead,
                isPlaying = false,
                saveStatus = ProjectSaveStatus.SAVED,
                showProjectsSheet = false
            ).withHistory(editHistory.meta())
        }
        rebuildPlayerComposition(project, targetPlayheadMs = restoredPlayhead)
        if (showResumeToast) {
            showMessage("Resumed \"${project.title}\"")
        }
        viewModelScope.launch(safeCoroutineHandler) {
            val enrichedClips = project.clips.map { clip ->
                val thumbs = if (clip.thumbnails.isEmpty()) LocalMediaFactory.loadThumbnailsForClip(clip) else clip.thumbnails
                val peaks = if (!clip.isImage && clip.waveformPeaks.isEmpty()) {
                    AudioWaveformExtractor.extractWaveform(appContext, clip.uriString)
                } else clip.waveformPeaks
                clip.copy(thumbnails = thumbs, waveformPeaks = peaks)
            }
            val enrichedOverlays = project.overlayClips.map { ov ->
                if (ov.thumbnails.isEmpty()) {
                    val tempClip = ClipSegment(
                        uriString = ov.uriString,
                        displayName = ov.displayName,
                        isImage = ov.isImage,
                        sourceDurationMs = ov.sourceDurationMs
                    )
                    ov.copy(thumbnails = LocalMediaFactory.loadThumbnailsForClip(tempClip))
                } else ov
            }
            val bgmPeaks = if (!project.audioTrackUriString.isNullOrBlank() && project.bgmWaveformPeaks.isEmpty()) {
                AudioWaveformExtractor.extractWaveform(appContext, project.audioTrackUriString)
            } else project.bgmWaveformPeaks

            if (enrichedClips.any { it.transitionOut.isActive }) {
                com.example.media.TransitionBoundaryFrameCache.warmForClips(appContext, enrichedClips)
            }
            _uiState.update { state ->
                if (state.project.id == project.id) {
                    state.copy(
                        project = state.project.copy(
                            clips = enrichedClips,
                            overlayClips = enrichedOverlays,
                            bgmWaveformPeaks = bgmPeaks
                        )
                    )
                } else state
            }
            if (enrichedClips.any { it.transitionOut.isActive }) {
                val refreshed = _uiState.value.project
                if (refreshed.id == project.id) {
                    rebuildPlayerCompositionAsync(refreshed, targetPlayheadMs = _playheadMsFlow.value)
                }
            }
        }
    }

    fun deleteSavedProject(projectId: String) {
        viewModelScope.launch(safeCoroutineHandler) {
            val result = withContext(Dispatchers.IO) { runCatching { activeRepository.deleteProject(projectId) } }
            result
                .onSuccess {
                    if (_uiState.value.project.id == projectId) {
                        stopAudioPreview()
                        editHistory.clear()
                        val nextProject = _savedProjects.value.firstOrNull { it.id != projectId }
                        if (nextProject != null) {
                            applyLoadedProject(nextProject, showResumeToast = false)
                        } else {
                            val fresh = StudioProject(title = "New Project")
                            _uiState.update {
                                it.copy(
                                    project = fresh,
                                    selectedClipId = null,
                                    selectedTransitionAfterClipId = null,
                                    activeTool = null,
                                    playheadMs = 0L,
                                    isPlaying = false,
                                    saveStatus = ProjectSaveStatus.IDLE
                                ).withHistory(editHistory.meta())
                            }
                            _playheadMsFlow.value = 0L
                            runCatching { _compositionPlayer?.stop() }
                        }
                    }
                    showMessage("Project deleted")
                }
                .onFailure {
                    showMessage("Could not delete project right now.")
                }
        }
    }

    fun setProjectSearchQuery(query: String) {
        _uiState.update { it.copy(projectSearchQuery = query) }
    }

    fun undo() {
        val state = _uiState.value
        val snapshot = editHistory.undo(
            currentProject = state.project,
            currentSelectedClipId = state.selectedClip?.id,
            currentPlayheadMs = _playheadMsFlow.value,
            currentTransitionAfterClipId = state.selectedTransitionAfterClipId
        ) ?: return
        LiveTransform3DStore.clear()
        applyProjectUpdate(
            updated = snapshot.project,
            selectClipId = snapshot.selectedClipId,
            targetPlayheadMs = snapshot.playheadMs,
            selectedTransitionAfterClipId = snapshot.selectedTransitionAfterClipId,
            rebuildPlayer = true
        )
        showMessage("Undid: ${snapshot.actionLabel}")
    }

    fun redo() {
        val state = _uiState.value
        val snapshot = editHistory.redo(
            currentProject = state.project,
            currentSelectedClipId = state.selectedClip?.id,
            currentPlayheadMs = _playheadMsFlow.value,
            currentTransitionAfterClipId = state.selectedTransitionAfterClipId
        ) ?: return
        LiveTransform3DStore.clear()
        applyProjectUpdate(
            updated = snapshot.project,
            selectClipId = snapshot.selectedClipId,
            targetPlayheadMs = snapshot.playheadMs,
            selectedTransitionAfterClipId = snapshot.selectedTransitionAfterClipId,
            rebuildPlayer = true
        )
        showMessage("Redid: ${snapshot.actionLabel}")
    }

    fun jumpToUndoStep(stepsBack: Int) {
        if (stepsBack <= 0) return
        val state = _uiState.value
        val snapshot = editHistory.jumpToUndoStep(
            stepsBack = stepsBack,
            currentProject = state.project,
            currentSelectedClipId = state.selectedClip?.id,
            currentPlayheadMs = _playheadMsFlow.value,
            currentTransitionAfterClipId = state.selectedTransitionAfterClipId
        ) ?: return
        LiveTransform3DStore.clear()
        applyProjectUpdate(
            updated = snapshot.project,
            selectClipId = snapshot.selectedClipId,
            targetPlayheadMs = snapshot.playheadMs,
            selectedTransitionAfterClipId = snapshot.selectedTransitionAfterClipId,
            rebuildPlayer = true
        )
        val msg = if (stepsBack == 1) "Undid: ${snapshot.actionLabel}"
        else "Reverted $stepsBack edits to before ${snapshot.actionLabel}"
        showMessage(msg)
    }

    fun jumpToRedoStep(stepsForward: Int) {
        if (stepsForward <= 0) return
        val state = _uiState.value
        val snapshot = editHistory.jumpToRedoStep(
            stepsForward = stepsForward,
            currentProject = state.project,
            currentSelectedClipId = state.selectedClip?.id,
            currentPlayheadMs = _playheadMsFlow.value,
            currentTransitionAfterClipId = state.selectedTransitionAfterClipId
        ) ?: return
        LiveTransform3DStore.clear()
        applyProjectUpdate(
            updated = snapshot.project,
            selectClipId = snapshot.selectedClipId,
            targetPlayheadMs = snapshot.playheadMs,
            selectedTransitionAfterClipId = snapshot.selectedTransitionAfterClipId,
            rebuildPlayer = true
        )
        val msg = if (stepsForward == 1) "Redid: ${snapshot.actionLabel}"
        else "Reapplied $stepsForward edits through ${snapshot.actionLabel}"
        showMessage(msg)
    }

    fun clearEditHistory() {
        editHistory.clear()
        _uiState.update { it.withHistory(editHistory.meta()) }
        showMessage("Edit history cleared")
    }

    fun setShowHistorySheet(show: Boolean) {
        _uiState.update { it.copy(showHistorySheet = show) }
    }

    fun setEffectSearchQuery(query: String) {
        _uiState.update { it.copy(effectSearchQuery = query) }
    }

    fun setEffectCategory(category: String) {
        _uiState.update { it.copy(effectCategory = category) }
    }

    fun setAudioSearchQuery(query: String) {
        _uiState.update { it.copy(audioSearchQuery = query) }
    }

    fun setShowExportSheet(show: Boolean) {
        if (!show && exportState.value !is ExportState.Exporting) {
            exportManager.resetExportState()
        }
        _uiState.update { it.copy(showExportSheet = show) }
    }

    fun setShowProjectsSheet(show: Boolean) {
        _uiState.update { it.copy(showProjectsSheet = show) }
    }

    fun setShowTemplatesSheet(show: Boolean) {
        _uiState.update { it.copy(showTemplatesSheet = show) }
    }

    fun createProjectFromTemplate(template: StarterProjectTemplate) {
        if (_uiState.value.isLoadingTemplate) return
        flushActiveProjectAsync()
        stopAudioPreview()
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isLoadingTemplate = true) }
            val result = runCatching {
                val built = StarterTemplateBuilder.buildProjectFromTemplate(
                    context = appContext,
                    template = template,
                    audioLibrary = _uiState.value.audioLibrary
                )
                withContext(Dispatchers.IO) { activeRepository.saveProject(built) }
            }
            result
                .onSuccess { persisted ->
                    val recommendedExport = template.recommendedExportPreset.toExportConfig()
                    _uiState.update {
                        it.copy(
                            isLoadingTemplate = false,
                            showTemplatesSheet = false,
                            destination = StudioDestination.EDITOR,
                            defaultExportConfig = recommendedExport
                        )
                    }
                    applyLoadedProject(persisted, showResumeToast = false)
                    showMessage("Loaded \"${template.name}\"")
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingTemplate = false) }
                    showMessage("Could not load starter template right now.")
                }
        }
    }

    fun onNetworkStateChanged(isOnline: Boolean) {
        val wasOnline = isOnlineNow
        isOnlineNow = isOnline
        if (isOnline && _uiState.value.autoTrendingSyncEnabled &&
            (!wasOnline ||
                cachedLiveTemplates.isEmpty() ||
                com.example.data.AutoTrendingTemplateSyncManager.isCacheStale(_uiState.value.lastTrendingSyncTimeMs))
        ) {
            syncTrendingTemplatesIfNeeded()
        }
    }

    fun setAutoTrendingSyncEnabled(enabled: Boolean) {
        preferencesStore.setAutoTrendingSyncEnabled(enabled)
        com.example.data.AutoTrendingTemplateSyncManager.scheduleBackgroundSync(appContext, enabled)
        _uiState.update { it.copy(autoTrendingSyncEnabled = enabled) }
        if (enabled && isOnlineNow) {
            syncTrendingTemplatesIfNeeded()
        }
        showMessage(if (enabled) "Auto Trending Templates ON" else "Auto Trending Templates OFF")
    }

    private fun syncTrendingTemplatesIfNeeded() {
        val state = _uiState.value
        if (!state.autoTrendingSyncEnabled || state.isRefreshingTrendingTemplates) return
        val needsSync = cachedLiveTemplates.isEmpty() ||
            com.example.data.AutoTrendingTemplateSyncManager.isCacheStale(state.lastTrendingSyncTimeMs)
        if (needsSync) {
            syncTrendingTemplatesInternal(topicFilter = "", isManual = false)
        }
    }

    fun refreshLiveTrendingTemplates(topicFilter: String = "") {
        syncTrendingTemplatesInternal(topicFilter = topicFilter, isManual = true)
    }

    private fun syncTrendingTemplatesInternal(topicFilter: String, isManual: Boolean) {
        if (_uiState.value.isRefreshingTrendingTemplates) return
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update {
                it.copy(
                    isRefreshingTrendingTemplates = true,
                    liveTrendingError = if (isManual) null else it.liveTrendingError
                )
            }
            val result = withContext(Dispatchers.IO) {
                com.example.data.AutoTrendingTemplateSyncManager.syncNow(
                    context = appContext,
                    topicFilter = topicFilter,
                    publishToCloud = true
                )
            }
            result
                .onSuccess { outcome ->
                    cachedLiveTemplates = outcome.templates
                    _uiState.update { state ->
                        state.copy(
                            isRefreshingTrendingTemplates = false,
                            liveTrendingError = null,
                            lastTrendingSyncTimeMs = outcome.syncedAtMs,
                            trendingTopicsBanner = outcome.topics
                        )
                    }
                    mergeLiveAndCloudTemplates()
                    if (isManual) {
                        val cloudNote = if (outcome.publishedToCloudCount > 0) " • Cloud synced" else ""
                        showMessage("Updated live trending templates$cloudNote")
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isRefreshingTrendingTemplates = false,
                            liveTrendingError = if (isManual) {
                                err.message ?: "Connect to internet to fetch live trending templates."
                            } else {
                                it.liveTrendingError
                            }
                        )
                    }
                }
        }
    }

    fun setShowTitleSlateDialog(show: Boolean) {
        _uiState.update { it.copy(showTitleSlateDialog = show) }
    }

    fun toggleFullscreenPreview() {
        _uiState.update { it.copy(isFullscreenPreview = !it.isFullscreenPreview) }
    }

    fun startExport(config: ExportConfig) {
        _compositionPlayer?.pause()
        stopAudioPreview()
        _uiState.update { it.copy(defaultExportConfig = config) }
        viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
            preferencesStore.saveExportConfig(config)
        }
        exportManager.startExport(_uiState.value.project, config, viewModelScope)
    }

    fun startBatchMultiRatioExport(config: ExportConfig) {
        _compositionPlayer?.pause()
        stopAudioPreview()
        _uiState.update { it.copy(defaultExportConfig = config) }
        viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
            preferencesStore.saveExportConfig(config)
        }
        exportManager.startBatchMultiRatioExport(_uiState.value.project, config, viewModelScope)
    }

    fun cancelExport() {
        exportManager.cancelExport()
        exportManager.resetExportState()
        com.example.media.ExportForegroundService.stop(appContext)
    }

    fun dismissStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    private fun recordHistory(
        actionLabel: String,
        coalesceKey: String? = null,
        category: EditOperationCategory = EditOperationCategory.inferFromLabel(actionLabel)
    ) {
        val state = _uiState.value
        editHistory.recordChange(
            previousProject = state.project,
            previousSelectedClipId = state.selectedClip?.id,
            previousPlayheadMs = _playheadMsFlow.value,
            actionLabel = actionLabel,
            coalesceKey = coalesceKey,
            previousTransitionAfterClipId = state.selectedTransitionAfterClipId,
            category = category
        )
    }

    // --- CapCut Mask, Crop/Transform, Per-Clip Noise Reduction, Opacity, Canvas & Freeze Frame ---

    fun selectMaskShape(shape: MaskShape) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = if (shape == MaskShape.NONE) "Remove mask" else "Mask: ${shape.label}"
        ) { clip ->
            clip.copy(
                mask = if (shape == MaskShape.NONE) ClipMaskConfig() else clip.mask.copy(shape = shape)
            )
        }
    }

    fun updateSelectedClipMask(
        coalesceKeySuffix: String? = null,
        actionLabel: String = "Adjust mask",
        transform: (ClipMaskConfig) -> ClipMaskConfig
    ) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = actionLabel,
            coalesceKeyForClip = { c -> coalesceKeySuffix?.let { "mask_${c.id}_$it" } }
        ) { clip ->
            clip.copy(mask = transform(clip.mask))
        }
    }

    fun resetSelectedClipMask() {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Reset mask"
        ) { clip ->
            clip.copy(mask = ClipMaskConfig())
        }
    }

    fun addOrUpdateMaskKeyframeAtPlayhead() {
        val state = _uiState.value
        val clip = state.selectedClip ?: return
        if (!clip.mask.isActive) {
            showMessage("Select a mask shape first")
            return
        }
        val range = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, clip.id) ?: return
        val localTimeMs = (_playheadMsFlow.value - range.first).coerceIn(0L, clip.editedDurationMs)
        val m = clip.mask
        val updatedKfs = m.keyframes.filterNot { kotlin.math.abs(it.timeMs - localTimeMs) <= 120L } +
            MaskKeyframe(
                timeMs = localTimeMs,
                centerX = m.centerX,
                centerY = m.centerY,
                width = m.width,
                height = m.height,
                rotationDegrees = m.rotationDegrees,
                feather = m.feather
            )
        updateSelectedClipMask(null, "Add mask keyframe") {
            it.copy(keyframes = updatedKfs.sortedBy { k -> k.timeMs })
        }
        showMessage("Mask keyframe saved (${updatedKfs.size})")
    }

    fun clearMaskKeyframes() {
        updateSelectedClipMask(null, "Clear mask keyframes") {
            it.copy(keyframes = emptyList())
        }
        showMessage("Mask keyframes cleared")
    }

    fun autoTrackSelectedClipMask() {
        val state = _uiState.value
        val clip = state.selectedClip ?: return
        val existingTrack = clip.objectTrack.keyframes
        if (existingTrack.isNotEmpty()) {
            val maskKfs = com.example.media.PlanarPinHomographyMath.convertObjectTrackToMaskKeyframes(
                trackKeyframes = existingTrack,
                boxSize = clip.objectTrack.boxSize
            )
            updateSelectedClipMask(null, "Auto-Track Mask") { m ->
                m.copy(
                    shape = if (m.shape == MaskShape.NONE) MaskShape.RECTANGLE else m.shape,
                    keyframes = maskKfs
                )
            }
            showMessage("Auto-tracked mask across ${maskKfs.size} motion keyframes!")
            return
        }
        if (_uiState.value.objectTrackProgress != null) return
        _uiState.update { it.copy(objectTrackProgress = 5) }
        viewModelScope.launch(safeCoroutineHandler) {
            val maskAnchorX = clip.mask.centerX.coerceIn(-0.85f, 0.85f)
            val maskAnchorY = clip.mask.centerY.coerceIn(-0.85f, 0.85f)
            val boxSz = ((clip.mask.width + clip.mask.height) * 0.5f).coerceIn(0.14f, 0.55f)
            val kfs = com.example.media.ObjectTrackerEngine.trackObjectAcrossClip(
                context = appContext,
                clip = clip,
                initialAnchorX = maskAnchorX,
                initialAnchorY = maskAnchorY,
                boxSize = boxSz,
                onProgress = { pct -> _uiState.update { it.copy(objectTrackProgress = pct) } }
            )
            _uiState.update { it.copy(objectTrackProgress = null) }
            val maskKfs = com.example.media.PlanarPinHomographyMath.convertObjectTrackToMaskKeyframes(kfs, boxSz)
            updateSelectedClip(rebuildPlayer = true, actionLabel = "Auto-Track Mask") { c ->
                c.copy(
                    mask = c.mask.copy(
                        shape = if (c.mask.shape == MaskShape.NONE) MaskShape.RECTANGLE else c.mask.shape,
                        keyframes = maskKfs
                    ),
                    objectTrack = c.objectTrack.copy(
                        enabled = true,
                        anchorX = maskAnchorX,
                        anchorY = maskAnchorY,
                        boxSize = boxSz,
                        keyframes = kfs
                    )
                )
            }
            showMessage("Auto-tracked mask across ${maskKfs.size} frames!")
        }
    }

    fun updateSelectedClipVideoInpaint(
        coalesceKeySuffix: String? = null,
        actionLabel: String = "Video Object Eraser",
        transform: (com.example.model.VideoInpaintConfig) -> com.example.model.VideoInpaintConfig
    ) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = actionLabel,
            coalesceKeyForClip = { c -> coalesceKeySuffix?.let { "inpaint_${c.id}_$it" } }
        ) { clip ->
            clip.copy(videoInpaint = transform(clip.videoInpaint))
        }
    }

    fun autoTrackVideoInpaintOnSelectedClip() {
        val clip = _uiState.value.selectedClip ?: return
        if (_uiState.value.objectTrackProgress != null) return
        _uiState.update { it.copy(objectTrackProgress = 5) }
        viewModelScope.launch(safeCoroutineHandler) {
            val startX = clip.videoInpaint.centerX.coerceIn(-0.85f, 0.85f)
            val startY = clip.videoInpaint.centerY.coerceIn(-0.85f, 0.85f)
            val boxSz = (maxOf(clip.videoInpaint.radiusX, clip.videoInpaint.radiusY) * 2f).coerceIn(0.12f, 0.50f)
            val kfs = com.example.media.ObjectTrackerEngine.trackObjectAcrossClip(
                context = appContext,
                clip = clip,
                initialAnchorX = startX,
                initialAnchorY = startY,
                boxSize = boxSz,
                onProgress = { pct -> _uiState.update { it.copy(objectTrackProgress = pct) } }
            )
            _uiState.update { it.copy(objectTrackProgress = null) }
            updateSelectedClip(rebuildPlayer = true, actionLabel = "Track Video Eraser") { c ->
                c.copy(
                    videoInpaint = c.videoInpaint.copy(
                        enabled = true,
                        followObjectTrack = true,
                        keyframes = kfs
                    )
                )
            }
            showMessage("AI Video Object Eraser tracked ${kfs.size} frames!")
        }
    }

    fun selectCropAspectPreset(preset: CropAspectPreset) {
        val insets = ClipMaskAndCropMath.computePresetCropInsets(preset)
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Crop ${preset.label}"
        ) { clip ->
            clip.copy(
                cropTransform = clip.cropTransform.copy(
                    preset = preset,
                    cropLeft = insets.cropLeft,
                    cropRight = insets.cropRight,
                    cropTop = insets.cropTop,
                    cropBottom = insets.cropBottom
                )
            )
        }
    }

    fun rotateSelectedClip90() {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Rotate 90°"
        ) { clip ->
            clip.copy(
                cropTransform = clip.cropTransform.copy(
                    rotation90Steps = ClipMaskAndCropMath.normalizeRotationSteps(clip.cropTransform.rotation90Steps + 90)
                )
            )
        }
    }

    fun toggleSelectedClipFlip(horizontal: Boolean) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = if (horizontal) "Mirror horizontal" else "Flip vertical"
        ) { clip ->
            clip.copy(
                cropTransform = if (horizontal) {
                    clip.cropTransform.copy(flipHorizontal = !clip.cropTransform.flipHorizontal)
                } else {
                    clip.cropTransform.copy(flipVertical = !clip.cropTransform.flipVertical)
                }
            )
        }
    }

    fun updateSelectedClipCrop(
        coalesceKeySuffix: String? = null,
        actionLabel: String = "Crop & Transform",
        transform: (ClipCropTransformConfig) -> ClipCropTransformConfig
    ) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = actionLabel,
            coalesceKeyForClip = { c -> coalesceKeySuffix?.let { "crop_${c.id}_$it" } }
        ) { clip ->
            clip.copy(cropTransform = transform(clip.cropTransform))
        }
    }

    fun resetSelectedClipCrop() {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Reset crop"
        ) { clip ->
            clip.copy(cropTransform = ClipCropTransformConfig())
        }
    }

    fun updateSelectedClipAudioCleanup(
        coalesceKeySuffix: String? = null,
        actionLabel: String = "Reduce noise",
        transform: (ClipAudioCleanupConfig) -> ClipAudioCleanupConfig
    ) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = actionLabel,
            coalesceKeyForClip = { c -> coalesceKeySuffix?.let { "noise_${c.id}_$it" } }
        ) { clip ->
            clip.copy(audioCleanup = transform(clip.audioCleanup))
        }
    }

    fun updateSelectedClipOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0f, 1f)
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Clip opacity ${(clamped * 100).toInt()}%",
            coalesceKeyForClip = { "opacity_${it.id}" }
        ) { clip ->
            clip.copy(opacity = clamped)
        }
    }

    fun updateSelectedClipCanvasBg(mode: CanvasBackgroundMode? = null, colorHex: Long? = null) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Canvas background"
        ) { clip ->
            clip.copy(
                canvasBgMode = mode ?: clip.canvasBgMode,
                canvasBgColorHex = colorHex ?: clip.canvasBgColorHex
            )
        }
    }

    fun freezeFrameAtPlayhead() {
        val state = _uiState.value
        val clips = state.project.clips
        if (clips.isEmpty()) {
            showMessage("Add a clip first to freeze a frame.")
            return
        }
        val playhead = _playheadMsFlow.value
        var cursor = 0L
        var targetIndex = -1
        var offsetInClipEdited = 0L
        for (i in clips.indices) {
            val dur = clips[i].editedDurationMs
            if (playhead >= cursor && playhead <= cursor + dur) {
                targetIndex = i
                offsetInClipEdited = playhead - cursor
                break
            }
            cursor += dur
        }
        if (targetIndex == -1) {
            targetIndex = clips.lastIndex
            offsetInClipEdited = clips[targetIndex].editedDurationMs / 2L
        }
        val sourceClip = clips[targetIndex]
        val safeTrimStart = sourceClip.trimStartMs.coerceAtLeast(0L)
        val safeTrimEnd = sourceClip.trimEndMs.coerceAtLeast(safeTrimStart)
        val rawFrameMs = (safeTrimStart + (offsetInClipEdited * sourceClip.speed).toLong())
            .coerceIn(safeTrimStart, safeTrimEnd)

        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isImportingMedia = true) }
            val freezeUriString = withContext(Dispatchers.IO) {
                val frame = VideoFrameColorSampler.extractFrameAtMs(
                    context = appContext,
                    uriString = sourceClip.uriString,
                    isImage = sourceClip.isImage,
                    frameTimeMs = rawFrameMs
                ) ?: sourceClip.thumbnails.firstOrNull()
                if (frame == null) {
                    null
                } else {
                    runCatching {
                        val dir = java.io.File(appContext.filesDir, "freeze_frames").apply { mkdirs() }
                        val outFile = java.io.File(dir, "freeze_${System.currentTimeMillis()}.jpg")
                        java.io.FileOutputStream(outFile).use { fos ->
                            frame.compress(Bitmap.CompressFormat.JPEG, 95, fos)
                        }
                        Uri.fromFile(outFile).toString()
                    }.getOrNull()
                }
            }
            if (freezeUriString == null) {
                _uiState.update { it.copy(isImportingMedia = false) }
                showMessage("Could not capture freeze frame.")
                return@launch
            }

            val latestState = _uiState.value
            val latestClips = latestState.project.clips
            val insertAfterIdx = latestClips.indexOfFirst { it.id == sourceClip.id }
                .takeIf { it >= 0 } ?: latestClips.lastIndex
            val freezeClip = ClipSegment(
                id = UUID.randomUUID().toString(),
                projectId = latestState.project.id,
                orderIndex = insertAfterIdx + 1,
                uriString = freezeUriString,
                displayName = "Freeze Frame",
                isImage = true,
                sourceDurationMs = 2_500L,
                trimStartMs = 0L,
                trimEndMs = 2_500L,
                filterPreset = sourceClip.filterPreset,
                filterIntensity = sourceClip.filterIntensity,
                colorGrading = sourceClip.colorGrading,
                cropTransform = sourceClip.cropTransform,
                mask = sourceClip.mask,
                opacity = sourceClip.opacity,
                canvasBgMode = sourceClip.canvasBgMode,
                canvasBgColorHex = sourceClip.canvasBgColorHex
            )
            val thumbs = LocalMediaFactory.loadThumbnailsForClip(freezeClip)
            val readyFreeze = freezeClip.copy(thumbnails = thumbs)

            recordHistory(actionLabel = "Freeze frame", category = EditOperationCategory.CLIP)
            val nextClips = latestClips.toMutableList().apply {
                add((insertAfterIdx + 1).coerceIn(0, size), readyFreeze)
            }.mapIndexed { idx, c -> c.copy(orderIndex = idx) }
            val updated = latestState.project.copy(
                clips = nextClips,
                updatedAtMs = System.currentTimeMillis()
            )
            _uiState.update { it.copy(isImportingMedia = false) }
            applyProjectUpdate(updated, selectClipId = readyFreeze.id, rebuildPlayer = true)
            showMessage("Inserted 2.5s freeze frame")
        }
    }

    private fun EditorUiState.withHistory(meta: HistoryMeta): EditorUiState = copy(
        canUndo = meta.canUndo,
        canRedo = meta.canRedo,
        undoCount = meta.undoCount,
        redoCount = meta.redoCount,
        nextUndoLabel = meta.nextUndoLabel,
        nextRedoLabel = meta.nextRedoLabel,
        undoEntries = meta.undoEntries,
        redoEntries = meta.redoEntries
    )

    private fun updateSelectedClip(
        rebuildPlayer: Boolean,
        actionLabel: String,
        coalesceKeyForClip: ((ClipSegment) -> String?)? = null,
        transform: (ClipSegment) -> ClipSegment
    ) {
        val state = _uiState.value
        val selected = state.selectedClip ?: run {
            showMessage("Add or select a clip first.")
            return
        }
        val transformed = transform(selected)
        if (transformed == selected) return
        recordHistory(
            actionLabel = actionLabel,
            coalesceKey = coalesceKeyForClip?.invoke(selected)
        )
        val updatedClips = state.project.clips.map { clip ->
            if (clip.id == selected.id) transformed else clip
        }
        applyProjectUpdate(
            state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            selectClipId = selected.id,
            rebuildPlayer = rebuildPlayer
        )
    }

    private fun applyProjectUpdate(
        updated: StudioProject,
        selectClipId: String? = _uiState.value.selectedClipId,
        targetPlayheadMs: Long = _playheadMsFlow.value,
        selectedTransitionAfterClipId: String? = _uiState.value.selectedTransitionAfterClipId,
        rebuildPlayer: Boolean
    ) {
        val resolvedSelectedId = selectClipId?.takeIf { id ->
            updated.clips.any { it.id == id }
        } ?: updated.clips.firstOrNull()?.id
        val resolvedTransitionId = selectedTransitionAfterClipId?.takeIf { id ->
            updated.clips.dropLast(1).any { it.id == id }
        }
        val clampedPlayhead = targetPlayheadMs.coerceIn(0L, updated.totalDurationMs.coerceAtLeast(0L))
        val syncedProject = updated.copy(
            lastPlayheadMs = clampedPlayhead,
            selectedClipId = resolvedSelectedId
        )
        val historyMeta = editHistory.meta()
        _playheadMsFlow.value = clampedPlayhead
        _uiState.update {
            it.copy(
                project = syncedProject,
                selectedClipId = resolvedSelectedId,
                selectedTransitionAfterClipId = resolvedTransitionId,
                playheadMs = clampedPlayhead,
                saveStatus = if (syncedProject.clips.isNotEmpty()) ProjectSaveStatus.SAVING else it.saveStatus
            ).withHistory(historyMeta)
        }
        if (rebuildPlayer) {
            scheduleCompositionRebuild(syncedProject, targetPlayheadMs = clampedPlayhead)
        }
        scheduleProjectSave(syncedProject)
    }

    private fun scheduleCompositionRebuild(
        project: StudioProject,
        targetPlayheadMs: Long
    ) {
        compositionRebuildJob?.cancel()
        compositionRebuildJob = viewModelScope.launch(safeCoroutineHandler) {
            delay(140L)
            rebuildPlayerCompositionAsync(project, targetPlayheadMs = targetPlayheadMs)
        }
    }

    private fun scheduleProjectSave(project: StudioProject) {
        saveDebounceJob?.cancel()
        saveDebounceJob = viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
            delay(1200L)
            val alreadyExists = _savedProjects.value.any { it.id == project.id }
            if (project.clips.isNotEmpty() || alreadyExists) {
                val result = runCatching { activeRepository.saveProject(project) }
                result
                    .onSuccess { saved ->
                        _uiState.update { current ->
                            if (current.project.id == saved.id) {
                                current.copy(
                                    project = current.project.copy(
                                        createdAtMs = saved.createdAtMs,
                                        updatedAtMs = saved.updatedAtMs
                                    ),
                                    saveStatus = ProjectSaveStatus.SAVED
                                )
                            } else current
                        }
                    }
                    .onFailure {
                        _uiState.update { it.copy(saveStatus = ProjectSaveStatus.ERROR) }
                    }
            }
        }
    }

    private fun scheduleResumeStateSave() {
        resumeStateDebounceJob?.cancel()
        resumeStateDebounceJob = viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
            delay(2000L)
            val state = _uiState.value
            val existsLocally = _savedProjects.value.any { it.id == state.project.id }
            if (state.project.clips.isNotEmpty() && existsLocally) {
                runCatching {
                    activeRepository.updateResumePosition(
                        projectId = state.project.id,
                        playheadMs = _playheadMsFlow.value,
                        selectedClipId = state.selectedClip?.id
                    )
                }
            }
        }
    }

    private fun flushActiveProjectAsync() {
        val state = _uiState.value
        val snapshot = state.project.copy(
            lastPlayheadMs = _playheadMsFlow.value,
            selectedClipId = state.selectedClip?.id
        )
        if (snapshot.clips.isEmpty()) return
        saveDebounceJob?.cancel()
        resumeStateDebounceJob?.cancel()
        viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
            runCatching { activeRepository.saveProject(snapshot) }
        }
    }

    private suspend fun rebuildPlayerCompositionAsync(
        project: StudioProject,
        targetPlayheadMs: Long = _playheadMsFlow.value
    ) {
        val state = _uiState.value
        val previewHeight = state.previewQuality.targetHeightPx
        val bypassAll = state.bypassAllEffects
        val compareHold = state.colorCompareHold
        val splitWipe = state.colorSplitWipePos

        // Offload heavy Composition & effect chain assembly off the UI thread so sliders never hitch
        val composition = withContext(Dispatchers.Default) {
            runCatching {
                exportManager.buildComposition(
                    project = project,
                    exportResolutionHeight = null,
                    previewQualityHeight = previewHeight,
                    bypassAllEffects = bypassAll,
                    colorCompareHold = compareHold,
                    colorSplitWipeX = splitWipe
                )
            }.getOrNull()
        }
        applyBuiltCompositionToPlayer(project, composition, targetPlayheadMs)
    }

    private fun rebuildPlayerComposition(
        project: StudioProject,
        targetPlayheadMs: Long = _playheadMsFlow.value
    ) {
        val state = _uiState.value
        val composition = runCatching {
            exportManager.buildComposition(
                project = project,
                exportResolutionHeight = null,
                previewQualityHeight = state.previewQuality.targetHeightPx,
                bypassAllEffects = state.bypassAllEffects,
                colorCompareHold = state.colorCompareHold,
                colorSplitWipeX = state.colorSplitWipePos
            )
        }.getOrNull()
        applyBuiltCompositionToPlayer(project, composition, targetPlayheadMs)
    }

    private fun projectNeedsGpuComposition(project: StudioProject): Boolean {
        if (project.overlayClips.isNotEmpty() ||
            project.textOverlays.isNotEmpty() ||
            project.effectClips.isNotEmpty() ||
            project.stickerOverlays.isNotEmpty() ||
            project.adjustmentLayers.isNotEmpty() ||
            project.drawingStrokes.isNotEmpty() ||
            project.vectorShapes.isNotEmpty() ||
            project.models3D.isNotEmpty() ||
            project.audioTrackUriString != null ||
            project.extraAudioTracks.isNotEmpty() ||
            project.brandWatermark.enabled
        ) {
            return true
        }
        return project.clips.any { clip ->
            clip.filterPreset != ColorFilterPreset.ORIGINAL ||
                clip.effectPreset != VisualEffectPreset.NONE ||
                clip.transitionOut.isActive ||
                clip.colorGrading != ColorGradingConfig() ||
                clip.clipAnimation != ClipAnimationConfig() ||
                clip.styleConfig != ClipStyleConfig() ||
                clip.bgRemoval != BgRemovalConfig() ||
                clip.retouch != RetouchConfig() ||
                clip.motionBlur != MotionBlurConfig() ||
                clip.relight != RelightConfig() ||
                clip.qualityEnhance != QualityEnhanceConfig() ||
                clip.chromaKey != ChromaKeyConfig() ||
                clip.mask != ClipMaskConfig() ||
                clip.cropTransform != ClipCropTransformConfig() ||
                clip.stabilization != StabilizationConfig() ||
                clip.transformKeyframes.isNotEmpty() ||
                clip.transform3D != Transform3DConfig() ||
                clip.videoInpaint != VideoInpaintConfig() ||
                clip.opacity < 0.99f ||
                clip.blendMode != OverlayBlendMode.NORMAL ||
                clip.fadeInEnabled ||
                clip.fadeOutEnabled ||
                clip.speedCurve.isActive
        }
    }

    private fun startFirstFrameWatchdog(project: StudioProject) {
        firstFrameWatchdogJob?.cancel()
        firstFrameWatchdogJob = viewModelScope.launch(safeCoroutineHandler) {
            delay(1800L)
            val state = _uiState.value
            if (!state.usingFallbackPlayer && !compositionRenderedFirstFrame && state.project.clips.isNotEmpty()) {
                val playerPlaying = runCatching { _compositionPlayer?.isPlaying == true }.getOrDefault(false)
                if (playerPlaying || state.isPlaying) {
                    forceFallbackForSession = true
                    activateFallbackExoPlayer(
                        project = project,
                        targetPlayheadMs = _playheadMsFlow.value,
                        autoPlay = true
                    )
                }
            }
        }
    }

    private fun applyBuiltCompositionToPlayer(
        project: StudioProject,
        composition: androidx.media3.transformer.Composition?,
        targetPlayheadMs: Long
    ) {
        val shouldPlay = pendingAutoPlayAfterRebuild ||
            _uiState.value.isPlaying ||
            runCatching { activePreviewPlayer?.isPlaying == true }.getOrDefault(false)
        pendingAutoPlayAfterRebuild = false
        val prevPos = targetPlayheadMs.coerceIn(0L, project.totalDurationMs.coerceAtLeast(0L))

        if (project.clips.isEmpty()) {
            firstFrameWatchdogJob?.cancel()
            runCatching { _compositionPlayer?.stop() }
            runCatching { _fallbackExoPlayer?.stop() }
            _playheadMsFlow.value = 0L
            _uiState.update { it.copy(playheadMs = 0L, isPlaying = false, usingFallbackPlayer = false) }
            return
        }

        // Plain video/photo clips with NO GPU effects use direct hardware ExoPlayer for 100% visible real-device playback!
        val needsGpu = projectNeedsGpuComposition(project) && !_uiState.value.bypassAllEffects
        if (composition == null || !needsGpu || forceFallbackForSession) {
            firstFrameWatchdogJob?.cancel()
            activateFallbackExoPlayer(project, prevPos, shouldPlay)
            return
        }

        val player = getOrCreateCompositionPlayer() ?: run {
            activateFallbackExoPlayer(project, prevPos, shouldPlay)
            return
        }

        // Switch cleanly back to CompositionPlayer for full shader/FX preview; watchdog + onPlayerError auto-fall back if GPU renders black.
        if (_uiState.value.usingFallbackPlayer) {
            runCatching { _fallbackExoPlayer?.pause() }
            _uiState.update { it.copy(usingFallbackPlayer = false) }
        }

        compositionRenderedFirstFrame = false
        runCatching {
            player.setComposition(composition)
            player.prepare()
            if (prevPos > 50L) {
                player.seekTo(prevPos)
            }
            player.playWhenReady = shouldPlay
            if (shouldPlay) {
                player.play()
                startFirstFrameWatchdog(project)
            }
        }.onFailure {
            forceFallbackForSession = true
            activateFallbackExoPlayer(project, prevPos, shouldPlay)
        }
    }

    private fun findClipAtPosition(positionMs: Long): ClipSegment? {
        var cursor = 0L
        for (clip in _uiState.value.project.clips) {
            val end = cursor + clip.editedDurationMs
            if (positionMs in cursor..end) return clip
            cursor = end
        }
        return _uiState.value.project.clips.lastOrNull()
    }

    // --- CapCut Pro Editing Features (Curves, Animation, Style, BG Removal, Retouch, Voice FX, Blur, Tracking, Relight, Draw, Beats, Voiceover, Captions, Lyrics, TTS, Copy/Paste/Replace/Reverse/Extract) ---

    fun updateSelectedClipSpeedCurve(config: SpeedCurveConfig) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Speed curve ${config.preset.displayName}",
            coalesceKeyForClip = { "speed_curve_${it.id}" }
        ) { it.copy(speedCurve = config) }
    }

    fun updateSelectedClipAnimation(config: ClipAnimationConfig) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Animation ${config.preset.displayName}",
            coalesceKeyForClip = { "clip_anim_${it.id}" }
        ) { it.copy(clipAnimation = config) }
    }

    fun updateSelectedClipStyle(config: ClipStyleConfig) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Style ${config.preset.displayName}",
            coalesceKeyForClip = { "clip_style_${it.id}" }
        ) { it.copy(styleConfig = config) }
    }

    fun updateSelectedClipBgRemoval(config: BgRemovalConfig) {
        val targetClip = _uiState.value.selectedClip
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Remove BG ${config.mode.label}",
            coalesceKeyForClip = { "bg_remove_${it.id}" }
        ) { it.copy(bgRemoval = config) }

        if (targetClip != null && config.mode == BgRemovalMode.AUTO_REMOVAL &&
            AiSubjectMatteService.getCachedMask(targetClip.id) == null
        ) {
            val sampleTimeMs = if (targetClip.isImage) 0L else {
                (targetClip.trimStartMs + targetClip.editedDurationMs / 2L).coerceAtLeast(0L)
            }
            viewModelScope.launch(safeCoroutineHandler) {
                val mask = AiSubjectMatteService.generateMaskForClip(
                    context = appContext,
                    clipId = targetClip.id,
                    uriString = targetClip.uriString,
                    isImage = targetClip.isImage,
                    sampleTimeMs = sampleTimeMs,
                    trimStartMs = targetClip.trimStartMs,
                    trimEndMs = targetClip.trimEndMs
                )
                if (mask != null) {
                    val latest = _uiState.value.project
                    if (latest.clips.any { it.id == targetClip.id && it.bgRemoval.mode == BgRemovalMode.AUTO_REMOVAL }) {
                        scheduleCompositionRebuild(latest, _playheadMsFlow.value)
                    }
                }
            }
        }
    }

    fun updateSelectedClipRetouch(config: RetouchConfig) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Retouch portrait",
            coalesceKeyForClip = { "retouch_${it.id}" }
        ) { it.copy(retouch = config) }
    }

    fun updateSelectedClipVoiceFx(config: ClipVoiceFxConfig) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Voice FX ${config.voiceEffect.displayName}",
            coalesceKeyForClip = { "voice_fx_${it.id}" }
        ) { it.copy(voiceFx = config) }
    }

    fun toggleSelectedClipAudioOnlyReverse() {
        val clip = _uiState.value.selectedClip ?: return
        if (clip.isImage) {
            showMessage("Image clips have no audio to reverse.")
            return
        }
        val current = clip.voiceFx
        if (current.audioReversed) {
            updateSelectedClip(
                rebuildPlayer = true,
                actionLabel = "Restore forward audio"
            ) { it.copy(voiceFx = it.voiceFx.copy(audioReversed = false)) }
            showMessage("Forward audio restored")
            return
        }
        val cachedUri = current.reversedAudioUriString
        val cachedValid = !cachedUri.isNullOrBlank() &&
            Uri.parse(cachedUri).path?.let { File(it).exists() && File(it).length() > 512L } == true
        if (cachedValid) {
            updateSelectedClip(
                rebuildPlayer = true,
                actionLabel = "Reverse audio only"
            ) { it.copy(voiceFx = it.voiceFx.copy(audioReversed = true)) }
            showMessage("Audio reversed (video kept forward)")
            return
        }
        showMessage("Reversing clip audio track...")
        viewModelScope.launch(safeCoroutineHandler) {
            val res = com.example.media.VideoReverseEngine.reverseAudioOnlyToWav(appContext, clip)
            res.onSuccess { wavUri ->
                val state = _uiState.value
                recordHistory(actionLabel = "Reverse audio only", category = EditOperationCategory.AUDIO)
                val updated = state.project.clips.map { c ->
                    if (c.id == clip.id) {
                        c.copy(voiceFx = c.voiceFx.copy(audioReversed = true, reversedAudioUriString = wavUri))
                    } else c
                }
                applyProjectUpdate(
                    state.project.copy(clips = updated, updatedAtMs = System.currentTimeMillis()),
                    rebuildPlayer = true
                )
                showMessage("Audio reversed while keeping video forward")
            }.onFailure { err ->
                showMessage("Audio reverse failed: ${err.localizedMessage ?: "No audio track"}")
            }
        }
    }

    fun updateSelectedClipMotionBlur(config: MotionBlurConfig) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Motion blur",
            coalesceKeyForClip = { "motion_blur_${it.id}" }
        ) { it.copy(motionBlur = config) }
    }

    fun updateSelectedClipCameraTracking(config: CameraTrackingConfig) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = if (config.isActive) "Track ${config.target.label}" else "Disable tracking",
            coalesceKeyForClip = { "cam_track_${it.id}" }
        ) { it.copy(cameraTracking = config) }
    }

    fun updateSelectedClipTrackingAnchor(x: Float, y: Float) {
        val current = _uiState.value.selectedClip?.cameraTracking ?: return
        val activeTarget = if (current.target == CameraTrackingTarget.NONE) CameraTrackingTarget.OBJECT else current.target
        updateSelectedClipCameraTracking(
            current.copy(
                target = activeTarget,
                targetX = x.coerceIn(-0.45f, 0.45f),
                targetY = y.coerceIn(-0.45f, 0.45f)
            )
        )
    }

    fun updateSelectedClipRelight(config: RelightConfig) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Relight ${config.preset.displayName}",
            coalesceKeyForClip = { "relight_${it.id}" }
        ) { it.copy(relight = config) }
    }

    fun toggleSelectedClipReverse() {
        val clip = _uiState.value.selectedClip ?: return
        if (clip.isReversed) {
            updateSelectedClip(
                rebuildPlayer = true,
                actionLabel = "Unreverse clip"
            ) { it.copy(isReversed = false) }
            showMessage("Normal forward playback restored")
            return
        }
        if (clip.isImage) {
            updateSelectedClip(
                rebuildPlayer = true,
                actionLabel = "Reverse image clip"
            ) { it.copy(isReversed = true) }
            showMessage("Reverse tag applied")
            return
        }
        // Check if cached reversed MP4 already exists on disk
        val cachedUri = clip.reversedUriString
        if (!cachedUri.isNullOrBlank()) {
            val parsed = Uri.parse(cachedUri)
            val exists = parsed.path?.let { File(it).exists() && File(it).length() > 1024L } == true
            if (exists) {
                updateSelectedClip(
                    rebuildPlayer = true,
                    actionLabel = "Reverse clip"
                ) { it.copy(isReversed = true) }
                showMessage("Reversed video playback active")
                return
            }
        }
        if (_uiState.value.isReversingClip) {
            showMessage("Already rendering reversed clip...")
            return
        }
        _uiState.update { it.copy(isReversingClip = true, reverseProgressPercent = 5) }
        showMessage("Rendering true reversed video & audio...")
        viewModelScope.launch(safeCoroutineHandler) {
            val result = com.example.media.VideoReverseEngine.renderReversedClip(
                context = appContext,
                clip = clip,
                onProgress = { pct ->
                    _uiState.update { it.copy(reverseProgressPercent = pct) }
                }
            )
            _uiState.update { it.copy(isReversingClip = false, reverseProgressPercent = null) }
            result.onSuccess { reversedUri ->
                val state = _uiState.value
                recordHistory(actionLabel = "Reverse clip", category = EditOperationCategory.CLIP)
                val updatedClips = state.project.clips.map { c ->
                    if (c.id == clip.id) c.copy(isReversed = true, reversedUriString = reversedUri) else c
                }
                applyProjectUpdate(
                    state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
                    rebuildPlayer = true
                )
                showMessage("True reverse playback ready for ${clip.displayName}")
            }.onFailure { err ->
                showMessage("Reverse render failed: ${err.localizedMessage ?: "Unsupported video codec"}")
            }
        }
    }

    fun updateSelectedClipKeyframeEasing(graph: KeyframeEasingGraph) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Graph ${graph.displayName}"
        ) { it.copy(keyframeEasing = graph) }
    }

    fun updateSelectedOverlayBlendMode(blendMode: OverlayBlendMode) {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        recordHistory(actionLabel = "Blend ${blendMode.label}", category = EditOperationCategory.EFFECT)
        val updatedOverlays = state.project.overlayClips.map { ov ->
            if (ov.id == target.id) ov.copy(blendMode = blendMode) else ov
        }
        applyProjectUpdate(
            state.project.copy(overlayClips = updatedOverlays, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun updateSelectedOverlayChromaKey(transform: (ChromaKeyConfig) -> ChromaKeyConfig) {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        val nextChroma = transform(target.chromaKey)
        if (nextChroma == target.chromaKey) return
        recordHistory(
            actionLabel = "PiP Chroma Key",
            coalesceKey = "pip_chroma_${target.id}",
            category = EditOperationCategory.EFFECT
        )
        val updatedOverlays = state.project.overlayClips.map { ov ->
            if (ov.id == target.id) ov.copy(chromaKey = nextChroma) else ov
        }
        applyProjectUpdate(
            state.project.copy(overlayClips = updatedOverlays, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun updateSelectedOverlayFilter(preset: ColorFilterPreset, intensity: Float) {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        val safeIntensity = intensity.coerceIn(0f, 1f)
        if (target.filterPreset == preset && kotlin.math.abs(target.filterIntensity - safeIntensity) < 0.01f) return
        recordHistory(
            actionLabel = "PiP Filter ${preset.displayName}",
            coalesceKey = "pip_filter_${target.id}",
            category = EditOperationCategory.EFFECT
        )
        val updatedOverlays = state.project.overlayClips.map { ov ->
            if (ov.id == target.id) ov.copy(filterPreset = preset, filterIntensity = safeIntensity) else ov
        }
        applyProjectUpdate(
            state.project.copy(overlayClips = updatedOverlays, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun updateSelectedOverlayColorGrade(transform: (ColorGradingConfig) -> ColorGradingConfig) {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        val nextGrade = transform(target.colorGrading)
        if (nextGrade == target.colorGrading) return
        recordHistory(
            actionLabel = "PiP Color Grade",
            coalesceKey = "pip_grade_${target.id}",
            category = EditOperationCategory.EFFECT
        )
        val updatedOverlays = state.project.overlayClips.map { ov ->
            if (ov.id == target.id) ov.copy(colorGrading = nextGrade) else ov
        }
        applyProjectUpdate(
            state.project.copy(overlayClips = updatedOverlays, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun updateSelectedOverlayPlanarPin(transform: (com.example.model.PlanarPinConfig) -> com.example.model.PlanarPinConfig) {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        val nextPin = transform(target.planarPin)
        if (nextPin == target.planarPin) return
        recordHistory(
            actionLabel = "PiP Planar Pin",
            coalesceKey = "pip_pin_${target.id}",
            category = EditOperationCategory.EFFECT
        )
        val updatedOverlays = state.project.overlayClips.map { ov ->
            if (ov.id == target.id) ov.copy(planarPin = nextPin) else ov
        }
        applyProjectUpdate(
            state.project.copy(overlayClips = updatedOverlays, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun setSelectedOverlayTrackIndex(trackIndex: Int) {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        val safeLane = trackIndex.coerceIn(1, 3)
        if (target.trackIndex == safeLane) return
        recordHistory(actionLabel = "Move PiP to V${safeLane + 1}", category = EditOperationCategory.CLIP)
        val updatedOverlays = state.project.overlayClips.map { ov ->
            if (ov.id == target.id) ov.copy(trackIndex = safeLane) else ov
        }
        applyProjectUpdate(
            state.project.copy(overlayClips = updatedOverlays, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage("Moved ${target.displayName} to Video Track V${safeLane + 1}")
    }

    fun toggleSelectedOverlayLock() {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        val updatedOverlays = state.project.overlayClips.map { ov ->
            if (ov.id == target.id) ov.copy(isLocked = !ov.isLocked) else ov
        }
        applyProjectUpdate(
            state.project.copy(overlayClips = updatedOverlays, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = false
        )
        showMessage(if (!target.isLocked) "Locked ${target.displayName}" else "Unlocked ${target.displayName}")
    }

    fun toggleSelectedOverlayHidden() {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        val updatedOverlays = state.project.overlayClips.map { ov ->
            if (ov.id == target.id) ov.copy(isHidden = !ov.isHidden) else ov
        }
        applyProjectUpdate(
            state.project.copy(overlayClips = updatedOverlays, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage(if (!target.isHidden) "Hid ${target.displayName}" else "Shown ${target.displayName}")
    }

    fun toggleSelectedOverlaySolo() {
        val state = _uiState.value
        val target = state.selectedOverlay ?: return
        val updatedOverlays = state.project.overlayClips.map { ov ->
            if (ov.id == target.id) ov.copy(isSolo = !ov.isSolo) else ov
        }
        applyProjectUpdate(
            state.project.copy(overlayClips = updatedOverlays, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage(if (!target.isSolo) "Soloed ${target.displayName}" else "Cleared Solo on ${target.displayName}")
    }

    fun copySelectedClip() {
        val selected = _uiState.value.selectedClip ?: return
        _uiState.update { it.copy(copiedClip = selected) }
        showMessage("Copied ${selected.displayName} — tap Paste to insert")
    }

    fun pasteCopiedClip() {
        val state = _uiState.value
        val clipboard = state.copiedClip ?: run {
            showMessage("Clipboard is empty. Copy a clip first.")
            return
        }
        val insertIdx = state.selectedClip?.let { sel ->
            state.project.clips.indexOfFirst { it.id == sel.id } + 1
        }?.coerceIn(0, state.project.clips.size) ?: state.project.clips.size

        recordHistory(actionLabel = "Paste clip")
        val pasted = clipboard.copy(id = UUID.randomUUID().toString())
        val updatedClips = state.project.clips.toMutableList().apply {
            add(insertIdx, pasted)
        }.mapIndexed { idx, c -> c.copy(orderIndex = idx) }
        applyProjectUpdate(
            state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            selectClipId = pasted.id,
            rebuildPlayer = true
        )
        showMessage("Pasted ${pasted.displayName}")
    }

    fun replaceSelectedClipMedia(uri: Uri) {
        val state = _uiState.value
        val target = state.selectedClip ?: return
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isImportingMedia = true) }
            val imported = LocalMediaFactory.importMediaUri(
                context = appContext,
                sourceUri = uri,
                projectId = state.project.id,
                orderIndex = target.orderIndex
            )
            _uiState.update { it.copy(isImportingMedia = false) }
            if (imported == null) {
                showMessage("Could not import replacement media.")
                return@launch
            }
            val currentState = _uiState.value
            recordHistory(actionLabel = "Replace clip media")
            val replaced = target.copy(
                uriString = imported.uriString,
                displayName = imported.displayName,
                isImage = imported.isImage,
                sourceDurationMs = imported.sourceDurationMs,
                trimStartMs = 0L,
                trimEndMs = imported.sourceDurationMs,
                thumbnails = imported.thumbnails,
                waveformPeaks = emptyList()
            )
            val updatedClips = currentState.project.clips.map { if (it.id == target.id) replaced else it }
            applyProjectUpdate(
                currentState.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
                selectClipId = replaced.id,
                rebuildPlayer = true
            )
            showMessage("Replaced with ${replaced.displayName}")
        }
    }

    fun extractAudioFromSelectedClip() {
        val clip = _uiState.value.selectedClip ?: return
        if (clip.isImage) {
            showMessage("Image clips have no audio track to extract.")
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            showMessage("Extracting audio from ${clip.displayName}…")
            val wavFile = AudioExtractorEngine.extractAudioToWav(
                context = appContext,
                sourceUri = Uri.parse(clip.uriString),
                clipTitle = clip.displayName
            )
            if (wavFile == null) {
                showMessage("No audio stream found in ${clip.displayName}.")
                return@launch
            }
            // Mute the original clip so extracted audio plays cleanly without doubling
            updateSelectedClipAudio(isMuted = true)
            attachAudioTrack(
                title = "Extracted • ${clip.displayName}",
                uriString = Uri.fromFile(wavFile).toString()
            )
            showMessage("Audio extracted to timeline track")
        }
    }

    fun setBeatSyncSensitivity(value: Float) {
        _uiState.update { it.copy(beatSyncSensitivity = value.coerceIn(0.15f, 1f)) }
    }

    fun setBeatSyncAutoTransitions(enabled: Boolean) {
        _uiState.update { it.copy(beatSyncAutoTransitions = enabled) }
    }

    fun autoDetectBeats() {
        val state = _uiState.value
        val sensitivity = state.beatSyncSensitivity
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningBeatSync = true) }
            try {
                var peaks = state.project.bgmWaveformPeaks
                val bgmUri = state.project.audioTrackUriString
                if (peaks.size < 16 && !bgmUri.isNullOrBlank()) {
                    peaks = AudioWaveformExtractor.extractWaveform(appContext, bgmUri, barCount = 128)
                }
                if (peaks.isEmpty()) {
                    peaks = state.selectedClip?.waveformPeaks.orEmpty()
                    val clipUri = state.selectedClip?.uriString
                    if (peaks.size < 16 && !clipUri.isNullOrBlank() && state.selectedClip?.isImage != true) {
                        peaks = AudioWaveformExtractor.extractWaveform(appContext, clipUri, barCount = 128)
                    }
                }
                val latest = _uiState.value
                val durMs = latest.totalDurationMs.coerceAtLeast(3_000L)
                val analysis = com.example.ai.BeatSyncMath.analyzePeaksAndBeats(
                    peaks = peaks,
                    durationMs = durMs,
                    sensitivity = sensitivity
                )
                recordHistory(actionLabel = "Auto-detect beats & transients", category = EditOperationCategory.AUDIO)
                applyProjectUpdate(
                    latest.project.copy(
                        bgmWaveformPeaks = peaks.ifEmpty { latest.project.bgmWaveformPeaks },
                        beatMarkers = analysis.beats,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = false
                )
                _uiState.update {
                    it.copy(
                        isRunningBeatSync = false,
                        estimatedBpm = analysis.estimatedBpm,
                        lastBeatSyncSummary = "Detected ${analysis.beats.size} beats & ${analysis.transientTimesMs.size} transient drops at ${analysis.estimatedBpm} BPM"
                    )
                }
                showMessage("Detected ${analysis.beats.size} beats (${analysis.estimatedBpm} BPM)")
            } catch (t: Throwable) {
                _uiState.update { it.copy(isRunningBeatSync = false) }
                showMessage("Beat detection error: ${t.message ?: "Unknown"}")
            }
        }
    }

    fun toggleBeatMarkerAtPlayhead() {
        val state = _uiState.value
        val tMs = _playheadMsFlow.value.coerceIn(0L, state.totalDurationMs.coerceAtLeast(1_000L))
        val existingIdx = state.project.beatMarkers.indexOfFirst { kotlin.math.abs(it.timeMs - tMs) <= 220L }
        val updated = if (existingIdx >= 0) {
            state.project.beatMarkers.toMutableList().apply { removeAt(existingIdx) }
        } else {
            (state.project.beatMarkers + BeatMarker(timeMs = tMs, strength = 0.9f)).sortedBy { it.timeMs }
        }
        recordHistory(actionLabel = if (existingIdx >= 0) "Remove beat" else "Add beat", category = EditOperationCategory.AUDIO)
        applyProjectUpdate(
            state.project.copy(beatMarkers = updated, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = false
        )
    }

    fun clearBeatMarkers() {
        val state = _uiState.value
        if (state.project.beatMarkers.isEmpty()) return
        recordHistory(actionLabel = "Clear beats", category = EditOperationCategory.AUDIO)
        applyProjectUpdate(
            state.project.copy(beatMarkers = emptyList(), updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = false
        )
        showMessage("Cleared beat markers")
    }

    fun startVoiceoverRecording() {
        val state = _uiState.value
        if (state.isRecordingVoiceover || state.isProcessingVoiceoverMaster || state.isLearningRoomNoise) return
        refreshHeadsetMonitorStatus()
        val voSettings = state.voiceoverStudioSettings
        _uiState.update {
            it.copy(
                isRecordingVoiceover = true,
                voiceoverDurationMs = 0L,
                voiceoverMicLevel = 0f,
                voiceoverRawCompareActive = false
            )
        }
        voiceoverRecorder.startRecording(
            scope = viewModelScope,
            onMeterUpdate = { rms, elapsedMs ->
                _uiState.update {
                    if (it.isRecordingVoiceover) {
                        it.copy(voiceoverMicLevel = rms, voiceoverDurationMs = elapsedMs)
                    } else it
                }
            },
            onError = { err ->
                _uiState.update { it.copy(isRecordingVoiceover = false, voiceoverMicLevel = 0f) }
                showMessage(err)
            },
            hardwareNoiseSuppressor = voSettings.hardwareNoiseSuppression,
            studioUnprocessedPreferred = voSettings.studioMicActive,
            liveMonitorEnabledProvider = {
                _uiState.value.voiceoverLiveMonitorEnabled && VoiceMicRecorder.isHeadphoneOrExternalOutputConnected(appContext)
            },
            liveMonitorSettingsProvider = { _uiState.value.voiceoverStudioSettings }
        )
    }

    fun stopVoiceoverRecording() {
        if (!_uiState.value.isRecordingVoiceover) return
        val startOffset = _playheadMsFlow.value
        viewModelScope.launch(safeCoroutineHandler) {
            val (samples, sampleRate) = voiceoverRecorder.stopAndCollectSamples()
            _uiState.update {
                it.copy(
                    isRecordingVoiceover = false,
                    voiceoverMicLevel = 0f,
                    isProcessingVoiceoverMaster = true
                )
            }
            if (samples.size < sampleRate / 5) {
                _uiState.update { it.copy(isProcessingVoiceoverMaster = false) }
                showMessage("Voiceover too short — hold record for at least 0.5s.")
                return@launch
            }

            val ts = System.currentTimeMillis()
            val outDir = File(appContext.filesDir, "voiceovers").apply { mkdirs() }
            val rawFile = File(outDir, "voiceover_raw_$ts.wav")
            withContext(Dispatchers.IO) {
                writeFloatSamplesToWav(rawFile, samples, sampleRate)
            }

            val current = _uiState.value
            val useStudioMic = current.voiceoverStudioSettings.studioMicModel != StudioMicModel.RAW_PHONE_MIC &&
                !current.voiceoverStudioSettings.bypassOriginal

            val (finalSettings, finalAnalysis, outputFile) = if (current.voiceoverAutoMaster && current.voiceoverStudioSettings.studioMicModel != StudioMicModel.RAW_PHONE_MIC) {
                val (adjusted, analysis) = withContext(Dispatchers.Default) {
                    VoiceStudioAudioMath.analyzeAndAutoAdjustVoice(
                        samples = samples,
                        sampleRate = sampleRate,
                        baseModel = current.voiceoverStudioSettings.studioMicModel,
                        currentSettings = current.voiceoverStudioSettings
                    )
                }
                val mastered = withContext(Dispatchers.Default) {
                    VoiceStudioAudioMath.renderOfflineMix(
                        voiceSamples = samples,
                        bgmSamples = null,
                        sampleRate = sampleRate,
                        settings = adjusted.copy(voiceVolume = 1.0f, bgmVolume = 0f, bypassOriginal = false)
                    )
                }
                val studioFile = File(outDir, "voiceover_studio_$ts.wav")
                withContext(Dispatchers.IO) {
                    writeFloatSamplesToWav(studioFile, mastered, sampleRate)
                }
                Triple(adjusted, analysis.summary, studioFile)
            } else if (useStudioMic) {
                val mastered = withContext(Dispatchers.Default) {
                    VoiceStudioAudioMath.renderOfflineMix(
                        voiceSamples = samples,
                        bgmSamples = null,
                        sampleRate = sampleRate,
                        settings = current.voiceoverStudioSettings.copy(voiceVolume = 1.0f, bgmVolume = 0f, bypassOriginal = false)
                    )
                }
                val studioFile = File(outDir, "voiceover_studio_$ts.wav")
                withContext(Dispatchers.IO) {
                    writeFloatSamplesToWav(studioFile, mastered, sampleRate)
                }
                Triple(
                    current.voiceoverStudioSettings,
                    "${current.voiceoverStudioSettings.studioMicModel.displayName} custom DSP applied",
                    studioFile
                )
            } else {
                Triple(
                    current.voiceoverStudioSettings,
                    "Raw mobile microphone take recorded",
                    rawFile
                )
            }

            val durationMs = ((samples.size * 1000L) / sampleRate).coerceAtLeast(500L)
            val titlePrefix = if (useStudioMic || current.voiceoverAutoMaster) {
                "${finalSettings.studioMicModel.displayName} VO"
            } else {
                "Voiceover"
            }
            val trackId = layerAudioStem(
                title = "$titlePrefix (${formatShortDur(durationMs)})",
                uriString = Uri.fromFile(outputFile).toString(),
                startOffsetMs = startOffset,
                durationMs = durationMs,
                volume = 1.0f,
                isVoiceover = true
            )
            _uiState.update {
                it.copy(
                    voiceoverStudioSettings = finalSettings,
                    voiceoverLastRawWavPath = rawFile.absolutePath,
                    voiceoverLastTrackId = trackId ?: it.voiceoverLastTrackId,
                    voiceoverAnalysisSummary = finalAnalysis,
                    voiceoverRawCompareActive = false,
                    isProcessingVoiceoverMaster = false
                )
            }
            // Auto-Duck background music track cleanly underneath all voiceover windows
            val updatedProj = _uiState.value.project
            if (finalSettings.autoDuckBgmOnVoiceover && !updatedProj.audioTrackUriString.isNullOrBlank()) {
                val totalDur = updatedProj.totalDurationMs.coerceAtLeast(1_000L)
                val voRanges = updatedProj.extraAudioTracks
                    .filter { it.isVoiceover && !it.isMuted }
                    .map { tr ->
                        tr.startOffsetMs.coerceAtLeast(0L)..(tr.startOffsetMs + tr.durationMs).coerceAtMost(totalDur)
                    }
                    .filter { it.last > it.first }
                if (voRanges.isNotEmpty()) {
                    val baseVol = updatedProj.audioVolume.coerceIn(0.15f, 1.5f)
                    val duckKfs = AudioVolumeEnvelope.buildAutoDuckKeyframes(
                        voiceRanges = voRanges,
                        totalDurationMs = totalDur,
                        normalVolume = baseVol,
                        duckVolume = (baseVol * 0.24f).coerceIn(0.10f, 0.28f)
                    )
                    applyProjectUpdate(
                        updatedProj.copy(bgmVolumeKeyframes = duckKfs, updatedAtMs = System.currentTimeMillis()),
                        rebuildPlayer = true
                    )
                }
            }
            showMessage("Studio Voiceover ready: $finalAnalysis")
        }
    }

    fun refreshHeadsetMonitorStatus() {
        val connected = VoiceMicRecorder.isHeadphoneOrExternalOutputConnected(appContext)
        _uiState.update { state ->
            state.copy(
                isHeadsetConnectedForMonitor = connected,
                voiceoverLiveMonitorEnabled = if (connected) state.voiceoverLiveMonitorEnabled else false
            )
        }
    }

    fun toggleVoiceoverLiveMonitor(enabled: Boolean) {
        val connected = VoiceMicRecorder.isHeadphoneOrExternalOutputConnected(appContext)
        if (enabled && !connected) {
            _uiState.update {
                it.copy(isHeadsetConnectedForMonitor = false, voiceoverLiveMonitorEnabled = false)
            }
            showMessage("Connect wired/Bluetooth headphones first to avoid feedback!")
            return
        }
        _uiState.update {
            it.copy(isHeadsetConnectedForMonitor = connected, voiceoverLiveMonitorEnabled = enabled)
        }
        showMessage(if (enabled) "Live Studio Monitor ON (Headphones)" else "Live Monitor OFF")
    }

    fun toggleVoiceoverAutoDuckBgm(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(voiceoverStudioSettings = state.voiceoverStudioSettings.copy(autoDuckBgmOnVoiceover = enabled))
        }
    }

    fun learnVoiceoverRoomNoise() {
        val state = _uiState.value
        if (state.isRecordingVoiceover || state.isLearningRoomNoise || state.isProcessingVoiceoverMaster) return
        _uiState.update {
            it.copy(
                isLearningRoomNoise = true,
                voiceoverMicLevel = 0f
            )
        }
        viewModelScope.launch(safeCoroutineHandler) {
            val result = voiceoverRecorder.captureRoomNoiseSample(durationMs = 2000L) { lvl ->
                _uiState.update { cur -> if (cur.isLearningRoomNoise) cur.copy(voiceoverMicLevel = lvl) else cur }
            }
            _uiState.update { it.copy(isLearningRoomNoise = false, voiceoverMicLevel = 0f) }
            result
                .onSuccess { (samples, sr) ->
                    val profile = withContext(Dispatchers.Default) {
                        VoiceStudioAudioMath.analyzeRoomNoisePrint(samples, sr)
                    }
                    _uiState.update { cur ->
                        val next = cur.voiceoverStudioSettings.copy(
                            learnedNoiseFloorDb = profile.measuredFloorDb,
                            roomNoiseLearned = true,
                            noiseGateThresholdDb = profile.recommendedGateThresholdDb,
                            noiseReductionAmount = maxOf(cur.voiceoverStudioSettings.noiseReductionAmount, profile.recommendedNoiseReduction),
                            lowHumCutEnabled = cur.voiceoverStudioSettings.lowHumCutEnabled || profile.lowHumCutRecommended
                        )
                        cur.copy(
                            voiceoverStudioSettings = next,
                            voiceoverAnalysisSummary = profile.summary
                        )
                    }
                    showMessage("Room Noise Learned • ${profile.summary}")
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Room noise print failed.")
                }
        }
    }

    fun selectVoiceoverMicModel(model: StudioMicModel) {
        _uiState.update { state ->
            val updated = state.voiceoverStudioSettings.withMicModel(model)
            state.copy(
                voiceoverStudioSettings = updated,
                voiceoverRawCompareActive = model == StudioMicModel.RAW_PHONE_MIC,
                voiceoverAnalysisSummary = "${model.displayName} • ${model.subtitle}"
            )
        }
        if (!_uiState.value.voiceoverLastRawWavPath.isNullOrBlank()) {
            applyCustomVoiceoverMix()
        }
    }

    fun toggleVoiceoverAutoMaster(enabled: Boolean) {
        _uiState.update { it.copy(voiceoverAutoMaster = enabled) }
    }

    fun updateVoiceoverStudioSettings(transform: (VoiceDspSettings) -> VoiceDspSettings) {
        _uiState.update { state ->
            state.copy(voiceoverStudioSettings = transform(state.voiceoverStudioSettings))
        }
    }

    fun runVoiceoverAutoAdjust() {
        val state = _uiState.value
        val rawPath = state.voiceoverLastRawWavPath
        if (rawPath.isNullOrBlank()) {
            val baseModel = if (state.voiceoverStudioSettings.studioMicModel == StudioMicModel.RAW_PHONE_MIC) {
                StudioMicModel.NEUMANN_U87
            } else {
                state.voiceoverStudioSettings.studioMicModel
            }
            val (calibrated, analysis) = VoiceStudioAudioMath.analyzeAndAutoAdjustVoice(
                samples = FloatArray(0),
                sampleRate = 44_100,
                baseModel = baseModel,
                currentSettings = state.voiceoverStudioSettings
            )
            _uiState.update {
                it.copy(
                    voiceoverStudioSettings = calibrated,
                    voiceoverAnalysisSummary = analysis.summary,
                    voiceoverRawCompareActive = false
                )
            }
            showMessage("${baseModel.displayName} Auto-Adjust armed for recording")
            return
        }

        if (state.isProcessingVoiceoverMaster) return
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isProcessingVoiceoverMaster = true) }
            val decoded = withContext(Dispatchers.IO) {
                val file = File(rawPath)
                if (!file.exists()) null
                else VoiceStudioAudioMath.decodeWavBytes(file.readBytes())
            }
            if (decoded == null) {
                _uiState.update { it.copy(isProcessingVoiceoverMaster = false) }
                showMessage("Raw recording not found. Record a new voiceover.")
                return@launch
            }
            val (samples, sr) = decoded
            val baseModel = if (state.voiceoverStudioSettings.studioMicModel == StudioMicModel.RAW_PHONE_MIC) {
                StudioMicModel.NEUMANN_U87
            } else {
                state.voiceoverStudioSettings.studioMicModel
            }
            val (adjusted, analysis) = withContext(Dispatchers.Default) {
                VoiceStudioAudioMath.analyzeAndAutoAdjustVoice(
                    samples = samples,
                    sampleRate = sr,
                    baseModel = baseModel,
                    currentSettings = state.voiceoverStudioSettings
                )
            }
            val mastered = withContext(Dispatchers.Default) {
                VoiceStudioAudioMath.renderOfflineMix(
                    voiceSamples = samples,
                    bgmSamples = null,
                    sampleRate = sr,
                    settings = adjusted.copy(voiceVolume = 1.0f, bgmVolume = 0f, bypassOriginal = false)
                )
            }
            val outFile = withContext(Dispatchers.IO) {
                val outDir = File(appContext.filesDir, "voiceovers").apply { mkdirs() }
                File(outDir, "voiceover_auto_${System.currentTimeMillis()}.wav").also { f ->
                    writeFloatSamplesToWav(f, mastered, sr)
                }
            }
            updateAttachedVoiceoverFile(
                outFile = outFile,
                titlePrefix = "${adjusted.studioMicModel.displayName} VO",
                durationMs = ((samples.size * 1000L) / sr).coerceAtLeast(500L)
            )
            _uiState.update {
                it.copy(
                    voiceoverStudioSettings = adjusted,
                    voiceoverAnalysisSummary = analysis.summary,
                    voiceoverRawCompareActive = false,
                    isProcessingVoiceoverMaster = false
                )
            }
            showMessage("Auto-Adjusted: ${analysis.summary}")
        }
    }

    fun applyCustomVoiceoverMix() {
        val state = _uiState.value
        val rawPath = state.voiceoverLastRawWavPath
        if (rawPath.isNullOrBlank()) {
            showMessage("Record a voiceover first to apply your custom studio mix.")
            return
        }
        if (state.isProcessingVoiceoverMaster) return
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isProcessingVoiceoverMaster = true) }
            val decoded = withContext(Dispatchers.IO) {
                val file = File(rawPath)
                if (!file.exists()) null
                else VoiceStudioAudioMath.decodeWavBytes(file.readBytes())
            }
            if (decoded == null) {
                _uiState.update { it.copy(isProcessingVoiceoverMaster = false) }
                return@launch
            }
            val (samples, sr) = decoded
            val settings = _uiState.value.voiceoverStudioSettings
            val useRaw = settings.studioMicModel == StudioMicModel.RAW_PHONE_MIC || settings.bypassOriginal
            val outFile = if (useRaw) {
                File(rawPath)
            } else {
                val mastered = withContext(Dispatchers.Default) {
                    VoiceStudioAudioMath.renderOfflineMix(
                        voiceSamples = samples,
                        bgmSamples = null,
                        sampleRate = sr,
                        settings = settings.copy(voiceVolume = 1.0f, bgmVolume = 0f, bypassOriginal = false)
                    )
                }
                withContext(Dispatchers.IO) {
                    val outDir = File(appContext.filesDir, "voiceovers").apply { mkdirs() }
                    File(outDir, "voiceover_custom_${System.currentTimeMillis()}.wav").also { f ->
                        writeFloatSamplesToWav(f, mastered, sr)
                    }
                }
            }
            updateAttachedVoiceoverFile(
                outFile = outFile,
                titlePrefix = if (useRaw) "Raw Phone VO" else "${settings.studioMicModel.displayName} VO",
                durationMs = ((samples.size * 1000L) / sr).coerceAtLeast(500L)
            )
            _uiState.update {
                it.copy(
                    voiceoverRawCompareActive = useRaw,
                    isProcessingVoiceoverMaster = false,
                    voiceoverAnalysisSummary = if (useRaw) "Comparing raw phone mic audio" else "${settings.studioMicModel.displayName} custom mix applied"
                )
            }
            showMessage(if (useRaw) "Switched to Raw Phone Mic" else "Custom studio voiceover mix applied")
        }
    }

    fun toggleVoiceoverRawCompare() {
        val state = _uiState.value
        val rawPath = state.voiceoverLastRawWavPath ?: return
        if (state.isProcessingVoiceoverMaster) return
        val nextRaw = !state.voiceoverRawCompareActive
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isProcessingVoiceoverMaster = true) }
            val rawFile = File(rawPath)
            val decoded = withContext(Dispatchers.IO) {
                if (!rawFile.exists()) null
                else VoiceStudioAudioMath.decodeWavBytes(rawFile.readBytes())
            }
            if (decoded == null) {
                _uiState.update { it.copy(isProcessingVoiceoverMaster = false) }
                return@launch
            }
            val (samples, sr) = decoded
            val settings = state.voiceoverStudioSettings
            val targetFile = if (nextRaw) {
                rawFile
            } else {
                val studioSettings = if (settings.studioMicModel == StudioMicModel.RAW_PHONE_MIC) {
                    settings.withMicModel(StudioMicModel.NEUMANN_U87)
                } else settings
                val mastered = withContext(Dispatchers.Default) {
                    VoiceStudioAudioMath.renderOfflineMix(
                        voiceSamples = samples,
                        bgmSamples = null,
                        sampleRate = sr,
                        settings = studioSettings.copy(voiceVolume = 1.0f, bgmVolume = 0f, bypassOriginal = false)
                    )
                }
                withContext(Dispatchers.IO) {
                    val outDir = File(appContext.filesDir, "voiceovers").apply { mkdirs() }
                    File(outDir, "voiceover_ab_${System.currentTimeMillis()}.wav").also { f ->
                        writeFloatSamplesToWav(f, mastered, sr)
                    }
                }
            }
            updateAttachedVoiceoverFile(
                outFile = targetFile,
                titlePrefix = if (nextRaw) "Raw Phone VO" else "${settings.studioMicModel.displayName} VO",
                durationMs = ((samples.size * 1000L) / sr).coerceAtLeast(500L)
            )
            _uiState.update {
                it.copy(
                    voiceoverRawCompareActive = nextRaw,
                    isProcessingVoiceoverMaster = false
                )
            }
            showMessage(if (nextRaw) "A/B: Raw Phone Mic" else "A/B: Studio Condenser Mastered")
        }
    }

    private suspend fun updateAttachedVoiceoverFile(
        outFile: File,
        titlePrefix: String,
        durationMs: Long
    ) {
        val uriStr = Uri.fromFile(outFile).toString()
        val peaks = withContext(Dispatchers.IO) {
            runCatching { AudioWaveformExtractor.extractWaveform(appContext, uriStr) }
                .getOrDefault(emptyList())
        }
        val state = _uiState.value
        val targetId = state.voiceoverLastTrackId
        val existingIdx = state.project.extraAudioTracks.indexOfFirst { it.id == targetId }
        if (existingIdx >= 0) {
            val updatedTracks = state.project.extraAudioTracks.map { tr ->
                if (tr.id == targetId) {
                    tr.copy(
                        title = "$titlePrefix (${formatShortDur(durationMs)})",
                        uriString = uriStr,
                        durationMs = durationMs,
                        waveformPeaks = peaks
                    )
                } else tr
            }
            applyProjectUpdate(
                state.project.copy(
                    extraAudioTracks = updatedTracks,
                    updatedAtMs = System.currentTimeMillis()
                ),
                rebuildPlayer = true
            )
        } else {
            val newId = layerAudioStem(
                title = "$titlePrefix (${formatShortDur(durationMs)})",
                uriString = uriStr,
                startOffsetMs = _playheadMsFlow.value,
                durationMs = durationMs,
                volume = 1.0f,
                isVoiceover = true
            )
            _uiState.update { it.copy(voiceoverLastTrackId = newId ?: it.voiceoverLastTrackId) }
        }
    }

    private fun writeFloatSamplesToWav(outFile: File, samples: FloatArray, sampleRate: Int) {
        val pcmBytes = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + pcmBytes)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(pcmBytes)
        }.array()
        val pcmBuf = ByteArray(pcmBytes)
        for (i in samples.indices) {
            val s = (samples[i].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
            pcmBuf[i * 2] = (s.toInt() and 0xFF).toByte()
            pcmBuf[i * 2 + 1] = ((s.toInt() shr 8) and 0xFF).toByte()
        }
        FileOutputStream(outFile).use { fos ->
            fos.write(header)
            fos.write(pcmBuf)
        }
    }

    private fun formatShortDur(ms: Long): String {
        val sec = (ms / 1000L).coerceAtLeast(1L)
        return "${sec}s"
    }

    fun generateAutoCaptions(
        script: String,
        wordsPerChunk: Int,
        bubble: TextBubblePreset,
        wordHighlight: Boolean = true
    ) {
        val state = _uiState.value
        if (state.project.clips.isEmpty()) {
            showMessage("Add a clip before generating Auto Captions.")
            return
        }
        val captions = AutoCaptionsAndLyricsEngine.generateTimedCaptions(
            scriptText = script,
            projectId = state.project.id,
            startOrderIndex = state.project.textOverlays.size,
            totalDurationMs = state.totalDurationMs,
            wordsPerCaption = wordsPerChunk,
            bubblePreset = bubble,
            wordHighlight = wordHighlight
        )
        if (captions.isEmpty()) return
        recordHistory(actionLabel = "Generate ${captions.size} auto captions", category = EditOperationCategory.EFFECT)
        _uiState.update { it.copy(selectedTextOverlayId = captions.first().id, activeTool = EditorTool.TEXT_OVERLAY) }
        applyProjectUpdate(
            state.project.copy(
                textOverlays = state.project.textOverlays + captions,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Generated ${captions.size} timed captions")
    }

    fun applyCaptionStyleToAll(
        style: com.example.model.CaptionVisualStyle,
        wordPopEnabled: Boolean
    ) {
        val state = _uiState.value
        val existing = state.project.textOverlays
        if (existing.isEmpty()) {
            showMessage("Generate or add captions first before restyling.")
            return
        }
        recordHistory(actionLabel = "Restyle All Captions (${style.label})", category = EditOperationCategory.EFFECT)
        val restyled = existing.mapIndexed { idx, overlay ->
            com.example.ai.VideoAutoCaptionEngine.restyleTextOverlay(
                item = overlay,
                style = style,
                wordPopEnabled = wordPopEnabled,
                index = idx
            )
        }
        _uiState.update { it.copy(selectedTextOverlayId = restyled.firstOrNull()?.id) }
        applyProjectUpdate(
            state.project.copy(
                textOverlays = restyled,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Restyled ${restyled.size} captions to ${style.label}")
    }

    fun generateAutoLyrics(lyrics: String) {
        val state = _uiState.value
        if (state.project.clips.isEmpty()) {
            showMessage("Add a clip before generating Auto Lyrics.")
            return
        }
        val lyricOverlays = AutoCaptionsAndLyricsEngine.generateBeatSyncedLyrics(
            lyricsText = lyrics,
            beatMarkers = state.project.beatMarkers,
            projectId = state.project.id,
            startOrderIndex = state.project.textOverlays.size,
            totalDurationMs = state.totalDurationMs
        )
        if (lyricOverlays.isEmpty()) return
        recordHistory(actionLabel = "Generate ${lyricOverlays.size} auto lyrics", category = EditOperationCategory.EFFECT)
        _uiState.update { it.copy(selectedTextOverlayId = lyricOverlays.first().id, activeTool = EditorTool.TEXT_OVERLAY) }
        applyProjectUpdate(
            state.project.copy(
                textOverlays = state.project.textOverlays + lyricOverlays,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Added ${lyricOverlays.size} beat-synced lyric lines")
    }

    fun synthesizeTextToSpeech(text: String, voiceStyle: TtsVoiceStyle) {
        if (_uiState.value.isSynthesizingTts) return
        val startOffset = _playheadMsFlow.value
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isSynthesizingTts = true) }
            val wavFile = TextToSpeechSynthesizer.synthesizeToWav(
                context = appContext,
                text = text,
                voiceStyle = voiceStyle
            )
            _uiState.update { it.copy(isSynthesizingTts = false) }
            if (wavFile == null) {
                showMessage("Device TTS engine could not synthesize speech. Check Android TTS settings.")
                return@launch
            }
            val wavUri = Uri.fromFile(wavFile).toString()
            val durMs = withContext(Dispatchers.IO) {
                val r = android.media.MediaMetadataRetriever()
                try {
                    r.setDataSource(wavFile.absolutePath)
                    r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 3_000L
                } catch (_: Throwable) {
                    3_000L
                } finally {
                    runCatching { r.release() }
                }
            }
            layerAudioStem(
                title = "TTS (${voiceStyle.displayName})",
                uriString = wavUri,
                startOffsetMs = startOffset,
                durationMs = durMs.coerceAtLeast(500L),
                volume = 1.0f,
                isVoiceover = true
            )
        }
    }

    fun setDrawBrushStyle(style: DrawBrushStyle) {
        _uiState.update { it.copy(drawBrushStyle = style) }
    }

    fun setDrawColorHex(colorHex: Long) {
        _uiState.update { it.copy(drawColorHex = colorHex) }
    }

    fun onVoiceoverPermissionDenied() {
        showMessage("Microphone permission is needed to record voiceover.")
    }

    fun setDrawStrokeWidth(widthDp: Float) {
        _uiState.update { it.copy(drawStrokeWidthDp = widthDp.coerceIn(1.5f, 18f)) }
    }

    fun addDrawingStroke(stroke: DrawingStroke) {
        val state = _uiState.value
        recordHistory(actionLabel = "Draw stroke", category = EditOperationCategory.EFFECT)
        applyProjectUpdate(
            state.project.copy(
                drawingStrokes = state.project.drawingStrokes + stroke,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
    }

    fun undoDrawingStroke() {
        val state = _uiState.value
        if (state.project.drawingStrokes.isEmpty()) return
        recordHistory(actionLabel = "Undo drawing stroke", category = EditOperationCategory.EFFECT)
        applyProjectUpdate(
            state.project.copy(
                drawingStrokes = state.project.drawingStrokes.dropLast(1),
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
    }

    fun clearDrawingStrokes() {
        val state = _uiState.value
        if (state.project.drawingStrokes.isEmpty() && state.project.vectorShapes.isEmpty()) return
        recordHistory(actionLabel = "Clear drawings", category = EditOperationCategory.EFFECT)
        applyProjectUpdate(
            state.project.copy(
                drawingStrokes = emptyList(),
                vectorShapes = emptyList(),
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Cleared all drawing strokes and vector shapes")
    }

    fun addVectorTrimShape(kind: com.example.model.VectorShapeKind) {
        val state = _uiState.value
        val nowMs = _playheadMsFlow.value.coerceAtLeast(0L)
        val item = com.example.model.VectorTrimShapeItem(
            kind = kind,
            colorHex = state.drawColorHex,
            strokeWidthDp = state.drawStrokeWidthDp.coerceIn(2f, 16f),
            startTimeMs = nowMs,
            durationMs = 5_000L,
            animateDrawOn = true
        )
        recordHistory(actionLabel = "Add vector ${kind.label}", category = EditOperationCategory.EFFECT)
        applyProjectUpdate(
            state.project.copy(
                vectorShapes = state.project.vectorShapes + item,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Added animated ${kind.label} trim path at playhead")
    }

    fun undoVectorTrimShape() {
        val state = _uiState.value
        if (state.project.vectorShapes.isEmpty()) return
        recordHistory(actionLabel = "Undo vector shape", category = EditOperationCategory.EFFECT)
        applyProjectUpdate(
            state.project.copy(
                vectorShapes = state.project.vectorShapes.dropLast(1),
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
    }

    // --- Modular 3D Editing, Viewport Assistants & Null Object Parenting (Alight Motion Style) ---

    fun open3DStudio(forText: Boolean = false) {
        val canTargetText = forText && _uiState.value.selectedTextOverlay != null
        _uiState.update {
            it.copy(
                activeTool = EditorTool.TRANSFORM_3D,
                transform3DTargetIsText = canTargetText
            )
        }
    }

    fun updateActiveTransform3D(transform: (Transform3DConfig) -> Transform3DConfig) {
        val state = _uiState.value
        val textTarget = state.selectedTextOverlay
        if (state.transform3DTargetIsText && textTarget != null) {
            val target = textTarget
            val nextCfg = transform(target.transform3D)
            if (nextCfg == target.transform3D) return
            val alreadyAttached = target.transform3D.enabled && nextCfg.enabled &&
                target.transform3D.parentLayerId == nextCfg.parentLayerId &&
                target.transform3D.keyframes.size == nextCfg.keyframes.size
            LiveTransform3DStore.update(target.id, nextCfg)
            if (alreadyAttached && runCatching { _compositionPlayer?.isPlaying == true }.getOrDefault(false)) {
                // Live 60fps shader uniform update without tearing down CompositionPlayer
                recordHistory(actionLabel = "3D Transform Text", coalesceKey = "t3d_text_${target.id}", category = EditOperationCategory.EFFECT)
                val updatedTexts = state.project.textOverlays.map { t ->
                    if (t.id == target.id) t.copy(transform3D = nextCfg) else t
                }
                applyProjectUpdate(
                    updated = state.project.copy(textOverlays = updatedTexts, updatedAtMs = System.currentTimeMillis()),
                    rebuildPlayer = false
                )
            } else {
                updateSelectedTextOverlay("t3d_text", "3D Transform Text") { item ->
                    item.copy(transform3D = nextCfg)
                }
            }
        } else {
            val clip = state.selectedClip ?: return
            val nextCfg = transform(clip.transform3D)
            if (nextCfg == clip.transform3D) return
            val alreadyAttached = clip.transform3D.isActive && nextCfg.isActive &&
                clip.transform3D.parentLayerId == nextCfg.parentLayerId &&
                clip.transform3D.keyframes.size == nextCfg.keyframes.size
            LiveTransform3DStore.update(clip.id, nextCfg)
            val isPlayingNow = runCatching { _compositionPlayer?.isPlaying == true }.getOrDefault(false)
            updateSelectedClip(
                rebuildPlayer = !(alreadyAttached && isPlayingNow),
                actionLabel = "3D Transform Clip",
                coalesceKeyForClip = { "t3d_clip_${it.id}" }
            ) { c ->
                c.copy(transform3D = nextCfg)
            }
        }
    }

    fun resetActiveTransform3D() {
        val state = _uiState.value
        val targetId = if (state.transform3DTargetIsText) state.selectedTextOverlay?.id else state.selectedClip?.id
        if (targetId != null) LiveTransform3DStore.remove(targetId)
        updateActiveTransform3D { Transform3DConfig(enabled = false) }
        showMessage("Reset 3D transform")
    }

    fun onTransform3DGizmoDrag(
        dxNorm: Float,
        dyNorm: Float,
        mode: GizmoMode,
        axis: GizmoAxis = GizmoAxis.FREE
    ) {
        if (mode == GizmoMode.NONE) return
        val state = _uiState.value
        val isText = state.transform3DTargetIsText && state.selectedTextOverlay != null
        val targetId = if (isText) state.selectedTextOverlay?.id else state.selectedClip?.id
        val prevCfg = if (isText) state.selectedTextOverlay?.transform3D else state.selectedClip?.transform3D
        if (targetId == null || prevCfg == null) return

        val nextCfg = when (mode) {
            GizmoMode.NONE -> prevCfg
            GizmoMode.TRANSLATE -> when (axis) {
                GizmoAxis.X -> prevCfg.copy(enabled = true, posX = (prevCfg.posX + dxNorm * 2.0f).coerceIn(-1.5f, 1.5f))
                GizmoAxis.Y -> prevCfg.copy(enabled = true, posY = (prevCfg.posY - dyNorm * 2.0f).coerceIn(-1.5f, 1.5f))
                GizmoAxis.Z -> prevCfg.copy(enabled = true, posZ = (prevCfg.posZ + (dyNorm - dxNorm) * 1.6f).coerceIn(-2.0f, 1.2f))
                GizmoAxis.FREE -> prevCfg.copy(
                    enabled = true,
                    posX = (prevCfg.posX + dxNorm * 2.0f).coerceIn(-1.5f, 1.5f),
                    posY = (prevCfg.posY - dyNorm * 2.0f).coerceIn(-1.5f, 1.5f)
                )
            }
            GizmoMode.ROTATE -> when (axis) {
                GizmoAxis.Z -> prevCfg.copy(enabled = true, rotZ = (prevCfg.rotZ + (dxNorm + dyNorm) * 240f).coerceIn(-180f, 180f))
                else -> prevCfg.copy(
                    enabled = true,
                    rotY = (prevCfg.rotY + dxNorm * 220f).coerceIn(-180f, 180f),
                    rotX = (prevCfg.rotX + dyNorm * 220f).coerceIn(-180f, 180f)
                )
            }
            GizmoMode.SCALE -> when (axis) {
                GizmoAxis.X -> prevCfg.copy(enabled = true, scaleX = (prevCfg.scaleX + dxNorm * 1.6f).coerceIn(0.15f, 3.0f))
                GizmoAxis.Y -> prevCfg.copy(enabled = true, scaleY = (prevCfg.scaleY - dyNorm * 1.6f).coerceIn(0.15f, 3.0f))
                else -> {
                    val delta = (dxNorm - dyNorm) * 1.4f
                    val nextScale = (prevCfg.scaleX + delta).coerceIn(0.15f, 3.0f)
                    prevCfg.copy(enabled = true, scaleX = nextScale, scaleY = nextScale)
                }
            }
        }
        if (nextCfg == prevCfg) return

        // Push instantly to lock-free OpenGL uniform store (zero CompositionPlayer rebuild during drag!)
        LiveTransform3DStore.update(targetId, nextCfg)
        val wasAlreadyAttached = prevCfg.isActive
        val isPlayingNow = runCatching { _compositionPlayer?.isPlaying == true }.getOrDefault(false)

        if (isText) {
            recordHistory(actionLabel = "3D Gizmo Text", coalesceKey = "t3d_gizmo_$targetId", category = EditOperationCategory.EFFECT)
            val updatedTexts = state.project.textOverlays.map { t ->
                if (t.id == targetId) t.copy(transform3D = nextCfg) else t
            }
            applyProjectUpdate(
                updated = state.project.copy(textOverlays = updatedTexts, updatedAtMs = System.currentTimeMillis()),
                rebuildPlayer = !wasAlreadyAttached
            )
        } else {
            updateSelectedClip(
                rebuildPlayer = !wasAlreadyAttached,
                actionLabel = "3D Gizmo Clip",
                coalesceKeyForClip = { "t3d_gizmo_${it.id}" }
            ) { clip ->
                clip.copy(transform3D = nextCfg)
            }
        }
        // When paused, seek current position lightly without rebuilding pipeline if already attached
        if (wasAlreadyAttached && !isPlayingNow) {
            runCatching {
                _compositionPlayer?.let { p ->
                    p.seekTo(_playheadMsFlow.value.coerceAtLeast(0L))
                }
            }
        }
    }

    fun onTransform3DGizmoDragEnd() {
        val project = _uiState.value.project
        if (project.clips.isEmpty()) return
        val isPlayingNow = runCatching { _compositionPlayer?.isPlaying == true }.getOrDefault(false)
        // If paused, ensure final frame reflects exact live GPU state; if playing, shader is already live at 60fps
        if (!isPlayingNow) {
            scheduleCompositionRebuild(project, targetPlayheadMs = _playheadMsFlow.value)
        }
        scheduleProjectSave(project)
    }

    fun updateAssistants3D(transform: (Assistants3DState) -> Assistants3DState) {
        val prevQuality = _uiState.value.assistants3D.previewQuality
        val nextAssistants = transform(_uiState.value.assistants3D)
        _uiState.update {
            it.copy(
                assistants3D = nextAssistants,
                previewQuality = nextAssistants.previewQuality
            )
        }
        if (nextAssistants.previewQuality != prevQuality && _uiState.value.project.clips.isNotEmpty()) {
            scheduleCompositionRebuild(_uiState.value.project, _playheadMsFlow.value)
        }
    }

    fun addNullObject() {
        val state = _uiState.value
        val nextNum = state.project.nullObjects.size + 1
        val newNull = NullObjectLayer(
            name = "Null $nextNum",
            transform3D = Transform3DConfig(enabled = true)
        )
        recordHistory(actionLabel = "Add ${newNull.name}", category = EditOperationCategory.EFFECT)
        applyProjectUpdate(
            updated = state.project.copy(
                nullObjects = state.project.nullObjects + newNull,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = false
        )
        showMessage("Created ${newNull.name} controller")
    }

    fun updateNullObject(nullId: String, transform: (Transform3DConfig) -> Transform3DConfig) {
        val state = _uiState.value
        val existing = state.project.nullObjects.firstOrNull { it.id == nullId } ?: return
        val nextCfg = transform(existing.transform3D)
        if (nextCfg == existing.transform3D) return
        LiveTransform3DStore.update(nullId, nextCfg)
        val updatedNulls = state.project.nullObjects.map { n ->
            if (n.id == nullId) n.copy(transform3D = nextCfg) else n
        }
        val isPlayingNow = runCatching { _compositionPlayer?.isPlaying == true }.getOrDefault(false)
        recordHistory(actionLabel = "Edit Null 3D", coalesceKey = "null_3d_$nullId", category = EditOperationCategory.EFFECT)
        applyProjectUpdate(
            updated = state.project.copy(
                nullObjects = updatedNulls,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = !isPlayingNow
        )
    }

    fun deleteNullObject(nullId: String) {
        val state = _uiState.value
        if (state.project.nullObjects.none { it.id == nullId }) return
        LiveTransform3DStore.remove(nullId)
        recordHistory(actionLabel = "Delete Null Object", category = EditOperationCategory.EFFECT)
        val remaining = state.project.nullObjects.filterNot { it.id == nullId }
        val cleaned = clearDanglingParentLinks(
            project = state.project.copy(nullObjects = remaining, updatedAtMs = System.currentTimeMillis()),
            removedLayerId = nullId
        )
        applyProjectUpdate(updated = cleaned, rebuildPlayer = true)
        showMessage("Deleted Null Object & cleared child links")
    }

    fun toggle3DKeyframeAtPlayhead() {
        val state = _uiState.value
        val playheadMs = _playheadMsFlow.value
        val textTarget = state.selectedTextOverlay
        val localTimeMs = if (state.transform3DTargetIsText && textTarget != null) {
            (playheadMs - textTarget.startTimeMs).coerceAtLeast(0L)
        } else {
            val clip = state.selectedClip ?: return
            val range = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, clip.id)
            if (range != null) (playheadMs - range.first).coerceIn(0L, clip.editedDurationMs) else 0L
        }
        updateActiveTransform3D { cfg ->
            val exists = cfg.keyframes.any { kotlin.math.abs(it.timeMs - localTimeMs) <= 120L }
            val nextKfs = if (exists) {
                cfg.keyframes.filterNot { kotlin.math.abs(it.timeMs - localTimeMs) <= 120L }
            } else {
                Transform3DEngine.upsertKeyframe(
                    existing = cfg.keyframes,
                    timeMs = localTimeMs,
                    config = cfg,
                    easing = cfg.defaultEasing
                )
            }
            cfg.copy(enabled = true, keyframes = nextKfs)
        }
    }

    fun clear3DKeyframes() {
        updateActiveTransform3D { it.copy(keyframes = emptyList()) }
        showMessage("Cleared 3D keyframes")
    }

    fun updateCamera3D(transform: (com.example.model.Camera3DConfig) -> com.example.model.Camera3DConfig) {
        val state = _uiState.value
        val nextCam = transform(state.project.camera3D)
        recordHistory(
            actionLabel = if (nextCam.enabled) "Adjust 3D Camera" else "Disable 3D Camera",
            coalesceKey = "camera_3d_scene",
            category = EditOperationCategory.EFFECT
        )
        applyProjectUpdate(
            updated = state.project.copy(
                camera3D = nextCam,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
    }

    fun upsertCamera3DKeyframeAtPlayhead() {
        val tMs = _playheadMsFlow.value.coerceAtLeast(0L)
        updateCamera3D { cam ->
            val updatedKfs = Transform3DEngine.upsertCamera3DKeyframe(
                existing = cam.keyframes,
                timeMs = tMs,
                camera3D = cam
            )
            cam.copy(enabled = true, keyframes = updatedKfs)
        }
        showMessage("3D Camera keyframe saved at ${tMs}ms")
    }

    fun deleteCamera3DKeyframeAtPlayhead() {
        val tMs = _playheadMsFlow.value.coerceAtLeast(0L)
        updateCamera3D { cam ->
            cam.copy(
                keyframes = Transform3DEngine.removeCamera3DKeyframeNear(cam.keyframes, tMs)
            )
        }
        showMessage("Removed nearby 3D Camera keyframe")
    }

    fun clearCamera3DKeyframes() {
        updateCamera3D { cam -> cam.copy(keyframes = emptyList()) }
        showMessage("Cleared 3D Camera keyframes")
    }

    fun selectModel3D(modelId: String?) {
        _uiState.update { it.copy(selectedModel3DId = modelId) }
    }

    fun addBuiltIn3DProp(prop: BuiltIn3DProp) {
        val state = _uiState.value
        val playhead = _playheadMsFlow.value
        val total = state.project.totalDurationMs.coerceAtLeast(8_000L)
        val item = Obj3DLayerItem(
            displayName = prop.label,
            builtInProp = prop,
            objUriString = null,
            materialStyle = if (prop == BuiltIn3DProp.TORUS_RING) Material3DStyle.NEON_WIRE else Material3DStyle.METALLIC,
            tintColorHex = when (prop) {
                BuiltIn3DProp.STAR_BADGE -> 0xFFFACC15L
                BuiltIn3DProp.PLAY_PRISM -> 0xFFEF4444L
                BuiltIn3DProp.TORUS_RING -> 0xFFA855F7L
                BuiltIn3DProp.PHONE_FRAME -> 0xFF38BDF8L
                else -> 0xFF00E5FFL
            },
            startTimeMs = playhead.coerceIn(0L, (total - 1_500L).coerceAtLeast(0L)),
            durationMs = (total - playhead).coerceIn(2_500L, 12_000L)
        )
        recordHistory(
            actionLabel = "Add ${prop.label}",
            category = EditOperationCategory.EFFECT
        )
        _uiState.update { it.copy(selectedModel3DId = item.id) }
        applyProjectUpdate(
            updated = state.project.copy(
                models3D = state.project.models3D + item,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Added 3D ${prop.label} onto timeline")
    }

    fun importObj3DModelFromUri(uri: Uri) {
        viewModelScope.launch(safeCoroutineHandler) {
            val imported = withContext(Dispatchers.IO) {
                runCatching {
                    var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Model.obj"
                    appContext.contentResolver.query(
                        uri,
                        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) {
                                cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                            }
                        }
                    }
                    val rawText = appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        val buf = CharArray(2_500_000)
                        val count = it.read(buf)
                        if (count > 0) String(buf, 0, count) else ""
                    }.orEmpty()
                    val cleanTitle = displayName.substringBeforeLast('.').ifBlank { "Custom 3D Model" }
                    val mesh = Obj3DMeshEngine.parseObjText(rawText, name = cleanTitle) ?: return@runCatching null
                    val dir = File(appContext.filesDir, "models_3d").apply { mkdirs() }
                    val safeName = cleanTitle.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24).ifBlank { "obj_model" }
                    val localFile = File(dir, "${safeName}_${System.currentTimeMillis()}.obj")
                    localFile.writeText(rawText, Charsets.UTF_8)
                    val localUriStr = Uri.fromFile(localFile).toString()
                    Obj3DMeshEngine.cacheParsedObj(localUriStr, mesh)
                    Triple(cleanTitle, localUriStr, mesh.faces.size)
                }.getOrNull()
            }
            if (imported == null) {
                showMessage("Could not parse .OBJ file — select a valid Wavefront .obj with v/f faces")
                return@launch
            }
            val (title, localUriStr, triCount) = imported
            val state = _uiState.value
            val playhead = _playheadMsFlow.value
            val total = state.project.totalDurationMs.coerceAtLeast(8_000L)
            val item = Obj3DLayerItem(
                displayName = title,
                builtInProp = null,
                objUriString = localUriStr,
                materialStyle = Material3DStyle.METALLIC,
                tintColorHex = 0xFF00E5FFL,
                startTimeMs = playhead.coerceIn(0L, (total - 1_500L).coerceAtLeast(0L)),
                durationMs = (total - playhead).coerceIn(3_000L, 12_000L)
            )
            recordHistory(
                actionLabel = "Import 3D .OBJ ($title)",
                category = EditOperationCategory.EFFECT
            )
            _uiState.update { it.copy(selectedModel3DId = item.id) }
            applyProjectUpdate(
                updated = state.project.copy(
                    models3D = state.project.models3D + item,
                    updatedAtMs = System.currentTimeMillis()
                ),
                rebuildPlayer = true
            )
            showMessage("Imported 3D .OBJ '$title' ($triCount triangles)")
        }
    }

    fun updateModel3D(modelId: String, transform: (Obj3DLayerItem) -> Obj3DLayerItem) {
        val state = _uiState.value
        if (state.project.models3D.none { it.id == modelId }) return
        recordHistory(
            actionLabel = "Edit 3D Model",
            coalesceKey = "model_3d_$modelId",
            category = EditOperationCategory.EFFECT
        )
        applyProjectUpdate(
            updated = state.project.copy(
                models3D = state.project.models3D.map { if (it.id == modelId) transform(it) else it },
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
    }

    fun deleteModel3D(modelId: String) {
        val state = _uiState.value
        val nextList = state.project.models3D.filterNot { it.id == modelId }
        if (nextList.size == state.project.models3D.size) return
        recordHistory(
            actionLabel = "Delete 3D Model",
            category = EditOperationCategory.EFFECT
        )
        _uiState.update {
            it.copy(
                selectedModel3DId = if (it.selectedModel3DId == modelId) nextList.lastOrNull()?.id else it.selectedModel3DId
            )
        }
        applyProjectUpdate(
            updated = state.project.copy(
                models3D = nextList,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Removed 3D model from timeline")
    }

    private fun clearDanglingParentLinks(project: StudioProject, removedLayerId: String): StudioProject {
        return project.copy(
            clips = project.clips.map { c ->
                if (c.transform3D.parentLayerId == removedLayerId) {
                    c.copy(transform3D = c.transform3D.copy(parentLayerId = null))
                } else c
            },
            textOverlays = project.textOverlays.map { t ->
                if (t.transform3D.parentLayerId == removedLayerId) {
                    t.copy(transform3D = t.transform3D.copy(parentLayerId = null))
                } else t
            },
            nullObjects = project.nullObjects.map { n ->
                if (n.transform3D.parentLayerId == removedLayerId) {
                    n.copy(transform3D = n.transform3D.copy(parentLayerId = null))
                } else n
            }
        )
    }

    // ==================== PRO EXPANSION FEATURES (7 MODULES) ====================

    fun updateSelectedClipOpticalFlow(config: com.example.model.OpticalFlowConfig) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = if (config.enabled) "Optical Flow Slow-Mo" else "Disable Optical Flow",
            coalesceKeyForClip = { "optflow_${it.id}" }
        ) { it.copy(opticalFlow = config) }
    }

    fun runAutoReframeOnSelectedClip(targetRatio: AspectRatioOption, smoothing: Float) {
        val clip = _uiState.value.selectedClip ?: return
        if (_uiState.value.autoReframeProgress != null) return
        _uiState.update { it.copy(autoReframeProgress = 5) }
        viewModelScope.launch(safeCoroutineHandler) {
            val cfg = com.example.media.ObjectTrackerEngine.analyzeAutoReframe(
                context = appContext,
                clip = clip,
                targetRatio = targetRatio,
                smoothing = smoothing,
                onProgress = { pct -> _uiState.update { it.copy(autoReframeProgress = pct) } }
            )
            _uiState.update { it.copy(autoReframeProgress = null) }
            recordHistory(actionLabel = "Auto Reframe ${targetRatio.label}", category = EditOperationCategory.EFFECT)
            val state = _uiState.value
            val updatedClips = state.project.clips.map { c ->
                if (c.id == clip.id) c.copy(autoReframe = cfg) else c
            }
            applyProjectUpdate(
                state.project.copy(
                    aspectRatio = targetRatio,
                    clips = updatedClips,
                    updatedAtMs = System.currentTimeMillis()
                ),
                rebuildPlayer = true
            )
            showMessage("Auto Reframed to ${targetRatio.label} (${cfg.keyframes.size} subject points)")
        }
    }

    fun disableAutoReframeOnSelectedClip() {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Reset Auto Reframe"
        ) { it.copy(autoReframe = com.example.model.AutoReframeConfig()) }
        showMessage("Auto Reframe reset")
    }

    fun updateObjectTrackAnchor(anchorX: Float, anchorY: Float, boxSize: Float) {
        updateSelectedClip(
            rebuildPlayer = false,
            actionLabel = "Move track anchor",
            coalesceKeyForClip = { "objtrack_anchor_${it.id}" }
        ) {
            it.copy(
                objectTrack = it.objectTrack.copy(
                    anchorX = anchorX.coerceIn(-0.85f, 0.85f),
                    anchorY = anchorY.coerceIn(-0.85f, 0.85f),
                    boxSize = boxSize.coerceIn(0.10f, 0.55f)
                )
            )
        }
    }

    fun runObjectTrackOnSelectedClip(
        anchorX: Float,
        anchorY: Float,
        boxSize: Float,
        attachmentType: com.example.model.TrackedAttachmentType,
        attachedLayerId: String?
    ) {
        val clip = _uiState.value.selectedClip ?: return
        if (_uiState.value.objectTrackProgress != null) return
        _uiState.update { it.copy(objectTrackProgress = 5) }
        viewModelScope.launch(safeCoroutineHandler) {
            val kfs = com.example.media.ObjectTrackerEngine.trackObjectAcrossClip(
                context = appContext,
                clip = clip,
                initialAnchorX = anchorX,
                initialAnchorY = anchorY,
                boxSize = boxSize,
                onProgress = { pct -> _uiState.update { it.copy(objectTrackProgress = pct) } }
            )
            _uiState.update { it.copy(objectTrackProgress = null) }
            val state = _uiState.value
            val resolvedLayerId = when (attachmentType) {
                com.example.model.TrackedAttachmentType.TEXT -> attachedLayerId ?: state.project.textOverlays.firstOrNull()?.id
                com.example.model.TrackedAttachmentType.STICKER -> attachedLayerId ?: state.project.stickerOverlays.firstOrNull()?.id
                else -> null
            }
            val trackCfg = com.example.model.ObjectTrackConfig(
                enabled = true,
                anchorX = anchorX,
                anchorY = anchorY,
                boxSize = boxSize,
                attachmentType = attachmentType,
                attachedLayerId = resolvedLayerId,
                keyframes = kfs
            )
            recordHistory(actionLabel = "Track Subject (${attachmentType.label})", category = EditOperationCategory.EFFECT)
            val updatedClips = state.project.clips.map { c ->
                if (c.id == clip.id) c.copy(objectTrack = trackCfg) else c
            }
            val updatedTexts = state.project.textOverlays.map { tx ->
                when {
                    attachmentType == com.example.model.TrackedAttachmentType.TEXT && tx.id == resolvedLayerId ->
                        tx.copy(attachedTrackClipId = clip.id)
                    tx.attachedTrackClipId == clip.id -> tx.copy(attachedTrackClipId = null)
                    else -> tx
                }
            }
            val updatedStickers = state.project.stickerOverlays.map { st ->
                when {
                    attachmentType == com.example.model.TrackedAttachmentType.STICKER && st.id == resolvedLayerId ->
                        st.copy(attachedTrackClipId = clip.id)
                    st.attachedTrackClipId == clip.id -> st.copy(attachedTrackClipId = null)
                    else -> st
                }
            }
            applyProjectUpdate(
                state.project.copy(
                    clips = updatedClips,
                    textOverlays = updatedTexts,
                    stickerOverlays = updatedStickers,
                    updatedAtMs = System.currentTimeMillis()
                ),
                rebuildPlayer = true
            )
            showMessage("Tracked subject across ${kfs.size} frames (${attachmentType.label})")
        }
    }

    fun clearObjectTrackOnSelectedClip() {
        val state = _uiState.value
        val clip = state.selectedClip ?: return
        recordHistory(actionLabel = "Clear Object Tracking", category = EditOperationCategory.EFFECT)
        val updatedClips = state.project.clips.map { c ->
            if (c.id == clip.id) c.copy(objectTrack = com.example.model.ObjectTrackConfig()) else c
        }
        val updatedTexts = state.project.textOverlays.map { tx ->
            if (tx.attachedTrackClipId == clip.id) tx.copy(attachedTrackClipId = null) else tx
        }
        val updatedStickers = state.project.stickerOverlays.map { st ->
            if (st.attachedTrackClipId == clip.id) st.copy(attachedTrackClipId = null) else st
        }
        applyProjectUpdate(
            state.project.copy(
                clips = updatedClips,
                textOverlays = updatedTexts,
                stickerOverlays = updatedStickers,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Object tracking cleared")
    }

    fun addAdjustmentLayer() {
        val state = _uiState.value
        val totalMs = state.project.totalDurationMs.coerceAtLeast(3000L)
        val startMs = _playheadMsFlow.value.coerceIn(0L, (totalMs - 500L).coerceAtLeast(0L))
        val durMs = (totalMs - startMs).coerceIn(1500L, totalMs)
        val nextNum = state.project.adjustmentLayers.size + 1
        val newLayer = com.example.model.AdjustmentLayerClip(
            label = "Adjustment $nextNum",
            startTimeMs = startMs,
            durationMs = durMs,
            contrast = 0.08f,
            saturation = 0.12f
        )
        recordHistory(actionLabel = "Add Adjustment Layer", category = EditOperationCategory.EFFECT)
        applyProjectUpdate(
            state.project.copy(
                adjustmentLayers = state.project.adjustmentLayers + newLayer,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        _uiState.update { it.copy(selectedAdjustmentLayerId = newLayer.id) }
        showMessage("Added ${newLayer.label} over timeline")
    }

    fun selectAdjustmentLayer(id: String) {
        _uiState.update { it.copy(selectedAdjustmentLayerId = id) }
    }

    fun updateAdjustmentLayer(layer: com.example.model.AdjustmentLayerClip) {
        val state = _uiState.value
        recordHistory(actionLabel = "Edit ${layer.label}", coalesceKey = "adj_${layer.id}", category = EditOperationCategory.EFFECT)
        val updated = state.project.adjustmentLayers.map { if (it.id == layer.id) layer else it }
        applyProjectUpdate(
            state.project.copy(adjustmentLayers = updated, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun deleteAdjustmentLayer(id: String) {
        val state = _uiState.value
        recordHistory(actionLabel = "Delete Adjustment Layer", category = EditOperationCategory.EFFECT)
        val remaining = state.project.adjustmentLayers.filterNot { it.id == id }
        applyProjectUpdate(
            state.project.copy(adjustmentLayers = remaining, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        _uiState.update { it.copy(selectedAdjustmentLayerId = remaining.firstOrNull()?.id) }
        showMessage("Adjustment layer deleted")
    }

    fun createCompoundClipGroup() {
        val state = _uiState.value
        if (state.project.clips.size < 2) {
            showMessage("Add at least 2 clips to group into a Compound Clip")
            return
        }
        val group = com.example.model.CompoundClipGroup(
            label = "Compound ${state.project.compoundGroups.size + 1}",
            clipIds = state.project.clips.map { it.id }
        )
        recordHistory(actionLabel = "Create ${group.label}", category = EditOperationCategory.CLIP)
        applyProjectUpdate(
            state.project.copy(
                compoundGroups = state.project.compoundGroups + group,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = false
        )
        showMessage("Grouped ${group.clipIds.size} clips into ${group.label}")
    }

    fun ungroupCompoundClip(groupId: String) {
        val state = _uiState.value
        recordHistory(actionLabel = "Ungroup Compound Clip", category = EditOperationCategory.CLIP)
        applyProjectUpdate(
            state.project.copy(
                compoundGroups = state.project.compoundGroups.filterNot { it.id == groupId },
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = false
        )
        showMessage("Compound clip ungrouped")
    }

    fun applyFilterToCompoundGroup(groupId: String, filter: ColorFilterPreset) {
        val state = _uiState.value
        val group = state.project.compoundGroups.firstOrNull { it.id == groupId } ?: return
        val idSet = group.clipIds.toSet()
        recordHistory(actionLabel = "Compound Grade ${filter.displayName}", category = EditOperationCategory.EFFECT)
        val updatedClips = state.project.clips.map { c ->
            if (c.id in idSet) c.copy(filterPreset = filter, filterIntensity = 1.0f) else c
        }
        applyProjectUpdate(
            state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage("Applied ${filter.displayName} to ${group.label}")
    }

    fun inspectCompoundSubClip(clipId: String) {
        val state = _uiState.value
        val clip = state.project.clips.firstOrNull { it.id == clipId } ?: return
        val range = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, clip.id)
        _uiState.update { it.copy(activeTool = null) }
        selectClip(clip.id)
        if (range != null) seekTo(range.first)
        showMessage("Editing ${clip.displayName} inside timeline")
    }

    fun removeClipFromCompoundGroup(groupId: String, clipId: String) {
        val state = _uiState.value
        recordHistory(actionLabel = "Remove from Compound", category = EditOperationCategory.CLIP)
        val nextGroups = state.project.compoundGroups.mapNotNull { g ->
            if (g.id != groupId) g else {
                val remainingIds = g.clipIds.filterNot { it == clipId }
                if (remainingIds.size < 2) null else g.copy(clipIds = remainingIds)
            }
        }
        applyProjectUpdate(
            state.project.copy(compoundGroups = nextGroups, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = false
        )
        showMessage("Updated compound sub-clips")
    }

    fun duplicateCompoundGroup(groupId: String) {
        val state = _uiState.value
        val group = state.project.compoundGroups.firstOrNull { it.id == groupId } ?: return
        val memberIds = group.clipIds.toSet()
        val clones = state.project.clips
            .filter { it.id in memberIds }
            .map { orig ->
                orig.copy(
                    id = java.util.UUID.randomUUID().toString(),
                    displayName = "${orig.displayName} (Copy)"
                )
            }
        if (clones.isEmpty()) return
        val combined = (state.project.clips + clones).mapIndexed { idx, c -> c.copy(orderIndex = idx) }
        val newGroup = com.example.model.CompoundClipGroup(
            label = "${group.label} Copy",
            clipIds = clones.map { it.id }
        )
        recordHistory(actionLabel = "Duplicate ${group.label}", category = EditOperationCategory.CLIP)
        applyProjectUpdate(
            state.project.copy(
                clips = combined,
                compoundGroups = state.project.compoundGroups + newGroup,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Duplicated ${group.label} (${clones.size} clips)")
    }

    fun enterCompoundGroup(groupId: String?) {
        val state = _uiState.value
        val firstMemberId = groupId?.let { gid ->
            state.project.compoundGroups.firstOrNull { it.id == gid }?.clipIds?.firstOrNull()
        }
        _uiState.update {
            it.copy(
                editingCompoundGroupId = groupId,
                selectedClipId = firstMemberId ?: it.selectedClipId
            )
        }
        val groupLabel = state.project.compoundGroups.firstOrNull { it.id == groupId }?.label
        showMessage(if (groupLabel != null) "Inside $groupLabel — edit nested clips" else "Exited Compound Group")
    }

    fun setTrimMode(mode: com.example.model.TrimMode) {
        _uiState.update { it.copy(trimMode = mode) }
    }

    fun slipSelectedClipSourceWindow(deltaMs: Long) {
        val selected = _uiState.value.selectedClip ?: return
        val srcDur = selected.sourceDurationMs.coerceAtLeast(400L)
        val windowLen = (selected.trimEndMs - selected.trimStartMs).coerceIn(400L, srcDur)
        val maxStart = (srcDur - windowLen).coerceAtLeast(0L)
        val newStart = (selected.trimStartMs + deltaMs).coerceIn(0L, maxStart)
        val newEnd = (newStart + windowLen).coerceAtMost(srcDur)
        if (newStart == selected.trimStartMs && newEnd == selected.trimEndMs) {
            showMessage("Slip reached clip source boundary")
            return
        }
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Slip Source Window",
            coalesceKeyForClip = { "slip_${it.id}" }
        ) { clip ->
            clip.copy(trimStartMs = newStart, trimEndMs = newEnd)
        }
    }

    fun slideSelectedClip(deltaIndex: Int) {
        val selected = _uiState.value.selectedClip ?: return
        moveClipOrder(selected.id, deltaIndex)
    }

    fun setCleanCaptionFillers(enabled: Boolean) {
        _uiState.update { it.copy(cleanCaptionFillers = enabled) }
    }

    fun autoCutSilencesSelectedClip(
        thresholdDb: Float = -34f,
        minPauseMs: Long = 400L
    ) {
        val state = _uiState.value
        val target = state.selectedClip ?: state.project.clips.firstOrNull() ?: return
        if (target.isImage) {
            showMessage("Select a video clip with audio to auto-cut pauses.")
            return
        }
        if (state.isAnalyzingSilence) return
        _uiState.update { it.copy(isAnalyzingSilence = true, silenceCutSummary = "Scanning speech waveform...") }
        viewModelScope.launch(safeCoroutineHandler) {
            val analysis = com.example.media.ProAudioMasterSyncEngine.analyzeAudioFile(
                context = appContext,
                uriString = target.uriString,
                trimStartMs = target.trimStartMs,
                trimEndMs = target.trimEndMs,
                windowMs = 40L
            )
            if (analysis == null) {
                _uiState.update { it.copy(isAnalyzingSilence = false, silenceCutSummary = null) }
                showMessage("No decodable audio track found in ${target.displayName}")
                return@launch
            }
            val activeIntervals = com.example.media.SilenceDetectionMath.detectSpeechIntervals(
                rmsDbWindows = analysis.windowRmsDb,
                windowMs = 40L,
                silenceThresholdDb = thresholdDb,
                minPauseMs = minPauseMs,
                paddingMs = 80L,
                totalDurationMs = target.rawSelectedDurationMs.coerceAtLeast(300L)
            )
            if (activeIntervals.size <= 1 && activeIntervals.firstOrNull()?.durationMs ?: 0L >= target.rawSelectedDurationMs - 200L) {
                _uiState.update {
                    it.copy(
                        isAnalyzingSilence = false,
                        silenceCutSummary = "Speech is already tight — no long pauses detected."
                    )
                }
                showMessage("No long silences above ${minPauseMs}ms found.")
                return@launch
            }
            val replacementClips = activeIntervals.mapIndexed { idx, seg ->
                val s = (target.trimStartMs + seg.startMs).coerceIn(0L, target.sourceDurationMs)
                val e = (target.trimStartMs + seg.endMs).coerceIn(s + 260L, target.sourceDurationMs.coerceAtLeast(s + 260L))
                target.copy(
                    id = UUID.randomUUID().toString(),
                    displayName = "${target.displayName} #${idx + 1}",
                    trimStartMs = s,
                    trimEndMs = e
                )
            }
            val currentProject = _uiState.value.project
            val targetIdx = currentProject.clips.indexOfFirst { it.id == target.id }.coerceAtLeast(0)
            val merged = buildList {
                addAll(currentProject.clips.take(targetIdx))
                addAll(replacementClips)
                addAll(currentProject.clips.drop(targetIdx + 1))
            }.mapIndexed { idx, c -> c.copy(orderIndex = idx) }
            val savedSec = ((target.rawSelectedDurationMs - activeIntervals.sumOf { it.durationMs }).coerceAtLeast(0L)) / 1000f
            val summary = String.format(
                java.util.Locale.US,
                "Removed %.1fs of dead air -> %d tight clips",
                savedSec,
                replacementClips.size
            )
            recordHistory(actionLabel = "Auto-Cut Silences")
            applyProjectUpdate(
                currentProject.copy(clips = merged, updatedAtMs = System.currentTimeMillis()),
                selectClipId = replacementClips.firstOrNull()?.id,
                rebuildPlayer = true
            )
            _uiState.update { it.copy(isAnalyzingSilence = false, silenceCutSummary = summary) }
            showMessage(summary)
        }
    }

    fun applyBroadcastLoudnessStandard(standard: com.example.media.LoudnessTargetStandard) {
        val state = _uiState.value
        val leadAudioUri = state.selectedClip?.takeIf { !it.isImage }?.uriString
            ?: state.project.clips.firstOrNull { !it.isImage }?.uriString
            ?: state.project.audioTrackUriString
            ?: state.project.extraAudioTracks.firstOrNull()?.uriString

        if (standard == com.example.media.LoudnessTargetStandard.OFF || leadAudioUri.isNullOrBlank()) {
            recordHistory(actionLabel = "Reset Loudness Target", category = EditOperationCategory.AUDIO)
            applyProjectUpdate(
                state.project.copy(
                    loudnessStandard = standard,
                    loudnessGainFactor = 1.0f,
                    updatedAtMs = System.currentTimeMillis()
                ),
                rebuildPlayer = true
            )
            _uiState.update { it.copy(loudnessAnalysisSummary = "Raw unnormalized output (1.00x)") }
            return
        }

        viewModelScope.launch(safeCoroutineHandler) {
            val clip = _uiState.value.selectedClip
            val analysis = com.example.media.ProAudioMasterSyncEngine.analyzeAudioFile(
                context = appContext,
                uriString = leadAudioUri,
                trimStartMs = clip?.trimStartMs ?: 0L,
                trimEndMs = clip?.trimEndMs ?: Long.MAX_VALUE,
                windowMs = 40L
            )
            val measuredLufs = analysis?.let {
                com.example.media.LoudnessNormalizationMath.estimateIntegratedLufs(it.windowRmsLinear)
            } ?: -19.5f
            val gainFactor = com.example.media.LoudnessNormalizationMath.computeTargetGainLinear(
                measuredLufs = measuredLufs,
                targetLufs = standard.targetLufs
            )
            val summary = String.format(
                java.util.Locale.US,
                "Measured %.1f LUFS -> Target %.0f LUFS (%.2fx)",
                measuredLufs,
                standard.targetLufs,
                gainFactor
            )
            val latest = _uiState.value.project
            recordHistory(actionLabel = "Loudness ${standard.label}", category = EditOperationCategory.AUDIO)
            applyProjectUpdate(
                latest.copy(
                    loudnessStandard = standard,
                    loudnessGainFactor = gainFactor,
                    updatedAtMs = System.currentTimeMillis()
                ),
                rebuildPlayer = true
            )
            _uiState.update { it.copy(loudnessAnalysisSummary = summary) }
            showMessage("Broadcast Loudness: $summary")
        }
    }

    fun calibrateVoiceTimbreFromSelectedClip() {
        val state = _uiState.value
        val clip = state.selectedClip
        val uriStr = clip?.takeIf { !it.isImage }?.uriString
            ?: state.project.extraAudioTracks.firstOrNull()?.uriString
        if (uriStr.isNullOrBlank()) {
            showMessage("Select a video or voice clip to calibrate creator voice timbre.")
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            val analysis = com.example.media.ProAudioMasterSyncEngine.analyzeAudioFile(
                context = appContext,
                uriString = uriStr,
                trimStartMs = clip?.trimStartMs ?: 0L,
                trimEndMs = clip?.trimEndMs ?: Long.MAX_VALUE,
                windowMs = 40L
            )
            if (analysis == null) {
                showMessage("Could not analyze vocal audio track.")
                return@launch
            }
            val profile = com.example.media.VoiceCloningTimbreMath.estimateTimbreFromPcm(
                pcmSamples = analysis.previewMonoSamples,
                sampleRateHz = analysis.sampleRateHz
            )
            _uiState.update { it.copy(voiceCloneProfile = profile) }
            if (clip != null) {
                updateSelectedClipVoiceFx(
                    clip.voiceFx.copy(
                        pitchSemitones = profile.recommendedSemitones,
                        formantShift = profile.recommendedFormantShift
                    )
                )
            }
            showMessage("Voice Clone matched ${profile.label} (${profile.detectedPitchHz.toInt()} Hz)")
        }
    }

    fun buildFcpxmlString(): String =
        com.example.media.ProjectInterchangeEngine.generateFcpxml(_uiState.value.project)

    fun exportFcpxmlToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
            val xml = com.example.media.ProjectInterchangeEngine.generateFcpxml(_uiState.value.project)
            runCatching {
                appContext.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(xml.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open destination document")
            }.onSuccess {
                withContext(Dispatchers.Main) {
                    showMessage("Exported Final Cut Pro X (.fcpxml) project timeline!")
                }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    showMessage("FCPXML export failed: ${err.localizedMessage ?: "Try again"}")
                }
            }
        }
    }

    fun exportShareTemplateCode(): String =
        com.example.media.ProjectInterchangeEngine.encodeTemplateShareCode(_uiState.value.project)

    fun importShareTemplateCode(code: String): Boolean {
        val spec = com.example.media.ProjectInterchangeEngine.decodeTemplateShareCode(code)
        if (spec == null) {
            showMessage("Invalid template code. Codes start with CE1:")
            return false
        }
        val state = _uiState.value
        val updatedClips = state.project.clips.mapIndexed { idx, clip ->
            val spd = spec.clipSpeeds.getOrNull(idx) ?: clip.speed
            clip.copy(
                filterPreset = spec.filterPreset,
                speed = spd,
                colorGrading = clip.colorGrading.copy(
                    lutPreset = spec.lutPreset,
                    masterCurve = spec.masterCurve,
                    redCurve = spec.redCurve,
                    greenCurve = spec.greenCurve,
                    blueCurve = spec.blueCurve
                ),
                transitionOut = if (idx < state.project.clips.lastIndex) {
                    clip.transitionOut.copy(
                        preset = spec.transitionPreset,
                        durationMs = spec.transitionDurationMs
                    )
                } else clip.transitionOut
            )
        }
        recordHistory(actionLabel = "Apply Share Code '${spec.title}'", category = EditOperationCategory.EFFECT)
        applyProjectUpdate(
            state.project.copy(
                aspectRatio = spec.aspectRatio,
                loudnessStandard = spec.loudnessStandard,
                clips = updatedClips,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Applied Template Code '${spec.title}' (${spec.lutPreset.displayName})")
        return true
    }

    fun importScreenRecording(uriString: String, displayName: String) {
        _uiState.update { it.copy(destination = StudioDestination.EDITOR) }
        importMediaUris(listOf(Uri.parse(uriString)))
        showMessage("Imported screen recording '$displayName' to timeline")
    }

    fun updateSelectedClipBlendMode(mode: OverlayBlendMode) {
        updateSelectedClip(
            rebuildPlayer = true,
            actionLabel = "Clip Blend ${mode.label}"
        ) { clip ->
            clip.copy(blendMode = mode)
        }
    }

    fun addExtraAudioTrackFromUri(uri: Uri) {
        viewModelScope.launch(safeCoroutineHandler) {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val title = queryDisplayNameFromUri(uri) ?: "Audio Track ${_uiState.value.project.extraAudioTracks.size + 2}"
            val durMs = withContext(Dispatchers.IO) {
                val r = android.media.MediaMetadataRetriever()
                try {
                    r.setDataSource(appContext, uri)
                    r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 15_000L
                } catch (_: Throwable) {
                    15_000L
                } finally {
                    runCatching { r.release() }
                }
            }
            val startMs = _playheadMsFlow.value.coerceAtLeast(0L)
            val peaks = withContext(Dispatchers.IO) {
                runCatching { AudioWaveformExtractor.extractWaveform(appContext, uri.toString()) }
                    .getOrDefault(emptyList())
            }
            val newTrack = com.example.model.AdditionalAudioTrack(
                title = title,
                uriString = uri.toString(),
                startOffsetMs = startMs,
                durationMs = durMs.coerceAtLeast(500L),
                volume = 0.85f,
                waveformPeaks = peaks
            )
            val state = _uiState.value
            recordHistory(actionLabel = "Add Audio Track $title", category = EditOperationCategory.AUDIO)
            applyProjectUpdate(
                state.project.copy(
                    extraAudioTracks = state.project.extraAudioTracks + newTrack,
                    updatedAtMs = System.currentTimeMillis()
                ),
                rebuildPlayer = true
            )
            showMessage("Layered '$title' on Multi-Track Audio")
        }
    }

    fun updateExtraAudioTrack(track: com.example.model.AdditionalAudioTrack) {
        val state = _uiState.value
        recordHistory(actionLabel = "Mix ${track.title}", coalesceKey = "extra_aud_${track.id}", category = EditOperationCategory.AUDIO)
        val updated = state.project.extraAudioTracks.map { if (it.id == track.id) track else it }
        applyProjectUpdate(
            state.project.copy(extraAudioTracks = updated, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun deleteExtraAudioTrack(trackId: String) {
        val state = _uiState.value
        recordHistory(actionLabel = "Remove Extra Audio Track", category = EditOperationCategory.AUDIO)
        applyProjectUpdate(
            state.project.copy(
                extraAudioTracks = state.project.extraAudioTracks.filterNot { it.id == trackId },
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Removed audio track layer")
    }

    fun autoSyncExtraAudioTrack(trackId: String) {
        val state = _uiState.value
        val track = state.project.extraAudioTracks.firstOrNull { it.id == trackId } ?: return
        val refClip = state.project.clips.firstOrNull() ?: run {
            showMessage("Add a video clip first to auto-sync audio.")
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            val refPeaks = if (refClip.waveformPeaks.isNotEmpty()) {
                refClip.waveformPeaks
            } else {
                AudioWaveformExtractor.extractWaveform(appContext, refClip.playbackUriString)
            }
            val tgtPeaks = AudioWaveformExtractor.extractWaveform(appContext, track.uriString)
            val offsetMs = com.example.audio.MultiTrackAudioSync.findBestOffsetMs(
                referencePeaks = refPeaks,
                targetPeaks = tgtPeaks,
                referenceDurationMs = state.project.totalDurationMs.coerceAtLeast(refClip.editedDurationMs),
                targetDurationMs = track.durationMs
            )
            val current = _uiState.value.project
            val updated = current.extraAudioTracks.map {
                if (it.id == trackId) it.copy(startOffsetMs = offsetMs) else it
            }
            recordHistory(actionLabel = "Auto-Sync ${track.title}", category = EditOperationCategory.AUDIO)
            applyProjectUpdate(
                current.copy(extraAudioTracks = updated, updatedAtMs = System.currentTimeMillis()),
                rebuildPlayer = true
            )
            showMessage("Synced '${track.title}' at ${offsetMs}ms")
        }
    }

    fun snapExtraAudioTrackToPlayhead(trackId: String) {
        val state = _uiState.value
        val track = state.project.extraAudioTracks.firstOrNull { it.id == trackId } ?: return
        val maxOffset = (state.project.totalDurationMs - 250L).coerceAtLeast(0L)
        val targetMs = _playheadMsFlow.value.coerceIn(0L, maxOffset)
        recordHistory(actionLabel = "Move ${track.title} to playhead", category = EditOperationCategory.AUDIO)
        val updated = state.project.extraAudioTracks.map {
            if (it.id == trackId) it.copy(startOffsetMs = targetMs) else it
        }
        applyProjectUpdate(
            state.project.copy(extraAudioTracks = updated, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage("Placed '${track.title}' at ${String.format(java.util.Locale.US, "%.1fs", targetMs / 1000.0)}")
    }

    fun autoDuckBgmUnderVoice() {
        val state = _uiState.value
        if (state.project.audioTrackUriString.isNullOrBlank()) {
            showMessage("Attach background music first to auto-duck.")
            return
        }
        setAudioAutomationTarget(AudioAutomationTarget.BGM)
        applyVolumePreset("auto_duck_voice")
    }

    private suspend fun layerAudioStem(
        title: String,
        uriString: String,
        startOffsetMs: Long,
        durationMs: Long,
        volume: Float,
        isVoiceover: Boolean
    ): String? {
        stopAudioPreview()
        val current = _uiState.value.project
        if (current.extraAudioTracks.size >= 6) {
            showMessage("Multi-track mixer supports up to 6 layered stems. Delete an unused track to add more.")
            return null
        }
        val peaks = withContext(Dispatchers.IO) {
            runCatching { AudioWaveformExtractor.extractWaveform(appContext, uriString) }
                .getOrDefault(emptyList())
        }
        val safeMax = (current.totalDurationMs - 250L).coerceAtLeast(0L)
        val clampedStart = startOffsetMs.coerceIn(0L, safeMax)
        val newTrack = com.example.model.AdditionalAudioTrack(
            title = title,
            uriString = uriString,
            startOffsetMs = clampedStart,
            durationMs = durationMs.coerceAtLeast(500L),
            volume = volume.coerceIn(0f, 1.5f),
            isVoiceover = isVoiceover,
            waveformPeaks = peaks,
            orderIndex = current.extraAudioTracks.size
        )
        val latest = _uiState.value.project
        recordHistory(actionLabel = "Layer $title", category = EditOperationCategory.AUDIO)
        applyProjectUpdate(
            latest.copy(
                extraAudioTracks = latest.extraAudioTracks + newTrack,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Layered '$title' on Track ${latest.extraAudioTracks.size + 1}")
        return newTrack.id
    }

    fun importCustomFontFromUri(uri: Uri) {
        viewModelScope.launch(safeCoroutineHandler) {
            val res = com.example.media.CustomFontAndGifManager.importCustomFont(appContext, uri)
            res.onSuccess { entry ->
                val state = _uiState.value
                val nextFonts = (state.project.customFonts.filterNot { it.filePath == entry.filePath } + entry)
                val targetTextId = state.selectedTextOverlay?.id
                val updatedTexts = if (targetTextId != null) {
                    state.project.textOverlays.map { tx ->
                        if (tx.id == targetTextId) tx.copy(customFontPath = entry.filePath) else tx
                    }
                } else state.project.textOverlays
                recordHistory(actionLabel = "Import Font ${entry.displayName}", category = EditOperationCategory.GENERAL)
                applyProjectUpdate(
                    state.project.copy(
                        customFonts = nextFonts,
                        textOverlays = updatedTexts,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
                showMessage("Imported custom font '${entry.displayName}'")
            }.onFailure { err ->
                showMessage("Font import failed: ${err.localizedMessage ?: "Select a .ttf or .otf file"}")
            }
        }
    }

    fun importAnimatedGifSticker(uri: Uri) {
        val state = _uiState.value
        if (state.project.clips.isEmpty()) {
            showMessage("Add a video clip first before adding a GIF sticker")
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            val res = com.example.media.CustomFontAndGifManager.importAnimatedGif(appContext, uri)
            res.onSuccess { (localPath, label) ->
                val totalMs = _uiState.value.project.totalDurationMs.coerceAtLeast(3000L)
                val startMs = _playheadMsFlow.value.coerceIn(0L, (totalMs - 500L).coerceAtLeast(0L))
                val durMs = (totalMs - startMs).coerceIn(2000L, 6000L)
                val sticker = StickerOverlayItem(
                    preset = StickerPreset.CUSTOM_IMAGE,
                    customImageUriString = localPath,
                    customLabel = label,
                    startTimeMs = startMs,
                    durationMs = durMs,
                    isAnimatedGif = true,
                    animatedMotion = com.example.model.AnimatedStickerMotion.STATIC
                )
                val cur = _uiState.value
                recordHistory(actionLabel = "Add Animated GIF $label", category = EditOperationCategory.EFFECT)
                applyProjectUpdate(
                    cur.project.copy(
                        stickerOverlays = cur.project.stickerOverlays + sticker,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
                _uiState.update { it.copy(selectedStickerId = sticker.id) }
                showMessage("Added animated GIF sticker '$label'")
            }.onFailure { err ->
                showMessage("GIF import failed: ${err.localizedMessage ?: "Select a valid .gif file"}")
            }
        }
    }

    fun setSpeechLanguage(lang: com.example.model.SpeechCaptionLanguage) {
        _uiState.update { it.copy(speechLanguage = lang) }
    }

    fun setSpeechListeningState(isListening: Boolean, partialText: String = "") {
        _uiState.update { it.copy(isSpeechListening = isListening, speechPartialText = partialText) }
    }

    fun addSpeechRecognizedCaption(
        recognizedText: String,
        startMsOverride: Long? = null,
        spokenDurationMs: Long = 2_400L,
        wordsPerChunk: Int = 4,
        style: com.example.model.CaptionVisualStyle = com.example.model.CaptionVisualStyle.KARAOKE_POP
    ) {
        val clean = recognizedText.trim()
        if (clean.isBlank()) return
        val state = _uiState.value
        val totalMs = state.project.totalDurationMs.coerceAtLeast(3000L)
        val startMs = (startMsOverride ?: _playheadMsFlow.value).coerceIn(0L, (totalMs - 600L).coerceAtLeast(0L))
        val cues = com.example.ai.VideoAutoCaptionEngine.segmentRecognizedSpeechToCues(
            spokenText = clean,
            startTimelineMs = startMs,
            spokenDurationMs = spokenDurationMs,
            wordsPerChunk = wordsPerChunk,
            maxTimelineDurationMs = totalMs
        )
        val newOverlays = if (cues.isNotEmpty()) {
            com.example.ai.VideoAutoCaptionEngine.buildStyledOverlays(
                cues = cues,
                style = style,
                bubble = TextBubblePreset.NONE,
                projectId = state.project.id,
                startingOrderIndex = state.project.textOverlays.size
            )
        } else emptyList()
        if (newOverlays.isEmpty()) return

        recordHistory(actionLabel = "Speech Recognition Caption", category = EditOperationCategory.GENERAL)
        applyProjectUpdate(
            state.project.copy(
                textOverlays = state.project.textOverlays + newOverlays,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        _uiState.update { it.copy(selectedTextOverlayId = newOverlays.first().id, speechPartialText = "") }
        showMessage("Added ${newOverlays.size} speech caption(s): \"$clean\"")
    }

    fun importSrtFromUri(uri: Uri) {
        viewModelScope.launch(safeCoroutineHandler) {
            val content = withContext(Dispatchers.IO) {
                com.example.media.SrtAndSpeechCaptionsEngine.readSrtFromUri(appContext, uri)
            }
            if (content.isNullOrBlank()) {
                showMessage("SRT import failed: Could not read .srt file")
                return@launch
            }
            val state = _uiState.value
            val overlays = com.example.media.SrtAndSpeechCaptionsEngine.parseSrtToTextOverlays(
                srtContent = content,
                projectId = state.project.id,
                startOrderIndex = state.project.textOverlays.size
            )
            if (overlays.isEmpty()) {
                showMessage("No valid subtitle cues found in selected .SRT file")
                return@launch
            }
            recordHistory(actionLabel = "Import .SRT (${overlays.size} cues)", category = EditOperationCategory.GENERAL)
            applyProjectUpdate(
                state.project.copy(
                    textOverlays = state.project.textOverlays + overlays,
                    updatedAtMs = System.currentTimeMillis()
                ),
                rebuildPlayer = true
            )
            showMessage("Imported ${overlays.size} subtitle cues from .SRT")
        }
    }

    fun exportProjectToSrt() {
        val state = _uiState.value
        if (state.project.textOverlays.isEmpty()) {
            showMessage("Add text or captions first before exporting .SRT")
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            val srtText = com.example.media.SrtAndSpeechCaptionsEngine.exportTextOverlaysToSrt(state.project.textOverlays)
            val savedFile = withContext(Dispatchers.IO) {
                com.example.media.SrtAndSpeechCaptionsEngine.saveSrtFile(
                    context = appContext,
                    projectTitle = state.project.title,
                    srtContent = srtText
                )
            }
            if (savedFile != null) {
                showMessage("Exported subtitles: ${savedFile.name}")
            } else {
                showMessage("SRT export failed: Could not write subtitle file")
            }
        }
    }

    fun openTeleprompterCamera() {
        _compositionPlayer?.pause()
        _uiState.update { it.copy(isPlaying = false, showTeleprompterCamera = true) }
    }

    fun closeTeleprompterCamera() {
        _uiState.update { it.copy(showTeleprompterCamera = false) }
    }

    fun onTeleprompterVideoRecorded(
        uriString: String,
        displayName: String,
        beautyPresetIndex: Int = 0,
        dualCamEnabled: Boolean = false
    ) {
        _uiState.update { it.copy(showTeleprompterCamera = false, destination = StudioDestination.EDITOR) }
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isImportingMedia = true) }
            val currentProject = _uiState.value.project
            val rawClip = LocalMediaFactory.importMediaUri(
                context = appContext,
                sourceUri = Uri.parse(uriString),
                projectId = currentProject.id,
                orderIndex = currentProject.clips.size
            )
            if (rawClip != null) {
                val beautyCfg = when (beautyPresetIndex) {
                    1 -> com.example.model.FaceBeautyProConfig(skinSmooth = 0.48f, eyeBrighten = 0.25f, lipTint = 0.18f)
                    2 -> com.example.model.FaceBeautyProConfig(skinSmooth = 0.34f, eyeBrighten = 0.20f)
                    3 -> com.example.model.FaceBeautyProConfig(skinSmooth = 0.26f, teethWhiten = 0.25f, eyeBrighten = 0.36f)
                    else -> com.example.model.FaceBeautyProConfig()
                }
                val filterPreset = when (beautyPresetIndex) {
                    2 -> ColorFilterPreset.WARM_SUNSET
                    3 -> ColorFilterPreset.COOL_SLATE
                    else -> ColorFilterPreset.ORIGINAL
                }
                val filterIntensity = if (beautyPresetIndex in 2..3) 0.42f else rawClip.filterIntensity
                val grading = if (beautyPresetIndex == 1) {
                    rawClip.colorGrading.copy(temperature = 0.08f, highlights = 0.10f)
                } else rawClip.colorGrading
                val collageCfg = if (dualCamEnabled) {
                    com.example.model.CollageLayoutConfig(
                        mode = com.example.model.CollageLayoutMode.SPLIT_VERTICAL_2,
                        borderWidth = 0.012f,
                        borderColorHex = 0xFF00E5FFL
                    )
                } else com.example.model.CollageLayoutConfig()

                val styledClip = rawClip.copy(
                    displayName = displayName,
                    filterPreset = filterPreset,
                    filterIntensity = filterIntensity,
                    colorGrading = grading,
                    proUltraEffects = rawClip.proUltraEffects.copy(
                        faceBeauty = beautyCfg,
                        collageLayout = collageCfg
                    )
                )
                val presetTag = when (beautyPresetIndex) {
                    1 -> "Soft Glow"
                    2 -> "Warm Cine"
                    3 -> "Crisp"
                    else -> "Natural"
                }
                recordHistory(actionLabel = "Record Teleprompter Take")
                val updated = currentProject.copy(
                    clips = currentProject.clips + styledClip,
                    title = if (currentProject.clips.isEmpty()) {
                        displayName.take(22).ifBlank { "Teleprompter Edit" }
                    } else currentProject.title,
                    updatedAtMs = System.currentTimeMillis()
                )
                applyProjectUpdate(updated, selectClipId = styledClip.id, rebuildPlayer = true)
                extractWaveformsForClipsAsync(updated.id, listOf(styledClip))
                val dualNote = if (dualCamEnabled) " + Dual-Cam" else ""
                showMessage("Added Teleprompter take '$displayName' ($presetTag$dualNote) to timeline")
            } else {
                showMessage("Could not import Teleprompter recording.")
            }
            _uiState.update { it.copy(isImportingMedia = false) }
        }
    }

    fun setShowCloudSyncSheet(show: Boolean, initialTab: Int = 0) {
        _uiState.update {
            it.copy(
                showCloudSyncSheet = show,
                cloudSyncInitialTab = if (show) initialTab.coerceIn(0, 1) else it.cloudSyncInitialTab
            )
        }
    }

    fun autoTuneForDevice() {
        viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
            val profile = com.example.media.DevicePerformanceTuner.probeDevice(appContext, forceRefresh = true)
            com.example.media.ProPerformanceEngine.applyDeviceProfile(profile)
            val currentExport = _uiState.value.defaultExportConfig
            val tunedExport = currentExport.copy(
                resolutionHeight = profile.recommendedMaxExportHeight,
                fps = profile.recommendedMaxExportFps,
                useHevc = profile.preferHevc
            )
            preferencesStore.saveExportConfig(tunedExport)
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        deviceHardwareProfile = profile,
                        previewQuality = profile.recommendedPreviewQuality,
                        assistants3D = it.assistants3D.copy(previewQuality = profile.recommendedPreviewQuality),
                        defaultExportConfig = tunedExport
                    )
                }
                if (_uiState.value.project.clips.isNotEmpty()) {
                    scheduleCompositionRebuild(_uiState.value.project, _playheadMsFlow.value)
                }
                showMessage("Auto-Tuned (${profile.tier.badge}): ${profile.recommendedPreviewQuality.label} preview • ${profile.recommendedProxyHeight}p proxy • ${tunedExport.resolutionLabel} ${tunedExport.fps}fps")
            }
        }
    }

    fun restoreCloudProject(record: com.example.data.CloudProjectRecord) {
        viewModelScope.launch(safeCoroutineHandler) {
            val resolvedId = record.id.ifBlank { UUID.randomUUID().toString() }
            val decoded = com.example.data.TimelinePayloadSerializer.decode(
                projectId = resolvedId,
                payloadJson = record.timelinePayload
            ) ?: com.example.data.DecodedTimelinePayload(clips = emptyList())
            val ratio = AspectRatioOption.entries.firstOrNull { it.id == record.aspectRatioId } ?: AspectRatioOption.ORIGINAL
            val restored = StudioProject(
                id = resolvedId,
                title = record.title.ifBlank { "Restored Cloud Project" },
                notes = record.notes,
                aspectRatio = ratio,
                clips = decoded.clips,
                overlayClips = decoded.overlayClips,
                textOverlays = decoded.textOverlays,
                effectClips = decoded.effectClips,
                stickerOverlays = decoded.stickerOverlays,
                nullObjects = decoded.nullObjects,
                adjustmentLayers = decoded.adjustmentLayers,
                compoundGroups = decoded.compoundGroups,
                extraAudioTracks = decoded.extraAudioTracks,
                customFonts = decoded.customFonts,
                coverFrameTimeMs = decoded.coverFrameTimeMs,
                coverTitleText = decoded.coverTitleText,
                brandWatermark = decoded.brandWatermark,
                vectorShapes = decoded.vectorShapes,
                camera3D = decoded.camera3D,
                models3D = decoded.models3D,
                audioTrackTitle = record.audioTrackTitle,
                audioTrackUriString = decoded.audioTrackUriString,
                audioVolume = record.audioVolume.toFloat().coerceIn(0f, 1.5f),
                audioStartOffsetMs = record.audioStartOffsetMs,
                audioLooping = decoded.audioLooping,
                bgmVolumeKeyframes = decoded.bgmVolumeKeyframes,
                autoEnhanceExport = record.autoEnhanceExport,
                loudnessStandard = decoded.loudnessStandard,
                loudnessGainFactor = decoded.loudnessGainFactor,
                lastPlayheadMs = record.lastPlayheadMs,
                selectedClipId = record.selectedClipId,
                updatedAtMs = System.currentTimeMillis()
            )
            repository.saveProject(restored)
            openEditorWithProject(restored)
            showMessage("Restored '${restored.title}' from Cloud Backup")
        }
    }

    fun importSharedTemplate(template: com.example.data.SharedTemplateRecord) {
        viewModelScope.launch(safeCoroutineHandler) {
            val state = _uiState.value
            val decoded = com.example.data.TimelinePayloadSerializer.decode(
                projectId = state.project.id,
                payloadJson = template.templatePayload
            ) ?: com.example.data.DecodedTimelinePayload(clips = emptyList())
            val ratio = AspectRatioOption.entries.firstOrNull { it.id == template.aspectRatioId } ?: AspectRatioOption.RATIO_9_16
            val updated = state.project.copy(
                aspectRatio = ratio,
                textOverlays = state.project.textOverlays + decoded.textOverlays,
                effectClips = state.project.effectClips + decoded.effectClips,
                stickerOverlays = state.project.stickerOverlays + decoded.stickerOverlays,
                adjustmentLayers = state.project.adjustmentLayers + decoded.adjustmentLayers,
                updatedAtMs = System.currentTimeMillis()
            )
            recordHistory(actionLabel = "Apply Template ${template.title}", category = EditOperationCategory.EFFECT)
            applyProjectUpdate(updated, rebuildPlayer = true)
            _uiState.update { it.copy(destination = StudioDestination.EDITOR) }
            showMessage("Applied community template '${template.title}'")
        }
    }

    fun saveProjectCoverFrame(coverTimeMs: Long, title: String, showTitleBanner: Boolean) {
        val state = _uiState.value
        val updated = state.project.copy(
            coverFrameTimeMs = coverTimeMs,
            coverTitleText = title,
            updatedAtMs = System.currentTimeMillis()
        )
        applyProjectUpdate(updated, rebuildPlayer = false)
        viewModelScope.launch(safeCoroutineHandler) {
            val res = com.example.media.GifAndAudioExportEngine.saveCoverThumbnailJpg(
                context = appContext,
                project = updated,
                coverTimeMs = coverTimeMs,
                coverTitle = title,
                showTitleBanner = showTitleBanner
            )
            res.onSuccess { (_, fileName) ->
                showMessage("Saved Cover Thumbnail to Pictures/CreateEdit/$fileName")
            }.onFailure { err ->
                showMessage("Cover save failed: ${err.localizedMessage ?: "Try again"}")
            }
        }
    }

    private fun pausePlayback() {
        runCatching { _compositionPlayer?.pause() }
        runCatching { _fallbackExoPlayer?.pause() }
        _uiState.update { it.copy(isPlaying = false) }
    }

    fun setShowAiStudio(show: Boolean) {
        if (show) pausePlayback()
        _uiState.update { it.copy(showAiStudio = show) }
    }

    fun setShowAiAssistant(show: Boolean) {
        if (show) pausePlayback()
        _uiState.update { it.copy(showAiAssistant = show) }
    }

    fun setShowCacheManager(show: Boolean) {
        _uiState.update { it.copy(showCacheManager = show) }
    }

    fun setShowCoverEditorDialog(show: Boolean) {
        if (show) pausePlayback()
        _uiState.update { it.copy(showCoverEditorDialog = show) }
    }

    fun toggleMagneticSnap() {
        val next = !_uiState.value.magneticSnapEnabled
        _uiState.update { it.copy(magneticSnapEnabled = next) }
        showMessage(if (next) "Magnetic Snap ON" else "Magnetic Snap OFF")
    }

    fun setPreviewQuality(mode: PreviewQualityMode) {
        if (_uiState.value.previewQuality == mode) return
        _uiState.update {
            it.copy(
                previewQuality = mode,
                assistants3D = it.assistants3D.copy(previewQuality = mode)
            )
        }
        if (_uiState.value.project.clips.isNotEmpty()) {
            scheduleCompositionRebuild(_uiState.value.project, _playheadMsFlow.value)
        }
        showMessage("Preview Quality: ${mode.label} (Export stays Full Native Resolution)")
    }

    fun generateProxiesForAllClips() {
        if (_uiState.value.isGeneratingProxy) return
        val clips = _uiState.value.project.clips.filter { !it.isImage }
        if (clips.isEmpty()) {
            showMessage("No video clips in project to generate proxies for.")
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isGeneratingProxy = true) }
            var generatedCount = 0
            for (clip in clips) {
                val proxyUri = com.example.media.ProPerformanceEngine.generatePreviewProxy(appContext, clip)
                if (!proxyUri.isNullOrBlank()) {
                    generatedCount++
                    val latest = _uiState.value.project
                    val updatedClips = latest.clips.map { c ->
                        if (c.id == clip.id) c.copy(proxyUriString = proxyUri) else c
                    }
                    applyProjectUpdate(
                        latest.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
                        rebuildPlayer = false
                    )
                }
            }
            _uiState.update { it.copy(isGeneratingProxy = false) }
            if (generatedCount > 0) {
                scheduleCompositionRebuild(_uiState.value.project, _playheadMsFlow.value)
                showMessage("Generated 480p smooth proxies for $generatedCount clip(s)")
            } else {
                showMessage("Proxies are already up to date.")
            }
        }
    }

    fun stepFrameByDelta(deltaFrames: Int) {
        pausePlayback()
        val target = (_playheadMsFlow.value + deltaFrames * 33L)
            .coerceIn(0L, _uiState.value.totalDurationMs.coerceAtLeast(0L))
        seekTo(target)
    }

    fun directTrimClipById(clipId: String, newStartMs: Long, newEndMs: Long) {
        val state = _uiState.value
        val target = state.project.clips.find { it.id == clipId } ?: return
        val srcDur = target.sourceDurationMs.coerceAtLeast(400L)
        val safeStart = newStartMs.coerceIn(0L, (srcDur - 400L).coerceAtLeast(0L))
        val safeEnd = newEndMs.coerceIn((safeStart + 400L).coerceAtMost(srcDur), srcDur)
        recordHistory(actionLabel = "Trim ${target.displayName}", coalesceKey = "direct_trim_$clipId")
        val updatedClips = state.project.clips.map { c ->
            if (c.id == clipId) c.copy(trimStartMs = safeStart, trimEndMs = safeEnd) else c
        }
        applyProjectUpdate(
            state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            selectClipId = clipId,
            rebuildPlayer = true
        )
    }

    fun moveClipOrder(clipId: String, direction: Int) {
        val state = _uiState.value
        val list = state.project.clips.toMutableList()
        val idx = list.indexOfFirst { it.id == clipId }
        if (idx < 0) return
        val targetIdx = (idx + direction).coerceIn(0, list.lastIndex)
        if (targetIdx == idx) return
        recordHistory(actionLabel = "Reorder clip")
        val item = list.removeAt(idx)
        list.add(targetIdx, item)
        val reindexed = list.mapIndexed { i, c -> c.copy(orderIndex = i) }
        applyProjectUpdate(
            state.project.copy(clips = reindexed, updatedAtMs = System.currentTimeMillis()),
            selectClipId = clipId,
            rebuildPlayer = true
        )
    }

    fun reorderClip(fromIndex: Int, toIndex: Int) {
        val state = _uiState.value
        val list = state.project.clips.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val item = list[fromIndex]
        recordHistory(
            actionLabel = "Move ${item.displayName}",
            category = EditOperationCategory.CLIP
        )
        list.removeAt(fromIndex)
        list.add(toIndex, item)
        val reindexed = list.mapIndexed { i, c -> c.copy(orderIndex = i) }
        applyProjectUpdate(
            state.project.copy(clips = reindexed, updatedAtMs = System.currentTimeMillis()),
            selectClipId = item.id,
            rebuildPlayer = true
        )
        showMessage("Moved ${item.displayName}")
    }

    fun rippleDeleteClipById(clipId: String) {
        val state = _uiState.value
        val clips = state.project.clips
        val idx = clips.indexOfFirst { it.id == clipId }
        if (idx < 0) return
        val removed = clips[idx]
        val clipStartMs = clips.take(idx).sumOf { it.editedDurationMs }
        val removedDurMs = removed.editedDurationMs
        recordHistory(actionLabel = "Ripple delete ${removed.displayName}")
        AiSubjectMatteService.clearCachedMask(removed.id)

        val remainingClips = clips.filterNot { it.id == clipId }.mapIndexed { i, c -> c.copy(orderIndex = i) }
        val shiftMs: (Long) -> Long = { start ->
            if (start >= clipStartMs + removedDurMs) (start - removedDurMs).coerceAtLeast(0L)
            else if (start > clipStartMs) clipStartMs
            else start
        }
        val shiftedTexts = state.project.textOverlays.map { t -> t.copy(startTimeMs = shiftMs(t.startTimeMs)) }
        val shiftedOverlays = state.project.overlayClips.map { o -> o.copy(timelineStartMs = shiftMs(o.timelineStartMs)) }
        val shiftedEffects = state.project.effectClips.map { e -> e.copy(startTimeMs = shiftMs(e.startTimeMs)) }
        val shiftedStickers = state.project.stickerOverlays.map { s -> s.copy(startTimeMs = shiftMs(s.startTimeMs)) }
        val shiftedAdj = state.project.adjustmentLayers.map { a -> a.copy(startTimeMs = shiftMs(a.startTimeMs)) }
        val shiftedAudio = state.project.extraAudioTracks.map { a -> a.copy(startOffsetMs = shiftMs(a.startOffsetMs)) }

        val cleaned = clearDanglingParentLinks(
            project = state.project.copy(
                clips = remainingClips,
                textOverlays = shiftedTexts,
                overlayClips = shiftedOverlays,
                effectClips = shiftedEffects,
                stickerOverlays = shiftedStickers,
                adjustmentLayers = shiftedAdj,
                extraAudioTracks = shiftedAudio,
                updatedAtMs = System.currentTimeMillis()
            ),
            removedLayerId = removed.id
        )
        applyProjectUpdate(
            cleaned,
            selectClipId = remainingClips.getOrNull(idx.coerceAtMost((remainingClips.size - 1).coerceAtLeast(0)))?.id,
            rebuildPlayer = true
        )
        showMessage("Ripple deleted clip & shifted downstream layers")
    }

    fun toggleExtraAudioMute(trackId: String) {
        val track = _uiState.value.project.extraAudioTracks.find { it.id == trackId } ?: return
        updateExtraAudioTrack(track.copy(isMuted = !track.isMuted))
    }

    fun toggleExtraAudioSolo(trackId: String) {
        val track = _uiState.value.project.extraAudioTracks.find { it.id == trackId } ?: return
        updateExtraAudioTrack(track.copy(isSolo = !track.isSolo))
    }

    fun dragExtraAudioStartMs(trackId: String, startOffsetMs: Long) {
        val track = _uiState.value.project.extraAudioTracks.find { it.id == trackId } ?: return
        val snapped = if (_uiState.value.magneticSnapEnabled) {
            val ph = _playheadMsFlow.value
            if (kotlin.math.abs(startOffsetMs - ph) <= 180L) ph else startOffsetMs
        } else startOffsetMs
        updateExtraAudioTrack(track.copy(startOffsetMs = snapped.coerceAtLeast(0L)))
    }

    fun updateAdjustmentLayerTiming(layerId: String, startMs: Long, durationMs: Long) {
        val layer = _uiState.value.project.adjustmentLayers.find { it.id == layerId } ?: return
        val snappedStart = if (_uiState.value.magneticSnapEnabled) {
            val ph = _playheadMsFlow.value
            if (kotlin.math.abs(startMs - ph) <= 180L) ph else startMs
        } else startMs
        updateAdjustmentLayer(
            layer.copy(
                startTimeMs = snappedStart.coerceAtLeast(0L),
                durationMs = durationMs.coerceAtLeast(500L)
            )
        )
    }

    fun upsertTextKeyframeAtPlayhead() {
        val state = _uiState.value
        val text = state.selectedTextOverlay ?: return
        val localTimeMs = (_playheadMsFlow.value - text.startTimeMs).coerceIn(0L, text.durationMs)
        val updatedKfs = TransformKeyframeEngine.upsertKeyframe(
            keyframes = text.keyframes,
            timeMs = localTimeMs,
            scale = text.scale,
            positionX = text.positionX,
            positionY = text.positionY,
            opacity = text.opacity,
            maxDurationMs = text.durationMs,
            rotationDegrees = text.rotationDegrees
        )
        recordHistory(actionLabel = "Add title keyframe", category = EditOperationCategory.GENERAL)
        val updatedTexts = state.project.textOverlays.map {
            if (it.id == text.id) it.copy(keyframes = updatedKfs) else it
        }
        applyProjectUpdate(
            state.project.copy(textOverlays = updatedTexts, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage("Title keyframe saved at ${String.format(java.util.Locale.US, "%.2fs", localTimeMs / 1000.0)}")
    }

    fun deleteTextKeyframeAtPlayhead() {
        val state = _uiState.value
        val text = state.selectedTextOverlay ?: return
        val localTimeMs = (_playheadMsFlow.value - text.startTimeMs).coerceIn(0L, text.durationMs)
        val updatedKfs = TransformKeyframeEngine.removeKeyframeAt(text.keyframes, localTimeMs)
        if (updatedKfs.size == text.keyframes.size) {
            showMessage("Move playhead onto a title keyframe to remove it")
            return
        }
        recordHistory(actionLabel = "Delete title keyframe")
        val updatedTexts = state.project.textOverlays.map {
            if (it.id == text.id) it.copy(keyframes = updatedKfs) else it
        }
        applyProjectUpdate(
            state.project.copy(textOverlays = updatedTexts, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun jumpToTextKeyframe(next: Boolean) {
        val text = _uiState.value.selectedTextOverlay ?: return
        if (text.keyframes.isEmpty()) return
        val localMs = (_playheadMsFlow.value - text.startTimeMs).coerceIn(0L, text.durationMs)
        val sorted = text.keyframes.sortedBy { it.timeMs }
        val target = if (next) {
            sorted.firstOrNull { it.timeMs > localMs + 40L } ?: sorted.first()
        } else {
            sorted.lastOrNull { it.timeMs < localMs - 40L } ?: sorted.last()
        }
        seekTo(text.startTimeMs + target.timeMs)
    }

    fun applyTextKeyframePreset(presetId: String) {
        val state = _uiState.value
        val text = state.selectedTextOverlay ?: return
        val dur = text.durationMs.coerceAtLeast(600L)
        val mid = dur / 2L
        val kfs: List<com.example.model.TransformKeyframe> = when (presetId) {
            "pan_glide" -> listOf(
                com.example.model.TransformKeyframe(timeMs = 0L, scale = text.scale, positionX = -0.35f, positionY = text.positionY, opacity = 0.0f, rotationDegrees = 0f),
                com.example.model.TransformKeyframe(timeMs = (dur * 0.25f).toLong(), scale = text.scale, positionX = 0.0f, positionY = text.positionY, opacity = 1.0f, rotationDegrees = 0f),
                com.example.model.TransformKeyframe(timeMs = dur, scale = text.scale, positionX = 0.35f, positionY = text.positionY, opacity = 0.0f, rotationDegrees = 0f)
            )
            "zoom_punch" -> listOf(
                com.example.model.TransformKeyframe(timeMs = 0L, scale = (text.scale * 0.55f).coerceIn(0.3f, 2.4f), positionX = text.positionX, positionY = text.positionY, opacity = 0.2f, rotationDegrees = 0f),
                com.example.model.TransformKeyframe(timeMs = (dur * 0.22f).toLong(), scale = (text.scale * 1.18f).coerceIn(0.3f, 2.4f), positionX = text.positionX, positionY = text.positionY, opacity = 1.0f, rotationDegrees = 0f),
                com.example.model.TransformKeyframe(timeMs = dur, scale = (text.scale * 1.30f).coerceIn(0.3f, 2.4f), positionX = text.positionX, positionY = text.positionY, opacity = 0.9f, rotationDegrees = 0f)
            )
            "spin_reveal" -> listOf(
                com.example.model.TransformKeyframe(timeMs = 0L, scale = (text.scale * 0.7f).coerceIn(0.3f, 2.4f), positionX = text.positionX, positionY = text.positionY, opacity = 0.0f, rotationDegrees = -14f),
                com.example.model.TransformKeyframe(timeMs = mid, scale = text.scale, positionX = text.positionX, positionY = text.positionY, opacity = 1.0f, rotationDegrees = 0f),
                com.example.model.TransformKeyframe(timeMs = dur, scale = (text.scale * 1.08f).coerceIn(0.3f, 2.4f), positionX = text.positionX, positionY = text.positionY, opacity = 1.0f, rotationDegrees = 8f)
            )
            else -> listOf(
                com.example.model.TransformKeyframe(timeMs = 0L, scale = text.scale, positionX = text.positionX, positionY = (text.positionY + 0.14f).coerceIn(-0.9f, 0.9f), opacity = 0.0f, rotationDegrees = 0f),
                com.example.model.TransformKeyframe(timeMs = mid, scale = text.scale, positionX = text.positionX, positionY = text.positionY, opacity = 1.0f, rotationDegrees = 0f),
                com.example.model.TransformKeyframe(timeMs = dur, scale = text.scale, positionX = text.positionX, positionY = (text.positionY - 0.14f).coerceIn(-0.9f, 0.9f), opacity = 0.0f, rotationDegrees = 0f)
            )
        }
        recordHistory(actionLabel = "Title motion preset")
        val updatedTexts = state.project.textOverlays.map {
            if (it.id == text.id) it.copy(keyframes = kfs) else it
        }
        applyProjectUpdate(
            state.project.copy(textOverlays = updatedTexts, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage("Applied keyframe motion to title")
    }

    fun clearTextKeyframes() {
        val state = _uiState.value
        val text = state.selectedTextOverlay ?: return
        if (text.keyframes.isEmpty()) return
        recordHistory(actionLabel = "Clear title keyframes")
        val updatedTexts = state.project.textOverlays.map {
            if (it.id == text.id) it.copy(keyframes = emptyList()) else it
        }
        applyProjectUpdate(
            state.project.copy(textOverlays = updatedTexts, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    suspend fun grabCurrentTimelineFrameBitmap(atTimeMs: Long? = null): Bitmap? = withContext(Dispatchers.IO) {
        val clips = _uiState.value.project.clips
        if (clips.isEmpty()) return@withContext null
        val targetMs = (atTimeMs ?: _playheadMsFlow.value).coerceAtLeast(0L)
        var cursorMs = 0L
        var activeClip = clips.first()
        var offsetInsideClipMs = 0L
        for (clip in clips) {
            val dur = clip.editedDurationMs
            if (targetMs <= cursorMs + dur || clip == clips.last()) {
                activeClip = clip
                offsetInsideClipMs = (targetMs - cursorMs).coerceIn(0L, dur)
                break
            }
            cursorMs += dur
        }
        val uri = Uri.parse(activeClip.uriString)
        if (activeClip.isImage) {
            return@withContext runCatching {
                if (uri.scheme == "file" && uri.path != null) {
                    android.graphics.BitmapFactory.decodeFile(uri.path)
                } else {
                    appContext.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
                }
            }.getOrNull()
        }
        val retriever = android.media.MediaMetadataRetriever()
        try {
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(appContext, uri)
            }
            val sourceMs = (activeClip.trimStartMs + (offsetInsideClipMs * activeClip.speed).toLong())
                .coerceIn(0L, activeClip.sourceDurationMs.coerceAtLeast(1L))
            retriever.getFrameAtTime(sourceMs * 1000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun insertAiStudioAudioToTimeline(asset: com.example.ai.AiStudioAsset) {
        val file = java.io.File(asset.filePath)
        if (!file.exists()) {
            showMessage("AI audio file not found on disk.")
            return
        }
        viewModelScope.launch(safeCoroutineHandler) {
            val uriString = Uri.fromFile(file).toString()
            val peaks = withContext(Dispatchers.IO) {
                runCatching { AudioWaveformExtractor.extractWaveform(appContext, uriString) }
                    .getOrDefault(emptyList())
            }
            val startMs = _playheadMsFlow.value.coerceAtLeast(0L)
            val newTrack = com.example.model.AdditionalAudioTrack(
                title = asset.title.take(28),
                uriString = uriString,
                startOffsetMs = startMs,
                durationMs = asset.durationMs.coerceAtLeast(800L),
                volume = 1.0f,
                waveformPeaks = peaks
            )
            val state = _uiState.value
            recordHistory(actionLabel = "Add AI Audio ${asset.title}", category = EditOperationCategory.AUDIO)
            applyProjectUpdate(
                state.project.copy(
                    extraAudioTracks = state.project.extraAudioTracks + newTrack,
                    updatedAtMs = System.currentTimeMillis()
                ),
                rebuildPlayer = true
            )
            _uiState.update { it.copy(showAiStudio = false, destination = StudioDestination.EDITOR) }
            showMessage("Added AI audio '${asset.title}' to Audio Track")
        }
    }

    fun insertAiStudioImageToTimeline(asset: com.example.ai.AiStudioAsset, asPip: Boolean) {
        val file = java.io.File(asset.filePath)
        if (!file.exists()) {
            showMessage("AI image file not found on disk.")
            return
        }
        val uri = Uri.fromFile(file)
        _uiState.update { it.copy(showAiStudio = false, destination = StudioDestination.EDITOR) }
        if (asPip && _uiState.value.project.clips.isNotEmpty()) {
            importOverlayMediaUris(listOf(uri))
            showMessage("Added AI image as PiP Overlay")
        } else {
            importMediaUris(listOf(uri))
            showMessage("Added AI image to Main Timeline")
        }
    }

    fun insertAiStudioVideoToTimeline(asset: com.example.ai.AiStudioAsset) {
        val file = java.io.File(asset.filePath)
        if (!file.exists()) {
            showMessage("AI video file not found on disk.")
            return
        }
        val uri = Uri.fromFile(file)
        _uiState.update { it.copy(showAiStudio = false, destination = StudioDestination.EDITOR) }
        importMediaUris(listOf(uri))
        showMessage("Added AI video '${asset.title}' to Timeline")
    }

    fun addAssistantReplyAsCaption(replyText: String) {
        val cleaned = replyText
            .replace(Regex("[#*`]+"), "")
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() }
            ?.take(96)
            .orEmpty()
            .ifBlank { "AI Caption" }
        val state = _uiState.value
        val startMs = _playheadMsFlow.value.coerceAtLeast(0L)
        val item = TextOverlayItem(
            projectId = state.project.id,
            orderIndex = state.project.textOverlays.size,
            text = cleaned,
            fontSizeSp = 36f,
            positionY = 0.65f,
            backgroundColorHex = 0xCC0D1017L,
            backgroundOpacity = 0.85f,
            startTimeMs = startMs,
            durationMs = 4_000L
        )
        recordHistory(actionLabel = "Add AI Caption")
        applyProjectUpdate(
            state.project.copy(
                textOverlays = state.project.textOverlays + item,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        _uiState.update {
            it.copy(
                selectedTextOverlayId = item.id,
                showAiAssistant = false,
                destination = StudioDestination.EDITOR
            )
        }
        showMessage("Added AI reply as timeline caption")
    }

    // --- Pro 10-Point Upgrade Features (Hinglish AI Auto-Captions, Color Match, Markers, Beat Sync, Settings, Stock Media) ---

    fun transcribeSelectedClipAutoCaptions(
        language: com.example.model.SpeechCaptionLanguage,
        wordsPerChunk: Int,
        style: com.example.model.CaptionVisualStyle,
        bubble: TextBubblePreset,
        sourceMode: com.example.model.CaptionAudioSourceMode = com.example.model.CaptionAudioSourceMode.ALL_MEDIA,
        allTimelineClips: Boolean = false
    ) {
        val state = _uiState.value
        val selectedVideoClip = state.selectedClip?.takeIf { !it.isImage }
        val videoClips = if (sourceMode == com.example.model.CaptionAudioSourceMode.AUDIO_TRACKS) {
            emptyList()
        } else if (allTimelineClips || selectedVideoClip == null) {
            state.project.clips.filter { !it.isImage }
        } else {
            listOf(selectedVideoClip)
        }

        val extraTracks = if (sourceMode == com.example.model.CaptionAudioSourceMode.VIDEO_CLIPS) {
            emptyList()
        } else {
            state.project.extraAudioTracks.filter { !it.isMuted && it.uriString.isNotBlank() }
        }
        val mainAudioUri = if (sourceMode == com.example.model.CaptionAudioSourceMode.VIDEO_CLIPS) {
            null
        } else {
            state.project.audioTrackUriString?.takeIf { it.isNotBlank() }
        }

        if (videoClips.isEmpty() && extraTracks.isEmpty() && mainAudioUri == null) {
            showMessage("Add a video clip or audio track with speech, or use Speech-to-Text mic below.")
            return
        }
        if (state.isTranscribingVideo) return

        _uiState.update {
            it.copy(
                isTranscribingVideo = true,
                captionProgressLabel = "Preparing audio...",
                speechLanguage = language
            )
        }
        preferencesStore.saveDefaultCaptionLanguage(language)

        viewModelScope.launch(safeCoroutineHandler) {
            val collectedOverlays = mutableListOf<TextOverlayItem>()
            var lastError: Throwable? = null
            var nextOrder = _uiState.value.project.textOverlays.size
            val totalTimelineMs = state.totalDurationMs.coerceAtLeast(1_000L)

            // 1. Transcribe timeline layered audio stems (voiceovers / imported narration / extra tracks)
            for ((idx, track) in extraTracks.withIndex()) {
                val res = com.example.ai.VideoAutoCaptionEngine.transcribeAudioTrack(
                    context = appContext,
                    audioUriString = track.uriString,
                    sourceStartMs = 0L,
                    sourceDurationMs = track.durationMs,
                    trackTimelineOffsetMs = track.startOffsetMs,
                    language = language,
                    wordsPerChunk = wordsPerChunk,
                    style = style,
                    bubble = bubble,
                    projectId = state.project.id,
                    startingOrderIndex = nextOrder,
                    onProgress = { chunk, totalChunks ->
                        _uiState.update {
                            it.copy(captionProgressLabel = "Audio ${idx + 1}/${extraTracks.size} • Part $chunk/$totalChunks")
                        }
                    }
                )
                res.onSuccess { items ->
                    collectedOverlays.addAll(items)
                    nextOrder += items.size
                }.onFailure { err ->
                    lastError = err
                }
            }

            // 2. Transcribe main project audio track (when Audio Tracks mode is selected or no extra stems produced speech)
            if (mainAudioUri != null &&
                (sourceMode == com.example.model.CaptionAudioSourceMode.AUDIO_TRACKS ||
                    (collectedOverlays.isEmpty() && videoClips.isEmpty()))
            ) {
                val availDurMs = (totalTimelineMs - state.project.audioStartOffsetMs).coerceAtLeast(1_000L)
                val res = com.example.ai.VideoAutoCaptionEngine.transcribeAudioTrack(
                    context = appContext,
                    audioUriString = mainAudioUri,
                    sourceStartMs = 0L,
                    sourceDurationMs = availDurMs,
                    trackTimelineOffsetMs = state.project.audioStartOffsetMs,
                    language = language,
                    wordsPerChunk = wordsPerChunk,
                    style = style,
                    bubble = bubble,
                    projectId = state.project.id,
                    startingOrderIndex = nextOrder,
                    onProgress = { chunk, totalChunks ->
                        _uiState.update {
                            it.copy(captionProgressLabel = "BGM Track • Part $chunk/$totalChunks")
                        }
                    }
                )
                res.onSuccess { items ->
                    collectedOverlays.addAll(items)
                    nextOrder += items.size
                }.onFailure { err ->
                    lastError = err
                }
            }

            // 3. Transcribe video clips (selected clip OR full timeline batch)
            for ((idx, clip) in videoClips.withIndex()) {
                val clipRange = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, clip.id)
                val clipStartMs = clipRange?.first ?: 0L
                val res = com.example.ai.VideoAutoCaptionEngine.transcribeVideoClip(
                    context = appContext,
                    clipUriString = clip.uriString,
                    trimStartMs = clip.trimStartMs,
                    trimEndMs = clip.trimEndMs,
                    clipTimelineOffsetMs = clipStartMs,
                    language = language,
                    wordsPerChunk = wordsPerChunk,
                    style = style,
                    bubble = bubble,
                    projectId = state.project.id,
                    startingOrderIndex = nextOrder,
                    onProgress = { chunk, totalChunks ->
                        _uiState.update {
                            it.copy(
                                captionProgressLabel = if (videoClips.size > 1) {
                                    "Clip ${idx + 1}/${videoClips.size} • Part $chunk/$totalChunks"
                                } else if (totalChunks > 1) {
                                    "Long Video • Part $chunk/$totalChunks"
                                } else {
                                    "Transcribing Speech..."
                                }
                            )
                        }
                    }
                )
                res.onSuccess { items ->
                    collectedOverlays.addAll(items)
                    nextOrder += items.size
                }.onFailure { err ->
                    lastError = err
                }
            }

            _uiState.update { it.copy(isTranscribingVideo = false, captionProgressLabel = null) }
            if (collectedOverlays.isNotEmpty()) {
                val shouldCleanFillers = _uiState.value.cleanCaptionFillers
                val cleanedOverlays = if (shouldCleanFillers) {
                    collectedOverlays.map { item ->
                        item.copy(text = com.example.media.SilenceDetectionMath.cleanTranscriptFillerWords(item.text))
                    }
                } else {
                    collectedOverlays
                }
                recordHistory(actionLabel = "AI ${language.label} Captions")
                val latest = _uiState.value.project
                applyProjectUpdate(
                    updated = latest.copy(
                        textOverlays = latest.textOverlays + cleanedOverlays,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
                _uiState.update { it.copy(selectedTextOverlayId = cleanedOverlays.firstOrNull()?.id) }
                showMessage("Added ${cleanedOverlays.size} ${language.label} ${style.label} subtitles!")
            } else {
                showMessage("Auto-Caption failed: ${lastError?.message ?: "Could not detect speech in audio"}")
            }
        }
    }

    fun translateAllCaptionsTo(targetLanguage: com.example.model.SpeechCaptionLanguage) {
        val state = _uiState.value
        val existing = state.project.textOverlays
        if (existing.isEmpty()) {
            showMessage("Generate or add captions first before translating.")
            return
        }
        if (state.isTranslatingCaptions || state.isTranscribingVideo) return
        _uiState.update { it.copy(isTranslatingCaptions = true, speechLanguage = targetLanguage) }
        viewModelScope.launch(safeCoroutineHandler) {
            val res = com.example.ai.VideoAutoCaptionEngine.translateExistingCaptions(
                overlays = existing,
                targetLanguage = targetLanguage
            )
            _uiState.update { it.copy(isTranslatingCaptions = false) }
            res.onSuccess { translated ->
                recordHistory(actionLabel = "Translate Captions (${targetLanguage.label})")
                val latest = _uiState.value.project
                applyProjectUpdate(
                    updated = latest.copy(
                        textOverlays = translated,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
                showMessage("Translated ${translated.size} captions to ${targetLanguage.label}!")
            }.onFailure { err ->
                showMessage("Translation failed: ${err.message ?: "Check internet connection"}")
            }
        }
    }

    fun autoMatchSelectedClipColorToPrevious() {
        val state = _uiState.value
        val clips = state.project.clips
        val selected = state.selectedClip ?: return
        val idx = clips.indexOfFirst { it.id == selected.id }
        if (idx <= 0) {
            showMessage("Select clip #2 or later to Auto Color Match to the previous clip.")
            return
        }
        val refClip = clips[idx - 1]
        viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
            val refRange = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, refClip.id)
            val tgtRange = AudioVolumeEnvelope.clipTimelineRangeMs(state.project, selected.id)
            val refBmp = grabCurrentTimelineFrameBitmap(refRange?.let { (it.first + it.last) / 2L } ?: 0L)
            val tgtBmp = grabCurrentTimelineFrameBitmap(tgtRange?.let { (it.first + it.last) / 2L } ?: 0L)
            if (refBmp == null || tgtBmp == null) {
                withContext(Dispatchers.Main) { showMessage("Unable to sample clip frames for color matching.") }
                return@launch
            }
            val refStats = com.example.media.ColorMatchEngine.analyzeBitmap(refBmp)
            val tgtStats = com.example.media.ColorMatchEngine.analyzeBitmap(tgtBmp)
            val matched = com.example.media.ColorMatchEngine.computeMatchedGrade(
                reference = refStats,
                target = tgtStats,
                baseConfig = selected.colorGrading
            )
            withContext(Dispatchers.Main) {
                updateSelectedClipColorGrading(
                    coalesceKeySuffix = null,
                    actionLabel = "Auto Color Match"
                ) { matched }
                showMessage("Matched color & exposure to ${refClip.displayName}")
            }
        }
    }

    fun applySelectedColorGradeToAllClips() {
        val state = _uiState.value
        val selected = state.selectedClip ?: return
        if (state.project.clips.size < 2) {
            showMessage("Add multiple clips to apply this grade across the whole timeline.")
            return
        }
        val grade = selected.colorGrading
        recordHistory(actionLabel = "Apply Grade to All Clips")
        applyProjectUpdate(
            updated = state.project.copy(
                clips = state.project.clips.map { it.copy(colorGrading = grade) },
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage("Applied color grade to all ${state.project.clips.size} clips")
    }

    fun addTimelineMarkerAtPlayhead() {
        val ms = _playheadMsFlow.value.coerceAtLeast(0L)
        val current = _uiState.value.timelineMarkersMs
        if (current.any { kotlin.math.abs(it - ms) < 150L }) {
            val removed = current.filterNot { kotlin.math.abs(it - ms) < 150L }
            _uiState.update { it.copy(timelineMarkersMs = removed) }
            showMessage("Removed marker at ${ms / 1000}s")
        } else {
            val updated = (current + ms).sorted()
            _uiState.update { it.copy(timelineMarkersMs = updated) }
            showMessage("Added chapter marker #${updated.size}")
        }
    }

    fun autoSyncClipsToBeats() {
        beatAutoSyncClipsToMarkers(useAiChoreography = true)
    }

    fun beatAutoSyncClipsToMarkers(useAiChoreography: Boolean = true) {
        val state = _uiState.value
        val clips = state.project.clips
        if (clips.isEmpty()) {
            showMessage("Add clips to the timeline before running AI Auto-Beat Sync.")
            return
        }
        if (state.isRunningBeatSync) return
        val sensitivity = state.beatSyncSensitivity
        val autoTransitions = state.beatSyncAutoTransitions
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningBeatSync = true) }
            try {
                var peaks = state.project.bgmWaveformPeaks
                val bgmUri = state.project.audioTrackUriString
                if (peaks.size < 16 && !bgmUri.isNullOrBlank()) {
                    peaks = AudioWaveformExtractor.extractWaveform(appContext, bgmUri, barCount = 128)
                }
                if (peaks.isEmpty()) {
                    val sourceClip = state.selectedClip ?: clips.firstOrNull { !it.isImage }
                    peaks = sourceClip?.waveformPeaks.orEmpty()
                    if (peaks.size < 16 && sourceClip != null && !sourceClip.isImage) {
                        peaks = AudioWaveformExtractor.extractWaveform(appContext, sourceClip.uriString, barCount = 128)
                    }
                }
                val latest = _uiState.value
                val totalDur = latest.totalDurationMs.coerceAtLeast(3_000L)
                val result = com.example.ai.AiBeatSyncEngine.planAndSyncClips(
                    clips = latest.project.clips,
                    waveformPeaks = peaks,
                    audioDurationMs = totalDur,
                    audioTitle = latest.project.audioTrackTitle,
                    existingBeats = latest.project.beatMarkers,
                    sensitivity = sensitivity,
                    autoAssignTransitions = autoTransitions,
                    useAiChoreography = useAiChoreography
                )
                recordHistory(actionLabel = result.engineLabel, category = EditOperationCategory.AUDIO)
                applyProjectUpdate(
                    updated = latest.project.copy(
                        clips = result.syncedClips,
                        bgmWaveformPeaks = peaks.ifEmpty { latest.project.bgmWaveformPeaks },
                        beatMarkers = result.beatMarkers,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    rebuildPlayer = true
                )
                _uiState.update {
                    it.copy(
                        isRunningBeatSync = false,
                        estimatedBpm = result.estimatedBpm,
                        lastBeatSyncSummary = "${result.engineLabel}: ${result.summary}"
                    )
                }
                showMessage("${result.engineLabel}: ${result.snappedCutCount} beat-snapped cuts (${result.estimatedBpm} BPM)")
            } catch (t: Throwable) {
                _uiState.update { it.copy(isRunningBeatSync = false) }
                showMessage("Beat-Sync failed: ${t.message ?: "Check audio track"}")
            }
        }
    }

    fun toggleTextTrackLock() {
        val next = !_uiState.value.isTextTrackLocked
        _uiState.update { it.copy(isTextTrackLocked = next) }
        showMessage(if (next) "Titles track locked" else "Titles track unlocked")
    }

    fun toggleTextTrackHide() {
        val next = !_uiState.value.isTextTrackHidden
        _uiState.update { it.copy(isTextTrackHidden = next) }
        val latest = _uiState.value.project
        applyProjectUpdate(
            updated = latest.copy(
                textOverlays = latest.textOverlays.map { it.copy(isHidden = next) },
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
        showMessage(if (next) "Titles track hidden" else "Titles track visible")
    }

    fun insertStockMediaPreset(preset: com.example.media.StockMediaPreset, asOverlay: Boolean = false) {
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isImportingMedia = true) }
            try {
                val asset = com.example.media.StockMediaGenerator.ensureStockMediaAsset(appContext, preset)
                val state = _uiState.value
                val currentProject = state.project
                val importedMeta = LocalMediaFactory.importMediaUri(
                    context = appContext,
                    sourceUri = asset.uri,
                    projectId = currentProject.id,
                    orderIndex = currentProject.clips.size
                )
                val resolvedDurationMs = if (asset.isAnimatedVideo) {
                    (importedMeta?.sourceDurationMs ?: asset.durationMs).coerceAtLeast(1_000L)
                } else {
                    asset.durationMs
                }
                val thumbs = importedMeta?.thumbnails ?: emptyList()

                if (asOverlay && currentProject.clips.isNotEmpty()) {
                    val startAtMs = _playheadMsFlow.value.coerceIn(
                        0L,
                        (currentProject.totalDurationMs - 400L).coerceAtLeast(0L)
                    )
                    val isChroma = preset.category == "Chroma"
                    val overlay = OverlayClipSegment(
                        id = UUID.randomUUID().toString(),
                        projectId = currentProject.id,
                        orderIndex = currentProject.overlayClips.size,
                        uriString = asset.uri.toString(),
                        displayName = preset.title,
                        isImage = !asset.isAnimatedVideo,
                        sourceDurationMs = resolvedDurationMs,
                        trimStartMs = 0L,
                        trimEndMs = resolvedDurationMs,
                        timelineStartMs = startAtMs,
                        scale = if (isChroma) 0.85f else 0.56f,
                        positionX = 0f,
                        positionY = if (isChroma) 0.25f else 0f,
                        opacity = 1.0f,
                        isMuted = true,
                        chromaKey = if (isChroma) {
                            ChromaKeyConfig(
                                enabled = true,
                                keyColor = ChromaKeyColor.GREEN,
                                sensitivity = 0.34f,
                                smoothness = 0.14f
                            )
                        } else {
                            ChromaKeyConfig()
                        },
                        thumbnails = thumbs
                    )
                    recordHistory(actionLabel = "Add PiP Stock: ${preset.title}")
                    applyProjectUpdate(
                        updated = currentProject.copy(
                            overlayClips = currentProject.overlayClips + overlay,
                            updatedAtMs = System.currentTimeMillis()
                        ),
                        rebuildPlayer = true
                    )
                    _uiState.update {
                        it.copy(
                            selectedOverlayId = overlay.id,
                            activeTool = EditorTool.PIP_OVERLAY,
                            destination = StudioDestination.EDITOR
                        )
                    }
                    showMessage(
                        if (isChroma) "Added ${preset.title} on PiP with Auto Green Screen!"
                        else "Added ${preset.title} to PiP Layer"
                    )
                } else {
                    val newClip = ClipSegment(
                        orderIndex = currentProject.clips.size,
                        uriString = asset.uri.toString(),
                        displayName = preset.title,
                        isImage = !asset.isAnimatedVideo,
                        sourceDurationMs = resolvedDurationMs,
                        trimStartMs = 0L,
                        trimEndMs = resolvedDurationMs,
                        thumbnails = thumbs
                    )
                    recordHistory(actionLabel = "Add Stock: ${preset.title}")
                    applyProjectUpdate(
                        updated = currentProject.copy(
                            clips = currentProject.clips + newClip,
                            updatedAtMs = System.currentTimeMillis()
                        ),
                        rebuildPlayer = true
                    )
                    _uiState.update {
                        it.copy(
                            selectedClipId = newClip.id,
                            destination = StudioDestination.EDITOR
                        )
                    }
                    val typeTag = if (asset.isAnimatedVideo) "MP4 Motion" else "Still"
                    showMessage("Added ${preset.title} ($typeTag) to timeline")
                }
            } finally {
                _uiState.update { it.copy(isImportingMedia = false) }
            }
        }
    }

    fun setShowSettingsDialog(show: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = show) }
    }

    fun setShowStockMediaDialog(show: Boolean) {
        _uiState.update { it.copy(showStockMediaDialog = show) }
    }

    fun setShowOnboardingDialog(show: Boolean) {
        if (!show) preferencesStore.markOnboardingSeen()
        _uiState.update { it.copy(showOnboardingDialog = show) }
    }

    fun updateDefaultExportConfigFromSettings(config: ExportConfig) {
        _uiState.update { it.copy(defaultExportConfig = config) }
        viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
            preferencesStore.saveExportConfig(config)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        preferencesStore.setHapticEnabled(enabled)
        _uiState.update { it.copy(hapticsEnabled = enabled) }
    }

    fun setAutoSaveEnabled(enabled: Boolean) {
        preferencesStore.setAutoSaveEnabled(enabled)
        _uiState.update { it.copy(autoSaveEnabled = enabled) }
    }

    // --- 14 Competitor Pro Online Suite Features ---

    fun setShowProCreatorSuite(show: Boolean, initialTab: Int = 0) {
        _uiState.update {
            it.copy(
                showProCreatorSuite = show,
                proCreatorSuiteInitialTab = initialTab
            )
        }
    }

    fun updateSelectedClipProUltraEffects(
        transform: (com.example.model.ProUltraClipEffects) -> com.example.model.ProUltraClipEffects
    ) {
        val state = _uiState.value
        val target = state.selectedClip ?: return
        val nextUltra = transform(target.proUltraEffects)
        if (nextUltra == target.proUltraEffects) return
        recordHistory(actionLabel = "Update Pro VFX", coalesceKey = "pro_ultra_${target.id}")
        val updatedClips = state.project.clips.map { clip ->
            if (clip.id == target.id) clip.copy(proUltraEffects = nextUltra) else clip
        }
        applyProjectUpdate(
            state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
    }

    fun updateBrandWatermark(config: com.example.model.BrandWatermarkConfig) {
        val state = _uiState.value
        recordHistory(actionLabel = "Brand Watermark")
        applyProjectUpdate(
            state.project.copy(
                brandWatermark = config,
                updatedAtMs = System.currentTimeMillis()
            ),
            rebuildPlayer = true
        )
    }

    fun applyAutoCutReelPlan(plan: com.example.ai.AutoCutReelPlan) {
        val state = _uiState.value
        if (state.project.clips.isEmpty()) {
            showMessage("Add clips to the timeline before applying AutoCut.")
            return
        }
        recordHistory(actionLabel = "AI AutoCut Beat-Sync")

        val filterPreset = when (plan.filterPresetId.lowercase()) {
            "cinema" -> ColorFilterPreset.CINEMATIC
            "vibrant" -> ColorFilterPreset.VIBRANT
            "warm_sunset" -> ColorFilterPreset.WARM_SUNSET
            "moody" -> ColorFilterPreset.COOL_SLATE
            "teal_orange" -> ColorFilterPreset.TEAL_ORANGE
            "cyber" -> ColorFilterPreset.CYBER_NEON
            else -> ColorFilterPreset.CINEMATIC
        }
        val transitionPreset = when (plan.transitionPresetId.lowercase()) {
            "zoom_in" -> TransitionPreset.ZOOM_IN
            "glitch" -> TransitionPreset.GLITCH_CUT
            "whip_left" -> TransitionPreset.SLIDE_LEFT
            "flash" -> TransitionPreset.FADE_WHITE
            else -> TransitionPreset.DISSOLVE
        }

        val updatedClips = state.project.clips.mapIndexed { idx, clip ->
            val slot = plan.slots.firstOrNull { it.clipIndex == idx } ?: plan.slots.getOrNull(idx % plan.slots.size.coerceAtLeast(1))
            val targetDur = (slot?.trimDurationMs ?: 2_200L).coerceIn(800L, clip.sourceDurationMs.coerceAtLeast(1_000L))
            val targetSpeed = (slot?.speed ?: 1.0f).coerceIn(0.5f, 2.5f)
            val newEnd = (clip.trimStartMs + targetDur).coerceAtMost(clip.sourceDurationMs.coerceAtLeast(clip.trimStartMs + 800L))
            clip.copy(
                trimEndMs = newEnd,
                speed = targetSpeed,
                filterPreset = filterPreset,
                filterIntensity = 0.72f,
                transitionOut = if (idx < state.project.clips.lastIndex) {
                    TransitionConfig(preset = transitionPreset, durationMs = 450L)
                } else {
                    clip.transitionOut
                }
            )
        }

        var cursorMs = 0L
        val generatedCaptions = mutableListOf<TextOverlayItem>()
        updatedClips.forEachIndexed { idx, clip ->
            val slot = plan.slots.firstOrNull { it.clipIndex == idx } ?: plan.slots.getOrNull(idx)
            val capText = slot?.captionText?.trim().orEmpty()
            val clipDur = clip.editedDurationMs.coerceAtLeast(600L)
            if (capText.isNotBlank()) {
                generatedCaptions += TextOverlayItem(
                    projectId = state.project.id,
                    orderIndex = state.project.textOverlays.size + generatedCaptions.size,
                    text = capText,
                    fontSizeSp = 38f,
                    positionY = 0.68f,
                    backgroundColorHex = 0xCC0D1017L,
                    backgroundOpacity = 0.86f,
                    startTimeMs = cursorMs,
                    durationMs = (clipDur - 150L).coerceAtLeast(600L)
                )
            }
            cursorMs += clipDur
        }

        val updatedProject = state.project.copy(
            title = plan.suggestedTitle.ifBlank { state.project.title },
            clips = updatedClips,
            textOverlays = state.project.textOverlays + generatedCaptions,
            updatedAtMs = System.currentTimeMillis()
        )
        applyProjectUpdate(updatedProject, rebuildPlayer = true)
        _uiState.update {
            it.copy(
                showProCreatorSuite = false,
                destination = StudioDestination.EDITOR
            )
        }
        showMessage("AI AutoCut applied: ${updatedClips.size} beat-synced clips + ${generatedCaptions.size} captions!")
    }

    fun applySilenceJumpCut(segments: List<com.example.model.DetectedSpeechSegment>) {
        val state = _uiState.value
        val target = state.selectedClip ?: state.project.clips.firstOrNull() ?: return
        val kept = segments.filter { !it.isSilence && it.keep && it.endMs - it.startMs >= 250L }
        if (kept.isEmpty()) {
            showMessage("No active speech segments selected to keep.")
            return
        }
        recordHistory(actionLabel = "Auto Silence Jump-Cut")

        val replacementClips = kept.mapIndexed { idx, seg ->
            val s = (target.trimStartMs + seg.startMs).coerceIn(0L, target.sourceDurationMs)
            val e = (target.trimStartMs + seg.endMs).coerceIn(s + 250L, target.sourceDurationMs.coerceAtLeast(s + 250L))
            target.copy(
                id = java.util.UUID.randomUUID().toString(),
                displayName = "${target.displayName} #${idx + 1}",
                trimStartMs = s,
                trimEndMs = e
            )
        }

        val targetIdx = state.project.clips.indexOfFirst { it.id == target.id }.coerceAtLeast(0)
        val merged = buildList {
            addAll(state.project.clips.take(targetIdx))
            addAll(replacementClips)
            addAll(state.project.clips.drop(targetIdx + 1))
        }.mapIndexed { idx, c -> c.copy(orderIndex = idx) }

        applyProjectUpdate(
            state.project.copy(clips = merged, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        _uiState.update {
            it.copy(
                selectedClipId = replacementClips.firstOrNull()?.id,
                showProCreatorSuite = false,
                destination = StudioDestination.EDITOR
            )
        }
        showMessage("Jump-Cut removed silences into ${replacementClips.size} tight speech clips!")
    }

    fun insertAiBitmapToTimeline(bitmap: Bitmap, label: String) {
        viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
            val outDir = java.io.File(appContext.filesDir, "ai_pro_visuals").apply { mkdirs() }
            val safeName = label.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24)
            val outFile = java.io.File(outDir, "${safeName}_${System.currentTimeMillis()}.png")
            java.io.FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            val uri = Uri.fromFile(outFile)
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(showProCreatorSuite = false, destination = StudioDestination.EDITOR)
                }
                if (_uiState.value.project.clips.isNotEmpty() && label.contains("Sticker", ignoreCase = true)) {
                    importOverlayMediaUris(listOf(uri))
                    showMessage("Added $label as overlay on timeline!")
                } else {
                    importMediaUris(listOf(uri))
                    showMessage("Added $label to timeline!")
                }
            }
        }
    }

    fun insertCloudStockAssetToTimeline(localFile: File, title: String, asOverlay: Boolean) {
        if (!localFile.exists()) {
            showMessage("Downloaded stock file missing.")
            return
        }
        val uri = Uri.fromFile(localFile)
        _uiState.update {
            it.copy(showProCreatorSuite = false, destination = StudioDestination.EDITOR)
        }
        if (asOverlay && _uiState.value.project.clips.isNotEmpty()) {
            importOverlayMediaUris(listOf(uri))
            showMessage("Added stock '$title' as PiP Overlay!")
        } else {
            importMediaUris(listOf(uri))
            showMessage("Added stock '$title' to Timeline!")
        }
    }

    fun attachSynthesizedSfxWav(wavUriString: String, title: String) {
        val startOffset = _playheadMsFlow.value.coerceAtLeast(0L)
        attachAudioTrack(title = "AI SFX: $title", uriString = wavUriString)
        updateAudioStartOffset(startOffset, fromSlider = false)
        _uiState.update { it.copy(showProCreatorSuite = false, destination = StudioDestination.EDITOR) }
        showMessage("Added AI SFX '$title' at ${startOffset / 1000f}s!")
    }

    fun applyDubbedVoiceScript(
        script: String,
        languageLabel: String,
        cloneProfile: com.example.audio.VoiceCloneProfile? = null,
        lipSync: com.example.audio.LipCadenceSyncResult? = null
    ) {
        val cleanScript = script.trim()
        if (cleanScript.isBlank()) {
            showMessage("Generate a dubbed script first.")
            return
        }
        val state = _uiState.value
        val selected = state.selectedClip
        if (cloneProfile != null && selected != null) {
            val mappedVoicePreset = when {
                selected.voiceFx.voiceEffect != VoiceEffectPreset.ORIGINAL -> selected.voiceFx.voiceEffect
                cloneProfile.pitchFactor < 0.86f -> VoiceEffectPreset.DEEP_BASS
                cloneProfile.pitchFactor > 1.22f -> VoiceEffectPreset.CHIPMUNK
                else -> selected.voiceFx.voiceEffect
            }
            updateSelectedClipVoiceFx(
                selected.voiceFx.copy(
                    voiceEffect = mappedVoicePreset,
                    formantShift = cloneProfile.formantBias
                )
            )
        }
        _uiState.update {
            it.copy(showProCreatorSuite = false, destination = StudioDestination.EDITOR)
        }
        val targetOffset = lipSync?.startOffsetMs ?: _playheadMsFlow.value
        viewModelScope.launch(safeCoroutineHandler) {
            _uiState.update { it.copy(isSynthesizingTts = true) }
            val wavFile = com.example.media.TextToSpeechSynthesizer.synthesizeToWav(
                context = appContext,
                text = cleanScript,
                voiceStyle = TtsVoiceStyle.NARRATOR
            )
            _uiState.update { it.copy(isSynthesizingTts = false) }
            if (wavFile != null) {
                attachAudioTrack(
                    title = if (cloneProfile != null) "AI Clone Dub ($languageLabel)" else "AI Dub ($languageLabel)",
                    uriString = Uri.fromFile(wavFile).toString()
                )
                updateAudioStartOffset(targetOffset, fromSlider = false)
            }
            addAssistantReplyAsCaption("[$languageLabel Dub] ${cleanScript.take(86)}")
        }
    }

    fun batchApplyCurrentStyleToAllClips() {
        val state = _uiState.value
        val source = state.selectedClip ?: state.project.clips.firstOrNull()
        if (source == null || state.project.clips.size < 2) {
            showMessage("Add at least 2 clips to Batch Apply style.")
            return
        }
        recordHistory(actionLabel = "Batch Apply Style")
        val updatedClips = state.project.clips.map { clip ->
            if (clip.id == source.id) clip else clip.copy(
                filterPreset = source.filterPreset,
                filterIntensity = source.filterIntensity,
                colorGrading = source.colorGrading,
                qualityEnhance = source.qualityEnhance,
                proUltraEffects = clip.proUltraEffects.copy(
                    faceBeauty = source.proUltraEffects.faceBeauty,
                    particleVfx = source.proUltraEffects.particleVfx
                )
            )
        }
        applyProjectUpdate(
            state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage("Applied color, filter, beauty & VFX style to all ${updatedClips.size} clips!")
    }

    fun exportSelectedClipQrPayload(): String {
        val clip = _uiState.value.selectedClip ?: _uiState.value.project.clips.firstOrNull()
        val grading = clip?.colorGrading ?: ColorGradingConfig()
        val graph = clip?.proUltraEffects?.customGraph ?: com.example.model.CustomBezierGraph()
        val particle = clip?.proUltraEffects?.particleVfx ?: com.example.model.ParticleAndNodeVfxConfig()
        val beauty = clip?.proUltraEffects?.faceBeauty ?: com.example.model.FaceBeautyProConfig()
        val eq = clip?.proUltraEffects?.audioEqTenBand ?: com.example.model.AudioEqTenBandConfig()
        return org.json.JSONObject().apply {
            put("filterPreset", (clip?.filterPreset ?: ColorFilterPreset.ORIGINAL).name)
            put("filterIntensity", (clip?.filterIntensity ?: 0.75f).toDouble())
            put("brightness", grading.brightness.toDouble())
            put("contrast", grading.contrast.toDouble())
            put("saturation", grading.saturation.toDouble())
            put("temperature", grading.temperature.toDouble())
            put("tint", grading.tint.toDouble())
            put("sharpen", grading.sharpen.toDouble())
            put("vignette", grading.vignette.toDouble())
            put("graphP1X", graph.p1x.toDouble())
            put("graphP1Y", graph.p1y.toDouble())
            put("graphP2X", graph.p2x.toDouble())
            put("graphP2Y", graph.p2y.toDouble())
            put("particleType", particle.particleType.name)
            put("particleIntensity", particle.particleIntensity.toDouble())
            put("warpType", particle.warpType.name)
            put("warpStrength", particle.warpStrength.toDouble())
            put("skinSmooth", beauty.skinSmooth.toDouble())
            put("faceSlim", beauty.faceSlim.toDouble())
            put("eyeBrighten", beauty.eyeBrighten.toDouble())
            put("eqPreset", eq.presetName)
        }.toString()
    }

    fun importQrPreset(record: com.example.data.SharedPresetRecord) {
        val state = _uiState.value
        val target = state.selectedClip ?: state.project.clips.firstOrNull()
        if (target == null) {
            showMessage("Add a clip to the timeline to apply QR preset '${record.title}'.")
            return
        }
        runCatching {
            val json = org.json.JSONObject(record.presetPayload)
            val filter = ColorFilterPreset.entries.firstOrNull { it.name == json.optString("filterPreset") }
                ?: target.filterPreset
            val filterInt = json.optDouble("filterIntensity", target.filterIntensity.toDouble()).toFloat().coerceIn(0f, 1f)
            val grading = target.colorGrading.copy(
                brightness = json.optDouble("brightness", 0.0).toFloat(),
                contrast = json.optDouble("contrast", 0.0).toFloat(),
                saturation = json.optDouble("saturation", 0.0).toFloat(),
                temperature = json.optDouble("temperature", 0.0).toFloat(),
                tint = json.optDouble("tint", 0.0).toFloat(),
                sharpen = json.optDouble("sharpen", 0.0).toFloat(),
                vignette = json.optDouble("vignette", 0.0).toFloat()
            )
            val graph = com.example.model.CustomBezierGraph(
                p1x = json.optDouble("graphP1X", 0.25).toFloat().coerceIn(0.02f, 0.98f),
                p1y = json.optDouble("graphP1Y", 0.1).toFloat().coerceIn(-0.4f, 1.4f),
                p2x = json.optDouble("graphP2X", 0.25).toFloat().coerceIn(0.02f, 0.98f),
                p2y = json.optDouble("graphP2Y", 1.0).toFloat().coerceIn(-0.4f, 1.4f),
                presetName = record.title.take(18)
            )
            val pType = com.example.model.ParticleVfxType.entries.firstOrNull { it.name == json.optString("particleType") }
                ?: com.example.model.ParticleVfxType.NONE
            val wType = com.example.model.WarpVfxType.entries.firstOrNull { it.name == json.optString("warpType") }
                ?: com.example.model.WarpVfxType.NONE
            val particleCfg = target.proUltraEffects.particleVfx.copy(
                particleType = pType,
                particleIntensity = json.optDouble("particleIntensity", 0.65).toFloat(),
                warpType = wType,
                warpStrength = json.optDouble("warpStrength", 0.5).toFloat()
            )
            val beautyCfg = target.proUltraEffects.faceBeauty.copy(
                skinSmooth = json.optDouble("skinSmooth", target.proUltraEffects.faceBeauty.skinSmooth.toDouble()).toFloat().coerceIn(0f, 1f),
                faceSlim = json.optDouble("faceSlim", target.proUltraEffects.faceBeauty.faceSlim.toDouble()).toFloat().coerceIn(0f, 1f),
                eyeBrighten = json.optDouble("eyeBrighten", target.proUltraEffects.faceBeauty.eyeBrighten.toDouble()).toFloat().coerceIn(0f, 1f)
            )
            val eqName = json.optString("eqPreset", "")
            val eqBands = com.example.model.AudioEqTenBandConfig.PRESETS[eqName]
            val eqCfg = if (eqBands != null) {
                target.proUltraEffects.audioEqTenBand.copy(
                    enabled = eqName != "Flat",
                    presetName = eqName,
                    bandsDb = eqBands
                )
            } else target.proUltraEffects.audioEqTenBand
            recordHistory(actionLabel = "Import QR Preset")
            val updatedClips = state.project.clips.map { clip ->
                if (clip.id == target.id) {
                    clip.copy(
                        filterPreset = filter,
                        filterIntensity = filterInt,
                        colorGrading = grading,
                        proUltraEffects = clip.proUltraEffects.copy(
                            customGraph = graph,
                            particleVfx = particleCfg,
                            faceBeauty = beautyCfg,
                            audioEqTenBand = eqCfg
                        )
                    )
                } else clip
            }
            applyProjectUpdate(
                state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
                rebuildPlayer = true
            )
            showMessage("Applied QR Preset '${record.title}' (CEQR:${record.id})!")
        }.onFailure {
            showMessage("Could not parse QR preset: ${it.localizedMessage ?: "Invalid payload"}")
        }
    }

    fun setSocialSafeZone(platform: SocialSafeZonePlatform) {
        preferencesStore.saveDefaultSafeZoneId(platform.id)
        updateAssistants3D { it.copy(socialSafeZone = platform) }
    }

    fun cycleSocialSafeZone() {
        val all = SocialSafeZonePlatform.entries
        val cur = _uiState.value.assistants3D.socialSafeZone
        val next = all[(all.indexOf(cur) + 1) % all.size]
        setSocialSafeZone(next)
        val msg = if (next == SocialSafeZonePlatform.NONE) {
            "Safe-Zone guides hidden"
        } else {
            "${next.label} Safe-Zone active"
        }
        showMessage(msg)
    }

    fun togglePinnedTool(tool: EditorTool) {
        val cur = _uiState.value.pinnedToolIds
        val id = tool.name
        val updated = if (cur.contains(id)) {
            cur.filterNot { it == id }
        } else {
            if (cur.size >= LocalPreferencesStore.MAX_PINNED_TOOLS) {
                showMessage("Max ${LocalPreferencesStore.MAX_PINNED_TOOLS} favorite tools pinned. Unpin one first.")
                return
            }
            listOf(id) + cur
        }
        preferencesStore.savePinnedToolIds(updated)
        _uiState.update { it.copy(pinnedToolIds = updated) }
        showMessage(if (updated.contains(id)) "Pinned ${tool.label} to Favorites" else "Unpinned ${tool.label}")
    }

    private fun recordRecentToolUse(tool: EditorTool) {
        val id = tool.name
        val updated = (listOf(id) + _uiState.value.recentToolIds.filterNot { it == id })
            .take(LocalPreferencesStore.MAX_RECENT_TOOLS)
        if (updated == _uiState.value.recentToolIds) return
        preferencesStore.saveRecentToolIds(updated)
        _uiState.update { it.copy(recentToolIds = updated) }
    }

    fun applyBeatReactiveToAllClips(config: com.example.model.BeatReactiveVfxConfig) {
        val state = _uiState.value
        if (state.project.clips.isEmpty()) return
        recordHistory(actionLabel = "Beat-Reactive FX (All Clips)", category = EditOperationCategory.EFFECT)
        val updatedClips = state.project.clips.map { clip ->
            clip.copy(proUltraEffects = clip.proUltraEffects.copy(beatReactive = config))
        }
        applyProjectUpdate(
            state.project.copy(clips = updatedClips, updatedAtMs = System.currentTimeMillis()),
            rebuildPlayer = true
        )
        showMessage("Applied ${config.mode.label} across all ${updatedClips.size} clips!")
    }

    fun addBehindSubjectTitlePreset(
        titleText: String = "UNSTOPPABLE",
        aePreset: AeTextPreset = AeTextPreset.NEON_SABER
    ) {
        val state = _uiState.value
        val project = state.project
        val targetClip = state.selectedClip ?: project.clips.firstOrNull()
        if (targetClip == null) {
            showMessage("Add a video or photo clip first to place a behind-subject title.")
            return
        }
        val cleanText = titleText.trim().ifBlank { "UNSTOPPABLE" }.uppercase().take(28)
        recordHistory(actionLabel = "Add Text Behind Subject", category = EditOperationCategory.EFFECT)

        val needsMatte = targetClip.bgRemoval.mode == BgRemovalMode.NONE
        val nextBg = targetClip.bgRemoval.copy(
            mode = if (needsMatte) BgRemovalMode.AUTO_REMOVAL else targetClip.bgRemoval.mode,
            placeTextBehindSubject = true
        )
        val updatedClips = project.clips.map { clip ->
            if (clip.id == targetClip.id) clip.copy(bgRemoval = nextBg) else clip
        }

        val clipRange = AudioVolumeEnvelope.clipTimelineRangeMs(project, targetClip.id)
        val clipStartMs = clipRange?.first ?: _playheadMsFlow.value.coerceAtLeast(0L)
        val overlayDurMs = targetClip.editedDurationMs.coerceIn(1_200L, 6_000L)

        val behindOverlay = TextOverlayItem(
            projectId = project.id,
            orderIndex = project.textOverlays.size,
            text = cleanText,
            font = TextTitleFont.BEBAS_NEUE,
            fontSizeSp = 74f,
            fontWeight = 900,
            textColorHex = aePreset.rampStartHex,
            useGradient = true,
            gradientEndColorHex = aePreset.rampEndHex,
            aeGradientMidColorHex = aePreset.rampMidHex,
            outlineColorHex = aePreset.strokeColorHex,
            outlineWidthDp = aePreset.strokeWidthDp.coerceAtLeast(2.2f),
            glowColorHex = aePreset.glowColorHex,
            glowIntensity = aePreset.glowIntensity.coerceAtLeast(0.75f),
            aeExtrusionDepth = aePreset.extrusionDepth,
            aeExtrusionColorHex = aePreset.extrusionColorHex,
            aePreset = aePreset,
            aeAnimator = AeKineticAnimator.BOUNCE_POP,
            zDepthLayer = TextDepthLayer.BEHIND_SUBJECT,
            positionX = 0f,
            positionY = -0.14f,
            startTimeMs = clipStartMs,
            durationMs = overlayDurMs,
            entryAnimation = TextAnimationPreset.POP_SCALE
        )

        val updatedProject = project.copy(
            clips = updatedClips,
            textOverlays = project.textOverlays + behindOverlay,
            updatedAtMs = System.currentTimeMillis()
        )
        _uiState.update { it.copy(selectedTextOverlayId = behindOverlay.id) }
        applyProjectUpdate(updatedProject, rebuildPlayer = true)

        if (AiSubjectMatteService.getCachedMask(targetClip.id) == null) {
            val sampleTimeMs = if (targetClip.isImage) 0L else {
                (targetClip.trimStartMs + targetClip.editedDurationMs / 2L).coerceAtLeast(0L)
            }
            viewModelScope.launch(safeCoroutineHandler) {
                val mask = AiSubjectMatteService.generateMaskForClip(
                    context = appContext,
                    clipId = targetClip.id,
                    uriString = targetClip.uriString,
                    isImage = targetClip.isImage,
                    sampleTimeMs = sampleTimeMs,
                    trimStartMs = targetClip.trimStartMs,
                    trimEndMs = targetClip.trimEndMs
                )
                if (mask != null) {
                    scheduleCompositionRebuild(_uiState.value.project, _playheadMsFlow.value)
                }
            }
        }
        showMessage("Placed 3D text \"$cleanText\" behind cutout subject!")
    }

    fun runAiAutoDirector(prompt: String, allowOnline: Boolean) {
        val state = _uiState.value
        if (state.project.clips.isEmpty()) {
            showMessage("Add at least 1 clip first so the AI Director can build your timeline.")
            return
        }
        if (state.isRunningAiDirector) return
        _uiState.update { it.copy(isRunningAiDirector = true) }
        viewModelScope.launch(safeCoroutineHandler) {
            try {
                val clipNames = _uiState.value.project.clips.map { it.displayName }
                val blueprint = com.example.ai.AiAutoDirectorEngine.generateBlueprint(
                    userPrompt = prompt,
                    clipNames = clipNames,
                    allowOnline = allowOnline
                )
                applyDirectorBlueprint(blueprint)
            } finally {
                _uiState.update { it.copy(isRunningAiDirector = false) }
            }
        }
    }

    fun applyDirectorBlueprint(blueprint: com.example.ai.AiDirectorBlueprint) {
        val state = _uiState.value
        val project = state.project
        if (project.clips.isEmpty()) {
            showMessage("Add clips to timeline before applying AI Director blueprint.")
            return
        }
        recordHistory(actionLabel = "AI Director: ${blueprint.title}", category = EditOperationCategory.EFFECT)

        val wantsCutout = blueprint.enableColorPop || blueprint.enableSubjectAura || blueprint.behindSubjectTitle.isNotBlank()
        val updatedClips = project.clips.mapIndexed { idx, clip ->
            val slotMs = blueprint.slotDurationsMs.getOrNull(idx)
                ?: blueprint.slotDurationsMs.firstOrNull()
                ?: 2000L
            val nextEnd = if (clip.isImage) {
                (clip.trimStartMs + slotMs).coerceIn(1000L, 12_000L)
            } else {
                val safeMax = clip.sourceDurationMs.coerceAtLeast(clip.trimStartMs + 900L)
                (clip.trimStartMs + slotMs).coerceIn(clip.trimStartMs + 900L, safeMax)
            }
            val nextGrade = clip.colorGrading.copy(
                lutPreset = blueprint.lutPreset,
                lutIntensity = 0.80f,
                contrast = (clip.colorGrading.contrast + 0.10f).coerceIn(-1f, 1f)
            )
            val nextBeatCfg = com.example.model.BeatReactiveVfxConfig(
                mode = blueprint.beatReactiveMode,
                sensitivity = blueprint.beatSensitivity,
                threshold = 0.45f,
                accentColorHex = blueprint.beatAccentColorHex,
                beatFlashAmount = blueprint.beatFlashAmount
            )
            val nextBg = if (wantsCutout) {
                clip.bgRemoval.copy(
                    mode = if (clip.bgRemoval.mode == BgRemovalMode.NONE) BgRemovalMode.AUTO_REMOVAL else clip.bgRemoval.mode,
                    placeTextBehindSubject = blueprint.behindSubjectTitle.isNotBlank(),
                    subjectOutlineWidth = if (blueprint.enableSubjectAura) 0.58f else clip.bgRemoval.subjectOutlineWidth,
                    subjectOutlineColorHex = blueprint.subjectOutlineColorHex,
                    subjectOutlinePulse = blueprint.enableSubjectAura && blueprint.beatReactiveMode != com.example.model.BeatReactiveMode.NONE,
                    bgDesaturate = if (blueprint.enableColorPop) 0.92f else 0f,
                    bgDim = blueprint.bgDim
                )
            } else clip.bgRemoval

            clip.copy(
                trimEndMs = nextEnd,
                speedCurve = SpeedCurveConfig(
                    preset = blueprint.speedCurvePreset,
                    points = blueprint.speedCurvePreset.points
                ),
                colorGrading = nextGrade,
                transitionOut = if (idx < project.clips.lastIndex) {
                    TransitionConfig(preset = blueprint.transitionPreset, durationMs = 450L, easing = TransitionEasing.PUNCH)
                } else {
                    clip.transitionOut
                },
                bgRemoval = nextBg,
                proUltraEffects = clip.proUltraEffects.copy(beatReactive = nextBeatCfg)
            )
        }

        val addedOverlays = mutableListOf<TextOverlayItem>()
        val totalNewDur = updatedClips.sumOf { it.editedDurationMs }.coerceAtLeast(1500L)
        if (blueprint.behindSubjectTitle.isNotBlank()) {
            val auraHex = blueprint.subjectOutlineColorHex
            addedOverlays += TextOverlayItem(
                projectId = project.id,
                orderIndex = project.textOverlays.size,
                text = blueprint.behindSubjectTitle,
                font = TextTitleFont.BEBAS_NEUE,
                fontSizeSp = 74f,
                fontWeight = 900,
                textColorHex = auraHex,
                useGradient = true,
                gradientEndColorHex = 0xFFFFFFFFL,
                aeGradientMidColorHex = auraHex,
                outlineColorHex = 0xFFFFFFFFL,
                outlineWidthDp = 2.4f,
                glowColorHex = auraHex,
                glowIntensity = 0.90f,
                aePreset = AeTextPreset.NEON_SABER,
                aeAnimator = AeKineticAnimator.BOUNCE_POP,
                zDepthLayer = TextDepthLayer.BEHIND_SUBJECT,
                positionX = 0f,
                positionY = -0.14f,
                startTimeMs = 0L,
                durationMs = totalNewDur.coerceAtMost(6000L),
                entryAnimation = TextAnimationPreset.POP_SCALE
            )
        }
        if (blueprint.hookCaption.isNotBlank()) {
            addedOverlays += TextOverlayItem(
                projectId = project.id,
                orderIndex = project.textOverlays.size + addedOverlays.size,
                text = blueprint.hookCaption,
                font = TextTitleFont.MONTSERRAT,
                fontSizeSp = 34f,
                textColorHex = 0xFFFFFFFFL,
                backgroundColorHex = 0xCC090D16L,
                backgroundOpacity = 0.88f,
                positionX = 0f,
                positionY = 0.64f,
                startTimeMs = 150L,
                durationMs = (totalNewDur - 200L).coerceIn(1000L, 4200L),
                entryAnimation = TextAnimationPreset.POP_SCALE
            )
        }

        val libraryMatch = state.audioLibrary.firstOrNull { it.id == blueprint.bgmTrackId }
        val updatedProject = project.copy(
            title = blueprint.title.ifBlank { project.title },
            aspectRatio = blueprint.aspectRatio,
            clips = updatedClips,
            textOverlays = project.textOverlays + addedOverlays,
            audioVolume = blueprint.bgmVolume,
            updatedAtMs = System.currentTimeMillis()
        )
        _uiState.update {
            it.copy(
                lastDirectorBlueprintSummary = "${blueprint.engineSourceLabel}: ${blueprint.vibeSummary}"
            )
        }
        applyProjectUpdate(updatedProject, rebuildPlayer = true)

        if (libraryMatch != null) {
            viewModelScope.launch(safeCoroutineHandler) {
                val readyTrack = OfflineAudioSynthesizer.ensureTrackFileReady(appContext, libraryMatch)
                val latestProj = _uiState.value.project
                val withAudio = latestProj.copy(
                    audioTrackTitle = readyTrack.title,
                    audioTrackUriString = readyTrack.uriString,
                    audioStartOffsetMs = 0L,
                    audioLooping = true,
                    updatedAtMs = System.currentTimeMillis()
                )
                applyProjectUpdate(withAudio, rebuildPlayer = true)
                extractBgmWaveformAsync(withAudio.id, readyTrack.uriString)
            }
        }
        if (wantsCutout) {
            viewModelScope.launch(safeCoroutineHandler) {
                updatedClips.forEach { clip ->
                    if (AiSubjectMatteService.getCachedMask(clip.id) == null) {
                        val sampleMs = if (clip.isImage) 0L else {
                            (clip.trimStartMs + clip.editedDurationMs / 2L).coerceAtLeast(0L)
                        }
                        AiSubjectMatteService.generateMaskForClip(
                            context = appContext,
                            clipId = clip.id,
                            uriString = clip.uriString,
                            isImage = clip.isImage,
                            sampleTimeMs = sampleMs,
                            trimStartMs = clip.trimStartMs,
                            trimEndMs = clip.trimEndMs
                        )
                    }
                }
                scheduleCompositionRebuild(_uiState.value.project, _playheadMsFlow.value)
            }
        }
        showMessage("${blueprint.engineSourceLabel}: Applied '${blueprint.title}'!")
    }

    private fun queryDisplayNameFromUri(uri: Uri): String? = runCatching {
        appContext.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    override fun onCleared() {
        super.onCleared()
        voiceoverRecorder.stopAndDiscard()
        firstFrameWatchdogJob?.cancel()
        playheadPollingJob?.cancel()
        stabilizationJob?.cancel()
        saveDebounceJob?.cancel()
        resumeStateDebounceJob?.cancel()
        compositionRebuildJob?.cancel()
        projectsObserverJob?.cancel()
        brandKitObserverJob?.cancel()
        trendingObserverJob?.cancel()
        authBrandKitListener?.let { listener ->
            runCatching { safeFirebaseAuthOrNull()?.removeAuthStateListener(listener) }
        }
        authBrandKitListener = null
        authTrendingListener?.let { listener ->
            runCatching { safeFirebaseAuthOrNull()?.removeAuthStateListener(listener) }
        }
        authTrendingListener = null
        exportManager.release()
        runCatching { _compositionPlayer?.release() }
        _compositionPlayer = null
        runCatching { _fallbackExoPlayer?.release() }
        _fallbackExoPlayer = null
        runCatching { audioPreviewPlayer?.release() }
        audioPreviewPlayer = null
        LiveTransform3DStore.clear()
        com.example.media.ProPerformanceEngine.trimForMemoryPressure(aggressive = true)
    }

    class Factory(
        private val application: Application
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val ctx = application.applicationContext
            val db = runCatching { RaistarDatabase.getInstance(ctx) }
                .recoverCatching { RaistarDatabase.resetDatabase(ctx) }
                .getOrElse { RaistarDatabase.createInMemory(ctx) }
            val repo = ProjectRepository(db.projectDao())
            val prefs = LocalPreferencesStore(ctx)
            return EditorViewModel(
                application = application,
                repository = repo,
                preferencesStore = prefs
            ) as T
        }
    }
}
