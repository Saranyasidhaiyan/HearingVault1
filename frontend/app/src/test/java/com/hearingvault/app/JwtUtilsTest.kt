package com.hearingvault.app

import com.hearingvault.app.util.JwtUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class JwtUtilsTest {

    private fun buildJwt(payloadJson: String): String {
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val header = encoder.encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val payload = encoder.encodeToString(payloadJson.toByteArray())
        return "$header.$payload.signature"
    }

    @Test
    fun extractExpiryEpochSeconds_parsesValidJwt() {
        val token = buildJwt("""{"user_id":42,"exp":2000000000}""")
        assertEquals(2_000_000_000L, JwtUtils.extractExpiryEpochSeconds(token))
    }

    @Test
    fun isExpired_detectsPastAndNearExpiryTokens() {
        val now = 1_700_000_000L
        val expired = buildJwt("""{"exp":${now - 60}}""")
        val withinSkew = buildJwt("""{"exp":${now + 10}}""")
        val valid = buildJwt("""{"exp":${now + 3600}}""")

        assertTrue(JwtUtils.isExpired(expired, nowEpochSeconds = now))
        assertTrue(JwtUtils.isExpired(withinSkew, nowEpochSeconds = now, skewSeconds = 30))
        assertFalse(JwtUtils.isExpired(valid, nowEpochSeconds = now, skewSeconds = 30))
    }

    @Test
    fun malformedOrMissingToken_isTreatedAsExpired() {
        assertNull(JwtUtils.extractExpiryEpochSeconds("not-a-jwt"))
        assertTrue(JwtUtils.isExpired(null))
        assertTrue(JwtUtils.isExpired("bad.token"))
    }
}
