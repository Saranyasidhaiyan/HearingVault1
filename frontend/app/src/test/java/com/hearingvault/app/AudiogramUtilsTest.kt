package com.hearingvault.app

import com.hearingvault.app.util.AudiogramUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AudiogramUtilsTest {

    @Test
    fun computePta_usesStandardSpeechFrequencies() {
        val map = mapOf(
            125 to 10,
            250 to 10,
            500 to 20,
            1000 to 25,
            2000 to 35,
            4000 to 40,
            8000 to 70,
        )
        assertEquals(30.0, AudiogramUtils.computePta(map))
    }

    @Test
    fun computePta_emptyMapReturnsNull() {
        assertNull(AudiogramUtils.computePta(emptyMap()))
    }

    @Test
    fun classifySeverity_matchesWhoGrades() {
        assertEquals("normal", AudiogramUtils.classifySeverity(20.0))
        assertEquals("normal", AudiogramUtils.classifySeverity(25.0))
        assertEquals("mild", AudiogramUtils.classifySeverity(30.0))
        assertEquals("moderate", AudiogramUtils.classifySeverity(50.0))
        assertEquals("moderately_severe", AudiogramUtils.classifySeverity(65.0))
        assertEquals("severe", AudiogramUtils.classifySeverity(85.0))
        assertEquals("profound", AudiogramUtils.classifySeverity(95.0))
    }

    @Test
    fun worstSeverity_picksMoreSevereEar() {
        assertEquals("moderate", AudiogramUtils.worstSeverity(20.0, 48.0))
    }

    @Test
    fun formatFrequency_formatsKilohertz() {
        assertEquals("500", AudiogramUtils.formatFrequency(500))
        assertEquals("4k", AudiogramUtils.formatFrequency(4000))
    }
}
