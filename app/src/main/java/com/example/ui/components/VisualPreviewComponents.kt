package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.StickerVectorDrawer
import com.example.model.AeKineticAnimator
import com.example.model.AeTextPreset
import com.example.model.ClipAnimationPreset
import com.example.model.ClipStylePreset
import com.example.model.ColorFilterPreset
import com.example.model.ColorLutPreset
import com.example.model.CustomCubeLutProfile
import com.example.model.StickerPreset
import com.example.model.TextAnimationPreset
import com.example.model.TextBubblePreset
import com.example.model.TextLoopAnimation
import com.example.model.VideoEffectType
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletEffect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Shared looping animation clock (0f..1f over 2.4s) so an entire horizontal picker strip
 * animates smoothly at 60fps from a single Compose transition instead of dozens of timers.
 */
@Composable
fun rememberPreviewLoopPhase(durationMs: Int = 2400): Float {
    val transition = rememberInfiniteTransition(label = "visual_preview_loop")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "preview_phase"
    )
    return phase
}

/**
 * Renders the exact vector illustration of any [StickerPreset] over a subtle dark checkerboard
 * so every sticker in the catalog displays its real graphic clearly.
 */
@Composable
fun StickerVisualThumbnail(
    preset: StickerPreset,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF111827))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cell = (size.minDimension / 6f).coerceAtLeast(6f)
            val cols = (size.width / cell).toInt() + 1
            val rows = (size.height / cell).toInt() + 1
            for (r in 0..rows) {
                for (c in 0..cols) {
                    if ((r + c) % 2 == 0) {
                        drawRect(
                            color = Color(0xFF1B2434),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell)
                        )
                    }
                }
            }
            val unit = size.minDimension * 0.36f
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.translate(size.width * 0.5f, size.height * 0.5f)
                StickerVectorDrawer.drawPreset(
                    canvas = nc,
                    preset = preset,
                    unit = unit,
                    timeMs = 1200L,
                    alpha = 1f,
                    isThumbnail = true
                )
                nc.restore()
            }
        }
    }
}

/**
 * Base preview frame showing either the user's real video clip thumbnail or a rich built-in
 * vibrant twilight landscape & subject silhouette when no frame bitmap is available.
 */
@Composable
fun SampleMediaFrame(
    sampleBitmap: Bitmap?,
    colorFilter: ColorFilter? = null,
    modifier: Modifier = Modifier
) {
    if (sampleBitmap != null && !sampleBitmap.isRecycled) {
        val img = remember(sampleBitmap) { sampleBitmap.asImageBitmap() }
        Image(
            bitmap = img,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = modifier
        )
    } else {
        Canvas(modifier = modifier) {
            drawSampleStudioScene(colorFilter)
        }
    }
}

private fun DrawScope.drawSampleStudioScene(colorFilter: ColorFilter? = null) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1E3A8A), Color(0xFFEC4899), Color(0xFFF59E0B))
        ),
        colorFilter = colorFilter
    )
    // Glowing sun
    drawCircle(
        color = Color(0xFFFEF08A),
        radius = h * 0.22f,
        center = Offset(w * 0.72f, h * 0.34f),
        colorFilter = colorFilter
    )
    // Mountain horizon silhouette
    val hill = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.66f)
        lineTo(w * 0.30f, h * 0.44f)
        lineTo(w * 0.62f, h * 0.68f)
        lineTo(w * 0.88f, h * 0.48f)
        lineTo(w, h * 0.62f)
        lineTo(w, h)
        close()
    }
    drawPath(hill, color = Color(0xFF0F172A), colorFilter = colorFilter)
    // Foreground subject silhouette (head + shoulders) so portrait/body effects read clearly
    drawCircle(
        color = Color(0xFFE2E8F0),
        radius = h * 0.13f,
        center = Offset(w * 0.36f, h * 0.52f),
        colorFilter = colorFilter
    )
    drawRoundRect(
        color = Color(0xFF38BDF8),
        topLeft = Offset(w * 0.22f, h * 0.65f),
        size = Size(w * 0.28f, h * 0.35f),
        cornerRadius = CornerRadius(h * 0.12f, h * 0.12f),
        colorFilter = colorFilter
    )
}

/**
 * Live animated mini-video preview for all 190+ Video, Body, Weather, Opening, Retro,
 * Glitch, Glow, and Photo Effects so users immediately see how every effect looks before tapping.
 */
@Composable
fun EffectAnimatedPreviewThumbnail(
    effectType: VideoEffectType,
    sampleBitmap: Bitmap?,
    phase: Float,
    modifier: Modifier = Modifier
) {
    val rad = (phase * 2f * PI).toFloat()
    val sinP = sin(rad)
    val cosP = cos(rad)
    val sid = effectType.shaderId
    val vr = effectType.shaderVariant
    val tint = Color(effectType.defaultTintHex)

    val transformScale = when {
        sid == 14 || sid == 44 -> 1.0f + 0.18f * abs(sinP)
        sid == 8 && vr == 1 -> 1.04f + 0.16f * abs(sinP)
        sid == 10 -> 1.05f + 0.14f * abs(sin(rad * 2f))
        sid == 6 && (vr == 0 || vr == 3) -> 1.24f
        sid == 6 && (vr == 5 || vr == 6) -> 1.04f + 0.15f * abs(sinP)
        sid == 45 -> 1.12f
        else -> 1.0f
    }
    val tx = when {
        sid == 9 && (vr == 0 || vr == 1 || vr == 4 || vr == 5) -> sin(rad * 3f) * (if (vr == 4) 2.5f else 5.5f)
        sid == 9 && (vr == 3 || vr == 7) -> sin(rad * 3f) * 6.5f
        sid == 10 -> sin(rad * 4f) * 7f
        sid == 45 -> sinP * 6f
        (sid == 15 || sid == 41) -> if (phase in 0.4f..0.55f) 5f else 0f
        sid == 54 -> if ((phase * 6f).toInt() % 2 == 0) 3.5f else -2.5f
        else -> 0f
    }
    val ty = when {
        sid == 11 -> -abs(sin(rad * 2f)) * 8f
        sid == 9 && (vr == 0 || vr == 1 || vr == 2 || vr == 5 || vr == 6) -> cos(rad * 3f) * 5f
        else -> 0f
    }
    val rot = when {
        sid == 12 -> sinP * (if (vr == 1) 15f else 11f)
        sid == 11 && vr == 1 -> sinP * 10f
        sid == 9 && (vr == 6 || vr == 7) -> sin(rad * 2f) * 8f
        sid == 48 -> -4f + sinP * 2f
        else -> 0f
    }
    val baseFilter: ColorFilter? = when {
        sid == 27 && vr == 0 -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.15f, 0.2f, 0.1f, 0f, 0f,
                    0.35f, 1.15f, 0.35f, 0f, 18f,
                    0.1f, 0.2f, 0.15f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        sid == 27 && vr == 1 -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        sid == 50 -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.8f, 0.4f, 0.1f, 0f, 20f,
                    0.15f, 0.55f, 0.3f, 0f, 0f,
                    0.25f, 0.4f, 0.95f, 0f, 35f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        (sid == 46 && vr != 2) || (sid == 26 && vr == 2) -> ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(0.05f) }
        )
        sid == 26 && (vr == 3 || vr == 4 || vr == 5 || vr == 6) -> ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(1.55f) }
        )
        sid == 53 && vr == 1 -> ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(1.45f) }
        )
        sid == 22 -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.1f, 0.15f, 0.05f, 0f, 10f,
                    0.05f, 0.98f, 0.05f, 0f, 4f,
                    0.0f, 0.08f, 0.78f, 0f, -8f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        sid == 61 && vr == 1 -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.25f, 0.35f, 0.15f, 0f, 10f,
                    0.10f, 0.25f, 0.10f, 0f, -10f,
                    0.12f, 0.10f, 0.25f, 0f, -10f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        sid == 66 && vr == 0 -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.15f, 0.25f, 0.05f, 0f, 8f,
                    0.15f, 0.92f, 0.05f, 0f, 0f,
                    0.0f, 0.05f, 0.32f, 0f, -15f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        else -> null
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0F18))
    ) {
        when (sid) {
            28 -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    SampleMediaFrame(sampleBitmap, baseFilter, Modifier.weight(1f).fillMaxSize())
                    Box(Modifier.width(1.dp).fillMaxSize().background(CyanLaser))
                    SampleMediaFrame(sampleBitmap, baseFilter, Modifier.weight(1f).fillMaxSize())
                }
            }
            29 -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    repeat(3) { idx ->
                        if (idx > 0) Box(Modifier.width(1.dp).fillMaxSize().background(CyanLaser))
                        SampleMediaFrame(sampleBitmap, baseFilter, Modifier.weight(1f).fillMaxSize())
                    }
                }
            }
            30, 49 -> {
                val tints = if (sid == 49) {
                    listOf(Color(0x55EC4899), Color(0x5500E5FF), Color(0x55FACC15), Color(0x55A855F7))
                } else {
                    listOf(Color.Transparent, Color.Transparent, Color.Transparent, Color.Transparent)
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Box(Modifier.weight(1f).fillMaxSize()) {
                            SampleMediaFrame(sampleBitmap, null, Modifier.fillMaxSize())
                            Box(Modifier.fillMaxSize().background(tints[0]))
                        }
                        Box(Modifier.weight(1f).fillMaxSize()) {
                            SampleMediaFrame(sampleBitmap, null, Modifier.fillMaxSize())
                            Box(Modifier.fillMaxSize().background(tints[1]))
                        }
                    }
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Box(Modifier.weight(1f).fillMaxSize()) {
                            SampleMediaFrame(sampleBitmap, null, Modifier.fillMaxSize())
                            Box(Modifier.fillMaxSize().background(tints[2]))
                        }
                        Box(Modifier.weight(1f).fillMaxSize()) {
                            SampleMediaFrame(sampleBitmap, null, Modifier.fillMaxSize())
                            Box(Modifier.fillMaxSize().background(tints[3]))
                        }
                    }
                }
            }
            31 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    repeat(3) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            repeat(3) {
                                SampleMediaFrame(
                                    sampleBitmap,
                                    null,
                                    Modifier.weight(1f).fillMaxSize().border(0.4.dp, Color.Black)
                                )
                            }
                        }
                    }
                }
            }
            32 -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    SampleMediaFrame(sampleBitmap, null, Modifier.weight(1f).fillMaxSize())
                    SampleMediaFrame(
                        sampleBitmap,
                        null,
                        Modifier.weight(1f).fillMaxSize().graphicsLayer { scaleX = -1f }
                    )
                }
            }
            64 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    repeat(2) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            repeat(3) {
                                SampleMediaFrame(
                                    sampleBitmap,
                                    null,
                                    Modifier.weight(1f).fillMaxSize().border(0.5.dp, CyanLaser.copy(alpha = 0.6f))
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                SampleMediaFrame(
                    sampleBitmap = sampleBitmap,
                    colorFilter = baseFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = transformScale
                            scaleY = transformScale
                            translationX = tx
                            translationY = ty
                            rotationZ = rot
                        }
                )
            }
        }

        // Animated Effect Overlay Canvas demonstrating the exact visual FX signature
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (sid) {
                1, 51 -> {
                    // Gaussian/Vertical/Horizontal/Oblique/Chrome/Fuzzy/Lens/Soft Blur
                    drawRect(Color.White.copy(alpha = 0.22f))
                    if (vr == 1) {
                        for (x in 1..4) drawLine(Color.White.copy(alpha = 0.28f), Offset(w * x / 5f, 0f), Offset(w * x / 5f, h), 3f)
                    } else if (vr == 2) {
                        for (y in 1..4) drawLine(Color.White.copy(alpha = 0.28f), Offset(0f, h * y / 5f), Offset(w, h * y / 5f), 3f)
                    } else if (vr == 3) {
                        drawLine(Color.White.copy(alpha = 0.34f), Offset(0f, h), Offset(w, 0f), 4f)
                        drawLine(Color.White.copy(alpha = 0.24f), Offset(w * 0.25f, h), Offset(w, h * 0.25f), 3f)
                    } else if (vr == 4) {
                        drawRect(Color(0x33FF0055), topLeft = Offset(-3f, 0f), size = size)
                        drawRect(Color(0x3300E5FF), topLeft = Offset(3f, 0f), size = size)
                    } else {
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.42f), Color.Transparent)),
                            radius = w * 0.65f,
                            center = Offset(w * 0.5f, h * 0.5f)
                        )
                    }
                }
                4 -> {
                    // Halo Blur / Glow / Bloom / Soft Glow / Creamy / Hazy / Angel / Edge Glow
                    if (vr == 7) {
                        drawCircle(tint, radius = h * 0.24f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(3f))
                    } else {
                        drawCircle(
                            brush = Brush.radialGradient(listOf(tint.copy(alpha = 0.70f), Color(0x33EC4899), Color.Transparent)),
                            radius = w * (0.44f + 0.1f * sinP),
                            center = Offset(w * 0.5f, if (vr == 6) h * 0.15f else h * 0.46f)
                        )
                    }
                }
                2, 34, 38 -> {
                    // Motion Blur / Motion Trails / Ghost / Shadow Clone / Clone
                    val ghostCol = when {
                        sid == 34 && vr == 3 -> Color(0xFF9333EA)
                        sid == 34 && vr == 2 -> Color(0xFF7DD3FC)
                        else -> tint
                    }
                    for (i in 1..4) {
                        val ox = (i * 5f) + sinP * 4f
                        drawRoundRect(
                            color = ghostCol.copy(alpha = 0.30f / i),
                            topLeft = Offset(w * 0.24f + ox, h * 0.16f),
                            size = Size(w * 0.35f, h * 0.68f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }
                }
                3 -> {
                    for (i in 0 until 10) {
                        val a = (i / 10f) * 2f * PI.toFloat() + phase * 0.6f
                        drawLine(
                            color = Color.White.copy(alpha = 0.48f),
                            start = Offset(w * 0.5f + cos(a) * w * 0.18f, h * 0.5f + sin(a) * h * 0.18f),
                            end = Offset(w * 0.5f + cos(a) * w * 0.65f, h * 0.5f + sin(a) * h * 0.65f),
                            strokeWidth = 2f
                        )
                    }
                }
                5, 18 -> {
                    val shift = 3.5f + abs(sinP) * 4f
                    drawRect(Color(0x44FF0044), topLeft = Offset(-shift, 0f), size = size)
                    drawRect(Color(0x4400E5FF), topLeft = Offset(shift, 0f), size = size)
                    if (sid == 5 && vr == 3) {
                        drawRect(Brush.horizontalGradient(listOf(Color(0x33EF4444), Color(0x33FACC15), Color(0x3300E5FF), Color(0x33EC4899))))
                    }
                }
                6 -> {
                    if (vr == 3) {
                        val cx = w * 0.65f
                        val cy = h * 0.32f
                        val r = 6f + 3f * abs(sinP)
                        drawLine(Color(0xFFFEF08A), Offset(cx - r, cy), Offset(cx + r, cy), 2f)
                        drawLine(Color(0xFFFEF08A), Offset(cx, cy - r), Offset(cx, cy + r), 2f)
                    }
                    drawCircle(CyanLaser.copy(alpha = 0.5f), radius = h * 0.44f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(1.6f))
                }
                7 -> {
                    if (vr == 0) {
                        drawRect(Color(0x77000000), topLeft = Offset(0f, 0f), size = Size(w, h * 0.24f))
                        drawRect(Color(0x77000000), topLeft = Offset(0f, h * 0.76f), size = Size(w, h * 0.24f))
                        drawLine(CyanLaser.copy(alpha = 0.65f), Offset(0f, h * 0.24f), Offset(w, h * 0.24f), 1.2f)
                        drawLine(CyanLaser.copy(alpha = 0.65f), Offset(0f, h * 0.76f), Offset(w, h * 0.76f), 1.2f)
                    } else {
                        val rFocus = h * (0.22f + 0.14f * abs(sinP))
                        drawCircle(CyanLaser, radius = rFocus, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(1.8f))
                    }
                }
                8 -> {
                    val d = Path().apply {
                        moveTo(w * 0.5f, h * 0.12f)
                        lineTo(w * 0.82f, h * 0.5f)
                        lineTo(w * 0.5f, h * 0.88f)
                        lineTo(w * 0.18f, h * 0.5f)
                        close()
                    }
                    drawPath(d, Color.White.copy(alpha = 0.22f))
                    drawPath(d, tint.copy(alpha = 0.85f), style = Stroke(2f))
                }
                13, 9, 10 -> {
                    if (sid == 13 || (sid == 9 && vr == 5) || (sid == 10 && vr >= 1)) {
                        val pulse = if (sin(rad * 4f) > 0.35f) 0.60f else 0.0f
                        val flashCol = when {
                            sid == 13 && (vr == 1 || vr == 2) -> Color.Black
                            sid == 13 && vr == 6 -> if (phase < 0.33f) Color(0xFFEC4899) else if (phase < 0.66f) Color(0xFF00E5FF) else Color(0xFFA855F7)
                            sid == 13 && vr == 5 -> Color(0xFFFEF08A)
                            else -> Color.White
                        }
                        drawRect(flashCol.copy(alpha = pulse))
                    }
                }
                15, 16, 20 -> {
                    val sliceY = (phase * h) % h
                    drawRect(Color(0x8800E5FF), topLeft = Offset(0f, sliceY), size = Size(w, 5f))
                    drawRect(Color(0x77FF0066), topLeft = Offset(4f, (sliceY + h * 0.35f) % h), size = Size(w, 4f))
                    if (sid == 16 && vr == 7) {
                        drawCircle(Color(0xFFEF4444), 4.5f, Offset(12f, 11f))
                    } else if (sid == 15 && vr == 4) {
                        for (x in 1..4) drawLine(tint.copy(alpha = 0.55f), Offset(w * x / 5f, 0f), Offset(w * x / 5f, h), 1f)
                        for (y in 1..3) drawLine(tint.copy(alpha = 0.55f), Offset(0f, h * y / 4f), Offset(w, h * y / 4f), 1f)
                    } else {
                        for (y in 0..h.toInt() step 6) {
                            drawLine(Color.Black.copy(alpha = 0.24f), Offset(0f, y.toFloat()), Offset(w, y.toFloat()), 1f)
                        }
                    }
                }
                17 -> {
                    for (y in 0..h.toInt() step 4) {
                        drawLine(Color.Black.copy(alpha = 0.40f), Offset(0f, y.toFloat()), Offset(w, y.toFloat()), 1.4f)
                    }
                    if (vr == 1) {
                        drawLine(tint, Offset(0f, phase * h), Offset(w, phase * h), 2.5f)
                    } else if (vr == 3) {
                        drawRect(Color(0x3322C55E))
                    }
                }
                19 -> {
                    val step = 10f
                    for (x in 0..(w / step).toInt()) {
                        for (y in 0..(h / step).toInt()) {
                            drawRect(
                                color = if ((x + y) % 2 == 0) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.18f),
                                topLeft = Offset(x * step, y * step),
                                size = Size(step - 1f, step - 1f)
                            )
                        }
                    }
                }
                21, 37 -> {
                    drawRect(Color(0x44060B14))
                    val cOutline = if (sid == 37 && vr == 2 && sin(rad * 4f) < 0f) Color.White else tint
                    drawCircle(cOutline, radius = h * 0.16f, center = Offset(w * 0.5f, h * 0.38f), style = Stroke(3.0f))
                    drawRoundRect(
                        color = if (sid == 37 && vr == 1) Color(0xFFFF2E93) else cOutline,
                        topLeft = Offset(w * 0.30f + (if (sid == 37 && vr == 1) sinP * 6f else 0f), h * 0.56f),
                        size = Size(w * 0.40f, h * 0.36f),
                        cornerRadius = CornerRadius(14f, 14f),
                        style = Stroke(3.0f)
                    )
                }
                22 -> {
                    if (vr == 4) {
                        drawRect(Color.Black, topLeft = Offset.Zero, size = Size(w, h * 0.15f))
                        drawRect(Color.Black, topLeft = Offset(0f, h * 0.85f), size = Size(w, h * 0.15f))
                    } else if (vr == 3) {
                        drawRect(Color.Black, topLeft = Offset.Zero, size = Size(7f, h))
                        drawRect(Color.Black, topLeft = Offset(w - 7f, 0f), size = Size(7f, h))
                        for (y in 4..h.toInt() step 10) {
                            drawRect(Color(0xFFFEF3C7), Offset(1.5f, y.toFloat()), Size(4f, 5f))
                            drawRect(Color(0xFFFEF3C7), Offset(w - 5.5f, y.toFloat()), Size(4f, 5f))
                        }
                    } else {
                        val sx = ((phase * 1.7f) % 1f) * w
                        drawLine(Color(0xCCFEF3C7), Offset(sx, 0f), Offset(sx, h), 1.6f)
                        drawCircle(Color.White.copy(alpha = 0.65f), 2.5f, Offset((sx + 24f) % w, h * 0.32f))
                    }
                }
                23 -> {
                    if (vr == 1) {
                        val fy = h * 0.36f
                        drawLine(tint, Offset(0f, fy), Offset(w, fy), 3.2f)
                        drawCircle(tint.copy(alpha = 0.55f), 8f, Offset(w * (0.2f + 0.6f * abs(sinP)), fy))
                    } else if (vr == 2) {
                        for (i in 0..4) {
                            drawLine(Color(0x66FDE047), Offset(w * 0.9f, 0f), Offset(w * (i * 0.22f), h), 5f)
                        }
                    } else if (vr == 3 || vr == 4) {
                        drawCircle(Color(0x66041016), 14f, Offset(w * (0.25f + sinP * 0.08f), h * 0.25f))
                        drawCircle(Color(0x66041016), 16f, Offset(w * (0.72f - sinP * 0.08f), h * 0.65f))
                    } else {
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color(0xCCF97316), Color(0x66FACC15), Color.Transparent)),
                            radius = w * 0.78f,
                            center = Offset(w * (0.15f + 0.65f * abs(sinP)), h * 0.35f)
                        )
                    }
                }
                24 -> {
                    val r = 7f + 4f * abs(sinP)
                    val cx = w * 0.68f
                    val cy = h * 0.34f
                    drawLine(tint, Offset(cx - r, cy), Offset(cx + r, cy), 2.2f)
                    drawLine(tint, Offset(cx, cy - r), Offset(cx, cy + r), 2.2f)
                    val cx2 = w * 0.30f
                    val cy2 = h * 0.62f
                    drawLine(Color.White, Offset(cx2 - r * 0.7f, cy2), Offset(cx2 + r * 0.7f, cy2), 2f)
                    drawLine(Color.White, Offset(cx2, cy2 - r * 0.7f), Offset(cx2, cy2 + r * 0.7f), 2f)
                }
                25 -> {
                    when (vr) {
                        5 -> {
                            // Confetti
                            val cols = listOf(Color(0xFFEC4899), Color(0xFF00E5FF), Color(0xFFFACC15), Color(0xFF22C55E))
                            for (i in 0..7) {
                                val cx = ((i * 19f) % w)
                                val cy = ((i * 13f + phase * h) % h)
                                drawRect(cols[i % cols.size], Offset(cx, cy), Size(5f, 3.5f))
                            }
                        }
                        6 -> {
                            // Hearts
                            for (i in 0..2) {
                                val hx = w * (0.25f + i * 0.25f)
                                val hy = h * (0.75f - ((phase + i * 0.3f) % 1f) * 0.6f)
                                drawCircle(Color(0xFFF43F5E), 5f, Offset(hx - 2.5f, hy))
                                drawCircle(Color(0xFFF43F5E), 5f, Offset(hx + 2.5f, hy))
                            }
                        }
                        7 -> {
                            // Fireworks
                            val cx = w * 0.5f
                            val cy = h * 0.42f
                            val radFw = (0.15f + phase * 0.35f) * w
                            for (i in 0 until 10) {
                                val a = (i / 10f) * 2f * PI.toFloat()
                                drawLine(
                                    color = if (i % 2 == 0) Color(0xFFFACC15) else CyanLaser,
                                    start = Offset(cx + cos(a) * radFw * 0.4f, cy + sin(a) * radFw * 0.4f),
                                    end = Offset(cx + cos(a) * radFw, cy + sin(a) * radFw),
                                    strokeWidth = 2f
                                )
                            }
                        }
                        3 -> {
                            // Bubbles
                            drawCircle(Color(0x997DD3FC), 9f, Offset(w * 0.30f, h * (0.75f - phase * 0.4f)), style = Stroke(2f))
                            drawCircle(Color(0x99E879F9), 11f, Offset(w * 0.68f, h * (0.60f - phase * 0.35f)), style = Stroke(2f))
                        }
                        else -> {
                            drawCircle(tint.copy(alpha = 0.55f), 8f, Offset(w * 0.24f, h * (0.72f - phase * 0.3f)))
                            drawCircle(Color(0x6600E5FF), 10f, Offset(w * 0.72f, h * (0.62f - phase * 0.25f)))
                            drawCircle(Color(0x66EC4899), 7f, Offset(w * 0.50f, h * (0.40f - phase * 0.2f)))
                        }
                    }
                }
                26 -> {
                    for (x in 6..w.toInt() step 10) {
                        for (y in 6..h.toInt() step 10) {
                            drawCircle(Color.Black.copy(alpha = 0.24f), 2.0f, Offset(x.toFloat(), y.toFloat()))
                        }
                    }
                }
                27 -> {
                    if (vr == 2) {
                        val sx = phase * w
                        drawRect(
                            brush = Brush.verticalGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Magenta)),
                            topLeft = Offset(sx - 5f, 0f),
                            size = Size(10f, h),
                            alpha = 0.65f
                        )
                    } else if (vr == 3) {
                        drawRect(
                            brush = Brush.linearGradient(listOf(Color(0x55EF4444), Color(0x55FACC15), Color(0x5522C55E), Color(0x5500E5FF), Color(0x55EC4899)))
                        )
                    }
                }
                33 -> {
                    for (i in 0 until 6) {
                        val a = (i / 6f) * 2f * PI.toFloat() + phase * 1.2f
                        drawLine(
                            color = Color(0x99FACC15),
                            start = Offset(w * 0.5f, h * 0.5f),
                            end = Offset(w * 0.5f + cos(a) * w, h * 0.5f + sin(a) * h),
                            strokeWidth = 1.6f
                        )
                    }
                }
                35 -> {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color(0xD8000000)),
                            center = Offset(w * 0.5f, h * 0.5f),
                            radius = w * 0.55f
                        )
                    )
                }
                36, 40 -> {
                    if (sid == 36 && vr == 3) {
                        drawCircle(CyanLaser, 5f, Offset(w * 0.38f, h * 0.42f))
                        drawCircle(CyanLaser, 5f, Offset(w * 0.62f, h * 0.42f))
                    } else if (sid == 36 && vr == 2) {
                        val bolt = Path().apply {
                            moveTo(w * 0.55f, 0f)
                            lineTo(w * 0.40f, h * 0.48f)
                            lineTo(w * 0.56f, h * 0.48f)
                            lineTo(w * 0.42f, h)
                        }
                        drawPath(bolt, Color(0xFF93C5FD), style = Stroke(2.8f))
                    } else {
                        val pulseR = h * (0.28f + 0.12f * abs(sinP))
                        drawCircle(tint, radius = pulseR, center = Offset(w * 0.5f, h * 0.52f), style = Stroke(3f))
                        drawCircle(ElectricBlue.copy(alpha = 0.5f), radius = pulseR * 1.25f, center = Offset(w * 0.5f, h * 0.52f), style = Stroke(2f))
                    }
                }
                39 -> {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color.Transparent, tint.copy(alpha = 0.65f), Color(0x99EF4444))),
                        radius = h * (0.44f + 0.08f * sinP),
                        center = Offset(w * 0.5f, h * (if (vr == 1) 0.80f else 0.52f))
                    )
                }
                42 -> {
                    if (vr == 1) {
                        drawLine(Color(0xFFEF4444), Offset(w * 0.38f, h * 0.42f), Offset(w, h * 0.58f), 3f)
                        drawLine(Color(0xFFEF4444), Offset(w * 0.62f, h * 0.42f), Offset(w, h * 0.52f), 3f)
                    } else {
                        val scanY = phase * h
                        drawLine(CyanLaser, Offset(0f, scanY), Offset(w, scanY), 3.2f)
                        drawRect(
                            brush = Brush.verticalGradient(listOf(Color.Transparent, CyanLaser.copy(alpha = 0.32f), Color.Transparent)),
                            topLeft = Offset(0f, (scanY - 12f).coerceAtLeast(0f)),
                            size = Size(w, 24f)
                        )
                    }
                }
                43 -> {
                    if (vr == 1) {
                        // Angel wings arcs
                        drawArc(Color(0xFFFFFBEB), 150f, 95f, false, Offset(w * 0.08f, h * 0.18f), Size(w * 0.38f, h * 0.55f), style = Stroke(3.5f))
                        drawArc(Color(0xFFFFFBEB), -65f, 95f, false, Offset(w * 0.54f, h * 0.18f), Size(w * 0.38f, h * 0.55f), style = Stroke(3.5f))
                    } else if (vr == 2) {
                        // Golden halo oval above head
                        drawOval(Color(0xFFFACC15), Offset(w * 0.28f, h * 0.12f), Size(w * 0.44f, h * 0.16f), style = Stroke(3.2f))
                    } else {
                        drawCircle(
                            brush = Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Magenta, Color.Red)),
                            radius = h * 0.42f,
                            center = Offset(w * 0.5f, h * 0.52f),
                            style = Stroke(4.5f)
                        )
                    }
                }
                48 -> {
                    drawRect(Color.White, topLeft = Offset(0f, 0f), size = Size(w, 4f))
                    drawRect(Color.White, topLeft = Offset(0f, 0f), size = Size(4f, h))
                    drawRect(Color.White, topLeft = Offset(w - 4f, 0f), size = Size(4f, h))
                    drawRect(Color.White, topLeft = Offset(0f, h - 11f), size = Size(w, 11f))
                }
                47 -> {
                    drawRect(Brush.linearGradient(listOf(Color(0x44F59E0B), Color(0x33A855F7), Color(0x4406B6D4))))
                }
                52 -> {
                    // Opening/Closing: Horizontal Open (0), Vertical Open (1), Blur Open (2), Curtain Open (3), TV Off (4)
                    val closed = (1f - abs(sinP)) * 0.42f
                    when (vr) {
                        0, 3 -> {
                            val col = if (vr == 3) Color(0xFF7F1D1D) else Color.Black
                            drawRect(col, Offset.Zero, Size(w * closed, h))
                            drawRect(col, Offset(w * (1f - closed), 0f), Size(w * closed, h))
                        }
                        1 -> {
                            drawRect(Color.Black, Offset.Zero, Size(w, h * closed))
                            drawRect(Color.Black, Offset(0f, h * (1f - closed)), Size(w, h * closed))
                        }
                        4 -> {
                            drawRect(Color.Black, Offset.Zero, Size(w, h * closed))
                            drawRect(Color.Black, Offset(0f, h * (1f - closed)), Size(w, h * closed))
                            drawLine(Color(0xFFBAE6FD), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 2.5f)
                        }
                        else -> drawRect(Color.White.copy(alpha = closed))
                    }
                }
                55 -> {
                    // Rain (0) & Snow (1)
                    if (vr == 0) {
                        for (i in 0..7) {
                            val rx = (i * 13f) % w
                            val ry = ((i * 9f + phase * h * 1.6f) % h)
                            drawLine(Color(0xCCBAE6FD), Offset(rx, ry), Offset(rx - 3f, ry + 11f), 1.6f)
                        }
                    } else {
                        for (i in 0..8) {
                            val sx = ((i * 15f + sinP * 6f) % w).coerceIn(0f, w)
                            val sy = ((i * 11f + phase * h) % h)
                            drawCircle(Color.White.copy(alpha = 0.85f), 2.6f, Offset(sx, sy))
                        }
                    }
                }
                56 -> {
                    // Fog (0) & Smoke (1)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)),
                        radius = w * 0.55f,
                        center = Offset(w * (0.3f + 0.4f * abs(sinP)), h * (if (vr == 1) 0.7f else 0.5f))
                    )
                }
                57 -> {
                    // Ripple / Water Ripple / Turbulence / Swirl
                    for (i in 1..3) {
                        drawCircle(
                            color = CyanLaser.copy(alpha = 0.55f / i),
                            radius = h * (0.14f * i + 0.08f * abs(sinP)),
                            center = Offset(w * 0.5f, h * 0.5f),
                            style = Stroke(1.8f)
                        )
                    }
                }
                58 -> {
                    // Butterfly / Dizzy Butterfly
                    val bx = w * (0.5f + 0.24f * cosP)
                    val by = h * (0.45f + 0.16f * sinP)
                    val wingW = 6f + 3f * abs(sin(rad * 3f))
                    drawOval(tint, Offset(bx - wingW - 1f, by - 5f), Size(wingW, 10f))
                    drawOval(tint, Offset(bx + 1f, by - 5f), Size(wingW, 10f))
                }
                59 -> {
                    when (vr) {
                        0 -> {
                            drawCircle(Color(0x6600E5FF), h * 0.25f, Offset(w * (0.4f - 0.1f * sinP), h * 0.5f))
                            drawCircle(Color(0x66EC4899), h * 0.25f, Offset(w * (0.6f + 0.1f * sinP), h * 0.5f))
                        }
                        1 -> {
                            drawCircle(tint, h * (0.20f + 0.22f * abs(sinP)), Offset(w * 0.5f, h * 0.5f), style = Stroke(2.8f))
                        }
                        2 -> {
                            drawCircle(Color(0x4438BDF8), h * 0.36f, Offset(w * (0.5f + 0.08f * sinP), h * 0.5f), style = Stroke(2.5f))
                        }
                        else -> {
                            for (i in 1..3) drawLine(CyanLaser.copy(alpha = 0.55f), Offset(w * i / 4f, 0f), Offset(w * i / 4f, h), 1f)
                            drawLine(Color(0xFFEC4899), Offset(0f, phase * h), Offset(w, phase * h), 2.2f)
                        }
                    }
                }
                60 -> {
                    if (vr == 0) {
                        val fy = h * 0.38f
                        drawLine(CyanLaser, Offset(0f, fy), Offset(w, fy), 3.4f)
                        drawCircle(Color.White.copy(alpha = 0.7f), 5f, Offset(w * (0.3f + 0.4f * abs(sinP)), fy))
                    } else {
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color(0x99FF5722), Color.Transparent)),
                            radius = w * 0.48f,
                            center = Offset(w * 0.65f, h * 0.36f)
                        )
                    }
                }
                61 -> {
                    if (vr == 0) {
                        drawRect(Brush.horizontalGradient(listOf(Color(0x663B0764), Color(0x77EF4444), Color(0x88FACC15))))
                    } else {
                        drawRect(Color(0x44EF4444))
                    }
                }
                62 -> {
                    if (vr == 0) {
                        drawRect(Color(0x990A2E7A))
                        drawRect(CyanLaser, Offset(w * 0.22f, h * 0.22f), Size(w * 0.56f, h * 0.56f), style = Stroke(2f))
                    } else {
                        drawRect(Color(0x77051B0B))
                        for (i in 0..5) {
                            val mx = (i * 15f) % w
                            val my = ((i * 11f + phase * h * 1.4f) % h)
                            drawLine(Color(0xFF22C55E), Offset(mx, my), Offset(mx, my + 12f), 2f)
                        }
                    }
                }
                63 -> {
                    if (vr == 0) {
                        drawRoundRect(CyanLaser.copy(alpha = 0.7f), Offset(2f, 2f), Size(w - 4f, h - 4f), CornerRadius(14f, 14f), style = Stroke(2.4f))
                    } else if (vr == 1) {
                        for (i in 1..3) drawCircle(tint.copy(alpha = 0.65f), h * (0.12f * i + 0.08f * abs(sinP)), Offset(w * 0.5f, h * 0.5f), style = Stroke(2f))
                    } else {
                        for (i in 1..4) drawLine(tint, Offset(w * i / 5f, h * 0.2f), Offset(w * i / 5f, h * (0.5f + 0.35f * abs(sinP))), 3f)
                    }
                }
                65 -> {
                    for (i in 0 until 12) {
                        val a = (i / 12f) * 2f * PI.toFloat() + phase * 0.4f
                        drawLine(Color.White.copy(alpha = 0.75f), Offset(w * 0.5f + cos(a) * w * 0.22f, h * 0.5f + sin(a) * h * 0.22f), Offset(w * 0.5f + cos(a) * w * 0.65f, h * 0.5f + sin(a) * h * 0.65f), 2f)
                    }
                }
                66 -> {
                    if (vr == 0) {
                        drawRect(Brush.linearGradient(listOf(Color(0x44000000), Color(0x66FACC15))))
                    } else {
                        drawRect(Brush.verticalGradient(listOf(Color(0x557C3AED), Color(0x55EC4899), Color(0x4400E5FF))))
                    }
                }
                67 -> {
                    val bandY = (phase * h) % h
                    drawRect(Color(0x88FF0055), topLeft = Offset(0f, bandY), size = Size(w, 6f))
                    drawRect(Color(0x8800E5FF), topLeft = Offset(5f, (bandY + h * 0.42f) % h), size = Size(w - 5f, 4f))
                    for (y in 0..h.toInt() step 5) {
                        drawLine(Color.Black.copy(alpha = 0.28f), Offset(0f, y.toFloat()), Offset(w, y.toFloat()), 1f)
                    }
                }
                68 -> {
                    val x1 = w * (0.25f + 0.5f * abs(sinP))
                    val x2 = w * (0.75f - 0.5f * abs(cosP))
                    drawLine(tint, Offset(x1, 0f), Offset(w - x1 * 0.4f, h), 3.2f)
                    drawLine(CyanLaser, Offset(x2, 0f), Offset(w * 0.4f + x2 * 0.4f, h), 2.8f)
                    for (i in 1..3) {
                        val gy = h * (0.62f + i * 0.11f)
                        drawLine(CyanLaser.copy(alpha = 0.55f), Offset(0f, gy), Offset(w, gy), 1f)
                    }
                }
                else -> Unit
            }
        }
    }
}

/**
 * Live animated mini-clip preview for [ClipAnimationPreset] (In / Out / Combo).
 */
@Composable
fun ClipAnimationVisualPreview(
    preset: ClipAnimationPreset,
    sampleBitmap: Bitmap?,
    phase: Float,
    modifier: Modifier = Modifier
) {
    val rad = (phase * 2f * PI).toFloat()
    val eased = (phase * 1.4f).coerceIn(0f, 1f)
    var tx = 0f
    var ty = 0f
    var sc = 1f
    var rot = 0f
    var alpha = 1f

    when (preset) {
        ClipAnimationPreset.NONE -> Unit
        ClipAnimationPreset.FADE_IN -> alpha = 0.15f + 0.85f * eased
        ClipAnimationPreset.ZOOM_IN -> sc = 0.55f + 0.45f * eased
        ClipAnimationPreset.SLIDE_LEFT_IN -> tx = (1f - eased) * 26f
        ClipAnimationPreset.SLIDE_UP_IN -> ty = (1f - eased) * 22f
        ClipAnimationPreset.SPIN_IN -> {
            rot = -(1f - eased) * 140f
            sc = 0.65f + 0.35f * eased
        }
        ClipAnimationPreset.SHAKE_IN -> tx = sin(rad * 4f) * 6f
        ClipAnimationPreset.ROCK_IN -> rot = sin(rad * 2f) * 10f
        ClipAnimationPreset.FADE_OUT -> alpha = 1f - 0.82f * eased
        ClipAnimationPreset.ZOOM_OUT -> sc = 1f - 0.42f * eased
        ClipAnimationPreset.SLIDE_RIGHT_OUT -> tx = eased * 26f
        ClipAnimationPreset.SPIN_OUT -> rot = eased * 140f
        ClipAnimationPreset.PENDULUM -> {
            rot = sin(rad) * 14f
            tx = sin(rad) * 5f
        }
        ClipAnimationPreset.BOUNCE_COMBO -> ty = -abs(sin(rad * 2f)) * 10f
        ClipAnimationPreset.DISTORT_ZOOM -> sc = 0.88f + 0.28f * abs(sin(rad * 2f))
        ClipAnimationPreset.SWAY_COMBO -> {
            rot = sin(rad * 2f) * 9f
            ty = cos(rad * 2f) * 4f
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0F18))
    ) {
        SampleMediaFrame(
            sampleBitmap = sampleBitmap,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = tx
                    translationY = ty
                    scaleX = sc
                    scaleY = sc
                    rotationZ = rot
                    this.alpha = alpha
                }
        )
    }
}

/**
 * Styled visual mini-clip preview for [ClipStylePreset].
 */
@Composable
fun ClipStyleVisualPreview(
    preset: ClipStylePreset,
    sampleBitmap: Bitmap?,
    modifier: Modifier = Modifier
) {
    val matrix: ColorMatrix? = remember(preset) {
        when (preset) {
            ClipStylePreset.NONE -> null
            ClipStylePreset.MANGA, ClipStylePreset.SKETCH -> ColorMatrix().apply { setToSaturation(0f) }
            ClipStylePreset.COMIC, ClipStylePreset.POP_ART -> ColorMatrix().apply { setToSaturation(1.65f) }
            ClipStylePreset.NEON_CYBER -> ColorMatrix(
                floatArrayOf(
                    1.15f, 0f, 0.25f, 0f, 8f,
                    0f, 0.95f, 0.2f, 0f, 0f,
                    0.2f, 0.15f, 1.35f, 0f, 18f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ClipStylePreset.OIL_PAINT -> ColorMatrix(
                floatArrayOf(
                    1.12f, 0.08f, 0f, 0f, 12f,
                    0.04f, 1.05f, 0.04f, 0f, 6f,
                    0f, 0.06f, 0.92f, 0f, 4f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ClipStylePreset.RETRO_POSTER -> ColorMatrix(
                floatArrayOf(
                    1.18f, 0.12f, 0f, 0f, 8f,
                    0f, 0.96f, 0.10f, 0f, 4f,
                    0.08f, 0.05f, 0.80f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ClipStylePreset.ZOOM_3D -> ColorMatrix().apply { setToSaturation(1.25f) }
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0F18))
    ) {
        SampleMediaFrame(
            sampleBitmap = sampleBitmap,
            colorFilter = matrix?.let { ColorFilter.colorMatrix(it) },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (preset == ClipStylePreset.ZOOM_3D) {
                        scaleX = 1.18f
                        scaleY = 1.18f
                    }
                }
        )
        if (preset == ClipStylePreset.RETRO_POSTER || preset == ClipStylePreset.COMIC || preset == ClipStylePreset.NEON_CYBER || preset == ClipStylePreset.POP_ART) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (preset) {
                    ClipStylePreset.RETRO_POSTER -> {
                        for (y in 0..size.height.toInt() step 4) {
                            drawLine(Color.Black.copy(alpha = 0.28f), Offset(0f, y.toFloat()), Offset(size.width, y.toFloat()), 1.2f)
                        }
                    }
                    ClipStylePreset.COMIC -> {
                        for (x in 6..size.width.toInt() step 10) {
                            for (y in 6..size.height.toInt() step 10) {
                                drawCircle(Color.Black.copy(alpha = 0.22f), 1.8f, Offset(x.toFloat(), y.toFloat()))
                            }
                        }
                    }
                    ClipStylePreset.POP_ART -> {
                        drawRect(Brush.linearGradient(listOf(Color(0x44FACC15), Color(0x44EC4899), Color(0x4400E5FF))))
                    }
                    ClipStylePreset.NEON_CYBER -> {
                        drawRect(Brush.linearGradient(listOf(Color(0x44EC4899), Color(0x4400E5FF))))
                    }
                    else -> Unit
                }
            }
        }
    }
}

/**
 * Real graded mini-clip preview for [ColorLutPreset] (and custom imported .cube LUTs).
 */
@Composable
fun LutVisualPreviewThumbnail(
    preset: ColorLutPreset,
    customLut: CustomCubeLutProfile?,
    sampleBitmap: Bitmap?,
    modifier: Modifier = Modifier
) {
    val colorMatrix: ColorMatrix? = remember(preset, customLut) {
        when (preset) {
            ColorLutPreset.NONE -> null
            ColorLutPreset.TEAL_ORANGE -> ColorMatrix(
                floatArrayOf(
                    1.18f, 0.08f, -0.05f, 0f, 8f,
                    -0.02f, 1.02f, 0.06f, 0f, 0f,
                    -0.08f, 0.14f, 1.15f, 0f, 6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorLutPreset.MOODY_DARK -> ColorMatrix(
                floatArrayOf(
                    0.85f, 0f, 0f, 0f, -14f,
                    0f, 0.88f, 0.04f, 0f, -12f,
                    0f, 0.06f, 0.96f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorLutPreset.WARM_VINTAGE -> ColorMatrix(
                floatArrayOf(
                    1.08f, 0.15f, 0.06f, 0f, 12f,
                    0.04f, 0.96f, 0.06f, 0f, 8f,
                    0.02f, 0.08f, 0.80f, 0f, 4f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorLutPreset.CRISP_VLOG -> ColorMatrix(
                floatArrayOf(
                    1.06f, 0f, 0f, 0f, 6f,
                    0f, 1.08f, 0.04f, 0f, 6f,
                    0f, 0.06f, 1.14f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorLutPreset.BW_NOIR -> ColorMatrix().apply { setToSaturation(0f) }
            ColorLutPreset.ANIME_VIBRANT -> ColorMatrix().apply { setToSaturation(1.65f) }
            ColorLutPreset.GOLDEN_HOUR -> ColorMatrix(
                floatArrayOf(
                    1.22f, 0.10f, 0f, 0f, 12f,
                    0.04f, 1.06f, 0f, 0f, 6f,
                    0f, 0f, 0.76f, 0f, -10f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorLutPreset.KODAK_2383 -> ColorMatrix(
                floatArrayOf(
                    1.14f, 0.06f, -0.04f, 0f, 6f,
                    0.02f, 1.06f, 0.04f, 0f, 4f,
                    -0.06f, 0.08f, 1.08f, 0f, -2f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorLutPreset.ARRI_REC709 -> ColorMatrix(
                floatArrayOf(
                    1.06f, 0.04f, 0f, 0f, 4f,
                    0f, 1.03f, 0.02f, 0f, 2f,
                    0f, 0.02f, 0.96f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorLutPreset.BLEACH_BYPASS -> ColorMatrix(
                floatArrayOf(
                    0.56f, 0.42f, 0.10f, 0f, -8f,
                    0.20f, 0.74f, 0.14f, 0f, -8f,
                    0.18f, 0.44f, 0.50f, 0f, -4f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorLutPreset.CYBERPUNK_NEON -> ColorMatrix(
                floatArrayOf(
                    1.22f, -0.04f, 0.16f, 0f, 6f,
                    -0.02f, 0.96f, 0.18f, 0f, 2f,
                    0.14f, 0.06f, 1.24f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorLutPreset.MATTE_CREAM -> ColorMatrix(
                floatArrayOf(
                    0.96f, 0.06f, 0.02f, 0f, 14f,
                    0.02f, 0.92f, 0.04f, 0f, 12f,
                    0f, 0.04f, 0.84f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorLutPreset.CUSTOM_CUBE -> {
                val rGain = ((customLut?.redCurve?.y2 ?: 0.5f) * 2f).coerceIn(0.6f, 1.5f)
                val gGain = ((customLut?.greenCurve?.y2 ?: 0.5f) * 2f).coerceIn(0.6f, 1.5f)
                val bGain = ((customLut?.blueCurve?.y2 ?: 0.5f) * 2f).coerceIn(0.6f, 1.5f)
                ColorMatrix(
                    floatArrayOf(
                        rGain, 0f, 0f, 0f, 0f,
                        0f, gGain, 0f, 0f, 0f,
                        0f, 0f, bGain, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF0A0F18))
    ) {
        SampleMediaFrame(
            sampleBitmap = sampleBitmap,
            colorFilter = colorMatrix?.let { ColorFilter.colorMatrix(it) },
            modifier = Modifier.fillMaxSize()
        )
        // Subtle grade swatch ribbon along bottom edge
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(3.dp)
                .background(Brush.horizontalGradient(listOf(Color(preset.swatchA), Color(preset.swatchB))))
        )
    }
}

/**
 * Real graded mini-clip preview for [ColorFilterPreset].
 */
@Composable
fun ColorFilterVisualPreview(
    preset: ColorFilterPreset,
    sampleBitmap: Bitmap?,
    modifier: Modifier = Modifier
) {
    val cm = remember(preset) {
        when (preset) {
            ColorFilterPreset.ORIGINAL -> null
            ColorFilterPreset.CINEMATIC -> ColorMatrix(
                floatArrayOf(
                    1.14f, 0.06f, 0f, 0f, 6f,
                    0f, 1.02f, 0.04f, 0f, 0f,
                    0f, 0.05f, 0.90f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorFilterPreset.TEAL_ORANGE -> ColorMatrix(
                floatArrayOf(
                    1.18f, 0.08f, -0.04f, 0f, 8f,
                    0f, 1.02f, 0.06f, 0f, 0f,
                    -0.06f, 0.14f, 1.16f, 0f, 6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorFilterPreset.NOIR -> ColorMatrix().apply { setToSaturation(0f) }
            ColorFilterPreset.VINTAGE -> ColorMatrix(
                floatArrayOf(
                    1.08f, 0.14f, 0.04f, 0f, 12f,
                    0.04f, 0.96f, 0.04f, 0f, 6f,
                    0f, 0.06f, 0.78f, 0f, -4f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorFilterPreset.VIBRANT -> ColorMatrix().apply { setToSaturation(1.55f) }
            ColorFilterPreset.WARM_SUNSET -> ColorMatrix(
                floatArrayOf(
                    1.24f, 0.08f, 0f, 0f, 12f,
                    0.04f, 1.02f, 0f, 0f, 4f,
                    0f, 0f, 0.78f, 0f, -10f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorFilterPreset.CYBER_NEON -> ColorMatrix(
                floatArrayOf(
                    1.12f, 0f, 0.22f, 0f, 4f,
                    0f, 0.94f, 0.18f, 0f, 0f,
                    0.22f, 0.14f, 1.32f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ColorFilterPreset.COOL_SLATE -> ColorMatrix(
                floatArrayOf(
                    0.86f, 0f, 0f, 0f, -4f,
                    0f, 1.00f, 0.08f, 0f, 2f,
                    0f, 0.12f, 1.22f, 0f, 12f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        }
    }
    SampleMediaFrame(
        sampleBitmap = sampleBitmap,
        colorFilter = cm?.let { ColorFilter.colorMatrix(it) },
        modifier = modifier
    )
}

/**
 * Live visual preview card for 1-click Viral Text Templates so users see the exact text look
 * (yellow reels caption, cinematic minimal, neon cyber, podcast box, 3D retro pop) before adding.
 */
@Composable
fun TextTemplateVisualCard(
    templateId: String,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(86.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(StudioCard)
            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(5.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xFF0A0F1A))
        ) {
            when (templateId) {
                "reels_yellow" -> {
                    Text(
                        text = "VIRAL",
                        style = TextStyle(
                            color = Color(0xFFFACC15),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            shadow = Shadow(Color.Black, Offset(2f, 2f), 4f)
                        )
                    )
                }
                "cinema_minimal" -> {
                    Text(
                        text = "CINEMA",
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 2.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
                "neon_cyber" -> {
                    Text(
                        text = "CYBER",
                        style = TextStyle(
                            brush = Brush.horizontalGradient(listOf(Color(0xFF00F5FF), Color(0xFFFF00E5))),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            shadow = Shadow(Color(0xFF00F5FF), Offset(0f, 0f), 10f)
                        )
                    )
                }
                "podcast_box" -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF1D4ED8))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "PODCAST",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                else -> {
                    // retro_3d
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "POP 3D",
                            color = Color(0xFF9F1239),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.graphicsLayer { translationX = 2.5f; translationY = 2.5f }
                        )
                        Text(
                            text = "POP 3D",
                            color = Color(0xFFFDE047),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Live visual preview card for After Effects Premium Text FX Presets showing real 3-stop gradients,
 * 3D depth extrusion, neon saber glow, glassmorphism card, and glitch split.
 */
@Composable
fun AeTextPresetVisualCard(
    preset: AeTextPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(86.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) VioletEffect.copy(alpha = 0.24f) else StudioCard)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) CyanLaser else StudioBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(5.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(
                    if (preset == AeTextPreset.GLASSMORPHISM) {
                        Brush.linearGradient(listOf(Color(0xFF1E3A8A), Color(0xFF7C3AED)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFF0A0E17), Color(0xFF141B29)))
                    }
                )
        ) {
            if (preset == AeTextPreset.GLASSMORPHISM) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                        .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("GLASS", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            } else if (preset == AeTextPreset.CYBERPUNK_GLITCH) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Aa", color = Color(0xFFFF0055), fontSize = 18.sp, fontWeight = FontWeight.Black, modifier = Modifier.graphicsLayer { translationX = -2.5f })
                    Text("Aa", color = Color(0xFF00FFE7), fontSize = 18.sp, fontWeight = FontWeight.Black, modifier = Modifier.graphicsLayer { translationX = 2.5f })
                    Text("Aa", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                }
            } else if (preset == AeTextPreset.NONE) {
                Text("Aa", color = TextSecondary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            } else {
                Box(contentAlignment = Alignment.Center) {
                    if (preset.extrusionDepth > 0f) {
                        Text(
                            text = "Aa",
                            color = Color(preset.extrusionColorHex),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.graphicsLayer { translationX = 2.5f; translationY = 2.5f }
                        )
                    }
                    Text(
                        text = "Aa",
                        style = TextStyle(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color(preset.rampStartHex),
                                    Color(preset.rampMidHex),
                                    Color(preset.rampEndHex)
                                )
                            ),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            shadow = Shadow(
                                color = Color(preset.glowColorHex).copy(alpha = preset.glowIntensity.coerceIn(0.25f, 1f)),
                                offset = Offset.Zero,
                                blurRadius = 10f
                            )
                        )
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = preset.displayName,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) CyanLaser else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Live visual preview card for [TextBubblePreset] showing the actual bubble shape around "Aa".
 */
@Composable
fun TextBubbleVisualCard(
    preset: TextBubblePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(74.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) ElectricBlue.copy(alpha = 0.22f) else StudioCard)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) CyanLaser else StudioBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(5.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0A0F1A))
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                val w = size.width
                val h = size.height
                when (preset) {
                    TextBubblePreset.NONE -> Unit
                    TextBubblePreset.SPEECH_BUBBLE -> {
                        drawRoundRect(Color.White, cornerRadius = CornerRadius(8f, 8f), size = Size(w, h * 0.78f))
                    }
                    TextBubblePreset.COMIC_CLOUD -> {
                        drawRoundRect(Color(0xFFFACC15), cornerRadius = CornerRadius(10f, 10f))
                        drawRoundRect(Color(0xFFEF4444), cornerRadius = CornerRadius(10f, 10f), style = Stroke(2.2f))
                    }
                    TextBubblePreset.NEON_PILL -> {
                        drawRoundRect(CyanLaser, cornerRadius = CornerRadius(h, h), style = Stroke(2.2f))
                    }
                    TextBubblePreset.BRUSH_BANNER -> {
                        drawRect(Color(0xFFF97316), topLeft = Offset(1f, h * 0.16f), size = Size(w - 2f, h * 0.68f))
                    }
                    TextBubblePreset.TAG_BADGE -> {
                        drawRoundRect(Color(0xFFEC4899), cornerRadius = CornerRadius(6f, 6f))
                    }
                    TextBubblePreset.CINEMA_BAR -> {
                        drawRect(Color.Black, topLeft = Offset(0f, h * 0.16f), size = Size(w, h * 0.68f))
                        drawLine(Color(0xFFFACC15), Offset(0f, h * 0.16f), Offset(w, h * 0.16f), 1.5f)
                        drawLine(Color(0xFFFACC15), Offset(0f, h * 0.84f), Offset(w, h * 0.84f), 1.5f)
                    }
                    TextBubblePreset.RIBBON -> {
                        drawRect(Color(0xFF6366F1), topLeft = Offset(0f, h * 0.18f), size = Size(w, h * 0.64f))
                        drawLine(Color(0xFFE0E7FF), Offset(0f, h * 0.24f), Offset(w, h * 0.24f), 1f)
                        drawLine(Color(0xFFE0E7FF), Offset(0f, h * 0.76f), Offset(w, h * 0.76f), 1f)
                    }
                }
            }
            val textColor = when (preset) {
                TextBubblePreset.SPEECH_BUBBLE, TextBubblePreset.COMIC_CLOUD -> Color(0xFF0F172A)
                else -> Color.White
            }
            Text("Aa", color = textColor, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = preset.displayName,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = if (selected) CyanLaser else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Live animated mini-preview card for After Effects Kinetic Text Animators.
 */
@Composable
fun AeKineticAnimatorVisualCard(
    animator: AeKineticAnimator,
    selected: Boolean,
    phase: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rad = (phase * 2f * PI).toFloat()
    val sampleWord = when (animator) {
        AeKineticAnimator.TYPEWRITER -> {
            val full = "TITLE"
            val count = ((phase * (full.length + 1)).toInt()).coerceIn(1, full.length)
            full.take(count) + if (phase < 0.9f) "|" else ""
        }
        AeKineticAnimator.DECODER_SCRAMBLE -> {
            val pool = listOf("X9#K!", "T7%L#", "TI2L*", "TITL@", "TITLE")
            pool[((phase * pool.size).toInt()).coerceIn(0, pool.lastIndex)]
        }
        else -> "TITLE"
    }
    val sc = when (animator) {
        AeKineticAnimator.BOUNCE_POP -> 0.78f + 0.30f * abs(sin(rad * 2f))
        else -> 1f
    }
    val ty = when (animator) {
        AeKineticAnimator.WAVE_FLOAT -> sin(rad * 2f) * 5f
        AeKineticAnimator.BOUNCE_POP -> -abs(sin(rad * 2f)) * 5f
        else -> 0f
    }
    val tx = when (animator) {
        AeKineticAnimator.GLITCH_BURST -> if (phase in 0.35f..0.55f) sin(rad * 12f) * 6f else 0f
        else -> 0f
    }
    val rotY = when (animator) {
        AeKineticAnimator.FLIP_3D_CASCADE -> sin(rad) * 55f
        else -> 0f
    }
    val letterSp = when (animator) {
        AeKineticAnimator.TRACKING_EXPAND -> (0.5f + abs(sin(rad)) * 4.5f).sp
        else -> 0.5.sp
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(82.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) VioletEffect.copy(alpha = 0.24f) else StudioCard)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) VioletEffect else StudioBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(5.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0A0F1A))
        ) {
            Text(
                text = sampleWord,
                color = if (animator == AeKineticAnimator.GLITCH_BURST && phase in 0.35f..0.55f) CyanLaser else Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = letterSp,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    scaleX = sc
                    scaleY = sc
                    translationX = tx
                    translationY = ty
                    rotationY = rotY
                }
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = animator.displayName,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = if (selected) CyanLaser else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Live animated mini-preview card for In/Out [TextAnimationPreset] and [TextLoopAnimation].
 */
@Composable
fun TextAnimationVisualCard(
    label: String,
    selected: Boolean,
    accent: Color,
    phase: Float,
    inOutPreset: TextAnimationPreset? = null,
    loopPreset: TextLoopAnimation? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rad = (phase * 2f * PI).toFloat()
    val p = (phase * 1.35f).coerceIn(0f, 1f)
    var tx = 0f
    var ty = 0f
    var sc = 1f
    var alpha = 1f
    var textShown = "Aa"

    if (inOutPreset != null) {
        when (inOutPreset) {
            TextAnimationPreset.NONE -> Unit
            TextAnimationPreset.FADE -> alpha = 0.15f + 0.85f * p
            TextAnimationPreset.POP_SCALE -> sc = 0.55f + 0.55f * abs(sin(rad))
            TextAnimationPreset.SLIDE_UP -> ty = (1f - p) * 14f
            TextAnimationPreset.SLIDE_DOWN -> ty = -(1f - p) * 14f
            TextAnimationPreset.SLIDE_LEFT -> tx = (1f - p) * 18f
            TextAnimationPreset.SLIDE_RIGHT -> tx = -(1f - p) * 18f
            TextAnimationPreset.TYPEWRITER -> {
                val full = "Text"
                textShown = full.take(((phase * 4f).toInt() + 1).coerceIn(1, 4))
            }
            TextAnimationPreset.BLUR_REVEAL -> {
                alpha = 0.25f + 0.75f * p
                sc = 1.20f - 0.20f * p
            }
            TextAnimationPreset.GLITCH -> tx = if (phase in 0.4f..0.58f) sin(rad * 12f) * 5f else 0f
            TextAnimationPreset.ZOOM_OUT -> sc = 1.40f - 0.40f * p
        }
    } else if (loopPreset != null) {
        when (loopPreset) {
            TextLoopAnimation.NONE -> Unit
            TextLoopAnimation.PULSE -> sc = 0.88f + 0.22f * abs(sin(rad * 2f))
            TextLoopAnimation.FLOAT -> ty = sin(rad * 2f) * 5f
            TextLoopAnimation.WAVE -> {
                ty = sin(rad * 2f) * 4f
                tx = cos(rad * 2f) * 3f
            }
            TextLoopAnimation.SHAKE -> tx = sin(rad * 6f) * 5f
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(72.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else StudioCard)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else StudioBorder, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(5.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0A0F1A))
        ) {
            Text(
                text = textShown,
                color = if (selected) accent else Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    translationX = tx
                    translationY = ty
                    scaleX = sc
                    scaleY = sc
                    this.alpha = alpha
                }
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = if (selected) accent else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
