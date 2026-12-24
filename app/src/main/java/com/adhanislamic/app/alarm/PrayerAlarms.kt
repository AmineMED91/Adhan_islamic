package com.adhanislamic.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.adhanislamic.app.AdhanApp
import com.adhanislamic.app.data.AlertMode
import com.adhanislamic.core.Prayer
import java.time.Instant

/** Une seule alarme est posée à la fois : celle de la prochaine prière annoncée. */
class PrayerAlarms(private val context: Context) {
    private val manager = context.getSystemService(AlarmManager::class.java)

    val canBeExact: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()

    fun scheduleNext(now: Instant = Instant.now()) {
        val settings = (context.applicationContext as AdhanApp).settings.settings.value
        val announced = Prayer.withAdhan.filter { settings.mode(it) != AlertMode.SILENT }
        val next = if (settings.onboarded) settings.schedule().next(now, announced) else null
        if (next == null) {
            manager.cancel(pending(NEXT_PRAYER, Intent(context, PrayerReceiver::class.java)))
        } else {
            set(NEXT_PRAYER, next.time, PrayerReceiver.intent(context, next.prayer, next.time))
        }
    }

    fun scheduleTest(time: Instant) = set(TEST, time, PrayerReceiver.testIntent(context, time))

    private fun set(requestCode: Int, time: Instant, intent: Intent) {
        val operation = pending(requestCode, intent)
        if (canBeExact) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time.toEpochMilli(), operation)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time.toEpochMilli(), operation)
        }
    }

    private fun pending(requestCode: Int, intent: Intent) = PendingIntent.getBroadcast(
        context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val NEXT_PRAYER = 1
        const val TEST = 2
    }
}
