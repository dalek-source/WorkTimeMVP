package com.worktimetracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.worktimetracker.data.WorkLogDao
import com.worktimetracker.data.WorkLogDatabase
import com.worktimetracker.data.WorkLogEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

class MainViewModel(application: Application) : AndroidViewModel(application) {
    
    private val dao: WorkLogDao = WorkLogDatabase.getDatabase(application).workLogDao()
    
    // Default work norm in minutes (168 hours = 10080 minutes per month)
    val WORK_NORM_MINUTES = 168 * 60
    
    fun getEntryForDate(date: Date): Flow<WorkLogEntry?> {
        return dao.getEntryByDateFlow(date.time)
    }
    
    fun getTotalMinutesForCurrentMonth(): Flow<Int> {
        return dao.getTotalMinutesForCurrentMonthFlow(System.currentTimeMillis())
            .map { it ?: 0 }
    }
    
    fun addMinutesToDate(date: Date, minutesToAdd: Int) {
        viewModelScope.launch {
            val existingEntry = dao.getEntryByDate(date.time)
            val newMinutes = (existingEntry?.minutesWorked ?: 0) + minutesToAdd
            val newEntry = WorkLogEntry(date = date.time, minutesWorked = newMinutes)
            dao.insertEntry(newEntry)
        }
    }
    
    fun resetDay(date: Date) {
        viewModelScope.launch {
            val existingEntry = dao.getEntryByDate(date.time)
            existingEntry?.let { dao.deleteEntry(it) }
        }
    }
    
    fun getRemainingMinutes(totalMinutes: Int): Int {
        return WORK_NORM_MINUTES - totalMinutes
    }
}
