package com.adhanislamic.app

import android.app.Application
import com.adhanislamic.app.alarm.Notifications
import com.adhanislamic.app.data.SettingsStore
import com.adhanislamic.app.wird.WirdStore

class AdhanApp : Application() {
    val settings by lazy { SettingsStore(this) }
    val wird by lazy { WirdStore(this) }

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
    }
}
