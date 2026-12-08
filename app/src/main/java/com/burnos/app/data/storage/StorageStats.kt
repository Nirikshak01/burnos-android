package com.burnos.app.data.storage

import android.content.Context
import com.burnos.app.data.db.BurnOsDatabase
import com.burnos.app.data.db.SessionRepository
import com.burnos.app.data.llm.OpenAiSseClient
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class StorageStats(
    val httpCacheBytes: Long,
    val databaseBytes: Long,
    val datastoreBytes: Long,
) {
    val totalBytes: Long get() = httpCacheBytes + databaseBytes + datastoreBytes

    fun formattedTotal(): String = formatMb(totalBytes)
    fun formattedBreakdown(): String =
        "Cache ${formatMb(httpCacheBytes)} • DB ${formatMb(databaseBytes)} • Prefs ${formatMb(datastoreBytes)}"

    private fun formatMb(bytes: Long): String {
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.2f MB", mb)
    }
}

class StorageManager(
    private val context: Context,
    private val sseClient: OpenAiSseClient,
    private val sessionRepository: SessionRepository,
) {
    suspend fun measure(): StorageStats = withContext(Dispatchers.IO) {
        val httpDir = File(context.cacheDir, OpenAiSseClient.HTTP_CACHE_DIR)
        val dbFile = context.getDatabasePath(BurnOsDatabase.DB_NAME)
        val dbWal = File("${dbFile.path}-wal")
        val dbShm = File("${dbFile.path}-shm")
        val datastoreDir = File(context.filesDir, "datastore")

        StorageStats(
            httpCacheBytes = dirSize(httpDir),
            databaseBytes = fileSize(dbFile) + fileSize(dbWal) + fileSize(dbShm),
            datastoreBytes = dirSize(datastoreDir),
        )
    }

    suspend fun clearCacheKeepSaved(): StorageStats = withContext(Dispatchers.IO) {
        runCatching { sseClient.httpClient.cache?.evictAll() }
        File(context.cacheDir, OpenAiSseClient.HTTP_CACHE_DIR).deleteRecursively()
        sessionRepository.clearUnsavedHistory()
        measure()
    }

    private fun fileSize(file: File): Long = if (file.exists() && file.isFile) file.length() else 0L

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
