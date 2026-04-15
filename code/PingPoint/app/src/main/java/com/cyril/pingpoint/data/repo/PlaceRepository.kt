package com.cyril.pingpoint.data.repo

import com.cyril.pingpoint.data.model.Place

interface PlaceRepository {

    /** Adds a place under users/{uid}/places/{placeId}. Returns the placeId. */
    suspend fun addPlace(place: Place): AppResult<String>

    /** Fetches all places under users/{uid}/places. */
    suspend fun getPlaces(): AppResult<List<Place>>

    /** Updates an existing place. place.id must be non-blank. */
    suspend fun updatePlace(place: Place): AppResult<Unit>

    /** Deletes a place by id. */
    suspend fun deletePlace(placeId: String): AppResult<Unit>
}
