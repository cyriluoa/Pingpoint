package com.cyril.pingpoint.ui.home

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.data.repo.AuthRepository
import com.cyril.pingpoint.data.repo.UserRepository
import com.cyril.pingpoint.domain.geofence.ReRegisterGeofencesUseCase
import com.cyril.pingpoint.domain.sync.SyncPlacesFromCloudUseCase
import com.cyril.pingpoint.geofence.GeofenceRegistrar
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val authRepo: AuthRepository,
    private val userRepo: UserRepository,
    private val geofenceRegistrar: GeofenceRegistrar,
    private val reRegisterGeofencesUseCase: ReRegisterGeofencesUseCase,
    private val syncPlacesFromCloudUseCase: SyncPlacesFromCloudUseCase
) : ViewModel() {

    private val _defaultRadius = MutableLiveData<Int>()
    val defaultRadius: LiveData<Int> = _defaultRadius

    private val _radiusUpdateResult = MutableLiveData<AppResult<Unit>>()
    val radiusUpdateResult: LiveData<AppResult<Unit>> = _radiusUpdateResult

    private val _clearFencesResult = MutableLiveData<AppResult<Unit>>()
    val clearFencesResult: LiveData<AppResult<Unit>> = _clearFencesResult

    private val _syncGeofencesResult = MutableLiveData<AppResult<Unit>>()
    val syncGeofencesResult: LiveData<AppResult<Unit>> = _syncGeofencesResult

    private val _syncPlacesResult = MutableLiveData<AppResult<Unit>>()
    val syncPlacesResult: LiveData<AppResult<Unit>> = _syncPlacesResult

    fun syncGeofences() {
        viewModelScope.launch {
            try {
                reRegisterGeofencesUseCase()
                _syncGeofencesResult.value = AppResult.Success(Unit)

            } catch (t: Throwable) {

                Log.e(
                    "PingPoint:HomeVM",
                    "syncGeofences crashed: ${t.message}",
                    t
                )

                _syncGeofencesResult.value =
                    AppResult.Error(
                        t.message ?: "Failed to sync geofences",
                        t
                    )
            }
        }
    }

    fun clearAllGeofences() {
        viewModelScope.launch {
            _clearFencesResult.value = try {
                geofenceRegistrar.removeAll()
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                AppResult.Error(t.message ?: "Failed to clear")
            }
        }
    }

    fun syncPlacesFromCloud() {
        viewModelScope.launch {
            try {
                val result = syncPlacesFromCloudUseCase()
                _syncPlacesResult.value = result

            } catch (t: Throwable) {

                Log.e(
                    "PingPoint:HomeVM",
                    "syncPlacesFromCloud crashed: ${t.message}",
                    t
                )

                _syncPlacesResult.value =
                    AppResult.Error(
                        t.message ?: "Unexpected sync failure",
                        t
                    )
            }
        }
    }

    fun logout() = authRepo.logout()

    fun loadDefaultRadius() {
        viewModelScope.launch {
            when (val res = userRepo.getCurrentUsersDefaultRadius()) {
                is AppResult.Success -> _defaultRadius.value = res.data
                is AppResult.Error -> _defaultRadius.value = 150
            }
        }
    }

    fun updateDefaultRadius(newRadius: Int) {
        viewModelScope.launch {
            val res = userRepo.updateCurrentUsersDefaultRadius(newRadius)
            _radiusUpdateResult.value = res
            if (res is AppResult.Success) {
                _defaultRadius.value = newRadius
            }
        }
    }
}
