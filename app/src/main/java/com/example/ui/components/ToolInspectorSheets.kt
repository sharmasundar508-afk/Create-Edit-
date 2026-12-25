package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.media.AudioVolumeEnvelope
import com.example.model.AudioAutomationTarget
import com.example.model.AudioTrackItem
import com.example.model.BgRemovalConfig
import com.example.model.CameraTrackingConfig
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
import com.example.model.ColorGradingConfig
import com.example.model.ColorLutPreset
import com.example.model.CropAspectPreset
import com.example.model.DrawBrushStyle
import com.example.model.EditorTool
import com.example.model.KeyframeEasingGraph
import com.example.model.MaskShape
import com.example.model.MotionBlurConfig
import com.example.model.OverlayBlendMode
import com.example.model.OverlayClipSegment
import com.example.model.QualityEnhanceConfig
import com.example.model.QualityEnhancePreset
import com.example.model.RelightConfig
import com.example.model.RetouchConfig
import com.example.model.SpeedCurveConfig
import com.example.model.StabilizationPreset
import com.example.model.StickerOverlayItem
import com.example.model.StickerPreset
import com.example.model.StudioProject
import com.example.model.TextBubblePreset
import com.example.model.TextOverlayItem
import com.example.model.TransitionConfig
import com.example.model.TransitionEasing
import com.example.model.TransitionPreset
import com.example.model.TtsVoiceStyle
import com.example.model.VideoEffectClip
import com.example.model.VideoEffectType
import com.example.model.VisualEffectPreset
import kotlinx.coroutines.flow.StateFlow
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VideoStageDark
import com.example.ui.theme.VioletEffect
import java.util.Locale
import kotlin.math.roundToInt

data class ProExpansionToolCallbacks(
    val onOpticalFlowChange: (com.example.model.OpticalFlowConfig) -> Unit = {},
    val isSpeechListening: Boolean = false,
    val speechPartialText: String = "",
    val speechLanguage: com.example.model.SpeechCaptionLanguage = com.example.model.SpeechCaptionLanguage.HINGLISH,
    val isTranscribingVideo: Boolean = false,
    val captionProgressLabel: String? = null,
    val isTranslatingCaptions: Boolean = false,
    val onTranscribeVideoAudio: (
        com.example.model.SpeechCaptionLanguage,
        Int,
        com.example.model.CaptionVisualStyle,
        TextBubblePreset,
        com.example.model.CaptionAudioSourceMode,
        Boolean
    ) -> Unit = { _, _, _, _, _, _ -> },
    val onTranslateCaptions: (com.example.model.SpeechCaptionLanguage) -> Unit = {},
    val onMatchPreviousClip: (() -> Unit)? = null,
    val onApplyGradeToAllClips: (() -> Unit)? = null,
    val onSelectSpeechLanguage: (com.example.model.SpeechCaptionLanguage) -> Unit = {},
    val onToggleSpeechRecognition: () -> Unit = {},
    val onImportSrt: () -> Unit = {},
    val onExportSrt: () -> Unit = {},
    val onImportCustomFont: () -> Unit = {},
    val onImportAnimatedGif: () -> Unit = {},
    val onAddExtraAudioTrack: () -> Unit = {},
    val onUpdateExtraAudioTrack: (com.example.model.AdditionalAudioTrack) -> Unit = {},
    val onDeleteExtraAudioTrack: (String) -> Unit = {},
    val onUpsertTextKeyframe: (() -> Unit)? = null,
    val onDeleteTextKeyframe: (() -> Unit)? = null,
    val onJumpTextKeyframe: ((Boolean) -> Unit)? = null,
    val onApplyTextKeyframePreset: ((String) -> Unit)? = null,
    val onClearTextKeyframes: (() -> Unit)? = null,
    val onAddMaskKeyframe: () -> Unit = {},
    val onClearMaskKeyframes: () -> Unit = {},
    val onAddColorGradeKeyframe: (() -> Unit)? = null,
    val onClearColorGradeKeyframes: (() -> Unit)? = null,
    val onUpdateClipBlendMode: (OverlayBlendMode) -> Unit = {},
    val onAutoSyncClipsToBeats: () -> Unit = {},
    val onAutoSyncExtraAudioTrack: (String) -> Unit = {},
    val onUpsertEffectKeyframe: () -> Unit = {},
    val onDeleteEffectKeyframe: () -> Unit = {},
    val onJumpEffectKeyframe: (Boolean) -> Unit = {},
    val onApplyEffectKeyframePreset: (String) -> Unit = {},
    val onClearEffectKeyframes: () -> Unit = {},
    val isRunningBeatSync: Boolean = false,
    val beatSyncSensitivity: Float = 0.65f,
    val beatSyncAutoTransitions: Boolean = true,
    val estimatedBpm: Int? = null,
    val lastBeatSyncSummary: String? = null,
    val onBeatSyncSensitivityChange: (Float) -> Unit = {},
    val onToggleBeatSyncAutoTransitions: (Boolean) -> Unit = {},
    val onSnapExtraAudioTrackToPlayhead: (String) -> Unit = {},
    val onAutoDuckBgm: () -> Unit = {},
    val onOpenFullColorGrading: () -> Unit = {},
    val selectedExtraAudioTrackId: String? = null,
    val onSelectExtraAudioTrack: (String) -> Unit = {},
    val onApplyAudioFadeDurations: (Long, Long, Boolean) -> Unit = { _, _, _ -> },
    val onOpenExtraTrackKeyframes: (String) -> Unit = {},
    val onOpenAudioKeyframesForTarget: (AudioAutomationTarget) -> Unit = {},
    val onOpenAutoCaptionsFromMixer: () -> Unit = {},
    val voiceoverStudioSettings: com.example.model.VoiceDspSettings = com.example.model.VoiceDspSettings.studioVoiceoverDefault(),
    val voiceoverAutoMaster: Boolean = true,
    val voiceoverHasRecordedTake: Boolean = false,
    val voiceoverRawCompareActive: Boolean = false,
    val isProcessingVoiceoverMaster: Boolean = false,
    val voiceoverAnalysisSummary: String? = null,
    val onSelectVoiceoverMicModel: (com.example.model.StudioMicModel) -> Unit = {},
    val onToggleVoiceoverAutoMaster: (Boolean) -> Unit = {},
    val onUpdateVoiceoverStudioSettings: ((com.example.model.VoiceDspSettings) -> com.example.model.VoiceDspSettings) -> Unit = {},
    val onRunVoiceoverAutoAdjust: () -> Unit = {},
    val onApplyCustomVoiceoverMix: () -> Unit = {},
    val onToggleVoiceoverRawCompare: () -> Unit = {},
    val onOpenVoiceStudioFromRecorder: () -> Unit = {},
    val isLearningRoomNoise: Boolean = false,
    val voiceoverLiveMonitorEnabled: Boolean = false,
    val isHeadsetConnectedForMonitor: Boolean = false,
    val onLearnRoomNoise: () -> Unit = {},
    val onToggleVoiceoverLiveMonitor: (Boolean) -> Unit = {},
    val onToggleVoiceoverAutoDuckBgm: (Boolean) -> Unit = {},
    val hasExistingCaptions: Boolean = false,
    val onRestyleAllCaptions: (com.example.model.CaptionVisualStyle, Boolean) -> Unit = { _, _ -> },
    val cleanCaptionFillers: Boolean = true,
    val onToggleCleanCaptionFillers: (Boolean) -> Unit = {},
    val trimMode: com.example.model.TrimMode = com.example.model.TrimMode.TRIM,
    val onSelectTrimMode: (com.example.model.TrimMode) -> Unit = {},
    val onSlipClipWindow: (Long) -> Unit = {},
    val onSlideClipPosition: (Int) -> Unit = {},
    val onAutoTrackMask: () -> Unit = {},
    val isAnalyzingSilence: Boolean = false,
    val silenceCutSummary: String? = null,
    val onAutoCutSilences: (Float, Long) -> Unit = { _, _ -> },
    val loudnessStandard: com.example.media.LoudnessTargetStandard = com.example.media.LoudnessTargetStandard.OFF,
    val loudnessAnalysisSummary: String? = null,
    val onApplyLoudnessStandard: (com.example.media.LoudnessTargetStandard) -> Unit = {},
    val voiceCloneProfile: com.example.media.VoiceTimbreCloneProfile? = null,
    val onCalibrateVoiceClone: () -> Unit = {}
)

data class CreativeInspectorCallbacks(
    val onSpeedCurveChange: (SpeedCurveConfig) -> Unit = {},
    val onUpdateClipAnimation: (ClipAnimationConfig) -> Unit = {},
    val onUpdateClipStyle: (ClipStyleConfig) -> Unit = {},
    val onUpdateClipBgRemoval: (BgRemovalConfig) -> Unit = {},
    val onOpenChromaKey: () -> Unit = {},
    val onUpdateClipRetouch: (RetouchConfig) -> Unit = {},
    val onUpdateClipVoiceFx: (ClipVoiceFxConfig) -> Unit = {},
    val onToggleAudioOnlyReverse: () -> Unit = {},
    val onUpdateClipMotionBlur: (MotionBlurConfig) -> Unit = {},
    val onUpdateClipCameraTracking: (CameraTrackingConfig) -> Unit = {},
    val onUpdateClipRelight: (RelightConfig) -> Unit = {},
    val onSelectEasingGraph: (KeyframeEasingGraph) -> Unit = {},
    val onSelectOverlayBlendMode: (OverlayBlendMode) -> Unit = {},
    val onUpdateOverlayChromaKey: ((ChromaKeyConfig) -> ChromaKeyConfig) -> Unit = {},
    val onSelectOverlayFilter: (ColorFilterPreset, Float) -> Unit = { _, _ -> },
    val onUpdateOverlayColorGrade: ((ColorGradingConfig) -> ColorGradingConfig) -> Unit = {},
    val onSelectDrawBrush: (DrawBrushStyle) -> Unit = {},
    val onSelectDrawColor: (Long) -> Unit = {},
    val onDrawStrokeWidthChange: (Float) -> Unit = {},
    val onUndoDrawStroke: () -> Unit = {},
    val onClearDrawStrokes: () -> Unit = {},
    val onAddVectorShape: (com.example.model.VectorShapeKind) -> Unit = {},
    val onUndoVectorShape: () -> Unit = {},
    val onExtractAudio: () -> Unit = {},
    val onOpenVoiceover: () -> Unit = {},
    val onOpenBeats: () -> Unit = {},
    val onAutoDetectBeats: () -> Unit = {},
    val onToggleBeatAtPlayhead: () -> Unit = {},
    val onClearBeats: () -> Unit = {},
    val onStartVoiceover: () -> Unit = {},
    val onStopVoiceover: () -> Unit = {},
    val onOpenAutoCaptions: () -> Unit = {},
    val onOpenTextToSpeech: () -> Unit = {},
    val onOpenAutoLyrics: () -> Unit = {},
    val onGenerateAutoCaptions: (String, Int, TextBubblePreset, Boolean) -> Unit = { _, _, _, _ -> },
    val onSynthesizeTts: (String, TtsVoiceStyle) -> Unit = { _, _ -> },
    val onGenerateAutoLyrics: (String) -> Unit = {},
    val onOpen3DStudio: () -> Unit = {},
    val onUpdateProUltraEffects: ((com.example.model.ProUltraClipEffects) -> com.example.model.ProUltraClipEffects) -> Unit = {},
    val onSyncOverlayAudio: () -> Unit = {},
    val onApplyBeatReactiveToAll: (com.example.model.BeatReactiveVfxConfig) -> Unit = {},
    val onAddBehindSubjectTitle: (String, com.example.model.AeTextPreset) -> Unit = { _, _ -> },
    val onRunAiDirector: (String, Boolean) -> Unit = { _, _ -> },
    val onSetSocialSafeZone: (com.example.model.SocialSafeZonePlatform) -> Unit = {},
    val onUpdateOverlayPlanarPin: ((com.example.model.PlanarPinConfig) -> com.example.model.PlanarPinConfig) -> Unit = {},
    val onSetOverlayTrackIndex: (Int) -> Unit = {},
    val onToggleOverlayLock: () -> Unit = {},
    val onToggleOverlayHidden: () -> Unit = {},
    val onToggleOverlaySolo: () -> Unit = {}
)

@Composable
fun ActiveToolInspectorPanel(
    activeTool: EditorTool,
    project: StudioProject,
    clips: List<ClipSegment>,
    selectedClip: ClipSegment?,
    selectedOverlay: OverlayClipSegment? = null,
    selectedTextOverlay: TextOverlayItem? = null,
    selectedEffectClip: VideoEffectClip? = null,
    selectedSticker: StickerOverlayItem? = null,
    bypassAllEffects: Boolean = false,
    colorCompareHold: Boolean = false,
    colorSplitWipePos: Float? = null,
    showRgbHistogram: Boolean = false,
    isChromaEyedropperActive: Boolean = false,
    playheadMsFlow: StateFlow<Long>,
    activeTransitionAfterClipId: String?,
    transitionCategory: String,
    audioAutomationTarget: AudioAutomationTarget,
    projectAudioTitle: String?,
    projectAudioVolume: Float,
    effectSearchQuery: String,
    effectCategory: String,
    audioSearchQuery: String,
    audioLibrary: List<AudioTrackItem>,
    previewingAudioId: String?,
    stabilizingClipId: String? = null,
    stabilizationProgress: Float = 0f,
    assistants3D: com.example.model.Assistants3DState = com.example.model.Assistants3DState(),
    isRunningAiDirector: Boolean = false,
    lastDirectorSummary: String? = null,
    onClose: () -> Unit,
    onSelectMaskShape: (MaskShape) -> Unit = {},
    onUpdateClipMask: (String?, String, (ClipMaskConfig) -> ClipMaskConfig) -> Unit = { _, _, _ -> },
    onResetClipMask: () -> Unit = {},
    onSelectCropAspectPreset: (CropAspectPreset) -> Unit = {},
    onRotateClip90: () -> Unit = {},
    onToggleClipFlipH: () -> Unit = {},
    onToggleClipFlipV: () -> Unit = {},
    onUpdateClipCrop: (String?, String, (ClipCropTransformConfig) -> ClipCropTransformConfig) -> Unit = { _, _, _ -> },
    onResetClipCrop: () -> Unit = {},
    onUpdateClipAudioCleanup: (String?, String, (ClipAudioCleanupConfig) -> ClipAudioCleanupConfig) -> Unit = { _, _, _ -> },
    onUpdateClipOpacity: (Float) -> Unit = {},
    onSelectCanvasBgMode: (CanvasBackgroundMode) -> Unit = {},
    onSelectCanvasBgColor: (Long) -> Unit = {},
    onSelectEnhancePreset: (QualityEnhancePreset) -> Unit = {},
    onUpdateEnhanceConfig: ((QualityEnhanceConfig) -> QualityEnhanceConfig) -> Unit = {},
    onApplyEnhanceToAllClips: () -> Unit = {},
    onToggleAutoEnhanceExport: (Boolean) -> Unit = {},
    onUpdateColorGrading: (String?, String, (ColorGradingConfig) -> ColorGradingConfig) -> Unit = { _, _, _ -> },
    onResetColorGrading: () -> Unit = {},
    onSetColorCompareHold: (Boolean) -> Unit = {},
    onSetColorSplitWipe: (Float?) -> Unit = {},
    onToggleRgbHistogram: () -> Unit = {},
    onPickCubeLut: () -> Unit = {},
    onSpeedChange: (Float) -> Unit,
    onToggleStabilization: (Boolean) -> Unit = {},
    onSelectStabilizationPreset: (StabilizationPreset) -> Unit = {},
    onStabilizationStrengthChange: (Float) -> Unit = {},
    onStabilizationCropChange: (Float) -> Unit = {},
    onToggleStabilizationHorizonLock: (Boolean) -> Unit = {},
    onReanalyzeStabilization: () -> Unit = {},
    onUpsertTransformKeyframe: (Float, Float, Float, Float, Float, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteTransformKeyframe: () -> Unit = {},
    onJumpTransformKeyframe: (Boolean) -> Unit = {},
    onApplyTransformPreset: (String) -> Unit = {},
    onAddPipMedia: () -> Unit = {},
    onStackCurrentClipAsPip: () -> Unit = {},
    onSelectOverlay: (String) -> Unit = {},
    onUpdateOverlayTransform: (Float?, Float?, Float?, Float?, Boolean) -> Unit = { _, _, _, _, _ -> },
    onApplyOverlayLayoutPreset: (String) -> Unit = {},
    onUpdateOverlayTiming: (Long?, Long?, Boolean) -> Unit = { _, _, _ -> },
    onToggleOverlayMute: () -> Unit = {},
    onBringOverlayToFront: () -> Unit = {},
    onDeleteOverlay: () -> Unit = {},
    onAddTextOverlay: (String) -> Unit = {},
    onSelectTextOverlay: (String) -> Unit = {},
    onUpdateTextOverlay: (String?, String, (TextOverlayItem) -> TextOverlayItem) -> Unit = { _, _, _ -> },
    onUpdateTextOverlayTiming: (String, Long?, Long?, Boolean) -> Unit = { _, _, _, _ -> },
    onDuplicateTextOverlay: () -> Unit = {},
    onSplitTextOverlay: () -> Unit = {},
    onDeleteTextOverlay: () -> Unit = {},
    onToggleBypassAllEffects: () -> Unit = {},
    onAddVideoEffectClip: (VideoEffectType) -> Unit = {},
    onSelectVideoEffectClip: (String) -> Unit = {},
    onUpdateVideoEffectClip: (String?, String, (VideoEffectClip) -> VideoEffectClip) -> Unit = { _, _, _ -> },
    onDuplicateVideoEffectClip: () -> Unit = {},
    onSplitVideoEffectClip: () -> Unit = {},
    onDeleteVideoEffectClip: () -> Unit = {},
    onAddPresetSticker: (StickerPreset) -> Unit = {},
    onPickCustomSticker: () -> Unit = {},
    onSelectSticker: (String) -> Unit = {},
    onUpdateSticker: (String?, String, (StickerOverlayItem) -> StickerOverlayItem) -> Unit = { _, _, _ -> },
    onAddStickerKeyframe: () -> Unit = {},
    onClearStickerKeyframes: () -> Unit = {},
    onBringStickerForward: () -> Unit = {},
    onSendStickerBackward: () -> Unit = {},
    onDuplicateSticker: () -> Unit = {},
    onSplitSticker: () -> Unit = {},
    onDeleteSticker: () -> Unit = {},
    onTrimChange: (Long, Long) -> Unit,
    onChromaUpdate: ((ChromaKeyConfig) -> ChromaKeyConfig) -> Unit,
    onToggleChromaEyedropper: (Boolean) -> Unit = {},
    onPickChromaColorHex: (Long, Boolean) -> Unit = { _, _ -> },
    onEffectSearchChange: (String) -> Unit,
    onEffectCategoryChange: (String) -> Unit,
    onSelectEffect: (VisualEffectPreset) -> Unit,
    onSelectFilter: (ColorFilterPreset, Float?) -> Unit,
    onTransitionCategoryChange: (String) -> Unit,
    onSelectTransitionJunction: (String) -> Unit,
    onSelectTransition: (String, TransitionPreset, Long?, TransitionEasing?, Float?, Float?) -> Unit,
    onApplyTransitionToAll: (TransitionConfig) -> Unit,
    onPreviewTransition: (String) -> Unit,
    onSplitClip: () -> Unit,
    onAddClip: () -> Unit,
    onAudioAutomationTargetChange: (AudioAutomationTarget) -> Unit,
    onSeekTo: (Long) -> Unit,
    onUpsertVolumeKeyframe: (Float, Boolean) -> Unit,
    onDeleteVolumeKeyframe: () -> Unit,
    onJumpVolumeKeyframe: (Boolean) -> Unit,
    onApplyVolumePreset: (String) -> Unit,
    onOpenAudioLibrary: () -> Unit,
    onOpenVolumeKeyframes: () -> Unit,
    onClipAudioChange: (Float?, Boolean?, Boolean?, Boolean?) -> Unit,
    onAudioSearchChange: (String) -> Unit,
    onPreviewAudio: (AudioTrackItem) -> Unit,
    onAttachAudio: (AudioTrackItem) -> Unit,
    onRemoveAudio: () -> Unit,
    onBackgroundVolumeChange: (Float) -> Unit,
    onNudgeAudioOffset: (Long) -> Unit = {},
    onSnapAudioOffsetToPlayhead: () -> Unit = {},
    onResetAudioOffset: () -> Unit = {},
    onImportDeviceAudio: () -> Unit,
    drawBrushStyle: DrawBrushStyle = DrawBrushStyle.PEN,
    drawColorHex: Long = 0xFF00E5FFL,
    drawStrokeWidthDp: Float = 4f,
    isRecordingVoiceover: Boolean = false,
    voiceoverDurationMs: Long = 0L,
    voiceoverMicLevel: Float = 0f,
    isSynthesizingTts: Boolean = false,
    creativeCallbacks: CreativeInspectorCallbacks = CreativeInspectorCallbacks(),
    proCallbacks: ProExpansionToolCallbacks = ProExpansionToolCallbacks(),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Guided CapCut/VN-style Panel Header with clear 1-line tip & crisp Done pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeTool.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = toolBeginnerTip(activeTool),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CyanLaser.copy(alpha = 0.14f))
                    .border(0.8.dp, CyanLaser.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 12.dp)
                    .testTag("close_inspector_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Done with ${activeTool.label}",
                    tint = CyanLaser,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Done",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    fontWeight = FontWeight.Bold,
                    color = CyanLaser
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val sampleClipFrame = selectedClip?.thumbnails?.firstOrNull() ?: clips.firstOrNull()?.thumbnails?.firstOrNull()

        when (activeTool) {
            EditorTool.MASK -> {
                MaskInspectorPanel(
                    clip = selectedClip,
                    onSelectShape = onSelectMaskShape,
                    onUpdateMask = onUpdateClipMask,
                    onResetMask = onResetClipMask,
                    onAddKeyframe = proCallbacks.onAddMaskKeyframe,
                    onClearKeyframes = proCallbacks.onClearMaskKeyframes,
                    onAutoTrackMask = proCallbacks.onAutoTrackMask
                )
            }
            EditorTool.CROP -> {
                CropTransformInspectorPanel(
                    clip = selectedClip,
                    onSelectAspectPreset = onSelectCropAspectPreset,
                    onRotate90 = onRotateClip90,
                    onToggleFlipH = onToggleClipFlipH,
                    onToggleFlipV = onToggleClipFlipV,
                    onUpdateCrop = onUpdateClipCrop,
                    onResetCrop = onResetClipCrop
                )
            }
            EditorTool.NOISE_REDUCE -> {
                NoiseReductionInspectorPanel(
                    clip = selectedClip,
                    onUpdateAudioCleanup = onUpdateClipAudioCleanup,
                    onClipAudioChange = onClipAudioChange,
                    isAnalyzingSilence = proCallbacks.isAnalyzingSilence,
                    silenceCutSummary = proCallbacks.silenceCutSummary,
                    onAutoCutSilences = proCallbacks.onAutoCutSilences,
                    loudnessStandard = proCallbacks.loudnessStandard,
                    loudnessAnalysisSummary = proCallbacks.loudnessAnalysisSummary,
                    onApplyLoudnessStandard = proCallbacks.onApplyLoudnessStandard,
                    voiceCloneProfile = proCallbacks.voiceCloneProfile,
                    onCalibrateVoiceClone = proCallbacks.onCalibrateVoiceClone
                )
            }
            EditorTool.OPACITY -> {
                OpacityInspectorPanel(
                    clip = selectedClip,
                    onOpacityChange = onUpdateClipOpacity,
                    onBlendModeChange = proCallbacks.onUpdateClipBlendMode
                )
            }
            EditorTool.CANVAS -> {
                CanvasBackgroundInspectorPanel(
                    clip = selectedClip,
                    onSelectMode = onSelectCanvasBgMode,
                    onSelectColorHex = onSelectCanvasBgColor
                )
            }
            EditorTool.ENHANCE -> {
                QualityEnhanceInspectorPanel(
                    clip = selectedClip,
                    clipCount = clips.size,
                    autoEnhanceExport = project.autoEnhanceExport,
                    onSelectPreset = onSelectEnhancePreset,
                    onUpdateConfig = onUpdateEnhanceConfig,
                    onApplyToAllClips = onApplyEnhanceToAllClips,
                    onToggleAutoEnhanceExport = onToggleAutoEnhanceExport
                )
            }
            EditorTool.SPEED -> {
                SpeedProInspectorPanel(
                    clip = selectedClip,
                    onNormalSpeedChange = onSpeedChange,
                    onSpeedCurveChange = creativeCallbacks.onSpeedCurveChange,
                    onOpticalFlowChange = proCallbacks.onOpticalFlowChange
                )
            }
            EditorTool.ANIMATION -> {
                if (selectedClip != null) {
                    ClipAnimationInspectorPanel(
                        config = selectedClip.clipAnimation,
                        sampleBitmap = sampleClipFrame,
                        onUpdate = creativeCallbacks.onUpdateClipAnimation
                    )
                }
            }
            EditorTool.STYLE -> {
                if (selectedClip != null) {
                    ClipStyleInspectorPanel(
                        config = selectedClip.styleConfig,
                        sampleBitmap = sampleClipFrame,
                        onUpdate = creativeCallbacks.onUpdateClipStyle
                    )
                }
            }
            EditorTool.REMOVE_BG -> {
                if (selectedClip != null) {
                    RemoveBgUnifiedPanel(
                        config = selectedClip.bgRemoval,
                        onUpdate = creativeCallbacks.onUpdateClipBgRemoval,
                        onOpenChromaKey = creativeCallbacks.onOpenChromaKey,
                        onAddBehindSubjectText = {
                            creativeCallbacks.onAddBehindSubjectTitle("UNSTOPPABLE", com.example.model.AeTextPreset.NEON_SABER)
                        }
                    )
                }
            }
            EditorTool.RETOUCH -> {
                if (selectedClip != null) {
                    RetouchInspectorPanel(
                        config = selectedClip.retouch,
                        onUpdate = creativeCallbacks.onUpdateClipRetouch
                    )
                }
            }
            EditorTool.VOICE_FX, EditorTool.AUDIO_ISOLATION -> {
                if (selectedClip != null) {
                    VoiceFxAndIsolationPanel(
                        config = selectedClip.voiceFx,
                        onUpdate = creativeCallbacks.onUpdateClipVoiceFx,
                        onToggleAudioOnlyReverse = creativeCallbacks.onToggleAudioOnlyReverse
                    )
                }
            }
            EditorTool.MOTION_BLUR -> {
                if (selectedClip != null) {
                    MotionBlurInspectorPanel(
                        config = selectedClip.motionBlur,
                        onUpdate = creativeCallbacks.onUpdateClipMotionBlur
                    )
                }
            }
            EditorTool.CAMERA_TRACKING -> {
                if (selectedClip != null) {
                    CameraTrackingInspectorPanel(
                        config = selectedClip.cameraTracking,
                        onUpdate = creativeCallbacks.onUpdateClipCameraTracking
                    )
                }
            }
            EditorTool.RELIGHT -> {
                if (selectedClip != null) {
                    RelightInspectorPanel(
                        config = selectedClip.relight,
                        onUpdate = creativeCallbacks.onUpdateClipRelight
                    )
                }
            }
            EditorTool.DRAW -> {
                DrawToolsInspectorPanel(
                    selectedBrush = drawBrushStyle,
                    selectedColorHex = drawColorHex,
                    strokeWidthDp = drawStrokeWidthDp,
                    strokeCount = project.drawingStrokes.size,
                    vectorShapesCount = project.vectorShapes.size,
                    onSelectBrush = creativeCallbacks.onSelectDrawBrush,
                    onSelectColor = creativeCallbacks.onSelectDrawColor,
                    onStrokeWidthChange = creativeCallbacks.onDrawStrokeWidthChange,
                    onUndoStroke = creativeCallbacks.onUndoDrawStroke,
                    onClearStrokes = creativeCallbacks.onClearDrawStrokes,
                    onAddVectorShape = creativeCallbacks.onAddVectorShape,
                    onUndoVectorShape = creativeCallbacks.onUndoVectorShape
                )
            }
            EditorTool.BEATS -> {
                BeatsInspectorPanel(
                    beatMarkers = project.beatMarkers,
                    onAutoDetectBeats = creativeCallbacks.onAutoDetectBeats,
                    onToggleBeatAtPlayhead = creativeCallbacks.onToggleBeatAtPlayhead,
                    onClearBeats = creativeCallbacks.onClearBeats,
                    onAutoSyncClipsToBeats = proCallbacks.onAutoSyncClipsToBeats,
                    isRunningBeatSync = proCallbacks.isRunningBeatSync,
                    sensitivity = proCallbacks.beatSyncSensitivity,
                    autoAssignTransitions = proCallbacks.beatSyncAutoTransitions,
                    estimatedBpm = proCallbacks.estimatedBpm,
                    lastSummary = proCallbacks.lastBeatSyncSummary,
                    audioTrackTitle = projectAudioTitle,
                    onSensitivityChange = proCallbacks.onBeatSyncSensitivityChange,
                    onToggleAutoTransitions = proCallbacks.onToggleBeatSyncAutoTransitions
                )
            }
            EditorTool.RECORD_VOICEOVER -> {
                VoiceoverRecorderPanel(
                    isRecording = isRecordingVoiceover,
                    recordingDurationMs = voiceoverDurationMs,
                    micLevel = voiceoverMicLevel,
                    studioSettings = proCallbacks.voiceoverStudioSettings,
                    autoMasterEnabled = proCallbacks.voiceoverAutoMaster,
                    hasRecordedTake = proCallbacks.voiceoverHasRecordedTake,
                    isRawCompareActive = proCallbacks.voiceoverRawCompareActive,
                    isProcessingMaster = proCallbacks.isProcessingVoiceoverMaster,
                    analysisSummary = proCallbacks.voiceoverAnalysisSummary,
                    isLearningRoomNoise = proCallbacks.isLearningRoomNoise,
                    liveMonitorEnabled = proCallbacks.voiceoverLiveMonitorEnabled,
                    isHeadsetConnected = proCallbacks.isHeadsetConnectedForMonitor,
                    onLearnRoomNoise = proCallbacks.onLearnRoomNoise,
                    onToggleLiveMonitor = proCallbacks.onToggleVoiceoverLiveMonitor,
                    onToggleAutoDuckBgm = proCallbacks.onToggleVoiceoverAutoDuckBgm,
                    onSelectMicModel = proCallbacks.onSelectVoiceoverMicModel,
                    onToggleAutoMaster = proCallbacks.onToggleVoiceoverAutoMaster,
                    onUpdateSettings = proCallbacks.onUpdateVoiceoverStudioSettings,
                    onRunAutoAdjust = proCallbacks.onRunVoiceoverAutoAdjust,
                    onApplyCustomMix = proCallbacks.onApplyCustomVoiceoverMix,
                    onToggleRawCompare = proCallbacks.onToggleVoiceoverRawCompare,
                    onOpenVoiceStudio = proCallbacks.onOpenVoiceStudioFromRecorder,
                    onStartRecord = creativeCallbacks.onStartVoiceover,
                    onStopRecord = creativeCallbacks.onStopVoiceover
                )
            }
            EditorTool.AUTO_CAPTIONS -> {
                val availableAudioTrackCount = project.extraAudioTracks.count { !it.isMuted && it.uriString.isNotBlank() } +
                    if (!project.audioTrackUriString.isNullOrBlank()) 1 else 0
                val videoClipCount = clips.count { !it.isImage }
                AutoCaptionsInspectorPanel(
                    hasClips = clips.isNotEmpty(),
                    videoClipCount = videoClipCount,
                    audioTrackCount = availableAudioTrackCount,
                    onGenerateCaptions = creativeCallbacks.onGenerateAutoCaptions,
                    isSpeechListening = proCallbacks.isSpeechListening,
                    speechPartialText = proCallbacks.speechPartialText,
                    speechLanguage = proCallbacks.speechLanguage,
                    isTranscribingVideo = proCallbacks.isTranscribingVideo,
                    captionProgressLabel = proCallbacks.captionProgressLabel,
                    isTranslatingCaptions = proCallbacks.isTranslatingCaptions,
                    onTranscribeVideoAudio = proCallbacks.onTranscribeVideoAudio,
                    onTranslateCaptions = proCallbacks.onTranslateCaptions,
                    onSelectSpeechLanguage = proCallbacks.onSelectSpeechLanguage,
                    onToggleSpeechRecognition = proCallbacks.onToggleSpeechRecognition,
                    onImportSrt = proCallbacks.onImportSrt,
                    onExportSrt = proCallbacks.onExportSrt,
                    hasExistingCaptions = proCallbacks.hasExistingCaptions,
                    onRestyleAllCaptions = proCallbacks.onRestyleAllCaptions,
                    cleanCaptionFillers = proCallbacks.cleanCaptionFillers,
                    onToggleCleanFillers = proCallbacks.onToggleCleanCaptionFillers
                )
            }
            EditorTool.TEXT_TO_SPEECH -> {
                TextToSpeechInspectorPanel(
                    initialText = selectedTextOverlay?.text.orEmpty(),
                    isSynthesizing = isSynthesizingTts,
                    onSynthesizeTts = creativeCallbacks.onSynthesizeTts
                )
            }
            EditorTool.AUTO_LYRICS -> {
                AutoLyricsInspectorPanel(
                    hasClips = clips.isNotEmpty(),
                    beatCount = project.beatMarkers.size,
                    onGenerateLyrics = creativeCallbacks.onGenerateAutoLyrics
                )
            }
            EditorTool.STABILIZE -> {
                if (selectedClip != null) {
                    val livePlayheadMs by playheadMsFlow.collectAsStateWithLifecycle()
                    val clipRange = AudioVolumeEnvelope.clipTimelineRangeMs(project, selectedClip.id)
                    val relPlayheadMs = if (clipRange != null) {
                        (livePlayheadMs - clipRange.first).coerceIn(0L, selectedClip.editedDurationMs)
                    } else 0L
                    StabilizationInspectorPanelContent(
                        clip = selectedClip,
                        clipRelativePlayheadMs = relPlayheadMs,
                        isAnalyzing = stabilizingClipId == selectedClip.id,
                        analysisProgress = stabilizationProgress,
                        onToggleEnabled = onToggleStabilization,
                        onSelectPreset = onSelectStabilizationPreset,
                        onStrengthChange = onStabilizationStrengthChange,
                        onCropMarginChange = onStabilizationCropChange,
                        onToggleHorizonLock = onToggleStabilizationHorizonLock,
                        onReanalyze = onReanalyzeStabilization
                    )
                }
            }
            EditorTool.KEYFRAMES -> {
                if (selectedClip != null) {
                    val livePlayheadMs by playheadMsFlow.collectAsStateWithLifecycle()
                    TransformKeyframeInspectorPanelContent(
                        project = project,
                        selectedClip = selectedClip,
                        playheadMs = livePlayheadMs,
                        onSeekTo = onSeekTo,
                        onUpsertKeyframe = onUpsertTransformKeyframe,
                        onDeleteKeyframe = onDeleteTransformKeyframe,
                        onJumpKeyframe = onJumpTransformKeyframe,
                        onApplyPreset = onApplyTransformPreset,
                        onSelectEasingGraph = creativeCallbacks.onSelectEasingGraph
                    )
                }
            }
            EditorTool.PIP_OVERLAY -> {
                PipOverlayInspectorPanelContent(
                    overlays = project.overlayClips,
                    selectedOverlay = selectedOverlay,
                    totalDurationMs = project.totalDurationMs,
                    hasMainClips = clips.isNotEmpty(),
                    onAddPipMedia = onAddPipMedia,
                    onStackCurrentClip = onStackCurrentClipAsPip,
                    onSelectOverlay = onSelectOverlay,
                    onUpdateTransform = onUpdateOverlayTransform,
                    onApplyLayoutPreset = onApplyOverlayLayoutPreset,
                    onUpdateTiming = onUpdateOverlayTiming,
                    onToggleMute = onToggleOverlayMute,
                    onBringToFront = onBringOverlayToFront,
                    onDeleteOverlay = onDeleteOverlay,
                    onSelectBlendMode = creativeCallbacks.onSelectOverlayBlendMode,
                    onSyncOverlayAudio = creativeCallbacks.onSyncOverlayAudio,
                    onUpdateOverlayChromaKey = creativeCallbacks.onUpdateOverlayChromaKey,
                    onSelectOverlayFilter = creativeCallbacks.onSelectOverlayFilter,
                    onUpdateOverlayColorGrade = creativeCallbacks.onUpdateOverlayColorGrade,
                    onUpdateOverlayPlanarPin = creativeCallbacks.onUpdateOverlayPlanarPin,
                    onSetOverlayTrackIndex = creativeCallbacks.onSetOverlayTrackIndex,
                    onToggleOverlayLock = creativeCallbacks.onToggleOverlayLock,
                    onToggleOverlayHidden = creativeCallbacks.onToggleOverlayHidden,
                    onToggleOverlaySolo = creativeCallbacks.onToggleOverlaySolo
                )
            }
            EditorTool.TEXT_OVERLAY -> {
                val livePlayheadMs by playheadMsFlow.collectAsStateWithLifecycle()
                TextOverlayInspectorPanelContent(
                    overlays = project.textOverlays,
                    selectedOverlay = selectedTextOverlay,
                    totalDurationMs = project.totalDurationMs,
                    hasMainClips = clips.isNotEmpty(),
                    onAddTitle = onAddTextOverlay,
                    onSelectTitle = onSelectTextOverlay,
                    onUpdateTitle = onUpdateTextOverlay,
                    onUpdateTiming = onUpdateTextOverlayTiming,
                    onDuplicateTitle = onDuplicateTextOverlay,
                    onDeleteTitle = onDeleteTextOverlay,
                    onSplitTitle = onSplitTextOverlay,
                    onOpenAutoCaptions = creativeCallbacks.onOpenAutoCaptions,
                    onOpenTextToSpeech = creativeCallbacks.onOpenTextToSpeech,
                    onOpenAutoLyrics = creativeCallbacks.onOpenAutoLyrics,
                    onOpen3DStudio = creativeCallbacks.onOpen3DStudio,
                    customFonts = project.customFonts,
                    onImportCustomFont = proCallbacks.onImportCustomFont,
                    currentPlayheadMs = livePlayheadMs,
                    onUpsertTextKeyframe = proCallbacks.onUpsertTextKeyframe,
                    onDeleteTextKeyframe = proCallbacks.onDeleteTextKeyframe,
                    onJumpTextKeyframe = proCallbacks.onJumpTextKeyframe,
                    onApplyTextKeyframePreset = proCallbacks.onApplyTextKeyframePreset,
                    onClearTextKeyframes = proCallbacks.onClearTextKeyframes
                )
            }
            EditorTool.COLOR_GRADE -> {
                if (selectedClip != null) {
                    ColorGradingInspectorPanel(
                        config = selectedClip.colorGrading,
                        isCompareHoldActive = colorCompareHold,
                        splitWipePosition = colorSplitWipePos,
                        showHistogram = showRgbHistogram,
                        sampleBitmap = sampleClipFrame,
                        onUpdateConfig = onUpdateColorGrading,
                        onResetAll = onResetColorGrading,
                        onSetCompareHold = onSetColorCompareHold,
                        onSetSplitWipe = onSetColorSplitWipe,
                        onToggleHistogram = onToggleRgbHistogram,
                        onPickCubeLut = onPickCubeLut,
                        onMatchPreviousClip = proCallbacks.onMatchPreviousClip,
                        onApplyGradeToAllClips = proCallbacks.onApplyGradeToAllClips,
                        onAddKeyframe = proCallbacks.onAddColorGradeKeyframe,
                        onClearKeyframes = proCallbacks.onClearColorGradeKeyframes
                    )
                }
            }
            EditorTool.CHROMA_KEY -> {
                if (selectedClip != null) {
                    ChromaKeyColorPickerPanelContent(
                        config = selectedClip.chromaKey,
                        isEyedropperActive = isChromaEyedropperActive,
                        onUpdate = onChromaUpdate,
                        onToggleEyedropper = onToggleChromaEyedropper,
                        onPickCustomColorHex = onPickChromaColorHex
                    )
                }
            }
            EditorTool.EFFECTS -> {
                val livePlayheadMs by playheadMsFlow.collectAsStateWithLifecycle()
                VideoEffectsStudioPanel(
                    effectClips = project.effectClips,
                    selectedEffect = selectedEffectClip,
                    playheadMs = livePlayheadMs,
                    hasMainClips = clips.isNotEmpty(),
                    bypassAllEffects = bypassAllEffects,
                    sampleBitmap = sampleClipFrame,
                    onToggleBypassAll = onToggleBypassAllEffects,
                    onAddEffect = onAddVideoEffectClip,
                    onSelectEffect = onSelectVideoEffectClip,
                    onUpdateEffect = onUpdateVideoEffectClip,
                    onDuplicateEffect = onDuplicateVideoEffectClip,
                    onSplitEffect = onSplitVideoEffectClip,
                    onDeleteEffect = onDeleteVideoEffectClip,
                    onUpsertEffectKeyframe = proCallbacks.onUpsertEffectKeyframe,
                    onDeleteEffectKeyframe = proCallbacks.onDeleteEffectKeyframe,
                    onJumpEffectKeyframe = proCallbacks.onJumpEffectKeyframe,
                    onApplyEffectKeyframePreset = proCallbacks.onApplyEffectKeyframePreset,
                    onClearEffectKeyframes = proCallbacks.onClearEffectKeyframes,
                    onApplyVaultPreset = { preset ->
                        when (val p = preset.payload) {
                            is com.example.model.vault.FxVaultPayload.Transition -> {
                                val targetAfterId = activeTransitionAfterClipId
                                    ?: selectedClip?.id
                                    ?: clips.firstOrNull()?.id
                                if (targetAfterId != null) {
                                    onSelectTransition(
                                        targetAfterId,
                                        p.preset,
                                        p.durationMs,
                                        p.easing,
                                        p.intensity,
                                        p.edgeSoftness
                                    )
                                }
                            }
                            is com.example.model.vault.FxVaultPayload.ColorLighting -> {
                                onSelectFilter(p.filterPreset, p.filterIntensity)
                                onUpdateColorGrading(null, "Vault: ${preset.name}") { cur ->
                                    val midR = (0.50f + p.redMidShift).coerceIn(0.05f, 0.95f)
                                    val midG = (0.50f + p.greenMidShift).coerceIn(0.05f, 0.95f)
                                    val midB = (0.50f + p.blueMidShift).coerceIn(0.05f, 0.95f)
                                    cur.copy(
                                        exposure = p.exposure,
                                        contrast = p.contrast,
                                        brightness = p.brightness,
                                        highlights = p.highlights,
                                        shadows = p.shadows,
                                        saturation = p.saturation,
                                        vibrance = p.vibrance,
                                        temperature = p.temperature,
                                        tint = p.tint,
                                        hue = p.hue,
                                        clarity = p.clarity,
                                        sharpen = p.sharpen,
                                        fade = p.fade,
                                        vignette = p.vignette,
                                        filmGrain = p.filmGrain,
                                        lutPreset = p.lutPreset,
                                        lutIntensity = p.lutIntensity,
                                        skinSmooth = p.skinSmooth,
                                        faceRelight = p.faceRelight,
                                        redCurve = cur.redCurve.withPoint(2, midR),
                                        greenCurve = cur.greenCurve.withPoint(2, midG),
                                        blueCurve = cur.blueCurve.withPoint(2, midB)
                                    )
                                }
                            }
                            is com.example.model.vault.FxVaultPayload.MotionTransform -> {
                                onApplyTransformPreset(p.transformPresetId)
                                creativeCallbacks.onUpdateClipMotionBlur(
                                    com.example.model.MotionBlurConfig(
                                        enabled = p.motionBlurEnabled,
                                        blurAmount = p.motionBlurStrength,
                                        blend = (0.4f + p.motionBlurStrength * 0.5f).coerceIn(0f, 1f),
                                        direction = com.example.model.MotionBlurDirection.BOTH,
                                        highQualityPasses = true
                                    )
                                )
                                p.speedHint?.let { onSpeedChange(it) }
                                if (p.flipH != null && selectedClip != null && selectedClip.cropTransform.flipHorizontal != p.flipH) {
                                    onToggleClipFlipH()
                                }
                                if (p.flipV != null && selectedClip != null && selectedClip.cropTransform.flipVertical != p.flipV) {
                                    onToggleClipFlipV()
                                }
                                repeat(p.rotateSteps.coerceIn(0, 3)) { onRotateClip90() }
                                p.pairedEffect?.let { fx ->
                                    onAddVideoEffectClip(fx)
                                    onUpdateVideoEffectClip(null, "Vault Motion FX") { c ->
                                        c.copy(
                                            intensity = p.pairedEffectIntensity,
                                            speed = p.pairedEffectSpeed
                                        )
                                    }
                                }
                            }
                            is com.example.model.vault.FxVaultPayload.CompositingKeying -> {
                                proCallbacks.onUpdateClipBlendMode(p.blendMode)
                                onUpdateClipOpacity(p.opacity)
                                onUpdateClipMask(null, "Vault Mask") { m ->
                                    m.copy(
                                        shape = p.maskShape,
                                        width = p.maskWidth,
                                        height = p.maskHeight,
                                        rotationDegrees = p.maskRotationDeg,
                                        feather = p.maskFeather,
                                        cornerRadius = p.maskCornerRadius,
                                        inverted = p.maskInverted
                                    )
                                }
                                onChromaUpdate { ck ->
                                    ck.copy(
                                        enabled = p.chromaEnabled,
                                        keyColor = p.chromaColor,
                                        sensitivity = p.chromaSimilarity,
                                        smoothness = p.chromaSmoothness,
                                        spillSuppression = p.chromaSpill
                                    )
                                }
                            }
                            is com.example.model.vault.FxVaultPayload.EffectShader -> {
                                onAddVideoEffectClip(p.effectType)
                                onUpdateVideoEffectClip(null, "Vault: ${preset.name}") { c ->
                                    c.copy(
                                        intensity = p.intensity,
                                        speed = p.speed,
                                        frequency = p.frequency,
                                        radius = p.radius,
                                        tintColorHex = p.tintHex
                                    )
                                }
                            }
                            is com.example.model.vault.FxVaultPayload.TextOverlay -> {
                                if (selectedTextOverlay == null) {
                                    onAddTextOverlay("default")
                                }
                                onUpdateTextOverlay(null, "Vault: ${preset.name}") { t ->
                                    t.copy(
                                        text = if (selectedTextOverlay == null) p.sampleText else t.text,
                                        font = p.font,
                                        textColorHex = p.textColorHex,
                                        useGradient = p.useGradient,
                                        gradientEndColorHex = p.gradientEndColorHex,
                                        aeGradientMidColorHex = p.aeGradientMidColorHex,
                                        outlineColorHex = p.outlineColorHex,
                                        outlineWidthDp = p.outlineWidthDp,
                                        shadowBlur = p.shadowBlur,
                                        shadowOpacity = p.shadowOpacity,
                                        glowColorHex = p.glowColorHex,
                                        glowIntensity = p.glowIntensity,
                                        backgroundColorHex = p.backgroundColorHex,
                                        backgroundOpacity = p.backgroundOpacity,
                                        bubblePreset = p.bubblePreset,
                                        entryAnimation = p.entryAnimation,
                                        loopAnimation = p.loopAnimation,
                                        aePreset = p.aePreset,
                                        aeAnimator = p.aeAnimator,
                                        aeExtrusionDepth = p.extrusionDepth,
                                        aeGlassBlur = p.glassBlur,
                                        curveDegrees = p.curveDegrees,
                                        letterSpacingEm = p.letterSpacingEm,
                                        blendMode = p.blendMode
                                    )
                                }
                            }
                        }
                    }
                )
            }
            EditorTool.STICKERS -> {
                val livePlayheadMs by playheadMsFlow.collectAsStateWithLifecycle()
                StickersStudioPanel(
                    stickers = project.stickerOverlays,
                    selectedSticker = selectedSticker,
                    playheadMs = livePlayheadMs,
                    hasMainClips = clips.isNotEmpty(),
                    onAddPresetSticker = onAddPresetSticker,
                    onPickCustomSticker = onPickCustomSticker,
                    onSelectSticker = onSelectSticker,
                    onUpdateSticker = onUpdateSticker,
                    onAddStickerKeyframe = onAddStickerKeyframe,
                    onRemoveStickerKeyframe = onClearStickerKeyframes,
                    onBringForward = onBringStickerForward,
                    onSendBackward = onSendStickerBackward,
                    onDuplicateSticker = onDuplicateSticker,
                    onSplitSticker = onSplitSticker,
                    onDeleteSticker = onDeleteSticker,
                    onImportAnimatedGif = proCallbacks.onImportAnimatedGif,
                    onAddVaultSticker = { item ->
                        onAddPresetSticker(StickerPreset.CUSTOM_IMAGE)
                        onUpdateSticker(null, "Add ${item.name}") { st ->
                            st.copy(
                                customImageUriString = item.toVaultUri(),
                                customLabel = item.name
                            )
                        }
                    }
                )
            }
            EditorTool.FILTERS -> {
                if (selectedClip != null) {
                    FiltersPanelContent(
                        selectedFilter = selectedClip.filterPreset,
                        intensity = selectedClip.filterIntensity,
                        colorGrading = selectedClip.colorGrading,
                        sampleBitmap = sampleClipFrame,
                        onSelectFilter = onSelectFilter,
                        onUpdateColorGrading = onUpdateColorGrading,
                        onResetColorGrading = {
                            onSelectFilter(ColorFilterPreset.ORIGINAL, 0.85f)
                            onResetColorGrading()
                        },
                        onPickCubeLut = onPickCubeLut,
                        onOpenFullColorGrading = proCallbacks.onOpenFullColorGrading
                    )
                }
            }
            EditorTool.TRANSITIONS -> {
                TransitionInspectorPanelContent(
                    clips = clips,
                    activeTransitionAfterClipId = activeTransitionAfterClipId,
                    category = transitionCategory,
                    onCategoryChange = onTransitionCategoryChange,
                    onSelectJunction = onSelectTransitionJunction,
                    onSelectTransition = onSelectTransition,
                    onApplyToAll = onApplyTransitionToAll,
                    onPreviewTransition = onPreviewTransition,
                    onSplitClip = onSplitClip,
                    onAddClip = onAddClip
                )
            }
            EditorTool.AUDIO -> {
                val livePlayheadMs by playheadMsFlow.collectAsStateWithLifecycle()
                AudioSearchPanelContent(
                    selectedClip = selectedClip,
                    projectAudioTitle = projectAudioTitle,
                    projectAudioVolume = projectAudioVolume,
                    audioStartOffsetMs = project.audioStartOffsetMs,
                    totalDurationMs = project.totalDurationMs,
                    playheadMs = livePlayheadMs,
                    bgmWaveformPeaks = project.bgmWaveformPeaks,
                    query = audioSearchQuery,
                    library = audioLibrary,
                    previewingAudioId = previewingAudioId,
                    onClipAudioChange = onClipAudioChange,
                    onQueryChange = onAudioSearchChange,
                    onPreviewAudio = onPreviewAudio,
                    onAttachAudio = onAttachAudio,
                    onRemoveAudio = onRemoveAudio,
                    onBackgroundVolumeChange = onBackgroundVolumeChange,
                    onNudgeAudioOffset = onNudgeAudioOffset,
                    onSnapAudioOffsetToPlayhead = onSnapAudioOffsetToPlayhead,
                    onResetAudioOffset = onResetAudioOffset,
                    onImportDeviceAudio = onImportDeviceAudio,
                    onOpenVolumeKeyframes = onOpenVolumeKeyframes,
                    onExtractAudio = creativeCallbacks.onExtractAudio,
                    onOpenVoiceover = creativeCallbacks.onOpenVoiceover,
                    onOpenBeats = creativeCallbacks.onOpenBeats,
                    extraAudioTracks = project.extraAudioTracks,
                    onAddExtraAudioTrack = proCallbacks.onAddExtraAudioTrack,
                    onUpdateExtraAudioTrack = proCallbacks.onUpdateExtraAudioTrack,
                    onDeleteExtraAudioTrack = proCallbacks.onDeleteExtraAudioTrack,
                    onAutoSyncExtraAudioTrack = proCallbacks.onAutoSyncExtraAudioTrack,
                    onSnapExtraAudioTrackToPlayhead = proCallbacks.onSnapExtraAudioTrackToPlayhead,
                    onAutoDuckBgm = proCallbacks.onAutoDuckBgm,
                    onOpenTrackKeyframes = proCallbacks.onOpenExtraTrackKeyframes,
                    onOpenAudioKeyframes = proCallbacks.onOpenAudioKeyframesForTarget,
                    onAutoCaptionAudioTracks = proCallbacks.onOpenAutoCaptionsFromMixer,
                    onUpdateClipAudioCleanup = onUpdateClipAudioCleanup,
                    onUpdateClipVoiceFx = creativeCallbacks.onUpdateClipVoiceFx,
                    onToggleAudioOnlyReverse = creativeCallbacks.onToggleAudioOnlyReverse,
                    onUpdateProUltraEffects = creativeCallbacks.onUpdateProUltraEffects,
                    isAnalyzingSilence = proCallbacks.isAnalyzingSilence,
                    silenceCutSummary = proCallbacks.silenceCutSummary,
                    onAutoCutSilences = proCallbacks.onAutoCutSilences,
                    loudnessStandard = proCallbacks.loudnessStandard,
                    loudnessAnalysisSummary = proCallbacks.loudnessAnalysisSummary,
                    onApplyLoudnessStandard = proCallbacks.onApplyLoudnessStandard,
                    voiceCloneProfile = proCallbacks.voiceCloneProfile,
                    onCalibrateVoiceClone = proCallbacks.onCalibrateVoiceClone
                )
            }
            EditorTool.AUDIO_KEYFRAMES -> {
                val livePlayheadMs by playheadMsFlow.collectAsStateWithLifecycle()
                AudioKeyframeInspectorPanelContent(
                    project = project,
                    selectedClip = selectedClip,
                    playheadMs = livePlayheadMs,
                    target = audioAutomationTarget,
                    selectedExtraTrackId = proCallbacks.selectedExtraAudioTrackId,
                    onSelectExtraTrack = proCallbacks.onSelectExtraAudioTrack,
                    onTargetChange = onAudioAutomationTargetChange,
                    onSeekTo = onSeekTo,
                    onUpsertKeyframe = onUpsertVolumeKeyframe,
                    onDeleteKeyframe = onDeleteVolumeKeyframe,
                    onJumpKeyframe = onJumpVolumeKeyframe,
                    onApplyPreset = onApplyVolumePreset,
                    onApplyFades = proCallbacks.onApplyAudioFadeDurations,
                    onOpenAudioLibrary = onOpenAudioLibrary
                )
            }
            EditorTool.TRIM -> {
                if (selectedClip != null) {
                    val livePlayheadMs by playheadMsFlow.collectAsStateWithLifecycle()
                    val clipRange = AudioVolumeEnvelope.clipTimelineRangeMs(project, selectedClip.id)
                    val clipStartMs = clipRange?.first ?: 0L
                    TrimPanelContent(
                        clip = selectedClip,
                        clipIndex = clips.indexOfFirst { it.id == selectedClip.id }.coerceAtLeast(0),
                        clipCount = clips.size,
                        clipTimelineStartMs = clipStartMs,
                        playheadMs = livePlayheadMs,
                        trimMode = proCallbacks.trimMode,
                        onSelectTrimMode = proCallbacks.onSelectTrimMode,
                        onSlipWindow = proCallbacks.onSlipClipWindow,
                        onSlideClip = proCallbacks.onSlideClipPosition,
                        onSeekTo = onSeekTo,
                        onTrimChange = onTrimChange
                    )
                }
            }
            EditorTool.GRAPH_EDITOR -> {
                InteractiveGraphEditorPanel(
                    clip = selectedClip,
                    onUpdateProEffects = creativeCallbacks.onUpdateProUltraEffects
                )
            }
            EditorTool.PARTICLE_VFX -> {
                ParticleAndNodeVfxInspectorPanel(
                    clip = selectedClip,
                    onUpdateProEffects = creativeCallbacks.onUpdateProUltraEffects
                )
            }
            EditorTool.FACE_BEAUTY -> {
                FaceBeautyProInspectorPanel(
                    clip = selectedClip,
                    onUpdateProEffects = creativeCallbacks.onUpdateProUltraEffects
                )
            }
            EditorTool.COLLAGE_GRID -> {
                CollageGridInspectorPanel(
                    clip = selectedClip,
                    onUpdateProEffects = creativeCallbacks.onUpdateProUltraEffects
                )
            }
            EditorTool.AUDIO_VISUALIZER -> {
                AudioVisualizerInspectorPanel(
                    clip = selectedClip,
                    onUpdateProEffects = creativeCallbacks.onUpdateProUltraEffects
                )
            }
            EditorTool.TEN_BAND_EQ -> {
                TenBandEqInspectorPanel(
                    clip = selectedClip,
                    onUpdateProEffects = creativeCallbacks.onUpdateProUltraEffects
                )
            }
            EditorTool.DIRECTOR_LAB -> {
                DirectorLabInspectorPanel(
                    selectedClip = selectedClip,
                    assistants3D = assistants3D,
                    isRunningAiDirector = isRunningAiDirector,
                    lastDirectorSummary = lastDirectorSummary,
                    onUpdateProEffects = creativeCallbacks.onUpdateProUltraEffects,
                    onApplyBeatReactiveToAll = creativeCallbacks.onApplyBeatReactiveToAll,
                    onUpdateClipBgRemoval = creativeCallbacks.onUpdateClipBgRemoval,
                    onAddBehindSubjectTitle = creativeCallbacks.onAddBehindSubjectTitle,
                    onRunAiDirector = creativeCallbacks.onRunAiDirector,
                    onSetSocialSafeZone = creativeCallbacks.onSetSocialSafeZone
                )
            }
            EditorTool.SPLIT,
            EditorTool.FREEZE,
            EditorTool.VOICE_STUDIO,
            EditorTool.TRANSFORM_3D,
            EditorTool.ADJUSTMENT_LAYER,
            EditorTool.AUTO_REFRAME,
            EditorTool.OBJECT_TRACK,
            EditorTool.COMPOUND_CLIP,
            EditorTool.TELEPROMPTER_CAMERA,
            EditorTool.CLOUD_SYNC,
            EditorTool.AI_STUDIO,
            EditorTool.AI_ASSISTANT -> Unit
        }
    }
}

@Composable
private fun SpeedPanelContent(
    currentSpeed: Float,
    onSpeedChange: (Float) -> Unit
) {
    val presets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Playback Speed",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Text(
                text = String.format(Locale.US, "%.2fx", currentSpeed),
                style = MaterialTheme.typography.titleMedium,
                color = AmberSpeed
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { spd ->
                val selected = kotlin.math.abs(currentSpeed - spd) < 0.04f
                FilterChip(
                    selected = selected,
                    onClick = { onSpeedChange(spd) },
                    label = {
                        Text(
                            text = "${spd}x",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberSpeed.copy(alpha = 0.25f),
                        selectedLabelColor = AmberSpeed,
                        containerColor = StudioElevated,
                        labelColor = TextPrimary
                    )
                )
            }
        }

        Slider(
            value = currentSpeed,
            onValueChange = { raw ->
                val snapped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.25f, 4.0f)
                onSpeedChange(snapped)
            },
            valueRange = 0.25f..4.0f,
            colors = SliderDefaults.colors(
                thumbColor = AmberSpeed,
                activeTrackColor = AmberSpeed,
                inactiveTrackColor = StudioCard
            ),
            modifier = Modifier.testTag("speed_slider")
        )
    }
}


@Composable
private fun EffectsSearchPanelContent(
    selectedEffect: VisualEffectPreset,
    query: String,
    category: String,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onSelectEffect: (VisualEffectPreset) -> Unit
) {
    val categories = listOf("All", "Lens", "Motion", "Glitch", "Retro", "Transform", "Stylize")
    val filtered = VisualEffectPreset.entries.filter { effect ->
        val matchesCat = category == "All" || effect.category == category || effect == VisualEffectPreset.NONE
        val matchesQuery = query.isBlank() ||
            effect.displayName.contains(query, ignoreCase = true) ||
            effect.description.contains(query, ignoreCase = true) ||
            effect.category.contains(query, ignoreCase = true)
        matchesCat && matchesQuery
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search effects (Glitch, Vignette, Zoom...)", color = TextMuted) },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = "Search effects", tint = VioletEffect)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = StudioElevated,
                unfocusedContainerColor = StudioElevated,
                focusedBorderColor = VioletEffect,
                unfocusedBorderColor = StudioBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("effects_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { onCategoryChange(cat) },
                    label = { Text(cat, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VioletEffect.copy(alpha = 0.25f),
                        selectedLabelColor = VioletEffect,
                        containerColor = StudioElevated,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 185.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filtered, key = { it.id }) { effect ->
                val isSelected = effect == selectedEffect
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) VioletEffect.copy(alpha = 0.18f) else StudioElevated)
                        .border(
                            1.dp,
                            if (isSelected) VioletEffect else StudioBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectEffect(effect) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = effect.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = effect.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selected effect",
                            tint = VioletEffect
                        )
                    } else {
                        Text(
                            text = effect.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FiltersPanelContent(
    selectedFilter: ColorFilterPreset,
    intensity: Float,
    colorGrading: ColorGradingConfig,
    sampleBitmap: android.graphics.Bitmap? = null,
    onSelectFilter: (ColorFilterPreset, Float?) -> Unit,
    onUpdateColorGrading: (String?, String, (ColorGradingConfig) -> ColorGradingConfig) -> Unit,
    onResetColorGrading: () -> Unit,
    onPickCubeLut: () -> Unit,
    onOpenFullColorGrading: () -> Unit
) {
    val categories = listOf("All", "Cinematic LUTs", "Film Filters", "Moody & B&W", "Vibrant")
    var selectedCategory by remember { mutableStateOf("All") }

    val filteredLuts = remember(selectedCategory, colorGrading.customCubeLut) {
        ColorLutPreset.entries.filter { lut ->
            (lut != ColorLutPreset.CUSTOM_CUBE || colorGrading.customCubeLut != null) && when (selectedCategory) {
                "All", "Cinematic LUTs" -> true
                "Film Filters" -> false
                "Moody & B&W" -> lut in setOf(
                    ColorLutPreset.NONE,
                    ColorLutPreset.MOODY_DARK,
                    ColorLutPreset.BW_NOIR,
                    ColorLutPreset.WARM_VINTAGE,
                    ColorLutPreset.BLEACH_BYPASS,
                    ColorLutPreset.MATTE_CREAM
                )
                "Vibrant" -> lut in setOf(
                    ColorLutPreset.NONE,
                    ColorLutPreset.TEAL_ORANGE,
                    ColorLutPreset.CRISP_VLOG,
                    ColorLutPreset.ANIME_VIBRANT,
                    ColorLutPreset.GOLDEN_HOUR,
                    ColorLutPreset.KODAK_2383,
                    ColorLutPreset.ARRI_REC709,
                    ColorLutPreset.CYBERPUNK_NEON
                )
                else -> true
            }
        }
    }

    val filteredFilters = remember(selectedCategory) {
        ColorFilterPreset.entries.filter { flt ->
            when (selectedCategory) {
                "All", "Film Filters" -> true
                "Cinematic LUTs" -> false
                "Moody & B&W" -> flt in setOf(ColorFilterPreset.ORIGINAL, ColorFilterPreset.NOIR, ColorFilterPreset.VINTAGE, ColorFilterPreset.COOL_SLATE)
                "Vibrant" -> flt in setOf(ColorFilterPreset.ORIGINAL, ColorFilterPreset.TEAL_ORANGE, ColorFilterPreset.VIBRANT, ColorFilterPreset.WARM_SUNSET, ColorFilterPreset.CYBER_NEON)
                else -> true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 315.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Gallery Category Chips + Reset / Pro Curves Shortcut
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanLaser.copy(alpha = 0.22f),
                        selectedLabelColor = CyanLaser,
                        containerColor = StudioElevated,
                        labelColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("filters_category_${cat.lowercase().replace(" ", "_").replace("&", "and")}")
                )
            }
        }

        // Cinematic LUT Presets Gallery
        if (filteredLuts.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cinematic LUT Presets",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CyanAccentText
                )
                Text(
                    text = "+ Import .cube",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = CyanLaser,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onPickCubeLut)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("filters_import_cube_button")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filteredLuts.forEach { lut ->
                    val selected = colorGrading.lutPreset == lut
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(88.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) CyanLaser.copy(alpha = 0.16f) else StudioElevated)
                            .border(
                                1.5.dp,
                                if (selected) CyanLaser else StudioBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                onUpdateColorGrading(null, "LUT ${lut.displayName}") { cfg ->
                                    cfg.copy(lutPreset = lut)
                                }
                            }
                            .padding(5.dp)
                            .testTag("filters_lut_${lut.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(7.dp))
                        ) {
                            LutVisualPreviewThumbnail(
                                preset = lut,
                                customLut = colorGrading.customCubeLut,
                                sampleBitmap = sampleBitmap,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (selected) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(CyanLaser)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected LUT",
                                        tint = Color(0xFF041016),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (lut == ColorLutPreset.CUSTOM_CUBE) (colorGrading.customCubeLut?.title ?: "Custom") else lut.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) CyanAccentText else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Film & Color Filter Presets Gallery
        if (filteredFilters.isNotEmpty()) {
            Text(
                text = "Color Filters",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                filteredFilters.forEach { preset ->
                    val selected = preset == selectedFilter
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(84.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) CyanLaser.copy(alpha = 0.16f) else StudioElevated)
                            .border(
                                1.5.dp,
                                if (selected) CyanLaser else StudioBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectFilter(preset, null) }
                            .padding(6.dp)
                            .testTag("filter_card_${preset.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(8.dp))
                        ) {
                            ColorFilterVisualPreview(
                                preset = preset,
                                sampleBitmap = sampleBitmap,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (selected) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(CyanLaser)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected filter",
                                        tint = Color(0xFF041016),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) CyanAccentText else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Live Exposure (EV), Highlights, Shadows, Brightness, Contrast, Saturation & Warmth Sliders
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            QuickGradeSliderRow(
                label = "Exposure (EV)",
                value = colorGrading.exposure,
                valueRange = -1f..1f,
                displayText = String.format(Locale.US, "%+.2f EV", colorGrading.exposure * 1.5f),
                testTag = "filters_exposure_slider",
                onValueChange = { v -> onUpdateColorGrading("cg_ex", "Exposure") { it.copy(exposure = v) } }
            )
            QuickGradeSliderRow(
                label = "Brightness",
                value = colorGrading.brightness,
                valueRange = -1f..1f,
                displayText = formatSignedPct(colorGrading.brightness),
                testTag = "filters_brightness_slider",
                onValueChange = { v -> onUpdateColorGrading("cg_br", "Brightness") { it.copy(brightness = v) } }
            )
            QuickGradeSliderRow(
                label = "Contrast",
                value = colorGrading.contrast,
                valueRange = -1f..1f,
                displayText = formatSignedPct(colorGrading.contrast),
                testTag = "filters_contrast_slider",
                onValueChange = { v -> onUpdateColorGrading("cg_co", "Contrast") { it.copy(contrast = v) } }
            )
            QuickGradeSliderRow(
                label = "Highlights",
                value = colorGrading.highlights,
                valueRange = -1f..1f,
                displayText = formatSignedPct(colorGrading.highlights),
                testTag = "filters_highlights_slider",
                onValueChange = { v -> onUpdateColorGrading("cg_hi", "Highlights") { it.copy(highlights = v) } }
            )
            QuickGradeSliderRow(
                label = "Shadows",
                value = colorGrading.shadows,
                valueRange = -1f..1f,
                displayText = formatSignedPct(colorGrading.shadows),
                testTag = "filters_shadows_slider",
                onValueChange = { v -> onUpdateColorGrading("cg_sh", "Shadows") { it.copy(shadows = v) } }
            )
            QuickGradeSliderRow(
                label = "Saturation",
                value = colorGrading.saturation,
                valueRange = -1f..1f,
                displayText = formatSignedPct(colorGrading.saturation),
                testTag = "filters_saturation_slider",
                onValueChange = { v -> onUpdateColorGrading("cg_sa", "Saturation") { it.copy(saturation = v) } }
            )
            QuickGradeSliderRow(
                label = "Warmth",
                value = colorGrading.temperature,
                valueRange = -1f..1f,
                displayText = formatSignedPct(colorGrading.temperature),
                testTag = "filters_warmth_slider",
                onValueChange = { v -> onUpdateColorGrading("cg_tp", "Warmth") { it.copy(temperature = v) } }
            )
            if (colorGrading.lutPreset != ColorLutPreset.NONE) {
                QuickGradeSliderRow(
                    label = "LUT Intensity",
                    value = colorGrading.lutIntensity,
                    valueRange = 0f..1f,
                    displayText = "${(colorGrading.lutIntensity * 100).roundToInt()}%",
                    testTag = "filters_lut_intensity_slider",
                    onValueChange = { v -> onUpdateColorGrading("lut_int", "LUT Intensity") { it.copy(lutIntensity = v) } }
                )
            }
            if (selectedFilter != ColorFilterPreset.ORIGINAL) {
                QuickGradeSliderRow(
                    label = "Filter Intensity",
                    value = intensity,
                    valueRange = 0.1f..1.0f,
                    displayText = "${(intensity * 100).roundToInt()}%",
                    testTag = "filters_intensity_slider",
                    onValueChange = { v -> onSelectFilter(selectedFilter, v) }
                )
            }
        }

        // Bottom Actions: Reset + Open Full Pro Grading (HSL / Curves / Wheels)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onResetColorGrading,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("filters_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Grade", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            }
            Button(
                onClick = onOpenFullColorGrading,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = Color(0xFF041016)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1.3f)
                    .heightIn(min = 48.dp)
                    .testTag("filters_open_pro_grading_button")
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("HSL • Curves • Wheels", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun QuickGradeSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    displayText: String,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(displayText, style = MaterialTheme.typography.labelSmall, color = CyanAccentText, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = CyanLaser,
                activeTrackColor = ElectricBlue,
                inactiveTrackColor = StudioCard
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun formatSignedPct(v: Float): String {
    val pct = (v * 100f).roundToInt()
    return if (pct > 0) "+$pct%" else "$pct%"
}

@Composable
private fun AudioSearchPanelContent(
    selectedClip: ClipSegment?,
    projectAudioTitle: String?,
    projectAudioVolume: Float,
    audioStartOffsetMs: Long,
    totalDurationMs: Long,
    playheadMs: Long,
    bgmWaveformPeaks: List<Float>,
    query: String,
    library: List<AudioTrackItem>,
    previewingAudioId: String?,
    onClipAudioChange: (Float?, Boolean?, Boolean?, Boolean?) -> Unit,
    onQueryChange: (String) -> Unit,
    onPreviewAudio: (AudioTrackItem) -> Unit,
    onAttachAudio: (AudioTrackItem) -> Unit,
    onRemoveAudio: () -> Unit,
    onBackgroundVolumeChange: (Float) -> Unit,
    onNudgeAudioOffset: (Long) -> Unit,
    onSnapAudioOffsetToPlayhead: () -> Unit,
    onResetAudioOffset: () -> Unit,
    onImportDeviceAudio: () -> Unit,
    onOpenVolumeKeyframes: () -> Unit,
    onExtractAudio: () -> Unit = {},
    onOpenVoiceover: () -> Unit = {},
    onOpenBeats: () -> Unit = {},
    extraAudioTracks: List<com.example.model.AdditionalAudioTrack> = emptyList(),
    onAddExtraAudioTrack: () -> Unit = {},
    onUpdateExtraAudioTrack: (com.example.model.AdditionalAudioTrack) -> Unit = {},
    onDeleteExtraAudioTrack: (String) -> Unit = {},
    onAutoSyncExtraAudioTrack: (String) -> Unit = {},
    onSnapExtraAudioTrackToPlayhead: (String) -> Unit = {},
    onAutoDuckBgm: () -> Unit = {},
    onOpenTrackKeyframes: (String) -> Unit = {},
    onOpenAudioKeyframes: (AudioAutomationTarget) -> Unit = {},
    onAutoCaptionAudioTracks: () -> Unit = {},
    onUpdateClipAudioCleanup: (String?, String, (ClipAudioCleanupConfig) -> ClipAudioCleanupConfig) -> Unit = { _, _, _ -> },
    onUpdateClipVoiceFx: (ClipVoiceFxConfig) -> Unit = {},
    onToggleAudioOnlyReverse: () -> Unit = {},
    onUpdateProUltraEffects: ((com.example.model.ProUltraClipEffects) -> com.example.model.ProUltraClipEffects) -> Unit = {},
    isAnalyzingSilence: Boolean = false,
    silenceCutSummary: String? = null,
    onAutoCutSilences: (Float, Long) -> Unit = { _, _ -> },
    loudnessStandard: com.example.media.LoudnessTargetStandard = com.example.media.LoudnessTargetStandard.OFF,
    loudnessAnalysisSummary: String? = null,
    onApplyLoudnessStandard: (com.example.media.LoudnessTargetStandard) -> Unit = {},
    voiceCloneProfile: com.example.media.VoiceTimbreCloneProfile? = null,
    onCalibrateVoiceClone: () -> Unit = {}
) {
    var audioTab by remember { mutableStateOf("Sounds") }
    var studioFxSubTab by remember { mutableStateOf("EQ") }
    var selectedGenre by remember { mutableStateOf("All") }
    val musicCount = remember(library) { library.count { !it.isSoundFx } }
    val sfxCount = remember(library) { library.count { it.isSoundFx } }
    val quickSfxTracks = remember(library) { library.filter { it.isSoundFx }.take(8) }
    val filteredTracks = library.filter { track ->
        val matchesTab = when (audioTab) {
            "Sound FX" -> track.isSoundFx
            "Sounds" -> !track.isSoundFx
            else -> true
        }
        val matchesGenre = audioTab != "Sounds" || selectedGenre == "All" ||
            track.categoryTag.contains(selectedGenre, ignoreCase = true)
        val matchesQuery = query.isBlank() ||
            track.title.contains(query, ignoreCase = true) ||
            track.categoryTag.contains(query, ignoreCase = true)
        matchesTab && matchesGenre && matchesQuery
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // CapCut Audio Quick Tabs: Music | Sound FX | Mixer | Studio FX (EQ/Pitch/NR) | Extracted | Voiceover | Beats
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = audioTab == "Sounds",
                onClick = { audioTab = "Sounds" },
                label = { Text("Music ($musicCount)") },
                modifier = Modifier.testTag("audio_tab_sounds")
            )
            FilterChip(
                selected = audioTab == "Sound FX",
                onClick = { audioTab = "Sound FX" },
                label = { Text("Sound FX ($sfxCount)") },
                modifier = Modifier.testTag("audio_tab_sfx")
            )
            FilterChip(
                selected = audioTab == "Mixer",
                onClick = { audioTab = "Mixer" },
                label = {
                    val countLabel = if (extraAudioTracks.isNotEmpty()) " (${extraAudioTracks.size})" else ""
                    Text("Mixer$countLabel")
                },
                modifier = Modifier.testTag("audio_tab_mixer")
            )
            FilterChip(
                selected = audioTab == "Studio FX",
                onClick = { audioTab = "Studio FX" },
                label = { Text("EQ • Pitch • NR") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldChroma.copy(alpha = 0.22f),
                    selectedLabelColor = EmeraldChroma
                ),
                modifier = Modifier.testTag("audio_tab_studio_fx")
            )
            FilterChip(
                selected = false,
                onClick = onExtractAudio,
                enabled = selectedClip != null && !selectedClip.isImage,
                label = { Text("Extracted") },
                modifier = Modifier.testTag("audio_tab_extracted")
            )
            FilterChip(
                selected = false,
                onClick = onOpenVoiceover,
                label = { Text("Voiceover") },
                modifier = Modifier.testTag("audio_tab_voiceover")
            )
            FilterChip(
                selected = false,
                onClick = onOpenBeats,
                label = { Text("Beats") },
                modifier = Modifier.testTag("audio_tab_beats")
            )
        }

        if (audioTab == "Mixer") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 305.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Quick-Launch Audio FX Rack (10-Band EQ, Pitch Control, Background Noise Reduction)
                if (selectedClip != null) {
                    val eqCfg = selectedClip.proUltraEffects.audioEqTenBand
                    val voiceCfg = selectedClip.voiceFx
                    val nrCfg = selectedClip.audioCleanup
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = eqCfg.isActive,
                            onClick = {
                                studioFxSubTab = "EQ"
                                audioTab = "Studio FX"
                            },
                            label = {
                                Text(if (eqCfg.enabled) "EQ: ${eqCfg.presetName}" else "10-Band EQ")
                            },
                            modifier = Modifier.testTag("mixer_quick_eq_chip")
                        )
                        FilterChip(
                            selected = voiceCfg.isActive,
                            onClick = {
                                studioFxSubTab = "Pitch"
                                audioTab = "Studio FX"
                            },
                            label = {
                                val pitchTxt = if (kotlin.math.abs(voiceCfg.pitchSemitones) > 0.05f) {
                                    String.format(Locale.US, "Pitch %+.1f st", voiceCfg.pitchSemitones)
                                } else {
                                    "Pitch & Voice FX"
                                }
                                Text(pitchTxt)
                            },
                            modifier = Modifier.testTag("mixer_quick_pitch_chip")
                        )
                        FilterChip(
                            selected = nrCfg.isActive,
                            onClick = {
                                studioFxSubTab = "Noise"
                                audioTab = "Studio FX"
                            },
                            label = {
                                val nrTxt = if (nrCfg.reduceNoiseEnabled) {
                                    "Denoise ${(nrCfg.noiseReductionStrength * 100).roundToInt()}%"
                                } else {
                                    "Noise Reduce"
                                }
                                Text(nrTxt)
                            },
                            modifier = Modifier.testTag("mixer_quick_noise_chip")
                        )
                    }
                }
                MultiTrackAudioMixerStrip(
                    extraTracks = extraAudioTracks,
                    onAddExtraAudioFromDevice = onAddExtraAudioTrack,
                    onUpdateTrack = onUpdateExtraAudioTrack,
                    onDeleteTrack = onDeleteExtraAudioTrack,
                    onAutoSyncTrack = onAutoSyncExtraAudioTrack,
                    selectedClip = selectedClip,
                    projectAudioTitle = projectAudioTitle,
                    projectAudioVolume = projectAudioVolume,
                    audioStartOffsetMs = audioStartOffsetMs,
                    totalDurationMs = totalDurationMs,
                    playheadMs = playheadMs,
                    quickSfxTracks = quickSfxTracks,
                    onClipAudioChange = onClipAudioChange,
                    onBackgroundVolumeChange = onBackgroundVolumeChange,
                    onRemoveBgm = onRemoveAudio,
                    onAutoDuckBgm = onAutoDuckBgm,
                    onOpenVoiceover = onOpenVoiceover,
                    onAttachSfxTrack = onAttachAudio,
                    onSnapTrackToPlayhead = onSnapExtraAudioTrackToPlayhead,
                    onOpenTrackKeyframes = onOpenTrackKeyframes,
                    onOpenAudioKeyframes = onOpenAudioKeyframes,
                    onAutoCaptionAudioTracks = onAutoCaptionAudioTracks
                )
            }
        } else if (audioTab == "Studio FX") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 315.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = studioFxSubTab == "EQ",
                        onClick = { studioFxSubTab = "EQ" },
                        label = { Text("10-Band EQ") },
                        modifier = Modifier.testTag("audio_studio_sub_eq")
                    )
                    FilterChip(
                        selected = studioFxSubTab == "Pitch",
                        onClick = { studioFxSubTab = "Pitch" },
                        label = { Text("Pitch & Voice") },
                        modifier = Modifier.testTag("audio_studio_sub_pitch")
                    )
                    FilterChip(
                        selected = studioFxSubTab == "Noise",
                        onClick = { studioFxSubTab = "Noise" },
                        label = { Text("Noise Reduce") },
                        modifier = Modifier.testTag("audio_studio_sub_noise")
                    )
                }
                when (studioFxSubTab) {
                    "EQ" -> TenBandEqInspectorPanel(
                        clip = selectedClip,
                        onUpdateProEffects = onUpdateProUltraEffects
                    )
                    "Pitch" -> if (selectedClip != null) {
                        VoiceFxAndIsolationPanel(
                            config = selectedClip.voiceFx,
                            onUpdate = onUpdateClipVoiceFx,
                            onToggleAudioOnlyReverse = onToggleAudioOnlyReverse
                        )
                    } else {
                        Text(
                            text = "Select a clip on the timeline to adjust pitch and voice effects.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    else -> NoiseReductionInspectorPanel(
                        clip = selectedClip,
                        onUpdateAudioCleanup = onUpdateClipAudioCleanup,
                        onClipAudioChange = onClipAudioChange,
                        isAnalyzingSilence = isAnalyzingSilence,
                        silenceCutSummary = silenceCutSummary,
                        onAutoCutSilences = onAutoCutSilences,
                        loudnessStandard = loudnessStandard,
                        loudnessAnalysisSummary = loudnessAnalysisSummary,
                        onApplyLoudnessStandard = onApplyLoudnessStandard,
                        voiceCloneProfile = voiceCloneProfile,
                        onCalibrateVoiceClone = onCalibrateVoiceClone
                    )
                }
            }
        } else {
            if (audioTab == "Sounds") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                com.example.media.OfflineAudioSynthesizer.musicGenres.forEach { genre ->
                    val active = selectedGenre == genre
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(if (active) Color(0xFFEC4899) else StudioElevated)
                            .border(
                                1.dp,
                                if (active) Color(0xFFEC4899) else StudioBorder,
                                RoundedCornerShape(50)
                            )
                            .clickable { selectedGenre = genre }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("audio_genre_${genre.lowercase(Locale.US)}")
                    ) {
                        Text(
                            text = genre,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color.White else TextSecondary
                        )
                    }
                }
            }
        }

        // Quick Multi-Track Mixer Summary Row inside Music & Sound FX tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .clickable { audioTab = "Mixer" }
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("audio_open_mixer_banner"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(16.dp))
                Text(
                    text = "Multi-Track Mixer • ${extraAudioTracks.size} Voiceover/SFX stems",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "Open Mixer →",
                style = MaterialTheme.typography.labelSmall,
                color = CyanLaser,
                fontWeight = FontWeight.Bold
            )
        }

        // Selected clip audio volume/mute controls
        if (selectedClip != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioElevated)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onClipAudioChange(null, !selectedClip.isMuted, null, null) }
                ) {
                    Icon(
                        imageVector = if (selectedClip.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                        contentDescription = if (selectedClip.isMuted) "Unmute clip" else "Mute clip",
                        tint = if (selectedClip.isMuted) RoseTrim else CyanAccentText
                    )
                }
                Text(
                    text = "Clip Vol",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Slider(
                    value = if (selectedClip.isMuted) 0f else selectedClip.volume,
                    onValueChange = { onClipAudioChange(it, it < 0.02f, null, null) },
                    valueRange = 0f..1.5f,
                    colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = ElectricBlue),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                Text(
                    text = if (selectedClip.isMuted) "Mute" else "${(selectedClip.volume * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
            }
        }

        // Attached background track bar + Waveform Sync Offset controls
        if (!projectAudioTitle.isNullOrBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFEC4899).copy(alpha = 0.10f))
                    .border(1.dp, Color(0xFFEC4899), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BGM: $projectAudioTitle",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Slider(
                        value = projectAudioVolume,
                        onValueChange = onBackgroundVolumeChange,
                        valueRange = 0f..1.5f,
                        modifier = Modifier.width(88.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFDB2777),
                            activeTrackColor = Color(0xFFEC4899)
                        )
                    )
                    OutlinedButton(
                        onClick = onOpenVolumeKeyframes,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("bgm_open_keyframes_button")
                    ) {
                        Text("Curve", style = MaterialTheme.typography.labelSmall, color = Color(0xFFF472B6))
                    }
                    IconButton(onClick = onRemoveAudio) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Remove background music",
                            tint = RoseTrim,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (bgmWaveformPeaks.isNotEmpty()) {
                    WaveformBarsCanvas(
                        peaks = bgmWaveformPeaks,
                        barColor = Color(0xFFDB2777).copy(alpha = 0.75f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(StudioCard)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Sync: +${formatTimecode(audioStartOffsetMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccentText
                    )
                    OutlinedButton(
                        onClick = { onNudgeAudioOffset(-200L) },
                        shape = RoundedCornerShape(7.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("bgm_nudge_back_button")
                    ) {
                        Text("-0.2s", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = { onNudgeAudioOffset(200L) },
                        shape = RoundedCornerShape(7.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("bgm_nudge_forward_button")
                    ) {
                        Text("+0.2s", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = onSnapAudioOffsetToPlayhead,
                        shape = RoundedCornerShape(7.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("bgm_sync_playhead_button")
                    ) {
                        Text(
                            stringResource(R.string.audio_sync_to_playhead),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccentText
                        )
                    }
                    if (audioStartOffsetMs > 0L) {
                        OutlinedButton(
                            onClick = onResetAudioOffset,
                            shape = RoundedCornerShape(7.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("bgm_reset_offset_button")
                        ) {
                            Text("0.0s", style = MaterialTheme.typography.labelSmall, color = RoseTrim)
                        }
                    }
                }
            }
        }

        // Search + Import Audio Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search offline beats & SFX...", color = TextMuted) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = "Search audio", tint = Color(0xFFEC4899))
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = StudioElevated,
                    unfocusedContainerColor = StudioElevated,
                    focusedBorderColor = Color(0xFFEC4899),
                    unfocusedBorderColor = StudioBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("audio_search_input")
            )

            OutlinedButton(
                onClick = onImportDeviceAudio,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("import_device_audio_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AudioFile,
                    contentDescription = "Import audio file",
                    tint = CyanAccentText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Device", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 165.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filteredTracks, key = { it.id }) { track ->
                val isPreviewing = previewingAudioId == track.id
                val isLayeredSfx = track.isSoundFx && extraAudioTracks.any { it.title == "SFX: ${track.title}" }
                val isAttached = if (track.isSoundFx) isLayeredSfx else projectAudioTitle == track.title
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isAttached) Color(0xFFEC4899).copy(alpha = 0.12f) else StudioElevated)
                        .border(
                            1.dp,
                            if (isAttached) Color(0xFFEC4899) else StudioBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onPreviewAudio(track) },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(StudioCard)
                    ) {
                        Icon(
                            imageVector = if (isPreviewing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = if (isPreviewing) "Stop audio preview" else "Preview audio track",
                            tint = if (isPreviewing) Color(0xFFBE185D) else TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.categoryTag} • ${formatTimecode(track.durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Button(
                        onClick = { onAttachAudio(track) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                track.isSoundFx -> AmberSpeed
                                isAttached -> EmeraldChroma
                                else -> ElectricBlue
                            },
                            contentColor = if (track.isSoundFx) Color(0xFF041016) else Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = when {
                                track.isSoundFx -> "+ Layer"
                                isAttached -> "Added"
                                else -> "Use"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun TrimPanelContent(
    clip: ClipSegment,
    clipIndex: Int = 0,
    clipCount: Int = 1,
    clipTimelineStartMs: Long,
    playheadMs: Long,
    trimMode: com.example.model.TrimMode = com.example.model.TrimMode.TRIM,
    onSelectTrimMode: (com.example.model.TrimMode) -> Unit = {},
    onSlipWindow: (Long) -> Unit = {},
    onSlideClip: (Int) -> Unit = {},
    onSeekTo: (Long) -> Unit,
    onTrimChange: (Long, Long) -> Unit
) {
    val maxDur = clip.sourceDurationMs.coerceAtLeast(1000L).toFloat()
    val startF = clip.trimStartMs.toFloat().coerceIn(0f, maxDur - 400f)
    val endF = clip.trimEndMs.toFloat().coerceIn(startF + 400f, maxDur)
    val startFrac = (startF / maxDur).coerceIn(0f, 1f)
    val endFrac = (endF / maxDur).coerceIn(startFrac, 1f)

    val localEditedPlayhead = (playheadMs - clipTimelineStartMs).coerceIn(0L, clip.editedDurationMs)
    val playheadRawMs = (clip.trimStartMs + (localEditedPlayhead * clip.speed).toLong())
        .coerceIn(0L, clip.sourceDurationMs)
    val playheadFrac = (playheadRawMs.toFloat() / maxDur).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Trim / Slip / Slide Mode Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            com.example.model.TrimMode.entries.forEach { mode ->
                FilterChip(
                    selected = trimMode == mode,
                    onClick = { onSelectTrimMode(mode) },
                    label = { Text(mode.label, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White,
                        containerColor = StudioElevated,
                        labelColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("trim_mode_${mode.id}")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "In: ${formatTimecode(clip.trimStartMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = CyanAccentText
            )
            Text(
                text = "Duration: ${formatTimecode(clip.editedDurationMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary
            )
            Text(
                text = "Out: ${formatTimecode(clip.trimEndMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = CyanAccentText
            )
        }

        // Interactive Zoomed Audio Waveform Trim Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(VideoStageDark)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .pointerInput(clip.id, clip.trimStartMs, clip.trimEndMs, clip.speed) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val tappedRawMs = (frac * clip.sourceDurationMs).toLong()
                        val clampedRaw = tappedRawMs.coerceIn(clip.trimStartMs, clip.trimEndMs)
                        val editedOffset = ((clampedRaw - clip.trimStartMs) / clip.speed.coerceIn(0.25f, 4f)).toLong()
                        onSeekTo(clipTimelineStartMs + editedOffset)
                    }
                }
                .testTag("waveform_trim_canvas")
        ) {
            if (clip.waveformPeaks.isNotEmpty()) {
                WaveformBarsCanvas(
                    peaks = clip.waveformPeaks,
                    barColor = CyanLaser.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                )
            } else {
                Text(
                    text = if (clip.isImage) "Image clip • No audio waveform" else "Analyzing clip audio waveform…",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Shade trimmed-out wings + draw In/Out handles & playhead cursor
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val inX = w * startFrac
                val outX = w * endFrac

                if (inX > 0f) {
                    drawRect(
                        color = Color.Black.copy(alpha = 0.62f),
                        topLeft = Offset.Zero,
                        size = Size(inX, h)
                    )
                }
                if (outX < w) {
                    drawRect(
                        color = Color.Black.copy(alpha = 0.62f),
                        topLeft = Offset(outX, 0f),
                        size = Size(w - outX, h)
                    )
                }

                // Active trim brackets
                drawLine(color = CyanLaser, start = Offset(inX, 0f), end = Offset(inX, h), strokeWidth = 4f)
                drawLine(color = CyanLaser, start = Offset(outX, 0f), end = Offset(outX, h), strokeWidth = 4f)

                // Current playhead marker
                val playX = w * playheadFrac
                drawLine(color = AmberSpeed, start = Offset(playX, 0f), end = Offset(playX, h), strokeWidth = 2.5f)
            }
        }

        when (trimMode) {
            com.example.model.TrimMode.TRIM -> {
                Text(
                    text = stringResource(R.string.waveform_trim_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                RangeSlider(
                    value = startF..endF,
                    onValueChange = { range ->
                        val newStart = range.start.toLong()
                        val newEnd = range.endInclusive.toLong().coerceAtLeast(newStart + 400L)
                        onTrimChange(newStart, newEnd)
                    },
                    valueRange = 0f..maxDur,
                    colors = SliderDefaults.colors(
                        thumbColor = CyanLaser,
                        activeTrackColor = ElectricBlue,
                        inactiveTrackColor = StudioCard
                    ),
                    modifier = Modifier.testTag("trim_range_slider")
                )
            }
            com.example.model.TrimMode.SLIP -> {
                val windowLen = (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(400L)
                val maxStart = (clip.sourceDurationMs - windowLen).coerceAtLeast(0L)
                Text(
                    text = "Shift source media inside fixed duration (${formatTimecode(windowLen)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSlipWindow(-250L) },
                        enabled = clip.trimStartMs > 0L,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("trim_slip_back_button")
                    ) {
                        Text("← -250ms", color = CyanAccentText)
                    }
                    OutlinedButton(
                        onClick = { onSlipWindow(250L) },
                        enabled = clip.trimEndMs < clip.sourceDurationMs,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("trim_slip_forward_button")
                    ) {
                        Text("+250ms →", color = CyanAccentText)
                    }
                }
                if (maxStart > 0L) {
                    Slider(
                        value = clip.trimStartMs.toFloat().coerceIn(0f, maxStart.toFloat()),
                        onValueChange = { newStart ->
                            onSlipWindow(newStart.toLong() - clip.trimStartMs)
                        },
                        valueRange = 0f..maxStart.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = AmberSpeed,
                            activeTrackColor = AmberSpeed,
                            inactiveTrackColor = StudioCard
                        ),
                        modifier = Modifier.testTag("trim_slip_slider")
                    )
                }
            }
            com.example.model.TrimMode.SLIDE -> {
                Text(
                    text = "Slide clip position in timeline (Clip ${clipIndex + 1} of $clipCount)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSlideClip(-1) },
                        enabled = clipIndex > 0,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("trim_slide_left_button")
                    ) {
                        Text("← Move Left", color = CyanAccentText)
                    }
                    OutlinedButton(
                        onClick = { onSlideClip(1) },
                        enabled = clipIndex < clipCount - 1,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("trim_slide_right_button")
                    ) {
                        Text("Move Right →", color = CyanAccentText)
                    }
                }
            }
        }
    }
}

private fun toolBeginnerTip(tool: EditorTool): String = when (tool) {
    EditorTool.ENHANCE -> "One-tap sharpness, clarity & low-light HD boost"
    EditorTool.COLOR_GRADE -> "Fine-tune brightness, contrast, colors & 3D LUTs"
    EditorTool.TEXT_OVERLAY -> "Add styled titles, animations, captions or lyrics"
    EditorTool.EFFECTS -> "Apply cinematic glow, glitch, blur & action VFX"
    EditorTool.STICKERS -> "Place animated emojis, badges & GIF stickers"
    EditorTool.VOICE_STUDIO -> "Record, clean & master studio-grade voiceovers"
    EditorTool.SPLIT -> "Cut the clip into two parts at the playhead"
    EditorTool.SPEED -> "Slow down, speed up, or use curved speed ramps"
    EditorTool.ANIMATION -> "Add smooth intro, outro & combo clip motion"
    EditorTool.STYLE -> "Transform your footage with instant visual styles"
    EditorTool.REMOVE_BG -> "Erase video background or key out green screen"
    EditorTool.CROP -> "Crop, rotate, flip, zoom & frame your clip"
    EditorTool.MASK -> "Reveal or hide areas using shapes & split masks"
    EditorTool.NOISE_REDUCE -> "Clean hiss, wind & background noise from audio"
    EditorTool.VOICE_FX -> "Change voice pitch & add fun studio voice effects"
    EditorTool.AUDIO_ISOLATION -> "Separate vocals cleanly from background music"
    EditorTool.RETOUCH -> "Smooth skin tone & brighten portraits naturally"
    EditorTool.MOTION_BLUR -> "Add silky cinema motion blur to fast movements"
    EditorTool.CAMERA_TRACKING -> "Lock camera focus onto moving subjects automatically"
    EditorTool.RELIGHT -> "Add studio key light & colorful rim lighting"
    EditorTool.DRAW -> "Sketch freehand neon lines & highlights on video"
    EditorTool.OPACITY -> "Fade clip transparency smoothly from 0% to 100%"
    EditorTool.CANVAS -> "Fill empty edges with blur, colors or patterns"
    EditorTool.FREEZE -> "Capture a still freeze-frame right at the playhead"
    EditorTool.STABILIZE -> "Smooth out shaky handheld camera footage"
    EditorTool.KEYFRAMES -> "Animate smooth pan, zoom & rotation over time"
    EditorTool.PIP_OVERLAY -> "Layer extra videos or photos on top (PiP)"
    EditorTool.CHROMA_KEY -> "Remove green or blue screen with edge spill control"
    EditorTool.FILTERS -> "Apply one-tap film & cinematic color looks"
    EditorTool.TRANSITIONS -> "Blend cleanly between two clips with smooth motion"
    EditorTool.AUDIO -> "Add built-in music, 50 SFX, beats or your own songs"
    EditorTool.AUDIO_KEYFRAMES -> "Adjust clip volume & automate smooth audio fades"
    EditorTool.BEATS -> "Detect music beats to cut your clips on rhythm"
    EditorTool.RECORD_VOICEOVER -> "Record live narration right over your timeline"
    EditorTool.AUTO_CAPTIONS -> "Auto-generate Hinglish, Hindi or English subtitles"
    EditorTool.TEXT_TO_SPEECH -> "Turn typed scripts into natural AI voiceovers"
    EditorTool.AUTO_LYRICS -> "Generate timed lyric captions for music videos"
    EditorTool.TRANSFORM_3D -> "Rotate & tilt clips in true 3D perspective space"
    EditorTool.ADJUSTMENT_LAYER -> "Apply one color grade or VFX across all clips below"
    EditorTool.AUTO_REFRAME -> "Auto-crop & keep your subject centered for Reels"
    EditorTool.OBJECT_TRACK -> "Pin text or stickers to follow a moving object"
    EditorTool.COMPOUND_CLIP -> "Group multiple clips together into one clean clip"
    EditorTool.TELEPROMPTER_CAMERA -> "Record video while reading your script on screen"
    EditorTool.CLOUD_SYNC -> "Backup projects to cloud & browse community templates"
    EditorTool.AI_STUDIO -> "Generate AI voices, images & video clips"
    EditorTool.AI_ASSISTANT -> "Chat for viral hooks, scripts & editing ideas"
    EditorTool.TRIM -> "Drag handles to shorten the start or end of your clip"
    EditorTool.GRAPH_EDITOR -> "Drag P1 & P2 Bezier handles for silky pro speed & motion easing"
    EditorTool.PARTICLE_VFX -> "Add 3D rain, snow, sparks, liquid warp & freehand pen mask"
    EditorTool.FACE_BEAUTY -> "Pro face slim, skin smooth, eye & teeth brighten sliders"
    EditorTool.COLLAGE_GRID -> "Create 2-up, 3-up & 4-grid split-screen collage frames"
    EditorTool.AUDIO_VISUALIZER -> "Overlay reactive music spectrum bars, neon rings & waves"
    EditorTool.TEN_BAND_EQ -> "Sculpt 31Hz–16kHz audio frequencies & L-Cut / J-Cut offset"
    EditorTool.DIRECTOR_LAB -> "Beat-reactive GPU FX, 1-prompt AI Director, Color-Pop & Social Safe Zones"
}
