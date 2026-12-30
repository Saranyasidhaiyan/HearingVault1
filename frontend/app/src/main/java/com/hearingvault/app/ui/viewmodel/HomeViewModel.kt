package com.hearingvault.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hearingvault.app.data.model.DashboardSummaryDto
import com.hearingvault.app.data.repository.ApiResult
import com.hearingvault.app.data.repository.AuthRepository
import com.hearingvault.app.data.repository.VaultRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = false,
    val userName: String = "",
    val summary: DashboardSummaryDto? = null,
    val error: String? = null,
)

class HomeViewModel(
    private val vaultRepository: VaultRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        if (authRepository.isLoggedIn.value) {
            refresh()
        }
    }

    fun resetState() {
        _uiState.value = HomeUiState()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val profileRes = authRepository.getProfile()
            val name = if (profileRes is ApiResult.Success) {
                profileRes.data.fullName.substringBefore(" ")
            } else ""

            when (val res = vaultRepository.getSummary()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        userName = name.ifBlank { it.userName },
                        summary = res.data,
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        userName = name.ifBlank { it.userName },
                        error = res.message,
                    )
                }
            }
        }
    }
}
