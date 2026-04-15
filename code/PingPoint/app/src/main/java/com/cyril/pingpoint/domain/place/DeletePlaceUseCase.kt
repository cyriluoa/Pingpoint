package com.cyril.pingpoint.domain.place

import android.util.Log
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.data.repo.PlaceRepository
import com.cyril.pingpoint.geofence.GeofenceRegistrar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class DeletePlaceUseCase @Inject constructor(
    private val remoteRepo: PlaceRepository,
    private val localDao: PlaceDao,
    private val geofenceRegistrar: GeofenceRegistrar
) {

    private val TAG = "PingPoint:DeletePlaceUC"

    suspend fun execute(placeId: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {

            val id = placeId.trim()
            if (id.isBlank()) {
                Log.e(TAG, "execute() failed: blank placeId")
                return@withContext AppResult.Error("Place id required")
            }

            Log.d(TAG, "Starting delete for placeId=$id")

            // 1) Remove geofence (best-effort)
            try {
                geofenceRegistrar.remove(id)
                Log.d(TAG, "Geofence removed for placeId=$id")
            } catch (t: Throwable) {
                Log.w(TAG, "Geofence removal failed for placeId=$id: ${t.message}")
            }

            // 2) Delete local cache (best-effort)
            try {
                localDao.deleteById(id)
                Log.d(TAG, "Local Room row deleted for placeId=$id")
            } catch (t: Throwable) {
                Log.w(TAG, "Local delete failed for placeId=$id: ${t.message}")
            }

            // 3) Delete canonical remote (required)
            return@withContext try {
                remoteRepo.deletePlace(id)
                Log.i(TAG, "Delete SUCCESS for placeId=$id")
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                Log.e(TAG, "Remote delete FAILED for placeId=$id: ${t.message}", t)
                AppResult.Error(t.message ?: "Failed to delete place")
            }
        }

}
