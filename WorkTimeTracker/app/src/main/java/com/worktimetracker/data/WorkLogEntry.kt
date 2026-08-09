package com.worktimetracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "work_log_entry")
data class WorkLogEntry(
    @PrimaryKey val date: Long, // timestamp in milliseconds
    val minutesWorked: Int = 0
)
