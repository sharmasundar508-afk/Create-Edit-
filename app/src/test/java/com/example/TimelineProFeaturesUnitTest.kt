package com.example

import com.example.media.AudioWaveformMath
import com.example.media.EvaluatedTransform
import com.example.media.TransformKeyframeEngine
import com.example.model.ClipSegment
import com.example.model.OverlayClipSegment
import com.example.model.StudioProject
import com.example.model.TransformKeyframe
import com.example.ui.history.EditHistoryManager
import com.example.ui.history.EditOperationCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class TimelineProFeaturesUnitTest {

    // ---------------------------------------------------------
    // 1. Audio Waveform DSP & Timeline Sync Mapping Tests
    // ---------------------------------------------------------

    @Test
    fun waveformMath_computesNormalizedPeaksAndPreservesLoudVsQuietSections() {
        val sampleCount = 4_800
        val pcm = ShortArray(sampleCount) { i ->
            // First half quiet sine, second half full-scale beat
            val amp = if (i < sampleCount / 2) 4_000.0 else 30_000.0
            (sin(2.0 * PI * i / 32.0) * amp).toInt().toShort()
        }

        val peaks = AudioWaveformMath.computeNormalizedPeaks(pcm, barCount = 48)
        assertEquals(48, peaks.size)
        val firstHalfAvg = peaks.take(20).average()
        val secondHalfAvg = peaks.takeLast(20).average()
        assertTrue("Second half should have significantly higher energy", secondHalfAvg > firstHalfAvg * 3.0)
        assertTrue("Peak bar should normalize close to 1.0", peaks.maxOrNull()!! >= 0.99f)
        assertTrue("Silent input returns zero bars", AudioWaveformMath.computeNormalizedPeaks(ShortArray(100), 16).all { it == 0f })
    }

    @Test
    fun waveformMath_slicePeaksForRange_matchesTrimSubWindow() {
        // Linearly increasing ramp from 0.0 to 1.0
        val ramp = List(101) { it / 100f }
        val sliced = AudioWaveformMath.slicePeaksForRange(
            fullPeaks = ramp,
            sourceDurationMs = 10_000L,
            trimStartMs = 2_000L,
            trimEndMs = 7_000L,
            targetBarCount = 26
        )
        assertEquals(26, sliced.size)
        assertEquals(0.20f, sliced.first(), 0.02f)
        assertEquals(0.70f, sliced.last(), 0.02f)
        assertEquals(0.45f, sliced[12], 0.03f)
    }

    @Test
    fun waveformMath_mapBgmPeaksToTimeline_honorsOffsetAndLooping() {
        val bgmPeaks = listOf(0.95f, 0.20f, 0.20f, 0.85f)
        val mapped = AudioWaveformMath.mapBgmPeaksToTimeline(
            bgmPeaks = bgmPeaks,
            bgmDurationMs = 4_000L,
            timelineDurationMs = 8_000L,
            audioStartOffsetMs = 2_000L,
            looping = true,
            targetBarCount = 32
        )
        assertEquals(32, mapped.size)
        // First 2_000ms out of 8_000ms = first 8 bars must be silent (offset delay)
        assertTrue(mapped.take(8).all { it == 0f })
        // After offset, bars carry non-zero BGM peaks including looped repeat past 6_000ms
        assertTrue(mapped[8] > 0.5f)
        assertTrue(mapped[24] > 0.5f)

        val nonLooping = AudioWaveformMath.mapBgmPeaksToTimeline(
            bgmPeaks = bgmPeaks,
            bgmDurationMs = 2_000L,
            timelineDurationMs = 8_000L,
            audioStartOffsetMs = 1_000L,
            looping = false,
            targetBarCount = 32
        )
        // Silent before 1s (first 4 bars) and silent after 3s (bars 13..31)
        assertTrue(nonLooping.take(4).all { it == 0f })
        assertTrue(nonLooping.drop(14).all { it == 0f })
    }

    @Test
    fun waveformMath_detectBeatPeakTimesMs_identifiesSalientTransients() {
        val peaks = MutableList(51) { 0.15f }
        peaks[10] = 0.92f // 1_000ms
        peaks[25] = 0.88f // 2_500ms
        peaks[26] = 0.80f // within minSpacingMs -> suppressed
        peaks[40] = 0.96f // 4_000ms

        val beats = AudioWaveformMath.detectBeatPeakTimesMs(
            peaks = peaks,
            durationMs = 5_000L,
            minThreshold = 0.70f,
            minSpacingMs = 400L
        )
        assertEquals(listOf(1_000L, 2_500L, 4_000L), beats)
    }

    // ---------------------------------------------------------
    // 2. Motion Transform Keyframe Engine Tests
    // ---------------------------------------------------------

    @Test
    fun transformEngine_evaluatesSmoothstepScalePositionAndOpacity() {
        val kfs = listOf(
            TransformKeyframe(id = "k1", timeMs = 1_000L, scale = 1.0f, positionX = -0.4f, positionY = 0.2f, opacity = 0.0f),
            TransformKeyframe(id = "k2", timeMs = 3_000L, scale = 2.0f, positionX = 0.4f, positionY = -0.2f, opacity = 1.0f)
        )

        // Clamped before first & after last
        assertEquals(EvaluatedTransform(1.0f, -0.4f, 0.2f, 0.0f), TransformKeyframeEngine.evaluateTransform(kfs, 0L))
        assertEquals(EvaluatedTransform(2.0f, 0.4f, -0.2f, 1.0f), TransformKeyframeEngine.evaluateTransform(kfs, 4_500L))

        // At midpoint (linear=0.5 -> smoothstep=0.5), values are exact averages
        val mid = TransformKeyframeEngine.evaluateTransform(kfs, 2_000L)
        assertEquals(1.5f, mid.scale, 0.001f)
        assertEquals(0.0f, mid.positionX, 0.001f)
        assertEquals(0.0f, mid.positionY, 0.001f)
        assertEquals(0.5f, mid.opacity, 0.001f)

        // At quarter point (linear=0.25 -> smoothstep = 0.0625 * 2.5 = 0.15625)
        val q1 = TransformKeyframeEngine.evaluateTransform(kfs, 1_500L)
        assertEquals(1.15625f, q1.scale, 0.002f)
        assertEquals(0.15625f, q1.opacity, 0.002f)
    }

    @Test
    fun transformEngine_upsertSnapRemoveAndNavigation() {
        var list = TransformKeyframeEngine.upsertKeyframe(
            keyframes = emptyList(),
            timeMs = 1_000L,
            scale = 1.2f,
            positionX = 0.1f,
            positionY = -0.1f,
            opacity = 0.8f,
            maxDurationMs = 5_000L
        )
        list = TransformKeyframeEngine.upsertKeyframe(
            keyframes = list,
            timeMs = 3_000L,
            scale = 1.6f,
            positionX = -0.2f,
            positionY = 0.2f,
            opacity = 1.0f,
            maxDurationMs = 5_000L
        )
        assertEquals(2, list.size)

        // Upsert within SNAP_THRESHOLD_MS (180ms) updates existing keyframe rather than duplicating
        list = TransformKeyframeEngine.upsertKeyframe(
            keyframes = list,
            timeMs = 1_100L,
            scale = 1.4f,
            positionX = 0.15f,
            positionY = 0.0f,
            opacity = 0.9f,
            maxDurationMs = 5_000L
        )
        assertEquals(2, list.size)
        assertEquals(1.4f, list[0].scale, 0.001f)

        assertEquals(1_000L, TransformKeyframeEngine.findPreviousKeyframeTime(list, 2_000L))
        assertEquals(3_000L, TransformKeyframeEngine.findNextKeyframeTime(list, 2_000L))
        assertNull(TransformKeyframeEngine.findPreviousKeyframeTime(list, 1_000L))
        assertNull(TransformKeyframeEngine.findNextKeyframeTime(list, 3_000L))

        val afterRemove = TransformKeyframeEngine.removeKeyframeAt(list, 1_050L)
        assertEquals(1, afterRemove.size)
        assertEquals(3_000L, afterRemove[0].timeMs)
    }

    @Test
    fun transformEngine_splitClipKeyframes_maintainsExactContinuityAcrossSeam() {
        val original = listOf(
            TransformKeyframe(timeMs = 0L, scale = 1.0f, positionX = -0.2f, positionY = 0.0f, opacity = 0.2f),
            TransformKeyframe(timeMs = 4_000L, scale = 1.8f, positionX = 0.2f, positionY = 0.4f, opacity = 1.0f)
        )
        val splitAt = 1_600L
        val expectedSeam = TransformKeyframeEngine.evaluateTransform(original, splitAt)

        val (left, right) = TransformKeyframeEngine.splitClipKeyframes(original, splitAt)
        val leftEnd = TransformKeyframeEngine.evaluateTransform(left, splitAt)
        val rightStart = TransformKeyframeEngine.evaluateTransform(right, 0L)
        val rightEnd = TransformKeyframeEngine.evaluateTransform(right, 2_400L)

        assertEquals(expectedSeam.scale, leftEnd.scale, 0.001f)
        assertEquals(expectedSeam.positionX, leftEnd.positionX, 0.001f)
        assertEquals(expectedSeam.opacity, leftEnd.opacity, 0.001f)
        assertEquals(expectedSeam.scale, rightStart.scale, 0.001f)
        assertEquals(expectedSeam.positionY, rightStart.positionY, 0.001f)
        assertEquals(1.8f, rightEnd.scale, 0.001f)
        assertEquals(1.0f, rightEnd.opacity, 0.001f)
    }

    @Test
    fun transformEngine_presetsAndSerializationRoundTrip() {
        val zoom = TransformKeyframeEngine.buildZoomInPreset(4_000L)
        val kenBurns = TransformKeyframeEngine.buildKenBurnsPanPreset(5_000L)
        val fadeReveal = TransformKeyframeEngine.buildFadeRevealPreset(4_000L)
        val popIn = TransformKeyframeEngine.buildPopInPreset(3_000L)

        assertEquals(2, zoom.size)
        assertTrue(zoom.last().scale > zoom.first().scale)
        assertEquals(2, kenBurns.size)
        assertEquals(4, fadeReveal.size)
        assertEquals(0f, fadeReveal.first().opacity, 0.001f)
        assertEquals(0f, fadeReveal.last().opacity, 0.001f)
        assertEquals(3, popIn.size)

        val raw = TransformKeyframeEngine.serialize(fadeReveal)
        val restored = TransformKeyframeEngine.deserialize(raw)
        assertEquals(fadeReveal.size, restored.size)
        fadeReveal.indices.forEach { i ->
            assertEquals(fadeReveal[i].timeMs, restored[i].timeMs)
            assertEquals(fadeReveal[i].scale, restored[i].scale, 0.002f)
            assertEquals(fadeReveal[i].positionX, restored[i].positionX, 0.002f)
            assertEquals(fadeReveal[i].positionY, restored[i].positionY, 0.002f)
            assertEquals(fadeReveal[i].opacity, restored[i].opacity, 0.002f)
        }
    }

    // ---------------------------------------------------------
    // 3. Picture-in-Picture Overlay & Undo/Redo Coalescing Tests
    // ---------------------------------------------------------

    @Test
    fun pipOverlay_durationEndAndUndoRedoCoalescing() {
        val overlay = OverlayClipSegment(
            id = "pip-cam",
            uriString = "file:///media/pip.mp4",
            displayName = "Facecam",
            sourceDurationMs = 8_000L,
            trimStartMs = 1_000L,
            trimEndMs = 5_500L,
            timelineStartMs = 2_000L,
            scale = 0.40f,
            positionX = 0.45f,
            positionY = 0.45f,
            opacity = 1.0f
        )
        assertEquals(4_500L, overlay.editedDurationMs)
        assertEquals(6_500L, overlay.timelineEndMs)

        var now = 5_000L
        val history = EditHistoryManager(maxStackSize = 30, coalesceWindowMs = 800L) { now }
        val baseClip = ClipSegment(
            id = "main-1",
            uriString = "file:///media/main.mp4",
            displayName = "Main",
            sourceDurationMs = 10_000L
        )
        val p0 = StudioProject(id = "proj", clips = listOf(baseClip), overlayClips = listOf(overlay))
        val pDrag1 = p0.copy(overlayClips = listOf(overlay.copy(positionX = 0.25f, scale = 0.50f)))
        val pDrag2 = p0.copy(overlayClips = listOf(overlay.copy(positionX = -0.35f, scale = 0.62f)))

        // Continuous drag/resize coalesces into a single undo entry
        history.recordChange(p0, "main-1", 2_500L, "Adjust PiP", coalesceKey = "pip_tf_pip-cam", category = EditOperationCategory.GENERAL)
        now += 150L
        history.recordChange(pDrag1, "main-1", 2_500L, "Adjust PiP", coalesceKey = "pip_tf_pip-cam", category = EditOperationCategory.GENERAL)

        assertEquals(1, history.meta().undoCount)
        val undone = history.undo(pDrag2, "main-1", 2_500L)
        assertNotNull(undone)
        assertEquals(0.45f, undone!!.project.overlayClips[0].positionX, 0.001f)
        assertEquals(0.40f, undone.project.overlayClips[0].scale, 0.001f)

        val redone = history.redo(undone.project, undone.selectedClipId, undone.playheadMs)
        assertNotNull(redone)
        assertEquals(-0.35f, redone!!.project.overlayClips[0].positionX, 0.001f)
        assertEquals(0.62f, redone.project.overlayClips[0].scale, 0.001f)
    }
}
