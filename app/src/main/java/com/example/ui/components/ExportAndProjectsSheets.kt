package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.example.media.GifAndAudioExportEngine
import com.example.model.ExportBitrateTier
import com.example.model.ExportConfig
import com.example.model.ExportOutputFormat
import com.example.model.ExportPreset
import com.example.model.ExportState
import com.example.model.StudioProject
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportBottomSheet(
    project: StudioProject,
    exportState: ExportState,
    defaultExportConfig: ExportConfig = ExportConfig(),
    onDismiss: () -> Unit,
    onStartExport: (ExportConfig) -> Unit,
    onCancelExport: () -> Unit,
    onSaveCoverFrame: (Long, String, Boolean) -> Unit = { _, _, _ -> },
    onStartBatchMultiRatioExport: (ExportConfig) -> Unit = {},
    onExportFcpxml: () -> Unit = {},
    onExportTemplateCode: () -> String = { "" },
    onImportTemplateCode: (String) -> Boolean = { false }
) {
    val context = LocalContext.current
    var outputFormat by remember(defaultExportConfig) {
        mutableStateOf(defaultExportConfig.outputFormat)
    }
    var resolutionHeight by remember(defaultExportConfig) {
        mutableIntStateOf(defaultExportConfig.resolutionHeight)
    }
    var fps by remember(defaultExportConfig) {
        mutableIntStateOf(defaultExportConfig.fps)
    }
    var bitrateTier by remember(defaultExportConfig) {
        mutableStateOf(defaultExportConfig.bitrateTier)
    }
    var autoEnhanceQuality by remember(defaultExportConfig, project.autoEnhanceExport) {
        mutableStateOf(project.autoEnhanceExport && defaultExportConfig.autoEnhanceQuality)
    }
    var smartHdr by remember(defaultExportConfig) {
        mutableStateOf(defaultExportConfig.smartHdr)
    }
    var useHevc by remember(defaultExportConfig) {
        mutableStateOf(defaultExportConfig.useHevc)
    }
    var audioBitrateKbps by remember(defaultExportConfig) {
        mutableIntStateOf(defaultExportConfig.audioBitrateKbps)
    }
    var highPrecisionOverlays by remember(defaultExportConfig) {
        mutableStateOf(defaultExportConfig.highPrecisionOverlays)
    }
    var hdr10BitHlg by remember(defaultExportConfig) {
        mutableStateOf(defaultExportConfig.hdr10BitHlg)
    }
    var showShareCodeDialog by remember { mutableStateOf(false) }
    var shareCodeText by remember { mutableStateOf("") }
    var shareCodeIsImport by remember { mutableStateOf(false) }
    var coverFrameTimeMs by remember(project.id) {
        mutableLongStateOf(project.coverFrameTimeMs.coerceIn(0L, project.totalDurationMs.coerceAtLeast(1L)))
    }
    var coverTitleText by remember(project.id) {
        mutableStateOf(project.coverTitleText.ifBlank { project.title })
    }
    var coverBannerEnabled by remember { mutableStateOf(false) }
    var coverPreviewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(project.id, coverFrameTimeMs) {
        if (project.clips.isNotEmpty()) {
            coverPreviewBitmap = GifAndAudioExportEngine.extractCoverFrameBitmap(
                context = context,
                project = project,
                timelineMs = coverFrameTimeMs,
                maxDim = 480
            )
        }
    }

    val currentConfig = remember(
        outputFormat,
        resolutionHeight,
        fps,
        bitrateTier,
        autoEnhanceQuality,
        smartHdr,
        useHevc,
        audioBitrateKbps,
        highPrecisionOverlays,
        hdr10BitHlg,
        coverFrameTimeMs,
        coverTitleText,
        coverBannerEnabled
    ) {
        ExportConfig(
            resolutionHeight = resolutionHeight,
            fps = fps,
            bitrateTier = bitrateTier,
            autoEnhanceQuality = autoEnhanceQuality,
            smartHdr = smartHdr,
            useHevc = useHevc,
            hdr10BitHlg = hdr10BitHlg,
            audioBitrateKbps = audioBitrateKbps,
            highPrecisionOverlays = highPrecisionOverlays,
            outputFormat = outputFormat,
            coverFrameTimeMs = coverFrameTimeMs,
            coverTitleText = coverTitleText,
            coverOverlayEnabled = coverBannerEnabled
        )
    }
    val estSizeMb = remember(currentConfig, project.totalDurationMs) {
        currentConfig.estimateFileSizeBytes(project.totalDurationMs) / (1024.0 * 1024.0)
    }
    val (outW, outH) = remember(currentConfig, project.aspectRatio) {
        currentConfig.outputDimensionsFor(project.aspectRatio)
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (exportState !is ExportState.Exporting) onDismiss()
        },
        containerColor = StudioSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Export Video",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "${currentConfig.resolutionLabel} • ${currentConfig.fps}fps",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(CyanLaser.copy(alpha = 0.28f))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "${outW}×${outH} • ${currentConfig.codecLabel} • ${String.format(Locale.US, "%.1f", currentConfig.targetBitrateMbps())} Mbps • Est. ${String.format(Locale.US, "%.1f", estSizeMb)} MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                if (exportState !is ExportState.Exporting) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close export sheet", tint = TextSecondary)
                    }
                }
            }

            when (exportState) {
                ExportState.Idle -> {
                    // Output Format Selector (MP4 Video, Animated GIF, Audio WAV, Audio M4A)
                    Text("Output Format", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExportOutputFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = outputFormat == fmt,
                                onClick = { outputFormat = fmt },
                                label = {
                                    Text(
                                        text = fmt.label,
                                        fontWeight = if (outputFormat == fmt) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = StudioElevated,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier.testTag("export_format_${fmt.id}")
                            )
                        }
                    }

                    // Custom Cover / Thumbnail Frame Picker
                    if (project.clips.isNotEmpty()) {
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
                                Text(
                                    text = "Cover / Thumbnail Frame",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", coverFrameTimeMs / 1000f)}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanAccentText
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 72.dp, height = 96.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(StudioCard)
                                        .border(1.dp, CyanLaser.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val bmp = coverPreviewBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Selected cover thumbnail preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.matchParentSize()
                                        )
                                    } else {
                                        Icon(Icons.Filled.Movie, contentDescription = null, tint = TextMuted)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Slider(
                                        value = coverFrameTimeMs.toFloat(),
                                        onValueChange = { coverFrameTimeMs = it.toLong() },
                                        valueRange = 0f..project.totalDurationMs.coerceAtLeast(1000L).toFloat(),
                                        colors = SliderDefaults.colors(
                                            thumbColor = CyanLaser,
                                            activeTrackColor = ElectricBlue
                                        ),
                                        modifier = Modifier.testTag("export_cover_time_slider")
                                    )
                                    OutlinedTextField(
                                        value = coverTitleText,
                                        onValueChange = { coverTitleText = it.take(36) },
                                        label = { Text("Cover Title") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyanLaser,
                                            unfocusedBorderColor = StudioBorder,
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Burn Title Banner", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Switch(
                                        checked = coverBannerEnabled,
                                        onCheckedChange = { coverBannerEnabled = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = CyanLaser,
                                            checkedTrackColor = ElectricBlue
                                        )
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onSaveCoverFrame(coverFrameTimeMs, coverTitleText, coverBannerEnabled) },
                                    modifier = Modifier.testTag("export_save_cover_jpg_button")
                                ) {
                                    Text("Save Cover JPG", color = CyanLaser)
                                }
                            }
                        }
                    }

                    // Quick 1-Tap Pro Render Presets
                    Text("Quick Render Presets", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExportPreset.entries.forEach { preset ->
                            val isSelected = resolutionHeight == preset.resolutionHeight &&
                                fps == preset.fps &&
                                bitrateTier == preset.bitrateTier &&
                                useHevc == preset.useHevc
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) ElectricBlue else StudioElevated)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) CyanLaser else StudioBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        resolutionHeight = preset.resolutionHeight
                                        fps = preset.fps
                                        bitrateTier = preset.bitrateTier
                                        autoEnhanceQuality = preset.autoEnhanceQuality
                                        useHevc = preset.useHevc
                                        audioBitrateKbps = preset.audioBitrateKbps
                                        highPrecisionOverlays = preset.resolutionHeight >= 1440
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("export_preset_${preset.id}")
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else TextPrimary
                                )
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) CyanLaser else TextMuted
                                )
                            }
                        }
                    }

                    // CapCut-Style Automatic Quality Enhancement Engine Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (autoEnhanceQuality) CyanLaser.copy(alpha = 0.14f) else StudioElevated)
                            .border(
                                width = if (autoEnhanceQuality) 1.5.dp else 1.dp,
                                color = if (autoEnhanceQuality) CyanLaser else StudioBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ElectricBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = CyanLaser,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Auto Quality Enhance (Smart HDR)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Sharpens details and enhances dynamic range during export.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = autoEnhanceQuality,
                            onCheckedChange = { autoEnhanceQuality = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CyanLaser,
                                checkedTrackColor = ElectricBlue
                            ),
                            modifier = Modifier.testTag("export_auto_enhance_switch")
                        )
                    }

                    // Dedicated Smart HDR Switch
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
                            Text(
                                text = "Smart HDR Mastering",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Expands highlight latitude, deep shadows & vivid color depth.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = smartHdr,
                            onCheckedChange = { smartHdr = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CyanLaser,
                                checkedTrackColor = ElectricBlue
                            ),
                            modifier = Modifier.testTag("export_smart_hdr_switch")
                        )
                    }

                    // Resolution Selector (Up to 4K UHD)
                    Text("Resolution", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            720 to "720p",
                            1080 to "1080p",
                            1440 to "2K QHD",
                            2160 to "4K UHD"
                        ).forEach { (res, label) ->
                            FilterChip(
                                selected = resolutionHeight == res,
                                onClick = { resolutionHeight = res },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (resolutionHeight == res) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = StudioElevated,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier.testTag("export_res_$res")
                            )
                        }
                    }

                    // Frame Rate Selector (Up to 120fps)
                    Text("Frame Rate", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(24 to "24 fps", 30 to "30 fps", 60 to "60 fps", 120 to "120 fps").forEach { (targetFps, label) ->
                            FilterChip(
                                selected = fps == targetFps,
                                onClick = { fps = targetFps },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (fps == targetFps) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = StudioElevated,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier.testTag("export_fps_$targetFps")
                            )
                        }
                    }

                    // Bitrate Quality Selector
                    Text("Code Rate / Bitrate Quality", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportBitrateTier.entries.forEach { tier ->
                            FilterChip(
                                selected = bitrateTier == tier,
                                onClick = { bitrateTier = tier },
                                label = {
                                    Text(
                                        text = tier.label,
                                        fontWeight = if (bitrateTier == tier) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanLaser.copy(alpha = 0.24f),
                                    selectedLabelColor = TextPrimary,
                                    containerColor = StudioElevated,
                                    labelColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("export_bitrate_${tier.id}")
                            )
                        }
                    }

                    // Studio Audio AAC Bitrate Selector
                    Text("Audio Mastering (AAC Stereo)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(192 to "192 kbps", 256 to "256 kbps", 320 to "320 kbps Master").forEach { (kbps, label) ->
                            FilterChip(
                                selected = audioBitrateKbps == kbps,
                                onClick = { audioBitrateKbps = kbps },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (audioBitrateKbps == kbps) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanLaser.copy(alpha = 0.24f),
                                    selectedLabelColor = TextPrimary,
                                    containerColor = StudioElevated,
                                    labelColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("export_audio_$kbps")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("HEVC (H.265) Smart Codec", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Best compression for 4K 60fps MP4 (auto H.264 fallback)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = useHevc,
                            onCheckedChange = { useHevc = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CyanLaser,
                                checkedTrackColor = ElectricBlue
                            ),
                            modifier = Modifier.testTag("export_hevc_switch")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ultra-Crisp 4K Titles & Stickers", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Renders typography & sticker overlays at full export resolution", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = highPrecisionOverlays,
                            onCheckedChange = { highPrecisionOverlays = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CyanLaser,
                                checkedTrackColor = ElectricBlue
                            ),
                            modifier = Modifier.testTag("export_crisp_overlays_switch")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("10-Bit HDR (HLG) Output", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Wide color HDR export on API 33+ (auto SDR fallback)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = hdr10BitHlg,
                            onCheckedChange = {
                                hdr10BitHlg = it
                                if (it) useHevc = true
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CyanLaser,
                                checkedTrackColor = ElectricBlue
                            ),
                            modifier = Modifier.testTag("export_hdr10_switch")
                        )
                    }

                    Button(
                        onClick = { onStartExport(currentConfig) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("confirm_export_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = CyanLaser,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (currentConfig.outputFormat) {
                                ExportOutputFormat.MP4_VIDEO -> "Export ${currentConfig.resolutionLabel} ${currentConfig.fps}fps MP4"
                                ExportOutputFormat.ANIMATED_GIF -> "Export Looping Animated GIF"
                                ExportOutputFormat.AUDIO_WAV -> "Export Lossless Audio (WAV)"
                                ExportOutputFormat.AUDIO_M4A -> "Export Audio Track (AAC M4A)"
                                ExportOutputFormat.TRANSPARENT_PNG_SEQUENCE -> "Export Transparent PNG Seq (.zip)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (currentConfig.outputFormat == ExportOutputFormat.MP4_VIDEO && project.clips.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onStartBatchMultiRatioExport(currentConfig) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("batch_export_ratios_button")
                        ) {
                            Text(
                                text = "Batch Export 3 Ratios (16:9 + 9:16 + 1:1)",
                                color = CyanLaser,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    // Pro Interchange Row: FCPXML + Share / Import Template Code (CE1:)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportFcpxml,
                            enabled = project.clips.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_fcpxml_button")
                        ) {
                            Text("Export FCPXML", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                shareCodeIsImport = false
                                shareCodeText = onExportTemplateCode()
                                showShareCodeDialog = true
                            },
                            enabled = project.clips.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_template_code_button")
                        ) {
                            Text("Share Code", color = CyanLaser, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                shareCodeIsImport = true
                                shareCodeText = ""
                                showShareCodeDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("import_template_code_button")
                        ) {
                            Text("Import Code", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (showShareCodeDialog) {
                        AlertDialog(
                            onDismissRequest = { showShareCodeDialog = false },
                            containerColor = StudioSurface,
                            title = {
                                Text(
                                    text = if (shareCodeIsImport) "Import Template Code (CE1:)" else "Share Edit Template Code",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                OutlinedTextField(
                                    value = shareCodeText,
                                    onValueChange = { if (shareCodeIsImport) shareCodeText = it },
                                    readOnly = !shareCodeIsImport,
                                    label = { Text(if (shareCodeIsImport) "Paste CE1:... code" else "Copy & share with creators") },
                                    maxLines = 4,
                                    modifier = Modifier.fillMaxWidth().testTag("template_share_code_input")
                                )
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        if (shareCodeIsImport) {
                                            if (onImportTemplateCode(shareCodeText)) showShareCodeDialog = false
                                        } else {
                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareCodeText)
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(send, "Share Template Code")) }
                                            showShareCodeDialog = false
                                        }
                                    },
                                    modifier = Modifier.testTag("template_share_code_confirm")
                                ) {
                                    Text(if (shareCodeIsImport) "Apply Code" else "Share", color = CyanLaser, fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showShareCodeDialog = false }) {
                                    Text("Close", color = TextSecondary)
                                }
                            }
                        )
                    }
                }

                is ExportState.Exporting -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = exportState.stageLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${exportState.progressPercent}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CyanAccentText
                            )
                        }
                        LinearProgressIndicator(
                            progress = { exportState.progressPercent / 100f },
                            color = CyanLaser,
                            trackColor = StudioCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val telemetry = buildString {
                                if (exportState.codecSummary.isNotBlank()) append(exportState.codecSummary)
                                if (exportState.bitrateMbps > 0f) {
                                    if (isNotEmpty()) append(" • ")
                                    append(String.format(Locale.US, "%.1f Mbps", exportState.bitrateMbps))
                                }
                            }
                            Text(
                                text = telemetry.ifBlank { "Hardware MP4 pipeline active" },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            val etaText = exportState.estimatedRemainingMs?.let { eta ->
                                val sec = (eta / 1000L).coerceAtLeast(1L)
                                "~${sec}s left"
                            } ?: "Calculating..."
                            Text(
                                text = etaText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = CyanAccentText
                            )
                        }
                        OutlinedButton(
                            onClick = onCancelExport,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Cancel Export", color = RoseTrim)
                        }
                    }
                }

                is ExportState.Success -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(EmeraldChroma.copy(alpha = 0.14f))
                            .border(1.dp, EmeraldChroma.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Export complete",
                                tint = EmeraldChroma,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Exported ${exportState.resolutionLabel} ${exportState.fps}fps${if (exportState.autoEnhanced) " • Auto-Enhanced" else ""}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                val mb = exportState.sizeBytes / (1024f * 1024f)
                                val secs = (exportState.durationRenderMs / 1000.0)
                                val dimsTag = if (exportState.dimensionsLabel.isNotBlank()) "${exportState.dimensionsLabel} • " else ""
                                Text(
                                    text = "${dimsTag}${exportState.codecLabel} • ${String.format(Locale.US, "%.1f", mb)} MB • ${String.format(Locale.US, "%.1f", secs)}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Saved to Movies/CreateEdit/${exportState.fileName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val exportMime = when {
                            exportState.fileName.endsWith(".gif", ignoreCase = true) -> "image/gif"
                            exportState.fileName.endsWith(".wav", ignoreCase = true) -> "audio/wav"
                            exportState.fileName.endsWith(".m4a", ignoreCase = true) -> "audio/mp4"
                            exportState.fileName.endsWith(".zip", ignoreCase = true) -> "application/zip"
                            else -> "video/mp4"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.parse(exportState.shareUriString), exportMime)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(viewIntent, "Open Exported File"))
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_play_mp4_button")
                            ) {
                                Icon(Icons.Filled.PlayCircleOutline, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Open", color = TextPrimary)
                            }

                            Button(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = exportMime
                                        putExtra(Intent.EXTRA_STREAM, Uri.parse(exportState.shareUriString))
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Create Edit Export"))
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("export_share_mp4_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Share")
                            }

                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(0.85f)
                            ) {
                                Text("Done", color = TextPrimary)
                            }
                        }
                    }
                }

                is ExportState.Error -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RoseTrim.copy(alpha = 0.14f))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = "Export error", tint = RoseTrim)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(exportState.message, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                    Button(
                        onClick = { onStartExport(currentConfig) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Retry Export")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsLibraryBottomSheet(
    currentProject: StudioProject,
    savedProjects: List<StudioProject>,
    searchQuery: String,
    isProcessingBundle: Boolean = false,
    onSearchQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onCreateNewProject: () -> Unit,
    onSaveCurrentNow: () -> Unit,
    onDuplicateProject: (StudioProject) -> Unit,
    onLoadProject: (StudioProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onRenameCurrent: (String, String) -> Unit,
    onExportProjectBundle: (StudioProject) -> Unit = {},
    onImportProjectBundle: () -> Unit = {}
) {
    var titleInput by remember(currentProject.id, currentProject.title) {
        mutableStateOf(currentProject.title)
    }
    var notesInput by remember(currentProject.id, currentProject.notes) {
        mutableStateOf(currentProject.notes)
    }

    val filteredProjects = remember(savedProjects, searchQuery) {
        if (searchQuery.isBlank()) {
            savedProjects
        } else {
            val q = searchQuery.trim()
            savedProjects.filter { proj ->
                proj.title.contains(q, ignoreCase = true) ||
                    proj.notes.contains(q, ignoreCase = true) ||
                    proj.appliedEffectLabels.any { it.contains(q, ignoreCase = true) } ||
                    (proj.audioTrackTitle?.contains(q, ignoreCase = true) == true)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Saved Projects",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Tap a project to edit or backup as .zip",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onImportProjectBundle,
                        enabled = !isProcessingBundle,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("import_project_zip_button")
                    ) {
                        Text("Import .ZIP", color = CyanAccentText, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onCreateNewProject,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("new_blank_project_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }

            if (isProcessingBundle) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = CyanLaser,
                    trackColor = StudioElevated
                )
            }

            if (currentProject.clips.isNotEmpty()) {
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
                        text = "CURRENT PROJECT",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccentText
                    )
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Project Title") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanLaser,
                            unfocusedBorderColor = StudioBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("project_title_input")
                    )
                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it },
                        label = { Text("Edit Notes (optional)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanLaser,
                            unfocusedBorderColor = StudioBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("project_notes_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onRenameCurrent(titleInput, notesInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_project_metadata_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Project")
                        }
                        OutlinedButton(
                            onClick = { onDuplicateProject(currentProject) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("duplicate_project_button")
                        ) {
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = null,
                                tint = CyanAccentText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Copy", color = CyanAccentText)
                        }
                    }
                    OutlinedButton(
                        onClick = { onExportProjectBundle(currentProject) },
                        enabled = !isProcessingBundle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("backup_current_project_zip_button")
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = null,
                            tint = EmeraldChroma,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup & Share Project Bundle (.zip)", color = EmeraldChroma)
                    }
                }
            }

            if (savedProjects.size > 1 || searchQuery.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search projects, notes, or effects...", color = TextMuted) },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = "Search saved projects", tint = CyanAccentText)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear project search", tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = StudioElevated,
                        unfocusedContainerColor = StudioElevated,
                        focusedBorderColor = CyanLaser,
                        unfocusedBorderColor = StudioBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("projects_search_input")
                )
            }

            if (filteredProjects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioElevated)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (savedProjects.isEmpty()) {
                            "No saved projects yet. Import a clip or title card to auto-save timeline edits and effects."
                        } else {
                            "No saved projects match \"$searchQuery\"."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredProjects, key = { it.id }) { proj ->
                        val isCurrent = proj.id == currentProject.id
                        val dateText = remember(proj.updatedAtMs) {
                            SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(proj.updatedAtMs))
                        }
                        val effects = remember(proj) { proj.appliedEffectLabels }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isCurrent) CyanLaser.copy(alpha = 0.12f) else StudioElevated)
                                .border(
                                    1.dp,
                                    if (isCurrent) CyanLaser else StudioBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onLoadProject(proj) }
                                .padding(12.dp)
                                .testTag("saved_project_card_${proj.id}"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isCurrent) Icons.Filled.PlayCircleOutline else Icons.Filled.Movie,
                                    contentDescription = null,
                                    tint = if (isCurrent) CyanAccentText else TextSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = proj.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isCurrent) {
                                            Text(
                                                text = "ACTIVE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CyanAccentText,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(CyanLaser.copy(alpha = 0.22f))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    val resumeTag = if (proj.lastPlayheadMs > 0L) {
                                        " • @ ${formatTimecode(proj.lastPlayheadMs)}"
                                    } else ""
                                    Text(
                                        text = "${proj.clips.size} clip${if (proj.clips.size == 1) "" else "s"} • ${formatTimecode(proj.totalDurationMs)} • ${proj.aspectRatio.label}$resumeTag • $dateText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onExportProjectBundle(proj) },
                                    enabled = !isProcessingBundle,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("backup_project_zip_${proj.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Export project .zip backup",
                                        tint = EmeraldChroma,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDuplicateProject(proj) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Duplicate project",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteProject(proj.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete project",
                                        tint = RoseTrim,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            if (proj.notes.isNotBlank()) {
                                Text(
                                    text = proj.notes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (effects.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    effects.forEach { tag ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(StudioCard)
                                                .border(1.dp, StudioBorder, RoundedCornerShape(6.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                tint = CyanAccentText,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun CreateTitleSlateDialog(
    onDismiss: () -> Unit,
    onCreate: (headline: String, subtitle: String, accentColorInt: Int) -> Unit
) {
    var headline by remember { mutableStateOf("CREATE EDIT") }
    var subtitle by remember { mutableStateOf("Director's Cut • 2026") }
    var selectedColor by remember { mutableIntStateOf(0xFF2563EB.toInt()) }

    val colors = listOf(
        0xFF2563EB.toInt(),
        0xFF0D9488.toInt(),
        0xFF7C3AED.toInt(),
        0xFFDC2626.toInt(),
        0xFFD97706.toInt()
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text("Create Title Card Clip", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = headline,
                    onValueChange = { headline = it },
                    label = { Text("Headline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtitle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Accent Gradient", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colors.forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(
                                    if (selectedColor == c) 2.5.dp else 1.dp,
                                    if (selectedColor == c) ElectricBlue else StudioBorder,
                                    CircleShape
                                )
                                .clickable { selectedColor = c }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(headline, subtitle, selectedColor) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier.testTag("confirm_title_slate_button")
            ) {
                Text("Add 5s Clip")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
