package com.burnos.app.data.db

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SessionRepository(
    private val db: BurnOsDatabase,
) {
    private val dao = db.sessionDao()

    fun observeSessions(): Flow<List<MiniAppSessionEntity>> = dao.observeAll()

    suspend fun getById(id: String): MiniAppSessionEntity? = withContext(Dispatchers.IO) {
        dao.getById(id)
    }

    suspend fun saveSession(entity: MiniAppSessionEntity) = withContext(Dispatchers.IO) {
        dao.upsert(entity)
        pruneAndCheckpointInternal()
    }

    suspend fun updateUserState(id: String, userStateJson: String) = withContext(Dispatchers.IO) {
        dao.updateUserState(id, userStateJson, System.currentTimeMillis())
    }

    suspend fun updateOpenUiState(id: String, openUiStateJson: String?) = withContext(Dispatchers.IO) {
        dao.updateOpenUiState(id, openUiStateJson, System.currentTimeMillis())
    }

    suspend fun setSaved(id: String, saved: Boolean) = withContext(Dispatchers.IO) {
        dao.setSaved(id, saved, System.currentTimeMillis())
    }

    suspend fun renameSession(id: String, title: String) = withContext(Dispatchers.IO) {
        val cleaned = title.trim()
        if (cleaned.isNotEmpty()) {
            dao.rename(id, cleaned, System.currentTimeMillis())
        }
    }

    suspend fun deleteSession(id: String) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
        checkpointWal()
    }

    suspend fun clearUnsavedHistory() = withContext(Dispatchers.IO) {
        dao.deleteAllUnsaved()
        checkpointWal()
    }

    private suspend fun pruneAndCheckpointInternal() {
        val rows = dao.getRetentionRows()
        val toDelete = SessionPruner.computeIdsToDelete(rows)
        if (toDelete.isNotEmpty()) {
            toDelete.chunked(100).forEach { chunk ->
                dao.deleteByIds(chunk)
            }
            checkpointWal()
        }
    }

    private fun checkpointWal() {
        runCatching {
            db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { cursor ->
                cursor.moveToFirst()
            }
        }
    }
}
