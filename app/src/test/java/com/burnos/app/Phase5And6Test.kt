package com.burnos.app

import com.burnos.app.data.schedule.ScheduleReminderScheduler
import com.burnos.app.domain.note.BlockType
import com.burnos.app.domain.note.NoteBlock
import com.burnos.app.domain.note.NoteHistoryManager
import com.burnos.app.domain.note.NoteMarkdownCodec
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase5And6Test {
    @Test
    fun markdownCodecRoundTripsHeadingsTodosCode() {
        val md = """
            # Study Plan
            - [ ] Review Room migrations
            - [x] Ship WorkManager reminders
            ```kotlin
            val x = 42
            ```
        """.trimIndent()
        val blocks = NoteMarkdownCodec.importMarkdown(md)
        assertEquals(4, blocks.size)
        assertEquals(BlockType.H1, blocks[0].type)
        assertEquals(BlockType.TODO, blocks[1].type)
        assertEquals(false, blocks[1].checked)
        assertEquals(BlockType.TODO, blocks[2].type)
        assertEquals(true, blocks[2].checked)
        assertEquals(BlockType.CODE, blocks[3].type)
        assertEquals("kotlin", blocks[3].language)

        val exported = NoteMarkdownCodec.exportMarkdown("Study Plan", blocks)
        assertTrue(exported.contains("- [x] Ship WorkManager reminders"))
        assertTrue(exported.contains("```kotlin"))
    }

    @Test
    fun noteHistoryUndoRedoRestoresDiff() {
        val history = NoteHistoryManager()
        val b1 = listOf(NoteBlock(id = "1", type = BlockType.PARAGRAPH, text = "First"))
        val b2 = listOf(NoteBlock(id = "1", type = BlockType.PARAGRAPH, text = "First edited"))
        history.record(b1, b2, coalesceKey = "k1", timestampMs = 100L)
        assertTrue(history.canUndo)

        val undone = history.undo(b2)
        assertNotNull(undone)
        assertEquals("First", undone!!.blocks.single().text)
        assertTrue(history.canRedo)

        val redone = history.redo(undone.blocks)
        assertNotNull(redone)
        assertEquals("First edited", redone!!.blocks.single().text)
    }

    @Test
    fun scheduleReminderDelayCalculation() {
        val zone = ZoneOffset.UTC
        val now = LocalDateTime.of(2026, 12, 9, 9, 0).toInstant(zone).toEpochMilli()
        val delay = ScheduleReminderScheduler.computeDelayMs("2026-12-09", "10:00", 15, now, zone)
        assertEquals(45L * 60_000L, delay)

        val past = ScheduleReminderScheduler.computeDelayMs("2026-12-09", "09:10", 15, now, zone)
        assertNull(past)
    }
}
