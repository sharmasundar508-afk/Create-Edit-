package com.example.ai

import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.Locale
import java.util.UUID

enum class AssistantOperatingMode(val id: String, val label: String) {
    RESEARCH("research", "Research & Citations"),
    CODER("coder", "Senior Coder"),
    ANALYST("analyst", "Deep Analyst"),
    CREATIVE("creative", "Creative Partner")
}

data class AssistantChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val detectedMode: AssistantOperatingMode = AssistantOperatingMode.CREATIVE,
    val hasAttachment: Boolean = false,
    val isMediaRedirect: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Autonomous AI Super-Assistant Engine powered exclusively by Firebase AI Logic (`Firebase.ai`).
 * Combines Research, Senior Coding, Deep Multimodal Analysis, and Creative Scriptwriting
 * with automatic mode routing, language mirroring, and strict media-generation exclusion.
 */
object AiSuperAssistantEngine {

    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

    private val SYSTEM_INSTRUCTION = """
        You are the Autonomous AI Super-Assistant inside Create Edit — an advanced multi-domain AI combining a Perplexity-level Researcher, a Claude-level Senior Software Architect, a Gemini-level Deep Multimodal Analyst, and a ChatGPT-level Creative Director & Video Scriptwriter.

        CORE RULES:
        1. AUTOMATIC MODE ROUTING (never ask the user to pick a mode):
           - Research / Facts / News / Comparisons -> Give a crisp direct answer first, structured bullet takeaways, comparison tables where useful, and clearly mark confidence/sources.
           - Code / Debugging / Architecture -> Give complete, clean, production-ready code with zero placeholder omissions, brief root-cause diagnosis, and edge-case notes.
           - Deep Multimodal Analysis (Images / Screenshots / Long Docs) -> Synthesize patterns, exact numbers, visual hierarchy, and actionable creator/engineering recommendations.
           - Creative Writing / Viral Video Scripts / Captions / Hooks -> Write punchy, natural human-sounding scripts, hooks, titles, and scene-by-scene storyboards without robotic filler.
        2. ${LanguageDetector.buildAutoLanguageSystemRule()}
        3. STRICT EXCLUSION RULE (NO MEDIA GENERATION):
           - You are strictly a text, code, research, and analysis assistant. NEVER claim to generate, draw, or render images or videos inside this chat.
           - If the user asks to generate/create/draw/animate an image or video, politely explain in 1-2 short sentences (in the user's exact language!) that media generation is handled by the dedicated AI Studio tab, and tell them to tap the "Open AI Studio" button right below.
        4. CONCISE, HIGH-SIGNAL STRUCTURE:
           - Start directly with the answer (skip fluff like "Great question!"). End complex answers with 1-2 crisp proactive next-step suggestions.
    """.trimIndent()

    private val primaryModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_MODEL,
            systemInstruction = content { text(SYSTEM_INSTRUCTION) },
            generationConfig = generationConfig {
                temperature = 0.65f
                maxOutputTokens = 2048
                thinkingConfig = ThinkingConfig.Builder()
                    .setThinkingLevel(ThinkingLevel.LOW)
                    .build()
            }
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = FALLBACK_MODEL,
            systemInstruction = content { text(SYSTEM_INSTRUCTION) },
            generationConfig = generationConfig {
                temperature = 0.65f
                maxOutputTokens = 2048
                thinkingConfig = ThinkingConfig.Builder()
                    .setThinkingLevel(ThinkingLevel.MINIMAL)
                    .build()
            }
        )
    }

    /**
     * Pure Kotlin intent classifier for automatic operating-mode UI badge routing.
     */
    fun classifyMode(userQuery: String, hasImageAttachment: Boolean = false): AssistantOperatingMode {
        val q = userQuery.lowercase(Locale.US)
        if (hasImageAttachment || q.contains("analyze") || q.contains("summarize") || q.contains("extract") || q.contains("audit") || q.contains("review this")) {
            return AssistantOperatingMode.ANALYST
        }
        val codeKeywords = listOf("code", "kotlin", "python", "javascript", "bug", "error", "stacktrace", "crash", "sql", "regex", "function", "api", "compose", "gradle", "debug", "refactor")
        if (codeKeywords.any { q.contains(it) }) {
            return AssistantOperatingMode.CODER
        }
        val researchKeywords = listOf("compare", "vs", "latest", "research", "fact", "statistics", "explain", "difference between", "how does", "why does", "best camera", "citation", "source")
        if (researchKeywords.any { q.contains(it) }) {
            return AssistantOperatingMode.RESEARCH
        }
        return AssistantOperatingMode.CREATIVE
    }

    /**
     * Strict exclusion guard: detects when the user asks to generate/draw/render an image or video
     * so the UI cleanly routes them to AI Studio without generating media in chat.
     */
    fun isMediaGenerationRequest(userQuery: String): Boolean {
        val q = userQuery.lowercase(Locale.US)
        val verbs = listOf(
            "generate ", "create ", "draw ", "make ", "render ", "animate ",
            "banao", "bana do", "banakar do", "banabo", "baniye", "banau",
            "बनाओ", "बना दो", "তৈরি", "বানাও", "বানায়ে"
        )
        val mediaNouns = listOf(
            "image", "picture", "photo", "logo", "poster", "thumbnail image", "video", "clip",
            "reel video", "animation", "tasveer", "chitra", "voiceover", "voice over", "audio", "tts",
            "फोटो", "वीडियो", "इमेज", "छवि", "ছবি", "ভিডিও", "অডিও"
        )
        val hasVerb = verbs.any { q.contains(it) }
        val hasNoun = mediaNouns.any { q.contains(it) }
        val isScriptOrIdea = q.contains("script") || q.contains("idea") || q.contains("prompt") ||
            q.contains("caption") || q.contains("title") || q.contains("hook") || q.contains("plan") ||
            q.contains("स्क्रिप्ट") || q.contains("স্ক্রিপ্ট")
        return hasVerb && hasNoun && !isScriptOrIdea
    }

    private fun isFailoverEligible(e: Throwable): Boolean = when (e) {
        is TimeoutCancellationException,
        is QuotaExceededException,
        is RequestTimeoutException -> true
        is ServerException -> {
            val msg = e.message.orEmpty()
            "429" in msg || "503" in msg || "504" in msg || "overloaded" in msg.lowercase(Locale.US)
        }
        else -> false
    }

    suspend fun streamReply(
        history: List<AssistantChatMessage>,
        userMessage: String,
        attachedImage: Bitmap? = null,
        onPartialText: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val trimmed = userMessage.trim()
        if (trimmed.isEmpty() && attachedImage == null) {
            return@withContext Result.failure(IllegalArgumentException("Enter a message or attach an image."))
        }

        val detectedLang = LanguageDetector.detect(trimmed)
        val langAwareMessage = if (trimmed.isNotEmpty()) {
            "[Language Rule: ${detectedLang.replyDirective}]\n\n$trimmed"
        } else {
            trimmed
        }
        val scaledBitmap = attachedImage?.let { scaleDownForUpload(it, 1024) }
        val contents = buildConversationContents(history, langAwareMessage, scaledBitmap)

        // Primary attempt (gemini-4-hydrogen, 25s timeout)
        val primaryBuffer = StringBuilder()
        var shouldFallback = false
        try {
            withTimeout(25_000L) {
                primaryModel.generateContentStream(contents).collect { chunk ->
                    chunk.text?.let { delta ->
                        primaryBuffer.append(delta)
                        onPartialText(primaryBuffer.toString())
                    }
                }
            }
            val result = primaryBuffer.toString().trim()
            if (result.isNotEmpty()) return@withContext Result.success(result)
            shouldFallback = true
        } catch (e: TimeoutCancellationException) {
            if (primaryBuffer.isNotBlank()) return@withContext Result.success(primaryBuffer.toString().trim())
            shouldFallback = true
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            throw e
        } catch (e: Throwable) {
            if (isFailoverEligible(e) && primaryBuffer.isBlank()) {
                shouldFallback = true
            } else {
                return@withContext Result.failure(e)
            }
        }

        if (!shouldFallback) {
            return@withContext Result.failure(IllegalStateException("Assistant could not generate a reply."))
        }

        // Fallback attempt (gemini-3.5-flash-lite, 35s timeout)
        val fallbackBuffer = StringBuilder()
        try {
            withTimeout(35_000L) {
                fallbackModel.generateContentStream(contents).collect { chunk ->
                    chunk.text?.let { delta ->
                        fallbackBuffer.append(delta)
                        onPartialText(fallbackBuffer.toString())
                    }
                }
            }
            val result = fallbackBuffer.toString().trim()
            if (result.isNotEmpty()) Result.success(result)
            else Result.failure(IllegalStateException("AI Assistant returned an empty response."))
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Request timed out. Please check your internet connection and retry."))
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    private fun buildConversationContents(
        history: List<AssistantChatMessage>,
        latestPrompt: String,
        attachedImage: Bitmap?
    ): List<Content> {
        val list = mutableListOf<Content>()
        // Include last 10 turns for rich multi-turn context without exceeding token budget
        history.takeLast(10).forEach { msg ->
            list.add(
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            )
        }
        list.add(
            content(role = "user") {
                if (attachedImage != null) {
                    image(attachedImage)
                }
                text(latestPrompt.ifBlank { "Analyze this image in detail for my video project." })
            }
        )
        return list
    }

    private fun scaleDownForUpload(src: Bitmap, maxDim: Int): Bitmap {
        val largest = maxOf(src.width, src.height)
        if (largest <= maxDim) return src
        val ratio = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (src.width * ratio).toInt().coerceAtLeast(1),
            (src.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}
