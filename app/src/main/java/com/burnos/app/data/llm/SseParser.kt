package com.burnos.app.data.llm

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

sealed interface SseEvent {
    data class Delta(val text: String) : SseEvent
    data object Done : SseEvent
    data class Failure(
        val message: String,
        val errorType: String? = null,
        val statusCode: Int? = null,
    ) : SseEvent
    data object Ignore : SseEvent
}

data class ParsedAssistantOutput(
    val narrativePreamble: String,
    val openUiProgram: String,
)

object SseParser {
    private val json = Json { ignoreUnknownKeys = true }
    private val openUiRootRegex = Regex("""^root\s*=\s*\S+.*""")

    private fun isOpenUiRootLine(line: String): Boolean =
        openUiRootRegex.matches(line.trimStart())

    fun parseLine(rawLine: String): SseEvent {
        val line = rawLine.trimEnd('\r')
        if (line.isBlank() || line.startsWith(":")) return SseEvent.Ignore
        if (!line.startsWith("data:")) return SseEvent.Ignore
        val payload = line.removePrefix("data:").trim()
        if (payload.isEmpty()) return SseEvent.Ignore
        if (payload == "[DONE]") return SseEvent.Done

        return runCatching {
            val obj = json.parseToJsonElement(payload).jsonObject
            val errObj = obj["error"] as? JsonObject
            if (errObj != null) {
                val msg = errObj["message"]?.jsonPrimitive?.contentOrNull ?: "Stream refused by provider."
                val type = errObj["type"]?.jsonPrimitive?.contentOrNull
                val code = errObj["code"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
                return SseEvent.Failure(
                    message = formatProviderError(code, type, msg),
                    errorType = type,
                    statusCode = code,
                )
            }
            val choices = obj["choices"]?.jsonArray
            val firstChoice = choices?.firstOrNull()?.jsonObject
            val delta = firstChoice?.get("delta")?.jsonObject
            val content = delta?.get("content")?.jsonPrimitive?.contentOrNull
                ?: firstChoice?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
            if (!content.isNullOrEmpty()) {
                SseEvent.Delta(content)
            } else {
                SseEvent.Ignore
            }
        }.getOrElse {
            SseEvent.Ignore
        }
    }

    fun parseNonStreamingJson(rawBody: String): SseEvent {
        return runCatching {
            val obj = json.parseToJsonElement(rawBody).jsonObject
            val errObj = obj["error"] as? JsonObject
            if (errObj != null) {
                val msg = errObj["message"]?.jsonPrimitive?.contentOrNull ?: "Request refused by provider."
                val type = errObj["type"]?.jsonPrimitive?.contentOrNull
                val code = errObj["code"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
                return SseEvent.Failure(
                    message = formatProviderError(code, type, msg),
                    errorType = type,
                    statusCode = code,
                )
            }
            val content = obj["choices"]?.jsonArray
                ?.firstOrNull()?.jsonObject
                ?.get("message")?.jsonObject
                ?.get("content")?.jsonPrimitive?.contentOrNull
            if (!content.isNullOrBlank()) {
                SseEvent.Delta(content)
            } else {
                SseEvent.Failure("Empty completion returned by provider.")
            }
        }.getOrElse {
            SseEvent.Failure("Unexpected non-streaming response from provider.")
        }
    }

    fun parseHttpErrorBody(statusCode: Int, rawBody: String): SseEvent.Failure {
        val parsed = runCatching {
            val obj = json.parseToJsonElement(rawBody).jsonObject
            val err = obj["error"] as? JsonObject
            val type = err?.get("type")?.jsonPrimitive?.contentOrNull
            val msg = err?.get("message")?.jsonPrimitive?.contentOrNull
            type to msg
        }.getOrNull()
        val type = parsed?.first
        val msg = parsed?.second?.takeIf { it.isNotBlank() } ?: "HTTP $statusCode from provider."
        return SseEvent.Failure(
            message = formatProviderError(statusCode, type, msg),
            errorType = type,
            statusCode = statusCode,
        )
    }

    fun formatProviderError(statusCode: Int?, type: String?, message: String): String {
        val advice = when {
            type == "invalid_api_key" || type == "authentication_error" || type == "permission_error" || statusCode == 401 || statusCode == 403 ->
                "Check or replace your API key in Settings."
            type == "promotion_blocked" ->
                "Free-model allowance reached. Wait for reset or switch model / BYOK in Settings."
            type == "limit_exceeded" || type == "insufficient_balance" || type == "org_blocked" || statusCode == 429 ->
                "Rate or quota limit reached. Check your provider console or retry shortly."
            type?.startsWith("byok_") == true ->
                "Check your provider BYOK credentials and billing."
            statusCode != null && statusCode >= 500 ->
                "Provider server error. Tap Retry to try again."
            else -> null
        }
        return if (advice != null && !message.contains(advice, ignoreCase = true)) {
            "$message\n$advice"
        } else {
            message
        }
    }

    fun stripMarkdownFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return raw
        val lines = raw.lines()
        if (lines.isEmpty()) return raw
        val withoutFirst = if (lines.first().trimStart().startsWith("```")) lines.drop(1) else lines
        val withoutLast = if (withoutFirst.isNotEmpty() && withoutFirst.last().trim() == "```") {
            withoutFirst.dropLast(1)
        } else {
            withoutFirst
        }
        return withoutLast.joinToString("\n")
    }

    /**
     * Separates optional plain-text preamble emitted by custom models from the OpenUI Lang program
     * (whether fenced or unfenced) so prose never corrupts OpenUIView parsing.
     *
     * Only a real `root = ...` statement can start an OpenUI program. Prose such as
     * `Your score = 9/10` remains narrative text instead of being parsed as OpenUI Lang.
     */
    fun extractOpenUiAndNarrative(raw: String): ParsedAssistantOutput {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ParsedAssistantOutput(narrativePreamble = "", openUiProgram = "")

        val lines = raw.lines()
        val firstFenceIdx = lines.indexOfFirst { it.trimStart().startsWith("```") }
        val firstProgramIdx = lines.indexOfFirst { isOpenUiRootLine(it) }

        if (firstFenceIdx >= 0 && (firstProgramIdx < 0 || firstFenceIdx <= firstProgramIdx)) {
            val afterOpening = lines.drop(firstFenceIdx + 1)
            val closingFenceIdx = afterOpening.indexOfFirst { it.trim() == "```" }
            val fencedLines = if (closingFenceIdx >= 0) afterOpening.take(closingFenceIdx) else afterOpening

            if (fencedLines.none { isOpenUiRootLine(it) }) {
                return ParsedAssistantOutput(
                    narrativePreamble = stripMarkdownFences(trimmed).trim(),
                    openUiProgram = "",
                )
            }

            return ParsedAssistantOutput(
                narrativePreamble = lines.take(firstFenceIdx).joinToString("\n").trim(),
                openUiProgram = fencedLines.joinToString("\n").trim(),
            )
        }

        if (firstProgramIdx >= 0) {
            val preamble = lines.take(firstProgramIdx).joinToString("\n").trim()
            val program = lines.drop(firstProgramIdx)
                .filterNot { it.trim().startsWith("```") }
                .joinToString("\n")
                .trim()
            return ParsedAssistantOutput(
                narrativePreamble = preamble,
                openUiProgram = program,
            )
        }

        return ParsedAssistantOutput(
            narrativePreamble = trimmed,
            openUiProgram = "",
        )
    }
}
