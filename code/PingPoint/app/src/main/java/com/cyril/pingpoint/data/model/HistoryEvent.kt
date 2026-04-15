package com.cyril.pingpoint.data.model

data class HistoryEvent(
    val id: String = "",
    val type: String = "TASK_DONE",   // or "GEOFENCE_ENTER"
    val placeId: String? = null,
    val taskId: String? = null,
    val message: String = "",
    val createdAt: Long = 0L
)
