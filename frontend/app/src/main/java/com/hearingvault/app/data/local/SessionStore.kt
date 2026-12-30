package com.hearingvault.app.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.hearingvault.app.BuildConfig
import com.hearingvault.app.util.JwtUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Stores JWT tokens in EncryptedSharedPreferences and exposes reactive auth/server state.
 */
class SessionStore(context: Context) {

    private val prefs: SharedPreferences = createEncryptedPrefs(context)

    private val _isLoggedIn = MutableStateFlow(hasValidSession())
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private fun hasValidSession(): Boolean {
        val access = getAccessToken()
        val refresh = getRefreshToken()
        if (access.isNullOrBlank() && refresh.isNullOrBlank()) return false
        // Stay signed in if either access or refresh token is still unexpired
        return !JwtUtils.isExpired(access) || !JwtUtils.isExpired(refresh)
    }

    private val _baseUrl = MutableStateFlow(readBaseUrl())
    val baseUrl: StateFlow<String> = _baseUrl.asStateFlow()

    private fun createEncryptedPrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        } catch (_: Exception) {
            // Fallback to private app storage if device keystore is unavailable
            context.getSharedPreferences(PREFS_FALLBACK_NAME, Context.MODE_PRIVATE)
        }
    }

    fun getAccessToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)

    fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)

    fun getCurrentUserId(): Int = prefs.getInt(KEY_USER_ID, -1)

    fun getCurrentUserEmail(): String? = prefs.getString(KEY_USER_EMAIL, null)

    fun saveTokens(access: String, refresh: String?) {
        prefs.edit().apply {
            putString(KEY_ACCESS_TOKEN, access)
            if (refresh != null) putString(KEY_REFRESH_TOKEN, refresh)
            apply()
        }
        _isLoggedIn.value = true
    }

    fun saveUserIdentity(userId: Int, email: String) {
        prefs.edit()
            .putInt(KEY_USER_ID, userId)
            .putString(KEY_USER_EMAIL, email.trim().lowercase())
            .apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER_ID)
            .remove(KEY_USER_EMAIL)
            .apply()
        _isLoggedIn.value = false
    }

    fun hasCompletedOnboarding(): Boolean = prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    fun markOnboardingCompleted() {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
    }

    fun readBaseUrl(): String {
        val raw = prefs.getString(KEY_BASE_URL, BuildConfig.DEFAULT_API_BASE_URL)
            ?: BuildConfig.DEFAULT_API_BASE_URL
        return normalizeBaseUrl(raw)
    }

    fun saveBaseUrl(url: String) {
        val normalized = normalizeBaseUrl(url)
        prefs.edit().putString(KEY_BASE_URL, normalized).apply()
        _baseUrl.value = normalized
    }

    companion object {
        private const val PREFS_NAME = "hearing_vault_secure_prefs"
        private const val PREFS_FALLBACK_NAME = "hearing_vault_private_prefs"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "current_user_id"
        private const val KEY_USER_EMAIL = "current_user_email"
        private const val KEY_BASE_URL = "api_base_url"
        private const val KEY_ONBOARDING_DONE = "onboarding_completed"

        fun normalizeBaseUrl(input: String): String {
            var trimmed = input.trim()
            if (trimmed.isEmpty()) return BuildConfig.DEFAULT_API_BASE_URL
            if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                trimmed = "http://$trimmed"
            }
            if (!trimmed.endsWith("/")) {
                trimmed = "$trimmed/"
            }
            return trimmed
        }
    }
}
