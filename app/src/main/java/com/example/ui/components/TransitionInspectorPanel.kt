package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.media.TransitionTimingMath
import com.example.model.ClipSegment
import com.example.model.ProTransitionCatalog
import com.example.model.ProTransitionStyle
import com.example.model.TransitionConfig
import com.example.model.TransitionEasing
import com.example.model.TransitionPreset
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.TealTransition
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VideoStageDark
import com.example.ui.theme.VioletEffect
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun TransitionInspectorPanelContent(
    clips: List<ClipSegment>,
    activeTransitionAfterClipId: String?,
    category: String,
    onCategoryChange: (String) -> Unit,
    onSelectJunction: (String) -> Unit,
    onSelectTransition: (String, TransitionPreset, Long?, TransitionEasing?, Float?, Float?) -> Unit,
    onApplyToAll: (TransitionConfig) -> Unit,
    onPreviewTransition: (String) -> Unit,
    onSplitClip: () -> Unit,
    onAddClip: () -> Unit
) {
    if (clips.size < 2) {
        EmptyTransitionsPrompt(
            hasOneClip = clips.size == 1,
            onSplitClip = onSplitClip,
            onAddClip = onAddClip
        )
        return
    }

    val totalCuts = clips.lastIndex
    val junctionIndex = clips.dropLast(1)
        .indexOfFirst { it.id == activeTransitionAfterClipId }
        .coerceAtLeast(0)
    val outgoingClip = clips[junctionIndex]
    val incomingClip = clips[junctionIndex + 1]
    val currentConfig = outgoingClip.transitionOut

    val normalizedCategory = if (category == "Fade") "Cross-Fade" else category
    var searchQuery by remember { mutableStateOf("") }
    val categories = ProTransitionCatalog.categories
    val filteredStyles = remember(normalizedCategory, searchQuery) {
        ProTransitionCatalog.filter(normalizedCategory, searchQuery)
    }

    // Shared looping phase (0f..1f) driving live cut preview & selected card motion
    val animDurationMs = (currentConfig.durationMs.coerceIn(300L, 2000L) + 850L).toInt()
    val infiniteTransition = rememberInfiniteTransition(label = "transition_stage_loop")
    val rawLoopPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = animDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "transition_phase"
    )
    // Hold Clip A [0..0.18], animate transition [0.18..0.82], hold Clip B [0.82..1.0]
    val transitionT = ((rawLoopPhase - 0.18f) / 0.64f).coerceIn(0f, 1f)
    val smoothT = TransitionTimingMath.applyEasing(transitionT, currentConfig.easing)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Active Cut Header with Live Animated Stage + Cut Navigation + Preview/Apply Actions
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(StudioElevated, StudioCard.copy(alpha = 0.92f))
                    )
                )
                .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live Animated Transition Stage showing Clip A -> Clip B
                AnimatedTransitionPreviewStage(
                    outgoingClip = outgoingClip,
                    incomingClip = incomingClip,
                    preset = currentConfig.preset,
                    progress = smoothT,
                    intensity = currentConfig.intensity,
                    edgeSoftness = currentConfig.edgeSoftness,
                    modifier = Modifier
                        .size(width = 76.dp, height = 46.dp)
                        .testTag("transition_live_preview_stage")
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Cut ${junctionIndex + 1}/$totalCuts",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealTransition,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Clip ${junctionIndex + 1} → Clip ${junctionIndex + 2}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (currentConfig.preset == TransitionPreset.CROSS_FADE && currentConfig.isActive) {
                            Text(
                                text = "AV X-Fade",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF041016),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(TealTransition)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                    .testTag("transition_av_xfade_badge")
                            )
                        }
                    }
                    Text(
                        text = if (currentConfig.isActive) {
                            "${currentConfig.preset.displayName} • ${formatSeconds(currentConfig.durationMs)} • ${currentConfig.preset.description}"
                        } else {
                            "${outgoingClip.displayName.take(12)} → ${incomingClip.displayName.take(12)} (Hard cut)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (currentConfig.isActive) TextSecondary else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Prev / Next Cut Arrows when multiple junctions exist
                if (totalCuts >= 2) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val prevIdx = (junctionIndex - 1).coerceAtLeast(0)
                                onSelectJunction(clips[prevIdx].id)
                            },
                            enabled = junctionIndex > 0,
                            modifier = Modifier.testTag("transition_prev_cut_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                                contentDescription = stringResource(R.string.cd_prev_cut),
                                tint = if (junctionIndex > 0) TextPrimary else TextMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextIdx = (junctionIndex + 1).coerceAtMost(totalCuts - 1)
                                onSelectJunction(clips[nextIdx].id)
                            },
                            enabled = junctionIndex < totalCuts - 1,
                            modifier = Modifier.testTag("transition_next_cut_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                contentDescription = stringResource(R.string.cd_next_cut),
                                tint = if (junctionIndex < totalCuts - 1) TextPrimary else TextMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Action Row: Preview Cut, Apply All, Clear Cut
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onPreviewTransition(outgoingClip.id) },
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealTransition.copy(alpha = 0.22f),
                        contentColor = TealTransition
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("preview_transition_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.transition_preview_cut),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (clips.size >= 3) {
                    OutlinedButton(
                        onClick = { onApplyToAll(currentConfig) },
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("apply_transition_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = null,
                            tint = CyanAccentText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.transition_apply_all),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }

                if (currentConfig.isActive) {
                    Spacer(modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { onSelectTransition(outgoingClip.id, TransitionPreset.NONE, null, null, null, null) },
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_transition_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = RoseTrim,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.transition_clear_cut),
                            style = MaterialTheme.typography.labelSmall,
                            color = RoseTrim
                        )
                    }
                }
            }
        }

        // Multi-cut selector strip when 3+ clips exist
        if (clips.size >= 3) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (i in 0 until clips.lastIndex) {
                    val c = clips[i]
                    val isCurrent = i == junctionIndex
                    val hasActive = c.transitionOut.isActive
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    isCurrent -> TealTransition.copy(alpha = 0.24f)
                                    hasActive -> ElectricBlue.copy(alpha = 0.16f)
                                    else -> StudioElevated
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    isCurrent -> TealTransition
                                    hasActive -> CyanLaser.copy(alpha = 0.6f)
                                    else -> StudioBorder
                                },
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectJunction(c.id) }
                            .padding(horizontal = 10.dp)
                            .testTag("transition_junction_pill_$i")
                    ) {
                        Text(
                            text = if (hasActive) "${i + 1}→${i + 2} • ${c.transitionOut.preset.shortLabel}"
                            else "${i + 1}→${i + 2} Cut",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCurrent) TealTransition else TextPrimary,
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Quick Featured Cuts (1-Tap Cross-Fade & Slide transitions)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Quick Cuts:",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                fontWeight = FontWeight.SemiBold
            )
            listOf(
                TransitionPreset.CROSS_FADE,
                TransitionPreset.SLIDE_LEFT,
                TransitionPreset.SLIDE_RIGHT,
                TransitionPreset.SLIDE_UP,
                TransitionPreset.WIPE_LEFT,
                TransitionPreset.ZOOM_IN
            ).forEach { quickPreset ->
                val isSelectedQuick = currentConfig.preset == quickPreset
                FilterChip(
                    selected = isSelectedQuick,
                    onClick = { onSelectTransition(outgoingClip.id, quickPreset, null, null, null, null) },
                    label = {
                        Text(
                            text = quickPreset.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelectedQuick) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TealTransition,
                        selectedLabelColor = Color(0xFF041016),
                        containerColor = StudioElevated,
                        labelColor = TextPrimary
                    ),
                    modifier = Modifier.testTag("transition_quick_${quickPreset.id}")
                )
            }
        }

        // Live Search bar across all 1,056+ Pro GPU Transitions
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    "Search ${ProTransitionCatalog.allStyles.size} Pro Transitions...",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = TealTransition, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = StudioElevated,
                unfocusedContainerColor = StudioElevated,
                focusedBorderColor = TealTransition,
                unfocusedBorderColor = StudioBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("transition_search_input")
        )

        // Category Filter Row (All, Cross-Fade, Slide, Wipe, Motion, 3D, Stylize, Beat Drop, Cinema)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { cat ->
                val count = remember(cat) { ProTransitionCatalog.countForCategory(cat) }
                val isSelectedCat = normalizedCategory == cat && searchQuery.isBlank()
                FilterChip(
                    selected = isSelectedCat,
                    onClick = {
                        searchQuery = ""
                        onCategoryChange(cat)
                    },
                    label = {
                        Text(
                            text = "$cat ($count)",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TealTransition.copy(alpha = 0.24f),
                        selectedLabelColor = TealTransition,
                        containerColor = StudioElevated,
                        labelColor = TextSecondary
                    ),
                    modifier = Modifier.testTag(
                        "transition_cat_${cat.lowercase(Locale.US).replace("-", "_").replace(" ", "_")}"
                    )
                )
            }
        }

        // Visual Transition Preset Cards (LazyRow for silky 60fps scrolling across 231 GPU transitions)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (searchQuery.isBlank()) {
                item(key = "none_cut") {
                    val isNone = currentConfig.preset == TransitionPreset.NONE
                    TransitionPresetCard(
                        preset = TransitionPreset.NONE,
                        isSelected = isNone,
                        animatedPhase = 0.45f,
                        onClick = { onSelectTransition(outgoingClip.id, TransitionPreset.NONE, null, null, null, null) }
                    )
                }
            }
            items(filteredStyles, key = { it.id }) { style ->
                val isSelected = currentConfig.preset == style.preset &&
                    currentConfig.durationMs == style.durationMs &&
                    currentConfig.easing == style.easing
                TransitionStyleCard(
                    style = style,
                    isSelected = isSelected,
                    animatedPhase = if (isSelected) smoothT else 0.45f,
                    onClick = {
                        onSelectTransition(
                            outgoingClip.id,
                            style.preset,
                            style.durationMs,
                            style.easing,
                            style.intensity,
                            style.edgeSoftness
                        )
                    }
                )
            }
        }

        // Transition Duration Slider + Quick Duration Pills
        if (currentConfig.preset != TransitionPreset.NONE) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.transition_duration_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = formatSeconds(currentConfig.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = TealTransition,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Quick Duration Presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(300L, 500L, 800L, 1200L, 1500L).forEach { durMs ->
                        val activeDur = currentConfig.durationMs == durMs
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(32.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (activeDur) TealTransition.copy(alpha = 0.24f) else StudioElevated
                                )
                                .border(
                                    1.dp,
                                    if (activeDur) TealTransition else StudioBorder,
                                    RoundedCornerShape(7.dp)
                                )
                                .clickable {
                                    onSelectTransition(outgoingClip.id, currentConfig.preset, durMs, null, null, null)
                                }
                                .padding(horizontal = 10.dp)
                                .testTag("transition_dur_preset_$durMs")
                        ) {
                            Text(
                                text = formatSeconds(durMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeDur) TealTransition else TextSecondary,
                                fontWeight = if (activeDur) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Slider(
                    value = currentConfig.durationMs.toFloat(),
                    onValueChange = { raw ->
                        val snapped = ((raw / 100f).roundToInt() * 100L).coerceIn(200L, 2000L)
                        onSelectTransition(outgoingClip.id, currentConfig.preset, snapped, null, null, null)
                    },
                    valueRange = 200f..2000f,
                    colors = SliderDefaults.colors(
                        thumbColor = TealTransition,
                        activeTrackColor = TealTransition,
                        inactiveTrackColor = StudioCard
                    ),
                    modifier = Modifier.testTag("transition_duration_slider")
                )

                // Easing Curve Selector (Smooth, Linear, Ease In, Ease Out, Punch)
                Text(
                    text = stringResource(R.string.transition_easing_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TransitionEasing.entries.forEach { curve ->
                        val isCurveSelected = currentConfig.easing == curve
                        FilterChip(
                            selected = isCurveSelected,
                            onClick = {
                                onSelectTransition(outgoingClip.id, currentConfig.preset, null, curve, null, null)
                            },
                            label = {
                                Text(
                                    text = curve.displayName,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanLaser.copy(alpha = 0.22f),
                                selectedLabelColor = CyanAccentText,
                                containerColor = StudioElevated,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("transition_easing_${curve.id}")
                        )
                    }
                }

                // Customizable Intensity & Edge Softness Sliders
                val showSoftness = currentConfig.preset in setOf(
                    TransitionPreset.WIPE_LEFT,
                    TransitionPreset.WIPE_RIGHT,
                    TransitionPreset.WIPE_UP,
                    TransitionPreset.WIPE_DOWN,
                    TransitionPreset.CIRCLE_IRIS,
                    TransitionPreset.HEART_WIPE,
                    TransitionPreset.STAR_WIPE,
                    TransitionPreset.LUMA_FADE,
                    TransitionPreset.INK_BLEED
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${stringResource(R.string.transition_intensity_label)} (${(currentConfig.intensity * 100).roundToInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    if (showSoftness) {
                        Text(
                            text = "${stringResource(R.string.transition_feather_label)} (${(currentConfig.edgeSoftness * 100).roundToInt()}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Slider(
                        value = currentConfig.intensity,
                        onValueChange = { v ->
                            onSelectTransition(outgoingClip.id, currentConfig.preset, null, null, v, null)
                        },
                        valueRange = 0.25f..1.50f,
                        colors = SliderDefaults.colors(
                            thumbColor = CyanLaser,
                            activeTrackColor = CyanLaser,
                            inactiveTrackColor = StudioCard
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("transition_intensity_slider")
                    )
                    if (showSoftness) {
                        Slider(
                            value = currentConfig.edgeSoftness,
                            onValueChange = { v ->
                                onSelectTransition(outgoingClip.id, currentConfig.preset, null, null, null, v)
                            },
                            valueRange = 0.01f..0.22f,
                            colors = SliderDefaults.colors(
                                thumbColor = VioletEffect,
                                activeTrackColor = VioletEffect,
                                inactiveTrackColor = StudioCard
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("transition_softness_slider")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedTransitionPreviewStage(
    outgoingClip: ClipSegment,
    incomingClip: ClipSegment,
    preset: TransitionPreset,
    progress: Float,
    intensity: Float = 1.0f,
    edgeSoftness: Float = 0.06f,
    modifier: Modifier = Modifier
) {
    val thumbA = remember(outgoingClip.id, outgoingClip.thumbnails.lastOrNull()) {
        outgoingClip.thumbnails.lastOrNull()?.asImageBitmap()
    }
    val thumbB = remember(incomingClip.id, incomingClip.thumbnails.firstOrNull()) {
        incomingClip.thumbnails.firstOrNull()?.asImageBitmap()
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(VideoStageDark)
            .border(1.dp, TealTransition.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val dstSize = IntSize(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1))
            val k = intensity.coerceIn(0.25f, 1.50f)
            val seamGlowWidth = (2f + edgeSoftness * 26f).coerceIn(1.5f, 8f)

            fun drawClipA(offset: Offset = Offset.Zero, alpha: Float = 1f) {
                if (thumbA != null) {
                    drawImage(
                        image = thumbA,
                        dstOffset = IntOffset(offset.x.roundToInt(), offset.y.roundToInt()),
                        dstSize = dstSize,
                        alpha = alpha
                    )
                } else {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(ElectricBlue, Color(0xFF1E3A8A)),
                            start = offset,
                            end = Offset(offset.x + w, offset.y + h)
                        ),
                        topLeft = offset,
                        size = size,
                        alpha = alpha
                    )
                }
            }

            fun drawClipB(offset: Offset = Offset.Zero, alpha: Float = 1f) {
                if (thumbB != null) {
                    drawImage(
                        image = thumbB,
                        dstOffset = IntOffset(offset.x.roundToInt(), offset.y.roundToInt()),
                        dstSize = dstSize,
                        alpha = alpha
                    )
                } else {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(TealTransition, Color(0xFF0E7490)),
                            start = offset,
                            end = Offset(offset.x + w, offset.y + h)
                        ),
                        topLeft = offset,
                        size = size,
                        alpha = alpha
                    )
                }
            }

            when (preset) {
                TransitionPreset.NONE -> {
                    if (progress < 0.5f) drawClipA() else drawClipB()
                }
                TransitionPreset.CROSS_FADE, TransitionPreset.DISSOLVE -> {
                    drawClipA(alpha = (1f - progress).coerceIn(0f, 1f))
                    drawClipB(alpha = progress.coerceIn(0f, 1f))
                }
                TransitionPreset.FADE_BLACK -> {
                    if (progress < 0.5f) {
                        drawClipA(alpha = 1f - progress * 2f)
                    } else {
                        drawClipB(alpha = (progress - 0.5f) * 2f)
                    }
                }
                TransitionPreset.FADE_WHITE -> {
                    if (progress < 0.5f) {
                        drawClipA()
                        drawRect(Color.White.copy(alpha = (progress * 2f * k).coerceIn(0f, 1f)))
                    } else {
                        drawClipB()
                        drawRect(Color.White.copy(alpha = ((1f - progress) * 2f * k).coerceIn(0f, 1f)))
                    }
                }
                TransitionPreset.SLIDE_LEFT -> {
                    val splitX = w * (1f - progress)
                    drawClipA(offset = Offset(-w * progress, 0f))
                    drawClipB(offset = Offset(splitX, 0f))
                    drawLine(Color.Black.copy(alpha = 0.35f * k), Offset(splitX, 0f), Offset(splitX, h), 3.5f)
                }
                TransitionPreset.SLIDE_RIGHT -> {
                    val splitX = w * progress
                    drawClipA(offset = Offset(splitX, 0f))
                    drawClipB(offset = Offset(-w * (1f - progress), 0f))
                    drawLine(Color.Black.copy(alpha = 0.35f * k), Offset(splitX, 0f), Offset(splitX, h), 3.5f)
                }
                TransitionPreset.SLIDE_UP -> {
                    val splitY = h * (1f - progress)
                    drawClipA(offset = Offset(0f, -h * progress))
                    drawClipB(offset = Offset(0f, splitY))
                    drawLine(Color.Black.copy(alpha = 0.35f * k), Offset(0f, splitY), Offset(w, splitY), 3.5f)
                }
                TransitionPreset.SLIDE_DOWN -> {
                    val splitY = h * progress
                    drawClipA(offset = Offset(0f, splitY))
                    drawClipB(offset = Offset(0f, -h * (1f - progress)))
                    drawLine(Color.Black.copy(alpha = 0.35f * k), Offset(0f, splitY), Offset(w, splitY), 3.5f)
                }
                TransitionPreset.WIPE_LEFT -> {
                    drawClipA()
                    val splitX = w * (1f - progress)
                    clipRect(left = splitX, top = 0f, right = w, bottom = h) { drawClipB() }
                    drawLine(CyanLaser.copy(alpha = 0.75f), Offset(splitX, 0f), Offset(splitX, h), seamGlowWidth)
                }
                TransitionPreset.WIPE_RIGHT -> {
                    drawClipA()
                    val splitX = w * progress
                    clipRect(left = 0f, top = 0f, right = splitX, bottom = h) { drawClipB() }
                    drawLine(CyanLaser.copy(alpha = 0.75f), Offset(splitX, 0f), Offset(splitX, h), seamGlowWidth)
                }
                TransitionPreset.WIPE_UP -> {
                    drawClipA()
                    val splitY = h * (1f - progress)
                    clipRect(left = 0f, top = splitY, right = w, bottom = h) { drawClipB() }
                    drawLine(CyanLaser.copy(alpha = 0.75f), Offset(0f, splitY), Offset(w, splitY), seamGlowWidth)
                }
                TransitionPreset.WIPE_DOWN -> {
                    drawClipA()
                    val splitY = h * progress
                    clipRect(left = 0f, top = 0f, right = w, bottom = splitY) { drawClipB() }
                    drawLine(CyanLaser.copy(alpha = 0.75f), Offset(0f, splitY), Offset(w, splitY), seamGlowWidth)
                }
                TransitionPreset.CIRCLE_IRIS -> {
                    drawClipA()
                    val radius = hypot(w.toDouble(), h.toDouble()).toFloat() * 0.65f * progress
                    if (radius > 1f) {
                        val circlePath = Path().apply {
                            addOval(
                                Rect(
                                    left = w * 0.5f - radius,
                                    top = h * 0.5f - radius,
                                    right = w * 0.5f + radius,
                                    bottom = h * 0.5f + radius
                                )
                            )
                        }
                        clipPath(circlePath) { drawClipB() }
                        drawCircle(
                            color = Color.White.copy(alpha = 0.7f),
                            radius = radius,
                            center = Offset(w * 0.5f, h * 0.5f),
                            style = Stroke(width = seamGlowWidth * 0.65f)
                        )
                    }
                }
                TransitionPreset.ZOOM_IN -> {
                    val scaleA = 1f + progress * 0.75f * k
                    val scaleB = 1f + 0.45f * k * (1f - progress)
                    val center = Offset(w * 0.5f, h * 0.5f)
                    if (progress < 0.85f) {
                        withTransform({ scale(scaleA, scaleA, center) }) {
                            drawClipA(alpha = (1f - progress * 1.15f).coerceIn(0f, 1f))
                        }
                    }
                    if (progress > 0.15f) {
                        withTransform({ scale(scaleB, scaleB, center) }) {
                            drawClipB(alpha = ((progress - 0.15f) / 0.70f).coerceIn(0f, 1f))
                        }
                    }
                }
                TransitionPreset.ZOOM_OUT -> {
                    val scaleA = (1f - progress * 0.42f).coerceAtLeast(0.5f)
                    val scaleB = 0.65f + progress * 0.35f
                    val center = Offset(w * 0.5f, h * 0.5f)
                    if (progress < 0.85f) {
                        withTransform({ scale(scaleA, scaleA, center) }) {
                            drawClipA(alpha = (1f - progress * 1.15f).coerceIn(0f, 1f))
                        }
                    }
                    if (progress > 0.15f) {
                        withTransform({ scale(scaleB, scaleB, center) }) {
                            drawClipB(alpha = ((progress - 0.15f) / 0.70f).coerceIn(0f, 1f))
                        }
                    }
                }
                TransitionPreset.GLITCH_CUT -> {
                    if (progress < 0.5f) drawClipA() else drawClipB()
                    val intensity = 1f - kotlin.math.abs(progress - 0.5f) * 2f
                    if (intensity > 0.08f) {
                        drawRect(
                            Color(0xFFEF4444).copy(alpha = 0.55f * intensity),
                            Offset(w * 0.08f, h * 0.20f),
                            Size(w * 0.75f, h * 0.16f)
                        )
                        drawRect(
                            CyanLaser.copy(alpha = 0.6f * intensity),
                            Offset(w * 0.18f, h * 0.52f),
                            Size(w * 0.72f, h * 0.18f)
                        )
                    }
                }
                TransitionPreset.CUBE_3D, TransitionPreset.PAGE_FLIP -> {
                    val split = w * (1f - progress)
                    clipRect(left = 0f, top = 0f, right = split, bottom = h) { drawClipA() }
                    clipRect(left = split, top = 0f, right = w, bottom = h) { drawClipB() }
                    drawLine(CyanLaser, Offset(split, 0f), Offset(split, h), 2.5f)
                }
                TransitionPreset.SWIRL_SPIN -> {
                    drawClipA(alpha = (1f - progress).coerceIn(0f, 1f))
                    drawClipB(alpha = progress.coerceIn(0f, 1f))
                    drawCircle(CyanLaser.copy(alpha = 0.75f), radius = h * 0.34f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(width = 2.2f))
                }
                TransitionPreset.WHIP_BLUR, TransitionPreset.PULL_OUT_BLUR -> {
                    drawClipA(alpha = (1f - progress).coerceIn(0f, 1f))
                    drawClipB(alpha = progress.coerceIn(0f, 1f))
                    drawLine(Color.White.copy(alpha = 0.65f), Offset(w * 0.12f, h * 0.5f), Offset(w * 0.88f, h * 0.5f), 3f)
                }
                TransitionPreset.LUMA_FADE, TransitionPreset.INK_BLEED -> {
                    drawClipA(alpha = 1f - progress)
                    drawClipB(alpha = progress)
                    drawCircle(VioletEffect.copy(alpha = 0.45f), radius = h * 0.38f * progress, center = Offset(w * 0.5f, h * 0.5f))
                }
                TransitionPreset.LIGHT_LEAK_CUT -> {
                    drawClipA(alpha = 1f - progress)
                    drawClipB(alpha = progress)
                    drawCircle(Color(0xFFFF9800).copy(alpha = 0.55f * (1f - kotlin.math.abs(progress - 0.5f) * 2f)), radius = h * 0.42f, center = Offset(w * 0.65f, h * 0.35f))
                }
                TransitionPreset.FILM_ROLL -> {
                    val offset = h * progress
                    drawClipA(offset = Offset(0f, -offset))
                    drawClipB(offset = Offset(0f, h - offset))
                }
                TransitionPreset.HEART_WIPE, TransitionPreset.STAR_WIPE -> {
                    drawClipA()
                    val r = hypot(w.toDouble(), h.toDouble()).toFloat() * 0.6f * progress
                    if (r > 1f) {
                        val pth = Path().apply {
                            addOval(Rect(w * 0.5f - r, h * 0.5f - r, w * 0.5f + r, h * 0.5f + r))
                        }
                        clipPath(pth) { drawClipB() }
                    }
                }
                TransitionPreset.GLASS_SHATTER -> {
                    drawClipA(alpha = 1f - progress)
                    drawClipB(alpha = progress)
                    drawLine(Color.White.copy(alpha = 0.7f), Offset(w * 0.2f, h * 0.2f), Offset(w * 0.8f, h * 0.8f), 2f)
                    drawLine(CyanLaser.copy(alpha = 0.7f), Offset(w * 0.8f, h * 0.2f), Offset(w * 0.2f, h * 0.8f), 2f)
                }
                TransitionPreset.ANAMORPHIC_SWEEP -> {
                    drawClipA(alpha = 1f - progress)
                    drawClipB(alpha = progress)
                    val sweepX = w * progress
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, CyanLaser.copy(alpha = 0.75f * k), Color.White.copy(alpha = 0.8f * k), Color.Transparent),
                            startX = sweepX - w * 0.25f,
                            endX = sweepX + w * 0.25f
                        ),
                        topLeft = Offset(0f, h * 0.34f),
                        size = Size(w, h * 0.32f)
                    )
                }
                TransitionPreset.LIQUID_DISTORT -> {
                    val split = w * progress
                    drawClipA(alpha = 1f - progress * 0.75f)
                    clipRect(left = 0f, top = 0f, right = split, bottom = h) { drawClipB() }
                    drawCircle(
                        color = TealTransition.copy(alpha = 0.55f * k),
                        radius = h * 0.30f,
                        center = Offset(split, h * (0.35f + 0.3f * progress)),
                        style = Stroke(width = 2.5f)
                    )
                }
                TransitionPreset.RADIAL_BLUR_CUT -> {
                    val center = Offset(w * 0.5f, h * 0.5f)
                    withTransform({
                        rotate(degrees = progress * 45f, pivot = center)
                        scale(1f + progress * 0.45f, 1f + progress * 0.45f, center)
                    }) {
                        drawClipA(alpha = (1f - progress).coerceIn(0f, 1f))
                    }
                    withTransform({
                        rotate(degrees = -(1f - progress) * 45f, pivot = center)
                        scale(0.75f + progress * 0.25f, 0.75f + progress * 0.25f, center)
                    }) {
                        drawClipB(alpha = progress.coerceIn(0f, 1f))
                    }
                }
                TransitionPreset.SHUTTER_SLICE -> {
                    drawClipA()
                    val slices = 5
                    val sliceW = w / slices
                    for (s in 0 until slices) {
                        val localW = (sliceW * progress).coerceAtLeast(0f)
                        if (localW > 0.5f) {
                            clipRect(left = s * sliceW, top = 0f, right = s * sliceW + localW, bottom = h) {
                                drawClipB()
                            }
                        }
                    }
                }
                TransitionPreset.RGB_STRETCH -> {
                    val intensity = 1f - kotlin.math.abs(progress - 0.5f) * 2f
                    if (progress < 0.5f) drawClipA() else drawClipB()
                    if (intensity > 0.05f) {
                        val smearW = w * 0.45f * intensity
                        drawRect(Color(0xFFEF4444).copy(alpha = 0.45f * intensity), Offset(0f, h * 0.28f), Size(smearW, h * 0.14f))
                        drawRect(CyanLaser.copy(alpha = 0.45f * intensity), Offset(w - smearW, h * 0.56f), Size(smearW, h * 0.14f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TransitionPresetCard(
    preset: TransitionPreset,
    isSelected: Boolean,
    animatedPhase: Float,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) TealTransition.copy(alpha = 0.22f) else StudioElevated)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) TealTransition else StudioBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp)
            .testTag("transition_card_${preset.id}")
    ) {
        Box(
            modifier = Modifier
                .size(width = 66.dp, height = 40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(VideoStageDark)
                .border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            TransitionGlyphCanvas(preset = preset, phase = animatedPhase)
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(TealTransition),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selected transition",
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = preset.displayName,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) TealTransition else TextPrimary,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TransitionStyleCard(
    style: ProTransitionStyle,
    isSelected: Boolean,
    animatedPhase: Float,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(96.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) TealTransition.copy(alpha = 0.22f) else StudioElevated)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) TealTransition else StudioBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(7.dp)
            .testTag("transition_style_${style.id}")
    ) {
        Box(
            modifier = Modifier
                .size(width = 76.dp, height = 42.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(VideoStageDark)
                .border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            TransitionGlyphCanvas(preset = style.preset, phase = animatedPhase)
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(TealTransition),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selected transition",
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = style.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) TealTransition else TextPrimary,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = formatSeconds(style.durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun TransitionGlyphCanvas(preset: TransitionPreset, phase: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val leftColor = ElectricBlue
        val rightColor = TealTransition
        val p = phase.coerceIn(0.15f, 0.85f)

        when (preset) {
            TransitionPreset.NONE -> {
                drawRect(leftColor.copy(alpha = 0.55f), Offset.Zero, Size(w * 0.48f, h))
                drawRect(rightColor.copy(alpha = 0.55f), Offset(w * 0.52f, 0f), Size(w * 0.48f, h))
                drawLine(Color.White.copy(alpha = 0.8f), Offset(w * 0.5f, 4f), Offset(w * 0.5f, h - 4f), 2f)
            }
            TransitionPreset.CROSS_FADE -> {
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(leftColor, leftColor.copy(alpha = 0.55f), rightColor.copy(alpha = 0.55f), rightColor)
                    ),
                    size = size
                )
                // Interlocking cross-fade X curves
                drawLine(Color.White.copy(alpha = 0.85f), Offset(w * 0.16f, h * 0.22f), Offset(w * 0.84f, h * 0.78f), 2.2f)
                drawLine(CyanLaser, Offset(w * 0.16f, h * 0.78f), Offset(w * 0.84f, h * 0.22f), 2.2f)
            }
            TransitionPreset.FADE_BLACK -> {
                drawRect(
                    brush = Brush.horizontalGradient(listOf(leftColor, Color.Black, rightColor)),
                    size = size
                )
            }
            TransitionPreset.FADE_WHITE -> {
                drawRect(
                    brush = Brush.horizontalGradient(listOf(leftColor, Color.White, rightColor)),
                    size = size
                )
            }
            TransitionPreset.DISSOLVE -> {
                drawRect(
                    brush = Brush.horizontalGradient(listOf(leftColor, VioletEffect.copy(alpha = 0.7f), rightColor)),
                    size = size
                )
                for (row in 0..3) {
                    for (col in 0..5) {
                        if ((row + col) % 2 == 0) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.30f),
                                radius = 2.2f,
                                center = Offset(w * (0.25f + col * 0.1f), h * (0.2f + row * 0.2f))
                            )
                        }
                    }
                }
            }
            TransitionPreset.SLIDE_LEFT -> {
                val cut = w * (1f - p)
                drawRect(leftColor.copy(alpha = 0.42f), Offset.Zero, Size(cut, h))
                drawRect(rightColor.copy(alpha = 0.88f), Offset(cut, 0f), Size(w - cut, h))
                drawArrow(Offset(w * 0.76f, h * 0.5f), Offset(w * 0.24f, h * 0.5f), Color.White)
            }
            TransitionPreset.SLIDE_RIGHT -> {
                val cut = w * p
                drawRect(rightColor.copy(alpha = 0.88f), Offset.Zero, Size(cut, h))
                drawRect(leftColor.copy(alpha = 0.42f), Offset(cut, 0f), Size(w - cut, h))
                drawArrow(Offset(w * 0.24f, h * 0.5f), Offset(w * 0.76f, h * 0.5f), Color.White)
            }
            TransitionPreset.SLIDE_UP -> {
                val cut = h * (1f - p)
                drawRect(leftColor.copy(alpha = 0.42f), Offset.Zero, Size(w, cut))
                drawRect(rightColor.copy(alpha = 0.88f), Offset(0f, cut), Size(w, h - cut))
                drawArrow(Offset(w * 0.5f, h * 0.80f), Offset(w * 0.5f, h * 0.20f), Color.White)
            }
            TransitionPreset.SLIDE_DOWN -> {
                val cut = h * p
                drawRect(rightColor.copy(alpha = 0.88f), Offset.Zero, Size(w, cut))
                drawRect(leftColor.copy(alpha = 0.42f), Offset(0f, cut), Size(w, h - cut))
                drawArrow(Offset(w * 0.5f, h * 0.20f), Offset(w * 0.5f, h * 0.80f), Color.White)
            }
            TransitionPreset.WIPE_LEFT -> {
                val edge = w * (1f - p)
                drawRect(leftColor.copy(alpha = 0.5f), Offset.Zero, Size(w, h))
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, rightColor),
                        startX = (edge - w * 0.18f).coerceAtLeast(0f),
                        endX = (edge + w * 0.18f).coerceAtMost(w)
                    ),
                    size = size
                )
                drawLine(CyanLaser, Offset(edge, 0f), Offset(edge, h), 2.5f)
            }
            TransitionPreset.WIPE_RIGHT -> {
                val edge = w * p
                drawRect(leftColor.copy(alpha = 0.5f), Offset.Zero, Size(w, h))
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(rightColor, Color.Transparent),
                        startX = (edge - w * 0.18f).coerceAtLeast(0f),
                        endX = (edge + w * 0.18f).coerceAtMost(w)
                    ),
                    size = size
                )
                drawLine(CyanLaser, Offset(edge, 0f), Offset(edge, h), 2.5f)
            }
            TransitionPreset.WIPE_UP -> {
                val edge = h * (1f - p)
                drawRect(leftColor.copy(alpha = 0.5f), Offset.Zero, Size(w, h))
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, rightColor),
                        startY = (edge - h * 0.22f).coerceAtLeast(0f),
                        endY = (edge + h * 0.22f).coerceAtMost(h)
                    ),
                    size = size
                )
                drawLine(CyanLaser, Offset(0f, edge), Offset(w, edge), 2.5f)
            }
            TransitionPreset.WIPE_DOWN -> {
                val edge = h * p
                drawRect(leftColor.copy(alpha = 0.5f), Offset.Zero, Size(w, h))
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(rightColor, Color.Transparent),
                        startY = (edge - h * 0.22f).coerceAtLeast(0f),
                        endY = (edge + h * 0.22f).coerceAtMost(h)
                    ),
                    size = size
                )
                drawLine(CyanLaser, Offset(0f, edge), Offset(w, edge), 2.5f)
            }
            TransitionPreset.CIRCLE_IRIS -> {
                drawRect(leftColor.copy(alpha = 0.45f), size = size)
                val radius = h * (0.20f + p * 0.24f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(rightColor, CyanLaser)),
                    radius = radius,
                    center = Offset(w * 0.5f, h * 0.5f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = radius,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(width = 2f)
                )
            }
            TransitionPreset.ZOOM_IN -> {
                drawRect(leftColor.copy(alpha = 0.4f), size = size)
                drawRoundRect(
                    color = rightColor.copy(alpha = 0.8f),
                    topLeft = Offset(w * 0.22f, h * 0.2f),
                    size = Size(w * 0.56f, h * 0.6f),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(width = 2.5f)
                )
                drawRoundRect(
                    color = CyanLaser,
                    topLeft = Offset(w * 0.34f, h * 0.32f),
                    size = Size(w * 0.32f, h * 0.36f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
            TransitionPreset.ZOOM_OUT -> {
                drawRect(rightColor.copy(alpha = 0.35f), size = size)
                drawRoundRect(
                    color = CyanLaser.copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.14f, h * 0.14f),
                    size = Size(w * 0.72f, h * 0.72f),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(width = 2.2f)
                )
                drawRoundRect(
                    color = VioletEffect,
                    topLeft = Offset(w * 0.32f, h * 0.30f),
                    size = Size(w * 0.36f, h * 0.40f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 2f)
                )
            }
            TransitionPreset.GLITCH_CUT -> {
                drawRect(VideoStageDark, size = size)
                drawRect(Color(0xFFEF4444).copy(alpha = 0.8f), Offset(w * 0.12f, h * 0.18f), Size(w * 0.68f, h * 0.18f))
                drawRect(CyanLaser.copy(alpha = 0.85f), Offset(w * 0.22f, h * 0.42f), Size(w * 0.66f, h * 0.18f))
                drawRect(VioletEffect.copy(alpha = 0.85f), Offset(w * 0.08f, h * 0.66f), Size(w * 0.72f, h * 0.18f))
            }
            TransitionPreset.CUBE_3D, TransitionPreset.PAGE_FLIP -> {
                val split = w * (1f - p)
                drawRect(leftColor.copy(alpha = 0.75f), Offset.Zero, Size(split, h))
                drawRect(rightColor.copy(alpha = 0.85f), Offset(split, 0f), Size(w - split, h))
                drawLine(CyanLaser, Offset(split, 0f), Offset(split, h), 2.5f)
            }
            TransitionPreset.SWIRL_SPIN -> {
                drawRect(leftColor.copy(alpha = 0.45f), size = size)
                drawCircle(CyanLaser, radius = h * 0.28f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(width = 2.4f))
                drawCircle(rightColor, radius = h * 0.14f, center = Offset(w * 0.5f, h * 0.5f))
            }
            TransitionPreset.WHIP_BLUR, TransitionPreset.PULL_OUT_BLUR -> {
                drawRect(Brush.horizontalGradient(listOf(leftColor, rightColor)), size = size)
                drawArrow(Offset(w * 0.2f, h * 0.5f), Offset(w * 0.8f, h * 0.5f), Color.White)
            }
            TransitionPreset.LUMA_FADE, TransitionPreset.INK_BLEED -> {
                drawRect(leftColor.copy(alpha = 0.45f), size = size)
                drawCircle(VioletEffect, radius = h * (0.18f + p * 0.22f), center = Offset(w * 0.5f, h * 0.5f))
            }
            TransitionPreset.LIGHT_LEAK_CUT -> {
                drawRect(Brush.horizontalGradient(listOf(leftColor, Color(0xFFFF9800), rightColor)), size = size)
            }
            TransitionPreset.FILM_ROLL -> {
                drawRect(leftColor.copy(alpha = 0.5f), Offset.Zero, Size(w, h * 0.46f))
                drawRect(rightColor.copy(alpha = 0.85f), Offset(0f, h * 0.54f), Size(w, h * 0.46f))
                drawLine(Color.White, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 2f)
            }
            TransitionPreset.HEART_WIPE, TransitionPreset.STAR_WIPE -> {
                drawRect(leftColor.copy(alpha = 0.45f), size = size)
                drawCircle(CyanLaser, radius = h * (0.20f + p * 0.20f), center = Offset(w * 0.5f, h * 0.5f), style = Stroke(width = 2.2f))
            }
            TransitionPreset.GLASS_SHATTER -> {
                drawRect(leftColor.copy(alpha = 0.55f), size = size)
                drawLine(Color.White, Offset(w * 0.15f, h * 0.15f), Offset(w * 0.85f, h * 0.85f), 2f)
                drawLine(CyanLaser, Offset(w * 0.85f, h * 0.15f), Offset(w * 0.15f, h * 0.85f), 2f)
            }
            TransitionPreset.ANAMORPHIC_SWEEP -> {
                drawRect(Brush.horizontalGradient(listOf(leftColor, rightColor)), size = size)
                drawRect(CyanLaser.copy(alpha = 0.85f), Offset(0f, h * 0.40f), Size(w, h * 0.20f))
                drawLine(Color.White, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1.6f)
            }
            TransitionPreset.LIQUID_DISTORT -> {
                drawRect(Brush.horizontalGradient(listOf(leftColor, TealTransition, rightColor)), size = size)
                drawCircle(Color.White.copy(alpha = 0.8f), radius = h * 0.24f, center = Offset(w * p, h * 0.5f), style = Stroke(width = 2f))
            }
            TransitionPreset.RADIAL_BLUR_CUT -> {
                drawRect(leftColor.copy(alpha = 0.45f), size = size)
                drawCircle(rightColor.copy(alpha = 0.85f), radius = h * (0.20f + p * 0.18f), center = Offset(w * 0.5f, h * 0.5f), style = Stroke(width = 2.4f))
                drawCircle(CyanLaser, radius = h * 0.10f, center = Offset(w * 0.5f, h * 0.5f))
            }
            TransitionPreset.SHUTTER_SLICE -> {
                val n = 4
                val sliceW = w / n
                for (i in 0 until n) {
                    val col = if (i % 2 == 0) leftColor else rightColor
                    drawRect(col.copy(alpha = 0.85f), Offset(i * sliceW, 0f), Size(sliceW * 0.86f, h))
                }
            }
            TransitionPreset.RGB_STRETCH -> {
                drawRect(leftColor.copy(alpha = 0.5f), size = size)
                drawRect(Color(0xFFEF4444).copy(alpha = 0.78f), Offset(w * 0.06f, h * 0.22f), Size(w * 0.70f, h * 0.18f))
                drawRect(CyanLaser.copy(alpha = 0.82f), Offset(w * 0.24f, h * 0.60f), Size(w * 0.70f, h * 0.18f))
            }
        }
    }
}

private fun DrawScope.drawArrow(
    start: Offset,
    end: Offset,
    color: Color
) {
    drawLine(color = color, start = start, end = end, strokeWidth = 3f)
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val head = 9f
    val path = Path().apply {
        moveTo(end.x, end.y)
        lineTo(end.x - ux * head - uy * (head * 0.6f), end.y - uy * head + ux * (head * 0.6f))
        lineTo(end.x - ux * head + uy * (head * 0.6f), end.y - uy * head - ux * (head * 0.6f))
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
private fun EmptyTransitionsPrompt(
    hasOneClip: Boolean,
    onSplitClip: () -> Unit,
    onAddClip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CompareArrows,
            contentDescription = null,
            tint = TealTransition,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = stringResource(R.string.transition_empty_title),
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )
        Text(
            text = stringResource(R.string.transition_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (hasOneClip) {
                OutlinedButton(
                    onClick = onSplitClip,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("transition_empty_split_button")
                ) {
                    Icon(Icons.Filled.ContentCut, contentDescription = null, tint = CyanAccentText, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Split Clip", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                }
            }
            Button(
                onClick = onAddClip,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealTransition, contentColor = Color.White),
                modifier = Modifier.testTag("transition_empty_add_clip_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Clip", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private fun formatSeconds(ms: Long): String =
    String.format(Locale.US, "%.1fs", ms / 1000.0)
