package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.OverlayClipSegment
import com.example.ui.theme.CyanAccentText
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
import kotlin.math.roundToInt

@Composable
fun PipOverlayInspectorPanelContent(
    overlays: List<OverlayClipSegment>,
    selectedOverlay: OverlayClipSegment?,
    totalDurationMs: Long,
    hasMainClips: Boolean,
    onAddPipMedia: () -> Unit,
    onStackCurrentClip: () -> Unit,
    onSelectOverlay: (String) -> Unit,
    onUpdateTransform: (Float?, Float?, Float?, Float?, Boolean) -> Unit,
    onApplyLayoutPreset: (String) -> Unit,
    onUpdateTiming: (Long?, Long?, Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onBringToFront: () -> Unit,
    onDeleteOverlay: () -> Unit,
    onSelectBlendMode: (com.example.model.OverlayBlendMode) -> Unit = {},
    onSyncOverlayAudio: () -> Unit = {},
    onUpdateOverlayChromaKey: ((com.example.model.ChromaKeyConfig) -> com.example.model.ChromaKeyConfig) -> Unit = {},
    onSelectOverlayFilter: (com.example.model.ColorFilterPreset, Float) -> Unit = { _, _ -> },
    onUpdateOverlayColorGrade: ((com.example.model.ColorGradingConfig) -> com.example.model.ColorGradingConfig) -> Unit = {},
    onUpdateOverlayPlanarPin: ((com.example.model.PlanarPinConfig) -> com.example.model.PlanarPinConfig) -> Unit = {},
    onSetOverlayTrackIndex: (Int) -> Unit = {},
    onToggleOverlayLock: () -> Unit = {},
    onToggleOverlayHidden: () -> Unit = {},
    onToggleOverlaySolo: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Add PiP media or stack current clip onto overlay track
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onAddPipMedia,
                enabled = hasMainClips,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricBlue,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pip_add_media_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.pip_add_overlay),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = onStackCurrentClip,
                enabled = hasMainClips,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pip_stack_clip_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Layers,
                    contentDescription = null,
                    tint = CyanAccentText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.pip_stack_selected),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    maxLines = 1
                )
            }
        }

        if (overlays.isEmpty() || selectedOverlay == null) {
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
                    imageVector = Icons.Filled.PictureInPictureAlt,
                    contentDescription = null,
                    tint = VioletEffect,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = stringResource(R.string.pip_empty_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.pip_empty_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            return
        }

        // Multi-layer selector chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            overlays.forEachIndexed { idx, ov ->
                val isSelected = ov.id == selectedOverlay.id
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (isSelected) VioletEffect.copy(alpha = 0.25f) else StudioElevated)
                        .border(
                            1.5.dp,
                            if (isSelected) VioletEffect else StudioBorder,
                            RoundedCornerShape(9.dp)
                        )
                        .clickable { onSelectOverlay(ov.id) }
                        .padding(horizontal = 10.dp)
                        .testTag("pip_layer_chip_$idx")
                ) {
                    Text(
                        text = "V${ov.trackIndex + 1} L${idx + 1}: ${ov.displayName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) VioletEffect else TextSecondary,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Video Track Lane (V2 / V3 / V4) + Lock / Hide / Solo Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(1 to "Track V2", 2 to "Track V3", 3 to "Track V4").forEach { (lane, lbl) ->
                FilterChip(
                    selected = selectedOverlay.trackIndex == lane,
                    onClick = { onSetOverlayTrackIndex(lane) },
                    label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("pip_track_v${lane + 1}")
                )
            }
            FilterChip(
                selected = selectedOverlay.isLocked,
                onClick = onToggleOverlayLock,
                label = { Text(if (selectedOverlay.isLocked) "Locked" else "Lock") },
                modifier = Modifier.testTag("pip_lock_chip")
            )
            FilterChip(
                selected = selectedOverlay.isHidden,
                onClick = onToggleOverlayHidden,
                label = { Text(if (selectedOverlay.isHidden) "Hidden" else "Hide") },
                modifier = Modifier.testTag("pip_hide_chip")
            )
            FilterChip(
                selected = selectedOverlay.isSolo,
                onClick = onToggleOverlaySolo,
                label = { Text("Solo") },
                modifier = Modifier.testTag("pip_solo_chip")
            )
        }

        // Quick corner & split-screen layout presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val layouts = listOf(
                "top_right" to "Top-R",
                "top_left" to "Top-L",
                "bottom_right" to "Bot-R",
                "bottom_left" to "Bot-L",
                "split_right" to "Split R",
                "split_left" to "Split L",
                "split_top" to "Split Top",
                "center" to "Center"
            )
            layouts.forEach { (id, label) ->
                FilterChip(
                    selected = false,
                    onClick = { onApplyLayoutPreset(id) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = StudioElevated,
                        labelColor = CyanAccentText
                    ),
                    modifier = Modifier.testTag("pip_layout_$id")
                )
            }
        }

        // Blend / Splice mode strip
        Text("Blend / Splice", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            com.example.model.OverlayBlendMode.entries.forEach { mode ->
                FilterChip(
                    selected = selectedOverlay.blendMode == mode,
                    onClick = { onSelectBlendMode(mode) },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VioletEffect,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("pip_blend_${mode.id}")
                )
            }
        }

        // PiP Overlay Chroma Key (Transparent Alpha Green/Blue Screen)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioElevated)
                .border(
                    1.dp,
                    if (selectedOverlay.chromaKey.enabled) EmeraldChroma else StudioBorder,
                    RoundedCornerShape(10.dp)
                )
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PiP Chroma Key (Green / Blue Screen)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedOverlay.chromaKey.enabled) EmeraldChroma else TextPrimary
                )
                androidx.compose.material3.Switch(
                    checked = selectedOverlay.chromaKey.enabled,
                    onCheckedChange = { enabled ->
                        onUpdateOverlayChromaKey { it.copy(enabled = enabled) }
                    },
                    modifier = Modifier.testTag("pip_chroma_toggle")
                )
            }
            if (selectedOverlay.chromaKey.enabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.example.model.ChromaKeyColor.entries.forEach { kc ->
                        FilterChip(
                            selected = selectedOverlay.chromaKey.keyColor == kc,
                            onClick = { onUpdateOverlayChromaKey { it.copy(keyColor = kc) } },
                            label = { Text(kc.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("pip_chroma_color_${kc.id}")
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tolerance", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("${(selectedOverlay.chromaKey.sensitivity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = EmeraldChroma)
                }
                Slider(
                    value = selectedOverlay.chromaKey.sensitivity,
                    onValueChange = { sens -> onUpdateOverlayChromaKey { it.copy(sensitivity = sens) } },
                    valueRange = 0.05f..0.85f,
                    colors = SliderDefaults.colors(thumbColor = EmeraldChroma, activeTrackColor = EmeraldChroma, inactiveTrackColor = StudioCard),
                    modifier = Modifier.height(28.dp).testTag("pip_chroma_sensitivity_slider")
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Edge Feather & Spill Clean", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("${(selectedOverlay.chromaKey.smoothness * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = CyanAccentText)
                }
                Slider(
                    value = selectedOverlay.chromaKey.smoothness,
                    onValueChange = { sm ->
                        onUpdateOverlayChromaKey { it.copy(smoothness = sm, spillSuppression = (sm * 2f).coerceIn(0.2f, 0.9f)) }
                    },
                    valueRange = 0.02f..0.45f,
                    colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = CyanLaser, inactiveTrackColor = StudioCard),
                    modifier = Modifier.height(28.dp).testTag("pip_chroma_smoothness_slider")
                )
            }
        }

        // PiP Overlay Filters & Color Grading
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PiP Filter & Color Grade",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = CyanAccentText
                )
                if (selectedOverlay.filterPreset != com.example.model.ColorFilterPreset.ORIGINAL || selectedOverlay.colorGrading.isActive) {
                    OutlinedButton(
                        onClick = {
                            onSelectOverlayFilter(com.example.model.ColorFilterPreset.ORIGINAL, 0.85f)
                            onUpdateOverlayColorGrade { com.example.model.ColorGradingConfig() }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(48.dp).testTag("pip_grade_reset_button")
                    ) {
                        Text("Reset", style = MaterialTheme.typography.labelSmall, color = RoseTrim)
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                com.example.model.ColorFilterPreset.entries.take(8).forEach { fp ->
                    FilterChip(
                        selected = selectedOverlay.filterPreset == fp,
                        onClick = { onSelectOverlayFilter(fp, selectedOverlay.filterIntensity) },
                        label = { Text(fp.displayName, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("pip_filter_${fp.id}")
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Bright", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${(selectedOverlay.colorGrading.brightness * 100).roundToInt()}", style = MaterialTheme.typography.labelSmall, color = CyanAccentText)
                    }
                    Slider(
                        value = selectedOverlay.colorGrading.brightness,
                        onValueChange = { b -> onUpdateOverlayColorGrade { it.copy(brightness = b) } },
                        valueRange = -0.5f..0.5f,
                        modifier = Modifier.height(28.dp).testTag("pip_grade_brightness_slider")
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Contrast", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${(selectedOverlay.colorGrading.contrast * 100).roundToInt()}", style = MaterialTheme.typography.labelSmall, color = CyanAccentText)
                    }
                    Slider(
                        value = selectedOverlay.colorGrading.contrast,
                        onValueChange = { c -> onUpdateOverlayColorGrade { it.copy(contrast = c) } },
                        valueRange = -0.5f..0.5f,
                        modifier = Modifier.height(28.dp).testTag("pip_grade_contrast_slider")
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sat", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${(selectedOverlay.colorGrading.saturation * 100).roundToInt()}", style = MaterialTheme.typography.labelSmall, color = CyanAccentText)
                    }
                    Slider(
                        value = selectedOverlay.colorGrading.saturation,
                        onValueChange = { s -> onUpdateOverlayColorGrade { it.copy(saturation = s) } },
                        valueRange = -0.8f..0.8f,
                        modifier = Modifier.height(28.dp).testTag("pip_grade_saturation_slider")
                    )
                }
            }
        }

        // Scale & Opacity row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Size", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Text("${(selectedOverlay.scale * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = CyanAccentText)
                }
                Slider(
                    value = selectedOverlay.scale,
                    onValueChange = { onUpdateTransform(it, null, null, null, true) },
                    valueRange = 0.18f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = CyanLaser, inactiveTrackColor = StudioCard),
                    modifier = Modifier
                        .height(28.dp)
                        .testTag("pip_scale_slider")
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Opacity", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Text("${(selectedOverlay.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = VioletEffect)
                }
                Slider(
                    value = selectedOverlay.opacity,
                    onValueChange = { onUpdateTransform(null, null, null, it, true) },
                    valueRange = 0.10f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = VioletEffect, activeTrackColor = VioletEffect, inactiveTrackColor = StudioCard),
                    modifier = Modifier
                        .height(28.dp)
                        .testTag("pip_opacity_slider")
                )
            }
        }

        // Position X & Y sliders (also draggable directly on preview canvas)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Pos X", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Text("${(selectedOverlay.positionX * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
                Slider(
                    value = selectedOverlay.positionX,
                    onValueChange = { onUpdateTransform(null, it, null, null, true) },
                    valueRange = -0.90f..0.90f,
                    colors = SliderDefaults.colors(thumbColor = ElectricBlue, activeTrackColor = ElectricBlue, inactiveTrackColor = StudioCard),
                    modifier = Modifier
                        .height(28.dp)
                        .testTag("pip_pos_x_slider")
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Pos Y", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Text("${(selectedOverlay.positionY * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
                Slider(
                    value = selectedOverlay.positionY,
                    onValueChange = { onUpdateTransform(null, null, it, null, true) },
                    valueRange = -0.90f..0.90f,
                    colors = SliderDefaults.colors(thumbColor = ElectricBlue, activeTrackColor = ElectricBlue, inactiveTrackColor = StudioCard),
                    modifier = Modifier
                        .height(28.dp)
                        .testTag("pip_pos_y_slider")
                )
            }
        }

        // Start Time on timeline
        val maxStartF = (totalDurationMs - 400L).coerceAtLeast(400L).toFloat()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Start Time", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text(
                "${formatTimecode(selectedOverlay.timelineStartMs)} (Dur ${formatTimecode(selectedOverlay.editedDurationMs)})",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldChroma
            )
        }
        Slider(
            value = selectedOverlay.timelineStartMs.toFloat().coerceIn(0f, maxStartF),
            onValueChange = { onUpdateTiming(it.toLong(), null, true) },
            valueRange = 0f..maxStartF,
            colors = SliderDefaults.colors(thumbColor = EmeraldChroma, activeTrackColor = EmeraldChroma, inactiveTrackColor = StudioCard),
            modifier = Modifier
                .height(28.dp)
                .testTag("pip_start_time_slider")
        )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioElevated)
                    .border(
                        1.dp,
                        if (selectedOverlay.planarPin.isActive) CyanLaser else StudioBorder,
                        RoundedCornerShape(10.dp)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                var selectedCorner by remember { mutableIntStateOf(0) }
                val pin = selectedOverlay.planarPin
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "4-Corner Planar Pin Perspective",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (pin.enabled) CyanAccentText else TextPrimary
                    )
                    Switch(
                        checked = pin.enabled,
                        onCheckedChange = { enabled ->
                            onUpdateOverlayPlanarPin { it.copy(enabled = enabled) }
                        },
                        modifier = Modifier.testTag("pip_planar_pin_toggle")
                    )
                }
                if (pin.enabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0 to "TL", 1 to "TR", 2 to "BR", 3 to "BL").forEach { (idx, label) ->
                            FilterChip(
                                selected = selectedCorner == idx,
                                onClick = { selectedCorner = idx },
                                label = { Text(label) },
                                modifier = Modifier.testTag("pip_pin_corner_${label.lowercase()}")
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = {
                                onUpdateOverlayPlanarPin {
                                    it.copy(
                                        enabled = true,
                                        tlX = -0.38f, tlY = -0.45f,
                                        trX = 0.45f, trY = -0.30f,
                                        brX = 0.48f, brY = 0.34f,
                                        blX = -0.42f, blY = 0.46f
                                    )
                                }
                            },
                            label = { Text("Billboard") },
                            modifier = Modifier.testTag("pip_pin_preset_billboard")
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onUpdateOverlayPlanarPin { com.example.model.PlanarPinConfig(enabled = true) } },
                            label = { Text("Reset") },
                            modifier = Modifier.testTag("pip_pin_reset")
                        )
                    }
                    val cx = when (selectedCorner) {
                        0 -> pin.tlX
                        1 -> pin.trX
                        2 -> pin.brX
                        else -> pin.blX
                    }
                    val cy = when (selectedCorner) {
                        0 -> pin.tlY
                        1 -> pin.trY
                        2 -> pin.brY
                        else -> pin.blY
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Corner X", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${(cx * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = CyanAccentText)
                    }
                    Slider(
                        value = cx,
                        onValueChange = { v ->
                            onUpdateOverlayPlanarPin { cur ->
                                when (selectedCorner) {
                                    0 -> cur.copy(tlX = v)
                                    1 -> cur.copy(trX = v)
                                    2 -> cur.copy(brX = v)
                                    else -> cur.copy(blX = v)
                                }
                            }
                        },
                        valueRange = -0.85f..0.85f,
                        modifier = Modifier.testTag("pip_pin_corner_x_slider")
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Corner Y", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${(cy * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = CyanAccentText)
                    }
                    Slider(
                        value = cy,
                        onValueChange = { v ->
                            onUpdateOverlayPlanarPin { cur ->
                                when (selectedCorner) {
                                    0 -> cur.copy(tlY = v)
                                    1 -> cur.copy(trY = v)
                                    2 -> cur.copy(brY = v)
                                    else -> cur.copy(blY = v)
                                }
                            }
                        },
                        valueRange = -0.85f..0.85f,
                        modifier = Modifier.testTag("pip_pin_corner_y_slider")
                    )
                }
            }

            // Layer action bar: Mute / Bring Forward / Remove
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onToggleMute,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("pip_mute_button")
            ) {
                Icon(
                    imageVector = if (selectedOverlay.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                    contentDescription = if (selectedOverlay.isMuted) "Unmute overlay" else "Mute overlay",
                    tint = if (selectedOverlay.isMuted) RoseTrim else CyanAccentText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    if (selectedOverlay.isMuted) "Muted" else "Audio On",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
            }

            OutlinedButton(
                onClick = onSyncOverlayAudio,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("pip_sync_bcam_button")
            ) {
                Text("Sync B-Cam", style = MaterialTheme.typography.labelSmall, color = CyanAccentText, maxLines = 1)
            }

            OutlinedButton(
                onClick = onBringToFront,
                enabled = overlays.size > 1,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("pip_bring_front_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.FlipToFront,
                    contentDescription = "Bring overlay to front",
                    tint = if (overlays.size > 1) VioletEffect else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Front", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            }

            OutlinedButton(
                onClick = onDeleteOverlay,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("pip_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Remove PiP overlay",
                    tint = RoseTrim,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
