package com.cyril.pingpoint.data.repo

import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.ui.places.PlacePredictionUi
import com.google.android.gms.maps.model.LatLng

interface PlacesSearchRepository {
    suspend fun autocomplete(query: String, biasCenter: LatLng?): AppResult<List<PlacePredictionUi>>
    suspend fun fetchLatLng(placeId: String): AppResult<Pair<LatLng, String?>>
}
