// ui/places/PlacesAdapter.kt
package com.cyril.pingpoint.ui.places

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.cyril.pingpoint.R
import com.cyril.pingpoint.data.model.Place
import com.google.android.material.card.MaterialCardView
import com.google.android.material.imageview.ShapeableImageView
import java.util.Locale

class PlacesAdapter(
    private val onPlaceClick: (Place) -> Unit,
    private val onEditClick: (Place) -> Unit,
    private val onDeleteClick: (Place) -> Unit,
    private val onVisitsClick: (Place) -> Unit,
    private val onTasksClick: (Place) -> Unit
) : ListAdapter<PlaceRowUi, PlacesAdapter.PlaceViewHolder>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlaceViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_place, parent, false)
        return PlaceViewHolder(view, onPlaceClick, onEditClick, onDeleteClick, onVisitsClick, onTasksClick)
    }

    override fun onBindViewHolder(holder: PlaceViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class PlaceViewHolder(
        itemView: View,
        private val onPlaceClick: (Place) -> Unit,
        private val onEditClick: (Place) -> Unit,
        private val onDeleteClick: (Place) -> Unit,
        private val onVisitsClick: (Place) -> Unit,
        private val onTasksClick: (Place) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val card: MaterialCardView = itemView.findViewById(R.id.cardPlace)
        private val tvName: TextView = itemView.findViewById(R.id.tvPlaceName)
        private val tvMeta: TextView = itemView.findViewById(R.id.tvPlaceMeta)
        private val tvGroup: TextView = itemView.findViewById(R.id.tvPlaceGroup)
        private val btnEdit: ShapeableImageView = itemView.findViewById(R.id.btnEdit)
        private val btnDelete: ShapeableImageView = itemView.findViewById(R.id.btnDelete)
        private val btnVisits: com.google.android.material.button.MaterialButton =
            itemView.findViewById(R.id.btnVisits)

        private val btnTasks: com.google.android.material.button.MaterialButton =
            itemView.findViewById(R.id.btnTasks)

        fun bind(row: PlaceRowUi) {
            val place = row.place

            tvName.text = place.name.ifBlank { "Unnamed place" }

            // Add visit count into meta line (simple, no new views needed)
            tvMeta.text = "${formatMeta(place)} • ${row.visitCount} visits"

            tvGroup.visibility = View.GONE
            btnVisits.visibility = if (row.visitCount > 0) View.VISIBLE else View.GONE
            btnVisits.isClickable = true
            btnVisits.isFocusable = true
            btnVisits.setOnClickListener { onVisitsClick(place) }
            btnTasks.setOnClickListener { onTasksClick(place) }

            card.setOnClickListener { onPlaceClick(place) }
            btnEdit.setOnClickListener { onEditClick(place) }
            btnDelete.setOnClickListener { onDeleteClick(place) }
        }

        private fun formatMeta(place: Place): String {
            val lat = String.format(Locale.US, "%.5f", place.lat)
            val lng = String.format(Locale.US, "%.5f", place.lng)
            return "${place.radiusMeters}m • $lat, $lng"
        }
    }

    private class Diff : DiffUtil.ItemCallback<PlaceRowUi>() {
        override fun areItemsTheSame(oldItem: PlaceRowUi, newItem: PlaceRowUi): Boolean {
            return oldItem.place.id == newItem.place.id
        }

        override fun areContentsTheSame(oldItem: PlaceRowUi, newItem: PlaceRowUi): Boolean {
            return oldItem == newItem
        }
    }
}