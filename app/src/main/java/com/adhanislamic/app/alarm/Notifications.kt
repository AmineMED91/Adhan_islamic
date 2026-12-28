package com.adhanislamic.app.alarm

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.adhanislamic.app.AdhanApp
import com.adhanislamic.app.MainActivity
import com.adhanislamic.app.R
import com.adhanislamic.app.label
import com.adhanislamic.app.localized
import com.adhanislamic.app.remainingText
import com.adhanislamic.app.wird.Wird
import com.adhanislamic.core.Prayer
import java.time.Duration
import java.time.ZonedDateTime

object Notifications {
    const val PRAYER_ID = 1
    const val WIRD_ID = 2
    private const val CHANNEL_ADHAN = "adhan"
    private const val CHANNEL_PRAYER = "prayer"
    private const val CHANNEL_WIRD = "wird"

    /** L'annonce disparaît seule : elle n'a plus d'intérêt après la prière. */
    private val TIMEOUT: Duration = Duration.ofMinutes(45)

    /** Rappelé à chaque changement de langue, pour renommer les canaux. */
    fun createChannels(context: Context) {
        val text = context.inAppLanguage()
        val manager = context.getSystemService(NotificationManager::class.java)
        val adhan = NotificationChannel(
            CHANNEL_ADHAN, text.getString(R.string.channel_adhan), NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            // Le son vient du service, qui sait s'arrêter.
            setSound(null, null)
        }
        val prayer = NotificationChannel(
            CHANNEL_PRAYER, text.getString(R.string.channel_prayer), NotificationManager.IMPORTANCE_HIGH,
        )
        val wird = NotificationChannel(
            CHANNEL_WIRD, text.getString(R.string.channel_wird), NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannels(listOf(adhan, prayer, wird))
    }

    @SuppressLint("MissingPermission") // Sans autorisation, Android ignore l'appel.
    fun announce(context: Context, prayer: Prayer?) {
        NotificationManagerCompat.from(context)
            .notify(PRAYER_ID, base(context, CHANNEL_PRAYER, prayer).setAutoCancel(true).build())
    }

    fun playing(context: Context, prayer: Prayer?): Notification {
        val stop = PendingIntent.getService(
            context, 0, AdhanService.stopIntent(context), PendingIntent.FLAG_IMMUTABLE,
        )
        return base(context, CHANNEL_ADHAN, prayer)
            .setOngoing(true)
            .setDeleteIntent(stop)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(R.drawable.ic_stop, context.inAppLanguage().getString(R.string.stop_adhan), stop)
            .build()
    }

    /** Version sans bouton, laissée à l'écran quand l'adhan est terminé. */
    fun finished(context: Context, prayer: Prayer?): Notification =
        base(context, CHANNEL_ADHAN, prayer).setAutoCancel(true).setOnlyAlertOnce(true).build()

    @SuppressLint("MissingPermission") // Sans autorisation, Android ignore l'appel.
    fun remindWird(context: Context, wird: Wird) {
        val text = context.inAppLanguage()
        val remaining = remainingText(text.resources, wird)
        val open = PendingIntent.getActivity(
            context, 0, MainActivity.wirdIntent(context), PendingIntent.FLAG_IMMUTABLE,
        )
        val done = PendingIntent.getBroadcast(
            context, 0, WirdReceiver.doneIntent(context), PendingIntent.FLAG_IMMUTABLE,
        )
        // Demain, la portion ne sera plus la même : le rappel du jour s'efface à minuit.
        val now = ZonedDateTime.now()
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        val notification = NotificationCompat.Builder(context, CHANNEL_WIRD)
            .setSmallIcon(R.drawable.ic_quran)
            .setContentTitle(text.getString(R.string.wird_notification))
            .setContentText(remaining)
            .setStyle(NotificationCompat.BigTextStyle().bigText(remaining))
            .setContentIntent(open)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setTimeoutAfter(Duration.between(now, midnight).toMillis())
            .addAction(0, text.getString(R.string.wird_done), done)
            .build()
        NotificationManagerCompat.from(context).notify(WIRD_ID, notification)
    }

    fun cancelWird(context: Context) = NotificationManagerCompat.from(context).cancel(WIRD_ID)

    private fun base(context: Context, channel: String, prayer: Prayer?): NotificationCompat.Builder {
        val text = context.inAppLanguage()
        val title = if (prayer == null) {
            text.getString(R.string.notification_test)
        } else {
            text.getString(R.string.notification_title, text.getString(prayer.label))
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_moon)
            .setContentTitle(title)
            .setContentIntent(open)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setTimeoutAfter(TIMEOUT.toMillis())
    }

    private fun Context.inAppLanguage(): Context =
        localized((applicationContext as AdhanApp).settings.settings.value.language)
}
