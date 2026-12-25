package com.example.media

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.model.SpeechCaptionLanguage
import com.example.model.TextAnimationPreset
import com.example.model.TextBubblePreset
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import java.io.File
import java.util.Locale

/**
 * Real .SRT SubRip subtitle parser/exporter + Android SpeechRecognizer real-time
 * Speech-to-Text (Hindi / Hinglish / English) auto-caption engine.
 */
object SrtAndSpeechCaptionsEngine {

    private val SRT_TIME_REGEX = Regex(
        """(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})"""
    )

    fun parseSrtToTextOverlays(
        srtContent: String,
        projectId: String,
        startOrderIndex: Int,
        bubblePreset: TextBubblePreset = TextBubblePreset.CINEMA_BAR
    ): List<TextOverlayItem> {
        val normalized = srtContent.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.isBlank()) return emptyList()

        val blocks = normalized.split(Regex("\n\\s*\n"))
        val result = mutableListOf<TextOverlayItem>()
        blocks.forEach { block ->
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.size < 2) return@forEach
            val timeLineIdx = lines.indexOfFirst { SRT_TIME_REGEX.containsMatchIn(it) }
            if (timeLineIdx < 0) return@forEach
            val match = SRT_TIME_REGEX.find(lines[timeLineIdx]) ?: return@forEach
            val startMs = parseSrtTimeMs(
                match.groupValues[1],
                match.groupValues[2],
                match.groupValues[3],
                match.groupValues[4]
            )
            val endMs = parseSrtTimeMs(
                match.groupValues[5],
                match.groupValues[6],
                match.groupValues[7],
                match.groupValues[8]
            )
            val captionText = lines.drop(timeLineIdx + 1)
                .joinToString("\n")
                .replace(Regex("<[^>]+>"), "")
                .trim()
            if (captionText.isBlank()) return@forEach
            val durationMs = (endMs - startMs).coerceAtLeast(450L)
            result.add(
                TextOverlayItem(
                    projectId = projectId,
                    orderIndex = startOrderIndex + result.size,
                    text = captionText,
                    font = if (containsDevanagari(captionText)) TextTitleFont.NOTO_DEVANAGARI else TextTitleFont.POPPINS,
                    fontSizeSp = 30f,
                    fontWeight = 700,
                    textColorHex = 0xFFFFFFFF,
                    outlineColorHex = 0xFF000000,
                    outlineWidthDp = 3.5f,
                    backgroundColorHex = 0xCC0B1120,
                    backgroundOpacity = 0.78f,
                    bubblePreset = bubblePreset,
                    positionX = 0f,
                    positionY = 0.68f,
                    startTimeMs = startMs.coerceAtLeast(0L),
                    durationMs = durationMs,
                    entryAnimation = TextAnimationPreset.POP_SCALE,
                    exitAnimation = TextAnimationPreset.FADE,
                    animationDurationMs = 240L
                )
            )
        }
        return result
    }

    fun exportTextOverlaysToSrt(overlays: List<TextOverlayItem>): String {
        val visible = overlays.filter { !it.isHidden && it.text.isNotBlank() }
            .sortedBy { it.startTimeMs }
        if (visible.isEmpty()) return ""
        val sb = StringBuilder()
        visible.forEachIndexed { index, item ->
            sb.append(index + 1).append('\n')
            sb.append(formatSrtTime(item.startTimeMs))
                .append(" --> ")
                .append(formatSrtTime(item.endTimeMs))
                .append('\n')
            sb.append(item.text.trim()).append("\n\n")
        }
        return sb.toString().trimEnd() + "\n"
    }

    fun readSrtFromUri(context: Context, uri: Uri): String? = runCatching {
        val maxChars = 2 * 1024 * 1024
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
            val sb = StringBuilder()
            val buf = CharArray(8192)
            while (true) {
                val n = reader.read(buf)
                if (n <= 0) break
                if (sb.length + n > maxChars) {
                    throw IllegalArgumentException("Subtitle file exceeds 2 MB limit.")
                }
                sb.append(buf, 0, n)
            }
            sb.toString()
        }
    }.getOrNull()

    fun saveSrtFile(context: Context, projectTitle: String, srtContent: String): File? = runCatching {
        val dir = File(context.filesDir, "subtitles").apply { mkdirs() }
        val safeName = projectTitle.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "CreateEdit" }
        val file = File(dir, "${safeName}_${System.currentTimeMillis()}.srt")
        file.writeText(srtContent, Charsets.UTF_8)
        file
    }.getOrNull()

    fun formatSrtTime(timeMs: Long): String {
        val safe = timeMs.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val mins = (safe % 3_600_000L) / 60_000L
        val secs = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, mins, secs, millis)
    }

    private fun parseSrtTimeMs(h: String, m: String, s: String, ms: String): Long {
        val hours = h.toLongOrNull() ?: 0L
        val mins = m.toLongOrNull() ?: 0L
        val secs = s.toLongOrNull() ?: 0L
        val paddedMs = ms.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        return hours * 3_600_000L + mins * 60_000L + secs * 1_000L + paddedMs
    }

    private fun containsDevanagari(text: String): Boolean =
        text.any { it.code in 0x0900..0x097F }
}

class SpeechCaptionController(
    private val context: Context,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String, Long, Long) -> Unit,
    private val onStateChanged: (Boolean, String?) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private var startPlayheadMs: Long = 0L
    private var startedWallMs: Long = 0L

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(language: SpeechCaptionLanguage, playheadMs: Long) {
        if (!isAvailable()) {
            onStateChanged(false, "On-device Speech Recognition is not available on this device.")
            return
        }
        stopListening()
        startPlayheadMs = playheadMs.coerceAtLeast(0L)
        startedWallMs = System.currentTimeMillis()

        val sr = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                onStateChanged(true, "Listening (${language.label})...")
            }

            override fun onBeginningOfSpeech() {
                startedWallMs = System.currentTimeMillis()
            }

            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
                onStateChanged(false, "Processing speech...")
            }

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected — try speaking clearly"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out"
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network unavailable for online STT"
                    else -> "Speech recognition stopped (code $error)"
                }
                onStateChanged(false, msg)
            }

            override fun onResults(results: Bundle?) {
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (spoken.isNotBlank()) {
                    val elapsed = (System.currentTimeMillis() - startedWallMs).coerceIn(1200L, 12_000L)
                    onFinalResult(spoken, startPlayheadMs, elapsed)
                    onStateChanged(false, "Caption added: \"$spoken\"")
                } else {
                    onStateChanged(false, "No speech recognized")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank()) onPartialResult(partial)
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching {
            sr.startListening(intent)
        }.onFailure {
            onStateChanged(false, "Could not start SpeechRecognizer: ${it.localizedMessage}")
        }
    }

    fun stopListening() {
        runCatching { recognizer?.stopListening() }
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
    }
}
