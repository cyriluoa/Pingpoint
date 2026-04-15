package com.cyril.pingpoint.ui.places.map

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.local.entity.PlaceEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlacesMapViewModel @Inject constructor(
    private val placeDao: PlaceDao
) : ViewModel() {

    companion object {
        private const val TAG = "PingPoint:PlacesMapVM"
    }

    private val _places = MutableLiveData<List<PlaceEntity>>(emptyList())
    val places: LiveData<List<PlaceEntity>> = _places

    private val _error = MutableLiveData<String?>(null)
    val error: LiveData<String?> = _error

    fun start() {
        viewModelScope.launch {
            placeDao.observeAll()
                .catch { t ->
                    Log.e(TAG, "observeAll() failed: ${t.message}", t)
                    _error.postValue(t.message ?: "Failed to load places")
                    _places.postValue(emptyList())
                }
                .collectLatest { list ->
                    _error.postValue(null)
                    _places.postValue(list)
                }
        }
    }
}