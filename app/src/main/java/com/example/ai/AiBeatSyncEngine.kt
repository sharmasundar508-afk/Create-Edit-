package com.example.ai

import android.util.Log
import com.example.model.BeatMarker
import com.example.model.ClipSegment
import com.example.model.TransitionConfig
import com.example.model.TransitionEasing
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class BeatAnalysisSummary(
    val beats: List<BeatMarker>,
    val estimatedBpm: Int,
    val transientTimesMs: List<Long>
)

data class AiBeatSyncPlanResult(
    val syncedClips: List<ClipSegment>,
    val beatMarkers: List<BeatMarker>,
    val estimatedBpm: Int,
    val snappedCutCount: Int,
    val transitionsAssigned: Int,
    val usedOnlineAi: Boolean,
    val engineLabel: String,
    val summary: String
)

/**
 * Pure JVM-testable Beat, Transient Flux, BPM & Snap-Cut Choreography Engine.
 */
object BeatSyncMath {

    private val defaultBeatTransitions = listOf(
        TransitionPreset.ZOOM_IN,
        TransitionPreset.WHIP_BLUR,
        TransitionPreset.GLITCH_CUT,
        TransitionPreset.FADE_WHITE,
        TransitionPreset.CUBE_3D,
        TransitionPreset.SWIRL_SPIN
    )

    /**
     * Computes adaptive onset/transient flux across [peaks], detects beat/drop timestamps,
     * and estimates BPM in [65..180] via dominant inter-onset interval clustering.
     */
    fun analyzePeaksAndBeats(
        peaks: List<Float>,
        durationMs: Long,
        sensitivity: Float = 0.65f,
        audioOffsetMs: Long = 0L
    ): BeatAnalysisSummary {
        val safeDur = durationMs.coerceAtLeast(1_500L)
        if (peaks.size < 6) {
            val fallbackBpm = 120
            val stepMs = 500L
            val markers = ArrayList<BeatMarker>()
            var t = 500L
            while (t < safeDur) {
                markers.add(BeatMarker(timeMs = t, strength = if ((markers.size % 4) == 0) 0.95f else 0.72f))
                t += stepMs
            }
            return BeatAnalysisSummary(
                beats = markers,
                estimatedBpm = fallbackBpm,
                transientTimesMs = markers.filter { it.strength >= 0.85f }.map { it.timeMs }
            )
        }

        val sens = sensitivity.coerceIn(0.15f, 1f)
        val n = peaks.size
        // Spectral/amplitude positive energy flux
        val flux = FloatArray(n)
        for (i in 1 until n) {
            val diff = peaks[i] - peaks[i - 1]
            flux[i] = max(0f, diff) * 0.65f + peaks[i].coerceIn(0f, 1f) * 0.35f
        }
        flux[0] = peaks[0].coerceIn(0f, 1f) * 0.35f

        val window = max(3, n / 16)
        val thresholdGain = 1.45f - sens * 0.95f // higher sensitivity -> lower threshold multiplier
        val minSpacingMs = (420f - sens * 170f).toLong().coerceIn(220L, 480L)

        val rawBeats = ArrayList<BeatMarker>()
        val transients = ArrayList<Long>()
        var lastBeatMs = -minSpacingMs

        for (i in 1 until n - 1) {
            val wStart = (i - window).coerceAtLeast(0)
            val wEnd = (i + window).coerceAtMost(n - 1)
            var sum = 0f
            for (k in wStart..wEnd) sum += flux[k]
            val mean = sum / (wEnd - wStart + 1).toFloat()

            var varSum = 0f
            for (k in wStart..wEnd) {
                val d = flux[k] - mean
                varSum += d * d
            }
            val std = sqrt(varSum / (wEnd - wStart + 1).toFloat())
            val adaptiveThresh = (mean + thresholdGain * std).coerceAtLeast(0.18f)

            val cur = flux[i]
            if (cur >= adaptiveThresh && cur >= flux[i - 1] && cur >= flux[i + 1]) {
                val rawTimeMs = ((i.toDouble() / (n - 1).toDouble()) * safeDur).toLong() + audioOffsetMs
                if (rawTimeMs in 150L..safeDur && (rawTimeMs - lastBeatMs) >= minSpacingMs) {
                    val strength = (peaks[i] * 0.55f + (cur / max(0.01f, adaptiveThresh)) * 0.25f)
                        .coerceIn(0.45f, 1.0f)
                    rawBeats.add(BeatMarker(timeMs = rawTimeMs, strength = strength))
                    if (strength >= 0.78f) transients.add(rawTimeMs)
                    lastBeatMs = rawTimeMs
                }
            }
        }

        // If adaptive thresholding produced too few hits on compressed tracks, relax and pick top regular peaks
        if (rawBeats.size < 3) {
            val fallbackInterval = 500L
            var t = 450L
            while (t < safeDur) {
                rawBeats.add(BeatMarker(timeMs = t, strength = if ((rawBeats.size % 4) == 0) 0.9f else 0.68f))
                t += fallbackInterval
            }
        }
        val sortedBeats = rawBeats.sortedBy { it.timeMs }
        val bpm = estimateBpmFromBeatTimes(sortedBeats.map { it.timeMs })
        return BeatAnalysisSummary(
            beats = sortedBeats,
            estimatedBpm = bpm,
            transientTimesMs = transients.ifEmpty {
                sortedBeats.filterIndexed { idx, b -> b.strength >= 0.75f || idx % 4 == 0 }.map { it.timeMs }
            }
        )
    }

    fun estimateBpmFromBeatTimes(timesMs: List<Long>): Int {
        if (timesMs.size < 2) return 120
        val intervals = ArrayList<Long>(timesMs.size - 1)
        for (i in 1 until timesMs.size) {
            val dt = timesMs[i] - timesMs[i - 1]
            if (dt in 200L..1600L) intervals.add(dt)
        }
        if (intervals.isEmpty()) return 120
        val sorted = intervals.sorted()
        val medianMs = sorted[sorted.size / 2].toFloat().coerceAtLeast(250f)
        var bpm = (60_000f / medianMs)
        while (bpm < 68f) bpm *= 2f
        while (bpm > 176f) bpm *= 0.5f
        return bpm.roundToInt().coerceIn(65, 180)
    }

    fun resolveTransitionPreset(name: String?, fallbackIndex: Int): TransitionPreset {
        val clean = name.orEmpty().trim().uppercase()
        return when (clean) {
            "ZOOM_IN", "ZOOM" -> TransitionPreset.ZOOM_IN
            "GLITCH_CUT", "GLITCH" -> TransitionPreset.GLITCH_CUT
            "WHIP_BLUR", "WHIP" -> TransitionPreset.WHIP_BLUR
            "FADE_WHITE", "FLASH", "FLASH_WHITE" -> TransitionPreset.FADE_WHITE
            "CUBE_3D", "CUBE" -> TransitionPreset.CUBE_3D
            "SWIRL_SPIN", "SPIN" -> TransitionPreset.SWIRL_SPIN
            "DISSOLVE" -> TransitionPreset.DISSOLVE
            else -> defaultBeatTransitions[fallbackIndex % defaultBeatTransitions.size]
        }
    }

    /**
     * Snaps each timeline clip's out-cut boundary cleanly to detected music beats/transients
     * (guided by optional AI-selected beat step indices and transition presets).
     */
    fun snapClipsToBeats(
        clips: List<ClipSegment>,
        beatMarkers: List<BeatMarker>,
        estimatedBpm: Int,
        preferredBeatTimesMs: List<Long> = emptyList(),
        preferredTransitions: List<String> = emptyList(),
        autoAssignTransitions: Boolean = true
    ): Pair<List<ClipSegment>, Int> {
        if (clips.isEmpty()) return emptyList<ClipSegment>() to 0
        val beatTimes = beatMarkers.map { it.timeMs }.filter { it > 250L }.sorted()
        val beatPeriodMs = (60_000L / estimatedBpm.coerceIn(60, 180)).coerceIn(330L, 1_000L)
        val defaultSpanMs = (beatPeriodMs * 2L).coerceIn(750L, 2_800L)

        var cursorTimelineMs = 0L
        var snappedCuts = 0
        val out = ArrayList<ClipSegment>(clips.size)

        for (idx in clips.indices) {
            val clip = clips[idx]
            val speed = if (clip.isImage) 1f else clip.speed.coerceIn(0.25f, 4f)
            val currentClipDurMs = clip.editedDurationMs.coerceAtLeast(450L)

            val aiTargetCutMs = preferredBeatTimesMs.getOrNull(idx)?.takeIf { it > cursorTimelineMs + 400L }
            val nominalEndMs = aiTargetCutMs ?: (cursorTimelineMs + minOf(currentClipDurMs, defaultSpanMs).coerceAtLeast(500L))

            val minEndTimeline = cursorTimelineMs + 420L
            val maxSourcePossibleDur = if (clip.isImage) {
                6_000L
            } else {
                ((clip.sourceDurationMs - clip.trimStartMs) / speed).toLong().coerceAtLeast(450L)
            }
            val maxEndTimeline = cursorTimelineMs + maxSourcePossibleDur

            val candidateBeats = beatTimes.filter { it in minEndTimeline..maxEndTimeline }
            val snappedEndTimeline = if (candidateBeats.isNotEmpty() && idx < clips.lastIndex) {
                val nearest = candidateBeats.minByOrNull { abs(it - nominalEndMs) } ?: nominalEndMs
                snappedCuts++
                nearest
            } else {
                nominalEndMs.coerceIn(minEndTimeline, maxEndTimeline)
            }

            val desiredEditedDurMs = (snappedEndTimeline - cursorTimelineMs).coerceAtLeast(420L)
            val transition = if (autoAssignTransitions && idx < clips.lastIndex) {
                val preset = resolveTransitionPreset(preferredTransitions.getOrNull(idx), idx)
                val trDur = (beatPeriodMs * 0.55f).toLong().coerceIn(220L, (desiredEditedDurMs / 2L).coerceAtLeast(220L))
                TransitionConfig(
                    preset = preset,
                    durationMs = trDur,
                    easing = TransitionEasing.PUNCH,
                    intensity = 1.0f
                )
            } else {
                clip.transitionOut
            }

            val updatedClip = if (clip.isImage) {
                clip.copy(
                    sourceDurationMs = desiredEditedDurMs,
                    trimStartMs = 0L,
                    trimEndMs = desiredEditedDurMs,
                    transitionOut = transition
                )
            } else {
                val desiredSourceSpan = (desiredEditedDurMs * speed).toLong().coerceAtLeast(420L)
                val newTrimEnd = (clip.trimStartMs + desiredSourceSpan).coerceIn(
                    (clip.trimStartMs + 400L).coerceAtMost(clip.sourceDurationMs),
                    clip.sourceDurationMs
                )
                clip.copy(trimEndMs = newTrimEnd, transitionOut = transition)
            }
            out.add(updatedClip)
            cursorTimelineMs += updatedClip.editedDurationMs
        }
        return out to snappedCuts
    }
}

/**
 * AI-Powered Auto-Beat Sync Engine:
 * 1) Extracts musical transients, onset flux, and BPM from imported background music (or clip audio).
 * 2) When online, calls Firebase AI Logic (`Firebase.ai` on gemini-4-hydrogen -> gemini-3.5-flash-lite)
 *    to choreograph optimal cut beat indices and high-impact transitions matched to musical energy.
 * 3) When offline, cleanly falls back to deterministic BeatSyncMath transient snapping and labels the engine used.
 */
object AiBeatSyncEngine {

    private const val TAG = "AiBeatSyncEngine"
    private const val PRIMARY_TIMEOUT_MS = 18_000L
    private const val FALLBACK_TIMEOUT_MS = 22_000L

    private val beatSyncSchema = Schema.obj(
        properties = mapOf(
            "energyStyle" to Schema.string("Short rhythm profile e.g. High-Energy Phonk Drop or Cinema Pulse"),
            "cutBeatTimesMs" to Schema.array(
                Schema.integer("Target beat timestamp in ms from timeline start for each clip cut"),
                "Ordered list of beat timestamps in ms"
            ),
            "transitions" to Schema.array(
                Schema.enumeration(listOf("ZOOM_IN", "GLITCH_CUT", "WHIP_BLUR", "FADE_WHITE", "CUBE_3D", "SWIRL_SPIN")),
                "Transition preset for each cut"
            ),
            "rationale" to Schema.string("1 concise sentence explaining the beat cut pacing")
        )
    )

    private fun makeConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = beatSyncSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = makeConfig(ThinkingLevel.LOW))
    }
    private val fallbackModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = makeConfig(ThinkingLevel.MINIMAL))
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("400" in msg || "401" in msg || "403" in msg || "app check" in msg) return false
            return true
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Beat-Sync model timed out; trying flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary Beat-Sync hit transient error; trying flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun planAndSyncClips(
        clips: List<ClipSegment>,
        waveformPeaks: List<Float>,
        audioDurationMs: Long,
        audioTitle: String?,
        existingBeats: List<BeatMarker>,
        sensitivity: Float = 0.65f,
        autoAssignTransitions: Boolean = true,
        useAiChoreography: Boolean = true
    ): AiBeatSyncPlanResult {
        val analysis = if (waveformPeaks.size >= 8) {
            BeatSyncMath.analyzePeaksAndBeats(
                peaks = waveformPeaks,
                durationMs = audioDurationMs,
                sensitivity = sensitivity
            )
        } else if (existingBeats.isNotEmpty()) {
            BeatAnalysisSummary(
                beats = existingBeats.sortedBy { it.timeMs },
                estimatedBpm = BeatSyncMath.estimateBpmFromBeatTimes(existingBeats.map { it.timeMs }),
                transientTimesMs = existingBeats.filter { it.strength >= 0.78f }.map { it.timeMs }
            )
        } else {
            BeatSyncMath.analyzePeaksAndBeats(emptyList(), audioDurationMs, sensitivity)
        }

        var aiCutTimes: List<Long> = emptyList()
        var aiTransitions: List<String> = emptyList()
        var usedOnline = false
        var aiSummary: String? = null

        if (useAiChoreography && clips.size >= 2 && analysis.beats.size >= 2) {
            val aiPlan = runCatching {
                val clipSummary = clips.mapIndexed { idx, c ->
                    "#$idx:${c.displayName}(dur=${c.editedDurationMs}ms)"
                }.joinToString(", ")
                val topBeats = analysis.beats.take(48).joinToString(",") {
                    "${it.timeMs}ms(${(it.strength * 100).roundToInt()}%)"
                }
                val prompt = buildString {
                    append("You are a pro rhythm video editor. Choreograph clip cut timestamps and transitions for track '")
                    append(audioTitle ?: "Background Music")
                    append("' at ${analysis.estimatedBpm} BPM. ")
                    append("Clips: [$clipSummary]. ")
                    append("Detected beat & transient peak timestamps: [$topBeats]. ")
                    append("Pick strictly increasing beat timestamps in ms for ${clips.size - 1} cut points matching strong drops, and punchy transitions.")
                }
                val raw = runWithFallback { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk -> sb.append(chunk.text.orEmpty()) }
                    sb.toString()
                }
                if (raw.isNotBlank()) JSONObject(raw) else null
            }.getOrNull()

            if (aiPlan != null) {
                val cutArr = aiPlan.optJSONArray("cutBeatTimesMs")
                val parsedCuts = mutableListOf<Long>()
                if (cutArr != null) {
                    for (i in 0 until cutArr.length()) {
                        val ms = cutArr.optLong(i, -1L)
                        if (ms > 0L) parsedCuts.add(ms)
                    }
                }
                val trArr = aiPlan.optJSONArray("transitions")
                val parsedTr = mutableListOf<String>()
                if (trArr != null) {
                    for (i in 0 until trArr.length()) {
                        parsedTr.add(trArr.optString(i, "ZOOM_IN"))
                    }
                }
                if (parsedCuts.isNotEmpty() || parsedTr.isNotEmpty()) {
                    aiCutTimes = parsedCuts.sorted()
                    aiTransitions = parsedTr
                    usedOnline = true
                    aiSummary = aiPlan.optString("rationale", "").takeIf { it.isNotBlank() }
                }
            }
        }

        val (syncedClips, snappedCount) = BeatSyncMath.snapClipsToBeats(
            clips = clips,
            beatMarkers = analysis.beats,
            estimatedBpm = analysis.estimatedBpm,
            preferredBeatTimesMs = aiCutTimes,
            preferredTransitions = aiTransitions,
            autoAssignTransitions = autoAssignTransitions
        )
        val engineLabel = if (usedOnline) "Gemini AI Beat-Sync" else "Offline DSP Beat-Sync"
        val summaryText = aiSummary
            ?: "$engineLabel snapped $snappedCount cuts at ${analysis.estimatedBpm} BPM across ${analysis.beats.size} beats & transient peaks."

        return AiBeatSyncPlanResult(
            syncedClips = syncedClips,
            beatMarkers = analysis.beats,
            estimatedBpm = analysis.estimatedBpm,
            snappedCutCount = snappedCount,
            transitionsAssigned = if (autoAssignTransitions) (syncedClips.size - 1).coerceAtLeast(0) else 0,
            usedOnlineAi = usedOnline,
            engineLabel = engineLabel,
            summary = summaryText
        )
    }
}
