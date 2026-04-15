package com.cyril.pingpoint.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.cyril.pingpoint.data.repo.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AuthStateViewModel @Inject constructor(
    private val authRepo: AuthRepository
) : ViewModel() {

    private val _state = MutableLiveData<AuthState>(AuthState.Loading)
    val state: LiveData<AuthState> = _state

    fun refresh() {
        _state.value = if (authRepo.currentUser() != null) {
            AuthState.Authenticated
        } else {
            AuthState.Unauthenticated
        }
    }

    init {
        refresh()
    }
}
