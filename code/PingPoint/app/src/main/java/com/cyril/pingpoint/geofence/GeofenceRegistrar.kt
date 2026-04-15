package com.cyril.pingpoint.geofence

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.annotation.RequiresPermission
import com.cyril.pingpoint.data.model.Place
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeofenceRegistrar @Inject constructor(
    @ApplicationContext private val context: Context,
    private val geofencingClient: GeofencingClient
) {

    private val pendingIntent: PendingIntent by lazy {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        PendingIntent.getBroadcast(
            context,
            2001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    suspend fun add(place: Place) {
        val id = place.id.trim()
        if (id.isBlank()) throw IllegalArgumentException("Place id required for geofence")

        val transitions =
            Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT

        val geofence = Geofence.Builder()
            .setRequestId(id)
            .setCircularRegion(place.lat, place.lng, place.radiusMeters.toFloat())
            .setTransitionTypes(transitions)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .build()


        val request = GeofencingRequest.Builder()
            .setInitialTrigger(0)
            .addGeofence(geofence)
            .build()

        try {
            Log.d("PingPoint:Geofence", "Registering geofence for placeId=$id")
            geofencingClient.addGeofences(request, pendingIntent).await()
            Log.d("PingPoint:Geofence", "Registered geofence OK for placeId=$id")
        } catch (t: Throwable) {
            Log.e("PingPoint:Geofence", "addGeofences failed: ${t.message}", t)
            throw t
        }
    }

    suspend fun remove(placeId: String) {
        val id = placeId.trim()
        if (id.isBlank()) return
        geofencingClient.removeGeofences(listOf(id)).await()
    }

    suspend fun removeAll() {
        try {
            Log.w("PingPoint:Geofence", "Removing ALL geofences for this PendingIntent")
            geofencingClient.removeGeofences(pendingIntent).await()
            Log.w("PingPoint:Geofence", "All geofences removed successfully")
        } catch (t: Throwable) {
            Log.e("PingPoint:Geofence", "removeAll geofences failed: ${t.message}", t)
            throw t
        }
    }

    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    suspend fun replace(place: Place) {
        remove(place.id)
        add(place)
    }

    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    suspend fun reRegisterAll(places: List<Place>) {

        Log.w("PingPoint:Geofence", "Starting full geofence re-registration. count=${places.size}")

        try {
            // Step 1: Clear everything tied to this PendingIntent
            removeAll()
        } catch (t: Throwable) {
            Log.e("PingPoint:Geofence", "removeAll failed during reRegisterAll: ${t.message}", t)
            // Do NOT abort — continue trying to re-add
        }

        var successCount = 0
        var failureCount = 0

        for (place in places) {
            try {
                add(place)
                successCount++
            } catch (t: Throwable) {
                Log.e(
                    "PingPoint:Geofence",
                    "Failed to re-register placeId=${place.id}: ${t.message}",
                    t
                )
                failureCount++
            }
        }

        Log.w(
            "PingPoint:Geofence",
            "Re-registration complete. success=$successCount failure=$failureCount"
        )
    }




}
