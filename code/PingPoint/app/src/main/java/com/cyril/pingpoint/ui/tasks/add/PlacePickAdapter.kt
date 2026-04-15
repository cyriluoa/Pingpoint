package com.cyril.pingpoint.ui.tasks.add

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.cyril.pingpoint.R

class PlacePickAdapter(
    private val onToggle: (placeId: String, isChecked: Boolean) -> Unit
) : ListAdapter<PlacePickUi, PlacePickAdapter.VH>(Diff) {

    object Diff : DiffUtil.ItemCallback<PlacePickUi>() {
        override fun areItemsTheSame(oldItem: PlacePickUi, newItem: PlacePickUi) = oldItem.placeId == newItem.placeId
        override fun areContentsTheSame(oldItem: PlacePickUi, newItem: PlacePickUi) = oldItem == newItem
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.row_place_pick, parent, false)
        return VH(v, onToggle)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    class VH(
        itemView: View,
        private val onToggle: (String, Boolean) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val cb = itemView.findViewById<CheckBox>(R.id.cbPick)
        private val tvName = itemView.findViewById<TextView>(R.id.tvPlaceName)

        fun bind(item: PlacePickUi) {
            tvName.text = item.name

            cb.setOnCheckedChangeListener(null)
            cb.isChecked = item.isChecked

            cb.setOnCheckedChangeListener { _, isChecked ->
                onToggle(item.placeId, isChecked)
            }

            // Optional: tap row toggles checkbox
            itemView.setOnClickListener {
                cb.isChecked = !cb.isChecked
            }
        }
    }
}