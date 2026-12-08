package com.burnos.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val done: Boolean,
    val dueDateIso: String? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(tableName = "schedule_events")
data class ScheduleEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val dateIso: String,
    val timeHm: String,
    val notes: String = "",
    val reminderMinutesBefore: Int = 15,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(tableName = "project_links")
data class ProjectLinkEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val itemType: String, // "CHAT", "TODO", "NOTE"
    val itemId: String,
    val createdAtMs: Long,
)

@Entity(tableName = "workspace_notes")
data class NoteRecordEntity(
    @PrimaryKey val id: String,
    val title: String,
    val type: String, // "NOTE", "CHECKLIST", "JOURNAL"
    val tagsJson: String,
    val pinned: Boolean,
    val preview: String,
    val blocksJson: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)
