package com.burnos.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY done ASC, updatedAtMs DESC")
    fun observeAll(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TodoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TodoEntity)

    @Query("DELETE FROM todos WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedule_events ORDER BY dateIso ASC, timeHm ASC")
    fun observeAll(): Flow<List<ScheduleEventEntity>>

    @Query("SELECT * FROM schedule_events WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ScheduleEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ScheduleEventEntity)

    @Query("DELETE FROM schedule_events WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtMs DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM project_links ORDER BY createdAtMs DESC")
    fun observeLinks(): Flow<List<ProjectLinkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: String)

    @Query("DELETE FROM project_links WHERE projectId = :projectId")
    suspend fun deleteLinksForProject(projectId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLink(link: ProjectLinkEntity)

    @Query("DELETE FROM project_links WHERE projectId = :projectId AND itemType = :itemType AND itemId = :itemId")
    suspend fun removeLink(projectId: String, itemType: String, itemId: String)
}

@Dao
interface NoteRecordDao {
    @Query("SELECT * FROM workspace_notes ORDER BY pinned DESC, updatedAtMs DESC")
    fun observeAll(): Flow<List<NoteRecordEntity>>

    @Query("SELECT * FROM workspace_notes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): NoteRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: NoteRecordEntity)

    @Query("DELETE FROM workspace_notes WHERE id = :id")
    suspend fun deleteById(id: String)
}
