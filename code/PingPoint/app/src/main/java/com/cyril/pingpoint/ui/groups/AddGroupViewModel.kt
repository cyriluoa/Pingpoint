// ui/groups/AddGroupViewModel.kt
package com.cyril.pingpoint.ui.groups

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.domain.groups.CreateGroupAndAssignPlacesUseCase
import com.cyril.pingpoint.ui.groups.PlacePickUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddGroupViewModel @Inject constructor(
    private val placeDao: PlaceDao,
    private val createGroupUseCase: CreateGroupAndAssignPlacesUseCase
) : ViewModel() {

    private val selectedPlaceIds = linkedSetOf<String>()

    private val _placeRows = MutableLiveData<List<PlacePickUi>>(emptyList())
    val placeRows: LiveData<List<PlacePickUi>> = _placeRows

    private val _result = MutableLiveData<AppResult<Unit>?>(null)
    val result: LiveData<AppResult<Unit>?> = _result

    init {
        viewModelScope.launch {
            placeDao.observeAll().collectLatest { places ->
                val rows = places.map { p ->
                    PlacePickUi(
                        placeId = p.id,
                        name = p.name,
                        radiusMeters = p.radiusMeters,
                        isChecked = false
                    )
                }
                _placeRows.postValue(rows)
            }
        }
    }

    fun togglePlace(placeId: String, checked: Boolean) {
        if (checked) selectedPlaceIds.add(placeId) else selectedPlaceIds.remove(placeId)
        // Update visible list state immediately (no DB write needed)
        _placeRows.value = _placeRows.value.orEmpty().map { row ->
            if (row.placeId == placeId) row.copy(isChecked = checked) else row
        }
    }

    fun confirmCreateGroup(groupName: String) {
        if (_result.value is AppResult.Success) return

        viewModelScope.launch {
            _result.value = createGroupUseCase.execute(
                name = groupName,
                placeIdsToAssign = selectedPlaceIds.toList()
            )
        }
    }

    fun clearResult() {
        _result.value = null
    }
}