package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.media.AudioVolumeEnvelope
import com.example.model.AudioAutomationTarget
import com.example.model.ClipSegment
import com.example.model.StudioProject
import com.example.model.VolumeKeyframe
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

private val BgmPink = Color(0xFFDB2777)
private val BgmPinkLight = Color(0xFFBE185D)

@Composable
fun AudioKeyframeInspectorPanelContent(
    project: StudioProject,
    selectedClip: ClipSegment?,
    playheadMs: Long,
    target: AudioAutomationTarget,
    selectedExtraTrackId: String? = null,
    onSelectExtraTrack: (String) -> Unit = {},
    onTargetChange: (AudioAutomationTarget) -> Unit,
    onSeekTo: (Long) -> Unit,
    onUpsertKeyframe: (Float, Boolean) -> Unit,
    onDeleteKeyframe: () -> Unit,
    onJumpKeyframe: (Boolean) -> Unit,
    onApplyPreset: (String) -> Unit,
    onApplyFades: (Long, Long, Boolean) -> Unit = { _, _, _ -> },
    onOpenAudioLibrary: () -> Unit
) {
    val hasBgm = !project.audioTrackUriString.isNullOrBlank()
    val extraTracks = project.extraAudioTracks
    val activeExtraTrack = extraTracks.find { it.id == selectedExtraTrackId } ?: extraTracks.firstOrNull()
    val accent = when (target) {
        AudioAutomationTarget.BGM -> BgmPink
        AudioAutomationTarget.CLIP -> CyanAccentText
        AudioAutomationTarget.EXTRA_TRACK -> AmberSpeed
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Target Track Switcher: Music (BGM) vs Clip Audio vs Audio Layer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val bgmCount = project.bgmVolumeKeyframes.size
            val clipCount = selectedClip?.volumeKeyframes?.size ?: 0
            val extraCount = activeExtraTrack?.volumeKeyframes?.size ?: 0
            TargetPill(
                label = if (bgmCount > 0) "Music (BGM) • $bgmCount" else "Music (BGM)",
                selected = target == AudioAutomationTarget.BGM,
                accent = BgmPink,
                tag = "kf_target_bgm",
                onClick = { onTargetChange(AudioAutomationTarget.BGM) },
                modifier = Modifier.width(122.dp)
            )
            TargetPill(
                label = if (clipCount > 0) "Clip Audio • $clipCount" else "Clip Audio",
                selected = target == AudioAutomationTarget.CLIP,
                accent = CyanAccentText,
                tag = "kf_target_clip",
                onClick = { onTargetChange(AudioAutomationTarget.CLIP) },
                modifier = Modifier.width(116.dp)
            )
            TargetPill(
                label = when {
                    activeExtraTrack != null && extraCount > 0 -> "Layers (${extraTracks.size}) • $extraCount"
                    extraTracks.isNotEmpty() -> "Layers (${extraTracks.size})"
                    else -> "Audio Layers"
                },
                selected = target == AudioAutomationTarget.EXTRA_TRACK,
                accent = AmberSpeed,
                tag = "kf_target_extra_track",
                onClick = { onTargetChange(AudioAutomationTarget.EXTRA_TRACK) },
                modifier = Modifier.width(122.dp)
            )
        }

        if (target == AudioAutomationTarget.BGM && !hasBgm) {
            NoBgmPromptCard(onOpenAudioLibrary = onOpenAudioLibrary)
            return
        }

        val clipForTarget = selectedClip
        if (target == AudioAutomationTarget.CLIP && clipForTarget == null) {
            Text(
                text = "Add or select a video clip to keyframe its audio volume.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 12.dp)
            )
            return
        }

        if (target == AudioAutomationTarget.EXTRA_TRACK && activeExtraTrack == null) {
            Text(
                text = "Add a voiceover, TTS stem, or sound track in Audio Mixer to keyframe and fade it here.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 12.dp)
            )
            return
        }

        if (target == AudioAutomationTarget.EXTRA_TRACK && extraTracks.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                extraTracks.forEachIndexed { idx, tr ->
                    FilterChip(
                        selected = tr.id == activeExtraTrack?.id,
                        onClick = { onSelectExtraTrack(tr.id) },
                        label = {
                            val prefix = if (tr.isVoiceover) "VO" else "A${idx + 2}"
                            Text("$prefix: ${tr.title.take(12)}", maxLines = 1)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberSpeed.copy(alpha = 0.22f),
                            selectedLabelColor = AmberSpeed
                        ),
                        modifier = Modifier.testTag("kf_select_extra_${tr.id}")
                    )
                }
            }
        }

        val trackRangeMs: LongRange = when (target) {
            AudioAutomationTarget.BGM -> 0L..project.totalDurationMs.coerceAtLeast(1_000L)
            AudioAutomationTarget.CLIP -> {
                val clip = clipForTarget ?: return
                AudioVolumeEnvelope.clipTimelineRangeMs(project, clip.id) ?: (0L..clip.editedDurationMs)
            }
            AudioAutomationTarget.EXTRA_TRACK -> {
                val track = activeExtraTrack ?: return
                val start = track.startOffsetMs.coerceAtLeast(0L)
                start..(start + track.durationMs.coerceAtLeast(300L))
            }
        }
        val trackDurationMs = (trackRangeMs.last - trackRangeMs.first).coerceAtLeast(300L)
        val localPlayheadMs = (playheadMs - trackRangeMs.first).coerceIn(0L, trackDurationMs)
        val rawKeyframes: List<VolumeKeyframe> = when (target) {
            AudioAutomationTarget.BGM -> project.bgmVolumeKeyframes
            AudioAutomationTarget.CLIP -> clipForTarget?.volumeKeyframes.orEmpty()
            AudioAutomationTarget.EXTRA_TRACK -> activeExtraTrack?.volumeKeyframes.orEmpty()
        }
        val effectiveCurveKeyframes: List<VolumeKeyframe> = when (target) {
            AudioAutomationTarget.BGM -> project.bgmVolumeKeyframes
            AudioAutomationTarget.CLIP -> clipForTarget?.let { AudioVolumeEnvelope.resolveEffectiveClipKeyframes(it) }.orEmpty()
            AudioAutomationTarget.EXTRA_TRACK -> activeExtraTrack?.let { AudioVolumeEnvelope.resolveEffectiveExtraTrackKeyframes(it) }.orEmpty()
        }
        val fallbackVol: Float = when (target) {
            AudioAutomationTarget.BGM -> project.audioVolume
            AudioAutomationTarget.CLIP -> if (clipForTarget?.isMuted == true) 0f else (clipForTarget?.volume ?: 1f)
            AudioAutomationTarget.EXTRA_TRACK -> if (activeExtraTrack?.isMuted == true) 0f else (activeExtraTrack?.volume ?: 0.85f)
        }
        val currentVol = AudioVolumeEnvelope.evaluateGain(effectiveCurveKeyframes, localPlayheadMs, fallbackVol)
        val nearestKeyframe = AudioVolumeEnvelope.findNearestKeyframe(rawKeyframes, localPlayheadMs)
        val hasPrev = AudioVolumeEnvelope.findPreviousKeyframeTime(rawKeyframes, localPlayheadMs) != null
        val hasNext = AudioVolumeEnvelope.findNextKeyframeTime(rawKeyframes, localPlayheadMs) != null

        val (activeFadeInMs, activeFadeOutMs) = when (target) {
            AudioAutomationTarget.EXTRA_TRACK ->
                (activeExtraTrack?.fadeInMs ?: 0L) to (activeExtraTrack?.fadeOutMs ?: 0L)
            else -> AudioVolumeEnvelope.detectFadeDurationsMs(effectiveCurveKeyframes, trackDurationMs)
        }
        val maxFadeMs = (trackDurationMs * 0.48).toLong().coerceIn(300L, 4_000L)

        // Interactive Volume Automation Curve Canvas
        InteractiveEnvelopeCanvas(
            keyframes = effectiveCurveKeyframes,
            fallbackVolume = fallbackVol,
            durationMs = trackDurationMs,
            localPlayheadMs = localPlayheadMs,
            accent = accent,
            onScrubLocalMs = { localMs ->
                onSeekTo(trackRangeMs.first + localMs.coerceIn(0L, trackDurationMs))
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .testTag("volume_envelope_canvas")
        )

        // Keyframe Transport & Add/Delete Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onJumpKeyframe(true) },
                    enabled = hasPrev,
                    modifier = Modifier.testTag("prev_keyframe_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous keyframe",
                        tint = if (hasPrev) TextPrimary else TextMuted.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = { onJumpKeyframe(false) },
                    enabled = hasNext,
                    modifier = Modifier.testTag("next_keyframe_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next keyframe",
                        tint = if (hasNext) TextPrimary else TextMuted.copy(alpha = 0.35f)
                    )
                }
                Column(modifier = Modifier.padding(start = 2.dp)) {
                    Text(
                        text = "${(currentVol * 100).roundToInt()}%",
                        style = MaterialTheme.typography.titleSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatTimecode(localPlayheadMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = { onUpsertKeyframe(currentVol, false) },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.copy(alpha = 0.22f),
                        contentColor = accent
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("add_keyframe_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            if (nearestKeyframe != null) R.string.kf_update_keyframe
                            else R.string.kf_add_keyframe
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(
                    onClick = onDeleteKeyframe,
                    enabled = nearestKeyframe != null,
                    modifier = Modifier.testTag("delete_keyframe_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.kf_delete_keyframe),
                        tint = if (nearestKeyframe != null) RoseTrim else TextMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Keyframe Volume Slider at Playhead (0% .. 150%)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "0%",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Slider(
                value = currentVol,
                onValueChange = { vol -> onUpsertKeyframe(vol, true) },
                valueRange = AudioVolumeEnvelope.MIN_VOLUME..AudioVolumeEnvelope.MAX_VOLUME,
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = StudioCard
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("keyframe_volume_slider")
            )
            Text(
                text = "150%",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }

        // Precise Fade-In & Fade-Out Duration Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Fade In Duration", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(
                    text = String.format(java.util.Locale.US, "%.1fs", activeFadeInMs / 1000f),
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccentText,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = activeFadeInMs.coerceIn(0L, maxFadeMs).toFloat(),
                onValueChange = { raw ->
                    val snapped = ((raw / 100f).roundToInt() * 100L).coerceIn(0L, maxFadeMs)
                    onApplyFades(snapped, activeFadeOutMs, true)
                },
                valueRange = 0f..maxFadeMs.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = CyanLaser,
                    activeTrackColor = CyanLaser,
                    inactiveTrackColor = StudioCard
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kf_fade_in_slider")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Fade Out Duration", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(
                    text = String.format(java.util.Locale.US, "%.1fs", activeFadeOutMs / 1000f),
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberSpeed,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = activeFadeOutMs.coerceIn(0L, maxFadeMs).toFloat(),
                onValueChange = { raw ->
                    val snapped = ((raw / 100f).roundToInt() * 100L).coerceIn(0L, maxFadeMs)
                    onApplyFades(activeFadeInMs, snapped, true)
                },
                valueRange = 0f..maxFadeMs.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = AmberSpeed,
                    activeTrackColor = AmberSpeed,
                    inactiveTrackColor = StudioCard
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kf_fade_out_slider")
            )
        }

        // One-Tap Automation Presets (Fade In, Fade Out, In+Out, Duck Clip, Reset)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PresetActionChip(
                label = stringResource(R.string.kf_preset_fade_in),
                icon = Icons.Filled.TrendingUp,
                accent = CyanAccentText,
                tag = "kf_preset_fade_in",
                onClick = { onApplyPreset("fade_in") }
            )
            PresetActionChip(
                label = stringResource(R.string.kf_preset_fade_out),
                icon = Icons.Filled.TrendingDown,
                accent = AmberSpeed,
                tag = "kf_preset_fade_out",
                onClick = { onApplyPreset("fade_out") }
            )
            PresetActionChip(
                label = stringResource(R.string.kf_preset_fade_both),
                icon = Icons.Filled.GraphicEq,
                accent = ElectricBlue,
                tag = "kf_preset_fade_both",
                onClick = { onApplyPreset("fade_both") }
            )
            if (target == AudioAutomationTarget.BGM) {
                PresetActionChip(
                    label = "Auto-Duck Voice",
                    icon = Icons.Filled.GraphicEq,
                    accent = CyanLaser,
                    tag = "kf_preset_auto_duck_voice",
                    onClick = { onApplyPreset("auto_duck_voice") }
                )
            }
            PresetActionChip(
                label = stringResource(R.string.kf_preset_duck_clip),
                icon = Icons.Filled.MusicNote,
                accent = BgmPinkLight,
                tag = "kf_preset_duck_clip",
                onClick = { onApplyPreset("duck_clip") }
            )
            if (effectiveCurveKeyframes.isNotEmpty()) {
                PresetActionChip(
                    label = stringResource(R.string.kf_preset_clear),
                    icon = Icons.Filled.RestartAlt,
                    accent = RoseTrim,
                    tag = "kf_preset_clear",
                    onClick = { onApplyPreset("clear") }
                )
            }
        }
    }
}

@Composable
private fun TargetPill(
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else StudioElevated)
            .border(1.dp, if (selected) accent else StudioBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else TextSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PresetActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = false,
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = StudioElevated,
            labelColor = TextPrimary
        ),
        modifier = Modifier.testTag(tag)
    )
}

@Composable
private fun InteractiveEnvelopeCanvas(
    keyframes: List<VolumeKeyframe>,
    fallbackVolume: Float,
    durationMs: Long,
    localPlayheadMs: Long,
    accent: Color,
    onScrubLocalMs: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeDur = durationMs.coerceAtLeast(400L)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(StudioObsidian)
            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
            .pointerInput(safeDur, keyframes) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    val tappedMs = (frac * safeDur).toLong()
                    // Snap gently to nearby keyframe if tapped close to one
                    val snap = AudioVolumeEnvelope.findNearestKeyframe(keyframes, tappedMs, (safeDur / 18L).coerceIn(180L, 600L))
                    onScrubLocalMs(snap?.timeMs ?: tappedMs)
                }
            }
            .pointerInput(safeDur) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onScrubLocalMs((frac * safeDur).toLong())
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 8.dp)) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            fun volToY(vol: Float): Float {
                val norm = (vol / AudioVolumeEnvelope.MAX_VOLUME).coerceIn(0f, 1f)
                return h * (1f - norm)
            }

            fun timeToX(ms: Long): Float {
                val norm = (ms.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
                return w * norm
            }

            // Reference rails: 100% unity line and 50% line
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            val y100 = volToY(1.0f)
            val y50 = volToY(0.5f)
            drawLine(
                color = TextMuted.copy(alpha = 0.35f),
                start = Offset(0f, y100),
                end = Offset(w, y100),
                strokeWidth = 1.5f,
                pathEffect = dashEffect
            )
            drawLine(
                color = TextMuted.copy(alpha = 0.2f),
                start = Offset(0f, y50),
                end = Offset(w, y50),
                strokeWidth = 1f,
                pathEffect = dashEffect
            )

            // Sample smoothstep curve across 64 steps
            val steps = 64
            val curvePath = Path()
            val fillPath = Path()
            for (i in 0..steps) {
                val frac = i.toFloat() / steps.toFloat()
                val tMs = (frac * safeDur).toLong()
                val gain = AudioVolumeEnvelope.evaluateGain(keyframes, tMs, fallbackVolume)
                val x = w * frac
                val y = volToY(gain)
                if (i == 0) {
                    curvePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    curvePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, h)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.03f))
                )
            )
            drawPath(
                path = curvePath,
                color = accent,
                style = Stroke(width = 3f)
            )

            // Diamond keyframe markers
            val activeKf = AudioVolumeEnvelope.findNearestKeyframe(keyframes, localPlayheadMs)
            keyframes.forEach { kf ->
                val cx = timeToX(kf.timeMs)
                val cy = volToY(kf.volume)
                val isSelected = activeKf?.id == kf.id
                val r = if (isSelected) 9f else 6.5f
                val diamond = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                drawPath(diamond, color = if (isSelected) Color.White else accent)
                drawPath(diamond, color = ElectricBlue, style = Stroke(width = 2f))
            }

            // Playhead vertical laser & live gain dot
            val playX = timeToX(localPlayheadMs)
            val playGain = AudioVolumeEnvelope.evaluateGain(keyframes, localPlayheadMs, fallbackVolume)
            val playY = volToY(playGain)
            drawLine(
                color = CyanLaser,
                start = Offset(playX, 0f),
                end = Offset(playX, h),
                strokeWidth = 2.5f
            )
            drawCircle(color = CyanLaser, radius = 5.5f, center = Offset(playX, playY))
            drawCircle(color = Color.White, radius = 2.5f, center = Offset(playX, playY))
        }
    }
}

@Composable
private fun NoBgmPromptCard(onOpenAudioLibrary: () -> Unit) {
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
            imageVector = Icons.Filled.MusicNote,
            contentDescription = null,
            tint = BgmPinkLight,
            modifier = Modifier.size(26.dp)
        )
        Text(
            text = stringResource(R.string.kf_no_bgm_title),
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )
        Text(
            text = stringResource(R.string.kf_no_bgm_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Button(
            onClick = onOpenAudioLibrary,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BgmPink, contentColor = Color.White),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("kf_open_audio_library_button")
        ) {
            Text(
                text = stringResource(R.string.kf_open_audio_library),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
