package com.cyril.pingpoint.domain.place

import android.Manifest
import androidx.annotation.RequiresPermission
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.local.toEntity
import com.cyril.pingpoint.data.model.Place
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.data.repo.PlaceRepository
import com.cyril.pingpoint.geofence.GeofenceRegistrar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class CreatePlaceUseCase @Inject constructor(
    private val remoteRepo: PlaceRepository,
    private val localDao: PlaceDao,
    private val geofenceRegistrar: GeofenceRegistrar
) {
    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    suspend fun execute(place: Place): AppResult<String> =
        withContext(Dispatchers.IO) {

            // ---- STEP 1: Firestore ----
            val remoteResult = remoteRepo.addPlace(place)
            if (remoteResult !is AppResult.Success) {
                return@withContext remoteResult
            }

            val placeId = remoteResult.data
            val finalPlace = place.copy(id = placeId)

            // ---- STEP 2: Room ----
            try {
                localDao.upsert(finalPlace.toEntity())
            } catch (t: Throwable) {
                // rollback Firestore
                safeDeleteRemote(placeId)
                return@withContext AppResult.Error("Local save failed: ${t.message}")
            }

            // ---- STEP 3: Geofence ----
            try {
                geofenceRegistrar.add(finalPlace)
            } catch (t: Throwable) {
                // rollback Room + Firestore
                safeDeleteLocal(placeId)
                safeDeleteRemote(placeId)
                return@withContext AppResult.Error("Geofence registration failed: ${t.message}")
            }

            AppResult.Success(placeId)
        }

    private suspend fun safeDeleteRemote(placeId: String) {
        try {
            remoteRepo.deletePlace(placeId)
        } catch (_: Throwable) {
            // best-effort rollback only
        }
    }

    private suspend fun safeDeleteLocal(placeId: String) {
        try {
            localDao.deleteById(placeId)
        } catch (_: Throwable) {
            // best-effort rollback only
        }
    }
}
