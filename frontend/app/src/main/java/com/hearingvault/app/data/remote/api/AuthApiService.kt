package com.hearingvault.app.data.remote.api

import com.hearingvault.app.data.model.AuthResponse
import com.hearingvault.app.data.model.ChangePasswordRequest
import com.hearingvault.app.data.model.LoginRequest
import com.hearingvault.app.data.model.MessageResponse
import com.hearingvault.app.data.model.RefreshRequest
import com.hearingvault.app.data.model.RegisterRequest
import com.hearingvault.app.data.model.TokenRefreshResponse
import com.hearingvault.app.data.model.UpdateProfileRequest
import com.hearingvault.app.data.model.UserDto
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST

interface AuthApiService {

    @POST("api/v1/auth/register/")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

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
