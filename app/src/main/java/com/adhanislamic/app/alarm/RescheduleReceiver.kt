package com.adhanislamic.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.adhanislamic.app.widget.PrayerWidgets

/** Android efface les alarmes au redémarrage, et un changement d'heure les rend fausses. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Ce récepteur est public ; il ne fait que recalculer l'alarme et les widgets, sans lire l'intention reçue.
        PrayerAlarms(context).scheduleNext()
        PrayerWidgets.refresh(context)
    }
}
