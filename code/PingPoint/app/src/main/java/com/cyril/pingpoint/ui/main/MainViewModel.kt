package com.cyril.pingpoint.ui.main

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.repo.AuthRepository
import com.cyril.pingpoint.domain.sync.SyncHistoryUseCase
import com.cyril.pingpoint.domain.sync.SyncVisitsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val authRepo: AuthRepository,
    private val syncHistoryUseCase: SyncHistoryUseCase,
    private val syncVisitsUseCase: SyncVisitsUseCase
) : ViewModel() {

    private val _startDestination = MutableLiveData<MainStartDestination>()
    val startDestination: LiveData<MainStartDestination> = _startDestination

    init {
        _startDestination.value =
            if (authRepo.currentUser() != null) MainStartDestination.Home
            else MainStartDestination.Login
    }

    private var inFlight = false

    fun syncIfNeeded() {
        if (inFlight) return
        if (!authRepo.isLoggedIn()) return  // implement using FirebaseAuth.currentUser != null

        inFlight = true
        viewModelScope.launch {
            try {
                syncHistoryUseCase.execute()
                syncVisitsUseCase.execute()
            } finally {
                inFlight = false
            }
        }
    }
}
