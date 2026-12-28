package com.adhanislamic.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.adhanislamic.app.AdhanApp
import java.time.ZonedDateTime

/** Rappel quotidien du wird, à l'heure choisie, tant qu'il reste quelque chose à terminer. */
object WirdReminder {
    /** À appeler après chaque changement du wird : pose le prochain rappel et retire celui devenu inutile. */
    fun refresh(context: Context, now: ZonedDateTime = ZonedDateTime.now()) {
        val wird = (context.applicationContext as AdhanApp).wird.wird.value
        if (wird.on(now.toLocalDate()).remaining.isEmpty()) Notifications.cancelWird(context)

        val manager = context.getSystemService(AlarmManager::class.java)
        val operation = PendingIntent.getBroadcast(
            context, 0, Intent(context, WirdReceiver::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        when (val time = wird.nextReminder(now)) {
            null -> manager.cancel(operation)
            else -> manager.setWakeup(time.toInstant(), operation)
        }
    }
}

class WirdReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val store = (context.applicationContext as AdhanApp).wird
        if (intent.action == ACTION_DONE) {
            store.update { it.finish() }
        } else {
            store.update()
            if (store.wird.value.remaining.isNotEmpty()) Notifications.remindWird(context, store.wird.value)
        }
        WirdReminder.refresh(context)
    }

    companion object {
        private const val ACTION_DONE = "com.adhanislamic.app.WIRD_DONE"

        fun doneIntent(context: Context): Intent = Intent(context, WirdReceiver::class.java).setAction(ACTION_DONE)
    }
}
