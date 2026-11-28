package com.watchtogether.ui.debug

import androidx.core.graphics.toColorInt
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.watchtogether.R
import com.watchtogether.debug.LogEntry

class LogAdapter : ListAdapter<LogEntry, LogAdapter.LogViewHolder>(LogDiffCallback()) {

    class LogViewHolder(val textView: TextView) : RecyclerView.ViewHolder(textView)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LogViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_log_entry, parent, false) as TextView
        return LogViewHolder(view)
    }

    override fun onBindViewHolder(holder: LogViewHolder, position: Int) {
        val entry = getItem(position)
        holder.textView.text = entry.format()
        holder.textView.setTextColor(getColorForLevel(entry.level))
    }

    private fun getColorForLevel(level: LogEntry.Level): Int = when (level) {
        LogEntry.Level.DEBUG -> "#8BC34A".toColorInt()
        LogEntry.Level.INFO -> "#03A9F4".toColorInt()
        LogEntry.Level.WARN -> "#FFC107".toColorInt()
        LogEntry.Level.ERROR -> "#F44336".toColorInt()
        LogEntry.Level.CRASH -> "#FF0000".toColorInt()
    }

    class LogDiffCallback : DiffUtil.ItemCallback<LogEntry>() {
        override fun areItemsTheSame(oldItem: LogEntry, newItem: LogEntry): Boolean {
            return oldItem.timestamp == newItem.timestamp && oldItem.message == newItem.message
        }

        override fun areContentsTheSame(oldItem: LogEntry, newItem: LogEntry): Boolean {
            return oldItem == newItem
        }
    }
}
