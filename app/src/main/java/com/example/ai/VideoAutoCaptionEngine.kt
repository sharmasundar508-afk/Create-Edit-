package com.example.ai

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import com.example.model.CaptionVisualStyle
import com.example.model.SpeechCaptionLanguage
import com.example.model.TextAnimationPreset
import com.example.model.TextBubblePreset
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

data class TimedCaptionCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

/**
 * Production Video-Audio AI Auto-Caption Engine powered by Firebase AI Logic (`Firebase.ai`).
 * - Extracts compact 16kHz mono WAV audio directly from any video clip (kept < 3 MB)
 * - Uses structured JSON Schema (`Schema.obj`) + `generateContentStream()` with
 *   `gemini-4-hydrogen` (`ThinkingLevel.LOW`) -> `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) failover
 * - Splits live SpeechRecognizer dictation or video dialogue into punchy timed phrase overlays
 */
object VideoAutoCaptionEngine {

    private const val TAG = "VideoAutoCaptionEngine"
    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L
    private const val TARGET_SAMPLE_RATE = 16_000
    private const val CHUNK_SECONDS = 70L // Keeps each 16kHz mono WAV chunk ~2.2 MB (< 20MB cap)
    private const val CHUNK_OVERLAP_MS = 1_500L
    private const val MAX_TOTAL_AUDIO_SECONDS = 1_200L // Supports up to 20-minute videos via auto-chunking

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    private val captionResponseSchema = Schema.obj(
        properties = mapOf(
            "captions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startMs" to Schema.integer(description = "Start time in milliseconds from start of clip"),
                        "endMs" to Schema.integer(description = "End time in milliseconds from start of clip"),
                        "text" to Schema.string(description = "Spoken caption phrase")
                    )
                ),
                description = "Ordered list of timed spoken caption phrases"
            )
        )
    )

    private fun captionConfig(level: ThinkingLevel) = generationConfig {
        temperature = 0.2f
        responseMimeType = "application/json"
        responseSchema = captionResponseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = captionConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = captionConfig(ThinkingLevel.MINIMAL)
        )
    }

    suspend fun transcribeVideoClip(
        context: Context,
        clipUriString: String,
        trimStartMs: Long,
        trimEndMs: Long,
        clipTimelineOffsetMs: Long,
        language: SpeechCaptionLanguage,
        wordsPerChunk: Int,
        style: CaptionVisualStyle,
        bubble: TextBubblePreset,
        projectId: String,
        startingOrderIndex: Int,
        onProgress: ((Int, Int) -> Unit)? = null
    ): Result<List<TextOverlayItem>> = transcribeMediaAudio(
        context = context,
        mediaUriString = clipUriString,
        sourceStartMs = trimStartMs,
        sourceEndMs = trimEndMs,
        timelineOffsetMs = clipTimelineOffsetMs,
        language = language,
        wordsPerChunk = wordsPerChunk,
        style = style,
        bubble = bubble,
        projectId = projectId,
        startingOrderIndex = startingOrderIndex,
        emptySourceError = "Could not find an audible audio track in this video clip.",
        noSpeechError = "No clear speech was detected in this clip's audio.",
        onProgress = onProgress
    )

    suspend fun transcribeAudioTrack(
        context: Context,
        audioUriString: String,
        sourceStartMs: Long = 0L,
        sourceDurationMs: Long,
        trackTimelineOffsetMs: Long,
        language: SpeechCaptionLanguage,
        wordsPerChunk: Int,
        style: CaptionVisualStyle,
        bubble: TextBubblePreset,
        projectId: String,
        startingOrderIndex: Int,
        onProgress: ((Int, Int) -> Unit)? = null
    ): Result<List<TextOverlayItem>> = transcribeMediaAudio(
        context = context,
        mediaUriString = audioUriString,
        sourceStartMs = sourceStartMs.coerceAtLeast(0L),
        sourceEndMs = (sourceStartMs.coerceAtLeast(0L) + sourceDurationMs.coerceAtLeast(500L)),
        timelineOffsetMs = trackTimelineOffsetMs.coerceAtLeast(0L),
        language = language,
        wordsPerChunk = wordsPerChunk,
        style = style,
        bubble = bubble,
        projectId = projectId,
        startingOrderIndex = startingOrderIndex,
        emptySourceError = "Could not decode this audio track for captioning.",
        noSpeechError = "No clear speech was detected in this audio track.",
        onProgress = onProgress
    )

    /**
     * Builds overlapping audio chunk windows so long videos/podcasts (up to 20 min) transcribe cleanly
     * without hitting payload caps or cutting mid-sentence. Pure JVM-testable.
     */
    fun planAudioChunkWindows(
        sourceStartMs: Long,
        sourceEndMs: Long,
        maxChunkMs: Long = CHUNK_SECONDS * 1_000L,
        overlapMs: Long = CHUNK_OVERLAP_MS,
        maxTotalMs: Long = MAX_TOTAL_AUDIO_SECONDS * 1_000L
    ): List<LongRange> {
        val safeStart = sourceStartMs.coerceAtLeast(0L)
        val safeEnd = sourceEndMs.coerceAtLeast(safeStart + 500L).coerceAtMost(safeStart + maxTotalMs)
        val totalDur = safeEnd - safeStart
        if (totalDur <= maxChunkMs) {
            return listOf(safeStart..safeEnd)
        }
        val windows = mutableListOf<LongRange>()
        val step = (maxChunkMs - overlapMs).coerceAtLeast(10_000L)
        var cursor = safeStart
        while (cursor < safeEnd) {
            val end = (cursor + maxChunkMs).coerceAtMost(safeEnd)
            windows.add(cursor..end)
            if (end >= safeEnd) break
            cursor += step
        }
        return windows
    }

    /**
     * Removes duplicate phrases created inside chunk overlap seams and sorts cues chronologically.
     * Pure JVM-testable.
     */
    fun deduplicateAndMergeChunkCues(cues: List<TimedCaptionCue>): List<TimedCaptionCue> {
        if (cues.size <= 1) return cues.sortedBy { it.startMs }
        val sorted = cues.sortedBy { it.startMs }
        val merged = mutableListOf<TimedCaptionCue>()
        for (cue in sorted) {
            val prev = merged.lastOrNull()
            if (prev == null) {
                merged.add(cue)
                continue
            }
            val closeInTime = kotlin.math.abs(cue.startMs - prev.startMs) <= 1_800L || cue.startMs < prev.endMs
            if (closeInTime) {
                val prevWords = prev.text.lowercase(Locale.US).split(Regex("\\s+")).filter { it.isNotBlank() }.toSet()
                val curWords = cue.text.lowercase(Locale.US).split(Regex("\\s+")).filter { it.isNotBlank() }.toSet()
                val overlapCount = prevWords.intersect(curWords).size
                val unionMax = maxOf(prevWords.size, curWords.size).coerceAtLeast(1)
                val sameOrSubPhrase = prev.text.equals(cue.text, ignoreCase = true) ||
                    (overlapCount.toFloat() / unionMax.toFloat()) >= 0.6f
                if (sameOrSubPhrase) {
                    // Keep the richer / longer phrase if overlapping at chunk seam
                    if (cue.text.length > prev.text.length) {
                        merged[merged.lastIndex] = cue.copy(startMs = minOf(prev.startMs, cue.startMs))
                    }
                    continue
                }
                if (cue.startMs < prev.endMs) {
                    val trimmedStart = prev.endMs
                    if (cue.endMs - trimmedStart >= 280L) {
                        merged.add(cue.copy(startMs = trimmedStart))
                    }
                    continue
                }
            }
            merged.add(cue)
        }
        return merged
    }

    private suspend fun transcribeMediaAudio(
        context: Context,
        mediaUriString: String,
        sourceStartMs: Long,
        sourceEndMs: Long,
        timelineOffsetMs: Long,
        language: SpeechCaptionLanguage,
        wordsPerChunk: Int,
        style: CaptionVisualStyle,
        bubble: TextBubblePreset,
        projectId: String,
        startingOrderIndex: Int,
        emptySourceError: String,
        noSpeechError: String,
        onProgress: ((Int, Int) -> Unit)? = null
    ): Result<List<TextOverlayItem>> = withContext(Dispatchers.IO) {
        com.example.media.OfflineAudioSynthesizer.ensureBuiltInUriReadySync(context, mediaUriString)
        val windows = planAudioChunkWindows(sourceStartMs, sourceEndMs)
        val languageDirective = when (language) {
            SpeechCaptionLanguage.HINGLISH ->
                "Output MUST be in natural HINGLISH (Roman-script Hindi mixed with English, e.g. 'Aaj hum seekhenge pro editing'). Strictly use Latin/English alphabet only — NO Devanagari script."
            SpeechCaptionLanguage.HINDI ->
                "Output MUST be in natural Hindi using Devanagari script (e.g. 'आज हम सीखेंगे प्रो एडिटिंग')."
            SpeechCaptionLanguage.ENGLISH_INDIA ->
                "Output MUST be in clear natural Indian English."
            SpeechCaptionLanguage.ENGLISH_US ->
                "Output MUST be in clear natural English."
            SpeechCaptionLanguage.MARATHI ->
                "Output MUST be in natural Marathi using Devanagari script."
            SpeechCaptionLanguage.PUNJABI ->
                "Output MUST be in natural Punjabi using Gurmukhi script."
            SpeechCaptionLanguage.TAMIL ->
                "Output MUST be in natural Tamil script."
            SpeechCaptionLanguage.TELUGU ->
                "Output MUST be in natural Telugu script."
            SpeechCaptionLanguage.BENGALI ->
                "Output MUST be in natural Bengali script."
            SpeechCaptionLanguage.GUJARATI ->
                "Output MUST be in natural Gujarati script."
        }

        val allCues = mutableListOf<TimedCaptionCue>()
        var hadDecodedAudio = false
        var lastError: Throwable? = null

        windows.forEachIndexed { idx, win ->
            currentCoroutineContext().ensureActive()
            onProgress?.invoke(idx + 1, windows.size)
            val wavBytes = extractCompactMonoWav(
                context = context,
                uriString = mediaUriString,
                trimStartMs = win.first,
                trimEndMs = win.last
            )
            if (wavBytes == null || wavBytes.size <= 44) return@forEachIndexed
            hadDecodedAudio = true

            val chunkDurMs = (win.last - win.first).coerceAtLeast(1_000L)
            val chunkTimelineStartMs = timelineOffsetMs + (win.first - sourceStartMs).coerceAtLeast(0L)
            val promptText = """
                Transcribe all spoken words from this audio clip accurately with millisecond timestamps.
                $languageDirective
                Split captions into punchy short phrases of about ${wordsPerChunk.coerceIn(2, 6)} words each so they look great as video subtitles.
                Keep timestamps between 0 and $chunkDurMs milliseconds.
                If there is only instrumental music or no speech, return an empty captions array.
            """.trimIndent()

            val multimodalPrompt = content {
                inlineData(wavBytes, "audio/wav")
                text(promptText)
            }

            runWithFailover(multimodalPrompt).onSuccess { rawResponse ->
                val chunkCues = parseTimedCaptionsJson(
                    rawJson = rawResponse,
                    clipTimelineOffsetMs = chunkTimelineStartMs,
                    maxClipDurationMs = chunkDurMs
                )
                allCues.addAll(chunkCues)
            }.onFailure { err ->
                lastError = err
                if (windows.size == 1) {
                    return@withContext Result.failure(err)
                }
            }
        }

        if (!hadDecodedAudio) {
            return@withContext Result.failure(IllegalStateException(emptySourceError))
        }
        val mergedCues = deduplicateAndMergeChunkCues(allCues)
        if (mergedCues.isEmpty()) {
            return@withContext Result.failure(lastError ?: IllegalStateException(noSpeechError))
        }

        val overlays = buildStyledOverlays(
            cues = mergedCues,
            style = style,
            bubble = bubble,
            projectId = projectId,
            startingOrderIndex = startingOrderIndex
        )
        Result.success(overlays)
    }

    private val translateResponseSchema = Schema.obj(
        properties = mapOf(
            "translations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "index" to Schema.integer(description = "Original 0-based index of caption line"),
                        "text" to Schema.string(description = "Translated caption phrase")
                    )
                ),
                description = "Translated caption items preserving index order"
            )
        )
    )

    private fun translateConfig(level: ThinkingLevel) = generationConfig {
        temperature = 0.2f
        responseMimeType = "application/json"
        responseSchema = translateResponseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryTranslateModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = translateConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTranslateModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = translateConfig(ThinkingLevel.MINIMAL)
        )
    }

    suspend fun translateExistingCaptions(
        overlays: List<TextOverlayItem>,
        targetLanguage: SpeechCaptionLanguage
    ): Result<List<TextOverlayItem>> = withContext(Dispatchers.IO) {
        if (overlays.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("No captions available to translate."))
        }
        val languageDirective = when (targetLanguage) {
            SpeechCaptionLanguage.HINGLISH ->
                "Translate into natural HINGLISH (Roman-script Hindi mixed with English, NO Devanagari script)."
            SpeechCaptionLanguage.HINDI ->
                "Translate into crisp, natural Hindi using Devanagari script."
            SpeechCaptionLanguage.ENGLISH_INDIA,
            SpeechCaptionLanguage.ENGLISH_US ->
                "Translate into punchy, natural English subtitle lines."
            SpeechCaptionLanguage.MARATHI ->
                "Translate into crisp, natural Marathi using Devanagari script."
            SpeechCaptionLanguage.PUNJABI ->
                "Translate into crisp, natural Punjabi using Gurmukhi script."
            SpeechCaptionLanguage.TAMIL ->
                "Translate into crisp, natural Tamil script."
            SpeechCaptionLanguage.TELUGU ->
                "Translate into crisp, natural Telugu script."
            SpeechCaptionLanguage.BENGALI ->
                "Translate into crisp, natural Bengali script."
            SpeechCaptionLanguage.GUJARATI ->
                "Translate into crisp, natural Gujarati script."
        }
        val indexedLines = overlays.mapIndexed { idx, item -> "$idx: ${item.text.replace('\n', ' ')}" }
            .joinToString("\n")
        val promptText = """
            Translate these timed video subtitle lines while keeping them short and punchy for Reels/Shorts.
            $languageDirective
            Keep the exact same index for every item.

            Lines:
            $indexedLines
        """.trimIndent()

        val prompt = content { text(promptText) }
        val raw = runWithModels(primaryTranslateModel, fallbackTranslateModel, prompt).getOrElse {
            return@withContext Result.failure(it)
        }
        val map = parseTranslatedCaptionsJson(raw)
        if (map.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Could not parse translated captions."))
        }
        Result.success(applyTranslatedStringsToOverlays(overlays, map, targetLanguage))
    }

    fun parseTranslatedCaptionsJson(rawJson: String): Map<Int, String> {
        val cleaned = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val arrayStart = cleaned.indexOf('[')
        val arrayEnd = cleaned.lastIndexOf(']')
        if (arrayStart < 0 || arrayEnd <= arrayStart) return emptyMap()
        val blocks = extractJsonObjectBlocks(cleaned.substring(arrayStart, arrayEnd + 1))
        val out = LinkedHashMap<Int, String>()
        blocks.forEachIndexed { fallbackIdx, block ->
            val idx = extractJsonLongField(block, "index")?.toInt() ?: fallbackIdx
            val text = extractJsonStringField(block, "text")?.trim().orEmpty()
            if (text.isNotBlank()) out[idx] = text
        }
        return out
    }

    fun applyTranslatedStringsToOverlays(
        overlays: List<TextOverlayItem>,
        translatedMap: Map<Int, String>,
        targetLanguage: SpeechCaptionLanguage
    ): List<TextOverlayItem> {
        return overlays.mapIndexed { idx, item ->
            val newText = translatedMap[idx] ?: return@mapIndexed item
            val isDevanagari = containsDevanagari(newText) ||
                targetLanguage == SpeechCaptionLanguage.HINDI ||
                targetLanguage == SpeechCaptionLanguage.MARATHI
            item.copy(
                text = newText,
                font = if (isDevanagari) TextTitleFont.NOTO_DEVANAGARI
                else if (item.font == TextTitleFont.NOTO_DEVANAGARI) TextTitleFont.BEBAS_NEUE
                else item.font
            )
        }
    }

    /**
     * Pure JVM-testable splitter for live microphone speech-recognition results into evenly timed phrase cues.
     */
    fun segmentRecognizedSpeechToCues(
        spokenText: String,
        startTimelineMs: Long,
        spokenDurationMs: Long,
        wordsPerChunk: Int,
        maxTimelineDurationMs: Long
    ): List<TimedCaptionCue> {
        val words = spokenText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val chunkWords = wordsPerChunk.coerceIn(2, 8)
        val chunks = words.chunked(chunkWords).map { it.joinToString(" ") }
        val safeStart = startTimelineMs.coerceAtLeast(0L)
        val availMs = (maxTimelineDurationMs - safeStart).coerceAtLeast(1_200L)
        val totalSpan = spokenDurationMs.coerceIn((chunks.size * 850L), availMs.coerceAtLeast(chunks.size * 850L))
        val perChunkMs = (totalSpan / chunks.size.coerceAtLeast(1)).coerceAtLeast(650L)

        var cursor = safeStart
        return chunks.mapIndexed { idx, chunk ->
            val end = if (idx == chunks.lastIndex) {
                (safeStart + totalSpan).coerceAtLeast(cursor + 650L)
            } else {
                (cursor + perChunkMs).coerceAtLeast(cursor + 500L)
            }
            val cue = TimedCaptionCue(
                startMs = cursor,
                endMs = end,
                text = chunk
            )
            cursor = end
            cue
        }
    }

    /**
     * Pure JVM-testable JSON parser for timed AI caption objects (`{"captions":[...]}`) or arrays (`[...]`).
     * Clamps timestamps safely within clip bounds.
     */
    fun parseTimedCaptionsJson(
        rawJson: String,
        clipTimelineOffsetMs: Long = 0L,
        maxClipDurationMs: Long = 60_000L
    ): List<TimedCaptionCue> {
        val cleaned = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val arrayStart = cleaned.indexOf('[')
        val arrayEnd = cleaned.lastIndexOf(']')
        if (arrayStart < 0 || arrayEnd <= arrayStart) return emptyList()

        val jsonSlice = cleaned.substring(arrayStart, arrayEnd + 1)
        val rawObjects = extractJsonObjectBlocks(jsonSlice)
        if (rawObjects.isEmpty()) return emptyList()

        val out = mutableListOf<TimedCaptionCue>()
        val safeMax = maxClipDurationMs.coerceAtLeast(500L)

        rawObjects.forEachIndexed { i, block ->
            val text = extractJsonStringField(block, "text")?.trim().orEmpty()
            if (text.isBlank()) return@forEachIndexed
            val rawStart = extractJsonLongField(block, "startMs") ?: -1L
            val rawEnd = extractJsonLongField(block, "endMs") ?: -1L
            val start = if (rawStart >= 0L) rawStart.coerceIn(0L, safeMax - 200L)
            else ((i.toLong() * safeMax) / rawObjects.size.coerceAtLeast(1))
            val end = if (rawEnd > start) rawEnd.coerceIn(start + 250L, safeMax)
            else (start + 1_600L).coerceAtMost(safeMax)
            out.add(
                TimedCaptionCue(
                    startMs = clipTimelineOffsetMs + start,
                    endMs = clipTimelineOffsetMs + end,
                    text = text
                )
            )
        }
        return out.sortedBy { it.startMs }
    }

    private fun extractJsonObjectBlocks(jsonArray: String): List<String> {
        val objects = mutableListOf<String>()
        var depth = 0
        var inString = false
        var escaped = false
        var startIdx = -1
        for (i in jsonArray.indices) {
            val ch = jsonArray[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) startIdx = i
                    depth++
                }
                '}' -> {
                    depth--
                    if (depth == 0 && startIdx >= 0) {
                        objects.add(jsonArray.substring(startIdx, i + 1))
                        startIdx = -1
                    }
                }
            }
        }
        return objects
    }

    private fun extractJsonLongField(obj: String, key: String): Long? {
        val regex = Regex("\"${Regex.escape(key)}\"\\s*:\\s*(-?\\d+)")
        return regex.find(obj)?.groupValues?.getOrNull(1)?.toLongOrNull()
    }

    private fun extractJsonStringField(obj: String, key: String): String? {
        val keyRegex = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\"")
        val match = keyRegex.find(obj) ?: return null
        val sb = StringBuilder()
        var idx = match.range.last + 1
        while (idx < obj.length) {
            val ch = obj[idx]
            if (ch == '\\' && idx + 1 < obj.length) {
                when (val next = obj[idx + 1]) {
                    '"', '\\', '/' -> { sb.append(next); idx += 2 }
                    'n' -> { sb.append('\n'); idx += 2 }
                    'r' -> { sb.append('\r'); idx += 2 }
                    't' -> { sb.append('\t'); idx += 2 }
                    'u' -> {
                        if (idx + 5 < obj.length) {
                            val code = obj.substring(idx + 2, idx + 6).toIntOrNull(16)
                            if (code != null) sb.append(code.toChar())
                            idx += 6
                        } else {
                            idx += 2
                        }
                    }
                    else -> { sb.append(next); idx += 2 }
                }
            } else if (ch == '"') {
                return sb.toString()
            } else {
                sb.append(ch)
                idx++
            }
        }
        return sb.toString()
    }

    private fun containsDevanagari(text: String): Boolean =
        text.any { it.code in 0x0900..0x097F }

    /**
     * Pure JVM-testable builder converting timed cues into styled TextOverlayItems
     * (supporting CapCut / Hormozi Karaoke Pop active-word bursts, Clean Box, Neon Glow, Bold Outline).
     */
    fun buildStyledOverlays(
        cues: List<TimedCaptionCue>,
        style: CaptionVisualStyle,
        bubble: TextBubblePreset,
        projectId: String,
        startingOrderIndex: Int
    ): List<TextOverlayItem> {
        val items = mutableListOf<TextOverlayItem>()
        var order = startingOrderIndex
        val karaokePalette = listOf(0xFFFACC15L, 0xFF00E5FFL, 0xFF34D399L, 0xFFFFFFFFL)

        cues.forEachIndexed { idx, cue ->
            val dur = (cue.endMs - cue.startMs).coerceAtLeast(350L)
            val baseItem = TextOverlayItem(
                projectId = projectId,
                orderIndex = order++,
                text = cue.text,
                bubblePreset = bubble,
                startTimeMs = cue.startMs,
                durationMs = dur
            )
            items.add(
                restyleTextOverlay(
                    item = baseItem,
                    style = style,
                    wordPopEnabled = style == CaptionVisualStyle.KARAOKE_POP ||
                        style == CaptionVisualStyle.HORMOZI_BOUNCE ||
                        style == CaptionVisualStyle.DESI_GOLD_GLOW,
                    index = idx,
                    bubbleOverride = bubble
                )
            )
        }
        return items
    }

    /**
     * Pure JVM-testable 1-tap caption restyler preserving timing, order, position, and scale
     * while transforming typography, word-pop highlights, outlines, glow, and motion presets.
     */
    fun restyleTextOverlay(
        item: TextOverlayItem,
        style: CaptionVisualStyle,
        wordPopEnabled: Boolean,
        index: Int = 0,
        bubbleOverride: TextBubblePreset? = null
    ): TextOverlayItem {
        val rawText = item.text
        val isHindiScript = containsDevanagari(rawText)
        val bubble = bubbleOverride ?: item.bubblePreset
        val karaokePalette = listOf(0xFFFACC15L, 0xFF00E5FFL, 0xFF34D399L, 0xFFFFFFFFL)
        val hormoziPalette = listOf(0xFF22C55EL, 0xFFFACC15L, 0xFF38BDF8L, 0xFFF43F5EL)

        return when (style) {
            CaptionVisualStyle.KARAOKE_POP -> item.copy(
                text = if (isHindiScript) rawText else rawText.uppercase(Locale.US),
                font = if (isHindiScript) TextTitleFont.NOTO_DEVANAGARI else TextTitleFont.BEBAS_NEUE,
                fontSizeSp = 40f,
                textColorHex = 0xFFFFFFFFL,
                wordHighlightEnabled = wordPopEnabled,
                highlightColorHex = karaokePalette[index % karaokePalette.size],
                outlineColorHex = 0xFF000000L,
                outlineWidthDp = 5.5f,
                shadowOpacity = 0.85f,
                shadowBlur = 8f,
                glowColorHex = karaokePalette[index % karaokePalette.size],
                glowIntensity = 0.35f,
                backgroundColorHex = if (bubble == TextBubblePreset.NONE) 0xB8090D16L else 0x00000000L,
                backgroundOpacity = 0.82f,
                bubblePreset = bubble,
                entryAnimation = TextAnimationPreset.POP_SCALE,
                exitAnimation = TextAnimationPreset.FADE
            )
            CaptionVisualStyle.HORMOZI_BOUNCE -> item.copy(
                text = if (isHindiScript) rawText else rawText.uppercase(Locale.US),
                font = if (isHindiScript) TextTitleFont.NOTO_DEVANAGARI else TextTitleFont.BEBAS_NEUE,
                fontSizeSp = 44f,
                textColorHex = 0xFFFFFFFFL,
                wordHighlightEnabled = wordPopEnabled,
                highlightColorHex = hormoziPalette[index % hormoziPalette.size],
                outlineColorHex = 0xFF000000L,
                outlineWidthDp = 6.5f,
                shadowOpacity = 0.92f,
                shadowBlur = 10f,
                glowColorHex = hormoziPalette[index % hormoziPalette.size],
                glowIntensity = 0.25f,
                backgroundColorHex = 0x00000000L,
                backgroundOpacity = 0f,
                bubblePreset = TextBubblePreset.NONE,
                entryAnimation = TextAnimationPreset.POP_SCALE,
                exitAnimation = TextAnimationPreset.FADE
            )
            CaptionVisualStyle.DESI_GOLD_GLOW -> item.copy(
                text = rawText,
                font = if (isHindiScript) TextTitleFont.NOTO_DEVANAGARI else TextTitleFont.OSWALD,
                fontSizeSp = 42f,
                textColorHex = 0xFFFACC15L,
                wordHighlightEnabled = wordPopEnabled,
                highlightColorHex = 0xFFFFFFFFL,
                outlineColorHex = 0xFF451A03L,
                outlineWidthDp = 5.0f,
                shadowOpacity = 0.90f,
                shadowBlur = 12f,
                glowColorHex = 0xFFF59E0BL,
                glowIntensity = 0.90f,
                backgroundColorHex = if (bubble == TextBubblePreset.NONE) 0x991C1005L else 0x00000000L,
                backgroundOpacity = 0.78f,
                bubblePreset = bubble,
                entryAnimation = TextAnimationPreset.POP_SCALE,
                exitAnimation = TextAnimationPreset.FADE
            )
            CaptionVisualStyle.CLEAN_BOX -> item.copy(
                font = if (isHindiScript) TextTitleFont.NOTO_DEVANAGARI else TextTitleFont.POPPINS,
                fontSizeSp = 34f,
                textColorHex = 0xFFFFFFFFL,
                wordHighlightEnabled = wordPopEnabled,
                highlightColorHex = 0xFF00E5FFL,
                outlineColorHex = 0xFF000000L,
                outlineWidthDp = 1.5f,
                shadowOpacity = 0.45f,
                glowIntensity = 0f,
                backgroundColorHex = 0xDD0D1017L,
                backgroundOpacity = 0.90f,
                bubblePreset = bubble,
                entryAnimation = TextAnimationPreset.SLIDE_UP,
                exitAnimation = TextAnimationPreset.FADE
            )
            CaptionVisualStyle.NEON_GLOW -> item.copy(
                font = if (isHindiScript) TextTitleFont.NOTO_DEVANAGARI else TextTitleFont.BEBAS_NEUE,
                fontSizeSp = 42f,
                textColorHex = 0xFF00E5FFL,
                wordHighlightEnabled = wordPopEnabled,
                highlightColorHex = 0xFFFACC15L,
                outlineColorHex = 0xFF071224L,
                outlineWidthDp = 3.5f,
                glowColorHex = 0xFF00E5FFL,
                glowIntensity = 0.85f,
                backgroundColorHex = 0x00000000L,
                backgroundOpacity = 0f,
                bubblePreset = bubble,
                entryAnimation = TextAnimationPreset.POP_SCALE,
                exitAnimation = TextAnimationPreset.FADE
            )
            CaptionVisualStyle.BOLD_OUTLINE -> item.copy(
                font = if (isHindiScript) TextTitleFont.NOTO_DEVANAGARI else TextTitleFont.OSWALD,
                fontSizeSp = 38f,
                textColorHex = 0xFFFFFFFFL,
                wordHighlightEnabled = wordPopEnabled,
                highlightColorHex = 0xFFFACC15L,
                outlineColorHex = 0xFF000000L,
                outlineWidthDp = 6.0f,
                shadowOpacity = 0.9f,
                glowIntensity = 0f,
                backgroundColorHex = 0x00000000L,
                backgroundOpacity = 0f,
                bubblePreset = bubble,
                entryAnimation = TextAnimationPreset.FADE,
                exitAnimation = TextAnimationPreset.FADE
            )
        }
    }

    private suspend fun collectStream(
        model: GenerativeModel,
        prompt: com.google.firebase.ai.type.Content
    ): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                sb.append(delta)
            }
        }
        return sb.toString().trim()
    }

    private suspend fun runWithFailover(
        prompt: com.google.firebase.ai.type.Content
    ): Result<String> = runWithModels(primaryModel, fallbackModel, prompt)

    private suspend fun runWithModels(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: com.google.firebase.ai.type.Content
    ): Result<String> {
        try {
            val text = withTimeout(PRIMARY_TIMEOUT_MS) { collectStream(primary, prompt) }
            if (text.isNotEmpty()) return Result.success(text)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary auto-caption timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                Log.e(TAG, "Non-transient auto-caption failure", e)
                return Result.failure(e)
            }
            Log.w(TAG, "Primary auto-caption transient failure; falling back to $FALLBACK_MODEL", e)
        }

        return try {
            val text = withTimeout(FALLBACK_TIMEOUT_MS) { collectStream(fallback, prompt) }
            if (text.isNotEmpty()) Result.success(text)
            else Result.failure(IllegalStateException("AI Auto-Caption returned an empty transcript."))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Fallback auto-caption timed out", e)
            Result.failure(IllegalStateException("Auto-Caption timed out. Check your connection and retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fallback auto-caption failed", e)
            Result.failure(e)
        }
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val m = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in m || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(m)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(m) ||
                TRANSIENT_PHRASES.any { it in m }
        }
        return false
    }

    /**
     * Decodes clip audio via MediaExtractor + MediaCodec and downsamples cleanly to 16kHz 16-bit mono WAV
     * so even 90-second 4K videos produce a ~2.8 MB audio payload for fast Firebase AI transcription.
     */
    private fun extractCompactMonoWav(
        context: Context,
        uriString: String,
        trimStartMs: Long,
        trimEndMs: Long
    ): ByteArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            val uri = Uri.parse(uriString)
            val localPath = uri.path
            if (uri.scheme == "file" && !localPath.isNullOrEmpty()) {
                extractor.setDataSource(localPath)
            } else {
                extractor.setDataSource(context, uri, null)
            }
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return null

            extractor.selectTrack(audioTrackIndex)
            val startUs = trimStartMs.coerceAtLeast(0L) * 1000L
            val maxEndUs = (trimStartMs + CHUNK_SECONDS * 1000L).coerceAtMost(trimEndMs.coerceAtLeast(trimStartMs + 1_000L)) * 1000L
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: return null
            var srcSampleRate = audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            var srcChannels = audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(audioFormat, null, null, 0)
                start()
            }

            val pcmOut = ByteArrayOutputStream(256 * 1024)
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var resamplePhase = 0.0

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        val sampleSize = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
                        val sampleTime = extractor.sampleTime
                        if (sampleSize < 0 || (maxEndUs > 0L && sampleTime > maxEndUs)) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, sampleTime, extractor.sampleFlags)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            srcSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            srcChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0 && info.presentationTimeUs >= startUs - 50_000L) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val totalShorts = shortBuf.remaining()
                            val frames = totalShorts / srcChannels
                            val step = srcSampleRate.toDouble() / TARGET_SAMPLE_RATE.toDouble()
                            var idx = resamplePhase
                            while (idx < frames) {
                                val frameIdx = idx.toInt()
                                var monoSum = 0
                                for (c in 0 until srcChannels) {
                                    monoSum += shortBuf.get(frameIdx * srcChannels + c).toInt()
                                }
                                val sample = (monoSum / srcChannels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                pcmOut.write(sample and 0xFF)
                                pcmOut.write((sample shr 8) and 0xFF)
                                idx += step
                            }
                            resamplePhase = idx - frames
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                        if (pcmOut.size() >= CHUNK_SECONDS * TARGET_SAMPLE_RATE * 2) {
                            outputDone = true
                        }
                    }
                }
            }

            val pcmBytes = pcmOut.toByteArray()
            if (pcmBytes.isEmpty()) return null
            return wrapPcmAsWav(pcmBytes, TARGET_SAMPLE_RATE, 1, 16)
        } catch (t: Throwable) {
            Log.e(TAG, "Audio extraction failed", t)
            return null
        } finally {
            runCatching { codec?.stop(); codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun wrapPcmAsWav(pcm: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val out = ByteBuffer.allocate(44 + pcm.size).order(ByteOrder.LITTLE_ENDIAN)
        out.put("RIFF".toByteArray(Charsets.US_ASCII))
        out.putInt(36 + pcm.size)
        out.put("WAVE".toByteArray(Charsets.US_ASCII))
        out.put("fmt ".toByteArray(Charsets.US_ASCII))
        out.putInt(16)
        out.putShort(1.toShort()) // PCM
        out.putShort(channels.toShort())
        out.putInt(sampleRate)
        out.putInt(byteRate)
        out.putShort(blockAlign.toShort())
        out.putShort(bitsPerSample.toShort())
        out.put("data".toByteArray(Charsets.US_ASCII))
        out.putInt(pcm.size)
        out.put(pcm)
        return out.array()
    }
}
