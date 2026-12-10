package com.burnos.app

import com.burnos.app.data.llm.ChatRequestMessage
import com.burnos.app.data.llm.OpenAiRequestPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenAiRequestPlannerTest {
    @Test
    fun buildsSystemOriginalAssistantAndRefinementMessagesInOrder() {
        val messages = OpenAiRequestPlanner.buildMessages(
            systemPrompt = "You are BurnOS.",
            userPrompt = "make this 3 days",
            previousPrompt = "plan a Goa trip",
            previousOpenUiSource = "root = Stack([hdr])",
        )

        assertEquals(
            listOf("system", "user", "assistant", "user"),
            messages.map { it.role },
        )
        assertEquals("You are BurnOS.", messages[0].content)
        assertEquals("plan a Goa trip", messages[1].content)
        assertEquals("root = Stack([hdr])", messages[2].content)
        assertEquals("make this 3 days", messages[3].content)
    }

    @Test
    fun doesNotDuplicateOriginalPromptWhenRefinementTextIsTheSame() {
        val messages = OpenAiRequestPlanner.buildMessages(
            systemPrompt = "You are BurnOS.",
            userPrompt = "make this 3 days",
            previousPrompt = "Make This 3 Days",
            previousOpenUiSource = "root = Stack([hdr])",
        )

        assertEquals(
            listOf("system", "assistant", "user"),
            messages.map { it.role },
        )
        assertEquals(1, messages.count { it.content == "make this 3 days" })
    }

    @Test
    fun omitsAssistantTurnWhenThereIsNoPreviousOpenUiProgram() {
        val messages = OpenAiRequestPlanner.buildMessages(
            systemPrompt = "You are BurnOS.",
            userPrompt = "new prompt",
            previousPrompt = "earlier prompt",
            previousOpenUiSource = "   ",
        )

        assertEquals(
            listOf("system", "user", "user"),
            messages.map { it.role },
        )
        assertFalse(messages.any { it.role == "assistant" })
    }

    @Test
    fun rejectsBlankPromptsAndBlankSystemPrompt() {
        listOf(
            Triple("system", "", ""),
            Triple("user", "system", "   "),
        ).forEach { (_, systemPrompt, userPrompt) ->
            val error = runCatching {
                OpenAiRequestPlanner.buildMessages(
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                )
            }.exceptionOrNull()

            assertTrue("Expected rejection for system='$systemPrompt', user='$userPrompt'", error is IllegalArgumentException)
        }
    }

    @Test
    fun normalizesHttpsBaseUrlAndRemovesTrailingSlash() {
        val result = OpenAiRequestPlanner.normalizeBaseUrl("  https://api.thesys.dev/v1/  ")

        assertTrue(result.isSuccess)
        assertEquals("https://api.thesys.dev/v1", result.getOrNull())
    }

    @Test
    fun rejectsNonHttpsAndInvalidBaseUrls() {
        val httpError = OpenAiRequestPlanner.normalizeBaseUrl("http://api.thesys.dev/v1").exceptionOrNull()
        val blankError = OpenAiRequestPlanner.normalizeBaseUrl("   ").exceptionOrNull()
        val malformedError = OpenAiRequestPlanner.normalizeBaseUrl("api.thesys.dev/v1").exceptionOrNull()

        assertTrue(httpError is IllegalArgumentException)
        assertTrue(httpError!!.message!!.contains("HTTPS"))
        assertTrue(blankError is IllegalArgumentException)
        assertTrue(malformedError is IllegalArgumentException)
    }

    @Test
    fun rejectsBaseUrlsWithSpacesOrQueryStrings() {
        listOf("https://api thesys.dev/v1", "https://api.thesys.dev/v1?key=abc").forEach { rawUrl ->
            val error = OpenAiRequestPlanner.normalizeBaseUrl(rawUrl).exceptionOrNull()
            assertTrue("Expected rejection for $rawUrl", error is IllegalArgumentException)
        }
    }

    @Test
    fun buildMessagesUsesTrimmedSystemPrompt() {
        val messages: List<ChatRequestMessage> = OpenAiRequestPlanner.buildMessages(
            systemPrompt = "  You are BurnOS.  ",
            userPrompt = "  hello  ",
        )

        assertEquals("You are BurnOS.", messages.first().content)
        assertEquals("hello", messages.last().content)
    }
}
</content>