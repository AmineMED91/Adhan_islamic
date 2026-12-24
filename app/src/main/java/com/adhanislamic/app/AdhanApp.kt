package com.adhanislamic.app

import android.app.Application
import com.adhanislamic.app.alarm.Notifications
import com.adhanislamic.app.data.SettingsStore

class AdhanApp : Application() {
    val settings by lazy { SettingsStore(this) }

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
    }
}
