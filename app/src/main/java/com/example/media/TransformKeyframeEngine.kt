package com.example.media

import com.example.model.TransformKeyframe
import java.util.Locale
import kotlin.math.abs

data class EvaluatedTransform(
    val scale: Float = 1.0f,
    val positionX: Float = 0.0f,
    val positionY: Float = 0.0f,
    val opacity: Float = 1.0f,
    val rotationDegrees: Float = 0.0f
)

/**
 * Pure JVM-testable keyframe animation engine for clip scale, position (X/Y), opacity, and rotation.
 * Uses configurable easing curves between adjacent keyframes, supports snapping edits, split
 * partitioning, presets, and compact Room persistence serialization.
 */
object TransformKeyframeEngine {

    const val MIN_SCALE = 0.25f
    const val MAX_SCALE = 2.50f
    const val MIN_POS = -1.0f
    const val MAX_POS = 1.0f
    const val MIN_OPACITY = 0.0f
    const val MAX_OPACITY = 1.0f
    const val MIN_ROTATION = -180.0f
    const val MAX_ROTATION = 180.0f
    const val SNAP_THRESHOLD_MS = 180L

    fun evaluateTransform(
        keyframes: List<TransformKeyframe>,
        timeMs: Long,
        fallback: EvaluatedTransform = EvaluatedTransform(),
        easing: com.example.model.KeyframeEasingGraph = com.example.model.KeyframeEasingGraph.EASE_IN_OUT,
        customGraph: com.example.model.CustomBezierGraph? = null
    ): EvaluatedTransform {
        if (keyframes.isEmpty()) return fallback
        val sorted = keyframes.sortedBy { it.timeMs }
        val first = sorted.first()
        if (timeMs <= first.timeMs) {
            return first.toEvaluated()
        }
        val last = sorted.last()
        if (timeMs >= last.timeMs) {
            return last.toEvaluated()
        }

        for (i in 0 until sorted.lastIndex) {
            val a = sorted[i]
            val b = sorted[i + 1]
            if (timeMs in a.timeMs..b.timeMs) {
                val span = (b.timeMs - a.timeMs).coerceAtLeast(1L)
                val linear = ((timeMs - a.timeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                val t = customGraph?.evaluate(linear) ?: easing.apply(linear)
                return EvaluatedTransform(
                    scale = lerp(a.scale, b.scale, t).coerceIn(MIN_SCALE, MAX_SCALE),
                    positionX = lerp(a.positionX, b.positionX, t).coerceIn(MIN_POS, MAX_POS),
                    positionY = lerp(a.positionY, b.positionY, t).coerceIn(MIN_POS, MAX_POS),
                    opacity = lerp(a.opacity, b.opacity, t).coerceIn(MIN_OPACITY, MAX_OPACITY),
                    rotationDegrees = lerp(a.rotationDegrees, b.rotationDegrees, t).coerceIn(MIN_ROTATION, MAX_ROTATION)
                )
            }
        }
        return last.toEvaluated()
    }

    fun upsertKeyframe(
        keyframes: List<TransformKeyframe>,
        timeMs: Long,
        scale: Float,
        positionX: Float,
        positionY: Float,
        opacity: Float,
        maxDurationMs: Long,
        rotationDegrees: Float = 0.0f
    ): List<TransformKeyframe> {
        val clampedTime = timeMs.coerceIn(0L, maxDurationMs.coerceAtLeast(0L))
        val s = scale.coerceIn(MIN_SCALE, MAX_SCALE)
        val px = positionX.coerceIn(MIN_POS, MAX_POS)
        val py = positionY.coerceIn(MIN_POS, MAX_POS)
        val op = opacity.coerceIn(MIN_OPACITY, MAX_OPACITY)
        val rot = rotationDegrees.coerceIn(MIN_ROTATION, MAX_ROTATION)

        val existing = findNearestKeyframe(keyframes, clampedTime, SNAP_THRESHOLD_MS)
        val updated = if (existing != null) {
            keyframes.map { kf ->
                if (kf.id == existing.id) {
                    kf.copy(scale = s, positionX = px, positionY = py, opacity = op, rotationDegrees = rot)
                } else kf
            }
        } else {
            keyframes + TransformKeyframe(
                timeMs = clampedTime,
                scale = s,
                positionX = px,
                positionY = py,
                opacity = op,
                rotationDegrees = rot
            )
        }
        return updated.sortedBy { it.timeMs }
    }

    fun removeKeyframeAt(
        keyframes: List<TransformKeyframe>,
        timeMs: Long,
        toleranceMs: Long = SNAP_THRESHOLD_MS
    ): List<TransformKeyframe> {
        val nearest = findNearestKeyframe(keyframes, timeMs, toleranceMs) ?: return keyframes
        return keyframes.filterNot { it.id == nearest.id }.sortedBy { it.timeMs }
    }

    fun findNearestKeyframe(
        keyframes: List<TransformKeyframe>,
        timeMs: Long,
        toleranceMs: Long = SNAP_THRESHOLD_MS
    ): TransformKeyframe? {
        return keyframes
            .minByOrNull { abs(it.timeMs - timeMs) }
            ?.takeIf { abs(it.timeMs - timeMs) <= toleranceMs }
    }

    fun findPreviousKeyframeTime(keyframes: List<TransformKeyframe>, currentTimeMs: Long): Long? {
        return keyframes
            .map { it.timeMs }
            .filter { it < currentTimeMs - 40L }
            .maxOrNull()
    }

    fun findNextKeyframeTime(keyframes: List<TransformKeyframe>, currentTimeMs: Long): Long? {
        return keyframes
            .map { it.timeMs }
            .filter { it > currentTimeMs + 40L }
            .minOrNull()
    }

    /**
     * Partitions clip transform keyframes across a split boundary while inserting exact
     * interpolated seam keyframes on both halves so animation continuity is seamless.
     */
    fun splitClipKeyframes(
        keyframes: List<TransformKeyframe>,
        splitOffsetEditedMs: Long
    ): Pair<List<TransformKeyframe>, List<TransformKeyframe>> {
        if (keyframes.isEmpty()) return emptyList<TransformKeyframe>() to emptyList()
        val sorted = keyframes.sortedBy { it.timeMs }
        val seam = evaluateTransform(sorted, splitOffsetEditedMs)

        val firstRaw = sorted.filter { it.timeMs < splitOffsetEditedMs }.toMutableList()
        val secondRaw = sorted
            .filter { it.timeMs > splitOffsetEditedMs }
            .map { it.copy(timeMs = (it.timeMs - splitOffsetEditedMs).coerceAtLeast(0L)) }
            .toMutableList()

        firstRaw.add(
            TransformKeyframe(
                timeMs = splitOffsetEditedMs,
                scale = seam.scale,
                positionX = seam.positionX,
                positionY = seam.positionY,
                opacity = seam.opacity,
                rotationDegrees = seam.rotationDegrees
            )
        )
        secondRaw.add(
            0,
            TransformKeyframe(
                timeMs = 0L,
                scale = seam.scale,
                positionX = seam.positionX,
                positionY = seam.positionY,
                opacity = seam.opacity,
                rotationDegrees = seam.rotationDegrees
            )
        )
        return firstRaw.sortedBy { it.timeMs } to secondRaw.sortedBy { it.timeMs }
    }

    // --- One-tap Motion Presets ---

    fun buildZoomInPreset(durationMs: Long): List<TransformKeyframe> {
        val dur = durationMs.coerceAtLeast(400L)
        return listOf(
            TransformKeyframe(timeMs = 0L, scale = 1.0f, positionX = 0f, positionY = 0f, opacity = 1f, rotationDegrees = 0f),
            TransformKeyframe(timeMs = dur, scale = 1.38f, positionX = 0f, positionY = 0f, opacity = 1f, rotationDegrees = 0f)
        )
    }

    fun buildKenBurnsPanPreset(durationMs: Long): List<TransformKeyframe> {
        val dur = durationMs.coerceAtLeast(400L)
        return listOf(
            TransformKeyframe(timeMs = 0L, scale = 1.24f, positionX = -0.14f, positionY = 0.06f, opacity = 1f, rotationDegrees = 0f),
            TransformKeyframe(timeMs = dur, scale = 1.34f, positionX = 0.14f, positionY = -0.06f, opacity = 1f, rotationDegrees = 0f)
        )
    }

    fun buildFadeRevealPreset(durationMs: Long): List<TransformKeyframe> {
        val dur = durationMs.coerceAtLeast(600L)
        val fadeLen = (dur / 4L).coerceIn(300L, 1_100L)
        return listOf(
            TransformKeyframe(timeMs = 0L, scale = 0.92f, positionX = 0f, positionY = 0f, opacity = 0.0f, rotationDegrees = 0f),
            TransformKeyframe(timeMs = fadeLen, scale = 1.0f, positionX = 0f, positionY = 0f, opacity = 1.0f, rotationDegrees = 0f),
            TransformKeyframe(timeMs = (dur - fadeLen).coerceAtLeast(fadeLen), scale = 1.04f, positionX = 0f, positionY = 0f, opacity = 1.0f, rotationDegrees = 0f),
            TransformKeyframe(timeMs = dur, scale = 0.96f, positionX = 0f, positionY = 0f, opacity = 0.0f, rotationDegrees = 0f)
        )
    }

    fun buildPopInPreset(durationMs: Long): List<TransformKeyframe> {
        val dur = durationMs.coerceAtLeast(600L)
        val popTime = (dur / 5L).coerceIn(220L, 650L)
        val settleTime = (popTime + 220L).coerceAtMost(dur)
        return listOf(
            TransformKeyframe(timeMs = 0L, scale = 0.45f, positionX = 0f, positionY = -0.18f, opacity = 0.0f, rotationDegrees = 0f),
            TransformKeyframe(timeMs = popTime, scale = 1.12f, positionX = 0f, positionY = 0.02f, opacity = 1.0f, rotationDegrees = 0f),
            TransformKeyframe(timeMs = settleTime, scale = 1.0f, positionX = 0f, positionY = 0f, opacity = 1.0f, rotationDegrees = 0f)
        )
    }

    fun buildSpinRevealPreset(durationMs: Long): List<TransformKeyframe> {
        val dur = durationMs.coerceAtLeast(600L)
        val midTime = (dur / 3L).coerceIn(260L, 850L)
        val settleTime = (midTime + 260L).coerceAtMost(dur)
        return listOf(
            TransformKeyframe(timeMs = 0L, scale = 0.60f, positionX = 0f, positionY = 0f, opacity = 0.0f, rotationDegrees = -22f),
            TransformKeyframe(timeMs = midTime, scale = 1.08f, positionX = 0f, positionY = 0f, opacity = 1.0f, rotationDegrees = 4f),
            TransformKeyframe(timeMs = settleTime, scale = 1.0f, positionX = 0f, positionY = 0f, opacity = 1.0f, rotationDegrees = 0f)
        )
    }

    // --- Compact Room Persistence Serialization ---

    fun serialize(keyframes: List<TransformKeyframe>): String {
        if (keyframes.isEmpty()) return ""
        return keyframes.sortedBy { it.timeMs }.joinToString(";") { kf ->
            val rot = kf.rotationDegrees.coerceIn(MIN_ROTATION, MAX_ROTATION)
            if (abs(rot) > 0.01f) {
                String.format(
                    Locale.US,
                    "%d,%.3f,%.3f,%.3f,%.3f,%.2f",
                    kf.timeMs.coerceAtLeast(0L),
                    kf.scale.coerceIn(MIN_SCALE, MAX_SCALE),
                    kf.positionX.coerceIn(MIN_POS, MAX_POS),
                    kf.positionY.coerceIn(MIN_POS, MAX_POS),
                    kf.opacity.coerceIn(MIN_OPACITY, MAX_OPACITY),
                    rot
                )
            } else {
                String.format(
                    Locale.US,
                    "%d,%.3f,%.3f,%.3f,%.3f",
                    kf.timeMs.coerceAtLeast(0L),
                    kf.scale.coerceIn(MIN_SCALE, MAX_SCALE),
                    kf.positionX.coerceIn(MIN_POS, MAX_POS),
                    kf.positionY.coerceIn(MIN_POS, MAX_POS),
                    kf.opacity.coerceIn(MIN_OPACITY, MAX_OPACITY)
                )
            }
        }
    }

    fun deserialize(raw: String): List<TransformKeyframe> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split(",")
            if (parts.size < 5) return@mapNotNull null
            val t = parts[0].toLongOrNull() ?: return@mapNotNull null
            val s = parts[1].toFloatOrNull() ?: return@mapNotNull null
            val px = parts[2].toFloatOrNull() ?: return@mapNotNull null
            val py = parts[3].toFloatOrNull() ?: return@mapNotNull null
            val op = parts[4].toFloatOrNull() ?: return@mapNotNull null
            val rot = parts.getOrNull(5)?.toFloatOrNull() ?: 0.0f
            TransformKeyframe(
                timeMs = t.coerceAtLeast(0L),
                scale = s.coerceIn(MIN_SCALE, MAX_SCALE),
                positionX = px.coerceIn(MIN_POS, MAX_POS),
                positionY = py.coerceIn(MIN_POS, MAX_POS),
                opacity = op.coerceIn(MIN_OPACITY, MAX_OPACITY),
                rotationDegrees = rot.coerceIn(MIN_ROTATION, MAX_ROTATION)
            )
        }.sortedBy { it.timeMs }
    }

    private fun TransformKeyframe.toEvaluated(): EvaluatedTransform = EvaluatedTransform(
        scale = scale.coerceIn(MIN_SCALE, MAX_SCALE),
        positionX = positionX.coerceIn(MIN_POS, MAX_POS),
        positionY = positionY.coerceIn(MIN_POS, MAX_POS),
        opacity = opacity.coerceIn(MIN_OPACITY, MAX_OPACITY),
        rotationDegrees = rotationDegrees.coerceIn(MIN_ROTATION, MAX_ROTATION)
    )

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
