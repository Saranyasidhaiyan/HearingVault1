package com.hearingvault.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hearingvault.app.data.model.UserDto
import com.hearingvault.app.data.repository.ApiResult
import com.hearingvault.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoading: Boolean = false,
    val user: UserDto? = null,
    val serverUrl: String = "",
    val connectionMessage: String? = null,
    val statusMessage: String? = null,
    val error: String? = null,
)

class ProfileViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileUiState(serverUrl = authRepository.baseUrl.value)
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        if (authRepository.isLoggedIn.value) {
            loadProfile()
        }
    }

    fun resetState() {
        _uiState.value = ProfileUiState(serverUrl = authRepository.baseUrl.value)
    }

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = authRepository.getProfile()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, user = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun updateProfile(fullName: String, phoneNumber: String, dob: String?, unit: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, statusMessage = null) }
            when (val res = authRepository.updateProfile(fullName, phoneNumber, dob, unit)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, user = res.data, statusMessage = "Profile updated.")
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun changePassword(current: String, newPw: String, confirm: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(error = null, statusMessage = null) }
            when (val res = authRepository.changePassword(current, newPw, confirm)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(statusMessage = "Password changed.") }
                    onDone()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun saveAndTestServerUrl(url: String) {
        authRepository.updateServerUrl(url)
        _uiState.update {
            it.copy(
                serverUrl = authRepository.baseUrl.value,
                connectionMessage = "Testing...",
            )
        }
        viewModelScope.launch {
            when (val res = authRepository.testConnection()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(connectionMessage = "Connected (${res.data.database})")
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(connectionMessage = "Failed: ${res.message}")
                }
            }
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onLoggedOut()
        }
    }
}
