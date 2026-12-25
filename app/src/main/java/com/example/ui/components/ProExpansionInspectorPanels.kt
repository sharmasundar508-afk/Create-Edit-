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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AdditionalAudioTrack
import com.example.model.AdjustmentLayerClip
import com.example.model.AspectRatioOption
import com.example.model.AudioAutomationTarget
import com.example.model.AudioTrackItem
import com.example.model.ClipSegment
import com.example.model.ColorFilterPreset
import com.example.model.CompoundClipGroup
import com.example.model.ObjectTrackConfig
import com.example.model.OpticalFlowConfig
import com.example.model.SpeechCaptionLanguage
import com.example.model.StickerOverlayItem
import com.example.model.TextOverlayItem
import com.example.model.TrackedAttachmentType
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EditorDarkBg
import com.example.ui.theme.EditorDarkBorder
import com.example.ui.theme.EditorDarkCard
import com.example.ui.theme.EditorTextPrimary
import com.example.ui.theme.EditorTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.RoseTrim
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Modular CapCut-style dark bottom inspector panels for:
 * - Adjustment Layers (global color grade strip over all underlying clips)
 * - Auto Reframe (16:9 <-> 9:16 saliency subject tracking)
 * - Real Motion / Object Tracking (attach Text, Sticker, or Blur Censor to moving subject)
 * - Compound Clips (group & ungroup timeline clips)
 * - Multi-Track Audio Mixer (unlimited extra music/SFX/voiceover tracks)
 */

@Composable
fun AdjustmentLayerInspectorPanel(
    layers: List<AdjustmentLayerClip>,
    selectedLayerId: String?,
    onSelectLayer: (String) -> Unit,
    onAddLayer: () -> Unit,
    onUpdateLayer: (AdjustmentLayerClip) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onClose: () -> Unit
) {
    val active = layers.firstOrNull { it.id == selectedLayerId } ?: layers.firstOrNull()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(EditorDarkBg)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Layers, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(18.dp))
                Text("Adjustment Layers", color = EditorTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onAddLayer,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = Color.Black),
                    modifier = Modifier.height(32.dp).testTag("add_adjustment_layer_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Layer", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = EditorTextSecondary)
                }
            }
        }

        if (layers.isEmpty()) {
            Text(
                text = "Tap '+ Add Layer' to apply a unified cinematic color grade across multiple clips at once.",
                color = EditorTextSecondary,
                fontSize = 12.sp
            )
            return
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            layers.forEach { layer ->
                val selected = layer.id == active?.id
                FilterChip(
                    selected = selected,
                    onClick = { onSelectLayer(layer.id) },
                    label = { Text(layer.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanLaser.copy(alpha = 0.22f),
                        selectedLabelColor = CyanLaser
                    )
                )
            }
        }

        if (active != null) {
            // Filter Preset Strip
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ColorFilterPreset.entries.forEach { preset ->
                    val isSel = active.filterPreset == preset
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) CyanLaser.copy(alpha = 0.22f) else EditorDarkCard)
                            .border(1.dp, if (isSel) CyanLaser else EditorDarkBorder, RoundedCornerShape(10.dp))
                            .clickable { onUpdateLayer(active.copy(filterPreset = preset)) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(preset.displayName, color = if (isSel) CyanLaser else EditorTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            ExpansionSliderRow("Filter Mix", active.filterIntensity, 0f..1f) { onUpdateLayer(active.copy(filterIntensity = it)) }
            ExpansionSliderRow("Exposure", active.exposure, -0.8f..0.8f) { onUpdateLayer(active.copy(exposure = it)) }
            ExpansionSliderRow("Contrast", active.contrast, -0.6f..0.8f) { onUpdateLayer(active.copy(contrast = it)) }
            ExpansionSliderRow("Saturation", active.saturation, -1f..1f) { onUpdateLayer(active.copy(saturation = it)) }
            ExpansionSliderRow("Warmth", active.warmth, -0.8f..0.8f) { onUpdateLayer(active.copy(warmth = it)) }
            ExpansionSliderRow("Vignette", active.vignette, 0f..0.9f) { onUpdateLayer(active.copy(vignette = it)) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onUpdateLayer(active.copy(isHidden = !active.isHidden)) }
                ) {
                    Icon(
                        if (active.isHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = CyanLaser,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (active.isHidden) "Hidden" else "Visible", color = EditorTextPrimary, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = { onDeleteLayer(active.id) }
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = RoseTrim, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Remove", color = RoseTrim, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun AutoReframeInspectorPanel(
    clip: ClipSegment?,
    progressPercent: Int?,
    onRunAutoReframe: (AspectRatioOption, Float) -> Unit,
    onDisableAutoReframe: () -> Unit,
    onClose: () -> Unit
) {
    val cfg = clip?.autoReframe
    var selectedRatio by remember(clip?.id, cfg?.targetRatio) {
        mutableStateOf(cfg?.targetRatio ?: AspectRatioOption.RATIO_9_16)
    }
    var smoothing by remember(clip?.id, cfg?.smoothing) {
        mutableStateOf(cfg?.smoothing ?: 0.72f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(EditorDarkBg)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AspectRatio, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(18.dp))
                Text("AI Auto Reframe", color = EditorTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = EditorTextSecondary)
            }
        }

        Text(
            text = "Automatically detects & tracks the main subject to convert 16:9 YouTube clips into 9:16 Reels/Shorts (or vice versa).",
            color = EditorTextSecondary,
            fontSize = 11.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                AspectRatioOption.RATIO_9_16 to "9:16 Reels",
                AspectRatioOption.RATIO_1_1 to "1:1 Square",
                AspectRatioOption.RATIO_4_5 to "4:5 Feed",
                AspectRatioOption.RATIO_16_9 to "16:9 YouTube"
            ).forEach { (ratio, label) ->
                val sel = selectedRatio == ratio
                FilterChip(
                    selected = sel,
                    onClick = { selectedRatio = ratio },
                    label = { Text(label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanLaser.copy(alpha = 0.22f),
                        selectedLabelColor = CyanLaser
                    ),
                    modifier = Modifier.testTag("auto_reframe_ratio_${ratio.id}")
                )
            }
        }

        ExpansionSliderRow("Pan Smoothing", smoothing, 0.1f..0.95f) { smoothing = it }

        if (progressPercent != null) {
            LinearProgressIndicator(
                progress = { (progressPercent / 100f).coerceIn(0f, 1f) },
                color = CyanLaser,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
            Text("Analyzing subject motion... $progressPercent%", color = CyanLaser, fontSize = 11.sp)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onRunAutoReframe(selectedRatio, smoothing) },
                enabled = clip != null && progressPercent == null,
                colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = Color.Black),
                modifier = Modifier.weight(1f).testTag("run_auto_reframe_button")
            ) {
                Text("Analyze & Auto Reframe", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            if (cfg?.enabled == true) {
                OutlinedButton(onClick = onDisableAutoReframe) {
                    Text("Reset", color = RoseTrim, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun ObjectTrackingInspectorPanel(
    clip: ClipSegment?,
    textOverlays: List<TextOverlayItem>,
    stickers: List<StickerOverlayItem>,
    progressPercent: Int?,
    onUpdateAnchor: (Float, Float, Float) -> Unit,
    onRunObjectTrack: (Float, Float, Float, TrackedAttachmentType, String?) -> Unit,
    onDisableTrack: () -> Unit,
    onUpdateVideoInpaint: ((com.example.model.VideoInpaintConfig) -> com.example.model.VideoInpaintConfig) -> Unit = {},
    onAutoTrackVideoInpaint: () -> Unit = {},
    onClose: () -> Unit
) {
    val cfg = clip?.objectTrack ?: ObjectTrackConfig()
    val inpaint = clip?.videoInpaint ?: com.example.model.VideoInpaintConfig()
    var anchorX by remember(clip?.id, cfg.anchorX) { mutableStateOf(cfg.anchorX) }
    var anchorY by remember(clip?.id, cfg.anchorY) { mutableStateOf(cfg.anchorY) }
    var boxSize by remember(clip?.id, cfg.boxSize) { mutableStateOf(cfg.boxSize) }
    var attachmentType by remember(clip?.id, cfg.attachmentType) { mutableStateOf(cfg.attachmentType) }
    var attachedId by remember(clip?.id, cfg.attachedLayerId) { mutableStateOf(cfg.attachedLayerId) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .background(EditorDarkBg)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(18.dp))
                Text("Real Object / Motion Tracking", color = EditorTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = EditorTextSecondary)
            }
        }

        ExpansionSliderRow("Target X", anchorX, -0.8f..0.8f) {
            anchorX = it
            onUpdateAnchor(anchorX, anchorY, boxSize)
        }
        ExpansionSliderRow("Target Y", anchorY, -0.8f..0.8f) {
            anchorY = it
            onUpdateAnchor(anchorX, anchorY, boxSize)
        }
        ExpansionSliderRow("Box Size", boxSize, 0.10f..0.55f) {
            boxSize = it
            onUpdateAnchor(anchorX, anchorY, boxSize)
        }

        Text("Attach to Moving Object", color = EditorTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TrackedAttachmentType.entries.forEach { type ->
                FilterChip(
                    selected = attachmentType == type,
                    onClick = {
                        attachmentType = type
                        attachedId = when (type) {
                            TrackedAttachmentType.TEXT -> textOverlays.firstOrNull()?.id
                            TrackedAttachmentType.STICKER -> stickers.firstOrNull()?.id
                            else -> null
                        }
                    },
                    label = { Text(type.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanLaser.copy(alpha = 0.22f),
                        selectedLabelColor = CyanLaser
                    )
                )
            }
        }

        if (attachmentType == TrackedAttachmentType.TEXT && textOverlays.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                textOverlays.forEach { tx ->
                    FilterChip(
                        selected = attachedId == tx.id,
                        onClick = { attachedId = tx.id },
                        label = { Text(tx.text.take(14), fontSize = 10.sp, maxLines = 1) }
                    )
                }
            }
        } else if (attachmentType == TrackedAttachmentType.STICKER && stickers.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                stickers.forEach { st ->
                    FilterChip(
                        selected = attachedId == st.id,
                        onClick = { attachedId = st.id },
                        label = { Text(st.customLabel.take(14), fontSize = 10.sp, maxLines = 1) }
                    )
                }
            }
        }

        if (progressPercent != null) {
            LinearProgressIndicator(
                progress = { (progressPercent / 100f).coerceIn(0f, 1f) },
                color = CyanLaser,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
            Text("Tracking object across frames... $progressPercent%", color = CyanLaser, fontSize = 11.sp)
        } else if (cfg.isActive) {
            Text(
                "Tracked ${cfg.keyframes.size} motion keyframes (${cfg.attachmentType.label}).",
                color = CyanLaser,
                fontSize = 11.sp
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onRunObjectTrack(anchorX, anchorY, boxSize, attachmentType, attachedId) },
                enabled = clip != null && progressPercent == null,
                colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = Color.Black),
                modifier = Modifier.weight(1f).testTag("run_object_track_button")
            ) {
                Text("Track Subject", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            if (cfg.enabled) {
                OutlinedButton(onClick = onDisableTrack) {
                    Text("Clear", color = RoseTrim, fontSize = 12.sp)
                }
            }
        }

        // AI Moving Video Object Eraser / Temporal Inpaint Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(EditorDarkCard)
                .border(1.dp, if (inpaint.enabled) CyanLaser else EditorDarkBorder, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Video Part & Object Remover", color = CyanLaser, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Select any object, logo or unwanted part to remove & auto-blend background", color = EditorTextSecondary, fontSize = 10.sp)
                }
                Switch(
                    checked = inpaint.enabled,
                    onCheckedChange = { en -> onUpdateVideoInpaint { it.copy(enabled = en) } },
                    modifier = Modifier.testTag("video_inpaint_toggle")
                )
            }
            if (inpaint.enabled) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = inpaint.feather in 0.45f..0.75f && inpaint.textureGrain <= 0.30f,
                        onClick = { onUpdateVideoInpaint { it.copy(feather = 0.58f, textureGrain = 0.22f) } },
                        label = { Text("Smart Blur Fill", fontSize = 10.5.sp) },
                        modifier = Modifier.testTag("inpaint_mode_smart_blur")
                    )
                    FilterChip(
                        selected = inpaint.textureGrain >= 0.45f,
                        onClick = { onUpdateVideoInpaint { it.copy(feather = 0.32f, textureGrain = 0.60f) } },
                        label = { Text("Patch Clone", fontSize = 10.5.sp) },
                        modifier = Modifier.testTag("inpaint_mode_patch_clone")
                    )
                    FilterChip(
                        selected = inpaint.feather < 0.28f && inpaint.textureGrain < 0.45f,
                        onClick = { onUpdateVideoInpaint { it.copy(feather = 0.18f, textureGrain = 0.35f) } },
                        label = { Text("Edge Fill", fontSize = 10.5.sp) },
                        modifier = Modifier.testTag("inpaint_mode_edge_fill")
                    )
                }
                ExpansionSliderRow("Eraser X", inpaint.centerX, -0.85f..0.85f) { x ->
                    onUpdateVideoInpaint { it.copy(centerX = x) }
                }
                ExpansionSliderRow("Eraser Y", inpaint.centerY, -0.85f..0.85f) { y ->
                    onUpdateVideoInpaint { it.copy(centerY = y) }
                }
                ExpansionSliderRow("Eraser Size", inpaint.radiusX, 0.04f..0.42f) { r ->
                    onUpdateVideoInpaint { it.copy(radiusX = r, radiusY = (r * 0.8f).coerceAtLeast(0.04f)) }
                }
                ExpansionSliderRow("Edge Feather", inpaint.feather, 0.05f..0.80f) { f ->
                    onUpdateVideoInpaint { it.copy(feather = f) }
                }
                ExpansionSliderRow("Texture Match", inpaint.textureGrain, 0.0f..1.0f) { g ->
                    onUpdateVideoInpaint { it.copy(textureGrain = g) }
                }
                Button(
                    onClick = onAutoTrackVideoInpaint,
                    enabled = clip != null && progressPercent == null,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth().testTag("video_inpaint_track_button")
                ) {
                    Text("AI Track & Remove Across Frames", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun CompoundClipInspectorPanel(
    clips: List<ClipSegment>,
    groups: List<CompoundClipGroup>,
    editingCompoundGroupId: String? = null,
    onCreateCompoundAll: () -> Unit,
    onEnterCompoundGroup: (String?) -> Unit = {},
    onUngroup: (String) -> Unit,
    onApplyGroupFilter: (String, ColorFilterPreset) -> Unit,
    onInspectSubClip: (String) -> Unit = {},
    onRemoveSubClipFromGroup: (String, String) -> Unit = { _, _ -> },
    onDuplicateGroup: (String) -> Unit = {},
    onClose: () -> Unit
) {
    var expandedGroupId by remember { mutableStateOf<String?>(groups.firstOrNull()?.id) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(EditorDarkBg)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Compound Clips", color = EditorTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = EditorTextSecondary)
            }
        }

        Button(
            onClick = onCreateCompoundAll,
            enabled = clips.size >= 2,
            colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = Color.Black),
            modifier = Modifier.fillMaxWidth().testTag("create_compound_clip_button")
        ) {
            Text(
                if (clips.size >= 2) "Group ${clips.size} Timeline Clips into Compound Clip"
                else "Add 2+ clips to create a Compound Clip",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }

        groups.forEach { group ->
            val isExpanded = expandedGroupId == group.id
            val memberClips = clips.filter { it.id in group.clipIds }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EditorDarkCard)
                    .border(1.dp, if (isExpanded) CyanLaser else EditorDarkBorder, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { expandedGroupId = if (isExpanded) null else group.id }
                    ) {
                        Text(group.label, color = CyanLaser, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            "${memberClips.size} linked sub-clips • Tap to ${if (isExpanded) "collapse" else "unpack & edit"}",
                            color = EditorTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val isOpen = editingCompoundGroupId == group.id
                        OutlinedButton(
                            onClick = { onEnterCompoundGroup(if (isOpen) null else group.id) },
                            modifier = Modifier.testTag("compound_enter_group_${group.id}")
                        ) {
                            Text(if (isOpen) "Exit Group" else "Open Group", color = CyanLaser, fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { onDuplicateGroup(group.id) }) {
                            Text("Duplicate", color = CyanLaser, fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { onUngroup(group.id) }) {
                            Text("Ungroup", color = RoseTrim, fontSize = 11.sp)
                        }
                    }
                }
                if (isExpanded && memberClips.isNotEmpty()) {
                    memberClips.forEachIndexed { idx, sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(EditorDarkBg)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${sub.displayName}",
                                    color = EditorTextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1fs • %s", sub.editedDurationMs / 1000f, sub.filterPreset.displayName),
                                    color = EditorTextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                FilterChip(
                                    selected = true,
                                    onClick = { onInspectSubClip(sub.id) },
                                    label = { Text("Edit", fontSize = 10.sp) }
                                )
                                if (memberClips.size > 2) {
                                    FilterChip(
                                        selected = false,
                                        onClick = { onRemoveSubClipFromGroup(group.id, sub.id) },
                                        label = { Text("Drop", fontSize = 10.sp, color = RoseTrim) }
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(ColorFilterPreset.CINEMATIC, ColorFilterPreset.TEAL_ORANGE, ColorFilterPreset.VINTAGE, ColorFilterPreset.ORIGINAL).forEach { flt ->
                        FilterChip(
                            selected = false,
                            onClick = { onApplyGroupFilter(group.id, flt) },
                            label = { Text("Grade: ${flt.displayName}", fontSize = 10.sp) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MultiTrackAudioMixerStrip(
    extraTracks: List<AdditionalAudioTrack>,
    onAddExtraAudioFromDevice: () -> Unit,
    onUpdateTrack: (AdditionalAudioTrack) -> Unit,
    onDeleteTrack: (String) -> Unit,
    onAutoSyncTrack: (String) -> Unit = {},
    selectedClip: ClipSegment? = null,
    projectAudioTitle: String? = null,
    projectAudioVolume: Float = 1f,
    audioStartOffsetMs: Long = 0L,
    totalDurationMs: Long = 10_000L,
    playheadMs: Long = 0L,
    quickSfxTracks: List<AudioTrackItem> = emptyList(),
    onClipAudioChange: (Float?, Boolean?, Boolean?, Boolean?) -> Unit = { _, _, _, _ -> },
    onBackgroundVolumeChange: (Float) -> Unit = {},
    onRemoveBgm: () -> Unit = {},
    onAutoDuckBgm: () -> Unit = {},
    onOpenVoiceover: () -> Unit = {},
    onAttachSfxTrack: (AudioTrackItem) -> Unit = {},
    onSnapTrackToPlayhead: (String) -> Unit = {},
    onOpenTrackKeyframes: (String) -> Unit = {},
    onOpenAudioKeyframes: (AudioAutomationTarget) -> Unit = {},
    onAutoCaptionAudioTracks: () -> Unit = {}
) {
    val safeTotalMs = totalDurationMs.coerceAtLeast(1_000L)
    val trackCount = (if (!projectAudioTitle.isNullOrBlank()) 1 else 0) +
        (if (selectedClip != null) 1 else 0) +
        extraTracks.size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(EditorDarkCard)
            .border(1.dp, EditorDarkBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header + Quick Add Controls (Add Track, + Voiceover, Auto-Duck)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(16.dp))
                Text(
                    text = "Multi-Track Mixer ($trackCount ch)",
                    color = EditorTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                if (!projectAudioTitle.isNullOrBlank() || extraTracks.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onAutoCaptionAudioTracks,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("mixer_auto_captions_button")
                    ) {
                        Icon(Icons.Filled.Subtitles, contentDescription = "AI captions from audio", tint = CyanLaser, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("AI Captions", color = CyanLaser, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                OutlinedButton(
                    onClick = onOpenVoiceover,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("mixer_add_voiceover_button")
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = "Record voiceover", tint = EmeraldChroma, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Voiceover", color = EmeraldChroma, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onAddExtraAudioFromDevice,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("add_extra_audio_track_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add audio track", tint = CyanLaser, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Track", color = CyanLaser, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Visual Mini Multi-Track Timeline Strip (BGM + Voiceovers + SFX + Playhead)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((20 + (extraTracks.size.coerceAtMost(4) * 14)).dp.coerceIn(28.dp, 82.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(EditorDarkBg)
                .border(0.8.dp, EditorDarkBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("mixer_timeline_overview")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val laneCount = (1 + extraTracks.size.coerceAtMost(4)).coerceAtLeast(1)
                val laneH = (h / laneCount).coerceAtLeast(8f)

                // Lane 0: BGM bar
                if (!projectAudioTitle.isNullOrBlank()) {
                    val bgmStartFrac = (audioStartOffsetMs.toFloat() / safeTotalMs).coerceIn(0f, 0.95f)
                    drawRoundRect(
                        color = Color(0xFFEC4899).copy(alpha = 0.72f),
                        topLeft = Offset(bgmStartFrac * w, 1f),
                        size = Size((1f - bgmStartFrac) * w, (laneH - 2f).coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                } else {
                    drawRoundRect(
                        color = EditorDarkBorder.copy(alpha = 0.5f),
                        topLeft = Offset(0f, 1f),
                        size = Size(w, (laneH - 2f).coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }

                // Lanes 1..N: Voiceover (Emerald) & SFX/Audio Stems (Cyan)
                extraTracks.take(4).forEachIndexed { idx, tr ->
                    val startFrac = (tr.startOffsetMs.toFloat() / safeTotalMs).coerceIn(0f, 0.96f)
                    val endFrac = ((tr.startOffsetMs + tr.durationMs).toFloat() / safeTotalMs).coerceIn(startFrac + 0.04f, 1f)
                    val laneY = (idx + 1) * laneH + 1f
                    val barColor = when {
                        tr.isMuted -> EditorDarkBorder
                        tr.isVoiceover -> EmeraldChroma
                        tr.title.startsWith("SFX:", ignoreCase = true) -> AmberSpeed
                        else -> CyanLaser
                    }
                    drawRoundRect(
                        color = barColor.copy(alpha = 0.85f),
                        topLeft = Offset(startFrac * w, laneY),
                        size = Size(((endFrac - startFrac) * w).coerceAtLeast(10f), (laneH - 2f).coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }

                // Playhead line
                val px = (playheadMs.toFloat() / safeTotalMs).coerceIn(0f, 1f) * w
                drawLine(Color.White, Offset(px, 0f), Offset(px, h), strokeWidth = 2f)
            }
        }

        // Master Clip Audio Channel
        if (selectedClip != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(EditorDarkBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = { onClipAudioChange(null, !selectedClip.isMuted, null, null) },
                    modifier = Modifier.testTag("mixer_clip_mute_button")
                ) {
                    Icon(
                        if (selectedClip.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                        contentDescription = if (selectedClip.isMuted) "Unmute clip" else "Mute clip",
                        tint = if (selectedClip.isMuted) RoseTrim else CyanLaser,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "CLIP",
                    color = CyanLaser,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(CyanLaser.copy(alpha = 0.16f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
                Slider(
                    value = if (selectedClip.isMuted) 0f else selectedClip.volume,
                    onValueChange = { onClipAudioChange(it, it < 0.02f, null, null) },
                    valueRange = 0f..1.5f,
                    colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = CyanLaser),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mixer_clip_volume_slider")
                )
                Text(
                    text = if (selectedClip.isMuted) "Mute" else "${(selectedClip.volume * 100).roundToInt()}%",
                    color = EditorTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(CyanLaser.copy(alpha = 0.14f))
                        .border(1.dp, CyanLaser.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                        .clickable { onOpenAudioKeyframes(AudioAutomationTarget.CLIP) }
                        .padding(horizontal = 8.dp)
                        .testTag("mixer_clip_keyframes_button")
                ) {
                    Text(
                        text = if (selectedClip.volumeKeyframes.isNotEmpty()) "Curve (${selectedClip.volumeKeyframes.size})" else "Curve",
                        color = CyanLaser,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Background Music (BGM) Channel + Auto-Duck
        if (!projectAudioTitle.isNullOrBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFFEC4899).copy(alpha = 0.10f))
                    .border(0.8.dp, Color(0xFFEC4899).copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "BGM",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFEC4899))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                    Text(
                        text = projectAudioTitle,
                        color = EditorTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(projectAudioVolume * 100).roundToInt()}%",
                        color = Color(0xFFF472B6),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onRemoveBgm,
                        modifier = Modifier.testTag("mixer_remove_bgm_button")
                    ) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Remove background music",
                            tint = RoseTrim,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Slider(
                        value = projectAudioVolume,
                        onValueChange = onBackgroundVolumeChange,
                        valueRange = 0f..1.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFEC4899),
                            activeTrackColor = Color(0xFFEC4899)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mixer_bgm_volume_slider")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFEC4899).copy(alpha = 0.16f))
                            .border(1.dp, Color(0xFFEC4899).copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .clickable { onOpenAudioKeyframes(AudioAutomationTarget.BGM) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("mixer_bgm_keyframes_button")
                    ) {
                        Text("Curve", color = Color(0xFFF9A8D4), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyanLaser.copy(alpha = 0.14f))
                            .border(1.dp, CyanLaser.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .clickable(onClick = onAutoDuckBgm)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("mixer_auto_duck_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(14.dp))
                        Text("Auto-Duck", color = CyanLaser, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 1-Tap Quick Sound Effects Layer Strip
        if (quickSfxTracks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Quick Layer Sound Effects @ Playhead",
                    color = EditorTextSecondary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSfxTracks.take(8).forEach { sfx ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(EditorDarkBg)
                                .border(1.dp, AmberSpeed.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable { onAttachSfxTrack(sfx) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("mixer_quick_sfx_${sfx.id}")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = AmberSpeed, modifier = Modifier.size(14.dp))
                            Text(
                                text = sfx.title,
                                color = EditorTextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Layered Voiceovers, TTS, & Sound Effects Stems
        if (extraTracks.isEmpty()) {
            Text(
                text = "Tap Voiceover, Quick SFX, or Add Track to layer multiple stems simultaneously.",
                color = EditorTextSecondary,
                fontSize = 11.sp
            )
        } else {
            extraTracks.forEachIndexed { index, tr ->
                val isSfx = tr.title.startsWith("SFX:", ignoreCase = true)
                val badgeLabel = when {
                    tr.isVoiceover -> "VO"
                    isSfx -> "SFX"
                    else -> "A${index + 2}"
                }
                val accent = when {
                    tr.isVoiceover -> EmeraldChroma
                    isSfx -> AmberSpeed
                    else -> CyanLaser
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(EditorDarkBg)
                        .border(1.dp, if (tr.isSolo) AmberSpeed else accent.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            color = Color(0xFF041016),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(accent)
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr.title,
                                color = EditorTextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val fadeSummary = buildString {
                                if (tr.fadeInMs > 0L) append(" • FI ${String.format(Locale.US, "%.1fs", tr.fadeInMs / 1000f)}")
                                if (tr.fadeOutMs > 0L) append(" • FO ${String.format(Locale.US, "%.1fs", tr.fadeOutMs / 1000f)}")
                                if (tr.volumeKeyframes.isNotEmpty()) append(" • ${tr.volumeKeyframes.size} KF")
                            }
                            Text(
                                text = "@ ${String.format(Locale.US, "%.1fs", tr.startOffsetMs / 1000f)} • ${(tr.volume * 100).roundToInt()}%$fadeSummary",
                                color = EditorTextSecondary,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onUpdateTrack(tr.copy(isMuted = !tr.isMuted)) },
                            modifier = Modifier.testTag("mixer_track_mute_${tr.id}")
                        ) {
                            Icon(
                                if (tr.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                contentDescription = "Mute track",
                                tint = if (tr.isMuted) RoseTrim else accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (tr.isSolo) AmberSpeed else EditorDarkCard)
                                .border(1.dp, if (tr.isSolo) AmberSpeed else EditorDarkBorder, RoundedCornerShape(7.dp))
                                .clickable { onUpdateTrack(tr.copy(isSolo = !tr.isSolo)) }
                                .padding(horizontal = 10.dp)
                                .testTag("mixer_track_solo_${tr.id}")
                        ) {
                            Text(
                                text = "S",
                                color = if (tr.isSolo) Color(0xFF041016) else EditorTextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = { onDeleteTrack(tr.id) },
                            modifier = Modifier.testTag("mixer_track_delete_${tr.id}")
                        ) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = "Delete track",
                                tint = RoseTrim,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Slider(
                        value = tr.volume,
                        onValueChange = { onUpdateTrack(tr.copy(volume = it)) },
                        valueRange = 0f..1.5f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mixer_track_volume_${tr.id}")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val hasFadeIn = tr.fadeInMs > 0L
                        val hasFadeOut = tr.fadeOutMs > 0L
                        FilterChip(
                            selected = hasFadeIn,
                            onClick = {
                                val nextFade = if (hasFadeIn) 0L else (tr.durationMs / 3L).coerceIn(250L, 1_200L)
                                onUpdateTrack(tr.copy(fadeInMs = nextFade))
                            },
                            label = {
                                Text(
                                    if (hasFadeIn) "Fade In ${String.format(Locale.US, "%.1fs", tr.fadeInMs / 1000f)}" else "Fade In",
                                    fontSize = 10.sp
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("mixer_track_fade_in_${tr.id}")
                        )
                        FilterChip(
                            selected = hasFadeOut,
                            onClick = {
                                val nextFade = if (hasFadeOut) 0L else (tr.durationMs / 3L).coerceIn(250L, 1_200L)
                                onUpdateTrack(tr.copy(fadeOutMs = nextFade))
                            },
                            label = {
                                Text(
                                    if (hasFadeOut) "Fade Out ${String.format(Locale.US, "%.1fs", tr.fadeOutMs / 1000f)}" else "Fade Out",
                                    fontSize = 10.sp
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("mixer_track_fade_out_${tr.id}")
                        )
                        FilterChip(
                            selected = tr.volumeKeyframes.isNotEmpty(),
                            onClick = { onOpenTrackKeyframes(tr.id) },
                            label = {
                                val count = tr.volumeKeyframes.size
                                Text(if (count > 0) "Curve / Fades ($count)" else "Curve / Fades", fontSize = 10.sp)
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("mixer_track_keyframes_${tr.id}")
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onSnapTrackToPlayhead(tr.id) },
                            label = { Text("@ Playhead", fontSize = 10.sp) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("mixer_track_snap_${tr.id}")
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onAutoSyncTrack(tr.id) },
                            label = { Text("Auto-Sync", fontSize = 10.sp) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("auto_sync_track_${tr.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SpeechToTextAndSrtCard(
    isListening: Boolean,
    partialTranscript: String,
    selectedLanguage: SpeechCaptionLanguage,
    onSelectLanguage: (SpeechCaptionLanguage) -> Unit,
    onToggleSpeechRecognition: () -> Unit,
    onImportSrt: () -> Unit,
    onExportSrt: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(EditorDarkCard)
            .border(1.dp, CyanLaser.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Subtitles, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(16.dp))
            Text("Real Speech-to-Text & .SRT Subtitles", color = EditorTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SpeechCaptionLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = selectedLanguage == lang,
                    onClick = { onSelectLanguage(lang) },
                    label = { Text(lang.label, fontSize = 10.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanLaser.copy(alpha = 0.22f),
                        selectedLabelColor = CyanLaser
                    )
                )
            }
        }
        if (partialTranscript.isNotBlank()) {
            Text(
                text = "Live: \"$partialTranscript\"",
                color = CyanLaser,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = onToggleSpeechRecognition,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isListening) RoseTrim else CyanLaser,
                    contentColor = if (isListening) Color.White else Color.Black
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("stt_live_caption_button")
            ) {
                Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isListening) "Stop Listening" else "Speak Auto-Caption (Speech Recognition)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = onImportSrt,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("import_srt_button")
            ) {
                Text("Import .SRT", color = CyanLaser, fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = onExportSrt,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("export_srt_button")
            ) {
                Text("Export .SRT", color = EditorTextPrimary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun OpticalFlowSlowMoCard(
    config: OpticalFlowConfig,
    onChange: (OpticalFlowConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(EditorDarkCard)
            .border(1.dp, if (config.enabled) CyanLaser else EditorDarkBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Optical Flow Smooth Slow-Mo", color = EditorTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("GPU motion-vector frame blending for silky 60/120fps slow motion.", color = EditorTextSecondary, fontSize = 10.sp)
            }
            Switch(
                checked = config.enabled,
                onCheckedChange = { onChange(config.copy(enabled = it)) },
                colors = SwitchDefaults.colors(checkedThumbColor = CyanLaser, checkedTrackColor = ElectricBlue),
                modifier = Modifier.testTag("optical_flow_switch")
            )
        }
        if (config.enabled) {
            ExpansionSliderRow("Flow Blend", config.smoothness, 0.15f..1.0f) {
                onChange(config.copy(smoothness = it))
            }
        }
    }
}

@Composable
private fun ExpansionSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, color = EditorTextSecondary, fontSize = 11.sp, modifier = Modifier.width(74.dp))
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = CyanLaser),
            modifier = Modifier.weight(1f).height(26.dp)
        )
        Text(
            String.format(Locale.US, "%.2f", value),
            color = EditorTextPrimary,
            fontSize = 11.sp,
            modifier = Modifier.width(38.dp)
        )
    }
}
