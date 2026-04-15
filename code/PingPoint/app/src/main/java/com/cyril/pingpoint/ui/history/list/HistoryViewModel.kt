package com.cyril.pingpoint.ui.history.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.local.entity.HistoryEventEntity
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.data.repo.FirebaseHistoryRepository
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val historyRepository: FirebaseHistoryRepository
) : ViewModel() {

    sealed class UiState {
        object Loading : UiState()
        data class Success(val items: List<HistoryEventEntity>) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState

    fun loadHistory() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            _uiState.value = UiState.Error("Not authenticated")
            return
        }

        viewModelScope.launch {
            _uiState.value = UiState.Loading

            when (val result = historyRepository.fetchUserHistory(uid)) {
                is AppResult.Success -> {
                    _uiState.value = UiState.Success(result.data)
                }
                is AppResult.Error -> {
                    _uiState.value = UiState.Error(result.message)
                }
            }
        }
    }
}