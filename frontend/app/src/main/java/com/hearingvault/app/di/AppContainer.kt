package com.hearingvault.app.di

import android.app.Application
import com.hearingvault.app.data.local.SessionStore
import com.hearingvault.app.data.remote.client.NetworkModule
import com.hearingvault.app.data.repository.AuthRepository
import com.hearingvault.app.data.repository.AuthRepositoryImpl
import com.hearingvault.app.data.repository.VaultRepository
import com.hearingvault.app.data.repository.VaultRepositoryImpl

/**
 * Lightweight manual dependency-injection container for Hearing Vault.
 * Keeps repository implementations decoupled from UI and ViewModels.
 */
class AppContainer(context: Application) {
    val sessionStore: SessionStore = SessionStore(context)
    val networkModule: NetworkModule = NetworkModule(sessionStore)
    val vaultRepository: VaultRepository = VaultRepositoryImpl(networkModule, sessionStore, context)
    val authRepository: AuthRepository = AuthRepositoryImpl(
        networkModule = networkModule,
        sessionStore = sessionStore,
        onSessionCleared = { vaultRepository.clearCachedDocuments() },
    )
    val viewModelFactory: HearingVaultViewModelFactory =
        HearingVaultViewModelFactory(authRepository, vaultRepository)
}
