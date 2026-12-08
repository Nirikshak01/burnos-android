package com.burnos.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mini_app_sessions")
data class MiniAppSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val prompt: String,
    val openUiSource: String,
    val openUiStateJson: String?,
    val userStateJson: String,
    val isSaved: Boolean,
    val isOfflineDemo: Boolean,
    val providerLabel: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)
