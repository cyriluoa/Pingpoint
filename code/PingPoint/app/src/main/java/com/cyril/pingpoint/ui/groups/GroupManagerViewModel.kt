// ui/groups/GroupManagerViewModel.kt
package com.cyril.pingpoint.ui.groups

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.local.dao.GroupDao
import com.cyril.pingpoint.data.model.PlaceGroup
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GroupManagerViewModel @Inject constructor(
    private val groupDao: GroupDao
) : ViewModel() {

    private val _groups = MutableLiveData<List<GroupRowUi>>(emptyList())
    val groups: LiveData<List<GroupRowUi>> = _groups

    init {
        viewModelScope.launch {
            groupDao.observeAllWithCounts().collectLatest { rows ->
                _groups.postValue(
                    rows.map { r ->
                        GroupRowUi(
                            group = PlaceGroup(
                                id = r.id,
                                name = r.name,
                                createdAt = r.createdAt
                            ),
                            placeCount = r.placeCount
                        )
                    }
                )
            }
        }
    }
}