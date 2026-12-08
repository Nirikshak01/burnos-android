package com.burnos.app

import com.burnos.app.ui.renderer.UiAction
import org.junit.Assert.assertEquals
import org.junit.Test

class SmokeTest {
    @Test
    fun uiActionRefinePreservesPrompt() {
        val action = UiAction.Refine("make it 3 days")
        assertEquals("make it 3 days", action.prompt)
    }
}
