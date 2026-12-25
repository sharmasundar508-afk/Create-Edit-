package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ExportHistoryEntry
import com.example.media.StockMediaPreset
import com.example.model.ExportConfig
import com.example.model.SpeechCaptionLanguage
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

/**
 * Pro Studio Settings & Exported Videos History Dialog.
 */
@Composable
fun AppSettingsDialog(
    defaultExportConfig: ExportConfig,
    defaultCaptionLanguage: SpeechCaptionLanguage,
    hapticsEnabled: Boolean,
    autoSaveEnabled: Boolean,
    exportHistory: List<ExportHistoryEntry>,
    deviceProfile: com.example.media.DeviceHardwareProfile? = null,
    onAutoTuneDevice: () -> Unit = {},
    onUpdateExportConfig: (ExportConfig) -> Unit,
    onUpdateCaptionLanguage: (SpeechCaptionLanguage) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onOpenQuickGuide: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(StudioSurface)
                .border(1.dp, StudioBorder, RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Settings, contentDescription = null, tint = CyanLaser)
                    Text(
                        text = "Studio Settings & Exports",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("settings_close_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close settings", tint = TextSecondary)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (deviceProfile != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(StudioElevated)
                            .border(1.dp, CyanLaser.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Device Auto-Tuner (${deviceProfile.tier.badge})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = CyanLaser
                            )
                            Text(
                                text = "${deviceProfile.performanceScore}/100",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldChroma
                            )
                        }
                        Text(
                            text = "${deviceProfile.deviceName} • ${deviceProfile.encoderMatrixSummary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Button(
                            onClick = onAutoTuneDevice,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(38.dp).testTag("settings_auto_tune_button")
                        ) {
                            Text("Auto-Tune Export & Proxy for This Phone", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Default Export Resolution
                Text("Default Export Quality", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(720 to "720p HD", 1080 to "1080p FHD", 1440 to "2K", 2160 to "4K UHD").forEach { (h, label) ->
                        FilterChip(
                            selected = defaultExportConfig.resolutionHeight == h,
                            onClick = { onUpdateExportConfig(defaultExportConfig.copy(resolutionHeight = h)) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue,
                                selectedLabelColor = Color.White,
                                containerColor = StudioElevated,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.testTag("settings_res_$h")
                        )
                    }
                }

                // Default Frame Rate
                Text("Default Frame Rate", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(24, 30, 60, 120).forEach { fps ->
                        FilterChip(
                            selected = defaultExportConfig.fps == fps,
                            onClick = { onUpdateExportConfig(defaultExportConfig.copy(fps = fps)) },
                            label = { Text("$fps fps") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue,
                                selectedLabelColor = Color.White,
                                containerColor = StudioElevated,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.testTag("settings_fps_$fps")
                        )
                    }
                }

                // Default Auto-Caption Language (Hinglish first!)
                Text("Default Auto-Caption Language", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpeechCaptionLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = defaultCaptionLanguage == lang,
                            onClick = { onUpdateCaptionLanguage(lang) },
                            label = { Text(lang.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanLaser.copy(alpha = 0.24f),
                                selectedLabelColor = CyanAccentText,
                                containerColor = StudioElevated,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.testTag("settings_caption_lang_${lang.name}")
                        )
                    }
                }

                // Haptics & Auto-save toggles
                SettingsToggleRow(
                    title = "Timeline Haptic Feedback",
                    subtitle = "Subtle vibration when snapping clips, markers & split points",
                    checked = hapticsEnabled,
                    onCheckedChange = onToggleHaptics,
                    tag = "settings_haptics_switch"
                )
                SettingsToggleRow(
                    title = "Instant Auto-Save Projects",
                    subtitle = "Automatically persists edits so progress is never lost",
                    checked = autoSaveEnabled,
                    onCheckedChange = onToggleAutoSave,
                    tag = "settings_autosave_switch"
                )

                // Exported Videos Gallery History
                Text(
                    text = "Exported Videos (${exportHistory.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                if (exportHistory.isEmpty()) {
                    Text(
                        text = "Your exported MP4s, GIFs & Audio masters will appear here for 1-tap sharing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        exportHistory.take(8).forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StudioElevated)
                                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.fileName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${entry.resolutionLabel} • ${String.format(Locale.US, "%.1f", entry.sizeMb)} MB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = {
                                            val mime = if (entry.fileName.endsWith(".gif", true)) "image/gif" else "video/mp4"
                                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(Uri.parse(entry.shareUriString), mime)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(intent, "Open Video")) }
                                        }
                                    ) {
                                        Icon(Icons.Filled.PlayCircleOutline, contentDescription = "Open video", tint = CyanLaser)
                                    }
                                    IconButton(
                                        onClick = {
                                            val mime = if (entry.fileName.endsWith(".gif", true)) "image/gif" else "video/mp4"
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = mime
                                                putExtra(Intent.EXTRA_STREAM, Uri.parse(entry.shareUriString))
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(share, "Share Exported Video")) }
                                        }
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = "Share video", tint = EmeraldChroma)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenQuickGuide()
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_guide_button")
                ) {
                    Text("Replay 3-Step Pro Quick Guide", color = CyanLaser)
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = CyanLaser, checkedTrackColor = ElectricBlue),
            modifier = Modifier.testTag(tag)
        )
    }
}

/**
 * Built-In Stock Media Library Dialog (1-tap Studio Backdrops, Green Screen, Intros).
 */
@Composable
fun StockMediaLibraryDialog(
    onSelectPreset: (StockMediaPreset, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = remember { listOf("All", "Motion B-Roll", "Intros", "Chroma", "Backdrops") }
    val filteredPresets = remember(searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        StockMediaPreset.entries.filter { p ->
            val catMatch = selectedCategory == "All" || p.category == selectedCategory
            val qMatch = q.isBlank() || p.title.lowercase().contains(q) || p.subtitle.lowercase().contains(q) || p.category.lowercase().contains(q)
            catMatch && qMatch
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(20.dp))
                .background(StudioSurface)
                .border(1.dp, StudioBorder, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Collections, contentDescription = null, tint = CyanLaser)
                    Column {
                        Text(
                            text = "Motion B-Roll & Stock Media",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Animated MP4 loops, chroma CTAs, intros & backdrops",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close stock media", tint = TextSecondary)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = { Text("Search motion loops, chroma, intros...", color = TextMuted) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanLaser,
                    unfocusedBorderColor = StudioBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = Color.White,
                            containerColor = StudioElevated,
                            labelColor = TextPrimary
                        ),
                        modifier = Modifier.testTag("stock_cat_${cat.lowercase().replace(' ', '_')}")
                    )
                }
            }

            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filteredPresets.forEach { preset ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                            .testTag("stock_card_${preset.id}"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(preset.previewColorHex))
                                    .border(1.dp, CyanLaser.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Movie,
                                    contentDescription = null,
                                    tint = if (preset == StockMediaPreset.PURE_WHITE) Color.Black else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Text(
                                        text = if (preset.isAnimatedVideo) "MP4" else "PNG",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (preset.isAnimatedVideo) CyanLaser else TextSecondary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (preset.isAnimatedVideo) CyanLaser.copy(alpha = 0.16f)
                                                else StudioCard
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "${preset.category} • ${preset.subtitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onSelectPreset(preset, false)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricBlue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("stock_preset_${preset.id}")
                            ) {
                                Text("+ Timeline", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = {
                                    onSelectPreset(preset, true)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("stock_preset_pip_${preset.id}")
                            ) {
                                Text(
                                    text = if (preset.category == "Chroma") "+ PiP (Auto Key)" else "+ PiP Layer",
                                    color = if (preset.category == "Chroma") EmeraldChroma else CyanLaser,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean 3-Step Pro Quick-Start Guide for first-time creators.
 */
@Composable
fun QuickStartOnboardingDialog(
    onDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val steps = listOf(
        Triple(
            "1. Pro Multi-Track Timeline",
            "Add videos, photos, or built-in Stock Media. Pinch to zoom, drop Chapter Markers (+ Mark), and tap Beat Sync to snap cuts to music beats.",
            Icons.Filled.Speed
        ),
        Triple(
            "2. Hinglish AI Captions & Studio VFX",
            "Generate Hinglish, Hindi & English karaoke captions directly from video audio, apply moving AI BG Cutout, 3-Way Color Match, Face Retouch & 150+ GPU shaders.",
            Icons.Filled.AutoAwesome
        ),
        Triple(
            "3. Pro Audio & Background 4K Export",
            "Use 1-Tap Auto-Ducking and Vocal Isolation for crystal speech. Export up to 4K 60fps in the background with 1-tap social sharing!",
            Icons.Filled.GraphicEq
        )
    )
    val (title, body, icon) = steps[step]

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(StudioSurface)
                .border(1.dp, CyanLaser.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ElectricBlue.copy(alpha = 0.22f))
                    .border(1.5.dp, CyanLaser, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(28.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                steps.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .size(width = if (idx == step) 22.dp else 8.dp, height = 8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (idx == step) CyanLaser else StudioCard)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Skip", color = TextSecondary)
                }
                Button(
                    onClick = {
                        if (step < steps.lastIndex) step++ else onDismiss()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                    modifier = Modifier.testTag("onboarding_next_button")
                ) {
                    Text(if (step < steps.lastIndex) "Next" else "Start Editing")
                }
            }
        }
    }
}
