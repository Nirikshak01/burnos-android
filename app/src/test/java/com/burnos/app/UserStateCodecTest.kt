package com.burnos.app

import com.burnos.app.data.db.UserStateCodec
import com.burnos.app.ui.openui.MiniAppUserState
import com.burnos.app.ui.openui.PersistedChecklistItem
import com.burnos.app.ui.openui.PersistedNote
import org.junit.Assert.assertEquals
import org.junit.Test

class UserStateCodecTest {
    @Test
    fun roundTripsChecklistsAndNotes() {
        val original = MiniAppUserState(
            checklists = mapOf(
                "os_exam" to listOf(
                    PersistedChecklistItem("1", "CPU Scheduling", true),
                    PersistedChecklistItem("2", "Deadlock", false),
                )
            ),
            notes = mapOf(
                "n1" to PersistedNote("n1", "EAT", "TLB + Mem")
            ),
            toggles = mapOf("compact" to true),
        )
        val encoded = UserStateCodec.encode(original)
        val decoded = UserStateCodec.decode(encoded)
        assertEquals(original, decoded)
    }
}
