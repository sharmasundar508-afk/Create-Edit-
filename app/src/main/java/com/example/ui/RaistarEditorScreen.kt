package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.example.model.AudioAutomationTarget
import com.example.model.EditorTool
import com.example.model.StarterProjectTemplate
import com.example.model.vault.EditingMaterialAction
import com.example.ui.components.ActiveToolInspectorPanel
import com.example.ui.components.AiStudioScreen
import com.example.ui.components.AiStudioTab
import com.example.ui.components.AiSuperAssistantSheet
import com.example.ui.components.CacheManagerDialog
import com.example.ui.components.CapCutHomeScreen
import com.example.ui.components.CoverEditorDialog
import com.example.ui.components.CreateTitleSlateDialog
import com.example.ui.components.EditHistoryBottomSheet
import com.example.ui.components.EditingMaterialsSheet
import com.example.ui.components.ExportBottomSheet
import com.example.ui.components.ImageToVideoBottomSheet
import com.example.ui.components.ProjectsLibraryBottomSheet
import com.example.ui.components.StarterTemplatesBottomSheet
import com.example.ui.components.TechieRaiSplashOverlay
import com.example.ui.components.TemplatePreviewModal
import com.example.ui.components.TimelineWorkspace
import com.example.ui.components.ToolsBar
import com.example.ui.components.TopStudioBar
import com.example.ui.components.VideoPreviewStage
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.example.media.AudioVolumeEnvelope
import com.example.media.SpeechCaptionController
import com.example.model.Transform3DConfig
import com.example.ui.camera.TeleprompterCameraScreen
import com.example.ui.components.AdjustmentLayerInspectorPanel
import com.example.ui.components.AutoReframeInspectorPanel
import com.example.ui.components.CloudBackupAndTemplatesSheet
import com.example.ui.components.CompoundClipInspectorPanel
import com.example.ui.components.ObjectTrackingInspectorPanel
import com.example.ui.components.Transform3DInspectorPanel
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EditorDarkBg
import com.example.ui.theme.EditorDarkSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.voice.VoiceStudioScreen

@UnstableApi
@Composable
fun RaistarEditorScreen(
    viewModel: EditorViewModel,
    onlineNetworkState: com.example.network.OnlineNetworkState = com.example.network.OnlineNetworkState(),
    isSignedIn: Boolean = false,
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showSplash by rememberSaveable { mutableStateOf(false) }
    var previewingTemplate by remember { mutableStateOf<StarterProjectTemplate?>(null) }
    var showMaterialsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissStatusMessage()
        }
    }

    LaunchedEffect(uiState.activeTool) {
        if (uiState.activeTool == EditorTool.RECORD_VOICEOVER) {
            viewModel.refreshHeadsetMonitorStatus()
        }
    }

    val screenRecState by com.example.media.ScreenRecorderEngine.state.collectAsStateWithLifecycle()
    LaunchedEffect(screenRecState.lastRecordedUriString) {
        val finished = com.example.media.ScreenRecorderEngine.consumeLastRecording()
        if (finished != null) {
            viewModel.importScreenRecording(finished.first, finished.second)
        }
    }
    LaunchedEffect(screenRecState.errorMessage) {
        screenRecState.errorMessage?.let { err ->
            viewModel.showMessage(err)
        }
    }

    // Play-Policy compliant zero-permission Android Photo Picker
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10),
        onResult = { uris -> if (uris.isNotEmpty()) viewModel.importMediaUris(uris) }
    )

    // Play-Policy compliant zero-permission SAF audio picker
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importCustomAudio(uri) }
    )

    // Play-Policy compliant zero-permission Android Photo Picker for PiP Overlays
    val overlayMediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
        onResult = { uris -> if (uris.isNotEmpty()) viewModel.importOverlayMediaUris(uris) }
    )

    // Play-Policy compliant zero-permission Android Photo Picker for custom PNG/WebP/GIF Stickers
    val customStickerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) viewModel.importCustomStickerUri(uri) }
    )

    // Play-Policy compliant zero-permission SAF picker for custom .cube 3D LUT files
    val cubeLutPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importCubeLutUri(uri) }
    )

    // Play-Policy compliant zero-permission Android Photo Picker for Replace Clip
    val replaceClipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) viewModel.replaceSelectedClipMedia(uri) }
    )

    // Runtime RECORD_AUDIO permission request for in-editor Voiceover recording & Room Noise Learning
    val context = LocalContext.current
    var pendingVoiceoverMicAction by remember { mutableStateOf("record") }
    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                if (pendingVoiceoverMicAction == "learn_noise") {
                    viewModel.learnVoiceoverRoomNoise()
                } else {
                    viewModel.startVoiceoverRecording()
                }
            } else {
                viewModel.onVoiceoverPermissionDenied()
            }
        }
    )

    val launchMediaPicker = remember(mediaPickerLauncher) {
        { runCatching { mediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }; Unit }
    }
    val launchReplaceClipPicker = remember(replaceClipPickerLauncher) {
        { runCatching { replaceClipPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }; Unit }
    }
    val requestVoiceoverRecord = remember(context, recordAudioPermissionLauncher) {
        {
            pendingVoiceoverMicAction = "record"
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                viewModel.startVoiceoverRecording()
            } else {
                runCatching { recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            }
            Unit
        }
    }
    val requestVoiceoverLearnNoise = remember(context, recordAudioPermissionLauncher) {
        {
            pendingVoiceoverMicAction = "learn_noise"
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                viewModel.learnVoiceoverRoomNoise()
            } else {
                runCatching { recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            }
            Unit
        }
    }
    val launchOverlayMediaPicker = remember(overlayMediaPickerLauncher) {
        { runCatching { overlayMediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }; Unit }
    }
    val launchCustomStickerPicker = remember(customStickerPickerLauncher) {
        { runCatching { customStickerPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }; Unit }
    }
    val launchCubeLutPicker = remember(cubeLutPickerLauncher) {
        { runCatching { cubeLutPickerLauncher.launch(arrayOf("*/*")) }; Unit }
    }
    val launchAudioPicker = remember(audioPickerLauncher) {
        { runCatching { audioPickerLauncher.launch(arrayOf("audio/*")) }; Unit }
    }

    // Pro Expansion zero-permission SAF pickers (.ttf/.otf fonts, .srt subtitles, animated .gif stickers, extra audio stems)
    val customFontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importCustomFontFromUri(uri) }
    )
    val srtPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importSrtFromUri(uri) }
    )
    val gifStickerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importAnimatedGifSticker(uri) }
    )
    val extraAudioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.addExtraAudioTrackFromUri(uri) }
    )
    val projectZipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importProjectBundleUri(uri) }
    )
    val fcpxmlCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/xml"),
        onResult = { uri -> if (uri != null) viewModel.exportFcpxmlToUri(uri) }
    )
    val screenCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { res ->
            val data = res.data
            if (res.resultCode == Activity.RESULT_OK && data != null) {
                com.example.media.ScreenRecorderEngine.startRecording(
                    context = context,
                    resultCode = res.resultCode,
                    resultData = data,
                    recordMic = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                )
            } else {
                viewModel.showMessage("Screen recording cancelled.")
            }
        }
    )
    val launchScreenRecorder = remember(context, screenCaptureLauncher) {
        {
            val mgr = context.getSystemService(android.content.Context.MEDIA_PROJECTION_SERVICE)
                as? android.media.projection.MediaProjectionManager
            if (mgr != null) {
                runCatching { screenCaptureLauncher.launch(mgr.createScreenCaptureIntent()) }
                    .onFailure { viewModel.showMessage("Screen recorder unavailable on this device.") }
            } else {
                viewModel.showMessage("Screen recorder unavailable on this device.")
            }
            Unit
        }
    }

    val speechController = remember(context) {
        SpeechCaptionController(
            context = context,
            onPartialResult = { partial ->
                viewModel.setSpeechListeningState(isListening = true, partialText = partial)
            },
            onFinalResult = { spoken, startMs, elapsedMs ->
                viewModel.setSpeechListeningState(isListening = false, partialText = "")
                viewModel.addSpeechRecognizedCaption(
                    recognizedText = spoken,
                    startMsOverride = startMs,
                    spokenDurationMs = elapsedMs
                )
            },
            onStateChanged = { listening, msg ->
                viewModel.setSpeechListeningState(isListening = listening, partialText = if (listening) "" else "")
                if (!msg.isNullOrBlank() && !listening) {
                    viewModel.showMessage(msg)
                }
            }
        )
    }
    DisposableEffect(speechController) {
        onDispose { speechController.stopListening() }
    }

    val speechAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                speechController.startListening(
                    language = viewModel.uiState.value.speechLanguage,
                    playheadMs = viewModel.playheadMsFlow.value
                )
            } else {
                viewModel.showMessage("Microphone permission is needed for live Speech-to-Text captions")
            }
        }
    )

    val onToggleSpeechRecognition = remember(context, speechController, speechAudioPermissionLauncher) {
        {
            if (viewModel.uiState.value.isSpeechListening) {
                speechController.stopListening()
                viewModel.setSpeechListeningState(false, "")
            } else {
                val hasPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    speechController.startListening(
                        language = viewModel.uiState.value.speechLanguage,
                        playheadMs = viewModel.playheadMsFlow.value
                    )
                } else {
                    runCatching { speechAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                }
            }
            Unit
        }
    }

    val launchCustomFontPicker = remember(customFontPickerLauncher) {
        { runCatching { customFontPickerLauncher.launch(arrayOf("*/*")) }; Unit }
    }
    val launchSrtPicker = remember(srtPickerLauncher) {
        { runCatching { srtPickerLauncher.launch(arrayOf("*/*")) }; Unit }
    }
    val launchGifStickerPicker = remember(gifStickerPickerLauncher) {
        { runCatching { gifStickerPickerLauncher.launch(arrayOf("image/gif", "image/*")) }; Unit }
    }
    val launchExtraAudioPicker = remember(extraAudioPickerLauncher) {
        { runCatching { extraAudioPickerLauncher.launch(arrayOf("audio/*")) }; Unit }
    }

    var pendingExportConfig by remember { mutableStateOf<com.example.model.ExportConfig?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {
            pendingExportConfig?.let { cfg ->
                pendingExportConfig = null
                viewModel.startExport(cfg)
            }
        }
    )
    val onStartExportWithNotificationCheck: (com.example.model.ExportConfig) -> Unit = { cfg ->
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingExportConfig = cfg
            runCatching { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                .onFailure { viewModel.startExport(cfg) }
        } else {
            viewModel.startExport(cfg)
        }
    }

    // Handle Android Back cleanly across Voice Studio, AI modals, editor overlays, active tool panel, and Home Hub
    BackHandler(
        enabled = uiState.showProCreatorSuite ||
            uiState.showAiStudio ||
            uiState.showImageToVideoSheet ||
            uiState.showAiAssistant ||
            uiState.showCacheManager ||
            uiState.showCoverEditorDialog ||
            uiState.showSettingsDialog ||
            uiState.showStockMediaDialog ||
            uiState.showOnboardingDialog ||
            uiState.destination == StudioDestination.VOICE_STUDIO ||
            uiState.destination == StudioDestination.EDITOR ||
            uiState.isChromaEyedropperActive ||
            uiState.showHistorySheet ||
            uiState.isFullscreenPreview ||
            uiState.activeTool != null
    ) {
        when {
            uiState.showProCreatorSuite -> viewModel.setShowProCreatorSuite(false)
            uiState.showOnboardingDialog -> viewModel.setShowOnboardingDialog(false)
            uiState.showSettingsDialog -> viewModel.setShowSettingsDialog(false)
            uiState.showStockMediaDialog -> viewModel.setShowStockMediaDialog(false)
            uiState.showImageToVideoSheet -> viewModel.setShowImageToVideoSheet(false)
            uiState.showAiStudio -> viewModel.setShowAiStudio(false)
            uiState.showAiAssistant -> viewModel.setShowAiAssistant(false)
            uiState.showCacheManager -> viewModel.setShowCacheManager(false)
            uiState.showCoverEditorDialog -> viewModel.setShowCoverEditorDialog(false)
            uiState.destination == StudioDestination.VOICE_STUDIO -> viewModel.closeVoiceStudio()
            uiState.isChromaEyedropperActive -> viewModel.toggleChromaEyedropper(false)
            uiState.showHistorySheet -> viewModel.setShowHistorySheet(false)
            uiState.isFullscreenPreview -> viewModel.toggleFullscreenPreview()
            uiState.activeTool != null -> viewModel.selectTool(null)
            uiState.destination == StudioDestination.EDITOR -> viewModel.openHomeHub()
        }
    }

    // Context-aware system bar icons: light Home Hub (dark icons), pure-black CapCut Editor (light icons)
    val isLightSurface = uiState.destination == StudioDestination.HOME_HUB
    val rootContainerColor = if (isLightSurface) StudioObsidian else EditorDarkBg
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            runCatching {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = isLightSurface
                insetsController.isAppearanceLightNavigationBars = isLightSurface
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = rootContainerColor,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ElectricBlue,
                    contentColor = Color.White,
                    actionColor = CyanLaser
                )
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(rootContainerColor)
                .padding(bottom = innerPadding.calculateBottomPadding().coerceAtLeast(0.dp) * 0f)
        ) {
            val isWideScreen = maxWidth >= 720.dp && !uiState.isFullscreenPreview

            when {
                uiState.destination == StudioDestination.VOICE_STUDIO -> {
                    VoiceStudioScreen(
                        onBack = viewModel::closeVoiceStudio,
                        onSendAudioToVideoEditor = { uriString, title ->
                            viewModel.attachRenderedVoiceFromStudio(uriString, title)
                        }
                    )
                }

                uiState.destination == StudioDestination.HOME_HUB -> {
                    CapCutHomeScreen(
                        savedProjects = savedProjects,
                        isProjectsLoading = uiState.isProjectsLoading,
                        isLoadingTemplate = uiState.isLoadingTemplate,
                        defaultExportConfig = uiState.defaultExportConfig,
                        searchQuery = uiState.projectSearchQuery,
                        onSearchQueryChange = viewModel::setProjectSearchQuery,
                        onNewProjectPickMedia = {
                            viewModel.openEditorWithNewProject()
                            launchMediaPicker()
                        },
                        onQuickToolClick = { quickTool ->
                            viewModel.openEditorWithNewProject(initialTool = quickTool)
                        },
                        onSelectTemplate = { tpl -> previewingTemplate = tpl },
                        onBrowseAllTemplates = { viewModel.setShowTemplatesSheet(true) },
                        onOpenProject = viewModel::openEditorWithProject,
                        onDuplicateProject = viewModel::duplicateProject,
                        onDeleteProject = viewModel::deleteSavedProject,
                        onOpenCloudSync = { viewModel.setShowCloudSyncSheet(true, initialTab = 0) },
                        onOpenCommunityMarketplace = { viewModel.setShowCloudSyncSheet(true, initialTab = 1) },
                        onOpenAiStudio = { viewModel.setShowAiStudio(true) },
                        onOpenAiAssistant = { viewModel.setShowAiAssistant(true) },
                        onOpenCacheManager = { viewModel.setShowCacheManager(true) },
                        onOpenStockMedia = { viewModel.setShowStockMediaDialog(true) },
                        onOpenSettings = { viewModel.setShowSettingsDialog(true) },
                        onOpenProjectsSheet = { viewModel.setShowProjectsSheet(true) },
                        onOpenProCreatorSuite = { tab -> viewModel.setShowProCreatorSuite(true, tab) },
                        onSignOut = onSignOut,
                        isSignedIn = isSignedIn,
                        onlineNetworkState = onlineNetworkState,
                        deviceHardwareProfile = uiState.deviceHardwareProfile,
                        liveTrendingTemplates = uiState.liveTrendingTemplates,
                        isRefreshingTrending = uiState.isRefreshingTrendingTemplates,
                        liveTrendingError = uiState.liveTrendingError,
                        autoTrendingSyncEnabled = uiState.autoTrendingSyncEnabled,
                        lastTrendingSyncTimeMs = uiState.lastTrendingSyncTimeMs,
                        trendingTopicsBanner = uiState.trendingTopicsBanner,
                        onToggleAutoTrendingSync = viewModel::setAutoTrendingSyncEnabled,
                        onRefreshLiveTrending = viewModel::refreshLiveTrendingTemplates,
                        onStartScreenRecord = launchScreenRecorder,
                        onOpenImageToVideo = { viewModel.setShowImageToVideoSheet(true) }
                    )
                }

                uiState.isFullscreenPreview -> {
                    EditorPreviewPane(
                        uiState = uiState,
                        viewModel = viewModel,
                        savedProjectsCount = savedProjects.size,
                        isFullscreen = true,
                        onPickMedia = launchMediaPicker,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                isWideScreen -> {
                    WideStudioWorkspace(
                        uiState = uiState,
                        viewModel = viewModel,
                        savedProjectsCount = savedProjects.size,
                        onPickMedia = launchMediaPicker,
                        onReplaceClip = launchReplaceClipPicker,
                        onRequestVoiceoverRecord = requestVoiceoverRecord,
                        onRequestVoiceoverLearnNoise = requestVoiceoverLearnNoise,
                        onPickOverlayMedia = launchOverlayMediaPicker,
                        onPickCustomSticker = launchCustomStickerPicker,
                        onPickCubeLut = launchCubeLutPicker,
                        onPickAudio = launchAudioPicker,
                        onImportCustomFont = launchCustomFontPicker,
                        onImportSrt = launchSrtPicker,
                        onImportAnimatedGif = launchGifStickerPicker,
                        onAddExtraAudioTrack = launchExtraAudioPicker,
                        onToggleSpeechRecognition = onToggleSpeechRecognition,
                        onOpenMaterials = { showMaterialsSheet = true }
                    )
                }

                else -> {
                    MobileCapCutStudioWorkspace(
                        uiState = uiState,
                        viewModel = viewModel,
                        savedProjectsCount = savedProjects.size,
                        onPickMedia = launchMediaPicker,
                        onReplaceClip = launchReplaceClipPicker,
                        onRequestVoiceoverRecord = requestVoiceoverRecord,
                        onRequestVoiceoverLearnNoise = requestVoiceoverLearnNoise,
                        onPickOverlayMedia = launchOverlayMediaPicker,
                        onPickCustomSticker = launchCustomStickerPicker,
                        onPickCubeLut = launchCubeLutPicker,
                        onPickAudio = launchAudioPicker,
                        onImportCustomFont = launchCustomFontPicker,
                        onImportSrt = launchSrtPicker,
                        onImportAnimatedGif = launchGifStickerPicker,
                        onAddExtraAudioTrack = launchExtraAudioPicker,
                        onToggleSpeechRecognition = onToggleSpeechRecognition,
                        onOpenMaterials = { showMaterialsSheet = true }
                    )
                }
            }

            // Live Reverse Video Render Progress Banner
            if (uiState.isReversingClip) {
                val pct = uiState.reverseProgressPercent ?: 0
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(ElectricBlue)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Rendering Reversed Video & Audio... $pct%",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Floating Stop Pill when Screen Recording is active
            if (screenRecState.isRecording) {
                val sec = screenRecState.elapsedMs / 1000L
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 56.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFFDC2626))
                        .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "REC ${sec / 60}:${String.format(java.util.Locale.US, "%02d", sec % 60)}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    androidx.compose.material3.TextButton(
                        onClick = { com.example.media.ScreenRecorderEngine.stopRecording(context) },
                        modifier = Modifier
                    ) {
                        Text("STOP & IMPORT", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }

    if (uiState.showTeleprompterCamera) {
        TeleprompterCameraScreen(
            onClose = viewModel::closeTeleprompterCamera,
            onVideoRecorded = viewModel::onTeleprompterVideoRecorded
        )
    }

    if (uiState.showCloudSyncSheet) {
        CloudBackupAndTemplatesSheet(
            currentProject = uiState.project,
            initialTabIndex = uiState.cloudSyncInitialTab,
            onDismiss = { viewModel.setShowCloudSyncSheet(false) },
            onRestoreCloudProject = viewModel::restoreCloudProject,
            onImportSharedTemplate = viewModel::importSharedTemplate
        )
    }

    if (uiState.showProCreatorSuite) {
        com.example.ui.components.ProUltraCreatorHubSheet(
            project = uiState.project,
            initialTab = uiState.proCreatorSuiteInitialTab,
            onDismiss = { viewModel.setShowProCreatorSuite(false) },
            onGrabTimelineFrame = { viewModel.grabCurrentTimelineFrameBitmap() },
            onApplyAutoCutPlan = viewModel::applyAutoCutReelPlan,
            onApplySilenceJumpCut = viewModel::applySilenceJumpCut,
            onInsertBitmapToTimeline = viewModel::insertAiBitmapToTimeline,
            onApplyDubbedVoiceScript = { s, l -> viewModel.applyDubbedVoiceScript(s, l) },
            onBatchApplyCurrentStyleToAllClips = viewModel::batchApplyCurrentStyleToAllClips,
            onUpdateBrandWatermark = viewModel::updateBrandWatermark,
            onImportQrPreset = viewModel::importQrPreset,
            onExportQrPayload = viewModel::exportSelectedClipQrPayload,
            onInsertCloudStockFile = viewModel::insertCloudStockAssetToTimeline,
            onAttachSynthesizedSfx = viewModel::attachSynthesizedSfxWav,
            onApplyDubWithCloneAndSync = viewModel::applyDubbedVoiceScript
        )
    }

    if (uiState.showImageToVideoSheet) {
        ImageToVideoBottomSheet(
            audioLibrary = uiState.audioLibrary,
            isBusy = uiState.isImportingMedia,
            onCreateVideo = viewModel::createVideoFromImages,
            onOpenSinglePhotoAiMotion = {
                viewModel.setShowImageToVideoSheet(false)
                viewModel.openAiStudioAtTab(AiStudioTab.IMAGE_TO_VIDEO.ordinal)
            },
            onDismiss = { viewModel.setShowImageToVideoSheet(false) }
        )
    }

    if (uiState.showAiStudio) {
        AiStudioScreen(
            selectedClipUriString = uiState.selectedClip?.uriString,
            initialTab = AiStudioTab.entries.getOrElse(uiState.aiStudioInitialTabIndex) { AiStudioTab.VOICE_TTS },
            onGrabTimelineFrame = { viewModel.grabCurrentTimelineFrameBitmap() },
            onInsertAudioToTimeline = viewModel::insertAiStudioAudioToTimeline,
            onInsertImageToTimeline = viewModel::insertAiStudioImageToTimeline,
            onInsertVideoToTimeline = viewModel::insertAiStudioVideoToTimeline,
            onClose = { viewModel.setShowAiStudio(false) }
        )
    }

    if (uiState.showAiAssistant) {
        val summary = remember(uiState.project) {
            "Project '${uiState.project.title}': ${uiState.project.clips.size} clips, " +
                "${uiState.totalDurationMs / 1000}s total, aspect ${uiState.project.aspectRatio.label}, " +
                "${uiState.project.textOverlays.size} titles, ${uiState.project.effectClips.size} VFX."
        }
        AiSuperAssistantSheet(
            projectContextSummary = summary,
            onClose = { viewModel.setShowAiAssistant(false) },
            onOpenAiStudio = {
                viewModel.setShowAiAssistant(false)
                viewModel.setShowAiStudio(true)
            },
            onAddReplyAsCaptions = viewModel::addAssistantReplyAsCaption
        )
    }

    if (uiState.showCacheManager) {
        val videoClips = uiState.project.clips.filter { !it.isImage }
        val proxyReady = videoClips.count { !it.proxyUriString.isNullOrBlank() }
        CacheManagerDialog(
            previewQuality = uiState.previewQuality,
            proxyReadyCount = proxyReady,
            totalVideoClipsCount = videoClips.size,
            isGeneratingProxy = uiState.isGeneratingProxy,
            deviceProfile = uiState.deviceHardwareProfile,
            onAutoTuneDevice = viewModel::autoTuneForDevice,
            onSelectPreviewQuality = viewModel::setPreviewQuality,
            onGenerateAllProxies = viewModel::generateProxiesForAllClips,
            onDismiss = { viewModel.setShowCacheManager(false) }
        )
    }

    if (uiState.showCoverEditorDialog) {
        var coverPreviewBmp by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
        var coverSeekMs by remember { mutableStateOf(uiState.project.coverFrameTimeMs) }
        LaunchedEffect(coverSeekMs, uiState.project.clips) {
            coverPreviewBmp = viewModel.grabCurrentTimelineFrameBitmap(coverSeekMs)
        }
        CoverEditorDialog(
            initialCoverTimeMs = uiState.project.coverFrameTimeMs,
            initialCoverTitle = uiState.project.coverTitleText,
            totalDurationMs = uiState.totalDurationMs.coerceAtLeast(1_000L),
            previewThumbnail = coverPreviewBmp,
            onSeekPreviewFrame = { ms -> coverSeekMs = ms },
            onSaveCover = { timeMs, title ->
                viewModel.saveProjectCoverFrame(timeMs, title, showTitleBanner = title.isNotBlank())
                viewModel.setShowCoverEditorDialog(false)
            },
            onDismiss = { viewModel.setShowCoverEditorDialog(false) }
        )
    }

    if (uiState.showExportSheet) {
        ExportBottomSheet(
            project = uiState.project,
            exportState = exportState,
            defaultExportConfig = uiState.defaultExportConfig,
            onDismiss = { viewModel.setShowExportSheet(false) },
            onStartExport = onStartExportWithNotificationCheck,
            onCancelExport = viewModel::cancelExport,
            onSaveCoverFrame = viewModel::saveProjectCoverFrame,
            onStartBatchMultiRatioExport = viewModel::startBatchMultiRatioExport,
            onExportFcpxml = {
                val safeTitle = uiState.project.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "CreateEdit" }
                runCatching { fcpxmlCreateLauncher.launch("${safeTitle}.fcpxml") }
            },
            onExportTemplateCode = viewModel::exportShareTemplateCode,
            onImportTemplateCode = viewModel::importShareTemplateCode
        )
    }

    if (uiState.showSettingsDialog) {
        com.example.ui.components.AppSettingsDialog(
            defaultExportConfig = uiState.defaultExportConfig,
            defaultCaptionLanguage = uiState.speechLanguage,
            hapticsEnabled = uiState.hapticsEnabled,
            autoSaveEnabled = uiState.autoSaveEnabled,
            exportHistory = uiState.exportHistory,
            deviceProfile = uiState.deviceHardwareProfile,
            onAutoTuneDevice = viewModel::autoTuneForDevice,
            onUpdateExportConfig = viewModel::updateDefaultExportConfigFromSettings,
            onUpdateCaptionLanguage = viewModel::setSpeechLanguage,
            onToggleHaptics = viewModel::setHapticsEnabled,
            onToggleAutoSave = viewModel::setAutoSaveEnabled,
            onOpenQuickGuide = { viewModel.setShowOnboardingDialog(true) },
            onDismiss = { viewModel.setShowSettingsDialog(false) }
        )
    }

    if (uiState.showStockMediaDialog) {
        com.example.ui.components.StockMediaLibraryDialog(
            onSelectPreset = { preset, asOverlay ->
                viewModel.insertStockMediaPreset(preset, asOverlay = asOverlay)
            },
            onDismiss = { viewModel.setShowStockMediaDialog(false) }
        )
    }

    if (uiState.showOnboardingDialog) {
        com.example.ui.components.QuickStartOnboardingDialog(
            onDismiss = { viewModel.setShowOnboardingDialog(false) }
        )
    }

    if (uiState.showProjectsSheet) {
        ProjectsLibraryBottomSheet(
            currentProject = uiState.project,
            savedProjects = savedProjects,
            searchQuery = uiState.projectSearchQuery,
            isProcessingBundle = uiState.isProcessingProjectBundle,
            onSearchQueryChange = viewModel::setProjectSearchQuery,
            onDismiss = { viewModel.setShowProjectsSheet(false) },
            onCreateNewProject = { viewModel.openEditorWithNewProject() },
            onSaveCurrentNow = { viewModel.saveCurrentProjectNow(showConfirmation = true) },
            onDuplicateProject = viewModel::duplicateProject,
            onLoadProject = viewModel::openEditorWithProject,
            onDeleteProject = viewModel::deleteSavedProject,
            onRenameCurrent = { title, notes -> viewModel.renameProject(title, notes) },
            onExportProjectBundle = { targetProj ->
                viewModel.exportProjectBundle(targetProj) { shareUri, fileName ->
                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "application/zip"
                        putExtra(android.content.Intent.EXTRA_STREAM, shareUri)
                        putExtra(android.content.Intent.EXTRA_SUBJECT, fileName)
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching {
                        context.startActivity(
                            android.content.Intent.createChooser(shareIntent, "Share Project Backup (.zip)")
                        )
                    }
                }
            },
            onImportProjectBundle = {
                runCatching {
                    projectZipPickerLauncher.launch(
                        arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*")
                    )
                }
            }
        )
    }

    if (uiState.showTemplatesSheet) {
        StarterTemplatesBottomSheet(
            isLoadingTemplate = uiState.isLoadingTemplate,
            liveTrendingTemplates = uiState.liveTrendingTemplates,
            isRefreshingTrending = uiState.isRefreshingTrendingTemplates,
            liveTrendingError = uiState.liveTrendingError,
            autoTrendingSyncEnabled = uiState.autoTrendingSyncEnabled,
            lastTrendingSyncTimeMs = uiState.lastTrendingSyncTimeMs,
            trendingTopicsBanner = uiState.trendingTopicsBanner,
            onToggleAutoTrendingSync = viewModel::setAutoTrendingSyncEnabled,
            onRefreshLiveTrending = viewModel::refreshLiveTrendingTemplates,
            onSelectTemplate = { tpl -> previewingTemplate = tpl },
            onDismiss = { viewModel.setShowTemplatesSheet(false) }
        )
    }

    previewingTemplate?.let { tpl ->
        TemplatePreviewModal(
            template = tpl,
            isLoading = uiState.isLoadingTemplate,
            onUseTemplate = { selected ->
                viewModel.setShowTemplatesSheet(false)
                viewModel.createProjectFromTemplate(selected)
                previewingTemplate = null
            },
            onDismiss = { previewingTemplate = null }
        )
    }

    if (showMaterialsSheet) {
        EditingMaterialsSheet(
            onSelectMaterial = { item ->
                when (val action = item.action) {
                    is EditingMaterialAction.AddChromaOrSlateClip ->
                        viewModel.addTitleSlateClip(action.headline, action.subtitle, action.colorInt)
                    is EditingMaterialAction.AddEffectClip ->
                        viewModel.addVideoEffectClip(action.effectType)
                    is EditingMaterialAction.AddSticker ->
                        viewModel.addPresetSticker(action.preset)
                    EditingMaterialAction.AddTextCallout ->
                        viewModel.addTextOverlay("default")
                    EditingMaterialAction.OpenFxVault ->
                        viewModel.selectTool(EditorTool.EFFECTS)
                    EditingMaterialAction.OpenTransitions ->
                        viewModel.selectTool(EditorTool.TRANSITIONS)
                    EditingMaterialAction.OpenStockMedia ->
                        viewModel.setShowStockMediaDialog(true)
                    EditingMaterialAction.OpenVoiceSfx ->
                        viewModel.selectTool(EditorTool.VOICE_STUDIO)
                    EditingMaterialAction.OpenPipOverlay ->
                        viewModel.selectTool(EditorTool.PIP_OVERLAY)
                }
            },
            onOpenStockMedia = { viewModel.setShowStockMediaDialog(true) },
            onDismiss = { showMaterialsSheet = false }
        )
    }

    if (uiState.showTitleSlateDialog) {
        CreateTitleSlateDialog(
            onDismiss = { viewModel.setShowTitleSlateDialog(false) },
            onCreate = viewModel::addTitleSlateClip
        )
    }

    if (uiState.showHistorySheet) {
        EditHistoryBottomSheet(
            undoEntries = uiState.undoEntries,
            redoEntries = uiState.redoEntries,
            onUndo = viewModel::undo,
            onRedo = viewModel::redo,
            onJumpToUndoStep = { steps -> viewModel.jumpToUndoStep(steps) },
            onJumpToRedoStep = { steps -> viewModel.jumpToRedoStep(steps) },
            onClearHistory = viewModel::clearEditHistory,
            onDismiss = { viewModel.setShowHistorySheet(false) }
        )
    }

    TechieRaiSplashOverlay(
        visible = showSplash,
        onFinished = { showSplash = false }
    )
}

@UnstableApi
@Composable
private fun MobileCapCutStudioWorkspace(
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    savedProjectsCount: Int,
    onPickMedia: () -> Unit,
    onReplaceClip: () -> Unit,
    onRequestVoiceoverRecord: () -> Unit,
    onRequestVoiceoverLearnNoise: () -> Unit,
    onPickOverlayMedia: () -> Unit,
    onPickCustomSticker: () -> Unit,
    onPickCubeLut: () -> Unit,
    onPickAudio: () -> Unit,
    onImportCustomFont: () -> Unit,
    onImportSrt: () -> Unit,
    onImportAnimatedGif: () -> Unit,
    onAddExtraAudioTrack: () -> Unit,
    onToggleSpeechRecognition: () -> Unit,
    onOpenMaterials: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopStudioBar(
            projectTitle = uiState.project.title,
            clipCount = uiState.project.clips.size,
            savedProjectsCount = savedProjectsCount,
            saveStatus = uiState.saveStatus,
            defaultExportConfig = uiState.defaultExportConfig,
            aspectRatio = uiState.project.aspectRatio,
            hasClips = uiState.project.clips.isNotEmpty(),
            onBackToHome = viewModel::openHomeHub,
            onOpenProjects = { viewModel.setShowProjectsSheet(true) },
            onSaveProject = { viewModel.saveCurrentProjectNow(showConfirmation = true) },
            onOpenCloudSync = { viewModel.setShowCloudSyncSheet(true) },
            onSelectAspectRatio = viewModel::setAspectRatio,
            onExportClick = { viewModel.setShowExportSheet(true) },
            previewQuality = uiState.previewQuality,
            onSelectPreviewQuality = viewModel::setPreviewQuality,
            onOpenAiAssistant = { viewModel.setShowAiAssistant(true) },
            onOpenCacheManager = { viewModel.setShowCacheManager(true) },
            onOpenStockMedia = { viewModel.setShowStockMediaDialog(true) },
            onOpenSettings = { viewModel.setShowSettingsDialog(true) },
            onOpenProCreatorSuite = { viewModel.setShowProCreatorSuite(true, 0) }
        )

        EditorPreviewPane(
            uiState = uiState,
            viewModel = viewModel,
            savedProjectsCount = savedProjectsCount,
            isFullscreen = false,
            onPickMedia = onPickMedia,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Authentic CapCut Mobile Layout: Multi-track Timeline above Bottom Tools Dock,
        // with active tool inspector panel sliding smoothly up over the bottom area.
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                EditorTimelinePane(
                    uiState = uiState,
                    viewModel = viewModel,
                    onPickMedia = onPickMedia
                )

                ToolsBar(
                    activeTool = uiState.activeTool,
                    hasClips = uiState.project.clips.isNotEmpty(),
                    hasSelectedClip = uiState.selectedClip != null,
                    onSelectTool = viewModel::selectTool,
                    onAddClip = onPickMedia,
                    onDeleteClip = viewModel::deleteSelectedClip,
                    hasCopiedClip = uiState.copiedClip != null,
                    isSelectedClipReversed = uiState.selectedClip?.isReversed == true,
                    onReplaceClip = onReplaceClip,
                    onExtractAudio = viewModel::extractAudioFromSelectedClip,
                    onCopyClip = viewModel::copySelectedClip,
                    onPasteClip = viewModel::pasteCopiedClip,
                    onDuplicateClip = viewModel::duplicateSelectedClip,
                    onToggleReverseClip = viewModel::toggleSelectedClipReverse,
                    pinnedToolIds = uiState.pinnedToolIds,
                    recentToolIds = uiState.recentToolIds,
                    onTogglePinTool = viewModel::togglePinnedTool,
                    onOpenMaterials = onOpenMaterials,
                    applyNavBarPadding = true
                )
            }

            this@Column.AnimatedVisibility(
                visible = uiState.activeTool != null,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                val tool = uiState.activeTool
                if (tool != null) {
                    EditorInspectorPane(
                        tool = tool,
                        uiState = uiState,
                        viewModel = viewModel,
                        onPickMedia = onPickMedia,
                        onRequestVoiceoverRecord = onRequestVoiceoverRecord,
                        onRequestVoiceoverLearnNoise = onRequestVoiceoverLearnNoise,
                        onPickOverlayMedia = onPickOverlayMedia,
                        onPickCustomSticker = onPickCustomSticker,
                        onPickCubeLut = onPickCubeLut,
                        onPickAudio = onPickAudio,
                        onImportCustomFont = onImportCustomFont,
                        onImportSrt = onImportSrt,
                        onImportAnimatedGif = onImportAnimatedGif,
                        onAddExtraAudioTrack = onAddExtraAudioTrack,
                        onToggleSpeechRecognition = onToggleSpeechRecognition
                    )
                }
            }
        }
    }
}

@UnstableApi
@Composable
private fun WideStudioWorkspace(
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    savedProjectsCount: Int,
    onPickMedia: () -> Unit,
    onReplaceClip: () -> Unit,
    onRequestVoiceoverRecord: () -> Unit,
    onRequestVoiceoverLearnNoise: () -> Unit,
    onPickOverlayMedia: () -> Unit,
    onPickCustomSticker: () -> Unit,
    onPickCubeLut: () -> Unit,
    onPickAudio: () -> Unit,
    onImportCustomFont: () -> Unit,
    onImportSrt: () -> Unit,
    onImportAnimatedGif: () -> Unit,
    onAddExtraAudioTrack: () -> Unit,
    onToggleSpeechRecognition: () -> Unit,
    onOpenMaterials: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopStudioBar(
            projectTitle = uiState.project.title,
            clipCount = uiState.project.clips.size,
            savedProjectsCount = savedProjectsCount,
            saveStatus = uiState.saveStatus,
            defaultExportConfig = uiState.defaultExportConfig,
            aspectRatio = uiState.project.aspectRatio,
            hasClips = uiState.project.clips.isNotEmpty(),
            onBackToHome = viewModel::openHomeHub,
            onOpenProjects = { viewModel.setShowProjectsSheet(true) },
            onSaveProject = { viewModel.saveCurrentProjectNow(showConfirmation = true) },
            onOpenCloudSync = { viewModel.setShowCloudSyncSheet(true) },
            onSelectAspectRatio = viewModel::setAspectRatio,
            onExportClick = { viewModel.setShowExportSheet(true) },
            previewQuality = uiState.previewQuality,
            onSelectPreviewQuality = viewModel::setPreviewQuality,
            onOpenAiAssistant = { viewModel.setShowAiAssistant(true) },
            onOpenCacheManager = { viewModel.setShowCacheManager(true) },
            onOpenStockMedia = { viewModel.setShowStockMediaDialog(true) },
            onOpenSettings = { viewModel.setShowSettingsDialog(true) },
            onOpenProCreatorSuite = { viewModel.setShowProCreatorSuite(true, 0) }
        )

        Row(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight()
            ) {
                EditorPreviewPane(
                    uiState = uiState,
                    viewModel = viewModel,
                    savedProjectsCount = savedProjectsCount,
                    isFullscreen = false,
                    onPickMedia = onPickMedia,
                    modifier = Modifier.weight(1f)
                )

                EditorTimelinePane(
                    uiState = uiState,
                    viewModel = viewModel,
                    onPickMedia = onPickMedia
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
                    .background(EditorDarkSurface)
            ) {
                ToolsBar(
                    activeTool = uiState.activeTool,
                    hasClips = uiState.project.clips.isNotEmpty(),
                    hasSelectedClip = uiState.selectedClip != null,
                    onSelectTool = viewModel::selectTool,
                    onAddClip = onPickMedia,
                    onDeleteClip = viewModel::deleteSelectedClip,
                    hasCopiedClip = uiState.copiedClip != null,
                    isSelectedClipReversed = uiState.selectedClip?.isReversed == true,
                    onReplaceClip = onReplaceClip,
                    onExtractAudio = viewModel::extractAudioFromSelectedClip,
                    onCopyClip = viewModel::copySelectedClip,
                    onPasteClip = viewModel::pasteCopiedClip,
                    onDuplicateClip = viewModel::duplicateSelectedClip,
                    onToggleReverseClip = viewModel::toggleSelectedClipReverse,
                    pinnedToolIds = uiState.pinnedToolIds,
                    recentToolIds = uiState.recentToolIds,
                    onTogglePinTool = viewModel::togglePinnedTool,
                    onOpenMaterials = onOpenMaterials,
                    applyNavBarPadding = false
                )

                val tool = uiState.activeTool
                if (tool != null) {
                    EditorInspectorPane(
                        tool = tool,
                        uiState = uiState,
                        viewModel = viewModel,
                        onPickMedia = onPickMedia,
                        onRequestVoiceoverRecord = onRequestVoiceoverRecord,
                        onRequestVoiceoverLearnNoise = onRequestVoiceoverLearnNoise,
                        onPickOverlayMedia = onPickOverlayMedia,
                        onPickCustomSticker = onPickCustomSticker,
                        onPickCubeLut = onPickCubeLut,
                        onPickAudio = onPickAudio,
                        onImportCustomFont = onImportCustomFont,
                        onImportSrt = onImportSrt,
                        onImportAnimatedGif = onImportAnimatedGif,
                        onAddExtraAudioTrack = onAddExtraAudioTrack,
                        onToggleSpeechRecognition = onToggleSpeechRecognition
                    )
                }
            }
        }
    }
}

@UnstableApi
@Composable
private fun EditorPreviewPane(
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    savedProjectsCount: Int,
    isFullscreen: Boolean,
    onPickMedia: () -> Unit,
    modifier: Modifier = Modifier
) {
    val boundPlayer = if (uiState.project.clips.isNotEmpty()) {
        if (uiState.usingFallbackPlayer) viewModel.activePreviewPlayer else viewModel.activePreviewPlayer
    } else null
    VideoPreviewStage(
        player = boundPlayer,
        hasClips = uiState.project.clips.isNotEmpty(),
        selectedClip = uiState.selectedClip,
        selectedOverlay = if (isFullscreen) null else uiState.selectedOverlay,
        selectedTextOverlay = if (isFullscreen) null else uiState.selectedTextOverlay,
        selectedSticker = if (isFullscreen) null else uiState.selectedSticker,
        textOverlaysCount = uiState.project.textOverlays.size,
        effectClipsCount = uiState.project.effectClips.size,
        stickersCount = uiState.project.stickerOverlays.size,
        showPipHandles = !isFullscreen && (uiState.activeTool == EditorTool.PIP_OVERLAY || uiState.selectedOverlay != null),
        showTextHandles = !isFullscreen && uiState.activeTool == EditorTool.TEXT_OVERLAY,
        showStickerHandles = !isFullscreen && uiState.activeTool == EditorTool.STICKERS,
        showMaskHandles = !isFullscreen && uiState.activeTool == EditorTool.MASK,
        showCropGuides = !isFullscreen && uiState.activeTool == EditorTool.CROP,
        showRgbHistogram = uiState.showRgbHistogram,
        isChromaEyedropperActive = !isFullscreen && uiState.isChromaEyedropperActive,
        eyedropperFrameBitmap = if (isFullscreen) null else uiState.eyedropperFrameBitmap,
        aspectRatio = uiState.project.aspectRatio,
        isPlaying = uiState.isPlaying,
        playheadMsFlow = viewModel.playheadMsFlow,
        totalDurationMs = uiState.totalDurationMs,
        isFullscreen = isFullscreen,
        isImportingMedia = uiState.isImportingMedia,
        savedProjectsCount = savedProjectsCount,
        canUndo = uiState.canUndo,
        canRedo = uiState.canRedo,
        undoCount = uiState.undoCount,
        redoCount = uiState.redoCount,
        nextUndoLabel = uiState.nextUndoLabel,
        nextRedoLabel = uiState.nextRedoLabel,
        onNewProjectPickMedia = onPickMedia,
        onCreateTitleSlate = { viewModel.setShowTitleSlateDialog(true) },
        onOpenProjects = { viewModel.setShowProjectsSheet(true) },
        onTogglePlayPause = viewModel::togglePlayPause,
        onUpdateOverlayTransform = viewModel::updateSelectedOverlayTransform,
        onUpdateTextOverlayPosition = { px, py ->
            viewModel.updateSelectedTextOverlay("pos", "Move title") { it.copy(positionX = px, positionY = py) }
        },
        onUpdateTextOverlayScale = { sc ->
            viewModel.updateSelectedTextOverlay("scale", "Scale title") { it.copy(scale = sc) }
        },
        onUpdateTextOverlayRotation = { deg ->
            viewModel.updateSelectedTextOverlay("rot", "Rotate title") { it.copy(rotationDegrees = deg) }
        },
        onUpdateStickerTransform = { px, py, sc, rot ->
            viewModel.updateSelectedSticker("canvas_tf", "Transform sticker") { st ->
                st.copy(
                    positionX = px ?: st.positionX,
                    positionY = py ?: st.positionY,
                    scale = sc ?: st.scale,
                    rotationDegrees = rot ?: st.rotationDegrees
                )
            }
        },
        onUpdateMaskCenter = { cx, cy ->
            viewModel.updateSelectedClipMask("pos", "Move mask") { it.copy(centerX = cx, centerY = cy) }
        },
        onPickChromaColorHex = viewModel::pickChromaKeyColorHex,
        onCancelChromaEyedropper = { viewModel.toggleChromaEyedropper(false) },
        onUndo = viewModel::undo,
        onRedo = viewModel::redo,
        onOpenHistory = { viewModel.setShowHistorySheet(true) },
        onToggleFullscreen = viewModel::toggleFullscreenPreview,
        isDrawModeActive = !isFullscreen && uiState.activeTool == EditorTool.DRAW,
        drawingStrokes = uiState.project.drawingStrokes,
        drawBrushStyle = uiState.drawBrushStyle,
        drawColorHex = uiState.drawColorHex,
        drawStrokeWidthDp = uiState.drawStrokeWidthDp,
        onAddDrawingStroke = viewModel::addDrawingStroke,
        showTrackingBox = !isFullscreen && uiState.activeTool == EditorTool.CAMERA_TRACKING,
        onUpdateTrackingAnchor = viewModel::updateSelectedClipTrackingAnchor,
        assistants3D = if (isFullscreen) com.example.model.Assistants3DState() else uiState.assistants3D,
        activeTransform3D = if (uiState.transform3DTargetIsText) {
            uiState.selectedTextOverlay?.transform3D ?: uiState.selectedClip?.transform3D
        } else {
            uiState.selectedClip?.transform3D
        },
        onTransform3DGizmoDrag = viewModel::onTransform3DGizmoDrag,
        onTransform3DGizmoDragEnd = viewModel::onTransform3DGizmoDragEnd,
        onStepFrame = viewModel::stepFrameByDelta,
        brandWatermark = uiState.project.brandWatermark,
        socialSafeZone = if (isFullscreen) com.example.model.SocialSafeZonePlatform.NONE else uiState.assistants3D.socialSafeZone,
        onSetSocialSafeZone = viewModel::setSocialSafeZone,
        modifier = modifier
    )
}

@UnstableApi
@Composable
private fun EditorTimelinePane(
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    onPickMedia: () -> Unit
) {
    TimelineWorkspace(
        clips = uiState.project.clips,
        overlayClips = uiState.project.overlayClips,
        textOverlays = uiState.project.textOverlays,
        effectClips = uiState.project.effectClips,
        stickerOverlays = uiState.project.stickerOverlays,
        selectedClipId = uiState.selectedClip?.id,
        selectedOverlayId = uiState.selectedOverlay?.id,
        selectedTextOverlayId = uiState.selectedTextOverlay?.id,
        selectedEffectClipId = uiState.selectedEffectClip?.id,
        selectedStickerId = uiState.selectedSticker?.id,
        activeTransitionAfterClipId = if (uiState.activeTool == EditorTool.TRANSITIONS) {
            uiState.activeTransitionAfterClipId
        } else null,
        playheadMsFlow = viewModel.playheadMsFlow,
        isPlaying = uiState.isPlaying,
        totalDurationMs = uiState.totalDurationMs,
        timelineZoomDpPerSec = uiState.timelineZoomDpPerSec,
        audioTrackTitle = uiState.project.audioTrackTitle,
        audioVolume = uiState.project.audioVolume,
        audioStartOffsetMs = uiState.project.audioStartOffsetMs,
        audioLooping = uiState.project.audioLooping,
        bgmVolumeKeyframes = uiState.project.bgmVolumeKeyframes,
        bgmWaveformPeaks = uiState.project.bgmWaveformPeaks,
        beatMarkers = uiState.project.beatMarkers,
        onTimelineZoomChange = viewModel::setTimelineZoom,
        onSelectClip = viewModel::selectClip,
        onSelectOverlay = viewModel::selectOverlayClip,
        onDragOverlayStartMs = { id, startMs ->
            viewModel.selectOverlayClip(id)
            viewModel.updateSelectedOverlayTiming(timelineStartMs = startMs, fromSlider = true)
        },
        onOpenPipTool = { viewModel.selectTool(EditorTool.PIP_OVERLAY) },
        onSelectTextOverlay = viewModel::selectTextOverlay,
        onDragTextOverlayStartMs = { id, startMs ->
            viewModel.updateTextOverlayTiming(id, startTimeMs = startMs, fromSlider = true)
        },
        onResizeTextOverlayTiming = { id, startMs, durMs ->
            viewModel.updateTextOverlayTiming(id, startTimeMs = startMs, durationMs = durMs, fromSlider = true)
        },
        onOpenTextTool = { viewModel.selectTool(EditorTool.TEXT_OVERLAY) },
        onSelectEffectClip = viewModel::selectEffectClip,
        onUpdateEffectClipTiming = { id, startMs, durMs ->
            viewModel.updateEffectClipTiming(id, startTimeMs = startMs, durationMs = durMs, fromSlider = true)
        },
        onOpenEffectsTool = { viewModel.selectTool(EditorTool.EFFECTS) },
        onSelectSticker = viewModel::selectSticker,
        onUpdateStickerTiming = { id, startMs, durMs ->
            viewModel.updateStickerTiming(id, startTimeMs = startMs, durationMs = durMs, fromSlider = true)
        },
        onOpenStickersTool = { viewModel.selectTool(EditorTool.STICKERS) },
        onEditTransition = viewModel::openTransitionEditor,
        onSeekTo = viewModel::seekTo,
        onAddClip = onPickMedia,
        onOpenTemplates = { viewModel.setShowTemplatesSheet(true) },
        onDuplicateClip = viewModel::duplicateSelectedClip,
        onOpenAudioTool = { viewModel.selectTool(EditorTool.AUDIO) },
        onOpenVolumeKeyframes = { viewModel.openAudioKeyframes(AudioAutomationTarget.BGM) },
        onDragAudioStartOffset = { offsetMs -> viewModel.updateAudioStartOffset(offsetMs, fromSlider = true) },
        isSelectedClipMuted = uiState.selectedClip?.isMuted == true,
        onToggleSelectedClipMute = {
            uiState.selectedClip?.let { clip ->
                viewModel.updateSelectedClipAudio(isMuted = !clip.isMuted)
            }
        },
        onCaptureCoverFrame = { viewModel.setShowCoverEditorDialog(true) },
        adjustmentLayers = uiState.project.adjustmentLayers,
        selectedAdjustmentLayerId = uiState.selectedAdjustmentLayerId,
        onSelectAdjustmentLayer = viewModel::selectAdjustmentLayer,
        onUpdateAdjustmentLayerTiming = viewModel::updateAdjustmentLayerTiming,
        onOpenAdjustmentLayerTool = { viewModel.selectTool(EditorTool.ADJUSTMENT_LAYER) },
        extraAudioTracks = uiState.project.extraAudioTracks,
        onDragExtraAudioStartMs = viewModel::dragExtraAudioStartMs,
        onToggleExtraAudioMute = viewModel::toggleExtraAudioMute,
        onToggleExtraAudioSolo = viewModel::toggleExtraAudioSolo,
        onOpenExtraAudioKeyframes = viewModel::openExtraTrackKeyframes,
        magneticSnapEnabled = uiState.magneticSnapEnabled,
        onToggleMagneticSnap = viewModel::toggleMagneticSnap,
        onDirectTrimClip = viewModel::directTrimClipById,
        onMoveClipOrder = viewModel::moveClipOrder,
        onReorderClip = viewModel::reorderClip,
        onRippleDeleteClip = viewModel::rippleDeleteClipById,
        timelineMarkersMs = uiState.timelineMarkersMs,
        onAddTimelineMarker = viewModel::addTimelineMarkerAtPlayhead,
        onBeatAutoSyncClips = viewModel::beatAutoSyncClipsToMarkers,
        isTextTrackLocked = uiState.isTextTrackLocked,
        onToggleTextTrackLock = viewModel::toggleTextTrackLock,
        isTextTrackHidden = uiState.isTextTrackHidden,
        onToggleTextTrackHide = viewModel::toggleTextTrackHide,
        editingCompoundGroupLabel = uiState.editingCompoundGroupId?.let { gid ->
            uiState.project.compoundGroups.firstOrNull { it.id == gid }?.label
        },
        onExitCompoundGroup = { viewModel.enterCompoundGroup(null) }
    )
}

@UnstableApi
@Composable
private fun EditorInspectorPane(
    tool: EditorTool,
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    onPickMedia: () -> Unit,
    onRequestVoiceoverRecord: () -> Unit,
    onRequestVoiceoverLearnNoise: () -> Unit,
    onPickOverlayMedia: () -> Unit,
    onPickCustomSticker: () -> Unit,
    onPickCubeLut: () -> Unit,
    onPickAudio: () -> Unit,
    onImportCustomFont: () -> Unit,
    onImportSrt: () -> Unit,
    onImportAnimatedGif: () -> Unit,
    onAddExtraAudioTrack: () -> Unit,
    onToggleSpeechRecognition: () -> Unit
) {
    when (tool) {
        EditorTool.TRANSFORM_3D,
        EditorTool.ADJUSTMENT_LAYER,
        EditorTool.AUTO_REFRAME,
        EditorTool.OBJECT_TRACK,
        EditorTool.COMPOUND_CLIP -> {
            EditorProExpansionInspector(tool = tool, uiState = uiState, viewModel = viewModel)
        }
        else -> {
            val proCallbacks = com.example.ui.components.ProExpansionToolCallbacks(
                onOpticalFlowChange = viewModel::updateSelectedClipOpticalFlow,
                isSpeechListening = uiState.isSpeechListening,
                speechPartialText = uiState.speechPartialText,
                speechLanguage = uiState.speechLanguage,
                isTranscribingVideo = uiState.isTranscribingVideo,
                captionProgressLabel = uiState.captionProgressLabel,
                isTranslatingCaptions = uiState.isTranslatingCaptions,
                onTranscribeVideoAudio = viewModel::transcribeSelectedClipAutoCaptions,
                onTranslateCaptions = viewModel::translateAllCaptionsTo,
                onMatchPreviousClip = viewModel::autoMatchSelectedClipColorToPrevious,
                onApplyGradeToAllClips = viewModel::applySelectedColorGradeToAllClips,
                onSelectSpeechLanguage = viewModel::setSpeechLanguage,
                onToggleSpeechRecognition = onToggleSpeechRecognition,
                onImportSrt = onImportSrt,
                onExportSrt = viewModel::exportProjectToSrt,
                onImportCustomFont = onImportCustomFont,
                onImportAnimatedGif = onImportAnimatedGif,
                onAddExtraAudioTrack = onAddExtraAudioTrack,
                onUpdateExtraAudioTrack = viewModel::updateExtraAudioTrack,
                onDeleteExtraAudioTrack = viewModel::deleteExtraAudioTrack,
                onAutoSyncExtraAudioTrack = viewModel::autoSyncExtraAudioTrack,
                onUpsertTextKeyframe = viewModel::upsertTextKeyframeAtPlayhead,
                onDeleteTextKeyframe = viewModel::deleteTextKeyframeAtPlayhead,
                onJumpTextKeyframe = viewModel::jumpToTextKeyframe,
                onApplyTextKeyframePreset = viewModel::applyTextKeyframePreset,
                onClearTextKeyframes = viewModel::clearTextKeyframes,
                onAddMaskKeyframe = viewModel::addOrUpdateMaskKeyframeAtPlayhead,
                onClearMaskKeyframes = viewModel::clearMaskKeyframes,
                onAddColorGradeKeyframe = viewModel::addOrUpdateColorGradeKeyframeAtPlayhead,
                onClearColorGradeKeyframes = viewModel::clearColorGradeKeyframes,
                onUpdateClipBlendMode = viewModel::updateSelectedClipBlendMode,
                onAutoSyncClipsToBeats = viewModel::autoSyncClipsToBeats,
                onUpsertEffectKeyframe = viewModel::upsertEffectKeyframeAtPlayhead,
                onDeleteEffectKeyframe = viewModel::deleteEffectKeyframeAtPlayhead,
                onJumpEffectKeyframe = viewModel::jumpToEffectKeyframe,
                onApplyEffectKeyframePreset = viewModel::applyEffectKeyframePreset,
                onClearEffectKeyframes = viewModel::clearEffectKeyframes,
                isRunningBeatSync = uiState.isRunningBeatSync,
                beatSyncSensitivity = uiState.beatSyncSensitivity,
                beatSyncAutoTransitions = uiState.beatSyncAutoTransitions,
                estimatedBpm = uiState.estimatedBpm,
                lastBeatSyncSummary = uiState.lastBeatSyncSummary,
                onBeatSyncSensitivityChange = viewModel::setBeatSyncSensitivity,
                onToggleBeatSyncAutoTransitions = viewModel::setBeatSyncAutoTransitions,
                onSnapExtraAudioTrackToPlayhead = viewModel::snapExtraAudioTrackToPlayhead,
                onAutoDuckBgm = viewModel::autoDuckBgmUnderVoice,
                onOpenFullColorGrading = { viewModel.selectTool(EditorTool.COLOR_GRADE) },
                selectedExtraAudioTrackId = uiState.selectedExtraAudioTrackId,
                onSelectExtraAudioTrack = viewModel::selectExtraAudioTrack,
                onApplyAudioFadeDurations = viewModel::applyAudioFadeDurations,
                onOpenExtraTrackKeyframes = viewModel::openExtraTrackKeyframes,
                onOpenAudioKeyframesForTarget = { target -> viewModel.openAudioKeyframes(target) },
                onOpenAutoCaptionsFromMixer = { viewModel.selectTool(EditorTool.AUTO_CAPTIONS) },
                voiceoverStudioSettings = uiState.voiceoverStudioSettings,
                voiceoverAutoMaster = uiState.voiceoverAutoMaster,
                voiceoverHasRecordedTake = !uiState.voiceoverLastRawWavPath.isNullOrBlank(),
                voiceoverRawCompareActive = uiState.voiceoverRawCompareActive,
                isProcessingVoiceoverMaster = uiState.isProcessingVoiceoverMaster,
                voiceoverAnalysisSummary = uiState.voiceoverAnalysisSummary,
                onSelectVoiceoverMicModel = viewModel::selectVoiceoverMicModel,
                onToggleVoiceoverAutoMaster = viewModel::toggleVoiceoverAutoMaster,
                onUpdateVoiceoverStudioSettings = viewModel::updateVoiceoverStudioSettings,
                onRunVoiceoverAutoAdjust = viewModel::runVoiceoverAutoAdjust,
                onApplyCustomVoiceoverMix = viewModel::applyCustomVoiceoverMix,
                onToggleVoiceoverRawCompare = viewModel::toggleVoiceoverRawCompare,
                onOpenVoiceStudioFromRecorder = {
                    viewModel.selectTool(null)
                    viewModel.openVoiceStudio()
                },
                isLearningRoomNoise = uiState.isLearningRoomNoise,
                voiceoverLiveMonitorEnabled = uiState.voiceoverLiveMonitorEnabled,
                isHeadsetConnectedForMonitor = uiState.isHeadsetConnectedForMonitor,
                onLearnRoomNoise = onRequestVoiceoverLearnNoise,
                onToggleVoiceoverLiveMonitor = viewModel::toggleVoiceoverLiveMonitor,
                onToggleVoiceoverAutoDuckBgm = viewModel::toggleVoiceoverAutoDuckBgm,
                hasExistingCaptions = uiState.project.textOverlays.isNotEmpty(),
                onRestyleAllCaptions = viewModel::applyCaptionStyleToAll,
                cleanCaptionFillers = uiState.cleanCaptionFillers,
                onToggleCleanCaptionFillers = viewModel::setCleanCaptionFillers,
                trimMode = uiState.trimMode,
                onSelectTrimMode = viewModel::setTrimMode,
                onSlipClipWindow = viewModel::slipSelectedClipSourceWindow,
                onSlideClipPosition = viewModel::slideSelectedClip,
                onAutoTrackMask = viewModel::autoTrackSelectedClipMask,
                isAnalyzingSilence = uiState.isAnalyzingSilence,
                silenceCutSummary = uiState.silenceCutSummary,
                onAutoCutSilences = viewModel::autoCutSilencesSelectedClip,
                loudnessStandard = uiState.project.loudnessStandard,
                loudnessAnalysisSummary = uiState.loudnessAnalysisSummary,
                onApplyLoudnessStandard = viewModel::applyBroadcastLoudnessStandard,
                voiceCloneProfile = uiState.voiceCloneProfile,
                onCalibrateVoiceClone = viewModel::calibrateVoiceTimbreFromSelectedClip
            )
            EditorStandardInspectorBridge(
                tool = tool,
                uiState = uiState,
                viewModel = viewModel,
                onPickMedia = onPickMedia,
                onRequestVoiceoverRecord = onRequestVoiceoverRecord,
                onPickOverlayMedia = onPickOverlayMedia,
                onPickCustomSticker = onPickCustomSticker,
                onPickCubeLut = onPickCubeLut,
                onPickAudio = onPickAudio,
                proCallbacks = proCallbacks
            )
        }
    }
}

@UnstableApi
@Composable
private fun EditorProExpansionInspector(
    tool: EditorTool,
    uiState: EditorUiState,
    viewModel: EditorViewModel
) {
    when (tool) {
        EditorTool.TRANSFORM_3D -> Editor3DStudioSheet(uiState = uiState, viewModel = viewModel)
        EditorTool.ADJUSTMENT_LAYER -> AdjustmentLayerInspectorPanel(
            layers = uiState.project.adjustmentLayers,
            selectedLayerId = uiState.selectedAdjustmentLayerId,
            onSelectLayer = viewModel::selectAdjustmentLayer,
            onAddLayer = viewModel::addAdjustmentLayer,
            onUpdateLayer = viewModel::updateAdjustmentLayer,
            onDeleteLayer = viewModel::deleteAdjustmentLayer,
            onClose = { viewModel.selectTool(null) }
        )
        EditorTool.AUTO_REFRAME -> AutoReframeInspectorPanel(
            clip = uiState.selectedClip,
            progressPercent = uiState.autoReframeProgress,
            onRunAutoReframe = viewModel::runAutoReframeOnSelectedClip,
            onDisableAutoReframe = viewModel::disableAutoReframeOnSelectedClip,
            onClose = { viewModel.selectTool(null) }
        )
        EditorTool.OBJECT_TRACK -> ObjectTrackingInspectorPanel(
            clip = uiState.selectedClip,
            textOverlays = uiState.project.textOverlays,
            stickers = uiState.project.stickerOverlays,
            progressPercent = uiState.objectTrackProgress,
            onUpdateAnchor = viewModel::updateObjectTrackAnchor,
            onRunObjectTrack = viewModel::runObjectTrackOnSelectedClip,
            onDisableTrack = viewModel::clearObjectTrackOnSelectedClip,
            onUpdateVideoInpaint = { transform -> viewModel.updateSelectedClipVideoInpaint(transform = transform) },
            onAutoTrackVideoInpaint = viewModel::autoTrackVideoInpaintOnSelectedClip,
            onClose = { viewModel.selectTool(null) }
        )
        EditorTool.COMPOUND_CLIP -> CompoundClipInspectorPanel(
            clips = uiState.project.clips,
            groups = uiState.project.compoundGroups,
            editingCompoundGroupId = uiState.editingCompoundGroupId,
            onCreateCompoundAll = viewModel::createCompoundClipGroup,
            onEnterCompoundGroup = viewModel::enterCompoundGroup,
            onUngroup = viewModel::ungroupCompoundClip,
            onApplyGroupFilter = viewModel::applyFilterToCompoundGroup,
            onInspectSubClip = viewModel::inspectCompoundSubClip,
            onRemoveSubClipFromGroup = viewModel::removeClipFromCompoundGroup,
            onDuplicateGroup = viewModel::duplicateCompoundGroup,
            onClose = { viewModel.selectTool(null) }
        )
        else -> Unit
    }
}

@UnstableApi
private fun buildCreativeInspectorCallbacks(
    viewModel: EditorViewModel,
    onRequestVoiceoverRecord: () -> Unit
): com.example.ui.components.CreativeInspectorCallbacks =
    com.example.ui.components.CreativeInspectorCallbacks(
        onSpeedCurveChange = viewModel::updateSelectedClipSpeedCurve,
        onUpdateClipAnimation = viewModel::updateSelectedClipAnimation,
        onUpdateClipStyle = viewModel::updateSelectedClipStyle,
        onUpdateClipBgRemoval = viewModel::updateSelectedClipBgRemoval,
        onOpenChromaKey = { viewModel.selectTool(EditorTool.CHROMA_KEY) },
        onUpdateClipRetouch = viewModel::updateSelectedClipRetouch,
        onUpdateClipVoiceFx = viewModel::updateSelectedClipVoiceFx,
        onToggleAudioOnlyReverse = viewModel::toggleSelectedClipAudioOnlyReverse,
        onUpdateClipMotionBlur = viewModel::updateSelectedClipMotionBlur,
        onUpdateClipCameraTracking = viewModel::updateSelectedClipCameraTracking,
        onUpdateClipRelight = viewModel::updateSelectedClipRelight,
        onSelectEasingGraph = viewModel::updateSelectedClipKeyframeEasing,
        onSelectOverlayBlendMode = viewModel::updateSelectedOverlayBlendMode,
        onUpdateOverlayChromaKey = viewModel::updateSelectedOverlayChromaKey,
        onSelectOverlayFilter = viewModel::updateSelectedOverlayFilter,
        onUpdateOverlayColorGrade = viewModel::updateSelectedOverlayColorGrade,
        onSelectDrawBrush = viewModel::setDrawBrushStyle,
        onSelectDrawColor = viewModel::setDrawColorHex,
        onDrawStrokeWidthChange = viewModel::setDrawStrokeWidth,
        onUndoDrawStroke = viewModel::undoDrawingStroke,
        onClearDrawStrokes = viewModel::clearDrawingStrokes,
        onAddVectorShape = viewModel::addVectorTrimShape,
        onUndoVectorShape = viewModel::undoVectorTrimShape,
        onExtractAudio = viewModel::extractAudioFromSelectedClip,
        onOpenVoiceover = { viewModel.selectTool(EditorTool.RECORD_VOICEOVER) },
        onOpenBeats = { viewModel.selectTool(EditorTool.BEATS) },
        onAutoDetectBeats = viewModel::autoDetectBeats,
        onToggleBeatAtPlayhead = viewModel::toggleBeatMarkerAtPlayhead,
        onClearBeats = viewModel::clearBeatMarkers,
        onStartVoiceover = onRequestVoiceoverRecord,
        onStopVoiceover = viewModel::stopVoiceoverRecording,
        onOpenAutoCaptions = { viewModel.selectTool(EditorTool.AUTO_CAPTIONS) },
        onOpenTextToSpeech = { viewModel.selectTool(EditorTool.TEXT_TO_SPEECH) },
        onOpenAutoLyrics = { viewModel.selectTool(EditorTool.AUTO_LYRICS) },
        onGenerateAutoCaptions = viewModel::generateAutoCaptions,
        onSynthesizeTts = viewModel::synthesizeTextToSpeech,
        onGenerateAutoLyrics = viewModel::generateAutoLyrics,
        onOpen3DStudio = { viewModel.open3DStudio(forText = true) },
        onUpdateProUltraEffects = viewModel::updateSelectedClipProUltraEffects,
        onSyncOverlayAudio = viewModel::autoSyncSelectedOverlayWithMainAudio,
        onApplyBeatReactiveToAll = viewModel::applyBeatReactiveToAllClips,
        onAddBehindSubjectTitle = viewModel::addBehindSubjectTitlePreset,
        onRunAiDirector = viewModel::runAiAutoDirector,
        onSetSocialSafeZone = viewModel::setSocialSafeZone,
        onUpdateOverlayPlanarPin = viewModel::updateSelectedOverlayPlanarPin,
        onSetOverlayTrackIndex = viewModel::setSelectedOverlayTrackIndex,
        onToggleOverlayLock = viewModel::toggleSelectedOverlayLock,
        onToggleOverlayHidden = viewModel::toggleSelectedOverlayHidden,
        onToggleOverlaySolo = viewModel::toggleSelectedOverlaySolo
    )

@UnstableApi
@Composable
private fun EditorStandardInspectorBridge(
    tool: EditorTool,
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    onPickMedia: () -> Unit,
    onRequestVoiceoverRecord: () -> Unit,
    onPickOverlayMedia: () -> Unit,
    onPickCustomSticker: () -> Unit,
    onPickCubeLut: () -> Unit,
    onPickAudio: () -> Unit,
    proCallbacks: com.example.ui.components.ProExpansionToolCallbacks
) {
    val creativeCallbacks = androidx.compose.runtime.remember(viewModel, onRequestVoiceoverRecord) {
        buildCreativeInspectorCallbacks(viewModel, onRequestVoiceoverRecord)
    }
    ActiveToolInspectorPanel(
        activeTool = tool,
        project = uiState.project,
        clips = uiState.project.clips,
        selectedClip = uiState.selectedClip,
        selectedOverlay = uiState.selectedOverlay,
        selectedTextOverlay = uiState.selectedTextOverlay,
        selectedEffectClip = uiState.selectedEffectClip,
        selectedSticker = uiState.selectedSticker,
        bypassAllEffects = uiState.bypassAllEffects,
        colorCompareHold = uiState.colorCompareHold,
        colorSplitWipePos = uiState.colorSplitWipePos,
        showRgbHistogram = uiState.showRgbHistogram,
        isChromaEyedropperActive = uiState.isChromaEyedropperActive,
        playheadMsFlow = viewModel.playheadMsFlow,
        activeTransitionAfterClipId = uiState.activeTransitionAfterClipId,
        transitionCategory = uiState.transitionCategory,
        audioAutomationTarget = uiState.audioAutomationTarget,
        projectAudioTitle = uiState.project.audioTrackTitle,
        projectAudioVolume = uiState.project.audioVolume,
        effectSearchQuery = uiState.effectSearchQuery,
        effectCategory = uiState.effectCategory,
        audioSearchQuery = uiState.audioSearchQuery,
        audioLibrary = uiState.audioLibrary,
        previewingAudioId = uiState.previewingAudioId,
        stabilizingClipId = uiState.stabilizingClipId,
        stabilizationProgress = uiState.stabilizationProgress,
        assistants3D = uiState.assistants3D,
        isRunningAiDirector = uiState.isRunningAiDirector,
        lastDirectorSummary = uiState.lastDirectorBlueprintSummary,
        onClose = { viewModel.selectTool(null) },
        onSelectMaskShape = viewModel::selectMaskShape,
        onUpdateClipMask = viewModel::updateSelectedClipMask,
        onResetClipMask = viewModel::resetSelectedClipMask,
        onSelectCropAspectPreset = viewModel::selectCropAspectPreset,
        onRotateClip90 = viewModel::rotateSelectedClip90,
        onToggleClipFlipH = { viewModel.toggleSelectedClipFlip(horizontal = true) },
        onToggleClipFlipV = { viewModel.toggleSelectedClipFlip(horizontal = false) },
        onUpdateClipCrop = viewModel::updateSelectedClipCrop,
        onResetClipCrop = viewModel::resetSelectedClipCrop,
        onUpdateClipAudioCleanup = viewModel::updateSelectedClipAudioCleanup,
        onUpdateClipOpacity = viewModel::updateSelectedClipOpacity,
        onSelectCanvasBgMode = { viewModel.updateSelectedClipCanvasBg(mode = it) },
        onSelectCanvasBgColor = { viewModel.updateSelectedClipCanvasBg(colorHex = it) },
        onSelectEnhancePreset = viewModel::selectClipQualityEnhancePreset,
        onUpdateEnhanceConfig = viewModel::updateSelectedClipQualityEnhance,
        onApplyEnhanceToAllClips = viewModel::applyQualityEnhanceToAllClips,
        onToggleAutoEnhanceExport = viewModel::toggleProjectAutoEnhanceExport,
        onUpdateColorGrading = viewModel::updateSelectedClipColorGrading,
        onResetColorGrading = viewModel::resetSelectedClipColorGrading,
        onSetColorCompareHold = viewModel::setColorCompareHold,
        onSetColorSplitWipe = viewModel::setColorSplitWipe,
        onToggleRgbHistogram = viewModel::toggleRgbHistogram,
        onPickCubeLut = onPickCubeLut,
        onSpeedChange = viewModel::updateSelectedClipSpeed,
        onToggleStabilization = viewModel::toggleSelectedClipStabilization,
        onSelectStabilizationPreset = viewModel::selectStabilizationPreset,
        onStabilizationStrengthChange = viewModel::updateStabilizationStrength,
        onStabilizationCropChange = viewModel::updateStabilizationCropMargin,
        onToggleStabilizationHorizonLock = viewModel::toggleStabilizationHorizonLock,
        onReanalyzeStabilization = viewModel::reanalyzeSelectedClipStabilization,
        onUpsertTransformKeyframe = viewModel::upsertTransformKeyframeAtPlayhead,
        onDeleteTransformKeyframe = viewModel::deleteTransformKeyframeAtPlayhead,
        onJumpTransformKeyframe = viewModel::jumpToTransformKeyframe,
        onApplyTransformPreset = viewModel::applyTransformPreset,
        onAddPipMedia = onPickOverlayMedia,
        onStackCurrentClipAsPip = viewModel::addOverlayFromSelectedClip,
        onSelectOverlay = viewModel::selectOverlayClip,
        onUpdateOverlayTransform = viewModel::updateSelectedOverlayTransform,
        onApplyOverlayLayoutPreset = viewModel::applyOverlayLayoutPreset,
        onUpdateOverlayTiming = viewModel::updateSelectedOverlayTiming,
        onToggleOverlayMute = viewModel::toggleSelectedOverlayMute,
        onBringOverlayToFront = viewModel::bringSelectedOverlayToFront,
        onDeleteOverlay = viewModel::deleteSelectedOverlayClip,
        onAddTextOverlay = viewModel::addTextOverlay,
        onSelectTextOverlay = viewModel::selectTextOverlay,
        onUpdateTextOverlay = viewModel::updateSelectedTextOverlay,
        onUpdateTextOverlayTiming = viewModel::updateTextOverlayTiming,
        onDuplicateTextOverlay = viewModel::duplicateSelectedTextOverlay,
        onSplitTextOverlay = viewModel::splitSelectedTextOverlay,
        onDeleteTextOverlay = viewModel::deleteSelectedTextOverlay,
        onToggleBypassAllEffects = viewModel::toggleBypassAllEffects,
        onAddVideoEffectClip = viewModel::addVideoEffectClip,
        onSelectVideoEffectClip = viewModel::selectEffectClip,
        onUpdateVideoEffectClip = viewModel::updateSelectedEffectClip,
        onDuplicateVideoEffectClip = viewModel::duplicateSelectedEffectClip,
        onSplitVideoEffectClip = viewModel::splitSelectedEffectClip,
        onDeleteVideoEffectClip = viewModel::deleteSelectedEffectClip,
        onAddPresetSticker = viewModel::addPresetSticker,
        onPickCustomSticker = onPickCustomSticker,
        onSelectSticker = viewModel::selectSticker,
        onUpdateSticker = viewModel::updateSelectedSticker,
        onAddStickerKeyframe = viewModel::addStickerKeyframeAtPlayhead,
        onClearStickerKeyframes = viewModel::clearStickerKeyframes,
        onBringStickerForward = viewModel::bringSelectedStickerForward,
        onSendStickerBackward = viewModel::sendSelectedStickerBackward,
        onDuplicateSticker = viewModel::duplicateSelectedSticker,
        onSplitSticker = viewModel::splitSelectedSticker,
        onDeleteSticker = viewModel::deleteSelectedSticker,
        onTrimChange = viewModel::updateSelectedClipTrim,
        onChromaUpdate = viewModel::updateSelectedClipChromaKey,
        onToggleChromaEyedropper = viewModel::toggleChromaEyedropper,
        onPickChromaColorHex = viewModel::pickChromaKeyColorHex,
        onEffectSearchChange = viewModel::setEffectSearchQuery,
        onEffectCategoryChange = viewModel::setEffectCategory,
        onSelectEffect = viewModel::updateSelectedClipEffect,
        onSelectFilter = viewModel::updateSelectedClipFilter,
        onTransitionCategoryChange = viewModel::setTransitionCategory,
        onSelectTransitionJunction = viewModel::selectTransitionJunction,
        onSelectTransition = viewModel::updateTransition,
        onApplyTransitionToAll = viewModel::applyTransitionConfigToAll,
        onPreviewTransition = viewModel::previewTransitionAt,
        onSplitClip = viewModel::splitAtPlayhead,
        onAddClip = onPickMedia,
        onAudioAutomationTargetChange = viewModel::setAudioAutomationTarget,
        onSeekTo = viewModel::seekTo,
        onUpsertVolumeKeyframe = viewModel::upsertVolumeKeyframeAtPlayhead,
        onDeleteVolumeKeyframe = viewModel::deleteVolumeKeyframeAtPlayhead,
        onJumpVolumeKeyframe = viewModel::jumpToVolumeKeyframe,
        onApplyVolumePreset = viewModel::applyVolumePreset,
        onOpenAudioLibrary = { viewModel.selectTool(EditorTool.AUDIO) },
        onOpenVolumeKeyframes = { viewModel.openAudioKeyframes(AudioAutomationTarget.BGM) },
        onClipAudioChange = viewModel::updateSelectedClipAudio,
        onAudioSearchChange = viewModel::setAudioSearchQuery,
        onPreviewAudio = viewModel::togglePreviewAudioTrack,
        onAttachAudio = viewModel::attachAudioTrackItem,
        onRemoveAudio = viewModel::removeBackgroundAudio,
        onBackgroundVolumeChange = viewModel::updateBackgroundAudioVolume,
        onNudgeAudioOffset = viewModel::nudgeAudioStartOffset,
        onSnapAudioOffsetToPlayhead = viewModel::snapAudioOffsetToPlayhead,
        onResetAudioOffset = { viewModel.updateAudioStartOffset(0L, fromSlider = false) },
        onImportDeviceAudio = onPickAudio,
        drawBrushStyle = uiState.drawBrushStyle,
        drawColorHex = uiState.drawColorHex,
        drawStrokeWidthDp = uiState.drawStrokeWidthDp,
        isRecordingVoiceover = uiState.isRecordingVoiceover,
        voiceoverDurationMs = uiState.voiceoverDurationMs,
        voiceoverMicLevel = uiState.voiceoverMicLevel,
        isSynthesizingTts = uiState.isSynthesizingTts,
        creativeCallbacks = creativeCallbacks,
        proCallbacks = proCallbacks
    )
}

@UnstableApi
@Composable
private fun Editor3DStudioSheet(
    uiState: EditorUiState,
    viewModel: EditorViewModel
) {
    val objModelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importObj3DModelFromUri(uri) }
    )
    val livePlayheadMs by viewModel.playheadMsFlow.collectAsStateWithLifecycle()
    val project = uiState.project
    val selectedClip = uiState.selectedClip
    val selectedTextOverlay = uiState.selectedTextOverlay
    val editingText = uiState.transform3DTargetIsText && selectedTextOverlay != null
    val targetLabel = when {
        editingText && selectedTextOverlay != null -> "Text: ${selectedTextOverlay.text.take(14)}"
        selectedClip != null -> selectedClip.displayName.take(16)
        else -> "Scene"
    }
    val targetLayerId = if (editingText) selectedTextOverlay?.id else selectedClip?.id
    val activeConfig = when {
        editingText && selectedTextOverlay != null -> selectedTextOverlay.transform3D
        selectedClip != null -> selectedClip.transform3D
        else -> Transform3DConfig()
    }
    val localTimeMs = when {
        editingText && selectedTextOverlay != null -> (livePlayheadMs - selectedTextOverlay.startTimeMs).coerceAtLeast(0L)
        selectedClip != null -> {
            val range = AudioVolumeEnvelope.clipTimelineRangeMs(project, selectedClip.id)
            if (range != null) (livePlayheadMs - range.first).coerceIn(0L, selectedClip.editedDurationMs) else 0L
        }
        else -> 0L
    }
    val hasKf = activeConfig.keyframes.any { kotlin.math.abs(it.timeMs - localTimeMs) <= 120L }
    val parentCandidates = buildList {
        project.nullObjects.forEach { add(it.id to it.name) }
        project.clips.forEachIndexed { idx, c -> add(c.id to "Clip ${idx + 1}") }
        project.textOverlays.forEach { t -> add(t.id to "Text: ${t.text.take(10)}") }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = EditorTool.TRANSFORM_3D.label,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            IconButton(
                onClick = { viewModel.selectTool(null) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close 3D Studio panel",
                    tint = TextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Transform3DInspectorPanel(
            targetLabel = targetLabel,
            targetLayerId = targetLayerId,
            config = activeConfig,
            assistants = uiState.assistants3D,
            nullObjects = project.nullObjects,
            parentCandidates = parentCandidates,
            hasKeyframeAtPlayhead = hasKf,
            onUpdateTransform3D = viewModel::updateActiveTransform3D,
            onResetTransform3D = viewModel::resetActiveTransform3D,
            onUpdateAssistants = viewModel::updateAssistants3D,
            onAddNullObject = viewModel::addNullObject,
            onUpdateNullObject = viewModel::updateNullObject,
            onDeleteNullObject = viewModel::deleteNullObject,
            onToggle3DKeyframe = viewModel::toggle3DKeyframeAtPlayhead,
            onClear3DKeyframes = viewModel::clear3DKeyframes,
            camera3D = project.camera3D,
            onUpdateCamera3D = viewModel::updateCamera3D,
            playheadMs = livePlayheadMs,
            onUpsertCamera3DKeyframe = viewModel::upsertCamera3DKeyframeAtPlayhead,
            onDeleteCamera3DKeyframe = viewModel::deleteCamera3DKeyframeAtPlayhead,
            onClearCamera3DKeyframes = viewModel::clearCamera3DKeyframes,
            models3D = project.models3D,
            selectedModel3DId = uiState.selectedModel3DId,
            onSelectModel3D = viewModel::selectModel3D,
            onAddBuiltIn3DProp = viewModel::addBuiltIn3DProp,
            onPickObjModel = { runCatching { objModelPickerLauncher.launch(arrayOf("*/*")) } },
            onUpdateModel3D = viewModel::updateModel3D,
            onDeleteModel3D = viewModel::deleteModel3D
        )
    }
}
