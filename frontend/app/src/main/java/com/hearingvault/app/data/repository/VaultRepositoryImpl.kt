package com.hearingvault.app.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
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
import com.hearingvault.app.data.local.SessionStore
import com.hearingvault.app.data.remote.client.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

class VaultRepositoryImpl(
    private val networkModule: NetworkModule,
    private val sessionStore: SessionStore,
    private val context: Context,
) : VaultRepository {

    override suspend fun getSummary(): ApiResult<DashboardSummaryDto> = safeApiCall {
        networkModule.vaultApi().getSummary()
    }

    override suspend fun getAudiograms(search: String?, severity: String?): ApiResult<List<AudiogramDto>> =
        safeApiCall {
            networkModule.vaultApi().getAudiograms(
                search = search?.takeIf { it.isNotBlank() },
                severity = severity?.takeIf { it.isNotBlank() && it != "all" },
            ).results
        }

    override suspend fun getAudiogram(id: Int): ApiResult<AudiogramDto> = safeApiCall {
        networkModule.vaultApi().getAudiogram(id)
    }

    override suspend fun createAudiogram(request: AudiogramRequest): ApiResult<AudiogramDto> = safeApiCall {
        networkModule.vaultApi().createAudiogram(request)
    }

    override suspend fun updateAudiogram(id: Int, request: AudiogramRequest): ApiResult<AudiogramDto> = safeApiCall {
        networkModule.vaultApi().updateAudiogram(id, request)
    }

    override suspend fun deleteAudiogram(id: Int): ApiResult<Unit> = safeApiCall {
        networkModule.vaultApi().deleteAudiogram(id)
        Unit
    }

    override suspend fun compareAudiograms(baseId: Int, otherId: Int): ApiResult<AudiogramComparisonDto> =
        safeApiCall {
            networkModule.vaultApi().compareAudiograms(baseId, otherId)
        }

    override suspend fun getDevices(): ApiResult<List<HearingDeviceDto>> = safeApiCall {
        networkModule.vaultApi().getDevices().results
    }

    override suspend fun createDevice(request: HearingDeviceRequest): ApiResult<HearingDeviceDto> = safeApiCall {
        networkModule.vaultApi().createDevice(request)
    }

    override suspend fun updateDevice(id: Int, request: HearingDeviceRequest): ApiResult<HearingDeviceDto> = safeApiCall {
        networkModule.vaultApi().updateDevice(id, request)
    }

    override suspend fun deleteDevice(id: Int): ApiResult<Unit> = safeApiCall {
        networkModule.vaultApi().deleteDevice(id)
        Unit
    }

    override suspend fun getLogs(): ApiResult<List<ListeningLogDto>> = safeApiCall {
        networkModule.vaultApi().getLogs().results
    }

    override suspend fun createLog(request: ListeningLogRequest): ApiResult<ListeningLogDto> = safeApiCall {
        networkModule.vaultApi().createLog(request)
    }

    override suspend fun updateLog(id: Int, request: ListeningLogRequest): ApiResult<ListeningLogDto> = safeApiCall {
        networkModule.vaultApi().updateLog(id, request)
    }

    override suspend fun deleteLog(id: Int): ApiResult<Unit> = safeApiCall {
        networkModule.vaultApi().deleteLog(id)
        Unit
    }

    override suspend fun getDocuments(): ApiResult<List<ClinicalDocumentDto>> = safeApiCall {
        networkModule.vaultApi().getDocuments().results
    }

    override suspend fun uploadDocument(
        title: String,
        docType: String,
        documentDate: String,
        notes: String,
        audiogramId: Int?,
        uri: Uri,
    ): ApiResult<ClinicalDocumentDto> = safeApiCall {
        val resolver = context.contentResolver
        val fileName = resolveFileName(uri)
        val mimeType = resolver.getType(uri) ?: "application/octet-stream"
        val bytes = withContext(Dispatchers.IO) {
            resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Unable to read selected file.")
        }

        val textPlain = "text/plain".toMediaTypeOrNull()
        val fileBody = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
        val filePart = MultipartBody.Part.createFormData("file", fileName, fileBody)

        networkModule.vaultApi().uploadDocument(
            title = title.trim().toRequestBody(textPlain),
            docType = docType.toRequestBody(textPlain),
            documentDate = documentDate.toRequestBody(textPlain),
            notes = notes.trim().toRequestBody(textPlain),
            audiogram = audiogramId?.toString()?.toRequestBody(textPlain),
            file = filePart,
        )
    }

    override suspend fun deleteDocument(id: Int): ApiResult<Unit> = safeApiCall {
        networkModule.vaultApi().deleteDocument(id)
        Unit
    }

    override suspend fun downloadDocumentToCache(doc: ClinicalDocumentDto): ApiResult<File> = safeApiCall {
        val response = networkModule.vaultApi().downloadDocument(doc.id)
        if (!response.isSuccessful || response.body() == null) {
            throw IllegalStateException("Download failed (${response.code()})")
        }
        withContext(Dispatchers.IO) {
            val userId = sessionStore.getCurrentUserId()
            val userFolder = if (userId > 0) "user_$userId" else "session"
            val dir = File(context.cacheDir, "documents/$userFolder").apply { mkdirs() }
            val safeName = doc.originalFilename.ifBlank { "document_${doc.id}.pdf" }
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val outFile = File(dir, "${doc.id}_$safeName")
            response.body()!!.byteStream().use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
            outFile
        }
    }

    override fun clearCachedDocuments() {
        runCatching {
            val dir = File(context.cacheDir, "documents")
            if (dir.exists()) {
                dir.deleteRecursively()
            }
        }
    }

    override suspend fun getEyeCareRecords(): ApiResult<List<EyeCareRecordDto>> = safeApiCall {
        networkModule.vaultApi().getEyeCareRecords().results
    }

    override suspend fun createEyeCareRecord(request: EyeCareRecordRequest): ApiResult<EyeCareRecordDto> = safeApiCall {
        networkModule.vaultApi().createEyeCareRecord(request)
    }

    override suspend fun updateEyeCareRecord(id: Int, request: EyeCareRecordRequest): ApiResult<EyeCareRecordDto> = safeApiCall {
        networkModule.vaultApi().updateEyeCareRecord(id, request)
    }

    override suspend fun deleteEyeCareRecord(id: Int): ApiResult<Unit> = safeApiCall {
        networkModule.vaultApi().deleteEyeCareRecord(id)
        Unit
    }

    override suspend fun getAppointments(status: String?): ApiResult<List<AppointmentBriefDto>> = safeApiCall {
        networkModule.vaultApi().getAppointments(status?.takeIf { it != "all" }).results
    }

    override suspend fun createAppointment(request: AppointmentRequest): ApiResult<AppointmentBriefDto> = safeApiCall {
        networkModule.vaultApi().createAppointment(request)
    }

    override suspend fun updateAppointment(id: Int, request: AppointmentRequest): ApiResult<AppointmentBriefDto> = safeApiCall {
        networkModule.vaultApi().updateAppointment(id, request)
    }

    override suspend fun deleteAppointment(id: Int): ApiResult<Unit> = safeApiCall {
        networkModule.vaultApi().deleteAppointment(id)
        Unit
    }

    private fun resolveFileName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return "report_${System.currentTimeMillis()}.pdf"
    }
}
