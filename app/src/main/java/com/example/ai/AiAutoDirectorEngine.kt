package com.example.ai

import android.util.Log
import com.example.model.AspectRatioOption
import com.example.model.BeatReactiveMode
import com.example.model.ColorLutPreset
import com.example.model.SpeedCurvePreset
import com.example.model.TransitionPreset
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiDirectorBlueprint(
    val title: String,
    val vibeSummary: String,
    val engineSourceLabel: String,
    val aspectRatio: AspectRatioOption,
    val lutPreset: ColorLutPreset,
    val speedCurvePreset: SpeedCurvePreset,
    val transitionPreset: TransitionPreset,
    val beatReactiveMode: BeatReactiveMode,
    val beatSensitivity: Float = 0.85f,
    val beatFlashAmount: Float = 0.35f,
    val beatAccentColorHex: Long = 0xFF00E5FFL,
    val enableColorPop: Boolean = false,
    val enableSubjectAura: Boolean = false,
    val subjectOutlineColorHex: Long = 0xFF00E5FFL,
    val bgDim: Float = 0.0f,
    val behindSubjectTitle: String = "",
    val hookCaption: String = "",
    val bgmTrackId: String = "drift_phonk_808",
    val bgmVolume: Float = 0.78f,
    val slotDurationsMs: List<Long> = emptyList()
)

/**
 * Prompt-to-Full-Timeline AI Director:
 * Turns a single English/Hindi/Hinglish creative prompt into a multi-layer timeline edit
 * combining beat-reactive GPU shaders, speed curves, LUT grading, person cutout Saber aura + Color-Pop,
 * 3D text behind the subject, hook captions, transitions, and matching BGM.
 *
 * Uses Firebase AI Logic (`Firebase.ai` on `gemini-4-hydrogen` with ThinkingLevel.LOW and automatic
 * transient failover to `gemini-3.5-flash-lite`), plus a deterministic local mood/beat fallback
 * for instant offline editing.
 */
object AiAutoDirectorEngine {

    private const val TAG = "AiAutoDirectorEngine"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_PHRASES = listOf(
        "unavailable", "overloaded", "high demand", "resource exhausted",
        "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
    )

    private val directorSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Short punchy edit project title"),
            "vibeSummary" to Schema.string("1-sentence summary of pacing, color look, and VFX applied"),
            "aspectRatio" to Schema.enumeration(
                listOf("RATIO_9_16", "RATIO_16_9", "RATIO_1_1", "RATIO_4_5")
            ),
            "lutPreset" to Schema.enumeration(
                listOf(
                    "TEAL_ORANGE", "MOODY_DARK", "WARM_VINTAGE", "CRISP_VLOG",
                    "BW_NOIR", "ANIME_VIBRANT", "GOLDEN_HOUR"
                )
            ),
            "speedCurvePreset" to Schema.enumeration(
                listOf("NONE", "MONTAGE", "BULLET", "EASE_IN_OUT", "HERO", "JUMP_CUT")
            ),
            "transitionPreset" to Schema.enumeration(
                listOf("ZOOM_IN", "GLITCH_CUT", "WHIP_BLUR", "CUBE_3D", "SWIRL_SPIN", "DISSOLVE", "CROSS_FADE")
            ),
            "beatReactiveMode" to Schema.enumeration(
                listOf("NONE", "ZOOM_PUNCH", "RGB_SHOCKWAVE", "NEON_FLASH", "SEISMIC_KICK", "GLITCH_PULSE", "ATTITUDE_COMBO")
            ),
            "beatAccentColorHex" to Schema.string("Hex color string like #00E5FF, #FF0055, #FACC15, or #A855F7"),
            "enableColorPop" to Schema.boolean("True for moody/subject-focus B&W background with vivid subject"),
            "enableSubjectAura" to Schema.boolean("True to draw glowing neon Saber outline around the person cutout"),
            "bgDim" to Schema.double("Background spotlight dim amount between 0.0 and 0.65"),
            "behindSubjectTitle" to Schema.string("Short 1-3 word bold uppercase text behind person, or empty string if none"),
            "hookCaption" to Schema.string("Short 3-6 word viral opening hook caption"),
            "bgmTrackId" to Schema.enumeration(
                listOf(
                    "drift_phonk_808", "gym_phonk_beast", "brazil_funk_bounce",
                    "hyperpop_rush", "esports_dubstep", "cyber_darkwave",
                    "anime_fight_synth", "epic_trailer_brass", "minimal_emotional_piano",
                    "sunny_acoustic_vlog", "tropical_travel_house", "desi_gully_hiphop",
                    "bhangra_dhol_energy", "desi_lofi_sitar", "luxury_fashion_trap"
                )
            ),
            "slotDurationsMs" to Schema.array(
                items = Schema.integer("Beat-synced target duration in ms between 900 and 5000"),
                description = "Target duration per clip in timeline order"
            )
        )
    )

    private fun directorConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = directorSchema
        maxOutputTokens = 3072
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = directorConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = directorConfig(ThinkingLevel.MINIMAL)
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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI Director timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary AI Director hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    /**
     * Generates a complete multi-layer edit blueprint from a single prompt.
     * Uses Gemini via Firebase AI Logic when [allowOnline] is true, and seamlessly falls back
     * to [buildOfflineBlueprint] when offline or if cloud inference is unavailable.
     */
    suspend fun generateBlueprint(
        userPrompt: String,
        clipNames: List<String>,
        allowOnline: Boolean
    ): AiDirectorBlueprint {
        val cleanPrompt = userPrompt.trim().ifBlank { "Attitude phonk beat sync edit" }
        val clipCount = clipNames.size.coerceAtLeast(1)
        if (!allowOnline) {
            return buildOfflineBlueprint(
                prompt = cleanPrompt,
                clipCount = clipCount,
                isOnlineFallback = false
            )
        }

        return try {
            val fullPrompt = buildString {
                append("You are an elite mobile & desktop NLE video director. ")
                append("Convert this creator brief into a complete multi-layer video edit plan: ")
                append("\"$cleanPrompt\". ")
                append("Timeline currently has $clipCount clips (${clipNames.take(6).joinToString(", ")}). ")
                append("Pick rhythmic slotDurationsMs (one entry per clip), a cohesive LUT, SpeedCurvePreset, ")
                append("TransitionPreset, BeatReactiveMode, optional Person Color-Pop / Saber Aura / BG Dim, ")
                append("behindSubjectTitle (short 1-3 uppercase words behind person when dramatic), ")
                append("punchy hookCaption, and matching bgmTrackId.")
            }

            val rawJson = runWithFallback { model ->
                val sb = StringBuilder()
                model.generateContentStream(fullPrompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }

            if (rawJson.isBlank()) {
                return buildOfflineBlueprint(cleanPrompt, clipCount, isOnlineFallback = true)
            }
            parseBlueprintJson(rawJson, clipCount)
                ?: buildOfflineBlueprint(cleanPrompt, clipCount, isOnlineFallback = true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Online AI Director unavailable, falling back to Offline Smart Beat-Director", e)
            buildOfflineBlueprint(cleanPrompt, clipCount, isOnlineFallback = true)
        }
    }

    internal fun parseBlueprintJson(rawJson: String, clipCount: Int): AiDirectorBlueprint? {
        return runCatching {
            val obj = JSONObject(rawJson)
            val ratio = runCatching {
                AspectRatioOption.valueOf(obj.optString("aspectRatio", "RATIO_9_16"))
            }.getOrDefault(AspectRatioOption.RATIO_9_16)
            val lut = runCatching {
                ColorLutPreset.valueOf(obj.optString("lutPreset", "TEAL_ORANGE"))
            }.getOrDefault(ColorLutPreset.TEAL_ORANGE)
            val speedCurve = runCatching {
                SpeedCurvePreset.valueOf(obj.optString("speedCurvePreset", "MONTAGE"))
            }.getOrDefault(SpeedCurvePreset.MONTAGE)
            val transition = runCatching {
                TransitionPreset.valueOf(obj.optString("transitionPreset", "ZOOM_IN"))
            }.getOrDefault(TransitionPreset.ZOOM_IN)
            val beatMode = runCatching {
                BeatReactiveMode.valueOf(obj.optString("beatReactiveMode", "ATTITUDE_COMBO"))
            }.getOrDefault(BeatReactiveMode.ATTITUDE_COMBO)
            val accentColor = parseHexColorOrDefault(obj.optString("beatAccentColorHex", "#00E5FF"), 0xFF00E5FFL)

            val durationsArr = obj.optJSONArray("slotDurationsMs")
            val slots = buildList {
                if (durationsArr != null) {
                    for (i in 0 until durationsArr.length()) {
                        add(durationsArr.optLong(i, 2000L).coerceIn(800L, 6000L))
                    }
                }
            }
            val safeSlots = if (slots.isEmpty()) List(clipCount.coerceAtLeast(1)) { 2000L } else slots

            AiDirectorBlueprint(
                title = obj.optString("title", "AI Director Edit").trim().ifBlank { "AI Director Edit" }.take(40),
                vibeSummary = obj.optString("vibeSummary", "Beat-synced multi-layer AI edit").trim().take(120),
                engineSourceLabel = "Gemini AI Director",
                aspectRatio = ratio,
                lutPreset = lut,
                speedCurvePreset = speedCurve,
                transitionPreset = transition,
                beatReactiveMode = beatMode,
                beatSensitivity = 0.86f,
                beatFlashAmount = if (beatMode == BeatReactiveMode.NONE) 0f else 0.36f,
                beatAccentColorHex = accentColor,
                enableColorPop = obj.optBoolean("enableColorPop", false),
                enableSubjectAura = obj.optBoolean("enableSubjectAura", false),
                subjectOutlineColorHex = accentColor,
                bgDim = obj.optDouble("bgDim", 0.0).toFloat().coerceIn(0f, 0.75f),
                behindSubjectTitle = obj.optString("behindSubjectTitle", "").trim().uppercase().take(24),
                hookCaption = obj.optString("hookCaption", "").trim().take(42),
                bgmTrackId = obj.optString("bgmTrackId", "drift_phonk_808").ifBlank { "drift_phonk_808" },
                bgmVolume = 0.78f,
                slotDurationsMs = safeSlots
            )
        }.getOrNull()
    }

    /**
     * Deterministic offline Prompt-to-Timeline engine (English + Hinglish + Hindi keywords).
     * Pure JVM-testable and always produces an instant multi-layer edit when offline.
     */
    fun buildOfflineBlueprint(
        prompt: String,
        clipCount: Int,
        isOnlineFallback: Boolean = false
    ): AiDirectorBlueprint {
        val p = prompt.lowercase()
        val safeCount = clipCount.coerceAtLeast(1)
        val sourceLabel = if (isOnlineFallback) {
            "Offline Smart Beat-Director (Fallback)"
        } else {
            "Offline Smart Beat-Director"
        }

        val wantsYoutubeWide = p.contains("youtube") && !p.contains("short") ||
            p.contains("16:9") || p.contains("documentary") || p.contains("landscape")
        val targetRatio = if (wantsYoutubeWide) AspectRatioOption.RATIO_16_9 else AspectRatioOption.RATIO_9_16

        val wantsColorPop = p.contains("color pop") || p.contains("b&w bg") ||
            p.contains("black and white") || p.contains("spotlight")
        val wantsAura = p.contains("aura") || p.contains("saber") || p.contains("neon") ||
            p.contains("outline") || p.contains("glow")
        val wantsBehindText = p.contains("behind") || p.contains("piche") || p.contains("3d text") ||
            p.contains("depth")

        return when {
            p.contains("gaming") || p.contains("bgmi") || p.contains("free fire") ||
                p.contains("esports") || p.contains("montage") || p.contains("clutch") -> {
                AiDirectorBlueprint(
                    title = "Esports 140 BPM Montage",
                    vibeSummary = "Velocity montage curves, RGB glitch cuts & 140 BPM bass shockwaves",
                    engineSourceLabel = sourceLabel,
                    aspectRatio = if (wantsYoutubeWide) AspectRatioOption.RATIO_16_9 else AspectRatioOption.RATIO_9_16,
                    lutPreset = ColorLutPreset.ANIME_VIBRANT,
                    speedCurvePreset = SpeedCurvePreset.MONTAGE,
                    transitionPreset = TransitionPreset.GLITCH_CUT,
                    beatReactiveMode = BeatReactiveMode.RGB_SHOCKWAVE,
                    beatSensitivity = 0.90f,
                    beatFlashAmount = 0.42f,
                    beatAccentColorHex = 0xFF00E5FFL,
                    enableColorPop = wantsColorPop,
                    enableSubjectAura = wantsAura,
                    subjectOutlineColorHex = 0xFF00E5FFL,
                    bgDim = if (wantsColorPop) 0.25f else 0f,
                    behindSubjectTitle = if (wantsBehindText) "CLUTCH GOD" else "",
                    hookCaption = "WAIT FOR THE FINAL CLUTCH",
                    bgmTrackId = "esports_dubstep",
                    bgmVolume = 0.80f,
                    slotDurationsMs = List(safeCount) { idx -> if (idx % 2 == 0) 1400L else 1900L }
                )
            }

            p.contains("sad") || p.contains("moody") || p.contains("emotional") ||
                p.contains("broken") || p.contains("dukh") || p.contains("doc") -> {
                AiDirectorBlueprint(
                    title = "Moody Color-Pop Story",
                    vibeSummary = "Hero slow-mo curve, B&W Color-Pop spotlight & emotional piano pacing",
                    engineSourceLabel = sourceLabel,
                    aspectRatio = targetRatio,
                    lutPreset = ColorLutPreset.MOODY_DARK,
                    speedCurvePreset = SpeedCurvePreset.HERO,
                    transitionPreset = TransitionPreset.DISSOLVE,
                    beatReactiveMode = BeatReactiveMode.NEON_FLASH,
                    beatSensitivity = 0.65f,
                    beatFlashAmount = 0.20f,
                    beatAccentColorHex = 0xFF38BDF8L,
                    enableColorPop = true,
                    enableSubjectAura = wantsAura,
                    subjectOutlineColorHex = 0xFF38BDF8L,
                    bgDim = 0.35f,
                    behindSubjectTitle = if (wantsBehindText) "SILENCE" else "",
                    hookCaption = "NOBODY SAW THIS COMING...",
                    bgmTrackId = "minimal_emotional_piano",
                    bgmVolume = 0.72f,
                    slotDurationsMs = List(safeCount) { 3200L }
                )
            }

            p.contains("vlog") || p.contains("travel") || p.contains("trip") ||
                p.contains("aesthetic") || p.contains("sunset") -> {
                AiDirectorBlueprint(
                    title = "Aesthetic Golden Vlog",
                    vibeSummary = "Crisp Golden Hour look, silky ease speed ramps & upbeat travel house",
                    engineSourceLabel = sourceLabel,
                    aspectRatio = targetRatio,
                    lutPreset = ColorLutPreset.GOLDEN_HOUR,
                    speedCurvePreset = SpeedCurvePreset.EASE_IN_OUT,
                    transitionPreset = TransitionPreset.CROSS_FADE,
                    beatReactiveMode = BeatReactiveMode.ZOOM_PUNCH,
                    beatSensitivity = 0.72f,
                    beatFlashAmount = 0.18f,
                    beatAccentColorHex = 0xFFFACC15L,
                    enableColorPop = wantsColorPop,
                    enableSubjectAura = wantsAura,
                    subjectOutlineColorHex = 0xFFFACC15L,
                    bgDim = 0.0f,
                    behindSubjectTitle = if (wantsBehindText) "ESCAPED" else "",
                    hookCaption = "BEST MOMENTS OF THE TRIP",
                    bgmTrackId = "tropical_travel_house",
                    bgmVolume = 0.75f,
                    slotDurationsMs = List(safeCount) { 2600L }
                )
            }

            p.contains("desi") || p.contains("bhangra") || p.contains("punjabi") ||
                p.contains("gully") || p.contains("rap") -> {
                AiDirectorBlueprint(
                    title = "Desi Swag Beat-Drop",
                    vibeSummary = "Punchy gold Saber aura, whip-pan transitions & Desi 808 energy",
                    engineSourceLabel = sourceLabel,
                    aspectRatio = targetRatio,
                    lutPreset = ColorLutPreset.TEAL_ORANGE,
                    speedCurvePreset = SpeedCurvePreset.JUMP_CUT,
                    transitionPreset = TransitionPreset.WHIP_BLUR,
                    beatReactiveMode = BeatReactiveMode.SEISMIC_KICK,
                    beatSensitivity = 0.88f,
                    beatFlashAmount = 0.36f,
                    beatAccentColorHex = 0xFFF97316L,
                    enableColorPop = wantsColorPop,
                    enableSubjectAura = true,
                    subjectOutlineColorHex = 0xFFFACC15L,
                    bgDim = 0.18f,
                    behindSubjectTitle = "APNA TIME",
                    hookCaption = "DESI LEVEL UNLOCKED",
                    bgmTrackId = if (p.contains("bhangra")) "bhangra_dhol_energy" else "desi_gully_hiphop",
                    bgmVolume = 0.82f,
                    slotDurationsMs = List(safeCount) { 1800L }
                )
            }

            wantsColorPop -> {
                AiDirectorBlueprint(
                    title = "Color-Pop Studio Spotlight",
                    vibeSummary = "B&W background isolation, neon subject Saber aura & behind-person title",
                    engineSourceLabel = sourceLabel,
                    aspectRatio = targetRatio,
                    lutPreset = ColorLutPreset.TEAL_ORANGE,
                    speedCurvePreset = SpeedCurvePreset.HERO,
                    transitionPreset = TransitionPreset.ZOOM_IN,
                    beatReactiveMode = BeatReactiveMode.ZOOM_PUNCH,
                    beatSensitivity = 0.82f,
                    beatFlashAmount = 0.28f,
                    beatAccentColorHex = 0xFF00E5FFL,
                    enableColorPop = true,
                    enableSubjectAura = true,
                    subjectOutlineColorHex = 0xFF00E5FFL,
                    bgDim = 0.32f,
                    behindSubjectTitle = "MAIN CHARACTER",
                    hookCaption = "ALL EYES ON THE SUBJECT",
                    bgmTrackId = "luxury_fashion_trap",
                    bgmVolume = 0.78f,
                    slotDurationsMs = List(safeCount) { 2300L }
                )
            }

            else -> {
                // Default flagship: Attitude / Phonk / Sigma Beast
                AiDirectorBlueprint(
                    title = "Attitude Phonk Beast",
                    vibeSummary = "Attitude 4D beat-reactive kicks, Hero velocity ramp, Saber aura & behind-person 3D title",
                    engineSourceLabel = sourceLabel,
                    aspectRatio = targetRatio,
                    lutPreset = ColorLutPreset.TEAL_ORANGE,
                    speedCurvePreset = SpeedCurvePreset.BULLET,
                    transitionPreset = TransitionPreset.ZOOM_IN,
                    beatReactiveMode = BeatReactiveMode.ATTITUDE_COMBO,
                    beatSensitivity = 0.88f,
                    beatFlashAmount = 0.40f,
                    beatAccentColorHex = 0xFFFF0055L,
                    enableColorPop = true,
                    enableSubjectAura = true,
                    subjectOutlineColorHex = 0xFF00E5FFL,
                    bgDim = 0.28f,
                    behindSubjectTitle = if (p.contains("gym") || p.contains("beast")) "BEAST MODE" else "UNSTOPPABLE",
                    hookCaption = "SILENCE THE DOUBTERS",
                    bgmTrackId = if (p.contains("gym")) "gym_phonk_beast" else "drift_phonk_808",
                    bgmVolume = 0.82f,
                    slotDurationsMs = List(safeCount) { idx -> if (idx == 0) 1600L else 2100L }
                )
            }
        }
    }

    private fun parseHexColorOrDefault(raw: String, fallback: Long): Long {
        val cleaned = raw.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
        val parsed = cleaned.toLongOrNull(16) ?: return fallback
        return if (cleaned.length <= 6) (0xFF000000L or parsed) else parsed
    }
}
