package com.burnos.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Query("SELECT * FROM mini_app_sessions ORDER BY isSaved DESC, updatedAtMs DESC")
    fun observeAll(): Flow<List<MiniAppSessionEntity>>

    @Query("SELECT * FROM mini_app_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MiniAppSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MiniAppSessionEntity)

    @Query("UPDATE mini_app_sessions SET userStateJson = :userStateJson, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun updateUserState(id: String, userStateJson: String, updatedAtMs: Long)

    @Query("UPDATE mini_app_sessions SET openUiStateJson = :openUiStateJson, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun updateOpenUiState(id: String, openUiStateJson: String?, updatedAtMs: Long)

    @Query("UPDATE mini_app_sessions SET isSaved = :saved, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun setSaved(id: String, saved: Boolean, updatedAtMs: Long)

    @Query("UPDATE mini_app_sessions SET title = :title, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun rename(id: String, title: String, updatedAtMs: Long)

    @Query("DELETE FROM mini_app_sessions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT id, isSaved, updatedAtMs FROM mini_app_sessions")
    suspend fun getRetentionRows(): List<SessionRetentionRow>

    @Query("DELETE FROM mini_app_sessions WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM mini_app_sessions WHERE isSaved = 0")
    suspend fun deleteAllUnsaved()
}
