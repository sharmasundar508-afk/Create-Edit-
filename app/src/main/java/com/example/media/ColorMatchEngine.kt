package com.example.media

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.ColorGradingConfig
import kotlin.math.sqrt

data class FrameColorStats(
    val meanLuma: Float,
    val stdLuma: Float,
    val meanWarmth: Float, // (R - B)
    val meanSaturation: Float
)

/**
 * Pure JVM-testable Auto Color Match Engine (DaVinci / CapCut Match Color style).
 * Computes exposure, contrast, white balance, and saturation deltas between a reference clip
 * and a target clip so multi-camera footage matches seamlessly in 1 tap.
 */
object ColorMatchEngine {

    fun analyzeBitmap(bitmap: Bitmap): FrameColorStats {
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        val stepX = (w / 32).coerceAtLeast(1)
        val stepY = (h / 32).coerceAtLeast(1)
        var count = 0
        var sumLuma = 0.0
        var sumLumaSq = 0.0
        var sumWarmth = 0.0
        var sumSat = 0.0

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val px = bitmap.getPixel(x, y)
                val r = Color.red(px) / 255f
                val g = Color.green(px) / 255f
                val b = Color.blue(px) / 255f
                val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                val sat = if (maxC > 0.001f) (maxC - minC) / maxC else 0f
                sumLuma += luma
                sumLumaSq += luma * luma
                sumWarmth += (r - b)
                sumSat += sat
                count++
                x += stepX
            }
            y += stepY
        }

        val n = count.coerceAtLeast(1).toDouble()
        val meanL = (sumLuma / n).toFloat()
        val variance = ((sumLumaSq / n) - meanL * meanL).coerceAtLeast(0.0)
        return FrameColorStats(
            meanLuma = meanL,
            stdLuma = sqrt(variance).toFloat(),
            meanWarmth = (sumWarmth / n).toFloat(),
            meanSaturation = (sumSat / n).toFloat()
        )
    }

    fun computeMatchedGrade(
        reference: FrameColorStats,
        target: FrameColorStats,
        baseConfig: ColorGradingConfig = ColorGradingConfig(),
        strength: Float = 0.85f
    ): ColorGradingConfig {
        val s = strength.coerceIn(0.1f, 1.0f)
        val lumaDelta = (reference.meanLuma - target.meanLuma) * 1.4f * s
        val contrastDelta = ((reference.stdLuma - target.stdLuma) * 1.8f * s)
        val tempDelta = ((reference.meanWarmth - target.meanWarmth) * 1.6f * s)
        val satDelta = ((reference.meanSaturation - target.meanSaturation) * 1.4f * s)

        return baseConfig.copy(
            exposure = (baseConfig.exposure + lumaDelta).coerceIn(-0.75f, 0.75f),
            contrast = (baseConfig.contrast + contrastDelta).coerceIn(-0.65f, 0.65f),
            temperature = (baseConfig.temperature + tempDelta).coerceIn(-0.75f, 0.75f),
            saturation = (baseConfig.saturation + satDelta).coerceIn(-0.65f, 0.65f)
        )
    }
}
