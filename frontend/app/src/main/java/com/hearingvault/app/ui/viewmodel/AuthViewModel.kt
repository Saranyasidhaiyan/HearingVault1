package com.hearingvault.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hearingvault.app.data.repository.ApiResult
import com.hearingvault.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val clearPasswordTick: Int = 0,
    val connectionMessage: String? = null,
    val serverUrl: String = "",
)

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState(serverUrl = authRepository.baseUrl.value))
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        val cleanEmail = email.trim()
        when {
            cleanEmail.isBlank() || password.isEmpty() -> {
                _uiState.update { it.copy(error = "Enter your email and password.") }
                return
            }
            !emailRegex.matches(cleanEmail) -> {
                _uiState.update { it.copy(error = "Enter a valid email address.") }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = authRepository.login(cleanEmail, password)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess()
                }
                is ApiResult.Error -> {
                    val isRejected = res.code == 401
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = if (isRejected) {
                                res.message.ifBlank { "Invalid email or password." }
                            } else {
                                res.message
                            },
                            clearPasswordTick = if (isRejected) it.clearPasswordTick + 1 else it.clearPasswordTick,
                        )
                    }
                }
            }
        }
    }

    fun register(
        fullName: String,
        email: String,
        phoneNumber: String,
        password: String,
        confirmPassword: String,
        onSuccess: () -> Unit,
    ) {
        val digitsOnly = phoneNumber.filter(Char::isDigit)
        when {
            fullName.isBlank() -> {
                _uiState.update { it.copy(error = "Enter your full name.") }
                return
            }
            !emailRegex.matches(email.trim()) -> {
                _uiState.update { it.copy(error = "Enter a valid email address.") }
                return
            }
            digitsOnly.length !in 7..15 -> {
                _uiState.update { it.copy(error = "Enter a valid phone number (7–15 digits).") }
                return
            }
            password.length < 8 -> {
                _uiState.update { it.copy(error = "Password must be at least 8 characters.") }
                return
            }
            password != confirmPassword -> {
                _uiState.update { it.copy(error = "Passwords do not match.") }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = authRepository.register(fullName, email, phoneNumber, password, confirmPassword)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun saveAndTestServerUrl(url: String) {
        authRepository.updateServerUrl(url)
        _uiState.update {
            it.copy(
                serverUrl = authRepository.baseUrl.value,
                connectionMessage = "Testing connection...",
            )
        }
        viewModelScope.launch {
            when (val res = authRepository.testConnection()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        connectionMessage = "Connected (${res.data.database})",
                        error = null,
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(connectionMessage = "Failed: ${res.message}")
                }
            }
        }
    }
}
