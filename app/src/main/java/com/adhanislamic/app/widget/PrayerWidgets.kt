package com.adhanislamic.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.os.UserManager
import android.view.View
import android.widget.RemoteViews
import com.adhanislamic.app.AdhanApp
import com.adhanislamic.app.MainActivity
import com.adhanislamic.app.R
import com.adhanislamic.app.alarm.PrayerAlarms
import com.adhanislamic.app.clock
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.hijriText
import com.adhanislamic.app.label
import com.adhanislamic.app.localized
import com.adhanislamic.app.placeName
import com.adhanislamic.app.ui.SkyPeriod
import com.adhanislamic.core.Prayer
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class NextPrayerWidget : PrayerWidget()

class DayTimesWidget : PrayerWidget()

abstract class PrayerWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        PrayerWidgets.refresh(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        PrayerWidgets.refresh(context)

    override fun onDisabled(context: Context) = PrayerWidgets.refresh(context)
}

class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = PrayerWidgets.refresh(context)
}

object PrayerWidgets {
    /** Hauteur, en dp, à partir de laquelle toutes les lignes tiennent. */
    private const val FULL_HEIGHT = 125

    /** Redessine tous les widgets posés, puis prévoit le prochain changement à afficher. */
    fun refresh(context: Context, now: Instant = Instant.now()) {
        // Avant le premier déverrouillage, Android refuse tout accès aux widgets.
        if (!context.getSystemService(UserManager::class.java).isUserUnlocked) return
        val manager = AppWidgetManager.getInstance(context) ?: return
        val settings = (context.applicationContext as AdhanApp).settings.settings.value
        val zone = ZoneId.systemDefault()

        val nextIds = manager.getAppWidgetIds(ComponentName(context, NextPrayerWidget::class.java))
        val dayIds = manager.getAppWidgetIds(ComponentName(context, DayTimesWidget::class.java))
        nextIds.forEach {
            manager.updateAppWidget(it, nextPrayer(context, settings, now, zone, manager.isShort(context, it)))
        }
        dayIds.forEach {
            manager.updateAppWidget(it, dayTimes(context, settings, now, zone, manager.isShort(context, it)))
        }
        scheduleRefresh(context, settings, now, zone, needed = nextIds.isNotEmpty() || dayIds.isNotEmpty())
    }

    /** Trop bas pour tout montrer : le lieu et la date laissent leur place aux horaires. */
    private fun AppWidgetManager.isShort(context: Context, id: Int): Boolean {
        val height = getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        return height in 1 until (FULL_HEIGHT * context.resources.configuration.fontScale).toInt()
    }

    fun nextPrayer(
        context: Context, settings: Settings, now: Instant, zone: ZoneId, short: Boolean = false,
    ): RemoteViews =
        base(context, settings, now, zone, R.layout.widget_next_prayer).apply {
            val next = checkNotNull(settings.schedule(zone).next(now))
            setTextViewText(R.id.widget_time, next.time.clock(zone))
            setViewVisibility(R.id.widget_place, if (short) View.GONE else View.VISIBLE)
        }

    fun dayTimes(
        context: Context, settings: Settings, now: Instant, zone: ZoneId, short: Boolean = false,
    ): RemoteViews =
        base(context, settings, now, zone, R.layout.widget_day_times).apply {
            val localized = context.localized(settings.language)
            val today = now.atZone(zone).toLocalDate()
            val schedule = settings.schedule(zone)
            val times = schedule.on(today)
            val next = checkNotNull(schedule.next(now))
            setTextViewText(R.id.widget_date, hijriText(localized.resources, today, settings.hijriOffset))
            setViewVisibility(R.id.widget_header, if (short) View.GONE else View.VISIBLE)
            removeAllViews(R.id.widget_times)
            Prayer.withAdhan.forEach { prayer ->
                val highlighted = prayer == next.prayer && times[prayer] == next.time
                val cell = RemoteViews(context.packageName, R.layout.widget_time_cell)
                cell.setTextViewText(R.id.cell_name, localized.getString(prayer.label))
                cell.setTextViewText(R.id.cell_time, times[prayer].clock(zone))
                cell.setInt(
                    R.id.cell, "setBackgroundResource", if (highlighted) R.drawable.widget_highlight else 0,
                )
                addView(R.id.widget_times, cell)
            }
        }

    /** Ciel, lieu, prochaine prière et compte à rebours : la partie commune aux deux widgets. */
    private fun base(context: Context, settings: Settings, now: Instant, zone: ZoneId, layout: Int): RemoteViews {
        val localized = context.localized(settings.language)
        val schedule = settings.schedule(zone)
        val next = checkNotNull(schedule.next(now))
        val sky = SkyPeriod.at(now, schedule.on(now.atZone(zone).toLocalDate()))
        // Le chronomètre avance seul : le widget n'a pas à se redessiner chaque seconde.
        val end = SystemClock.elapsedRealtime() + Duration.between(now, next.time).toMillis()
        return RemoteViews(context.packageName, layout).apply {
            // L'écran d'accueil suit la langue du téléphone, pas celle de l'application.
            setInt(R.id.widget, "setLayoutDirection", localized.resources.configuration.layoutDirection)
            setInt(R.id.widget, "setBackgroundResource", sky.background)
            setTextViewText(R.id.widget_place, settings.placeName(localized.resources))
            setTextViewText(R.id.widget_prayer, localized.getString(next.prayer.label))
            setChronometer(R.id.widget_countdown, end, null, true)
            setChronometerCountDown(R.id.widget_countdown, true)
            setOnClickPendingIntent(R.id.widget, openApp(context))
        }
    }

    private fun openApp(context: Context) = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
    )

    /** Prochaine prière, lever du soleil ou minuit : après, l'affichage serait faux. */
    private fun scheduleRefresh(context: Context, settings: Settings, now: Instant, zone: ZoneId, needed: Boolean) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val operation = PendingIntent.getBroadcast(
            context, 0, Intent(context, WidgetRefreshReceiver::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        if (!needed) {
            alarms.cancel(operation)
            return
        }
        val midnight = now.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant()
        val event = checkNotNull(settings.schedule(zone).next(now, Prayer.entries)).time
        val time = minOf(midnight, event).toEpochMilli()
        // RTC ne réveille pas le téléphone : écran éteint, personne ne regarde le widget.
        if (PrayerAlarms(context).canBeExact) {
            alarms.setExact(AlarmManager.RTC, time, operation)
        } else {
            alarms.set(AlarmManager.RTC, time, operation)
        }
    }
}
