package com.cyril.pingpoint.ui.home.room

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.local.dao.HistoryDao
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.local.entity.PlaceEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class ViewRoomDataViewModel @Inject constructor(
    private val placeDao: PlaceDao,
    private val historyDao: HistoryDao
) : ViewModel() {

    companion object {
        private const val TAG = "PingPoint:RoomDebug"
    }

    private val _placesDump = MutableLiveData<String>()
    val placesDump: LiveData<String> = _placesDump

    private val _historyDump = MutableLiveData<String>()
    val historyDump: LiveData<String> = _historyDump

    fun load() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val places = placeDao.getAll()
                _placesDump.postValue(formatPlaces(places))
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to load places: ${t.message}", t)
                _placesDump.postValue("ERROR loading places: ${t.message}")
            }

            try {
                val history = historyDao.getAll()
                _historyDump.postValue(formatHistory(history))
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to load history: ${t.message}", t)
                _historyDump.postValue("ERROR loading history: ${t.message}")
            }
        }
    }

    private fun formatPlaces(items: List<PlaceEntity>): String {
        if (items.isEmpty()) return "(no places in Room)"

        return buildString {
            append("Count: ").append(items.size).append("\n\n")
            items.sortedByDescending { it.createdAt }.forEachIndexed { idx, p ->
                append("──────────────\n")
                append("#").append(idx + 1).append("\n")
                append("id: ").append(p.id).append("\n")
                append("name: ").append(p.name).append("\n")
                append("lat,lng: ").append(p.lat).append(", ").append(p.lng).append("\n")
                append("radiusMeters: ").append(p.radiusMeters).append("\n")
                append("keepHistory: ").append(p.keepHistory).append("\n")
                append("createdAt: ").append(formatMillis(p.createdAt)).append("\n")
            }
            append("──────────────\n")
        }
    }

    private fun formatHistory(items: List<com.cyril.pingpoint.data.local.entity.HistoryEventEntity>): String {
        if (items.isEmpty()) return "(no pending history events)"

        return buildString {
            append("Count: ").append(items.size).append("\n\n")
            items.sortedByDescending { it.createdAt }.forEachIndexed { idx, e ->
                append("──────────────\n")
                append("#").append(idx + 1).append("\n")
                append("id: ").append(e.id).append("\n")
                append("type: ").append(e.type).append("\n")
                append("placeId: ").append(e.placeId ?: "null").append("\n")
                append("taskId: ").append(e.taskId ?: "null").append("\n")
                append("message: ").append(e.message).append("\n")
                append("createdAt: ").append(formatMillis(e.createdAt)).append("\n")
            }
            append("──────────────\n")
        }
    }

    private fun formatMillis(ms: Long): String {
        if (ms <= 0L) return "0"
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(ms))
    }
}