package com.hearingvault.app.data.repository

import com.hearingvault.app.data.local.SessionStore
import com.hearingvault.app.data.model.AuthResponse
import com.hearingvault.app.data.model.ChangePasswordRequest
import com.hearingvault.app.data.model.HealthResponse
import com.hearingvault.app.data.model.LoginRequest
import com.hearingvault.app.data.model.MessageResponse
import com.hearingvault.app.data.model.RefreshRequest
import com.hearingvault.app.data.model.RegisterRequest
import com.hearingvault.app.data.model.UpdateProfileRequest
import com.hearingvault.app.data.model.UserDto
import com.hearingvault.app.data.remote.NetworkModule

class AuthRepository(
    private val networkModule: NetworkModule,
    private val sessionStore: SessionStore,
) {
    val isLoggedIn = sessionStore.isLoggedIn
    val baseUrl = sessionStore.baseUrl

    suspend fun login(email: String, password: String): ApiResult<AuthResponse> {
        val result = safeApiCall {
            networkModule.api().login(LoginRequest(email.trim().lowercase(), password))
        }
        if (result is ApiResult.Success) {
            sessionStore.saveTokens(result.data.access, result.data.refresh)
        }
        return result
    }

    suspend fun register(
        fullName: String,
        email: String,
        password: String,
        passwordConfirm: String,
    ): ApiResult<AuthResponse> {
        val result = safeApiCall {
            networkModule.api().register(
                RegisterRequest(
                    email = email.trim().lowercase(),
                    fullName = fullName.trim(),
                    password = password,
                    passwordConfirm = passwordConfirm,
                )
            )
        }
        if (result is ApiResult.Success) {
            sessionStore.saveTokens(result.data.access, result.data.refresh)
        }
        return result
    }

    suspend fun logout() {
        val refresh = sessionStore.getRefreshToken()
        if (!refresh.isNullOrBlank()) {
            safeApiCall { networkModule.api().logout(RefreshRequest(refresh)) }
        }
        sessionStore.clearSession()
    }

    suspend fun getProfile(): ApiResult<UserDto> = safeApiCall {
        networkModule.api().getProfile()
    }

    suspend fun updateProfile(
        fullName: String,
        dateOfBirth: String?,
        preferredUnit: String,
    ): ApiResult<UserDto> = safeApiCall {
        networkModule.api().updateProfile(
            UpdateProfileRequest(
                fullName = fullName.trim(),
                dateOfBirth = dateOfBirth?.ifBlank { null },
                preferredUnit = preferredUnit,
            )
        )
    }

    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
    ): ApiResult<MessageResponse> = safeApiCall {
        networkModule.api().changePassword(
            ChangePasswordRequest(currentPassword, newPassword, confirmPassword)
        )
    }

    fun updateServerUrl(url: String) {
        sessionStore.saveBaseUrl(url)
        networkModule.invalidate()
    }

    suspend fun testConnection(): ApiResult<HealthResponse> = safeApiCall {
        networkModule.api().healthCheck()
    }
}
