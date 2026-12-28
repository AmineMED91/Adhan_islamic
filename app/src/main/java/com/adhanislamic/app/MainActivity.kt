package com.adhanislamic.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.adhanislamic.app.alarm.Notifications
import com.adhanislamic.app.alarm.PrayerAlarms
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.ui.AdhanRoot
import com.adhanislamic.app.ui.AdhanTheme
import com.adhanislamic.app.widget.PrayerWidgets

class MainActivity : ComponentActivity() {
    private val store by lazy { (application as AdhanApp).settings }

    override fun attachBaseContext(base: Context) {
        val language = (base.applicationContext as AdhanApp).settings.settings.value.language
        super.attachBaseContext(base.localized(language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AdhanTheme { AdhanRoot(store.settings, ::change) }
        }
    }

    override fun onResume() {
        super.onResume()
        // L'autorisation des alarmes exactes a pu changer dans les réglages d'Android.
        PrayerAlarms(this).scheduleNext()
        PrayerWidgets.refresh(this)
    }

    private fun change(transform: (Settings) -> Settings) {
        val before = store.settings.value.language
        store.update(transform)
        PrayerAlarms(this).scheduleNext()
        PrayerWidgets.refresh(this)
        if (store.settings.value.language != before) {
            Notifications.createChannels(this)
            recreate()
        }
    }
}
