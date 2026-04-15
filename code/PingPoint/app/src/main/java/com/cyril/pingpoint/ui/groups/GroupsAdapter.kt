// ui/groups/GroupsAdapter.kt
package com.cyril.pingpoint.ui.groups

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.cyril.pingpoint.R
import com.google.android.material.card.MaterialCardView

class GroupsAdapter(
    private val onGroupClick: (GroupRowUi) -> Unit
) : ListAdapter<GroupRowUi, GroupsAdapter.GroupViewHolder>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_group, parent, false)
        return GroupViewHolder(view, onGroupClick)
    }

    override fun onBindViewHolder(holder: GroupViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class GroupViewHolder(
        itemView: View,
        private val onGroupClick: (GroupRowUi) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val card: MaterialCardView = itemView.findViewById(R.id.cardGroup)
        private val tvName: TextView = itemView.findViewById(R.id.tvGroupName)
        private val tvMeta: TextView = itemView.findViewById(R.id.tvGroupMeta)

        fun bind(row: GroupRowUi) {
            tvName.text = row.group.name.ifBlank { "Unnamed group" }
            tvMeta.text = formatCount(row.placeCount)

            card.setOnClickListener { onGroupClick(row) }
        }

        private fun formatCount(n: Int): String {
            return if (n == 1) "1 place" else "$n places"
        }
    }

    private class Diff : DiffUtil.ItemCallback<GroupRowUi>() {
        override fun areItemsTheSame(oldItem: GroupRowUi, newItem: GroupRowUi): Boolean {
            return oldItem.group.id == newItem.group.id
        }

        override fun areContentsTheSame(oldItem: GroupRowUi, newItem: GroupRowUi): Boolean {
            return oldItem == newItem
        }
    }
}
