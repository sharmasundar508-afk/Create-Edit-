package com.example.ui.components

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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.media.TextFontResources
import com.example.model.OverlayBlendMode
import com.example.model.TextAlignOption
import com.example.model.TextAnimationPreset
import com.example.model.TextCaseOption
import com.example.model.TextLoopAnimation
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.TealTransition
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletEffect
import java.util.Locale
import kotlin.math.roundToInt

private enum class TextStudioSubTab(val label: String) {
    PRESETS("Text & Presets"),
    FONT("Typography"),
    STYLE("Style & FX"),
    ANIMATE("Animate"),
    TIMING("Timing")
}

@Composable
fun TextOverlayInspectorPanelContent(
    overlays: List<TextOverlayItem>,
    selectedOverlay: TextOverlayItem?,
    totalDurationMs: Long,
    hasMainClips: Boolean,
    onAddTitle: (String) -> Unit,
    onSelectTitle: (String) -> Unit,
    onUpdateTitle: (String?, String, (TextOverlayItem) -> TextOverlayItem) -> Unit,
    onUpdateTiming: (String, Long?, Long?, Boolean) -> Unit,
    onDuplicateTitle: () -> Unit,
    onDeleteTitle: () -> Unit,
    onSplitTitle: (() -> Unit)? = null,
    onOpenAutoCaptions: (() -> Unit)? = null,
    onOpenTextToSpeech: (() -> Unit)? = null,
    onOpenAutoLyrics: (() -> Unit)? = null,
    onOpen3DStudio: (() -> Unit)? = null,
    customFonts: List<com.example.model.CustomFontEntry> = emptyList(),
    onImportCustomFont: () -> Unit = {},
    currentPlayheadMs: Long = 0L,
    onUpsertTextKeyframe: (() -> Unit)? = null,
    onDeleteTextKeyframe: (() -> Unit)? = null,
    onJumpTextKeyframe: ((Boolean) -> Unit)? = null,
    onApplyTextKeyframePreset: ((String) -> Unit)? = null,
    onClearTextKeyframes: (() -> Unit)? = null
) {
    var activeSubTab by remember { mutableStateOf(TextStudioSubTab.PRESETS) }

    val colorSwatches = listOf(
        0xFFFFFFFFL to "White",
        0xFFFACC15L to "Yellow",
        0xFF00E5FFL to "Cyan",
        0xFFFF4D6DL to "Neon Pink",
        0xFF34D399L to "Mint",
        0xFFA855F7L to "Violet",
        0xFFF97316L to "Orange",
        0xFF090D16L to "Black"
    )
    val pillSwatches = listOf(
        0x00000000L to "None",
        0xFF0F172AL to "Slate",
        0xFF000000L to "Black",
        0xFF1D4ED8L to "Cobalt",
        0xFF9F1239L to "Crimson",
        0xFFFACC15L to "Yellow"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 315.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1-Click Viral Templates + Add Title Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { onAddTitle("default") },
                enabled = hasMainClips,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberSpeed,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("text_add_default_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.text_add_title), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            listOf(
                "reels_yellow" to "Reels Yellow",
                "cinema_minimal" to "Cinema Min",
                "neon_cyber" to "Neon Cyber",
                "podcast_box" to "Podcast Box",
                "retro_3d" to "3D Retro Pop"
            ).forEach { (id, label) ->
                TextTemplateVisualCard(
                    templateId = id,
                    label = label,
                    enabled = hasMainClips,
                    onClick = { onAddTitle(id) },
                    modifier = Modifier.testTag("text_template_$id")
                )
            }
            if (onOpenAutoCaptions != null) {
                OutlinedButton(
                    onClick = onOpenAutoCaptions,
                    enabled = hasMainClips,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp).testTag("text_open_auto_captions")
                ) { Text("Auto Captions", style = MaterialTheme.typography.labelSmall, color = CyanAccentText) }
            }
            if (onOpenTextToSpeech != null) {
                OutlinedButton(
                    onClick = onOpenTextToSpeech,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp).testTag("text_open_tts")
                ) { Text("Text-to-Speech", style = MaterialTheme.typography.labelSmall, color = CyanAccentText) }
            }
            if (onOpenAutoLyrics != null) {
                OutlinedButton(
                    onClick = onOpenAutoLyrics,
                    enabled = hasMainClips,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp).testTag("text_open_auto_lyrics")
                ) { Text("Auto Lyrics", style = MaterialTheme.typography.labelSmall, color = CyanAccentText) }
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
                Icon(Icons.Filled.Title, contentDescription = null, tint = AmberSpeed, modifier = Modifier.size(28.dp))
                Text(stringResource(R.string.text_empty_title), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    "Pick any viral template above or tap Add Title. Drag, resize & rotate directly on the canvas!",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            return
        }

        // Layer Chips + Duplicate / Split / Lock / Hide / Delete Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            overlays.forEachIndexed { idx, item ->
                val isSelected = item.id == selectedOverlay.id
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) AmberSpeed.copy(alpha = 0.22f) else StudioElevated)
                        .border(1.dp, if (isSelected) AmberSpeed else StudioBorder, RoundedCornerShape(8.dp))
                        .clickable { onSelectTitle(item.id) }
                        .padding(horizontal = 9.dp)
                        .testTag("text_layer_chip_$idx")
                ) {
                    Text(
                        text = "T${idx + 1}: ${item.text.replace('\n', ' ').take(10)}${if (item.isHidden) " (Hidden)" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) AmberSpeed else TextPrimary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            MiniLayerIconButton(
                icon = Icons.Filled.ContentCopy,
                tint = CyanAccentText,
                desc = "Duplicate",
                tag = "text_duplicate_button",
                onClick = onDuplicateTitle
            )
            if (onSplitTitle != null) {
                MiniLayerIconButton(
                    icon = Icons.Filled.ContentCut,
                    tint = AmberSpeed,
                    desc = "Split Text",
                    tag = "text_split_button",
                    onClick = onSplitTitle
                )
            }
            MiniLayerIconButton(
                icon = if (selectedOverlay.isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                tint = if (selectedOverlay.isLocked) AmberSpeed else TextSecondary,
                desc = "Lock Text",
                tag = "text_lock_button",
                onClick = {
                    onUpdateTitle(null, "Toggle text lock") { it.copy(isLocked = !it.isLocked) }
                }
            )
            MiniLayerIconButton(
                icon = if (selectedOverlay.isHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                tint = if (selectedOverlay.isHidden) RoseTrim else TextSecondary,
                desc = "Hide Text",
                tag = "text_hide_button",
                onClick = {
                    onUpdateTitle(null, "Toggle text visibility") { it.copy(isHidden = !it.isHidden) }
                }
            )
            MiniLayerIconButton(
                icon = Icons.Filled.DeleteOutline,
                tint = RoseTrim,
                desc = "Delete Text",
                tag = "text_delete_button",
                onClick = onDeleteTitle
            )
        }

        // Studio Sub-Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TextStudioSubTab.entries.forEach { tab ->
                val selected = activeSubTab == tab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Color(0xFF121212) else StudioElevated)
                        .border(1.dp, if (selected) CyanLaser else StudioBorder, RoundedCornerShape(8.dp))
                        .clickable { activeSubTab = tab }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("text_subtab_${tab.name.lowercase()}")
                ) {
                    Text(
                        text = tab.label,
                        color = if (selected) CyanLaser else TextPrimary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp
                    )
                }
            }
        }

        when (activeSubTab) {
            TextStudioSubTab.PRESETS -> {
                OutlinedTextField(
                    value = selectedOverlay.text,
                    onValueChange = { nextText ->
                        onUpdateTitle("copy", "Edit title text") { it.copy(text = nextText.take(160)) }
                    },
                    label = { Text("Title Text (Supports English & Hindi / Devanagari)", color = TextSecondary) },
                    maxLines = 3,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = StudioElevated,
                        unfocusedContainerColor = StudioElevated,
                        focusedBorderColor = AmberSpeed,
                        unfocusedBorderColor = StudioBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("text_overlay_input")
                )

                // Quick Position & Reset Rotation/Scale
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Triple("Top", 0f, 0.65f),
                        Triple("Center", 0f, 0f),
                        Triple("Lower 3rd", 0f, -0.62f)
                    ).forEach { (label, px, py) ->
                        OutlinedButton(
                            onClick = {
                                onUpdateTitle(null, "Position $label") { it.copy(positionX = px, positionY = py, rotationDegrees = 0f) }
                            },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).height(32.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
                TextSliderRow("Rotation", "${selectedOverlay.rotationDegrees.roundToInt()}°", selectedOverlay.rotationDegrees, -180f..180f, AmberSpeed) { deg ->
                    onUpdateTitle("rot", "Rotate title") { it.copy(rotationDegrees = deg) }
                }
                TextSliderRow("Scale", "${(selectedOverlay.scale * 100).roundToInt()}%", selectedOverlay.scale, 0.35f..2.5f, CyanLaser) { sc ->
                    onUpdateTitle("scale", "Scale title") { it.copy(scale = sc) }
                }
            }

            TextStudioSubTab.FONT -> {
                // Bundled Google Fonts Picker + Custom .TTF/.OTF Font Importer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeFontLabel = customFonts.firstOrNull { it.filePath == selectedOverlay.customFontPath }?.displayName
                        ?: selectedOverlay.font.displayName
                    Text("Font Library ($activeFontLabel)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    OutlinedButton(
                        onClick = onImportCustomFont,
                        modifier = Modifier.height(30.dp).testTag("import_custom_font_button")
                    ) {
                        Text("+ Import .TTF/.OTF", fontSize = 10.sp, color = CyanLaser)
                    }
                }
                if (customFonts.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customFonts.forEach { cf ->
                            val isSelected = selectedOverlay.customFontPath == cf.filePath
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    onUpdateTitle(null, "Custom Font ${cf.displayName}") {
                                        it.copy(customFontPath = cf.filePath)
                                    }
                                },
                                label = { Text(cf.displayName, fontSize = 11.sp) }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextTitleFont.entries.forEach { font ->
                        val isSelected = selectedOverlay.customFontPath.isNullOrBlank() && selectedOverlay.font == font
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) AmberSpeed.copy(alpha = 0.2f) else StudioElevated)
                                .border(if (isSelected) 1.5.dp else 1.dp, if (isSelected) AmberSpeed else StudioBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    onUpdateTitle(null, "Font ${font.displayName}") {
                                        it.copy(font = font, customFontPath = null)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("text_font_${font.id}")
                        ) {
                            Text(
                                text = if (font == TextTitleFont.NOTO_DEVANAGARI) "अआ Title" else "Aa Title",
                                fontFamily = TextFontResources.composeFontFamily(font),
                                fontSize = 15.sp,
                                color = if (isSelected) AmberSpeed else TextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "${font.displayName.substringBefore(' ')} • ${font.styleTag}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Align + Case row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextAlignOption.entries.forEach { align ->
                        val active = selectedOverlay.textAlign == align
                        FilterChip(
                            selected = active,
                            onClick = { onUpdateTitle(null, "Align ${align.label}") { it.copy(textAlign = align) } },
                            label = { Text(align.label, fontSize = 11.sp) }
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    TextCaseOption.entries.forEach { tc ->
                        val active = selectedOverlay.textCase == tc
                        FilterChip(
                            selected = active,
                            onClick = { onUpdateTitle(null, "Case ${tc.label}") { it.copy(textCase = tc) } },
                            label = { Text(tc.label, fontSize = 11.sp) }
                        )
                    }
                }

                TextSliderRow("Font Size", "${selectedOverlay.fontSizeSp.roundToInt()} sp", selectedOverlay.fontSizeSp, 16f..110f, AmberSpeed) { sz ->
                    onUpdateTitle("size", "Font size") { it.copy(fontSizeSp = sz) }
                }
                TextSliderRow("Weight", "${selectedOverlay.fontWeight}", selectedOverlay.fontWeight.toFloat(), 100f..800f, ElectricBlue) { w ->
                    val snapped = ((w / 100f).roundToInt() * 100).coerceIn(100, 800)
                    onUpdateTitle("weight", "Font weight") { it.copy(fontWeight = snapped) }
                }
                TextSliderRow("Letter Spacing", String.format(Locale.US, "%.2f em", selectedOverlay.letterSpacingEm), selectedOverlay.letterSpacingEm, -0.05f..0.45f, CyanLaser) { trk ->
                    onUpdateTitle("tracking", "Letter spacing") { it.copy(letterSpacingEm = trk) }
                }
                TextSliderRow("Line Height", String.format(Locale.US, "%.2fx", selectedOverlay.lineHeightMult), selectedOverlay.lineHeightMult, 0.9f..1.8f, TealTransition) { lh ->
                    onUpdateTitle("line_h", "Line height") { it.copy(lineHeightMult = lh) }
                }
                TextSliderRow("Curved Text Arc", "${selectedOverlay.curveDegrees.roundToInt()}°", selectedOverlay.curveDegrees, -110f..110f, VioletEffect) { deg ->
                    onUpdateTitle("curve", "Curve text") { it.copy(curveDegrees = deg) }
                }
            }

            TextStudioSubTab.STYLE -> {
                // After Effects Premium Text FX Presets
                Text("After Effects Premium FX Presets", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = CyanLaser)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.model.AeTextPreset.entries.forEach { preset ->
                        val sel = selectedOverlay.aePreset == preset
                        AeTextPresetVisualCard(
                            preset = preset,
                            selected = sel,
                            onClick = {
                                onUpdateTitle(null, "AE Style ${preset.displayName}") {
                                    if (preset == com.example.model.AeTextPreset.NONE) {
                                        it.copy(aePreset = preset, aeExtrusionDepth = 0f, aeGlassBlur = 0f, aeStrokeGradient = false)
                                    } else {
                                        it.copy(
                                            aePreset = preset,
                                            useGradient = true,
                                            textColorHex = preset.rampStartHex,
                                            aeGradientMidColorHex = preset.rampMidHex,
                                            gradientEndColorHex = preset.rampEndHex,
                                            outlineColorHex = preset.strokeColorHex,
                                            outlineWidthDp = preset.strokeWidthDp,
                                            glowColorHex = preset.glowColorHex,
                                            glowIntensity = preset.glowIntensity,
                                            aeExtrusionDepth = preset.extrusionDepth,
                                            aeExtrusionColorHex = preset.extrusionColorHex,
                                            aeGlassBlur = preset.glassBlur,
                                            aeStrokeGradient = preset == com.example.model.AeTextPreset.GRADIENT_EXTRUSION
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.testTag("ae_text_preset_${preset.id}")
                        )
                    }
                }

                // Z-Depth Layering (In Front vs Behind AI Cutout Subject) + Quick 3D Studio Link
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.model.TextDepthLayer.entries.forEach { depth ->
                        FilterChip(
                            selected = selectedOverlay.zDepthLayer == depth,
                            onClick = { onUpdateTitle(null, "Depth ${depth.label}") { it.copy(zDepthLayer = depth) } },
                            label = { Text(if (depth == com.example.model.TextDepthLayer.FRONT) "Front Layer" else "Behind Subject", fontSize = 11.sp) },
                            modifier = Modifier.testTag("text_zdepth_${depth.id}")
                        )
                    }
                    if (onOpen3DStudio != null) {
                        OutlinedButton(
                            onClick = onOpen3DStudio,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(32.dp).testTag("text_open_3d_studio")
                        ) {
                            Text("3D Transform", fontSize = 11.sp, color = CyanLaser)
                        }
                    }
                }

                SwatchStrip("Primary / Ramp Start", colorSwatches, selectedOverlay.textColorHex, "text_fill_color") { hex ->
                    onUpdateTitle(null, "Text color") { it.copy(textColorHex = hex) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("3-Stop Gradient Ramp", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    Switch(
                        checked = selectedOverlay.useGradient,
                        onCheckedChange = { g -> onUpdateTitle(null, "Toggle gradient") { it.copy(useGradient = g) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = CyanLaser)
                    )
                }
                if (selectedOverlay.useGradient) {
                    SwatchStrip("Ramp Mid Color", colorSwatches, selectedOverlay.aeGradientMidColorHex, "text_grad_mid_color") { hex ->
                        onUpdateTitle(null, "Gradient mid color") { it.copy(aeGradientMidColorHex = hex) }
                    }
                    SwatchStrip("Ramp End Color", colorSwatches, selectedOverlay.gradientEndColorHex, "text_grad_color") { hex ->
                        onUpdateTitle(null, "Gradient end color") { it.copy(gradientEndColorHex = hex) }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Gradient Stroke", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Switch(
                            checked = selectedOverlay.aeStrokeGradient,
                            onCheckedChange = { sg -> onUpdateTitle(null, "Gradient stroke") { it.copy(aeStrokeGradient = sg) } },
                            colors = SwitchDefaults.colors(checkedTrackColor = VioletEffect)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Word-by-Word Pop Highlight", style = MaterialTheme.typography.labelMedium, color = AmberSpeed)
                    Switch(
                        checked = selectedOverlay.wordHighlightEnabled,
                        onCheckedChange = { wh ->
                            onUpdateTitle(null, "Word pop highlight") { it.copy(wordHighlightEnabled = wh) }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = AmberSpeed),
                        modifier = Modifier.testTag("text_word_highlight_switch")
                    )
                }
                if (selectedOverlay.wordHighlightEnabled) {
                    SwatchStrip("Active Word Highlight Color", colorSwatches, selectedOverlay.highlightColorHex, "text_word_highlight_color") { hex ->
                        onUpdateTitle(null, "Word highlight color") { it.copy(highlightColorHex = hex) }
                    }
                }
                TextSliderRow("3D Depth Extrusion", "${selectedOverlay.aeExtrusionDepth.roundToInt()} px", selectedOverlay.aeExtrusionDepth, 0f..18f, VioletEffect) { dep ->
                    onUpdateTitle("extrude", "3D Extrusion") { it.copy(aeExtrusionDepth = dep) }
                }
                TextSliderRow("Glassmorphism Backdrop", "${(selectedOverlay.aeGlassBlur * 100).roundToInt()}%", selectedOverlay.aeGlassBlur, 0f..1f, CyanLaser) { gl ->
                    onUpdateTitle("glass", "Glassmorphism") { it.copy(aeGlassBlur = gl) }
                }
                SwatchStrip("Outline / Stroke Color", colorSwatches, selectedOverlay.outlineColorHex, "text_outline_color") { hex ->
                    onUpdateTitle(null, "Outline color") {
                        it.copy(outlineColorHex = hex, outlineWidthDp = if (it.outlineWidthDp < 1f) 3.5f else it.outlineWidthDp)
                    }
                }
                TextSliderRow("Outline Thickness", String.format(Locale.US, "%.1f dp", selectedOverlay.outlineWidthDp), selectedOverlay.outlineWidthDp, 0f..14f, CyanLaser) { w ->
                    onUpdateTitle("outline", "Outline width") { it.copy(outlineWidthDp = w) }
                }
                TextSliderRow("Drop Shadow Opacity", "${(selectedOverlay.shadowOpacity * 100).roundToInt()}%", selectedOverlay.shadowOpacity, 0f..1f, TextSecondary) { op ->
                    onUpdateTitle("sh_op", "Shadow opacity") { it.copy(shadowOpacity = op, shadowBlur = if (it.shadowBlur < 1f && op > 0.05f) 8f else it.shadowBlur) }
                }
                if (selectedOverlay.shadowOpacity > 0.02f) {
                    TextSliderRow("Shadow Blur", "${selectedOverlay.shadowBlur.roundToInt()} px", selectedOverlay.shadowBlur, 1f..26f, TextSecondary) { b ->
                        onUpdateTitle("sh_blur", "Shadow blur") { it.copy(shadowBlur = b) }
                    }
                }
                SwatchStrip("Neon Glow Color", colorSwatches, selectedOverlay.glowColorHex, "text_glow_color") { hex ->
                    onUpdateTitle(null, "Glow color") { it.copy(glowColorHex = hex, glowIntensity = if (it.glowIntensity < 0.1f) 0.7f else it.glowIntensity) }
                }
                TextSliderRow("Neon Glow Intensity", "${(selectedOverlay.glowIntensity * 100).roundToInt()}%", selectedOverlay.glowIntensity, 0f..1f, CyanLaser) { gl ->
                    onUpdateTitle("glow", "Neon glow") { it.copy(glowIntensity = gl) }
                }
                // Text Bubble Selector
                Text("Text Bubble", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.model.TextBubblePreset.entries.forEach { preset ->
                        TextBubbleVisualCard(
                            preset = preset,
                            selected = selectedOverlay.bubblePreset == preset,
                            onClick = { onUpdateTitle(null, "Bubble ${preset.displayName}") { it.copy(bubblePreset = preset) } },
                            modifier = Modifier.testTag("text_bubble_${preset.id}")
                        )
                    }
                }
                SwatchStrip("Background Pill / Box", pillSwatches, selectedOverlay.backgroundColorHex, "text_bg_color") { hex ->
                    onUpdateTitle(null, "Background box") { it.copy(backgroundColorHex = hex) }
                }
                if (((selectedOverlay.backgroundColorHex ushr 24) and 0xFFL) > 0L) {
                    TextSliderRow("Box Opacity", "${(selectedOverlay.backgroundOpacity * 100).roundToInt()}%", selectedOverlay.backgroundOpacity, 0.1f..1f, AmberSpeed) { o ->
                        onUpdateTitle("bg_op", "Pill opacity") { it.copy(backgroundOpacity = o) }
                    }
                    TextSliderRow("Box Corner Radius", "${selectedOverlay.backgroundCornerRadiusDp.roundToInt()} dp", selectedOverlay.backgroundCornerRadiusDp, 0f..36f, AmberSpeed) { r ->
                        onUpdateTitle("bg_rad", "Pill radius") { it.copy(backgroundCornerRadiusDp = r) }
                    }
                }
                TextSliderRow("Master Opacity", "${(selectedOverlay.opacity * 100).roundToInt()}%", selectedOverlay.opacity, 0.1f..1f, ElectricBlue) { op ->
                    onUpdateTitle("op", "Text opacity") { it.copy(opacity = op) }
                }
                // Blend Mode Selector
                Text("Blend Mode", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OverlayBlendMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedOverlay.blendMode == mode,
                            onClick = { onUpdateTitle(null, "Blend ${mode.label}") { it.copy(blendMode = mode) } },
                            label = { Text(mode.label, fontSize = 11.sp) }
                        )
                    }
                }
            }

            TextStudioSubTab.ANIMATE -> {
                val animPreviewPhase = rememberPreviewLoopPhase(durationMs = 2000)
                Text("After Effects Kinetic Animators", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = CyanLaser)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.model.AeKineticAnimator.entries.forEach { anim ->
                        val sel = selectedOverlay.aeAnimator == anim
                        AeKineticAnimatorVisualCard(
                            animator = anim,
                            selected = sel,
                            phase = animPreviewPhase,
                            onClick = { onUpdateTitle(null, "Kinetic ${anim.displayName}") { it.copy(aeAnimator = anim) } },
                            modifier = Modifier.testTag("ae_kinetic_anim_${anim.id}")
                        )
                    }
                }
                if (selectedOverlay.aeAnimator != com.example.model.AeKineticAnimator.NONE) {
                    TextSliderRow(
                        label = "Kinetic Speed",
                        valueText = String.format(Locale.US, "%.2fx", selectedOverlay.aeAnimatorSpeed),
                        value = selectedOverlay.aeAnimatorSpeed,
                        range = 0.25f..2.5f,
                        accent = VioletEffect
                    ) { sp ->
                        onUpdateTitle("ae_spd", "Kinetic speed") { it.copy(aeAnimatorSpeed = sp) }
                    }
                }
                AnimationPresetRow("In Animation", selectedOverlay.entryAnimation, TealTransition, "text_entry_anim", animPreviewPhase) { preset ->
                    onUpdateTitle(null, "Entry ${preset.displayName}") { it.copy(entryAnimation = preset) }
                }
                AnimationPresetRow("Out Animation", selectedOverlay.exitAnimation, VioletEffect, "text_exit_anim", animPreviewPhase) { preset ->
                    onUpdateTitle(null, "Exit ${preset.displayName}") { it.copy(exitAnimation = preset) }
                }
                Text("Loop Animation", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextLoopAnimation.entries.forEach { loop ->
                        TextAnimationVisualCard(
                            label = loop.displayName,
                            selected = selectedOverlay.loopAnimation == loop,
                            accent = AmberSpeed,
                            phase = animPreviewPhase,
                            loopPreset = loop,
                            onClick = { onUpdateTitle(null, "Loop ${loop.displayName}") { it.copy(loopAnimation = loop) } },
                            modifier = Modifier.testTag("text_loop_anim_${loop.id}")
                        )
                    }
                }
                TextSliderRow(
                    label = "Animation Duration",
                    valueText = String.format(Locale.US, "%.2fs", selectedOverlay.animationDurationMs / 1000.0),
                    value = selectedOverlay.animationDurationMs.toFloat(),
                    range = 150f..1500f,
                    accent = TealTransition
                ) { raw ->
                    val snapped = ((raw / 50f).roundToInt() * 50L).coerceIn(150L, 1500L)
                    onUpdateTitle("anim_dur", "Animation duration") { it.copy(animationDurationMs = snapped) }
                }

                // Pro Title Keyframe Motion (Smooth Panning, Zooming, Rotation & Opacity Over Time)
                val localMs = (currentPlayheadMs - selectedOverlay.startTimeMs).coerceIn(0L, selectedOverlay.durationMs)
                val nearKf = com.example.media.TransformKeyframeEngine.findNearestKeyframe(selectedOverlay.keyframes, localMs)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioElevated)
                        .border(1.dp, if (selectedOverlay.keyframes.isNotEmpty()) CyanLaser.copy(alpha = 0.5f) else StudioBorder, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Title Keyframe Motion (${selectedOverlay.keyframes.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = CyanLaser
                            )
                            Text(
                                "Animate pan, zoom, rotation & opacity at ${formatTimecode(localMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        if (selectedOverlay.keyframes.isNotEmpty() && onClearTextKeyframes != null) {
                            OutlinedButton(
                                onClick = onClearTextKeyframes,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp).testTag("text_kf_clear_button")
                            ) {
                                Text("Clear", fontSize = 10.sp, color = RoseTrim)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (onJumpTextKeyframe != null) {
                            OutlinedButton(
                                onClick = { onJumpTextKeyframe(false) },
                                enabled = selectedOverlay.keyframes.isNotEmpty(),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(32.dp).testTag("text_kf_prev_button")
                            ) { Text("◀ Prev", fontSize = 11.sp, color = TextPrimary) }
                        }
                        Button(
                            onClick = { onUpsertTextKeyframe?.invoke() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (nearKf != null) AmberSpeed else CyanLaser,
                                contentColor = Color(0xFF0B0C10)
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).height(32.dp).testTag("text_kf_upsert_button")
                        ) {
                            Text(
                                if (nearKf != null) "◆ Update Keyframe" else "◆ + Add Keyframe",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (nearKf != null && onDeleteTextKeyframe != null) {
                            OutlinedButton(
                                onClick = onDeleteTextKeyframe,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(32.dp).testTag("text_kf_delete_button")
                            ) { Text("Del", fontSize = 11.sp, color = RoseTrim) }
                        }
                        if (onJumpTextKeyframe != null) {
                            OutlinedButton(
                                onClick = { onJumpTextKeyframe(true) },
                                enabled = selectedOverlay.keyframes.isNotEmpty(),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(32.dp).testTag("text_kf_next_button")
                            ) { Text("Next ▶", fontSize = 11.sp, color = TextPrimary) }
                        }
                    }

                    // Keyframe Easing Curve Chips
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        com.example.model.KeyframeEasingGraph.entries.forEach { ease ->
                            FilterChip(
                                selected = selectedOverlay.keyframeEasing == ease,
                                onClick = {
                                    onUpdateTitle(null, "Title easing ${ease.displayName}") {
                                        it.copy(keyframeEasing = ease)
                                    }
                                },
                                label = { Text(ease.displayName, fontSize = 10.sp) }
                            )
                        }
                    }

                    // 1-Tap Title Motion Presets
                    if (onApplyTextKeyframePreset != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "pan_glide" to "Pan Glide",
                                "zoom_punch" to "Zoom Punch",
                                "spin_reveal" to "Spin Drift",
                                "fade_float" to "Fade Float"
                            ).forEach { (pid, plabel) ->
                                OutlinedButton(
                                    onClick = { onApplyTextKeyframePreset(pid) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(28.dp).testTag("text_kf_preset_$pid")
                                ) {
                                    Text(plabel, fontSize = 10.sp, color = AmberSpeed)
                                }
                            }
                        }
                    }
                }
            }

            TextStudioSubTab.TIMING -> {
                val safeTotalMs = totalDurationMs.coerceAtLeast(1_000L)
                val maxStart = (safeTotalMs - 400L).coerceAtLeast(100L).toFloat()
                TextSliderRow(
                    label = "Start Time",
                    valueText = formatTimecode(selectedOverlay.startTimeMs),
                    value = selectedOverlay.startTimeMs.toFloat().coerceIn(0f, maxStart),
                    range = 0f..maxStart,
                    accent = ElectricBlue
                ) { startF ->
                    onUpdateTiming(selectedOverlay.id, startF.toLong(), null, true)
                }
                val maxDur = (safeTotalMs - selectedOverlay.startTimeMs).coerceAtLeast(500L).toFloat()
                TextSliderRow(
                    label = "Duration",
                    valueText = String.format(Locale.US, "%.1fs", selectedOverlay.durationMs / 1000.0),
                    value = selectedOverlay.durationMs.toFloat().coerceIn(400f, maxDur),
                    range = 400f..maxDur,
                    accent = AmberSpeed
                ) { durF ->
                    onUpdateTiming(selectedOverlay.id, null, durF.toLong(), true)
                }
            }
        }
    }
}

@Composable
private fun MiniLayerIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    desc: String,
    tag: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
        modifier = Modifier.height(32.dp).testTag(tag)
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun TextSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = StudioCard
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}

@Composable
private fun SwatchStrip(
    label: String,
    swatches: List<Pair<Long, String>>,
    selectedHex: Long,
    tagPrefix: String,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            swatches.forEachIndexed { idx, (hex, name) ->
                val isSelected = selectedHex == hex
                val isTransparent = ((hex ushr 24) and 0xFFL) == 0L
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) AmberSpeed.copy(alpha = 0.2f) else StudioElevated)
                        .border(if (isSelected) 1.5.dp else 1.dp, if (isSelected) AmberSpeed else StudioBorder, RoundedCornerShape(8.dp))
                        .clickable { onSelect(hex) }
                        .padding(horizontal = 8.dp)
                        .testTag("${tagPrefix}_$idx")
                ) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(if (isTransparent) StudioCard else Color(hex))
                            .border(1.dp, if (isTransparent) RoseTrim else StudioBorder, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(name, style = MaterialTheme.typography.labelSmall, color = if (isSelected) AmberSpeed else TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun AnimationPresetRow(
    label: String,
    selected: TextAnimationPreset,
    accent: Color,
    tagPrefix: String,
    phase: Float,
    onSelect: (TextAnimationPreset) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextAnimationPreset.entries.forEach { preset ->
                TextAnimationVisualCard(
                    label = preset.displayName,
                    selected = selected == preset,
                    accent = accent,
                    phase = phase,
                    inOutPreset = preset,
                    onClick = { onSelect(preset) },
                    modifier = Modifier.testTag("${tagPrefix}_${preset.id}")
                )
            }
        }
    }
}
