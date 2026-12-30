package com.hearingvault.app.util

import kotlin.math.roundToInt

/**
 * Pure Kotlin audiology utilities mirrored with the Django backend calculations.
 */
object AudiogramUtils {

    val standardFrequencies = listOf(125, 250, 500, 1000, 2000, 4000, 8000)
    val ptaFrequencies = setOf(500, 1000, 2000, 4000)

    fun computePta(freqToDb: Map<Int, Int>): Double? {
        val values = ptaFrequencies.mapNotNull { freqToDb[it] }
        if (values.isEmpty()) return null
        val avg = values.average()
        return (avg * 10.0).roundToInt() / 10.0
    }

    fun classifySeverity(ptaDb: Double?): String {
        if (ptaDb == null) return "unknown"
        return when {
            ptaDb <= 25.0 -> "normal"
            ptaDb <= 40.0 -> "mild"
            ptaDb <= 55.0 -> "moderate"
            ptaDb <= 70.0 -> "moderately_severe"
            ptaDb <= 90.0 -> "severe"
            else -> "profound"
        }
    }

    fun worstSeverity(leftPta: Double?, rightPta: Double?): String {
        val maxPta = listOfNotNull(leftPta, rightPta).maxOrNull() ?: return "unknown"
        return classifySeverity(maxPta)
    }

    fun severityLabel(code: String): String = when (code) {
        "normal" -> "Normal"
        "mild" -> "Mild"
        "moderate" -> "Moderate"
        "moderately_severe" -> "Mod. Severe"
        "severe" -> "Severe"
        "profound" -> "Profound"
        else -> "Unknown"
    }

    fun formatFrequency(freqHz: Int): String = if (freqHz >= 1000) {
        "${freqHz / 1000}k"
    } else {
        freqHz.toString()
    }

    fun formatDb(db: Double?): String = if (db == null) "--" else String.format("%.1f dB", db)

    fun formatFileSize(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }

    fun testTypeLabel(code: String): String = when (code) {
        "pure_tone" -> "Pure-Tone"
        "speech" -> "Speech"
        "screening" -> "Screening"
        "home_check" -> "Home Check"
        else -> code.replaceFirstChar { it.uppercase() }
    }

    fun deviceTypeLabel(code: String): String = when (code) {
        "bte" -> "BTE"
        "ric" -> "RIC"
        "ite" -> "ITE"
        "cic" -> "CIC"
        "cochlear_implant" -> "Cochlear Implant"
        "earplugs" -> "Earplugs"
        else -> "Other"
    }

    fun environmentLabel(code: String): String = when (code) {
        "concert" -> "Concert"
        "workplace" -> "Workplace"
        "traffic" -> "Traffic"
        "headphones" -> "Headphones"
        "home" -> "Home"
        "clinic" -> "Clinic"
        else -> "Other"
    }

    fun docTypeLabel(code: String): String = when (code) {
        "audiogram_pdf" -> "Audiogram"
        "prescription" -> "Prescription"
        "warranty" -> "Warranty"
        "lab_report" -> "Lab Report"
        else -> "Other"
    }
}
