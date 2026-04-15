package com.cyril.pingpoint.ui.places.visits



import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.local.dao.VisitDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VisitsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val visitDao: VisitDao
) : ViewModel() {

    private val placeId: String = savedStateHandle["placeId"] ?: ""

    private val _rows = MutableLiveData<List<VisitRowUi>>(emptyList())
    val rows: LiveData<List<VisitRowUi>> = _rows

    private val _totalDurationText = MutableLiveData("Total time: 0m")
    val totalDurationText: LiveData<String> = _totalDurationText

    fun start() {
        if (placeId.isBlank()) return

        viewModelScope.launch {
            visitDao.observeForPlace(placeId).collectLatest { visits ->
                val ui = visits.map { v ->
                    val dur = if (v.exitAt != null) (v.exitAt - v.enterAt) else null
                    VisitRowUi(
                        id = v.id,
                        enterAt = v.enterAt,
                        exitAt = v.exitAt,
                        durationMillis = dur
                    )
                }

                _rows.postValue(ui)

                val totalMs = ui.sumOf { it.durationMillis ?: 0L }
                _totalDurationText.postValue("Total time: ${fmtTotal(totalMs)}")
            }
        }
    }

    private fun fmtTotal(ms: Long): String {
        val s = ms / 1000
        val h = s / 3600
        val m = (s % 3600) / 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }
}