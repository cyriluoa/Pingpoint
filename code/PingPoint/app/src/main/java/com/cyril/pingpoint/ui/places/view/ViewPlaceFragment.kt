package com.cyril.pingpoint.ui.places.view

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.navArgs
import com.cyril.pingpoint.R
import com.cyril.pingpoint.data.model.Place
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.Circle
import com.google.android.gms.maps.model.CircleOptions
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ViewPlaceFragment : Fragment(R.layout.fragment_view_place), OnMapReadyCallback {


    private val viewModel: ViewPlaceViewModel by viewModels()

    private var map: GoogleMap? = null
    private var marker: Marker? = null
    private var circle: Circle? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val mapFragment = childFragmentManager
            .findFragmentById(R.id.mapFragment) as SupportMapFragment
        mapFragment.getMapAsync(this)

        viewModel.place.observe(viewLifecycleOwner) { place ->
            // If map is ready, render immediately; otherwise it will render in onMapReady()
            place?.let { renderPlaceIfReady(it) }
        }

        viewModel.error.observe(viewLifecycleOwner) { msg ->
            if (!msg.isNullOrBlank()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
            }
        }

        val placeId = requireArguments().getString("placeId").orEmpty()
        viewModel.load(placeId)

    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap
        googleMap.uiSettings.isMapToolbarEnabled = false
        googleMap.uiSettings.isMyLocationButtonEnabled = false

        // Render if data already loaded
        viewModel.place.value?.let { renderPlaceIfReady(it) }
    }

    private fun renderPlaceIfReady(place: Place) {
        val gmap = map ?: return

        val latLng = LatLng(place.lat, place.lng)

        // Marker
        marker?.remove()
        marker = gmap.addMarker(
            MarkerOptions()
                .position(latLng)
                .title(place.name)
        )

        // Circle (radius in meters)
        circle?.remove()
        circle = gmap.addCircle(
            CircleOptions()
                .center(latLng)
                .radius(place.radiusMeters.toDouble())
                .strokeWidth(2f)
            // No explicit colors (per your usual rule). Defaults apply.
        )

        // Camera framing: zoom heuristic based on radius
        val zoom = radiusToZoom(place.radiusMeters)
        gmap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, zoom))
    }

    private fun radiusToZoom(radiusMeters: Int): Float {
        // Simple heuristic; tweak later if needed.
        return when {
            radiusMeters <= 75 -> 17f
            radiusMeters <= 150 -> 16f
            radiusMeters <= 300 -> 15f
            radiusMeters <= 600 -> 14f
            else -> 13f
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        marker = null
        circle = null
        map = null
    }
}
