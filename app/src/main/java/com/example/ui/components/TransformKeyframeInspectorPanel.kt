package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.media.AudioVolumeEnvelope
import com.example.media.TransformKeyframeEngine
import com.example.model.ClipSegment
import com.example.model.StudioProject
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.TealTransition
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletEffect
import kotlin.math.roundToInt

@Composable
fun TransformKeyframeInspectorPanelContent(
    project: StudioProject,
    selectedClip: ClipSegment,
    playheadMs: Long,
    onSeekTo: (Long) -> Unit,
    onUpsertKeyframe: (Float, Float, Float, Float, Float, Boolean) -> Unit,
    onDeleteKeyframe: () -> Unit,
    onJumpKeyframe: (Boolean) -> Unit,
    onApplyPreset: (String) -> Unit,
    onSelectEasingGraph: (com.example.model.KeyframeEasingGraph) -> Unit = {}
) {
    val clipRange = AudioVolumeEnvelope.clipTimelineRangeMs(project, selectedClip.id)
    val clipStartMs = clipRange?.first ?: 0L
    val clipDurMs = selectedClip.editedDurationMs.coerceAtLeast(400L)
    val localTimeMs = (playheadMs - clipStartMs).coerceIn(0L, clipDurMs)

    val keyframes = selectedClip.transformKeyframes
    val activeCustomGraph = selectedClip.proUltraEffects.customGraph
        .takeIf { it != com.example.model.CustomBezierGraph() }
    val evaluated = TransformKeyframeEngine.evaluateTransform(
        keyframes = keyframes,
        timeMs = localTimeMs,
        easing = selectedClip.keyframeEasing,
        customGraph = activeCustomGraph
    )
    val activeKf = TransformKeyframeEngine.findNearestKeyframe(keyframes, localTimeMs)
    val hasPrev = TransformKeyframeEngine.findPreviousKeyframeTime(keyframes, localTimeMs) != null
    val hasNext = TransformKeyframeEngine.findNextKeyframeTime(keyframes, localTimeMs) != null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header summary + active keyframe status
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = Icons.Filled.Diamond,
                    contentDescription = null,
                    tint = AmberSpeed,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${selectedClip.displayName} • ${keyframes.size} KF",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
            }
            Text(
                text = "@ ${formatTimecode(localTimeMs)} / ${formatTimecode(clipDurMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = CyanAccentText
            )
        }

        // Interactive Motion Keyframe Track Canvas (scrub & see scale/opacity/rotation curves + diamond pins)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StudioObsidian)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .pointerInput(clipStartMs, clipDurMs) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onSeekTo(clipStartMs + (frac * clipDurMs).toLong())
                    }
                }
                .pointerInput(clipStartMs, clipDurMs) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onSeekTo(clipStartMs + (frac * clipDurMs).toLong())
                    }
                }
                .testTag("transform_keyframe_canvas")
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                if (w <= 4f || h <= 4f) return@Canvas

                // Midline guide (100% scale / 0° rotation)
                drawLine(
                    color = StudioBorder.copy(alpha = 0.6f),
                    start = Offset(0f, h * 0.5f),
                    end = Offset(w, h * 0.5f),
                    strokeWidth = 1.5f
                )

                // Scale curve (Amber), Opacity curve (Violet), and Rotation curve (Cyan)
                val steps = 40
                val scalePath = Path()
                val opacityPath = Path()
                val rotPath = Path()
                for (i in 0..steps) {
                    val frac = i.toFloat() / steps.toFloat()
                    val tMs = (frac * clipDurMs).toLong()
                    val ev = TransformKeyframeEngine.evaluateTransform(
                        keyframes = keyframes,
                        timeMs = tMs,
                        easing = selectedClip.keyframeEasing,
                        customGraph = activeCustomGraph
                    )
                    val x = w * frac
                    val scaleNorm = ((ev.scale - TransformKeyframeEngine.MIN_SCALE) /
                        (TransformKeyframeEngine.MAX_SCALE - TransformKeyframeEngine.MIN_SCALE)).coerceIn(0f, 1f)
                    val rotNorm = ((ev.rotationDegrees - TransformKeyframeEngine.MIN_ROTATION) /
                        (TransformKeyframeEngine.MAX_ROTATION - TransformKeyframeEngine.MIN_ROTATION)).coerceIn(0f, 1f)
                    val sy = h * (1f - scaleNorm * 0.82f) - 4f
                    val oy = h * (1f - ev.opacity.coerceIn(0f, 1f) * 0.82f) - 4f
                    val ry = h * (1f - rotNorm * 0.82f) - 4f
                    if (i == 0) {
                        scalePath.moveTo(x, sy)
                        opacityPath.moveTo(x, oy)
                        rotPath.moveTo(x, ry)
                    } else {
                        scalePath.lineTo(x, sy)
                        opacityPath.lineTo(x, oy)
                        rotPath.lineTo(x, ry)
                    }
                }
                drawPath(
                    path = opacityPath,
                    color = VioletEffect.copy(alpha = 0.78f),
                    style = Stroke(width = 2.2f)
                )
                drawPath(
                    path = rotPath,
                    color = CyanLaser.copy(alpha = 0.82f),
                    style = Stroke(width = 2.2f)
                )
                drawPath(
                    path = scalePath,
                    color = AmberSpeed,
                    style = Stroke(width = 2.8f)
                )

                // Playhead vertical cursor
                val playX = ((localTimeMs.toFloat() / clipDurMs.toFloat()).coerceIn(0f, 1f)) * w
                drawLine(
                    color = CyanLaser,
                    start = Offset(playX, 0f),
                    end = Offset(playX, h),
                    strokeWidth = 3f
                )

                // Diamond keyframe markers
                keyframes.forEach { kf ->
                    val cx = ((kf.timeMs.toFloat() / clipDurMs.toFloat()).coerceIn(0f, 1f)) * w
                    val cy = h * 0.5f
                    val isNear = activeKf?.id == kf.id
                    val r = if (isNear) 8f else 6f
                    val diamond = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx + r, cy)
                        lineTo(cx, cy + r)
                        lineTo(cx - r, cy)
                        close()
                    }
                    drawPath(diamond, color = if (isNear) CyanLaser else AmberSpeed)
                    drawPath(diamond, color = ElectricBlue, style = Stroke(width = 1.6f))
                }
            }

            // Legend pills
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Scale", style = MaterialTheme.typography.labelSmall, color = AmberSpeed)
                Text("Opacity", style = MaterialTheme.typography.labelSmall, color = VioletEffect)
                Text("Rotation", style = MaterialTheme.typography.labelSmall, color = CyanLaser)
            }
        }

        // Keyframe transport row (Prev / Add-Update / Delete / Next)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = { onJumpKeyframe(true) },
                enabled = hasPrev,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioElevated)
                    .testTag("transform_kf_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_prev_motion_kf),
                    tint = if (hasPrev) TextPrimary else TextMuted.copy(alpha = 0.4f)
                )
            }

            Button(
                onClick = {
                    onUpsertKeyframe(
                        evaluated.scale,
                        evaluated.positionX,
                        evaluated.positionY,
                        evaluated.opacity,
                        evaluated.rotationDegrees,
                        false
                    )
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (activeKf != null) AmberSpeed else ElectricBlue,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("transform_kf_upsert_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (activeKf != null) stringResource(R.string.kf_update_keyframe)
                    else stringResource(R.string.kf_add_keyframe),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = onDeleteKeyframe,
                enabled = activeKf != null,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("transform_kf_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.kf_delete_keyframe),
                    tint = if (activeKf != null) RoseTrim else TextMuted.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = { onJumpKeyframe(false) },
                enabled = hasNext,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioElevated)
                    .testTag("transform_kf_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.cd_next_motion_kf),
                    tint = if (hasNext) TextPrimary else TextMuted.copy(alpha = 0.4f)
                )
            }
        }

        // One-tap Motion Animation Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val presets = listOf(
                "zoom_in" to stringResource(R.string.motion_preset_zoom_in),
                "ken_burns" to stringResource(R.string.motion_preset_ken_burns),
                "fade_reveal" to stringResource(R.string.motion_preset_fade_reveal),
                "pop_in" to stringResource(R.string.motion_preset_pop_in),
                "spin_reveal" to "Spin Reveal",
                "reset" to stringResource(R.string.kf_preset_clear)
            )
            presets.forEach { (id, label) ->
                FilterChip(
                    selected = false,
                    onClick = { onApplyPreset(id) },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = StudioElevated,
                        labelColor = if (id == "reset") RoseTrim else TextPrimary
                    ),
                    modifier = Modifier.testTag("motion_preset_$id")
                )
            }
        }

        // Sliders: Scale, Opacity, Rotation, Position X, Position Y
        TransformSliderRow(
            label = "Scale",
            valueText = "${(evaluated.scale * 100).roundToInt()}%",
            value = evaluated.scale,
            range = TransformKeyframeEngine.MIN_SCALE..TransformKeyframeEngine.MAX_SCALE,
            accent = AmberSpeed,
            tag = "transform_scale_slider",
            onValueChange = { newScale ->
                onUpsertKeyframe(
                    newScale,
                    evaluated.positionX,
                    evaluated.positionY,
                    evaluated.opacity,
                    evaluated.rotationDegrees,
                    true
                )
            }
        )

        TransformSliderRow(
            label = "Opacity",
            valueText = "${(evaluated.opacity * 100).roundToInt()}%",
            value = evaluated.opacity,
            range = 0f..1f,
            accent = VioletEffect,
            tag = "transform_opacity_slider",
            onValueChange = { newOpacity ->
                onUpsertKeyframe(
                    evaluated.scale,
                    evaluated.positionX,
                    evaluated.positionY,
                    newOpacity,
                    evaluated.rotationDegrees,
                    true
                )
            }
        )

        TransformSliderRow(
            label = "Rotation",
            valueText = "${evaluated.rotationDegrees.roundToInt()}°",
            value = evaluated.rotationDegrees,
            range = TransformKeyframeEngine.MIN_ROTATION..TransformKeyframeEngine.MAX_ROTATION,
            accent = CyanLaser,
            tag = "transform_rotation_slider",
            onValueChange = { newRotation ->
                onUpsertKeyframe(
                    evaluated.scale,
                    evaluated.positionX,
                    evaluated.positionY,
                    evaluated.opacity,
                    newRotation,
                    true
                )
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                TransformSliderRow(
                    label = "Pos X",
                    valueText = "${(evaluated.positionX * 100).roundToInt()}%",
                    value = evaluated.positionX,
                    range = -1f..1f,
                    accent = TealTransition,
                    tag = "transform_pos_x_slider",
                    onValueChange = { newX ->
                        onUpsertKeyframe(
                            evaluated.scale,
                            newX,
                            evaluated.positionY,
                            evaluated.opacity,
                            evaluated.rotationDegrees,
                            true
                        )
                    }
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                TransformSliderRow(
                    label = "Pos Y",
                    valueText = "${(evaluated.positionY * 100).roundToInt()}%",
                    value = evaluated.positionY,
                    range = -1f..1f,
                    accent = ElectricBlue,
                    tag = "transform_pos_y_slider",
                    onValueChange = { newY ->
                        onUpsertKeyframe(
                            evaluated.scale,
                            evaluated.positionX,
                            newY,
                            evaluated.opacity,
                            evaluated.rotationDegrees,
                            true
                        )
                    }
                )
            }
        }

        // Keyframe Graphs (Easing Curve Picker + Visual Graph + Velocity Motion Blur badge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Easing Graph", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                if (keyframes.size >= 2) {
                    Text(
                        text = "GPU Motion Blur ON",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberSpeed,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AmberSpeed.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(selectedClip.keyframeEasing.displayName, style = MaterialTheme.typography.labelSmall, color = CyanAccentText)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            com.example.model.KeyframeEasingGraph.entries.forEach { graph ->
                FilterChip(
                    selected = selectedClip.keyframeEasing == graph,
                    onClick = { onSelectEasingGraph(graph) },
                    label = { Text(graph.displayName, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("kf_graph_${graph.id}")
                )
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StudioCard)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val w = size.width
            val h = size.height
            // Subtle grid guidelines
            drawLine(StudioBorder.copy(alpha = 0.4f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 1f)
            drawLine(StudioBorder.copy(alpha = 0.4f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), strokeWidth = 1f)
            val path = Path()
            val fillPath = Path()
            val steps = 36
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val eased = selectedClip.keyframeEasing.apply(t).coerceIn(-0.15f, 1.15f)
                val x = t * w
                val y = h * (1f - ((eased + 0.15f) / 1.30f))
                if (i == 0) {
                    path.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    path.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, h)
            fillPath.close()
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(listOf(CyanLaser.copy(alpha = 0.25f), Color.Transparent))
            )
            drawPath(path, color = CyanLaser, style = Stroke(width = 3.2f))
            // Start & End anchor nodes
            val yStart = h * (1f - ((selectedClip.keyframeEasing.apply(0f) + 0.15f) / 1.30f))
            val yEnd = h * (1f - ((selectedClip.keyframeEasing.apply(1f) + 0.15f) / 1.30f))
            drawCircle(color = AmberSpeed, radius = 4.5f, center = Offset(0f, yStart))
            drawCircle(color = CyanLaser, radius = 4.5f, center = Offset(w, yEnd))
        }
    }
}

@Composable
private fun TransformSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    tag: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = StudioCard
            ),
            modifier = Modifier
                .height(28.dp)
                .testTag(tag)
        )
    }
}
