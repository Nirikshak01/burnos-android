package com.burnos.app.data.db

data class SessionRetentionRow(
    val id: String,
    val isSaved: Boolean,
    val updatedAtMs: Long,
)

/**
 * Computes session IDs to prune: saved sessions are never pruned, and at most
 * [maxUnsaved] most-recently-updated unsaved sessions are retained.
 */
object SessionPruner {
    const val MAX_UNSAVED_SESSIONS = 50

    fun computeIdsToDelete(
        rows: List<SessionRetentionRow>,
        maxUnsaved: Int = MAX_UNSAVED_SESSIONS,
    ): List<String> {
        val unsavedSorted = rows
            .filter { !it.isSaved }
            .sortedByDescending { it.updatedAtMs }
        if (unsavedSorted.size <= maxUnsaved) return emptyList()
        return unsavedSorted.drop(maxUnsaved).map { it.id }
    }
}
