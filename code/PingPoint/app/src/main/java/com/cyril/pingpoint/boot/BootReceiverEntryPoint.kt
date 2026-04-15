package com.cyril.pingpoint.boot

import com.cyril.pingpoint.domain.geofence.ReRegisterGeofencesUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BootReceiverEntryPoint {
    fun reRegisterGeofencesUseCase(): ReRegisterGeofencesUseCase
}