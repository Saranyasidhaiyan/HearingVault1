package com.hearingvault.app.data.repository

import com.hearingvault.app.data.model.AuthResponse
import com.hearingvault.app.data.model.HealthResponse
import com.hearingvault.app.data.model.MessageResponse
import com.hearingvault.app.data.model.RegisterResponse
import com.hearingvault.app.data.model.UserDto
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val isLoggedIn: StateFlow<Boolean>
    val baseUrl: StateFlow<String>

    suspend fun login(email: String, password: String): ApiResult<AuthResponse>
    suspend fun register(
        fullName: String,
        email: String,
        phoneNumber: String,
        password: String,
        passwordConfirm: String,
    ): ApiResult<RegisterResponse>
    suspend fun verifyEmailOtp(email: String, otp: String): ApiResult<AuthResponse>
    suspend fun resendEmailOtp(email: String): ApiResult<MessageResponse>
    suspend fun requestPasswordReset(email: String): ApiResult<MessageResponse>
    suspend fun confirmPasswordReset(
        email: String,
        otp: String,
        newPassword: String,
        confirmPassword: String,
    ): ApiResult<MessageResponse>
    suspend fun logout()
    suspend fun getProfile(): ApiResult<UserDto>
    suspend fun updateProfile(
        fullName: String,
        phoneNumber: String,
        dateOfBirth: String?,
        preferredUnit: String,
    ): ApiResult<UserDto>
    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
    ): ApiResult<MessageResponse>
    fun updateServerUrl(url: String)
    suspend fun testConnection(): ApiResult<HealthResponse>
}
