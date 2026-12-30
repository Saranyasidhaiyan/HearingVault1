package com.hearingvault.app.data.repository

import com.hearingvault.app.data.local.SessionStore
import com.hearingvault.app.data.model.AuthResponse
import com.hearingvault.app.data.model.ChangePasswordRequest
import com.hearingvault.app.data.model.EmailOnlyRequest
import com.hearingvault.app.data.model.HealthResponse
import com.hearingvault.app.data.model.LoginRequest
import com.hearingvault.app.data.model.MessageResponse
import com.hearingvault.app.data.model.PasswordResetConfirmRequest
import com.hearingvault.app.data.model.RefreshRequest
import com.hearingvault.app.data.model.RegisterRequest
import com.hearingvault.app.data.model.RegisterResponse
import com.hearingvault.app.data.model.UpdateProfileRequest
import com.hearingvault.app.data.model.UserDto
import com.hearingvault.app.data.model.VerifyEmailOtpRequest
import com.hearingvault.app.data.remote.client.NetworkModule

class AuthRepositoryImpl(
    private val networkModule: NetworkModule,
    private val sessionStore: SessionStore,
    private val onSessionCleared: () -> Unit = {},
) : AuthRepository {

    override val isLoggedIn = sessionStore.isLoggedIn
    override val baseUrl = sessionStore.baseUrl

    override suspend fun login(email: String, password: String): ApiResult<AuthResponse> {
        val result = safeApiCall {
            networkModule.authApi().login(LoginRequest(email.trim().lowercase(), password))
        }
        if (result is ApiResult.Success) {
            onSessionCleared()
            sessionStore.saveUserIdentity(result.data.user.id, result.data.user.email)
            sessionStore.saveTokens(result.data.access, result.data.refresh)
        }
        return result
    }

    override suspend fun register(
        fullName: String,
        email: String,
        phoneNumber: String,
        password: String,
        passwordConfirm: String,
    ): ApiResult<RegisterResponse> = safeApiCall {
        networkModule.authApi().register(
            RegisterRequest(
                email = email.trim().lowercase(),
                fullName = fullName.trim(),
                phoneNumber = phoneNumber.trim(),
                password = password,
                passwordConfirm = passwordConfirm,
            )
        )
    }

    override suspend fun verifyEmailOtp(email: String, otp: String): ApiResult<AuthResponse> {
        val result = safeApiCall {
            networkModule.authApi().verifyEmailOtp(
                VerifyEmailOtpRequest(
                    email = email.trim().lowercase(),
                    otp = otp.trim(),
                )
            )
        }
        if (result is ApiResult.Success) {
            onSessionCleared()
            sessionStore.saveUserIdentity(result.data.user.id, result.data.user.email)
            sessionStore.saveTokens(result.data.access, result.data.refresh)
        }
        return result
    }

    override suspend fun resendEmailOtp(email: String): ApiResult<MessageResponse> = safeApiCall {
        networkModule.authApi().resendEmailOtp(EmailOnlyRequest(email.trim().lowercase()))
    }

    override suspend fun requestPasswordReset(email: String): ApiResult<MessageResponse> = safeApiCall {
        networkModule.authApi().requestPasswordReset(EmailOnlyRequest(email.trim().lowercase()))
    }

    override suspend fun confirmPasswordReset(
        email: String,
        otp: String,
        newPassword: String,
        confirmPassword: String,
    ): ApiResult<MessageResponse> = safeApiCall {
        networkModule.authApi().confirmPasswordReset(
            PasswordResetConfirmRequest(
                email = email.trim().lowercase(),
                otp = otp.trim(),
                newPassword = newPassword,
                newPasswordConfirm = confirmPassword,
            )
        )
    }

    override suspend fun logout() {
        val refresh = sessionStore.getRefreshToken()
        if (!refresh.isNullOrBlank()) {
            safeApiCall { networkModule.authApi().logout(RefreshRequest(refresh)) }
        }
        onSessionCleared()
        sessionStore.clearSession()
    }

    override suspend fun getProfile(): ApiResult<UserDto> = safeApiCall {
        networkModule.authApi().getProfile()
    }

    override suspend fun updateProfile(
        fullName: String,
        phoneNumber: String,
        dateOfBirth: String?,
        preferredUnit: String,
    ): ApiResult<UserDto> = safeApiCall {
        networkModule.authApi().updateProfile(
            UpdateProfileRequest(
                fullName = fullName.trim(),
                phoneNumber = phoneNumber.trim(),
                dateOfBirth = dateOfBirth?.ifBlank { null },
                preferredUnit = preferredUnit,
            )
        )
    }

    override suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
    ): ApiResult<MessageResponse> = safeApiCall {
        networkModule.authApi().changePassword(
            ChangePasswordRequest(currentPassword, newPassword, confirmPassword)
        )
    }

    override fun updateServerUrl(url: String) {
        sessionStore.saveBaseUrl(url)
        networkModule.invalidate()
    }

    override suspend fun testConnection(): ApiResult<HealthResponse> = safeApiCall {
        networkModule.healthApi().healthCheck()
    }
}
