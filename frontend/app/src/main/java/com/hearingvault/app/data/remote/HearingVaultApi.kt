package com.hearingvault.app.data.remote

import com.hearingvault.app.data.model.AudiogramComparisonDto
import com.hearingvault.app.data.model.AudiogramDto
import com.hearingvault.app.data.model.AudiogramRequest
import com.hearingvault.app.data.model.AuthResponse
import com.hearingvault.app.data.model.ChangePasswordRequest
import com.hearingvault.app.data.model.ClinicalDocumentDto
import com.hearingvault.app.data.model.DashboardSummaryDto
import com.hearingvault.app.data.model.HealthResponse
import com.hearingvault.app.data.model.HearingDeviceDto
import com.hearingvault.app.data.model.HearingDeviceRequest
import com.hearingvault.app.data.model.ListeningLogDto
import com.hearingvault.app.data.model.ListeningLogRequest
import com.hearingvault.app.data.model.LoginRequest
import com.hearingvault.app.data.model.MessageResponse
import com.hearingvault.app.data.model.PaginatedResponse
import com.hearingvault.app.data.model.RefreshRequest
import com.hearingvault.app.data.model.RegisterRequest
import com.hearingvault.app.data.model.TokenRefreshResponse
import com.hearingvault.app.data.model.UpdateProfileRequest
import com.hearingvault.app.data.model.UserDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface HearingVaultApi {

    @GET("api/v1/health/")
    suspend fun healthCheck(): HealthResponse

    // Auth
    @POST("api/v1/auth/register/")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("api/v1/auth/login/")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("api/v1/auth/refresh/")
    fun refreshTokenSync(@Body body: RefreshRequest): retrofit2.Call<TokenRefreshResponse>

    @POST("api/v1/auth/logout/")
    suspend fun logout(@Body body: RefreshRequest): MessageResponse

    @GET("api/v1/auth/me/")
    suspend fun getProfile(): UserDto

    @PATCH("api/v1/auth/me/")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): UserDto

    @POST("api/v1/auth/change-password/")
    suspend fun changePassword(@Body body: ChangePasswordRequest): MessageResponse

    // Dashboard summary
    @GET("api/v1/vault/summary/")
    suspend fun getSummary(): DashboardSummaryDto

    // Audiograms
    @GET("api/v1/vault/audiograms/")
    suspend fun getAudiograms(
        @Query("search") search: String? = null,
        @Query("overall_severity") severity: String? = null,
        @Query("page_size") pageSize: Int = 50,
    ): PaginatedResponse<AudiogramDto>

    @GET("api/v1/vault/audiograms/{id}/")
    suspend fun getAudiogram(@Path("id") id: Int): AudiogramDto

    @POST("api/v1/vault/audiograms/")
    suspend fun createAudiogram(@Body body: AudiogramRequest): AudiogramDto

    @PUT("api/v1/vault/audiograms/{id}/")
    suspend fun updateAudiogram(
        @Path("id") id: Int,
        @Body body: AudiogramRequest,
    ): AudiogramDto

    @DELETE("api/v1/vault/audiograms/{id}/")
    suspend fun deleteAudiogram(@Path("id") id: Int): Response<Unit>

    @GET("api/v1/vault/audiograms/{id}/compare/{otherId}/")
    suspend fun compareAudiograms(
        @Path("id") id: Int,
        @Path("otherId") otherId: Int,
    ): AudiogramComparisonDto

    // Devices
    @GET("api/v1/vault/devices/")
    suspend fun getDevices(): PaginatedResponse<HearingDeviceDto>

    @POST("api/v1/vault/devices/")
    suspend fun createDevice(@Body body: HearingDeviceRequest): HearingDeviceDto

    @PUT("api/v1/vault/devices/{id}/")
    suspend fun updateDevice(
        @Path("id") id: Int,
        @Body body: HearingDeviceRequest,
    ): HearingDeviceDto

    @DELETE("api/v1/vault/devices/{id}/")
    suspend fun deleteDevice(@Path("id") id: Int): Response<Unit>

    // Listening Logs
    @GET("api/v1/vault/logs/")
    suspend fun getLogs(): PaginatedResponse<ListeningLogDto>

    @POST("api/v1/vault/logs/")
    suspend fun createLog(@Body body: ListeningLogRequest): ListeningLogDto

    @PUT("api/v1/vault/logs/{id}/")
    suspend fun updateLog(
        @Path("id") id: Int,
        @Body body: ListeningLogRequest,
    ): ListeningLogDto

    @DELETE("api/v1/vault/logs/{id}/")
    suspend fun deleteLog(@Path("id") id: Int): Response<Unit>

    // Clinical Documents
    @GET("api/v1/vault/documents/")
    suspend fun getDocuments(): PaginatedResponse<ClinicalDocumentDto>

    @Multipart
    @POST("api/v1/vault/documents/")
    suspend fun uploadDocument(
        @Part("title") title: RequestBody,
        @Part("doc_type") docType: RequestBody,
        @Part("document_date") documentDate: RequestBody,
        @Part("notes") notes: RequestBody,
        @Part("audiogram") audiogram: RequestBody?,
        @Part file: MultipartBody.Part,
    ): ClinicalDocumentDto

    @DELETE("api/v1/vault/documents/{id}/")
    suspend fun deleteDocument(@Path("id") id: Int): Response<Unit>

    @GET("api/v1/vault/documents/{id}/download/")
    suspend fun downloadDocument(@Path("id") id: Int): Response<ResponseBody>
}
