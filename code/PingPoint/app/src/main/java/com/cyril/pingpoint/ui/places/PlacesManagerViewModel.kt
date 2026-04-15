package com.cyril.pingpoint.ui.places

import android.Manifest
import android.util.Log
import androidx.annotation.RequiresPermission
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.model.Place
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.domain.place.DeletePlaceUseCase
import com.cyril.pingpoint.domain.place.UpdatePlaceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

@HiltViewModel
class PlacesManagerViewModel @Inject constructor(
    private val placeDao: PlaceDao,
    private val deletePlaceUseCase: DeletePlaceUseCase,
    private val updatePlaceUseCase: UpdatePlaceUseCase
) : ViewModel() {


    private val TAG = "PingPoint:PlacesVM"

    private val _places = MutableLiveData<List<PlaceRowUi>>(emptyList())
    val places: LiveData<List<PlaceRowUi>> = _places

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>(null)
    val errorMessage: LiveData<String?> = _errorMessage

    private val _deleteResult = MutableLiveData<AppResult<Unit>?>(null)
    val deleteResult: LiveData<AppResult<Unit>?> = _deleteResult

    // keep updateResult for later
    private val _updateResult = MutableLiveData<AppResult<Unit>?>(null)
    val updateResult: LiveData<AppResult<Unit>?> = _updateResult

    private val searchQuery = MutableStateFlow("")
    private var observePlacesJob: Job? = null

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun startObservingPlaces() {
        observePlacesJob?.cancel()

        observePlacesJob = viewModelScope.launch {
            searchQuery
                .debounce(250)
                .distinctUntilChanged()
                .collectLatest { query ->
                    placeDao.observeAllWithMostVisitCounts(query.trim()).collectLatest { rows ->
                        val ui = rows.map { r ->
                            PlaceRowUi(
                                place = Place(
                                    id = r.id,
                                    name = r.name,
                                    lat = r.lat,
                                    lng = r.lng,
                                    radiusMeters = r.radiusMeters,
                                    createdAt = r.createdAt,
                                    keepHistory = r.keepHistory,
                                    groupIds = emptyList()
                                ),
                                visitCount = r.visitCount
                            )
                        }
                        _places.postValue(ui)
                    }
                }
        }
    }

    fun deletePlace(placeId: String) {
        viewModelScope.launch {
            _deleteResult.value = null

            when (val res = deletePlaceUseCase.execute(placeId)) {
                is AppResult.Success -> {
                    // No manual list mutation; Room observer will refresh list.
                    _deleteResult.value = res
                    Log.d(TAG, "deletePlace() success id=$placeId")
                }
                is AppResult.Error -> {
                    _deleteResult.value = res
                    _errorMessage.value = res.message
                    Log.e(TAG, "deletePlace() failed: ${res.message}", res.throwable)
                }
            }
        }
    }

    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    fun updatePlace(place: Place) {
        viewModelScope.launch {
            _updateResult.value = null

            when (val res = updatePlaceUseCase.execute(place)) {
                is AppResult.Success -> {
                    // No manual list mutation; Room observer will refresh list (and visitCount stays accurate).
                    _updateResult.value = res
                    Log.d(TAG, "updatePlace() success id=${place.id}")
                }
                is AppResult.Error -> {
                    _updateResult.value = res
                    _errorMessage.value = res.message
                    Log.e(TAG, "updatePlace() failed: ${res.message}", res.throwable)
                }
            }
        }
    }

    fun clearDeleteResult() { _deleteResult.value = null }


    fun clearError() { _errorMessage.value = null }
    fun clearResults() { _deleteResult.value = null; _updateResult.value = null }
}

