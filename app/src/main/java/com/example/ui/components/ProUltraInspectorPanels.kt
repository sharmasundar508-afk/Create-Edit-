package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioEqTenBandConfig
import com.example.model.AudioVisualizerConfig
import com.example.model.AudioVisualizerStyle
import com.example.model.ClipSegment
import com.example.model.CollageLayoutConfig
import com.example.model.CollageLayoutMode
import com.example.model.CustomBezierGraph
import com.example.model.FaceBeautyProConfig
import com.example.model.NormalizedPoint
import com.example.model.ParticleAndNodeVfxConfig
import com.example.model.ParticleVfxType
import com.example.model.ProUltraClipEffects
import com.example.model.WarpVfxType
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EditorDarkBorder
import com.example.ui.theme.EditorDarkCard
import com.example.ui.theme.EditorTextPrimary
import com.example.ui.theme.EditorTextSecondary
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioCard
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletEffect
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * 1. Interactive Touch-Draggable Cubic-Bezier Graph Editor (Node Video / Alight Motion / CapCut style).
 */
@Composable
fun InteractiveGraphEditorPanel(
    clip: ClipSegment?,
    onUpdateProEffects: ((ProUltraClipEffects) -> ProUltraClipEffects) -> Unit
) {
    if (clip == null) {
        Text("Select a clip on the timeline to edit its motion & speed curve.", color = TextSecondary)
        return
    }
    val graph = clip.proUltraEffects.customGraph
    var activeHandle by remember { mutableIntStateOf(0) } // 1 = P1, 2 = P2

    val previewProgress by rememberInfiniteTransition(label = "bezier_demo").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "bezier_t"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Presets row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CustomBezierGraph.PRESETS.forEach { preset ->
                val selected = graph.presetName == preset.presetName
                FilterChip(
                    selected = selected,
                    onClick = { onUpdateProEffects { it.copy(customGraph = preset) } },
                    label = { Text(preset.presetName, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanLaser.copy(alpha = 0.2f),
                        selectedLabelColor = CyanLaser
                    )
                )
            }
        }

        // Interactive Bezier Graph Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A0F1A))
                .border(1.dp, EditorDarkBorder, RoundedCornerShape(14.dp))
                .pointerInput(graph) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val pad = 28f
                            val gw = w - pad * 2f
                            val gh = h - pad * 2f
                            val p1 = Offset(pad + graph.p1x * gw, pad + (1f - graph.p1y) * gh)
                            val p2 = Offset(pad + graph.p2x * gw, pad + (1f - graph.p2y) * gh)
                            val d1 = hypot(offset.x - p1.x, offset.y - p1.y)
                            val d2 = hypot(offset.x - p2.x, offset.y - p2.y)
                            activeHandle = if (d1 <= d2) 1 else 2
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val pad = 28f
                            val nx = ((change.position.x - pad) / (w - pad * 2f)).coerceIn(0f, 1f)
                            val ny = (1f - (change.position.y - pad) / (h - pad * 2f)).coerceIn(-0.4f, 1.4f)
                            onUpdateProEffects { fx ->
                                val g = fx.customGraph
                                fx.copy(
                                    customGraph = if (activeHandle == 1) {
                                        g.copy(p1x = nx, p1y = ny, presetName = "Custom")
                                    } else {
                                        g.copy(p2x = nx, p2y = ny, presetName = "Custom")
                                    }
                                )
                            }
                        }
                    )
                }
                .testTag("interactive_bezier_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = 28f
                val gw = size.width - pad * 2f
                val gh = size.height - pad * 2f

                // Grid lines
                for (i in 0..4) {
                    val fx = pad + gw * (i / 4f)
                    val fy = pad + gh * (i / 4f)
                    drawLine(Color.White.copy(alpha = 0.08f), Offset(fx, pad), Offset(fx, pad + gh), 1f)
                    drawLine(Color.White.copy(alpha = 0.08f), Offset(pad, fy), Offset(pad + gw, fy), 1f)
                }

                val start = Offset(pad, pad + gh)
                val end = Offset(pad + gw, pad)
                val c1 = Offset(pad + graph.p1x * gw, pad + (1f - graph.p1y) * gh)
                val c2 = Offset(pad + graph.p2x * gw, pad + (1f - graph.p2y) * gh)

                // Handle stems
                drawLine(CyanLaser.copy(alpha = 0.55f), start, c1, 2.5f)
                drawLine(VioletEffect.copy(alpha = 0.55f), end, c2, 2.5f)

                // Bezier path
                val path = Path().apply {
                    moveTo(start.x, start.y)
                    cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
                }
                drawPath(path, color = CyanLaser, style = Stroke(width = 5f, cap = StrokeCap.Round))

                // Live animated velocity dot
                val evalY = graph.evaluate(previewProgress)
                val dotX = pad + previewProgress * gw
                val dotY = pad + (1f - evalY) * gh
                drawCircle(EmeraldChroma, radius = 7f, center = Offset(dotX, dotY))

                // Draggable handles
                drawCircle(CyanLaser, radius = 12f, center = c1)
                drawCircle(Color.Black, radius = 5f, center = c1)
                drawCircle(VioletEffect, radius = 12f, center = c2)
                drawCircle(Color.Black, radius = 5f, center = c2)
            }
        }

        Text(
            text = String.format(
                Locale.US,
                "Drag Cyan (P1: %.2f, %.2f) & Violet (P2: %.2f, %.2f) handles to sculpt motion velocity",
                graph.p1x, graph.p1y, graph.p2x, graph.p2y
            ),
            style = MaterialTheme.typography.labelSmall,
            color = EditorTextSecondary
        )
    }
}

/**
 * 2. Node Video 3D Particle System, Liquid/Shatter Warp & Freehand Pen Polygon Mask Inspector.
 */
@Composable
fun ParticleAndNodeVfxInspectorPanel(
    clip: ClipSegment?,
    onUpdateProEffects: ((ProUltraClipEffects) -> ProUltraClipEffects) -> Unit
) {
    if (clip == null) {
        Text("Select a clip to apply 3D Particles, Warp VFX or Freehand Pen Mask.", color = TextSecondary)
        return
    }
    val cfg = clip.proUltraEffects.particleVfx

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("3D Particle Emitter", style = MaterialTheme.typography.labelMedium, color = EditorTextPrimary, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ParticleVfxType.entries.forEach { type ->
                FilterChip(
                    selected = cfg.particleType == type,
                    onClick = { onUpdateProEffects { it.copy(particleVfx = cfg.copy(particleType = type)) } },
                    label = { Text(type.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanLaser.copy(alpha = 0.2f),
                        selectedLabelColor = CyanLaser
                    )
                )
            }
        }
        if (cfg.particleType != ParticleVfxType.NONE) {
            CompactProSlider("Particle Density", cfg.particleIntensity, 0.1f..1f) { v ->
                onUpdateProEffects { it.copy(particleVfx = cfg.copy(particleIntensity = v)) }
            }
            CompactProSlider("Particle Speed", cfg.particleSpeed, 0.3f..2.5f) { v ->
                onUpdateProEffects { it.copy(particleVfx = cfg.copy(particleSpeed = v)) }
            }
        }

        Text("Liquid / Shatter / Mesh Warp", style = MaterialTheme.typography.labelMedium, color = EditorTextPrimary, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WarpVfxType.entries.forEach { warp ->
                FilterChip(
                    selected = cfg.warpType == warp,
                    onClick = { onUpdateProEffects { it.copy(particleVfx = cfg.copy(warpType = warp)) } },
                    label = { Text(warp.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VioletEffect.copy(alpha = 0.22f),
                        selectedLabelColor = Color(0xFFD8B4FE)
                    )
                )
            }
        }
        if (cfg.warpType != WarpVfxType.NONE) {
            CompactProSlider("Warp Strength", cfg.warpStrength, 0.05f..1f) { v ->
                onUpdateProEffects { it.copy(particleVfx = cfg.copy(warpStrength = v)) }
            }
        }

        // Freehand Pen Tool Polygon Mask
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Pen Tool Mask (${cfg.penMaskPoints.size}/12 pts)",
                style = MaterialTheme.typography.labelMedium,
                color = EditorTextPrimary,
                fontWeight = FontWeight.Bold
            )
            if (cfg.penMaskPoints.isNotEmpty()) {
                Text(
                    "Clear Mask",
                    color = RoseTrim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        onUpdateProEffects { it.copy(particleVfx = cfg.copy(penMaskPoints = emptyList())) }
                    }
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0A0F1A))
                .border(1.dp, CyanLaser.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .pointerInput(cfg.penMaskPoints) {
                    detectTapGestures { pos ->
                        if (cfg.penMaskPoints.size < 12) {
                            val nx = (pos.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0.02f, 0.98f)
                            val ny = (pos.y / size.height.toFloat().coerceAtLeast(1f)).coerceIn(0.02f, 0.98f)
                            onUpdateProEffects {
                                it.copy(particleVfx = cfg.copy(penMaskPoints = cfg.penMaskPoints + NormalizedPoint(nx, ny)))
                            }
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pts = cfg.penMaskPoints
                if (pts.size >= 2) {
                    val path = Path().apply {
                        moveTo(pts[0].x * size.width, pts[0].y * size.height)
                        for (i in 1 until pts.size) {
                            lineTo(pts[i].x * size.width, pts[i].y * size.height)
                        }
                        if (pts.size >= 3) close()
                    }
                    drawPath(path, CyanLaser.copy(alpha = 0.22f))
                    drawPath(path, CyanLaser, style = Stroke(width = 3f))
                }
                pts.forEach { pt ->
                    drawCircle(CyanLaser, 7f, Offset(pt.x * size.width, pt.y * size.height))
                }
            }
            if (cfg.penMaskPoints.isEmpty()) {
                Text(
                    "Tap 3+ points here to draw a custom Pen Mask",
                    color = EditorTextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
        if (cfg.penMaskPoints.size >= 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Invert Pen Mask", color = EditorTextSecondary, fontSize = 12.sp)
                Switch(
                    checked = cfg.penMaskInvert,
                    onCheckedChange = { inv -> onUpdateProEffects { it.copy(particleVfx = cfg.copy(penMaskInvert = inv)) } },
                    colors = SwitchDefaults.colors(checkedThumbColor = CyanLaser)
                )
            }
            CompactProSlider("Mask Edge Feather", cfg.penMaskFeather, 0.005f..0.2f) { v ->
                onUpdateProEffects { it.copy(particleVfx = cfg.copy(penMaskFeather = v)) }
            }
        }
    }
}

/**
 * 3. Face & Body Retouch Pro Inspector (CapCut / PicsArt / KwaiCut style).
 */
@Composable
fun FaceBeautyProInspectorPanel(
    clip: ClipSegment?,
    onUpdateProEffects: ((ProUltraClipEffects) -> ProUltraClipEffects) -> Unit
) {
    if (clip == null) {
        Text("Select a portrait or video clip to retouch face & body.", color = TextSecondary)
        return
    }
    val b = clip.proUltraEffects.faceBeauty

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                onUpdateProEffects {
                    it.copy(faceBeauty = FaceBeautyProConfig(0.35f, 0.15f, 0.25f, 0.20f, 0.15f, 0.08f))
                }
            }) { Text("Natural Glow", fontSize = 11.sp, color = CyanLaser) }
            OutlinedButton(onClick = {
                onUpdateProEffects {
                    it.copy(faceBeauty = FaceBeautyProConfig(0.65f, 0.35f, 0.45f, 0.40f, 0.35f, 0.20f))
                }
            }) { Text("Studio Glam", fontSize = 11.sp, color = Color(0xFFD8B4FE)) }
            OutlinedButton(onClick = {
                onUpdateProEffects { it.copy(faceBeauty = FaceBeautyProConfig()) }
            }) { Text("Reset", fontSize = 11.sp, color = EditorTextSecondary) }
        }

        CompactProSlider("Skin Smooth", b.skinSmooth, 0f..1f) { v ->
            onUpdateProEffects { it.copy(faceBeauty = b.copy(skinSmooth = v)) }
        }
        CompactProSlider("Face & Jaw Slim", b.faceSlim, 0f..1f) { v ->
            onUpdateProEffects { it.copy(faceBeauty = b.copy(faceSlim = v)) }
        }
        CompactProSlider("Eye Brighten", b.eyeBrighten, 0f..1f) { v ->
            onUpdateProEffects { it.copy(faceBeauty = b.copy(eyeBrighten = v)) }
        }
        CompactProSlider("Teeth Whiten", b.teethWhiten, 0f..1f) { v ->
            onUpdateProEffects { it.copy(faceBeauty = b.copy(teethWhiten = v)) }
        }
        CompactProSlider("Lip & Blush Tint", b.lipTint, 0f..1f) { v ->
            onUpdateProEffects { it.copy(faceBeauty = b.copy(lipTint = v)) }
        }
        CompactProSlider("Body Elongate", b.bodyElongate, 0f..1f) { v ->
            onUpdateProEffects { it.copy(faceBeauty = b.copy(bodyElongate = v)) }
        }
    }
}

/**
 * 4. Split-Screen & Collage Grid Layout Inspector (InShot / PicsArt / Canva style).
 */
@Composable
fun CollageGridInspectorPanel(
    clip: ClipSegment?,
    onUpdateProEffects: ((ProUltraClipEffects) -> ProUltraClipEffects) -> Unit
) {
    if (clip == null) {
        Text("Select a clip to apply Split-Screen or Collage Grid layout.", color = TextSecondary)
        return
    }
    val col = clip.proUltraEffects.collageLayout
    val borderSwatches = listOf(0xFFFFFFFFL, 0xFF000000L, 0xFF00E5FFL, 0xFFA855F7L, 0xFFF43F5EL, 0xFFFACC15L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CollageLayoutMode.entries.forEach { mode ->
                FilterChip(
                    selected = col.mode == mode,
                    onClick = { onUpdateProEffects { it.copy(collageLayout = col.copy(mode = mode)) } },
                    label = { Text(mode.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanLaser.copy(alpha = 0.2f),
                        selectedLabelColor = CyanLaser
                    )
                )
            }
        }

        if (col.mode != CollageLayoutMode.SINGLE) {
            CompactProSlider("Grid Border Thickness", col.borderWidth, 0f..0.04f) { v ->
                onUpdateProEffects { it.copy(collageLayout = col.copy(borderWidth = v)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Border Color", color = EditorTextSecondary, fontSize = 12.sp)
                borderSwatches.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (col.borderColorHex == hex) 2.5.dp else 1.dp,
                                color = if (col.borderColorHex == hex) CyanLaser else EditorDarkBorder,
                                shape = CircleShape
                            )
                            .clickable {
                                onUpdateProEffects { it.copy(collageLayout = col.copy(borderColorHex = hex)) }
                            }
                    )
                }
            }
        }
    }
}

/**
 * 5. Live Music Spectrum Visualizer Overlay Inspector (Avee Player / Node Video / CapCut style).
 */
@Composable
fun AudioVisualizerInspectorPanel(
    clip: ClipSegment?,
    onUpdateProEffects: ((ProUltraClipEffects) -> ProUltraClipEffects) -> Unit
) {
    if (clip == null) {
        Text("Select a clip to attach a live Audio Spectrum Visualizer.", color = TextSecondary)
        return
    }
    val viz = clip.proUltraEffects.audioVisualizer
    val palettes = listOf(
        Pair(0xFF00E5FFL, 0xFFA855F7L),
        Pair(0xFF22C55EL, 0xFF00E5FFL),
        Pair(0xFFF43F5EL, 0xFFFACC15L),
        Pair(0xFFFFFFFFL, 0xFF38BDF8L)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AudioVisualizerStyle.entries.forEach { style ->
                FilterChip(
                    selected = viz.style == style,
                    onClick = { onUpdateProEffects { it.copy(audioVisualizer = viz.copy(style = style)) } },
                    label = { Text(style.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanLaser.copy(alpha = 0.2f),
                        selectedLabelColor = CyanLaser
                    )
                )
            }
        }

        if (viz.style != AudioVisualizerStyle.NONE) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Neon Palette", color = EditorTextSecondary, fontSize = 12.sp)
                palettes.forEach { (cA, cB) ->
                    Box(
                        modifier = Modifier
                            .size(width = 40.dp, height = 24.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(cA))
                            .border(
                                if (viz.colorHex == cA) 2.dp else 1.dp,
                                if (viz.colorHex == cA) Color.White else EditorDarkBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                onUpdateProEffects {
                                    it.copy(audioVisualizer = viz.copy(colorHex = cA, accentColorHex = cB))
                                }
                            }
                    )
                }
            }
            CompactProSlider("Beat Sensitivity", viz.sensitivity, 0.2f..1.4f) { v ->
                onUpdateProEffects { it.copy(audioVisualizer = viz.copy(sensitivity = v)) }
            }
            CompactProSlider("Vertical Position", viz.verticalPosition, 0.15f..0.92f) { v ->
                onUpdateProEffects { it.copy(audioVisualizer = viz.copy(verticalPosition = v)) }
            }
        }
    }
}

/**
 * 6. Pro 10-Band Parametric Audio EQ & L-Cut / J-Cut Audio Offset Inspector (Premiere / Filmora style).
 */
@Composable
fun TenBandEqInspectorPanel(
    clip: ClipSegment?,
    onUpdateProEffects: ((ProUltraClipEffects) -> ProUltraClipEffects) -> Unit
) {
    if (clip == null) {
        Text("Select a clip to shape its 10-Band Audio EQ and L/J-Cut timing.", color = TextSecondary)
        return
    }
    val eq = clip.proUltraEffects.audioEqTenBand
    var selectedBandIdx by remember { mutableIntStateOf(5) } // Default 1KHz vocal core band

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header row: EQ Toggle + Reset Flat
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(EditorDarkCard)
                .border(0.8.dp, if (eq.enabled) EmeraldChroma else EditorDarkBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "10-Band Parametric Equalizer",
                    color = EditorTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (eq.enabled) "Active • ${eq.presetName}" else "Bypassed • Flat response",
                    color = if (eq.enabled) EmeraldChroma else EditorTextSecondary,
                    fontSize = 10.5.sp
                )
            }
            OutlinedButton(
                onClick = {
                    onUpdateProEffects {
                        it.copy(
                            audioEqTenBand = eq.copy(
                                enabled = false,
                                presetName = "Flat",
                                bandsDb = List(10) { 0f }
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("ten_band_eq_reset_button")
            ) {
                Text("Reset", fontSize = 11.sp, color = EditorTextPrimary)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Switch(
                checked = eq.enabled,
                onCheckedChange = { on ->
                    onUpdateProEffects { it.copy(audioEqTenBand = eq.copy(enabled = on)) }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = EmeraldChroma,
                    checkedTrackColor = EmeraldChroma.copy(alpha = 0.35f)
                ),
                modifier = Modifier.testTag("ten_band_eq_enable_switch")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AudioEqTenBandConfig.PRESETS.forEach { (name, bands) ->
                FilterChip(
                    selected = eq.presetName == name && (name != "Flat" || !eq.enabled),
                    onClick = {
                        onUpdateProEffects {
                            it.copy(audioEqTenBand = eq.copy(enabled = name != "Flat", presetName = name, bandsDb = bands))
                        }
                    },
                    label = { Text(name, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldChroma.copy(alpha = 0.2f),
                        selectedLabelColor = EmeraldChroma
                    ),
                    modifier = Modifier.testTag("ten_band_eq_preset_${name.lowercase().replace(" ", "_")}")
                )
            }
        }

        // 10-Band Visual EQ Bars (tap any bar to select & cycle, then fine-tune with slider below)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(EditorDarkCard)
                .border(0.7.dp, EditorDarkBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AudioEqTenBandConfig.FREQUENCIES.forEachIndexed { idx, freq ->
                val db = eq.bandsDb.getOrElse(idx) { 0f }
                val isSelectedBand = selectedBandIdx == idx
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelectedBand) CyanLaser.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable {
                            selectedBandIdx = idx
                            val nextDb = when {
                                db < 0f -> 0f
                                db < 3f -> 3.5f
                                db < 6f -> 6f
                                else -> -4f
                            }
                            val updated = eq.bandsDb.toMutableList().apply {
                                while (size < 10) add(0f)
                                this[idx] = nextDb
                            }
                            onUpdateProEffects {
                                it.copy(audioEqTenBand = eq.copy(enabled = true, presetName = "Custom", bandsDb = updated))
                            }
                        }
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                        .testTag("ten_band_eq_bar_$idx")
                ) {
                    Text("${db.roundToInt()}dB", fontSize = 8.5.sp, color = if (db != 0f || isSelectedBand) CyanLaser else EditorTextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(58.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF0A0F1A))
                            .border(
                                width = if (isSelectedBand) 1.dp else 0.dp,
                                color = if (isSelectedBand) CyanLaser else Color.Transparent,
                                shape = RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val fillFraction = ((db + 12f) / 24f).coerceIn(0.06f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((58f * fillFraction).dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (db >= 0f) CyanLaser else RoseTrim)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(freq, fontSize = 8.5.sp, color = if (isSelectedBand) CyanLaser else EditorTextSecondary)
                }
            }
        }

        // Smooth Fine-Tune Gain Slider (-12 dB .. +12 dB) for selected EQ band
        val selectedFreq = AudioEqTenBandConfig.FREQUENCIES.getOrElse(selectedBandIdx) { "1K" }
        val selectedDb = eq.bandsDb.getOrElse(selectedBandIdx) { 0f }.coerceIn(-12f, 12f)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(EditorDarkCard)
                .border(0.7.dp, EditorDarkBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Band Gain ($selectedFreq Hz)",
                    color = EditorTextPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = String.format(java.util.Locale.US, "%+.1f dB", selectedDb),
                    color = if (selectedDb >= 0f) CyanLaser else RoseTrim,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = selectedDb,
                onValueChange = { raw ->
                    val snapped = ((raw * 2f).roundToInt() / 2f).coerceIn(-12f, 12f)
                    val updated = eq.bandsDb.toMutableList().apply {
                        while (size < 10) add(0f)
                        this[selectedBandIdx] = snapped
                    }
                    onUpdateProEffects {
                        it.copy(audioEqTenBand = eq.copy(enabled = true, presetName = "Custom", bandsDb = updated))
                    }
                },
                valueRange = -12f..12f,
                colors = SliderDefaults.colors(
                    thumbColor = CyanLaser,
                    activeTrackColor = CyanLaser,
                    inactiveTrackColor = StudioCard
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("ten_band_eq_band_slider")
            )
        }

        // L-Cut / J-Cut Audio Lead/Lag offset slider
        val offsetLabel = when {
            eq.lCutOffsetMs < 0L -> "J-Cut: Audio leads by ${-eq.lCutOffsetMs}ms"
            eq.lCutOffsetMs > 0L -> "L-Cut: Audio trails by ${eq.lCutOffsetMs}ms"
            else -> "Synced Cut (0ms L/J-Cut offset)"
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("L-Cut / J-Cut Audio Offset", color = EditorTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(offsetLabel, color = CyanLaser, fontSize = 11.sp)
        }
        Slider(
            value = eq.lCutOffsetMs.toFloat(),
            onValueChange = { v ->
                val snapped = (v / 100f).roundToInt() * 100L
                onUpdateProEffects { it.copy(audioEqTenBand = eq.copy(lCutOffsetMs = snapped)) }
            },
            valueRange = -2000f..2000f,
            colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = CyanLaser, inactiveTrackColor = StudioCard),
            modifier = Modifier.testTag("ten_band_eq_ljcut_slider")
        )
    }
}

@Composable
private fun CompactProSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = EditorTextPrimary)
            val pct = (((value - range.start) / (range.endInclusive - range.start).coerceAtLeast(0.001f)) * 100f).roundToInt()
            Text("$pct%", style = MaterialTheme.typography.labelSmall, color = CyanLaser, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CyanLaser,
                activeTrackColor = CyanLaser,
                inactiveTrackColor = StudioCard
            )
        )
    }
}
