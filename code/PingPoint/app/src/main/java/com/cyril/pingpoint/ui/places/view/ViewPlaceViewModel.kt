package com.cyril.pingpoint.ui.places.view

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.local.toModel
import com.cyril.pingpoint.data.model.Place
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ViewPlaceViewModel @Inject constructor(
    private val placeDao: PlaceDao
) : ViewModel() {

    companion object {
        private const val TAG = "PingPoint:ViewPlaceVM"
    }

    private val _place = MutableLiveData<Place?>()
    val place: LiveData<Place?> = _place

    private val _error = MutableLiveData<String?>(null)
    val error: LiveData<String?> = _error

    fun load(placeId: String) {
        val id = placeId.trim()
        if (id.isBlank()) {
            _error.value = "Missing place id"
            _place.value = null
            return
        }

        viewModelScope.launch {
            try {
                val entity = placeDao.getById(id)
                if (entity == null) {
                    Log.w(TAG, "Place not found in Room id=$id")
                    _error.postValue("Place not found locally. Please refresh.")
                    _place.postValue(null)
                } else {
                    Log.d(TAG, "Loaded place from Room id=$id")
                    _error.postValue(null)
                    _place.postValue(entity.toModel(emptyList()))
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Room read failed id=$id: ${t.message}", t)
                _error.postValue(t.message ?: "Failed to load place")
                _place.postValue(null)
            }
        }
    }
}
