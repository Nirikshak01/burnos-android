package com.burnos.app.data.db

import com.burnos.app.ui.openui.MiniAppUserState
import com.burnos.app.ui.openui.PersistedChecklistItem
import com.burnos.app.ui.openui.PersistedNote
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class ChecklistItemDto(
    val id: String,
    val label: String,
    val done: Boolean = false,
)

@Serializable
private data class NoteDto(
    val id: String,
    val title: String,
    val body: String,
)

@Serializable
private data class UserStateDto(
    val checklists: Map<String, List<ChecklistItemDto>> = emptyMap(),
    val notes: Map<String, NoteDto> = emptyMap(),
    val toggles: Map<String, Boolean> = emptyMap(),
)

object UserStateCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(state: MiniAppUserState): String {
        val dto = UserStateDto(
            checklists = state.checklists.mapValues { (_, list) ->
                list.map { ChecklistItemDto(it.id, it.label, it.done) }
            },
            notes = state.notes.mapValues { (_, note) ->
                NoteDto(note.id, note.title, note.body)
            },
            toggles = state.toggles,
        )
        return json.encodeToString(dto)
    }

    fun decode(raw: String?): MiniAppUserState {
        if (raw.isNullOrBlank()) return MiniAppUserState()
        return runCatching {
            val dto = json.decodeFromString<UserStateDto>(raw)
            MiniAppUserState(
                checklists = dto.checklists.mapValues { (_, list) ->
                    list.map { PersistedChecklistItem(it.id, it.label, it.done) }
                },
                notes = dto.notes.mapValues { (_, note) ->
                    PersistedNote(note.id, note.title, note.body)
                },
                toggles = dto.toggles,
            )
        }.getOrDefault(MiniAppUserState())
    }
}
