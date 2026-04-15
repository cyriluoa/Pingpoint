package com.cyril.pingpoint.ui.tasks

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.cyril.pingpoint.R

class TasksAdapter(
    private val onChecked: (taskId: String) -> Unit
) : ListAdapter<TaskRowUi, TasksAdapter.VH>(Diff) {

    object Diff : DiffUtil.ItemCallback<TaskRowUi>() {
        override fun areItemsTheSame(oldItem: TaskRowUi, newItem: TaskRowUi) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: TaskRowUi, newItem: TaskRowUi) = oldItem == newItem
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.row_task, parent, false)
        return VH(v, onChecked)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    class VH(
        itemView: View,
        private val onChecked: (String) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val cbDone = itemView.findViewById<CheckBox>(R.id.cbDone)
        private val tvTitle = itemView.findViewById<TextView>(R.id.tvTaskTitle)
        private val tvDesc = itemView.findViewById<TextView>(R.id.tvTaskDescription)

        fun bind(item: TaskRowUi) {
            tvTitle.text = item.title

            val desc = item.description
            if (desc.isNullOrBlank()) {
                tvDesc.visibility = View.GONE
            } else {
                tvDesc.visibility = View.VISIBLE
                tvDesc.text = desc
            }

            cbDone.setOnCheckedChangeListener(null)
            cbDone.isChecked = false

            cbDone.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) onChecked(item.id)
            }
        }
    }
}