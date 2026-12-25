package com.example.media

import kotlin.math.roundToLong

/**
 * Pure math utilities for 60fps multi-track timeline zoom, focal-point pinch anchoring,
 * fit-to-screen scaling, and adaptive time-ruler tick spacing.
 */
object TimelineScaleMath {
    const val MIN_DP_PER_SEC: Float = 20f
    const val MAX_DP_PER_SEC: Float = 180f
    const val DEFAULT_DP_PER_SEC: Float = 52f

    fun clampZoom(dpPerSec: Float): Float = dpPerSec.coerceIn(MIN_DP_PER_SEC, MAX_DP_PER_SEC)

    fun zoomFactorLabel(dpPerSec: Float): String {
        val factor = (clampZoom(dpPerSec) / DEFAULT_DP_PER_SEC)
        return String.format(java.util.Locale.US, "%.1fx", factor)
    }

    /**
     * Computes the updated zoom (dp/sec) and horizontal scroll offset (px) during a two-finger
     * pinch gesture so the timeline timestamp directly under [centroidViewportX] stays anchored,
     * accounting for any fixed leading track gutter ([leadingGutterPx]).
     */
    fun computePinchZoom(
        currentZoomDpPerSec: Float,
        zoomGestureFactor: Float,
        currentScrollPx: Float,
        centroidViewportX: Float,
        density: Float,
        leadingGutterPx: Float = 0f
    ): Pair<Float, Float> {
        val safeCurrentZoom = clampZoom(currentZoomDpPerSec)
        val safeFactor = zoomGestureFactor.coerceIn(0.5f, 2.0f)
        val nextZoom = clampZoom(safeCurrentZoom * safeFactor)
        val safeDensity = density.coerceAtLeast(0.5f)
        val oldPxPerSec = safeCurrentZoom * safeDensity
        val newPxPerSec = nextZoom * safeDensity
        val safeGutter = leadingGutterPx.coerceAtLeast(0f)

        // Timestamp (in seconds) currently positioned under the pinch centroid
        val anchorContentPx = (currentScrollPx + centroidViewportX - safeGutter).coerceAtLeast(0f)
        val anchorSeconds = anchorContentPx / oldPxPerSec
        val nextScrollPx = (anchorSeconds * newPxPerSec + safeGutter - centroidViewportX).coerceAtLeast(0f)
        return nextZoom to nextScrollPx
    }

    /**
     * Computes a zoom level (dp/sec) that fits the entire timeline duration comfortably inside
     * [viewportWidthDp], clamped to [MIN_DP_PER_SEC..MAX_DP_PER_SEC].
     */
    fun computeFitToScreenZoom(
        totalDurationMs: Long,
        viewportWidthDp: Float
    ): Float {
        val durationSec = (totalDurationMs.coerceAtLeast(1000L) / 1000f)
        val usableDp = (viewportWidthDp - 48f).coerceAtLeast(140f)
        return clampZoom(usableDp / durationSec)
    }

    /**
     * Returns (majorTickMs, minorTickMs) for the time ruler so labels never overlap
     * and frame-accurate sub-second ticks appear when zoomed in.
     */
    fun adaptiveRulerStepMs(dpPerSec: Float): Pair<Long, Long> {
        val z = clampZoom(dpPerSec)
        return when {
            z >= 130f -> 500L to 100L
            z >= 75f -> 1000L to 250L
            z >= 40f -> 2000L to 500L
            z >= 25f -> 5000L to 1000L
            else -> 10_000L to 2000L
        }
    }

    fun formatRulerLabel(timeMs: Long, showTenths: Boolean): String {
        val safeMs = timeMs.coerceAtLeast(0L)
        val totalSec = safeMs / 1000L
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return if (showTenths) {
            val tenths = (safeMs % 1000L) / 100L
            String.format(java.util.Locale.US, "%02d:%02d.%d", mins, secs, tenths)
        } else {
            String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun pxToTimeMs(
        contentX: Float,
        pxPerSec: Float,
        maxDurationMs: Long
    ): Long {
        if (pxPerSec <= 0.1f) return 0L
        val rawMs = ((contentX / pxPerSec) * 1000f).roundToLong()
        return rawMs.coerceIn(0L, maxDurationMs.coerceAtLeast(0L))
    }

    /**
     * Computes target list index when long-press dragging clip [draggedIndex] horizontally
     * by [dragDeltaPx] across variable-width timeline clip blocks separated by [spacingPx].
     */
    fun computeDropTargetIndex(
        draggedIndex: Int,
        dragDeltaPx: Float,
        clipWidthsPx: List<Float>,
        spacingPx: Float
    ): Int {
        if (clipWidthsPx.size <= 1) return 0
        val safeIdx = draggedIndex.coerceIn(0, clipWidthsPx.lastIndex)
        val safeSpacing = spacingPx.coerceAtLeast(0f)

        val starts = FloatArray(clipWidthsPx.size)
        var cursor = 0f
        for (i in clipWidthsPx.indices) {
            starts[i] = cursor
            cursor += clipWidthsPx[i].coerceAtLeast(1f) + safeSpacing
        }

        val draggedCenter = starts[safeIdx] + clipWidthsPx[safeIdx].coerceAtLeast(1f) * 0.5f
        val movedCenter = draggedCenter + dragDeltaPx

        var targetIndex = 0
        for (i in clipWidthsPx.indices) {
            if (i == safeIdx) continue
            val mid = starts[i] + clipWidthsPx[i].coerceAtLeast(1f) * 0.5f
            if (mid < movedCenter) {
                targetIndex++
            }
        }
        return targetIndex.coerceIn(0, clipWidthsPx.lastIndex)
    }
}
