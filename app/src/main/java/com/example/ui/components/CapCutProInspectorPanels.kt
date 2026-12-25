package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioIsolationMode
import com.example.model.BgRemovalConfig
import com.example.model.BgRemovalMode
import com.example.model.CameraTrackingConfig
import com.example.model.CameraTrackingTarget
import com.example.model.ClipAnimationCategory
import com.example.model.ClipAnimationConfig
import com.example.model.ClipAnimationPreset
import com.example.model.ClipSegment
import com.example.model.ClipStyleConfig
import com.example.model.ClipStylePreset
import com.example.model.ClipVoiceFxConfig
import com.example.model.DrawBrushStyle
import com.example.model.MotionBlurConfig
import com.example.model.MotionBlurDirection
import com.example.model.RelightConfig
import com.example.model.RelightPreset
import com.example.model.RetouchConfig
import com.example.model.SpeedCurveConfig
import com.example.model.SpeedCurvePreset
import com.example.model.VoiceEffectPreset
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletEffect
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SpeedProInspectorPanel(
    clip: ClipSegment?,
    onNormalSpeedChange: (Float) -> Unit,
    onSpeedCurveChange: (SpeedCurveConfig) -> Unit,
    onOpticalFlowChange: (com.example.model.OpticalFlowConfig) -> Unit = {}
) {
    if (clip == null) {
        Text("Select a clip to adjust Normal or Curve speed.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
        return
    }
    var showCurveTab by remember { mutableStateOf(clip.speedCurve.isActive) }
    var draggedNodeIndex by remember { mutableStateOf(-1) }
    val normalPresets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 310.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showCurveTab,
                    onClick = { showCurveTab = false },
                    label = { Text("Normal Speed") },
                    modifier = Modifier.testTag("speed_tab_normal")
                )
                FilterChip(
                    selected = showCurveTab,
                    onClick = { showCurveTab = true },
                    label = { Text("Curve Speed") },
                    modifier = Modifier.testTag("speed_tab_curve")
                )
            }
            if (showCurveTab) {
                val avgSpd = clip.speedCurve.effectiveAverageSpeed()
                Text(
                    text = String.format(Locale.US, "Avg %.2fx", avgSpd),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AmberSpeed
                )
            }
        }

        if (!showCurveTab) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Speed", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Text(
                    text = String.format(Locale.US, "%.2fx", clip.speed),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = AmberSpeed
                )
            }
            Slider(
                value = clip.speed,
                onValueChange = { spd ->
                    if (clip.speedCurve.isActive) onSpeedCurveChange(SpeedCurveConfig())
                    onNormalSpeedChange((spd * 20f).roundToInt() / 20f)
                },
                valueRange = 0.25f..4.0f,
                colors = SliderDefaults.colors(thumbColor = AmberSpeed, activeTrackColor = AmberSpeed, inactiveTrackColor = StudioElevated),
                modifier = Modifier.testTag("speed_normal_slider")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                normalPresets.forEach { spd ->
                    val sel = !clip.speedCurve.isActive && kotlin.math.abs(clip.speed - spd) < 0.04f
                    FilterChip(
                        selected = sel,
                        onClick = {
                            if (clip.speedCurve.isActive) onSpeedCurveChange(SpeedCurveConfig())
                            onNormalSpeedChange(spd)
                        },
                        label = { Text("${spd}x") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberSpeed,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        } else {
            // Visual Curve Speed Preset Cards with Mini Motion Curve Sparklines
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpeedCurvePreset.entries.forEach { preset ->
                    val sel = clip.speedCurve.preset == preset
                    val previewCfg = remember(preset) { SpeedCurveConfig(preset = preset, points = preset.points) }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .width(74.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) AmberSpeed.copy(alpha = 0.20f) else StudioCard)
                            .border(
                                width = if (sel) 1.5.dp else 1.dp,
                                color = if (sel) AmberSpeed else StudioBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                onSpeedCurveChange(SpeedCurveConfig(preset = preset, points = preset.points))
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                            .testTag("speed_curve_${preset.id}")
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0E131D))
                                .padding(horizontal = 4.dp, vertical = 3.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            val y1x = h * (1f - ((1.0f - 0.25f) / 3.75f))
                            drawLine(
                                color = Color.White.copy(alpha = 0.18f),
                                start = Offset(0f, y1x),
                                end = Offset(w, y1x),
                                strokeWidth = 1f
                            )
                            val sparkPath = Path()
                            val steps = 20
                            for (i in 0..steps) {
                                val frac = i / steps.toFloat()
                                val spd = previewCfg.evaluateAt(frac)
                                val y = h * (1f - ((spd - 0.25f) / 3.75f).coerceIn(0f, 1f))
                                val x = w * frac
                                if (i == 0) sparkPath.moveTo(x, y) else sparkPath.lineTo(x, y)
                            }
                            drawPath(
                                path = sparkPath,
                                color = if (sel) AmberSpeed else CyanLaser,
                                style = Stroke(width = 2.2f)
                            )
                        }
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            color = if (sel) AmberSpeed else TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Direct Touch-Draggable Smooth Catmull-Rom Speed Curve Canvas
            val curve = clip.speedCurve
            val latestCurve by androidx.compose.runtime.rememberUpdatedState(curve)
            val latestOnChange by androidx.compose.runtime.rememberUpdatedState(onSpeedCurveChange)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0E131D))
                    .border(1.dp, if (draggedNodeIndex >= 0) AmberSpeed else StudioBorder, RoundedCornerShape(12.dp))
                    .testTag("speed_curve_interactive_canvas")
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .padding(start = 26.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val pts = latestCurve.points.ifEmpty { listOf(1f, 1f, 1f, 1f, 1f) }
                                    val count = pts.size.coerceAtLeast(2)
                                    val nearest = (0 until count).minByOrNull { idx ->
                                        val cx = (idx / (count - 1).toFloat()) * w
                                        kotlin.math.abs(offset.x - cx)
                                    } ?: 0
                                    draggedNodeIndex = nearest
                                },
                                onDragEnd = { draggedNodeIndex = -1 },
                                onDragCancel = { draggedNodeIndex = -1 },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val idx = draggedNodeIndex
                                    if (idx >= 0) {
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val normY = (1f - (change.position.y / h)).coerceIn(0f, 1f)
                                        val rawSpd = 0.25f + normY * 3.75f
                                        val snappedSpd = ((rawSpd * 20f).roundToInt() / 20f).coerceIn(0.25f, 4.0f)
                                        val updated = latestCurve.points.toMutableList()
                                        while (updated.size < 5) updated.add(1.0f)
                                        if (idx in updated.indices) {
                                            updated[idx] = snappedSpd
                                            latestOnChange(SpeedCurveConfig(preset = SpeedCurvePreset.CUSTOM, points = updated))
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    // Horizontal speed reference gridlines (4x, 2x, 1x, 0.5x)
                    listOf(0.5f, 1.0f, 2.0f, 4.0f).forEach { refSpd ->
                        val ry = h * (1f - ((refSpd - 0.25f) / 3.75f).coerceIn(0f, 1f))
                        drawLine(
                            color = if (refSpd == 1.0f) CyanLaser.copy(alpha = 0.40f) else Color.White.copy(alpha = 0.10f),
                            start = Offset(0f, ry),
                            end = Offset(w, ry),
                            strokeWidth = if (refSpd == 1.0f) 1.8f else 1f
                        )
                    }
                    // Vertical node guides
                    val nodeCount = curve.points.size.coerceAtLeast(2)
                    for (i in 0 until nodeCount) {
                        val gx = (i / (nodeCount - 1).toFloat()) * w
                        drawLine(
                            color = Color.White.copy(alpha = 0.08f),
                            start = Offset(gx, 0f),
                            end = Offset(gx, h),
                            strokeWidth = 1f
                        )
                    }
                    // Smooth Catmull-Rom curve + gradient fill
                    val strokePath = Path()
                    val fillPath = Path()
                    val steps = 48
                    for (i in 0..steps) {
                        val frac = i / steps.toFloat()
                        val spd = curve.evaluateAt(frac)
                        val y = h * (1f - ((spd - 0.25f) / 3.75f).coerceIn(0f, 1f))
                        val x = w * frac
                        if (i == 0) {
                            strokePath.moveTo(x, y)
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                        } else {
                            strokePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo(w, h)
                    fillPath.close()
                    drawPath(
                        path = fillPath,
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(AmberSpeed.copy(alpha = 0.32f), AmberSpeed.copy(alpha = 0.02f))
                        )
                    )
                    drawPath(strokePath, color = AmberSpeed, style = Stroke(width = 3.6f))
                    // Draggable control nodes
                    curve.points.forEachIndexed { idx, p ->
                        val cx = (idx / (curve.points.size - 1).coerceAtLeast(1).toFloat()) * w
                        val cy = h * (1f - ((p - 0.25f) / 3.75f).coerceIn(0f, 1f))
                        val isActive = idx == draggedNodeIndex
                        if (isActive) {
                            drawCircle(color = AmberSpeed.copy(alpha = 0.30f), radius = 15f, center = Offset(cx, cy))
                        }
                        drawCircle(color = Color.White, radius = if (isActive) 9f else 7f, center = Offset(cx, cy))
                        drawCircle(color = if (isActive) CyanLaser else AmberSpeed, radius = if (isActive) 5.5f else 4.5f, center = Offset(cx, cy))
                    }
                }
                // Left Y-axis speed labels
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 4.dp, top = 6.dp, bottom = 6.dp)
                        .height(100.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("4x", fontSize = 8.sp, color = TextMuted)
                    Text("2x", fontSize = 8.sp, color = TextMuted)
                    Text("1x", fontSize = 8.sp, color = CyanLaser)
                    Text(".3x", fontSize = 8.sp, color = TextMuted)
                }
                // Dragging tooltip pill
                val hintText = if (draggedNodeIndex in curve.points.indices) {
                    val labels = listOf("Start", "Ramp 1", "Mid", "Ramp 2", "End")
                    val lbl = labels.getOrElse(draggedNodeIndex) { "Node" }
                    String.format(Locale.US, "%s: %.2fx", lbl, curve.points[draggedNodeIndex])
                } else {
                    "Drag points up/down to sculpt ramp"
                }
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = if (draggedNodeIndex >= 0) CyanLaser else TextMuted,
                    fontWeight = if (draggedNodeIndex >= 0) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Fine-tune 5 ramp points (Start, Ramp 1, Mid, Ramp 2, End)
            val labels = listOf("Start", "Ramp 1", "Mid", "Ramp 2", "End")
            curve.points.take(5).forEachIndexed { idx, value ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(labels[idx], style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(46.dp))
                    Slider(
                        value = value,
                        onValueChange = { nv ->
                            val updated = curve.points.toMutableList()
                            while (updated.size < 5) updated.add(1.0f)
                            updated[idx] = (nv * 20f).roundToInt() / 20f
                            onSpeedCurveChange(SpeedCurveConfig(preset = SpeedCurvePreset.CUSTOM, points = updated))
                        },
                        valueRange = 0.25f..4.0f,
                        colors = SliderDefaults.colors(thumbColor = AmberSpeed, activeTrackColor = AmberSpeed, inactiveTrackColor = StudioElevated),
                        modifier = Modifier.weight(1f).height(26.dp)
                    )
                    Text(String.format(Locale.US, "%.1fx", value), style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.width(34.dp))
                }
            }
        }
        OpticalFlowSlowMoCard(
            config = clip.opticalFlow,
            onChange = onOpticalFlowChange
        )
    }
}

@Composable
fun ClipAnimationInspectorPanel(
    config: ClipAnimationConfig,
    sampleBitmap: android.graphics.Bitmap? = null,
    onUpdate: (ClipAnimationConfig) -> Unit
) {
    var category by remember { mutableStateOf(config.preset.category) }
    val filtered = remember(category) {
        listOf(ClipAnimationPreset.NONE) + ClipAnimationPreset.entries.filter { it != ClipAnimationPreset.NONE && it.category == category }
    }
    val previewPhase = rememberPreviewLoopPhase(durationMs = 2000)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ClipAnimationCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.label) },
                    modifier = Modifier.testTag("anim_cat_${cat.name.lowercase()}")
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filtered.forEach { preset ->
                val sel = config.preset == preset
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(84.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) ElectricBlue.copy(alpha = 0.24f) else StudioCard)
                        .border(if (sel) 1.5.dp else 1.dp, if (sel) CyanLaser else StudioBorder, RoundedCornerShape(10.dp))
                        .clickable { onUpdate(config.copy(preset = preset)) }
                        .padding(5.dp)
                        .testTag("clip_anim_${preset.id}")
                ) {
                    ClipAnimationVisualPreview(
                        preset = preset,
                        sampleBitmap = sampleBitmap,
                        phase = previewPhase,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = preset.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = if (sel) CyanLaser else TextPrimary,
                        maxLines = 1
                    )
                }
            }
        }
        if (config.isActive) {
            ProSliderRow(
                label = "Animation Duration",
                valueText = String.format(Locale.US, "%.1fs", config.durationMs / 1000f),
                value = config.durationMs.toFloat(),
                range = 250f..3000f,
                onValueChange = { onUpdate(config.copy(durationMs = it.toLong())) }
            )
        }
    }
}

@Composable
fun ClipStyleInspectorPanel(
    config: ClipStyleConfig,
    sampleBitmap: android.graphics.Bitmap? = null,
    onUpdate: (ClipStyleConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ClipStylePreset.entries.forEach { preset ->
                val sel = config.preset == preset
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(86.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) VioletEffect.copy(alpha = 0.26f) else StudioCard)
                        .border(if (sel) 1.5.dp else 1.dp, if (sel) CyanLaser else StudioBorder, RoundedCornerShape(10.dp))
                        .clickable { onUpdate(config.copy(preset = preset)) }
                        .padding(5.dp)
                        .testTag("clip_style_${preset.id}")
                ) {
                    ClipStyleVisualPreview(
                        preset = preset,
                        sampleBitmap = sampleBitmap,
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = preset.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = if (sel) CyanLaser else TextPrimary,
                        maxLines = 1
                    )
                }
            }
        }
        if (config.isActive) {
            ProSliderRow(
                label = "Style Intensity",
                valueText = "${(config.intensity * 100).roundToInt()}%",
                value = config.intensity,
                range = 0f..1f,
                onValueChange = { onUpdate(config.copy(intensity = it)) }
            )
        }
    }
}

@Composable
fun RemoveBgUnifiedPanel(
    config: BgRemovalConfig,
    onUpdate: (BgRemovalConfig) -> Unit,
    onOpenChromaKey: () -> Unit,
    onAddBehindSubjectText: () -> Unit = {}
) {
    val chromaSwatches = listOf(
        0xFF00FF00L to "Green",
        0xFF0055FFL to "Blue",
        0xFF00E5FFL to "Cyan",
        0xFFFF00C8L to "Magenta",
        0xFF090D16L to "Dark"
    )
    val auraSwatches = listOf(
        0xFF00E5FFL to "Cyan",
        0xFFFF0055L to "Neon Red",
        0xFFFACC15L to "Gold",
        0xFFA855F7L to "Violet",
        0xFFFFFFFFL to "Pure White"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 305.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Master "Auto Remove BG" toggle on any selected video/image layer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioCard)
                .border(1.dp, if (config.isActive) EmeraldChroma else StudioBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Auto Remove BG", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(
                    text = if (config.isActive) "${config.mode.label} Active" else "AI Cutout • Chroma Key • Luma Key",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Switch(
                checked = config.isActive,
                onCheckedChange = { enabled ->
                    onUpdate(
                        config.copy(
                            mode = if (enabled) {
                                if (config.mode == BgRemovalMode.NONE) BgRemovalMode.AUTO_REMOVAL else config.mode
                            } else {
                                BgRemovalMode.NONE
                            }
                        )
                    )
                },
                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldChroma),
                modifier = Modifier.testTag("removebg_master_toggle")
            )
        }

        // Mode Chips: AI Auto Cutout | Pro Chroma Key | Luma Key | Custom Focus | Eyedropper
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BgRemovalMode.entries.forEach { mode ->
                FilterChip(
                    selected = config.mode == mode,
                    onClick = { onUpdate(config.copy(mode = mode)) },
                    label = { Text(mode.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldChroma,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("removebg_mode_${mode.id}")
                )
            }
            FilterChip(
                selected = false,
                onClick = onOpenChromaKey,
                label = { Text("Eyedropper", fontSize = 11.sp) },
                modifier = Modifier.testTag("removebg_open_chroma")
            )
        }

        if (config.isActive) {
            when (config.mode) {
                BgRemovalMode.PRO_CHROMA_KEY -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        chromaSwatches.forEach { (hex, label) ->
                            val sel = config.chromaColorHex == hex
                            FilterChip(
                                selected = sel,
                                onClick = { onUpdate(config.copy(chromaColorHex = hex)) },
                                label = { Text(label, fontSize = 11.sp) },
                                modifier = Modifier.testTag("removebg_chroma_${label.lowercase()}")
                            )
                        }
                    }
                    ProSliderRow(
                        label = "Spill Suppression",
                        valueText = "${(config.spillSuppression * 100).roundToInt()}%",
                        value = config.spillSuppression,
                        range = 0f..1f,
                        onValueChange = { onUpdate(config.copy(spillSuppression = it)) }
                    )
                }
                BgRemovalMode.LUMA_KEY -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (config.lumaInvert) "Key Bright Highlights" else "Key Dark Shadows",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Switch(
                            checked = config.lumaInvert,
                            onCheckedChange = { onUpdate(config.copy(lumaInvert = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = ElectricBlue)
                        )
                    }
                }
                BgRemovalMode.CUSTOM_REMOVAL -> {
                    ProSliderRow(
                        label = "Subject Radius",
                        valueText = "${(config.customRadius * 100).roundToInt()}%",
                        value = config.customRadius,
                        range = 0.12f..0.75f,
                        onValueChange = { onUpdate(config.copy(customRadius = it)) }
                    )
                    ProSliderRow(
                        label = "Focus X",
                        valueText = "${(config.customCenterX * 100).roundToInt()}",
                        value = config.customCenterX,
                        range = -0.8f..0.8f,
                        onValueChange = { onUpdate(config.copy(customCenterX = it)) }
                    )
                    ProSliderRow(
                        label = "Focus Y",
                        valueText = "${(config.customCenterY * 100).roundToInt()}",
                        value = config.customCenterY,
                        range = -0.8f..0.8f,
                        onValueChange = { onUpdate(config.copy(customCenterY = it)) }
                    )
                }
                else -> Unit
            }

            // Refine Edge Sliders: Threshold, Edge Smoothness, Feather, Matte Choke
            Text("Refine Edge", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = CyanLaser)
            ProSliderRow(
                label = "Threshold",
                valueText = "${(config.sensitivity * 100).roundToInt()}%",
                value = config.sensitivity,
                range = 0.05f..0.95f,
                onValueChange = { onUpdate(config.copy(sensitivity = it)) }
            )
            ProSliderRow(
                label = "Edge Smoothness",
                valueText = "${(config.edgeSmoothness * 100).roundToInt()}%",
                value = config.edgeSmoothness,
                range = 0.01f..1.0f,
                onValueChange = { onUpdate(config.copy(edgeSmoothness = it)) }
            )
            ProSliderRow(
                label = "Feather",
                valueText = "${(config.feather * 100).roundToInt()}%",
                value = config.feather,
                range = 0.0f..0.40f,
                onValueChange = { onUpdate(config.copy(feather = it)) }
            )
            ProSliderRow(
                label = "Matte Choke",
                valueText = String.format(Locale.US, "%+.0f%%", config.matteChoke * 100f),
                value = config.matteChoke,
                range = -1.0f..1.0f,
                onValueChange = { onUpdate(config.copy(matteChoke = it)) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Blur BG", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Switch(
                        checked = config.blurBackdrop,
                        onCheckedChange = { onUpdate(config.copy(blurBackdrop = it)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = ElectricBlue)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Invert Mask", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Switch(
                        checked = config.invertSelection,
                        onCheckedChange = { onUpdate(config.copy(invertSelection = it)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = ElectricBlue),
                        modifier = Modifier.testTag("removebg_invert_mask")
                    )
                }
            }

            // Z-depth toggle: Place 3D/AE Text BEHIND the cutout subject and in front of the background
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioCard)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Text Behind Subject (Z-Depth)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Places Behind-Subject 3D text between BG & cutout", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = TextSecondary)
                }
                Switch(
                    checked = config.placeTextBehindSubject,
                    onCheckedChange = { onUpdate(config.copy(placeTextBehindSubject = it)) },
                    colors = SwitchDefaults.colors(checkedTrackColor = VioletEffect),
                    modifier = Modifier.testTag("removebg_zdepth_behind_text")
                )
            }

            Button(
                onClick = onAddBehindSubjectText,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("removebg_add_behind_title_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = VioletEffect)
            ) {
                Text("1-Tap Add 3D Title Behind Person", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Text("Subject Saber Aura & Color-Pop", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = CyanLaser)
            ProSliderRow(
                label = "Saber Aura Width",
                valueText = "${(config.subjectOutlineWidth * 100).roundToInt()}%",
                value = config.subjectOutlineWidth,
                range = 0.0f..1.0f,
                onValueChange = { onUpdate(config.copy(subjectOutlineWidth = it)) }
            )
            if (config.subjectOutlineWidth > 0.02f) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    auraSwatches.forEach { (hex, label) ->
                        val selected = config.subjectOutlineColorHex == hex
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else StudioBorder, CircleShape)
                                .clickable { onUpdate(config.copy(subjectOutlineColorHex = hex)) }
                                .testTag("removebg_aura_color_${label.lowercase().replace(" ", "_")}")
                        )
                    }
                    FilterChip(
                        selected = config.subjectOutlinePulse,
                        onClick = { onUpdate(config.copy(subjectOutlinePulse = !config.subjectOutlinePulse)) },
                        label = { Text("Pulse", fontSize = 11.sp) },
                        modifier = Modifier.testTag("removebg_aura_pulse_chip")
                    )
                }
            }
            ProSliderRow(
                label = "Color-Pop (BG B&W)",
                valueText = "${(config.bgDesaturate * 100).roundToInt()}%",
                value = config.bgDesaturate,
                range = 0.0f..1.0f,
                onValueChange = { onUpdate(config.copy(bgDesaturate = it)) }
            )
            ProSliderRow(
                label = "Studio Spotlight Dim",
                valueText = "${(config.bgDim * 100).roundToInt()}%",
                value = config.bgDim,
                range = 0.0f..0.95f,
                onValueChange = { onUpdate(config.copy(bgDim = it)) }
            )
        }
    }
}

@Composable
fun RetouchInspectorPanel(
    config: RetouchConfig,
    onUpdate: (RetouchConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            OutlinedButton(
                onClick = { onUpdate(RetouchConfig()) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset", style = MaterialTheme.typography.labelSmall)
            }
        }
        ProSliderRow("Skin Smooth", "${(config.skinSmooth * 100).roundToInt()}%", config.skinSmooth, 0f..1f) {
            onUpdate(config.copy(skinSmooth = it))
        }
        ProSliderRow("Brighten", "${(config.brighten * 100).roundToInt()}%", config.brighten, 0f..1f) {
            onUpdate(config.copy(brighten = it))
        }
        ProSliderRow("Face Glow", "${(config.faceGlow * 100).roundToInt()}%", config.faceGlow, 0f..1f) {
            onUpdate(config.copy(faceGlow = it))
        }
        ProSliderRow("Eye Clarity", "${(config.eyeClarity * 100).roundToInt()}%", config.eyeClarity, 0f..1f) {
            onUpdate(config.copy(eyeClarity = it))
        }
        ProSliderRow("Contour", "${(config.contour * 100).roundToInt()}%", config.contour, 0f..1f) {
            onUpdate(config.copy(contour = it))
        }
    }
}

@Composable
fun VoiceFxAndIsolationPanel(
    config: ClipVoiceFxConfig,
    onUpdate: (ClipVoiceFxConfig) -> Unit,
    onToggleAudioOnlyReverse: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Audio Isolation", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AudioIsolationMode.entries.forEach { mode ->
                FilterChip(
                    selected = config.isolationMode == mode,
                    onClick = { onUpdate(config.copy(isolationMode = mode)) },
                    label = { Text(mode.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("audio_iso_${mode.id}")
                )
            }
        }
        Text("Voice Effects", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VoiceEffectPreset.entries.forEach { preset ->
                FilterChip(
                    selected = config.voiceEffect == preset,
                    onClick = { onUpdate(config.copy(voiceEffect = preset)) },
                    label = { Text(preset.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VioletEffect,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("voice_fx_${preset.id}")
                )
            }
        }
        val effectivePitch = config.effectivePitchFactor()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pitch Control",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = String.format(
                    Locale.US,
                    "%+.1f st (%.2fx)",
                    config.pitchSemitones,
                    effectivePitch
                ),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (kotlin.math.abs(config.pitchSemitones) > 0.05f) CyanLaser else TextSecondary
            )
        }
        Slider(
            value = config.pitchSemitones.coerceIn(-12f, 12f),
            onValueChange = { raw ->
                val snapped = ((raw * 2f).roundToInt() / 2f).coerceIn(-12f, 12f)
                onUpdate(config.copy(pitchSemitones = snapped))
            },
            valueRange = -12f..12f,
            colors = SliderDefaults.colors(
                thumbColor = CyanLaser,
                activeTrackColor = CyanLaser,
                inactiveTrackColor = StudioElevated
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .testTag("voice_fx_pitch_slider")
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(-5f to "-5 st Deep", -2f to "-2 st Warm", 0f to "0 st Natural", 2f to "+2 st Crisp", 5f to "+5 st High").forEach { (st, label) ->
                val active = kotlin.math.abs(config.pitchSemitones - st) < 0.2f
                FilterChip(
                    selected = active,
                    onClick = { onUpdate(config.copy(pitchSemitones = st)) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanLaser.copy(alpha = 0.22f),
                        selectedLabelColor = CyanLaser,
                        containerColor = StudioElevated,
                        labelColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("voice_fx_pitch_chip_${st.roundToInt()}")
                )
            }
        }
        if (config.voiceEffect != VoiceEffectPreset.ORIGINAL) {
            ProSliderRow(
                label = "Effect Intensity",
                valueText = "${(config.effectIntensity * 100).roundToInt()}%",
                value = config.effectIntensity,
                range = 0.1f..1f,
                onValueChange = { onUpdate(config.copy(effectIntensity = it)) }
            )
        }
        ProSliderRow(
            label = "Formant Shift",
            valueText = String.format(Locale.US, "%+.0f%%", config.formantShift * 100f),
            value = config.formantShift,
            range = -1f..1f,
            onValueChange = { onUpdate(config.copy(formantShift = it)) }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioCard)
                .border(1.dp, if (config.audioReversed) CyanLaser else StudioBorder, RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleAudioOnlyReverse)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("voice_fx_reverse_audio_only"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Reverse Audio Only",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (config.audioReversed) CyanLaser else TextPrimary
                )
                Text(
                    text = if (config.audioReversed) "Reversed audio active (video stays forward)" else "Play clip audio backward without reversing video",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Switch(
                checked = config.audioReversed,
                onCheckedChange = { onToggleAudioOnlyReverse() },
                colors = SwitchDefaults.colors(checkedTrackColor = CyanLaser)
            )
        }
    }
}

@Composable
fun MotionBlurInspectorPanel(
    config: MotionBlurConfig,
    onUpdate: (MotionBlurConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Enable Motion Blur", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
            Switch(
                checked = config.enabled,
                onCheckedChange = { onUpdate(config.copy(enabled = it)) },
                colors = SwitchDefaults.colors(checkedTrackColor = ElectricBlue),
                modifier = Modifier.testTag("motion_blur_toggle")
            )
        }
        if (config.enabled) {
            ProSliderRow("Blur", "${(config.blurAmount * 100).roundToInt()}%", config.blurAmount, 0f..1f) {
                onUpdate(config.copy(blurAmount = it))
            }
            ProSliderRow("Blend", "${(config.blend * 100).roundToInt()}%", config.blend, 0.1f..1f) {
                onUpdate(config.copy(blend = it))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                MotionBlurDirection.entries.forEach { dir ->
                    FilterChip(
                        selected = config.direction == dir,
                        onClick = { onUpdate(config.copy(direction = dir)) },
                        label = { Text(dir.label) }
                    )
                }
                FilterChip(
                    selected = config.highQualityPasses,
                    onClick = { onUpdate(config.copy(highQualityPasses = !config.highQualityPasses)) },
                    label = { Text(if (config.highQualityPasses) "4x Passes" else "2x Passes") }
                )
            }
        }
    }
}

@Composable
fun CameraTrackingInspectorPanel(
    config: CameraTrackingConfig,
    onUpdate: (CameraTrackingConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CameraTrackingTarget.entries.forEach { target ->
                FilterChip(
                    selected = config.target == target,
                    onClick = { onUpdate(config.copy(target = target)) },
                    label = { Text(target.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("cam_track_${target.id}")
                )
            }
        }
        if (config.isActive) {
            Text(
                text = "Drag the cyan tracking box on the video preview to lock onto your subject.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            ProSliderRow("Follow Zoom", String.format(Locale.US, "%.2fx", config.followZoom), config.followZoom, 1.0f..1.8f) {
                onUpdate(config.copy(followZoom = it))
            }
            ProSliderRow("Smooth Lock", "${(config.smoothness * 100).roundToInt()}%", config.smoothness, 0.2f..1.0f) {
                onUpdate(config.copy(smoothness = it))
            }
        }
    }
}

@Composable
fun RelightInspectorPanel(
    config: RelightConfig,
    onUpdate: (RelightConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RelightPreset.entries.forEach { preset ->
                FilterChip(
                    selected = config.preset == preset,
                    onClick = { onUpdate(config.copy(preset = preset)) },
                    label = { Text(preset.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("relight_${preset.id}")
                )
            }
        }
        if (config.isActive) {
            ProSliderRow("Intensity", "${(config.intensity * 100).roundToInt()}%", config.intensity, 0f..1f) {
                onUpdate(config.copy(intensity = it))
            }
            ProSliderRow("Light Angle", "${config.angleDegrees.roundToInt()}°", config.angleDegrees, 0f..360f) {
                onUpdate(config.copy(angleDegrees = it))
            }
            ProSliderRow("Light Radius", "${(config.radius * 100).roundToInt()}%", config.radius, 0.2f..1.0f) {
                onUpdate(config.copy(radius = it))
            }
        }
    }
}

@Composable
fun DrawToolsInspectorPanel(
    selectedBrush: DrawBrushStyle,
    selectedColorHex: Long,
    strokeWidthDp: Float,
    strokeCount: Int,
    vectorShapesCount: Int = 0,
    onSelectBrush: (DrawBrushStyle) -> Unit,
    onSelectColor: (Long) -> Unit,
    onStrokeWidthChange: (Float) -> Unit,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    onAddVectorShape: (com.example.model.VectorShapeKind) -> Unit = {},
    onUndoVectorShape: () -> Unit = {}
) {
    val swatches = listOf(
        0xFF00E5FFL, 0xFFFF2E93L, 0xFFFACC15L, 0xFF22C55EL,
        0xFFFFFFFFL, 0xFFFF6B35L, 0xFFA855F7L, 0xFF0F172AL
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Draw directly on the video canvas above ($strokeCount strokes • $vectorShapesCount shapes)",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DrawBrushStyle.entries.forEach { brush ->
                FilterChip(
                    selected = selectedBrush == brush,
                    onClick = { onSelectBrush(brush) },
                    label = { Text(brush.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("draw_brush_${brush.id}")
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            swatches.forEach { hex ->
                val sel = selectedColorHex == hex
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) ElectricBlue else StudioBorder, CircleShape)
                        .clickable { onSelectColor(hex) }
                )
            }
        }
        ProSliderRow("Brush Size", "${strokeWidthDp.roundToInt()}dp", strokeWidthDp, 1.5f..18f) {
            onStrokeWidthChange(it)
        }
        Text("Animated Vector Trim Paths", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = CyanLaser)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            com.example.model.VectorShapeKind.entries.forEach { kind ->
                FilterChip(
                    selected = false,
                    onClick = { onAddVectorShape(kind) },
                    label = { Text("+ ${kind.label}", fontSize = 11.sp) },
                    modifier = Modifier.testTag("vector_add_${kind.id}")
                )
            }
            if (vectorShapesCount > 0) {
                FilterChip(
                    selected = true,
                    onClick = onUndoVectorShape,
                    label = { Text("Undo Shape", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoseTrim, selectedLabelColor = Color.White),
                    modifier = Modifier.testTag("vector_undo_button")
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onUndoStroke,
                enabled = strokeCount > 0,
                modifier = Modifier.weight(1f).testTag("draw_undo_button")
            ) {
                Icon(Icons.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Undo Stroke")
            }
            Button(
                onClick = onClearStrokes,
                enabled = strokeCount > 0 || vectorShapesCount > 0,
                colors = ButtonDefaults.buttonColors(containerColor = RoseTrim, contentColor = Color.White),
                modifier = Modifier.weight(1f).testTag("draw_clear_button")
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Clear All")
            }
        }
    }
}

@Composable
internal fun ProSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = ElectricBlue, activeTrackColor = ElectricBlue, inactiveTrackColor = StudioElevated),
            modifier = Modifier.height(28.dp)
        )
    }
}
