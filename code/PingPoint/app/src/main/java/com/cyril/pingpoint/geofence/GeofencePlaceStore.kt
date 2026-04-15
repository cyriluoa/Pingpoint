package com.cyril.pingpoint.geofence

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeofencePlaceStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("pingpoint_geofence", Context.MODE_PRIVATE)
    private val KEY = "place_name_map"

    fun putPlaceName(placeId: String, name: String) {
        val id = placeId.trim()
        if (id.isBlank()) return

        val json = JSONObject(prefs.getString(KEY, "{}") ?: "{}")
        json.put(id, name)
        prefs.edit().putString(KEY, json.toString()).apply()
    }

    fun getPlaceName(placeId: String): String? {
        val id = placeId.trim()
        if (id.isBlank()) return null

        val json = JSONObject(prefs.getString(KEY, "{}") ?: "{}")
        return json.optString(id, null)
    }

    fun removePlace(placeId: String) {
        val id = placeId.trim()
        if (id.isBlank()) return

        val json = JSONObject(prefs.getString(KEY, "{}") ?: "{}")
        json.remove(id)
        prefs.edit().putString(KEY, json.toString()).apply()
    }
}
