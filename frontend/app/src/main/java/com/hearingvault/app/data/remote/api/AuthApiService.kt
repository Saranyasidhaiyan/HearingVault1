package com.hearingvault.app.data.remote.api

import com.hearingvault.app.data.model.AuthResponse
import com.hearingvault.app.data.model.ChangePasswordRequest
import com.hearingvault.app.data.model.EmailOnlyRequest
import com.hearingvault.app.data.model.LoginRequest
import com.hearingvault.app.data.model.MessageResponse
import com.hearingvault.app.data.model.PasswordResetConfirmRequest
import com.hearingvault.app.data.model.RefreshRequest
import com.hearingvault.app.data.model.RegisterRequest
import com.hearingvault.app.data.model.RegisterResponse
import com.hearingvault.app.data.model.TokenRefreshResponse
import com.hearingvault.app.data.model.UpdateProfileRequest
import com.hearingvault.app.data.model.UserDto
import com.hearingvault.app.data.model.VerifyEmailOtpRequest
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST

interface AuthApiService {

    @POST("api/v1/auth/register/")
    suspend fun register(@Body body: RegisterRequest): RegisterResponse

    @POST("api/v1/auth/verify-email-otp/")
    suspend fun verifyEmailOtp(@Body body: VerifyEmailOtpRequest): AuthResponse

    @POST("api/v1/auth/resend-email-otp/")
    suspend fun resendEmailOtp(@Body body: EmailOnlyRequest): MessageResponse

    @POST("api/v1/auth/password-reset/request/")
    suspend fun requestPasswordReset(@Body body: EmailOnlyRequest): MessageResponse

    @POST("api/v1/auth/password-reset/confirm/")
    suspend fun confirmPasswordReset(@Body body: PasswordResetConfirmRequest): MessageResponse

    @POST("api/v1/auth/login/")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("api/v1/auth/refresh/")
    fun refreshTokenSync(@Body body: RefreshRequest): Call<TokenRefreshResponse>

    @POST("api/v1/auth/logout/")
    suspend fun logout(@Body body: RefreshRequest): MessageResponse

    @GET("api/v1/auth/me/")
    suspend fun getProfile(): UserDto

    @PATCH("api/v1/auth/me/")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): UserDto

    @POST("api/v1/auth/change-password/")
    suspend fun changePassword(@Body body: ChangePasswordRequest): MessageResponse
}
