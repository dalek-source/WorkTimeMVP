package com.worktimetracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [WorkLogEntry::class], version = 1, exportSchema = false)
abstract class WorkLogDatabase : RoomDatabase() {
    abstract fun workLogDao(): WorkLogDao

    companion object {
        @Volatile
        private var INSTANCE: WorkLogDatabase? = null

        fun getDatabase(context: Context): WorkLogDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WorkLogDatabase::class.java,
                    "work_log_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
