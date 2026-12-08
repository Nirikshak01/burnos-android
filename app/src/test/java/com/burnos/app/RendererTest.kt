package com.burnos.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burnos.app.ui.renderer.OfficialOpenUiRenderer
import com.burnos.app.ui.theme.BurnOsTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h1600dp")
class RendererTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun rendersNarrativePreambleAndOpenUiCardsCleanly() {
        val reports = mutableListOf<List<String>>()
        val program = """
            Here is your quick note.
            ```openui
            root = Stack([hdr, note])
            hdr = Header("Quick Note", "Saved in Room", "NOTES")
            note = NoteCard("n1", "Ideas", "Ship BurnOS v0.3.0", "DEV", true)
            ```
        """.trimIndent()

        rule.setContent {
            BurnOsTheme(darkMode = false) {
                OfficialOpenUiRenderer().Render(
                    sessionKey = "test_note",
                    program = program,
                    isStreaming = false,
                    savedOpenUiStateJson = null,
                    onErrorsChanged = { reports += it },
                )
            }
        }
        rule.waitUntil(5_000) { reports.isNotEmpty() }
        rule.onNodeWithText("Here is your quick note.").assertIsDisplayed()
        rule.onNodeWithText("Quick Note").assertIsDisplayed()
        rule.onNodeWithText("Ideas").assertIsDisplayed()
        assertTrue("Expected zero OpenUI errors, got $reports", reports.last().isEmpty())
    }
}
