package com.hearingvault.app.data.remote

import com.hearingvault.app.BuildConfig
import com.hearingvault.app.data.local.SessionStore
import com.hearingvault.app.data.model.RefreshRequest
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Dynamically builds Retrofit against the user-configured Django REST base URL
 * and handles JWT bearer injection + transparent token refresh.
 */
class NetworkModule(private val sessionStore: SessionStore) {

    @Volatile
    private var cachedBaseUrl: String? = null

    @Volatile
    private var cachedApi: HearingVaultApi? = null

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val path = original.url.encodedPath
        val isPublic = path.contains("/auth/login/") ||
            path.contains("/auth/register/") ||
            path.contains("/auth/refresh/") ||
            path.contains("/health/")

        val token = sessionStore.getAccessToken()
        val request = if (!isPublic && !token.isNullOrBlank()) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }
        chain.proceed(request)
    }

    private val tokenAuthenticator = Authenticator { _: Route?, response: Response ->
        if (responseCount(response) >= 2) return@Authenticator null
        val path = response.request.url.encodedPath
        if (path.contains("/auth/login/") || path.contains("/auth/refresh/")) {
            return@Authenticator null
        }

        val refreshToken = sessionStore.getRefreshToken() ?: run {
            sessionStore.clearSession()
            return@Authenticator null
        }

        synchronized(this) {
            val currentAccess = sessionStore.getAccessToken()
            val reqAuthHeader = response.request.header("Authorization")
            if (!currentAccess.isNullOrBlank() && reqAuthHeader != "Bearer $currentAccess") {
                return@Authenticator retryWithToken(response.request, currentAccess)
            }

            return@Authenticator try {
                val refreshApi = buildBareApi(sessionStore.readBaseUrl())
                val refreshRes = refreshApi.refreshTokenSync(RefreshRequest(refreshToken)).execute()
                val body = refreshRes.body()
                if (refreshRes.isSuccessful && body != null) {
                    sessionStore.saveTokens(body.access, body.refresh)
                    retryWithToken(response.request, body.access)
                } else {
                    sessionStore.clearSession()
                    null
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun retryWithToken(request: Request, token: String): Request =
        request.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    private fun buildLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

    private fun buildBareApi(baseUrl: String): HearingVaultApi {
        val bareClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(bareClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(HearingVaultApi::class.java)
    }

    fun api(): HearingVaultApi {
        val currentUrl = sessionStore.readBaseUrl()
        val existing = cachedApi
        if (existing != null && cachedBaseUrl == currentUrl) {
            return existing
        }
        synchronized(this) {
            val rechecked = cachedApi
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
                .create(HearingVaultApi::class.java)
            cachedBaseUrl = currentUrl
            cachedApi = created
            return created
        }
    }

    fun invalidate() {
        synchronized(this) {
            cachedBaseUrl = null
            cachedApi = null
        }
    }
}
