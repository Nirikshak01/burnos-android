package com.burnos.app

import com.burnos.app.data.llm.SseEvent
import com.burnos.app.data.llm.SseParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SseParserTest {
    @Test
    fun parsesContentDeltaChunk() {
        val line = """data: {"choices":[{"delta":{"content":"root = Stack([hdr])"}}]}"""
        val event = SseParser.parseLine(line)
        assertEquals(SseEvent.Delta("root = Stack([hdr])"), event)
    }

    @Test
    fun parsesDoneMarker() {
        assertEquals(SseEvent.Done, SseParser.parseLine("data: [DONE]\r"))
    }

    @Test
    fun parsesInStreamGatewayRefusal() {
        val line = """data: {"error":{"message":"Free model allowance reached until 18:00 UTC.","type":"promotion_blocked","code":429}}"""
        val event = SseParser.parseLine(line)
        assertTrue(event is SseEvent.Failure)
        val fail = event as SseEvent.Failure
        assertEquals("promotion_blocked", fail.errorType)
        assertEquals(429, fail.statusCode)
        assertTrue(fail.message.contains("Free model allowance reached"))
    }

    @Test
    fun survivesMalformedJsonAndComments() {
        assertEquals(SseEvent.Ignore, SseParser.parseLine(": keepalive"))
        assertEquals(SseEvent.Ignore, SseParser.parseLine("data: {broken_json"))
        assertEquals(SseEvent.Ignore, SseParser.parseLine(""))
    }

    @Test
    fun stripsMarkdownCodeFences() {
        val raw = """
            ```openui
            root = Stack([hdr])
            hdr = Header("Hello")
            ```
        """.trimIndent()
        val stripped = SseParser.stripMarkdownFences(raw)
        assertEquals("root = Stack([hdr])\nhdr = Header(\"Hello\")", stripped)
    }

    @Test
    fun extractsNarrativePreambleAndFencedOpenUi() {
        val raw = """
            Here is your note card.
            ```openui
            root = Stack([hdr, note])
            hdr = Header("Quick Note")
            note = NoteCard("n1", "Ideas", "Ship v0.3.0")
            ```
        """.trimIndent()
        val parsed = SseParser.extractOpenUiAndNarrative(raw)
        assertEquals("Here is your note card.", parsed.narrativePreamble)
        assertTrue(parsed.openUiProgram.startsWith("root = Stack([hdr, note])"))
    }

    @Test
    fun parsesNonStreamingJsonCompletion() {
        val raw = """{"choices":[{"message":{"content":"root = Stack([hdr])"}}]}"""
        val event = SseParser.parseNonStreamingJson(raw)
        assertEquals(SseEvent.Delta("root = Stack([hdr])"), event)
    }

    @Test
    fun proseWithEqualsSignBeforeRootStaysNarrative() {
        val raw = """
            Here is your study plan.
            Your score = 9/10 is only the teaser.
            root = Stack([hdr])
            hdr = Header("Study Plan")
        """.trimIndent()

        val parsed = SseParser.extractOpenUiAndNarrative(raw)

        assertEquals(
            "Here is your study plan.\nYour score = 9/10 is only the teaser.",
            parsed.narrativePreamble,
        )
        assertTrue(parsed.openUiProgram.startsWith("root = Stack([hdr])"))
        assertTrue(parsed.openUiProgram.contains("hdr = Header(\"Study Plan\")"))
    }

    @Test
    fun proseOnlyWithEqualsSignDoesNotBecomeOpenUiProgram() {
        val raw = "Your score = 9/10. Great job!"
        val parsed = SseParser.extractOpenUiAndNarrative(raw)

        assertEquals(raw, parsed.narrativePreamble)
        assertEquals("", parsed.openUiProgram)
    }

    @Test
    fun fencedOutputWithoutRootBecomesNarrativeNotInvalidProgram() {
        val raw = """
            ```openui
            Your score = 9/10
            ```
        """.trimIndent()

        val parsed = SseParser.extractOpenUiAndNarrative(raw)

        assertEquals("Your score = 9/10", parsed.narrativePreamble)
        assertEquals("", parsed.openUiProgram)
    }

    @Test
    fun fencedRootProgramAndPreambleAreSeparated() {
        val raw = """
            Here is your plan.
            ```openui
            root = Stack([hdr])
            hdr = Header("Goa Weekend")
            ```
        """.trimIndent()

        val parsed = SseParser.extractOpenUiAndNarrative(raw)

        assertEquals("Here is your plan.", parsed.narrativePreamble)
        assertEquals("root = Stack([hdr])\nhdr = Header(\"Goa Weekend\")", parsed.openUiProgram)
    }
}
