package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AspectRatioOption
import com.example.model.ColorGradingConfig
import com.example.model.ColorLutPreset
import com.example.model.ExportPreset
import com.example.model.QualityEnhancePreset
import com.example.model.StarterProjectTemplate
import com.example.model.TemplateCategory
import com.example.model.TemplateSceneSpec
import com.example.model.TextAnimationPreset
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import com.example.model.TransitionConfig
import com.example.model.TransitionEasing
import com.example.model.TransitionPreset
import com.example.model.VideoEffectClip
import com.example.model.VideoEffectType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AutoCutSlot(
    val clipIndex: Int,
    val trimDurationMs: Long,
    val speed: Float,
    val captionText: String
)

data class AutoCutReelPlan(
    val suggestedTitle: String,
    val bgmCategory: String,
    val filterPresetId: String,
    val transitionPresetId: String,
    val slots: List<AutoCutSlot>
)

enum class AiVisualStudioTool(val label: String, val subtitle: String) {
    MAGIC_ERASER("AI Magic Eraser", "Remove unwanted people, mics, wires or clutter"),
    PHOTO_EXPAND("AI Photo Expand", "Outpaint & expand borders to fill 16:9 or 9:16"),
    THUMBNAIL_MAKER("Thumbnail & Poster", "Generate high-CTR YouTube Thumbnails & Posters"),
    STICKER_CUTOUT("Sticker Cutout", "Create die-cut creator stickers with crisp outline"),
    AI_FACE_STYLE("AI Portrait Style", "Restyle frame into studio glam, anime or cinema look")
}

data class CreatorGrowthAudit(
    val retentionScore: Int,
    val hooks: List<String>,
    val hashtags: List<String>,
    val bestPostingTip: String,
    val improvementTip: String
)

/**
 * Cloud-powered Firebase AI Logic engines for Create Edit's competitor Pro AI features:
 * - One-Tap AI AutoCut Beat-Sync Reel Planner (structured JSON)
 * - AI Magic Eraser, Photo Expand, Thumbnail/Poster Maker, Sticker Cutout (Gemini Nano Banana 2.1)
 * - Multi-Language AI Auto-Dubbing Script Translator
 * - Creator Hub Viral Retention & Hook Analyzer
 *
 * Strictly uses Firebase AI Logic (`Firebase.ai`) with ThinkingLevel.LOW on gemini-4-hydrogen,
 * automatic transient failover to gemini-3.5-flash-lite (ThinkingLevel.MINIMAL), and zero mock fallbacks.
 */
object ProOnlineAiEngines {

    private const val TAG = "ProOnlineAiEngines"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L
    private const val IMAGE_TIMEOUT_MS = 60_000L

    private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_PHRASES = listOf(
        "unavailable", "overloaded", "high demand", "resource exhausted",
        "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
    )

    private val autoCutSchema = Schema.obj(
        properties = mapOf(
            "suggestedTitle" to Schema.string("Short punchy title for the auto-edited Reel"),
            "bgmCategory" to Schema.string("Music vibe tag such as Phonk, Lofi, Cinematic, Pop, HipHop"),
            "filterPresetId" to Schema.string("One of: cinema, vibrant, warm_sunset, moody, teal_orange, cyber"),
            "transitionPresetId" to Schema.string("One of: zoom_in, glitch, whip_left, dissolve, flash"),
            "slots" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "clipIndex" to Schema.integer("Zero-based index of the source clip"),
                        "trimDurationMs" to Schema.integer("Beat-synced clip duration in ms between 900 and 4500"),
                        "speed" to Schema.double("Playback speed multiplier between 0.5 and 2.0"),
                        "captionText" to Schema.string("Short 2-5 word punchy on-screen caption")
                    )
                ),
                description = "Ordered beat-synced edit slots"
            )
        )
    )

    private val analyticsSchema = Schema.obj(
        properties = mapOf(
            "retentionScore" to Schema.integer("Estimated viral retention score 55 to 98"),
            "hooks" to Schema.array(Schema.string(), "3 scroll-stopping first-3-second hooks"),
            "hashtags" to Schema.array(Schema.string(), "6 high-reach hashtags"),
            "bestPostingTip" to Schema.string("Best posting cadence and title tip"),
            "improvementTip" to Schema.string("Top concrete editing improvement for higher watch time")
        )
    )

    private fun autoCutConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = autoCutSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun analyticsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analyticsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryAutoCutModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = autoCutConfig(ThinkingLevel.LOW))
    }
    private val fallbackAutoCutModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = autoCutConfig(ThinkingLevel.MINIMAL))
    }

    private val primaryAnalyticsModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = analyticsConfig(ThinkingLevel.LOW))
    }
    private val fallbackAnalyticsModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = analyticsConfig(ThinkingLevel.MINIMAL))
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = textConfig(ThinkingLevel.LOW))
    }
    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = textConfig(ThinkingLevel.MINIMAL))
    }

    private val sfxSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Short crisp SFX title"),
            "baseFreqHz" to Schema.double("Starting frequency Hz between 32 and 3800"),
            "endFreqHz" to Schema.double("Ending frequency Hz between 28 and 3800"),
            "noiseMix" to Schema.double("White/filtered noise mix ratio between 0.0 and 1.0"),
            "decayRate" to Schema.double("Exponential envelope decay rate between 0.6 and 12.0"),
            "modHz" to Schema.double("LFO modulation frequency Hz between 0.0 and 60.0"),
            "durationMs" to Schema.integer("Total SFX duration in ms between 300 and 4000"),
            "waveform" to Schema.enumeration(listOf("SINE", "SAW", "SQUARE", "NOISE_BURST", "FM_BELL"))
        )
    )

    private fun sfxConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = sfxSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primarySfxModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = sfxConfig(ThinkingLevel.LOW))
    }
    private val fallbackSfxModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = sfxConfig(ThinkingLevel.MINIMAL))
    }

    private val trendingTemplatesSchema = Schema.obj(
        properties = mapOf(
            "templates" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string("Short viral template title like 'Sigma Phonk Velocity'"),
                        "category" to Schema.enumeration(listOf("REELS", "YOUTUBE", "CINEMATIC", "PROMO", "VLOG")),
                        "tagline" to Schema.string("1-sentence description of vibe, cuts & music"),
                        "aspectRatio" to Schema.enumeration(listOf("RATIO_9_16", "RATIO_16_9", "RATIO_1_1")),
                        "audioTrackId" to Schema.enumeration(
                            listOf(
                                "drift_phonk_808", "gym_phonk_beast", "brazil_funk_bounce",
                                "hyperpop_rush", "anime_fight_synth", "bhangra_dhol_energy",
                                "desi_gully_hiphop", "lofi_rainy_study", "esports_dubstep",
                                "epic_trailer_brass", "luxury_fashion_trap", "kpop_dance_pop"
                            )
                        ),
                        "lutPreset" to Schema.enumeration(
                            listOf("ANIME_VIBRANT", "TEAL_ORANGE", "MOODY_DARK", "GOLDEN_HOUR", "CRISP_VLOG", "WARM_VINTAGE")
                        ),
                        "effectType" to Schema.enumeration(
                            listOf("TIME_ECHO_4D", "SEISMIC_4D", "HOLO_WARP_4D", "ANAMORPHIC_STREAK", "NEON_SPEED_LINES", "RGB_SHIFT", "HALATION_CINEMA")
                        ),
                        "transitionPreset" to Schema.enumeration(
                            listOf("GLITCH_CUT", "WHIP_BLUR", "ZOOM_IN", "CUBE_3D", "SWIRL_SPIN", "DISSOLVE")
                        ),
                        "popularityLabel" to Schema.string("Short social proof badge like 'Live Viral' or 'Hot Trend'"),
                        "headline1" to Schema.string("2-4 word uppercase scene 1 title"),
                        "headline2" to Schema.string("2-4 word uppercase scene 2 title"),
                        "captionHook" to Schema.string("2-4 word overlay hook text"),
                        "tags" to Schema.array(Schema.string(), "3-5 search tags")
                    )
                ),
                description = "4 fresh trending mobile video editing templates"
            )
        )
    )

    private fun trendingTemplatesConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = trendingTemplatesSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryTemplatesModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = trendingTemplatesConfig(ThinkingLevel.LOW))
    }
    private val fallbackTemplatesModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = trendingTemplatesConfig(ThinkingLevel.MINIMAL))
    }

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateAutoCutReelPlan(
        vibe: String,
        clipNames: List<String>,
        targetBpm: Int = 124
    ): Result<AutoCutReelPlan> {
        return try {
            val safeCount = clipNames.size.coerceAtLeast(1)
            val prompt = buildString {
                append("Create a beat-synced short-form video edit plan (CapCut AutoCut style) for ")
                append("$safeCount clips (${clipNames.joinToString(", ")}) with vibe '$vibe' at $targetBpm BPM. ")
                append("Return one slot per clipIndex from 0 to ${safeCount - 1} with rhythmic trimDurationMs (900-4000ms), ")
                append("dynamic speed (0.75-1.6), and short punchy captions.")
            }
            val rawJson = runWithFallback(primaryAutoCutModel, fallbackAutoCutModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("AI AutoCut returned an empty plan."))
            }
            val json = JSONObject(rawJson)
            val arr = json.optJSONArray("slots")
            val slots = mutableListOf<AutoCutSlot>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    slots.add(
                        AutoCutSlot(
                            clipIndex = item.optInt("clipIndex", i).coerceIn(0, safeCount - 1),
                            trimDurationMs = item.optLong("trimDurationMs", 1800L).coerceIn(600L, 6000L),
                            speed = item.optDouble("speed", 1.0).toFloat().coerceIn(0.5f, 2.5f),
                            captionText = item.optString("captionText", "").trim().take(60)
                        )
                    )
                }
            }
            Result.success(
                AutoCutReelPlan(
                    suggestedTitle = json.optString("suggestedTitle", "$vibe AutoCut Reel").take(80),
                    bgmCategory = json.optString("bgmCategory", vibe).take(32),
                    filterPresetId = json.optString("filterPresetId", "cinema"),
                    transitionPresetId = json.optString("transitionPresetId", "zoom_in"),
                    slots = slots
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AutoCut plan generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun runAiVisualStudio(
        tool: AiVisualStudioTool,
        sourceBitmap: Bitmap?,
        instruction: String
    ): Result<Bitmap> {
        return try {
            val cleanPrompt = instruction.trim()
            val fullInstruction = when (tool) {
                AiVisualStudioTool.MAGIC_ERASER ->
                    "Cleanly erase and seamlessly inpaint the unwanted object from this photo while preserving the natural background, lighting, and sharpness. Object to remove: ${cleanPrompt.ifBlank { "unwanted background distractions and clutter" }}."
                AiVisualStudioTool.PHOTO_EXPAND ->
                    "Outpaint and seamlessly expand the edges of this image into a wider cinematic frame with matching lighting and perspective. Context: ${cleanPrompt.ifBlank { "natural cinematic studio continuation" }}."
                AiVisualStudioTool.THUMBNAIL_MAKER ->
                    "Design an ultra-crisp, high-CTR YouTube thumbnail / viral poster artwork with dramatic studio lighting, vivid color contrast, and clean focal composition for: ${cleanPrompt.ifBlank { "Pro Video Editing Tutorial" }}."
                AiVisualStudioTool.STICKER_CUTOUT ->
                    "Isolate the primary subject as a vibrant die-cut creator sticker with a clean bold white sticker border centered on a solid dark backdrop. Subject details: ${cleanPrompt.ifBlank { "main foreground subject" }}."
                AiVisualStudioTool.AI_FACE_STYLE ->
                    "Transform this portrait with professional cinema relighting and artistic style while preserving facial identity: ${cleanPrompt.ifBlank { "cinematic magazine portrait with soft rim light" }}."
            }

            val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                val response = if (sourceBitmap != null) {
                    imageModel.generateContent(
                        content {
                            image(sourceBitmap)
                            text(fullInstruction)
                        }
                    )
                } else {
                    imageModel.generateContent(fullInstruction)
                }
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()?.image
            }
            if (bitmap != null) {
                Result.success(bitmap)
            } else {
                Result.failure(IllegalStateException("AI visual model returned no image."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Visual Studio (${tool.name}) failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateAiDubbingScript(
        sourceText: String,
        targetLanguage: String,
        tone: String
    ): Result<String> {
        return try {
            val prompt = "Translate and adapt this video narration script into natural, spoken $targetLanguage " +
                "with a $tone delivery style so its spoken duration closely matches the original for lip-sync dubbing. " +
                "Return ONLY the dubbed script text ready for voiceover:\n\n$sourceText"
            val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString().trim()
            }
            if (result.isBlank()) {
                Result.failure(IllegalStateException("AI Dubbing returned empty text."))
            } else {
                Result.success(result)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Dubbing failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzeCreatorGrowth(
        projectSummary: String,
        platform: String
    ): Result<CreatorGrowthAudit> {
        return try {
            val detected = LanguageDetector.detect(projectSummary)
            val prompt = "Act as a top $platform video retention strategist. Analyze this video project summary: " +
                "$projectSummary. ${detected.replyDirective} Return a realistic retentionScore (55-98), " +
                "3 punchy hooks in ${detected.displayName}, 6 high-reach hashtags, one bestPostingTip, " +
                "and one specific editing improvementTip."
            val rawJson = runWithFallback(primaryAnalyticsModel, fallbackAnalyticsModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Creator analytics returned empty JSON."))
            }
            val json = JSONObject(rawJson)
            val hooksArr = json.optJSONArray("hooks")
            val tagsArr = json.optJSONArray("hashtags")
            val hooks = buildList {
                if (hooksArr != null) {
                    for (i in 0 until hooksArr.length()) add(hooksArr.optString(i))
                }
            }.filter { it.isNotBlank() }
            val tags = buildList {
                if (tagsArr != null) {
                    for (i in 0 until tagsArr.length()) add(tagsArr.optString(i))
                }
            }.filter { it.isNotBlank() }

            Result.success(
                CreatorGrowthAudit(
                    retentionScore = json.optInt("retentionScore", 82).coerceIn(50, 99),
                    hooks = hooks,
                    hashtags = tags,
                    bestPostingTip = json.optString("bestPostingTip", "Post during peak evening engagement hours."),
                    improvementTip = json.optString("improvementTip", "Add a visual pattern interrupt within the first 2.5 seconds.")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Creator growth analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateAiSfxParameters(
        description: String
    ): Result<com.example.media.SoundEffectsCatalog.AiSfxParameters> {
        return try {
            val clean = description.trim().ifBlank { "cinematic cyberpunk laser bass drop" }
            val prompt = "Design precise procedural DSP synthesizer parameters for a realistic sound effect matching: '$clean'. " +
                "Choose baseFreqHz, endFreqHz, noiseMix (0..1), decayRate (0.6..12), modHz (0..60), durationMs (300..4000), and waveform."
            val rawJson = runWithFallback(primarySfxModel, fallbackSfxModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("AI SFX synthesizer returned empty JSON."))
            }
            val json = JSONObject(rawJson)
            val wfStr = json.optString("waveform", "SINE")
            val wf = runCatching {
                com.example.media.SoundEffectsCatalog.CustomSfxWaveform.valueOf(wfStr)
            }.getOrDefault(com.example.media.SoundEffectsCatalog.CustomSfxWaveform.SINE)
            Result.success(
                com.example.media.SoundEffectsCatalog.AiSfxParameters(
                    title = json.optString("title", clean.take(26)).ifBlank { clean.take(26) },
                    baseFreqHz = json.optDouble("baseFreqHz", 240.0).toFloat().coerceIn(28f, 4800f),
                    endFreqHz = json.optDouble("endFreqHz", 55.0).toFloat().coerceIn(24f, 4800f),
                    noiseMix = json.optDouble("noiseMix", 0.25).toFloat().coerceIn(0f, 1f),
                    decayRate = json.optDouble("decayRate", 3.2).toFloat().coerceIn(0.4f, 14f),
                    modHz = json.optDouble("modHz", 12.0).toFloat().coerceIn(0f, 80f),
                    durationMs = json.optLong("durationMs", 1200L).coerceIn(250L, 4500L),
                    waveform = wf
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI SFX parameter generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun fetchLiveTrendingTemplates(
        topicFilter: String = "",
        liveTrendSignals: List<com.example.network.TrendSignal> = emptyList()
    ): Result<List<StarterProjectTemplate>> {
        return try {
            val cleanTopic = topicFilter.trim()
            val signalSummary = liveTrendSignals.take(6).joinToString("; ") { sig ->
                if (sig.heatLabel.isNotBlank()) "${sig.topic} [${sig.heatLabel}]" else sig.topic
            }
            val prompt = buildString {
                append("Generate 4 fresh, viral CapCut-style mobile video editing templates ")
                if (cleanTopic.isNotBlank()) {
                    append("focused on the trend/search topic '$cleanTopic' ")
                } else {
                    append("spanning trending Instagram Reels, YouTube Shorts, Gaming, Desi & Aesthetic edits ")
                }
                if (signalSummary.isNotBlank()) {
                    append("incorporating today's real-time online trending signals ($signalSummary) into punchy titles, hooks, and search tags ")
                }
                append("with matching built-in audioTrackId, LUT, effectType, transitionPreset, headlines and search tags.")
            }
            val rawJson = runWithFallback(primaryTemplatesModel, fallbackTemplatesModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Live trending feed returned empty data."))
            }
            val json = JSONObject(rawJson)
            val arr = json.optJSONArray("templates")
                ?: return Result.failure(IllegalStateException("Live trending feed had no templates array."))

            val stamp = System.currentTimeMillis()
            val palettePairs = listOf(
                0xFF00E5FFL to 0xFF7C3AEDL,
                0xFFEC4899L to 0xFF38BDF8L,
                0xFFF97316L to 0xFFFACC15L,
                0xFF10B981L to 0xFF0EA5E9L
            )
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "Trending Viral Edit ${i + 1}").trim().take(40)
                    val category = runCatching {
                        TemplateCategory.valueOf(obj.optString("category", "REELS"))
                    }.getOrDefault(TemplateCategory.REELS)
                    val ratio = runCatching {
                        AspectRatioOption.valueOf(obj.optString("aspectRatio", "RATIO_9_16"))
                    }.getOrDefault(AspectRatioOption.RATIO_9_16)
                    val lut = runCatching {
                        ColorLutPreset.valueOf(obj.optString("lutPreset", "ANIME_VIBRANT"))
                    }.getOrDefault(ColorLutPreset.ANIME_VIBRANT)
                    val fxType = runCatching {
                        VideoEffectType.valueOf(obj.optString("effectType", "TIME_ECHO_4D"))
                    }.getOrDefault(VideoEffectType.TIME_ECHO_4D)
                    val trans = runCatching {
                        TransitionPreset.valueOf(obj.optString("transitionPreset", "GLITCH_CUT"))
                    }.getOrDefault(TransitionPreset.GLITCH_CUT)
                    val (accentA, accentB) = palettePairs[i % palettePairs.size]
                    val h1 = obj.optString("headline1", "TRENDING NOW").uppercase().take(28)
                    val h2 = obj.optString("headline2", "NEXT CLIP").uppercase().take(28)
                    val hook = obj.optString("captionHook", name.uppercase()).take(34)
                    val tagsArr = obj.optJSONArray("tags")
                    val tags = buildList {
                        if (tagsArr != null) {
                            for (t in 0 until tagsArr.length()) add(tagsArr.optString(t))
                        }
                        if (cleanTopic.isNotBlank()) add(cleanTopic.lowercase())
                        add("live")
                        add("trending")
                    }.filter { it.isNotBlank() }.distinct()

                    add(
                        StarterProjectTemplate(
                            id = "tpl_live_${stamp}_$i",
                            name = name,
                            category = category,
                            tagline = obj.optString("tagline", "Fresh live trending beat-sync edit.").take(110),
                            aspectRatio = ratio,
                            accentHexA = accentA,
                            accentHexB = accentB,
                            audioTrackId = obj.optString("audioTrackId", "drift_phonk_808"),
                            audioVolume = 0.80f,
                            colorGrading = ColorGradingConfig(
                                contrast = 0.16f,
                                vibrance = 0.18f,
                                lutPreset = lut,
                                lutIntensity = 0.72f
                            ),
                            qualityPreset = QualityEnhancePreset.VIVID_HDR,
                            scenes = listOf(
                                TemplateSceneSpec(
                                    sceneTag = "TREND • 01",
                                    headline = h1,
                                    subtitle = "Tap to drop your opening clip",
                                    durationMs = 2800L,
                                    startColorInt = 0xFF090D16.toInt(),
                                    midColorInt = accentA.toInt(),
                                    endColorInt = 0xFF1E1B4B.toInt(),
                                    transitionOut = TransitionConfig(
                                        preset = trans,
                                        durationMs = 400L,
                                        easing = TransitionEasing.PUNCH
                                    )
                                ),
                                TemplateSceneSpec(
                                    sceneTag = "DROP • 02",
                                    headline = h2,
                                    subtitle = "Beat-synced main showcase clip",
                                    durationMs = 3400L,
                                    startColorInt = 0xFF0F172A.toInt(),
                                    midColorInt = accentB.toInt(),
                                    endColorInt = 0xFF090D16.toInt()
                                )
                            ),
                            textOverlays = listOf(
                                TextOverlayItem(
                                    text = hook,
                                    font = TextTitleFont.BEBAS_NEUE,
                                    fontSizeSp = 50f,
                                    textColorHex = 0xFFFFFFFF,
                                    outlineColorHex = 0xFF000000,
                                    outlineWidthDp = 4f,
                                    glowColorHex = accentA,
                                    glowIntensity = 0.80f,
                                    positionX = 0f,
                                    positionY = 0.56f,
                                    startTimeMs = 250L,
                                    durationMs = 2400L,
                                    entryAnimation = TextAnimationPreset.POP_SCALE
                                )
                            ),
                            effectClips = listOf(
                                VideoEffectClip(
                                    type = fxType,
                                    startTimeMs = 2600L,
                                    durationMs = 2800L,
                                    intensity = fxType.defaultIntensity
                                )
                            ),
                            recommendedExportPreset = if (ratio == AspectRatioOption.RATIO_16_9) {
                                ExportPreset.YOUTUBE_4K
                            } else {
                                ExportPreset.SOCIAL_1080_60
                            },
                            isTrending = true,
                            isNew = true,
                            popularityLabel = obj.optString("popularityLabel", "Live Hot").take(18),
                            tags = tags,
                            isLiveOnline = true,
                            trendSourceLabel = cleanTopic.ifBlank {
                                liveTrendSignals.getOrNull(i)?.topic ?: "Live Web Trends"
                            }.take(48)
                        )
                    )
                }
            }
            if (parsed.isEmpty()) {
                Result.failure(IllegalStateException("Could not parse live trending templates."))
            } else {
                Result.success(parsed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fetching live trending templates failed", e)
            Result.failure(e)
        }
    }
}
