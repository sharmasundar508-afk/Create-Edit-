package com.example

import com.example.media.ChromaKeyMath
import com.example.media.TextOverlayEngine
import com.example.media.TransitionTimingMath
import com.example.model.ClipSegment
import com.example.model.TextAnimationPreset
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import com.example.model.TransitionConfig
import com.example.model.TransitionEasing
import com.example.model.TransitionPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransitionsChromaTextUnitTest {

    @Test
    fun transitionEasingCurvesAndCustomParametersEvaluateAccurately() {
        // Endpoints must always map 0 -> 0 and 1 -> 1 across all curves
        TransitionEasing.entries.forEach { easing ->
            assertEquals(0f, TransitionTimingMath.applyEasing(0f, easing), 0.0001f)
            assertEquals(1f, TransitionTimingMath.applyEasing(1f, easing), 0.0001f)
        }
        assertEquals(0.25f, TransitionTimingMath.applyEasing(0.25f, TransitionEasing.LINEAR), 0.0001f)
        assertTrue(
            TransitionTimingMath.applyEasing(0.25f, TransitionEasing.EASE_IN) <
                TransitionTimingMath.applyEasing(0.25f, TransitionEasing.EASE_OUT)
        )
        assertTrue(
            TransitionTimingMath.applyEasing(0.25f, TransitionEasing.PUNCH) <
                TransitionTimingMath.applyEasing(0.25f, TransitionEasing.LINEAR)
        )

        val clip = ClipSegment(
            id = "c1",
            uriString = "file:///clip.mp4",
            displayName = "Clip 1",
            sourceDurationMs = 6_000L
        )
        val outCfg = TransitionConfig(
            preset = TransitionPreset.ZOOM_OUT,
            durationMs = 1_000L,
            easing = TransitionEasing.PUNCH,
            intensity = 1.40f,
            edgeSoftness = 0.14f
        )
        val window = TransitionTimingMath.computeClipTransitionWindow(
            clip = clip,
            incomingConfig = null,
            outgoingConfig = outCfg
        )
        assertTrue(window.hasAnyTransition)
        assertEquals(TransitionPreset.ZOOM_OUT, window.outgoingPreset)
        assertEquals(TransitionEasing.PUNCH, window.outgoingEasing)
        assertEquals(1.40f, window.outgoingIntensity, 0.001f)
        assertEquals(0.14f, window.outgoingEdgeSoftness, 0.001f)

        val midState = TransitionTimingMath.evaluateFrame(window, 5_750_000L)
        assertEquals(TransitionPreset.ZOOM_OUT, midState.preset)
        assertEquals(0.5f, midState.progress, 0.01f)
        assertEquals(1.40f, midState.intensity, 0.001f)
        assertEquals(0.14f, midState.edgeSoftness, 0.001f)
    }

    @Test
    fun transitionCutProgressIsContinuousAcrossAdjacentClipSeam() {
        val clipA = ClipSegment(id = "a", uriString = "file:///a.mp4", displayName = "A", sourceDurationMs = 4_000L)
        val clipB = ClipSegment(id = "b", uriString = "file:///b.mp4", displayName = "B", sourceDurationMs = 4_000L)
        listOf(TransitionPreset.CROSS_FADE, TransitionPreset.WIPE_LEFT, TransitionPreset.ZOOM_IN).forEach { preset ->
            val cfg = TransitionConfig(preset = preset, durationMs = 1_000L, easing = TransitionEasing.LINEAR)
            val winA = TransitionTimingMath.computeClipTransitionWindow(clipA, incomingConfig = null, outgoingConfig = cfg)
            val winB = TransitionTimingMath.computeClipTransitionWindow(clipB, incomingConfig = cfg, outgoingConfig = null)

            val startA = TransitionTimingMath.computeCutProgress(TransitionTimingMath.evaluateFrame(winA, 3_500_000L))
            val endA = TransitionTimingMath.computeCutProgress(TransitionTimingMath.evaluateFrame(winA, 4_000_000L))
            val startB = TransitionTimingMath.computeCutProgress(TransitionTimingMath.evaluateFrame(winB, 0L))
            val nearEndB = TransitionTimingMath.computeCutProgress(TransitionTimingMath.evaluateFrame(winB, 499_999L))
            val afterEndStateB = TransitionTimingMath.evaluateFrame(winB, 500_000L)

            assertEquals("Outgoing start should begin at 0", 0f, startA, 0.01f)
            assertEquals("Outgoing end must meet seam at 0.5", 0.5f, endA, 0.01f)
            assertEquals("Incoming start must meet seam at 0.5", 0.5f, startB, 0.01f)
            assertEquals("Incoming end must reach ~1.0 just before half-window ends", 1.0f, nearEndB, 0.01f)
            assertEquals(TransitionPreset.NONE, afterEndStateB.preset)
            assertEquals(0f, TransitionTimingMath.computeCutProgress(afterEndStateB), 0.01f)
        }
    }

    @Test
    fun chromaKeyMathHsvRoundTripAndYCbCrKeyingBehavior() {
        val studioGreen = 0xFF14D92AL
        val hsv = ChromaKeyMath.argbLongToHsv(studioGreen)
        val reconstructed = ChromaKeyMath.hsvToArgbLong(hsv.hueDeg, hsv.saturation, hsv.value)
        assertEquals(ChromaKeyMath.formatHexRgb(studioGreen), ChromaKeyMath.formatHexRgb(reconstructed))
        assertEquals("#14D92A", ChromaKeyMath.formatHexRgb(studioGreen))

        // Exact green background pixel should key completely to 0
        val exactAlpha = ChromaKeyMath.computeChromaAlpha(
            pixelR = 0.08f, pixelG = 0.85f, pixelB = 0.16f,
            keyR = 0.08f, keyG = 0.85f, keyB = 0.16f,
            sensitivity = 0.36f, smoothness = 0.14f
        )
        assertEquals(0f, exactAlpha, 0.001f)

        // Darker shadow on the green screen still keys out cleanly in YCbCr chroma space
        val shadowGreenAlpha = ChromaKeyMath.computeChromaAlpha(
            pixelR = 0.04f, pixelG = 0.48f, pixelB = 0.08f,
            keyR = 0.08f, keyG = 0.85f, keyB = 0.16f,
            sensitivity = 0.36f, smoothness = 0.14f
        )
        assertTrue("Shadow green should key out (was $shadowGreenAlpha)", shadowGreenAlpha < 0.25f)

        // Warm skin tone / red foreground subject must stay completely opaque (1.0)
        val skinAlpha = ChromaKeyMath.computeChromaAlpha(
            pixelR = 0.86f, pixelG = 0.58f, pixelB = 0.44f,
            keyR = 0.08f, keyG = 0.85f, keyB = 0.16f,
            sensitivity = 0.36f, smoothness = 0.14f
        )
        assertEquals(1.0f, skinAlpha, 0.001f)

        // Blue screen keying + higher tolerance widens keyed range
        val offBlueAlphaTight = ChromaKeyMath.computeChromaAlpha(
            pixelR = 0.20f, pixelG = 0.42f, pixelB = 0.82f,
            keyR = 0.10f, keyG = 0.28f, keyB = 0.90f,
            sensitivity = 0.12f, smoothness = 0.05f
        )
        val offBlueAlphaWide = ChromaKeyMath.computeChromaAlpha(
            pixelR = 0.20f, pixelG = 0.42f, pixelB = 0.82f,
            keyR = 0.10f, keyG = 0.28f, keyB = 0.90f,
            sensitivity = 0.55f, smoothness = 0.14f
        )
        assertTrue("Higher tolerance must key more off-blue pixels", offBlueAlphaWide < offBlueAlphaTight)
    }

    @Test
    fun textOverlayEngineEvaluatesEntryHoldExitAndTemplates() {
        val item = TextOverlayItem(
            text = "RAISTAR",
            font = TextTitleFont.BEBAS_NEUE,
            startTimeMs = 1_000L,
            durationMs = 3_000L,
            entryAnimation = TextAnimationPreset.SLIDE_UP,
            exitAnimation = TextAnimationPreset.FADE,
            animationDurationMs = 500L
        )

        // Before window -> invisible
        assertFalse(TextOverlayEngine.evaluateAt(item, 500L).isVisible)

        // During SLIDE_UP entry -> partially faded and shifted downward before rising into place
        val entryState = TextOverlayEngine.evaluateAt(item, 1_150L)
        assertTrue(entryState.isVisible)
        assertTrue(entryState.alpha in 0.05f..0.95f)
        assertTrue(entryState.offsetYNorm < 0f)

        // Mid-window hold -> full opacity, zero offset, full text
        val holdState = TextOverlayEngine.evaluateAt(item, 2_500L)
        assertTrue(holdState.isVisible)
        assertEquals(1f, holdState.alpha, 0.001f)
        assertEquals(0f, holdState.offsetYNorm, 0.001f)
        assertEquals(item.text.length, holdState.visibleCharCount)

        // During FADE exit -> fading out
        val exitState = TextOverlayEngine.evaluateAt(item, 3_800L)
        assertTrue(exitState.alpha < 0.85f)

        // After window -> invisible
        assertFalse(TextOverlayEngine.evaluateAt(item, 4_200L).isVisible)

        // Typewriter progressive reveal
        val typeItem = item.copy(
            text = "HELLO WORLD",
            entryAnimation = TextAnimationPreset.TYPEWRITER,
            exitAnimation = TextAnimationPreset.NONE,
            animationDurationMs = 1_000L
        )
        val halfTyped = TextOverlayEngine.evaluateAt(typeItem, 1_500L)
        assertTrue(halfTyped.visibleCharCount in 4..8)

        // Templates produce distinct, valid configurations
        val templates = listOf("cinema", "vlog_pop", "lower_third", "neon_type", "default").map { id ->
            TextOverlayEngine.buildTemplate(
                templateId = id,
                projectId = "p1",
                orderIndex = 0,
                startTimeMs = 0L,
                maxTimelineMs = 8_000L
            )
        }
        assertEquals(5, templates.size)
        assertTrue(templates.all { it.text.isNotBlank() && it.durationMs >= 1_000L })
    }
}
