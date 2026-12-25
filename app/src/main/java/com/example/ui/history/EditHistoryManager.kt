package com.example.ui.history

import com.example.model.StudioProject
import java.util.UUID

/**
 * Categorizes timeline edits so the Undo/Redo history drawer can display clear
 * visual badges and icons for splits, trims, transitions, effects, audio, and clip ops.
 */
enum class EditOperationCategory(val label: String) {
    SPLIT("Split"),
    TRIM("Trim"),
    TRANSITION("Transition"),
    EFFECT("Effect"),
    AUDIO("Audio"),
    CLIP("Clip"),
    GENERAL("Edit");

    companion object {
        fun inferFromLabel(label: String): EditOperationCategory {
            val lower = label.lowercase()
            return when {
                lower.contains("split") -> SPLIT
                lower.contains("trim") -> TRIM
                lower.contains("transition") -> TRANSITION
                lower.contains("audio") || lower.contains("bgm") || lower.contains("vol") ||
                    lower.contains("mute") || lower.contains("fade") || lower.contains("duck") ||
                    lower.contains("keyframe") -> AUDIO
                lower.contains("filter") || lower.contains("effect") || lower.contains("chroma") ||
                    lower.contains("stabiliz") || lower.contains("horizon") || lower.contains("speed") -> EFFECT
                lower.contains("clip") || lower.contains("import") || lower.contains("title") ||
                    lower.contains("aspect") -> CLIP
                else -> GENERAL
            }
        }
    }
}

/**
 * Immutable snapshot of editor state captured before a timeline operation so it can be
 * restored cleanly during Undo/Redo transitions.
 */
data class HistorySnapshot(
    val id: String = UUID.randomUUID().toString(),
    val project: StudioProject,
    val selectedClipId: String?,
    val selectedTransitionAfterClipId: String? = null,
    val playheadMs: Long,
    val actionLabel: String,
    val category: EditOperationCategory = EditOperationCategory.inferFromLabel(actionLabel),
    val coalesceKey: String? = null,
    val timestampMs: Long = 0L
)

/**
 * Lightweight UI descriptor for an entry in the Undo or Redo stack.
 */
data class HistoryEntrySummary(
    val id: String,
    val actionLabel: String,
    val category: EditOperationCategory,
    val playheadMs: Long,
    val timestampMs: Long
)

/**
 * Read-only summary exposed to the UI for enabling/disabling Undo & Redo controls,
 * presenting descriptive accessibility labels, and populating the Edit History drawer.
 */
data class HistoryMeta(
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val undoCount: Int = 0,
    val redoCount: Int = 0,
    val nextUndoLabel: String? = null,
    val nextRedoLabel: String? = null,
    val undoEntries: List<HistoryEntrySummary> = emptyList(),
    val redoEntries: List<HistoryEntrySummary> = emptyList()
)

/**
 * Dual-stack Undo/Redo state manager for non-linear video timeline operations
 * (splits, trims, transitions, speed ramps, stabilization, filters, effects, chroma key,
 * audio volume keyframing, and clip edits).
 *
 * Supports bounded history depth, time-windowed coalescing for continuous slider drags,
 * and multi-step jump-to-state navigation across both Undo and Redo stacks.
 */
class EditHistoryManager(
    private val maxStackSize: Int = 50,
    private val coalesceWindowMs: Long = 800L,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val undoStack = ArrayDeque<HistorySnapshot>()
    private val redoStack = ArrayDeque<HistorySnapshot>()

    fun recordChange(
        previousProject: StudioProject,
        previousSelectedClipId: String?,
        previousPlayheadMs: Long,
        actionLabel: String,
        coalesceKey: String? = null,
        previousTransitionAfterClipId: String? = null,
        category: EditOperationCategory = EditOperationCategory.inferFromLabel(actionLabel)
    ) {
        val now = clockMs()
        val hadRedo = redoStack.isNotEmpty()
        redoStack.clear()

        if (!hadRedo && coalesceKey != null && undoStack.isNotEmpty()) {
            val top = undoStack.last()
            if (top.coalesceKey == coalesceKey && (now - top.timestampMs) <= coalesceWindowMs) {
                // Keep the original pre-gesture snapshot intact; refresh timestamp & label
                undoStack[undoStack.lastIndex] = top.copy(
                    actionLabel = actionLabel,
                    category = category,
                    timestampMs = now
                )
                return
            }
        }

        undoStack.addLast(
            HistorySnapshot(
                project = previousProject,
                selectedClipId = previousSelectedClipId,
                selectedTransitionAfterClipId = previousTransitionAfterClipId,
                playheadMs = previousPlayheadMs,
                actionLabel = actionLabel,
                category = category,
                coalesceKey = coalesceKey,
                timestampMs = now
            )
        )
        while (undoStack.size > maxStackSize) {
            undoStack.removeFirst()
        }
    }

    fun undo(
        currentProject: StudioProject,
        currentSelectedClipId: String?,
        currentPlayheadMs: Long,
        currentTransitionAfterClipId: String? = null
    ): HistorySnapshot? {
        val previous = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(
            HistorySnapshot(
                project = currentProject,
                selectedClipId = currentSelectedClipId,
                selectedTransitionAfterClipId = currentTransitionAfterClipId,
                playheadMs = currentPlayheadMs,
                actionLabel = previous.actionLabel,
                category = previous.category,
                coalesceKey = null,
                timestampMs = clockMs()
            )
        )
        while (redoStack.size > maxStackSize) {
            redoStack.removeFirst()
        }
        return previous
    }

    fun redo(
        currentProject: StudioProject,
        currentSelectedClipId: String?,
        currentPlayheadMs: Long,
        currentTransitionAfterClipId: String? = null
    ): HistorySnapshot? {
        val next = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(
            HistorySnapshot(
                project = currentProject,
                selectedClipId = currentSelectedClipId,
                selectedTransitionAfterClipId = currentTransitionAfterClipId,
                playheadMs = currentPlayheadMs,
                actionLabel = next.actionLabel,
                category = next.category,
                coalesceKey = null,
                timestampMs = clockMs()
            )
        )
        while (undoStack.size > maxStackSize) {
            undoStack.removeFirst()
        }
        return next
    }

    /**
     * Reverts [stepsBack] sequential operations (>= 1) in a single atomic jump,
     * pushing every intermediate state cleanly onto the Redo stack.
     */
    fun jumpToUndoStep(
        stepsBack: Int,
        currentProject: StudioProject,
        currentSelectedClipId: String?,
        currentPlayheadMs: Long,
        currentTransitionAfterClipId: String? = null
    ): HistorySnapshot? {
        val count = stepsBack.coerceIn(0, undoStack.size)
        if (count <= 0) return null
        var proj = currentProject
        var selClip = currentSelectedClipId
        var playhead = currentPlayheadMs
        var selTrans = currentTransitionAfterClipId
        var lastRestored: HistorySnapshot? = null
        repeat(count) {
            val restored = undo(proj, selClip, playhead, selTrans) ?: return lastRestored
            lastRestored = restored
            proj = restored.project
            selClip = restored.selectedClipId
            playhead = restored.playheadMs
            selTrans = restored.selectedTransitionAfterClipId
        }
        return lastRestored
    }

    /**
     * Reapplies [stepsForward] sequential operations (>= 1) from the Redo stack in a single jump.
     */
    fun jumpToRedoStep(
        stepsForward: Int,
        currentProject: StudioProject,
        currentSelectedClipId: String?,
        currentPlayheadMs: Long,
        currentTransitionAfterClipId: String? = null
    ): HistorySnapshot? {
        val count = stepsForward.coerceIn(0, redoStack.size)
        if (count <= 0) return null
        var proj = currentProject
        var selClip = currentSelectedClipId
        var playhead = currentPlayheadMs
        var selTrans = currentTransitionAfterClipId
        var lastRestored: HistorySnapshot? = null
        repeat(count) {
            val restored = redo(proj, selClip, playhead, selTrans) ?: return lastRestored
            lastRestored = restored
            proj = restored.project
            selClip = restored.selectedClipId
            playhead = restored.playheadMs
            selTrans = restored.selectedTransitionAfterClipId
        }
        return lastRestored
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    fun meta(): HistoryMeta = HistoryMeta(
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
        undoCount = undoStack.size,
        redoCount = redoStack.size,
        nextUndoLabel = undoStack.lastOrNull()?.actionLabel,
        nextRedoLabel = redoStack.lastOrNull()?.actionLabel,
        undoEntries = undoStack.asReversed().map { it.toSummary() },
        redoEntries = redoStack.asReversed().map { it.toSummary() }
    )

    private fun HistorySnapshot.toSummary(): HistoryEntrySummary = HistoryEntrySummary(
        id = id,
        actionLabel = actionLabel,
        category = category,
        playheadMs = playheadMs,
        timestampMs = timestampMs
    )
}
