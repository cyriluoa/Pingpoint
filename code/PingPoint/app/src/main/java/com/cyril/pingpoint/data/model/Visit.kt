package com.cyril.pingpoint.data.model

data class Visit(
    val id: String = "",
    val placeId: String = "",
    val enterAt: Long = 0L,
    val exitAt: Long? = null,
    val status: String = "OPEN",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)