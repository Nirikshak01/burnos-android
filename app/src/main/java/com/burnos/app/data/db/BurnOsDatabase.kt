package com.burnos.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MiniAppSessionEntity::class,
        TodoEntity::class,
        ScheduleEventEntity::class,
        ProjectEntity::class,
        ProjectLinkEntity::class,
        NoteRecordEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class BurnOsDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun todoDao(): TodoDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun projectDao(): ProjectDao
    abstract fun noteRecordDao(): NoteRecordDao

    companion object {
        const val DB_NAME = "burnos.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS todos (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        done INTEGER NOT NULL,
                        dueDateIso TEXT,
                        createdAtMs INTEGER NOT NULL,
                        updatedAtMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS schedule_events (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        dateIso TEXT NOT NULL,
                        timeHm TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        reminderMinutesBefore INTEGER NOT NULL,
                        createdAtMs INTEGER NOT NULL,
                        updatedAtMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS projects (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL,
                        createdAtMs INTEGER NOT NULL,
                        updatedAtMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS project_links (
                        id TEXT NOT NULL PRIMARY KEY,
                        projectId TEXT NOT NULL,
                        itemType TEXT NOT NULL,
                        itemId TEXT NOT NULL,
                        createdAtMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS workspace_notes (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        type TEXT NOT NULL,
                        tagsJson TEXT NOT NULL,
                        pinned INTEGER NOT NULL,
                        preview TEXT NOT NULL,
                        blocksJson TEXT NOT NULL,
                        createdAtMs INTEGER NOT NULL,
                        updatedAtMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun build(context: Context): BurnOsDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                BurnOsDatabase::class.java,
                DB_NAME,
            )
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
