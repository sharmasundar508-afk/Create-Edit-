package com.example

import com.example.media.TransitionTimingMath
import com.example.model.ClipSegment
import com.example.model.StudioProject
import com.example.model.TransitionConfig
import com.example.model.TransitionPreset
import com.example.ui.history.EditHistoryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransitionPipelineUnitTest {

    private fun sampleClip(
        id: String = "c1",
        durationMs: Long = 4_000L,
        speed: Float = 1.0f,
        isImage: Boolean = false
    ): ClipSegment = ClipSegment(
        id = id,
        projectId = "p1",
        uriString = "file:///media/$id.mp4",
        displayName = "$id.mp4",
        isImage = isImage,
        sourceDurationMs = durationMs,
        trimStartMs = 0L,
        trimEndMs = durationMs,
        speed = speed
    )

    @Test
    fun transitionLibrary_hasUniqueIdsShaderModesAndRequiredEffects() {
        val ids = TransitionPreset.entries.map { it.id }.toSet()
        val modes = TransitionPreset.entries.map { it.shaderModeId }.toSet()
        assertEquals(TransitionPreset.entries.size, ids.size)
        assertEquals(TransitionPreset.entries.size, modes.size)

        assertTrue(TransitionPreset.entries.contains(TransitionPreset.CROSS_FADE))
        assertTrue(TransitionPreset.entries.contains(TransitionPreset.FADE_BLACK))
        assertTrue(TransitionPreset.entries.contains(TransitionPreset.DISSOLVE))
        assertTrue(TransitionPreset.entries.contains(TransitionPreset.SLIDE_LEFT))
        assertTrue(TransitionPreset.entries.contains(TransitionPreset.SLIDE_RIGHT))
        assertTrue(TransitionPreset.entries.contains(TransitionPreset.SLIDE_UP))
        assertTrue(TransitionPreset.entries.contains(TransitionPreset.SLIDE_DOWN))
        assertTrue(TransitionPreset.entries.contains(TransitionPreset.WIPE_LEFT))
        assertTrue(TransitionPreset.entries.contains(TransitionPreset.WIPE_RIGHT))
        assertTrue(TransitionPreset.entries.contains(TransitionPreset.WIPE_UP))
        assertTrue(TransitionPreset.entries.contains(TransitionPreset.WIPE_DOWN))
        assertTrue(TransitionPreset.entries.contains(TransitionPreset.CIRCLE_IRIS))
        assertTrue(TransitionPreset.entries.contains(TransitionPreset.ZOOM_IN))
    }

    @Test
    fun crossFadeTransition_synthesizesSmoothAudioBoundaryRamps() {
        val clip = sampleClip(durationMs = 6_000L)
        val crossFade = TransitionConfig(TransitionPreset.CROSS_FADE, durationMs = 1_200L)

        val resolved = com.example.media.AudioVolumeEnvelope.resolveEffectiveClipKeyframes(
            clip = clip,
            incomingTransition = crossFade,
            outgoingTransition = crossFade
        )
        assertEquals(4, resolved.size)
        assertEquals(0L, resolved[0].timeMs)
        assertEquals(0.0f, resolved[0].volume, 0.001f)
        assertEquals(600L, resolved[1].timeMs)
        assertEquals(1.0f, resolved[1].volume, 0.001f)
        assertEquals(5_400L, resolved[2].timeMs)
        assertEquals(1.0f, resolved[2].volume, 0.001f)
        assertEquals(6_000L, resolved[3].timeMs)
        assertEquals(0.0f, resolved[3].volume, 0.001f)

        // Wipe transitions keep clip audio untouched (no fade synthesized)
        val wipeOnly = com.example.media.AudioVolumeEnvelope.resolveEffectiveClipKeyframes(
            clip = clip,
            incomingTransition = TransitionConfig(TransitionPreset.WIPE_RIGHT, durationMs = 800L),
            outgoingTransition = TransitionConfig(TransitionPreset.SLIDE_LEFT, durationMs = 800L)
        )
        assertTrue(wipeOnly.isEmpty())
    }

    @Test
    fun transitionTimingMath_evaluatesIncomingMiddleAndOutgoingFramesAccurately() {
        val clip = sampleClip(durationMs = 4_000L)
        val window = TransitionTimingMath.computeClipTransitionWindow(
            clip = clip,
            incomingConfig = TransitionConfig(TransitionPreset.FADE_BLACK, durationMs = 1_000L),
            outgoingConfig = TransitionConfig(TransitionPreset.SLIDE_LEFT, durationMs = 800L)
        )

        assertTrue(window.hasAnyTransition)
        assertEquals(4_000_000L, window.itemDurationUs)
        assertEquals(500_000L, window.incomingHalfDurationUs)
        assertEquals(400_000L, window.outgoingHalfDurationUs)

        // Head of clip (0us) -> peak incoming transition (progress = 1.0)
        val startState = TransitionTimingMath.evaluateFrame(window, 0L)
        assertEquals(TransitionPreset.FADE_BLACK, startState.preset)
        assertTrue(startState.isIncoming)
        assertEquals(1.0f, startState.progress, 0.001f)

        // Halfway through incoming window (250ms) -> progress = 0.5
        val inMidState = TransitionTimingMath.evaluateFrame(window, 250_000L)
        assertEquals(TransitionPreset.FADE_BLACK, inMidState.preset)
        assertTrue(inMidState.isIncoming)
        assertEquals(0.5f, inMidState.progress, 0.001f)

        // Middle of clip (2_000ms) -> untouched pass-through
        val middleState = TransitionTimingMath.evaluateFrame(window, 2_000_000L)
        assertEquals(TransitionPreset.NONE, middleState.preset)
        assertEquals(0.0f, middleState.progress, 0.001f)

        // Halfway through outgoing window (3_800ms) -> progress = 0.5
        val outMidState = TransitionTimingMath.evaluateFrame(window, 3_800_000L)
        assertEquals(TransitionPreset.SLIDE_LEFT, outMidState.preset)
        assertFalse(outMidState.isIncoming)
        assertEquals(0.5f, outMidState.progress, 0.001f)

        // End of clip (4_000ms) -> peak outgoing transition (progress = 1.0)
        val endState = TransitionTimingMath.evaluateFrame(window, 4_000_000L)
        assertEquals(TransitionPreset.SLIDE_LEFT, endState.preset)
        assertFalse(endState.isIncoming)
        assertEquals(1.0f, endState.progress, 0.001f)
    }

    @Test
    fun shortClip_clampsTransitionHalvesToAvoidHeadTailOverlap() {
        val shortClip = sampleClip(durationMs = 600L)
        val window = TransitionTimingMath.computeClipTransitionWindow(
            clip = shortClip,
            incomingConfig = TransitionConfig(TransitionPreset.DISSOLVE, durationMs = 2_000L),
            outgoingConfig = TransitionConfig(TransitionPreset.ZOOM_IN, durationMs = 2_000L)
        )

        // Each half capped at 45% of 600ms = 270ms (270_000us)
        assertEquals(270_000L, window.incomingHalfDurationUs)
        assertEquals(270_000L, window.outgoingHalfDurationUs)
        assertTrue(window.incomingHalfDurationUs + window.outgoingHalfDurationUs < window.itemDurationUs)

        // Center frame (300ms) remains unaffected
        val center = TransitionTimingMath.evaluateFrame(window, 300_000L)
        assertEquals(TransitionPreset.NONE, center.preset)
    }

    @Test
    fun transitionEditsAndDurationDrag_integrateWithUndoRedoCoalescing() {
        var now = 1_000L
        val history = EditHistoryManager(maxStackSize = 50, coalesceWindowMs = 800L) { now }
        val clip1 = sampleClip("c1")
        val clip2 = sampleClip("c2")
        val initial = StudioProject(id = "p1", clips = listOf(clip1, clip2))

        // Select Slide Left transition
        history.recordChange(initial, "c1", 4_000L, "Transition Slide Left", coalesceKey = null)
        val withSlide = initial.copy(
            clips = listOf(
                clip1.copy(transitionOut = TransitionConfig(TransitionPreset.SLIDE_LEFT, 600L)),
                clip2
            )
        )

        // Drag transition duration slider rapidly (coalesced into 1 step)
        now += 1_000L
        history.recordChange(withSlide, "c1", 4_000L, "Transition Slide Left", coalesceKey = "transition_dur_c1")
        val dur800 = withSlide.copy(
            clips = listOf(
                clip1.copy(transitionOut = TransitionConfig(TransitionPreset.SLIDE_LEFT, 800L)),
                clip2
            )
        )
        now += 200L
        history.recordChange(dur800, "c1", 4_000L, "Transition Slide Left", coalesceKey = "transition_dur_c1")
        val dur1200 = withSlide.copy(
            clips = listOf(
                clip1.copy(transitionOut = TransitionConfig(TransitionPreset.SLIDE_LEFT, 1_200L)),
                clip2
            )
        )

        assertEquals(2, history.meta().undoCount)

        // Undo #1 -> reverts duration drag back to 600ms
        val afterUndo1 = history.undo(dur1200, "c1", 4_000L)!!
        assertEquals(600L, afterUndo1.project.clips[0].transitionOut.durationMs)
        assertEquals(TransitionPreset.SLIDE_LEFT, afterUndo1.project.clips[0].transitionOut.preset)

        // Undo #2 -> reverts transition back to NONE
        val afterUndo2 = history.undo(afterUndo1.project, "c1", 4_000L)!!
        assertEquals(TransitionPreset.NONE, afterUndo2.project.clips[0].transitionOut.preset)

        // Redo #1 & #2 -> restores Slide Left @ 1200ms
        val afterRedo1 = history.redo(afterUndo2.project, "c1", 4_000L)!!
        val afterRedo2 = history.redo(afterRedo1.project, "c1", 4_000L)!!
        assertEquals(TransitionPreset.SLIDE_LEFT, afterRedo2.project.clips[0].transitionOut.preset)
        assertEquals(1_200L, afterRedo2.project.clips[0].transitionOut.durationMs)
    }
}
