package com.cyril.pingpoint.ui.places

sealed class SavePlaceState {
    data object Idle : SavePlaceState()
    data object Saving : SavePlaceState()
    data class Saved(val placeId: String) : SavePlaceState()
    data class Error(val message: String) : SavePlaceState()
}
