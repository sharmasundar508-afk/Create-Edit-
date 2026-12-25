package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.AspectRatioOption
import com.example.model.AudioTrackItem
import com.example.model.TransitionPreset
import com.example.ui.theme.CapCutBlueEnd
import com.example.ui.theme.CapCutCyanStart
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class PhotoMotionStyle(val label: String) {
    MIX("Mix"),
    ZOOM_IN("Zoom In"),
    ZOOM_OUT("Zoom Out"),
    PAN_LEFT("Pan L→R"),
    PAN_RIGHT("Pan R→L"),
    STATIC("Still")
}

data class ImageToVideoRequest(
    val uris: List<Uri>,
    val durationPerPhotoMs: Long,
    val aspectRatio: AspectRatioOption,
    val motionStyle: PhotoMotionStyle,
    val transitionPreset: TransitionPreset,
    val bgmTrack: AudioTrackItem?
)

/**
 * Clean, CapCut-inspired offline Multi-Photo Image-to-Video Creator.
 * Lets users pick 1–20 photos with zero permissions, reorder them, choose pacing/aspect/motion/transition/music,
 * and build a playable, export-ready timeline video in one tap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageToVideoBottomSheet(
    audioLibrary: List<AudioTrackItem>,
    isBusy: Boolean,
    onCreateVideo: (ImageToVideoRequest) -> Unit,
    onOpenSinglePhotoAiMotion: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectedUris = remember { mutableStateListOf<Uri>() }
    var durationPerPhotoMs by remember { mutableLongStateOf(3000L) }
    var aspectRatio by remember { mutableStateOf(AspectRatioOption.RATIO_9_16) }
    var motionStyle by remember { mutableStateOf(PhotoMotionStyle.MIX) }
    var transitionPreset by remember { mutableStateOf(TransitionPreset.CROSS_FADE) }
    var selectedBgm by remember { mutableStateOf<AudioTrackItem?>(null) }

    val musicTracks = remember(audioLibrary) {
        audioLibrary.filter { !it.isSoundFx }.take(10)
    }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                val room = (20 - selectedUris.size).coerceAtLeast(0)
                selectedUris.addAll(uris.take(room))
            }
        }
    )

    val launchPicker = {
        runCatching {
            pickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
        Unit
    }

    val totalSec = remember(selectedUris.size, durationPerPhotoMs) {
        ((selectedUris.size * durationPerPhotoMs) / 1000f)
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isBusy) onDismiss() },
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(StudioBorder)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Photo → Video",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (selectedUris.isEmpty()) "Pick up to 20 photos" else "${selectedUris.size} photos • ${"%.1f".format(totalSec)}s video",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanLaser
                    )
                }
                IconButton(
                    onClick = { if (!isBusy) onDismiss() },
                    modifier = Modifier.testTag("img2vid_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }

            // Pick Photos Area / Grid
            if (selectedUris.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(StudioElevated)
                        .border(1.2.dp, CyanLaser.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .clickable(enabled = !isBusy, onClick = launchPicker)
                        .testTag("img2vid_pick_photos_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(CyanLaser.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = "Add photos",
                                tint = CyanLaser,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = "Tap to select photos",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
            } else {
                val isPreview = LocalInspectionMode.current
                val rows = ((selectedUris.size + 1) + 2) / 3
                val gridHeight = (rows * 116).coerceIn(116, 250).dp
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = gridHeight),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    itemsIndexed(selectedUris, key = { idx, uri -> "${uri}_$idx" }) { index, uri ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(0.85f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioElevated)
                                .border(0.8.dp, StudioBorder, RoundedCornerShape(12.dp))
                        ) {
                            if (!isPreview) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Photo ${index + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            // Order badge
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                            // Remove button
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .minimumInteractiveComponentSize()
                                    .padding(3.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.7f))
                                    .clickable(enabled = !isBusy) {
                                        if (index in selectedUris.indices) {
                                            selectedUris.removeAt(index)
                                        }
                                    }
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Remove photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            // Reorder controls
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clickable(enabled = index > 0 && !isBusy) {
                                            val item = selectedUris.removeAt(index)
                                            selectedUris.add(index - 1, item)
                                        }
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Move left",
                                        tint = if (index > 0) Color.White else Color.White.copy(alpha = 0.25f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clickable(enabled = index < selectedUris.lastIndex && !isBusy) {
                                            val item = selectedUris.removeAt(index)
                                            selectedUris.add(index + 1, item)
                                        }
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Move right",
                                        tint = if (index < selectedUris.lastIndex) Color.White else Color.White.copy(alpha = 0.25f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (selectedUris.size < 20) {
                        item(key = "add_more_tile") {
                            Box(
                                modifier = Modifier
                                    .aspectRatio(0.85f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StudioElevated)
                                    .border(1.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isBusy, onClick = launchPicker)
                                    .testTag("img2vid_add_more_photos"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Add more", tint = CyanLaser, modifier = Modifier.size(24.dp))
                                    Text("Add", style = MaterialTheme.typography.labelSmall, color = CyanLaser, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Duration per photo
            OptionRowSection(title = "Photo duration") {
                listOf(1500L to "1.5s", 2000L to "2s", 3000L to "3s", 4000L to "4s", 5000L to "5s").forEach { (ms, label) ->
                    SelectPill(
                        label = label,
                        selected = durationPerPhotoMs == ms,
                        onClick = { durationPerPhotoMs = ms }
                    )
                }
            }

            // Aspect ratio
            OptionRowSection(title = "Ratio") {
                listOf(AspectRatioOption.RATIO_9_16, AspectRatioOption.RATIO_16_9, AspectRatioOption.RATIO_1_1, AspectRatioOption.RATIO_4_5).forEach { opt ->
                    SelectPill(
                        label = opt.label,
                        selected = aspectRatio == opt,
                        onClick = { aspectRatio = opt }
                    )
                }
            }

            // Motion (Ken Burns)
            OptionRowSection(title = "Motion") {
                PhotoMotionStyle.entries.forEach { style ->
                    SelectPill(
                        label = style.label,
                        selected = motionStyle == style,
                        onClick = { motionStyle = style }
                    )
                }
            }

            // Transition
            OptionRowSection(title = "Transition") {
                listOf(
                    TransitionPreset.CROSS_FADE to "Fade",
                    TransitionPreset.ZOOM_IN to "Zoom",
                    TransitionPreset.SLIDE_LEFT to "Slide",
                    TransitionPreset.GLITCH_CUT to "Glitch",
                    TransitionPreset.NONE to "None"
                ).forEach { (preset, label) ->
                    SelectPill(
                        label = label,
                        selected = transitionPreset == preset,
                        onClick = { transitionPreset = preset }
                    )
                }
            }

            // Optional Music
            if (musicTracks.isNotEmpty()) {
                OptionRowSection(title = "Music") {
                    SelectPill(
                        label = "None",
                        selected = selectedBgm == null,
                        onClick = { selectedBgm = null }
                    )
                    musicTracks.forEach { track ->
                        SelectPill(
                            label = track.title.take(16),
                            selected = selectedBgm?.id == track.id,
                            leadingMusic = true,
                            onClick = { selectedBgm = track }
                        )
                    }
                }
            }

            // Primary CTA
            Button(
                onClick = {
                    if (selectedUris.isNotEmpty() && !isBusy) {
                        onCreateVideo(
                            ImageToVideoRequest(
                                uris = selectedUris.toList(),
                                durationPerPhotoMs = durationPerPhotoMs,
                                aspectRatio = aspectRatio,
                                motionStyle = motionStyle,
                                transitionPreset = transitionPreset,
                                bgmTrack = selectedBgm
                            )
                        )
                    }
                },
                enabled = selectedUris.isNotEmpty() && !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = StudioElevated
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("img2vid_create_video_button")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (selectedUris.isNotEmpty() && !isBusy) {
                                Brush.horizontalGradient(listOf(CapCutCyanStart, CapCutBlueEnd))
                            } else {
                                Brush.horizontalGradient(listOf(StudioElevated, StudioElevated))
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isBusy) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(color = Color(0xFF0A0A0C), strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Text("Creating video...", color = Color(0xFF0A0A0C), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = if (selectedUris.isNotEmpty()) Color(0xFF0A0A0C) else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (selectedUris.isEmpty()) "Select photos first" else "Create Video",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (selectedUris.isNotEmpty()) Color(0xFF0A0A0C) else TextMuted
                            )
                        }
                    }
                }
            }

            // Link to Single-Photo AI Motion MP4 renderer inside AI Studio
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioElevated)
                    .clickable(enabled = !isBusy, onClick = onOpenSinglePhotoAiMotion)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("img2vid_open_single_ai_motion"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(17.dp))
                    Text(
                        text = "Single-photo AI Motion (MP4)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun OptionRowSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = TextSecondary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = { content() }
        )
    }
}

@Composable
private fun SelectPill(
    label: String,
    selected: Boolean,
    leadingMusic: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) CyanLaser else StudioElevated)
            .border(0.8.dp, if (selected) CyanLaser else StudioBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        if (leadingMusic) {
            Icon(
                Icons.Filled.MusicNote,
                contentDescription = null,
                tint = if (selected) Color(0xFF0A0A0C) else CyanLaser,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (selected) Color(0xFF0A0A0C) else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
