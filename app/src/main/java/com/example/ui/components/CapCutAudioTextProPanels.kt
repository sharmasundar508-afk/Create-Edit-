package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BeatMarker
import com.example.model.StudioMicModel
import com.example.model.TextBubblePreset
import com.example.model.TtsVoiceStyle
import com.example.model.VoiceDspSettings
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EditorDarkBg
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletEffect

@Composable
fun AutoCaptionsInspectorPanel(
    hasClips: Boolean,
    videoClipCount: Int = 1,
    audioTrackCount: Int = 0,
    onGenerateCaptions: (String, Int, TextBubblePreset, Boolean) -> Unit,
    isSpeechListening: Boolean = false,
    speechPartialText: String = "",
    speechLanguage: com.example.model.SpeechCaptionLanguage = com.example.model.SpeechCaptionLanguage.HINGLISH,
    onSelectSpeechLanguage: (com.example.model.SpeechCaptionLanguage) -> Unit = {},
    onToggleSpeechRecognition: () -> Unit = {},
    onImportSrt: () -> Unit = {},
    onExportSrt: () -> Unit = {},
    isTranscribingVideo: Boolean = false,
    captionProgressLabel: String? = null,
    isTranslatingCaptions: Boolean = false,
    onTranscribeVideoAudio: ((com.example.model.SpeechCaptionLanguage, Int, com.example.model.CaptionVisualStyle, TextBubblePreset, com.example.model.CaptionAudioSourceMode, Boolean) -> Unit)? = null,
    onTranslateCaptions: ((com.example.model.SpeechCaptionLanguage) -> Unit)? = null,
    hasExistingCaptions: Boolean = false,
    onRestyleAllCaptions: ((com.example.model.CaptionVisualStyle, Boolean) -> Unit)? = null,
    cleanCaptionFillers: Boolean = true,
    onToggleCleanFillers: (Boolean) -> Unit = {}
) {
    var script by remember { mutableStateOf("") }
    var wordsPerChunk by remember { mutableIntStateOf(3) }
    var bubble by remember { mutableStateOf(TextBubblePreset.NONE) }
    var captionStyle by remember { mutableStateOf(com.example.model.CaptionVisualStyle.KARAOKE_POP) }
    var sourceMode by remember(audioTrackCount, hasClips) {
        mutableStateOf(
            if (audioTrackCount > 0 && !hasClips) com.example.model.CaptionAudioSourceMode.AUDIO_TRACKS
            else com.example.model.CaptionAudioSourceMode.ALL_MEDIA
        )
    }
    var transcribeAllTimelineClips by remember(videoClipCount) { mutableStateOf(videoClipCount > 1) }
    var wordPopHighlight by remember { mutableStateOf(true) }
    val hasAnyCaptionableSource = hasClips || audioTrackCount > 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1-Tap AI Audio-Track & Video Auto-Captions (Multi-Chunk Long Video + Hinglish/Hindi/English + Translation)
        if (onTranscribeVideoAudio != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyanLaser.copy(alpha = 0.10f))
                    .border(1.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (audioTrackCount > 0) "AI Auto-Captions (Audio Tracks + Video)" else "AI Long-Video Auto-Captions",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = CyanLaser
                    )
                    Text(
                        text = if (audioTrackCount > 0) "$audioTrackCount Track(s)" else speechLanguage.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberSpeed,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.example.model.CaptionAudioSourceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = sourceMode == mode,
                            onClick = { sourceMode = mode },
                            label = { Text(mode.label, fontSize = 10.5.sp) },
                            modifier = Modifier.testTag("caption_source_${mode.id}")
                        )
                    }
                    if (videoClipCount > 1 && sourceMode != com.example.model.CaptionAudioSourceMode.AUDIO_TRACKS) {
                        FilterChip(
                            selected = transcribeAllTimelineClips,
                            onClick = { transcribeAllTimelineClips = !transcribeAllTimelineClips },
                            label = {
                                Text(
                                    if (transcribeAllTimelineClips) "All $videoClipCount Clips" else "Selected Clip Only",
                                    fontSize = 10.5.sp
                                )
                            },
                            modifier = Modifier.testTag("caption_all_clips_chip")
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.example.model.SpeechCaptionLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = speechLanguage == lang,
                            onClick = { onSelectSpeechLanguage(lang) },
                            label = { Text(lang.label, fontSize = 11.sp) },
                            modifier = Modifier.testTag("caption_lang_${lang.name.lowercase()}")
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.example.model.CaptionVisualStyle.entries.forEach { st ->
                        FilterChip(
                            selected = captionStyle == st,
                            onClick = { captionStyle = st },
                            label = { Text(st.label, fontSize = 11.sp) },
                            modifier = Modifier.testTag("caption_style_${st.id}")
                        )
                    }
                    FilterChip(
                        selected = cleanCaptionFillers,
                        onClick = { onToggleCleanFillers(!cleanCaptionFillers) },
                        label = { Text("Clean Fillers (Um/Uh)", fontSize = 11.sp) },
                        modifier = Modifier.testTag("auto_captions_clean_fillers_chip")
                    )
                }
                Button(
                    onClick = {
                        onTranscribeVideoAudio(
                            speechLanguage,
                            wordsPerChunk,
                            captionStyle,
                            bubble,
                            sourceMode,
                            transcribeAllTimelineClips
                        )
                    },
                    enabled = hasAnyCaptionableSource && !isTranscribingVideo && !isTranslatingCaptions,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = EditorDarkBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ai_transcribe_video_captions_button")
                ) {
                    if (isTranscribingVideo) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = EditorDarkBg
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = captionProgressLabel ?: "Transcribing Speech Audio...",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        val btnLabel = when (sourceMode) {
                            com.example.model.CaptionAudioSourceMode.AUDIO_TRACKS ->
                                "Auto-Caption Audio Tracks (${speechLanguage.label})"
                            com.example.model.CaptionAudioSourceMode.VIDEO_CLIPS ->
                                if (transcribeAllTimelineClips && videoClipCount > 1) {
                                    "Auto-Caption All $videoClipCount Clips (${speechLanguage.label})"
                                } else {
                                    "Auto-Caption Video Clips (${speechLanguage.label})"
                                }
                            com.example.model.CaptionAudioSourceMode.ALL_MEDIA ->
                                "Generate AI Subtitles (${speechLanguage.label})"
                        }
                        Text(btnLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                if (hasExistingCaptions && (onRestyleAllCaptions != null || onTranslateCaptions != null)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (onRestyleAllCaptions != null) {
                            OutlinedButton(
                                onClick = { onRestyleAllCaptions(captionStyle, wordPopHighlight) },
                                enabled = !isTranscribingVideo && !isTranslatingCaptions,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("caption_restyle_all_button")
                            ) {
                                Text(
                                    text = "Restyle (${captionStyle.label})",
                                    color = AmberSpeed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        if (onTranslateCaptions != null) {
                            OutlinedButton(
                                onClick = { onTranslateCaptions(speechLanguage) },
                                enabled = !isTranscribingVideo && !isTranslatingCaptions,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("caption_translate_all_button")
                            ) {
                                if (isTranslatingCaptions) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = CyanLaser)
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = if (isTranslatingCaptions) "Translating..." else "Translate -> ${speechLanguage.label}",
                                    color = CyanLaser,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        SpeechToTextAndSrtCard(
            isListening = isSpeechListening,
            partialTranscript = speechPartialText,
            selectedLanguage = speechLanguage,
            onSelectLanguage = onSelectSpeechLanguage,
            onToggleSpeechRecognition = onToggleSpeechRecognition,
            onImportSrt = onImportSrt,
            onExportSrt = onExportSrt
        )
        Text(
            text = "Or paste/type spoken dialogue (Hinglish, Hindi, or English) to auto-slice timed captions:",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        OutlinedTextField(
            value = script,
            onValueChange = { script = it },
            placeholder = { Text("Enter Hinglish / Hindi / English script...") },
            maxLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auto_captions_input")
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Words:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            listOf(2, 3, 4, 6).forEach { w ->
                FilterChip(
                    selected = wordsPerChunk == w,
                    onClick = { wordsPerChunk = w },
                    label = { Text("$w") }
                )
            }
            FilterChip(
                selected = wordPopHighlight,
                onClick = { wordPopHighlight = !wordPopHighlight },
                label = { Text("Word-Pop", fontSize = 11.sp) },
                modifier = Modifier.testTag("auto_captions_word_pop_chip")
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TextBubblePreset.entries.forEach { preset ->
                FilterChip(
                    selected = bubble == preset,
                    onClick = { bubble = preset },
                    label = { Text(preset.displayName) }
                )
            }
        }
        Button(
            onClick = { onGenerateCaptions(script, wordsPerChunk, bubble, wordPopHighlight) },
            enabled = hasClips,
            colors = ButtonDefaults.buttonColors(containerColor = AmberSpeed, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("auto_captions_generate_button")
        ) {
            Icon(Icons.Filled.ClosedCaption, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Generate From Script", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TextToSpeechInspectorPanel(
    initialText: String,
    isSynthesizing: Boolean,
    onSynthesizeTts: (String, TtsVoiceStyle) -> Unit
) {
    var ttsText by remember(initialText) { mutableStateOf(initialText.ifBlank { "Welcome back to Create Edit!" }) }
    var voiceStyle by remember { mutableStateOf(TtsVoiceStyle.NARRATOR) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = ttsText,
            onValueChange = { ttsText = it },
            label = { Text("Text to speak") },
            maxLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tts_text_input")
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TtsVoiceStyle.entries.forEach { style ->
                FilterChip(
                    selected = voiceStyle == style,
                    onClick = { voiceStyle = style },
                    label = { Text(style.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("tts_voice_${style.id}")
                )
            }
        }
        Button(
            onClick = { onSynthesizeTts(ttsText, voiceStyle) },
            enabled = ttsText.isNotBlank() && !isSynthesizing,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("tts_synthesize_button")
        ) {
            if (isSynthesizing) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Synthesizing Voice...")
            } else {
                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Generate Voice & Add to Audio Track", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AutoLyricsInspectorPanel(
    hasClips: Boolean,
    beatCount: Int,
    onGenerateLyrics: (String) -> Unit
) {
    var lyrics by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (beatCount > 0) "Detected $beatCount audio beats — lyrics will snap directly onto beat drops!"
            else "Enter one lyric line per row (or leave empty for synced demo lyrics).",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        OutlinedTextField(
            value = lyrics,
            onValueChange = { lyrics = it },
            placeholder = { Text("Line 1\nLine 2\nLine 3...") },
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auto_lyrics_input")
        )
        Button(
            onClick = { onGenerateLyrics(lyrics) },
            enabled = hasClips,
            colors = ButtonDefaults.buttonColors(containerColor = VioletEffect, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("auto_lyrics_generate_button")
        ) {
            Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Generate Auto Lyrics", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun BeatsInspectorPanel(
    beatMarkers: List<BeatMarker>,
    onAutoDetectBeats: () -> Unit,
    onToggleBeatAtPlayhead: () -> Unit,
    onClearBeats: () -> Unit,
    onAutoSyncClipsToBeats: () -> Unit = {},
    isRunningBeatSync: Boolean = false,
    sensitivity: Float = 0.65f,
    autoAssignTransitions: Boolean = true,
    estimatedBpm: Int? = null,
    lastSummary: String? = null,
    audioTrackTitle: String? = null,
    onSensitivityChange: (Float) -> Unit = {},
    onToggleAutoTransitions: (Boolean) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${beatMarkers.size} beat markers • AI Auto-Beat Sync",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = if (!audioTrackTitle.isNullOrBlank()) "Source: $audioTrackTitle" else "Source: Timeline clip audio / rhythmic pulse",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            if (estimatedBpm != null && estimatedBpm > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AmberSpeed.copy(alpha = 0.16f))
                        .border(1.dp, AmberSpeed.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$estimatedBpm BPM",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AmberSpeed,
                        modifier = Modifier.testTag("beats_bpm_badge")
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioCard)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Transient Peak Sensitivity", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("${(sensitivity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = CyanLaser, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = sensitivity.coerceIn(0.15f, 1f),
                onValueChange = onSensitivityChange,
                valueRange = 0.15f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = CyanLaser,
                    activeTrackColor = CyanLaser,
                    inactiveTrackColor = StudioBorder
                ),
                modifier = Modifier.testTag("beats_sensitivity_slider")
            )
            FilterChip(
                selected = autoAssignTransitions,
                onClick = { onToggleAutoTransitions(!autoAssignTransitions) },
                label = { Text("Auto-Match Cut Transitions on Drops", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VioletEffect,
                    selectedLabelColor = Color.White
                ),
                modifier = Modifier.testTag("beats_auto_transitions_chip")
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onAutoDetectBeats,
                enabled = !isRunningBeatSync,
                colors = ButtonDefaults.buttonColors(containerColor = AmberSpeed, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("beats_auto_detect_button")
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Detect Peaks", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = onToggleBeatAtPlayhead,
                enabled = !isRunningBeatSync,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("beats_add_manual_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add / Del Beat", style = MaterialTheme.typography.labelMedium)
            }
        }
        Button(
            onClick = onAutoSyncClipsToBeats,
            enabled = !isRunningBeatSync,
            colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = EditorDarkBg),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("beats_auto_sync_montage_button")
        ) {
            if (isRunningBeatSync) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = EditorDarkBg
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("AI Analyzing Beats & Snapping Cuts...", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            } else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI Auto-Beat Sync Cuts & Transitions", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
        }
        if (!lastSummary.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CyanLaser.copy(alpha = 0.09f))
                    .border(1.dp, CyanLaser.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("beats_sync_summary_card")
            ) {
                Text(
                    text = lastSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
            }
        }
        if (beatMarkers.isNotEmpty()) {
            OutlinedButton(
                onClick = onClearBeats,
                enabled = !isRunningBeatSync,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("beats_clear_button")
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = RoseTrim, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Clear All Beats", color = RoseTrim, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun VoiceoverRecorderPanel(
    isRecording: Boolean,
    recordingDurationMs: Long,
    micLevel: Float,
    studioSettings: VoiceDspSettings = VoiceDspSettings.studioVoiceoverDefault(),
    autoMasterEnabled: Boolean = true,
    hasRecordedTake: Boolean = false,
    isRawCompareActive: Boolean = false,
    isProcessingMaster: Boolean = false,
    analysisSummary: String? = null,
    isLearningRoomNoise: Boolean = false,
    liveMonitorEnabled: Boolean = false,
    isHeadsetConnected: Boolean = false,
    onLearnRoomNoise: () -> Unit = {},
    onToggleLiveMonitor: (Boolean) -> Unit = {},
    onToggleAutoDuckBgm: (Boolean) -> Unit = {},
    onSelectMicModel: (StudioMicModel) -> Unit = {},
    onToggleAutoMaster: (Boolean) -> Unit = {},
    onUpdateSettings: ((VoiceDspSettings) -> VoiceDspSettings) -> Unit = {},
    onRunAutoAdjust: () -> Unit = {},
    onApplyCustomMix: () -> Unit = {},
    onToggleRawCompare: () -> Unit = {},
    onOpenVoiceStudio: () -> Unit = {},
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit
) {
    var showCustomize by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 390.dp)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Studio Condenser / Broadcast Mic Selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioCard)
                .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pro Studio Mic Profile",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CyanLaser
                )
                Text(
                    text = studioSettings.studioMicModel.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextSecondary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioMicModel.entries.forEach { mic ->
                    val selected = studioSettings.studioMicModel == mic
                    FilterChip(
                        selected = selected,
                        enabled = !isRecording && !isProcessingMaster,
                        onClick = { onSelectMicModel(mic) },
                        label = {
                            Text(
                                text = mic.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanLaser.copy(alpha = 0.22f),
                            selectedLabelColor = CyanLaser,
                            containerColor = EditorDarkBg,
                            labelColor = TextPrimary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("voiceover_mic_${mic.id}")
                    )
                }
            }
        }

        Text(
            text = when {
                isProcessingMaster -> "Mastering mobile voice to studio quality…"
                isRecording -> "Recording Studio Voiceover • ${formatTimecode(recordingDurationMs)}"
                else -> "Record on phone mic — auto-mastered to flagship studio warmth & clarity"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (isRecording) RoseTrim else TextSecondary,
            fontWeight = if (isRecording || isProcessingMaster) FontWeight.Bold else FontWeight.Normal
        )

        if (isRecording || isProcessingMaster) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioCard)
                    .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isProcessingMaster) {
                    CircularProgressIndicator(
                        color = CyanLaser,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Applying noise floor clean, warmth, compression & limiter…",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                } else {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = RoseTrim, modifier = Modifier.size(18.dp))
                    LinearProgressIndicator(
                        progress = { micLevel.coerceIn(0.05f, 1f) },
                        color = EmeraldChroma,
                        trackColor = StudioBorder,
                        modifier = Modifier.weight(1f).height(8.dp).clip(CircleShape)
                    )
                }
            }
        }

        // Record + Auto-Adjust Primary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { if (isRecording) onStopRecord() else onStartRecord() },
                enabled = !isProcessingMaster,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecording) RoseTrim else ElectricBlue,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1.35f)
                    .height(48.dp)
                    .testTag("voiceover_record_toggle_button")
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = if (isRecording) "Stop recording" else "Start studio voiceover",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isRecording) "Stop & Master" else "Record Voiceover",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = onRunAutoAdjust,
                enabled = !isRecording && !isLearningRoomNoise && !isProcessingMaster,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier
                    .weight(0.95f)
                    .height(48.dp)
                    .testTag("voiceover_auto_adjust_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "Auto-Adjust studio mic settings",
                    tint = CyanLaser,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Auto-Adjust",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CyanLaser,
                    maxLines = 1
                )
            }
        }

        // Learn Noise (2s) + Live Headphone Monitor Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onLearnRoomNoise,
                enabled = !isRecording && !isLearningRoomNoise && !isProcessingMaster,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("voiceover_learn_noise_button")
            ) {
                if (isLearningRoomNoise) {
                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = AmberSpeed)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sampling 2s…", style = MaterialTheme.typography.labelSmall, color = AmberSpeed, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.GraphicEq, contentDescription = "Learn 2s room noise print", tint = AmberSpeed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Learn Noise (2s)", style = MaterialTheme.typography.labelSmall, color = AmberSpeed, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = { onToggleLiveMonitor(!liveMonitorEnabled) },
                enabled = !isLearningRoomNoise && !isProcessingMaster,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("voiceover_live_monitor_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Headphones,
                    contentDescription = "Toggle headphone live DSP monitor",
                    tint = if (liveMonitorEnabled) EmeraldChroma else TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = when {
                        liveMonitorEnabled -> "Monitor ON"
                        isHeadsetConnected -> "Monitor OFF"
                        else -> "Plug Headset"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (liveMonitorEnabled) EmeraldChroma else TextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        if (!analysisSummary.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(EmeraldChroma.copy(alpha = 0.12f))
                    .border(1.dp, EmeraldChroma.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("voiceover_analysis_badge")
            ) {
                Text(
                    text = analysisSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
            }
        }

        // Customize Toggle + A/B Compare + Full Voice Studio
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showCustomize = !showCustomize },
                enabled = !isRecording && !isProcessingMaster,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("voiceover_customize_toggle")
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = if (showCustomize) CyanLaser else TextPrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (showCustomize) "Hide Customize" else "Customize",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (showCustomize) CyanLaser else TextPrimary
                )
            }

            if (hasRecordedTake) {
                OutlinedButton(
                    onClick = onToggleRawCompare,
                    enabled = !isRecording && !isProcessingMaster,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("voiceover_raw_compare_button")
                ) {
                    Icon(
                        Icons.Filled.CompareArrows,
                        contentDescription = null,
                        tint = if (isRawCompareActive) AmberSpeed else EmeraldChroma,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isRawCompareActive) "Raw Mic" else "Studio A/B",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isRawCompareActive) AmberSpeed else EmeraldChroma
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenVoiceStudio,
                enabled = !isRecording && !isProcessingMaster,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("voiceover_open_studio_daw_button")
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = VioletEffect, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Voice DAW",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = VioletEffect
                )
            }
        }

        if (showCustomize) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioCard)
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Auto-Master when recording stops",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                    Switch(
                        checked = autoMasterEnabled,
                        onCheckedChange = onToggleAutoMaster,
                        colors = SwitchDefaults.colors(checkedThumbColor = CyanLaser),
                        modifier = Modifier.testTag("voiceover_auto_master_switch")
                    )
                }

                VoiceoverCustomSlider(
                    label = "Studio Warmth & Body",
                    valueText = "${(studioSettings.warmthSaturation * 100).toInt()}%",
                    value = studioSettings.warmthSaturation,
                    range = 0f..1f,
                    tag = "voiceover_slider_warmth",
                    onChange = { v -> onUpdateSettings { it.copy(warmthSaturation = v) } }
                )
                VoiceoverCustomSlider(
                    label = "Condenser Clarity & Air",
                    valueText = "${(studioSettings.airPresence * 100).toInt()}%",
                    value = studioSettings.airPresence,
                    range = 0f..1f,
                    tag = "voiceover_slider_air",
                    onChange = { v -> onUpdateSettings { it.copy(airPresence = v) } }
                )
                VoiceoverCustomSlider(
                    label = "Background Noise Clean",
                    valueText = "${(studioSettings.noiseReductionAmount * 100).toInt()}%",
                    value = studioSettings.noiseReductionAmount,
                    range = 0f..1f,
                    tag = "voiceover_slider_noise",
                    onChange = { v -> onUpdateSettings { it.copy(noiseReductionAmount = v) } }
                )
                VoiceoverCustomSlider(
                    label = "Studio Compression Punch",
                    valueText = String.format(java.util.Locale.US, "%.1f:1", studioSettings.compRatio),
                    value = studioSettings.compRatio,
                    range = 1f..8f,
                    tag = "voiceover_slider_comp",
                    onChange = { v -> onUpdateSettings { it.copy(compRatio = v) } }
                )
                VoiceoverCustomSlider(
                    label = "Harsh 'S' De-Esser",
                    valueText = "${(studioSettings.deEsserAmount * 100).toInt()}%",
                    value = studioSettings.deEsserAmount,
                    range = 0f..1f,
                    tag = "voiceover_slider_deesser",
                    onChange = { v -> onUpdateSettings { it.copy(deEsserAmount = v) } }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = studioSettings.deReverbEnabled,
                        onClick = { onUpdateSettings { it.copy(deReverbEnabled = !it.deReverbEnabled) } },
                        label = { Text("Room De-Reverb", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("voiceover_dereverb_chip")
                    )
                    FilterChip(
                        selected = studioSettings.hardwareNoiseSuppression,
                        onClick = { onUpdateSettings { it.copy(hardwareNoiseSuppression = !it.hardwareNoiseSuppression) } },
                        label = { Text("Mic Noise Cancel", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("voiceover_hw_ns_chip")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = studioSettings.lowHumCutEnabled,
                        onClick = { onUpdateSettings { it.copy(lowHumCutEnabled = !it.lowHumCutEnabled) } },
                        label = { Text("98Hz Hum Cut", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("voiceover_hum_cut_chip")
                    )
                    FilterChip(
                        selected = studioSettings.autoDuckBgmOnVoiceover,
                        onClick = { onToggleAutoDuckBgm(!studioSettings.autoDuckBgmOnVoiceover) },
                        label = { Text("Auto-Duck BGM", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("voiceover_auto_duck_chip")
                    )
                }

                if (hasRecordedTake) {
                    Button(
                        onClick = onApplyCustomMix,
                        enabled = !isProcessingMaster,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = Color(0xFF041016)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("voiceover_apply_custom_mix_button")
                    ) {
                        Text("Apply Custom Mix to Recorded Voice", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceoverCustomSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    tag: String,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = CyanLaser, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CyanLaser,
                activeTrackColor = CyanLaser,
                inactiveTrackColor = StudioBorder
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
