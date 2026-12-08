package com.burnos.app.data.db

import com.burnos.app.data.schedule.ScheduleReminderScheduler
import com.burnos.app.domain.note.BlockType
import com.burnos.app.domain.note.NoteBlock
import com.burnos.app.domain.note.NoteDocument
import com.burnos.app.domain.note.NoteMarkdownCodec
import com.burnos.app.domain.note.NoteType
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class TodoRepository(private val dao: TodoDao) {
    fun observeAll(): Flow<List<TodoEntity>> = dao.observeAll()

    suspend fun addTodo(title: String, dueDateIso: String? = null): TodoEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entity = TodoEntity(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            done = false,
            dueDateIso = dueDateIso?.trim()?.takeIf { it.isNotEmpty() },
            createdAtMs = now,
            updatedAtMs = now,
        )
        dao.upsert(entity)
        entity
    }

    suspend fun toggleTodo(id: String) = withContext(Dispatchers.IO) {
        val existing = dao.getById(id) ?: return@withContext
        dao.upsert(existing.copy(done = !existing.done, updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun updateTodo(id: String, title: String, dueDateIso: String?) = withContext(Dispatchers.IO) {
        val existing = dao.getById(id) ?: return@withContext
        dao.upsert(
            existing.copy(
                title = title.trim(),
                dueDateIso = dueDateIso?.trim()?.takeIf { it.isNotEmpty() },
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteTodo(id: String) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }
}

class ScheduleRepository(
    private val dao: ScheduleDao,
    private val scheduler: ScheduleReminderScheduler,
) {
    fun observeAll(): Flow<List<ScheduleEventEntity>> = dao.observeAll()

    suspend fun upsertEvent(
        id: String? = null,
        title: String,
        dateIso: String,
        timeHm: String,
        notes: String = "",
        reminderMinutesBefore: Int = 15,
    ): ScheduleEventEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = id?.let { dao.getById(it) }
        val entity = ScheduleEventEntity(
            id = existing?.id ?: id ?: UUID.randomUUID().toString(),
            title = title.trim(),
            dateIso = dateIso.trim(),
            timeHm = timeHm.trim(),
            notes = notes.trim(),
            reminderMinutesBefore = reminderMinutesBefore,
            createdAtMs = existing?.createdAtMs ?: now,
            updatedAtMs = now,
        )
        dao.upsert(entity)
        scheduler.scheduleReminder(entity)
        entity
    }

    suspend fun deleteEvent(id: String) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
        scheduler.cancelReminder(id)
    }
}

class ProjectRepository(private val dao: ProjectDao) {
    fun observeProjects(): Flow<List<ProjectEntity>> = dao.observeProjects()
    fun observeLinks(): Flow<List<ProjectLinkEntity>> = dao.observeLinks()

    suspend fun saveProject(id: String? = null, name: String, description: String): ProjectEntity =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val entity = ProjectEntity(
                id = id ?: UUID.randomUUID().toString(),
                name = name.trim(),
                description = description.trim(),
                createdAtMs = now,
                updatedAtMs = now,
            )
            dao.upsertProject(entity)
            entity
        }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        dao.deleteLinksForProject(id)
        dao.deleteProject(id)
    }

    suspend fun linkItem(projectId: String, itemType: String, itemId: String) = withContext(Dispatchers.IO) {
        val link = ProjectLinkEntity(
            id = "${projectId}_${itemType}_${itemId}",
            projectId = projectId,
            itemType = itemType,
            itemId = itemId,
            createdAtMs = System.currentTimeMillis(),
        )
        dao.upsertLink(link)
    }

    suspend fun unlinkItem(projectId: String, itemType: String, itemId: String) = withContext(Dispatchers.IO) {
        dao.removeLink(projectId, itemType, itemId)
    }
}

class NoteRepository(private val dao: NoteRecordDao) {
    private val json = Json { ignoreUnknownKeys = true }

    fun observeAll(): Flow<List<NoteDocument>> = dao.observeAll().map { rows ->
        rows.map { decode(it) }
    }

    suspend fun getById(id: String): NoteDocument? = withContext(Dispatchers.IO) {
        dao.getById(id)?.let { decode(it) }
    }

    suspend fun createNote(
        title: String = "",
        type: NoteType = NoteType.NOTE,
        tags: List<String> = emptyList(),
        blocks: List<NoteBlock>? = null,
    ): NoteDocument = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val initialBlocks = blocks ?: listOf(
            NoteBlock(
                id = UUID.randomUUID().toString(),
                type = if (type == NoteType.CHECKLIST) BlockType.TODO else BlockType.PARAGRAPH,
            )
        )
        val doc = NoteDocument(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            type = type,
            tags = tags.distinct(),
            pinned = false,
            blocks = initialBlocks,
            createdAtMs = now,
            updatedAtMs = now,
        )
        dao.upsert(encode(doc))
        doc
    }

    suspend fun saveNote(doc: NoteDocument) = withContext(Dispatchers.IO) {
        val updated = doc.copy(updatedAtMs = System.currentTimeMillis())
        dao.upsert(encode(updated))
    }

    suspend fun togglePin(id: String) = withContext(Dispatchers.IO) {
        val doc = getById(id) ?: return@withContext
        saveNote(doc.copy(pinned = !doc.pinned))
    }

    suspend fun deleteNote(id: String) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    private fun encode(doc: NoteDocument): NoteRecordEntity = NoteRecordEntity(
        id = doc.id,
        title = doc.title,
        type = doc.type.name,
        tagsJson = json.encodeToString(doc.tags),
        pinned = doc.pinned,
        preview = NoteMarkdownCodec.buildPreview(doc.blocks),
        blocksJson = json.encodeToString(doc.blocks),
        createdAtMs = doc.createdAtMs,
        updatedAtMs = doc.updatedAtMs,
    )

    private fun decode(entity: NoteRecordEntity): NoteDocument {
        val tags = runCatching { json.decodeFromString<List<String>>(entity.tagsJson) }.getOrDefault(emptyList())
        val blocks = runCatching { json.decodeFromString<List<NoteBlock>>(entity.blocksJson) }.getOrDefault(emptyList())
        val type = runCatching { NoteType.valueOf(entity.type) }.getOrDefault(NoteType.NOTE)
        return NoteDocument(
            id = entity.id,
            title = entity.title,
            type = type,
            tags = tags,
            pinned = entity.pinned,
            blocks = blocks,
            createdAtMs = entity.createdAtMs,
            updatedAtMs = entity.updatedAtMs,
        )
    }
}
