package com.example.ui.components

import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.media.ChromaKeyMath
import com.example.media.PrecisionSnapResult
import com.example.media.StickerVectorDrawer
import com.example.media.TextOverlayEngine
import com.example.media.VideoFrameColorSampler
import com.example.model.AspectRatioOption
import com.example.model.Assistants3DState
import com.example.model.ClipCropTransformConfig
import com.example.model.ClipMaskConfig
import com.example.model.ClipSegment
import com.example.model.ColorFilterPreset
import com.example.model.DrawBrushStyle
import com.example.model.DrawPoint
import com.example.model.DrawingStroke
import com.example.model.GizmoMode
import com.example.model.MaskShape
import com.example.model.OverlayClipSegment
import com.example.model.SocialSafeZonePlatform
import com.example.model.StickerOverlayItem
import com.example.model.StickerPreset
import com.example.model.TextOverlayItem
import com.example.model.Transform3DConfig
import com.example.model.VisualEffectPreset
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.CapCutExportCyan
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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

@UnstableApi
@Composable
fun VideoPreviewStage(
    player: Player?,
    hasClips: Boolean,
    selectedClip: ClipSegment?,
    selectedOverlay: OverlayClipSegment? = null,
    selectedTextOverlay: TextOverlayItem? = null,
    selectedSticker: StickerOverlayItem? = null,
    textOverlaysCount: Int = 0,
    effectClipsCount: Int = 0,
    stickersCount: Int = 0,
    showPipHandles: Boolean = false,
    showTextHandles: Boolean = false,
    showStickerHandles: Boolean = false,
    showMaskHandles: Boolean = false,
    showCropGuides: Boolean = false,
    showRgbHistogram: Boolean = false,
    isChromaEyedropperActive: Boolean = false,
    eyedropperFrameBitmap: Bitmap? = null,
    aspectRatio: AspectRatioOption,
    isPlaying: Boolean,
    playheadMsFlow: StateFlow<Long> = remember { MutableStateFlow(0L) },
    totalDurationMs: Long,
    isFullscreen: Boolean,
    isImportingMedia: Boolean,
    savedProjectsCount: Int = 0,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    undoCount: Int = 0,
    redoCount: Int = 0,
    nextUndoLabel: String? = null,
    nextRedoLabel: String? = null,
    onNewProjectPickMedia: () -> Unit,
    onCreateTitleSlate: () -> Unit,
    onOpenProjects: () -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onUpdateOverlayTransform: (Float?, Float?, Float?, Float?, Boolean) -> Unit = { _, _, _, _, _ -> },
    onUpdateTextOverlayPosition: (Float, Float) -> Unit = { _, _ -> },
    onUpdateTextOverlayScale: (Float) -> Unit = {},
    onUpdateTextOverlayRotation: (Float) -> Unit = {},
    onUpdateStickerTransform: (Float?, Float?, Float?, Float?) -> Unit = { _, _, _, _ -> },
    onUpdateMaskCenter: (Float, Float) -> Unit = { _, _ -> },
    onPickChromaColorHex: (Long, Boolean) -> Unit = { _, _ -> },
    onCancelChromaEyedropper: () -> Unit = {},
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onToggleFullscreen: () -> Unit,
    isDrawModeActive: Boolean = false,
    drawingStrokes: List<DrawingStroke> = emptyList(),
    drawBrushStyle: DrawBrushStyle = DrawBrushStyle.PEN,
    drawColorHex: Long = 0xFF00E5FFL,
    drawStrokeWidthDp: Float = 4f,
    onAddDrawingStroke: (DrawingStroke) -> Unit = {},
    showTrackingBox: Boolean = false,
    onUpdateTrackingAnchor: (Float, Float) -> Unit = { _, _ -> },
    assistants3D: Assistants3DState = Assistants3DState(),
    activeTransform3D: Transform3DConfig? = null,
    onTransform3DGizmoDrag: (Float, Float, GizmoMode, GizmoAxis) -> Unit = { _, _, _, _ -> },
    onTransform3DGizmoDragEnd: () -> Unit = {},
    onStepFrame: (Int) -> Unit = {},
    onDirectMainClipTransform: (scaleDelta: Float, panXDelta: Float, panYDelta: Float, rotDelta: Float) -> Unit = { _, _, _, _ -> },
    brandWatermark: com.example.model.BrandWatermarkConfig = com.example.model.BrandWatermarkConfig(),
    socialSafeZone: SocialSafeZonePlatform = assistants3D.socialSafeZone,
    onSetSocialSafeZone: (SocialSafeZonePlatform) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(EditorDarkBg)
    ) {
        // Video canvas area (sleek dark CapCut theater surround)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (!hasClips) {
                EmptyStudioCanvas(
                    isImportingMedia = isImportingMedia,
                    savedProjectsCount = savedProjectsCount,
                    onPickMedia = onNewProjectPickMedia,
                    onCreateTitleSlate = onCreateTitleSlate,
                    onOpenProjects = onOpenProjects
                )
            } else {
                val frameModifier = if (aspectRatio.ratio != null) {
                    Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .aspectRatio(aspectRatio.ratio, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
                }

                Box(
                    modifier = frameModifier.background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (player != null) {
                        val lifecycleOwner = LocalLifecycleOwner.current
                        DisposableEffect(lifecycleOwner, player) {
                            val observer = LifecycleEventObserver { _, event ->
                                if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                                    runCatching {
                                        if (player.isPlaying) {
                                            player.pause()
                                        }
                                    }
                                }
                            }
                            lifecycleOwner.lifecycle.addObserver(observer)
                            onDispose {
                                lifecycleOwner.lifecycle.removeObserver(observer)
                            }
                        }

                        AndroidView(
                            factory = { ctx ->
                                val playerView = runCatching {
                                    LayoutInflater.from(ctx).inflate(
                                        R.layout.studio_player_view,
                                        FrameLayout(ctx),
                                        false
                                    ) as PlayerView
                                }.getOrElse { PlayerView(ctx) }
                                playerView.apply {
                                    useController = false
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    runCatching { this.player = player }
                                }
                            },
                            update = { view ->
                                if (view.player !== player) {
                                    runCatching { view.player = player }
                                }
                            },
                            onRelease = { view ->
                                runCatching { view.player = null }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { onTogglePlayPause() }
                        )
                    }

                    // Editor-only 3D Viewport Assistants (Floor Grid, XYZ Axes, Safe Guides, Frustum, Gizmos)
                    if (!isChromaEyedropperActive && assistants3D.anyVisualHelperVisible) {
                        Assistants3DOverlay(
                            assistants = assistants3D,
                            activeTransform3D = activeTransform3D,
                            onTransformDragDelta = onTransform3DGizmoDrag,
                            onTransformDragEnd = onTransform3DGizmoDragEnd,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Interactive Picture-in-Picture Canvas Drag, Corner-Resize & Precision Snap Guides
                    if (showPipHandles && selectedOverlay != null) {
                        IsolatedPlayheadVisibility(
                            playheadMsFlow = playheadMsFlow,
                            startMs = selectedOverlay.timelineStartMs,
                            endMs = selectedOverlay.timelineEndMs
                        ) {
                        var pipSnapResult by remember { mutableStateOf<PrecisionSnapResult?>(null) }
                        val latestOverlay by rememberUpdatedState(selectedOverlay)
                        val latestOnOverlayTf by rememberUpdatedState(onUpdateOverlayTransform)
                        val latestSafeZone by rememberUpdatedState(socialSafeZone)

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val density = LocalDensity.current
                            val stageW = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
                            val stageH = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
                            val boxW = (stageW * selectedOverlay.scale.coerceIn(0.18f, 1.0f))
                            val boxH = (stageH * selectedOverlay.scale.coerceIn(0.18f, 1.0f))
                            // Media3 NDC anchor: X in [-1..+1] left->right, Y in [-1..+1] bottom->top
                            val centerX = ((selectedOverlay.positionX + 1f) * 0.5f) * stageW
                            val centerY = ((1f - selectedOverlay.positionY) * 0.5f) * stageH
                            val leftPx = (centerX - boxW * 0.5f).roundToInt()
                            val topPx = (centerY - boxH * 0.5f).roundToInt()
                            val boxWDp = with(density) { boxW.toDp() }
                            val boxHDp = with(density) { boxH.toDp() }

                            PrecisionSnapGuidesCanvas(
                                snap = pipSnapResult,
                                safeZone = socialSafeZone
                            )

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(leftPx, topPx) }
                                    .size(width = boxWDp, height = boxHDp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(
                                        2.dp,
                                        if (pipSnapResult?.isOutsideSafeZone == true) RoseTrim else CyanLaser,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .background(VioletEffect.copy(alpha = 0.08f))
                                    .pointerInput(selectedOverlay.id) {
                                        detectDragGestures(
                                            onDragEnd = { pipSnapResult = null },
                                            onDragCancel = { pipSnapResult = null }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            val cur = latestOverlay
                                            val rawX = cur.positionX + (dragAmount.x / stageW) * 2f
                                            val rawY = cur.positionY - (dragAmount.y / stageH) * 2f
                                            val snap = TextOverlayEngine.applyPrecisionSnap(
                                                x = rawX,
                                                y = rawY,
                                                safeZone = latestSafeZone,
                                                minX = -0.95f,
                                                maxX = 0.95f,
                                                minY = -0.95f,
                                                maxY = 0.95f
                                            )
                                            pipSnapResult = snap
                                            latestOnOverlayTf(null, snap.x, snap.y, null, true)
                                        }
                                    }
                                    .testTag("pip_canvas_drag_box")
                            ) {
                                // Label tag + live safe-zone alignment chip
                                val pipTagText = when {
                                    pipSnapResult?.isOutsideSafeZone == true -> "PiP • Safe Risk"
                                    pipSnapResult?.anySnapped == true -> "PiP • Aligned"
                                    else -> "PiP ${(selectedOverlay.scale * 100).roundToInt()}%"
                                }
                                Text(
                                    text = pipTagText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pipSnapResult?.isOutsideSafeZone == true) Color.White else OnAccentInk,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (pipSnapResult?.isOutsideSafeZone == true) RoseTrim else CyanLaser)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )

                                // Bottom-right corner resize handle
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .pointerInput(selectedOverlay.id) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                val delta = ((dragAmount.x / stageW) + (dragAmount.y / stageH)) * 0.85f
                                                latestOnOverlayTf(
                                                    latestOverlay.scale + delta,
                                                    null,
                                                    null,
                                                    null,
                                                    true
                                                )
                                            }
                                        }
                                        .testTag("pip_canvas_resize_handle"),
                                    contentAlignment = Alignment.BottomEnd
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(CyanLaser)
                                            .border(1.5.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.OpenInFull,
                                            contentDescription = stringResource(R.string.cd_resize_pip_overlay),
                                            tint = OnAccentInk,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                        }
                    }

                    // Interactive Text Overlay Canvas Drag, Corner Scale, Top Rotate & Precision Snap Guides
                    if (showTextHandles && !isChromaEyedropperActive && selectedTextOverlay != null &&
                        !selectedTextOverlay.isHidden
                    ) {
                        IsolatedPlayheadVisibility(
                            playheadMsFlow = playheadMsFlow,
                            startMs = selectedTextOverlay.startTimeMs,
                            endMs = selectedTextOverlay.endTimeMs
                        ) {
                        var textSnapResult by remember { mutableStateOf<PrecisionSnapResult?>(null) }
                        val latestText by rememberUpdatedState(selectedTextOverlay)
                        val latestOnTextPos by rememberUpdatedState(onUpdateTextOverlayPosition)
                        val latestOnTextScale by rememberUpdatedState(onUpdateTextOverlayScale)
                        val latestOnTextRot by rememberUpdatedState(onUpdateTextOverlayRotation)
                        val latestSafeZone by rememberUpdatedState(socialSafeZone)

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val density = LocalDensity.current
                            val stageW = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
                            val stageH = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
                            val textScale = selectedTextOverlay.scale.coerceIn(0.45f, 2.2f)
                            val boxW = (stageW * 0.52f * textScale).coerceIn(110f, stageW * 0.90f)
                            val boxH = (stageH * 0.20f * textScale).coerceIn(58f, stageH * 0.55f)
                            val centerX = ((selectedTextOverlay.positionX + 1f) * 0.5f) * stageW
                            val centerY = ((1f - selectedTextOverlay.positionY) * 0.5f) * stageH
                            val leftPx = (centerX - boxW * 0.5f).roundToInt()
                            val topPx = (centerY - boxH * 0.5f).roundToInt()

                            PrecisionSnapGuidesCanvas(
                                snap = textSnapResult,
                                safeZone = socialSafeZone
                            )

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(leftPx, topPx) }
                                    .size(
                                        width = with(density) { boxW.toDp() },
                                        height = with(density) { boxH.toDp() }
                                    )
                                    .graphicsLayer { rotationZ = selectedTextOverlay.rotationDegrees }
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(
                                        1.8.dp,
                                        if (textSnapResult?.isOutsideSafeZone == true) RoseTrim else AmberSpeed,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .background(AmberSpeed.copy(alpha = 0.08f))
                                    .pointerInput(selectedTextOverlay.id, selectedTextOverlay.isLocked) {
                                        if (selectedTextOverlay.isLocked) return@pointerInput
                                        detectDragGestures(
                                            onDragEnd = { textSnapResult = null },
                                            onDragCancel = { textSnapResult = null }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            val cur = latestText
                                            val rawX = (cur.positionX + (dragAmount.x / stageW) * 2f).coerceIn(-0.85f, 0.85f)
                                            val rawY = (cur.positionY - (dragAmount.y / stageH) * 2f).coerceIn(-0.85f, 0.85f)
                                            val snap = TextOverlayEngine.applyPrecisionSnap(
                                                x = rawX,
                                                y = rawY,
                                                safeZone = latestSafeZone,
                                                minX = -0.85f,
                                                maxX = 0.85f,
                                                minY = -0.85f,
                                                maxY = 0.85f
                                            )
                                            textSnapResult = snap
                                            latestOnTextPos(snap.x, snap.y)
                                        }
                                    }
                                    .testTag("text_canvas_drag_box")
                            ) {
                                val textTagLabel = when {
                                    selectedTextOverlay.isLocked -> "Locked Title"
                                    textSnapResult?.isOutsideSafeZone == true -> "Outside Safe Zone"
                                    textSnapResult?.anySnapped == true -> "Aligned ✓"
                                    else -> "Title ${(textScale * 100).roundToInt()}%"
                                }
                                Text(
                                    text = textTagLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(3.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (textSnapResult?.isOutsideSafeZone == true) RoseTrim
                                            else if (textSnapResult?.anySnapped == true) CyanLaser
                                            else AmberSpeed
                                        )
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )

                                if (!selectedTextOverlay.isLocked) {
                                    // Top Rotate Handle
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .minimumInteractiveComponentSize()
                                            .size(32.dp)
                                            .pointerInput(selectedTextOverlay.id) {
                                                detectDragGestures { change, dragAmount ->
                                                    change.consume()
                                                    val nextRot = (latestText.rotationDegrees + dragAmount.x * 0.6f).coerceIn(-180f, 180f)
                                                    latestOnTextRot(nextRot)
                                                }
                                            }
                                            .testTag("text_canvas_rotate_handle"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(CyanLaser)
                                                .border(1.dp, Color.White, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.RotateRight, contentDescription = "Rotate title", tint = OnAccentInk, modifier = Modifier.size(12.dp))
                                        }
                                    }

                                    // Bottom-right Scale Handle
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .minimumInteractiveComponentSize()
                                            .size(34.dp)
                                            .pointerInput(selectedTextOverlay.id) {
                                                detectDragGestures { change, dragAmount ->
                                                    change.consume()
                                                    val delta = ((dragAmount.x / stageW) + (dragAmount.y / stageH)) * 1.4f
                                                    latestOnTextScale((latestText.scale + delta).coerceIn(0.4f, 2.5f))
                                                }
                                            }
                                            .testTag("text_canvas_scale_handle"),
                                        contentAlignment = Alignment.BottomEnd
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(AmberSpeed)
                                                .border(1.dp, Color.White, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.OpenInFull, contentDescription = "Scale title", tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }

                    // Interactive Animated Sticker Canvas Drag, Corner Scale, Top Rotate & Precision Snap Guides
                    if (showStickerHandles && !isChromaEyedropperActive && selectedSticker != null &&
                        !selectedSticker.isHidden
                    ) {
                        IsolatedPlayheadVisibility(
                            playheadMsFlow = playheadMsFlow,
                            startMs = selectedSticker.startTimeMs,
                            endMs = selectedSticker.endTimeMs
                        ) {
                        var stickerSnapResult by remember { mutableStateOf<PrecisionSnapResult?>(null) }
                        val latestSticker by rememberUpdatedState(selectedSticker)
                        val latestOnStickerTf by rememberUpdatedState(onUpdateStickerTransform)
                        val latestSafeZone by rememberUpdatedState(socialSafeZone)

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val density = LocalDensity.current
                            val stageW = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
                            val stageH = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
                            val stScale = selectedSticker.scale.coerceIn(0.15f, 1.5f)
                            val boxDim = (minOf(stageW, stageH) * stScale).coerceIn(72f, minOf(stageW, stageH) * 0.92f)
                            val centerX = ((selectedSticker.positionX + 1f) * 0.5f) * stageW
                            val centerY = ((1f - selectedSticker.positionY) * 0.5f) * stageH
                            val leftPx = (centerX - boxDim * 0.5f).roundToInt()
                            val topPx = (centerY - boxDim * 0.5f).roundToInt()

                            PrecisionSnapGuidesCanvas(
                                snap = stickerSnapResult,
                                safeZone = socialSafeZone
                            )

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(leftPx, topPx) }
                                    .size(with(density) { boxDim.toDp() })
                                    .graphicsLayer { rotationZ = selectedSticker.rotationDegrees }
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        1.8.dp,
                                        if (stickerSnapResult?.isOutsideSafeZone == true) RoseTrim else Color(0xFFEC4899),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .background(Color(0xFFEC4899).copy(alpha = 0.08f))
                                    .pointerInput(selectedSticker.id, selectedSticker.isLocked) {
                                        if (selectedSticker.isLocked) return@pointerInput
                                        detectDragGestures(
                                            onDragEnd = { stickerSnapResult = null },
                                            onDragCancel = { stickerSnapResult = null }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            val cur = latestSticker
                                            val rawX = (cur.positionX + (dragAmount.x / stageW) * 2f).coerceIn(-0.90f, 0.90f)
                                            val rawY = (cur.positionY - (dragAmount.y / stageH) * 2f).coerceIn(-0.90f, 0.90f)
                                            val snap = TextOverlayEngine.applyPrecisionSnap(
                                                x = rawX,
                                                y = rawY,
                                                safeZone = latestSafeZone,
                                                minX = -0.90f,
                                                maxX = 0.90f,
                                                minY = -0.90f,
                                                maxY = 0.90f
                                            )
                                            stickerSnapResult = snap
                                            latestOnStickerTf(snap.x, snap.y, null, null)
                                        }
                                    }
                                    .testTag("sticker_canvas_drag_box")
                            ) {
                                // Instant zero-latency sticker graphic inside the selection box so stickers
                                // are always clearly visible even while paused, dragging, scaling, or rotating.
                                if (selectedSticker.preset != StickerPreset.CUSTOM_IMAGE &&
                                    selectedSticker.preset != StickerPreset.CINEMA_BARS &&
                                    selectedSticker.preset != StickerPreset.CINEMA_SCRATCH
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val unit = size.minDimension * 0.34f
                                        drawIntoCanvas { canvas ->
                                            val nc = canvas.nativeCanvas
                                            nc.save()
                                            nc.translate(size.width * 0.5f, size.height * 0.5f)
                                            nc.scale(
                                                if (selectedSticker.flipHorizontal) -1f else 1f,
                                                if (selectedSticker.flipVertical) -1f else 1f
                                            )
                                            StickerVectorDrawer.drawPreset(
                                                canvas = nc,
                                                preset = selectedSticker.preset,
                                                unit = unit,
                                                timeMs = 1200L,
                                                alpha = selectedSticker.opacity.coerceIn(0.15f, 1f),
                                                isThumbnail = false
                                            )
                                            nc.restore()
                                        }
                                    }
                                }

                                val stLabel = when {
                                    stickerSnapResult?.isOutsideSafeZone == true -> "Safe Risk"
                                    stickerSnapResult?.anySnapped == true -> "Aligned ✓"
                                    else -> selectedSticker.customLabel.take(12)
                                }
                                Text(
                                    text = stLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(3.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (stickerSnapResult?.isOutsideSafeZone == true) RoseTrim
                                            else if (stickerSnapResult?.anySnapped == true) CyanLaser
                                            else Color(0xFFEC4899)
                                        )
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )

                                if (!selectedSticker.isLocked) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .minimumInteractiveComponentSize()
                                            .size(30.dp)
                                            .pointerInput(selectedSticker.id) {
                                                detectDragGestures { change, dragAmount ->
                                                    change.consume()
                                                    val nextRot = (latestSticker.rotationDegrees + dragAmount.x * 0.6f).coerceIn(-180f, 180f)
                                                    latestOnStickerTf(null, null, null, nextRot)
                                                }
                                            }
                                            .testTag("sticker_canvas_rotate_handle"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(CyanLaser)
                                                .border(1.dp, Color.White, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.RotateRight, contentDescription = "Rotate sticker", tint = OnAccentInk, modifier = Modifier.size(12.dp))
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .minimumInteractiveComponentSize()
                                            .size(32.dp)
                                            .pointerInput(selectedSticker.id) {
                                                detectDragGestures { change, dragAmount ->
                                                    change.consume()
                                                    val delta = ((dragAmount.x / stageW) + (dragAmount.y / stageH)) * 1.1f
                                                    latestOnStickerTf(null, null, (latestSticker.scale + delta).coerceIn(0.15f, 1.8f), null)
                                                }
                                            }
                                            .testTag("sticker_canvas_scale_handle"),
                                        contentAlignment = Alignment.BottomEnd
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFEC4899))
                                                .border(1.dp, Color.White, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.OpenInFull, contentDescription = "Resize sticker", tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }

                    // Interactive CapCut Mask Shape Outline & Direct Drag Guide
                    if (showMaskHandles && !isChromaEyedropperActive && selectedClip != null && selectedClip.mask.isActive) {
                        MaskCanvasGuideOverlay(
                            mask = selectedClip.mask,
                            onDragCenter = onUpdateMaskCenter
                        )
                    }

                    // CapCut Crop & Straighten Rule-of-Thirds Overlay
                    if (showCropGuides && !isChromaEyedropperActive && selectedClip != null) {
                        CropRuleOfThirdsOverlay(crop = selectedClip.cropTransform)
                    }

                    // Optional Creator Brand Kit Custom Handle & PNG Logo Watermark (Default OFF — zero forced app watermark)
                    val wmHasLogo = !brandWatermark.logoUriString.isNullOrBlank()
                    val wmHasText = brandWatermark.handleText.isNotBlank()
                    if (brandWatermark.enabled && (wmHasText || wmHasLogo)) {
                        val wmAlign = when (brandWatermark.corner) {
                            com.example.model.WatermarkCorner.TOP_LEFT -> Alignment.TopStart
                            com.example.model.WatermarkCorner.TOP_RIGHT -> Alignment.TopEnd
                            com.example.model.WatermarkCorner.BOTTOM_LEFT -> Alignment.BottomStart
                            com.example.model.WatermarkCorner.BOTTOM_RIGHT -> Alignment.BottomEnd
                        }
                        val logoBmp = remember(brandWatermark.logoUriString) {
                            val raw = brandWatermark.logoUriString?.takeIf { it.isNotBlank() } ?: return@remember null
                            val p = runCatching { android.net.Uri.parse(raw).path }.getOrNull() ?: raw
                            runCatching { android.graphics.BitmapFactory.decodeFile(p) }.getOrNull()
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .align(wmAlign)
                                .padding(10.dp)
                                .then(
                                    if (wmHasText) {
                                        Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.42f * brandWatermark.opacity))
                                            .border(
                                                0.8.dp,
                                                Color(brandWatermark.accentColorHex).copy(alpha = 0.75f * brandWatermark.opacity),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    } else Modifier
                                )
                                .testTag("preview_brand_watermark_badge")
                        ) {
                            if (logoBmp != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = logoBmp.asImageBitmap(),
                                    contentDescription = "Brand PNG logo",
                                    modifier = Modifier
                                        .size((24f * brandWatermark.logoScale.coerceIn(0.5f, 2.0f)).dp)
                                        .graphicsLayer { alpha = brandWatermark.opacity.coerceIn(0.2f, 1f) }
                                )
                            }
                            if (wmHasText) {
                                Text(
                                    text = brandWatermark.handleText,
                                    color = Color.White.copy(alpha = brandWatermark.opacity.coerceIn(0.2f, 1f)),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Interactive Camera Tracking Cyan Reticle Box
                    if (showTrackingBox && !isChromaEyedropperActive && selectedClip != null) {
                        val trackCfg = selectedClip.cameraTracking
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val density = LocalDensity.current
                            val stageW = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
                            val stageH = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
                            val boxDim = (minOf(stageW, stageH) * 0.28f).coerceIn(72f, 160f)
                            val cx = (0.5f + trackCfg.targetX.coerceIn(-0.45f, 0.45f)) * stageW
                            val cy = (0.5f + trackCfg.targetY.coerceIn(-0.45f, 0.45f)) * stageH
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset((cx - boxDim * 0.5f).roundToInt(), (cy - boxDim * 0.5f).roundToInt()) }
                                    .size(with(density) { boxDim.toDp() })
                                    .border(2.dp, CyanLaser, RoundedCornerShape(8.dp))
                                    .background(CyanLaser.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                    .pointerInput(selectedClip.id, trackCfg.targetX, trackCfg.targetY) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val nx = (trackCfg.targetX + dragAmount.x / stageW).coerceIn(-0.45f, 0.45f)
                                            val ny = (trackCfg.targetY + dragAmount.y / stageH).coerceIn(-0.45f, 0.45f)
                                            onUpdateTrackingAnchor(nx, ny)
                                        }
                                    }
                                    .testTag("camera_tracking_reticle"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = trackCfg.target.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnAccentInk,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CyanLaser)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    // Live Interactive Freehand Draw Canvas Overlay (captures touch & previews active stroke only;
                    // committed strokes are rendered once cleanly by GPU DrawingOverlayGlEffect with zero doubling)
                    if (isDrawModeActive) {
                        var activePoints by remember { mutableStateOf<List<DrawPoint>>(emptyList()) }
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(drawBrushStyle, drawColorHex, drawStrokeWidthDp) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            activePoints = listOf(DrawPoint((start.x / w).coerceIn(0f, 1f), (start.y / h).coerceIn(0f, 1f)))
                                        },
                                        onDragEnd = {
                                            if (activePoints.size >= 2) {
                                                onAddDrawingStroke(
                                                    DrawingStroke(
                                                        brushStyle = drawBrushStyle,
                                                        colorHex = drawColorHex,
                                                        strokeWidthDp = drawStrokeWidthDp,
                                                        points = activePoints
                                                    )
                                                )
                                            }
                                            activePoints = emptyList()
                                        },
                                        onDragCancel = { activePoints = emptyList() }
                                    ) { change, _ ->
                                        change.consume()
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val p = DrawPoint((change.position.x / w).coerceIn(0f, 1f), (change.position.y / h).coerceIn(0f, 1f))
                                        activePoints = activePoints + p
                                    }
                                }
                                .testTag("draw_canvas_overlay")
                        ) {
                            if (activePoints.size >= 2) {
                                val path = Path().apply {
                                    moveTo(activePoints.first().x * size.width, activePoints.first().y * size.height)
                                    for (i in 1 until activePoints.size) {
                                        lineTo(activePoints[i].x * size.width, activePoints[i].y * size.height)
                                    }
                                }
                                val baseColor = Color(drawColorHex)
                                val strokePx = (drawStrokeWidthDp * density * 0.9f).coerceAtLeast(2f)
                                if (drawBrushStyle == DrawBrushStyle.NEON) {
                                    drawPath(
                                        path = path,
                                        color = baseColor.copy(alpha = 0.35f),
                                        style = Stroke(width = strokePx * 1.7f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                                    )
                                }
                                val finalWidth = when (drawBrushStyle) {
                                    DrawBrushStyle.MARKER -> strokePx * 1.35f
                                    DrawBrushStyle.HIGHLIGHTER -> strokePx * 1.75f
                                    DrawBrushStyle.NEON -> strokePx * 0.5f
                                    DrawBrushStyle.PEN -> strokePx
                                }
                                drawPath(
                                    path = path,
                                    color = when (drawBrushStyle) {
                                        DrawBrushStyle.HIGHLIGHTER -> baseColor.copy(alpha = 0.43f)
                                        DrawBrushStyle.NEON -> Color.White.copy(alpha = 0.95f)
                                        else -> baseColor
                                    },
                                    style = Stroke(
                                        width = finalWidth,
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }

                    // Interactive On-Canvas Chroma Key Eyedropper Frame Sampler & Magnifier Loupe
                    if (isChromaEyedropperActive) {
                        ChromaEyedropperCanvasOverlay(
                            frameBitmap = eyedropperFrameBitmap,
                            initialColorHex = selectedClip?.chromaKey?.effectiveKeyColorHex ?: 0xFF14D92AL,
                            onConfirmColor = { hex -> onPickChromaColorHex(hex, true) },
                            onCancel = onCancelChromaEyedropper
                        )
                    }

                    // Compact, unobtrusive status pills (capped to max 2 + overflow counter to keep video canvas clean)
                    if (selectedClip != null && !isChromaEyedropperActive && !isDrawModeActive) {
                        val activeBadges = remember(
                            selectedClip,
                            effectClipsCount,
                            stickersCount,
                            textOverlaysCount
                        ) {
                            buildList {
                                if (selectedClip.isReversed) add("REV" to Color(0xFFEF4444))
                                if (selectedClip.speedCurve.isActive) {
                                    add(selectedClip.speedCurve.preset.displayName to AmberSpeed)
                                } else if (kotlin.math.abs(selectedClip.speed - 1.0f) > 0.05f) {
                                    add("${selectedClip.speed}x" to AmberSpeed)
                                }
                                if (selectedClip.mask.isActive) add("Mask" to CyanLaser)
                                if (selectedClip.chromaKey.enabled) add("Chroma" to EmeraldChroma)
                                if (selectedClip.bgRemoval.isActive) add("Cutout" to EmeraldChroma)
                                if (selectedClip.clipAnimation.isActive) add(selectedClip.clipAnimation.preset.displayName to CyanLaser)
                                if (selectedClip.styleConfig.isActive) add(selectedClip.styleConfig.preset.displayName to VioletEffect)
                                if (selectedClip.colorGrading.isActive) add("Graded" to CyanLaser)
                                if (selectedClip.filterPreset != ColorFilterPreset.ORIGINAL) add(selectedClip.filterPreset.displayName to CyanLaser)
                                if (effectClipsCount > 0 || selectedClip.effectPreset != VisualEffectPreset.NONE) add("FX" to VioletEffect)
                                if (selectedClip.cropTransform.isActive) add("Cropped" to CyanLaser)
                                if (selectedClip.cameraTracking.isActive) add("Track" to CyanLaser)
                                if (selectedClip.relight.isActive) add("Relight" to AmberSpeed)
                                if (selectedClip.motionBlur.isActive) add("Blur" to VioletEffect)
                                if (selectedClip.audioCleanup.isActive) add("Denoise" to EmeraldChroma)
                            }
                        }
                        if (activeBadges.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                activeBadges.take(2).forEach { (label, accent) ->
                                    HudBadge(label, accent)
                                }
                                val overflow = activeBadges.size - 2
                                if (overflow > 0) {
                                    HudBadge("+$overflow", TextMuted)
                                }
                            }
                        }
                    }

                    // Top-End preview HUD intentionally removed for an unobstructed CapCut cinema preview canvas.

                    // Live RGB Histogram Scope when enabled in Color Grading Studio (Bottom-Start)
                    if (showRgbHistogram && selectedClip != null && !isChromaEyedropperActive) {
                        CompactRgbHistogramOverlay(
                            thumbnail = selectedClip.thumbnails.firstOrNull(),
                            gradingConfig = selectedClip.colorGrading,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                        )
                    }

                    if (isImportingMedia) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = CyanLaser)
                        }
                    }
                }
            }
        }

        // Authentic CapCut Dark Transport Bar: Fullscreen (left) | Play/Pause (center) | Undo/Redo/History (right)
        // followed by crisp left-aligned timecode strip (00:00 / 00:28)
        if (hasClips || canUndo || canRedo) {
            val undoCd = if (nextUndoLabel != null) {
                stringResource(R.string.cd_undo_action, nextUndoLabel)
            } else {
                stringResource(R.string.action_undo)
            }
            val redoCd = if (nextRedoLabel != null) {
                stringResource(R.string.cd_redo_action, nextRedoLabel)
            } else {
                stringResource(R.string.action_redo)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EditorDarkBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = 6.dp)
                ) {
                    // Left: Fullscreen expand icon + 1-Tap Reels Safe-Zone quick selector
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.align(Alignment.CenterStart)
                    ) {
                        IconButton(
                            onClick = onToggleFullscreen,
                            enabled = hasClips,
                            modifier = Modifier
                                .testTag("fullscreen_button")
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen preview",
                                tint = if (hasClips) EditorTextPrimary else EditorTextSecondary.copy(alpha = 0.35f),
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        if (!isFullscreen) {
                            var showSafeMenu by remember { mutableStateOf(false) }
                            val isSafeActive = socialSafeZone != SocialSafeZonePlatform.NONE
                            val safeShortLabel = when (socialSafeZone) {
                                SocialSafeZonePlatform.NONE -> "Safe"
                                SocialSafeZonePlatform.REELS_TIKTOK -> "Reels"
                                SocialSafeZonePlatform.YOUTUBE_SHORTS -> "Shorts"
                                SocialSafeZonePlatform.YOUTUBE_16_9 -> "YT 16:9"
                            }
                            Box {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSafeActive) CyanLaser.copy(alpha = 0.16f) else EditorDarkCard)
                                        .border(
                                            0.7.dp,
                                            if (isSafeActive) CyanLaser else EditorDarkBorder,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable(enabled = hasClips) { showSafeMenu = true }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                        .testTag("safe_zone_quick_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GridOn,
                                        contentDescription = "Toggle Reels safe-zone guides",
                                        tint = if (!hasClips) EditorTextSecondary.copy(alpha = 0.35f)
                                        else if (isSafeActive) CyanLaser else EditorTextSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = safeShortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = if (isSafeActive) FontWeight.Bold else FontWeight.Medium,
                                        color = if (!hasClips) EditorTextSecondary.copy(alpha = 0.35f)
                                        else if (isSafeActive) CyanLaser else EditorTextSecondary
                                    )
                                }

                                DropdownMenu(
                                    expanded = showSafeMenu,
                                    onDismissRequest = { showSafeMenu = false },
                                    modifier = Modifier.background(EditorDarkSurface)
                                ) {
                                    SocialSafeZonePlatform.entries.forEach { platform ->
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = platform.label,
                                                        color = if (platform == socialSafeZone) CyanLaser else EditorTextPrimary,
                                                        fontWeight = if (platform == socialSafeZone) FontWeight.Bold else FontWeight.Normal,
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                    if (platform == socialSafeZone) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Check,
                                                            contentDescription = null,
                                                            tint = CyanLaser,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = {
                                                showSafeMenu = false
                                                onSetSocialSafeZone(platform)
                                            },
                                            modifier = Modifier.testTag("safe_zone_option_${platform.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Center: Frame-by-Frame (-1f) | Play/Pause | (+1f) Pro NLE Transport
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(EditorDarkCard)
                                .clickable(enabled = hasClips) { onStepFrame(-1) }
                                .testTag("frame_step_back_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "-1f",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = if (hasClips) EditorTextPrimary else EditorTextSecondary.copy(alpha = 0.35f)
                            )
                        }

                        IconButton(
                            onClick = onTogglePlayPause,
                            enabled = hasClips,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                                tint = if (hasClips) EditorTextPrimary else EditorTextSecondary.copy(alpha = 0.35f),
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(EditorDarkCard)
                                .clickable(enabled = hasClips) { onStepFrame(1) }
                                .testTag("frame_step_forward_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+1f",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = if (hasClips) EditorTextPrimary else EditorTextSecondary.copy(alpha = 0.35f)
                            )
                        }
                    }

                    // Right: Undo, Redo, and History icons
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        IconButton(
                            onClick = onUndo,
                            enabled = canUndo,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = undoCd,
                                tint = if (canUndo) EditorTextPrimary else EditorTextSecondary.copy(alpha = 0.32f),
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        IconButton(
                            onClick = onRedo,
                            enabled = canRedo,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("redo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = redoCd,
                                tint = if (canRedo) EditorTextPrimary else EditorTextSecondary.copy(alpha = 0.32f),
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        IconButton(
                            onClick = onOpenHistory,
                            enabled = canUndo || canRedo,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("history_stack_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = stringResource(R.string.cd_open_history),
                                tint = if (canUndo || canRedo) CyanLaser else EditorTextSecondary.copy(alpha = 0.32f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Crisp SMPTE Timecode (MM:SS:FF) + Live Audio Peak dB VU Meter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IsolatedTimecodeText(
                        playheadMsFlow = playheadMsFlow,
                        totalDurationMs = totalDurationMs,
                        hasClips = hasClips
                    )
                    if (hasClips) {
                        IsolatedLiveVuMeter(
                            playheadMsFlow = playheadMsFlow,
                            totalDurationMs = totalDurationMs,
                            isPlaying = isPlaying,
                            selectedClip = selectedClip
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IsolatedTimecodeText(
    playheadMsFlow: StateFlow<Long>,
    totalDurationMs: Long,
    hasClips: Boolean,
    modifier: Modifier = Modifier
) {
    val playheadMs by playheadMsFlow.collectAsStateWithLifecycle()
    val frames = (((playheadMs % 1000L) * 30L) / 1000L).toInt().coerceIn(0, 29)
    val totalFrames = (((totalDurationMs % 1000L) * 30L) / 1000L).toInt().coerceIn(0, 29)
    Row(
        modifier = modifier.testTag("timecode_display"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = String.format(Locale.US, "%s:%02d", formatTimecode(playheadMs), frames),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (hasClips) CyanLaser else EditorTextSecondary
        )
        Text(
            text = String.format(Locale.US, " / %s:%02d", formatTimecode(totalDurationMs), totalFrames),
            style = MaterialTheme.typography.labelSmall,
            color = EditorTextSecondary
        )
    }
}

@Composable
private fun IsolatedLiveVuMeter(
    playheadMsFlow: StateFlow<Long>,
    totalDurationMs: Long,
    isPlaying: Boolean,
    selectedClip: ClipSegment?
) {
    val playheadMs by playheadMsFlow.collectAsStateWithLifecycle()
    val peaks = selectedClip?.waveformPeaks.orEmpty()
    val gain = if (selectedClip?.isMuted == true) 0f else (selectedClip?.volume ?: 1f).coerceIn(0f, 1.5f)
    val level = remember(playheadMs, totalDurationMs, isPlaying, peaks, gain) {
        if (!isPlaying || gain <= 0.01f) 0.04f
        else if (peaks.isNotEmpty() && totalDurationMs > 0L) {
            val idx = (((playheadMs.toFloat() / totalDurationMs.toFloat()) * peaks.lastIndex).toInt())
                .coerceIn(0, peaks.lastIndex)
            (peaks[idx] * gain).coerceIn(0.05f, 1f)
        } else {
            val wave = kotlin.math.abs(kotlin.math.sin(playheadMs * 0.012)).toFloat()
            (0.25f + wave * 0.55f) * gain.coerceAtMost(1f)
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.testTag("live_audio_vu_meter")
    ) {
        Text("dB", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = EditorTextSecondary)
        Canvas(
            modifier = Modifier
                .width(56.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(EditorDarkCard)
        ) {
            val segments = 12
            val segW = (size.width - (segments - 1) * 1.5f) / segments
            val activeCount = (level * segments).roundToInt().coerceIn(0, segments)
            for (i in 0 until segments) {
                val color = when {
                    i >= activeCount -> Color.White.copy(alpha = 0.08f)
                    i >= 10 -> Color(0xFFFB7185)
                    i >= 8 -> Color(0xFFF59E0B)
                    else -> Color(0xFF10B981)
                }
                val x = i * (segW + 1.5f)
                drawRect(color = color, topLeft = Offset(x, 1f), size = Size(segW, size.height - 2f))
            }
        }
    }
}

@Composable
private fun IsolatedPlayheadVisibility(
    playheadMsFlow: StateFlow<Long>,
    startMs: Long,
    endMs: Long,
    content: @Composable () -> Unit
) {
    val playheadMs by playheadMsFlow.collectAsStateWithLifecycle()
    if (playheadMs in startMs..endMs) {
        content()
    }
}

@Composable
private fun MaskCanvasGuideOverlay(
    mask: ClipMaskConfig,
    onDragCenter: (Float, Float) -> Unit
) {
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(mask.shape, mask.centerX, mask.centerY) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val nx = (mask.centerX + (dragAmount.x / size.width.toFloat().coerceAtLeast(1f)) * 2f)
                        .coerceIn(-0.95f, 0.95f)
                    val ny = (mask.centerY - (dragAmount.y / size.height.toFloat().coerceAtLeast(1f)) * 2f)
                        .coerceIn(-0.95f, 0.95f)
                    onDragCenter(nx, ny)
                }
            }
            .testTag("mask_canvas_overlay")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = (0.5f + mask.centerX.coerceIn(-0.95f, 0.95f) * 0.5f) * size.width
            val cy = (0.5f - mask.centerY.coerceIn(-0.95f, 0.95f) * 0.5f) * size.height
            val halfW = (mask.width * 0.5f * size.width).coerceAtLeast(16f)
            val halfH = (mask.height * 0.5f * size.height).coerceAtLeast(16f)
            val stroke = Stroke(width = 2.6f, pathEffect = dash)

            rotate(degrees = mask.rotationDegrees, pivot = Offset(cx, cy)) {
                when (mask.shape) {
                    MaskShape.SPLIT -> {
                        drawLine(CyanLaser, Offset(cx - size.width, cy), Offset(cx + size.width, cy), strokeWidth = 3f, pathEffect = dash)
                    }
                    MaskShape.FILMSTRIP -> {
                        drawLine(CyanLaser, Offset(cx - size.width, cy - halfH), Offset(cx + size.width, cy - halfH), strokeWidth = 2.6f, pathEffect = dash)
                        drawLine(CyanLaser, Offset(cx - size.width, cy + halfH), Offset(cx + size.width, cy + halfH), strokeWidth = 2.6f, pathEffect = dash)
                    }
                    MaskShape.CIRCLE -> {
                        drawOval(
                            color = CyanLaser,
                            topLeft = Offset(cx - halfW, cy - halfH),
                            size = Size(halfW * 2f, halfH * 2f),
                            style = stroke
                        )
                    }
                    MaskShape.RECTANGLE -> {
                        val r = (mask.cornerRadius * minOf(halfW, halfH)).coerceAtLeast(0f)
                        drawRoundRect(
                            color = CyanLaser,
                            topLeft = Offset(cx - halfW, cy - halfH),
                            size = Size(halfW * 2f, halfH * 2f),
                            cornerRadius = CornerRadius(r, r),
                            style = stroke
                        )
                    }
                    MaskShape.HEART, MaskShape.STAR -> {
                        val path = Path()
                        if (mask.shape == MaskShape.STAR) {
                            val outer = minOf(halfW, halfH)
                            val inner = outer * 0.42f
                            for (i in 0 until 10) {
                                val r = if (i % 2 == 0) outer else inner
                                val angle = Math.toRadians((i * 36.0) - 90.0)
                                val px = cx + (r * kotlin.math.cos(angle)).toFloat()
                                val py = cy + (r * kotlin.math.sin(angle)).toFloat()
                                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            path.close()
                        } else {
                            val r = minOf(halfW, halfH)
                            path.moveTo(cx, cy + r * 0.78f)
                            path.cubicTo(cx - r * 1.1f, cy + r * 0.1f, cx - r * 0.85f, cy - r * 0.85f, cx, cy - r * 0.25f)
                            path.cubicTo(cx + r * 0.85f, cy - r * 0.85f, cx + r * 1.1f, cy + r * 0.1f, cx, cy + r * 0.78f)
                            path.close()
                        }
                        drawPath(path = path, color = CyanLaser, style = stroke)
                    }
                    MaskShape.NONE -> Unit
                }
            }

            // Center drag crosshair handle
            drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = 14f, center = Offset(cx, cy))
            drawCircle(color = CyanLaser, radius = 14f, center = Offset(cx, cy), style = Stroke(width = 2.5f))
            drawLine(CyanLaser, Offset(cx - 7f, cy), Offset(cx + 7f, cy), strokeWidth = 2f)
            drawLine(CyanLaser, Offset(cx, cy - 7f), Offset(cx, cy + 7f), strokeWidth = 2f)
        }
    }
}

@Composable
private fun CropRuleOfThirdsOverlay(crop: ClipCropTransformConfig) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val left = (crop.cropLeft * size.width).coerceIn(0f, size.width * 0.45f)
        val right = (size.width * (1f - crop.cropRight)).coerceIn(left + 24f, size.width)
        val top = (crop.cropTop * size.height).coerceIn(0f, size.height * 0.45f)
        val bottom = (size.height * (1f - crop.cropBottom)).coerceIn(top + 24f, size.height)
        val w = right - left
        val h = bottom - top

        // Dimmed outside crop mask
        val dim = Color.Black.copy(alpha = 0.45f)
        if (top > 0f) drawRect(dim, Offset.Zero, Size(size.width, top))
        if (bottom < size.height) drawRect(dim, Offset(0f, bottom), Size(size.width, size.height - bottom))
        if (left > 0f) drawRect(dim, Offset(0f, top), Size(left, h))
        if (right < size.width) drawRect(dim, Offset(right, top), Size(size.width - right, h))

        // Rule-of-thirds grid lines
        val gridColor = Color.White.copy(alpha = 0.45f)
        drawLine(gridColor, Offset(left + w / 3f, top), Offset(left + w / 3f, bottom), strokeWidth = 1f)
        drawLine(gridColor, Offset(left + 2f * w / 3f, top), Offset(left + 2f * w / 3f, bottom), strokeWidth = 1f)
        drawLine(gridColor, Offset(left, top + h / 3f), Offset(right, top + h / 3f), strokeWidth = 1f)
        drawLine(gridColor, Offset(left, top + 2f * h / 3f), Offset(right, top + 2f * h / 3f), strokeWidth = 1f)

        // Crisp Cyan crop border
        drawRect(
            color = CyanLaser,
            topLeft = Offset(left, top),
            size = Size(w, h),
            style = Stroke(width = 2.5f)
        )
    }
}

@Composable
private fun EmptyStudioCanvas(
    isImportingMedia: Boolean,
    savedProjectsCount: Int,
    onPickMedia: () -> Unit,
    onCreateTitleSlate: () -> Unit,
    onOpenProjects: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorDarkBg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(EditorDarkSurface)
                .border(1.dp, EditorDarkBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(androidx.compose.ui.graphics.Color(0xFF010005))
                    .border(2.dp, CyanLaser, CircleShape)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isImportingMedia) {
                    CircularProgressIndicator(
                        color = CyanLaser,
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.create_edit_icon_mark),
                        contentDescription = stringResource(R.string.cd_create_edit_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
            }

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = EditorTextPrimary
            )

            Text(
                text = "Import videos or photos to start editing.",
                style = MaterialTheme.typography.bodyMedium,
                color = EditorTextSecondary
            )

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = onPickMedia,
                enabled = !isImportingMedia,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CapCutExportCyan,
                    contentColor = OnAccentInk
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("new_project_add_video_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = OnAccentInk,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "New Project (Add Video)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onCreateTitleSlate,
                enabled = !isImportingMedia,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = EditorDarkCard,
                    contentColor = EditorTextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("add_title_slate_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Title,
                    contentDescription = null,
                    tint = CyanLaser,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Create Title Card Clip",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (savedProjectsCount > 0) {
                OutlinedButton(
                    onClick = onOpenProjects,
                    enabled = !isImportingMedia,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = EditorDarkCard,
                        contentColor = EditorTextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("resume_saved_projects_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = EmeraldChroma,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Open Saved Projects",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun HudBadge(text: String, accent: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(StudioObsidian.copy(alpha = 0.68f))
            .border(0.5.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextPrimary.copy(alpha = 0.92f),
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun ChromaEyedropperCanvasOverlay(
    frameBitmap: Bitmap?,
    initialColorHex: Long,
    onConfirmColor: (Long) -> Unit,
    onCancel: () -> Unit
) {
    var normX by remember { mutableFloatStateOf(0.5f) }
    var normY by remember { mutableFloatStateOf(0.5f) }
    var sampledHex by remember(frameBitmap, initialColorHex) {
        mutableLongStateOf(
            if (frameBitmap != null) VideoFrameColorSampler.sampleAverageColor(frameBitmap, 0.5f, 0.5f)
            else initialColorHex
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.25f))
            .pointerInput(frameBitmap) {
                detectTapGestures { offset ->
                    val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                    normX = nx
                    normY = ny
                    if (frameBitmap != null) {
                        sampledHex = VideoFrameColorSampler.sampleAverageColor(frameBitmap, nx, ny)
                    }
                }
            }
            .pointerInput(frameBitmap) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val nx = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val ny = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                    normX = nx
                    normY = ny
                    if (frameBitmap != null) {
                        sampledHex = VideoFrameColorSampler.sampleAverageColor(frameBitmap, nx, ny)
                    }
                }
            }
            .testTag("chroma_eyedropper_canvas")
    ) {
        if (frameBitmap != null) {
            val imageBmp = remember(frameBitmap) { frameBitmap.asImageBitmap() }
            Image(
                bitmap = imageBmp,
                contentDescription = stringResource(R.string.cd_chroma_eyedropper),
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Crosshair + floating Magnifier Loupe showing sampled 5x5 average color
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = normX * size.width
            val cy = normY * size.height
            val loupeRadius = 34f
            val loupeY = if (cy > 96f) cy - 64f else cy + 64f

            // Precision crosshair
            drawLine(Color.White, Offset(cx - 18f, cy), Offset(cx + 18f, cy), strokeWidth = 2.5f)
            drawLine(Color.White, Offset(cx, cy - 18f), Offset(cx, cy + 18f), strokeWidth = 2.5f)
            drawCircle(Color.Black, radius = 6f, center = Offset(cx, cy), style = Stroke(width = 2.5f))

            // Color loupe swatch ring
            drawCircle(Color(sampledHex), radius = loupeRadius, center = Offset(cx, loupeY))
            drawCircle(Color.Black.copy(alpha = 0.85f), radius = loupeRadius + 3f, center = Offset(cx, loupeY), style = Stroke(width = 5f))
            drawCircle(Color.White, radius = loupeRadius, center = Offset(cx, loupeY), style = Stroke(width = 3f))
        }

        // Top prompt pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(StudioObsidian.copy(alpha = 0.88f))
                .border(1.dp, EmeraldChroma, RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(sampledHex))
                    .border(1.dp, Color.White, CircleShape)
            )
            Text(
                text = "Tap/drag green screen • ${ChromaKeyMath.formatHexRgb(sampledHex)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Bottom confirm / cancel action pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = StudioObsidian.copy(alpha = 0.88f),
                    contentColor = TextPrimary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(40.dp)
                    .testTag("chroma_eyedropper_cancel_button")
            ) {
                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.chroma_eyedropper_cancel), style = MaterialTheme.typography.labelMedium)
            }
            Button(
                onClick = { onConfirmColor(sampledHex) },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldChroma,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(40.dp)
                    .testTag("chroma_eyedropper_confirm_button")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.chroma_eyedropper_apply),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PrecisionSnapGuidesCanvas(
    snap: PrecisionSnapResult?,
    safeZone: SocialSafeZonePlatform
) {
    if (snap == null) return
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f) }
    val bounds = remember(safeZone) { TextOverlayEngine.safeZoneNdcBounds(safeZone) }

    Canvas(modifier = Modifier.fillMaxSize()) {
        // Center X & Y snap guides
        if (snap.snappedCenterX) {
            drawLine(
                color = CyanLaser,
                start = Offset(size.width * 0.5f, 0f),
                end = Offset(size.width * 0.5f, size.height),
                strokeWidth = 2.6f
            )
        }
        if (snap.snappedCenterY) {
            drawLine(
                color = CyanLaser,
                start = Offset(0f, size.height * 0.5f),
                end = Offset(size.width, size.height * 0.5f),
                strokeWidth = 2.6f
            )
        }

        // Rule-of-thirds snap guides
        snap.snappedThirdX?.let { tx ->
            val sx = ((tx + 1f) * 0.5f) * size.width
            drawLine(
                color = AmberSpeed,
                start = Offset(sx, 0f),
                end = Offset(sx, size.height),
                strokeWidth = 2.0f,
                pathEffect = dash
            )
        }
        snap.snappedThirdY?.let { ty ->
            val sy = ((1f - ty) * 0.5f) * size.height
            drawLine(
                color = AmberSpeed,
                start = Offset(0f, sy),
                end = Offset(size.width, sy),
                strokeWidth = 2.0f,
                pathEffect = dash
            )
        }

        // Safe-zone boundary snap guides
        if (bounds != null) {
            if (snap.snappedSafeLeft) {
                val sx = ((bounds.leftNdc + 1f) * 0.5f) * size.width
                drawLine(EmeraldChroma, Offset(sx, 0f), Offset(sx, size.height), 2.4f, pathEffect = dash)
            }
            if (snap.snappedSafeRight) {
                val sx = ((bounds.rightNdc + 1f) * 0.5f) * size.width
                drawLine(EmeraldChroma, Offset(sx, 0f), Offset(sx, size.height), 2.4f, pathEffect = dash)
            }
            if (snap.snappedSafeTop) {
                val sy = ((1f - bounds.topNdc) * 0.5f) * size.height
                drawLine(EmeraldChroma, Offset(0f, sy), Offset(size.width, sy), 2.4f, pathEffect = dash)
            }
            if (snap.snappedSafeBottom) {
                val sy = ((1f - bounds.bottomNdc) * 0.5f) * size.height
                drawLine(EmeraldChroma, Offset(0f, sy), Offset(size.width, sy), 2.4f, pathEffect = dash)
            }
        }
    }
}

fun formatTimecode(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSec = safe / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val tenths = (safe % 1000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)
}
