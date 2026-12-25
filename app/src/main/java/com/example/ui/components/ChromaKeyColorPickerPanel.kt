package com.example.ui.components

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
import androidx.compose.material.icons.filled.Colorize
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.media.ChromaKeyMath
import com.example.model.ChromaKeyColor
import com.example.model.ChromaKeyConfig
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.TealTransition
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun ChromaKeyColorPickerPanelContent(
    config: ChromaKeyConfig,
    isEyedropperActive: Boolean,
    onUpdate: ((ChromaKeyConfig) -> ChromaKeyConfig) -> Unit,
    onToggleEyedropper: (Boolean) -> Unit,
    onPickCustomColorHex: (Long, Boolean) -> Unit
) {
    val effectiveHex = config.effectiveKeyColorHex
    val parsedHsv = remember(effectiveHex) { ChromaKeyMath.argbLongToHsv(effectiveHex) }
    var hue by remember { mutableFloatStateOf(parsedHsv.hueDeg) }
    var sat by remember { mutableFloatStateOf(parsedHsv.saturation) }
    var value by remember { mutableFloatStateOf(parsedHsv.value) }

    LaunchedEffect(effectiveHex) {
        val next = ChromaKeyMath.argbLongToHsv(effectiveHex)
        hue = next.hueDeg
        sat = next.saturation
        value = next.value
    }

    val backdrops = listOf(
        0xFF0F172A to "Obsidian",
        0xFF1D4ED8 to "Studio Blue",
        0xFF7C3AED to "Neon Purple",
        0xFF000000 to "Pure Black",
        0xFFFFFFFF to "White Cyclo"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 300.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header toggle + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.chroma_enable_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.chroma_enable_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            OutlinedButton(
                onClick = {
                    if (isEyedropperActive) onToggleEyedropper(false)
                    onUpdate { ChromaKeyConfig() }
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("chroma_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Reset chroma key",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            }
            Switch(
                checked = config.enabled,
                onCheckedChange = { enabled -> onUpdate { it.copy(enabled = enabled) } },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = EmeraldChroma
                ),
                modifier = Modifier.testTag("chroma_enable_switch")
            )
        }

        // Active Key Color Badge + Frame Eyedropper CTA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(effectiveHex))
                    .border(1.5.dp, StudioBorder, RoundedCornerShape(8.dp))
                    .testTag("chroma_active_swatch")
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ChromaKeyMath.formatHexRgb(effectiveHex),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (config.keyColor == ChromaKeyColor.CUSTOM) {
                        "Custom HSV Key • H ${hue.roundToInt()}°"
                    } else {
                        config.keyColor.label
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Button(
                onClick = { onToggleEyedropper(!isEyedropperActive) },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isEyedropperActive) RoseTrim else EmeraldChroma,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("chroma_eyedropper_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Colorize,
                    contentDescription = stringResource(R.string.cd_chroma_eyedropper),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isEyedropperActive) {
                        stringResource(R.string.chroma_eyedropper_cancel)
                    } else {
                        stringResource(R.string.chroma_eyedropper_sample)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Studio Quick Preset Pills (Green Screen, Blue Screen, Cyan, Magenta, Custom)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChromaKeyColor.entries.forEach { kc ->
                val selected = config.keyColor == kc
                val swatchColor = if (kc == ChromaKeyColor.CUSTOM) Color(config.customKeyColorHex) else Color(kc.argb)
                val pillLabel = when (kc) {
                    ChromaKeyColor.GREEN -> "Green Screen"
                    ChromaKeyColor.BLUE -> "Blue Screen"
                    else -> kc.label.substringBefore(" ")
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) EmeraldChroma.copy(alpha = 0.22f) else StudioElevated)
                        .border(
                            1.dp,
                            if (selected) EmeraldChroma else StudioBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            onUpdate { it.copy(keyColor = kc, enabled = true) }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("chroma_preset_${kc.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(1.dp, StudioBorder, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = pillLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) EmeraldChroma else TextPrimary,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        // Interactive 2D HSV Saturation-Value Picker Canvas
        Text(
            text = stringResource(R.string.chroma_picker_label),
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .pointerInput(hue) {
                    detectTapGestures { offset ->
                        val nextS = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val nextV = (1f - offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        sat = nextS
                        value = nextV
                        onPickCustomColorHex(ChromaKeyMath.hsvToArgbLong(hue, nextS, nextV), false)
                    }
                }
                .pointerInput(hue) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val pos = change.position
                        val nextS = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val nextV = (1f - pos.y / size.height.toFloat()).coerceIn(0f, 1f)
                        sat = nextS
                        value = nextV
                        onPickCustomColorHex(ChromaKeyMath.hsvToArgbLong(hue, nextS, nextV), false)
                    }
                }
                .testTag("chroma_sv_pad")
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val pureHueColor = Color(ChromaKeyMath.hsvToArgbLong(hue, 1f, 1f))
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor))
                )
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black))
                )
                val cx = (sat.coerceIn(0f, 1f) * size.width)
                val cy = ((1f - value.coerceIn(0f, 1f)) * size.height)
                drawCircle(
                    color = Color.Black.copy(alpha = 0.7f),
                    radius = 11f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.5f)
                )
                drawCircle(
                    color = Color.White,
                    radius = 9f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.5f)
                )
            }
        }

        // Interactive 360-degree Hue Spectrum Bar (with generous touch target)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                .pointerInput(sat, value) {
                    detectTapGestures { offset ->
                        val nextH = ((offset.x / size.width.toFloat()).coerceIn(0f, 1f)) * 360f
                        hue = nextH
                        onPickCustomColorHex(ChromaKeyMath.hsvToArgbLong(nextH, sat, value), false)
                    }
                }
                .pointerInput(sat, value) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val nextH = ((change.position.x / size.width.toFloat()).coerceIn(0f, 1f)) * 360f
                        hue = nextH
                        onPickCustomColorHex(ChromaKeyMath.hsvToArgbLong(nextH, sat, value), false)
                    }
                }
                .testTag("chroma_hue_bar")
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val spectrum = listOf(
                    Color(0xFFFF0000),
                    Color(0xFFFFFF00),
                    Color(0xFF00FF00),
                    Color(0xFF00FFFF),
                    Color(0xFF0000FF),
                    Color(0xFFFF00FF),
                    Color(0xFFFF0000)
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(spectrum),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                val hx = ((hue / 360f).coerceIn(0f, 1f)) * size.width
                drawCircle(
                    color = Color.White,
                    radius = 11f,
                    center = Offset(hx, size.height * 0.5f)
                )
                drawCircle(
                    color = Color(ChromaKeyMath.hsvToArgbLong(hue, 1f, 1f)),
                    radius = 7.5f,
                    center = Offset(hx, size.height * 0.5f)
                )
            }
        }

        // Keying Sliders: Tolerance, Edge Feather, and Spill Suppression
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Tolerance (${(config.sensitivity * 100).roundToInt()}%)",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Text(
                text = "Edge Feather (${(config.smoothness * 100).roundToInt()}%)",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Slider(
                value = config.sensitivity,
                onValueChange = { v -> onUpdate { it.copy(sensitivity = v, enabled = true) } },
                valueRange = 0.08f..0.75f,
                colors = SliderDefaults.colors(
                    thumbColor = EmeraldChroma,
                    activeTrackColor = EmeraldChroma,
                    inactiveTrackColor = StudioCard
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chroma_sensitivity_slider")
            )
            Slider(
                value = config.smoothness,
                onValueChange = { v -> onUpdate { it.copy(smoothness = v, enabled = true) } },
                valueRange = 0.02f..0.42f,
                colors = SliderDefaults.colors(
                    thumbColor = CyanLaser,
                    activeTrackColor = CyanLaser,
                    inactiveTrackColor = StudioCard
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chroma_smoothness_slider")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.chroma_spill_label),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Text(
                text = "${(config.spillSuppression * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = TealTransition,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = config.spillSuppression,
            onValueChange = { v -> onUpdate { it.copy(spillSuppression = v, enabled = true) } },
            valueRange = 0.0f..1.0f,
            colors = SliderDefaults.colors(
                thumbColor = TealTransition,
                activeTrackColor = TealTransition,
                inactiveTrackColor = StudioCard
            ),
            modifier = Modifier.testTag("chroma_spill_slider")
        )

        // Replacement Backdrop Swatches
        Text(
            text = "Replacement Backdrop",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            backdrops.forEach { (hex, label) ->
                val selected = config.backdropColorHex == hex
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioElevated)
                        .border(
                            1.5.dp,
                            if (selected) CyanLaser else StudioBorder,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onUpdate { it.copy(backdropColorHex = hex, enabled = true) } }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("chroma_backdrop_${label.lowercase().replace(" ", "_")}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(1.dp, StudioBorder, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
            }
        }
    }
}
