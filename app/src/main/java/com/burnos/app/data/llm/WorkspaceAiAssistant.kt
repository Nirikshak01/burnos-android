package com.burnos.app.data.llm

import com.burnos.app.data.prefs.SettingsRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class AiTodoDraft(val title: String, val dueDateIso: String? = null)
data class AiEventDraft(val title: String, val dateIso: String, val timeHm: String, val notes: String = "")
data class AiProjectDraft(val name: String, val description: String = "")
data class AiNoteDraft(val title: String, val type: String, val tags: List<String>, val markdown: String)

/**
 * Uses the configured OpenAI-compatible LLM (via OpenAiSseClient) to convert natural-language
 * commands on To-do, Schedule, Projects, and Notes pages into structured Room mutations.
 */
class WorkspaceAiAssistant(
    private val sseClient: OpenAiSseClient,
    private val settingsRepository: SettingsRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun generateTodos(prompt: String): Result<List<AiTodoDraft>> = runJsonPrompt(
        systemPrompt = """
            Today is ${LocalDate.now()}.
            Convert the user's request into a JSON object with a "items" array of to-dos.
            Schema: {"items":[{"title":"string","dueDate":"YYYY-MM-DD or null"}]}
            Output raw JSON only, no markdown fences or extra text.
        """.trimIndent(),
        userPrompt = prompt,
    ).mapCatching { obj ->
        val arr = obj["items"]?.jsonArray ?: error("Missing items array in model response.")
        arr.mapNotNull { el ->
            val item = el.jsonObject
            val title = item["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (title.isEmpty()) null
            else AiTodoDraft(
                title = title,
                dueDateIso = item["dueDate"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() && it != "null" },
            )
        }
    }

    suspend fun generateScheduleEvents(prompt: String, selectedDateIso: String): Result<List<AiEventDraft>> = runJsonPrompt(
        systemPrompt = """
            Today is ${LocalDate.now()}. The user is currently viewing date $selectedDateIso.
            Convert the user's request into calendar agenda events as JSON.
            Schema: {"events":[{"title":"string","date":"YYYY-MM-DD","time":"HH:mm","notes":"string"}]}
            Use 24-hour HH:mm time (e.g. "09:30", "14:00"). Output raw JSON only.
        """.trimIndent(),
        userPrompt = prompt,
    ).mapCatching { obj ->
        val arr = obj["events"]?.jsonArray ?: error("Missing events array in model response.")
        arr.mapNotNull { el ->
            val item = el.jsonObject
            val title = item["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (title.isEmpty()) null
            else AiEventDraft(
                title = title,
                dateIso = item["date"]?.jsonPrimitive?.contentOrNull?.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
                    ?: selectedDateIso,
                timeHm = item["time"]?.jsonPrimitive?.contentOrNull?.takeIf { it.matches(Regex("\\d{2}:\\d{2}")) }
                    ?: "09:00",
                notes = item["notes"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            )
        }
    }

    suspend fun generateProject(prompt: String): Result<AiProjectDraft> = runJsonPrompt(
        systemPrompt = """
            Convert the user's request into a BurnOS project workspace JSON object.
            Schema: {"name":"short project title","description":"concise 1-2 sentence summary"}
            Output raw JSON only.
        """.trimIndent(),
        userPrompt = prompt,
    ).mapCatching { obj ->
        val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (name.isEmpty()) error("Model returned an empty project name.")
        AiProjectDraft(
            name = name,
            description = obj["description"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
        )
    }

    suspend fun generateNote(prompt: String): Result<AiNoteDraft> = runJsonPrompt(
        systemPrompt = """
            Today is ${LocalDate.now()}.
            Create a structured note from the user's prompt as JSON.
            Schema: {"title":"string","type":"NOTE|CHECKLIST|JOURNAL","tags":["tag"],"markdown":"markdown body with # headings, - bullets, or - [ ] checklist items"}
            Output raw JSON only.
        """.trimIndent(),
        userPrompt = prompt,
    ).mapCatching { obj ->
        val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifEmpty { "Untitled Note" }
        val type = obj["type"]?.jsonPrimitive?.contentOrNull?.uppercase()?.takeIf {
            it in setOf("NOTE", "CHECKLIST", "JOURNAL")
        } ?: "NOTE"
        val tags = obj["tags"]?.jsonArray?.mapNotNull {
            it.jsonPrimitive.contentOrNull?.trim()?.takeIf { t -> t.isNotEmpty() }
        }.orEmpty()
        val markdown = obj["markdown"]?.jsonPrimitive?.contentOrNull.orEmpty()
        AiNoteDraft(title = title, type = type, tags = tags, markdown = markdown)
    }

    private suspend fun runJsonPrompt(systemPrompt: String, userPrompt: String): Result<JsonObject> {
        val settings = settingsRepository.settingsFlow.first()
        val apiKey = settingsRepository.getDecryptedApiKey(settings.providerType)
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Set an API key in Settings to use AI actions, or tap + to add manually."))
        }
        val sb = StringBuilder()
        var failure: String? = null
        sseClient.streamCompletion(
            baseUrl = settings.activeBaseUrl,
            apiKey = apiKey,
            model = settings.activeModel,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
        ).collect { event ->
            when (event) {
                is SseEvent.Delta -> sb.append(event.text)
                is SseEvent.Failure -> failure = event.message
                is SseEvent.Done, SseEvent.Ignore -> Unit
            }
        }
        if (failure != null) return Result.failure(IllegalStateException(failure))
        val raw = SseParser.stripMarkdownFences(sb.toString()).trim()
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) {
            return Result.failure(IllegalStateException("Model did not return valid JSON."))
        }
        return runCatching {
            json.parseToJsonElement(raw.substring(start, end + 1)).jsonObject
        }
    }
}
