package com.worktimetracker.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkLogDao {
    @Query("SELECT * FROM work_log_entry WHERE date = :timestamp")
    suspend fun getEntryByDate(timestamp: Long): WorkLogEntry?

    @Query("SELECT * FROM work_log_entry WHERE date = :timestamp")
    fun getEntryByDateFlow(timestamp: Long): Flow<WorkLogEntry?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: WorkLogEntry)

    @Delete
    suspend fun deleteEntry(entry: WorkLogEntry)

    @Query("SELECT SUM(minutesWorked) FROM work_log_entry WHERE strftime('%Y-%m', date/1000, 'unixepoch') = strftime('%Y-%m', :currentDate/1000, 'unixepoch')")
    fun getTotalMinutesForCurrentMonthFlow(currentDate: Long): Flow<Int?>
}
