package com.burnos.app

import com.burnos.app.data.db.SessionPruner
import com.burnos.app.data.db.SessionRetentionRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionPrunerTest {
    @Test
    fun keepsSavedAndLatestFiftyUnsaved() {
        val savedRows = (1..5).map { idx ->
            SessionRetentionRow(id = "saved_$idx", isSaved = true, updatedAtMs = idx.toLong())
        }
        val unsavedRows = (1..60).map { idx ->
            SessionRetentionRow(id = "unsaved_$idx", isSaved = false, updatedAtMs = (1000 + idx).toLong())
        }

        val toDelete = SessionPruner.computeIdsToDelete(savedRows + unsavedRows, maxUnsaved = 50)
        assertEquals(10, toDelete.size)
        for (idx in 1..5) {
            assertFalse(toDelete.contains("saved_$idx"))
        }
        for (idx in 1..10) {
            assertTrue(toDelete.contains("unsaved_$idx"))
        }
        for (idx in 11..60) {
            assertFalse(toDelete.contains("unsaved_$idx"))
        }
    }
}
