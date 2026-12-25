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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AeTextPreset
import com.example.model.Assistants3DState
import com.example.model.BeatReactiveMode
import com.example.model.BeatReactiveVfxConfig
import com.example.model.BgRemovalConfig
import com.example.model.BgRemovalMode
import com.example.model.ClipSegment
import com.example.model.ProUltraClipEffects
import com.example.model.SocialSafeZonePlatform
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletEffect
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Next-Gen Lab Inspector Panel bundling 4 pro editor-demanded tools:
 * 1. Zero-Keyframe Beat-Reactive GPU Engine
 * 2. AI Prompt-to-Full-Timeline Director (Online Gemini + Offline Beat-Director)
 * 3. Subject Cutout Saber Aura + Color-Pop + 1-Tap Text Behind Person
 * 4. Platform-Accurate Safe-Zone HUD (Reels/TikTok, YT Shorts, YT End-Screen)
 */
@Composable
fun DirectorLabInspectorPanel(
    selectedClip: ClipSegment?,
    assistants3D: Assistants3DState,
    isRunningAiDirector: Boolean,
    lastDirectorSummary: String?,
    onUpdateProEffects: ((ProUltraClipEffects) -> ProUltraClipEffects) -> Unit,
    onApplyBeatReactiveToAll: (BeatReactiveVfxConfig) -> Unit,
    onUpdateClipBgRemoval: (BgRemovalConfig) -> Unit,
    onAddBehindSubjectTitle: (String, AeTextPreset) -> Unit,
    onRunAiDirector: (prompt: String, allowOnline: Boolean) -> Unit,
    onSetSocialSafeZone: (SocialSafeZonePlatform) -> Unit
) {
    var activeSubTab by rememberSaveable { mutableIntStateOf(0) }
    val subTabs = listOf("Beat-Reactive", "AI Director", "Depth & Safe")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 320.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            subTabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = activeSubTab == idx,
                    onClick = { activeSubTab = idx },
                    label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = {
                        Icon(
                            imageVector = when (idx) {
                                0 -> Icons.Filled.Bolt
                                1 -> Icons.Filled.AutoAwesome
                                else -> Icons.Filled.CenterFocusStrong
                            },
                            contentDescription = label,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VioletEffect,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier.testTag("director_lab_tab_$idx")
                )
            }
        }

        when (activeSubTab) {
            0 -> BeatReactiveTabContent(
                selectedClip = selectedClip,
                onUpdateProEffects = onUpdateProEffects,
                onApplyBeatReactiveToAll = onApplyBeatReactiveToAll
            )
            1 -> AiDirectorTabContent(
                isRunning = isRunningAiDirector,
                lastSummary = lastDirectorSummary,
                onRunDirector = onRunAiDirector
            )
            else -> DepthAndSafeZoneTabContent(
                selectedClip = selectedClip,
                assistants3D = assistants3D,
                onUpdateClipBgRemoval = onUpdateClipBgRemoval,
                onAddBehindSubjectTitle = onAddBehindSubjectTitle,
                onSetSocialSafeZone = onSetSocialSafeZone
            )
        }
    }
}

@Composable
private fun BeatReactiveTabContent(
    selectedClip: ClipSegment?,
    onUpdateProEffects: ((ProUltraClipEffects) -> ProUltraClipEffects) -> Unit,
    onApplyBeatReactiveToAll: (BeatReactiveVfxConfig) -> Unit
) {
    val cfg = selectedClip?.proUltraEffects?.beatReactive ?: BeatReactiveVfxConfig()
    val neonSwatches = listOf(
        0xFF00E5FFL to "Cyan",
        0xFFFF0055L to "Crimson",
        0xFFA855F7L to "Violet",
        0xFFFACC15L to "Gold",
        0xFF10B981L to "Emerald"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = cfg.mode.tagline,
            style = MaterialTheme.typography.labelSmall,
            color = if (cfg.isActive) CyanLaser else TextSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BeatReactiveMode.entries.forEach { mode ->
                FilterChip(
                    selected = cfg.mode == mode,
                    onClick = {
                        onUpdateProEffects { prev ->
                            prev.copy(beatReactive = prev.beatReactive.copy(mode = mode))
                        }
                    },
                    label = { Text(mode.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("beat_reactive_mode_${mode.id}")
                )
            }
        }

        if (cfg.isActive) {
            ProSliderRow(
                label = "Bass Sensitivity",
                valueText = "${(cfg.sensitivity * 100).roundToInt()}%",
                value = cfg.sensitivity,
                range = 0.20f..1.50f,
                onValueChange = { v ->
                    onUpdateProEffects { it.copy(beatReactive = it.beatReactive.copy(sensitivity = v)) }
                }
            )
            ProSliderRow(
                label = "Peak Threshold",
                valueText = "${(cfg.threshold * 100).roundToInt()}%",
                value = cfg.threshold,
                range = 0.15f..0.85f,
                onValueChange = { v ->
                    onUpdateProEffects { it.copy(beatReactive = it.beatReactive.copy(threshold = v)) }
                }
            )
            ProSliderRow(
                label = "Beat Strobe Flash",
                valueText = "${(cfg.beatFlashAmount * 100).roundToInt()}%",
                value = cfg.beatFlashAmount,
                range = 0.0f..0.90f,
                onValueChange = { v ->
                    onUpdateProEffects { it.copy(beatReactive = it.beatReactive.copy(beatFlashAmount = v)) }
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    neonSwatches.forEach { (hex, name) ->
                        val sel = cfg.accentColorHex == hex
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else StudioBorder, CircleShape)
                                .clickable {
                                    onUpdateProEffects { it.copy(beatReactive = it.beatReactive.copy(accentColorHex = hex)) }
                                }
                                .testTag("beat_reactive_color_${name.lowercase()}")
                        )
                    }
                }
                OutlinedButton(
                    onClick = { onApplyBeatReactiveToAll(cfg) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("beat_reactive_apply_all_btn")
                ) {
                    Text("Apply All Clips", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun AiDirectorTabContent(
    isRunning: Boolean,
    lastSummary: String?,
    onRunDirector: (prompt: String, allowOnline: Boolean) -> Unit
) {
    var promptText by rememberSaveable { mutableStateOf("") }
    var useOnlineGemini by rememberSaveable { mutableStateOf(true) }

    val quickBriefs = listOf(
        "Attitude Phonk" to "Attitude phonk beast edit with bullet speed ramp, saber aura, color pop and behind person text",
        "Color-Pop Spotlight" to "Color pop black and white background with glowing neon outline around subject",
        "Moody Cinema" to "Moody dark emotional story with slow motion hero ramp and spotlight",
        "Gaming 140 BPM" to "Fast BGMI esports montage with RGB glitch cuts, shockwave bass and neon title behind person",
        "Aesthetic Vlog" to "Golden hour aesthetic travel vlog edit with smooth dissolve transitions"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioCard)
                .border(0.8.dp, StudioBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (useOnlineGemini) "Gemini AI Director (Cloud + Offline Fallback)" else "Offline Smart Beat-Director",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "1 prompt builds cuts, LUT, speed ramp, beat FX, aura & BGM",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
            Switch(
                checked = useOnlineGemini,
                onCheckedChange = { useOnlineGemini = it },
                colors = SwitchDefaults.colors(checkedTrackColor = CyanLaser),
                modifier = Modifier.testTag("ai_director_online_toggle")
            )
        }

        OutlinedTextField(
            value = promptText,
            onValueChange = { promptText = it },
            placeholder = {
                Text("e.g. Attitude phonk edit with red saber aura & text behind me", fontSize = 12.sp)
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_director_prompt_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickBriefs.forEach { (label, brief) ->
                FilterChip(
                    selected = promptText == brief,
                    onClick = { promptText = brief },
                    label = { Text(label, fontSize = 11.sp) },
                    modifier = Modifier.testTag("ai_director_preset_${label.lowercase().replace(" ", "_")}")
                )
            }
        }

        Button(
            onClick = { onRunDirector(promptText.ifBlank { quickBriefs.first().second }, useOnlineGemini) },
            enabled = !isRunning,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("ai_director_generate_btn")
        ) {
            if (isRunning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Directing Timeline...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Build Full Timeline Edit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (!lastSummary.isNullOrBlank()) {
            Text(
                text = lastSummary,
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldChroma
            )
        }
    }
}

@Composable
private fun DepthAndSafeZoneTabContent(
    selectedClip: ClipSegment?,
    assistants3D: Assistants3DState,
    onUpdateClipBgRemoval: (BgRemovalConfig) -> Unit,
    onAddBehindSubjectTitle: (String, AeTextPreset) -> Unit,
    onSetSocialSafeZone: (SocialSafeZonePlatform) -> Unit
) {
    val bgCfg = selectedClip?.bgRemoval ?: BgRemovalConfig()
    var customBehindWord by rememberSaveable { mutableStateOf("UNSTOPPABLE") }
    var selectedTextFx by remember { mutableStateOf(AeTextPreset.NEON_SABER) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "1-Tap Subject Color-Pop & Saber Aura",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = CyanLaser
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val isColorPop = bgCfg.isActive && bgCfg.bgDesaturate > 0.5f
            FilterChip(
                selected = isColorPop,
                onClick = {
                    val enable = !isColorPop
                    onUpdateClipBgRemoval(
                        bgCfg.copy(
                            mode = if (enable && bgCfg.mode == BgRemovalMode.NONE) BgRemovalMode.AUTO_REMOVAL else bgCfg.mode,
                            bgDesaturate = if (enable) 0.95f else 0f,
                            bgDim = if (enable) 0.22f else 0f
                        )
                    )
                },
                label = { Text("Color-Pop (BG B&W)", fontSize = 11.sp) },
                modifier = Modifier.testTag("depth_color_pop_chip")
            )
            val isAuraOn = bgCfg.isActive && bgCfg.subjectOutlineWidth > 0.1f
            FilterChip(
                selected = isAuraOn,
                onClick = {
                    val enable = !isAuraOn
                    onUpdateClipBgRemoval(
                        bgCfg.copy(
                            mode = if (enable && bgCfg.mode == BgRemovalMode.NONE) BgRemovalMode.AUTO_REMOVAL else bgCfg.mode,
                            subjectOutlineWidth = if (enable) 0.60f else 0f,
                            subjectOutlinePulse = enable
                        )
                    )
                },
                label = { Text("Subject Neon Aura", fontSize = 11.sp) },
                modifier = Modifier.testTag("depth_subject_aura_chip")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = customBehindWord,
                onValueChange = { customBehindWord = it.take(24) },
                label = { Text("Behind-Person Word", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("behind_subject_word_input")
            )
            Button(
                onClick = { onAddBehindSubjectTitle(customBehindWord, selectedTextFx) },
                colors = ButtonDefaults.buttonColors(containerColor = VioletEffect),
                modifier = Modifier.heightIn(min = 48.dp).testTag("behind_subject_add_btn")
            ) {
                Icon(Icons.Filled.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Place Behind", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Platform Safe-Zone HUD (Preview Only — Not Exported)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = CyanLaser
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SocialSafeZonePlatform.entries.forEach { platform ->
                FilterChip(
                    selected = assistants3D.socialSafeZone == platform,
                    onClick = { onSetSocialSafeZone(platform) },
                    label = { Text(platform.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldChroma,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("safe_zone_${platform.id}")
                )
            }
        }
    }
}
