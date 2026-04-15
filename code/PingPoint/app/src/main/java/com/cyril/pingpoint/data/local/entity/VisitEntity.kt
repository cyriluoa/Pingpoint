package com.cyril.pingpoint.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "visits",
    indices = [
        Index(value = ["placeId"]),
        Index(value = ["status"]),
        Index(value = ["needsSync"])
    ]
)
data class VisitEntity(
    @PrimaryKey val id: String,
    val placeId: String,
    val enterAt: Long,
    val exitAt: Long?,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long,
    val needsSync: Int
)