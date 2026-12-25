package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.media.QualityEnhanceMath
import com.example.model.ClipSegment
import com.example.model.QualityEnhanceConfig
import com.example.model.QualityEnhancePreset
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun QualityEnhanceInspectorPanel(
    clip: ClipSegment?,
    clipCount: Int,
    autoEnhanceExport: Boolean,
    onSelectPreset: (QualityEnhancePreset) -> Unit,
    onUpdateConfig: ((QualityEnhanceConfig) -> QualityEnhanceConfig) -> Unit,
    onApplyToAllClips: () -> Unit,
    onToggleAutoEnhanceExport: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (clip == null) {
        Text(
            text = "Import a photo or video clip first to enhance sharpness, HDR clarity, and low-light detail.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }

    val cfg = clip.qualityEnhance
    val boostScore = QualityEnhanceMath.computeBoostScorePercent(cfg)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Status Card + Compare Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioElevated)
                .border(1.dp, if (cfg.isActive) CyanLaser else StudioBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (cfg.isActive) CyanLaser.copy(alpha = 0.22f) else StudioCard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (cfg.isActive) TextPrimary else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (clip.isImage) "Photo Quality Enhancer" else "Video Quality Enhancer",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (cfg.isActive) {
                            "${cfg.preset.displayName} • +${boostScore}% Clarity"
                        } else {
                            "Choose a preset or adjust sliders below"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (cfg.isActive) CyanAccentText else TextSecondary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (cfg.enabled) ElectricBlue else StudioCard)
                    .clickable {
                        onUpdateConfig { current ->
                            if (current.enabled) {
                                current.copy(enabled = false)
                            } else if (current.sharpness <= 0.01f && current.clarity <= 0.01f && current.hdrRange <= 0.01f) {
                                QualityEnhanceConfig.fromPreset(QualityEnhancePreset.AUTO_HD)
                            } else {
                                current.copy(enabled = true)
                            }
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("enhance_compare_toggle")
            ) {
                Icon(
                    imageVector = Icons.Filled.Compare,
                    contentDescription = "Toggle quality enhancement before and after",
                    tint = if (cfg.enabled) CyanLaser else TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (cfg.enabled) "ON" else "OFF",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (cfg.enabled) Color.White else TextSecondary
                )
            }
        }

        // Airvid-Style One-Tap AI 4K Upscale & Detail Restore
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        listOf(Color(0xFF0E2A47), Color(0xFF1E1B4B), Color(0xFF3B0764))
                    )
                )
                .border(1.dp, CyanLaser.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                .clickable {
                    onUpdateConfig {
                        QualityEnhanceConfig(
                            enabled = true,
                            preset = QualityEnhancePreset.ULTRA_4K,
                            sharpness = 0.88f,
                            clarity = 0.84f,
                            hdrRange = 0.78f,
                            vibrancy = 0.48f,
                            denoise = 0.68f
                        )
                    }
                }
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .testTag("enhance_ai_4k_restore_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "AI 4K Upscale & Restore",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "4K PRO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF041016),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(CyanLaser)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Turns blurry or low-light clips into crisp 4K detail, clean denoise & vivid HDR",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFE0F2FE)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Boost",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF041016),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(CyanLaser)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }

        // 1-Tap CapCut-Style Enhancement Presets
        Text(
            text = "QUALITY PRESETS",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QualityEnhancePreset.entries.forEach { preset ->
                val selected = (preset == QualityEnhancePreset.OFF && !cfg.isActive) ||
                    (cfg.isActive && cfg.preset == preset)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(86.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) CyanLaser.copy(alpha = 0.20f) else StudioElevated)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) CyanLaser else StudioBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectPreset(preset) }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("enhance_preset_${preset.id}")
                ) {
                    Text(
                        text = preset.badge.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) TextPrimary else CyanAccentText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (selected) CyanLaser else StudioCard)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = preset.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        // Precision Sliders
        EnhanceSliderRow(
            label = "Sharpness",
            value = cfg.sharpness,
            tag = "enhance_sharpness_slider",
            onChange = { v -> onUpdateConfig { it.copy(enabled = true, sharpness = v) } }
        )
        EnhanceSliderRow(
            label = "Clarity (Micro-Contrast)",
            value = cfg.clarity,
            tag = "enhance_clarity_slider",
            onChange = { v -> onUpdateConfig { it.copy(enabled = true, clarity = v) } }
        )
        EnhanceSliderRow(
            label = "Dynamic HDR (Shadows & Highlights)",
            value = cfg.hdrRange,
            tag = "enhance_hdr_slider",
            onChange = { v -> onUpdateConfig { it.copy(enabled = true, hdrRange = v) } }
        )
        EnhanceSliderRow(
            label = "Vibrancy (Skin-Safe Color)",
            value = cfg.vibrancy,
            tag = "enhance_vibrancy_slider",
            onChange = { v -> onUpdateConfig { it.copy(enabled = true, vibrancy = v) } }
        )
        EnhanceSliderRow(
            label = "Low-Light Denoise",
            value = cfg.denoise,
            tag = "enhance_denoise_slider",
            onChange = { v -> onUpdateConfig { it.copy(enabled = true, denoise = v) } }
        )

        // CapCut-Style Auto-Enhance on Export Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(EmeraldChroma.copy(alpha = 0.08f))
                .border(1.dp, EmeraldChroma.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Auto Quality Boost on Export",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Sharpens details and balances dynamic range during export",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = autoEnhanceExport,
                onCheckedChange = onToggleAutoEnhanceExport,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = CyanLaser,
                    checkedTrackColor = ElectricBlue
                ),
                modifier = Modifier.testTag("enhance_auto_export_switch")
            )
        }

        // Actions Row: Apply to All + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (clipCount > 1) {
                Button(
                    onClick = onApplyToAllClips,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("enhance_apply_all_button")
                ) {
                    Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Apply to All", style = MaterialTheme.typography.labelMedium)
                }
            }
            OutlinedButton(
                onClick = { onSelectPreset(QualityEnhancePreset.OFF) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(if (clipCount > 1) 0.7f else 1f)
                    .testTag("enhance_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun EnhanceSliderRow(
    label: String,
    value: Float,
    tag: String,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary
            )
            Text(
                text = "${(value * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = if (value > 0.01f) CyanAccentText else TextMuted,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = CyanLaser,
                activeTrackColor = ElectricBlue,
                inactiveTrackColor = StudioCard
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .testTag(tag)
        )
    }
}
