package com.example.media

import android.graphics.Matrix
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.MatrixTransformation
import com.example.model.StabilizationConfig
import kotlin.math.abs

/**
 * Media3 GPU [MatrixTransformation] effect that applies per-frame border-safe zoom,
 * translation damping, and horizon roll stabilization in OpenGL NDC space ([-1, 1]).
 *
 * Works identically in both live [androidx.media3.transformer.CompositionPlayer] preview
 * and [androidx.media3.transformer.Transformer] MP4 export.
 */
@UnstableApi
class VideoStabilizationEffect(
    private val config: StabilizationConfig,
    private val trimStartMs: Long = 0L
) : MatrixTransformation {

    override fun getMatrix(presentationTimeUs: Long): Matrix {
        if (!config.enabled) return Matrix()
        val sourceTimeMs = trimStartMs + (presentationTimeUs / 1_000L)
        val transform = StabilizationTrajectoryMath.evaluateTransformAt(
            config = config,
            timeMs = sourceTimeMs
        )
        return Matrix().apply {
            if (abs(transform.scale - 1.0f) > 0.0005f) {
                postScale(transform.scale, transform.scale)
            }
            if (abs(transform.rotateDeg) > 0.005f) {
                postRotate(transform.rotateDeg)
            }
            if (abs(transform.translateNdcX) > 0.0002f || abs(transform.translateNdcY) > 0.0002f) {
                postTranslate(transform.translateNdcX, transform.translateNdcY)
            }
        }
    }
}
