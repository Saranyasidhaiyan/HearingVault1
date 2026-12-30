package com.hearingvault.app.data.remote.api

import com.hearingvault.app.data.model.HealthResponse
import retrofit2.http.GET

interface HealthApiService {
    @GET("api/v1/health/")
    suspend fun healthCheck(): HealthResponse
}
