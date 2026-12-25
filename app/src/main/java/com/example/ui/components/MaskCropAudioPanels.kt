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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.NotInterested
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Rotate90DegreesCw
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import com.example.media.LoudnessTargetStandard
import com.example.media.VoiceTimbreCloneProfile
import com.example.model.CanvasBackgroundMode
import com.example.model.ClipAudioCleanupConfig
import com.example.model.ClipCropTransformConfig
import com.example.model.ClipMaskConfig
import com.example.model.ClipSegment
import com.example.model.CropAspectPreset
import com.example.model.MaskShape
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

/**
 * CapCut-style Mask Inspector: Split, Filmstrip, Circle, Rectangle, Heart, Star
 * with Feather, Size W/H, Position X/Y, Rotation, Corner Radius, and Invert toggle.
 */
@Composable
fun MaskInspectorPanel(
    clip: ClipSegment?,
    onSelectShape: (MaskShape) -> Unit,
    onUpdateMask: (String?, String, (ClipMaskConfig) -> ClipMaskConfig) -> Unit,
    onResetMask: () -> Unit,
    onAddKeyframe: () -> Unit = {},
    onClearKeyframes: () -> Unit = {},
    onAutoTrackMask: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (clip == null) {
        Text(
            text = "Select a video or photo clip to apply a mask.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }

    val mask = clip.mask

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Shape Picker Carousel (matches CapCut's Mask shape strip)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MaskShape.entries.forEach { shape ->
                val selected = mask.shape == shape
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(68.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) ElectricBlue else StudioElevated)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) CyanLaser else StudioBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectShape(shape) }
                        .padding(vertical = 9.dp, horizontal = 4.dp)
                        .testTag("mask_shape_${shape.id}")
                ) {
                    Icon(
                        imageVector = maskShapeIcon(shape),
                        contentDescription = shape.label,
                        tint = if (selected) CyanLaser else TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = shape.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        if (mask.isActive) {
            // Quick Invert & Reset Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (mask.inverted) ElectricBlue else StudioElevated)
                        .border(
                            1.dp,
                            if (mask.inverted) CyanLaser else StudioBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            onUpdateMask(null, "Invert mask") { it.copy(inverted = !it.inverted) }
                        }
                        .testTag("mask_invert_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.InvertColors,
                        contentDescription = "Invert mask",
                        tint = if (mask.inverted) CyanLaser else TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (mask.inverted) "Inverted" else "Invert",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (mask.inverted) Color.White else TextPrimary
                    )
                }

                OutlinedButton(
                    onClick = onResetMask,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mask_reset_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                }
            }

            // Keyframe Animation & Auto-Track Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = false,
                    onClick = onAutoTrackMask,
                    label = { Text("Auto-Track Mask") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ElectricBlue.copy(alpha = 0.22f),
                        labelColor = CyanLaser
                    ),
                    modifier = Modifier.testTag("mask_auto_track_button")
                )
                FilterChip(
                    selected = mask.keyframes.isNotEmpty(),
                    onClick = onAddKeyframe,
                    label = {
                        Text(
                            if (mask.keyframes.isEmpty()) "+ Keyframe Mask"
                            else "+ Keyframe (${mask.keyframes.size})"
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White,
                        containerColor = StudioElevated,
                        labelColor = CyanAccentText
                    ),
                    modifier = Modifier.testTag("mask_add_keyframe_chip")
                )
                if (mask.keyframes.isNotEmpty()) {
                    FilterChip(
                        selected = false,
                        onClick = onClearKeyframes,
                        label = { Text("Clear KFs") },
                        modifier = Modifier.testTag("mask_clear_keyframes_chip")
                    )
                }
            }

            // Feather
            StudioParamSlider(
                label = "Feather",
                valueLabel = "${((mask.feather / 0.35f) * 100f).roundToInt()}%",
                value = mask.feather,
                range = 0.004f..0.35f,
                tag = "mask_feather_slider",
                onChange = { v -> onUpdateMask("feather", "Mask feather") { it.copy(feather = v) } }
            )

            // Size controls (applicable to shapes other than pure Split)
            if (mask.shape != MaskShape.SPLIT) {
                StudioParamSlider(
                    label = if (mask.shape == MaskShape.FILMSTRIP) "Band Height" else "Height",
                    valueLabel = "${(mask.height * 100f).roundToInt()}%",
                    value = mask.height,
                    range = 0.10f..1.40f,
                    tag = "mask_height_slider",
                    onChange = { v -> onUpdateMask("height", "Mask height") { it.copy(height = v) } }
                )
            }
            if (mask.shape != MaskShape.SPLIT && mask.shape != MaskShape.FILMSTRIP) {
                StudioParamSlider(
                    label = "Width",
                    valueLabel = "${(mask.width * 100f).roundToInt()}%",
                    value = mask.width,
                    range = 0.10f..1.40f,
                    tag = "mask_width_slider",
                    onChange = { v -> onUpdateMask("width", "Mask width") { it.copy(width = v) } }
                )
            }

            if (mask.shape == MaskShape.RECTANGLE) {
                StudioParamSlider(
                    label = "Corner Radius",
                    valueLabel = "${(mask.cornerRadius * 200f).roundToInt()}%",
                    value = mask.cornerRadius,
                    range = 0f..0.5f,
                    tag = "mask_corner_slider",
                    onChange = { v -> onUpdateMask("corner", "Mask corners") { it.copy(cornerRadius = v) } }
                )
            }

            // Rotation
            StudioParamSlider(
                label = "Rotate",
                valueLabel = "${mask.rotationDegrees.roundToInt()}°",
                value = mask.rotationDegrees,
                range = -180f..180f,
                tag = "mask_rotate_slider",
                onChange = { v -> onUpdateMask("rot", "Rotate mask") { it.copy(rotationDegrees = v) } }
            )

            // Position X / Y (users can also drag directly on preview canvas!)
            StudioParamSlider(
                label = "Position X",
                valueLabel = "${(mask.centerX * 100f).roundToInt()}",
                value = mask.centerX,
                range = -0.95f..0.95f,
                tag = "mask_pos_x_slider",
                onChange = { v -> onUpdateMask("pos_x", "Move mask") { it.copy(centerX = v) } }
            )
            StudioParamSlider(
                label = "Position Y",
                valueLabel = "${(mask.centerY * 100f).roundToInt()}",
                value = mask.centerY,
                range = -0.95f..0.95f,
                tag = "mask_pos_y_slider",
                onChange = { v -> onUpdateMask("pos_y", "Move mask") { it.copy(centerY = v) } }
            )
        } else {
            Text(
                text = "Choose a mask shape above, then drag directly on the video preview to position.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}

private fun maskShapeIcon(shape: MaskShape): ImageVector = when (shape) {
    MaskShape.NONE -> Icons.Filled.NotInterested
    MaskShape.SPLIT -> Icons.Filled.Splitscreen
    MaskShape.FILMSTRIP -> Icons.Filled.ViewStream
    MaskShape.CIRCLE -> Icons.Filled.Circle
    MaskShape.RECTANGLE -> Icons.Filled.CropSquare
    MaskShape.HEART -> Icons.Filled.Favorite
    MaskShape.STAR -> Icons.Filled.Star
}

/**
 * CapCut-style Crop, Rotate 90°, Mirror/Flip, Straighten & Zoom Inspector.
 */
@Composable
fun CropTransformInspectorPanel(
    clip: ClipSegment?,
    onSelectAspectPreset: (CropAspectPreset) -> Unit,
    onRotate90: () -> Unit,
    onToggleFlipH: () -> Unit,
    onToggleFlipV: () -> Unit,
    onUpdateCrop: (String?, String, (ClipCropTransformConfig) -> ClipCropTransformConfig) -> Unit,
    onResetCrop: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (clip == null) {
        Text(
            text = "Select a video or photo clip to crop, rotate, or flip.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }

    val crop = clip.cropTransform

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quick Action Row: Rotate 90°, Mirror X, Flip Y, Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickTransformPill(
                label = "Rotate 90°",
                icon = Icons.Filled.Rotate90DegreesCw,
                active = (crop.rotation90Steps % 360) != 0,
                tag = "crop_rotate_90_button",
                onClick = onRotate90,
                modifier = Modifier.weight(1f)
            )
            QuickTransformPill(
                label = "Mirror",
                icon = Icons.Filled.Flip,
                active = crop.flipHorizontal,
                tag = "crop_flip_h_button",
                onClick = onToggleFlipH,
                modifier = Modifier.weight(1f)
            )
            QuickTransformPill(
                label = "Flip Y",
                icon = Icons.Filled.Crop,
                active = crop.flipVertical,
                tag = "crop_flip_v_button",
                onClick = onToggleFlipV,
                modifier = Modifier.weight(1f)
            )
            QuickTransformPill(
                label = "Reset",
                icon = Icons.Filled.Refresh,
                active = false,
                tag = "crop_reset_button",
                onClick = onResetCrop,
                modifier = Modifier.weight(0.85f)
            )
        }

        // Aspect Ratio Crop Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CropAspectPreset.entries.forEach { preset ->
                val selected = crop.preset == preset
                FilterChip(
                    selected = selected,
                    onClick = { onSelectAspectPreset(preset) },
                    label = {
                        Text(
                            text = preset.label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White,
                        containerColor = StudioElevated,
                        labelColor = TextPrimary
                    ),
                    modifier = Modifier.testTag("crop_preset_${preset.id}")
                )
            }
        }

        // Straighten & Zoom
        StudioParamSlider(
            label = "Straighten",
            valueLabel = "${crop.straightenDegrees.roundToInt()}°",
            value = crop.straightenDegrees,
            range = -45f..45f,
            tag = "crop_straighten_slider",
            onChange = { v -> onUpdateCrop("straighten", "Straighten clip") { it.copy(straightenDegrees = v) } }
        )

        StudioParamSlider(
            label = "Zoom",
            valueLabel = String.format(java.util.Locale.US, "%.2fx", crop.zoom),
            value = crop.zoom,
            range = 1.0f..2.6f,
            tag = "crop_zoom_slider",
            onChange = { v -> onUpdateCrop("zoom", "Zoom clip") { it.copy(zoom = v) } }
        )

        // Edge Crop Insets
        StudioParamSlider(
            label = "Crop Left",
            valueLabel = "${(crop.cropLeft * 100f).roundToInt()}%",
            value = crop.cropLeft,
            range = 0f..0.42f,
            tag = "crop_left_slider",
            onChange = { v ->
                onUpdateCrop("crop_l", "Crop left") { it.copy(preset = CropAspectPreset.FREE, cropLeft = v) }
            }
        )
        StudioParamSlider(
            label = "Crop Right",
            valueLabel = "${(crop.cropRight * 100f).roundToInt()}%",
            value = crop.cropRight,
            range = 0f..0.42f,
            tag = "crop_right_slider",
            onChange = { v ->
                onUpdateCrop("crop_r", "Crop right") { it.copy(preset = CropAspectPreset.FREE, cropRight = v) }
            }
        )
        StudioParamSlider(
            label = "Crop Top",
            valueLabel = "${(crop.cropTop * 100f).roundToInt()}%",
            value = crop.cropTop,
            range = 0f..0.42f,
            tag = "crop_top_slider",
            onChange = { v ->
                onUpdateCrop("crop_t", "Crop top") { it.copy(preset = CropAspectPreset.FREE, cropTop = v) }
            }
        )
        StudioParamSlider(
            label = "Crop Bottom",
            valueLabel = "${(crop.cropBottom * 100f).roundToInt()}%",
            value = crop.cropBottom,
            range = 0f..0.42f,
            tag = "crop_bottom_slider",
            onChange = { v ->
                onUpdateCrop("crop_b", "Crop bottom") { it.copy(preset = CropAspectPreset.FREE, cropBottom = v) }
            }
        )
    }
}

@Composable
private fun QuickTransformPill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) ElectricBlue else StudioElevated)
            .border(1.dp, if (active) CyanLaser else StudioBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) CyanLaser else TextPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (active) Color.White else TextPrimary,
            maxLines = 1
        )
    }
}

/**
 * CapCut-style Per-Clip Sound Reduction / Reduce Noise, Hum Removal, Voice Clarity & Clip Audio controls.
 */
@Composable
fun NoiseReductionInspectorPanel(
    clip: ClipSegment?,
    onUpdateAudioCleanup: (String?, String, (ClipAudioCleanupConfig) -> ClipAudioCleanupConfig) -> Unit,
    onClipAudioChange: (Float?, Boolean?, Boolean?, Boolean?) -> Unit,
    isAnalyzingSilence: Boolean = false,
    silenceCutSummary: String? = null,
    onAutoCutSilences: (Float, Long) -> Unit = { _, _ -> },
    loudnessStandard: LoudnessTargetStandard = LoudnessTargetStandard.OFF,
    loudnessAnalysisSummary: String? = null,
    onApplyLoudnessStandard: (LoudnessTargetStandard) -> Unit = {},
    voiceCloneProfile: VoiceTimbreCloneProfile? = null,
    onCalibrateVoiceClone: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (clip == null) {
        Text(
            text = "Select a video clip to reduce background noise and clean up audio.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }
    if (clip.isImage) {
        Text(
            text = "Noise reduction applies to video clips with audio tracks.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }

    val cleanup = clip.audioCleanup

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Master Reduce Noise Toggle Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (cleanup.reduceNoiseEnabled) CyanLaser.copy(alpha = 0.14f) else StudioElevated)
                .border(
                    1.dp,
                    if (cleanup.reduceNoiseEnabled) CyanLaser else StudioBorder,
                    RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.NoiseAware,
                    contentDescription = null,
                    tint = if (cleanup.reduceNoiseEnabled) CyanAccentText else TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Reduce Noise",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Cuts fan hiss, traffic hum, and background noise",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
            Switch(
                checked = cleanup.reduceNoiseEnabled,
                onCheckedChange = { enabled ->
                    onUpdateAudioCleanup(null, if (enabled) "Enable noise reduction" else "Disable noise reduction") {
                        it.copy(reduceNoiseEnabled = enabled)
                    }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = CyanLaser,
                    checkedTrackColor = ElectricBlue
                ),
                modifier = Modifier.testTag("clip_reduce_noise_switch")
            )
        }

        if (cleanup.reduceNoiseEnabled) {
            StudioParamSlider(
                label = "Noise Reduction Strength",
                valueLabel = "${(cleanup.noiseReductionStrength * 100f).roundToInt()}%",
                value = cleanup.noiseReductionStrength,
                range = 0.10f..1.0f,
                tag = "clip_noise_strength_slider",
                onChange = { v ->
                    onUpdateAudioCleanup("nr_str", "Noise reduction") { it.copy(noiseReductionStrength = v) }
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Remove Low Hum & Wind", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    Text("Filters low-frequency rumble below 115 Hz", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Switch(
                    checked = cleanup.deHumEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateAudioCleanup(null, "Toggle hum filter") { it.copy(deHumEnabled = enabled) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CyanLaser,
                        checkedTrackColor = ElectricBlue
                    ),
                    modifier = Modifier.testTag("clip_dehum_switch")
                )
            }
        }

        // Vocal Isolation / Voice Focus Card (center speech isolation + music cut)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (cleanup.vocalIsolationEnabled) ElectricBlue.copy(alpha = 0.16f) else StudioElevated)
                .border(
                    1.dp,
                    if (cleanup.vocalIsolationEnabled) CyanLaser else StudioBorder,
                    RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Vocal Isolation (Voice Focus)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Isolates center human speech & suppresses background music",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Switch(
                checked = cleanup.vocalIsolationEnabled,
                onCheckedChange = { enabled ->
                    onUpdateAudioCleanup(null, if (enabled) "Enable vocal isolation" else "Disable vocal isolation") {
                        it.copy(vocalIsolationEnabled = enabled)
                    }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = CyanLaser,
                    checkedTrackColor = ElectricBlue
                ),
                modifier = Modifier.testTag("clip_vocal_isolation_switch")
            )
        }

        StudioParamSlider(
            label = "Voice Clarity Boost",
            valueLabel = "${(cleanup.voiceClarityBoost * 100f).roundToInt()}%",
            value = cleanup.voiceClarityBoost,
            range = 0f..1.0f,
            tag = "clip_voice_clarity_slider",
            onChange = { v ->
                onUpdateAudioCleanup("clarity", "Voice clarity") { it.copy(voiceClarityBoost = v) }
            }
        )

        // Direct Clip Volume & Fade Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (clip.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                    contentDescription = null,
                    tint = if (clip.isMuted) TextMuted else CyanAccentText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Clip Volume",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
            }
            Text(
                text = if (clip.isMuted) "Muted" else "${(clip.volume * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = CyanAccentText
            )
        }
        Slider(
            value = if (clip.isMuted) 0f else clip.volume,
            onValueChange = { onClipAudioChange(it, false, null, null) },
            valueRange = 0f..2f,
            colors = SliderDefaults.colors(
                thumbColor = CyanLaser,
                activeTrackColor = ElectricBlue,
                inactiveTrackColor = StudioCard
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .testTag("clip_noise_panel_volume_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = clip.isMuted,
                onClick = { onClipAudioChange(null, !clip.isMuted, null, null) },
                label = { Text(if (clip.isMuted) "Unmute" else "Mute") },
                modifier = Modifier.testTag("clip_mute_toggle")
            )
            FilterChip(
                selected = clip.fadeInEnabled,
                onClick = { onClipAudioChange(null, null, !clip.fadeInEnabled, null) },
                label = { Text("Fade In") },
                modifier = Modifier.testTag("clip_fade_in_toggle")
            )
            FilterChip(
                selected = clip.fadeOutEnabled,
                onClick = { onClipAudioChange(null, null, null, !clip.fadeOutEnabled) },
                label = { Text("Fade Out") },
                modifier = Modifier.testTag("clip_fade_out_toggle")
            )
        }

        // 1-Tap Auto Cut Silences (Pause Remover)
        var silenceThresholdDb by remember { mutableFloatStateOf(-34f) }
        var minPauseMs by remember { mutableLongStateOf(400L) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "1-Tap Auto Cut Silences",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CyanAccentText
                    )
                    Text(
                        text = "Automatically removes dead air pauses in talking-head clips",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
            StudioParamSlider(
                label = "Silence Threshold",
                valueLabel = "${silenceThresholdDb.roundToInt()} dBFS",
                value = silenceThresholdDb,
                range = -42f..-24f,
                tag = "auto_cut_silence_threshold_slider",
                onChange = { silenceThresholdDb = it }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(280L to "Tight 0.28s", 400L to "Balanced 0.4s", 650L to "Loose 0.65s").forEach { (ms, lbl) ->
                    FilterChip(
                        selected = minPauseMs == ms,
                        onClick = { minPauseMs = ms },
                        label = { Text(lbl) },
                        modifier = Modifier.testTag("silence_pause_$ms")
                    )
                }
            }
            if (!silenceCutSummary.isNullOrBlank()) {
                Text(
                    text = silenceCutSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldChroma
                )
            }
            Button(
                onClick = { onAutoCutSilences(silenceThresholdDb, minPauseMs) },
                enabled = !isAnalyzingSilence,
                colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = Color(0xFF041016)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("auto_cut_silences_button")
            ) {
                if (isAnalyzingSilence) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF041016))
                    Spacer(Modifier.width(8.dp))
                    Text("Scanning Speech Waveform...", fontWeight = FontWeight.Bold)
                } else {
                    Text("Remove Pauses & Tight-Cut Clip", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Broadcast Loudness LUFS Normalizer (-14 / -16 / -23 LUFS)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Broadcast Loudness Standard",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LoudnessTargetStandard.entries.forEach { std ->
                    FilterChip(
                        selected = loudnessStandard == std,
                        onClick = { onApplyLoudnessStandard(std) },
                        label = { Text(std.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = Color.White,
                            containerColor = StudioCard,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("loudness_target_${std.name.lowercase()}")
                    )
                }
            }
            if (!loudnessAnalysisSummary.isNullOrBlank()) {
                Text(
                    text = loudnessAnalysisSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccentText
                )
            }
        }

        // Creator Voice Clone Timbre Calibration
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Creator Voice Timbre Calibration",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = voiceCloneProfile?.let {
                    "${it.label} • ${it.detectedPitchHz.toInt()} Hz • Shift ${String.format(java.util.Locale.US, "%+.1f", it.recommendedSemitones)} st"
                } ?: "Analyzes vocal pitch & formant to match speaker timbre across dubs.",
                style = MaterialTheme.typography.labelSmall,
                color = if (voiceCloneProfile != null) CyanAccentText else TextSecondary
            )
            OutlinedButton(
                onClick = onCalibrateVoiceClone,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("voice_clone_calibrate_button")
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Analyze & Match Creator Voice", color = CyanLaser, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * CapCut-style Master Clip Opacity Inspector.
 */
@Composable
fun OpacityInspectorPanel(
    clip: ClipSegment?,
    onOpacityChange: (Float) -> Unit,
    onBlendModeChange: (com.example.model.OverlayBlendMode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (clip == null) {
        Text(
            text = "Select a clip to adjust its opacity and blend mode.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StudioParamSlider(
            label = "Clip Opacity",
            valueLabel = "${(clip.opacity * 100f).roundToInt()}%",
            value = clip.opacity,
            range = 0f..1f,
            tag = "clip_opacity_slider",
            onChange = onOpacityChange
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0.25f to "25%", 0.50f to "50%", 0.75f to "75%", 1.0f to "100%").forEach { (preset, label) ->
                val selected = kotlin.math.abs(clip.opacity - preset) < 0.03f
                FilterChip(
                    selected = selected,
                    onClick = { onOpacityChange(preset) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White,
                        containerColor = StudioElevated,
                        labelColor = TextPrimary
                    )
                )
            }
        }
        Text(
            text = "Main Clip Blend Mode",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            com.example.model.OverlayBlendMode.entries.forEach { mode ->
                val selected = clip.blendMode == mode
                FilterChip(
                    selected = selected,
                    onClick = { onBlendModeChange(mode) },
                    label = { Text(mode.label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White,
                        containerColor = StudioElevated,
                        labelColor = TextPrimary
                    ),
                    modifier = Modifier.testTag("clip_blend_${mode.id}")
                )
            }
        }
    }
}

/**
 * CapCut-style Canvas Background Inspector (Black, Blur, or Solid Color Swatches).
 */
@Composable
fun CanvasBackgroundInspectorPanel(
    clip: ClipSegment?,
    onSelectMode: (CanvasBackgroundMode) -> Unit,
    onSelectColorHex: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (clip == null) {
        Text(
            text = "Select a clip to customize the canvas background.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }

    val swatches = listOf(
        0xFF000000L,
        0xFFFFFFFFL,
        0xFF1E293BL,
        0xFF0F766EL,
        0xFF00E5FFL,
        0xFF7C3AEDL,
        0xFFE11D48L,
        0xFFF59E0BL,
        0xFF059669L
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CanvasBackgroundMode.entries.forEach { mode ->
                val selected = clip.canvasBgMode == mode
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) ElectricBlue else StudioElevated)
                        .border(1.dp, if (selected) CyanLaser else StudioBorder, RoundedCornerShape(10.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("canvas_bg_mode_${mode.id}")
                ) {
                    Icon(
                        imageVector = when (mode) {
                            CanvasBackgroundMode.BLACK -> Icons.Filled.Opacity
                            CanvasBackgroundMode.SOLID_COLOR -> Icons.Filled.GraphicEq
                            CanvasBackgroundMode.BLUR -> Icons.Filled.BlurOn
                        },
                        contentDescription = mode.label,
                        tint = if (selected) CyanLaser else TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color.White else TextPrimary
                    )
                }
            }
        }

        if (clip.canvasBgMode == CanvasBackgroundMode.SOLID_COLOR) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                swatches.forEach { hex ->
                    val active = clip.canvasBgColorHex == hex
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (active) 2.5.dp else 1.dp,
                                color = if (active) CyanLaser else StudioBorder,
                                shape = CircleShape
                            )
                            .clickable { onSelectColorHex(hex) }
                            .testTag("canvas_bg_color_${hex.toString(16)}")
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioParamSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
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
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = CyanAccentText
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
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
