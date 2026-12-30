package com.hearingvault.app

import android.app.Application
import com.hearingvault.app.di.AppContainer

class HearingVaultApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
