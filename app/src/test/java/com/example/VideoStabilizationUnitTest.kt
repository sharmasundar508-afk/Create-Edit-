package com.example

import com.example.media.OpticalMotionStep
import com.example.media.StabilizationTrajectoryMath
import com.example.model.ClipSegment
import com.example.model.StabilizationConfig
import com.example.model.StabilizationPreset
import com.example.model.StabilizationSample
import com.example.model.StudioProject
import com.example.ui.history.EditHistoryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class VideoStabilizationUnitTest {

    @Test
    fun estimateFramePairMotion_detectsRealPixelTranslation() {
        val w = 64
        val h = 36

        fun renderSyntheticScene(shiftX: Float, shiftY: Float): FloatArray {
            val luma = FloatArray(w * h)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val sx = x - shiftX
                    val sy = y - shiftY
                    // Rich multi-frequency edge texture for crisp spatial gradient correlation
                    val v = 0.5f +
                        0.28f * sin(sx * 0.42f) +
                        0.22f * cos(sy * 0.48f) +
                        0.15f * sin((sx + sy) * 0.30f)
                    luma[y * w + x] = v.coerceIn(0f, 1f)
                }
            }
            return luma
        }

        val prev = renderSyntheticScene(shiftX = 0f, shiftY = 0f)
        // Scene shifts +3px right and -2px up in the second frame
        val curr = renderSyntheticScene(shiftX = 3f, shiftY = -2f)

        val step = StabilizationTrajectoryMath.estimateFramePairMotion(
            prevLuma = prev,
            currLuma = curr,
            width = w,
            height = h,
            timeMs = 200L
        )

        val expectedDx = 3f / w.toFloat()
        val expectedDy = -2f / h.toFloat()
        assertEquals(expectedDx, step.dx, 0.02f)
        assertEquals(expectedDy, step.dy, 0.025f)
    }

    @Test
    fun computeStabilizationProfile_removesHighFrequencyJitterWhilePreservingPan() {
        val steps = mutableListOf<OpticalMotionStep>()
        // Smooth linear camera pan (+0.004 per step) + rapid handheld shake (+/-0.025 alternating)
        for (i in 0 until 24) {
            val jitterX = if (i % 2 == 0) 0.024f else -0.024f
            val jitterY = if (i % 3 == 0) 0.018f else -0.009f
            val roll = if (i % 2 == 0) 0.7f else -0.7f
            steps.add(
                OpticalMotionStep(
                    timeMs = i * 160L,
                    dx = 0.004f + jitterX,
                    dy = jitterY,
                    dRollDeg = roll
                )
            )
        }

        val result = StabilizationTrajectoryMath.computeStabilizationProfile(steps, smoothingRadius = 5)
        assertEquals(24, result.samples.size)
        assertTrue("Expected shake reduction > 50%, got ${result.shakeReductionPercent}", result.shakeReductionPercent >= 50)
        assertTrue("Expected non-trivial detected shake RMS", result.rawShakeRms > 0.005f)
        assertTrue("Stabilized RMS must be significantly lower than raw RMS", result.stabilizedShakeRms < result.rawShakeRms)
    }

    @Test
    fun evaluateTransformAt_staysStrictlyBorderSafeAndRespectsToggle() {
        val shakySamples = listOf(
            StabilizationSample(timeMs = 0L, shakeX = 0.045f, shakeY = -0.035f, shakeRollDeg = 2.2f),
            StabilizationSample(timeMs = 500L, shakeX = -0.050f, shakeY = 0.042f, shakeRollDeg = -2.0f),
            StabilizationSample(timeMs = 1_000L, shakeX = 0.020f, shakeY = -0.015f, shakeRollDeg = 0.8f)
        )

        val disabledCfg = StabilizationConfig(enabled = false, samples = shakySamples)
        val identity = StabilizationTrajectoryMath.evaluateTransformAt(disabledCfg, 250L)
        assertEquals(1.0f, identity.scale, 0.0001f)
        assertEquals(0.0f, identity.translateNdcX, 0.0001f)
        assertEquals(0.0f, identity.translateNdcY, 0.0001f)
        assertEquals(0.0f, identity.rotateDeg, 0.0001f)

        val enabledCfg = StabilizationConfig(
            enabled = true,
            preset = StabilizationPreset.CINEMATIC,
            strength = 0.90f,
            maxCropFraction = 0.14f,
            lockHorizon = true,
            samples = shakySamples
        )

        val zoom = StabilizationTrajectoryMath.computeRequiredZoomFactor(enabledCfg)
        assertTrue("Zoom must exceed 1.0 to hide stabilized edges", zoom > 1.04f)
        assertTrue("Zoom must stay within reasonable crop ceiling", zoom <= 1.25f)

        // Sweep timestamps and assert border-free invariant at every frame
        for (t in 0L..1_000L step 50L) {
            val tf = StabilizationTrajectoryMath.evaluateTransformAt(enabledCfg, t)
            val rotRad = Math.toRadians(abs(tf.rotateDeg).toDouble())
            val rotFootprint = (cos(rotRad) + sin(rotRad)).toFloat()
            val maxSafeNdc = ((tf.scale / rotFootprint) - 1.0f).coerceAtLeast(0f)
            assertTrue("X shift exceeded border-safe margin at t=$t", abs(tf.translateNdcX) <= maxSafeNdc + 0.001f)
            assertTrue("Y shift exceeded border-safe margin at t=$t", abs(tf.translateNdcY) <= maxSafeNdc + 0.001f)
        }

        // Horizon unlock zeros out roll rotation
        val noRoll = StabilizationTrajectoryMath.evaluateTransformAt(enabledCfg.copy(lockHorizon = false), 0L)
        assertEquals(0.0f, noRoll.rotateDeg, 0.0001f)
    }

    @Test
    fun splitSamples_andSerializationRoundTrip() {
        val input = listOf(
            StabilizationSample(timeMs = 200L, shakeX = 0.0125f, shakeY = -0.0210f, shakeRollDeg = 0.75f),
            StabilizationSample(timeMs = 1_000L, shakeX = -0.0080f, shakeY = 0.0145f, shakeRollDeg = -0.40f),
            StabilizationSample(timeMs = 2_400L, shakeX = 0.0050f, shakeY = -0.0060f, shakeRollDeg = 0.25f)
        )

        val encoded = StabilizationTrajectoryMath.serializeSamples(input)
        val decoded = StabilizationTrajectoryMath.deserializeSamples(encoded)
        assertEquals(3, decoded.size)
        assertEquals(200L, decoded[0].timeMs)
        assertEquals(0.0125f, decoded[0].shakeX, 0.0001f)
        assertEquals(-0.0210f, decoded[0].shakeY, 0.0001f)
        assertEquals(0.75f, decoded[0].shakeRollDeg, 0.005f)

        val (first, second) = StabilizationTrajectoryMath.splitSamples(decoded, splitPointRawMs = 1_000L)
        assertEquals(2, first.size)
        assertEquals(2, second.size)
        assertEquals(1_000L, first.last().timeMs)
        assertEquals(1_000L, second.first().timeMs)
    }

    @Test
    fun undoRedoCoalescing_withStabilizationToggleAndStrengthDrag() {
        var now = 2_000L
        val history = EditHistoryManager(maxStackSize = 50, coalesceWindowMs = 800L) { now }
        val clip = ClipSegment(
            id = "c1",
            uriString = "file:///handheld.mp4",
            displayName = "Handheld.mp4",
            sourceDurationMs = 5_000L
        )
        val base = StudioProject(id = "p1", clips = listOf(clip))

        // Toggle ON
        history.recordChange(base, "c1", 0L, "Enable stabilization")
        val enabledProj = base.copy(
            clips = listOf(clip.copy(stabilization = StabilizationConfig(enabled = true, strength = 0.72f)))
        )

        // Rapid strength slider drags coalesce into 1 step
        now += 1_000L
        history.recordChange(enabledProj, "c1", 0L, "Stabilize strength 80%", coalesceKey = "stab_str_c1")
        val step1 = enabledProj.copy(
            clips = listOf(clip.copy(stabilization = StabilizationConfig(enabled = true, strength = 0.80f)))
        )
        now += 150L
        history.recordChange(step1, "c1", 0L, "Stabilize strength 95%", coalesceKey = "stab_str_c1")
        val step2 = enabledProj.copy(
            clips = listOf(clip.copy(stabilization = StabilizationConfig(enabled = true, strength = 0.95f)))
        )

        assertEquals(2, history.meta().undoCount)

        // Undo #1 restores 72% strength
        val undo1 = history.undo(step2, "c1", 0L)!!
        assertEquals(0.72f, undo1.project.clips[0].stabilization.strength, 0.001f)
        assertTrue(undo1.project.clips[0].stabilization.enabled)

        // Undo #2 disables stabilization
        val undo2 = history.undo(undo1.project, "c1", 0L)!!
        assertFalse(undo2.project.clips[0].stabilization.enabled)
    }
}
