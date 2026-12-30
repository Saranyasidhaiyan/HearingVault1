package com.hearingvault.app.data.repository

import android.net.Uri
import com.hearingvault.app.data.model.AppointmentBriefDto
import com.hearingvault.app.data.model.AppointmentRequest
import com.hearingvault.app.data.model.AudiogramComparisonDto
import com.hearingvault.app.data.model.AudiogramDto
import com.hearingvault.app.data.model.AudiogramRequest
import com.hearingvault.app.data.model.ClinicalDocumentDto
import com.hearingvault.app.data.model.DashboardSummaryDto
import com.hearingvault.app.data.model.EyeCareRecordDto
import com.hearingvault.app.data.model.EyeCareRecordRequest
import com.hearingvault.app.data.model.HearingDeviceDto
import com.hearingvault.app.data.model.HearingDeviceRequest
import com.hearingvault.app.data.model.ListeningLogDto
import com.hearingvault.app.data.model.ListeningLogRequest
import java.io.File

interface VaultRepository {
    suspend fun getSummary(): ApiResult<DashboardSummaryDto>

    suspend fun getAudiograms(search: String? = null, severity: String? = null): ApiResult<List<AudiogramDto>>
    suspend fun getAudiogram(id: Int): ApiResult<AudiogramDto>
    suspend fun createAudiogram(request: AudiogramRequest): ApiResult<AudiogramDto>
    suspend fun updateAudiogram(id: Int, request: AudiogramRequest): ApiResult<AudiogramDto>
    suspend fun deleteAudiogram(id: Int): ApiResult<Unit>
    suspend fun compareAudiograms(baseId: Int, otherId: Int): ApiResult<AudiogramComparisonDto>

    suspend fun getDevices(): ApiResult<List<HearingDeviceDto>>
    suspend fun createDevice(request: HearingDeviceRequest): ApiResult<HearingDeviceDto>
    suspend fun updateDevice(id: Int, request: HearingDeviceRequest): ApiResult<HearingDeviceDto>
    suspend fun deleteDevice(id: Int): ApiResult<Unit>

    suspend fun getLogs(): ApiResult<List<ListeningLogDto>>
    suspend fun createLog(request: ListeningLogRequest): ApiResult<ListeningLogDto>
    suspend fun updateLog(id: Int, request: ListeningLogRequest): ApiResult<ListeningLogDto>
    suspend fun deleteLog(id: Int): ApiResult<Unit>

    suspend fun getDocuments(): ApiResult<List<ClinicalDocumentDto>>
    suspend fun uploadDocument(
        title: String,
        docType: String,
        documentDate: String,
        notes: String,
        audiogramId: Int?,
        uri: Uri,
    ): ApiResult<ClinicalDocumentDto>
    suspend fun deleteDocument(id: Int): ApiResult<Unit>
    suspend fun downloadDocumentToCache(doc: ClinicalDocumentDto): ApiResult<File>
    fun clearCachedDocuments()

    suspend fun getEyeCareRecords(): ApiResult<List<EyeCareRecordDto>>
    suspend fun createEyeCareRecord(request: EyeCareRecordRequest): ApiResult<EyeCareRecordDto>
    suspend fun updateEyeCareRecord(id: Int, request: EyeCareRecordRequest): ApiResult<EyeCareRecordDto>
    suspend fun deleteEyeCareRecord(id: Int): ApiResult<Unit>

    suspend fun getAppointments(status: String? = null): ApiResult<List<AppointmentBriefDto>>
    suspend fun createAppointment(request: AppointmentRequest): ApiResult<AppointmentBriefDto>
    suspend fun updateAppointment(id: Int, request: AppointmentRequest): ApiResult<AppointmentBriefDto>
    suspend fun deleteAppointment(id: Int): ApiResult<Unit>
}
