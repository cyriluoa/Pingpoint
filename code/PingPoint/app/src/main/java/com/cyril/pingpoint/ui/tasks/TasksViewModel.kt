package com.cyril.pingpoint.ui.tasks

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.local.dao.TaskDao
import com.cyril.pingpoint.data.local.entity.TaskStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TasksViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val taskDao: TaskDao
) : ViewModel() {

    private val placeId: String = savedStateHandle["placeId"] ?: ""

    private val _rows = MutableLiveData<List<TaskRowUi>>(emptyList())
    val rows: LiveData<List<TaskRowUi>> = _rows

    private val _isPlaceScoped = MutableLiveData(placeId.isNotBlank())
    val isPlaceScoped: LiveData<Boolean> = _isPlaceScoped

    private var query: String = ""

    fun start() {
        viewModelScope.launch {
            val flow = if (placeId.isBlank()) {
                taskDao.observeActiveTasks()
            } else {
                taskDao.observeActiveTasksForPlace(placeId)
            }

            flow.collectLatest { tasks ->
                val ui = tasks.map { t ->
                    TaskRowUi(
                        id = t.id,
                        title = t.title,
                        description = t.description
                    )
                }

                _rows.postValue(applyFilter(ui, query))
            }
        }
    }

    fun setQuery(q: String) {
        query = q.trim()
        val current = _rows.value ?: emptyList()
        // re-filter current list (simple + cheap)
        _rows.value = applyFilter(current, query)
    }

    fun completeTask(taskId: String) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            taskDao.updateTaskCompletion(taskId, TaskStatus.COMPLETED, now)
            // No manual removal needed; observer re-emits ACTIVE-only list -> it disappears.
        }
    }

    private fun applyFilter(list: List<TaskRowUi>, q: String): List<TaskRowUi> {
        if (q.isBlank()) return list
        val needle = q.lowercase()
        return list.filter {
            it.title.lowercase().contains(needle) ||
                    (it.description?.lowercase()?.contains(needle) == true)
        }
    }
}