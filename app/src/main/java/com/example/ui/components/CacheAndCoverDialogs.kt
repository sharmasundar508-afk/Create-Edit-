package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.media.ProPerformanceEngine
import com.example.model.PreviewQualityMode
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EditorDarkBg
import com.example.ui.theme.EditorDarkBorder
import com.example.ui.theme.EditorDarkCard
import com.example.ui.theme.EditorDarkSurface
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.OnAccentInk
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CacheManagerDialog(
    previewQuality: PreviewQualityMode,
    proxyReadyCount: Int,
    totalVideoClipsCount: Int,
    isGeneratingProxy: Boolean,
    deviceProfile: com.example.media.DeviceHardwareProfile? = null,
    onAutoTuneDevice: () -> Unit = {},
    onSelectPreviewQuality: (PreviewQualityMode) -> Unit,
    onGenerateAllProxies: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var audit by remember { mutableStateOf<ProPerformanceEngine.StorageAuditSummary?>(null) }
    var liveProfile by remember(deviceProfile) { mutableStateOf(deviceProfile) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        audit = withContext(Dispatchers.IO) { ProPerformanceEngine.auditStorage(context) }
        if (liveProfile == null) {
            liveProfile = withContext(Dispatchers.IO) {
                com.example.media.DevicePerformanceTuner.probeDevice(context, forceRefresh = true)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = EditorDarkSurface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, EditorDarkBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Memory, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(22.dp))
                        Text(
                            "Performance & Auto-Tuner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Close cache manager", tint = TextSecondary)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Smart Device Hardware Diagnostics & Auto-Tuner Card
                    liveProfile?.let { profile ->
                        val tierColor = when (profile.tier) {
                            com.example.media.DeviceTier.FLAGSHIP -> EmeraldChroma
                            com.example.media.DeviceTier.MID_RANGE -> CyanLaser
                            com.example.media.DeviceTier.ENTRY_BUDGET -> AmberSpeed
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF10192A), Color(0xFF161329))
                                    )
                                )
                                .border(1.dp, tierColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Custom Canvas Arc Performance Gauge
                                Box(
                                    modifier = Modifier.size(58.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
                                            width = 6.dp.toPx(),
                                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                                        )
                                        drawArc(
                                            color = Color.White.copy(alpha = 0.12f),
                                            startAngle = 135f,
                                            sweepAngle = 270f,
                                            useCenter = false,
                                            style = stroke
                                        )
                                        drawArc(
                                            color = tierColor,
                                            startAngle = 135f,
                                            sweepAngle = (270f * (profile.performanceScore / 100f)).coerceIn(10f, 270f),
                                            useCenter = false,
                                            style = stroke
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "${profile.performanceScore}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "SCORE",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                            color = TextSecondary
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = profile.tier.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = tierColor
                                        )
                                        Text(
                                            text = profile.tier.badge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = OnAccentInk,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(tierColor)
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                    Text(
                                        text = "${profile.deviceName} • GLES ${profile.glesVersion}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${profile.totalRamMb / 1024}GB RAM (${profile.availableRamMb}MB free) • ${profile.cpuCores} Cores",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            CacheMetricRow("Hardware Encoders", profile.encoderMatrixSummary, highlight = true)
                            CacheMetricRow("Thermal Status", profile.thermalHealth.label)
                            CacheMetricRow(
                                "Recommended Profile",
                                "${profile.recommendedPreviewQuality.label} • ${profile.recommendedProxyHeight}p Proxy • ${profile.recommendedMaxExportHeight}p${profile.recommendedMaxExportFps}"
                            )
                            Text(
                                text = profile.autoTuneSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )

                            Button(
                                onClick = {
                                    onAutoTuneDevice()
                                    statusMessage = "Auto-Tuned: ${profile.recommendedPreviewQuality.label} preview, ${profile.recommendedProxyHeight}p proxy, ${profile.recommendedMaxExportHeight}p ${profile.recommendedMaxExportFps}fps export."
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = tierColor, contentColor = OnAccentInk),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .testTag("device_auto_tune_button")
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("1-Tap Auto-Tune for This Phone", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }

                    // 2. Proxy Preview Engine Status Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(EditorDarkCard)
                            .border(1.dp, CyanLaser.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Zero-Lag Proxy Engine", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = CyanLaser)
                            Text(
                                "$proxyReadyCount / $totalVideoClipsCount proxies",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldChroma
                            )
                        }
                        Text(
                            "Editing uses lightweight ${ProPerformanceEngine.targetProxyHeight}p proxies for smooth scrubbing. Export ALWAYS renders full native resolution.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PreviewQualityMode.entries.forEach { mode ->
                                val selected = mode == previewQuality
                                OutlinedButton(
                                    onClick = { onSelectPreviewQuality(mode) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (selected) CyanLaser.copy(alpha = 0.18f) else Color.Transparent,
                                        contentColor = if (selected) CyanLaser else TextPrimary
                                    ),
                                    modifier = Modifier.weight(1f).height(34.dp).testTag("cache_quality_${mode.name.lowercase()}")
                                ) {
                                    Text(mode.label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Button(
                            onClick = onGenerateAllProxies,
                            enabled = !isGeneratingProxy && totalVideoClipsCount > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(38.dp).testTag("generate_proxies_button")
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (isGeneratingProxy) "Generating ${ProPerformanceEngine.targetProxyHeight}p Proxies..." else "Build ${ProPerformanceEngine.targetProxyHeight}p Smooth Proxies Now",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // 3. Storage Breakdown
                    val summary = audit
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(EditorDarkBg)
                            .border(1.dp, EditorDarkBorder, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Disk & Memory Cache Audit", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
                        CacheMetricRow("Editing Proxies", ProPerformanceEngine.formatBytes(summary?.proxyBytes ?: 0L))
                        CacheMetricRow("Reversed / Temp Renders", ProPerformanceEngine.formatBytes((summary?.reverseCacheBytes ?: 0L) + (summary?.tempCacheBytes ?: 0L)))
                        CacheMetricRow("AI Studio Saved Assets", ProPerformanceEngine.formatBytes(summary?.aiAssetsBytes ?: 0L))
                        CacheMetricRow("Total Managed Storage", ProPerformanceEngine.formatBytes(summary?.totalBytes ?: 0L), highlight = true)
                    }
                }

                statusMessage?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.labelSmall, color = EmeraldChroma)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val freed = withContext(Dispatchers.IO) {
                                    ProPerformanceEngine.clearSafeTemporaryCache(context, includeProxies = false)
                                }
                                audit = withContext(Dispatchers.IO) { ProPerformanceEngine.auditStorage(context) }
                                statusMessage = "Cleared ${ProPerformanceEngine.formatBytes(freed)} temp cache (projects & AI assets kept safe)."
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(40.dp).testTag("clear_temp_cache_button")
                    ) {
                        Icon(Icons.Filled.CleaningServices, contentDescription = null, tint = AmberSpeed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear Temp", color = TextPrimary, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val freed = withContext(Dispatchers.IO) {
                                    ProPerformanceEngine.clearSafeTemporaryCache(context, includeProxies = true)
                                }
                                audit = withContext(Dispatchers.IO) { ProPerformanceEngine.auditStorage(context) }
                                statusMessage = "Freed ${ProPerformanceEngine.formatBytes(freed)} including proxies & thumbnail pool."
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(40.dp).testTag("clear_all_cache_button")
                    ) {
                        Text("Clear + Proxies", color = RoseTrim, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CacheMetricRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = if (highlight) TextPrimary else TextSecondary)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            color = if (highlight) CyanLaser else TextPrimary
        )
    }
}

@Composable
fun CoverEditorDialog(
    initialCoverTimeMs: Long,
    initialCoverTitle: String,
    totalDurationMs: Long,
    previewThumbnail: Bitmap?,
    onSeekPreviewFrame: (Long) -> Unit,
    onSaveCover: (Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    val safeMaxMs = totalDurationMs.coerceAtLeast(1_000L)
    var selectedTimeMs by remember(initialCoverTimeMs) { mutableFloatStateOf(initialCoverTimeMs.toFloat().coerceIn(0f, safeMaxMs.toFloat())) }
    var coverTitle by remember(initialCoverTitle) { mutableStateOf(initialCoverTitle) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(20.dp),
            color = EditorDarkSurface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, EditorDarkBorder, RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(20.dp))
                        Text("Video Cover Editor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Close cover editor", tint = TextSecondary)
                    }
                }

                // Cover Thumbnail Card Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black)
                        .border(1.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (previewThumbnail != null) {
                        val img = remember(previewThumbnail) { previewThumbnail.asImageBitmap() }
                        Image(
                            bitmap = img,
                            contentDescription = "Selected cover frame",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("Frame @ ${formatTimecode(selectedTimeMs.toLong())}", color = TextMuted)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))))
                    )
                    if (coverTitle.isNotBlank()) {
                        Text(
                            text = coverTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(14.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Select Cover Frame", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Text(formatTimecode(selectedTimeMs.toLong()), style = MaterialTheme.typography.labelMedium, color = CyanLaser, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = selectedTimeMs,
                        onValueChange = {
                            selectedTimeMs = it
                            onSeekPreviewFrame(it.toLong())
                        },
                        valueRange = 0f..safeMaxMs.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = CyanLaser, inactiveTrackColor = EditorDarkCard),
                        modifier = Modifier.testTag("cover_frame_slider")
                    )
                }

                OutlinedTextField(
                    value = coverTitle,
                    onValueChange = { coverTitle = it.take(48) },
                    label = { Text("Cover Headline (Optional)", color = TextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = EditorDarkCard,
                        unfocusedContainerColor = EditorDarkCard,
                        focusedBorderColor = CyanLaser,
                        unfocusedBorderColor = EditorDarkBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("cover_title_input")
                )

                Button(
                    onClick = {
                        onSaveCover(selectedTimeMs.toLong(), coverTitle.trim())
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp).testTag("save_cover_button")
                ) {
                    Text("Save Video Cover", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
