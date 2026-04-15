package com.cyril.pingpoint.ui.places

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.cyril.pingpoint.R
import com.google.android.material.card.MaterialCardView
import java.util.Locale

class PlacePredictionsAdapter(
    private val onPredictionClick: (PlacePredictionUi) -> Unit
) : ListAdapter<PlacePredictionUi, PlacePredictionsAdapter.PredictionViewHolder>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PredictionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_place_prediction, parent, false)
        return PredictionViewHolder(view, onPredictionClick)
    }

    override fun onBindViewHolder(holder: PredictionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class PredictionViewHolder(
        itemView: View,
        private val onPredictionClick: (PlacePredictionUi) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val card: MaterialCardView = itemView.findViewById(R.id.cardPrediction)
        private val tvPrimary: TextView = itemView.findViewById(R.id.tvPrimary)
        private val tvSecondary: TextView = itemView.findViewById(R.id.tvSecondary)

        fun bind(item: PlacePredictionUi) {
            tvPrimary.text = item.primaryText.ifBlank { "Unnamed result" }

            // Secondary text is optional in Places predictions
            if (item.secondaryText.isBlank()) {
                tvSecondary.visibility = View.GONE
            } else {
                tvSecondary.visibility = View.VISIBLE
                tvSecondary.text = item.secondaryText
            }

            card.setOnClickListener { onPredictionClick(item) }
        }
    }

    private class Diff : DiffUtil.ItemCallback<PlacePredictionUi>() {
        override fun areItemsTheSame(oldItem: PlacePredictionUi, newItem: PlacePredictionUi): Boolean {
            return oldItem.placeId == newItem.placeId
        }

        override fun areContentsTheSame(oldItem: PlacePredictionUi, newItem: PlacePredictionUi): Boolean {
            return oldItem == newItem
        }
    }
}
