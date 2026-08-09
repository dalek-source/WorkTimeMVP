package com.worktimetracker.ui

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.LifecycleOwner
import androidx.recyclerview.widget.GridLayoutManager
import com.worktimetracker.R
import com.worktimetracker.databinding.ActivityMainBinding
import com.worktimetracker.databinding.DialogDayDetailBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.flow.collectLatest
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var calendarAdapter: CalendarAdapter
    
    private var selectedDate: Date = Date()
    private var currentMonthCalendar: Calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupCalendar()
        observeData()
        setupListeners()
    }

    private fun setupCalendar() {
        calendarAdapter = CalendarAdapter { date ->
            selectedDate = date
            showDayDetailDialog(date)
        }
        
        binding.calendarRecyclerView.apply {
            layoutManager = GridLayoutManager(this@MainActivity, 7)
            adapter = calendarAdapter
        }
        
        updateCalendarGrid()
    }

    private fun updateCalendarGrid() {
        val calendar = Calendar.getInstance().apply {
            time = currentMonthCalendar.time
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        binding.monthYearText.text = monthYearFormat.format(calendar.time)

        val daysList = mutableListOf<CalendarAdapter.CalendarDay>()

        // Get the day of week for the first day (0 = Sunday, 1 = Monday, etc.)
        val firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        
        // Calculate offset to start grid on Monday (or Sunday based on locale)
        val offset = if (firstDayOfWeek == Calendar.SUNDAY) 6 else firstDayOfWeek - 2
        
        // Add empty cells for days before the first day of month
        val previousMonthCalendar = calendar.clone() as Calendar
        previousMonthCalendar.add(Calendar.MONTH, -1)
        val prevMonthDays = previousMonthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        
        for (i in offset downTo 1) {
            daysList.add(
                CalendarAdapter.CalendarDay(
                    date = previousMonthCalendar.apply { 
                        set(Calendar.DAY_OF_MONTH, prevMonthDays - i + 1) 
                    }.time,
                    dayOfMonth = prevMonthDays - i + 1,
                    isCurrentMonth = false
                )
            )
        }

        // Add all days of current month
        for (day in 1..daysInMonth) {
            calendar.set(Calendar.DAY_OF_MONTH, day)
            daysList.add(
                CalendarAdapter.CalendarDay(
                    date = calendar.time,
                    dayOfMonth = day,
                    isCurrentMonth = true,
                    isSelected = isSameDay(calendar.time, selectedDate)
                )
            )
        }

        // Add days from next month to fill the grid (6 rows * 7 columns = 42 cells)
        val totalCells = 42
        val remainingCells = totalCells - daysList.size
        val nextMonthCalendar = calendar.clone() as Calendar
        nextMonthCalendar.add(Calendar.MONTH, 1)
        
        for (day in 1..remainingCells) {
            nextMonthCalendar.set(Calendar.DAY_OF_MONTH, day)
            daysList.add(
                CalendarAdapter.CalendarDay(
                    date = nextMonthCalendar.time,
                    dayOfMonth = day,
                    isCurrentMonth = false
                )
            )
        }

        calendarAdapter.submitData(daysList, binding.monthYearText.text.toString())
    }

    private fun observeData() {
        // Observe total minutes for current month
        lifecycleScope.launch {
            viewModel.getTotalMinutesForCurrentMonth().collectLatest { totalMinutes ->
                val totalHours = totalMinutes / 60
                val remainingMinutes = viewModel.getRemainingMinutes(totalMinutes)
                val remainingHours = remainingMinutes / 60
                
                binding.totalHoursText.text = "${totalHours} ч"
                
                if (remainingHours > 0) {
                    binding.remainingHoursText.text = "${remainingHours} ч"
                    binding.remainingHoursText.visibility = View.VISIBLE
                    binding.remainingLabel.visibility = View.VISIBLE
                } else {
                    binding.remainingHoursText.text = "0 ч"
                    binding.remainingHoursText.visibility = View.GONE
                    binding.remainingLabel.visibility = View.GONE
                }
            }
        }

        // Update calendar when data changes
        lifecycleScope.launch {
            launch {
                viewModel.getTotalMinutesForCurrentMonth().collectLatest {
                    updateCalendarGrid()
                }
            }
        }
    }

    private fun setupListeners() {
        binding.prevMonthButton.setOnClickListener {
            currentMonthCalendar.add(Calendar.MONTH, -1)
            updateCalendarGrid()
        }

        binding.nextMonthButton.setOnClickListener {
            currentMonthCalendar.add(Calendar.MONTH, 1)
            updateCalendarGrid()
        }

        binding.todayButton.setOnClickListener {
            currentMonthCalendar = Calendar.getInstance()
            selectedDate = Date()
            updateCalendarGrid()
        }
    }

    private fun showDayDetailDialog(date: Date) {
        val dialogBinding = DialogDayDetailBinding.inflate(layoutInflater)
        
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
        dialogBinding.selectedDateText.text = dateFormat.format(date)

        var currentMinutes = 0

        // Observe the entry for this date
        lifecycleScope.launch {
            viewModel.getEntryForDate(date).collectLatest { entry ->
                currentMinutes = entry?.minutesWorked ?: 0
                updateTimeDisplay(dialogBinding, currentMinutes)
            }
        }

        // Setup increment buttons
        dialogBinding.btnPlus1Hour.setOnClickListener {
            viewModel.addMinutesToDate(date, 60)
        }

        dialogBinding.btnPlus30Min.setOnClickListener {
            viewModel.addMinutesToDate(date, 30)
        }

        dialogBinding.btnPlus15Min.setOnClickListener {
            viewModel.addMinutesToDate(date, 15)
        }

        dialogBinding.btnPlus10Min.setOnClickListener {
            viewModel.addMinutesToDate(date, 10)
        }

        dialogBinding.btnReset.setOnClickListener {
            viewModel.resetDay(date)
            Snackbar.make(binding.root, "День сброшен", Snackbar.LENGTH_SHORT).show()
        }

        dialogBinding.btnClose.setOnClickListener {
            // Auto-save is handled by Room database
        }

        MaterialAlertDialogBuilder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .show()
    }

    private fun updateTimeDisplay(binding: DialogDayDetailBinding, minutes: Int) {
        val hours = minutes / 60
        val mins = minutes % 60
        binding.currentTimeText.text = String.format("%02d:%02d", hours, mins)
    }

    private fun isSameDay(date1: Date, date2: Date): Boolean {
        val cal1 = Calendar.getInstance().apply { time = date1 }
        val cal2 = Calendar.getInstance().apply { time = date2 }
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH) &&
               cal1.get(Calendar.DAY_OF_MONTH) == cal2.get(Calendar.DAY_OF_MONTH)
    }
}
