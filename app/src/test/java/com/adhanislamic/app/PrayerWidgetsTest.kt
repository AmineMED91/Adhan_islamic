package com.adhanislamic.app

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.adhanislamic.app.data.Language
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.widget.DayTimesWidget
import com.adhanislamic.app.widget.NextPrayerWidget
import com.adhanislamic.app.widget.PrayerWidgets
import com.adhanislamic.core.Prayer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 36])
class PrayerWidgetsTest {
    private val app = ApplicationProvider.getApplicationContext<AdhanApp>()
    private val widgets = shadowOf(AppWidgetManager.getInstance(app))
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val zone = ZoneId.of("Africa/Algiers")
    private val deviceZone = TimeZone.getDefault()
    private val settings = Settings(onboarded = true)
    private val afternoon = Instant.parse("2027-02-08T17:00:00Z")

    @Before
    fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @After
    fun tearDown() = TimeZone.setDefault(deviceZone)

    private fun RemoteViews.show(): View = apply(app, FrameLayout(app))

    private fun View.text(id: Int) = findViewById<TextView>(id).text.toString()

    private fun alarmTimes() = alarms.scheduledAlarms.map { Instant.ofEpochMilli(it.triggerAtMs) }

    @Test
    fun `le petit widget annonce la prochaine priere`() {
        val view = PrayerWidgets.nextPrayer(app, settings, afternoon, zone).show()
        assertEquals("Maghrib", view.text(R.id.widget_prayer))
        assertEquals("18:24", view.text(R.id.widget_time))
        assertEquals("Alger", view.text(R.id.widget_place))
        val countdown = view.findViewById<Chronometer>(R.id.widget_countdown)
        assertTrue(countdown.isCountDown)
        assertEquals("24:00", countdown.text.toString())
    }

    @Test
    fun `le grand widget montre les cinq prieres dans la langue de l'application`() {
        val arabic = settings.copy(language = Language.ARABIC)
        val view = PrayerWidgets.dayTimes(app, arabic, afternoon, zone).show()
        val cells = view.findViewById<ViewGroup>(R.id.widget_times)
        assertEquals(5, cells.childCount)
        assertEquals("الفجر", cells.getChildAt(0).text(R.id.cell_name))
        assertEquals("06:17", cells.getChildAt(0).text(R.id.cell_time))
        assertEquals("1 رمضان 1448 هـ", view.text(R.id.widget_date))
        assertEquals(View.LAYOUT_DIRECTION_RTL, view.layoutDirection)
        assertEquals(listOf(false, false, false, true, false), (0..4).map { cells.getChildAt(it).background != null })
    }

    @Test
    fun `apres Isha le widget annonce le Fajr du lendemain`() {
        val view = PrayerWidgets.dayTimes(app, settings, Instant.parse("2027-02-08T22:00:00Z"), zone).show()
        assertEquals("Fajr", view.text(R.id.widget_prayer))
        val cells = view.findViewById<ViewGroup>(R.id.widget_times)
        assertTrue((0..4).all { cells.getChildAt(it).background == null })
    }

    @Test
    fun `le widget se met a jour a la priere suivante et a minuit`() {
        widgets.createWidget(NextPrayerWidget::class.java, R.layout.widget_next_prayer)
        PrayerWidgets.refresh(app, afternoon)
        val maghrib = settings.schedule(zone).on(LocalDate.parse("2027-02-08"))[Prayer.MAGHRIB]
        assertEquals(listOf(maghrib), alarmTimes())
        assertEquals(AlarmManager.RTC, alarms.scheduledAlarms.single().type)

        PrayerWidgets.refresh(app, Instant.parse("2027-02-08T22:00:00Z"))
        assertEquals(listOf(Instant.parse("2027-02-08T23:00:00Z")), alarmTimes())
    }

    @Test
    fun `un widget trop bas garde les horaires et cache le lieu`() {
        val id = widgets.createWidget(DayTimesWidget::class.java, R.layout.widget_day_times)
        fun headerAt(height: Int): Int {
            val size = Bundle().apply { putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, height) }
            AppWidgetManager.getInstance(app).updateAppWidgetOptions(id, size)
            PrayerWidgets.refresh(app, afternoon)
            return widgets.getViewFor(id).findViewById<View>(R.id.widget_header).visibility
        }
        assertEquals(View.GONE, headerAt(100))
        assertEquals(View.VISIBLE, headerAt(140))
    }

    @Test
    fun `sans widget aucune alarme n'est posee`() {
        PrayerWidgets.refresh(app, afternoon)
        assertTrue(alarmTimes().isEmpty())
    }

    @Test
    fun `changer de wilaya change le widget`() {
        val id = widgets.createWidget(DayTimesWidget::class.java, R.layout.widget_day_times)
        app.settings.update { it.copy(onboarded = true, language = Language.FRENCH, wilayaCode = 31) }
        PrayerWidgets.refresh(app, afternoon)
        assertEquals("Oran", widgets.getViewFor(id).text(R.id.widget_place))
    }
}
