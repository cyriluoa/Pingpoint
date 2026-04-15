package com.cyril.pingpoint.ui.places.map

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.cyril.pingpoint.R
import com.cyril.pingpoint.data.local.entity.PlaceEntity
import com.google.android.material.card.MaterialCardView

class PlacesMapSearchAdapter(
    private val onClick: (PlaceEntity) -> Unit
) : ListAdapter<PlaceEntity, PlacesMapSearchAdapter.VH>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.row_place_search, parent, false)
        return VH(v, onClick)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    class VH(
        itemView: View,
        private val onClick: (PlaceEntity) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val card: MaterialCardView = itemView.findViewById(R.id.cardPlaceRow)
        private val tvName: TextView = itemView.findViewById(R.id.tvRowPlaceName)
        private val tvRadius: TextView = itemView.findViewById(R.id.tvRowPlaceRadius)

        fun bind(p: PlaceEntity) {
            tvName.text = p.name
            tvRadius.text = "Radius: ${p.radiusMeters} m"
            card.setOnClickListener { onClick(p) }
        }
    }

    private class Diff : DiffUtil.ItemCallback<PlaceEntity>() {
        override fun areItemsTheSame(oldItem: PlaceEntity, newItem: PlaceEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: PlaceEntity, newItem: PlaceEntity): Boolean {
            return oldItem == newItem
        }
    }
}