package com.hearingvault.app.data.remote.client

import com.hearingvault.app.data.local.SessionStore
import com.hearingvault.app.data.model.RefreshRequest
import com.hearingvault.app.data.remote.api.AuthApiService
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Automatically refreshes expired JWT access tokens once on HTTP 401 responses.
 */
class TokenAuthenticator(
    private val sessionStore: SessionStore,
    private val refreshApiProvider: (String) -> AuthApiService,
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= 2) return null
        val path = response.request.url.encodedPath
        if (path.contains("/auth/login/") || path.contains("/auth/refresh/")) {
            return null
        }

        val refreshToken = sessionStore.getRefreshToken() ?: run {
            sessionStore.clearSession()
            return null
        }

        synchronized(this) {
            val currentAccess = sessionStore.getAccessToken()
            val reqAuthHeader = response.request.header("Authorization")
            if (!currentAccess.isNullOrBlank() && reqAuthHeader != "Bearer $currentAccess") {
                return retryWithToken(response.request, currentAccess)
            }

            return try {
                val refreshApi = refreshApiProvider(sessionStore.readBaseUrl())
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
}
