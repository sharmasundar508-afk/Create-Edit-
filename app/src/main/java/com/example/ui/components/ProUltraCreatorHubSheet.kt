package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.example.ai.AiVisualStudioTool
import com.example.ai.AutoCutReelPlan
import com.example.ai.CreatorGrowthAudit
import com.example.ai.ProOnlineAiEngines
import com.example.data.CloudSyncRepository
import com.example.data.SharedPresetRecord
import com.example.media.CompressionProfile
import com.example.media.VideoCompressorEngine
import com.example.model.BrandWatermarkConfig
import com.example.model.DetectedSpeechSegment
import com.example.model.QrPresetMatrixGenerator
import com.example.model.StudioProject
import com.example.model.VideoSilenceJumpCutAnalyzer
import com.example.model.WatermarkCorner
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EditorDarkBg
import com.example.ui.theme.EditorDarkBorder
import com.example.ui.theme.EditorDarkCard
import com.example.ui.theme.EditorDarkSurface
import com.example.ui.theme.EditorTextPrimary
import com.example.ui.theme.EditorTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.OnAccentInk
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioCard
import com.example.ui.theme.VioletEffect
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * All-in-One Online Pro Creator Suite Sheet bringing together every competitor flagship module:
 * 0: AI AutoCut (Beat-Synced Reel Maker)
 * 1: Jump-Cut (Auto Silence Removal & Text-Based Video Cut)
 * 2: AI Visuals (Magic Eraser, Photo Expand, Thumbnail/Poster Maker, Sticker Cutout, Portrait Style)
 * 3: AI Dubbing (Multi-Language Script Adaptation & Lip-Sync Voiceover)
 * 4: Compressor & Batch (Target-MB MP4 Compressor + Batch Apply)
 * 5: Brand & QR (Cloud Brand Kit Watermark + VN-Style QR Code Preset Share/Import)
 * 6: Creator Hub (Cloud Ideas Sticky Board + AI Viral Retention Audit + Direct Reels/Shorts Share)
 */
@UnstableApi
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProUltraCreatorHubSheet(
    project: StudioProject,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onGrabTimelineFrame: suspend () -> Bitmap?,
    onApplyAutoCutPlan: (AutoCutReelPlan) -> Unit,
    onApplySilenceJumpCut: (List<DetectedSpeechSegment>) -> Unit,
    onInsertBitmapToTimeline: (Bitmap, String) -> Unit,
    onApplyDubbedVoiceScript: (String, String) -> Unit,
    onBatchApplyCurrentStyleToAllClips: () -> Unit,
    onUpdateBrandWatermark: (BrandWatermarkConfig) -> Unit,
    onImportQrPreset: (SharedPresetRecord) -> Unit,
    onExportQrPayload: () -> String,
    onInsertCloudStockFile: (File, String, Boolean) -> Unit = { _, _, _ -> },
    onAttachSynthesizedSfx: (String, String) -> Unit = { _, _ -> },
    onApplyDubWithCloneAndSync: (
        String,
        String,
        com.example.audio.VoiceCloneProfile?,
        com.example.audio.LipCadenceSyncResult?
    ) -> Unit = { s, l, _, _ -> onApplyDubbedVoiceScript(s, l) }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cloudRepo = remember(context) { CloudSyncRepository(context) }

    val tabs = listOf(
        "AutoCut",
        "Jump-Cut",
        "AI Visuals",
        "AI Dub & Clone",
        "AI SFX",
        "Stock Store",
        "Compress",
        "Brand & QR",
        "Creator Hub"
    )
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, tabs.lastIndex)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = EditorDarkSurface,
        contentColor = EditorTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp)
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Online Pro Creator Suite",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = EditorTextPrimary
                    )
                    Text(
                        text = "AutoCut • Jump-Cut • Magic Eraser • Dubbing • Compress • QR & Hub",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = CyanLaser,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_pro_creator_suite_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Pro Creator Suite", tint = EditorTextSecondary)
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = EditorDarkBg,
                contentColor = CyanLaser,
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == idx) CyanLaser else EditorTextSecondary
                            )
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> AiAutoCutTab(
                        project = project,
                        onApplyPlan = { plan ->
                            onApplyAutoCutPlan(plan)
                            onDismiss()
                        }
                    )
                    1 -> SilenceJumpCutTab(
                        project = project,
                        onApplyJumpCut = { segments ->
                            onApplySilenceJumpCut(segments)
                            onDismiss()
                        }
                    )
                    2 -> AiVisualStudioTab(
                        onGrabTimelineFrame = onGrabTimelineFrame,
                        onInsertBitmapToTimeline = { bmp, title ->
                            onInsertBitmapToTimeline(bmp, title)
                            onDismiss()
                        }
                    )
                    3 -> AiDubbingTab(
                        project = project,
                        onApplyDub = { script, lang, profile, sync ->
                            onApplyDubWithCloneAndSync(script, lang, profile, sync)
                            onDismiss()
                        }
                    )
                    4 -> AiCustomSfxGeneratorTab(
                        onAttachSfx = { uriStr, title ->
                            onAttachSynthesizedSfx(uriStr, title)
                            onDismiss()
                        }
                    )
                    5 -> CloudStockStoreTab(
                        hasMainClips = project.clips.isNotEmpty(),
                        onInsertStockFile = { file, title, asOverlay ->
                            onInsertCloudStockFile(file, title, asOverlay)
                            onDismiss()
                        }
                    )
                    6 -> CompressorAndBatchTab(
                        project = project,
                        onBatchApply = onBatchApplyCurrentStyleToAllClips
                    )
                    7 -> BrandKitAndQrTab(
                        project = project,
                        cloudRepo = cloudRepo,
                        onUpdateBrandWatermark = onUpdateBrandWatermark,
                        onImportQrPreset = onImportQrPreset,
                        onExportQrPayload = onExportQrPayload
                    )
                    8 -> CreatorHubInsightsTab(
                        project = project,
                        cloudRepo = cloudRepo
                    )
                }
            }
        }
    }
}

@Composable
private fun AiAutoCutTab(
    project: StudioProject,
    onApplyPlan: (AutoCutReelPlan) -> Unit
) {
    val scope = rememberCoroutineScope()
    val vibes = listOf("Phonk Beat", "Cinematic Vlog", "Desi Reels Hype", "Travel Montage", "Clean Tech")
    var selectedVibe by remember { mutableStateOf(vibes.first()) }
    var bpm by remember { mutableFloatStateOf(124f) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var plan by remember { mutableStateOf<AutoCutReelPlan?>(null) }

    Text(
        "One-Tap AI AutoCut Beat-Sync Reel Maker",
        fontWeight = FontWeight.Bold,
        color = EditorTextPrimary,
        fontSize = 14.sp
    )
    Text(
        "Gemini analyzes your ${project.clips.size} timeline clips and auto-builds rhythmic beat cuts, transitions, color grade & punchy captions.",
        color = EditorTextSecondary,
        fontSize = 12.sp
    )

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        vibes.forEach { vibe ->
            FilterChip(
                selected = selectedVibe == vibe,
                onClick = { selectedVibe = vibe },
                label = { Text(vibe, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CyanLaser.copy(alpha = 0.2f),
                    selectedLabelColor = CyanLaser
                )
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Target Beat Tempo", color = EditorTextSecondary, fontSize = 12.sp)
        Text("${bpm.roundToInt()} BPM", color = CyanLaser, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
    Slider(
        value = bpm,
        onValueChange = { bpm = it },
        valueRange = 80f..165f,
        colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = CyanLaser, inactiveTrackColor = StudioCard)
    )

    Button(
        onClick = {
            if (project.clips.isEmpty()) {
                errorMsg = "Add at least 1 video or photo clip to your timeline first."
                return@Button
            }
            errorMsg = null
            isLoading = true
            scope.launch {
                val res = ProOnlineAiEngines.generateAutoCutReelPlan(
                    vibe = selectedVibe,
                    clipNames = project.clips.map { it.displayName },
                    targetBpm = bpm.roundToInt()
                )
                isLoading = false
                res.onSuccess { plan = it }
                    .onFailure { errorMsg = it.localizedMessage ?: "AutoCut generation failed." }
            }
        },
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
        modifier = Modifier.fillMaxWidth().testTag("ai_autocut_generate_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = OnAccentInk)
            Spacer(Modifier.width(8.dp))
            Text("Building Beat-Synced Plan...", fontWeight = FontWeight.Bold)
        } else {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Generate AI AutoCut Plan", fontWeight = FontWeight.Bold)
        }
    }

    errorMsg?.let { Text(it, color = RoseTrim, fontSize = 12.sp) }

    plan?.let { p ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(EditorDarkCard)
                .border(0.8.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(p.suggestedTitle, color = CyanLaser, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            Text("Look: ${p.filterPresetId} • Transition: ${p.transitionPresetId} • ${p.slots.size} Beat Cuts", color = EditorTextSecondary, fontSize = 11.sp)
            p.slots.take(5).forEachIndexed { i, slot ->
                Text(
                    "Cut ${i + 1}: ${(slot.trimDurationMs / 1000f)}s @ ${slot.speed}x — \"${slot.captionText}\"",
                    color = EditorTextPrimary,
                    fontSize = 11.5.sp
                )
            }
            Button(
                onClick = { onApplyPlan(p) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldChroma, contentColor = OnAccentInk),
                modifier = Modifier.fillMaxWidth().testTag("ai_autocut_apply_button")
            ) {
                Text("Apply AutoCut to Timeline", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SilenceJumpCutTab(
    project: StudioProject,
    onApplyJumpCut: (List<DetectedSpeechSegment>) -> Unit
) {
    val selectedClip = project.clips.firstOrNull { it.id == project.selectedClipId } ?: project.clips.firstOrNull()
    var threshold by remember { mutableFloatStateOf(0.10f) }
    var minPauseMs by remember { mutableFloatStateOf(450f) }

    val segments = remember(selectedClip, threshold, minPauseMs) {
        if (selectedClip == null) emptyList()
        else {
            val peaks = if (selectedClip.waveformPeaks.isNotEmpty()) {
                selectedClip.waveformPeaks
            } else {
                // Fallback uniform energy if waveform not extracted yet
                List(40) { idx -> if (idx % 9 == 4 || idx % 9 == 5) 0.03f else 0.45f }
            }
            VideoSilenceJumpCutAnalyzer.detectSegments(
                peaks = peaks,
                durationMs = selectedClip.rawSelectedDurationMs,
                silenceThreshold = threshold,
                minSilenceMs = minPauseMs.toLong()
            )
        }
    }
    val silentCount = segments.count { it.isSilence }
    val savedMs = segments.filter { it.isSilence }.sumOf { it.endMs - it.startMs }

    Text(
        "Auto Silence Jump-Cut & Speech Cutter",
        fontWeight = FontWeight.Bold,
        color = EditorTextPrimary,
        fontSize = 14.sp
    )
    Text(
        "Automatically detects awkward pauses & silent gaps in your active video clip and cuts them out cleanly for snappy talking-head videos.",
        color = EditorTextSecondary,
        fontSize = 12.sp
    )

    if (selectedClip == null) {
        Text("Import a video clip onto the timeline to scan for silent gaps.", color = RoseTrim, fontSize = 12.sp)
        return
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Silence Sensitivity", color = EditorTextSecondary, fontSize = 12.sp)
        Text("${(threshold * 100).roundToInt()}%", color = CyanLaser, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
    Slider(
        value = threshold,
        onValueChange = { threshold = it },
        valueRange = 0.03f..0.35f,
        colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = CyanLaser, inactiveTrackColor = StudioCard)
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Minimum Pause Length", color = EditorTextSecondary, fontSize = 12.sp)
        Text("${minPauseMs.roundToInt()} ms", color = CyanLaser, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
    Slider(
        value = minPauseMs,
        onValueChange = { minPauseMs = it },
        valueRange = 200f..1500f,
        colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = CyanLaser, inactiveTrackColor = StudioCard)
    )

    // Visual segment timeline bar
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(EditorDarkBg)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        segments.forEach { seg ->
            val weight = ((seg.endMs - seg.startMs).coerceAtLeast(100L)).toFloat()
            Box(
                modifier = Modifier
                    .weight(weight)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (seg.isSilence) RoseTrim.copy(alpha = 0.7f) else EmeraldChroma.copy(alpha = 0.8f))
            )
        }
    }

    Text(
        "Found $silentCount silent gap(s) • Cuts ${"%.1f".format(savedMs / 1000f)}s of dead air (Green = Keep, Red = Auto-Cut)",
        color = EditorTextPrimary,
        fontSize = 11.5.sp
    )

    Button(
        onClick = { onApplyJumpCut(segments) },
        enabled = segments.any { !it.isSilence } && silentCount > 0,
        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
        modifier = Modifier.fillMaxWidth().testTag("apply_silence_jump_cut_button")
    ) {
        Icon(Icons.Filled.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Auto-Cut All $silentCount Silent Gaps", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AiVisualStudioTab(
    onGrabTimelineFrame: suspend () -> Bitmap?,
    onInsertBitmapToTimeline: (Bitmap, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTool by remember { mutableStateOf(AiVisualStudioTool.MAGIC_ERASER) }
    var promptText by remember { mutableStateOf("") }
    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var resultBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    android.graphics.BitmapFactory.decodeStream(stream)
                }
            }.onSuccess { bmp ->
                sourceBitmap = bmp
                resultBitmap = null
            }
        }
    }

    Text(
        "AI Magic Eraser, Photo Expand, Thumbnails & Sticker Cutout",
        fontWeight = FontWeight.Bold,
        color = EditorTextPrimary,
        fontSize = 14.sp
    )

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AiVisualStudioTool.entries.forEach { tool ->
            FilterChip(
                selected = selectedTool == tool,
                onClick = { selectedTool = tool },
                label = { Text(tool.label, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VioletEffect.copy(alpha = 0.24f),
                    selectedLabelColor = Color(0xFFD8B4FE)
                )
            )
        }
    }

    Text(selectedTool.subtitle, color = EditorTextSecondary, fontSize = 11.5.sp)

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = {
                pickImageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier.weight(1f)
        ) {
            Text("Pick Photo", fontSize = 11.5.sp, color = CyanLaser)
        }
        OutlinedButton(
            onClick = {
                scope.launch {
                    val frame = onGrabTimelineFrame()
                    if (frame != null) {
                        sourceBitmap = frame
                        resultBitmap = null
                        errorMsg = null
                    } else {
                        errorMsg = "No timeline frame available yet. Pick a photo or add a clip."
                    }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            Text("Use Video Frame", fontSize = 11.5.sp, color = EditorTextPrimary)
        }
    }

    OutlinedTextField(
        value = promptText,
        onValueChange = { promptText = it },
        label = {
            Text(
                when (selectedTool) {
                    AiVisualStudioTool.MAGIC_ERASER -> "What to erase? (e.g. microphone, person on left)"
                    AiVisualStudioTool.PHOTO_EXPAND -> "Describe expanded background"
                    AiVisualStudioTool.THUMBNAIL_MAKER -> "Thumbnail / Poster topic & mood"
                    AiVisualStudioTool.STICKER_CUTOUT -> "Subject to turn into a sticker"
                    AiVisualStudioTool.AI_FACE_STYLE -> "Portrait style (e.g. cyberpunk neon, studio glam)"
                },
                fontSize = 12.sp
            )
        },
        singleLine = false,
        maxLines = 3,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyanLaser,
            unfocusedBorderColor = EditorDarkBorder,
            focusedTextColor = EditorTextPrimary,
            unfocusedTextColor = EditorTextPrimary
        ),
        modifier = Modifier.fillMaxWidth()
    )

    Button(
        onClick = {
            errorMsg = null
            isLoading = true
            scope.launch {
                val res = ProOnlineAiEngines.runAiVisualStudio(
                    tool = selectedTool,
                    sourceBitmap = sourceBitmap,
                    instruction = promptText
                )
                isLoading = false
                res.onSuccess { resultBitmap = it }
                    .onFailure { errorMsg = it.localizedMessage ?: "AI visual processing failed." }
            }
        },
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
        modifier = Modifier.fillMaxWidth().testTag("run_ai_visual_studio_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = OnAccentInk)
            Spacer(Modifier.width(8.dp))
            Text("Cloud Gemini AI Rendering (30-60s)...", fontWeight = FontWeight.Bold)
        } else {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Run ${selectedTool.label}", fontWeight = FontWeight.Bold)
        }
    }

    errorMsg?.let { Text(it, color = RoseTrim, fontSize = 12.sp) }

    val displayBmp = resultBitmap ?: sourceBitmap
    displayBmp?.let { bmp ->
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "AI Visual preview",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(EditorDarkBg)
                .border(1.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
        )
        if (resultBitmap != null) {
            Button(
                onClick = { onInsertBitmapToTimeline(bmp, selectedTool.label) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldChroma, contentColor = OnAccentInk),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Insert AI Result to Timeline", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AiDubbingTab(
    project: StudioProject,
    onApplyDub: (
        String,
        String,
        com.example.audio.VoiceCloneProfile?,
        com.example.audio.LipCadenceSyncResult?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languages = listOf("Hinglish", "Hindi", "English", "Spanish", "Arabic", "French", "Japanese")
    val tones = listOf("Energetic Creator", "Cinematic Narrator", "Friendly Vlog", "Studio Host")
    var sourceScript by remember {
        mutableStateOf(
            project.textOverlays.joinToString(" ") { it.text }.ifBlank { "" }
        )
    }
    var targetLang by remember { mutableStateOf("Hinglish") }
    var tone by remember { mutableStateOf(tones.first()) }
    var dubbedText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var clonedProfile by remember { mutableStateOf<com.example.audio.VoiceCloneProfile?>(null) }
    var isCloning by remember { mutableStateOf(false) }
    var lipSyncResult by remember { mutableStateOf<com.example.audio.LipCadenceSyncResult?>(null) }

    Text(
        "AI Multi-Language Auto-Dubbing, Voice Clone & Lip Cadence Sync",
        fontWeight = FontWeight.Bold,
        color = EditorTextPrimary,
        fontSize = 14.sp
    )
    Text(
        "Analyze your voice timbre to clone pitch/formants, sync speech cadence to video peaks, and dub in 7 languages.",
        color = EditorTextSecondary,
        fontSize = 12.sp
    )

    // Voice Clone & Lip Cadence Card
    val selectedClip = project.clips.firstOrNull { it.id == project.selectedClipId } ?: project.clips.firstOrNull()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(EditorDarkCard)
            .border(0.7.dp, VioletEffect.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("AI Voice Timbre Clone & Lip Cadence Sync", color = Color(0xFFD8B4FE), fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    val clip = selectedClip
                    if (clip == null || clip.isImage) {
                        errorMsg = "Select a video clip with dialogue audio first to clone voice timbre."
                        return@OutlinedButton
                    }
                    isCloning = true
                    errorMsg = null
                    scope.launch {
                        val wavFile = com.example.media.AudioExtractorEngine.extractAudioToWav(
                            context = context,
                            sourceUri = Uri.parse(clip.uriString),
                            clipTitle = "clone_sample",
                            maxDurationMs = 8_000L
                        )
                        val profile = wavFile?.let {
                            com.example.audio.VoiceCloneAnalyzer.analyzeWavFile(it, "${clip.displayName.take(12)} Clone")
                        }
                        isCloning = false
                        if (profile != null) {
                            clonedProfile = profile
                        } else {
                            errorMsg = "No vocal waveform found in selected clip to clone."
                        }
                    }
                },
                enabled = !isCloning,
                modifier = Modifier.weight(1f).testTag("voice_clone_analyze_button")
            ) {
                Text(if (isCloning) "Profiling..." else "Clone Clip Voice", fontSize = 11.sp, color = CyanLaser)
            }
            OutlinedButton(
                onClick = {
                    val clip = selectedClip
                    if (clip == null) {
                        errorMsg = "Select a timeline clip for lip cadence sync."
                        return@OutlinedButton
                    }
                    val fakeVoicePeaks = dubbedText.ifBlank { sourceScript }.split(" ").mapIndexed { idx, w ->
                        if (idx % 3 == 0) 0.12f else (0.35f + (w.length.coerceAtMost(8) / 14f))
                    }
                    lipSyncResult = com.example.audio.AiLipCadenceSync.computeCadenceSyncSuggestion(
                        voiceoverPeaks = fakeVoicePeaks.ifEmpty { listOf(0.4f, 0.7f, 0.2f, 0.6f) },
                        targetClipPeaks = clip.waveformPeaks.ifEmpty { listOf(0.1f, 0.55f, 0.65f, 0.2f) },
                        clipDurationMs = clip.editedDurationMs
                    )
                },
                modifier = Modifier.weight(1f).testTag("lip_cadence_sync_button")
            ) {
                Text("Sync Lip Cadence", fontSize = 11.sp, color = EmeraldChroma)
            }
        }
        clonedProfile?.let { p ->
            Text(
                "Cloned: ${p.name} • F0=${p.fundamentalHz.roundToInt()}Hz • Pitch=${"%.2f".format(p.pitchFactor)}x • Formant=${"%.2f".format(p.formantBias)}",
                color = CyanLaser,
                fontSize = 11.sp
            )
        }
        lipSyncResult?.let { ls ->
            Text(
                "Lip Cadence Sync: Offset +${ls.startOffsetMs}ms • Tempo ${"%.2f".format(ls.tempoMultiplier)}x (${ls.matchScorePercent}% speech match)",
                color = EmeraldChroma,
                fontSize = 11.sp
            )
        }
    }

    OutlinedTextField(
        value = sourceScript,
        onValueChange = { sourceScript = it },
        label = { Text("Original Script or Captions", fontSize = 12.sp) },
        maxLines = 4,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyanLaser,
            unfocusedBorderColor = EditorDarkBorder,
            focusedTextColor = EditorTextPrimary,
            unfocusedTextColor = EditorTextPrimary
        ),
        modifier = Modifier.fillMaxWidth()
    )

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        languages.forEach { lang ->
            FilterChip(
                selected = targetLang == lang,
                onClick = { targetLang = lang },
                label = { Text(lang, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CyanLaser.copy(alpha = 0.2f),
                    selectedLabelColor = CyanLaser
                )
            )
        }
    }

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tones.forEach { t ->
            FilterChip(
                selected = tone == t,
                onClick = { tone = t },
                label = { Text(t, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VioletEffect.copy(alpha = 0.2f),
                    selectedLabelColor = Color(0xFFD8B4FE)
                )
            )
        }
    }

    Button(
        onClick = {
            if (sourceScript.isBlank()) {
                errorMsg = "Enter a script or add captions first."
                return@Button
            }
            errorMsg = null
            isLoading = true
            scope.launch {
                val res = ProOnlineAiEngines.generateAiDubbingScript(sourceScript, targetLang, tone)
                isLoading = false
                res.onSuccess { dubbedText = it }
                    .onFailure { errorMsg = it.localizedMessage ?: "Dubbing failed." }
            }
        },
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isLoading) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = OnAccentInk)
            Spacer(Modifier.width(8.dp))
            Text("Translating & Matching Timing...", fontWeight = FontWeight.Bold)
        } else {
            Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Translate for $targetLang Dubbing", fontWeight = FontWeight.Bold)
        }
    }

    errorMsg?.let { Text(it, color = RoseTrim, fontSize = 12.sp) }

    if (dubbedText.isNotBlank()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(EditorDarkCard)
                .border(0.8.dp, CyanLaser.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Lip-Sync Ready $targetLang Script:", color = CyanLaser, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(dubbedText, color = EditorTextPrimary, fontSize = 13.sp)
            Button(
                onClick = { onApplyDub(dubbedText, targetLang, clonedProfile, lipSyncResult) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldChroma, contentColor = OnAccentInk),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Synthesize Cloned/Dubbed Voice & Add", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AiCustomSfxGeneratorTab(
    onAttachSfx: (String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("heavy cyberpunk laser bass drop") }
    var params by remember {
        mutableStateOf(com.example.media.SoundEffectsCatalog.AiSfxParameters())
    }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var generatedWavUri by remember { mutableStateOf<String?>(null) }
    var sfxPlayer by remember { mutableStateOf<android.media.MediaPlayer?>(null) }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            runCatching { sfxPlayer?.stop(); sfxPlayer?.release() }
            sfxPlayer = null
        }
    }

    Text(
        "AI Custom Sound Effect Generator",
        fontWeight = FontWeight.Bold,
        color = EditorTextPrimary,
        fontSize = 14.sp
    )
    Text(
        "Describe any sound effect and Gemini AI configures a custom 44.1kHz stereo DSP synthesizer — or tweak oscillators directly!",
        color = EditorTextSecondary,
        fontSize = 12.sp
    )

    OutlinedTextField(
        value = prompt,
        onValueChange = { prompt = it },
        label = { Text("Describe sound effect (e.g. cyber whoosh impact)", fontSize = 12.sp) },
        maxLines = 2,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyanLaser,
            unfocusedBorderColor = EditorDarkBorder,
            focusedTextColor = EditorTextPrimary,
            unfocusedTextColor = EditorTextPrimary
        ),
        modifier = Modifier.fillMaxWidth().testTag("ai_sfx_prompt_input")
    )

    Button(
        onClick = {
            isGenerating = true
            errorMsg = null
            scope.launch {
                val res = ProOnlineAiEngines.generateAiSfxParameters(prompt)
                isGenerating = false
                res.onSuccess { p ->
                    params = p
                    val wavRes = com.example.media.SoundEffectsCatalog.synthesizeCustomParametricWav(context, p.title, p)
                    wavRes.onSuccess { generatedWavUri = it }
                        .onFailure { errorMsg = it.localizedMessage }
                }.onFailure { err ->
                    errorMsg = err.localizedMessage ?: "AI SFX generation failed."
                }
            }
        },
        enabled = !isGenerating && prompt.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
        modifier = Modifier.fillMaxWidth().testTag("ai_sfx_generate_button")
    ) {
        if (isGenerating) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = OnAccentInk)
            Spacer(Modifier.width(8.dp))
            Text("Designing AI DSP Sound...", fontWeight = FontWeight.Bold)
        } else {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Generate AI Custom SFX", fontWeight = FontWeight.Bold)
        }
    }

    errorMsg?.let { Text(it, color = RoseTrim, fontSize = 12.sp) }

    // Manual DSP Fine-Tuning & Offline Synthesis
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(EditorDarkCard)
            .border(0.7.dp, EditorDarkBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("Synthesizer Controls (${params.title})", color = CyanLaser, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            com.example.media.SoundEffectsCatalog.CustomSfxWaveform.entries.forEach { wf ->
                FilterChip(
                    selected = params.waveform == wf,
                    onClick = { params = params.copy(waveform = wf) },
                    label = { Text(wf.label, fontSize = 10.5.sp) }
                )
            }
        }
        Text("Base Pitch: ${params.baseFreqHz.roundToInt()} Hz → End: ${params.endFreqHz.roundToInt()} Hz", color = EditorTextSecondary, fontSize = 11.sp)
        Slider(
            value = params.baseFreqHz,
            onValueChange = { params = params.copy(baseFreqHz = it) },
            valueRange = 40f..2200f,
            colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = CyanLaser)
        )
        Text("Noise Texture: ${(params.noiseMix * 100).roundToInt()}% • Duration: ${params.durationMs}ms", color = EditorTextSecondary, fontSize = 11.sp)
        Slider(
            value = params.noiseMix,
            onValueChange = { params = params.copy(noiseMix = it) },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = VioletEffect, activeTrackColor = VioletEffect)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    val res = com.example.media.SoundEffectsCatalog.synthesizeCustomParametricWav(context, params.title, params)
                    res.onSuccess { uriStr ->
                        generatedWavUri = uriStr
                        runCatching { sfxPlayer?.stop(); sfxPlayer?.release() }
                        sfxPlayer = null
                        runCatching {
                            val mp = android.media.MediaPlayer().apply {
                                setDataSource(context, Uri.parse(uriStr))
                                prepare()
                                setOnCompletionListener { player ->
                                    runCatching { player.release() }
                                    if (sfxPlayer === player) sfxPlayer = null
                                }
                                setOnErrorListener { player, _, _ ->
                                    runCatching { player.release() }
                                    if (sfxPlayer === player) sfxPlayer = null
                                    true
                                }
                                start()
                            }
                            sfxPlayer = mp
                        }
                    }.onFailure { errorMsg = it.localizedMessage }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Synthesize & Preview", fontSize = 11.5.sp, color = CyanLaser) }

            Button(
                onClick = {
                    val uriStr = generatedWavUri
                        ?: com.example.media.SoundEffectsCatalog.synthesizeCustomParametricWav(context, params.title, params).getOrNull()
                    if (uriStr != null) {
                        onAttachSfx(uriStr, params.title)
                    } else {
                        errorMsg = "Could not write synthesized WAV file."
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldChroma, contentColor = OnAccentInk),
                modifier = Modifier.weight(1f).testTag("ai_sfx_attach_button")
            ) { Text("Add to Timeline", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun CloudStockStoreTab(
    hasMainClips: Boolean,
    onInsertStockFile: (File, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("Neon Cyberpunk") }
    var assets by remember { mutableStateOf<List<com.example.data.CloudStockAsset>>(emptyList()) }
    var thumbMap by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    var isSearching by remember { mutableStateOf(false) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun runSearch(q: String) {
        isSearching = true
        errorMsg = null
        scope.launch {
            val res = com.example.data.CloudAssetStore.searchStockAssets(q)
            isSearching = false
            res.onSuccess { list ->
                assets = list
                list.take(8).forEach { item ->
                    scope.launch {
                        com.example.data.CloudAssetStore.downloadThumbnailBitmap(item.thumbnailUrl)?.let { bmp ->
                            thumbMap = thumbMap + (item.id to bmp)
                        }
                    }
                }
            }.onFailure { err ->
                errorMsg = err.localizedMessage ?: "Failed to load online stock assets."
            }
        }
    }

    Text(
        "Online Royalty-Free Stock Media Store (100% Free)",
        fontWeight = FontWeight.Bold,
        color = EditorTextPrimary,
        fontSize = 14.sp
    )
    Text(
        "Search CC0 / Creative Commons photos & backgrounds from Openverse & Wikimedia Commons and download straight to your timeline.",
        color = EditorTextSecondary,
        fontSize = 12.sp
    )

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        com.example.data.CloudAssetStore.quickQueries.forEach { chipQ ->
            FilterChip(
                selected = query.equals(chipQ, ignoreCase = true),
                onClick = {
                    query = chipQ
                    runSearch(chipQ)
                },
                label = { Text(chipQ, fontSize = 11.sp) }
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search stock media...", fontSize = 12.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyanLaser,
                unfocusedBorderColor = EditorDarkBorder,
                focusedTextColor = EditorTextPrimary,
                unfocusedTextColor = EditorTextPrimary
            ),
            modifier = Modifier.weight(1f).testTag("stock_store_search_input")
        )
        Button(
            onClick = { runSearch(query) },
            enabled = !isSearching,
            colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
            modifier = Modifier.height(50.dp).testTag("stock_store_search_button")
        ) {
            Text(if (isSearching) "..." else "Search", fontWeight = FontWeight.Bold)
        }
    }

    errorMsg?.let { Text(it, color = RoseTrim, fontSize = 12.sp) }

    assets.forEach { asset ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(EditorDarkCard)
                .border(0.7.dp, EditorDarkBorder, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val bmp = thumbMap[asset.id]
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = asset.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(8.dp))
                )
            }
            Text(asset.title, color = EditorTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${asset.creator} • ${asset.license}", color = EditorTextSecondary, fontSize = 10.5.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        downloadingId = asset.id
                        errorMsg = null
                        scope.launch {
                            val res = com.example.data.CloudAssetStore.downloadAssetToLocalFile(context, asset.fullUrl, asset.title)
                            downloadingId = null
                            res.onSuccess { file -> onInsertStockFile(file, asset.title, false) }
                                .onFailure { err -> errorMsg = err.localizedMessage }
                        }
                    },
                    enabled = downloadingId == null,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
                    modifier = Modifier.weight(1f).height(36.dp)
                ) {
                    Text(if (downloadingId == asset.id) "Downloading..." else "+ Add Clip", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                if (hasMainClips) {
                    OutlinedButton(
                        onClick = {
                            downloadingId = asset.id
                            errorMsg = null
                            scope.launch {
                                val res = com.example.data.CloudAssetStore.downloadAssetToLocalFile(context, asset.fullUrl, asset.title)
                                downloadingId = null
                                res.onSuccess { file -> onInsertStockFile(file, asset.title, true) }
                                    .onFailure { err -> errorMsg = err.localizedMessage }
                            }
                        },
                        enabled = downloadingId == null,
                        modifier = Modifier.weight(1f).height(36.dp)
                    ) { Text("+ PiP Overlay", fontSize = 11.5.sp, color = CyanLaser) }
                }
            }
        }
    }
}

@UnstableApi
@Composable
private fun CompressorAndBatchTab(
    project: StudioProject,
    onBatchApply: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedProfile by remember { mutableStateOf(CompressionProfile.SOCIAL_BALANCED) }
    var pickedVideoUri by remember { mutableStateOf<Uri?>(project.clips.firstOrNull { !it.isImage }?.let { Uri.parse(it.uriString) }) }
    var isCompressing by remember { mutableStateOf(false) }
    var progressPct by remember { mutableIntStateOf(0) }
    var resultSummary by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedVideoUri = uri
            resultSummary = null
            errorMsg = null
        }
    }

    Text(
        "Smart Video Compressor (YouCut / InShot Style)",
        fontWeight = FontWeight.Bold,
        color = EditorTextPrimary,
        fontSize = 14.sp
    )
    Text(
        "Shrink large videos into WhatsApp or Social-ready MP4 files with hardware H.264 encoding, saved straight to Movies/CreateEdit.",
        color = EditorTextSecondary,
        fontSize = 12.sp
    )

    OutlinedButton(
        onClick = {
            pickVideoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            if (pickedVideoUri != null) "Change Video (Selected ✓)" else "Select Video to Compress",
            color = CyanLaser
        )
    }

    CompressionProfile.entries.forEach { profile ->
        val selected = selectedProfile == profile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) CyanLaser.copy(alpha = 0.14f) else EditorDarkCard)
                .border(0.8.dp, if (selected) CyanLaser else EditorDarkBorder, RoundedCornerShape(12.dp))
                .clickable { selectedProfile = profile }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(profile.label, color = EditorTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(profile.subtitle, color = EditorTextSecondary, fontSize = 11.sp)
            }
            if (selected) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(18.dp))
            }
        }
    }

    if (isCompressing) {
        LinearProgressIndicator(
            progress = { progressPct / 100f },
            color = CyanLaser,
            trackColor = StudioCard,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
        )
        Text("Compressing hardware MP4... $progressPct%", color = CyanLaser, fontSize = 12.sp)
    }

    Button(
        onClick = {
            val uri = pickedVideoUri
            if (uri == null) {
                errorMsg = "Please select a video first."
                return@Button
            }
            errorMsg = null
            resultSummary = null
            isCompressing = true
            progressPct = 0
            scope.launch {
                val res = VideoCompressorEngine.compressSingleVideo(
                    context = context,
                    inputUri = uri,
                    profile = selectedProfile,
                    onProgress = { pct -> progressPct = pct }
                )
                isCompressing = false
                res.onSuccess { out ->
                    val mb = out.compressedBytes / (1024f * 1024f)
                    resultSummary = "Saved ${out.outputFileName} (${"%.2f".format(mb)} MB) to Movies/CreateEdit!"
                }.onFailure { err ->
                    errorMsg = err.localizedMessage ?: "Video compression failed."
                }
            }
        },
        enabled = !isCompressing,
        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
        modifier = Modifier.fillMaxWidth().testTag("start_video_compress_button")
    ) {
        Icon(Icons.Filled.Compress, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Compress & Save to Gallery", fontWeight = FontWeight.Bold)
    }

    resultSummary?.let { Text(it, color = EmeraldChroma, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
    errorMsg?.let { Text(it, color = RoseTrim, fontSize = 12.sp) }

    Spacer(Modifier.height(6.dp))

    // Batch Editor Section
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(EditorDarkCard)
            .border(0.7.dp, EditorDarkBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Batch Edit All ${project.clips.size} Timeline Clips", fontWeight = FontWeight.Bold, color = EditorTextPrimary, fontSize = 13.5.sp)
        Text(
            "Copy your selected clip's Filter, Color Grade, Face Beauty, Particles & Enhance settings to every clip in 1 click.",
            color = EditorTextSecondary,
            fontSize = 11.5.sp
        )
        OutlinedButton(
            onClick = onBatchApply,
            enabled = project.clips.size >= 2,
            modifier = Modifier.fillMaxWidth().testTag("batch_apply_all_clips_button")
        ) {
            Text("Batch Apply Style to All Clips", color = CyanLaser, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BrandKitAndQrTab(
    project: StudioProject,
    cloudRepo: CloudSyncRepository,
    onUpdateBrandWatermark: (BrandWatermarkConfig) -> Unit,
    onImportQrPreset: (SharedPresetRecord) -> Unit,
    onExportQrPayload: () -> String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { com.google.firebase.auth.FirebaseAuth.getInstance() }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    androidx.compose.runtime.DisposableEffect(auth) {
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { currentUser = it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    val isSignedIn = currentUser != null
    val sharedPresets by remember(cloudRepo, currentUser?.uid) {
        if (isSignedIn) cloudRepo.observeSharedPresets() else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val wm = project.brandWatermark
    var brandName by remember(wm.brandName) { mutableStateOf(wm.brandName) }
    var handleText by remember(wm.handleText) { mutableStateOf(wm.handleText) }
    var logoUriString by remember(wm.logoUriString) { mutableStateOf(wm.logoUriString) }
    var logoScale by remember(wm.logoScale) { mutableFloatStateOf(wm.logoScale) }
    var enabled by remember(wm.enabled) { mutableStateOf(wm.enabled) }
    var corner by remember(wm.corner) { mutableStateOf(wm.corner) }
    var opacity by remember(wm.opacity) { mutableFloatStateOf(wm.opacity) }
    var brandStatus by remember { mutableStateOf<String?>(null) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val savedUri = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val dir = java.io.File(context.filesDir, "brand_logos").apply { mkdirs() }
                    val outFile = java.io.File(dir, "logo_${System.currentTimeMillis()}.png")
                    context.contentResolver.openInputStream(pickedUri)?.use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (outFile.exists() && outFile.length() > 0L) Uri.fromFile(outFile).toString() else null
                }.getOrNull()
            }
            if (savedUri != null) {
                logoUriString = savedUri
                enabled = true
                onUpdateBrandWatermark(
                    wm.copy(
                        enabled = true,
                        brandName = brandName.ifBlank { "My Channel" },
                        handleText = handleText,
                        logoUriString = savedUri,
                        logoScale = logoScale,
                        corner = corner,
                        opacity = opacity
                    )
                )
                brandStatus = "Custom PNG logo added to Brand Kit ✓"
            } else {
                brandStatus = "Could not import selected logo image."
            }
        }
    }

    var qrPresetTitle by remember { mutableStateOf("${project.title} Look") }
    var publishedQrCode by remember { mutableStateOf<String?>(null) }
    var importCodeInput by remember { mutableStateOf("") }
    var qrStatus by remember { mutableStateOf<String?>(null) }
    var isScanningQr by remember { mutableStateOf(false) }

    fun handleScannedOrEnteredQr(rawValue: String) {
        val trimmed = rawValue.trim()
        if (trimmed.isBlank()) {
            qrStatus = "Empty QR code."
            return
        }
        importCodeInput = trimmed
        if (trimmed.startsWith("{")) {
            onImportQrPreset(
                SharedPresetRecord(
                    id = "qr_direct_${System.currentTimeMillis()}",
                    title = "Scanned QR Look",
                    presetType = "COLOR_LUT",
                    presetPayload = trimmed
                )
            )
            qrStatus = "Scanned & applied QR preset ✓"
            return
        }
        if (!isSignedIn) {
            qrStatus = "Scanned code $trimmed — sign in with Google above to download Cloud QR preset."
            return
        }
        scope.launch {
            val res = cloudRepo.fetchQrPresetByCode(trimmed)
            res.onSuccess { rec ->
                if (rec != null) {
                    onImportQrPreset(rec)
                    qrStatus = "Applied preset '${rec.title}' ✓"
                } else {
                    qrStatus = "No preset found for $trimmed."
                }
            }.onFailure { err ->
                qrStatus = err.localizedMessage ?: "Import failed."
            }
        }
    }

    val qrCameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap == null) {
            qrStatus = "QR camera capture cancelled."
            return@rememberLauncherForActivityResult
        }
        isScanningQr = true
        val img = com.google.mlkit.vision.common.InputImage.fromBitmap(bitmap, 0)
        decodeQrFromInputImage(
            image = img,
            onDecoded = { decoded ->
                isScanningQr = false
                handleScannedOrEnteredQr(decoded)
            },
            onError = { msg ->
                isScanningQr = false
                qrStatus = msg
            }
        )
    }

    val qrCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            qrCameraPreviewLauncher.launch(null)
        } else {
            qrStatus = "Camera permission is required to scan a QR code."
        }
    }

    val qrGalleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isScanningQr = true
        runCatching {
            com.google.mlkit.vision.common.InputImage.fromFilePath(context, uri)
        }.onSuccess { img ->
            decodeQrFromInputImage(
                image = img,
                onDecoded = { decoded ->
                    isScanningQr = false
                    handleScannedOrEnteredQr(decoded)
                },
                onError = { msg ->
                    isScanningQr = false
                    qrStatus = msg
                }
            )
        }.onFailure { err ->
            isScanningQr = false
            qrStatus = err.localizedMessage ?: "Could not read selected QR image."
        }
    }

    Text(
        "Brand Kit & Optional Creator Watermark",
        fontWeight = FontWeight.Bold,
        color = EditorTextPrimary,
        fontSize = 14.sp
    )
    Text(
        "100% watermark-free exports by default. Enable below only if you want your own PNG logo or @handle badge.",
        color = EditorTextSecondary,
        fontSize = 11.5.sp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Show Your Own Logo / @Handle", color = EditorTextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        Switch(
            checked = enabled,
            onCheckedChange = { checked ->
                enabled = checked
                onUpdateBrandWatermark(
                    wm.copy(
                        enabled = checked,
                        brandName = brandName,
                        handleText = handleText,
                        logoUriString = logoUriString,
                        logoScale = logoScale,
                        corner = corner,
                        opacity = opacity
                    )
                )
            },
            colors = SwitchDefaults.colors(checkedThumbColor = CyanLaser)
        )
    }

    OutlinedTextField(
        value = brandName,
        onValueChange = { brandName = it },
        label = { Text("Channel / Brand Name", fontSize = 12.sp) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanLaser, unfocusedBorderColor = EditorDarkBorder, focusedTextColor = EditorTextPrimary, unfocusedTextColor = EditorTextPrimary),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = handleText,
        onValueChange = { handleText = it },
        label = { Text("Creator Handle (e.g. @yourhandle — optional)", fontSize = 12.sp) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanLaser, unfocusedBorderColor = EditorDarkBorder, focusedTextColor = EditorTextPrimary, unfocusedTextColor = EditorTextPrimary),
        modifier = Modifier.fillMaxWidth()
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = {
                logoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = Modifier.weight(1f).testTag("brand_pick_logo_button")
        ) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (logoUriString.isNullOrBlank()) "Pick PNG Logo" else "Change PNG Logo",
                color = CyanLaser,
                fontSize = 12.sp
            )
        }
        if (!logoUriString.isNullOrBlank()) {
            OutlinedButton(
                onClick = {
                    logoUriString = null
                    onUpdateBrandWatermark(
                        wm.copy(
                            enabled = enabled,
                            brandName = brandName,
                            handleText = handleText,
                            logoUriString = null,
                            logoScale = logoScale,
                            corner = corner,
                            opacity = opacity
                        )
                    )
                    brandStatus = "Custom logo removed"
                },
                modifier = Modifier.testTag("brand_clear_logo_button")
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove logo", tint = RoseTrim, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Remove", color = RoseTrim, fontSize = 12.sp)
            }
        }
    }

    if (!logoUriString.isNullOrBlank()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Logo Size ${(logoScale * 100).toInt()}%",
                color = EditorTextSecondary,
                fontSize = 11.5.sp
            )
            Slider(
                value = logoScale,
                onValueChange = { logoScale = it },
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = CyanLaser),
                modifier = Modifier.weight(1f).testTag("brand_logo_scale_slider")
            )
        }
    }

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        WatermarkCorner.entries.forEach { c ->
            FilterChip(
                selected = corner == c,
                onClick = { corner = c },
                label = { Text(c.label, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyanLaser.copy(alpha = 0.2f), selectedLabelColor = CyanLaser)
            )
        }
    }

    Button(
        onClick = {
            val updated = wm.copy(
                enabled = enabled,
                brandName = brandName.ifBlank { "My Channel" },
                handleText = handleText,
                logoUriString = logoUriString,
                logoScale = logoScale,
                corner = corner,
                opacity = opacity
            )
            onUpdateBrandWatermark(updated)
            if (isSignedIn) {
                scope.launch {
                    val res = cloudRepo.saveDefaultBrandKit(
                        brandName = updated.brandName,
                        watermarkHandle = updated.handleText,
                        primaryColorHex = updated.primaryColorHex,
                        accentColorHex = updated.accentColorHex,
                        cornerPosition = updated.corner.id,
                        opacity = updated.opacity.toDouble(),
                        scale = updated.logoScale.toDouble(),
                        watermarkEnabled = updated.enabled
                    )
                    brandStatus = if (res.isSuccess) "Brand Kit applied & synced to Cloud ✓" else res.exceptionOrNull()?.localizedMessage
                }
            } else {
                brandStatus = "Brand Kit applied to project ✓"
            }
        },
        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
        modifier = Modifier.fillMaxWidth().testTag("save_cloud_brand_kit_button")
    ) {
        Text(if (isSignedIn) "Save & Sync Brand Kit" else "Apply Brand Kit", fontWeight = FontWeight.Bold)
    }
    brandStatus?.let { Text(it, color = EmeraldChroma, fontSize = 11.5.sp) }

    Spacer(Modifier.height(8.dp))

    // VN-Style QR Code Preset Sharing, Scanner & Cloud Import
    Text(
        "QR Code LUT & Preset Sharing (VN Style)",
        fontWeight = FontWeight.Bold,
        color = EditorTextPrimary,
        fontSize = 14.sp
    )
    if (!isSignedIn) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(EditorDarkCard)
                .border(0.7.dp, CyanLaser.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Sign in with Google (Optional) to publish & download Cloud QR Presets across devices. You can still scan Direct QR presets below.",
                color = EditorTextSecondary,
                fontSize = 11.5.sp
            )
            Button(
                onClick = {
                    val cm = androidx.credentials.CredentialManager.create(context)
                    launchInteractiveGoogleSignIn(
                        context = context,
                        scope = scope,
                        credentialManager = cm,
                        onSuccess = {
                            currentUser = auth.currentUser
                            qrStatus = "Signed in! Cloud QR Presets unlocked ✓"
                        },
                        onError = { err -> qrStatus = err }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Sign in with Google (Optional)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    } else {
        OutlinedTextField(
            value = qrPresetTitle,
            onValueChange = { qrPresetTitle = it },
            label = { Text("Preset Name to Share as QR", fontSize = 12.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanLaser, unfocusedBorderColor = EditorDarkBorder, focusedTextColor = EditorTextPrimary, unfocusedTextColor = EditorTextPrimary),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                scope.launch {
                    val payload = onExportQrPayload()
                    val res = cloudRepo.publishQrPreset(
                        title = qrPresetTitle,
                        presetType = "COLOR_LUT",
                        presetPayload = payload
                    )
                    res.onSuccess { rec ->
                        publishedQrCode = "CEQR:${rec.id}"
                        qrStatus = "Published to Cloud! Share code CEQR:${rec.id}"
                    }.onFailure { err ->
                        qrStatus = err.localizedMessage ?: "Failed to publish QR preset."
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().testTag("publish_qr_preset_button")
        ) {
            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Generate Cloud QR Code for Current Look", fontWeight = FontWeight.Bold)
        }

        publishedQrCode?.let { code ->
            val matrix = remember(code) { QrPresetMatrixGenerator.generateMatrix(code) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(modifier = Modifier.size(164.dp)) {
                    drawRect(Color.White)
                    val cell = size.width / QrPresetMatrixGenerator.SIZE.toFloat()
                    for (y in 0 until QrPresetMatrixGenerator.SIZE) {
                        for (x in 0 until QrPresetMatrixGenerator.SIZE) {
                            if (matrix[y][x]) {
                                drawRect(Color.Black, Offset(x * cell, y * cell), Size(cell + 0.3f, cell + 0.3f))
                            }
                        }
                    }
                }
                Text(code, color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
        }
    }

    // QR Code Scanner (Camera + Photo Picker) & Manual CEQR Code Import
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    qrCameraPreviewLauncher.launch(null)
                } else {
                    qrCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            modifier = Modifier.weight(1f).testTag("scan_qr_camera_button")
        ) {
            Icon(Icons.Filled.CameraAlt, contentDescription = "Scan QR with camera", modifier = Modifier.size(16.dp), tint = CyanLaser)
            Spacer(Modifier.width(6.dp))
            Text("Scan QR Camera", fontSize = 11.5.sp, color = CyanLaser, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = {
                qrGalleryPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = Modifier.weight(1f).testTag("scan_qr_gallery_button")
        ) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = "Scan QR from photo library", modifier = Modifier.size(16.dp), tint = ElectricBlue)
            Spacer(Modifier.width(6.dp))
            Text("Scan QR Image", fontSize = 11.5.sp, color = ElectricBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    if (isScanningQr) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = CyanLaser)
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = importCodeInput,
            onValueChange = { importCodeInput = it },
            label = { Text("Paste CEQR: or QR JSON", fontSize = 11.5.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanLaser, unfocusedBorderColor = EditorDarkBorder, focusedTextColor = EditorTextPrimary, unfocusedTextColor = EditorTextPrimary),
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = { handleScannedOrEnteredQr(importCodeInput) },
            colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
            modifier = Modifier.testTag("import_qr_preset_button")
        ) {
            Icon(Icons.Filled.QrCodeScanner, contentDescription = "Import QR preset", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Import", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
    qrStatus?.let { Text(it, color = CyanLaser, fontSize = 11.5.sp) }

    if (sharedPresets.isNotEmpty()) {
        Text("Latest Cloud Community Presets", color = EditorTextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        sharedPresets.take(6).forEach { rec ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(EditorDarkCard)
                    .border(0.6.dp, EditorDarkBorder, RoundedCornerShape(10.dp))
                    .clickable {
                        onImportQrPreset(rec)
                        qrStatus = "Applied '${rec.title}' by ${rec.authorName}"
                    }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(rec.title, color = EditorTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                    Text("${rec.presetType} • by ${rec.authorName} • CEQR:${rec.id}", color = EditorTextSecondary, fontSize = 10.sp)
                }
                Text("Apply", color = CyanLaser, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun CreatorHubInsightsTab(
    project: StudioProject,
    cloudRepo: CloudSyncRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { com.google.firebase.auth.FirebaseAuth.getInstance() }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    androidx.compose.runtime.DisposableEffect(auth) {
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { currentUser = it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    val isSignedIn = currentUser != null

    val cloudIdeas by remember(cloudRepo, currentUser?.uid) {
        if (isSignedIn) cloudRepo.observeCreatorIdeas() else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    // Seamless local guest ideas storage so Creator Ideas work 100% without Google Sign-In too
    val guestPrefs = remember(context) { context.getSharedPreferences("guest_creator_ideas", android.content.Context.MODE_PRIVATE) }
    var localIdeas by remember {
        mutableStateOf(loadLocalGuestIdeas(guestPrefs))
    }
    val ideas = if (isSignedIn) cloudIdeas else localIdeas

    var ideaTitle by remember { mutableStateOf("") }
    var ideaBody by remember { mutableStateOf("") }
    var ideaPlatform by remember { mutableStateOf("Reels") }

    var audit by remember { mutableStateOf<CreatorGrowthAudit?>(null) }
    var isAuditing by remember { mutableStateOf(false) }
    var auditError by remember { mutableStateOf<String?>(null) }

    // Direct Social Publish Row (Instagram Reels / YouTube Shorts — zero promotional app tag)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, project.title)
                    putExtra(Intent.EXTRA_TEXT, project.title)
                }
                runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share to Instagram Reels / Shorts")) }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE1306C), contentColor = Color.White),
            contentPadding = PaddingValues(vertical = 10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Share to Reels", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Button(
            onClick = {
                auditError = null
                isAuditing = true
                scope.launch {
                    val summary = "Title '${project.title}', ${project.clips.size} clips, " +
                        "${project.totalDurationMs / 1000}s, ${project.aspectRatio.label}, " +
                        "${project.textOverlays.size} titles, ${project.appliedEffectLabels.joinToString()}"
                    val res = ProOnlineAiEngines.analyzeCreatorGrowth(summary, ideaPlatform)
                    isAuditing = false
                    res.onSuccess { audit = it }
                        .onFailure { auditError = it.localizedMessage ?: "Audit failed." }
                }
            },
            enabled = !isAuditing,
            colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
            contentPadding = PaddingValues(vertical = 10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(if (isAuditing) "Analyzing..." else "AI Viral Audit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }

    auditError?.let { Text(it, color = RoseTrim, fontSize = 11.5.sp) }

    audit?.let { a ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(EditorDarkCard)
                .border(0.8.dp, EmeraldChroma.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Estimated Retention Score: ${a.retentionScore}/100", color = EmeraldChroma, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            Text("Edit Tip: ${a.improvementTip}", color = EditorTextPrimary, fontSize = 12.sp)
            Text("Posting Tip: ${a.bestPostingTip}", color = EditorTextSecondary, fontSize = 11.5.sp)
            a.hooks.forEachIndexed { idx, hook ->
                Text("Hook ${idx + 1}: $hook", color = CyanLaser, fontSize = 11.5.sp)
            }
            if (a.hashtags.isNotEmpty()) {
                Text(a.hashtags.joinToString(" "), color = Color(0xFFD8B4FE), fontSize = 11.sp)
            }
        }
    }

    Spacer(Modifier.height(4.dp))

    // Creator Ideas & Sticky Notes (Works immediately as Guest + syncs to Cloud if signed in)
    Text(
        if (isSignedIn) "Creator Ideas Board (Cloud Synced)" else "Creator Ideas Board",
        fontWeight = FontWeight.Bold,
        color = EditorTextPrimary,
        fontSize = 14.sp
    )
    OutlinedTextField(
        value = ideaTitle,
        onValueChange = { ideaTitle = it },
        label = { Text("New Reel / Video Hook Idea", fontSize = 12.sp) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanLaser, unfocusedBorderColor = EditorDarkBorder, focusedTextColor = EditorTextPrimary, unfocusedTextColor = EditorTextPrimary),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = ideaBody,
        onValueChange = { ideaBody = it },
        label = { Text("Shot list, B-roll notes or trending audio idea", fontSize = 12.sp) },
        maxLines = 3,
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanLaser, unfocusedBorderColor = EditorDarkBorder, focusedTextColor = EditorTextPrimary, unfocusedTextColor = EditorTextPrimary),
        modifier = Modifier.fillMaxWidth()
    )
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("Reels", "Shorts", "YouTube").forEach { plat ->
            FilterChip(
                selected = ideaPlatform == plat,
                onClick = { ideaPlatform = plat },
                label = { Text(plat, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyanLaser.copy(alpha = 0.2f), selectedLabelColor = CyanLaser)
            )
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = {
                if (ideaTitle.isBlank()) return@Button
                val t = ideaTitle.trim()
                val b = ideaBody.trim()
                ideaTitle = ""
                ideaBody = ""
                if (isSignedIn) {
                    scope.launch {
                        cloudRepo.saveCreatorIdea(
                            title = t,
                            body = b,
                            platform = ideaPlatform,
                            status = "Idea",
                            accentColorHex = 0xFF00E5FFL
                        )
                    }
                } else {
                    val created = com.example.data.CreatorIdeaRecord(
                        id = "local_${System.currentTimeMillis()}",
                        title = t,
                        body = b,
                        platform = ideaPlatform,
                        status = "Idea",
                        accentColorHex = 0xFF00E5FFL
                    )
                    val updated = listOf(created) + localIdeas
                    localIdeas = updated
                    saveLocalGuestIdeas(guestPrefs, updated)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk)
        ) {
            Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text("Save Idea", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }

    ideas.forEach { idea ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(EditorDarkCard)
                .border(0.7.dp, EditorDarkBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(idea.title, color = EditorTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        "${idea.platform} • ${idea.status}",
                        color = CyanLaser,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(CyanLaser.copy(alpha = 0.12f))
                            .clickable {
                                val next = when (idea.status) {
                                    "Idea" -> "Filming"
                                    "Filming" -> "Editing"
                                    "Editing" -> "Posted"
                                    else -> "Idea"
                                }
                                if (isSignedIn) {
                                    scope.launch {
                                        cloudRepo.saveCreatorIdea(
                                            ideaId = idea.id,
                                            title = idea.title,
                                            body = idea.body,
                                            platform = idea.platform,
                                            status = next,
                                            accentColorHex = idea.accentColorHex
                                        )
                                    }
                                } else {
                                    val updated = localIdeas.map { if (it.id == idea.id) it.copy(status = next) else it }
                                    localIdeas = updated
                                    saveLocalGuestIdeas(guestPrefs, updated)
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (idea.body.isNotBlank()) {
                    Text(idea.body, color = EditorTextSecondary, fontSize = 11.5.sp)
                }
            }
            IconButton(
                onClick = {
                    if (isSignedIn) {
                        scope.launch { cloudRepo.deleteCreatorIdea(idea.id) }
                    } else {
                        val updated = localIdeas.filterNot { it.id == idea.id }
                        localIdeas = updated
                        saveLocalGuestIdeas(guestPrefs, updated)
                    }
                },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete idea", tint = RoseTrim, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun loadLocalGuestIdeas(prefs: android.content.SharedPreferences): List<com.example.data.CreatorIdeaRecord> {
    val raw = prefs.getString("ideas_json", null) ?: return emptyList()
    return runCatching {
        val arr = org.json.JSONArray(raw)
        (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            com.example.data.CreatorIdeaRecord(
                id = obj.optString("id", "local_$idx"),
                title = obj.optString("title", ""),
                body = obj.optString("body", ""),
                platform = obj.optString("platform", "Reels"),
                status = obj.optString("status", "Idea"),
                accentColorHex = obj.optLong("accentColorHex", 0xFF00E5FFL)
            )
        }
    }.getOrDefault(emptyList())
}

private fun saveLocalGuestIdeas(
    prefs: android.content.SharedPreferences,
    ideas: List<com.example.data.CreatorIdeaRecord>
) {
    val arr = org.json.JSONArray().apply {
        ideas.forEach { idea ->
            put(
                JSONObject().apply {
                    put("id", idea.id)
                    put("title", idea.title)
                    put("body", idea.body)
                    put("platform", idea.platform)
                    put("status", idea.status)
                    put("accentColorHex", idea.accentColorHex)
                }
            )
        }
    }
    prefs.edit().putString("ideas_json", arr.toString()).apply()
}

private fun decodeQrFromInputImage(
    image: com.google.mlkit.vision.common.InputImage,
    onDecoded: (String) -> Unit,
    onError: (String) -> Unit
) {
    val options = com.google.mlkit.vision.barcode.BarcodeScannerOptions.Builder()
        .setBarcodeFormats(com.google.mlkit.vision.barcode.common.Barcode.FORMAT_QR_CODE)
        .build()
    val scanner = com.google.mlkit.vision.barcode.BarcodeScanning.getClient(options)
    scanner.process(image)
        .addOnSuccessListener { barcodes ->
            val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue?.trim()
            if (raw != null) {
                onDecoded(raw)
            } else {
                onError("No QR code found in the selected photo.")
            }
        }
        .addOnFailureListener { err ->
            onError(err.localizedMessage ?: "QR scan failed.")
        }
        .addOnCompleteListener {
            runCatching { scanner.close() }
        }
}
