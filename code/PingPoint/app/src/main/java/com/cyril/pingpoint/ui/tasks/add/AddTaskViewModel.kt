package com.cyril.pingpoint.ui.tasks.add

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.local.dao.TaskDao
import com.cyril.pingpoint.data.local.entity.TaskEntity
import com.cyril.pingpoint.data.local.entity.TaskStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class AddTaskViewModel @Inject constructor(
    private val placeDao: PlaceDao,
    private val taskDao: TaskDao
) : ViewModel() {

    private val selected = linkedSetOf<String>()

    private val _rows = MutableLiveData<List<PlacePickUi>>(emptyList())
    val rows: LiveData<List<PlacePickUi>> = _rows

    private val _createSuccess = MutableLiveData<Boolean>()
    val createSuccess: LiveData<Boolean> = _createSuccess

    fun start() {
        viewModelScope.launch {
            val places = placeDao.getAll()
            val ui = places.map { p ->
                PlacePickUi(
                    placeId = p.id,
                    name = p.name,
                    isChecked = selected.contains(p.id)
                )
            }
            _rows.postValue(ui)
        }
    }

    fun togglePlace(placeId: String, isChecked: Boolean) {
        if (isChecked) selected.add(placeId) else selected.remove(placeId)

        val current = _rows.value.orEmpty()
        _rows.value = current.map {
            if (it.placeId == placeId) it.copy(isChecked = isChecked) else it
        }
    }

    fun createTask(title: String, description: String?) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isBlank()) {
            _createSuccess.value = false
            return
        }

        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()

                val task = TaskEntity(
                    id = UUID.randomUUID().toString(),
                    title = trimmedTitle,
                    description = description?.trim()?.ifBlank { null },
                    createdAt = now,
                    completedAt = null,
                    status = TaskStatus.ACTIVE
                )

                taskDao.createTaskWithPlaces(task, selected.toList())
                _createSuccess.postValue(true)
            } catch (_: Throwable) {
                _createSuccess.postValue(false)
            }
        }
    }
}