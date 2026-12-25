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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ColorGradingConfig
import com.example.model.ColorGradingTab
import com.example.model.ColorLutPreset
import com.example.model.ColorWheelOffset
import com.example.model.CurveChannel
import com.example.model.HslColorChannel
import com.example.model.ToneCurveValues
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val GradeDarkBg = Color(0xFF0E131B)
private val GradeCard = Color(0xFF171F2B)
private val GradeBorder = Color(0xFF283446)
private val GradeCyan = Color(0xFF00E5FF)
private val GradeText = Color(0xFFF1F5F9)
private val GradeMuted = Color(0xFF94A3B8)

@Composable
fun ColorGradingInspectorPanel(
    config: ColorGradingConfig,
    isCompareHoldActive: Boolean,
    splitWipePosition: Float?,
    showHistogram: Boolean,
    sampleBitmap: android.graphics.Bitmap? = null,
    onUpdateConfig: (String?, String, (ColorGradingConfig) -> ColorGradingConfig) -> Unit,
    onResetAll: () -> Unit,
    onSetCompareHold: (Boolean) -> Unit,
    onSetSplitWipe: (Float?) -> Unit,
    onToggleHistogram: () -> Unit,
    onPickCubeLut: () -> Unit,
    onMatchPreviousClip: (() -> Unit)? = null,
    onApplyGradeToAllClips: (() -> Unit)? = null,
    onAddKeyframe: (() -> Unit)? = null,
    onClearKeyframes: (() -> Unit)? = null
) {
    var activeTab by remember { mutableStateOf(ColorGradingTab.BASIC) }
    var selectedHslChannel by remember { mutableStateOf(HslColorChannel.RED) }
    var selectedCurveChannel by remember { mutableStateOf(CurveChannel.MASTER) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GradeDarkBg)
            .border(1.dp, GradeBorder, RoundedCornerShape(14.dp))
            .padding(10.dp)
            .heightIn(max = 330.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Utility Bar: Hold to Compare, Split Wipe, RGB Histogram, Reset All
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isCompareHoldActive) GradeCyan else GradeCard)
                    .border(1.dp, if (isCompareHoldActive) GradeCyan else GradeBorder, RoundedCornerShape(8.dp))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                onSetCompareHold(true)
                                tryAwaitRelease()
                                onSetCompareHold(false)
                            }
                        )
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("color_hold_compare_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Compare,
                        contentDescription = "Hold to Compare",
                        tint = if (isCompareHoldActive) Color(0xFF041016) else GradeCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isCompareHoldActive) "BEFORE" else "Hold Compare",
                        color = if (isCompareHoldActive) Color(0xFF041016) else GradeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (splitWipePosition != null) GradeCyan.copy(alpha = 0.2f) else GradeCard)
                    .border(1.dp, if (splitWipePosition != null) GradeCyan else GradeBorder, RoundedCornerShape(8.dp))
                    .clickable { onSetSplitWipe(if (splitWipePosition == null) 0.5f else null) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("color_split_wipe_toggle")
            ) {
                Text(
                    text = if (splitWipePosition != null) "Split Wipe ON" else "Split Wipe",
                    color = if (splitWipePosition != null) GradeCyan else GradeText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (showHistogram) GradeCyan.copy(alpha = 0.2f) else GradeCard)
                    .border(1.dp, if (showHistogram) GradeCyan else GradeBorder, RoundedCornerShape(8.dp))
                    .clickable { onToggleHistogram() }
                    .padding(horizontal = 9.dp, vertical = 6.dp)
                    .testTag("color_histogram_toggle")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.BarChart, contentDescription = "RGB Histogram", tint = GradeCyan, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("RGB Scope", color = if (showHistogram) GradeCyan else GradeText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(GradeCard)
                    .border(1.dp, GradeBorder, RoundedCornerShape(8.dp))
                    .clickable { onResetAll() }
                    .padding(horizontal = 9.dp, vertical = 6.dp)
                    .testTag("color_reset_all_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset All", tint = GradeMuted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset All", color = GradeMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (onMatchPreviousClip != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(GradeCard)
                        .border(1.dp, GradeCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .clickable { onMatchPreviousClip() }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                        .testTag("color_match_clip_button")
                ) {
                    Text("Auto Match", color = GradeCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (onApplyGradeToAllClips != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(GradeCard)
                        .border(1.dp, GradeBorder, RoundedCornerShape(8.dp))
                        .clickable { onApplyGradeToAllClips() }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                        .testTag("color_apply_all_button")
                ) {
                    Text("Apply All", color = GradeText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (onAddKeyframe != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (config.keyframes.isNotEmpty()) GradeCyan.copy(alpha = 0.22f) else GradeCard)
                        .border(
                            1.dp,
                            if (config.keyframes.isNotEmpty()) GradeCyan else GradeBorder,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onAddKeyframe() }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                        .testTag("color_add_keyframe_button")
                ) {
                    Text(
                        text = if (config.keyframes.isEmpty()) "+ Keyframe" else "+ KF (${config.keyframes.size})",
                        color = if (config.keyframes.isNotEmpty()) GradeCyan else GradeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (onClearKeyframes != null && config.keyframes.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(GradeCard)
                        .border(1.dp, GradeBorder, RoundedCornerShape(8.dp))
                        .clickable { onClearKeyframes() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("color_clear_keyframes_button")
                ) {
                    Text("Clear KFs", color = GradeMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Optional Split-Screen Wipe Slider
        if (splitWipePosition != null) {
            GradeSliderRow(
                label = "Before / After Split Line",
                value = splitWipePosition,
                range = 0.05f..0.95f,
                displayValue = "${(splitWipePosition * 100).roundToInt()}%",
                onValueChange = { onSetSplitWipe(it) },
                onReset = { onSetSplitWipe(0.5f) }
            )
        }

        // 5 Color Grading Studio Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ColorGradingTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) GradeCyan else GradeCard)
                        .border(1.dp, if (selected) GradeCyan else GradeBorder, RoundedCornerShape(8.dp))
                        .clickable { activeTab = tab }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                        .testTag("color_tab_${tab.name.lowercase()}")
                ) {
                    Text(
                        text = tab.label,
                        color = if (selected) Color(0xFF041016) else GradeText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        when (activeTab) {
            ColorGradingTab.BASIC -> BasicAdjustSection(config, onUpdateConfig)
            ColorGradingTab.HSL -> HslMixerSection(
                config = config,
                selectedChannel = selectedHslChannel,
                onSelectChannel = { selectedHslChannel = it },
                onUpdateConfig = onUpdateConfig
            )
            ColorGradingTab.CURVES -> CurvesEditorSection(
                config = config,
                sampleBitmap = sampleBitmap,
                selectedChannel = selectedCurveChannel,
                onSelectChannel = { selectedCurveChannel = it },
                onUpdateConfig = onUpdateConfig
            )
            ColorGradingTab.WHEELS -> ColorWheelsSection(config, onUpdateConfig)
            ColorGradingTab.LUTS -> LutPresetsSection(config, sampleBitmap, onUpdateConfig, onPickCubeLut)
            ColorGradingTab.RETOUCH -> BeautyRetouchSection(config, onUpdateConfig)
        }
    }
}

@Composable
private fun BeautyRetouchSection(
    config: ColorGradingConfig,
    onUpdateConfig: (String?, String, (ColorGradingConfig) -> ColorGradingConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Portrait Face Beauty & Studio Relight (GPU Real-Time)",
            color = GradeCyan,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        GradeSliderRow(
            label = "Skin Smooth (Edge-Preserving)",
            value = config.skinSmooth,
            range = 0f..1f,
            displayValue = "${(config.skinSmooth * 100).roundToInt()}%",
            onValueChange = { v -> onUpdateConfig("beauty_smooth", "Skin Smooth") { it.copy(skinSmooth = v) } },
            onReset = { onUpdateConfig(null, "Reset Skin Smooth") { it.copy(skinSmooth = 0f) } }
        )
        GradeSliderRow(
            label = "Skin Brighten",
            value = config.skinBrighten,
            range = 0f..1f,
            displayValue = "${(config.skinBrighten * 100).roundToInt()}%",
            onValueChange = { v -> onUpdateConfig("beauty_brighten", "Skin Brighten") { it.copy(skinBrighten = v) } },
            onReset = { onUpdateConfig(null, "Reset Skin Brighten") { it.copy(skinBrighten = 0f) } }
        )
        GradeSliderRow(
            label = "Face Studio Relight",
            value = config.faceRelight,
            range = 0f..1f,
            displayValue = "${(config.faceRelight * 100).roundToInt()}%",
            onValueChange = { v -> onUpdateConfig("beauty_relight", "Face Relight") { it.copy(faceRelight = v) } },
            onReset = { onUpdateConfig(null, "Reset Face Relight") { it.copy(faceRelight = 0f) } }
        )
        GradeSliderRow(
            label = "Teeth & Eye Whiten",
            value = config.teethWhiten,
            range = 0f..1f,
            displayValue = "${(config.teethWhiten * 100).roundToInt()}%",
            onValueChange = { v -> onUpdateConfig("beauty_whiten", "Teeth Whiten") { it.copy(teethWhiten = v) } },
            onReset = { onUpdateConfig(null, "Reset Teeth Whiten") { it.copy(teethWhiten = 0f) } }
        )
    }
}

@Composable
private fun BasicAdjustSection(
    config: ColorGradingConfig,
    onUpdateConfig: (String?, String, (ColorGradingConfig) -> ColorGradingConfig) -> Unit
) {
    Text("LIGHT CONTROLS", color = GradeCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    GradeSliderRow("Brightness", config.brightness, -1f..1f, pctSigned(config.brightness),
        { v -> onUpdateConfig("cg_br", "Brightness") { it.copy(brightness = v) } },
        { onUpdateConfig(null, "Reset Brightness") { it.copy(brightness = 0f) } })
    GradeSliderRow("Contrast", config.contrast, -1f..1f, pctSigned(config.contrast),
        { v -> onUpdateConfig("cg_co", "Contrast") { it.copy(contrast = v) } },
        { onUpdateConfig(null, "Reset Contrast") { it.copy(contrast = 0f) } })
    GradeSliderRow("Exposure (EV)", config.exposure, -1f..1f, formatEvSigned(config.exposure),
        { v -> onUpdateConfig("cg_ex", "Exposure") { it.copy(exposure = v) } },
        { onUpdateConfig(null, "Reset Exposure") { it.copy(exposure = 0f) } })
    GradeSliderRow("Brilliance", config.brilliance, -1f..1f, pctSigned(config.brilliance),
        { v -> onUpdateConfig("cg_bl", "Brilliance") { it.copy(brilliance = v) } },
        { onUpdateConfig(null, "Reset Brilliance") { it.copy(brilliance = 0f) } })
    GradeSliderRow("Highlights", config.highlights, -1f..1f, pctSigned(config.highlights),
        { v -> onUpdateConfig("cg_hi", "Highlights") { it.copy(highlights = v) } },
        { onUpdateConfig(null, "Reset Highlights") { it.copy(highlights = 0f) } })
    GradeSliderRow("Shadows", config.shadows, -1f..1f, pctSigned(config.shadows),
        { v -> onUpdateConfig("cg_sh", "Shadows") { it.copy(shadows = v) } },
        { onUpdateConfig(null, "Reset Shadows") { it.copy(shadows = 0f) } })
    GradeSliderRow("Whites", config.whites, -1f..1f, pctSigned(config.whites),
        { v -> onUpdateConfig("cg_wh", "Whites") { it.copy(whites = v) } },
        { onUpdateConfig(null, "Reset Whites") { it.copy(whites = 0f) } })
    GradeSliderRow("Blacks", config.blacks, -1f..1f, pctSigned(config.blacks),
        { v -> onUpdateConfig("cg_bk", "Blacks") { it.copy(blacks = v) } },
        { onUpdateConfig(null, "Reset Blacks") { it.copy(blacks = 0f) } })

    Text("COLOR CONTROLS", color = GradeCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    GradeSliderRow("Saturation", config.saturation, -1f..1f, pctSigned(config.saturation),
        { v -> onUpdateConfig("cg_sa", "Saturation") { it.copy(saturation = v) } },
        { onUpdateConfig(null, "Reset Saturation") { it.copy(saturation = 0f) } })
    GradeSliderRow("Vibrance", config.vibrance, -1f..1f, pctSigned(config.vibrance),
        { v -> onUpdateConfig("cg_vb", "Vibrance") { it.copy(vibrance = v) } },
        { onUpdateConfig(null, "Reset Vibrance") { it.copy(vibrance = 0f) } })
    GradeSliderRow("Temperature", config.temperature, -1f..1f, pctSigned(config.temperature),
        { v -> onUpdateConfig("cg_tp", "Temperature") { it.copy(temperature = v) } },
        { onUpdateConfig(null, "Reset Temperature") { it.copy(temperature = 0f) } })
    GradeSliderRow("Tint", config.tint, -1f..1f, pctSigned(config.tint),
        { v -> onUpdateConfig("cg_tn", "Tint") { it.copy(tint = v) } },
        { onUpdateConfig(null, "Reset Tint") { it.copy(tint = 0f) } })
    GradeSliderRow("Hue Shift", config.hue, -1f..1f, "${(config.hue * 180).roundToInt()}°",
        { v -> onUpdateConfig("cg_hu", "Hue") { it.copy(hue = v) } },
        { onUpdateConfig(null, "Reset Hue") { it.copy(hue = 0f) } })

    Text("DETAIL & FINISH", color = GradeCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    GradeSliderRow("Sharpen", config.sharpen, 0f..1f, "${(config.sharpen * 100).roundToInt()}%",
        { v -> onUpdateConfig("cg_sp", "Sharpen") { it.copy(sharpen = v) } },
        { onUpdateConfig(null, "Reset Sharpen") { it.copy(sharpen = 0f) } })
    GradeSliderRow("Clarity", config.clarity, -1f..1f, pctSigned(config.clarity),
        { v -> onUpdateConfig("cg_cl", "Clarity") { it.copy(clarity = v) } },
        { onUpdateConfig(null, "Reset Clarity") { it.copy(clarity = 0f) } })
    GradeSliderRow("Fade", config.fade, 0f..1f, "${(config.fade * 100).roundToInt()}%",
        { v -> onUpdateConfig("cg_fd", "Fade") { it.copy(fade = v) } },
        { onUpdateConfig(null, "Reset Fade") { it.copy(fade = 0f) } })
    GradeSliderRow("Vignette", config.vignette, 0f..1f, "${(config.vignette * 100).roundToInt()}%",
        { v -> onUpdateConfig("cg_vg", "Vignette") { it.copy(vignette = v) } },
        { onUpdateConfig(null, "Reset Vignette") { it.copy(vignette = 0f) } })
    GradeSliderRow("Film Grain", config.filmGrain, 0f..1f, "${(config.filmGrain * 100).roundToInt()}%",
        { v -> onUpdateConfig("cg_gr", "Film Grain") { it.copy(filmGrain = v) } },
        { onUpdateConfig(null, "Reset Grain") { it.copy(filmGrain = 0f) } })
}

@Composable
private fun HslMixerSection(
    config: ColorGradingConfig,
    selectedChannel: HslColorChannel,
    onSelectChannel: (HslColorChannel) -> Unit,
    onUpdateConfig: (String?, String, (ColorGradingConfig) -> ColorGradingConfig) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HslColorChannel.entries.forEach { ch ->
            val selected = ch == selectedChannel
            val active = !config.hslFor(ch).isNeutral
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) GradeCard else Color.Transparent)
                    .border(if (selected) 1.5.dp else 1.dp, if (selected) Color(ch.swatchHex) else GradeBorder, RoundedCornerShape(8.dp))
                    .clickable { onSelectChannel(ch) }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .testTag("hsl_channel_${ch.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(ch.swatchHex))
                        .border(if (active) 2.dp else 0.dp, Color.White, CircleShape)
                )
                Text(ch.displayName, color = if (selected) GradeText else GradeMuted, fontSize = 10.sp)
            }
        }
    }

    val current = config.hslFor(selectedChannel)
    GradeSliderRow("${selectedChannel.displayName} Hue", current.hueShift, -1f..1f, pctSigned(current.hueShift),
        { v ->
            onUpdateConfig("hsl_h_${selectedChannel.id}", "HSL Hue") { cfg ->
                val map = cfg.hslChannels.toMutableMap()
                map[selectedChannel] = cfg.hslFor(selectedChannel).copy(hueShift = v)
                cfg.copy(hslChannels = map)
            }
        },
        {
            onUpdateConfig(null, "Reset HSL Hue") { cfg ->
                val map = cfg.hslChannels.toMutableMap()
                map[selectedChannel] = cfg.hslFor(selectedChannel).copy(hueShift = 0f)
                cfg.copy(hslChannels = map)
            }
        })
    GradeSliderRow("${selectedChannel.displayName} Saturation", current.saturation, -1f..1f, pctSigned(current.saturation),
        { v ->
            onUpdateConfig("hsl_s_${selectedChannel.id}", "HSL Sat") { cfg ->
                val map = cfg.hslChannels.toMutableMap()
                map[selectedChannel] = cfg.hslFor(selectedChannel).copy(saturation = v)
                cfg.copy(hslChannels = map)
            }
        },
        {
            onUpdateConfig(null, "Reset HSL Sat") { cfg ->
                val map = cfg.hslChannels.toMutableMap()
                map[selectedChannel] = cfg.hslFor(selectedChannel).copy(saturation = 0f)
                cfg.copy(hslChannels = map)
            }
        })
    GradeSliderRow("${selectedChannel.displayName} Luminance", current.luminance, -1f..1f, pctSigned(current.luminance),
        { v ->
            onUpdateConfig("hsl_l_${selectedChannel.id}", "HSL Luma") { cfg ->
                val map = cfg.hslChannels.toMutableMap()
                map[selectedChannel] = cfg.hslFor(selectedChannel).copy(luminance = v)
                cfg.copy(hslChannels = map)
            }
        },
        {
            onUpdateConfig(null, "Reset HSL Luma") { cfg ->
                val map = cfg.hslChannels.toMutableMap()
                map[selectedChannel] = cfg.hslFor(selectedChannel).copy(luminance = 0f)
                cfg.copy(hslChannels = map)
            }
        })
}

private data class CurvePresetLook(
    val id: String,
    val label: String,
    val master: ToneCurveValues = ToneCurveValues(),
    val red: ToneCurveValues = ToneCurveValues(),
    val green: ToneCurveValues = ToneCurveValues(),
    val blue: ToneCurveValues = ToneCurveValues()
)

private val CINEMATIC_CURVE_PRESETS = listOf(
    CurvePresetLook("linear", "Linear"),
    CurvePresetLook(
        id = "film_scurve",
        label = "Film S",
        master = ToneCurveValues(0.0f, 0.19f, 0.50f, 0.81f, 1.0f)
    ),
    CurvePresetLook(
        id = "matte_fade",
        label = "Matte Fade",
        master = ToneCurveValues(0.09f, 0.24f, 0.50f, 0.77f, 0.94f)
    ),
    CurvePresetLook(
        id = "teal_gold",
        label = "Teal & Gold",
        master = ToneCurveValues(0.02f, 0.22f, 0.51f, 0.80f, 0.98f),
        red = ToneCurveValues(0.0f, 0.21f, 0.52f, 0.79f, 1.0f),
        blue = ToneCurveValues(0.05f, 0.30f, 0.49f, 0.69f, 0.93f)
    ),
    CurvePresetLook(
        id = "cyber_cool",
        label = "Cyber Cool",
        master = ToneCurveValues(0.0f, 0.20f, 0.52f, 0.82f, 1.0f),
        green = ToneCurveValues(0.0f, 0.26f, 0.52f, 0.76f, 1.0f),
        blue = ToneCurveValues(0.06f, 0.31f, 0.56f, 0.82f, 1.0f)
    ),
    CurvePresetLook(
        id = "vintage_warm",
        label = "Vintage",
        master = ToneCurveValues(0.05f, 0.26f, 0.50f, 0.74f, 0.92f),
        red = ToneCurveValues(0.03f, 0.28f, 0.54f, 0.78f, 0.98f),
        blue = ToneCurveValues(0.0f, 0.20f, 0.44f, 0.68f, 0.88f)
    ),
    CurvePresetLook(
        id = "high_contrast",
        label = "Punch HDR",
        master = ToneCurveValues(0.0f, 0.14f, 0.50f, 0.86f, 1.0f)
    )
)

@Composable
private fun CurvesEditorSection(
    config: ColorGradingConfig,
    sampleBitmap: android.graphics.Bitmap?,
    selectedChannel: CurveChannel,
    onSelectChannel: (CurveChannel) -> Unit,
    onUpdateConfig: (String?, String, (ColorGradingConfig) -> ColorGradingConfig) -> Unit
) {
    val activeCurve = when (selectedChannel) {
        CurveChannel.MASTER -> config.masterCurve
        CurveChannel.RED -> config.redCurve
        CurveChannel.GREEN -> config.greenCurve
        CurveChannel.BLUE -> config.blueCurve
    }
    var draggedIdx by remember { mutableIntStateOf(-1) }
    val histData = remember(sampleBitmap, config) {
        analyzeGradedFrameForScopes(sampleBitmap, config)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            CurveChannel.entries.forEach { ch ->
                val active = ch == selectedChannel
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) Color(ch.colorHex).copy(alpha = 0.25f) else GradeCard)
                        .border(1.dp, if (active) Color(ch.colorHex) else GradeBorder, RoundedCornerShape(8.dp))
                        .clickable { onSelectChannel(ch) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("curve_channel_${ch.id}")
                ) {
                    Text(ch.label, color = Color(ch.colorHex), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(GradeCard)
                    .border(1.dp, GradeBorder, RoundedCornerShape(8.dp))
                    .clickable {
                        onUpdateConfig(null, "Reset ${selectedChannel.label} Curve") { cfg ->
                            when (selectedChannel) {
                                CurveChannel.MASTER -> cfg.copy(masterCurve = ToneCurveValues())
                                CurveChannel.RED -> cfg.copy(redCurve = ToneCurveValues())
                                CurveChannel.GREEN -> cfg.copy(greenCurve = ToneCurveValues())
                                CurveChannel.BLUE -> cfg.copy(blueCurve = ToneCurveValues())
                            }
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .testTag("curve_reset_channel")
            ) {
                Text("Reset", color = GradeCyan, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(GradeCard)
                    .border(1.dp, GradeBorder, RoundedCornerShape(8.dp))
                    .clickable {
                        onUpdateConfig(null, "Reset All RGB Curves") { cfg ->
                            cfg.copy(
                                masterCurve = ToneCurveValues(),
                                redCurve = ToneCurveValues(),
                                greenCurve = ToneCurveValues(),
                                blueCurve = ToneCurveValues()
                            )
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .testTag("curve_reset_all")
            ) {
                Text("All", color = GradeMuted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    // Cinematic RGB Curve Presets Row
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CINEMATIC_CURVE_PRESETS.forEach { preset ->
            val matches = config.masterCurve == preset.master &&
                config.redCurve == preset.red &&
                config.greenCurve == preset.green &&
                config.blueCurve == preset.blue
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (matches) GradeCyan.copy(alpha = 0.22f) else GradeCard)
                    .border(1.dp, if (matches) GradeCyan else GradeBorder, RoundedCornerShape(8.dp))
                    .clickable {
                        onUpdateConfig(null, "Curve: ${preset.label}") { cfg ->
                            cfg.copy(
                                masterCurve = preset.master,
                                redCurve = preset.red,
                                greenCurve = preset.green,
                                blueCurve = preset.blue
                            )
                        }
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
                    .testTag("curve_preset_${preset.id}")
            ) {
                Text(
                    text = preset.label,
                    color = if (matches) GradeCyan else GradeText,
                    fontSize = 10.5.sp,
                    fontWeight = if (matches) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }

    // Interactive 5-Point Draggable Spline Curve Graph + Live RGB Histogram Underlay
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF080C12))
            .border(1.dp, GradeBorder, RoundedCornerShape(10.dp))
            .padding(10.dp)
            .testTag("rgb_curves_canvas_box")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(selectedChannel, activeCurve) {
                    detectDragGestures(
                        onDragStart = { pos ->
                            val xNorm = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            draggedIdx = (xNorm * 4f).roundToInt().coerceIn(0, 4)
                        },
                        onDrag = { change, _ ->
                            if (draggedIdx in 0..4) {
                                val yVal = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onUpdateConfig("curve_${selectedChannel.id}", "${selectedChannel.label} Curve") { cfg ->
                                    when (selectedChannel) {
                                        CurveChannel.MASTER -> cfg.copy(masterCurve = cfg.masterCurve.withPoint(draggedIdx, yVal))
                                        CurveChannel.RED -> cfg.copy(redCurve = cfg.redCurve.withPoint(draggedIdx, yVal))
                                        CurveChannel.GREEN -> cfg.copy(greenCurve = cfg.greenCurve.withPoint(draggedIdx, yVal))
                                        CurveChannel.BLUE -> cfg.copy(blueCurve = cfg.blueCurve.withPoint(draggedIdx, yVal))
                                    }
                                }
                                change.consume()
                            }
                        },
                        onDragEnd = { draggedIdx = -1 },
                        onDragCancel = { draggedIdx = -1 }
                    )
                }
        ) {
            // Live RGB Histogram Underlay inside the Curves Grid
            val nBins = histData.redBins.size
            if (nBins >= 2) {
                val binStep = size.width / (nBins - 1).toFloat()
                fun drawHistChannel(bins: FloatArray, fillCol: Color) {
                    val histPath = Path().apply {
                        moveTo(0f, size.height)
                        for (i in bins.indices) {
                            lineTo(i * binStep, size.height * (1f - bins[i].coerceIn(0f, 1f) * 0.65f))
                        }
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(histPath, color = fillCol)
                }
                drawHistChannel(histData.redBins, Color(0xFFEF4444).copy(alpha = 0.16f))
                drawHistChannel(histData.greenBins, Color(0xFF22C55E).copy(alpha = 0.14f))
                drawHistChannel(histData.blueBins, Color(0xFF3B82F6).copy(alpha = 0.16f))
            }

            // 4x4 broadcast grid
            for (i in 1..3) {
                val gx = size.width * (i / 4f)
                val gy = size.height * (i / 4f)
                drawLine(GradeBorder.copy(alpha = 0.55f), Offset(gx, 0f), Offset(gx, size.height), 1f)
                drawLine(GradeBorder.copy(alpha = 0.55f), Offset(0f, gy), Offset(size.width, gy), 1f)
            }
            // Diagonal unity reference
            drawLine(GradeMuted.copy(alpha = 0.35f), Offset(0f, size.height), Offset(size.width, 0f), 1.5f)

            // Draw ghost preview curves for inactive R/G/B/Master channels so creator sees full color balance
            val allChannels = listOf(
                CurveChannel.MASTER to config.masterCurve,
                CurveChannel.RED to config.redCurve,
                CurveChannel.GREEN to config.greenCurve,
                CurveChannel.BLUE to config.blueCurve
            )
            allChannels.forEach { (ch, curveVals) ->
                if (ch != selectedChannel && !curveVals.isIdentity) {
                    val gPath = Path()
                    val gSamples = 40
                    for (s in 0..gSamples) {
                        val x = s / gSamples.toFloat()
                        val y = curveVals.evaluate(x)
                        val px = x * size.width
                        val py = (1f - y) * size.height
                        if (s == 0) gPath.moveTo(px, py) else gPath.lineTo(px, py)
                    }
                    drawPath(gPath, color = Color(ch.colorHex).copy(alpha = 0.38f), style = Stroke(width = 1.8f))
                }
            }

            // Active smooth spline curve path
            val path = Path()
            val samples = 56
            for (s in 0..samples) {
                val x = s / samples.toFloat()
                val y = activeCurve.evaluate(x)
                val px = x * size.width
                val py = (1f - y) * size.height
                if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            val curveColor = Color(selectedChannel.colorHex)
            drawPath(path, color = curveColor, style = Stroke(width = 3.2f))

            // 5 Draggable Control Points
            val pts = activeCurve.asList()
            pts.forEachIndexed { idx, y ->
                val cx = (idx / 4f) * size.width
                val cy = (1f - y) * size.height
                drawCircle(Color(0xFF080C12), radius = 9f, center = Offset(cx, cy))
                drawCircle(curveColor, radius = 6.5f, center = Offset(cx, cy))
            }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Blacks ${(activeCurve.y0 * 100).roundToInt()} • Shdw ${(activeCurve.y1 * 100).roundToInt()} • Mid ${(activeCurve.y2 * 100).roundToInt()} • High ${(activeCurve.y3 * 100).roundToInt()} • Wht ${(activeCurve.y4 * 100).roundToInt()}",
            color = GradeMuted,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ColorWheelsSection(
    config: ColorGradingConfig,
    onUpdateConfig: (String?, String, (ColorGradingConfig) -> ColorGradingConfig) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        InteractiveColorWheel(
            title = "Lift (Shadows)",
            offset = config.liftWheel,
            modifier = Modifier.weight(1f),
            onChange = { next -> onUpdateConfig("wh_lift", "Lift Wheel") { it.copy(liftWheel = next) } },
            onReset = { onUpdateConfig(null, "Reset Lift") { it.copy(liftWheel = ColorWheelOffset()) } }
        )
        InteractiveColorWheel(
            title = "Gamma (Mids)",
            offset = config.gammaWheel,
            modifier = Modifier.weight(1f),
            onChange = { next -> onUpdateConfig("wh_gamma", "Gamma Wheel") { it.copy(gammaWheel = next) } },
            onReset = { onUpdateConfig(null, "Reset Gamma") { it.copy(gammaWheel = ColorWheelOffset()) } }
        )
        InteractiveColorWheel(
            title = "Gain (Highs)",
            offset = config.gainWheel,
            modifier = Modifier.weight(1f),
            onChange = { next -> onUpdateConfig("wh_gain", "Gain Wheel") { it.copy(gainWheel = next) } },
            onReset = { onUpdateConfig(null, "Reset Gain") { it.copy(gainWheel = ColorWheelOffset()) } }
        )
    }
}

@Composable
private fun InteractiveColorWheel(
    title: String,
    offset: ColorWheelOffset,
    modifier: Modifier = Modifier,
    onChange: (ColorWheelOffset) -> Unit,
    onReset: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(GradeCard)
            .border(1.dp, GradeBorder, RoundedCornerShape(10.dp))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, color = GradeText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .pointerInput(offset) {
                    detectDragGestures { change, _ ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val radius = (minOf(size.width, size.height) / 2f).coerceAtLeast(1f)
                        val dx = ((change.position.x - cx) / radius).coerceIn(-1f, 1f)
                        val dy = ((change.position.y - cy) / radius).coerceIn(-1f, 1f)
                        val mag = hypot(dx, dy).coerceAtMost(1f)
                        val angle = atan2(dy, dx)
                        val r = (mag * cos(angle)).coerceIn(-1f, 1f)
                        val g = (mag * cos(angle - 2.0 * PI / 3.0)).toFloat().coerceIn(-1f, 1f)
                        val b = (mag * cos(angle + 2.0 * PI / 3.0)).toFloat().coerceIn(-1f, 1f)
                        onChange(offset.copy(r = r, g = g, b = b))
                        change.consume()
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                    ),
                    alpha = 0.72f
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF141B24), Color.Transparent))
                )
                drawCircle(GradeBorder, style = Stroke(2f))
                val r = size.minDimension / 2f
                val px = center.x + (offset.r - (offset.g + offset.b) * 0.5f) * 0.45f * r
                val py = center.y + ((offset.b - offset.g) * 0.55f) * r
                drawCircle(Color.White, radius = 6f, center = Offset(px.coerceIn(8f, size.width - 8f), py.coerceIn(8f, size.height - 8f)))
                drawCircle(GradeCyan, radius = 4f, center = Offset(px.coerceIn(8f, size.width - 8f), py.coerceIn(8f, size.height - 8f)))
            }
        }
        Slider(
            value = offset.luma,
            onValueChange = { onChange(offset.copy(luma = it)) },
            valueRange = -0.6f..0.6f,
            colors = SliderDefaults.colors(thumbColor = GradeCyan, activeTrackColor = GradeCyan, inactiveTrackColor = GradeDarkBg),
            modifier = Modifier.height(22.dp)
        )
        Text("Reset", color = GradeMuted, fontSize = 9.sp, modifier = Modifier.clickable { onReset() })
    }
}

@Composable
private fun LutPresetsSection(
    config: ColorGradingConfig,
    sampleBitmap: android.graphics.Bitmap?,
    onUpdateConfig: (String?, String, (ColorGradingConfig) -> ColorGradingConfig) -> Unit,
    onPickCubeLut: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ColorLutPreset.entries.filter { it != ColorLutPreset.CUSTOM_CUBE || config.customCubeLut != null }.forEach { preset ->
            val selected = config.lutPreset == preset
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(92.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) GradeCyan.copy(alpha = 0.18f) else GradeCard)
                    .border(if (selected) 1.5.dp else 1.dp, if (selected) GradeCyan else GradeBorder, RoundedCornerShape(10.dp))
                    .clickable { onUpdateConfig(null, "LUT ${preset.displayName}") { it.copy(lutPreset = preset) } }
                    .padding(5.dp)
                    .testTag("lut_preset_${preset.id}")
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    LutVisualPreviewThumbnail(
                        preset = preset,
                        customLut = config.customCubeLut,
                        sampleBitmap = sampleBitmap,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (preset == ColorLutPreset.CUSTOM_CUBE && (config.customCubeLut?.lut3dSize ?: 0) >= 2) {
                        val sz = config.customCubeLut?.lut3dSize ?: 16
                        Text(
                            text = "${sz}³ 3D",
                            color = Color(0xFF041016),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(GradeCyan)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (preset == ColorLutPreset.CUSTOM_CUBE) (config.customCubeLut?.title ?: "Custom") else preset.displayName,
                    color = if (selected) GradeCyan else GradeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }

    if (config.lutPreset != ColorLutPreset.NONE) {
        GradeSliderRow(
            label = "LUT Intensity",
            value = config.lutIntensity,
            range = 0f..1f,
            displayValue = "${(config.lutIntensity * 100).roundToInt()}%",
            onValueChange = { v -> onUpdateConfig("lut_int", "LUT Intensity") { it.copy(lutIntensity = v) } },
            onReset = { onUpdateConfig(null, "Reset LUT Intensity") { it.copy(lutIntensity = 0.85f) } }
        )
    }

    GradeSliderRow(
        label = "Exposure (EV)",
        value = config.exposure,
        range = -1f..1f,
        displayValue = formatEvSigned(config.exposure),
        onValueChange = { v -> onUpdateConfig("cg_ex", "Exposure") { it.copy(exposure = v) } },
        onReset = { onUpdateConfig(null, "Reset Exposure") { it.copy(exposure = 0f) } }
    )
    GradeSliderRow(
        label = "Brightness",
        value = config.brightness,
        range = -1f..1f,
        displayValue = pctSigned(config.brightness),
        onValueChange = { v -> onUpdateConfig("cg_br", "Brightness") { it.copy(brightness = v) } },
        onReset = { onUpdateConfig(null, "Reset Brightness") { it.copy(brightness = 0f) } }
    )
    GradeSliderRow(
        label = "Contrast",
        value = config.contrast,
        range = -1f..1f,
        displayValue = pctSigned(config.contrast),
        onValueChange = { v -> onUpdateConfig("cg_co", "Contrast") { it.copy(contrast = v) } },
        onReset = { onUpdateConfig(null, "Reset Contrast") { it.copy(contrast = 0f) } }
    )
    GradeSliderRow(
        label = "Saturation",
        value = config.saturation,
        range = -1f..1f,
        displayValue = pctSigned(config.saturation),
        onValueChange = { v -> onUpdateConfig("cg_sa", "Saturation") { it.copy(saturation = v) } },
        onReset = { onUpdateConfig(null, "Reset Saturation") { it.copy(saturation = 0f) } }
    )

    OutlinedButton(
        onClick = onPickCubeLut,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.fillMaxWidth().testTag("color_upload_cube_lut_button")
    ) {
        Icon(Icons.Rounded.UploadFile, contentDescription = "Upload .cube LUT", tint = GradeCyan, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (config.customCubeLut != null) "Loaded .cube: ${config.customCubeLut.title} (Replace)" else "Import Custom .cube LUT File",
            color = GradeText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun GradeSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    displayValue: String,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = GradeMuted, fontSize = 11.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(displayValue, color = GradeCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Reset", color = GradeMuted.copy(alpha = 0.7f), fontSize = 10.sp, modifier = Modifier.clickable { onReset() })
            }
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = GradeCyan,
                activeTrackColor = GradeCyan,
                inactiveTrackColor = GradeCard
            ),
            modifier = Modifier.height(26.dp)
        )
    }
}

private fun pctSigned(v: Float): String {
    val pct = (v * 100f).roundToInt()
    return if (pct > 0) "+$pct" else "$pct"
}

private fun formatEvSigned(v: Float): String {
    val ev = v * 1.5f
    return String.format(java.util.Locale.US, "%+.2f EV", ev)
}
