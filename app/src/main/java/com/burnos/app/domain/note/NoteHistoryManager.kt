package com.burnos.app.domain.note

/**
 * Session-scoped block-diff Undo/Redo history manager ported from Nirikshak01/Ekagra.
 */
data class NoteHistoryTransition(
    val blocks: List<NoteBlock>,
    val focusBlockId: String?,
)

data class NoteHistoryEntry(
    val prefixCount: Int,
    val suffixCount: Int,
    val removedSlice: List<NoteBlock>,
    val insertedSlice: List<NoteBlock>,
    val focusBeforeBlockId: String?,
    val focusAfterBlockId: String?,
    val coalesceKey: String?,
    val lastTimestampMs: Long,
) {
    fun applyUndo(currentBlocks: List<NoteBlock>): List<NoteBlock> {
        val out = ArrayList<NoteBlock>(prefixCount + removedSlice.size + suffixCount)
        if (prefixCount > 0) out.addAll(currentBlocks.subList(0, prefixCount.coerceAtMost(currentBlocks.size)))
        out.addAll(removedSlice)
        if (suffixCount > 0) {
            val start = (currentBlocks.size - suffixCount).coerceAtLeast(0)
            out.addAll(currentBlocks.subList(start, currentBlocks.size))
        }
        return out
    }

    fun applyRedo(currentBlocks: List<NoteBlock>): List<NoteBlock> {
        val out = ArrayList<NoteBlock>(prefixCount + insertedSlice.size + suffixCount)
        if (prefixCount > 0) out.addAll(currentBlocks.subList(0, prefixCount.coerceAtMost(currentBlocks.size)))
        out.addAll(insertedSlice)
        if (suffixCount > 0) {
            val start = (currentBlocks.size - suffixCount).coerceAtLeast(0)
            out.addAll(currentBlocks.subList(start, currentBlocks.size))
        }
        return out
    }
}

class NoteHistoryManager(
    private val maxSteps: Int = 100,
    private val coalesceWindowMs: Long = 1_000L,
) {
    private val undoStack = ArrayDeque<NoteHistoryEntry>()
    private val redoStack = ArrayDeque<NoteHistoryEntry>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    fun record(
        beforeBlocks: List<NoteBlock>,
        afterBlocks: List<NoteBlock>,
        focusBeforeBlockId: String? = null,
        focusAfterBlockId: String? = null,
        coalesceKey: String? = null,
        timestampMs: Long = System.currentTimeMillis(),
    ) {
        if (beforeBlocks == afterBlocks) return
        val minLen = minOf(beforeBlocks.size, afterBlocks.size)
        var prefix = 0
        while (prefix < minLen && beforeBlocks[prefix] == afterBlocks[prefix]) prefix++
        var suffix = 0
        val maxSuffix = minLen - prefix
        while (
            suffix < maxSuffix &&
            beforeBlocks[beforeBlocks.size - 1 - suffix] == afterBlocks[afterBlocks.size - 1 - suffix]
        ) {
            suffix++
        }
        val removed = beforeBlocks.subList(prefix, beforeBlocks.size - suffix).toList()
        val inserted = afterBlocks.subList(prefix, afterBlocks.size - suffix).toList()
        if (removed.isEmpty() && inserted.isEmpty()) return

        redoStack.clear()
        val top = undoStack.lastOrNull()
        if (
            top != null &&
            coalesceKey != null &&
            top.coalesceKey == coalesceKey &&
            (timestampMs - top.lastTimestampMs) in 0L..coalesceWindowMs &&
            top.prefixCount == prefix &&
            top.suffixCount == suffix &&
            top.insertedSlice == removed
        ) {
            undoStack[undoStack.lastIndex] = top.copy(
                insertedSlice = inserted,
                focusAfterBlockId = focusAfterBlockId,
                lastTimestampMs = timestampMs,
            )
            return
        }

        if (undoStack.size >= maxSteps) undoStack.removeFirst()
        undoStack.addLast(
            NoteHistoryEntry(
                prefixCount = prefix,
                suffixCount = suffix,
                removedSlice = removed,
                insertedSlice = inserted,
                focusBeforeBlockId = focusBeforeBlockId,
                focusAfterBlockId = focusAfterBlockId,
                coalesceKey = coalesceKey,
                lastTimestampMs = timestampMs,
            )
        )
    }

    fun undo(currentBlocks: List<NoteBlock>): NoteHistoryTransition? {
        val entry = undoStack.removeLastOrNull() ?: return null
        val restored = entry.applyUndo(currentBlocks)
        redoStack.addLast(entry)
        return NoteHistoryTransition(restored, entry.focusBeforeBlockId)
    }

    fun redo(currentBlocks: List<NoteBlock>): NoteHistoryTransition? {
        val entry = redoStack.removeLastOrNull() ?: return null
        val restored = entry.applyRedo(currentBlocks)
        undoStack.addLast(entry)
        return NoteHistoryTransition(restored, entry.focusAfterBlockId)
    }
}
