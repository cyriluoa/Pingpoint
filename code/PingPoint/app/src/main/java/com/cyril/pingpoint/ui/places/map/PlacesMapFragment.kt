package com.cyril.pingpoint.ui.places.map

import android.Manifest
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.text.TextPaint
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.RequiresPermission
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cyril.pingpoint.R
import com.cyril.pingpoint.data.local.entity.PlaceEntity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.Circle
import com.google.android.gms.maps.model.CircleOptions
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import dagger.hilt.android.AndroidEntryPoint
import kotlin.math.max

@AndroidEntryPoint
class PlacesMapFragment : Fragment(R.layout.fragment_places_map), OnMapReadyCallback {

    private val viewModel: PlacesMapViewModel by viewModels()

    private var map: GoogleMap? = null

    private lateinit var vf: android.widget.ViewFlipper
    private lateinit var etSearch: TextInputEditText
    private lateinit var btnSearch: MaterialButton
    private lateinit var btnClose: MaterialButton
    private lateinit var rvResults: RecyclerView
    private lateinit var tvPlaceholder: TextView

    private val markersById = mutableMapOf<String, Marker>()
    private val circlesById = mutableMapOf<String, Circle>()
    private var latestPlaces: List<PlaceEntity> = emptyList()

    private var hasInitialCamera = false

    companion object {
        private const val TAG = "PingPoint:PlacesMap"
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // If any of these IDs are missing in fragment_places_map.xml, fail fast with a clear message.
        vf = view.findViewById<android.widget.ViewFlipper>(R.id.vfContent)
            ?: error("fragment_places_map.xml missing view id vfContent")
        etSearch = view.findViewById<TextInputEditText>(R.id.etSearch)
            ?: error("fragment_places_map.xml missing view id etSearch")
        btnSearch = view.findViewById<MaterialButton>(R.id.btnSearch)
            ?: error("fragment_places_map.xml missing view id btnSearch")
        btnClose = view.findViewById<MaterialButton>(R.id.btnCloseResultsFab)
            ?: error("fragment_places_map.xml missing view id btnCloseResultsFab")
        rvResults = view.findViewById<RecyclerView>(R.id.rvSearchResults)
            ?: error("fragment_places_map.xml missing view id rvSearchResults")
        tvPlaceholder = view.findViewById<TextView>(R.id.tvResultsPlaceholder)
            ?: error("fragment_places_map.xml missing view id tvResultsPlaceholder")

        rvResults.layoutManager = LinearLayoutManager(requireContext())
        val adapter = PlacesMapSearchAdapter { place ->
            vf.displayedChild = 0
            btnClose.visibility = View.GONE
            etSearch.clearFocus()
            focusPlace(place)
        }
        rvResults.adapter = adapter

        // Map init
        val mapFragment = childFragmentManager
            .findFragmentById(R.id.mapFragment) as? SupportMapFragment
            ?: error("fragment_places_map.xml missing fragment id mapFragment (SupportMapFragment)")
        mapFragment.getMapAsync(this)

        // When focusing search -> switch to results mode
        etSearch.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                vf.displayedChild = 1
                btnClose.visibility = View.VISIBLE
                renderResults(adapter, etSearch.text?.toString().orEmpty())
            }
        }

        // Search button -> results mode + focus
        btnSearch.setOnClickListener {
            vf.displayedChild = 1
            btnClose.visibility = View.VISIBLE
            etSearch.requestFocus()
            renderResults(adapter, etSearch.text?.toString().orEmpty())
        }

        // Live filter while typing
        etSearch.doAfterTextChanged {
            if (vf.displayedChild == 1) {
                renderResults(adapter, it?.toString().orEmpty())
            }
        }

        // Close results -> map mode
        btnClose.setOnClickListener {
            vf.displayedChild = 0
            btnClose.visibility = View.GONE
            etSearch.clearFocus()
        }

        // Observe places
        viewModel.places.observe(viewLifecycleOwner) { places ->
            latestPlaces = places
            renderAllIfReady()

            if (vf.displayedChild == 1) {
                renderResults(adapter, etSearch.text?.toString().orEmpty())
            }
        }

        viewModel.error.observe(viewLifecycleOwner) { msg ->
            if (!msg.isNullOrBlank()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
            }
        }

        viewModel.start()
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap
        googleMap.uiSettings.isMapToolbarEnabled = false
        googleMap.uiSettings.isMyLocationButtonEnabled = false

        googleMap.setOnMapClickListener {
            if (vf.displayedChild == 1) {
                vf.displayedChild = 0
                btnClose.visibility = View.GONE
                etSearch.clearFocus()
            }
        }

        renderAllIfReady()
    }

    private fun renderResults(adapter: PlacesMapSearchAdapter, queryRaw: String) {
        val q = queryRaw.trim()
        val filtered = if (q.isBlank()) {
            latestPlaces
        } else {
            latestPlaces.filter { it.name.contains(q, ignoreCase = true) }
        }

        tvPlaceholder.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(filtered)
    }

    private fun renderAllIfReady() {
        val gmap = map ?: return

        // Remove deleted
        val validIds = latestPlaces.map { it.id }.toSet()
        markersById.keys.filter { it !in validIds }.forEach { id ->
            markersById.remove(id)?.remove()
            circlesById.remove(id)?.remove()
        }

        // Upsert markers/circles
        for (p in latestPlaces) {
            val pos = LatLng(p.lat, p.lng)

            val label = "${p.name} • ${p.radiusMeters}m"
            val icon = BitmapDescriptorFactory.fromBitmap(makeLabelMarkerBitmap(label))

            val m = markersById[p.id]
            if (m == null) {
                val marker = gmap.addMarker(
                    MarkerOptions()
                        .position(pos)
                        .icon(icon)
                        .anchor(0.5f, 1f)
                )
                if (marker != null) markersById[p.id] = marker
            } else {
                m.position = pos
                m.setIcon(icon)
            }

            val c = circlesById[p.id]
            if (c == null) {
                circlesById[p.id] = gmap.addCircle(
                    CircleOptions()
                        .center(pos)
                        .radius(p.radiusMeters.toDouble())
                        .strokeWidth(2f)
                )
            } else {
                c.center = pos
                c.radius = p.radiusMeters.toDouble()
            }
        }

        if (!hasInitialCamera) {
            hasInitialCamera = true
            moveCameraInitial()
        }
    }

    /**
     * Initial camera rules:
     * - If we have places: fit bounds
     * - Else: try current location
     * - Else: leave map as-is
     */
    private fun moveCameraInitial() {
        val gmap = map ?: return

        if (latestPlaces.isNotEmpty()) {
            val builder = LatLngBounds.Builder()
            latestPlaces.forEach { builder.include(LatLng(it.lat, it.lng)) }

            runCatching {
                val bounds = builder.build()
                val paddingPx = (resources.displayMetrics.density * 80).toInt()
                gmap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, paddingPx))
            }.onFailure {
                // If only 1 point, LatLngBounds.Builder.build() can still be fine, but
                // as a fallback just zoom to the first place.
                val first = latestPlaces.first()
                gmap.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(LatLng(first.lat, first.lng), 15f)
                )
            }

            return
        }

        // No places -> try current location (requires runtime permission in real flow)
        tryMoveToCurrentLocation()
    }

    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    private fun tryMoveToCurrentLocation() {
        val gmap = map ?: return
        val fused = LocationServices.getFusedLocationProviderClient(requireContext())
        fused.lastLocation
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    val here = LatLng(loc.latitude, loc.longitude)
                    gmap.moveCamera(CameraUpdateFactory.newLatLngZoom(here, 14f))
                } else {
                    Log.d(TAG, "lastLocation=null (permission off or no cached fix)")
                }
            }
            .addOnFailureListener { t ->
                Log.e(TAG, "lastLocation failed: ${t.message}", t)
            }
    }

    private fun focusPlace(place: PlaceEntity) {
        val gmap = map ?: return
        val pos = LatLng(place.lat, place.lng)
        gmap.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, radiusToZoom(place.radiusMeters)))
    }

    private fun radiusToZoom(radiusMeters: Int): Float = when {
        radiusMeters <= 75 -> 17f
        radiusMeters <= 150 -> 16f
        radiusMeters <= 300 -> 15f
        radiusMeters <= 600 -> 14f
        else -> 13f
    }

    private fun makeLabelMarkerBitmap(text: String): Bitmap {
        val density = resources.displayMetrics.density
        val paddingH = (12 * density).toInt()
        val paddingV = (8 * density).toInt()
        val radius = (14 * density)
        val textSize = 13f * density

        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val textWidth = paint.measureText(text).toInt()
        val textHeight = (paint.fontMetrics.bottom - paint.fontMetrics.top).toInt()

        val w = max(1, textWidth + paddingH * 2)
        val h = max(1, textHeight + paddingV * 2)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 20, 20, 20)
        }

        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        val x = paddingH.toFloat()
        val y = paddingV.toFloat() - paint.fontMetrics.top
        canvas.drawText(text, x, y, paint)

        return bmp
    }

    override fun onDestroyView() {
        super.onDestroyView()
        markersById.clear()
        circlesById.clear()
        map = null
    }
}