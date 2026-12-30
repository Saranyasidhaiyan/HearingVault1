package com.hearingvault.app.data.model

import com.google.gson.annotations.SerializedName

data class FrequencyThresholdDto(
    val id: Int? = null,
    val ear: String,
    val conduction: String = "air",
    @SerializedName("frequency_hz") val frequencyHz: Int,
    @SerializedName("threshold_db") val thresholdDb: Int,
)

data class AudiogramDto(
    val id: Int,
    val title: String,
    @SerializedName("test_date") val testDate: String,
    @SerializedName("next_checkup_date") val nextCheckupDate: String? = null,
    @SerializedName("clinic_name") val clinicName: String = "",
    @SerializedName("audiologist_name") val audiologistName: String = "",
    @SerializedName("appointment_details") val appointmentDetails: String = "",
    @SerializedName("test_type") val testType: String = "pure_tone",
    @SerializedName("left_pta_db") val leftPtaDb: Double? = null,
    @SerializedName("right_pta_db") val rightPtaDb: Double? = null,
    @SerializedName("overall_severity") val overallSeverity: String = "unknown",
    val notes: String = "",
    val thresholds: List<FrequencyThresholdDto> = emptyList(),
    @SerializedName("document_count") val documentCount: Int = 0,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
)

data class AudiogramRequest(
    val title: String,
    @SerializedName("test_date") val testDate: String,
    @SerializedName("next_checkup_date") val nextCheckupDate: String? = null,
    @SerializedName("clinic_name") val clinicName: String = "",
    @SerializedName("audiologist_name") val audiologistName: String = "",
    @SerializedName("appointment_details") val appointmentDetails: String = "",
    @SerializedName("test_type") val testType: String = "pure_tone",
    val notes: String = "",
    val thresholds: List<FrequencyThresholdDto>,
)

data class AudiogramBriefDto(
    val id: Int,
    val title: String,
    @SerializedName("test_date") val testDate: String,
    @SerializedName("clinic_name") val clinicName: String? = null,
    @SerializedName("left_pta_db") val leftPtaDb: Double? = null,
    @SerializedName("right_pta_db") val rightPtaDb: Double? = null,
    @SerializedName("overall_severity") val overallSeverity: String = "unknown",
)

data class ComparisonDeltaDto(
    val ear: String,
    val conduction: String,
    @SerializedName("frequency_hz") val frequencyHz: Int,
    @SerializedName("base_db") val baseDb: Int?,
    @SerializedName("other_db") val otherDb: Int?,
    @SerializedName("delta_db") val deltaDb: Int?,
)

data class AudiogramComparisonDto(
    val base: AudiogramBriefDto,
    val other: AudiogramBriefDto,
    @SerializedName("left_pta_delta_db") val leftPtaDeltaDb: Double?,
    @SerializedName("right_pta_delta_db") val rightPtaDeltaDb: Double?,
    val deltas: List<ComparisonDeltaDto>,
)

data class HearingDeviceDto(
    val id: Int,
    val name: String,
    val manufacturer: String = "",
    @SerializedName("model_name") val modelName: String = "",
    @SerializedName("device_type") val deviceType: String = "ric",
    @SerializedName("ear_side") val earSide: String = "bilateral",
    @SerializedName("serial_number") val serialNumber: String = "",
    @SerializedName("purchase_date") val purchaseDate: String? = null,
    @SerializedName("warranty_expiry") val warrantyExpiry: String? = null,
    @SerializedName("battery_type") val batteryType: String = "",
    @SerializedName("last_serviced_date") val lastServicedDate: String? = null,
    @SerializedName("is_active") val isActive: Boolean = true,
    val notes: String = "",
)

data class HearingDeviceRequest(
    val name: String,
    val manufacturer: String = "",
    @SerializedName("model_name") val modelName: String = "",
    @SerializedName("device_type") val deviceType: String = "ric",
    @SerializedName("ear_side") val earSide: String = "bilateral",
    @SerializedName("serial_number") val serialNumber: String = "",
    @SerializedName("purchase_date") val purchaseDate: String? = null,
    @SerializedName("warranty_expiry") val warrantyExpiry: String? = null,
    @SerializedName("battery_type") val batteryType: String = "",
    @SerializedName("is_active") val isActive: Boolean = true,
    val notes: String = "",
)

data class ListeningLogDto(
    val id: Int,
    @SerializedName("log_date") val logDate: String,
    val environment: String = "other",
    @SerializedName("duration_minutes") val durationMinutes: Int,
    @SerializedName("estimated_db") val estimatedDb: Int? = null,
    @SerializedName("ear_protection_used") val earProtectionUsed: Boolean = false,
    @SerializedName("tinnitus_level") val tinnitusLevel: Int = 0,
    val notes: String = "",
)

data class ListeningLogRequest(
    @SerializedName("log_date") val logDate: String,
    val environment: String = "other",
    @SerializedName("duration_minutes") val durationMinutes: Int,
    @SerializedName("estimated_db") val estimatedDb: Int? = null,
    @SerializedName("ear_protection_used") val earProtectionUsed: Boolean = false,
    @SerializedName("tinnitus_level") val tinnitusLevel: Int = 0,
    val notes: String = "",
)

data class ClinicalDocumentDto(
    val id: Int,
    val audiogram: Int? = null,
    @SerializedName("audiogram_title") val audiogramTitle: String? = null,
    val title: String,
    @SerializedName("doc_type") val docType: String = "audiogram_pdf",
    @SerializedName("document_date") val documentDate: String,
    @SerializedName("original_filename") val originalFilename: String = "",
    @SerializedName("file_size_bytes") val fileSizeBytes: Long = 0,
    @SerializedName("download_url") val downloadUrl: String? = null,
    val notes: String = "",
)

data class TrendPointDto(
    val id: Int,
    val title: String,
    @SerializedName("test_date") val testDate: String,
    @SerializedName("left_pta_db") val leftPtaDb: Double? = null,
    @SerializedName("right_pta_db") val rightPtaDb: Double? = null,
)

data class WarrantyAlertDto(
    val id: Int,
    val name: String,
    @SerializedName("ear_side") val earSide: String,
    @SerializedName("warranty_expiry") val warrantyExpiry: String,
)

data class AppointmentBriefDto(
    val id: Int,
    val title: String,
    val category: String = "hearing",
    @SerializedName("doctor_name") val doctorName: String = "",
    @SerializedName("clinic_name") val clinicName: String = "",
    @SerializedName("appointment_date") val appointmentDate: String,
    @SerializedName("appointment_time") val appointmentTime: String? = null,
    val status: String = "upcoming",
    val notes: String = "",
)

data class AppointmentRequest(
    val title: String,
    val category: String = "hearing",
    @SerializedName("doctor_name") val doctorName: String = "",
    @SerializedName("clinic_name") val clinicName: String = "",
    @SerializedName("appointment_date") val appointmentDate: String,
    @SerializedName("appointment_time") val appointmentTime: String? = null,
    val status: String = "upcoming",
    val notes: String = "",
)

data class HealthReminderBriefDto(
    val id: Int,
    val title: String,
    @SerializedName("reminder_type") val reminderType: String = "checkup",
    @SerializedName("due_date") val dueDate: String,
    @SerializedName("is_completed") val isCompleted: Boolean = false,
)

data class RecentActivityDto(
    val id: String,
    @SerializedName("activity_type") val activityType: String,
    val title: String,
    val subtitle: String = "",
    @SerializedName("activity_date") val activityDate: String,
)

data class EyeCareRecordDto(
    val id: Int,
    val title: String,
    @SerializedName("last_checkup_date") val lastCheckupDate: String,
    @SerializedName("next_checkup_date") val nextCheckupDate: String? = null,
    @SerializedName("doctor_name") val doctorName: String = "",
    @SerializedName("clinic_name") val clinicName: String = "",
    @SerializedName("appointment_details") val appointmentDetails: String = "",
    val notes: String = "",
)

data class EyeCareRecordRequest(
    val title: String,
    @SerializedName("last_checkup_date") val lastCheckupDate: String,
    @SerializedName("next_checkup_date") val nextCheckupDate: String? = null,
    @SerializedName("doctor_name") val doctorName: String = "",
    @SerializedName("clinic_name") val clinicName: String = "",
    @SerializedName("appointment_details") val appointmentDetails: String = "",
    val notes: String = "",
)

data class DashboardSummaryDto(
    @SerializedName("total_audiograms") val totalAudiograms: Int = 0,
    @SerializedName("latest_audiogram") val latestAudiogram: AudiogramBriefDto? = null,
    @SerializedName("pta_trend") val ptaTrend: List<TrendPointDto> = emptyList(),
    @SerializedName("active_devices") val activeDevices: Int = 0,
    @SerializedName("upcoming_warranties") val upcomingWarranties: List<WarrantyAlertDto> = emptyList(),
    @SerializedName("logs_last_30_days") val logsLast30Days: Int = 0,
    @SerializedName("protected_percent_30_days") val protectedPercent30Days: Int = 0,
    @SerializedName("avg_tinnitus_30_days") val avgTinnitus30Days: Double = 0.0,
    @SerializedName("avg_estimated_db_30_days") val avgEstimatedDb30Days: Double? = null,
    @SerializedName("total_documents") val totalDocuments: Int = 0,
    @SerializedName("upcoming_checkups_count") val upcomingCheckupsCount: Int = 0,
    @SerializedName("upcoming_checkups") val upcomingCheckups: List<AppointmentBriefDto> = emptyList(),
    @SerializedName("completed_appointments_count") val completedAppointmentsCount: Int = 0,
    @SerializedName("completed_appointments") val completedAppointments: List<AppointmentBriefDto> = emptyList(),
    @SerializedName("pending_reminders_count") val pendingRemindersCount: Int = 0,
    @SerializedName("pending_reminders") val pendingReminders: List<HealthReminderBriefDto> = emptyList(),
    @SerializedName("recent_activities") val recentActivities: List<RecentActivityDto> = emptyList(),
)
