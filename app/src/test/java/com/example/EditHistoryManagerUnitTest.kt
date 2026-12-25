package com.example

import com.example.model.AspectRatioOption
import com.example.model.ChromaKeyConfig
import com.example.model.ClipSegment
import com.example.model.ColorFilterPreset
import com.example.model.StudioProject
import com.example.model.TransitionConfig
import com.example.model.TransitionPreset
import com.example.model.VisualEffectPreset
import com.example.ui.history.EditHistoryManager
import com.example.ui.history.EditOperationCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditHistoryManagerUnitTest {

    private fun baseClip(id: String = "clip-1", durationMs: Long = 10_000L): ClipSegment =
        ClipSegment(
            id = id,
            projectId = "proj-1",
            orderIndex = 0,
            uriString = "file:///local/$id.mp4",
            displayName = "$id.mp4",
            sourceDurationMs = durationMs,
            trimStartMs = 0L,
            trimEndMs = durationMs
        )

    private fun baseProject(clips: List<ClipSegment> = listOf(baseClip())): StudioProject =
        StudioProject(
            id = "proj-1",
            title = "Highlight Reel",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            clips = clips
        )

    @Test
    fun undoAndRedo_restoresTrimSplitAndEffectOperationsInOrder() {
        var now = 1_000L
        val history = EditHistoryManager(maxStackSize = 50, coalesceWindowMs = 800L) { now }

        var currentProject = baseProject()
        var currentSelectedId: String? = "clip-1"
        var currentPlayhead = 2_000L

        // 1. Trim clip
        history.recordChange(currentProject, currentSelectedId, currentPlayhead, "Trim clip", "trim_clip-1")
        currentProject = currentProject.copy(
            clips = listOf(currentProject.clips.first().copy(trimStartMs = 1_000L, trimEndMs = 8_000L))
        )

        // 2. Split clip at playhead 3_000ms
        now += 1_500L
        currentPlayhead = 3_000L
        history.recordChange(currentProject, currentSelectedId, currentPlayhead, "Split clip")
        val firstHalf = currentProject.clips.first().copy(trimEndMs = 4_000L)
        val secondHalf = currentProject.clips.first().copy(
            id = "clip-2",
            orderIndex = 1,
            trimStartMs = 4_000L,
            trimEndMs = 8_000L
        )
        currentProject = currentProject.copy(clips = listOf(firstHalf, secondHalf))
        currentSelectedId = "clip-2"

        // 3. Apply visual effect to second half
        now += 1_000L
        history.recordChange(currentProject, currentSelectedId, currentPlayhead, "Effect RGB Glitch")
        currentProject = currentProject.copy(
            clips = listOf(firstHalf, secondHalf.copy(effectPreset = VisualEffectPreset.CHROMATIC_GLITCH))
        )

        val metaBeforeUndo = history.meta()
        assertTrue(metaBeforeUndo.canUndo)
        assertFalse(metaBeforeUndo.canRedo)
        assertEquals(3, metaBeforeUndo.undoCount)
        assertEquals("Effect RGB Glitch", metaBeforeUndo.nextUndoLabel)

        // Undo #1 -> reverts RGB Glitch
        val undo1 = history.undo(currentProject, currentSelectedId, currentPlayhead)
        assertNotNull(undo1)
        assertEquals("Effect RGB Glitch", undo1!!.actionLabel)
        assertEquals(VisualEffectPreset.NONE, undo1.project.clips[1].effectPreset)
        assertEquals("clip-2", undo1.selectedClipId)
        currentProject = undo1.project
        currentSelectedId = undo1.selectedClipId
        currentPlayhead = undo1.playheadMs

        // Undo #2 -> reverts Split back to 1 trimmed clip
        val undo2 = history.undo(currentProject, currentSelectedId, currentPlayhead)
        assertNotNull(undo2)
        assertEquals("Split clip", undo2!!.actionLabel)
        assertEquals(1, undo2.project.clips.size)
        assertEquals(1_000L, undo2.project.clips.first().trimStartMs)
        assertEquals(8_000L, undo2.project.clips.first().trimEndMs)
        assertEquals("clip-1", undo2.selectedClipId)
        assertEquals(3_000L, undo2.playheadMs)
        currentProject = undo2.project
        currentSelectedId = undo2.selectedClipId
        currentPlayhead = undo2.playheadMs

        // Undo #3 -> reverts Trim back to original untrimmed clip
        val undo3 = history.undo(currentProject, currentSelectedId, currentPlayhead)
        assertNotNull(undo3)
        assertEquals("Trim clip", undo3!!.actionLabel)
        assertEquals(0L, undo3.project.clips.first().trimStartMs)
        assertEquals(10_000L, undo3.project.clips.first().trimEndMs)
        assertEquals(2_000L, undo3.playheadMs)
        currentProject = undo3.project
        currentSelectedId = undo3.selectedClipId
        currentPlayhead = undo3.playheadMs

        assertFalse(history.meta().canUndo)
        assertTrue(history.meta().canRedo)
        assertEquals(3, history.meta().redoCount)
        assertEquals("Trim clip", history.meta().nextRedoLabel)

        // Redo #1 -> re-applies Trim
        val redo1 = history.redo(currentProject, currentSelectedId, currentPlayhead)
        assertNotNull(redo1)
        assertEquals("Trim clip", redo1!!.actionLabel)
        assertEquals(1_000L, redo1.project.clips.first().trimStartMs)
        assertEquals(8_000L, redo1.project.clips.first().trimEndMs)
        currentProject = redo1.project
        currentSelectedId = redo1.selectedClipId
        currentPlayhead = redo1.playheadMs

        // Redo #2 -> re-applies Split
        val redo2 = history.redo(currentProject, currentSelectedId, currentPlayhead)
        assertNotNull(redo2)
        assertEquals("Split clip", redo2!!.actionLabel)
        assertEquals(2, redo2.project.clips.size)
        assertEquals("clip-2", redo2.selectedClipId)
        currentProject = redo2.project
        currentSelectedId = redo2.selectedClipId
        currentPlayhead = redo2.playheadMs

        // Redo #3 -> re-applies RGB Glitch
        val redo3 = history.redo(currentProject, currentSelectedId, currentPlayhead)
        assertNotNull(redo3)
        assertEquals("Effect RGB Glitch", redo3!!.actionLabel)
        assertEquals(VisualEffectPreset.CHROMATIC_GLITCH, redo3.project.clips[1].effectPreset)
        assertFalse(history.meta().canRedo)
        assertEquals(3, history.meta().undoCount)
    }

    @Test
    fun newEditAfterUndo_clearsRedoStack() {
        var now = 1_000L
        val history = EditHistoryManager(maxStackSize = 50, coalesceWindowMs = 800L) { now }
        val original = baseProject()
        val withFilter = original.copy(
            clips = listOf(original.clips.first().copy(filterPreset = ColorFilterPreset.CINEMATIC))
        )

        history.recordChange(original, "clip-1", 0L, "Filter Cinematic")
        val undone = history.undo(withFilter, "clip-1", 0L)!!
        assertTrue(history.meta().canRedo)

        // Branch with a different edit
        now += 1_000L
        history.recordChange(undone.project, "clip-1", 0L, "Effect Cinema Vignette")
        assertFalse(history.meta().canRedo)
        assertEquals(0, history.meta().redoCount)
        assertEquals(1, history.meta().undoCount)
        assertEquals("Effect Cinema Vignette", history.meta().nextUndoLabel)
        assertNull(history.redo(undone.project, "clip-1", 0L))
    }

    @Test
    fun rapidSliderDrag_coalescesIntoSingleUndoStep() {
        var now = 10_000L
        val history = EditHistoryManager(maxStackSize = 50, coalesceWindowMs = 800L) { now }

        val original = baseProject()
        val step1 = original.copy(clips = listOf(original.clips.first().copy(speed = 1.25f)))
        val step2 = original.copy(clips = listOf(original.clips.first().copy(speed = 1.50f)))
        val step3 = original.copy(clips = listOf(original.clips.first().copy(speed = 2.00f)))

        // Rapid ticks 200ms apart share the same coalesceKey
        history.recordChange(original, "clip-1", 500L, "Speed 1.25x", coalesceKey = "speed_clip-1")
        now += 200L
        history.recordChange(step1, "clip-1", 500L, "Speed 1.50x", coalesceKey = "speed_clip-1")
        now += 200L
        history.recordChange(step2, "clip-1", 500L, "Speed 2.00x", coalesceKey = "speed_clip-1")

        assertEquals(1, history.meta().undoCount)
        assertEquals("Speed 2.00x", history.meta().nextUndoLabel)

        // Single undo restores pre-gesture original (1.0x), not intermediate ticks
        val restored = history.undo(step3, "clip-1", 500L)!!
        assertEquals(1.0f, restored.project.clips.first().speed, 0.001f)

        // Single redo restores final 2.0x speed
        val redone = history.redo(restored.project, "clip-1", 500L)!!
        assertEquals(2.0f, redone.project.clips.first().speed, 0.001f)

        // After the coalesce window elapses, a new drag creates a separate undo entry
        now += 1_500L
        history.recordChange(step3, "clip-1", 500L, "Speed 0.50x", coalesceKey = "speed_clip-1")
        assertEquals(2, history.meta().undoCount)
    }

    @Test
    fun deleteLastClip_canBeUndoneAndRedoneCleanly() {
        val history = EditHistoryManager()
        val singleClipProject = baseProject()
        val emptyProject = singleClipProject.copy(clips = emptyList())

        history.recordChange(singleClipProject, "clip-1", 1_200L, "Delete clip")
        assertTrue(history.meta().canUndo)

        val restored = history.undo(emptyProject, null, 0L)!!
        assertEquals(1, restored.project.clips.size)
        assertEquals("clip-1", restored.selectedClipId)
        assertEquals(1_200L, restored.playheadMs)

        val deletedAgain = history.redo(restored.project, restored.selectedClipId, restored.playheadMs)!!
        assertTrue(deletedAgain.project.clips.isEmpty())
        assertNull(deletedAgain.selectedClipId)
    }

    @Test
    fun stackDepthIsBoundedAndClearEmptiesBothStacks() {
        var now = 1_000L
        val history = EditHistoryManager(maxStackSize = 3, coalesceWindowMs = 800L) { now }
        var project = baseProject()

        repeat(5) { idx ->
            now += 1_000L
            history.recordChange(project, "clip-1", idx * 100L, "Chroma step $idx")
            project = project.copy(
                clips = listOf(
                    project.clips.first().copy(
                        chromaKey = ChromaKeyConfig(enabled = true, sensitivity = 0.2f + idx * 0.1f)
                    )
                )
            )
        }

        assertEquals(3, history.meta().undoCount)
        assertEquals("Chroma step 4", history.meta().nextUndoLabel)

        history.undo(project, "clip-1", 500L)
        assertEquals(2, history.meta().undoCount)
        assertEquals(1, history.meta().redoCount)

        history.clear()
        assertFalse(history.meta().canUndo)
        assertFalse(history.meta().canRedo)
        assertEquals(0, history.meta().undoCount)
        assertEquals(0, history.meta().redoCount)
        assertTrue(history.meta().undoEntries.isEmpty())
        assertTrue(history.meta().redoEntries.isEmpty())
        assertNull(history.meta().nextUndoLabel)
        assertNull(history.meta().nextRedoLabel)
    }

    @Test
    fun splitTrimAndTransition_multiStepJumpUndoAndRedoRestoresExactTimelineState() {
        var now = 1_000L
        val history = EditHistoryManager(maxStackSize = 50, coalesceWindowMs = 800L) { now }

        val p0 = baseProject() // 1 clip [0..10_000]
        var current = p0
        var selClip: String? = "clip-1"
        var selTrans: String? = null
        var playhead = 4_000L

        // Step 1: Split clip at 4.0s
        history.recordChange(
            previousProject = current,
            previousSelectedClipId = selClip,
            previousPlayheadMs = playhead,
            actionLabel = "Split clip @ 4.0s",
            previousTransitionAfterClipId = selTrans,
            category = EditOperationCategory.SPLIT
        )
        val c1 = current.clips[0].copy(trimEndMs = 4_000L)
        val c2 = current.clips[0].copy(id = "clip-2", orderIndex = 1, trimStartMs = 4_000L, trimEndMs = 10_000L)
        current = current.copy(clips = listOf(c1, c2))
        selClip = "clip-2"

        // Step 2: Trim second clip to [4_500..9_000]
        now += 1_000L
        history.recordChange(
            previousProject = current,
            previousSelectedClipId = selClip,
            previousPlayheadMs = playhead,
            actionLabel = "Trim clip (4.5s–9.0s)",
            coalesceKey = "trim_clip-2",
            previousTransitionAfterClipId = selTrans,
            category = EditOperationCategory.TRIM
        )
        val c2Trimmed = c2.copy(trimStartMs = 4_500L, trimEndMs = 9_000L)
        current = current.copy(clips = listOf(c1, c2Trimmed))

        // Step 3: Apply Cross-Fade transition between clip-1 and clip-2
        now += 1_000L
        selTrans = "clip-1"
        history.recordChange(
            previousProject = current,
            previousSelectedClipId = selClip,
            previousPlayheadMs = playhead,
            actionLabel = "Transition Cross-Fade (0.8s)",
            previousTransitionAfterClipId = selTrans,
            category = EditOperationCategory.TRANSITION
        )
        val c1WithTrans = c1.copy(transitionOut = TransitionConfig(TransitionPreset.CROSS_FADE, 800L))
        current = current.copy(clips = listOf(c1WithTrans, c2Trimmed))

        // Verify exposed undo stack entries (most recent first) & categories
        val meta = history.meta()
        assertEquals(3, meta.undoEntries.size)
        assertEquals(EditOperationCategory.TRANSITION, meta.undoEntries[0].category)
        assertEquals(EditOperationCategory.TRIM, meta.undoEntries[1].category)
        assertEquals(EditOperationCategory.SPLIT, meta.undoEntries[2].category)

        // Multi-step jump back 3 steps -> reverts transition, trim, and split all at once
        val jumpedBack = history.jumpToUndoStep(
            stepsBack = 3,
            currentProject = current,
            currentSelectedClipId = selClip,
            currentPlayheadMs = playhead,
            currentTransitionAfterClipId = selTrans
        )!!
        assertEquals(1, jumpedBack.project.clips.size)
        assertEquals(10_000L, jumpedBack.project.clips[0].trimEndMs)
        assertEquals(TransitionPreset.NONE, jumpedBack.project.clips[0].transitionOut.preset)
        assertNull(jumpedBack.selectedTransitionAfterClipId)
        assertEquals(0, history.meta().undoCount)
        assertEquals(3, history.meta().redoCount)

        // Multi-step jump forward 2 steps -> reapplies split + trim, stops right before transition
        val jumpedForward = history.jumpToRedoStep(
            stepsForward = 2,
            currentProject = jumpedBack.project,
            currentSelectedClipId = jumpedBack.selectedClipId,
            currentPlayheadMs = jumpedBack.playheadMs,
            currentTransitionAfterClipId = jumpedBack.selectedTransitionAfterClipId
        )!!
        assertEquals(2, jumpedForward.project.clips.size)
        assertEquals(4_500L, jumpedForward.project.clips[1].trimStartMs)
        assertEquals(9_000L, jumpedForward.project.clips[1].trimEndMs)
        assertEquals(TransitionPreset.NONE, jumpedForward.project.clips[0].transitionOut.preset)
        assertEquals(2, history.meta().undoCount)
        assertEquals(1, history.meta().redoCount)

        // Final 1-step redo -> restores Cross-Fade transition & active junction
        val finalRedo = history.redo(
            currentProject = jumpedForward.project,
            currentSelectedClipId = jumpedForward.selectedClipId,
            currentPlayheadMs = jumpedForward.playheadMs,
            currentTransitionAfterClipId = jumpedForward.selectedTransitionAfterClipId
        )!!
        assertEquals(TransitionPreset.CROSS_FADE, finalRedo.project.clips[0].transitionOut.preset)
        assertEquals(800L, finalRedo.project.clips[0].transitionOut.durationMs)
        assertEquals("clip-1", finalRedo.selectedTransitionAfterClipId)
    }
}
