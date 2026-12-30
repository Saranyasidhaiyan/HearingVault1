package com.hearingvault.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hearingvault.app.data.model.EyeCareRecordDto
import com.hearingvault.app.data.model.EyeCareRecordRequest
import com.hearingvault.app.data.repository.ApiResult
import com.hearingvault.app.data.repository.VaultRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EyeCareUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val records: List<EyeCareRecordDto> = emptyList(),
    val error: String? = null,
    val infoMessage: String? = null,
)

class EyeCareViewModel(private val vaultRepository: VaultRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(EyeCareUiState())
    val uiState: StateFlow<EyeCareUiState> = _uiState.asStateFlow()

    fun resetState() {
        _uiState.value = EyeCareUiState()
    }

    fun loadRecords() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = vaultRepository.getEyeCareRecords()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, records = res.data)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, error = res.message)
                }
            }
        }
    }

    fun saveRecord(editingId: Int?, request: EyeCareRecordRequest, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            val res = if (editingId == null) {
                vaultRepository.createEyeCareRecord(request)
            } else {
                vaultRepository.updateEyeCareRecord(editingId, request)
            }
            when (res) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSaving = false, infoMessage = "Eye care record saved.") }
                    loadRecords()
                    onDone()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSaving = false, error = res.message) }
            }
        }
    }

    fun deleteRecord(id: Int) {
        viewModelScope.launch {
            when (val res = vaultRepository.deleteEyeCareRecord(id)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(infoMessage = "Eye care record deleted.") }
                    loadRecords()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }
}
