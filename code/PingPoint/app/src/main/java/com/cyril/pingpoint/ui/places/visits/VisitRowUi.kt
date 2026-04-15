package com.cyril.pingpoint.ui.places.visits


data class VisitRowUi(
    val id: String,
    val enterAt: Long,
    val exitAt: Long?,   // null => Yet to exit
    val durationMillis: Long?
)