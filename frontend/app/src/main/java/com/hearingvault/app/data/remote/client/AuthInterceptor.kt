package com.hearingvault.app.data.remote.client

import com.hearingvault.app.data.local.SessionStore
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Injects the JWT Bearer access token on authenticated API calls.
 */
class AuthInterceptor(private val sessionStore: SessionStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath
        val isPublic = path.contains("/auth/login/") ||
            path.contains("/auth/register/") ||
            path.contains("/auth/verify-email-otp/") ||
            path.contains("/auth/resend-email-otp/") ||
            path.contains("/auth/password-reset/") ||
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
        return chain.proceed(request)
    }
}
