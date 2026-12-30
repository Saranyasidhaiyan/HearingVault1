package com.hearingvault.app

import android.app.Application
import com.hearingvault.app.data.local.SessionStore
import com.hearingvault.app.data.remote.NetworkModule
import com.hearingvault.app.data.repository.AuthRepository
import com.hearingvault.app.data.repository.VaultRepository

class HearingVaultApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(context: Application) {
    val sessionStore = SessionStore(context)
    val networkModule = NetworkModule(sessionStore)
    val authRepository = AuthRepository(networkModule, sessionStore)
    val vaultRepository = VaultRepository(networkModule, context)
}
