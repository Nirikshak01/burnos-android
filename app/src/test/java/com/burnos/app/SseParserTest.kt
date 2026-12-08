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
}
