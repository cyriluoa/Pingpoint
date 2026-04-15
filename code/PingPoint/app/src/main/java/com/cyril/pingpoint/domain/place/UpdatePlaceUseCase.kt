package com.cyril.pingpoint.domain.place

import android.Manifest
import android.util.Log
import androidx.annotation.RequiresPermission
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.local.toEntity
import com.cyril.pingpoint.data.local.toModel
import com.cyril.pingpoint.data.model.Place
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.data.repo.PlaceRepository
import com.cyril.pingpoint.geofence.GeofenceRegistrar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class UpdatePlaceUseCase @Inject constructor(
    private val remoteRepo: PlaceRepository,
    private val localDao: PlaceDao,
    private val geofenceRegistrar: GeofenceRegistrar
) {
    companion object {
        private const val TAG = "PingPoint:UpdatePlaceUC"
    }
    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    suspend fun execute(updated: Place): AppResult<Unit> =
        withContext(Dispatchers.IO) {

            val id = updated.id.trim()
            if (id.isBlank()) {
                Log.e(TAG, "execute() failed: blank placeId")
                return@withContext AppResult.Error("Place id required")
            }

            // Load "old" for rollback (prefer Room; fallback to Firestore list if needed later)
            val oldEntity = try {
                localDao.getById(id)
            } catch (t: Throwable) {
                Log.e(TAG, "Failed reading old place from Room id=$id: ${t.message}", t)
                null
            }

            val old = oldEntity?.toModel(emptyList())
            if (old == null) {
                Log.e(TAG, "execute() failed: old place not found locally id=$id")
                return@withContext AppResult.Error("Cannot update: place not found locally. Please refresh.")
            }

            // Enforce "no location change"
            if (updated.lat != old.lat || updated.lng != old.lng) {
                Log.w(TAG, "Location change attempted for id=$id; rejecting update")
                return@withContext AppResult.Error("Location cannot be changed for an existing place")
            }

            Log.d(TAG, "Starting update for id=$id (radius ${old.radiusMeters} -> ${updated.radiusMeters})")

            // ---- STEP 1: Update Firestore ----
            val remoteRes = try {
                remoteRepo.updatePlace(updated)
            } catch (t: Throwable) {
                Log.e(TAG, "Remote update threw for id=$id: ${t.message}", t)
                return@withContext AppResult.Error(t.message ?: "Remote update failed")
            }

            if (remoteRes is AppResult.Error) {
                Log.e(TAG, "Remote update failed for id=$id: ${remoteRes.message}")
                return@withContext remoteRes
            }
            Log.d(TAG, "Remote update OK for id=$id")

            // ---- STEP 2: Update Room ----
            try {
                localDao.upsert(updated.toEntity())
                Log.d(TAG, "Local Room update OK for id=$id")
            } catch (t: Throwable) {
                Log.e(TAG, "Local Room update FAILED for id=$id: ${t.message}", t)

                // Rollback Firestore to old
                val rb = safeRollbackRemote(old)
                return@withContext AppResult.Error(
                    buildString {
                        append("Local update failed. Rolled back remote=")
                        append(rb)
                        append(". Error: ")
                        append(t.message ?: "unknown")
                    }
                )
            }

            // ---- STEP 3: Update geofence (remove + add) ----
            try {


                geofenceRegistrar.replace(updated)

                Log.i(TAG, "Update SUCCESS for id=$id")
                return@withContext AppResult.Success(Unit)

            } catch (t: Throwable) {
                Log.e(TAG, "Geofence update FAILED for id=$id: ${t.message}", t)

                // Rollback local + remote to old
                val localRbOk = safeRollbackLocal(old)
                val remoteRbOk = safeRollbackRemote(old)

                return@withContext AppResult.Error(
                    buildString {
                        append("Geofence update failed. Rolled back local=")
                        append(localRbOk)
                        append(", remote=")
                        append(remoteRbOk)
                        append(". Error: ")
                        append(t.message ?: "unknown")
                    }
                )
            }
        }

    private suspend fun safeRollbackLocal(old: Place): Boolean {
        return try {
            localDao.upsert(old.toEntity())
            Log.w(TAG, "Rollback local OK id=${old.id}")
            true
        } catch (t: Throwable) {
            Log.e(TAG, "Rollback local FAILED id=${old.id}: ${t.message}", t)
            false
        }
    }

    private suspend fun safeRollbackRemote(old: Place): Boolean {
        return try {
            val res = remoteRepo.updatePlace(old)
            val ok = res is AppResult.Success
            if (ok) Log.w(TAG, "Rollback remote OK id=${old.id}")
            else Log.e(TAG, "Rollback remote returned error id=${old.id}: ${(res as AppResult.Error).message}")
            ok
        } catch (t: Throwable) {
            Log.e(TAG, "Rollback remote threw id=${old.id}: ${t.message}", t)
            false
        }
    }
}
