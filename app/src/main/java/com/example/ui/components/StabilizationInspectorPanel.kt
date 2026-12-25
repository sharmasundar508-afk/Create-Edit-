package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.VideoStable
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.media.StabilizationTrajectoryMath
import com.example.model.ClipSegment
import com.example.model.StabilizationConfig
import com.example.model.StabilizationPreset
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.TealTransition
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun StabilizationInspectorPanelContent(
    clip: ClipSegment,
    clipRelativePlayheadMs: Long,
    isAnalyzing: Boolean,
    analysisProgress: Float,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (StabilizationPreset) -> Unit,
    onStrengthChange: (Float) -> Unit,
    onCropMarginChange: (Float) -> Unit,
    onToggleHorizonLock: (Boolean) -> Unit,
    onReanalyze: () -> Unit
) {
    if (clip.isImage) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.VideoStable,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = clip.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.stab_image_unsupported),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
        return
    }

    val config = clip.stabilization
    val zoomFactor = StabilizationTrajectoryMath.computeRequiredZoomFactor(config)
    val reductionPct = if (config.enabled) {
        StabilizationTrajectoryMath.estimateShakeReductionPercent(config)
    } else 0

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Master Toggle Card with Telemetry & Live Analysis Progress
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (config.enabled) {
                        Brush.horizontalGradient(
                            listOf(TealTransition.copy(alpha = 0.16f), StudioElevated)
                        )
                    } else {
                        Brush.horizontalGradient(listOf(StudioElevated, StudioCard))
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (config.enabled) TealTransition.copy(alpha = 0.7f) else StudioBorder,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (config.enabled) TealTransition.copy(alpha = 0.24f) else StudioCard
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VideoStable,
                            contentDescription = null,
                            tint = if (config.enabled) TealTransition else TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = clip.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                isAnalyzing -> stringResource(R.string.stab_analyzing)
                                config.enabled -> "Active • -$reductionPct% Shake • ${String.format(Locale.US, "%.2fx", zoomFactor)} Zoom"
                                else -> stringResource(R.string.stab_subtitle)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isAnalyzing -> CyanAccentText
                                config.enabled -> EmeraldChroma
                                else -> TextMuted
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Switch(
                    checked = config.enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = TealTransition,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = StudioCard
                    ),
                    modifier = Modifier.testTag("stabilize_toggle_switch")
                )
            }

            if (isAnalyzing) {
                LinearProgressIndicator(
                    progress = { analysisProgress.coerceIn(0.05f, 1f) },
                    color = CyanLaser,
                    trackColor = StudioCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .testTag("stabilize_analysis_progress")
                )
            }
        }

        if (config.enabled) {
            // Shake Waveform Visualization (Raw Camera Shake vs. Smoothed Glide Path)
            StabilizationMotionGraphCard(
                clip = clip,
                config = config,
                clipRelativePlayheadMs = clipRelativePlayheadMs,
                reductionPct = reductionPct,
                zoomFactor = zoomFactor,
                isAnalyzing = isAnalyzing,
                onReanalyze = onReanalyze
            )

            // One-Tap Stabilization Presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StabilizationPreset.entries.forEach { preset ->
                    val isSelected = config.preset == preset
                    Column(
                        modifier = Modifier
                            .width(106.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) TealTransition.copy(alpha = 0.22f) else StudioElevated
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) TealTransition else StudioBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectPreset(preset) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("stabilize_preset_${preset.id}")
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) TealTransition else TextPrimary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${(preset.strength * 100).roundToInt()}% • ${(preset.maxCropFraction * 100).roundToInt()}% crop",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }

            // Smoothness Strength Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.stab_strength_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "${(config.strength * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = TealTransition,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = config.strength,
                    onValueChange = onStrengthChange,
                    valueRange = 0.10f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = TealTransition,
                        activeTrackColor = TealTransition,
                        inactiveTrackColor = StudioCard
                    ),
                    modifier = Modifier.testTag("stabilize_strength_slider")
                )
            }

            // Border-Safe Crop Margin Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.stab_crop_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "${(config.maxCropFraction * 100f).roundToInt()}% (Auto ${String.format(Locale.US, "%.2fx", zoomFactor)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccentText,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = config.maxCropFraction,
                    onValueChange = onCropMarginChange,
                    valueRange = 0.04f..0.20f,
                    colors = SliderDefaults.colors(
                        thumbColor = CyanLaser,
                        activeTrackColor = CyanLaser,
                        inactiveTrackColor = StudioCard
                    ),
                    modifier = Modifier.testTag("stabilize_crop_slider")
                )
            }

            // Horizon Roll Lock Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Straighten,
                        contentDescription = null,
                        tint = if (config.lockHorizon) CyanAccentText else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.stab_horizon_lock),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Corrects rotational tilt jitter alongside X/Y shake",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
                Switch(
                    checked = config.lockHorizon,
                    onCheckedChange = onToggleHorizonLock,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = TealTransition,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = StudioCard
                    ),
                    modifier = Modifier.testTag("stabilize_horizon_lock_switch")
                )
            }
        }
    }
}

@Composable
private fun StabilizationMotionGraphCard(
    clip: ClipSegment,
    config: StabilizationConfig,
    clipRelativePlayheadMs: Long,
    reductionPct: Int,
    zoomFactor: Float,
    isAnalyzing: Boolean,
    onReanalyze: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioObsidian)
            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CenterFocusStrong,
                    contentDescription = null,
                    tint = TealTransition,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Motion Track • ${config.samples.size} frames",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = "-$reductionPct%",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldChroma,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onReanalyze,
                enabled = !isAnalyzing,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(30.dp)
                    .testTag("stabilize_reanalyze_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.stab_reanalyze),
                    tint = CyanAccentText,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.stab_reanalyze),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(StudioCard.copy(alpha = 0.55f))
                .testTag("stabilize_motion_graph")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val midY = h * 0.5f

                // Horizon baseline
                drawLine(
                    color = StudioBorder.copy(alpha = 0.7f),
                    start = Offset(0f, midY),
                    end = Offset(w, midY),
                    strokeWidth = 1.2f
                )

                val samples = config.samples
                val spanMs = (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(400L)

                if (samples.size >= 2) {
                    val rawPath = Path()
                    val smoothPath = Path()
                    val maxMag = samples.maxOfOrNull {
                        hypot(it.shakeX.toDouble(), it.shakeY.toDouble()).toFloat()
                    }?.coerceAtLeast(0.015f) ?: 0.04f

                    samples.forEachIndexed { idx, s ->
                        val frac = ((s.timeMs - clip.trimStartMs).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)
                        val x = frac * w
                        val signedRaw = ((s.shakeX + s.shakeY) / (maxMag * 1.6f)).coerceIn(-1f, 1f)
                        val rawY = midY - signedRaw * (h * 0.40f)
                        val residualScale = (1f - config.strength * 0.85f).coerceIn(0.08f, 1f)
                        val smoothY = midY - signedRaw * residualScale * (h * 0.40f)

                        if (idx == 0) {
                            rawPath.moveTo(x, rawY)
                            smoothPath.moveTo(x, smoothY)
                        } else {
                            rawPath.lineTo(x, rawY)
                            smoothPath.lineTo(x, smoothY)
                        }
                    }

                    drawPath(
                        path = rawPath,
                        color = AmberSpeed.copy(alpha = 0.65f),
                        style = Stroke(
                            width = 2.0f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                        )
                    )
                    drawPath(
                        path = smoothPath,
                        color = TealTransition,
                        style = Stroke(width = 2.6f)
                    )
                } else {
                    // Subtle steady baseline when clip had minimal frame-to-frame jitter
                    drawLine(
                        color = TealTransition,
                        start = Offset(0f, midY),
                        end = Offset(w, midY),
                        strokeWidth = 2.4f
                    )
                }

                // Current playhead indicator inside the clip
                val playFrac = (clipRelativePlayheadMs.toFloat() / clip.editedDurationMs.coerceAtLeast(300L).toFloat())
                    .coerceIn(0f, 1f)
                val px = playFrac * w
                drawLine(
                    color = CyanLaser,
                    start = Offset(px, 0f),
                    end = Offset(px, h),
                    strokeWidth = 2.2f
                )
            }
        }

        // Compact legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "--- Raw Shake",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberSpeed
                )
                Text(
                    text = "── Stabilized",
                    style = MaterialTheme.typography.labelSmall,
                    color = TealTransition
                )
            }
            Text(
                text = "Auto Zoom ${String.format(Locale.US, "%.2fx", zoomFactor)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}
