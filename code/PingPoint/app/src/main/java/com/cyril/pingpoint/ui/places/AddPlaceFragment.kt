package com.cyril.pingpoint.ui.places

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import android.widget.Toast
import android.widget.ViewFlipper
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cyril.pingpoint.R
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import dagger.hilt.android.AndroidEntryPoint


@AndroidEntryPoint
class AddPlaceFragment : Fragment(R.layout.fragment_add_place), OnMapReadyCallback {

    private val viewModel: AddPlaceViewModel by viewModels()

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var googleMap: GoogleMap? = null
    private var selectedMarker: Marker? = null
    private var selectedLatLng: LatLng? = null

    private lateinit var btnSave: MaterialButton
    private lateinit var etSearch: TextInputEditText
    private lateinit var btnSearch: MaterialButton
    private lateinit var vfContent: ViewFlipper
    private lateinit var btnCloseResultsFab: MaterialButton
    private lateinit var cardHint: View

    private lateinit var rvResults: RecyclerView
    private lateinit var tvPlaceholder: TextView
    private lateinit var resultsAdapter: PlacePredictionsAdapter

    private var isInResultsMode = false

    // Keep a reference so we can dismiss on SavePlaceState.Saved
    private var saveDialog: AlertDialog? = null

    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        vfContent = view.findViewById(R.id.vfContent)
        btnCloseResultsFab = view.findViewById(R.id.btnCloseResultsFab)
        cardHint = view.findViewById(R.id.cardHint1)

        rvResults = view.findViewById(R.id.rvSearchResults)
        tvPlaceholder = view.findViewById(R.id.tvResultsPlaceholder)

        resultsAdapter = PlacePredictionsAdapter { item ->
            viewModel.selectPrediction(item.placeId)
        }
        rvResults.layoutManager = LinearLayoutManager(requireContext())
        rvResults.adapter = resultsAdapter

        btnSave = view.findViewById(R.id.btnSaveLocation1)
        btnSave.visibility = View.GONE
        btnSave.setOnClickListener {
            val latLng = selectedLatLng ?: run {
                Toast.makeText(requireContext(), "Select a location first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            showSavePlaceDialog(latLng)
        }

        etSearch = view.findViewById(R.id.etSearch)
        btnSearch = view.findViewById(R.id.btnSearch)

        updateSearchButtonForMapMode()
        updateSaveButtonForMapMode()

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireContext())

        val mapFragment =
            childFragmentManager.findFragmentById(R.id.mapFragment) as SupportMapFragment
        mapFragment.getMapAsync(this)

        // Clicking the input immediately switches to results mode (empty placeholder for now)
        etSearch.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus && !isInResultsMode) {
                showResultsMode(keepKeyboard = true)
            }
        }

        etSearch.setOnClickListener {
            if (!isInResultsMode) {
                showResultsMode(keepKeyboard = true)
            }
        }

        // Search button: switch to results mode and load real predictions
        btnSearch.setOnClickListener {
            showResultsMode(keepKeyboard = false)

            val mapCenter = googleMap?.cameraPosition?.target
            viewModel.search(etSearch.text?.toString().orEmpty(), mapCenter)
        }

        // Close results -> back to map
        btnCloseResultsFab.setOnClickListener {
            showMapMode()
        }

        // Observe search state -> render list + placeholder
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            if (state.isLoading) {
                tvPlaceholder.visibility = View.VISIBLE
                tvPlaceholder.text = "Searching…"
                resultsAdapter.submitList(emptyList())
                return@observe
            }

            state.errorMessage?.let { msg ->
                tvPlaceholder.visibility = View.VISIBLE
                tvPlaceholder.text = msg
                resultsAdapter.submitList(emptyList())
                return@observe
            }

            if (state.results.isEmpty()) {
                tvPlaceholder.visibility = View.VISIBLE
                tvPlaceholder.text = "Type a query and press Search to load places."
            } else {
                tvPlaceholder.visibility = View.GONE
            }

            resultsAdapter.submitList(state.results)

            state.selectedLatLng?.let { latLng ->
                val map = googleMap ?: return@let
                val title = state.selectedName ?: "Selected location"

                showMapMode()

                selectedLatLng = latLng
                selectedMarker?.remove()
                selectedMarker = map.addMarker(MarkerOptions().position(latLng).title(title))
                viewModel.clearSelected()
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f))
                btnSave.visibility = View.VISIBLE
            }
        }

        // Observe save state ONCE (not inside dialog)
        viewModel.saveState.observe(viewLifecycleOwner) { s ->
            when (s) {
                is SavePlaceState.Saving -> {
                    // Optional: disable dialog buttons if you want (not required)
                }
                is SavePlaceState.Saved -> {
                    saveDialog?.dismiss()
                    saveDialog = null
                    viewModel.clearSaveState()
                    requireActivity().onBackPressedDispatcher.onBackPressed()
                }
                is SavePlaceState.Error -> {
                    Toast.makeText(requireContext(), s.message, Toast.LENGTH_LONG).show()
                    viewModel.clearSaveState()
                }
                else -> Unit
            }
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        if (hasForegroundLocation()) {
            centerMapOnCurrentLocation(map)
        } else {
            val fallback = LatLng(51.0447, -114.0719)
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(fallback, 12f))
        }

        map.setOnMapLongClickListener { latLng ->
            selectedLatLng = latLng

            selectedMarker?.remove()
            selectedMarker = map.addMarker(
                MarkerOptions().position(latLng).title("Selected location")
            )

            map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f))
            btnSave.visibility = View.VISIBLE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        saveDialog?.dismiss()
        saveDialog = null
        googleMap = null
        selectedMarker = null
        selectedLatLng = null
    }

    private fun showResultsMode(keepKeyboard: Boolean) {
        isInResultsMode = true
        vfContent.displayedChild = 1
        cardHint.visibility = View.GONE
        btnCloseResultsFab.visibility = View.VISIBLE

        updateSearchButtonForResultsMode()
        updateSaveButtonForResultsMode()

        if (!keepKeyboard) {
            hideKeyboard()
        } else {
            etSearch.requestFocus()
        }
    }

    private fun showMapMode() {
        isInResultsMode = false
        vfContent.displayedChild = 0
        cardHint.visibility = View.VISIBLE
        btnCloseResultsFab.visibility = View.GONE

        updateSearchButtonForMapMode()
        updateSaveButtonForMapMode()
    }

    private fun hideKeyboard() {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(etSearch.windowToken, 0)
        etSearch.clearFocus()
    }

    private fun hasForegroundLocation(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarse = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    private fun centerMapOnCurrentLocation(map: GoogleMap) {
        map.isMyLocationEnabled = true

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                val latLng = LatLng(location.latitude, location.longitude)
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f))
            } else {
                val fallback = LatLng(51.0447, -114.0719)
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(fallback, 12f))
            }
        }
    }

    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    private fun showSavePlaceDialog(latLng: LatLng) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_save_place, null)

        val tilName = dialogView.findViewById<TextInputLayout>(R.id.tilPlaceName)
        val etName = dialogView.findViewById<TextInputEditText>(R.id.etPlaceName)

        val tilRadius = dialogView.findViewById<TextInputLayout>(R.id.tilRadius)
        val etRadius = dialogView.findViewById<TextInputEditText>(R.id.etRadius)

        val cbKeepHistory = dialogView.findViewById<MaterialCheckBox>(R.id.cbKeepHistory)

        // Prefill
        val state = viewModel.uiState.value
        etName.setText(state?.selectedName.orEmpty())
        etRadius.setText("150")
        cbKeepHistory.isChecked = false

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setCancelable(true)
            .create()

        // IMPORTANT: store it so observer can dismiss it
        saveDialog = dialog

        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnCancel)
        val btnSave = dialogView.findViewById<MaterialButton>(R.id.btnSave)

        fun clearErrors() {
            tilName.error = null
            tilRadius.error = null
        }

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSave.setOnClickListener {
            clearErrors()

            val name = etName.text?.toString().orEmpty().trim()
            val radiusStr = etRadius.text?.toString().orEmpty().trim()
            val radius = radiusStr.toIntOrNull()

            var ok = true
            if (name.isBlank()) {
                tilName.error = "Required"
                ok = false
            }
            // "at least 40 meters" => radius < 40 is invalid
            if (radius == null || radius < 40) {
                tilRadius.error = "Radius must be at least 40 meters"
                ok = false
            }
            if (!ok) return@setOnClickListener

            viewModel.savePlace(
                latLng = latLng,
                name = name,
                radiusMeters = radius ?: 150,
                keepHistory = cbKeepHistory.isChecked
            )
        }

        dialog.setOnDismissListener {
            saveDialog = null
            viewModel.clearSaveState()
        }

        dialog.show()
    }

    private fun updateSearchButtonForMapMode() {
        btnSearch.backgroundTintList = null
        btnSearch.background.setTint(ContextCompat.getColor(requireContext(), R.color.black))
        btnSearch.setIconTintResource(R.color.white)
    }

    private fun updateSearchButtonForResultsMode() {
        btnSearch.backgroundTintList = null
        btnSearch.background.setTint(ContextCompat.getColor(requireContext(), R.color.white))
        btnSearch.setIconTintResource(R.color.black)
    }

    private fun updateSaveButtonForMapMode() {
        btnSave.backgroundTintList = null
        btnSave.background.setTint(ContextCompat.getColor(requireContext(), R.color.black))
        btnSave.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
    }

    private fun updateSaveButtonForResultsMode() {
        btnSave.backgroundTintList = null
        btnSave.background.setTint(ContextCompat.getColor(requireContext(), R.color.white))
        btnSave.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
    }
}
