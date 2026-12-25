package com.example.media

import androidx.media3.common.C
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import com.example.model.SpeedCurveConfig

/**
 * True variable-speed time-remapping SpeedProvider for Media3 CompositionPlayer & Transformer.
 * Quantizes the C1-continuous Catmull-Rom SpeedCurveConfig into smooth 24-step speed intervals
 * so Montage, Bullet Time, Hero, and custom speed ramps dynamically accelerate and slow down
 * within a single clip with synchronized video + audio!
 */
@UnstableApi
class CurveSpeedProvider(
    private val curve: SpeedCurveConfig,
    clipDurationUs: Long,
    steps: Int = 24
) : SpeedProvider {

    private val safeSteps = steps.coerceIn(6, 48)
    private val safeDurationUs = clipDurationUs.coerceAtLeast(400_000L)
    private val stepDurationUs = (safeDurationUs / safeSteps).coerceAtLeast(50_000L)

    override fun getSpeed(timeUs: Long): Float {
        if (!curve.isActive) return 1.0f
        val clamped = timeUs.coerceIn(0L, safeDurationUs)
        val progress = (clamped.toFloat() / safeDurationUs.toFloat()).coerceIn(0f, 1f)
        return curve.evaluateAt(progress).coerceIn(0.25f, 4.0f)
    }

    override fun getNextSpeedChangeTimeUs(timeUs: Long): Long {
        if (!curve.isActive) return C.TIME_UNSET
        val clamped = timeUs.coerceAtLeast(0L)
        if (clamped >= safeDurationUs - stepDurationUs) return C.TIME_UNSET
        val currentBucket = clamped / stepDurationUs
        val nextBoundary = (currentBucket + 1L) * stepDurationUs
        return if (nextBoundary < safeDurationUs) nextBoundary else C.TIME_UNSET
    }
}
