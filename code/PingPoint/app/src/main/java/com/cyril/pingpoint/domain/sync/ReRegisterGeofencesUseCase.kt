package com.cyril.pingpoint.domain.geofence

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.local.entity.PlaceEntity
import com.cyril.pingpoint.data.model.Place
import com.cyril.pingpoint.geofence.GeofenceRegistrar
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class ReRegisterGeofencesUseCase @Inject constructor(
    private val placeDao: PlaceDao,
    private val registrar: GeofenceRegistrar,
    @ApplicationContext private val context: Context
) {

    suspend operator fun invoke() {

        // 1️⃣ Check location permission
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!granted) {
            // Silent skip — cannot register without permission
            return
        }

        // 2️⃣ Fetch all local places
        val entities: List<PlaceEntity> = placeDao.getAll()

        if (entities.isEmpty()) return

        // 3️⃣ Map to domain model
        val places = entities.map {
            Place(
                id = it.id,
                name = it.name,
                lat = it.lat,
                lng = it.lng,
                radiusMeters = it.radiusMeters,
                createdAt = it.createdAt
            )
        }

        // 4️⃣ Re-register everything safely
        registrar.reRegisterAll(places)
    }
}