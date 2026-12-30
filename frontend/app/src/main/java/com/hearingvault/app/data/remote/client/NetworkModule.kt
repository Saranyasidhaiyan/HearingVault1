package com.hearingvault.app.data.remote.client

import com.hearingvault.app.BuildConfig
import com.hearingvault.app.data.local.SessionStore
import com.hearingvault.app.data.remote.api.AuthApiService
import com.hearingvault.app.data.remote.api.HealthApiService
import com.hearingvault.app.data.remote.api.VaultApiService
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Provides Retrofit instances for Auth, Vault, and Health API services,
 * rebuilding cleanly whenever the user updates the backend server URL.
 */
class NetworkModule(private val sessionStore: SessionStore) {

    @Volatile
    private var cachedBaseUrl: String? = null

    @Volatile
    private var cachedRetrofit: Retrofit? = null

    private val authInterceptor = AuthInterceptor(sessionStore)

    private val tokenAuthenticator = TokenAuthenticator(sessionStore) { baseUrl ->
        buildBareRetrofit(baseUrl).create(AuthApiService::class.java)
    }

    private fun buildLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

    private fun buildBareRetrofit(baseUrl: String): Retrofit {
        val bareClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(bareClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    private fun retrofit(): Retrofit {
        val currentUrl = sessionStore.readBaseUrl()
        val existing = cachedRetrofit
        if (existing != null && cachedBaseUrl == currentUrl) {
            return existing
        }
        synchronized(this) {
            val rechecked = cachedRetrofit
            if (rechecked != null && cachedBaseUrl == currentUrl) {
                return rechecked
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(authInterceptor)
                .addInterceptor(buildLoggingInterceptor())
                .authenticator(tokenAuthenticator)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build()

            val created = Retrofit.Builder()
                .baseUrl(currentUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            cachedBaseUrl = currentUrl
            cachedRetrofit = created
            return created
        }
    }

    fun authApi(): AuthApiService = retrofit().create(AuthApiService::class.java)
    fun vaultApi(): VaultApiService = retrofit().create(VaultApiService::class.java)
    fun healthApi(): HealthApiService = retrofit().create(HealthApiService::class.java)

    fun invalidate() {
        synchronized(this) {
            cachedBaseUrl = null
            cachedRetrofit = null
        }
    }
}
