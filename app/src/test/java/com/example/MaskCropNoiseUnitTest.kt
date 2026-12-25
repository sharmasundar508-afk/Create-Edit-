package com.example

import com.example.media.ClipMaskAndCropMath
import com.example.media.ClipNoiseReductionMath
import com.example.model.ClipCropTransformConfig
import com.example.model.ClipMaskConfig
import com.example.model.CropAspectPreset
import com.example.model.MaskShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MaskCropNoiseUnitTest {

    @Test
    fun maskShapes_evaluateInsideAndOutsideCorrectly() {
        val circle = ClipMaskConfig(shape = MaskShape.CIRCLE, centerX = 0f, centerY = 0f, width = 0.5f, height = 0.5f, feather = 0.02f)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.5f, 0.5f, circle) > 0.95f)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.02f, 0.02f, circle) < 0.05f)

        val invertedCircle = circle.copy(inverted = true)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.5f, 0.5f, invertedCircle) < 0.05f)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.02f, 0.02f, invertedCircle) > 0.95f)

        val split = ClipMaskConfig(shape = MaskShape.SPLIT, centerX = 0f, centerY = 0f, feather = 0.01f)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.5f, 0.85f, split) > 0.95f)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.5f, 0.15f, split) < 0.05f)

        val filmstrip = ClipMaskConfig(shape = MaskShape.FILMSTRIP, centerX = 0f, centerY = 0f, height = 0.4f, feather = 0.01f)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.5f, 0.5f, filmstrip) > 0.95f)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.5f, 0.05f, filmstrip) < 0.05f)

        val rect = ClipMaskConfig(shape = MaskShape.RECTANGLE, centerX = 0f, centerY = 0f, width = 0.6f, height = 0.6f, cornerRadius = 0.1f, feather = 0.01f)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.5f, 0.5f, rect) > 0.95f)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.02f, 0.02f, rect) < 0.05f)

        val star = ClipMaskConfig(shape = MaskShape.STAR, centerX = 0f, centerY = 0f, width = 0.6f, height = 0.6f, feather = 0.02f)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.5f, 0.5f, star) > 0.9f)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.02f, 0.02f, star) < 0.05f)

        val heart = ClipMaskConfig(shape = MaskShape.HEART, centerX = 0f, centerY = 0f, width = 0.6f, height = 0.6f, feather = 0.02f)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.5f, 0.5f, heart) > 0.85f)
        assertTrue(ClipMaskAndCropMath.evaluateMaskAlpha(0.02f, 0.02f, heart) < 0.05f)
    }

    @Test
    fun cropAspectPresets_produceBalancedSymmetricMargins() {
        val square = ClipMaskAndCropMath.computePresetCropInsets(CropAspectPreset.RATIO_1_1)
        assertEquals(square.cropLeft, square.cropRight, 0.0001f)
        assertEquals(square.cropTop, square.cropBottom, 0.0001f)
        assertTrue(square.cropLeft > 0.1f)

        val free = ClipMaskAndCropMath.computePresetCropInsets(CropAspectPreset.FREE)
        assertEquals(0f, free.cropLeft, 0.0001f)
        assertEquals(0f, free.cropTop, 0.0001f)

        val crop = ClipCropTransformConfig(rotation90Steps = 90, straightenDegrees = 12f)
        assertEquals(90, ClipMaskAndCropMath.normalizeRotationSteps(crop.rotation90Steps))
        assertTrue(crop.isActive)
    }

    @Test
    fun noiseReductionMath_attenuatesQuietNoiseAndPreservesSpeech() {
        val alpha = ClipNoiseReductionMath.highPassAlpha(cutoffHz = 95f, sampleRate = 48_000)
        assertTrue(alpha in 0.90f..0.999f)

        val lowNoiseGain = ClipNoiseReductionMath.computeNoiseGateGain(envelope = 0.004f, strength = 0.7f)
        val speechGain = ClipNoiseReductionMath.computeNoiseGateGain(envelope = 0.25f, strength = 0.7f)
        assertTrue("Quiet hum should be strongly attenuated", lowNoiseGain < 0.55f)
        assertTrue("Clear speech should remain near unity gain", speechGain > 0.95f)
    }
}
