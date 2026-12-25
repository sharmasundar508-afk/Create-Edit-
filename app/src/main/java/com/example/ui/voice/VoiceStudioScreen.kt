package com.example.ui.voice

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.StudioMicModel
import com.example.model.StudioVoiceAnalysis
import com.example.model.VoiceDspSettings
import com.example.model.VoiceEqPreset
import com.example.model.VoiceExportFormat
import com.example.model.VoiceExportState
import com.example.model.VoiceRegionSelection
import com.example.model.VoiceStudioTab
import kotlin.math.roundToInt

// Sleek Dark-Mode DAW Palette (Adobe Audition / Descript aesthetic)
private val DawBg = Color(0xFF0B0F14)
private val DawSurface = Color(0xFF131922)
private val DawCard = Color(0xFF1A222E)
private val DawBorder = Color(0xFF283345)
private val DawCyan = Color(0xFF00E5FF)
private val DawEmerald = Color(0xFF10B981)
private val DawAmber = Color(0xFFF59E0B)
private val DawCrimson = Color(0xFFEF4444)
private val DawText = Color(0xFFF1F5F9)
private val DawMuted = Color(0xFF94A3B8)

@Composable
fun VoiceStudioScreen(
    onBack: () -> Unit,
    onSendAudioToVideoEditor: ((uriString: String, title: String) -> Unit)? = null,
    viewModel: VoiceStudioViewModel = viewModel()
) {
    BackHandler {
        viewModel.stopPlayback()
        onBack()
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.stopPlayback() }
    }

    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playheadFrac by viewModel.playheadFractionFlow.collectAsStateWithLifecycle()
    val vuLevel by viewModel.vuMeterFlow.collectAsStateWithLifecycle()
    var showExportPanel by remember { mutableStateOf(false) }

    val voiceFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importVoiceUri(uri)
    }

    val bgmFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBgmUri(uri)
    }

    var pendingMicPermissionAction by remember { mutableStateOf("record") }
    LaunchedEffect(Unit) {
        viewModel.refreshHeadsetStatus()
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingMicPermissionAction == "learn_noise") {
                viewModel.learnRoomNoise()
            } else {
                viewModel.startMicRecording()
            }
        } else {
            viewModel.clearBanner()
        }
    }

    fun onMicRecordTap() {
        if (state.isRecording) {
            viewModel.stopMicRecording()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startMicRecording()
        } else {
            pendingMicPermissionAction = "record"
            runCatching { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        }
    }

    fun onLearnNoiseTap() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.learnRoomNoise()
        } else {
            pendingMicPermissionAction = "learn_noise"
            runCatching { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DawBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 1. Studio Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DawSurface)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        viewModel.stopPlayback()
                        onBack()
                    },
                    modifier = Modifier.testTag("voice_studio_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = DawText)
                }
                Column {
                    Text(
                        text = "Create Edit Voice Studio",
                        color = DawText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (state.hasVoiceLoaded) {
                            "${state.trackTitle} • ${formatVoiceMs(state.durationMs)}"
                        } else {
                            "Voice Editor & Mixer"
                        },
                        color = DawMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { viewModel.undo() },
                    enabled = state.canUndo,
                    modifier = Modifier.testTag("voice_undo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (state.canUndo) DawText else DawMuted.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = { viewModel.redo() },
                    enabled = state.canRedo,
                    modifier = Modifier.testTag("voice_redo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        tint = if (state.canRedo) DawText else DawMuted.copy(alpha = 0.35f)
                    )
                }
                Button(
                    onClick = { showExportPanel = !showExportPanel },
                    colors = ButtonDefaults.buttonColors(containerColor = DawCyan, contentColor = Color(0xFF041016)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("voice_export_toggle_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = "Export", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Optional status notification bar
        AnimatedVisibility(visible = state.statusBanner != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DawCyan.copy(alpha = 0.14f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = state.statusBanner.orEmpty(),
                    color = DawCyan,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { viewModel.clearBanner() }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = DawCyan, modifier = Modifier.size(15.dp))
                }
            }
        }

        // Export Drawer when toggled
        AnimatedVisibility(visible = showExportPanel) {
            VoiceExportCard(
                format = state.exportFormat,
                exportState = state.exportState,
                onSelectFormat = viewModel::setExportFormat,
                onStartExport = viewModel::startMasterExport,
                onDismiss = {
                    viewModel.resetExportState()
                    showExportPanel = false
                },
                onShare = { shareUriStr ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = state.exportFormat.mimeType
                        putExtra(Intent.EXTRA_STREAM, Uri.parse(shareUriStr))
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "Share Studio Audio"))
                    }
                },
                onSendToEditor = onSendAudioToVideoEditor
            )
        }

        // 2. Source Input & Interactive Waveform Deck
        Surface(
            color = DawSurface,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .border(1.dp, DawBorder, RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // Upload + Record + Zoom row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { runCatching { voiceFilePicker.launch(arrayOf("audio/*")) } },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("voice_upload_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = "Upload Audio", tint = DawCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Upload Audio", color = DawText, fontSize = 12.sp)
                        }
                        Button(
                            onClick = { onMicRecordTap() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.isRecording) DawCrimson else DawCard,
                                contentColor = DawText
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("voice_mic_record_button")
                        ) {
                            Icon(
                                if (state.isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = "Record Voice",
                                tint = if (state.isRecording) Color.White else DawCrimson,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (state.isRecording) formatVoiceMs(state.recordingElapsedMs) else "Record Mic",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { viewModel.setZoom(state.waveformZoom / 1.5f) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom Out", tint = DawMuted, modifier = Modifier.size(18.dp))
                        }
                        Text("${state.waveformZoom.roundToInt()}x", color = DawCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        IconButton(
                            onClick = { viewModel.setZoom(state.waveformZoom * 1.5f) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom In", tint = DawMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Interactive Waveform Canvas with Zoom, Scrubbing, Region Selection & Split Markers
                InteractiveVoiceWaveform(
                    peaks = state.waveformPeaks,
                    playheadFraction = playheadFrac,
                    zoom = state.waveformZoom,
                    selectedRegion = state.selectedRegion,
                    splitMarkers = state.splitMarkersFraction,
                    isRecording = state.isRecording,
                    isBusy = state.isBusy,
                    liveVu = vuLevel,
                    onSeek = viewModel::seekToFraction,
                    onSelectRegion = viewModel::setRegionSelection
                )

                Spacer(Modifier.height(8.dp))

                // Transport Bar + Live VU Meter + A/B Bypass Original Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(DawCyan)
                                .clickable { viewModel.togglePlayPause() }
                                .testTag("voice_play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play or Pause",
                                tint = Color(0xFF041016),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "${formatVoiceMs((playheadFrac * state.durationMs).toLong())} / ${formatVoiceMs(state.durationMs)}",
                                color = DawText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            // Live VU Meter bar
                            Box(
                                modifier = Modifier
                                    .width(96.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(DawCard)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(vuLevel.coerceIn(0f, 1f))
                                        .background(
                                            Brush.horizontalGradient(listOf(DawEmerald, DawAmber, DawCrimson))
                                        )
                                )
                            }
                        }
                    }

                    // Real-Time A/B Bypass / Compare Original Button
                    Surface(
                        color = if (state.settings.bypassOriginal) DawAmber.copy(alpha = 0.22f) else DawCard,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(
                                1.dp,
                                if (state.settings.bypassOriginal) DawAmber else DawBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { viewModel.toggleBypassCompare() }
                            .testTag("voice_bypass_compare_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.CompareArrows,
                                contentDescription = "Compare Original",
                                tint = if (state.settings.bypassOriginal) DawAmber else DawCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (state.settings.bypassOriginal) "ORIGINAL (Bypass)" else "A/B Compare",
                                color = if (state.settings.bypassOriginal) DawAmber else DawText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Precision Waveform Editing Strip (Trim, Cut, Split, Delete, Auto-Remove Silence)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DawActionChip("Trim", Icons.Rounded.ContentCut, enabled = state.selectedRegion?.isValid == true) {
                        viewModel.trimToSelectedRegion()
                    }
                    DawActionChip("Cut", Icons.Rounded.ContentCut, enabled = state.selectedRegion?.isValid == true) {
                        viewModel.deleteSelectedRegion("Cut selected region")
                    }
                    DawActionChip("Split", Icons.Rounded.GraphicEq, enabled = state.hasVoiceLoaded) {
                        viewModel.splitAtPlayhead()
                    }
                    DawActionChip("Delete", Icons.Rounded.DeleteOutline, enabled = state.selectedRegion?.isValid == true) {
                        viewModel.deleteSelectedRegion("Deleted selected region")
                    }
                    DawActionChip(
                        label = "Auto-Remove Silence",
                        icon = Icons.Rounded.AutoFixHigh,
                        accent = true,
                        enabled = state.hasVoiceLoaded && !state.isBusy
                    ) {
                        viewModel.autoRemoveSilence()
                    }
                }
            }
        }

        // 3. Pro DSP Rack Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VoiceStudioTab.entries.forEach { tab ->
                val selected = state.activeTab == tab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) DawCyan else DawSurface)
                        .border(1.dp, if (selected) DawCyan else DawBorder, RoundedCornerShape(10.dp))
                        .clickable { viewModel.selectTab(tab) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("voice_tab_${tab.name.lowercase()}")
                ) {
                    Text(
                        text = tab.label,
                        color = if (selected) Color(0xFF041016) else DawText,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // 4. Active DSP Rack Module Content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (state.activeTab) {
                VoiceStudioTab.PRO_VOICEOVER -> ProVoiceoverStudioRack(
                    hasVoiceLoaded = state.hasVoiceLoaded,
                    isRecording = state.isRecording,
                    isLearningRoomNoise = state.isLearningRoomNoise,
                    liveMonitorEnabled = state.liveMonitorEnabled,
                    isHeadsetConnected = state.isHeadsetConnected,
                    roomNoiseSummary = state.roomNoiseSummary,
                    isBusy = state.isBusy,
                    recordingElapsedMs = state.recordingElapsedMs,
                    autoMasterOnStop = state.autoMasterOnStop,
                    lastAutoAnalysis = state.lastAutoAnalysis,
                    settings = state.settings,
                    onMicRecordTap = { onMicRecordTap() },
                    onLearnRoomNoise = { onLearnNoiseTap() },
                    onToggleLiveMonitor = viewModel::toggleLiveMonitor,
                    onSelectMicModel = viewModel::selectMicModel,
                    onToggleAutoMaster = viewModel::toggleAutoMasterOnStop,
                    onAutoAdjust = viewModel::runAutoAdjustStudioMic,
                    onUpdateSettings = viewModel::updateSettings,
                    onSendToEditor = onSendAudioToVideoEditor?.let { sender ->
                        { viewModel.renderAndSendToVideoTimeline(sender) }
                    }
                )
                VoiceStudioTab.CLEANUP -> CleanupAndSilenceRack(
                    settings = state.settings,
                    silenceThresholdDb = state.silenceConfig.thresholdDb,
                    minPauseMs = state.silenceConfig.minPauseMs,
                    onUpdateSettings = viewModel::updateSettings,
                    onUpdateSilence = viewModel::updateSilenceConfig,
                    onRunSilenceRemove = viewModel::autoRemoveSilence
                )
                VoiceStudioTab.EQUALIZER -> EqualizerRack(
                    settings = state.settings,
                    onApplyPreset = viewModel::applyEqPreset,
                    onUpdateSettings = viewModel::updateSettings
                )
                VoiceStudioTab.DYNAMICS -> DynamicsRack(
                    settings = state.settings,
                    onUpdateSettings = viewModel::updateSettings
                )
                VoiceStudioTab.MULTITRACK -> MultiTrackDuckingRack(
                    settings = state.settings,
                    bgmTitle = state.bgmTitle,
                    bgmDurationMs = state.bgmDurationMs,
                    onPickBgm = { runCatching { bgmFilePicker.launch(arrayOf("audio/*")) } },
                    onClearBgm = viewModel::clearBgmTrack,
                    onUpdateSettings = viewModel::updateSettings
                )
                VoiceStudioTab.CREATIVE_FX -> CreativeFxRack(
                    settings = state.settings,
                    onUpdateSettings = viewModel::updateSettings
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ProVoiceoverStudioRack(
    hasVoiceLoaded: Boolean,
    isRecording: Boolean,
    isLearningRoomNoise: Boolean,
    liveMonitorEnabled: Boolean,
    isHeadsetConnected: Boolean,
    roomNoiseSummary: String?,
    isBusy: Boolean,
    recordingElapsedMs: Long,
    autoMasterOnStop: Boolean,
    lastAutoAnalysis: StudioVoiceAnalysis?,
    settings: VoiceDspSettings,
    onMicRecordTap: () -> Unit,
    onLearnRoomNoise: () -> Unit,
    onToggleLiveMonitor: (Boolean) -> Unit,
    onSelectMicModel: (StudioMicModel) -> Unit,
    onToggleAutoMaster: (Boolean) -> Unit,
    onAutoAdjust: () -> Unit,
    onUpdateSettings: ((VoiceDspSettings) -> VoiceDspSettings) -> Unit,
    onSendToEditor: (() -> Unit)?
) {
    DawRackCard("Pro Studio Mic Voiceover (Phone -> Studio Condenser)") {
        Text(
            text = "Transforms everyday mobile mic recordings into rich studio-grade condenser vocals with chest warmth, noise rejection & airy clarity.",
            color = DawMuted,
            fontSize = 11.5.sp
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioMicModel.entries.forEach { model ->
                val active = settings.studioMicModel == model
                Column(
                    modifier = Modifier
                        .width(142.dp)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) DawCyan.copy(alpha = 0.16f) else DawCard)
                        .border(1.2.dp, if (active) DawCyan else DawBorder, RoundedCornerShape(10.dp))
                        .clickable { onSelectMicModel(model) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("voice_studio_mic_${model.id}")
                ) {
                    Text(
                        text = model.displayName,
                        color = if (active) DawCyan else DawText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = model.subtitle,
                        color = DawMuted,
                        fontSize = 10.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onMicRecordTap,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecording) DawCrimson else DawCyan,
                    contentColor = if (isRecording) Color.White else Color(0xFF041016)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("voiceover_studio_record_button")
            ) {
                Icon(
                    if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isRecording) "Stop voiceover" else "Record studio voiceover",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isRecording) "Stop (${formatVoiceMs(recordingElapsedMs)})" else "Record Voiceover",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            OutlinedButton(
                onClick = onAutoAdjust,
                enabled = !isRecording && !isLearningRoomNoise && !isBusy,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("voice_auto_adjust_button")
            ) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = "Auto-Adjust studio settings", tint = DawCyan, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("Auto-Adjust", color = DawCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        // Learn Noise (2s) + Live Headphone Monitor Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onLearnRoomNoise,
                enabled = !isRecording && !isLearningRoomNoise && !isBusy,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("voice_studio_learn_noise_button")
            ) {
                if (isLearningRoomNoise) {
                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = DawAmber)
                    Spacer(Modifier.width(6.dp))
                    Text("Sampling 2s…", color = DawAmber, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                } else {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = "Learn 2s room noise", tint = DawAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Learn Noise (2s)", color = DawAmber, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                }
            }

            OutlinedButton(
                onClick = { onToggleLiveMonitor(!liveMonitorEnabled) },
                enabled = !isLearningRoomNoise && !isBusy,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("voice_studio_live_monitor_button")
            ) {
                Icon(
                    Icons.Rounded.Headphones,
                    contentDescription = "Toggle headphone live monitor",
                    tint = if (liveMonitorEnabled) DawEmerald else DawMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = when {
                        liveMonitorEnabled -> "Monitor ON"
                        isHeadsetConnected -> "Monitor OFF"
                        else -> "Plug Headset"
                    },
                    color = if (liveMonitorEnabled) DawEmerald else DawMuted,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp
                )
            }
        }

        if (!roomNoiseSummary.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(DawAmber.copy(alpha = 0.12f))
                    .border(1.dp, DawAmber.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("voice_room_noise_banner")
            ) {
                Text(text = roomNoiseSummary, color = DawAmber, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        if (lastAutoAnalysis != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(DawEmerald.copy(alpha = 0.14f))
                    .border(1.dp, DawEmerald.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("voice_auto_analysis_banner")
            ) {
                Text(
                    text = lastAutoAnalysis.summary,
                    color = DawEmerald,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        DawToggleRow(
            title = "Auto-Master After Recording",
            subtitle = "Automatically analyzes room noise & calibrates Studio Mic when recording stops",
            checked = autoMasterOnStop,
            onCheckedChange = onToggleAutoMaster
        )
        DawToggleRow(
            title = "98Hz AC / Fan Hum Cut",
            subtitle = "Clean steep high-pass filter removing ceiling fan & AC mains rumble",
            checked = settings.lowHumCutEnabled,
            onCheckedChange = { c -> onUpdateSettings { it.copy(lowHumCutEnabled = c) } }
        )
        DawToggleRow(
            title = "Hardware Acoustic Noise Cancel",
            subtitle = "Uses Android hardware NoiseSuppressor & EchoCanceler during mic capture",
            checked = settings.hardwareNoiseSuppression,
            onCheckedChange = { c -> onUpdateSettings { it.copy(hardwareNoiseSuppression = c) } }
        )
    }

    DawRackCard("Customize Studio Mic Controls") {
        DawSliderRow(
            label = "Tube Warmth & Body (Chest Richness)",
            valueText = "${(settings.warmthSaturation * 100).roundToInt()}%",
            value = settings.warmthSaturation,
            range = 0f..1f
        ) { v -> onUpdateSettings { it.copy(warmthSaturation = v, studioMicActive = true, bypassOriginal = false) } }

        DawSliderRow(
            label = "Condenser Clarity & Silk Air",
            valueText = "${(settings.airPresence * 100).roundToInt()}%",
            value = settings.airPresence,
            range = 0f..1f
        ) { v -> onUpdateSettings { it.copy(airPresence = v, studioMicActive = true, bypassOriginal = false) } }

        DawSliderRow(
            label = "Room & Fan Noise Clean",
            valueText = "${(settings.noiseReductionAmount * 100).roundToInt()}%",
            value = settings.noiseReductionAmount,
            range = 0f..1f
        ) { v -> onUpdateSettings { it.copy(noiseReductionAmount = v, studioMicActive = true, bypassOriginal = false) } }

        DawSliderRow(
            label = "Noise Gate Floor",
            valueText = "${settings.noiseGateThresholdDb.roundToInt()} dB",
            value = settings.noiseGateThresholdDb,
            range = -70f..-18f
        ) { v -> onUpdateSettings { it.copy(noiseGateThresholdDb = v, studioMicActive = true, bypassOriginal = false) } }

        DawSliderRow(
            label = "De-Esser (Tame Sharp S / Sh)",
            valueText = "${(settings.deEsserAmount * 100).roundToInt()}%",
            value = settings.deEsserAmount,
            range = 0f..1f
        ) { v -> onUpdateSettings { it.copy(deEsserAmount = v, studioMicActive = true, bypassOriginal = false) } }

        DawSliderRow(
            label = "Studio Compression Punch",
            valueText = "${"%.1f".format(settings.compRatio)}:1",
            value = settings.compRatio,
            range = 1f..8f
        ) { v -> onUpdateSettings { it.copy(compRatio = v, studioMicActive = true, bypassOriginal = false) } }

        DawToggleRow(
            title = "De-Reverb (Remove Room Echo)",
            subtitle = "Tightens reverberant bedroom/hall walls for booth-dry narration",
            checked = settings.deReverbEnabled,
            onCheckedChange = { c -> onUpdateSettings { it.copy(deReverbEnabled = c, studioMicActive = true, bypassOriginal = false) } }
        )
        DawToggleRow(
            title = "Broadcast Loudness Limiter (-1 dBFS)",
            subtitle = "Keeps vocals loud, polished and clip-free on phone speakers",
            checked = settings.limiterNormalizeEnabled,
            onCheckedChange = { c -> onUpdateSettings { it.copy(limiterNormalizeEnabled = c) } }
        )

        if (hasVoiceLoaded && onSendToEditor != null) {
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onSendToEditor,
                enabled = !isBusy && !isRecording,
                colors = ButtonDefaults.buttonColors(containerColor = DawCyan, contentColor = Color(0xFF041016)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("voice_send_to_timeline_button")
            ) {
                Icon(Icons.Rounded.Equalizer, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Use Studio Voiceover in Video Timeline", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun InteractiveVoiceWaveform(
    peaks: List<Float>,
    playheadFraction: Float,
    zoom: Float,
    selectedRegion: VoiceRegionSelection?,
    splitMarkers: List<Float>,
    isRecording: Boolean,
    isBusy: Boolean,
    liveVu: Float,
    onSeek: (Float) -> Unit,
    onSelectRegion: (VoiceRegionSelection?) -> Unit
) {
    val scrollState = rememberScrollState()
    var dragStartFrac by remember { mutableStateOf<Float?>(null) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF080C11))
            .border(1.dp, if (isRecording) DawCrimson else DawBorder, RoundedCornerShape(10.dp))
    ) {
        if (isBusy) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(color = DawCyan, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text("Processing audio...", color = DawMuted, fontSize = 12.sp)
            }
        } else if (isRecording) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FiberManualRecord, contentDescription = null, tint = DawCrimson, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("LIVE MIC RECORDING", color = DawCrimson, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { liveVu.coerceIn(0.05f, 1f) },
                    color = DawCyan,
                    trackColor = DawCard,
                    modifier = Modifier.width(180.dp).height(8.dp).clip(RoundedCornerShape(4.dp))
                )
            }
        } else if (peaks.isEmpty()) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = DawMuted.copy(alpha = 0.5f), modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(4.dp))
                Text("Upload MP3/WAV/M4A/OGG or tap Record Mic", color = DawMuted, fontSize = 12.sp)
                Text("Tap to scrub • Drag horizontally to select region", color = DawMuted.copy(alpha = 0.65f), fontSize = 10.sp)
            }
        } else {
            val canvasWidthDp = (340f * zoom.coerceIn(1f, 12f)).dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(scrollState)
            ) {
                Canvas(
                    modifier = Modifier
                        .width(canvasWidthDp)
                        .fillMaxHeight()
                        .pointerInput(peaks.size) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onSelectRegion(null)
                                onSeek(frac)
                            }
                        }
                        .pointerInput(peaks.size) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    dragStartFrac = frac
                                    onSelectRegion(VoiceRegionSelection(frac, frac))
                                },
                                onHorizontalDrag = { change, _ ->
                                    val start = dragStartFrac ?: return@detectHorizontalDragGestures
                                    val cur = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    onSelectRegion(VoiceRegionSelection(start, cur))
                                    change.consume()
                                },
                                onDragEnd = { dragStartFrac = null },
                                onDragCancel = { dragStartFrac = null }
                            )
                        }
                ) {
                    val midY = size.height / 2f
                    // Center axis
                    drawLine(
                        color = DawBorder.copy(alpha = 0.6f),
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 1f
                    )

                    // Region selection highlight
                    selectedRegion?.takeIf { it.isValid }?.let { reg ->
                        val leftX = reg.minFraction * size.width
                        val rightX = reg.maxFraction * size.width
                        drawRect(
                            color = DawCyan.copy(alpha = 0.22f),
                            topLeft = Offset(leftX, 0f),
                            size = Size(rightX - leftX, size.height)
                        )
                        drawLine(DawCyan, Offset(leftX, 0f), Offset(leftX, size.height), strokeWidth = 2f)
                        drawLine(DawCyan, Offset(rightX, 0f), Offset(rightX, size.height), strokeWidth = 2f)
                    }

                    // Waveform bars
                    val barCount = peaks.size
                    val stepX = size.width / barCount.coerceAtLeast(1)
                    val barW = (stepX * 0.68f).coerceIn(1.5f, 6f)
                    for (i in peaks.indices) {
                        val frac = i.toFloat() / barCount
                        val x = i * stepX + stepX * 0.5f
                        val halfH = (peaks[i] * (size.height * 0.44f)).coerceAtLeast(2f)
                        val barColor = if (frac <= playheadFraction) DawCyan else Color(0xFF3B82F6).copy(alpha = 0.72f)
                        drawLine(
                            color = barColor,
                            start = Offset(x, midY - halfH),
                            end = Offset(x, midY + halfH),
                            strokeWidth = barW
                        )
                    }

                    // Split markers
                    splitMarkers.forEach { markerFrac ->
                        val mx = markerFrac * size.width
                        drawLine(DawAmber, Offset(mx, 0f), Offset(mx, size.height), strokeWidth = 2.5f)
                    }

                    // Playhead line
                    val px = playheadFraction.coerceIn(0f, 1f) * size.width
                    drawLine(Color.White, Offset(px, 0f), Offset(px, size.height), strokeWidth = 3f)
                    drawCircle(DawCyan, radius = 5.5f, center = Offset(px, 7f))
                }
            }
        }
    }
}

@Composable
private fun CleanupAndSilenceRack(
    settings: VoiceDspSettings,
    silenceThresholdDb: Float,
    minPauseMs: Int,
    onUpdateSettings: ((VoiceDspSettings) -> VoiceDspSettings) -> Unit,
    onUpdateSilence: ((com.example.model.VoiceSilenceConfig) -> com.example.model.VoiceSilenceConfig) -> Unit,
    onRunSilenceRemove: () -> Unit
) {
    DawRackCard("Noise Reduction & Voice Cleanup") {
        DawSliderRow(
            label = "Noise Gate Threshold",
            valueText = "${settings.noiseGateThresholdDb.roundToInt()} dB",
            value = settings.noiseGateThresholdDb,
            range = -70f..-18f,
            onChange = { v -> onUpdateSettings { it.copy(noiseGateThresholdDb = v) } }
        )
        DawSliderRow(
            label = "Hum & Hiss Reduction",
            valueText = "${(settings.noiseReductionAmount * 100).roundToInt()}%",
            value = settings.noiseReductionAmount,
            range = 0f..1f,
            onChange = { v -> onUpdateSettings { it.copy(noiseReductionAmount = v) } }
        )
        DawSliderRow(
            label = "De-Esser (5–8 kHz Sibilance)",
            valueText = "${(settings.deEsserAmount * 100).roundToInt()}%",
            value = settings.deEsserAmount,
            range = 0f..1f,
            onChange = { v -> onUpdateSettings { it.copy(deEsserAmount = v) } }
        )
        DawToggleRow(
            title = "De-Reverb / Room Echo Reduction",
            subtitle = "Attenuates reflective room tail for tight dry vocals",
            checked = settings.deReverbEnabled,
            onCheckedChange = { c -> onUpdateSettings { it.copy(deReverbEnabled = c) } }
        )
    }

    DawRackCard("Auto-Remove Silence (Dead Air Cutter)") {
        DawSliderRow(
            label = "Silence Threshold",
            valueText = "${silenceThresholdDb.roundToInt()} dB",
            value = silenceThresholdDb,
            range = -60f..-18f,
            onChange = { v -> onUpdateSilence { it.copy(thresholdDb = v) } }
        )
        DawSliderRow(
            label = "Minimum Pause Duration",
            valueText = "$minPauseMs ms",
            value = minPauseMs.toFloat(),
            range = 200f..1500f,
            onChange = { v -> onUpdateSilence { it.copy(minPauseMs = v.roundToInt()) } }
        )
        Button(
            onClick = onRunSilenceRemove,
            colors = ButtonDefaults.buttonColors(containerColor = DawCyan, contentColor = Color(0xFF041016)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("voice_run_auto_silence_button")
        ) {
            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Scan & Cut Dead Air", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EqualizerRack(
    settings: VoiceDspSettings,
    onApplyPreset: (VoiceEqPreset) -> Unit,
    onUpdateSettings: ((VoiceDspSettings) -> VoiceDspSettings) -> Unit
) {
    DawRackCard("1-Click Voice Presets") {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VoiceEqPreset.entries.forEach { preset ->
                val active = settings.activePreset == preset
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) DawCyan else DawCard)
                        .border(1.dp, if (active) DawCyan else DawBorder, RoundedCornerShape(10.dp))
                        .clickable { onApplyPreset(preset) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("voice_preset_${preset.id}")
                ) {
                    Text(
                        text = preset.displayName,
                        color = if (active) Color(0xFF041016) else DawText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    DawRackCard("5-Band Parametric Voice Equalizer") {
        DawSliderRow("Bass (100 Hz)", formatDb(settings.eqBassDb), settings.eqBassDb, -12f..12f) { v ->
            onUpdateSettings { it.copy(eqBassDb = v) }
        }
        DawSliderRow("Low-Mid (350 Hz)", formatDb(settings.eqLowMidDb), settings.eqLowMidDb, -12f..12f) { v ->
            onUpdateSettings { it.copy(eqLowMidDb = v) }
        }
        DawSliderRow("Mid (1 kHz)", formatDb(settings.eqMidDb), settings.eqMidDb, -12f..12f) { v ->
            onUpdateSettings { it.copy(eqMidDb = v) }
        }
        DawSliderRow("High-Mid (3.5 kHz)", formatDb(settings.eqHighMidDb), settings.eqHighMidDb, -12f..12f) { v ->
            onUpdateSettings { it.copy(eqHighMidDb = v) }
        }
        DawSliderRow("Treble (10 kHz)", formatDb(settings.eqTrebleDb), settings.eqTrebleDb, -12f..12f) { v ->
            onUpdateSettings { it.copy(eqTrebleDb = v) }
        }
    }
}

@Composable
private fun DynamicsRack(
    settings: VoiceDspSettings,
    onUpdateSettings: ((VoiceDspSettings) -> VoiceDspSettings) -> Unit
) {
    DawRackCard("Studio Dynamics Compressor") {
        DawSliderRow("Threshold", "${settings.compThresholdDb.roundToInt()} dB", settings.compThresholdDb, -40f..0f) { v ->
            onUpdateSettings { it.copy(compThresholdDb = v) }
        }
        DawSliderRow("Ratio", "${"%.1f".format(settings.compRatio)}:1", settings.compRatio, 1f..12f) { v ->
            onUpdateSettings { it.copy(compRatio = v) }
        }
        DawSliderRow("Attack", "${settings.compAttackMs.roundToInt()} ms", settings.compAttackMs, 1f..80f) { v ->
            onUpdateSettings { it.copy(compAttackMs = v) }
        }
        DawSliderRow("Release", "${settings.compReleaseMs.roundToInt()} ms", settings.compReleaseMs, 20f..500f) { v ->
            onUpdateSettings { it.copy(compReleaseMs = v) }
        }
        DawToggleRow(
            title = "Master Limiter & Loudness Normalize",
            subtitle = "Boosts broadcast loudness to -1.0 dBFS with zero clipping",
            checked = settings.limiterNormalizeEnabled,
            onCheckedChange = { c -> onUpdateSettings { it.copy(limiterNormalizeEnabled = c) } }
        )
    }
}

@Composable
private fun MultiTrackDuckingRack(
    settings: VoiceDspSettings,
    bgmTitle: String?,
    bgmDurationMs: Long,
    onPickBgm: () -> Unit,
    onClearBgm: () -> Unit,
    onUpdateSettings: ((VoiceDspSettings) -> VoiceDspSettings) -> Unit
) {
    DawRackCard("Multi-Track Mixer & Auto-Ducking") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bgmTitle ?: "No BGM / SFX Track Loaded",
                    color = DawText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (bgmTitle != null) "Loops seamlessly • ${formatVoiceMs(bgmDurationMs)}" else "Add background music or sound effects",
                    color = DawMuted,
                    fontSize = 11.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onPickBgm,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("voice_add_bgm_button")
                ) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = DawCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (bgmTitle == null) "Add BGM" else "Replace", color = DawText, fontSize = 12.sp)
                }
                if (bgmTitle != null) {
                    IconButton(onClick = onClearBgm) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove BGM", tint = DawCrimson)
                    }
                }
            }
        }

        DawSliderRow("Main Voice Volume", "${(settings.voiceVolume * 100).roundToInt()}%", settings.voiceVolume, 0f..2f) { v ->
            onUpdateSettings { it.copy(voiceVolume = v) }
        }
        DawSliderRow("Background Music (BGM)", "${(settings.bgmVolume * 100).roundToInt()}%", settings.bgmVolume, 0f..1.5f) { v ->
            onUpdateSettings { it.copy(bgmVolume = v) }
        }
        DawToggleRow(
            title = "Smart Auto-Ducking",
            subtitle = "Automatically dips BGM under speech and swells back during pauses",
            checked = settings.autoDuckingEnabled,
            onCheckedChange = { c -> onUpdateSettings { it.copy(autoDuckingEnabled = c) } }
        )
    }
}

@Composable
private fun CreativeFxRack(
    settings: VoiceDspSettings,
    onUpdateSettings: ((VoiceDspSettings) -> VoiceDspSettings) -> Unit
) {
    DawRackCard("Reverb, Echo, Pitch & Playback Speed") {
        DawSliderRow("Reverb Room Size", "${(settings.reverbRoomSize * 100).roundToInt()}%", settings.reverbRoomSize, 0f..1f) { v ->
            onUpdateSettings { it.copy(reverbRoomSize = v) }
        }
        DawSliderRow("Reverb Wet Mix", "${(settings.reverbWet * 100).roundToInt()}%", settings.reverbWet, 0f..1f) { v ->
            onUpdateSettings { it.copy(reverbWet = v) }
        }
        DawSliderRow("Echo Delay", "${settings.echoDelayMs.roundToInt()} ms", settings.echoDelayMs, 60f..650f) { v ->
            onUpdateSettings { it.copy(echoDelayMs = v) }
        }
        DawSliderRow("Echo Wet Mix", "${(settings.echoWet * 100).roundToInt()}%", settings.echoWet, 0f..1f) { v ->
            onUpdateSettings { it.copy(echoWet = v) }
        }
        DawSliderRow("Pitch Shift", "${if (settings.pitchSemitones >= 0) "+" else ""}${"%.1f".format(settings.pitchSemitones)} st", settings.pitchSemitones, -12f..12f) { v ->
            onUpdateSettings { it.copy(pitchSemitones = v) }
        }
        DawSliderRow("Playback Speed", "${"%.2f".format(settings.playbackSpeed)}x", settings.playbackSpeed, 0.5f..2.0f) { v ->
            onUpdateSettings { it.copy(playbackSpeed = v) }
        }
    }
}

@Composable
private fun VoiceExportCard(
    format: VoiceExportFormat,
    exportState: VoiceExportState,
    onSelectFormat: (VoiceExportFormat) -> Unit,
    onStartExport: () -> Unit,
    onDismiss: () -> Unit,
    onShare: (String) -> Unit,
    onSendToEditor: ((uriString: String, title: String) -> Unit)?
) {
    Surface(
        color = DawCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .border(1.dp, DawCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Cloud Studio Render & Export", color = DawText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Export", tint = DawMuted)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoiceExportFormat.entries.forEach { fmt ->
                    val active = fmt == format
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) DawCyan.copy(alpha = 0.2f) else DawSurface)
                            .border(1.dp, if (active) DawCyan else DawBorder, RoundedCornerShape(10.dp))
                            .clickable { onSelectFormat(fmt) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(fmt.displayName, color = if (active) DawCyan else DawText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            when (exportState) {
                VoiceExportState.Idle -> {
                    Button(
                        onClick = onStartExport,
                        colors = ButtonDefaults.buttonColors(containerColor = DawCyan, contentColor = Color(0xFF041016)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("voice_render_export_button")
                    ) {
                        Icon(Icons.Rounded.Equalizer, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Render & Save High-Quality ${format.extension.uppercase()}", fontWeight = FontWeight.Bold)
                    }
                }
                is VoiceExportState.Exporting -> {
                    Text(exportState.stage, color = DawCyan, fontSize = 12.sp)
                    LinearProgressIndicator(
                        progress = { exportState.progressPercent / 100f },
                        color = DawCyan,
                        trackColor = DawSurface,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                    )
                }
                is VoiceExportState.Success -> {
                    Text(
                        text = "Saved ${exportState.fileName} (${exportState.sizeBytes / 1024} KB)",
                        color = DawEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onShare(exportState.shareUriString) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = DawCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share", color = DawText, fontSize = 12.sp)
                        }
                        if (onSendToEditor != null) {
                            Button(
                                onClick = { onSendToEditor(exportState.fileUriString, exportState.fileName) },
                                colors = ButtonDefaults.buttonColors(containerColor = DawCyan, contentColor = Color(0xFF041016)),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Use in Video", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
                is VoiceExportState.Error -> {
                    Text(exportState.message, color = DawCrimson, fontSize = 12.sp)
                    OutlinedButton(onClick = onStartExport) { Text("Retry Export", color = DawText) }
                }
            }
        }
    }
}

@Composable
private fun DawRackCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = DawSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DawBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = DawText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            content()
        }
    }
}

@Composable
private fun DawSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = DawMuted, fontSize = 12.sp)
            Text(valueText, color = DawCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = DawCyan,
                activeTrackColor = DawCyan,
                inactiveTrackColor = DawCard
            ),
            modifier = Modifier.height(30.dp)
        )
    }
}

@Composable
private fun DawToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = DawText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = DawMuted, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF041016),
                checkedTrackColor = DawCyan,
                uncheckedThumbColor = DawMuted,
                uncheckedTrackColor = DawCard
            )
        )
    }
}

@Composable
private fun DawActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val bg = when {
        !enabled -> DawCard.copy(alpha = 0.5f)
        accent -> DawCyan.copy(alpha = 0.2f)
        else -> DawCard
    }
    val borderColor = if (accent && enabled) DawCyan else DawBorder
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (!enabled) DawMuted.copy(alpha = 0.4f) else if (accent) DawCyan else DawText,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            color = if (!enabled) DawMuted.copy(alpha = 0.4f) else if (accent) DawCyan else DawText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun formatDb(db: Float): String {
    val prefix = if (db > 0.05f) "+" else ""
    return "$prefix${"%.1f".format(db)} dB"
}

private fun formatVoiceMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val tenths = ((ms % 1000L) / 100L).coerceAtLeast(0L)
    return "%02d:%02d.%d".format(mins, secs, tenths)
}
