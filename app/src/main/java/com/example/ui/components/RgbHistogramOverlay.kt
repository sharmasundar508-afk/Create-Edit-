package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ColorGradingConfig
import com.example.ui.theme.CyanLaser
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private enum class VideoScopeMode(val tag: String, val label: String) {
    HISTOGRAM("RGB", "RGB"),
    WAVEFORM("WAVE", "IRE"),
    VECTORSCOPE("VEC", "VEC")
}

/**
 * Interactive 3-Mode Pro Video Scope overlay shown at Bottom-Start of the video canvas ONLY when
 * toggled on inside Color Grading Studio:
 * - RGB: Red/Green/Blue tone distribution
 * - IRE: Horizontal-scanline Luma Waveform (0-100 IRE)
 * - VEC: Cb/Cr Vectorscope with broadcast 123-deg Skin-Tone I-Line reticle
 */
@Composable
fun CompactRgbHistogramOverlay(
    thumbnail: Bitmap?,
    gradingConfig: ColorGradingConfig,
    modifier: Modifier = Modifier
) {
    var scopeMode by remember { mutableStateOf(VideoScopeMode.HISTOGRAM) }

    val analysis = remember(thumbnail, gradingConfig) {
        analyzeGradedFrameForScopes(thumbnail, gradingConfig)
    }

    Column(
        modifier = modifier
            .size(width = 148.dp, height = 90.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.78f))
            .border(1.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(6.dp)
            .testTag("rgb_histogram_overlay")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (scopeMode) {
                    VideoScopeMode.HISTOGRAM -> "RGB"
                    VideoScopeMode.WAVEFORM -> "WAVE IRE"
                    VideoScopeMode.VECTORSCOPE -> "VECTOR"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = CyanLaser
            )
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                VideoScopeMode.entries.forEach { mode ->
                    val selected = mode == scopeMode
                    Text(
                        text = mode.label,
                        fontSize = 7.5.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (selected) Color(0xFF041016) else Color(0xFF94A3B8),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) CyanLaser else Color(0xFF1E293B))
                            .clickable { scopeMode = mode }
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                            .testTag("scope_mode_${mode.tag.lowercase()}")
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (scopeMode) {
                    VideoScopeMode.HISTOGRAM -> {
                        val n = analysis.redBins.size
                        if (n < 2) return@Canvas
                        val stepX = size.width / (n - 1).toFloat()
                        val h = size.height

                        fun drawChannel(values: FloatArray, color: Color) {
                            val path = Path().apply {
                                moveTo(0f, h)
                                for (i in 0 until n) {
                                    val x = i * stepX
                                    val y = h - (values[i].coerceIn(0f, 1f) * h)
                                    lineTo(x, y)
                                }
                                lineTo(size.width, h)
                                close()
                            }
                            drawPath(path, color = color.copy(alpha = 0.35f))
                            for (i in 0 until n - 1) {
                                drawLine(
                                    color = color.copy(alpha = 0.85f),
                                    start = Offset(i * stepX, h - values[i] * h),
                                    end = Offset((i + 1) * stepX, h - values[i + 1] * h),
                                    strokeWidth = 1.4f
                                )
                            }
                        }

                        drawChannel(analysis.redBins, Color(0xFFEF4444))
                        drawChannel(analysis.greenBins, Color(0xFF22C55E))
                        drawChannel(analysis.blueBins, Color(0xFF38BDF8))
                    }

                    VideoScopeMode.WAVEFORM -> {
                        // 25 / 50 / 75 IRE horizontal graticules
                        listOf(0.25f, 0.50f, 0.75f).forEach { ire ->
                            val gy = size.height * (1f - ire)
                            drawLine(
                                color = Color(0xFF334155),
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 0.8f
                            )
                        }
                        val cols = analysis.waveformCols
                        val rows = analysis.waveformRows
                        val cellW = size.width / cols.toFloat()
                        val cellH = size.height / rows.toFloat()
                        for (cx in 0 until cols) {
                            for (ry in 0 until rows) {
                                val intensity = analysis.waveformGrid[cx * rows + ry]
                                if (intensity > 0.04f) {
                                    val drawY = size.height - ((ry + 0.5f) * cellH)
                                    drawCircle(
                                        color = Color(0xFF34D399).copy(alpha = (intensity * 0.95f).coerceIn(0.18f, 1f)),
                                        radius = max(1.1f, min(cellW, cellH) * 0.55f),
                                        center = Offset((cx + 0.5f) * cellW, drawY)
                                    )
                                }
                            }
                        }
                    }

                    VideoScopeMode.VECTORSCOPE -> {
                        val radius = (min(size.width, size.height) * 0.46f).coerceAtLeast(8f)
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        drawCircle(
                            color = Color(0xFF334155),
                            radius = radius,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1f)
                        )
                        drawCircle(
                            color = Color(0xFF1E293B),
                            radius = radius * 0.5f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 0.8f)
                        )
                        drawLine(Color(0xFF334155), Offset(cx - radius, cy), Offset(cx + radius, cy), 0.7f)
                        drawLine(Color(0xFF334155), Offset(cx, cy - radius), Offset(cx, cy + radius), 0.7f)

                        // Broadcast 123 deg Skin-Tone I-Line (upper-left quadrant on Cb/Cr vectorscope)
                        val skinRad = Math.toRadians(-123.0)
                        drawLine(
                            color = Color(0xFFFBBF24).copy(alpha = 0.65f),
                            start = Offset(cx, cy),
                            end = Offset(
                                cx + (cos(skinRad) * radius).toFloat(),
                                cy + (sin(skinRad) * radius).toFloat()
                            ),
                            strokeWidth = 1.1f
                        )

                        analysis.vectorSamples.forEach { pt ->
                            val px = cx + pt.cb * radius * 1.85f
                            val py = cy - pt.cr * radius * 1.85f
                            drawCircle(
                                color = Color(pt.argb).copy(alpha = 0.85f),
                                radius = 1.6f,
                                center = Offset(
                                    px.coerceIn(cx - radius, cx + radius),
                                    py.coerceIn(cy - radius, cy + radius)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

internal data class VectorDot(val cb: Float, val cr: Float, val argb: Int)

internal data class ScopeAnalysisData(
    val redBins: FloatArray,
    val greenBins: FloatArray,
    val blueBins: FloatArray,
    val waveformCols: Int,
    val waveformRows: Int,
    val waveformGrid: FloatArray,
    val vectorSamples: List<VectorDot>
)

internal fun analyzeGradedFrameForScopes(
    bitmap: Bitmap?,
    config: ColorGradingConfig
): ScopeAnalysisData {
    val count = 24
    val rBins = FloatArray(count)
    val gBins = FloatArray(count)
    val bBins = FloatArray(count)
    val cols = 28
    val rows = 16
    val waveGrid = FloatArray(cols * rows)
    val vectorDots = ArrayList<VectorDot>(160)

    if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
        return ScopeAnalysisData(rBins, gBins, bBins, cols, rows, waveGrid, vectorDots)
    }

    val expGain = 2.0.pow(config.exposure.toDouble()).toFloat()
    val contrastFactor = 1f + config.contrast * 0.75f
    val satFactor = 1f + config.saturation
    val stepX = max(1, bitmap.width / cols)
    val stepY = max(1, bitmap.height / 18)
    var y = 0
    while (y < bitmap.height) {
        var x = 0
        while (x < bitmap.width) {
            val px = bitmap.getPixel(x, y)
            var r = (((px shr 16) and 0xFF) / 255f) * expGain + config.brightness * 0.35f + config.temperature * 0.14f
            var g = (((px shr 8) and 0xFF) / 255f) * expGain + config.brightness * 0.35f - config.tint * 0.08f
            var b = ((px and 0xFF) / 255f) * expGain + config.brightness * 0.35f - config.temperature * 0.14f
            r = ((r - 0.5f) * contrastFactor + 0.5f)
            g = ((g - 0.5f) * contrastFactor + 0.5f)
            b = ((b - 0.5f) * contrastFactor + 0.5f)
            val luma = (0.2126f * r + 0.7152f * g + 0.0722f * b).coerceIn(0f, 1f)
            r = (luma + (r - luma) * satFactor).coerceIn(0f, 1f)
            g = (luma + (g - luma) * satFactor).coerceIn(0f, 1f)
            b = (luma + (b - luma) * satFactor).coerceIn(0f, 1f)

            rBins[(r * (count - 1)).toInt()] += 1f
            gBins[(g * (count - 1)).toInt()] += 1f
            bBins[(b * (count - 1)).toInt()] += 1f

            val wx = ((x.toFloat() / bitmap.width.toFloat()) * cols).toInt().coerceIn(0, cols - 1)
            val wy = (luma * (rows - 1)).toInt().coerceIn(0, rows - 1)
            waveGrid[wx * rows + wy] += 1f

            if (vectorDots.size < 180) {
                val cb = (-0.1687f * r - 0.3313f * g + 0.5f * b).coerceIn(-0.5f, 0.5f)
                val cr = (0.5f * r - 0.4187f * g - 0.0813f * b).coerceIn(-0.5f, 0.5f)
                val dotArgb = (0xFF shl 24) or
                    (((r * 255f).toInt().coerceIn(0, 255)) shl 16) or
                    (((g * 255f).toInt().coerceIn(0, 255)) shl 8) or
                    ((b * 255f).toInt().coerceIn(0, 255))
                vectorDots.add(VectorDot(cb = cb, cr = cr, argb = dotArgb))
            }

            x += stepX
        }
        y += stepY
    }

    val maxVal = max(1f, max(rBins.maxOrNull() ?: 1f, max(gBins.maxOrNull() ?: 1f, bBins.maxOrNull() ?: 1f)))
    for (i in 0 until count) {
        rBins[i] /= maxVal
        gBins[i] /= maxVal
        bBins[i] /= maxVal
    }
    val maxWave = max(1f, waveGrid.maxOrNull() ?: 1f)
    for (i in waveGrid.indices) {
        waveGrid[i] /= maxWave
    }
    return ScopeAnalysisData(rBins, gBins, bBins, cols, rows, waveGrid, vectorDots)
}
