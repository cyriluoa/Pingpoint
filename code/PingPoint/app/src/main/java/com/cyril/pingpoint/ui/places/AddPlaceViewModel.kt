package com.cyril.pingpoint.ui.places

import android.Manifest
import androidx.annotation.RequiresPermission
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.model.Place
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.data.repo.PlacesSearchRepository
import com.cyril.pingpoint.domain.place.CreatePlaceUseCase
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddPlaceViewModel @Inject constructor(
    private val placesRepo: PlacesSearchRepository,
    private val createPlaceUseCase: CreatePlaceUseCase
) : ViewModel() {


    private val _uiState = MutableLiveData(SearchUiState())
    val uiState: LiveData<SearchUiState> = _uiState

    private val _saveState = MutableLiveData<SavePlaceState>(SavePlaceState.Idle)
    val saveState: LiveData<SavePlaceState> = _saveState

    fun search(query: String, biasCenter: LatLng?) {
        val q = query.trim()
        if (q.length < 1) {
            _uiState.value = _uiState.value?.copy(
                isLoading = false,
                results = emptyList(),
                errorMessage = "Type at least 1 character, then press Search."
            )
            return
        }

        _uiState.value = _uiState.value?.copy(
            isLoading = true,
            results = emptyList(),
            errorMessage = null
        )

        viewModelScope.launch {
            when (val res = placesRepo.autocomplete(q, biasCenter)) {
                is AppResult.Success -> {
                    _uiState.postValue(
                        _uiState.value?.copy(
                            isLoading = false,
                            results = res.data, // already take(10) in repo
                            errorMessage = null
                        )
                    )
                }
                is AppResult.Error -> {
                    _uiState.postValue(
                        _uiState.value?.copy(
                            isLoading = false,
                            results = emptyList(),
                            errorMessage = res.message
                        )
                    )
                }
            }
        }
    }

    fun selectPrediction(placeId: String) {
        _uiState.value = _uiState.value?.copy(
            isLoading = true,
            errorMessage = null
        )

        viewModelScope.launch {
            when (val res = placesRepo.fetchLatLng(placeId)) {
                is AppResult.Success -> {
                    val (latLng, name) = res.data
                    _uiState.postValue(
                        _uiState.value?.copy(
                            isLoading = false,
                            selectedLatLng = latLng,
                            selectedName = name
                        )
                    )
                }
                is AppResult.Error -> {
                    _uiState.postValue(
                        _uiState.value?.copy(
                            isLoading = false,
                            errorMessage = res.message
                        )
                    )
                }
            }
        }
    }

    fun clearSelected() {
        _uiState.value = _uiState.value?.copy(
            selectedLatLng = null,
            selectedName = null
        )
    }

    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    fun savePlace(
        latLng: LatLng,
        name: String,
        radiusMeters: Int,
        keepHistory: Boolean
    ) {
        val finalName = name.trim()
        if (finalName.isBlank()) {
            _saveState.value = SavePlaceState.Error("Place name is required")
            return
        }
        if (radiusMeters < 40) {
            _saveState.value = SavePlaceState.Error("Radius must be at least 40 meters")
            return
        }

        viewModelScope.launch {
            _saveState.value = SavePlaceState.Saving

            val place = Place(
                id = "",
                name = finalName,
                lat = latLng.latitude,
                lng = latLng.longitude,
                radiusMeters = radiusMeters,
                createdAt = System.currentTimeMillis(),
                keepHistory = keepHistory
            )

            when (val res = createPlaceUseCase.execute(place)) {
                is AppResult.Success ->
                    _saveState.postValue(SavePlaceState.Saved(res.data))

                is AppResult.Error ->
                    _saveState.postValue(SavePlaceState.Error(res.message))
            }
        }
    }



    fun clearSaveState() {
        _saveState.value = SavePlaceState.Idle
    }



}
