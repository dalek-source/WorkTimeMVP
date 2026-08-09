package com.worktimetracker.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.worktimetracker.R
import java.text.SimpleDateFormat
import java.util.*

class CalendarAdapter(
    private val onDayClick: (Date) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.CalendarViewHolder>() {

    private var days: List<CalendarDay> = emptyList()
    private var monthYearText: String = ""

    data class CalendarDay(
        val date: Date,
        val dayOfMonth: Int,
        val minutesWorked: Int = 0,
        val isCurrentMonth: Boolean = true,
        val isSelected: Boolean = false
    )

    class CalendarViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val dayNumber: TextView = itemView.findViewById(R.id.dayNumber)
        val dayMinutes: TextView = itemView.findViewById(R.id.dayMinutes)
        val container: View = itemView.findViewById(R.id.dayContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CalendarViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_day, parent, false)
        return CalendarViewHolder(view)
    }

    override fun onBindViewHolder(holder: CalendarViewHolder, position: Int) {
        val day = days[position]
        
        holder.dayNumber.text = day.dayOfMonth.toString()
        
        if (day.minutesWorked > 0) {
            val hours = day.minutesWorked / 60
            val minutes = day.minutesWorked % 60
            holder.dayMinutes.text = if (minutes == 0) {
                "$hours"
            } else {
                "$hours.${minutes / 10}${minutes % 10}"
            }
            holder.dayMinutes.visibility = View.VISIBLE
        } else {
            holder.dayMinutes.visibility = View.GONE
        }

        // Highlight selected day
        if (day.isSelected) {
            holder.container.setBackgroundResource(R.drawable.bg_selected_day)
        } else {
            holder.container.setBackgroundResource(0)
        }

        // Gray out days from other months
        if (!day.isCurrentMonth) {
            holder.dayNumber.alpha = 0.3f
            holder.dayMinutes.alpha = 0.3f
        } else {
            holder.dayNumber.alpha = 1.0f
            holder.dayMinutes.alpha = 1.0f
        }

        holder.itemView.setOnClickListener {
            onDayClick(day.date)
        }
    }

    override fun getItemCount(): Int = days.size

    fun submitData(newDays: List<CalendarDay>, newMonthYearText: String) {
        val diffCallback = CalendarDiffUtil(days, newDays)
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        
        days = newDays
        monthYearText = newMonthYearText
        
        diffResult.dispatchUpdatesTo(this)
    }

    private class CalendarDiffUtil(
        private val oldList: List<CalendarDay>,
        private val newList: List<CalendarDay>
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int = oldList.size
        override fun getNewListSize(): Int = newList.size
        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            return oldList[oldItemPosition].date.time == newList[newItemPosition].date.time
        }
        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            return oldList[oldItemPosition] == newList[newItemPosition]
        }
    }
}
