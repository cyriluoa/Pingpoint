// data/local/dao/PlaceWithVisitCount.kt
package com.cyril.pingpoint.data.local.dao

data class PlaceWithVisitCount(
    val id: String,
    val name: String,
    val lat: Double,
    val lng: Double,
    val radiusMeters: Int,
    val createdAt: Long,
    val keepHistory: Boolean,
    val visitCount: Int
)