package com.hearingvault.app.util

import java.util.Base64

/**
 * Pure Kotlin helper for inspecting JWT expiration claims (`exp`) locally
 * without adding extra third-party JWT libraries.
 */
object JwtUtils {

    private val expRegex = Regex("\"exp\"\\s*:\\s*(\\d+)")

    /**
     * Extracts the `exp` claim (epoch seconds) from a JWT payload, or null if malformed.
     */
    fun extractExpiryEpochSeconds(token: String?): Long? {
        if (token.isNullOrBlank()) return null
        val parts = token.split('.')
        if (parts.size != 3) return null
        return runCatching {
            val payloadBytes = Base64.getUrlDecoder().decode(padBase64Url(parts[1]))
            val json = String(payloadBytes, Charsets.UTF_8)
            expRegex.find(json)?.groupValues?.get(1)?.toLongOrNull()
        }.getOrNull()
    }

    /**
     * Returns true when the token is missing, malformed, or expired (accounting for clock skew).
     */
    fun isExpired(
        token: String?,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
        skewSeconds: Long = 30L,
    ): Boolean {
        val exp = extractExpiryEpochSeconds(token) ?: return true
        return exp <= (nowEpochSeconds + skewSeconds)
    }

    private fun padBase64Url(input: String): String {
        val rem = input.length % 4
        return if (rem == 0) input else input + "=".repeat(4 - rem)
    }
}
