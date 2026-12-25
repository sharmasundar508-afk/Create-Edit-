package com.example.media

import com.example.model.ClipSegment
import com.example.model.StudioProject
import com.example.model.TransitionConfig
import com.example.model.TransitionPreset
import com.example.model.VolumeKeyframe
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

/**
 * Pure JVM-testable audio volume envelope math, smoothstep interpolation,
 * preset builders (fade-in, fade-out, music ducking), and compact serialization.
 */
object AudioVolumeEnvelope {

    const val MIN_VOLUME = 0.0f
    const val MAX_VOLUME = 1.5f
    const val DEFAULT_SNAP_TOLERANCE_MS = 180L

    /**
     * Evaluates the smooth interpolated audio gain multiplier at [timeMs].
     * Uses cubic smoothstep between adjacent keyframes so fades and ducking sound organic.
     */
    fun evaluateGain(
        keyframes: List<VolumeKeyframe>,
        timeMs: Long,
        fallbackVolume: Float
    ): Float {
        if (keyframes.isEmpty()) return fallbackVolume.coerceIn(MIN_VOLUME, MAX_VOLUME)
        val sorted = if (isSorted(keyframes)) keyframes else keyframes.sortedBy { it.timeMs }
        if (sorted.size == 1 || timeMs <= sorted.first().timeMs) {
            return sorted.first().volume.coerceIn(MIN_VOLUME, MAX_VOLUME)
        }
        if (timeMs >= sorted.last().timeMs) {
            return sorted.last().volume.coerceIn(MIN_VOLUME, MAX_VOLUME)
        }

        // Binary search for bracketing keyframes
        var low = 0
        var high = sorted.lastIndex
        while (low + 1 < high) {
            val mid = (low + high) ushr 1
            if (sorted[mid].timeMs <= timeMs) {
                low = mid
            } else {
                high = mid
            }
        }

        val k0 = sorted[low]
        val k1 = sorted[high]
        val span = (k1.timeMs - k0.timeMs).coerceAtLeast(1L)
        val linearT = ((timeMs - k0.timeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        val smoothT = linearT * linearT * (3f - 2f * linearT)
        val interpolated = k0.volume + (k1.volume - k0.volume) * smoothT
        return interpolated.coerceIn(MIN_VOLUME, MAX_VOLUME)
    }

    /**
     * Adds a new keyframe at [timeMs], or updates an existing keyframe within [snapToleranceMs].
     */
    fun upsertKeyframe(
        keyframes: List<VolumeKeyframe>,
        timeMs: Long,
        volume: Float,
        maxDurationMs: Long,
        snapToleranceMs: Long = DEFAULT_SNAP_TOLERANCE_MS
    ): List<VolumeKeyframe> {
        val clampedTime = timeMs.coerceIn(0L, maxDurationMs.coerceAtLeast(0L))
        val clampedVol = volume.coerceIn(MIN_VOLUME, MAX_VOLUME)
        val existingIdx = findNearestIndex(keyframes, clampedTime, snapToleranceMs)
        val mutable = keyframes.toMutableList()
        if (existingIdx >= 0) {
            val existing = mutable[existingIdx]
            mutable[existingIdx] = existing.copy(volume = clampedVol)
        } else {
            mutable.add(
                VolumeKeyframe(
                    id = UUID.randomUUID().toString(),
                    timeMs = clampedTime,
                    volume = clampedVol
                )
            )
        }
        return mutable.sortedBy { it.timeMs }
    }

    fun removeKeyframeAt(
        keyframes: List<VolumeKeyframe>,
        timeMs: Long,
        snapToleranceMs: Long = 220L
    ): List<VolumeKeyframe> {
        val idx = findNearestIndex(keyframes, timeMs, snapToleranceMs)
        if (idx < 0) return keyframes
        return keyframes.toMutableList().apply { removeAt(idx) }
    }

    fun findNearestKeyframe(
        keyframes: List<VolumeKeyframe>,
        timeMs: Long,
        toleranceMs: Long = 220L
    ): VolumeKeyframe? {
        val idx = findNearestIndex(keyframes, timeMs, toleranceMs)
        return if (idx >= 0) keyframes[idx] else null
    }

    fun findPreviousKeyframeTime(keyframes: List<VolumeKeyframe>, currentTimeMs: Long): Long? =
        keyframes.filter { it.timeMs < currentTimeMs - 40L }.maxByOrNull { it.timeMs }?.timeMs

    fun findNextKeyframeTime(keyframes: List<VolumeKeyframe>, currentTimeMs: Long): Long? =
        keyframes.filter { it.timeMs > currentTimeMs + 40L }.minByOrNull { it.timeMs }?.timeMs

    fun buildFadeInPreset(
        durationMs: Long,
        targetVolume: Float,
        fadeDurationMs: Long = 1_500L
    ): List<VolumeKeyframe> {
        val safeDur = durationMs.coerceAtLeast(400L)
        val target = targetVolume.coerceIn(0.1f, MAX_VOLUME)
        val fadeEnd = fadeDurationMs.coerceIn(250L, (safeDur * 0.45).toLong().coerceAtLeast(250L))
        return listOf(
            VolumeKeyframe(timeMs = 0L, volume = 0f),
            VolumeKeyframe(timeMs = fadeEnd, volume = target)
        )
    }

    fun buildFadeOutPreset(
        durationMs: Long,
        targetVolume: Float,
        fadeDurationMs: Long = 1_500L
    ): List<VolumeKeyframe> {
        val safeDur = durationMs.coerceAtLeast(400L)
        val target = targetVolume.coerceIn(0.1f, MAX_VOLUME)
        val fadeLen = fadeDurationMs.coerceIn(250L, (safeDur * 0.45).toLong().coerceAtLeast(250L))
        val fadeStart = (safeDur - fadeLen).coerceAtLeast(0L)
        return listOf(
            VolumeKeyframe(timeMs = fadeStart, volume = target),
            VolumeKeyframe(timeMs = safeDur, volume = 0f)
        )
    }

    fun buildFadeInOutPreset(
        durationMs: Long,
        targetVolume: Float,
        fadeDurationMs: Long = 1_200L
    ): List<VolumeKeyframe> {
        val safeDur = durationMs.coerceAtLeast(600L)
        val target = targetVolume.coerceIn(0.1f, MAX_VOLUME)
        val fadeLen = fadeDurationMs.coerceIn(200L, (safeDur * 0.35).toLong().coerceAtLeast(200L))
        val fadeOutStart = (safeDur - fadeLen).coerceAtLeast(fadeLen + 100L)
        return listOf(
            VolumeKeyframe(timeMs = 0L, volume = 0f),
            VolumeKeyframe(timeMs = fadeLen, volume = target),
            VolumeKeyframe(timeMs = fadeOutStart, volume = target),
            VolumeKeyframe(timeMs = safeDur, volume = 0f)
        )
    }

    /**
     * Inserts a smooth 4-point background music ducking dip spanning [duckStartMs .. duckEndMs],
     * preserving existing keyframes outside the ducking ramp window.
     */
    fun buildDuckingPreset(
        existing: List<VolumeKeyframe>,
        duckStartMs: Long,
        duckEndMs: Long,
        normalVolume: Float,
        duckVolume: Float = 0.22f,
        rampMs: Long = 450L,
        totalDurationMs: Long
    ): List<VolumeKeyframe> {
        val safeTotal = totalDurationMs.coerceAtLeast(600L)
        val normal = normalVolume.coerceIn(0.2f, MAX_VOLUME)
        val ducked = duckVolume.coerceIn(0.05f, normal * 0.7f)

        val safeStart = duckStartMs.coerceIn(0L, (safeTotal - 300L).coerceAtLeast(0L))
        val safeEnd = duckEndMs.coerceIn(safeStart + 300L, safeTotal)
        val safeRamp = rampMs.coerceIn(150L, 800L)

        val rampInStart = (safeStart - safeRamp).coerceAtLeast(0L)
        val rampOutEnd = (safeEnd + safeRamp).coerceAtMost(safeTotal)

        val kept = existing.filter { it.timeMs < rampInStart - 60L || it.timeMs > rampOutEnd + 60L }
        val dipPoints = mutableListOf<VolumeKeyframe>()
        if (rampInStart < safeStart) {
            dipPoints.add(VolumeKeyframe(timeMs = rampInStart, volume = normal))
        }
        dipPoints.add(VolumeKeyframe(timeMs = safeStart, volume = ducked))
        dipPoints.add(VolumeKeyframe(timeMs = safeEnd, volume = ducked))
        if (rampOutEnd > safeEnd) {
            dipPoints.add(VolumeKeyframe(timeMs = rampOutEnd, volume = normal))
        }

        return (kept + dipPoints).sortedBy { it.timeMs }
    }

    /**
     * Automatically builds a smooth multi-region BGM ducking envelope across all voiceover /
     * speech ranges (merging nearby/overlapping segments so the BGM doesn't pump awkwardly).
     */
    fun buildAutoDuckKeyframes(
        voiceRanges: List<LongRange>,
        totalDurationMs: Long,
        normalVolume: Float,
        duckVolume: Float = 0.22f,
        rampMs: Long = 350L
    ): List<VolumeKeyframe> {
        val safeTotal = totalDurationMs.coerceAtLeast(600L)
        val normal = normalVolume.coerceIn(0.2f, MAX_VOLUME)
        val ducked = duckVolume.coerceIn(0.05f, normal * 0.72f)
        val safeRamp = rampMs.coerceIn(120L, 600L)

        val valid = voiceRanges
            .map { it.first.coerceIn(0L, safeTotal)..it.last.coerceIn(0L, safeTotal) }
            .filter { it.last - it.first >= 120L }
            .sortedBy { it.first }
        if (valid.isEmpty()) return emptyList()

        // Merge overlapping or closely-spaced speech regions (< 2 * rampMs apart)
        val merged = mutableListOf<LongRange>()
        for (range in valid) {
            val prev = merged.lastOrNull()
            if (prev != null && range.first <= prev.last + safeRamp * 2L) {
                merged[merged.lastIndex] = prev.first..maxOf(prev.last, range.last)
            } else {
                merged.add(range)
            }
        }

        val points = mutableListOf<VolumeKeyframe>()
        for (seg in merged) {
            val rampStart = (seg.first - safeRamp).coerceAtLeast(0L)
            val rampEnd = (seg.last + safeRamp).coerceAtMost(safeTotal)
            if (points.isEmpty() && rampStart > 0L) {
                points.add(VolumeKeyframe(timeMs = 0L, volume = normal))
            }
            if (rampStart < seg.first) {
                points.add(VolumeKeyframe(timeMs = rampStart, volume = normal))
            }
            points.add(VolumeKeyframe(timeMs = seg.first, volume = ducked))
            points.add(VolumeKeyframe(timeMs = seg.last, volume = ducked))
            if (rampEnd > seg.last) {
                points.add(VolumeKeyframe(timeMs = rampEnd, volume = normal))
            }
        }
        return points.sortedBy { it.timeMs }
    }

    /**
     * Synthesizes effective keyframes for a clip combining explicit keyframes, legacy fade toggles,
     * or automatic smooth audio cross-fades across Fade/Cross-Fade/Dissolve transitions.
     */
    fun resolveEffectiveClipKeyframes(
        clip: ClipSegment,
        incomingTransition: TransitionConfig? = null,
        outgoingTransition: TransitionConfig? = null
    ): List<VolumeKeyframe> {
        if (clip.volumeKeyframes.isNotEmpty()) return clip.volumeKeyframes
        val dur = clip.editedDurationMs.coerceAtLeast(400L)
        val target = clip.volume.coerceIn(MIN_VOLUME, MAX_VOLUME)
        val legacyFadeInMs = if (clip.fadeInEnabled) 1_000L else 0L
        val legacyFadeOutMs = if (clip.fadeOutEnabled) 1_000L else 0L

        val inTransMs = incomingTransition
            ?.takeIf { it.isActive && isAudioCrossFadePreset(it.preset) }
            ?.let { it.durationMs / 2L } ?: 0L
        val outTransMs = outgoingTransition
            ?.takeIf { it.isActive && isAudioCrossFadePreset(it.preset) }
            ?.let { it.durationMs / 2L } ?: 0L

        val lCutOffsetMs = clip.proUltraEffects.audioEqTenBand.lCutOffsetMs
        // Positive L-Cut: delay audio fade-in after visual cut while holding full tail;
        // Negative J-Cut: bring audio up immediately and soften/dip tail early before next visual cut.
        val lCutFadeInMs = if (lCutOffsetMs > 0L) lCutOffsetMs.coerceIn(150L, dur / 2L) else 0L
        val jCutFadeOutMs = if (lCutOffsetMs < 0L) (-lCutOffsetMs).coerceIn(150L, dur / 2L) else 0L

        val maxFade = (dur * 0.48).toLong().coerceAtLeast(100L)
        val fadeInMs = maxOf(legacyFadeInMs, inTransMs, lCutFadeInMs).coerceAtMost(maxFade)
        val fadeOutMs = maxOf(legacyFadeOutMs, outTransMs, jCutFadeOutMs).coerceAtMost(maxFade)

        if (fadeInMs <= 0L && fadeOutMs <= 0L) return emptyList()

        val points = mutableListOf<VolumeKeyframe>()
        if (fadeInMs > 0L) {
            points.add(VolumeKeyframe(timeMs = 0L, volume = 0f))
            points.add(VolumeKeyframe(timeMs = fadeInMs, volume = target))
        }
        if (fadeOutMs > 0L) {
            val outStart = (dur - fadeOutMs).coerceAtLeast(fadeInMs + 10L)
            if (points.isEmpty() || points.last().timeMs < outStart) {
                points.add(VolumeKeyframe(timeMs = outStart, volume = target))
            }
            points.add(VolumeKeyframe(timeMs = dur, volume = 0f))
        }
        return points.sortedBy { it.timeMs }
    }

    /**
     * Synthesizes effective keyframes for a layered [AdditionalAudioTrack], combining explicit
     * user volume keyframes with fade-in and fade-out ramps so timeline display and audio export match.
     */
    fun resolveEffectiveExtraTrackKeyframes(
        track: com.example.model.AdditionalAudioTrack,
        overrideDurationMs: Long? = null
    ): List<VolumeKeyframe> {
        val dur = (overrideDurationMs ?: track.durationMs).coerceAtLeast(250L)
        val gain = if (track.isMuted) 0f else track.volume.coerceIn(MIN_VOLUME, MAX_VOLUME)
        if (track.volumeKeyframes.isEmpty()) {
            if (track.fadeInMs <= 0L && track.fadeOutMs <= 0L) return emptyList()
            return applyFadeDurations(
                existing = emptyList(),
                durationMs = dur,
                baseVolume = gain,
                fadeInMs = track.fadeInMs,
                fadeOutMs = track.fadeOutMs
            )
        }
        if (track.fadeInMs <= 0L && track.fadeOutMs <= 0L) return track.volumeKeyframes
        return applyFadeDurations(
            existing = track.volumeKeyframes,
            durationMs = dur,
            baseVolume = gain,
            fadeInMs = track.fadeInMs,
            fadeOutMs = track.fadeOutMs
        )
    }

    /**
     * Updates leading fade-in [fadeInMs] and trailing fade-out [fadeOutMs] ramps while preserving
     * interior volume keyframes on BGM, clip audio, or layered audio stems.
     */
    fun applyFadeDurations(
        existing: List<VolumeKeyframe>,
        durationMs: Long,
        baseVolume: Float,
        fadeInMs: Long,
        fadeOutMs: Long
    ): List<VolumeKeyframe> {
        val safeDur = durationMs.coerceAtLeast(300L)
        val maxSingleFade = (safeDur * 0.48).toLong().coerceAtLeast(100L)
        val safeIn = fadeInMs.coerceIn(0L, maxSingleFade)
        val safeOut = fadeOutMs.coerceIn(0L, maxSingleFade)
        val targetVol = baseVolume.coerceIn(MIN_VOLUME, MAX_VOLUME)

        val sorted = existing.sortedBy { it.timeMs }
        val interiorMin = if (safeIn > 0L) safeIn + 40L else 0L
        val interiorMax = if (safeOut > 0L) (safeDur - safeOut - 40L).coerceAtLeast(interiorMin) else safeDur
        val kept = sorted.filter { kf ->
            val afterLeading = if (safeIn > 0L) kf.timeMs >= interiorMin else true
            val beforeTrailing = if (safeOut > 0L) kf.timeMs <= interiorMax else true
            afterLeading && beforeTrailing
        }.toMutableList()

        if (safeIn > 0L) {
            val anchorVol = if (kept.isNotEmpty()) {
                evaluateGain(sorted, safeIn, targetVol)
            } else targetVol
            kept.add(VolumeKeyframe(timeMs = 0L, volume = 0f))
            kept.add(VolumeKeyframe(timeMs = safeIn, volume = anchorVol))
        }
        if (safeOut > 0L) {
            val fadeOutStart = (safeDur - safeOut).coerceAtLeast(if (safeIn > 0L) safeIn + 10L else 0L)
            val anchorVol = if (kept.isNotEmpty()) {
                evaluateGain(sorted, fadeOutStart, targetVol)
            } else targetVol
            kept.add(VolumeKeyframe(timeMs = fadeOutStart, volume = anchorVol))
            kept.add(VolumeKeyframe(timeMs = safeDur, volume = 0f))
        }
        return kept.sortedBy { it.timeMs }
    }

    /**
     * Infers active leading fade-in and trailing fade-out durations (ms) from a track's keyframe curve
     * for synchronized slider feedback.
     */
    fun detectFadeDurationsMs(
        keyframes: List<VolumeKeyframe>,
        durationMs: Long
    ): Pair<Long, Long> {
        if (keyframes.size < 2) return 0L to 0L
        val safeDur = durationMs.coerceAtLeast(300L)
        val sorted = keyframes.sortedBy { it.timeMs }
        val first = sorted.first()
        val second = sorted[1]
        val fadeInMs = if (first.timeMs <= 60L && first.volume <= 0.06f && second.volume > first.volume + 0.08f) {
            second.timeMs.coerceIn(0L, safeDur)
        } else 0L

        val last = sorted.last()
        val prev = sorted[sorted.lastIndex - 1]
        val fadeOutMs = if (last.timeMs >= safeDur - 80L && last.volume <= 0.06f && prev.volume > last.volume + 0.08f) {
            (last.timeMs - prev.timeMs).coerceIn(0L, safeDur)
        } else 0L

        return fadeInMs to fadeOutMs
    }

    private fun isAudioCrossFadePreset(preset: TransitionPreset): Boolean =
        preset == TransitionPreset.CROSS_FADE ||
            preset == TransitionPreset.DISSOLVE ||
            preset == TransitionPreset.FADE_BLACK

    /**
     * Partitions clip-local volume keyframes across a split point [splitOffsetEditedMs]
     * so both halves retain accurate volume automation.
     */
    fun splitClipKeyframes(
        keyframes: List<VolumeKeyframe>,
        splitOffsetEditedMs: Long,
        fallbackVolume: Float
    ): Pair<List<VolumeKeyframe>, List<VolumeKeyframe>> {
        if (keyframes.isEmpty()) return emptyList<VolumeKeyframe>() to emptyList()
        val boundaryGain = evaluateGain(keyframes, splitOffsetEditedMs, fallbackVolume)
        val first = keyframes.filter { it.timeMs < splitOffsetEditedMs }.toMutableList()
        val second = keyframes
            .filter { it.timeMs > splitOffsetEditedMs }
            .map { it.copy(id = UUID.randomUUID().toString(), timeMs = (it.timeMs - splitOffsetEditedMs).coerceAtLeast(0L)) }
            .toMutableList()

        if (first.isNotEmpty()) {
            first.add(VolumeKeyframe(timeMs = splitOffsetEditedMs, volume = boundaryGain))
        }
        if (second.isNotEmpty()) {
            second.add(0, VolumeKeyframe(timeMs = 0L, volume = boundaryGain))
        }
        return first.sortedBy { it.timeMs } to second.sortedBy { it.timeMs }
    }

    fun clipTimelineRangeMs(project: StudioProject, clipId: String): LongRange? {
        var cursor = 0L
        for (clip in project.clips) {
            val end = cursor + clip.editedDurationMs
            if (clip.id == clipId) return cursor..end
            cursor = end
        }
        return null
    }

    fun serialize(keyframes: List<VolumeKeyframe>): String {
        if (keyframes.isEmpty()) return ""
        return keyframes.sortedBy { it.timeMs }.joinToString(separator = ";") { kf ->
            val safeId = kf.id.replace("|", "").replace(";", "")
            val volStr = String.format(Locale.US, "%.4f", kf.volume.coerceIn(MIN_VOLUME, MAX_VOLUME))
            "$safeId|${kf.timeMs.coerceAtLeast(0L)}|$volStr"
        }
    }

    fun deserialize(raw: String): List<VolumeKeyframe> {
        if (raw.isBlank()) return emptyList()
        return raw.split(';')
            .mapNotNull { entry ->
                val parts = entry.split('|')
                if (parts.size < 3) return@mapNotNull null
                val id = parts[0].ifBlank { UUID.randomUUID().toString() }
                val timeMs = parts[1].toLongOrNull()?.coerceAtLeast(0L) ?: return@mapNotNull null
                val vol = parts[2].toFloatOrNull()?.coerceIn(MIN_VOLUME, MAX_VOLUME) ?: return@mapNotNull null
                VolumeKeyframe(id = id, timeMs = timeMs, volume = vol)
            }
            .sortedBy { it.timeMs }
    }

    private fun findNearestIndex(
        keyframes: List<VolumeKeyframe>,
        timeMs: Long,
        toleranceMs: Long
    ): Int {
        var bestIdx = -1
        var bestDist = Long.MAX_VALUE
        keyframes.forEachIndexed { index, kf ->
            val dist = abs(kf.timeMs - timeMs)
            if (dist <= toleranceMs && dist < bestDist) {
                bestDist = dist
                bestIdx = index
            }
        }
        return bestIdx
    }

    private fun isSorted(keyframes: List<VolumeKeyframe>): Boolean {
        for (i in 1 until keyframes.size) {
            if (keyframes[i].timeMs < keyframes[i - 1].timeMs) return false
        }
        return true
    }
}
