package com.cyril.pingpoint.domain.sync

import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.local.entity.PlaceEntity
import com.cyril.pingpoint.data.model.Place
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.data.repo.FirebasePlaceRepository
import com.cyril.pingpoint.domain.geofence.ReRegisterGeofencesUseCase
import javax.inject.Inject

class SyncPlacesFromCloudUseCase @Inject constructor(
    private val firebasePlaceRepository: FirebasePlaceRepository,
    private val placeDao: PlaceDao,
    private val reRegisterGeofencesUseCase: ReRegisterGeofencesUseCase
) {

    suspend operator fun invoke(): AppResult<Unit> {

        // 1️⃣ Fetch from Firestore
        val remoteResult = firebasePlaceRepository.getPlaces()

        if (remoteResult is AppResult.Error) {
            return remoteResult
        }

        val remotePlaces = (remoteResult as AppResult.Success).data

        // 2️⃣ Replace local DB with cloud truth
        placeDao.clearAll()

        val entities = remotePlaces.map { place: Place ->
            PlaceEntity(
                id = place.id,
                name = place.name,
                lat = place.lat,
                lng = place.lng,
                radiusMeters = place.radiusMeters,
                createdAt = place.createdAt,
                keepHistory = place.keepHistory
            )
        }

        entities.forEach { placeDao.upsert(it) }

        // 3️⃣ Re-register fences
        reRegisterGeofencesUseCase()

        return AppResult.Success(Unit)
    }
}