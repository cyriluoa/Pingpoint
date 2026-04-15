package com.cyril.pingpoint.ui.places

import android.Manifest
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.RequiresPermission
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cyril.pingpoint.R
import com.cyril.pingpoint.data.model.Place
import com.cyril.pingpoint.data.repo.AppResult
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PlacesManagerFragment : Fragment(R.layout.fragment_places_manager) {

    private val viewModel: PlacesManagerViewModel by viewModels()



    private lateinit var adapter: PlacesAdapter

    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rvPlaces = view.findViewById<RecyclerView>(R.id.rvPlaces)
        val addPlaceButton = view.findViewById<MaterialButton>(R.id.btnAddPlace)
        val mapButton = view.findViewById<ShapeableImageView>(R.id.btnMap)
        val etSearch = view.findViewById<TextInputEditText>(R.id.etSearch)

        adapter = PlacesAdapter(
            onPlaceClick = { place ->
                val bundle = Bundle().apply { putString("placeId", place.id) }
                findNavController().navigate(R.id.viewPlaceFragment, bundle)
            },
            onEditClick = { place -> showEditPlaceDialog(place) },
            onDeleteClick = { place ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Delete place?")
                    .setMessage("This will remove the place and its geofence.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete") { _, _ ->
                        viewModel.deletePlace(place.id)
                    }
                    .show()
            },
            onVisitsClick = { place ->
                val bundle = Bundle().apply { putString("placeId", place.id) }
                findNavController().navigate(R.id.action_placesManagerFragment_to_visitStatisticsFragment, bundle)
            },
            onTasksClick = {place ->
                val bundle = Bundle().apply { putString("placeId", place.id) }
                findNavController().navigate(R.id.action_placesManagerFragment_to_taskFragment, bundle)
            }
        )

        rvPlaces.layoutManager = LinearLayoutManager(requireContext())
        rvPlaces.adapter = adapter
        rvPlaces.isNestedScrollingEnabled = false // ✅ important with NestedScrollView

        addPlaceButton.setOnClickListener {
            findNavController().navigate(R.id.action_placesManagerFragment_to_addPlaceFragment)
        }

        mapButton.setOnClickListener {
            findNavController().navigate(R.id.action_placesManagerFragment_to_placesMapFragment)
        }

        viewModel.places.observe(viewLifecycleOwner) { places ->
            adapter.submitList(places)
        }

        viewModel.deleteResult.observe(viewLifecycleOwner) { res ->
            when (res) {
                is AppResult.Success -> {
                    Toast.makeText(requireContext(), "Deleted", Toast.LENGTH_SHORT).show()
                    viewModel.clearDeleteResult()
                }
                is AppResult.Error -> {
                    Toast.makeText(requireContext(), res.message, Toast.LENGTH_LONG).show()
                    viewModel.clearDeleteResult()
                }
                null -> {}
            }
        }

        viewModel.startObservingPlaces()

        etSearch.doAfterTextChanged { text ->
            viewModel.onSearchQueryChanged(text?.toString().orEmpty())
        }
    }

    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    private fun showEditPlaceDialog(place: Place) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_save_place, null)

        val tvTitle = dialogView.findViewById<TextView>(R.id.tvDialogTitle)
        val tvSubtitle = dialogView.findViewById<TextView>(R.id.tvDialogSubtitle)

        val tilName = dialogView.findViewById<TextInputLayout>(R.id.tilPlaceName)
        val etName = dialogView.findViewById<TextInputEditText>(R.id.etPlaceName)

        val tilRadius = dialogView.findViewById<TextInputLayout>(R.id.tilRadius)
        val etRadius = dialogView.findViewById<TextInputEditText>(R.id.etRadius)

        val cbKeepHistory = dialogView.findViewById<MaterialCheckBox>(R.id.cbKeepHistory)

        tvTitle.text = "Edit place"
        tvSubtitle.text = "Update name, radius, and history."

        etName.setText(place.name)
        etRadius.setText(place.radiusMeters.toString())
        cbKeepHistory.isChecked = place.keepHistory

        fun clearErrors() {
            tilName.error = null
            tilRadius.error = null
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setCancelable(true)
            .create()

        dialogView.findViewById<MaterialButton>(R.id.btnCancel).setOnClickListener {
            dialog.dismiss()
        }

        dialogView.findViewById<MaterialButton>(R.id.btnSave).setOnClickListener {
            clearErrors()

            val newName = etName.text?.toString().orEmpty().trim()
            val radiusStr = etRadius.text?.toString().orEmpty().trim()
            val newRadius: Int? = radiusStr.toIntOrNull()

            var ok = true
            if (newName.isBlank()) {
                tilName.error = "Required"
                ok = false
            }
            if (newRadius == null || newRadius < 40) {
                tilRadius.error = "Radius must be at least 40 meters"
                ok = false
            }
            if (!ok) return@setOnClickListener

            val updated = place.copy(
                name = newName,
                radiusMeters = newRadius ?: 150,
                keepHistory = cbKeepHistory.isChecked
            )

            viewModel.updatePlace(updated)
            dialog.dismiss()
        }

        dialog.show()
    }
}