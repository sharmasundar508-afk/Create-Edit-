package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.media.AudioVolumeEnvelope
import com.example.media.AudioWaveformMath
import com.example.media.TimelineScaleMath
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import com.example.model.BeatMarker
import com.example.model.ClipSegment
import com.example.model.ColorFilterPreset
import com.example.ui.theme.RoseTrim
import com.example.model.OverlayClipSegment
import com.example.model.StickerOverlayItem
import com.example.model.TextOverlayItem
import com.example.model.VideoEffectClip
import com.example.model.VisualEffectPreset
import com.example.model.VolumeKeyframe
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EditorDarkBg
import com.example.ui.theme.EditorDarkBorder
import com.example.ui.theme.EditorDarkCard
import com.example.ui.theme.EditorDarkSurface
import com.example.ui.theme.EditorTextPrimary
import com.example.ui.theme.EditorTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.OnAccentInk
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TealTransition
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletEffect
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TimelineWorkspace(
    clips: List<ClipSegment>,
    overlayClips: List<OverlayClipSegment> = emptyList(),
    textOverlays: List<TextOverlayItem> = emptyList(),
    effectClips: List<VideoEffectClip> = emptyList(),
    stickerOverlays: List<StickerOverlayItem> = emptyList(),
    selectedClipId: String?,
    selectedOverlayId: String? = null,
    selectedTextOverlayId: String? = null,
    selectedEffectClipId: String? = null,
    selectedStickerId: String? = null,
    activeTransitionAfterClipId: String? = null,
    playheadMsFlow: StateFlow<Long>? = null,
    playheadMs: Long = 0L,
    isPlaying: Boolean = false,
    totalDurationMs: Long,
    timelineZoomDpPerSec: Float = TimelineScaleMath.DEFAULT_DP_PER_SEC,
    audioTrackTitle: String?,
    audioVolume: Float = 0.75f,
    audioStartOffsetMs: Long = 0L,
    audioLooping: Boolean = true,
    bgmVolumeKeyframes: List<VolumeKeyframe> = emptyList(),
    bgmWaveformPeaks: List<Float> = emptyList(),
    beatMarkers: List<BeatMarker> = emptyList(),
    onTimelineZoomChange: (Float) -> Unit = {},
    onSelectClip: (String) -> Unit,
    onSelectOverlay: (String) -> Unit = {},
    onDragOverlayStartMs: (String, Long) -> Unit = { _, _ -> },
    onOpenPipTool: () -> Unit = {},
    onSelectTextOverlay: (String) -> Unit = {},
    onDragTextOverlayStartMs: (String, Long) -> Unit = { _, _ -> },
    onResizeTextOverlayTiming: (String, Long, Long) -> Unit = { _, _, _ -> },
    onOpenTextTool: () -> Unit = {},
    onSelectEffectClip: (String) -> Unit = {},
    onUpdateEffectClipTiming: (String, Long, Long) -> Unit = { _, _, _ -> },
    onOpenEffectsTool: () -> Unit = {},
    onSelectSticker: (String) -> Unit = {},
    onUpdateStickerTiming: (String, Long, Long) -> Unit = { _, _, _ -> },
    onOpenStickersTool: () -> Unit = {},
    onEditTransition: (String) -> Unit = {},
    onSeekTo: (Long) -> Unit,
    onAddClip: () -> Unit,
    onOpenTemplates: () -> Unit = {},
    onDuplicateClip: () -> Unit,
    onOpenAudioTool: () -> Unit,
    onOpenVolumeKeyframes: () -> Unit = {},
    onDragAudioStartOffset: (Long) -> Unit = {},
    isSelectedClipMuted: Boolean = false,
    onToggleSelectedClipMute: () -> Unit = {},
    onCaptureCoverFrame: () -> Unit = {},
    adjustmentLayers: List<com.example.model.AdjustmentLayerClip> = emptyList(),
    selectedAdjustmentLayerId: String? = null,
    onSelectAdjustmentLayer: (String) -> Unit = {},
    onUpdateAdjustmentLayerTiming: (String, Long, Long) -> Unit = { _, _, _ -> },
    onOpenAdjustmentLayerTool: () -> Unit = {},
    extraAudioTracks: List<com.example.model.AdditionalAudioTrack> = emptyList(),
    onDragExtraAudioStartMs: (String, Long) -> Unit = { _, _ -> },
    onToggleExtraAudioMute: (String) -> Unit = {},
    onToggleExtraAudioSolo: (String) -> Unit = {},
    onOpenExtraAudioKeyframes: (String) -> Unit = {},
    magneticSnapEnabled: Boolean = true,
    onToggleMagneticSnap: () -> Unit = {},
    onDirectTrimClip: (String, Long, Long) -> Unit = { _, _, _ -> },
    onMoveClipOrder: (String, Int) -> Unit = { _, _ -> },
    onReorderClip: (Int, Int) -> Unit = { _, _ -> },
    onRippleDeleteClip: (String) -> Unit = {},
    timelineMarkersMs: List<Long> = emptyList(),
    onAddTimelineMarker: () -> Unit = {},
    onBeatAutoSyncClips: (() -> Unit)? = null,
    isTextTrackLocked: Boolean = false,
    onToggleTextTrackLock: () -> Unit = {},
    isTextTrackHidden: Boolean = false,
    onToggleTextTrackHide: () -> Unit = {},
    editingCompoundGroupLabel: String? = null,
    onExitCompoundGroup: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Local 60fps interactive zoom state synced cleanly with ViewModel for zero-jank pinch gestures
    var liveZoomDpPerSec by remember { mutableFloatStateOf(TimelineScaleMath.clampZoom(timelineZoomDpPerSec)) }
    LaunchedEffect(timelineZoomDpPerSec) {
        val clamped = TimelineScaleMath.clampZoom(timelineZoomDpPerSec)
        if (abs(liveZoomDpPerSec - clamped) > 0.5f) {
            liveZoomDpPerSec = clamped
        }
    }
    val pxPerSecond = liveZoomDpPerSec.dp
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(EditorDarkSurface)
            .padding(top = 2.dp, bottom = 4.dp)
    ) {
        // Subtle compact CapCut dark track header & zoom controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
            ) {
                if (clips.isNotEmpty()) {
                    if (textOverlays.isNotEmpty()) {
                        Text(
                            text = "T(${textOverlays.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberSpeed,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(AmberSpeed.copy(alpha = 0.20f))
                                .clickable { onOpenTextTool() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("timeline_text_header_button")
                        )
                    }
                    if (effectClips.isNotEmpty()) {
                        Text(
                            text = "FX(${effectClips.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = VioletEffect,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(VioletEffect.copy(alpha = 0.20f))
                                .clickable { onOpenEffectsTool() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("timeline_fx_header_button")
                        )
                    }
                    if (stickerOverlays.isNotEmpty()) {
                        Text(
                            text = "Stk(${stickerOverlays.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF472B6),
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFFEC4899).copy(alpha = 0.20f))
                                .clickable { onOpenStickersTool() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("timeline_sticker_header_button")
                        )
                    }
                    if (overlayClips.isNotEmpty()) {
                        Text(
                            text = "PiP(${overlayClips.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanLaser,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(CyanLaser.copy(alpha = 0.18f))
                                .clickable { onOpenPipTool() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("timeline_pip_header_button")
                        )
                    }
                    if (adjustmentLayers.isNotEmpty()) {
                        Text(
                            text = "Adj(${adjustmentLayers.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFC084FC),
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFFA855F7).copy(alpha = 0.22f))
                                .clickable { onOpenAdjustmentLayerTool() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("timeline_adj_header_button")
                        )
                    }
                    Text(
                        text = if (magneticSnapEnabled) "Snap ON" else "Snap",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (magneticSnapEnabled) FontWeight.Bold else FontWeight.Normal,
                        color = if (magneticSnapEnabled) CyanLaser else EditorTextSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (magneticSnapEnabled) CyanLaser.copy(alpha = 0.18f) else EditorDarkCard)
                            .border(
                                0.8.dp,
                                if (magneticSnapEnabled) CyanLaser.copy(alpha = 0.65f) else Color.Transparent,
                                RoundedCornerShape(5.dp)
                            )
                            .clickable { onToggleMagneticSnap() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("timeline_magnetic_snap_toggle")
                    )
                    Text(
                        text = if (timelineMarkersMs.isEmpty()) "+ Mark" else "★(${timelineMarkersMs.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = CyanLaser,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(CyanLaser.copy(alpha = 0.14f))
                            .clickable { onAddTimelineMarker() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("timeline_add_marker_button")
                    )
                    if (beatMarkers.isNotEmpty() && onBeatAutoSyncClips != null) {
                        Text(
                            text = "Beat Sync",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF061016),
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(AmberSpeed)
                                .clickable { onBeatAutoSyncClips() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("timeline_beat_sync_button")
                        )
                    }
                    if (textOverlays.isNotEmpty()) {
                        Text(
                            text = if (isTextTrackLocked) "T🔒" else "T🔓",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isTextTrackLocked) RoseTrim else EditorTextSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (isTextTrackLocked) RoseTrim.copy(alpha = 0.18f) else EditorDarkCard)
                                .clickable { onToggleTextTrackLock() }
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                .testTag("timeline_text_lock_toggle")
                        )
                        Text(
                            text = if (isTextTrackHidden) "T✕" else "T👁",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isTextTrackHidden) AmberSpeed else EditorTextSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (isTextTrackHidden) AmberSpeed.copy(alpha = 0.18f) else EditorDarkCard)
                                .clickable { onToggleTextTrackHide() }
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                .testTag("timeline_text_hide_toggle")
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (clips.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            val next = TimelineScaleMath.clampZoom(liveZoomDpPerSec * 0.78f)
                            liveZoomDpPerSec = next
                            onTimelineZoomChange(next)
                        },
                        modifier = Modifier
                            .size(26.dp)
                            .testTag("timeline_zoom_out_button")
                    ) {
                        Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out timeline", tint = EditorTextSecondary, modifier = Modifier.size(15.dp))
                    }
                    Text(
                        text = TimelineScaleMath.zoomFactorLabel(liveZoomDpPerSec),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = EditorTextPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(EditorDarkCard)
                            .clickable {
                                liveZoomDpPerSec = TimelineScaleMath.DEFAULT_DP_PER_SEC
                                onTimelineZoomChange(TimelineScaleMath.DEFAULT_DP_PER_SEC)
                            }
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                            .testTag("timeline_zoom_reset_badge")
                    )
                    IconButton(
                        onClick = {
                            val next = TimelineScaleMath.clampZoom(liveZoomDpPerSec * 1.28f)
                            liveZoomDpPerSec = next
                            onTimelineZoomChange(next)
                        },
                        modifier = Modifier
                            .size(26.dp)
                            .testTag("timeline_zoom_in_button")
                    ) {
                        Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in timeline", tint = EditorTextSecondary, modifier = Modifier.size(15.dp))
                    }
                    if (selectedClipId != null && clips.size > 1) {
                        val selIdx = clips.indexOfFirst { it.id == selectedClipId }
                        if (selIdx > 0) {
                            Text(
                                text = "◀",
                                style = MaterialTheme.typography.labelSmall,
                                color = EditorTextPrimary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(EditorDarkCard)
                                    .clickable { onMoveClipOrder(selectedClipId, -1) }
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                                    .testTag("timeline_reorder_left_button")
                            )
                        }
                        if (selIdx in 0 until clips.lastIndex) {
                            Text(
                                text = "▶",
                                style = MaterialTheme.typography.labelSmall,
                                color = EditorTextPrimary,
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(EditorDarkCard)
                                    .clickable { onMoveClipOrder(selectedClipId, 1) }
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                                    .testTag("timeline_reorder_right_button")
                            )
                        }
                    }
                    IconButton(
                        onClick = onDuplicateClip,
                        modifier = Modifier
                            .size(26.dp)
                            .testTag("duplicate_clip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Duplicate selected clip",
                            tint = EditorTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (selectedClipId != null && clips.size > 1) {
                        Text(
                            text = "Ripple×",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = com.example.ui.theme.RoseTrim,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(com.example.ui.theme.RoseTrim.copy(alpha = 0.14f))
                                .clickable { onRippleDeleteClip(selectedClipId) }
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                .testTag("timeline_ripple_delete_button")
                        )
                    }
                }
            }
        }

        if (clips.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EditorDarkSurface)
                        .border(1.dp, EditorDarkBorder, RoundedCornerShape(12.dp))
                        .clickable { onAddClip() }
                        .testTag("empty_timeline_dropzone"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add clip to timeline",
                            tint = EditorTextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Add Clips",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = EditorTextPrimary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EditorDarkCard)
                        .border(1.dp, CyanLaser.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .clickable { onOpenTemplates() }
                        .testTag("empty_timeline_templates_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Templates",
                            tint = CyanLaser,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Templates",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = EditorTextPrimary
                        )
                    }
                }
            }
        } else {
            // Isolated 60fps Playhead Scrub Bar (recomposition scoped ONLY to this tiny row)
            IsolatedPlayheadScrubberRow(
                playheadMsFlow = playheadMsFlow,
                fallbackPlayheadMs = playheadMs,
                totalDurationMs = totalDurationMs,
                onSeekTo = onSeekTo,
                onFitTimeline = { viewportWidthDp ->
                    val fitZoom = TimelineScaleMath.computeFitToScreenZoom(totalDurationMs, viewportWidthDp)
                    liveZoomDpPerSec = fitZoom
                    onTimelineZoomChange(fitZoom)
                    coroutineScope.launch { scrollState.animateScrollTo(0) }
                }
            )

            // Multi-track horizontal scroll container with buttery 60fps fling + 2-finger focal-anchored pinch-to-zoom
            val sideGutterDp = 104.dp
            val sideGutterPx = with(density) { sideGutterDp.toPx() }
            val latestZoom by rememberUpdatedState(liveZoomDpPerSec)
            val latestOnZoomCommit by rememberUpdatedState(onTimelineZoomChange)
            var isActivelyPinching by remember { mutableStateOf(false) }
            var pendingFocalScrollPx by remember { mutableStateOf<Float?>(null) }

            val totalTrackWidthDp: Dp = remember(totalDurationMs, pxPerSecond) {
                ((totalDurationMs / 1000f) * pxPerSecond.value).coerceAtLeast(180f).dp
            }
            // Post-layout focal scroll anchoring so zooming in near the right edge never clips or jumps
            LaunchedEffect(liveZoomDpPerSec, totalTrackWidthDp) {
                val target = pendingFocalScrollPx ?: return@LaunchedEffect
                pendingFocalScrollPx = null
                scrollState.scrollTo(target.roundToInt().coerceIn(0, scrollState.maxValue.coerceAtLeast(0)))
            }

            // Isolated zero-UI auto-follow helper so 60fps playhead ticks NEVER recompose clips/waveforms
            if (isPlaying && playheadMsFlow != null && !isActivelyPinching) {
                IsolatedTimelineAutoFollowEffect(
                    playheadMsFlow = playheadMsFlow,
                    scrollState = scrollState,
                    pxPerSecond = pxPerSecond,
                    sideGutterPx = sideGutterPx,
                    densityScale = density.density,
                    isActivelyPinching = isActivelyPinching
                )
            }

            // Reverse CapCut sync: dragging/scrolling the timeline manually while paused live-seeks the video
            val latestOnSeekTo by rememberUpdatedState(onSeekTo)
            LaunchedEffect(scrollState.value, isPlaying, isActivelyPinching, pxPerSecond, totalDurationMs) {
                if (!isPlaying && scrollState.isScrollInProgress && !isActivelyPinching && totalDurationMs > 0L) {
                    val pxPerMs = (pxPerSecond.value * density.density) / 1000f
                    if (pxPerMs > 0f) {
                        val seekMs = (scrollState.value / pxPerMs).toLong().coerceIn(0L, totalDurationMs)
                        latestOnSeekTo(seekMs)
                    }
                }
            }

            val extraAudioRowsCount = extraAudioTracks.size.coerceAtMost(6)
            val containerHeightDp = 136.dp +
                (if (overlayClips.isNotEmpty()) 33.dp else 0.dp) +
                (if (textOverlays.isNotEmpty()) 33.dp else 0.dp) +
                (if (effectClips.isNotEmpty()) 33.dp else 0.dp) +
                (if (stickerOverlays.isNotEmpty()) 33.dp else 0.dp) +
                (if (adjustmentLayers.isNotEmpty()) 33.dp else 0.dp) +
                (extraAudioRowsCount * 35).dp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(containerHeightDp)
                    .background(EditorDarkSurface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // Two-finger pinch-to-zoom + simultaneous 2-finger pan at Initial pass: never blocks 1-finger fling scrolling!
                        .pointerInput(density, sideGutterPx) {
                            awaitEachGesture {
                                var isPinching = false
                                var lastCommittedZoom = latestZoom
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount >= 2) {
                                        val zoomFactor = event.calculateZoom()
                                        val panX = event.calculatePan().x
                                        if (abs(zoomFactor - 1f) > 0.002f || abs(panX) > 0.5f) {
                                            isPinching = true
                                            isActivelyPinching = true
                                            val centroid = event.calculateCentroid(useCurrent = true)
                                            val (nextZoom, nextScrollPx) = TimelineScaleMath.computePinchZoom(
                                                currentZoomDpPerSec = latestZoom,
                                                zoomGestureFactor = zoomFactor,
                                                currentScrollPx = scrollState.value.toFloat(),
                                                centroidViewportX = centroid.x,
                                                density = density.density,
                                                leadingGutterPx = sideGutterPx
                                            )
                                            val adjustedScroll = (nextScrollPx - panX).coerceAtLeast(0f)
                                            liveZoomDpPerSec = nextZoom
                                            lastCommittedZoom = nextZoom
                                            pendingFocalScrollPx = adjustedScroll
                                            scrollState.dispatchRawDelta(adjustedScroll - scrollState.value.toFloat())
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                                if (isPinching) {
                                    isActivelyPinching = false
                                    latestOnZoomCommit(lastCommittedZoom)
                                }
                            }
                        }
                        .horizontalScroll(scrollState)
                        .testTag("timeline_scroll_viewport")
                ) {
                    Box(
                        modifier = Modifier
                            .width(totalTrackWidthDp + sideGutterDp + 76.dp)
                            .fillMaxHeight()
                    ) {
                    // Authentic CapCut inline left-of-timeline Mute & Cover controls (matching Image 1 & 2)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 8.dp, top = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Mute clip audio button
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .width(44.dp)
                                .height(50.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onToggleSelectedClipMute() }
                                .testTag("timeline_mute_clip_audio_button")
                        ) {
                            Icon(
                                imageVector = if (isSelectedClipMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                contentDescription = if (isSelectedClipMuted) "Unmute clip audio" else "Mute clip audio",
                                tint = if (isSelectedClipMuted) CyanLaser else EditorTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isSelectedClipMuted) "Muted" else "Mute",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp
                                ),
                                color = if (isSelectedClipMuted) Color(0xFFEF4444) else EditorTextSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }

                        // Cover thumbnail button (captures freeze frame cover at playhead)
                        Box(
                            modifier = Modifier
                                .size(width = 42.dp, height = 50.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(EditorDarkCard)
                                .border(0.8.dp, EditorDarkBorder, RoundedCornerShape(6.dp))
                                .clickable { onCaptureCoverFrame() }
                                .testTag("timeline_cover_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Create cover frame",
                                    tint = EditorTextPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Cover",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = EditorTextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .padding(start = sideGutterDp, end = 12.dp, top = 4.dp, bottom = 4.dp)
                            .width(totalTrackWidthDp + 64.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                    // Single-Canvas Adaptive Time Ruler with direct tap & drag scrubbing
                    CanvasTimeRuler(
                        totalDurationMs = totalDurationMs,
                        totalTrackWidthDp = totalTrackWidthDp,
                        pxPerSecond = pxPerSecond,
                        onSeekTo = onSeekTo
                    )

                    // Track 0a (Optional): Text Overlay Titles Track with draggable left/right edge trim handles
                    if (textOverlays.isNotEmpty()) {
                        TextOverlayTrackRow(
                            textOverlays = textOverlays,
                            selectedTextOverlayId = selectedTextOverlayId,
                            totalTrackWidthDp = totalTrackWidthDp,
                            pxPerSecond = pxPerSecond,
                            onSelectTextOverlay = onSelectTextOverlay,
                            onDragTextOverlayStartMs = onDragTextOverlayStartMs,
                            onResizeTextOverlayTiming = onResizeTextOverlayTiming
                        )
                    }

                    // Track 0b (Optional): Stacked GPU Video Effects Track
                    if (effectClips.isNotEmpty()) {
                        EffectsTrackRow(
                            effectClips = effectClips,
                            selectedEffectClipId = selectedEffectClipId,
                            totalTrackWidthDp = totalTrackWidthDp,
                            pxPerSecond = pxPerSecond,
                            onSelectEffect = onSelectEffectClip,
                            onUpdateTiming = onUpdateEffectClipTiming
                        )
                    }

                    // Track 0c (Optional): Animated Stickers & Overlays Track with Keyframe diamonds
                    if (stickerOverlays.isNotEmpty()) {
                        StickersTrackRow(
                            stickers = stickerOverlays,
                            selectedStickerId = selectedStickerId,
                            totalTrackWidthDp = totalTrackWidthDp,
                            pxPerSecond = pxPerSecond,
                            onSelectSticker = onSelectSticker,
                            onUpdateTiming = onUpdateStickerTiming
                        )
                    }

                    // Track 0c2 (Optional): Active Compound Group Isolation Banner
                    if (!editingCompoundGroupLabel.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(CyanLaser.copy(alpha = 0.16f))
                                .border(1.dp, CyanLaser, RoundedCornerShape(6.dp))
                                .clickable { onExitCompoundGroup() }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("timeline_compound_group_banner")
                        ) {
                            Text(
                                text = "Inside $editingCompoundGroupLabel • Tap to return to Full Timeline",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanLaser,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Track 0d (Optional): Parallel Multi-Track Video Lanes (V2, V3, V4)
                    if (overlayClips.isNotEmpty()) {
                        val groupedLanes = overlayClips.groupBy { it.trackIndex.coerceIn(1, 3) }.toSortedMap(compareByDescending { it })
                        groupedLanes.forEach { (laneIndex, laneClips) ->
                            PipOverlayTrackRow(
                                laneLabel = "V${laneIndex + 1}",
                                overlays = laneClips,
                                selectedOverlayId = selectedOverlayId,
                                totalTrackWidthDp = totalTrackWidthDp,
                                pxPerSecond = pxPerSecond,
                                onSelectOverlay = onSelectOverlay,
                                onDragOverlayStartMs = onDragOverlayStartMs
                            )
                        }
                    }

                    // Track 0e (Optional): Master Adjustment Layer Track
                    if (adjustmentLayers.isNotEmpty()) {
                        AdjustmentLayerTrackRow(
                            layers = adjustmentLayers,
                            selectedLayerId = selectedAdjustmentLayerId,
                            totalTrackWidthDp = totalTrackWidthDp,
                            pxPerSecond = pxPerSecond,
                            onSelectLayer = onSelectAdjustmentLayer,
                            onUpdateTiming = onUpdateAdjustmentLayerTiming
                        )
                    }

                    // Track 1: Video Clips with inline waveforms, direct trim handles, long-press drag-drop reordering, KF markers & transitions
                    val clipWidthsDp = remember(clips, pxPerSecond) {
                        clips.map { clip ->
                            ((clip.editedDurationMs / 1000f) * pxPerSecond.value).coerceAtLeast(68f).dp
                        }
                    }
                    val clipWidthsPx = remember(clipWidthsDp, density) {
                        clipWidthsDp.map { with(density) { it.toPx() } }
                    }
                    val clipSpacingPx = with(density) { 3.dp.toPx() }
                    val haptics = LocalHapticFeedback.current
                    var draggingClipId by remember(clips) { mutableStateOf<String?>(null) }
                    var draggingFromIndex by remember(clips) { mutableIntStateOf(-1) }
                    var dragOffsetPx by remember(clips) { mutableFloatStateOf(0f) }
                    var dropTargetIndex by remember(clips) { mutableIntStateOf(-1) }

                    Box(modifier = Modifier.height(52.dp)) {
                        Row(
                            modifier = Modifier.height(52.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            clips.forEachIndexed { index, clip ->
                                val isSelected = clip.id == selectedClipId
                                val isDraggingThis = draggingClipId == clip.id
                                val dragModifier = if (clips.size > 1) {
                                    Modifier
                                        .zIndex(if (isDraggingThis) 10f else 0f)
                                        .graphicsLayer {
                                            if (isDraggingThis) {
                                                translationX = dragOffsetPx
                                                translationY = -10f
                                                scaleX = 1.04f
                                                scaleY = 1.04f
                                                shadowElevation = 12f
                                            }
                                        }
                                        .pointerInput(clip.id, index, clipWidthsPx, clipSpacingPx) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    draggingClipId = clip.id
                                                    draggingFromIndex = index
                                                    dragOffsetPx = 0f
                                                    dropTargetIndex = index
                                                    onSelectClip(clip.id)
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffsetPx += dragAmount.x
                                                    dropTargetIndex = TimelineScaleMath.computeDropTargetIndex(
                                                        draggedIndex = index,
                                                        dragDeltaPx = dragOffsetPx,
                                                        clipWidthsPx = clipWidthsPx,
                                                        spacingPx = clipSpacingPx
                                                    )
                                                },
                                                onDragEnd = {
                                                    val finalTarget = dropTargetIndex
                                                    val fromIdx = draggingFromIndex
                                                    draggingClipId = null
                                                    draggingFromIndex = -1
                                                    dragOffsetPx = 0f
                                                    dropTargetIndex = -1
                                                    if (fromIdx >= 0 && finalTarget in clips.indices && finalTarget != fromIdx) {
                                                        onReorderClip(fromIdx, finalTarget)
                                                    }
                                                },
                                                onDragCancel = {
                                                    draggingClipId = null
                                                    draggingFromIndex = -1
                                                    dragOffsetPx = 0f
                                                    dropTargetIndex = -1
                                                }
                                            )
                                        }
                                } else {
                                    Modifier
                                }
                                TimelineClipBlock(
                                    clip = clip,
                                    widthDp = clipWidthsDp[index],
                                    pxPerSecond = pxPerSecond,
                                    isSelected = isSelected || isDraggingThis,
                                    onClick = { onSelectClip(clip.id) },
                                    onDirectTrim = { newStart, newEnd ->
                                        onDirectTrimClip(clip.id, newStart, newEnd)
                                    },
                                    modifier = dragModifier
                                )
                            }
                            // Exact HTML CapCut crisp white rounded square "+" append-clip button
                            Box(
                                modifier = Modifier
                                    .padding(start = 10.dp)
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White)
                                    .clickable { onAddClip() }
                                    .testTag("timeline_append_clip_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Append clip",
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (draggingFromIndex >= 0 && dropTargetIndex in clips.indices && dropTargetIndex != draggingFromIndex) {
                            val indicatorXPx = remember(draggingFromIndex, dropTargetIndex, clipWidthsPx, clipSpacingPx) {
                                var x = 0f
                                val edgeSlot = if (dropTargetIndex > draggingFromIndex) dropTargetIndex + 1 else dropTargetIndex
                                for (i in 0 until edgeSlot.coerceAtMost(clipWidthsPx.size)) {
                                    x += clipWidthsPx[i] + clipSpacingPx
                                }
                                (x - clipSpacingPx * 0.5f).coerceAtLeast(0f)
                            }
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(indicatorXPx.roundToInt(), 0) }
                                    .width(4.dp)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(CyanLaser)
                                    .zIndex(12f)
                                    .testTag("timeline_reorder_drop_indicator")
                            )
                        }

                        // Inline tappable transition junction badges between adjacent clips
                        var seamX = 0.dp
                        for (i in 0 until clips.lastIndex) {
                            seamX += clipWidthsDp[i]
                            val junctionCenterX = seamX + 1.5.dp
                            val clip = clips[i]
                            val hasTransition = clip.transitionOut.isActive
                            val isEditingJunction = activeTransitionAfterClipId == clip.id
                            val cd = stringResource(R.string.cd_edit_transition_between, i + 1, i + 2)

                            Box(
                                modifier = Modifier
                                    .offset(x = junctionCenterX - 28.dp, y = 2.dp)
                                    .size(width = 56.dp, height = 48.dp)
                                    .clickable { onEditTransition(clip.id) }
                                    .testTag("timeline_transition_$i"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (hasTransition) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier
                                            .height(22.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(Brush.linearGradient(listOf(TealTransition, CyanLaser)))
                                            .border(
                                                width = if (isEditingJunction) 2.dp else 1.dp,
                                                color = if (isEditingJunction) ElectricBlue else TealTransition,
                                                shape = RoundedCornerShape(7.dp)
                                            )
                                            .padding(horizontal = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CompareArrows,
                                            contentDescription = cd,
                                            tint = OnAccentInk,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = clip.transitionOut.preset.shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OnAccentInk,
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color.White)
                                            .border(
                                                width = if (isEditingJunction) 2.dp else 0.dp,
                                                color = if (isEditingJunction) CyanLaser else Color.Transparent,
                                                shape = RoundedCornerShape(4.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CompareArrows,
                                            contentDescription = cd,
                                            tint = Color.Black,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            seamX += 3.dp
                        }
                    }

                    // Track 2: Interactive Audio Waveform + Keyframe Volume Envelope + Golden Beat Dots
                    AudioTrackStrip(
                        widthDp = totalTrackWidthDp,
                        pxPerSecond = pxPerSecond,
                        totalDurationMs = totalDurationMs,
                        audioTrackTitle = audioTrackTitle,
                        audioVolume = audioVolume,
                        audioStartOffsetMs = audioStartOffsetMs,
                        audioLooping = audioLooping,
                        keyframes = bgmVolumeKeyframes,
                        waveformPeaks = bgmWaveformPeaks,
                        beatMarkers = beatMarkers,
                        onClick = if (!audioTrackTitle.isNullOrBlank()) onOpenVolumeKeyframes else onOpenAudioTool,
                        onDragOffsetMs = onDragAudioStartOffset
                    )

                    // Track 3+: Multi-Track Extra Audio (Voiceovers, AI TTS, SFX, Voice FX) with Visual Waveforms, Fade & Solo/Mute
                    extraAudioTracks.take(6).forEachIndexed { idx, extraTrack ->
                        ExtraAudioTrackRow(
                            track = extraTrack,
                            trackIndex = idx + 2,
                            totalTrackWidthDp = totalTrackWidthDp,
                            pxPerSecond = pxPerSecond,
                            totalDurationMs = totalDurationMs,
                            onDragStartOffsetMs = { nextMs ->
                                val snapped = if (magneticSnapEnabled && abs(nextMs - playheadMs) < 180L) playheadMs else nextMs
                                onDragExtraAudioStartMs(extraTrack.id, snapped)
                            },
                            onToggleMute = { onToggleExtraAudioMute(extraTrack.id) },
                            onToggleSolo = { onToggleExtraAudioSolo(extraTrack.id) },
                            onClick = { onOpenExtraAudioKeyframes(extraTrack.id) }
                        )
                    }
                    }

                    // Isolated GPU-accelerated crisp white CapCut Playhead line (zero track recompositions at 60fps!)
                    IsolatedPlayheadNeedle(
                        playheadMsFlow = playheadMsFlow,
                        fallbackPlayheadMs = playheadMs,
                        totalDurationMs = totalDurationMs,
                        pxPerSecond = pxPerSecond,
                        leadingOffsetDp = sideGutterDp
                    )
                }
                }
                if (isActivelyPinching) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xD90E131D))
                            .border(1.dp, CyanLaser.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("timeline_pinch_zoom_hud")
                    ) {
                        Text(
                            text = "Zoom ${TimelineScaleMath.zoomFactorLabel(liveZoomDpPerSec)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CyanLaser
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IsolatedPlayheadScrubberRow(
    playheadMsFlow: StateFlow<Long>?,
    fallbackPlayheadMs: Long,
    totalDurationMs: Long,
    onSeekTo: (Long) -> Unit,
    onFitTimeline: (viewportWidthDp: Float) -> Unit
) {
    val livePlayheadMs = if (playheadMsFlow != null) {
        playheadMsFlow.collectAsStateWithLifecycle().value
    } else {
        fallbackPlayheadMs
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        val viewportW = maxWidth.value
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Slider(
                value = if (totalDurationMs > 0L) {
                    (livePlayheadMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f,
                onValueChange = { frac ->
                    onSeekTo((frac * totalDurationMs).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = CyanLaser,
                    inactiveTrackColor = EditorDarkCard
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .testTag("timeline_scrubber_slider")
            )
            IconButton(
                onClick = { onFitTimeline(viewportW) },
                modifier = Modifier
                    .size(24.dp)
                    .testTag("timeline_fit_screen_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.FitScreen,
                    contentDescription = "Fit timeline to screen",
                    tint = EditorTextSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun IsolatedTimelineAutoFollowEffect(
    playheadMsFlow: StateFlow<Long>,
    scrollState: androidx.compose.foundation.ScrollState,
    pxPerSecond: Dp,
    sideGutterPx: Float,
    densityScale: Float,
    isActivelyPinching: Boolean
) {
    val liveMs by playheadMsFlow.collectAsStateWithLifecycle()
    LaunchedEffect(liveMs, pxPerSecond, sideGutterPx, isActivelyPinching) {
        if (!scrollState.isScrollInProgress && !isActivelyPinching) {
            val playheadPx = sideGutterPx + ((liveMs / 1000f) * pxPerSecond.value * densityScale)
            val maxScroll = scrollState.maxValue.coerceAtLeast(0)
            if (maxScroll > 0) {
                val targetScroll = (playheadPx - sideGutterPx - 140f * densityScale)
                    .roundToInt()
                    .coerceIn(0, maxScroll)
                if (abs(scrollState.value - targetScroll) > 6) {
                    scrollState.scrollTo(targetScroll)
                }
            }
        }
    }
}

@Composable
private fun IsolatedPlayheadNeedle(
    playheadMsFlow: StateFlow<Long>?,
    fallbackPlayheadMs: Long,
    totalDurationMs: Long,
    pxPerSecond: Dp,
    leadingOffsetDp: Dp = 0.dp
) {
    val livePlayheadMs = if (playheadMsFlow != null) {
        playheadMsFlow.collectAsStateWithLifecycle().value
    } else {
        fallbackPlayheadMs
    }
    val density = LocalDensity.current
    Canvas(
        modifier = Modifier
            .fillMaxHeight()
            .width(12.dp)
            .graphicsLayer {
                val offsetDp = if (totalDurationMs > 0L) {
                    leadingOffsetDp.value + (livePlayheadMs / 1000f) * pxPerSecond.value - 6f
                } else leadingOffsetDp.value - 6f
                translationX = offsetDp * density.density
            }
    ) {
        val cx = size.width * 0.5f
        // Exact HTML reference: crisp glowing White CapCut playhead needle with rounded white handle cap
        drawLine(
            color = Color.White.copy(alpha = 0.28f),
            start = Offset(cx, 10f),
            end = Offset(cx, size.height),
            strokeWidth = 7f
        )
        drawLine(
            color = Color.White,
            start = Offset(cx, 10f),
            end = Offset(cx, size.height),
            strokeWidth = 2.6f
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(cx - 5f, 4f),
            size = Size(10f, 10f),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }
}

@Composable
private fun TextOverlayTrackRow(
    textOverlays: List<TextOverlayItem>,
    selectedTextOverlayId: String?,
    totalTrackWidthDp: Dp,
    pxPerSecond: Dp,
    onSelectTextOverlay: (String) -> Unit,
    onDragTextOverlayStartMs: (String, Long) -> Unit,
    onResizeTextOverlayTiming: (String, Long, Long) -> Unit
) {
    val density = LocalDensity.current
    Box(
        modifier = Modifier
            .width(totalTrackWidthDp.coerceAtLeast(160.dp))
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF7C2D12).copy(alpha = 0.24f))
            .border(1.dp, Color(0xFFF97316).copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .testTag("timeline_text_track")
    ) {
        textOverlays.forEachIndexed { idx, item ->
            val isSelected = item.id == selectedTextOverlayId
            val startOffsetDp = ((item.startTimeMs / 1000f) * pxPerSecond.value).coerceAtLeast(0f).dp
            val blockWidthDp = ((item.durationMs / 1000f) * pxPerSecond.value).coerceAtLeast(64f).dp
            Box(
                modifier = Modifier
                    .offset(x = startOffsetDp, y = 1.dp)
                    .width(blockWidthDp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        if (item.isHidden) EditorDarkCard.copy(alpha = 0.72f)
                        else Color(0xFF7C2D12)
                    )
                    .border(
                        width = if (isSelected) 1.8.dp else 1.dp,
                        color = if (isSelected) Color.White else Color(0xFFF97316),
                        shape = RoundedCornerShape(5.dp)
                    )
                    .clickable { onSelectTextOverlay(item.id) }
                    .pointerInput(item.id, item.startTimeMs, item.isLocked, pxPerSecond) {
                        if (item.isLocked) return@pointerInput
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val pxPerSec = with(density) { pxPerSecond.toPx().coerceAtLeast(1f) }
                            val deltaMs = ((dragAmount / pxPerSec) * 1000f).toLong()
                            onDragTextOverlayStartMs(item.id, (item.startTimeMs + deltaMs).coerceAtLeast(0L))
                        }
                    }
                    .testTag("timeline_text_clip_$idx")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MiniTrackPill("T${idx + 1}", AmberSpeed)
                    if (item.isLocked) Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = EditorTextPrimary, modifier = Modifier.size(10.dp))
                    if (item.isHidden) Icon(Icons.Filled.VisibilityOff, contentDescription = "Hidden", tint = EditorTextSecondary, modifier = Modifier.size(10.dp))
                    Text(
                        text = item.text.replace('\n', ' '),
                        style = MaterialTheme.typography.labelSmall,
                        color = EditorTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item.keyframes.isNotEmpty()) {
                    val durMs = item.durationMs.coerceAtLeast(400L)
                    val sortedNormXs = remember(item.keyframes, durMs) {
                        val arr = FloatArray(item.keyframes.size)
                        item.keyframes.sortedBy { it.timeMs }.forEachIndexed { i, kf ->
                            arr[i] = (kf.timeMs.toFloat() / durMs.toFloat()).coerceIn(0.05f, 0.95f)
                        }
                        arr
                    }
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .align(Alignment.BottomCenter)
                            .drawWithCache {
                                val w = size.width
                                val cy = size.height * 0.5f
                                val r = 3.8f
                                val diamondPath = Path()
                                val outlineStroke = Stroke(width = 1f)
                                onDrawBehind {
                                    for (normX in sortedNormXs) {
                                        val cx = normX * w
                                        diamondPath.reset()
                                        diamondPath.moveTo(cx, cy - r)
                                        diamondPath.lineTo(cx + r, cy)
                                        diamondPath.lineTo(cx, cy + r)
                                        diamondPath.lineTo(cx - r, cy)
                                        diamondPath.close()
                                        drawPath(diamondPath, color = CyanLaser)
                                        drawPath(diamondPath, color = Color.White, style = outlineStroke)
                                    }
                                }
                            }
                    )
                }
                if (!item.isLocked) {
                    // Left edge trim handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(10.dp)
                            .fillMaxHeight()
                            .background(AmberSpeed.copy(alpha = 0.72f))
                            .pointerInput(item.id, item.startTimeMs, item.durationMs, pxPerSecond) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    val pxPerSec = with(density) { pxPerSecond.toPx() }
                                    val deltaMs = ((dragAmount / pxPerSec) * 1000f).toLong()
                                    val newStart = (item.startTimeMs + deltaMs).coerceIn(0L, (item.endTimeMs - 400L).coerceAtLeast(0L))
                                    val newDur = (item.endTimeMs - newStart).coerceAtLeast(400L)
                                    onResizeTextOverlayTiming(item.id, newStart, newDur)
                                }
                            }
                    )
                    // Right edge trim handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(10.dp)
                            .fillMaxHeight()
                            .background(AmberSpeed.copy(alpha = 0.72f))
                            .pointerInput(item.id, item.startTimeMs, item.durationMs, pxPerSecond) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    val pxPerSec = with(density) { pxPerSecond.toPx() }
                                    val deltaMs = ((dragAmount / pxPerSec) * 1000f).toLong()
                                    val newDur = (item.durationMs + deltaMs).coerceAtLeast(400L)
                                    onResizeTextOverlayTiming(item.id, item.startTimeMs, newDur)
                                }
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectsTrackRow(
    effectClips: List<VideoEffectClip>,
    selectedEffectClipId: String?,
    totalTrackWidthDp: Dp,
    pxPerSecond: Dp,
    onSelectEffect: (String) -> Unit,
    onUpdateTiming: (String, Long, Long) -> Unit
) {
    val density = LocalDensity.current
    Box(
        modifier = Modifier
            .width(totalTrackWidthDp.coerceAtLeast(160.dp))
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(VioletEffect.copy(alpha = 0.08f))
            .border(1.dp, VioletEffect.copy(alpha = 0.28f), RoundedCornerShape(6.dp))
            .testTag("timeline_effects_track")
    ) {
        effectClips.forEachIndexed { idx, fx ->
            val isSelected = fx.id == selectedEffectClipId
            val startOffsetDp = ((fx.startTimeMs / 1000f) * pxPerSecond.value).coerceAtLeast(0f).dp
            val blockWidthDp = ((fx.durationMs / 1000f) * pxPerSecond.value).coerceAtLeast(64f).dp
            Box(
                modifier = Modifier
                    .offset(x = startOffsetDp, y = 1.dp)
                    .width(blockWidthDp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (fx.isHidden) EditorDarkCard.copy(alpha = 0.72f)
                        else if (isSelected) VioletEffect.copy(alpha = 0.42f)
                        else VioletEffect.copy(alpha = 0.24f)
                    )
                    .border(
                        width = if (isSelected) 1.8.dp else 1.dp,
                        color = if (isSelected) Color.White else VioletEffect,
                        shape = RoundedCornerShape(6.dp)
                    )
                    .clickable { onSelectEffect(fx.id) }
                    .pointerInput(fx.id, fx.startTimeMs, fx.isLocked, pxPerSecond) {
                        if (fx.isLocked) return@pointerInput
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val pxPerSec = with(density) { pxPerSecond.toPx() }
                            val deltaMs = ((dragAmount / pxPerSec) * 1000f).toLong()
                            onUpdateTiming(fx.id, (fx.startTimeMs + deltaMs).coerceAtLeast(0L), fx.durationMs)
                        }
                    }
                    .testTag("timeline_fx_clip_$idx")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MiniTrackPill("FX", VioletEffect)
                    if (fx.isLocked) Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = EditorTextPrimary, modifier = Modifier.size(10.dp))
                    if (fx.isHidden) Icon(Icons.Filled.VisibilityOff, contentDescription = "Hidden", tint = EditorTextSecondary, modifier = Modifier.size(10.dp))
                    Text(
                        text = fx.type.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = EditorTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!fx.isLocked) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(10.dp)
                            .fillMaxHeight()
                            .background(VioletEffect.copy(alpha = 0.72f))
                            .pointerInput(fx.id, fx.startTimeMs, fx.durationMs, pxPerSecond) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    val pxPerSec = with(density) { pxPerSecond.toPx() }
                                    val deltaMs = ((dragAmount / pxPerSec) * 1000f).toLong()
                                    val newStart = (fx.startTimeMs + deltaMs).coerceIn(0L, (fx.endTimeMs - 400L).coerceAtLeast(0L))
                                    val newDur = (fx.endTimeMs - newStart).coerceAtLeast(400L)
                                    onUpdateTiming(fx.id, newStart, newDur)
                                }
                            }
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(10.dp)
                            .fillMaxHeight()
                            .background(VioletEffect.copy(alpha = 0.72f))
                            .pointerInput(fx.id, fx.startTimeMs, fx.durationMs, pxPerSecond) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    val pxPerSec = with(density) { pxPerSecond.toPx() }
                                    val deltaMs = ((dragAmount / pxPerSec) * 1000f).toLong()
                                    onUpdateTiming(fx.id, fx.startTimeMs, (fx.durationMs + deltaMs).coerceAtLeast(400L))
                                }
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun StickersTrackRow(
    stickers: List<StickerOverlayItem>,
    selectedStickerId: String?,
    totalTrackWidthDp: Dp,
    pxPerSecond: Dp,
    onSelectSticker: (String) -> Unit,
    onUpdateTiming: (String, Long, Long) -> Unit
) {
    val density = LocalDensity.current
    val stickerAccent = Color(0xFFEC4899)
    Box(
        modifier = Modifier
            .width(totalTrackWidthDp.coerceAtLeast(160.dp))
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(stickerAccent.copy(alpha = 0.08f))
            .border(1.dp, stickerAccent.copy(alpha = 0.28f), RoundedCornerShape(6.dp))
            .testTag("timeline_stickers_track")
    ) {
        stickers.forEachIndexed { idx, st ->
            val isSelected = st.id == selectedStickerId
            val startOffsetDp = ((st.startTimeMs / 1000f) * pxPerSecond.value).coerceAtLeast(0f).dp
            val blockWidthDp = ((st.durationMs / 1000f) * pxPerSecond.value).coerceAtLeast(64f).dp
            Box(
                modifier = Modifier
                    .offset(x = startOffsetDp, y = 1.dp)
                    .width(blockWidthDp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (st.isHidden) EditorDarkCard.copy(alpha = 0.72f)
                        else if (isSelected) stickerAccent.copy(alpha = 0.42f)
                        else stickerAccent.copy(alpha = 0.24f)
                    )
                    .border(
                        width = if (isSelected) 1.8.dp else 1.dp,
                        color = if (isSelected) Color.White else stickerAccent,
                        shape = RoundedCornerShape(6.dp)
                    )
                    .clickable { onSelectSticker(st.id) }
                    .pointerInput(st.id, st.startTimeMs, st.isLocked, pxPerSecond) {
                        if (st.isLocked) return@pointerInput
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val pxPerSec = with(density) { pxPerSecond.toPx() }
                            val deltaMs = ((dragAmount / pxPerSec) * 1000f).toLong()
                            onUpdateTiming(st.id, (st.startTimeMs + deltaMs).coerceAtLeast(0L), st.durationMs)
                        }
                    }
                    .testTag("timeline_sticker_clip_$idx")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MiniTrackPill("S${idx + 1}", stickerAccent)
                    if (st.isLocked) Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = EditorTextPrimary, modifier = Modifier.size(10.dp))
                    if (st.isHidden) Icon(Icons.Filled.VisibilityOff, contentDescription = "Hidden", tint = EditorTextSecondary, modifier = Modifier.size(10.dp))
                    Text(
                        text = st.customLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = EditorTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Sticker Keyframe Diamonds (cached geometry for 60fps scrubbing)
                if (st.keyframes.isNotEmpty()) {
                    val durMs = st.durationMs.coerceAtLeast(400L)
                    val sortedNormXs = remember(st.keyframes, durMs) {
                        FloatArray(st.keyframes.size) { i ->
                            (st.keyframes[i].timeMs.toFloat() / durMs.toFloat()).coerceIn(0.08f, 0.92f)
                        }
                    }
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val cy = size.height * 0.78f
                                val r = 4f
                                val diamondPath = Path()
                                val outlineStroke = Stroke(width = 1f)
                                onDrawBehind {
                                    for (normX in sortedNormXs) {
                                        val cx = normX * size.width
                                        diamondPath.reset()
                                        diamondPath.moveTo(cx, cy - r)
                                        diamondPath.lineTo(cx + r, cy)
                                        diamondPath.lineTo(cx, cy + r)
                                        diamondPath.lineTo(cx - r, cy)
                                        diamondPath.close()
                                        drawPath(diamondPath, color = AmberSpeed)
                                        drawPath(diamondPath, color = Color.White, style = outlineStroke)
                                    }
                                }
                            }
                    )
                }

                if (!st.isLocked) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(10.dp)
                            .fillMaxHeight()
                            .background(stickerAccent.copy(alpha = 0.72f))
                            .pointerInput(st.id, st.startTimeMs, st.durationMs, pxPerSecond) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    val pxPerSec = with(density) { pxPerSecond.toPx() }
                                    val deltaMs = ((dragAmount / pxPerSec) * 1000f).toLong()
                                    val newStart = (st.startTimeMs + deltaMs).coerceIn(0L, (st.endTimeMs - 400L).coerceAtLeast(0L))
                                    val newDur = (st.endTimeMs - newStart).coerceAtLeast(400L)
                                    onUpdateTiming(st.id, newStart, newDur)
                                }
                            }
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(10.dp)
                            .fillMaxHeight()
                            .background(stickerAccent.copy(alpha = 0.72f))
                            .pointerInput(st.id, st.startTimeMs, st.durationMs, pxPerSecond) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    val pxPerSec = with(density) { pxPerSecond.toPx() }
                                    val deltaMs = ((dragAmount / pxPerSec) * 1000f).toLong()
                                    onUpdateTiming(st.id, st.startTimeMs, (st.durationMs + deltaMs).coerceAtLeast(400L))
                                }
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun PipOverlayTrackRow(
    laneLabel: String = "V2",
    overlays: List<OverlayClipSegment>,
    selectedOverlayId: String?,
    totalTrackWidthDp: Dp,
    pxPerSecond: Dp,
    onSelectOverlay: (String) -> Unit,
    onDragOverlayStartMs: (String, Long) -> Unit
) {
    val density = LocalDensity.current
    Box(
        modifier = Modifier
            .width(totalTrackWidthDp.coerceAtLeast(160.dp))
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(VioletEffect.copy(alpha = 0.08f))
            .border(1.dp, VioletEffect.copy(alpha = 0.28f), RoundedCornerShape(6.dp))
            .testTag("timeline_pip_track_${laneLabel.lowercase()}")
    ) {
        overlays.forEachIndexed { idx, overlay ->
            val isSelected = overlay.id == selectedOverlayId
            val startOffsetDp = ((overlay.timelineStartMs / 1000f) * pxPerSecond.value).coerceAtLeast(0f).dp
            val blockWidthDp = ((overlay.editedDurationMs / 1000f) * pxPerSecond.value).coerceAtLeast(58f).dp
            val dimAlpha = if (overlay.isHidden) 0.40f else 1f
            Box(
                modifier = Modifier
                    .offset(x = startOffsetDp, y = 1.dp)
                    .width(blockWidthDp)
                    .height(26.dp)
                    .graphicsLayer { alpha = dimAlpha }
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSelected) VioletEffect.copy(alpha = 0.42f) else VioletEffect.copy(alpha = 0.24f))
                    .border(
                        width = if (isSelected) 1.8.dp else 1.dp,
                        color = when {
                            isSelected -> Color.White
                            overlay.isSolo -> AmberSpeed
                            overlay.isLocked -> CyanLaser
                            else -> VioletEffect
                        },
                        shape = RoundedCornerShape(6.dp)
                    )
                    .clickable { onSelectOverlay(overlay.id) }
                    .pointerInput(overlay.id, overlay.timelineStartMs, overlay.isLocked) {
                        if (!overlay.isLocked) {
                            detectHorizontalDragGestures { change, dragAmount ->
                                change.consume()
                                val pxPerSec = with(density) { pxPerSecond.toPx() }
                                val deltaMs = ((dragAmount / pxPerSec) * 1000f).toLong()
                                onDragOverlayStartMs(overlay.id, (overlay.timelineStartMs + deltaMs).coerceAtLeast(0L))
                            }
                        }
                    }
                    .testTag("timeline_pip_clip_${laneLabel.lowercase()}_$idx")
            ) {
                if (overlay.thumbnails.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        overlay.thumbnails.take(3).forEach { bmp ->
                            val img = remember(bmp) { bmp.asImageBitmap() }
                            Image(
                                bitmap = img,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                alpha = 0.45f
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val badge = buildString {
                        append(laneLabel)
                        if (overlay.isSolo) append(" S")
                        if (overlay.isLocked) append(" L")
                        if (overlay.isHidden) append(" H")
                    }
                    MiniTrackPill(badge, if (overlay.isSolo) AmberSpeed else VioletEffect)
                    Text(
                        text = "${overlay.displayName} • ${(overlay.scale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = EditorTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CanvasTimeRuler(
    totalDurationMs: Long,
    totalTrackWidthDp: Dp,
    pxPerSecond: Dp,
    onSeekTo: (Long) -> Unit
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = remember {
        TextStyle(
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            color = EditorTextSecondary
        )
    }
    val (majorTickMs, minorTickMs) = remember(pxPerSecond) {
        TimelineScaleMath.adaptiveRulerStepMs(pxPerSecond.value)
    }
    val showTenths = majorTickMs < 1000L
    val latestOnSeekTo by rememberUpdatedState(onSeekTo)

    Canvas(
        modifier = Modifier
            .width(totalTrackWidthDp.coerceAtLeast(180.dp))
            .height(18.dp)
            .pointerInput(totalDurationMs, pxPerSecond) {
                detectTapGestures { offset ->
                    val pxPerSec = with(density) { pxPerSecond.toPx() }
                    latestOnSeekTo(TimelineScaleMath.pxToTimeMs(offset.x, pxPerSec, totalDurationMs))
                }
            }
            .pointerInput(totalDurationMs, pxPerSecond) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val pxPerSec = with(density) { pxPerSecond.toPx() }
                    latestOnSeekTo(TimelineScaleMath.pxToTimeMs(change.position.x, pxPerSec, totalDurationMs))
                }
            }
            .testTag("timeline_time_ruler")
    ) {
        val pxPerSec = with(density) { pxPerSecond.toPx() }
        if (pxPerSec <= 1f) return@Canvas
        val safeTotalMs = totalDurationMs.coerceAtLeast(1000L)
        val midY = size.height * 0.55f

        var tMs = 0L
        while (tMs <= safeTotalMs) {
            val x = (tMs / 1000f) * pxPerSec
            if (x > size.width + 2f) break
            val isMajor = (tMs % majorTickMs) == 0L
            if (isMajor) {
                val label = TimelineScaleMath.formatRulerLabel(tMs, showTenths)
                val measured = textMeasurer.measure(label, labelStyle)
                if (x + measured.size.width <= size.width + 24f) {
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(x, 1f)
                    )
                }
            } else {
                // Subtle CapCut dot tick between timestamps (matches Image 1 & 2 ruler!)
                drawCircle(
                    color = EditorTextSecondary.copy(alpha = 0.45f),
                    radius = 1.6f,
                    center = Offset(x, midY)
                )
            }
            tMs += minorTickMs
        }
    }
}

@Composable
private fun TimelineClipBlock(
    clip: ClipSegment,
    widthDp: Dp,
    pxPerSecond: Dp = TimelineScaleMath.DEFAULT_DP_PER_SEC.dp,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDirectTrim: (Long, Long) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val borderColor = if (isSelected) Color.White else EditorDarkBorder
    val borderWidth = if (isSelected) 2.5.dp else 1.dp

    val visiblePeaks = remember(clip.waveformPeaks, clip.sourceDurationMs, clip.trimStartMs, clip.trimEndMs, widthDp) {
        if (clip.waveformPeaks.isEmpty() || clip.isImage) emptyList()
        else {
            val barCount = (widthDp.value / 3.2f).toInt().coerceIn(14, 96)
            AudioWaveformMath.slicePeaksForRange(
                fullPeaks = clip.waveformPeaks,
                sourceDurationMs = clip.sourceDurationMs,
                trimStartMs = clip.trimStartMs,
                trimEndMs = clip.trimEndMs,
                targetBarCount = barCount
            )
        }
    }

    Box(
        modifier = modifier
            .width(widthDp)
            .height(50.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(EditorDarkCard)
            .border(borderWidth, borderColor, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .testTag("timeline_clip_${clip.orderIndex}")
    ) {
        // Thumbnail filmstrip
        if (clip.thumbnails.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxSize()) {
                clip.thumbnails.forEach { bmp ->
                    val img = remember(bmp) { bmp.asImageBitmap() }
                    Image(
                        bitmap = img,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        alpha = 0.68f
                    )
                }
            }
        }

        // Dark bottom gradient scrim so white badges, title, & waveforms stay sharp over any clip frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.22f), Color.Black.copy(alpha = 0.58f))
                    )
                )
        )

        // Real extracted audio waveform bars along bottom half of video clip
        if (visiblePeaks.isNotEmpty()) {
            WaveformBarsCanvas(
                peaks = visiblePeaks,
                barColor = if (clip.isMuted) TextMuted.copy(alpha = 0.35f) else CyanLaser.copy(alpha = 0.68f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            )
        }

        // Inline clip volume automation & fade curve overlay
        val effectiveVolumeKeyframes = remember(
            clip.volumeKeyframes,
            clip.fadeInEnabled,
            clip.fadeOutEnabled,
            clip.volume,
            clip.editedDurationMs
        ) {
            AudioVolumeEnvelope.resolveEffectiveClipKeyframes(clip)
        }
        if (effectiveVolumeKeyframes.isNotEmpty() && !clip.isMuted) {
            VolumeCurveOverlayCanvas(
                keyframes = effectiveVolumeKeyframes,
                fallbackVolume = clip.volume,
                durationMs = clip.editedDurationMs,
                accent = CyanLaser,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .align(Alignment.BottomCenter)
            )
        }

        // Diamond markers + glowing interpolation bridge for Transform Keyframes (Scale / Opacity / Rotation)
        if (clip.transformKeyframes.isNotEmpty()) {
            val durMs = clip.editedDurationMs.coerceAtLeast(300L)
            val sortedNormXs = remember(clip.transformKeyframes, durMs) {
                val sorted = clip.transformKeyframes.sortedBy { it.timeMs }
                FloatArray(sorted.size) { i ->
                    (sorted[i].timeMs.toFloat() / durMs.toFloat()).coerceIn(0.03f, 0.97f)
                }
            }
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .align(Alignment.Center)
                    .drawWithCache {
                        val w = size.width
                        val cy = size.height * 0.5f
                        val r = 4.8f
                        val diamondPath = Path()
                        val bridgeColor = AmberSpeed.copy(alpha = 0.72f)
                        val outlineStroke = Stroke(width = 1.2f)
                        onDrawBehind {
                            if (sortedNormXs.size >= 2) {
                                drawLine(
                                    color = bridgeColor,
                                    start = Offset(sortedNormXs.first() * w, cy),
                                    end = Offset(sortedNormXs.last() * w, cy),
                                    strokeWidth = 2.2f
                                )
                            }
                            for (normX in sortedNormXs) {
                                val cx = normX * w
                                diamondPath.reset()
                                diamondPath.moveTo(cx, cy - r)
                                diamondPath.lineTo(cx + r, cy)
                                diamondPath.lineTo(cx, cy + r)
                                diamondPath.lineTo(cx - r, cy)
                                diamondPath.close()
                                drawPath(diamondPath, color = AmberSpeed)
                                drawPath(diamondPath, color = Color.White, style = outlineStroke)
                            }
                        }
                    }
            )
        }

        // Visual Speed Curve sparkline directly on main clip when variable speed ramping is active
        if (clip.speedCurve.isActive) {
            val speedCurve = clip.speedCurve
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp, start = 6.dp, end = 6.dp)
                    .drawWithCache {
                        val samples = 16
                        val path = Path()
                        for (i in 0..samples) {
                            val t = i.toFloat() / samples.toFloat()
                            val spd = speedCurve.evaluateAt(t)
                            val normY = (1f - ((spd - 0.25f) / 3.75f).coerceIn(0f, 1f))
                            val x = t * size.width
                            val y = normY * size.height
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        val curveColor = CyanLaser.copy(alpha = 0.85f)
                        val stroke = Stroke(width = 2.0f)
                        onDrawBehind {
                            drawPath(path, color = curveColor, style = stroke)
                        }
                    }
            )
        }

        // Sleek, uncluttered clip modifier pills (capped to max 2 + compact overflow count)
        val clipBadges = remember(clip) {
            buildList {
                if (clip.isReversed) add("REV" to Color(0xFFEF4444))
                if (clip.speedCurve.isActive) {
                    add("CRV" to AmberSpeed)
                } else if (abs(clip.speed - 1.0f) > 0.05f) {
                    add("${clip.speed}x" to AmberSpeed)
                }
                if (clip.mask.isActive) add("MSK" to CyanLaser)
                if (clip.chromaKey.enabled) add("CK" to EmeraldChroma)
                if (clip.bgRemoval.isActive) add("BG" to EmeraldChroma)
                if (clip.clipAnimation.isActive) add("ANM" to CyanLaser)
                if (clip.styleConfig.isActive) add("STY" to VioletEffect)
                if (!clip.isImage && clip.stabilization.enabled) add("STB" to TealTransition)
                if (clip.transformKeyframes.isNotEmpty()) {
                    add("KF×${clip.transformKeyframes.size}" to AmberSpeed)
                } else if (clip.volumeKeyframes.isNotEmpty()) {
                    add("KF" to AmberSpeed)
                } else if (clip.fadeInEnabled || clip.fadeOutEnabled) {
                    add("FADE" to CyanLaser)
                }
                if (clip.filterPreset != ColorFilterPreset.ORIGINAL || clip.colorGrading.isActive) add("CLR" to ElectricBlue)
                if (clip.effectPreset != VisualEffectPreset.NONE) add("FX" to VioletEffect)
            }
        }
        if (clipBadges.isNotEmpty() || clip.isMuted) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                clipBadges.take(2).forEach { (label, color) ->
                    MiniTrackPill(label, color)
                }
                val overflow = clipBadges.size - 2
                if (overflow > 0) {
                    MiniTrackPill("+$overflow", Color(0xFF334155))
                }
                if (clip.isMuted) {
                    Icon(
                        imageVector = Icons.Filled.VolumeOff,
                        contentDescription = "Clip muted",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }

        // Bottom clip title & duration
        Text(
            text = "${clip.displayName} (${formatTimecode(clip.editedDurationMs)})",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = if (isSelected) 12.dp else 5.dp, vertical = 2.dp)
        )

        // Direct Left & Right Edge Trim Handles when selected (Pro NLE standard)
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(12.dp)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp))
                    .pointerInput(clip.id, clip.trimStartMs, clip.trimEndMs, pxPerSecond) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val pxPerSec = with(density) { pxPerSecond.toPx().coerceAtLeast(1f) }
                            val deltaMs = ((dragAmount / pxPerSec) * 1000f * clip.effectivePlaybackSpeed).toLong()
                            val nextStart = (clip.trimStartMs + deltaMs).coerceIn(0L, (clip.trimEndMs - 300L).coerceAtLeast(0L))
                            onDirectTrim(nextStart, clip.trimEndMs)
                        }
                    }
                    .testTag("clip_trim_handle_left_${clip.orderIndex}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(EditorDarkBg)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(12.dp)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp))
                    .pointerInput(clip.id, clip.trimStartMs, clip.trimEndMs, clip.sourceDurationMs, pxPerSecond) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val pxPerSec = with(density) { pxPerSecond.toPx().coerceAtLeast(1f) }
                            val deltaMs = ((dragAmount / pxPerSec) * 1000f * clip.effectivePlaybackSpeed).toLong()
                            val maxEnd = if (clip.isImage) 30_000L else clip.sourceDurationMs.coerceAtLeast(500L)
                            val nextEnd = (clip.trimEndMs + deltaMs).coerceIn(clip.trimStartMs + 300L, maxEnd)
                            onDirectTrim(clip.trimStartMs, nextEnd)
                        }
                    }
                    .testTag("clip_trim_handle_right_${clip.orderIndex}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(EditorDarkBg)
                )
            }
        }
    }
}

@Composable
private fun AdjustmentLayerTrackRow(
    layers: List<com.example.model.AdjustmentLayerClip>,
    selectedLayerId: String?,
    totalTrackWidthDp: Dp,
    pxPerSecond: Dp,
    onSelectLayer: (String) -> Unit,
    onUpdateTiming: (String, Long, Long) -> Unit
) {
    val density = LocalDensity.current
    Box(
        modifier = Modifier
            .width(totalTrackWidthDp.coerceAtLeast(160.dp))
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFFA855F7).copy(alpha = 0.08f))
            .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.30f), RoundedCornerShape(6.dp))
            .testTag("timeline_adjustment_layer_track")
    ) {
        layers.forEachIndexed { idx, layer ->
            val isSelected = layer.id == selectedLayerId
            val startOffsetDp = ((layer.startTimeMs / 1000f) * pxPerSecond.value).coerceAtLeast(0f).dp
            val blockWidthDp = ((layer.durationMs / 1000f) * pxPerSecond.value).coerceAtLeast(64f).dp
            Box(
                modifier = Modifier
                    .offset(x = startOffsetDp, y = 1.dp)
                    .width(blockWidthDp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (layer.isHidden) EditorDarkCard.copy(alpha = 0.72f)
                        else if (isSelected) Color(0xFFA855F7).copy(alpha = 0.45f)
                        else Color(0xFFA855F7).copy(alpha = 0.26f)
                    )
                    .border(
                        width = if (isSelected) 1.6.dp else 1.dp,
                        color = if (isSelected) Color.White else Color(0xFFC084FC),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .clickable { onSelectLayer(layer.id) }
                    .pointerInput(layer.id, layer.startTimeMs, layer.isLocked, pxPerSecond) {
                        if (layer.isLocked) return@pointerInput
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val pxPerSec = with(density) { pxPerSecond.toPx().coerceAtLeast(1f) }
                            val deltaMs = ((dragAmount / pxPerSec) * 1000f).toLong()
                            onUpdateTiming(layer.id, (layer.startTimeMs + deltaMs).coerceAtLeast(0L), layer.durationMs)
                        }
                    }
                    .testTag("timeline_adj_block_$idx"),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    if (layer.isLocked) {
                        Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = Color.White, modifier = Modifier.size(10.dp))
                    }
                    if (layer.isHidden) {
                        Icon(Icons.Filled.VisibilityOff, contentDescription = "Hidden", tint = EditorTextSecondary, modifier = Modifier.size(10.dp))
                    }
                    Text(
                        text = "ADJ: ${layer.label}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ExtraAudioTrackRow(
    track: com.example.model.AdditionalAudioTrack,
    trackIndex: Int,
    totalTrackWidthDp: Dp,
    pxPerSecond: Dp,
    totalDurationMs: Long,
    onDragStartOffsetMs: (Long) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSolo: () -> Unit,
    onClick: () -> Unit
) {
    val density = LocalDensity.current
    val startOffsetDp = ((track.startOffsetMs / 1000f) * pxPerSecond.value).coerceAtLeast(0f).dp
    val blockWidthDp = ((track.durationMs / 1000f) * pxPerSecond.value).coerceAtLeast(78f).dp
    val isSfxStem = !track.isVoiceover && track.title.startsWith("SFX:", ignoreCase = true)
    val accent = when {
        track.isVoiceover -> Color(0xFF34D399)
        isSfxStem -> Color(0xFFF59E0B)
        else -> Color(0xFF38BDF8)
    }
    val stemBadge = when {
        track.isVoiceover -> "VO"
        isSfxStem -> "SFX"
        else -> "A$trackIndex"
    }
    val syntheticFallbackPeaks = remember(track.id, track.waveformPeaks, blockWidthDp) {
        if (track.waveformPeaks.isNotEmpty()) track.waveformPeaks
        else {
            val count = (blockWidthDp.value / 3.5f).toInt().coerceIn(20, 96)
            val seed = track.id.hashCode()
            List(count) { i ->
                val v = kotlin.math.sin((i + (seed and 0x1F)) * 0.45) * 0.35 +
                    kotlin.math.cos((i * 1.15) + (seed and 0x0F)) * 0.25 + 0.48
                v.toFloat().coerceIn(0.14f, 0.95f)
            }
        }
    }

    Box(
        modifier = Modifier
            .width(totalTrackWidthDp.coerceAtLeast(160.dp))
            .height(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(EditorDarkSurface)
            .border(0.8.dp, EditorDarkBorder, RoundedCornerShape(6.dp))
            .testTag("timeline_extra_audio_row_$trackIndex")
    ) {
        Box(
            modifier = Modifier
                .offset(x = startOffsetDp, y = 1.dp)
                .width(blockWidthDp)
                .height(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (track.isMuted) EditorDarkCard else accent.copy(alpha = 0.24f))
                .border(
                    width = if (track.isSolo) 1.6.dp else 1.dp,
                    color = when {
                        track.isMuted -> EditorDarkBorder
                        track.isSolo -> AmberSpeed
                        else -> accent.copy(alpha = 0.85f)
                    },
                    shape = RoundedCornerShape(6.dp)
                )
                .clickable(onClick = onClick)
                .pointerInput(track.id, track.startOffsetMs, track.isLocked, pxPerSecond) {
                    if (track.isLocked) return@pointerInput
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val pxPerSec = with(density) { pxPerSecond.toPx().coerceAtLeast(1f) }
                        val deltaMs = ((dragAmount / pxPerSec) * 1000f).toLong()
                        val maxStart = (totalDurationMs - 200L).coerceAtLeast(0L)
                        onDragStartOffsetMs((track.startOffsetMs + deltaMs).coerceIn(0L, maxStart))
                    }
                }
                .testTag("timeline_extra_audio_block_$trackIndex")
        ) {
            WaveformBarsCanvas(
                peaks = syntheticFallbackPeaks,
                barColor = if (track.isMuted) TextMuted.copy(alpha = 0.3f) else accent.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 3.dp, vertical = 2.dp)
            )
            // Effective Volume Keyframe Curve + Fade-In / Fade-Out Envelope Overlay
            val effectiveTrackKeyframes = remember(
                track.volumeKeyframes,
                track.fadeInMs,
                track.fadeOutMs,
                track.volume,
                track.durationMs
            ) {
                AudioVolumeEnvelope.resolveEffectiveExtraTrackKeyframes(track)
            }
            if (!track.isMuted && effectiveTrackKeyframes.isNotEmpty()) {
                VolumeCurveOverlayCanvas(
                    keyframes = effectiveTrackKeyframes,
                    fallbackVolume = track.volume,
                    durationMs = track.durationMs.coerceAtLeast(400L),
                    accent = accent,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp)
            ) {
                Text(
                    text = stemBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    fontWeight = FontWeight.Bold,
                    color = OnAccentInk,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(accent)
                        .padding(horizontal = 3.dp, vertical = 0.5.dp)
                )
                val kfSuffix = when {
                    track.volumeKeyframes.isNotEmpty() -> " • ${track.volumeKeyframes.size}KF"
                    track.fadeInMs > 0L || track.fadeOutMs > 0L -> " • FADE"
                    else -> ""
                }
                Text(
                    text = "${track.title} (${(track.volume * 100).roundToInt()}%)$kfSuffix",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "M",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (track.isMuted) Color.White else EditorTextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (track.isMuted) com.example.ui.theme.RoseTrim else Color.Black.copy(alpha = 0.4f))
                        .clickable { onToggleMute() }
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                        .testTag("extra_audio_mute_$trackIndex")
                )
                Text(
                    text = "S",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (track.isSolo) OnAccentInk else EditorTextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (track.isSolo) AmberSpeed else Color.Black.copy(alpha = 0.4f))
                        .clickable { onToggleSolo() }
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                        .testTag("extra_audio_solo_$trackIndex")
                )
            }
        }
    }
}

@Composable
private fun MiniTrackPill(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
        color = Color.White,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(color.copy(alpha = 0.78f))
            .padding(horizontal = 4.dp, vertical = 1.dp)
    )
}

@Composable
private fun AudioTrackStrip(
    widthDp: Dp,
    pxPerSecond: Dp,
    totalDurationMs: Long,
    audioTrackTitle: String?,
    audioVolume: Float,
    audioStartOffsetMs: Long,
    audioLooping: Boolean,
    keyframes: List<VolumeKeyframe>,
    waveformPeaks: List<Float>,
    beatMarkers: List<BeatMarker> = emptyList(),
    onClick: () -> Unit,
    onDragOffsetMs: (Long) -> Unit
) {
    val active = !audioTrackTitle.isNullOrBlank()
    val density = LocalDensity.current
    val mappedPeaks = remember(waveformPeaks, totalDurationMs, audioStartOffsetMs, audioLooping, widthDp) {
        if (!active || waveformPeaks.isEmpty()) emptyList()
        else {
            val barCount = (widthDp.value / 3.0f).toInt().coerceIn(32, 160)
            AudioWaveformMath.mapBgmPeaksToTimeline(
                bgmPeaks = waveformPeaks,
                bgmDurationMs = 16_000L,
                timelineDurationMs = totalDurationMs.coerceAtLeast(1_000L),
                audioStartOffsetMs = audioStartOffsetMs,
                looping = audioLooping,
                targetBarCount = barCount
            )
        }
    }

    Box(
        modifier = Modifier
            .width(widthDp.coerceAtLeast(160.dp))
            .height(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (active) Color(0xFF134E4A) else Color(0xFF18181B)
            )
            .border(
                1.dp,
                if (active) Color(0xFF14B8A6) else Color(0xFF3F3F46),
                RoundedCornerShape(5.dp)
            )
            .clickable(onClick = onClick)
            .then(
                if (active) {
                    Modifier.pointerInput(audioStartOffsetMs, totalDurationMs, pxPerSecond) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val pxPerSec = with(density) { pxPerSecond.toPx().coerceAtLeast(1f) }
                            val deltaMs = ((dragAmount / pxPerSec) * 1000f).toLong()
                            onDragOffsetMs((audioStartOffsetMs + deltaMs).coerceAtLeast(0L))
                        }
                    }
                } else Modifier
            )
            .testTag("timeline_audio_track")
    ) {
        if (active && mappedPeaks.isNotEmpty()) {
            WaveformBarsCanvas(
                peaks = mappedPeaks,
                barColor = Color(0xFF2DD4BF).copy(alpha = 0.78f),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 3.dp, vertical = 3.dp)
            )
        }

        if (active) {
            VolumeCurveOverlayCanvas(
                keyframes = keyframes,
                fallbackVolume = audioVolume,
                durationMs = totalDurationMs.coerceAtLeast(1_000L),
                accent = CyanLaser,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Golden CapCut Beat Markers along the bottom edge of the audio strip
        if (beatMarkers.isNotEmpty()) {
            val safeDur = totalDurationMs.coerceAtLeast(1_000L).toFloat()
            Canvas(modifier = Modifier.fillMaxSize()) {
                val y = size.height - 5f
                beatMarkers.forEach { marker ->
                    val x = ((marker.timeMs.toFloat() / safeDur).coerceIn(0f, 1f)) * size.width
                    drawCircle(
                        color = Color(0xFFFACC15),
                        radius = 3.5f,
                        center = Offset(x, y)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp)
        ) {
            if (active) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = "Audio track",
                    tint = CyanLaser,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            val offsetTag = if (audioStartOffsetMs > 0L) " • +${formatTimecode(audioStartOffsetMs)}" else ""
            Text(
                text = when {
                    !active -> "+ Add audio"
                    keyframes.isNotEmpty() -> "$audioTrackTitle$offsetTag • ${keyframes.size} KF"
                    else -> "$audioTrackTitle$offsetTag"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (active) EditorTextPrimary else EditorTextSecondary,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun WaveformBarsCanvas(
    peaks: List<Float>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (peaks.isEmpty() || size.width <= 2f || size.height <= 2f) return@Canvas
        val count = peaks.size
        val step = size.width / count.toFloat()
        val barWidth = (step * 0.62f).coerceIn(1.2f, 4.5f)
        val midY = size.height * 0.5f

        for (i in 0 until count) {
            val amp = peaks[i].coerceIn(0f, 1f)
            if (amp <= 0.005f) continue
            val halfH = (amp * midY * 0.94f).coerceAtLeast(1.5f)
            val x = i * step + step * 0.5f
            drawLine(
                color = barColor,
                start = Offset(x, midY - halfH),
                end = Offset(x, midY + halfH),
                strokeWidth = barWidth
            )
        }
    }
}

@Composable
private fun VolumeCurveOverlayCanvas(
    keyframes: List<VolumeKeyframe>,
    fallbackVolume: Float,
    durationMs: Long,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val safeDur = durationMs.coerceAtLeast(400L)
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f) {
                return@drawWithCache onDrawBehind { }
            }

            fun volToY(vol: Float): Float {
                val norm = (vol / AudioVolumeEnvelope.MAX_VOLUME).coerceIn(0f, 1f)
                return h * (1f - norm * 0.86f) - 2f
            }

            val steps = 40
            val linePath = Path()
            val fillPath = Path()
            for (i in 0..steps) {
                val frac = i.toFloat() / steps.toFloat()
                val tMs = (frac * safeDur).toLong()
                val gain = AudioVolumeEnvelope.evaluateGain(keyframes, tMs, fallbackVolume)
                val x = w * frac
                val y = volToY(gain).coerceIn(2f, h - 2f)
                if (i == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, h)
            fillPath.close()

            val fillBrush = Brush.verticalGradient(
                listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.02f))
            )
            val lineColor = accent.copy(alpha = 0.92f)
            val lineStroke = Stroke(width = 2.2f)
            val markerStroke = Stroke(width = 1.5f)
            val r = 4.5f
            val diamondsPath = Path().apply {
                keyframes.forEach { kf ->
                    val cx = ((kf.timeMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)) * w
                    val cy = volToY(kf.volume).coerceIn(4f, h - 4f)
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
            }

            onDrawBehind {
                drawPath(path = fillPath, brush = fillBrush)
                drawPath(path = linePath, color = lineColor, style = lineStroke)
                if (keyframes.isNotEmpty()) {
                    drawPath(path = diamondsPath, color = Color.White)
                    drawPath(path = diamondsPath, color = accent, style = markerStroke)
                }
            }
        }
    )
}
