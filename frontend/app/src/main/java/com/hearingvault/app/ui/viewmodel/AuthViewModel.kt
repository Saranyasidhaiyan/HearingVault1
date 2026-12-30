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
    val infoMessage: String? = null,
    val clearPasswordTick: Int = 0,
    val connectionMessage: String? = null,
    val serverUrl: String = "",
)

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState(serverUrl = authRepository.baseUrl.value))
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val otpRegex = Regex("^\\d{6}$")

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, infoMessage = null) }
    }

    fun login(
        email: String,
        password: String,
        onNeedsVerification: (String) -> Unit = {},
        onSuccess: () -> Unit,
    ) {
        val cleanEmail = email.trim().lowercase()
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
            _uiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            when (val res = authRepository.login(cleanEmail, password)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess()
                }
                is ApiResult.Error -> {
                    when (res.code) {
                        401 -> _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = res.message.ifBlank { "Invalid email or password." },
                                clearPasswordTick = it.clearPasswordTick + 1,
                            )
                        }
                        403 -> {
                            // Unverified email — guide user to OTP verification screen
                            authRepository.resendEmailOtp(cleanEmail)
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    error = null,
                                    infoMessage = "Please verify your email. We sent a fresh 6-digit code.",
                                )
                            }
                            onNeedsVerification(cleanEmail)
                        }
                        else -> _uiState.update { it.copy(isLoading = false, error = res.message) }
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
        onVerificationRequired: (String) -> Unit,
    ) {
        val cleanEmail = email.trim().lowercase()
        val digitsOnly = phoneNumber.filter(Char::isDigit)
        when {
            fullName.isBlank() -> {
                _uiState.update { it.copy(error = "Enter your full name.") }
                return
            }
            !emailRegex.matches(cleanEmail) -> {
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
            _uiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            when (
                val res = authRepository.register(
                    fullName,
                    cleanEmail,
                    phoneNumber,
                    password,
                    confirmPassword,
                )
            ) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = res.data.message.ifBlank {
                                "A 6-digit verification code has been sent to $cleanEmail."
                            },
                        )
                    }
                    onVerificationRequired(res.data.email)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun verifyEmailOtp(email: String, otp: String, onSuccess: () -> Unit) {
        val cleanOtp = otp.trim()
        if (!otpRegex.matches(cleanOtp)) {
            _uiState.update { it.copy(error = "Enter the 6-digit verification code.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            when (val res = authRepository.verifyEmailOtp(email.trim().lowercase(), cleanOtp)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun resendEmailOtp(email: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            when (val res = authRepository.resendEmailOtp(email.trim().lowercase())) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, infoMessage = res.data.message)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun requestPasswordReset(email: String, onCodeSent: (String) -> Unit) {
        val cleanEmail = email.trim().lowercase()
        if (!emailRegex.matches(cleanEmail)) {
            _uiState.update { it.copy(error = "Enter a valid email address.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            when (val res = authRepository.requestPasswordReset(cleanEmail)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(isLoading = false, infoMessage = res.data.message)
                    }
                    onCodeSent(cleanEmail)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun confirmPasswordReset(
        email: String,
        otp: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: () -> Unit,
    ) {
        val cleanOtp = otp.trim()
        when {
            !otpRegex.matches(cleanOtp) -> {
                _uiState.update { it.copy(error = "Enter the 6-digit verification code.") }
                return
            }
            newPassword.length < 8 -> {
                _uiState.update { it.copy(error = "New password must be at least 8 characters.") }
                return
            }
            newPassword != confirmPassword -> {
                _uiState.update { it.copy(error = "Passwords do not match.") }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            when (
                val res = authRepository.confirmPasswordReset(
                    email.trim().lowercase(),
                    cleanOtp,
                    newPassword,
                    confirmPassword,
                )
            ) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = res.data.message.ifBlank {
                                "Password reset successfully. Please sign in."
                            },
                        )
                    }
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
