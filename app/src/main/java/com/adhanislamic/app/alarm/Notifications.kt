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
import com.adhanislamic.app.personalText
import com.adhanislamic.app.remainingText
import com.adhanislamic.app.wird.PersonalWird
import com.adhanislamic.app.wird.Wird
import com.adhanislamic.core.Prayer
import com.adhanislamic.core.PrayerEvent
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

object Notifications {
    const val PRAYER_ID = 1
    const val WIRD_ID = 2
    const val PRAYER_WIRD_ID = 3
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

    fun remindWird(context: Context, wird: Wird) {
        val text = context.inAppLanguage()
        // Demain, la portion ne sera plus la même : le rappel du jour s'efface à minuit.
        val now = ZonedDateTime.now()
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        remind(
            context, WIRD_ID, text.getString(R.string.wird_notification), remainingText(text.resources, wird),
            WirdReceiver.doneIntent(context), Duration.between(now, midnight),
        )
    }

    fun remindPrayerWird(context: Context, prayer: PrayerEvent, remaining: List<PersonalWird>) {
        val text = context.inAppLanguage()
        val settings = (context.applicationContext as AdhanApp).settings.settings.value
        val next = checkNotNull(settings.schedule().next(prayer.time)).time
        remind(
            context, PRAYER_WIRD_ID, text.getString(R.string.personal_notification, text.getString(prayer.prayer.label)),
            personalText(remaining, PersonalWird.period(prayer.time)),
            WirdReceiver.doneAfterPrayerIntent(context), Duration.between(Instant.now(), next),
        )
    }

    @SuppressLint("MissingPermission") // Sans autorisation, Android ignore l'appel.
    private fun remind(
        context: Context, id: Int, title: String, remaining: String, doneIntent: Intent, timeout: Duration,
    ) {
        val open = PendingIntent.getActivity(
            context, 0, MainActivity.wirdIntent(context), PendingIntent.FLAG_IMMUTABLE,
        )
        val done = PendingIntent.getBroadcast(context, 0, doneIntent, PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL_WIRD)
            .setSmallIcon(R.drawable.ic_quran)
            .setContentTitle(title)
            .setContentText(remaining)
            .setStyle(NotificationCompat.BigTextStyle().bigText(remaining))
            .setContentIntent(open)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setTimeoutAfter(timeout.toMillis())
            .addAction(0, context.inAppLanguage().getString(R.string.wird_done), done)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    fun cancelWird(context: Context) = NotificationManagerCompat.from(context).cancel(WIRD_ID)

    fun cancelPrayerWird(context: Context) = NotificationManagerCompat.from(context).cancel(PRAYER_WIRD_ID)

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
