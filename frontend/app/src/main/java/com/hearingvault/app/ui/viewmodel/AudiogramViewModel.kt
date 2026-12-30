package com.hearingvault.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hearingvault.app.data.model.AudiogramComparisonDto
import com.hearingvault.app.data.model.AudiogramDto
import com.hearingvault.app.data.model.AudiogramRequest
import com.hearingvault.app.data.repository.ApiResult
import com.hearingvault.app.data.repository.VaultRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AudiogramsUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val items: List<AudiogramDto> = emptyList(),
    val selected: AudiogramDto? = null,
    val comparison: AudiogramComparisonDto? = null,
    val searchQuery: String = "",
    val severityFilter: String = "all",
    val error: String? = null,
)

class AudiogramViewModel(private val vaultRepository: VaultRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AudiogramsUiState())
    val uiState: StateFlow<AudiogramsUiState> = _uiState.asStateFlow()

    fun resetState() {
        _uiState.value = AudiogramsUiState()
    }

    fun updateSearch(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        loadList()
    }

    fun updateSeverityFilter(severity: String) {
        _uiState.update { it.copy(severityFilter = severity) }
        loadList()
    }

    fun loadList() {
        val q = _uiState.value.searchQuery
        val sev = _uiState.value.severityFilter
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = vaultRepository.getAudiograms(q, sev)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, items = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun loadDetail(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, comparison = null) }
            when (val res = vaultRepository.getAudiogram(id)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, selected = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun saveAudiogram(
        editingId: Int?,
        request: AudiogramRequest,
        onSaved: (AudiogramDto) -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            val res = if (editingId == null) {
                vaultRepository.createAudiogram(request)
            } else {
                vaultRepository.updateAudiogram(editingId, request)
            }
            when (res) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSaving = false, selected = res.data) }
                    loadList()
                    onSaved(res.data)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSaving = false, error = res.message) }
            }
        }
    }

    fun deleteAudiogram(id: Int, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            when (val res = vaultRepository.deleteAudiogram(id)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSaving = false, selected = null) }
                    loadList()
                    onDeleted()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSaving = false, error = res.message) }
            }
        }
    }

    fun compareWith(baseId: Int, otherId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(error = null) }
            when (val res = vaultRepository.compareAudiograms(baseId, otherId)) {
                is ApiResult.Success -> _uiState.update { it.copy(comparison = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun clearComparison() {
        _uiState.update { it.copy(comparison = null) }
    }
}
