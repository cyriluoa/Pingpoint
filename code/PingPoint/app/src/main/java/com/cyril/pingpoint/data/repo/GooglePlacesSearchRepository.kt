package com.cyril.pingpoint.data.repo

import android.util.Log
import com.cyril.pingpoint.ui.places.PlacePredictionUi
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.model.RectangularBounds
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GooglePlacesSearchRepository @Inject constructor(
    private val placesClient: PlacesClient
) : PlacesSearchRepository {

    private var token: AutocompleteSessionToken? = null

    override suspend fun autocomplete(
        query: String,
        biasCenter: LatLng?
    ): AppResult<List<PlacePredictionUi>> {
        return try {
            val q = query.trim()
            if (q.isEmpty()) return AppResult.Success(emptyList())

            if (token == null) token = AutocompleteSessionToken.newInstance()

            val center = biasCenter ?: LatLng(51.0447, -114.0719)

            // ~10km-ish bounding box around center (MVP)
            val delta = 0.09
            val sw = LatLng(center.latitude - delta, center.longitude - delta)
            val ne = LatLng(center.latitude + delta, center.longitude + delta)
            val bounds = RectangularBounds.newInstance(sw, ne)

            val request = FindAutocompletePredictionsRequest.builder()
                .setSessionToken(token)
                .setQuery(q)
                .setLocationBias(bounds)
                .build()

            val response = placesClient.findAutocompletePredictions(request).await()

            val list = response.autocompletePredictions
                .map { p ->
                    PlacePredictionUi(
                        placeId = p.placeId,
                        primaryText = p.getPrimaryText(null).toString(),
                        secondaryText = p.getSecondaryText(null).toString()
                    )
                }
                .take(10)

            AppResult.Success(list)
        } catch (e: Exception) {
            Log.e("PlacesRepo", "autocomplete failed", e)
            AppResult.Error(e.message ?: "Autocomplete failed", e)
        }
    }

    override suspend fun fetchLatLng(placeId: String): AppResult<Pair<LatLng, String?>> {
        return try {
            val id = placeId.trim()
            if (id.isEmpty()) return AppResult.Error("Invalid placeId.")

            if (token == null) token = AutocompleteSessionToken.newInstance()

            // Places SDK v5.x uses LOCATION + DISPLAY_NAME
            val fields = listOf(
                Place.Field.LOCATION,
                Place.Field.DISPLAY_NAME
            )

            val request = FetchPlaceRequest.builder(id, fields)
                .setSessionToken(token)
                .build()

            val resp = placesClient.fetchPlace(request).await()

            val location: LatLng = resp.place.location
                ?: return AppResult.Error("No coordinates returned for this place.")

            val name: String? = resp.place.displayName

            // End the session after user picks a place
            token = null

            AppResult.Success<Pair<LatLng, String?>>(location to name)
        } catch (e: Exception) {
            Log.e("PlacesRepo", "fetchLatLng failed", e)
            AppResult.Error(e.message ?: "Fetch place failed", e)
        }
    }
}
