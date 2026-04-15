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
import com.google.android.material.checkbox.MaterialCheckBox

class PlacePickAdapter(
    private val onToggle: (placeId: String, checked: Boolean) -> Unit
) : ListAdapter<PlacePickUi, PlacePickAdapter.VH>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_place_pick, parent, false)
        return VH(view, onToggle)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    class VH(
        itemView: View,
        private val onToggle: (placeId: String, checked: Boolean) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val card: MaterialCardView = itemView.findViewById(R.id.cardPick)
        private val tvName: TextView = itemView.findViewById(R.id.tvPlaceName)
        private val tvMeta: TextView = itemView.findViewById(R.id.tvPlaceMeta)
        private val cb: MaterialCheckBox = itemView.findViewById(R.id.cbPick)

        fun bind(row: PlacePickUi) {
            tvName.text = row.name.ifBlank { "Unnamed place" }
            tvMeta.text = "${row.radiusMeters}m"

            // Avoid triggering listener during bind
            cb.setOnCheckedChangeListener(null)
            cb.isChecked = row.isChecked

            cb.setOnCheckedChangeListener { _, checked ->
                onToggle(row.placeId, checked)
            }

            card.setOnClickListener {
                cb.isChecked = !cb.isChecked
            }
        }
    }

    private class Diff : DiffUtil.ItemCallback<PlacePickUi>() {
        override fun areItemsTheSame(oldItem: PlacePickUi, newItem: PlacePickUi): Boolean =
            oldItem.placeId == newItem.placeId

        override fun areContentsTheSame(oldItem: PlacePickUi, newItem: PlacePickUi): Boolean =
            oldItem == newItem
    }
}