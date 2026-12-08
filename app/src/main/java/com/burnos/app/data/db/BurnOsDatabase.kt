package com.burnos.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MiniAppSessionEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class BurnOsDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao

    companion object {
        const val DB_NAME = "burnos.db"

        fun build(context: Context): BurnOsDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                BurnOsDatabase::class.java,
                DB_NAME,
            ).build()
    }
}
