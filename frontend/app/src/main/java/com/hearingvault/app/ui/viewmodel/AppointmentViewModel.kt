package com.hearingvault.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hearingvault.app.data.model.AppointmentBriefDto
import com.hearingvault.app.data.model.AppointmentRequest
import com.hearingvault.app.data.repository.ApiResult
import com.hearingvault.app.data.repository.VaultRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppointmentsUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val statusFilter: String = "all",
    val items: List<AppointmentBriefDto> = emptyList(),
    val error: String? = null,
    val infoMessage: String? = null,
)

class AppointmentViewModel(private val vaultRepository: VaultRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AppointmentsUiState())
    val uiState: StateFlow<AppointmentsUiState> = _uiState.asStateFlow()

    fun resetState() {
        _uiState.value = AppointmentsUiState()
    }

    fun setStatusFilter(filter: String) {
        _uiState.update { it.copy(statusFilter = filter) }
        loadAppointments()
    }

    fun loadAppointments() {
        val filter = _uiState.value.statusFilter
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = vaultRepository.getAppointments(filter)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, items = res.data)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, error = res.message)
                }
            }
        }
    }

    fun saveAppointment(editingId: Int?, request: AppointmentRequest, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            val res = if (editingId == null) {
                vaultRepository.createAppointment(request)
            } else {
                vaultRepository.updateAppointment(editingId, request)
            }
            when (res) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSaving = false, infoMessage = "Appointment saved.") }
                    loadAppointments()
                    onDone()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSaving = false, error = res.message) }
            }
        }
    }

    fun cancelAppointment(appt: AppointmentBriefDto) {
        val req = AppointmentRequest(
            title = appt.title,
            category = appt.category,
            doctorName = appt.doctorName,
            clinicName = appt.clinicName,
            appointmentDate = appt.appointmentDate,
            appointmentTime = appt.appointmentTime,
            status = "cancelled",
            notes = appt.notes,
        )
        saveAppointment(appt.id, req) {}
    }

    fun markCompleted(appt: AppointmentBriefDto) {
        val req = AppointmentRequest(
            title = appt.title,
            category = appt.category,
            doctorName = appt.doctorName,
            clinicName = appt.clinicName,
            appointmentDate = appt.appointmentDate,
            appointmentTime = appt.appointmentTime,
            status = "completed",
            notes = appt.notes,
        )
        saveAppointment(appt.id, req) {}
    }
}
