package com.cyril.pingpoint.data.model

data class Place(
    val id: String = "",
    val name: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val radiusMeters: Int = 150,
    val groupIds: List<String> = emptyList(),
    val createdAt: Long = 0L,
    val keepHistory: Boolean = false
)
