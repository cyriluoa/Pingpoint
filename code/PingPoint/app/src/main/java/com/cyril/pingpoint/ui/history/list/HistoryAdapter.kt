package com.cyril.pingpoint.ui.history.list

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.cyril.pingpoint.R
import com.cyril.pingpoint.data.local.entity.HistoryEventEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryAdapter :
    ListAdapter<HistoryEventEntity, HistoryAdapter.HistoryViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history, parent, false)
        return HistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class HistoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val tvEventType: TextView = itemView.findViewById(R.id.tvEventType)
        private val tvMessage: TextView = itemView.findViewById(R.id.tvMessage)
        private val tvTimestamp: TextView = itemView.findViewById(R.id.tvTimestamp)

        private val formatter =
            SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

        fun bind(item: HistoryEventEntity) {
            tvEventType.text = item.type
            tvMessage.text = item.message
            tvTimestamp.text = formatter.format(Date(item.createdAt))
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<HistoryEventEntity>() {
            override fun areItemsTheSame(
                oldItem: HistoryEventEntity,
                newItem: HistoryEventEntity
            ): Boolean = oldItem.id == newItem.id

            override fun areContentsTheSame(
                oldItem: HistoryEventEntity,
                newItem: HistoryEventEntity
            ): Boolean = oldItem == newItem
        }
    }
}