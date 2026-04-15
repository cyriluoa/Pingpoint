package com.cyril.pingpoint.ui.places.visits

// ui/visits/VisitsAdapter.kt


import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.cyril.pingpoint.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.max

class VisitsAdapter : ListAdapter<VisitRowUi, VisitsAdapter.VH>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_visit, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvEnter: TextView = itemView.findViewById(R.id.tvEnter)
        private val tvExit: TextView = itemView.findViewById(R.id.tvExit)
        private val tvDuration: TextView = itemView.findViewById(R.id.tvDuration)

        @RequiresApi(Build.VERSION_CODES.O)
        fun bind(row: VisitRowUi) {
            tvEnter.text = "Entered: ${fmt(row.enterAt)}"

            if (row.exitAt == null) {
                tvExit.text = "Exited: Yet to exit"
                tvDuration.visibility = View.GONE
            } else {
                tvExit.text = "Exited: ${fmt(row.exitAt)}"
                val d = row.durationMillis ?: 0L
                tvDuration.text = "Duration: ${fmtDuration(d)}"
                tvDuration.visibility = View.VISIBLE
            }
        }

        @RequiresApi(Build.VERSION_CODES.O)
        private fun fmt(ms: Long): String {
            val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a")
            return Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(formatter)
        }

        private fun fmtDuration(ms: Long): String {
            val safe = max(0L, ms)
            val s = safe / 1000
            val h = s / 3600
            val m = (s % 3600) / 60
            val sec = s % 60
            return when {
                h > 0 -> "${h}h ${m}m ${sec}s"
                else -> "${m}m ${sec}s"
            }
        }
    }

    private class Diff : DiffUtil.ItemCallback<VisitRowUi>() {
        override fun areItemsTheSame(oldItem: VisitRowUi, newItem: VisitRowUi) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: VisitRowUi, newItem: VisitRowUi) = oldItem == newItem
    }
}