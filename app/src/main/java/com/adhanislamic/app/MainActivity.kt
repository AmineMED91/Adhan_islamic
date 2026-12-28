package com.adhanislamic.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.adhanislamic.app.alarm.Notifications
import com.adhanislamic.app.alarm.PrayerAlarms
import com.adhanislamic.app.alarm.WirdReminder
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.ui.AdhanRoot
import com.adhanislamic.app.ui.AdhanTheme
import com.adhanislamic.app.widget.PrayerWidgets

class MainActivity : ComponentActivity() {
    private val store by lazy { (application as AdhanApp).settings }

    private var wirdRequested by mutableStateOf(false)

    override fun attachBaseContext(base: Context) {
        val language = (base.applicationContext as AdhanApp).settings.settings.value.language
        super.attachBaseContext(base.localized(language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) onNewIntent(intent)
        setContent {
            AdhanTheme { AdhanRoot(store.settings, wirdRequested, { wirdRequested = false }, ::change) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_WIRD) wirdRequested = true
    }

    override fun onResume() {
        super.onResume()
        // L'autorisation des alarmes exactes a pu changer dans les réglages d'Android.
        PrayerAlarms(this).scheduleNext()
        WirdReminder.refresh(this)
        PrayerWidgets.refresh(this)
    }

    private fun change(transform: (Settings) -> Settings) {
        val before = store.settings.value.language
        store.update(transform)
        PrayerAlarms(this).scheduleNext()
        WirdReminder.refresh(this)
        PrayerWidgets.refresh(this)
        if (store.settings.value.language != before) {
            Notifications.createChannels(this)
            recreate()
        }
    }

    companion object {
        private const val ACTION_WIRD = "com.adhanislamic.app.WIRD"

        /** Ouvre directement le wird du jour, depuis le rappel. */
        fun wirdIntent(context: Context): Intent =
            Intent(context, MainActivity::class.java).setAction(ACTION_WIRD)
    }
}
