package com.cyril.pingpoint.ui.places

import com.google.android.gms.maps.model.LatLng

data class SearchUiState(
    val isLoading: Boolean = false,
    val results: List<PlacePredictionUi> = emptyList(),
    val errorMessage: String? = null,
    val selectedLatLng: LatLng? = null,
    val selectedName: String? = null
)
