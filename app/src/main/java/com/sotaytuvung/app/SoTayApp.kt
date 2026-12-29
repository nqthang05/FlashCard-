package com.sotaytuvung.app

import android.app.Application
import com.sotaytuvung.app.notification.NotificationHelper

class SoTayApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
    }
}
