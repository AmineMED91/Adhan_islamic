package com.adhanislamic.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.adhanislamic.app.AdhanApp
import com.adhanislamic.app.wird.Wird
import com.adhanislamic.core.PrayerEvent
import com.adhanislamic.core.PrayerSchedule
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

/** Rappels du wird tant qu'il reste quelque chose à terminer : chaque jour, et après chaque prière. */
object WirdReminder {
    /** Laisse le temps de prier à la mosquée avant de rappeler le wird. */
    val AFTER_PRAYER: Duration = Duration.ofMinutes(30)

    /** À appeler après chaque changement du wird : pose les prochains rappels et retire ceux devenus inutiles. */
    fun refresh(context: Context, now: ZonedDateTime = ZonedDateTime.now()) {
        val app = context.applicationContext as AdhanApp
        val wird = app.wird.wird.value
        val schedule = app.settings.settings.value.schedule(now.zone)
        val prayer = checkNotNull(schedule.last(now.toInstant())).time
        if (wird.on(now.toLocalDate()).isDayDone) Notifications.cancelWird(context)
        if (wird.remainingAfter(prayer).isEmpty()) Notifications.cancelPrayerWird(context)

        set(context, Intent(context, WirdReceiver::class.java), wird.nextReminder(now)?.toInstant())
        set(context, WirdReceiver.afterPrayerIntent(context), nextAfterPrayer(wird, schedule, now.toInstant()))
    }

    private fun nextAfterPrayer(wird: Wird, schedule: PrayerSchedule, now: Instant): Instant? {
        val needed = wird.active && wird.prayerReminder && wird.personal.any { it.afterPrayer }
        return if (needed) schedule.next(now - AFTER_PRAYER)?.time?.plus(AFTER_PRAYER) else null
    }

    private fun set(context: Context, intent: Intent, time: Instant?) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val operation = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        if (time == null) manager.cancel(operation) else manager.setWakeup(time, operation)
    }
}

class WirdReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as AdhanApp
        val store = app.wird
        when (intent.action) {
            ACTION_DONE -> store.update { it.finish() }
            ACTION_DONE_AFTER_PRAYER -> store.update { it.finishAfter(app.lastPrayer().time) }
            ACTION_AFTER_PRAYER -> {
                val prayer = app.lastPrayer()
                val remaining = store.wird.value.remainingAfter(prayer.time)
                if (remaining.isNotEmpty()) Notifications.remindPrayerWird(context, prayer, remaining)
            }
            else -> {
                store.update()
                if (!store.wird.value.isDayDone) Notifications.remindWird(context, store.wird.value)
            }
        }
        WirdReminder.refresh(context)
    }

    private fun AdhanApp.lastPrayer(): PrayerEvent =
        checkNotNull(settings.settings.value.schedule().last(Instant.now()))

    companion object {
        private const val ACTION_DONE = "com.adhanislamic.app.WIRD_DONE"
        private const val ACTION_AFTER_PRAYER = "com.adhanislamic.app.WIRD_AFTER_PRAYER"
        private const val ACTION_DONE_AFTER_PRAYER = "com.adhanislamic.app.WIRD_AFTER_PRAYER_DONE"

        fun doneIntent(context: Context): Intent = intent(context, ACTION_DONE)

        fun afterPrayerIntent(context: Context): Intent = intent(context, ACTION_AFTER_PRAYER)

        fun doneAfterPrayerIntent(context: Context): Intent = intent(context, ACTION_DONE_AFTER_PRAYER)

        private fun intent(context: Context, action: String) =
            Intent(context, WirdReceiver::class.java).setAction(action)
    }
}
