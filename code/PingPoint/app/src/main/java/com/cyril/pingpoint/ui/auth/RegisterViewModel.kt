package com.cyril.pingpoint.ui.auth

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.data.repo.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepo: AuthRepository
) : ViewModel() {

    private val TAG = "PingPoint:RegisterVM"

    private val _uiState = MutableLiveData<RegisterUiState>(RegisterUiState.Idle)
    val uiState: LiveData<RegisterUiState> = _uiState

    fun register(email: String, password: String, confirmPassword: String) {
        val trimmedEmail = email.trim()
        Log.d(TAG, "register() called email=$trimmedEmail")

        if (trimmedEmail.isBlank() || password.isBlank() || confirmPassword.isBlank()) {
            _uiState.value = RegisterUiState.Error("All fields required")
            return
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _uiState.value = RegisterUiState.Error("Enter a valid email address")
            return
        }

        if (password != confirmPassword) {
            _uiState.value = RegisterUiState.Error("Passwords do not match")
            return
        }

        if (password.length < 6) {
            _uiState.value = RegisterUiState.Error("Password must be at least 6 characters")
            return
        }

        viewModelScope.launch {
            _uiState.value = RegisterUiState.Loading
            Log.d(TAG, "Calling authRepo.register()...")

            when (val result = authRepo.register(trimmedEmail, password)) {
                is AppResult.Success -> {
                    Log.d(TAG, "authRepo.register SUCCESS")
                    _uiState.value = RegisterUiState.Success
                }
                is AppResult.Error -> {
                    Log.e(TAG, "authRepo.register ERROR: ${result.message}", result.throwable)
                    _uiState.value = RegisterUiState.Error(result.message)
                }
            }
        }
    }
}
