package com.cyril.pingpoint.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "history_events",
    indices = [
        Index(value = ["placeId"]),
        Index(value = ["createdAt"])
    ]
)
data class HistoryEventEntity(
    @PrimaryKey val id: String,              // UUID
    val type: String,                        // "GEOFENCE_ENTER" / "GEOFENCE_EXIT"
    val placeId: String?,                    // required for geofence events
    val taskId: String? = null,              // null for now
    val message: String,
    val createdAt: Long
)