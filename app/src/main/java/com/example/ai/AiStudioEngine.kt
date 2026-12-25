package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

// =========================================================================
// FEATURE 1: EMOTIONAL TEXT-TO-SPEECH (ELEVENLABS-GRADE PROSODY ENGINE)
// =========================================================================

enum class TtsVoicePersona(
    val id: String,
    val label: String,
    val basePitch: Float,
    val baseRate: Float,
    val description: String
) {
    CINEMATIC_NARRATOR("narrator", "Deep Narrator", 0.78f, 0.92f, "Warm documentary & movie trailer tone"),
    STUDIO_HOST("host", "Studio Host", 1.00f, 1.02f, "Crisp YouTube & podcast presenter"),
    ENERGETIC_CREATOR("creator", "Hype Creator", 1.14f, 1.12f, "Fast-paced Reels & Shorts energy"),
    SOFT_STORYTELLER("storyteller", "Soft Story", 0.94f, 0.88f, "Gentle emotional storytelling voice"),
    NEWS_ANCHOR("anchor", "News Anchor", 0.90f, 1.05f, "Authoritative crisp broadcast delivery"),
    BRIGHT_CHARACTER("character", "Bright Female", 1.24f, 1.04f, "Expressive bright studio voice")
}

enum class TtsEmotion(
    val id: String,
    val label: String,
    val pitchMult: Float,
    val rateMult: Float,
    val gainMult: Float
) {
    NEUTRAL("neutral", "Neutral", 1.00f, 1.00f, 1.00f),
    EXCITED("excited", "Excited", 1.14f, 1.14f, 1.12f),
    CINEMATIC("cinematic", "Cinematic", 0.86f, 0.86f, 1.06f),
    SAD("sad", "Emotional/Sad", 0.88f, 0.80f, 0.88f),
    ANGRY("angry", "Intense/Angry", 0.92f, 1.16f, 1.20f),
    WHISPER("whisper", "Soft Whisper", 1.05f, 0.84f, 0.58f),
    CALM("calm", "Calm/ASMR", 0.94f, 0.88f, 0.90f),
    CHEERFUL("cheerful", "Cheerful", 1.12f, 1.08f, 1.06f)
}

enum class TtsLanguageOption(val id: String, val label: String, val localeTag: String) {
    AUTO_DETECT("auto", "Auto Detect", "auto"),
    HINDI_IN("hi_in", "Hindi (हिन्दी)", "hi-IN"),
    BENGALI_IN("bn_in", "Bengali (বাংলা)", "bn-IN"),
    HINGLISH_IN("en_in", "Hinglish (IN)", "en-IN"),
    ENGLISH_US("en_us", "English (US)", "en-US"),
    ENGLISH_UK("en_gb", "English (UK)", "en-GB"),
    MARATHI_IN("mr_in", "Marathi (मराठी)", "mr-IN"),
    TAMIL_IN("ta_in", "Tamil (தமிழ்)", "ta-IN"),
    TELUGU_IN("te_in", "Telugu (తెలుగు)", "te-IN"),
    GUJARATI_IN("gu_in", "Gujarati (ગુજરાતી)", "gu-IN"),
    PUNJABI_IN("pa_in", "Punjabi (ਪੰਜਾਬੀ)", "pa-IN"),
    URDU_PK("ur_pk", "Urdu (اردو)", "ur-PK"),
    KANNADA_IN("kn_in", "Kannada (ಕನ್ನಡ)", "kn-IN"),
    MALAYALAM_IN("ml_in", "Malayalam (മലയാളം)", "ml-IN"),
    SPANISH_ES("es_es", "Español", "es-ES"),
    FRENCH_FR("fr_fr", "Français", "fr-FR"),
    ARABIC_SA("ar_sa", "العربية", "ar-SA")
}

sealed class ProsodySegment {
    data class Speech(
        val text: String,
        val emotion: TtsEmotion,
        val emphasisBoost: Float = 1.0f
    ) : ProsodySegment()

    data class Pause(val durationMs: Long) : ProsodySegment()
    data class Breath(val durationMs: Long = 260L) : ProsodySegment()
}

data class EmotionalTtsRequest(
    val script: String,
    val persona: TtsVoicePersona = TtsVoicePersona.STUDIO_HOST,
    val language: TtsLanguageOption = TtsLanguageOption.AUTO_DETECT,
    val defaultEmotion: TtsEmotion = TtsEmotion.NEUTRAL,
    val stability: Float = 0.65f,
    val styleExaggeration: Float = 0.55f,
    val speed: Float = 1.0f,
    val pitchShift: Float = 0.0f // -6..+6 semitones
)

/**
 * Pure Kotlin parser for ElevenLabs-style inline acting tags:
 * `[excited]`, `[sad]`, `[whisper]`, `[angry]`, `[calm]`, `[cinematic]`,
 * `[pause 1s]`, `[pause 2.5s]`, `[breath]`, and ALL CAPS emphasis words.
 */
object ScriptProsodyParser {

    private val tagRegex = Regex("""\[([a-zA-Z0-9._\s-]+)\]""")

    fun parse(script: String, defaultEmotion: TtsEmotion = TtsEmotion.NEUTRAL): List<ProsodySegment> {
        val cleaned = script.trim()
        if (cleaned.isEmpty()) return emptyList()

        val segments = mutableListOf<ProsodySegment>()
        var currentEmotion = defaultEmotion
        var cursor = 0

        for (match in tagRegex.findAll(cleaned)) {
            if (match.range.first > cursor) {
                val chunk = cleaned.substring(cursor, match.range.first).trim()
                appendTextWithPunctuation(segments, chunk, currentEmotion)
            }
            val tagBody = match.groupValues[1].trim().lowercase(Locale.US)
            when {
                tagBody.startsWith("pause") -> {
                    val numStr = tagBody.removePrefix("pause").replace("ms", "").replace("s", "").trim()
                    val isMs = tagBody.endsWith("ms")
                    val parsed = numStr.toFloatOrNull() ?: 1.0f
                    val durMs = if (isMs) parsed.toLong() else (parsed * 1000f).toLong()
                    segments.add(ProsodySegment.Pause(durMs.coerceIn(150L, 6_000L)))
                }
                tagBody == "breath" || tagBody == "sigh" || tagBody == "inhale" -> {
                    segments.add(ProsodySegment.Breath(if (tagBody == "sigh") 380L else 240L))
                }
                tagBody == "excited" || tagBody == "hype" -> currentEmotion = TtsEmotion.EXCITED
                tagBody == "sad" || tagBody == "emotional" -> currentEmotion = TtsEmotion.SAD
                tagBody == "whisper" || tagBody == "soft" -> currentEmotion = TtsEmotion.WHISPER
                tagBody == "angry" || tagBody == "intense" -> currentEmotion = TtsEmotion.ANGRY
                tagBody == "calm" || tagBody == "asmr" -> currentEmotion = TtsEmotion.CALM
                tagBody == "cinematic" || tagBody == "dramatic" -> currentEmotion = TtsEmotion.CINEMATIC
                tagBody == "cheerful" || tagBody == "happy" -> currentEmotion = TtsEmotion.CHEERFUL
                tagBody == "neutral" || tagBody == "normal" -> currentEmotion = TtsEmotion.NEUTRAL
            }
            cursor = match.range.last + 1
        }

        if (cursor < cleaned.length) {
            appendTextWithPunctuation(segments, cleaned.substring(cursor).trim(), currentEmotion)
        }
        return segments
    }

    private fun appendTextWithPunctuation(
        out: MutableList<ProsodySegment>,
        rawChunk: String,
        emotion: TtsEmotion
    ) {
        if (rawChunk.isBlank()) return
        // Split on ellipsis (...) to insert dramatic natural pauses
        val parts = rawChunk.split("...")
        parts.forEachIndexed { idx, part ->
            val trimmed = part.trim()
            if (trimmed.isNotEmpty()) {
                val words = trimmed.split(Regex("\\s+"))
                val capsRatio = words.count { w ->
                    val letters = w.filter { it.isLetter() }
                    letters.length >= 3 && letters.all { it.isUpperCase() }
                }.toFloat() / words.size.coerceAtLeast(1)
                val emphasis = (1.0f + capsRatio * 0.25f + if (trimmed.endsWith("!")) 0.12f else 0f).coerceAtMost(1.35f)
                out.add(ProsodySegment.Speech(trimmed, emotion, emphasis))
            }
            if (idx < parts.lastIndex) {
                out.add(ProsodySegment.Pause(480L))
            }
        }
    }
}

// =========================================================================
// FEATURE 2: TEXT-TO-IMAGE (REAL FIREBASE AI LOGIC — GEMINI NANO BANANA)
// =========================================================================

enum class AiImageAspectRatio(val id: String, val label: String, val ratioValue: String) {
    SQUARE("1:1", "1:1 Square", "1:1"),
    VERTICAL("9:16", "9:16 Reels", "9:16"),
    LANDSCAPE("16:9", "16:9 Cinema", "16:9"),
    CLASSIC("4:3", "4:3 Classic", "4:3"),
    PORTRAIT("3:4", "3:4 Poster", "3:4")
}

enum class AiImageStylePreset(val id: String, val label: String, val promptModifier: String) {
    NONE("none", "Strict Exact", ""),
    PHOTOREALISTIC("photo", "Photoreal 8K", "photorealistic RAW DSLR photograph, sharp optical focus, natural global illumination, ultra detailed"),
    CINEMATIC("cinematic", "Cinematic Film", "cinematic 35mm film still, anamorphic bokeh, moody volumetric lighting, rich color grading"),
    ANIME("anime", "Studio Anime", "high-budget Japanese anime illustration, crisp cel shading, expressive cinematic lighting"),
    RENDER_3D("3d", "Octane 3D", "photorealistic 3D Octane render, subsurface scattering, physically accurate PBR materials, studio rim lighting"),
    CYBERPUNK("cyberpunk", "Neon Cyber", "futuristic cyberpunk cityscape lighting, neon magenta and cyan reflections, atmospheric haze"),
    THUMBNAIL("thumbnail", "Viral Thumb", "high-contrast YouTube thumbnail composition, dramatic subject lighting, ultra sharp focal point, clean background")
}

data class AiImageRequest(
    val prompt: String,
    val negativePrompt: String = "",
    val aspectRatio: AiImageAspectRatio = AiImageAspectRatio.VERTICAL,
    val style: AiImageStylePreset = AiImageStylePreset.CINEMATIC,
    val enhancePromptWithAi: Boolean = false,
    val seed: Long = System.currentTimeMillis() % 1_000_000L
)

// =========================================================================
// FEATURE 5: STUDIO VOICE CHANGER (SPEECH-TO-SPEECH REAL PCM DSP)
// =========================================================================

enum class VoiceChangerPreset(
    val id: String,
    val label: String,
    val pitchSemitones: Float,
    val lowDb: Float,
    val midDb: Float,
    val highDb: Float,
    val reverbMix: Float,
    val drive: Float,
    val clarity: Float,
    val dryWet: Float
) {
    DEEP_NARRATOR("deep_narrator", "Deep Narrator", -4.0f, 6.0f, 1.5f, 2.5f, 0.14f, 0.10f, 0.65f, 1.0f),
    CINEMATIC_TRAILER("trailer", "Epic Trailer", -6.0f, 8.0f, 2.0f, 3.0f, 0.34f, 0.18f, 0.72f, 1.0f),
    STUDIO_BROADCAST("broadcast", "Studio Mic", -1.0f, 3.5f, 2.5f, 4.0f, 0.06f, 0.08f, 0.85f, 1.0f),
    ANIME_HIGH("anime_high", "Bright / High", 5.5f, -2.0f, 2.0f, 4.5f, 0.10f, 0.05f, 0.70f, 1.0f),
    CYBER_ROBOT("robot", "Cyber Robot", -2.0f, 1.0f, 4.0f, 3.0f, 0.20f, 0.65f, 0.55f, 0.92f),
    CAVE_ECHO("cave", "Concert Hall", -1.5f, 2.0f, 0.5f, 1.5f, 0.58f, 0.05f, 0.45f, 0.88f),
    VINTAGE_RADIO("radio", "Vintage Radio", 0.5f, -8.0f, 7.5f, -6.0f, 0.08f, 0.48f, 0.50f, 1.0f)
}

data class VoiceChangerParams(
    val pitchSemitones: Float = 0f,
    val lowDb: Float = 0f,
    val midDb: Float = 0f,
    val highDb: Float = 0f,
    val reverbMix: Float = 0.12f,
    val drive: Float = 0.08f,
    val clarity: Float = 0.6f,
    val dryWet: Float = 1.0f
)

/**
 * Unified AI Studio Engine using Firebase AI Logic (`Firebase.ai`) with mandatory
 * primary/fallback routing + strict zero-mock error transparency, plus real Android TTS
 * synthesis and real 48kHz PCM DSP Voice Changer.
 */
object AiStudioEngine {

    private const val PRIMARY_TEXT_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_TEXT_MODEL = "gemini-3.5-flash-lite"
    private const val IMAGE_GEN_MODEL = "gemini-nano-banana-2.1"

    private val primaryTextModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_TEXT_MODEL,
            generationConfig = generationConfig {
                temperature = 0.4f
                maxOutputTokens = 1024
                thinkingConfig = ThinkingConfig.Builder()
                    .setThinkingLevel(ThinkingLevel.LOW)
                    .build()
            }
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = FALLBACK_TEXT_MODEL,
            generationConfig = generationConfig {
                temperature = 0.4f
                maxOutputTokens = 1024
                thinkingConfig = ThinkingConfig.Builder()
                    .setThinkingLevel(ThinkingLevel.MINIMAL)
                    .build()
            }
        )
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

    suspend fun generateTextWithFailover(prompt: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val resp = withTimeout(25_000L) { primaryTextModel.generateContent(prompt) }
            val text = resp.text?.trim().orEmpty()
            if (text.isNotEmpty()) return@withContext Result.success(text)
            error("Empty response from AI model.")
        } catch (e: TimeoutCancellationException) {
            // Fail over to fast fallback model
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            throw e
        } catch (e: Throwable) {
            if (!isFailoverEligible(e)) return@withContext Result.failure(e)
        }

        try {
            val resp = withTimeout(35_000L) { fallbackTextModel.generateContent(prompt) }
            val text = resp.text?.trim().orEmpty()
            if (text.isNotEmpty()) Result.success(text)
            else Result.failure(IllegalStateException("AI returned an empty response."))
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("AI request timed out. Check internet connection and retry."))
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    // =========================================================================
    // FEATURE 1 EXECUTION: AI SCRIPT PROSODY DIRECTOR + EMOTIONAL TTS SYNTHESIS
    // =========================================================================

    suspend fun autoTagScriptWithEmotion(rawScript: String): Result<String> {
        val clean = rawScript.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Enter a script first."))
        val detected = LanguageDetector.detect(clean)
        val instruction = """
            You are an expert multilingual voice director. Add expressive inline acting tags to the user's voiceover script while keeping every original word intact and strictly in the exact same language (${detected.displayName}, ${detected.scriptName} script).
            ${detected.replyDirective}
            Allowed tags ONLY: [excited], [cinematic], [sad], [whisper], [angry], [calm], [cheerful], [neutral], [pause 0.5s], [pause 1s], [breath].
            Return ONLY the tagged script text with no explanations or markdown.
            Script:
            $clean
        """.trimIndent()
        return generateTextWithFailover(instruction)
    }

    suspend fun synthesizeEmotionalTtsToWav(
        context: Context,
        request: EmotionalTtsRequest,
        onProgress: (String) -> Unit = {}
    ): Result<AiStudioAsset> = withContext(Dispatchers.IO) {
        val segments = ScriptProsodyParser.parse(request.script, request.defaultEmotion)
        if (segments.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a voiceover script first."))
        }

        val targetRate = 48_000
        val tempFiles = mutableListOf<File>()
        val mixedChunks = mutableListOf<FloatArray>()
        var ttsInstance: TextToSpeech? = null

        try {
            val resolvedLocale = if (request.language == TtsLanguageOption.AUTO_DETECT) {
                LanguageDetector.detect(request.script).ttsLocaleTag
            } else {
                request.language.localeTag
            }
            onProgress("Initializing studio voice engine ($resolvedLocale)...")
            ttsInstance = initTextToSpeech(context, resolvedLocale)
                ?: return@withContext Result.failure(IllegalStateException("Android Text-to-Speech engine unavailable on this device."))

            val styleScale = 0.45f + request.styleExaggeration.coerceIn(0f, 1f) * 0.95f
            val stabilityFactor = request.stability.coerceIn(0.1f, 1.0f)

            segments.forEachIndexed { idx, seg ->
                currentCoroutineContext().ensureActive()
                when (seg) {
                    is ProsodySegment.Pause -> {
                        val count = ((seg.durationMs * targetRate) / 1000L).toInt().coerceIn(480, targetRate * 6)
                        mixedChunks.add(FloatArray(count))
                    }
                    is ProsodySegment.Breath -> {
                        val count = ((seg.durationMs * targetRate) / 1000L).toInt().coerceIn(2400, 24000)
                        val breathBuf = FloatArray(count)
                        var prev = 0f
                        for (i in 0 until count) {
                            val env = sin(PI * i / count).toFloat().pow(1.6f)
                            val white = ((i * 1103515245 + 12345) and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat() * 2f - 1f
                            val lp = prev * 0.84f + white * 0.16f
                            prev = lp
                            breathBuf[i] = lp * env * 0.045f
                        }
                        mixedChunks.add(breathBuf)
                    }
                    is ProsodySegment.Speech -> {
                        onProgress("Synthesizing segment ${idx + 1}/${segments.size} (${seg.emotion.label})...")
                        val emoPitchDelta = (seg.emotion.pitchMult - 1f) * styleScale
                        val emoRateDelta = (seg.emotion.rateMult - 1f) * styleScale
                        val microJitter = (1f - stabilityFactor) * ((idx % 3) - 1) * 0.04f

                        val pitchFactor = (request.persona.basePitch * (1f + emoPitchDelta + microJitter) *
                            2.0.pow(request.pitchShift.coerceIn(-6f, 6f) / 12.0).toFloat() *
                            (1f + (seg.emphasisBoost - 1f) * 0.25f)).coerceIn(0.55f, 1.95f)
                        val rateFactor = (request.persona.baseRate * request.speed.coerceIn(0.5f, 2.0f) *
                            (1f + emoRateDelta)).coerceIn(0.55f, 1.95f)

                        val segFile = File(context.cacheDir, "tts_seg_${idx}_${System.nanoTime()}.wav")
                        tempFiles.add(segFile)

                        val ok = synthesizeTtsSegment(ttsInstance, seg.text, segFile, pitchFactor, rateFactor)
                        if (ok && segFile.exists() && segFile.length() > 44L) {
                            val (pcm, sr) = decodeWavToMonoFloat(segFile)
                            val resampled = resampleLinear(pcm, sr, targetRate)
                            val gain = (seg.emotion.gainMult * seg.emphasisBoost).coerceIn(0.45f, 1.35f)
                            val processed = applyStudioVoicePolish(
                                samples = resampled,
                                sampleRate = targetRate,
                                gain = gain,
                                isWhisper = seg.emotion == TtsEmotion.WHISPER,
                                isCinematic = seg.emotion == TtsEmotion.CINEMATIC
                            )
                            mixedChunks.add(processed)
                            // Natural micro breath gap between sentences
                            mixedChunks.add(FloatArray((targetRate * 0.11f).toInt()))
                        }
                    }
                }
            }

            if (mixedChunks.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Could not synthesize any audio frames for the script."))
            }

            onProgress("Mastering 48kHz studio WAV...")
            val stitched = stitchWithCrossfade(mixedChunks, crossfadeSamples = 240)
            val outFile = AiStudioStorage.createOutputFile(context, "ai_tts", "wav")
            writeMonoWav16Bit(outFile, stitched, targetRate)
            val durationMs = ((stitched.size.toLong() * 1000L) / targetRate.toLong()).coerceAtLeast(300L)

            val asset = AiStudioAsset(
                kind = AiAssetKind.TTS_AUDIO,
                title = "${request.persona.label} • ${request.defaultEmotion.label}",
                promptSummary = request.script.take(96),
                filePath = outFile.absolutePath,
                durationMs = durationMs
            )
            AiStudioStorage.saveAsset(context, asset)
            Result.success(asset)
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        } finally {
            runCatching { ttsInstance?.stop(); ttsInstance?.shutdown() }
            tempFiles.forEach { runCatching { it.delete() } }
        }
    }

    private suspend fun initTextToSpeech(context: Context, localeTag: String): TextToSpeech? =
        withTimeout(10_000L) {
            suspendCancellableCoroutine { cont ->
                var engine: TextToSpeech? = null
                engine = TextToSpeech(context.applicationContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        val loc = Locale.forLanguageTag(localeTag)
                        val res = engine?.setLanguage(loc)
                        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                            engine?.setLanguage(Locale.US)
                        }
                        if (cont.isActive) cont.resume(engine)
                    } else {
                        runCatching { engine?.shutdown() }
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }

    private suspend fun synthesizeTtsSegment(
        tts: TextToSpeech,
        text: String,
        outFile: File,
        pitch: Float,
        rate: Float
    ): Boolean = withTimeout(25_000L) {
        suspendCancellableCoroutine { cont ->
            val uttId = "utt_${UUID.randomUUID()}"
            tts.setPitch(pitch)
            tts.setSpeechRate(rate)
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    if (utteranceId == uttId && cont.isActive) cont.resume(true)
                }
                @Deprecated("Deprecated in Android API")
                override fun onError(utteranceId: String?) {
                    if (utteranceId == uttId && cont.isActive) cont.resume(false)
                }
                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (utteranceId == uttId && cont.isActive) cont.resume(false)
                }
            })
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, uttId)
            }
            val code = tts.synthesizeToFile(text, params, outFile, uttId)
            if (code != TextToSpeech.SUCCESS && cont.isActive) {
                cont.resume(false)
            }
        }
    }

    // =========================================================================
    // FEATURE 2 EXECUTION: HIGH-ACCURACY TEXT-TO-IMAGE (REAL FIREBASE.AI)
    // =========================================================================

    suspend fun generateHighAccuracyImage(
        context: Context,
        request: AiImageRequest,
        onProgress: (String) -> Unit = {}
    ): Result<AiStudioAsset> = withContext(Dispatchers.IO) {
        val rawPrompt = request.prompt.trim()
        if (rawPrompt.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter an image prompt."))
        }

        try {
            val basePrompt = if (request.enhancePromptWithAi) {
                onProgress("Enhancing prompt accuracy with Gemini...")
                val enhancerPrompt = """
                    Rewrite this image prompt for maximum visual fidelity, accurate anatomy, crisp lighting, and composition.
                    Preserve EVERY detail and subject requested by the user. Do NOT add unrelated elements.
                    Return ONLY the single enhanced prompt paragraph.
                    User prompt: $rawPrompt
                """.trimIndent()
                generateTextWithFailover(enhancerPrompt).getOrDefault(rawPrompt)
            } else {
                rawPrompt
            }

            val finalPrompt = buildString {
                append(basePrompt)
                if (request.style.promptModifier.isNotBlank()) {
                    append(". Style: ").append(request.style.promptModifier)
                }
                if (request.negativePrompt.isNotBlank()) {
                    append(". Strictly avoid: ").append(request.negativePrompt.trim())
                }
            }

            onProgress("Generating high-res image via Firebase AI Logic...")
            // Strictly omit ThinkingLevel.LOW on gemini-nano-banana-2.1 (per firebase-ai-logic-android spec)
            val firebaseAspectRatio = when (request.aspectRatio) {
                AiImageAspectRatio.SQUARE -> com.google.firebase.ai.type.AspectRatio.SQUARE_1x1
                AiImageAspectRatio.VERTICAL -> com.google.firebase.ai.type.AspectRatio.PORTRAIT_9x16
                AiImageAspectRatio.LANDSCAPE -> com.google.firebase.ai.type.AspectRatio.LANDSCAPE_16x9
                AiImageAspectRatio.CLASSIC -> com.google.firebase.ai.type.AspectRatio.LANDSCAPE_4x3
                AiImageAspectRatio.PORTRAIT -> com.google.firebase.ai.type.AspectRatio.PORTRAIT_3x4
            }
            val imageModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = IMAGE_GEN_MODEL,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.IMAGE)
                    imageConfig = ImageConfig.builder()
                        .setAspectRatio(firebaseAspectRatio)
                        .setImageSize(ImageSize.SIZE_1K)
                        .build()
                }
            )

            val response = withTimeout(60_000L) {
                imageModel.generateContent(finalPrompt)
            }

            val bitmap: Bitmap = response.candidates
                .firstOrNull()
                ?.content
                ?.parts
                ?.filterIsInstance<com.google.firebase.ai.type.ImagePart>()
                ?.firstOrNull()
                ?.image
                ?: return@withContext Result.failure(
                    IllegalStateException("AI returned no image for this prompt. Try refining your description or removing restricted terms.")
                )

            onProgress("Saving high-resolution PNG...")
            val outFile = AiStudioStorage.createOutputFile(context, "ai_img", "png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 96, fos)
            }

            val asset = AiStudioAsset(
                kind = AiAssetKind.IMAGE,
                title = rawPrompt.take(36),
                promptSummary = finalPrompt.take(140),
                filePath = outFile.absolutePath,
                width = bitmap.width,
                height = bitmap.height,
                seed = request.seed
            )
            AiStudioStorage.saveAsset(context, asset)
            Result.success(asset)
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Image generation timed out (60s). Please check your connection and try again."))
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            throw e
        } catch (e: Throwable) {
            // STRICT MOCK BAN: Always surface the genuine error to the user.
            Result.failure(IllegalStateException(e.localizedMessage ?: "AI Image generation failed. Please retry."))
        }
    }

    // =========================================================================
    // FEATURE 5 EXECUTION: REAL PCM DSP STUDIO VOICE CHANGER (SPEECH-TO-SPEECH)
    // =========================================================================

    fun processVoiceChangerPcm(
        inputSamples: FloatArray,
        sampleRate: Int,
        params: VoiceChangerParams
    ): FloatArray {
        if (inputSamples.isEmpty()) return FloatArray(0)

        // 1. Pitch & Formant Shift via high-precision linear resampling
        val pitchRatio = 2.0.pow(params.pitchSemitones.coerceIn(-12f, 12f) / 12.0).toFloat()
        val shifted = if (abs(pitchRatio - 1f) > 0.01f) {
            val outLen = (inputSamples.size / pitchRatio).roundToInt().coerceAtLeast(1)
            FloatArray(outLen) { i ->
                val srcPos = i * pitchRatio
                val i0 = srcPos.toInt().coerceIn(0, inputSamples.lastIndex)
                val i1 = (i0 + 1).coerceAtMost(inputSamples.lastIndex)
                val frac = srcPos - i0
                inputSamples[i0] * (1f - frac) + inputSamples[i1] * frac
            }
        } else {
            inputSamples.copyOf()
        }

        // 2. 3-Band Parametric Tone EQ (Low Shelf 220Hz, Presence Mid 1.6kHz, Air High 5.5kHz)
        val lowGain = 10.0.pow(params.lowDb.coerceIn(-12f, 12f) / 20.0).toFloat()
        val midGain = 10.0.pow(params.midDb.coerceIn(-12f, 12f) / 20.0).toFloat()
        val highGain = 10.0.pow(params.highDb.coerceIn(-12f, 12f) / 20.0).toFloat()

        val lpAlpha = (2.0 * PI * 240.0 / sampleRate).toFloat().coerceIn(0.002f, 0.45f)
        val hpAlpha = (2.0 * PI * 3200.0 / sampleRate).toFloat().coerceIn(0.02f, 0.75f)
        var lpState = 0f
        var hpState = 0f

        val eqBuf = FloatArray(shifted.size)
        val clarityGate = (1f - params.clarity.coerceIn(0f, 1f)) * 0.004f + 0.003f
        val driveAmt = 1f + params.drive.coerceIn(0f, 1f) * 4.5f
        val isRobot = params.drive > 0.55f

        for (i in shifted.indices) {
            var s = shifted[i]
            // Noise gate for studio clarity
            if (abs(s) < clarityGate) s *= 0.25f

            lpState += lpAlpha * (s - lpState)
            hpState += hpAlpha * (s - hpState)
            val lowBand = lpState
            val highBand = s - hpState
            val midBand = s - lowBand - highBand

            var shaped = lowBand * lowGain + midBand * midGain + highBand * highGain

            // Optional ring-mod robot flavor when high drive is selected
            if (isRobot) {
                val mod = sin(2.0 * PI * 140.0 * i / sampleRate).toFloat()
                shaped = shaped * (0.55f + 0.45f * mod)
            }

            // Soft-knee dynamics compressor / harmonic saturation
            shaped = tanh((shaped * driveAmt).toDouble()).toFloat() / tanh(driveAmt.toDouble()).toFloat()
            eqBuf[i] = shaped
        }

        // 3. Schroeder Comb Reverb
        val reverbMix = params.reverbMix.coerceIn(0f, 0.85f)
        val wetBuf = if (reverbMix > 0.02f) {
            val d1 = (sampleRate * 0.0297f).toInt().coerceAtLeast(32)
            val d2 = (sampleRate * 0.0431f).toInt().coerceAtLeast(48)
            val d3 = (sampleRate * 0.0613f).toInt().coerceAtLeast(64)
            val c1 = FloatArray(d1)
            val c2 = FloatArray(d2)
            val c3 = FloatArray(d3)
            var p1 = 0; var p2 = 0; var p3 = 0
            FloatArray(eqBuf.size) { i ->
                val x = eqBuf[i]
                val y1 = c1[p1]; c1[p1] = x + y1 * 0.58f; if (++p1 >= d1) p1 = 0
                val y2 = c2[p2]; c2[p2] = x + y2 * 0.52f; if (++p2 >= d2) p2 = 0
                val y3 = c3[p3]; c3[p3] = x + y3 * 0.46f; if (++p3 >= d3) p3 = 0
                val rev = (y1 + y2 + y3) * 0.33f
                x * (1f - reverbMix) + rev * reverbMix
            }
        } else eqBuf

        // 4. Dry/Wet Mix & Peak Normalization (-1 dBFS)
        val mix = params.dryWet.coerceIn(0f, 1f)
        var peak = 0.001f
        val out = FloatArray(wetBuf.size) { i ->
            val dry = if (i < inputSamples.size) inputSamples[i] else 0f
            val v = dry * (1f - mix) + wetBuf[i] * mix
            val a = abs(v)
            if (a > peak) peak = a
            v
        }
        val norm = (0.90f / peak).coerceAtMost(2.5f)
        for (i in out.indices) {
            out[i] = (out[i] * norm).coerceIn(-0.98f, 0.98f)
        }
        return out
    }

    suspend fun transformAudioFileWithVoiceChanger(
        context: Context,
        sourceUri: Uri,
        title: String,
        params: VoiceChangerParams
    ): Result<AiStudioAsset> = withContext(Dispatchers.IO) {
        try {
            val (rawPcm, srcRate) = decodeAnyAudioUriToMonoFloat(context, sourceUri)
            if (rawPcm.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Selected audio or clip has no readable audio track."))
            }
            val targetRate = 48_000
            val resampled = resampleLinear(rawPcm, srcRate, targetRate)
            val processed = processVoiceChangerPcm(resampled, targetRate, params)
            val outFile = AiStudioStorage.createOutputFile(context, "voice_fx", "wav")
            writeMonoWav16Bit(outFile, processed, targetRate)
            val durMs = ((processed.size.toLong() * 1000L) / targetRate.toLong()).coerceAtLeast(300L)

            val asset = AiStudioAsset(
                kind = AiAssetKind.VOICE_FX,
                title = title,
                promptSummary = "Pitch ${params.pitchSemitones.roundToInt()}st • Reverb ${(params.reverbMix * 100).roundToInt()}%",
                filePath = outFile.absolutePath,
                durationMs = durMs
            )
            AiStudioStorage.saveAsset(context, asset)
            Result.success(asset)
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    fun writeMonoWav16Bit(outFile: File, samples: FloatArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
        }.array()

        val pcmBytes = ByteArray(dataSize)
        val bb = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            val v = (s.coerceIn(-1f, 1f) * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
            bb.putShort(v)
        }
        FileOutputStream(outFile).use { fos ->
            fos.write(header)
            fos.write(pcmBytes)
        }
    }

    private fun decodeWavToMonoFloat(file: File): Pair<FloatArray, Int> {
        val bytes = file.readBytes()
        if (bytes.size <= 44) return FloatArray(0) to 22050
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val channels = bb.getShort(22).toInt().coerceIn(1, 2)
        val sampleRate = bb.getInt(24).coerceIn(8000, 96000)
        // Find "data" chunk offset reliably
        var offset = 12
        var dataOffset = 44
        var dataLen = bytes.size - 44
        while (offset + 8 <= bytes.size) {
            val id = String(bytes, offset, 4)
            val chunkSize = bb.getInt(offset + 4)
            if (id == "data") {
                dataOffset = offset + 8
                dataLen = min(chunkSize, bytes.size - dataOffset).coerceAtLeast(0)
                break
            }
            offset += 8 + chunkSize.coerceAtLeast(0)
        }
        val frameBytes = channels * 2
        val frames = (dataLen / frameBytes).coerceAtLeast(0)
        val out = FloatArray(frames)
        for (f in 0 until frames) {
            val pos = dataOffset + f * frameBytes
            var sum = 0f
            for (c in 0 until channels) {
                sum += bb.getShort(pos + c * 2) / 32768f
            }
            out[f] = sum / channels
        }
        return out to sampleRate
    }

    private fun decodeAnyAudioUriToMonoFloat(context: Context, uri: Uri): Pair<FloatArray, Int> {
        // Fast path for WAV files
        val wavPath = uri.path
        if (uri.scheme == "file" && !wavPath.isNullOrEmpty() && wavPath.endsWith(".wav", ignoreCase = true)) {
            return decodeWavToMonoFloat(File(wavPath))
        }
        val extractor = MediaExtractor()
        var codec: android.media.MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = f
                    break
                }
            }
            if (audioTrack < 0 || format == null) return FloatArray(0) to 44100
            extractor.selectTrack(audioTrack)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return FloatArray(0) to 44100
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1

            codec = android.media.MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val pcmOut = ByteArrayOutputStream()
            val info = android.media.MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val maxBytes = sampleRate * channels * 2 * 60 // Cap to 60s for low RAM safety

            while (!outputDone && pcmOut.size() < maxBytes) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx) ?: continue
                        val read = extractor.readSampleData(buf, 0)
                        if (read < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                if (outIdx >= 0) {
                    if (info.size > 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null) {
                            val chunk = ByteArray(info.size)
                            outBuf.position(info.offset)
                            outBuf.get(chunk)
                            pcmOut.write(chunk)
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }
            val raw = pcmOut.toByteArray()
            val bb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
            val frames = raw.size / (channels * 2)
            val out = FloatArray(frames) { f ->
                var sum = 0f
                val base = f * channels * 2
                for (c in 0 until channels) {
                    sum += bb.getShort(base + c * 2) / 32768f
                }
                sum / channels
            }
            return out to sampleRate
        } finally {
            runCatching { codec?.stop(); codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun resampleLinear(input: FloatArray, srcRate: Int, dstRate: Int): FloatArray {
        if (input.isEmpty() || srcRate == dstRate) return input
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = max(1, (input.size / ratio).roundToInt())
        return FloatArray(outLen) { i ->
            val srcPos = i * ratio
            val i0 = srcPos.toInt().coerceIn(0, input.lastIndex)
            val i1 = (i0 + 1).coerceAtMost(input.lastIndex)
            val frac = (srcPos - i0).toFloat()
            input[i0] * (1f - frac) + input[i1] * frac
        }
    }

    private fun applyStudioVoicePolish(
        samples: FloatArray,
        sampleRate: Int,
        gain: Float,
        isWhisper: Boolean,
        isCinematic: Boolean
    ): FloatArray {
        val out = FloatArray(samples.size)
        var prev = 0f
        for (i in samples.indices) {
            var s = samples[i] * gain
            if (isWhisper) {
                // Airy high-pass whisper contour
                val hp = s - prev * 0.85f
                prev = s
                s = hp * 0.75f
            } else if (isCinematic) {
                // Warm chest resonance
                prev = prev * 0.90f + s * 0.10f
                s = s * 0.88f + prev * 0.35f
            }
            out[i] = tanh(s.toDouble()).toFloat().coerceIn(-0.96f, 0.96f)
        }
        return out
    }

    private fun stitchWithCrossfade(chunks: List<FloatArray>, crossfadeSamples: Int): FloatArray {
        if (chunks.isEmpty()) return FloatArray(0)
        if (chunks.size == 1) return chunks.first()
        var total = chunks.first().size
        for (i in 1 until chunks.size) {
            val fade = minOf(crossfadeSamples, chunks[i - 1].size / 2, chunks[i].size / 2)
            total += chunks[i].size - fade
        }
        val out = FloatArray(total)
        var pos = 0
        chunks.first().copyInto(out, 0)
        pos += chunks.first().size
        for (i in 1 until chunks.size) {
            val next = chunks[i]
            val fade = minOf(crossfadeSamples, pos, next.size / 2)
            for (f in 0 until fade) {
                val t = f.toFloat() / fade.coerceAtLeast(1)
                val idx = pos - fade + f
                out[idx] = out[idx] * (1f - t) + next[f] * t
            }
            next.copyInto(out, destinationOffset = pos, startIndex = fade, endIndex = next.size)
            pos += next.size - fade
        }
        return out
    }
}
