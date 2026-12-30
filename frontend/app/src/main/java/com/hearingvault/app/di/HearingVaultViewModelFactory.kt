package com.hearingvault.app.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.hearingvault.app.data.repository.AuthRepository
import com.hearingvault.app.data.repository.VaultRepository
import com.hearingvault.app.ui.viewmodel.AppointmentViewModel
import com.hearingvault.app.ui.viewmodel.AudiogramViewModel
import com.hearingvault.app.ui.viewmodel.AuthViewModel
import com.hearingvault.app.ui.viewmodel.CareViewModel
import com.hearingvault.app.ui.viewmodel.EyeCareViewModel
import com.hearingvault.app.ui.viewmodel.HomeViewModel
import com.hearingvault.app.ui.viewmodel.ProfileViewModel

/**
 * Lifecycle-aware ViewModel factory injecting repository interfaces.
 */
class HearingVaultViewModelFactory(
    private val authRepository: AuthRepository,
    private val vaultRepository: VaultRepository,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) ->
                AuthViewModel(authRepository) as T
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(vaultRepository, authRepository) as T
            modelClass.isAssignableFrom(AudiogramViewModel::class.java) ->
                AudiogramViewModel(vaultRepository) as T
            modelClass.isAssignableFrom(CareViewModel::class.java) ->
                CareViewModel(vaultRepository) as T
            modelClass.isAssignableFrom(EyeCareViewModel::class.java) ->
                EyeCareViewModel(vaultRepository) as T
            modelClass.isAssignableFrom(AppointmentViewModel::class.java) ->
                AppointmentViewModel(vaultRepository) as T
            modelClass.isAssignableFrom(ProfileViewModel::class.java) ->
                ProfileViewModel(authRepository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
