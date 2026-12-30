package com.hearingvault.app

import android.app.Application
import com.hearingvault.app.di.AppContainer
import com.hearingvault.app.notifications.ReminderNotificationHelper
import com.hearingvault.app.notifications.ReminderScheduler

class HearingVaultApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderNotificationHelper.ensureChannel(this)
        ReminderScheduler.schedulePeriodicChecks(this)
    }
}
