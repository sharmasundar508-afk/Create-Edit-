package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ai.AiAssetKind
import com.example.ai.AiImageAspectRatio
import com.example.ai.AiImageRequest
import com.example.ai.AiImageStylePreset
import com.example.ai.AiStudioAsset
import com.example.ai.AiStudioEngine
import com.example.ai.AiStudioStorage
import com.example.ai.AiVideoMotionRenderer
import com.example.ai.EmotionalTtsRequest
import com.example.ai.MotionCameraPreset
import com.example.ai.MotionEasingType
import com.example.ai.MotionKeyframePlan
import com.example.ai.TtsEmotion
import com.example.ai.TtsLanguageOption
import com.example.ai.TtsVoicePersona
import com.example.ai.VoiceChangerParams
import com.example.ai.VoiceChangerPreset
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
import com.example.ui.theme.VioletEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class AiStudioTab(val label: String, val icon: ImageVector) {
    VOICE_TTS("Voice TTS", Icons.Filled.RecordVoiceOver),
    TEXT_TO_IMAGE("Text→Img", Icons.Filled.Image),
    TEXT_TO_VIDEO("Text→Vid", Icons.Filled.Movie),
    IMAGE_TO_VIDEO("Img→Vid", Icons.Filled.VideoCall),
    VOICE_CHANGER("Voice FX", Icons.Filled.GraphicEq)
}

@Composable
fun AiStudioScreen(
    selectedClipUriString: String? = null,
    initialTab: AiStudioTab = AiStudioTab.VOICE_TTS,
    onGrabTimelineFrame: suspend () -> Bitmap? = { null },
    onInsertAudioToTimeline: (AiStudioAsset) -> Unit,
    onInsertImageToTimeline: (AiStudioAsset, Boolean) -> Unit, // asPip
    onInsertVideoToTimeline: (AiStudioAsset) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var savedAssets by remember { mutableStateOf<List<AiStudioAsset>>(emptyList()) }
    var isBusy by remember { mutableStateOf(false) }
    var progressText by remember { mutableStateOf("") }
    var statusBanner by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // message to isError

    // Audio preview player
    var playingAssetId by remember { mutableStateOf<String?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopAudioPreview() {
        runCatching { mediaPlayer?.stop(); mediaPlayer?.release() }
        mediaPlayer = null
        playingAssetId = null
    }

    fun toggleAudioPreview(asset: AiStudioAsset) {
        if (playingAssetId == asset.id) {
            stopAudioPreview()
            return
        }
        stopAudioPreview()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(asset.filePath)
                prepare()
                setOnCompletionListener {
                    playingAssetId = null
                    runCatching { release() }
                    mediaPlayer = null
                }
                setOnErrorListener { player, _, _ ->
                    playingAssetId = null
                    runCatching { player.release() }
                    if (mediaPlayer === player) mediaPlayer = null
                    statusBanner = ("Audio preview failed to play." to true)
                    true
                }
                start()
            }
            mediaPlayer = mp
            playingAssetId = asset.id
        }.onFailure {
            statusBanner = ("Could not play audio preview: ${it.localizedMessage}" to true)
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopAudioPreview() }
    }

    LaunchedEffect(Unit) {
        savedAssets = withContext(Dispatchers.IO) { AiStudioStorage.loadAssets(context) }
    }

    // --- Tab 1: Emotional TTS State ---
    var ttsScript by remember {
        mutableStateOf("[cinematic] Welcome to Create Edit Studio. [pause 0.5s] [excited] Let's turn your raw footage into cinema! [breath]")
    }
    var ttsPersona by remember { mutableStateOf(TtsVoicePersona.STUDIO_HOST) }
    var ttsLanguage by remember { mutableStateOf(TtsLanguageOption.AUTO_DETECT) }
    var ttsEmotion by remember { mutableStateOf(TtsEmotion.CINEMATIC) }
    var ttsStability by remember { mutableFloatStateOf(0.65f) }
    var ttsStyle by remember { mutableFloatStateOf(0.60f) }
    var ttsSpeed by remember { mutableFloatStateOf(1.0f) }
    var ttsPitch by remember { mutableFloatStateOf(0f) }

    // --- Tab 2: Text-to-Image State ---
    var imgPrompt by remember { mutableStateOf("") }
    var imgNegPrompt by remember { mutableStateOf("blurry, distorted hands, watermark, low quality") }
    var imgAspect by remember { mutableStateOf(AiImageAspectRatio.VERTICAL) }
    var imgStyle by remember { mutableStateOf(AiImageStylePreset.CINEMATIC) }
    var imgEnhancePrompt by remember { mutableStateOf(false) }
    var imgLockSeed by remember { mutableStateOf(false) }
    var imgSeed by remember { mutableLongStateOf(421889L) }
    var latestImageAsset by remember { mutableStateOf<AiStudioAsset?>(null) }

    // --- Tab 3: Text-to-Video State ---
    var t2vPrompt by remember { mutableStateOf("") }
    var t2vCamera by remember { mutableStateOf(MotionCameraPreset.PUSH_IN) }
    var t2vMood by remember { mutableStateOf("Golden Hour Volumetric") }
    var t2vDurationSec by remember { mutableIntStateOf(4) }
    var t2vAspect by remember { mutableStateOf(AiImageAspectRatio.VERTICAL) }

    // --- Tab 4: Image-to-Video State ---
    var i2vBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var i2vSourceLabel by remember { mutableStateOf("No image selected") }
    var i2vAiDirectorMode by remember { mutableStateOf(true) }
    var i2vMotionPrompt by remember { mutableStateOf("Smooth cinematic push-in with subtle depth drift") }
    var i2vMotionStrength by remember { mutableIntStateOf(6) }
    var i2vSubjectLock by remember { mutableStateOf(true) }
    var i2vDurationSec by remember { mutableIntStateOf(5) }
    var i2vStartZoom by remember { mutableFloatStateOf(1.05f) }
    var i2vEndZoom by remember { mutableFloatStateOf(1.30f) }
    var i2vStartPanX by remember { mutableFloatStateOf(-0.08f) }
    var i2vEndPanX by remember { mutableFloatStateOf(0.08f) }
    var i2vRotationDeg by remember { mutableFloatStateOf(0f) }
    var i2vEasing by remember { mutableStateOf(MotionEasingType.EASE_IN_OUT) }
    var i2vShake by remember { mutableFloatStateOf(0f) }
    var i2vLightLeak by remember { mutableStateOf(false) }

    val i2vPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    }.getOrNull()
                }
                if (bmp != null) {
                    i2vBitmap = bmp
                    i2vSourceLabel = "Gallery Photo (${bmp.width}x${bmp.height})"
                }
            }
        }
    }

    // --- Tab 5: Voice Changer State ---
    var vcSourceUri by remember { mutableStateOf<Uri?>(null) }
    var vcSourceLabel by remember { mutableStateOf("Record mic, pick audio, or use selected clip") }
    var vcPreset by remember { mutableStateOf(VoiceChangerPreset.DEEP_NARRATOR) }
    var vcParams by remember {
        mutableStateOf(
            VoiceChangerParams(
                pitchSemitones = VoiceChangerPreset.DEEP_NARRATOR.pitchSemitones,
                lowDb = VoiceChangerPreset.DEEP_NARRATOR.lowDb,
                midDb = VoiceChangerPreset.DEEP_NARRATOR.midDb,
                highDb = VoiceChangerPreset.DEEP_NARRATOR.highDb,
                reverbMix = VoiceChangerPreset.DEEP_NARRATOR.reverbMix,
                drive = VoiceChangerPreset.DEEP_NARRATOR.drive,
                clarity = VoiceChangerPreset.DEEP_NARRATOR.clarity,
                dryWet = VoiceChangerPreset.DEEP_NARRATOR.dryWet
            )
        )
    }
    var isRecordingMic by remember { mutableStateOf(false) }
    var liveMicLevel by remember { mutableFloatStateOf(0f) }
    var recordJob by remember { mutableStateOf<Job?>(null) }

    val vcAudioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vcSourceUri = uri
            vcSourceLabel = "Picked Audio File"
        }
    }

    fun startMicCapture() {
        if (isRecordingMic) return
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) {
            statusBanner = ("Microphone permission required to record voice." to true)
            return
        }
        isRecordingMic = true
        recordJob = scope.launch(Dispatchers.IO) {
            val sr = 44100
            val minBuf = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
            val recorder = runCatching {
                AudioRecord(MediaRecorder.AudioSource.MIC, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 2)
            }.getOrNull()
            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                withContext(Dispatchers.Main) {
                    isRecordingMic = false
                    statusBanner = ("Unable to access device microphone." to true)
                }
                return@launch
            }
            val collected = ArrayList<Float>(sr * 15)
            val shortBuf = ShortArray(2048)
            try {
                recorder.startRecording()
                while (isActive && isRecordingMic && collected.size < sr * 30) {
                    val read = recorder.read(shortBuf, 0, shortBuf.size)
                    if (read > 0) {
                        var maxAmp = 0f
                        for (i in 0 until read) {
                            val v = shortBuf[i] / 32768f
                            collected.add(v)
                            val a = abs(v)
                            if (a > maxAmp) maxAmp = a
                        }
                        withContext(Dispatchers.Main) { liveMicLevel = maxAmp.coerceIn(0f, 1f) }
                    }
                }
            } finally {
                runCatching { recorder.stop(); recorder.release() }
                if (collected.size > sr / 4) {
                    val rawFile = File(context.cacheDir, "vc_mic_${System.currentTimeMillis()}.wav")
                    AiStudioEngine.writeMonoWav16Bit(rawFile, collected.toFloatArray(), sr)
                    withContext(Dispatchers.Main) {
                        vcSourceUri = Uri.fromFile(rawFile)
                        vcSourceLabel = String.format(Locale.US, "Mic Recording (%.1fs)", collected.size.toFloat() / sr)
                        liveMicLevel = 0f
                        isRecordingMic = false
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        liveMicLevel = 0f
                        isRecordingMic = false
                    }
                }
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startMicCapture()
        else statusBanner = ("Microphone permission denied." to true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorDarkBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("ai_studio_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EditorDarkSurface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(CyanLaser, VioletEffect))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text("Create Edit AI Studio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Voice • Image • Video • Voice FX", style = MaterialTheme.typography.labelSmall, color = CyanLaser)
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(36.dp).testTag("ai_studio_close_button")) {
                Icon(Icons.Filled.Close, contentDescription = "Close AI Studio", tint = TextPrimary)
            }
        }

        // 5-Feature Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EditorDarkSurface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AiStudioTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) CyanLaser.copy(alpha = 0.20f) else EditorDarkCard)
                        .border(1.dp, if (selected) CyanLaser else EditorDarkBorder, RoundedCornerShape(10.dp))
                        .clickable { activeTab = tab; statusBanner = null }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("ai_studio_tab_${tab.name.lowercase()}")
                ) {
                    Icon(tab.icon, contentDescription = null, tint = if (selected) CyanLaser else TextSecondary, modifier = Modifier.size(15.dp))
                    Text(tab.label, fontSize = 11.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) CyanLaser else TextPrimary)
                }
            }
        }

        // Status / Error / Progress Banner
        if (isBusy) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CyanLaser.copy(alpha = 0.14f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CyanLaser)
                Text(progressText.ifBlank { "Working..." }, style = MaterialTheme.typography.labelMedium, color = CyanLaser)
            }
        }
        statusBanner?.let { (msg, isErr) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isErr) RoseTrim.copy(alpha = 0.16f) else EmeraldChroma.copy(alpha = 0.16f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(msg, style = MaterialTheme.typography.labelSmall, color = if (isErr) RoseTrim else EmeraldChroma, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = TextSecondary, modifier = Modifier.size(15.dp).clickable { statusBanner = null })
            }
        }

        // Main Scrollable Workspace
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                AiStudioTab.VOICE_TTS -> {
                    Text("Emotional Voiceover Studio (ElevenLabs-Grade)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                    OutlinedTextField(
                        value = ttsScript,
                        onValueChange = { ttsScript = it },
                        label = { Text("Script with inline tags: [excited] [whisper] [pause 1s] [breath]", color = TextSecondary) },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(12.dp),
                        colors = studioTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("ai_tts_script_input")
                    )

                    // 1-tap inline acting tag chips + Gemini Auto-Emotion Director
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("[excited]", "[cinematic]", "[whisper]", "[sad]", "[angry]", "[pause 1s]", "[breath]").forEach { tag ->
                            Text(
                                text = "+ $tag",
                                fontSize = 10.5.sp,
                                color = AmberSpeed,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(EditorDarkCard)
                                    .border(1.dp, AmberSpeed.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
                                    .clickable { ttsScript = "$ttsScript $tag " }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (isBusy) return@OutlinedButton
                            isBusy = true
                            progressText = "AI Director adding natural emotion & pause tags..."
                            scope.launch {
                                val res = AiStudioEngine.autoTagScriptWithEmotion(ttsScript)
                                isBusy = false
                                res.onSuccess { tagged ->
                                    ttsScript = tagged
                                    statusBanner = ("AI added natural acting & pause tags!" to false)
                                }.onFailure { statusBanner = (it.localizedMessage.orEmpty() to true) }
                            }
                        },
                        enabled = !isBusy && ttsScript.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(36.dp).testTag("ai_tts_auto_tag_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI Auto-Direct Emotions & Pauses", color = CyanLaser, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    // Voice Persona selector
                    Text("Voice Persona", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TtsVoicePersona.entries.forEach { p ->
                            FilterChip(selected = ttsPersona == p, onClick = { ttsPersona = p }, label = { Text(p.label, fontSize = 11.sp) })
                        }
                    }
                    // Language & Default Emotion
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TtsLanguageOption.entries.forEach { lang ->
                            FilterChip(selected = ttsLanguage == lang, onClick = { ttsLanguage = lang }, label = { Text(lang.label, fontSize = 11.sp) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TtsEmotion.entries.forEach { emo ->
                            FilterChip(selected = ttsEmotion == emo, onClick = { ttsEmotion = emo }, label = { Text(emo.label, fontSize = 11.sp) })
                        }
                    }

                    StudioSlider("Stability", "${(ttsStability * 100).roundToInt()}%", ttsStability, 0.1f..1f, CyanLaser) { ttsStability = it }
                    StudioSlider("Style Exaggeration", "${(ttsStyle * 100).roundToInt()}%", ttsStyle, 0f..1f, VioletEffect) { ttsStyle = it }
                    StudioSlider("Speed", String.format(Locale.US, "%.2fx", ttsSpeed), ttsSpeed, 0.5f..1.8f, AmberSpeed) { ttsSpeed = it }
                    StudioSlider("Pitch Shift", "${ttsPitch.roundToInt()} st", ttsPitch, -6f..6f, EmeraldChroma) { ttsPitch = it }

                    Button(
                        onClick = {
                            if (isBusy) return@Button
                            isBusy = true
                            statusBanner = null
                            scope.launch {
                                val res = AiStudioEngine.synthesizeEmotionalTtsToWav(
                                    context = context,
                                    request = EmotionalTtsRequest(
                                        script = ttsScript,
                                        persona = ttsPersona,
                                        language = ttsLanguage,
                                        defaultEmotion = ttsEmotion,
                                        stability = ttsStability,
                                        styleExaggeration = ttsStyle,
                                        speed = ttsSpeed,
                                        pitchShift = ttsPitch
                                    ),
                                    onProgress = { progressText = it }
                                )
                                isBusy = false
                                res.onSuccess { asset ->
                                    savedAssets = AiStudioStorage.loadAssets(context)
                                    statusBanner = ("Voiceover synthesized (${asset.durationMs / 1000.0}s)!" to false)
                                    toggleAudioPreview(asset)
                                }.onFailure { statusBanner = (it.localizedMessage.orEmpty() to true) }
                            }
                        },
                        enabled = !isBusy && ttsScript.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("ai_tts_generate_button")
                    ) {
                        Text("Synthesize Studio Voiceover (48kHz WAV)", fontWeight = FontWeight.Bold)
                    }
                }

                AiStudioTab.TEXT_TO_IMAGE -> {
                    Text("High-Accuracy Text-to-Image (Gemini AI)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                    OutlinedTextField(
                        value = imgPrompt,
                        onValueChange = { imgPrompt = it },
                        label = { Text("Describe exact subject, scene, lighting, camera...", color = TextSecondary) },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(12.dp),
                        colors = studioTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("ai_img_prompt_input")
                    )
                    OutlinedTextField(
                        value = imgNegPrompt,
                        onValueChange = { imgNegPrompt = it },
                        label = { Text("Negative Prompt (Exclude artifacts)", color = TextSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = studioTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (imgEnhancePrompt) "AI Accuracy Enhancer ON" else "Strict Exact Prompt Mode", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Text("Toggle ON to expand details with Gemini, OFF for literal prompt control", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Switch(checked = imgEnhancePrompt, onCheckedChange = { imgEnhancePrompt = it }, colors = SwitchDefaults.colors(checkedTrackColor = CyanLaser))
                    }

                    Text("Aspect Ratio", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AiImageAspectRatio.entries.forEach { r ->
                            FilterChip(selected = imgAspect == r, onClick = { imgAspect = r }, label = { Text(r.label, fontSize = 11.sp) })
                        }
                    }

                    Text("Style Preset", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AiImageStylePreset.entries.forEach { st ->
                            FilterChip(selected = imgStyle == st, onClick = { imgStyle = st }, label = { Text(st.label, fontSize = 11.sp) })
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Seed: $imgSeed", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Lock Seed", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Switch(checked = imgLockSeed, onCheckedChange = { imgLockSeed = it })
                        }
                    }

                    Button(
                        onClick = {
                            if (isBusy) return@Button
                            isBusy = true
                            statusBanner = null
                            if (!imgLockSeed) imgSeed = System.currentTimeMillis() % 1_000_000L
                            scope.launch {
                                val res = AiStudioEngine.generateHighAccuracyImage(
                                    context = context,
                                    request = AiImageRequest(
                                        prompt = imgPrompt,
                                        negativePrompt = imgNegPrompt,
                                        aspectRatio = imgAspect,
                                        style = imgStyle,
                                        enhancePromptWithAi = imgEnhancePrompt,
                                        seed = imgSeed
                                    ),
                                    onProgress = { progressText = it }
                                )
                                isBusy = false
                                res.onSuccess { asset ->
                                    latestImageAsset = asset
                                    savedAssets = AiStudioStorage.loadAssets(context)
                                    statusBanner = ("Generated ${asset.width}x${asset.height} image!" to false)
                                }.onFailure { statusBanner = (it.localizedMessage.orEmpty() to true) }
                            }
                        },
                        enabled = !isBusy && imgPrompt.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("ai_img_generate_button")
                    ) {
                        Text("Generate High-Accuracy Image", fontWeight = FontWeight.Bold)
                    }

                    latestImageAsset?.let { latest ->
                        val bmp = rememberAsyncScaledBitmap(latest.filePath, maxDimPx = 1080)
                        if (bmp != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(EditorDarkSurface)
                                    .border(1.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = latest.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(10.dp))
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { onInsertImageToTimeline(latest, false) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
                                        modifier = Modifier.weight(1f).height(36.dp)
                                    ) { Text("+ Main Clip", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    OutlinedButton(
                                        onClick = { onInsertImageToTimeline(latest, true) },
                                        modifier = Modifier.weight(1f).height(36.dp)
                                    ) { Text("+ PiP Overlay", fontSize = 11.sp, color = CyanLaser) }
                                }
                            }
                        }
                    }
                }

                AiStudioTab.TEXT_TO_VIDEO -> {
                    Text("High-Accuracy Text-to-Video (AI Cinema MP4)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                    OutlinedTextField(
                        value = t2vPrompt,
                        onValueChange = { t2vPrompt = it },
                        label = { Text("Scene, subject & action description...", color = TextSecondary) },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(12.dp),
                        colors = studioTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("ai_t2v_prompt_input")
                    )

                    Text("Camera Movement Preset", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MotionCameraPreset.entries.forEach { cam ->
                            FilterChip(selected = t2vCamera == cam, onClick = { t2vCamera = cam }, label = { Text(cam.label, fontSize = 11.sp) })
                        }
                    }

                    Text("Lighting & Mood", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Golden Hour Volumetric", "Neon Cyberpunk Rain", "Moody Film Noir", "Clean Studio Daylight", "Epic Sci-Fi Glow").forEach { mood ->
                            FilterChip(selected = t2vMood == mood, onClick = { t2vMood = mood }, label = { Text(mood, fontSize = 11.sp) })
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AiImageAspectRatio.entries.forEach { r ->
                            FilterChip(selected = t2vAspect == r, onClick = { t2vAspect = r }, label = { Text(r.label, fontSize = 11.sp) })
                        }
                    }

                    StudioSlider("Clip Duration", "${t2vDurationSec}s", t2vDurationSec.toFloat(), 2f..12f, AmberSpeed) {
                        t2vDurationSec = it.roundToInt().coerceIn(2, 12)
                    }

                    Button(
                        onClick = {
                            if (isBusy) return@Button
                            isBusy = true
                            statusBanner = null
                            scope.launch {
                                val res = AiVideoMotionRenderer.generateTextToVideo(
                                    context = context,
                                    subjectPrompt = t2vPrompt,
                                    cameraPreset = t2vCamera,
                                    lightingMood = t2vMood,
                                    durationSec = t2vDurationSec,
                                    aspectRatio = t2vAspect,
                                    onProgress = { progressText = it }
                                )
                                isBusy = false
                                res.onSuccess { asset ->
                                    savedAssets = AiStudioStorage.loadAssets(context)
                                    statusBanner = ("Rendered ${asset.durationMs / 1000}s H.264 MP4! Tap '+ Timeline' below." to false)
                                }.onFailure { statusBanner = (it.localizedMessage.orEmpty() to true) }
                            }
                        },
                        enabled = !isBusy && t2vPrompt.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("ai_t2v_generate_button")
                    ) {
                        Text("Generate Cinematic H.264 MP4 Clip", fontWeight = FontWeight.Bold)
                    }
                }

                AiStudioTab.IMAGE_TO_VIDEO -> {
                    Text("Image-to-Video Animator (AI Smart Director + Precision Keyframe)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { i2vPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(38.dp).testTag("ai_i2v_pick_photo")
                        ) { Text("Pick Photo", color = CyanLaser, fontSize = 11.5.sp) }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val bmp = onGrabTimelineFrame()
                                    if (bmp != null) {
                                        i2vBitmap = bmp
                                        i2vSourceLabel = "Timeline Frame (${bmp.width}x${bmp.height})"
                                    } else {
                                        statusBanner = ("Add a clip to the timeline first to grab a frame." to true)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(38.dp).testTag("ai_i2v_grab_frame")
                        ) { Text("Grab Timeline Frame", color = AmberSpeed, fontSize = 11.5.sp) }
                    }

                    i2vBitmap?.let { bmp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(EditorDarkSurface)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Source frame",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))
                            )
                            Text(i2vSourceLabel, style = MaterialTheme.typography.labelMedium, color = EmeraldChroma)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = i2vAiDirectorMode,
                            onClick = { i2vAiDirectorMode = true },
                            label = { Text("Mode A: AI Smart Director", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = !i2vAiDirectorMode,
                            onClick = { i2vAiDirectorMode = false },
                            label = { Text("Mode B: Pro Precision", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (i2vAiDirectorMode) {
                        OutlinedTextField(
                            value = i2vMotionPrompt,
                            onValueChange = { i2vMotionPrompt = it },
                            label = { Text("Motion direction (camera sweep, drama, speed...)", color = TextSecondary) },
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            colors = studioTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        StudioSlider("Motion Strength", "$i2vMotionStrength / 10", i2vMotionStrength.toFloat(), 1f..10f, CyanLaser) {
                            i2vMotionStrength = it.roundToInt().coerceIn(1, 10)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Subject Lock (Prevent drift)", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Switch(checked = i2vSubjectLock, onCheckedChange = { i2vSubjectLock = it }, colors = SwitchDefaults.colors(checkedTrackColor = CyanLaser))
                        }
                    } else {
                        StudioSlider("Start Zoom", String.format(Locale.US, "%.2fx", i2vStartZoom), i2vStartZoom, 1.0f..1.6f, CyanLaser) { i2vStartZoom = it }
                        StudioSlider("End Zoom", String.format(Locale.US, "%.2fx", i2vEndZoom), i2vEndZoom, 1.0f..1.6f, CyanLaser) { i2vEndZoom = it }
                        StudioSlider("Start Pan X", String.format(Locale.US, "%.2f", i2vStartPanX), i2vStartPanX, -0.22f..0.22f, AmberSpeed) { i2vStartPanX = it }
                        StudioSlider("End Pan X", String.format(Locale.US, "%.2f", i2vEndPanX), i2vEndPanX, -0.22f..0.22f, AmberSpeed) { i2vEndPanX = it }
                        StudioSlider("End Rotation", "${i2vRotationDeg.roundToInt()}°", i2vRotationDeg, -12f..12f, VioletEffect) { i2vRotationDeg = it }
                        StudioSlider("Handheld Shake", "${(i2vShake * 100).roundToInt()}%", i2vShake, 0f..0.4f, RoseTrim) { i2vShake = it }
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MotionEasingType.entries.forEach { e ->
                                FilterChip(selected = i2vEasing == e, onClick = { i2vEasing = e }, label = { Text(e.label, fontSize = 11.sp) })
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Cinematic Warm Light Leak", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Switch(checked = i2vLightLeak, onCheckedChange = { i2vLightLeak = it })
                        }
                    }

                    StudioSlider("Duration", "${i2vDurationSec}s", i2vDurationSec.toFloat(), 2f..15f, EmeraldChroma) {
                        i2vDurationSec = it.roundToInt().coerceIn(2, 15)
                    }

                    Button(
                        onClick = {
                            val bmp = i2vBitmap ?: return@Button
                            if (isBusy) return@Button
                            isBusy = true
                            statusBanner = null
                            scope.launch {
                                val targetRatio = if (bmp.width > bmp.height) AiImageAspectRatio.LANDSCAPE else AiImageAspectRatio.VERTICAL
                                val plan = if (i2vAiDirectorMode) {
                                    progressText = "Gemini Vision planning optimal camera motion..."
                                    AiVideoMotionRenderer.planSmartMotionFromImage(
                                        bitmap = bmp,
                                        motionPrompt = i2vMotionPrompt,
                                        motionStrength = i2vMotionStrength,
                                        subjectLock = i2vSubjectLock,
                                        durationSec = i2vDurationSec,
                                        aspectRatio = targetRatio
                                    )
                                } else {
                                    MotionKeyframePlan(
                                        durationSec = i2vDurationSec,
                                        startZoom = i2vStartZoom,
                                        endZoom = i2vEndZoom,
                                        startPanX = i2vStartPanX,
                                        endPanX = i2vEndPanX,
                                        endRotationDeg = i2vRotationDeg,
                                        easing = i2vEasing,
                                        cameraShake = i2vShake,
                                        lightLeak = i2vLightLeak,
                                        aspectRatio = targetRatio
                                    )
                                }
                                val res = AiVideoMotionRenderer.renderBitmapToMotionMp4(
                                    context = context,
                                    sourceBitmap = bmp,
                                    plan = plan,
                                    title = "Animated: ${i2vSourceLabel.take(22)}",
                                    promptSummary = if (i2vAiDirectorMode) i2vMotionPrompt else "Pro Precision Keyframe ${i2vDurationSec}s",
                                    onProgress = { progressText = it }
                                )
                                isBusy = false
                                res.onSuccess { asset ->
                                    savedAssets = AiStudioStorage.loadAssets(context)
                                    statusBanner = ("Encoded ${asset.durationMs / 1000}s motion MP4! Tap '+ Timeline' below." to false)
                                }.onFailure { statusBanner = (it.localizedMessage.orEmpty() to true) }
                            }
                        },
                        enabled = !isBusy && i2vBitmap != null,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("ai_i2v_render_button")
                    ) {
                        Text("Render Smooth H.264 MP4 Video", fontWeight = FontWeight.Bold)
                    }
                }

                AiStudioTab.VOICE_CHANGER -> {
                    Text("Studio Voice Changer (48kHz Real PCM DSP)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                if (isRecordingMic) {
                                    isRecordingMic = false
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) startMicCapture() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecordingMic) RoseTrim else EmeraldChroma,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).height(38.dp).testTag("ai_vc_record_button")
                        ) {
                            Icon(if (isRecordingMic) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRecordingMic) "Stop Rec" else "Record Mic", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { vcAudioPicker.launch(arrayOf("audio/*")) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(38.dp)
                        ) { Text("Pick Audio", fontSize = 11.sp, color = CyanLaser) }
                        if (!selectedClipUriString.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    vcSourceUri = Uri.parse(selectedClipUriString)
                                    vcSourceLabel = "Selected Timeline Clip Audio"
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f).height(38.dp)
                            ) { Text("Clip Audio", fontSize = 11.sp, color = AmberSpeed) }
                        }
                    }

                    // Live Mic Level Bar & Active Source Label
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(EditorDarkSurface)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(vcSourceLabel, style = MaterialTheme.typography.labelSmall, color = CyanLaser, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (isRecordingMic) {
                            Box(
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(EditorDarkCard)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(liveMicLevel.coerceIn(0.08f, 1f))
                                        .height(8.dp)
                                        .background(RoseTrim)
                                )
                            }
                        }
                    }

                    Text("Studio Character Presets", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VoiceChangerPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = vcPreset == preset,
                                onClick = {
                                    vcPreset = preset
                                    vcParams = VoiceChangerParams(
                                        pitchSemitones = preset.pitchSemitones,
                                        lowDb = preset.lowDb,
                                        midDb = preset.midDb,
                                        highDb = preset.highDb,
                                        reverbMix = preset.reverbMix,
                                        drive = preset.drive,
                                        clarity = preset.clarity,
                                        dryWet = preset.dryWet
                                    )
                                },
                                label = { Text(preset.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    StudioSlider("Pitch / Formant", "${vcParams.pitchSemitones.roundToInt()} st", vcParams.pitchSemitones, -12f..12f, CyanLaser) {
                        vcParams = vcParams.copy(pitchSemitones = it)
                    }
                    StudioSlider("Bass EQ (Low)", "${vcParams.lowDb.roundToInt()} dB", vcParams.lowDb, -10f..10f, AmberSpeed) {
                        vcParams = vcParams.copy(lowDb = it)
                    }
                    StudioSlider("Presence EQ (Mid)", "${vcParams.midDb.roundToInt()} dB", vcParams.midDb, -10f..10f, EmeraldChroma) {
                        vcParams = vcParams.copy(midDb = it)
                    }
                    StudioSlider("Air / Clarity (High)", "${vcParams.highDb.roundToInt()} dB", vcParams.highDb, -10f..10f, VioletEffect) {
                        vcParams = vcParams.copy(highDb = it)
                    }
                    StudioSlider("Hall Reverb", "${(vcParams.reverbMix * 100).roundToInt()}%", vcParams.reverbMix, 0f..0.75f, CyanLaser) {
                        vcParams = vcParams.copy(reverbMix = it)
                    }
                    StudioSlider("Drive / Robot FX", "${(vcParams.drive * 100).roundToInt()}%", vcParams.drive, 0f..0.85f, RoseTrim) {
                        vcParams = vcParams.copy(drive = it)
                    }
                    StudioSlider("Dry / Wet Mix", "${(vcParams.dryWet * 100).roundToInt()}%", vcParams.dryWet, 0f..1f, AmberSpeed) {
                        vcParams = vcParams.copy(dryWet = it)
                    }

                    Button(
                        onClick = {
                            val src = vcSourceUri ?: return@Button
                            if (isBusy) return@Button
                            isBusy = true
                            progressText = "Applying 48kHz PCM DSP chain..."
                            statusBanner = null
                            scope.launch {
                                val res = AiStudioEngine.transformAudioFileWithVoiceChanger(
                                    context = context,
                                    sourceUri = src,
                                    title = "Voice FX: ${vcPreset.label}",
                                    params = vcParams
                                )
                                isBusy = false
                                res.onSuccess { asset ->
                                    savedAssets = AiStudioStorage.loadAssets(context)
                                    statusBanner = ("Voice transformed! Playing preview..." to false)
                                    toggleAudioPreview(asset)
                                }.onFailure { statusBanner = (it.localizedMessage.orEmpty() to true) }
                            }
                        },
                        enabled = !isBusy && vcSourceUri != null && !isRecordingMic,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("ai_vc_apply_button")
                    ) {
                        Text("Transform Voice (48kHz Studio WAV)", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Persistent Saved AI Assets Gallery (All Generated Voice / Image / Video / Voice FX)
            Spacer(Modifier.height(6.dp))
            Text(
                "Saved AI Studio Assets (${savedAssets.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            if (savedAssets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EditorDarkSurface)
                        .border(1.dp, EditorDarkBorder, RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Generated voices, images & videos are saved here automatically for 1-tap Timeline insertion.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            } else {
                savedAssets.take(15).forEach { asset ->
                    AiAssetHistoryRow(
                        asset = asset,
                        isPlayingAudio = playingAssetId == asset.id,
                        onPlayAudio = { toggleAudioPreview(asset) },
                        onAddToTimeline = {
                            when (asset.kind) {
                                AiAssetKind.TTS_AUDIO, AiAssetKind.VOICE_FX -> onInsertAudioToTimeline(asset)
                                AiAssetKind.IMAGE -> onInsertImageToTimeline(asset, false)
                                AiAssetKind.VIDEO -> onInsertVideoToTimeline(asset)
                            }
                            statusBanner = ("Added '${asset.title}' directly to Timeline!" to false)
                        },
                        onDownload = {
                            scope.launch {
                                val res = withContext(Dispatchers.IO) { AiStudioStorage.exportToDeviceGallery(context, asset) }
                                res.onSuccess { msg -> statusBanner = (msg to false) }
                                    .onFailure { err -> statusBanner = (err.localizedMessage.orEmpty() to true) }
                            }
                        },
                        onDelete = {
                            if (playingAssetId == asset.id) stopAudioPreview()
                            savedAssets = AiStudioStorage.deleteAsset(context, asset.id)
                        }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AiAssetHistoryRow(
    asset: AiStudioAsset,
    isPlayingAudio: Boolean,
    onPlayAudio: () -> Unit,
    onAddToTimeline: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = when (asset.kind) {
        AiAssetKind.TTS_AUDIO -> EmeraldChroma
        AiAssetKind.VOICE_FX -> AmberSpeed
        AiAssetKind.IMAGE -> CyanLaser
        AiAssetKind.VIDEO -> VioletEffect
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(EditorDarkSurface)
            .border(1.dp, EditorDarkBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (asset.kind == AiAssetKind.IMAGE) {
            val thumb = rememberAsyncScaledBitmap(asset.filePath, maxDimPx = 192)
            if (thumb != null) {
                Image(
                    bitmap = thumb.asImageBitmap(),
                    contentDescription = asset.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .clickable(enabled = asset.kind == AiAssetKind.TTS_AUDIO || asset.kind == AiAssetKind.VOICE_FX) { onPlayAudio() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        asset.kind == AiAssetKind.VIDEO -> Icons.Filled.Movie
                        isPlayingAudio -> Icons.Filled.Stop
                        else -> Icons.Filled.PlayArrow
                    },
                    contentDescription = "Preview",
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    asset.kind.label,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnAccentInk,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(accent)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
                Text(asset.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(asset.promptSummary, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Button(
            onClick = onAddToTimeline,
            colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.height(30.dp).testTag("ai_asset_add_timeline_${asset.id}")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(13.dp))
            Text("Timeline", fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        IconButton(onClick = onDownload, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Filled.Download, contentDescription = "Save to gallery", tint = TextSecondary, modifier = Modifier.size(17.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete asset", tint = RoseTrim, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun StudioSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = EditorDarkCard),
            modifier = Modifier.height(28.dp)
        )
    }
}

@Composable
private fun studioTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = EditorDarkCard,
    unfocusedContainerColor = EditorDarkCard,
    focusedBorderColor = CyanLaser,
    unfocusedBorderColor = EditorDarkBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)

@Composable
private fun rememberAsyncScaledBitmap(filePath: String, maxDimPx: Int): android.graphics.Bitmap? {
    val state = androidx.compose.runtime.produceState<android.graphics.Bitmap?>(initialValue = null, key1 = filePath, key2 = maxDimPx) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(filePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                while (bounds.outWidth / sample > maxDimPx || bounds.outHeight / sample > maxDimPx) sample *= 2
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeFile(filePath, opts)
            }.getOrNull()
        }
    }
    return state.value
}

