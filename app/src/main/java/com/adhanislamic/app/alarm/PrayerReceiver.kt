package com.adhanislamic.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import com.adhanislamic.app.AdhanApp
import com.adhanislamic.app.data.AlertMode
import com.adhanislamic.app.data.Settings
import com.adhanislamic.core.Prayer
import java.time.Duration
import java.time.Instant

/** Reçoit l'alarme d'une prière, l'annonce, puis pose l'alarme suivante. */
class PrayerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val now = Instant.now()
        val time = Instant.ofEpochMilli(intent.getLongExtra(EXTRA_TIME, 0))
        val prayer = Prayer.entries.find { it.name == intent.getStringExtra(EXTRA_PRAYER) }
        val settings = (context.applicationContext as AdhanApp).settings.settings.value

        // Repartir de l'heure prévue évite d'annoncer deux fois la même prière.
        if (prayer != null) PrayerAlarms(context).scheduleNext(maxOf(now, time))
        // Une alarme livrée très tard (téléphone éteint) annoncerait une prière déjà passée.
        if (Duration.between(time, now) > MAX_DELAY) return

        val mode = if (prayer == null) AlertMode.ADHAN else settings.mode(prayer)
        when {
            mode == AlertMode.SILENT -> Unit
            mode == AlertMode.ADHAN && context.canPlay(settings) -> AdhanService.play(context, prayer)
            else -> Notifications.announce(context, prayer)
        }
    }

    private fun Context.canPlay(settings: Settings): Boolean {
        val audio = getSystemService(AudioManager::class.java)
        val inCall = audio.mode != AudioManager.MODE_NORMAL
        val silenced = audio.ringerMode != AudioManager.RINGER_MODE_NORMAL
        return !inCall && (!silenced || settings.playInSilentMode)
    }

    companion object {
        private const val EXTRA_PRAYER = "prayer"
        private const val EXTRA_TIME = "time"
        private val MAX_DELAY: Duration = Duration.ofMinutes(15)

        fun intent(context: Context, prayer: Prayer, time: Instant): Intent =
            testIntent(context, time).putExtra(EXTRA_PRAYER, prayer.name)

        /** Sans prière : un essai demandé depuis l'écran Adhan. */
        fun testIntent(context: Context, time: Instant): Intent =
            Intent(context, PrayerReceiver::class.java).putExtra(EXTRA_TIME, time.toEpochMilli())
    }
}
