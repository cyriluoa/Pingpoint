package com.cyril.pingpoint.data.repo

import com.cyril.pingpoint.data.model.PlaceGroup

interface GroupRepository {
    /**
     * Creates/overwrites the group doc at users/{uid}/groups/{groupId}
     * and assigns the groupId to each place doc in users/{uid}/places/{placeId}
     * by adding to the place's groupIds array.
     */
    suspend fun createGroupAndAssignPlaces(
        uid: String,
        group: PlaceGroup,
        placeIds: List<String>
    ): AppResult<Unit>
}