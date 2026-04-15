package com.cyril.pingpoint.data.model

data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val createdAt: Long = 0L,
    val lastLoginAt: Long = 0L,
    val defaultRadiusMeters: Int = 150
)
