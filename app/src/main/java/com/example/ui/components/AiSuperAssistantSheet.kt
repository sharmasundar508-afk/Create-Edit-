package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiSuperAssistantEngine
import com.example.ai.AssistantChatMessage
import com.example.ai.AssistantOperatingMode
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
fun AiSuperAssistantSheet(
    projectContextSummary: String,
    onClose: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onAddReplyAsCaptions: (String) -> Unit
) {
    BackHandler { onClose() }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var messages by remember {
        mutableStateOf(
            listOf(
                AssistantChatMessage(
                    isUser = false,
                    text = "Welcome to Create Edit AI Super-Assistant.\n\nAsk anything — I auto-route across Research, Senior Coding, Deep Multimodal Vision Analysis, and Viral Video Scriptwriting in English, Hindi, or Hinglish.\n\nNeed to generate images, videos, or AI voiceovers? Use the dedicated AI Studio tab!",
                    detectedMode = AssistantOperatingMode.CREATIVE
                )
            )
        )
    }
    var inputText by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isStreaming by remember { mutableStateOf(false) }
    var streamingText by remember { mutableStateOf("") }
    var activeMode by remember { mutableStateOf(AssistantOperatingMode.CREATIVE) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    }.getOrNull()
                }
                attachedBitmap = bmp
            }
        }
    }

    LaunchedEffect(messages.size, streamingText.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem((messages.size + if (isStreaming) 1 else 0).coerceAtLeast(0))
        }
    }

    fun sendQuery(rawQuery: String) {
        val query = rawQuery.trim()
        if ((query.isEmpty() && attachedBitmap == null) || isStreaming) return
        val mode = AiSuperAssistantEngine.classifyMode(query, attachedBitmap != null)
        activeMode = mode
        errorMessage = null

        val userMsg = AssistantChatMessage(
            isUser = true,
            text = query.ifBlank { "Analyze the attached image." },
            detectedMode = mode,
            hasAttachment = attachedBitmap != null
        )
        val historySnapshot = messages
        val bmpToSend = attachedBitmap
        messages = messages + userMsg
        inputText = ""
        attachedBitmap = null

        // Strict Exclusion Guard: never generate images/videos inside chat — redirect to AI Studio
        if (bmpToSend == null && AiSuperAssistantEngine.isMediaGenerationRequest(query)) {
            messages = messages + AssistantChatMessage(
                isUser = false,
                text = "Media generation (images, videos, and AI voiceovers) is handled in our dedicated **AI Studio** workspace so you get studio presets, resolution controls, and 1-tap Timeline insertion.\n\nTap **Open AI Studio** below to create it right now!",
                detectedMode = AssistantOperatingMode.CREATIVE,
                isMediaRedirect = true
            )
            return
        }

        isStreaming = true
        streamingText = ""
        scope.launch {
            val enrichedPrompt = if (projectContextSummary.isNotBlank() && historySnapshot.size <= 1) {
                "[Active Editor Project Context: $projectContextSummary]\n\n$query"
            } else query

            val res = AiSuperAssistantEngine.streamReply(
                history = historySnapshot.filter { it.id != messages.firstOrNull()?.id },
                userMessage = enrichedPrompt,
                attachedImage = bmpToSend,
                onPartialText = { partial ->
                    scope.launch(Dispatchers.Main) { streamingText = partial }
                }
            )
            isStreaming = false
            res.onSuccess { fullReply ->
                val needsRedirect = fullReply.contains("AI Studio", ignoreCase = true) &&
                    (query.contains("image", true) || query.contains("video", true))
                messages = messages + AssistantChatMessage(
                    isUser = false,
                    text = fullReply,
                    detectedMode = mode,
                    isMediaRedirect = needsRedirect
                )
                streamingText = ""
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "AI Assistant request failed. Please retry."
                streamingText = ""
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorDarkBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("ai_super_assistant_screen")
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EditorDarkSurface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFA855F7), CyanLaser))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text("AI Super-Assistant", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Mode: ${activeMode.label} • Auto-Routing", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD8B4FE))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        messages = messages.take(1)
                        errorMessage = null
                    },
                    modifier = Modifier.size(36.dp).testTag("ai_assistant_clear_button")
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear chat", tint = TextSecondary, modifier = Modifier.size(19.dp))
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(36.dp).testTag("ai_assistant_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close AI Assistant", tint = TextPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Quick Starter Prompts Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "Write a viral 30s Hindi/Hinglish Reels script with hooks" to "Viral Script",
                "Give me 5 cinematic color grading tips for night vlog footage" to "Color Research",
                "Write a Kotlin coroutine debounce helper with clean error handling" to "Senior Coder",
                "Suggest pacing, B-roll & sound effects for my current project" to "Project Coach"
            ).forEach { (prompt, chipLabel) ->
                Text(
                    text = chipLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanLaser,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(EditorDarkCard)
                        .border(1.dp, CyanLaser.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .clickable { sendQuery(prompt) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Chat Messages Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                AssistantBubbleCard(
                    message = msg,
                    onCopy = { clipboard.setText(AnnotatedString(msg.text)) },
                    onOpenAiStudio = onOpenAiStudio,
                    onAddAsCaptions = { onAddReplyAsCaptions(msg.text) }
                )
            }
            if (isStreaming) {
                item(key = "streaming_bubble") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(EditorDarkSurface)
                            .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = CyanLaser)
                            Text("Thinking (${activeMode.label})...", style = MaterialTheme.typography.labelSmall, color = CyanLaser)
                        }
                        if (streamingText.isNotBlank()) {
                            Text(streamingText, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            }
            errorMessage?.let { err ->
                item(key = "error_banner") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RoseTrim.copy(alpha = 0.14f))
                            .border(1.dp, RoseTrim, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = RoseTrim)
                    }
                }
            }
        }

        // Attached Image Preview Chip
        attachedBitmap?.let { bmp ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EditorDarkSurface)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val img = remember(bmp) { bmp.asImageBitmap() }
                Image(
                    bitmap = img,
                    contentDescription = "Attached image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                )
                Text("Image ready for multimodal vision analysis", style = MaterialTheme.typography.labelSmall, color = CyanLaser, modifier = Modifier.weight(1f))
                IconButton(onClick = { attachedBitmap = null }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove attachment", tint = TextSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Bottom Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EditorDarkSurface)
                .border(0.8.dp, EditorDarkBorder)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(EditorDarkCard)
                    .testTag("ai_assistant_attach_image_button")
            ) {
                Icon(Icons.Filled.AttachFile, contentDescription = "Attach image for vision analysis", tint = CyanLaser, modifier = Modifier.size(19.dp))
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask research, code, scripts, or attach photo...", color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = EditorDarkCard,
                    unfocusedContainerColor = EditorDarkCard,
                    focusedBorderColor = CyanLaser,
                    unfocusedBorderColor = EditorDarkBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.weight(1f).testTag("ai_assistant_input")
            )

            IconButton(
                onClick = { sendQuery(inputText) },
                enabled = !isStreaming && (inputText.isNotBlank() || attachedBitmap != null),
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (!isStreaming && (inputText.isNotBlank() || attachedBitmap != null)) CyanLaser else EditorDarkCard)
                    .testTag("ai_assistant_send_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message",
                    tint = if (!isStreaming && (inputText.isNotBlank() || attachedBitmap != null)) OnAccentInk else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AssistantBubbleCard(
    message: AssistantChatMessage,
    onCopy: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onAddAsCaptions: () -> Unit
) {
    val bg = if (message.isUser) Color(0xFF1A2A40) else EditorDarkSurface
    val borderColor = if (message.isUser) CyanLaser.copy(alpha = 0.4f) else EditorDarkBorder

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (message.isUser) 36.dp else 0.dp,
                end = if (message.isUser) 0.dp else 18.dp
            )
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!message.isUser) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message.detectedMode.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8B4FE),
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFFA855F7).copy(alpha = 0.18f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy response",
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onCopy)
                    )
                    Icon(
                        imageVector = Icons.Filled.Subtitles,
                        contentDescription = "Insert as timeline title",
                        tint = AmberSpeed,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onAddAsCaptions)
                    )
                }
            }
        }

        Text(
            text = message.text,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            color = TextPrimary
        )

        if (message.isMediaRedirect) {
            Button(
                onClick = onOpenAiStudio,
                colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(38.dp).testTag("ai_assistant_open_studio_redirect")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open AI Studio (Generate Image / Video / Voice)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}
