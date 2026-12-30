package com.hearingvault.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hearingvault.app.data.model.ClinicalDocumentDto
import com.hearingvault.app.data.model.HearingDeviceDto
import com.hearingvault.app.data.model.HearingDeviceRequest
import com.hearingvault.app.data.model.ListeningLogDto
import com.hearingvault.app.data.model.ListeningLogRequest
import com.hearingvault.app.data.repository.ApiResult
import com.hearingvault.app.data.repository.VaultRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class CareUiState(
    val selectedTab: Int = 0, // 0=Devices, 1=Logs, 2=Documents
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val devices: List<HearingDeviceDto> = emptyList(),
    val logs: List<ListeningLogDto> = emptyList(),
    val documents: List<ClinicalDocumentDto> = emptyList(),
    val error: String? = null,
    val infoMessage: String? = null,
)

class CareViewModel(private val vaultRepository: VaultRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(CareUiState())
    val uiState: StateFlow<CareUiState> = _uiState.asStateFlow()

    fun resetState() {
        _uiState.value = CareUiState()
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index, error = null) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(infoMessage = null, error = null) }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val devRes = vaultRepository.getDevices()
            val logRes = vaultRepository.getLogs()
            val docRes = vaultRepository.getDocuments()

            val firstError = listOf(devRes, logRes, docRes)
                .filterIsInstance<ApiResult.Error>()
                .firstOrNull()?.message

            _uiState.update {
                it.copy(
                    isLoading = false,
                    devices = (devRes as? ApiResult.Success)?.data ?: emptyList(),
                    logs = (logRes as? ApiResult.Success)?.data ?: emptyList(),
                    documents = (docRes as? ApiResult.Success)?.data ?: emptyList(),
                    error = firstError,
                )
            }
        }
    }

    fun saveDevice(editingId: Int?, request: HearingDeviceRequest, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            val res = if (editingId == null) {
                vaultRepository.createDevice(request)
            } else {
                vaultRepository.updateDevice(editingId, request)
            }
            when (res) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSaving = false, infoMessage = "Device saved.") }
                    refreshAll()
                    onDone()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSaving = false, error = res.message) }
            }
        }
    }

    fun deleteDevice(id: Int) {
        viewModelScope.launch {
            when (val res = vaultRepository.deleteDevice(id)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(infoMessage = "Device removed.") }
                    refreshAll()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun saveLog(editingId: Int?, request: ListeningLogRequest, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            val res = if (editingId == null) {
                vaultRepository.createLog(request)
            } else {
                vaultRepository.updateLog(editingId, request)
            }
            when (res) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSaving = false, infoMessage = "Listening log saved.") }
                    refreshAll()
                    onDone()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSaving = false, error = res.message) }
            }
        }
    }

    fun deleteLog(id: Int) {
        viewModelScope.launch {
            when (val res = vaultRepository.deleteLog(id)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(infoMessage = "Log deleted.") }
                    refreshAll()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun uploadDocument(
        title: String,
        docType: String,
        documentDate: String,
        notes: String,
        uri: Uri,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            when (
                val res = vaultRepository.uploadDocument(
                    title = title,
                    docType = docType,
                    documentDate = documentDate,
                    notes = notes,
                    audiogramId = null,
                    uri = uri,
                )
            ) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSaving = false, infoMessage = "Document uploaded.") }
                    refreshAll()
                    onDone()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSaving = false, error = res.message) }
            }
        }
    }

    fun downloadDocument(doc: ClinicalDocumentDto, onReady: (File) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(error = null) }
            when (val res = vaultRepository.downloadDocumentToCache(doc)) {
                is ApiResult.Success -> onReady(res.data)
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun deleteDocument(id: Int) {
        viewModelScope.launch {
            when (val res = vaultRepository.deleteDocument(id)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(infoMessage = "Document deleted.") }
                    refreshAll()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }
}
