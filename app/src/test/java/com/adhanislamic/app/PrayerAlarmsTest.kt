package com.adhanislamic.app

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.media.AudioManager
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import com.adhanislamic.app.alarm.AdhanService
import com.adhanislamic.app.alarm.PrayerAlarms
import com.adhanislamic.app.alarm.PrayerReceiver
import com.adhanislamic.app.alarm.RescheduleReceiver
import com.adhanislamic.app.data.AlertMode
import com.adhanislamic.app.data.SettingsStore
import com.adhanislamic.core.Prayer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 36])
class PrayerAlarmsTest {
    private val app = ApplicationProvider.getApplicationContext<AdhanApp>()
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val zone = ZoneId.of("Africa/Algiers")
    private val deviceZone = TimeZone.getDefault()

    @Before
    fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        app.settings.update { it.copy(onboarded = true) }
    }

    @After
    fun tearDown() = TimeZone.setDefault(deviceZone)

    private fun timeOf(prayer: Prayer, date: String): Instant =
        app.settings.settings.value.schedule(zone).on(LocalDate.parse(date))[prayer]

    private fun alarmTimes() = alarms.scheduledAlarms.map { Instant.ofEpochMilli(it.triggerAtMs) }

    private fun ring(prayer: Prayer, time: Instant = Instant.now()) =
        PrayerReceiver().onReceive(app, PrayerReceiver.intent(app, prayer, time))

    @Test
    fun `une seule alarme exacte pour la prochaine priere`() {
        PrayerAlarms(app).scheduleNext(Instant.parse("2027-02-08T10:00:00Z"))
        PrayerAlarms(app).scheduleNext(Instant.parse("2027-02-08T16:00:00Z"))

        assertEquals(listOf(timeOf(Prayer.MAGHRIB, "2027-02-08")), alarmTimes())
        val alarm = alarms.scheduledAlarms.single()
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.type)
        assertTrue(alarm.isAllowWhileIdle)
        assertEquals(0L, alarm.windowLengthMs)
    }

    @Test
    @Config(sdk = [36])
    fun `sans autorisation exacte l'alarme est posee quand meme`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        PrayerAlarms(app).scheduleNext(Instant.parse("2027-02-08T16:00:00Z"))
        assertEquals(listOf(timeOf(Prayer.MAGHRIB, "2027-02-08")), alarmTimes())
    }

    @Test
    fun `une priere sans alerte est sautee`() {
        app.settings.update { it.copy(modes = mapOf(Prayer.MAGHRIB to AlertMode.SILENT)) }
        PrayerAlarms(app).scheduleNext(Instant.parse("2027-02-08T16:00:00Z"))
        assertEquals(listOf(timeOf(Prayer.ISHA, "2027-02-08")), alarmTimes())
    }

    @Test
    fun `plus aucune alarme quand tout est desactive`() {
        PrayerAlarms(app).scheduleNext()
        app.settings.update { s -> s.copy(modes = Prayer.withAdhan.associateWith { AlertMode.SILENT }) }
        PrayerAlarms(app).scheduleNext()
        assertTrue(alarmTimes().isEmpty())
    }

    @Test
    fun `l'alarme est reposee apres un redemarrage`() {
        RescheduleReceiver().onReceive(app, Intent(Intent.ACTION_LOCKED_BOOT_COMPLETED))
        assertEquals(1, alarmTimes().size)
        assertTrue(alarmTimes().single() > Instant.now())
    }

    @Test
    fun `les recepteurs de redemarrage sont declares`() {
        for (action in listOf(
            Intent.ACTION_LOCKED_BOOT_COMPLETED, Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
        )) {
            val found = app.packageManager.queryBroadcastReceivers(Intent(action).setPackage(app.packageName), 0)
            assertEquals(action, 1, found.size)
        }
    }

    @Test
    fun `l'heure venue lance l'adhan et prepare la priere suivante`() {
        ring(Prayer.ASR)
        val service = shadowOf(app).nextStartedService
        assertEquals(AdhanService::class.java.name, service.component?.className)
        assertEquals(1, alarmTimes().size)
    }

    @Test
    fun `le mode notification n'emet pas l'adhan`() {
        app.settings.update { it.copy(modes = mapOf(Prayer.ASR to AlertMode.NOTIFICATION)) }
        ring(Prayer.ASR)
        assertNull(shadowOf(app).nextStartedService)
        assertEquals(1, notifications.allNotifications.size)
    }

    @Test
    fun `le telephone en silencieux recoit une notification sauf choix contraire`() {
        app.getSystemService(AudioManager::class.java).ringerMode = AudioManager.RINGER_MODE_VIBRATE
        ring(Prayer.ASR)
        assertNull(shadowOf(app).nextStartedService)
        assertEquals(1, notifications.allNotifications.size)

        app.settings.update { it.copy(playInSilentMode = true) }
        ring(Prayer.ASR)
        assertEquals(AdhanService::class.java.name, shadowOf(app).nextStartedService.component?.className)
    }

    @Test
    fun `une alarme livree trop tard n'annonce rien`() {
        ring(Prayer.ASR, Instant.now().minusSeconds(3600))
        assertNull(shadowOf(app).nextStartedService)
        assertTrue(notifications.allNotifications.isEmpty())
        assertEquals(1, alarmTimes().size)
    }

    @Test
    fun `le service s'arrete et laisse l'annonce de la priere`() {
        val play = Intent(app, AdhanService::class.java).putExtra("prayer", Prayer.ASR.name)
        app.settings.update { it.copy(soundUri = "content://test/adhan") }
        val controller = Robolectric.buildService(AdhanService::class.java, play).create()
        val service = controller.get()
        assertNull(shadowOf(service).lastForegroundNotification)
        ShadowMediaPlayer.addMediaInfo(
            DataSource.toDataSource(app, "content://test/adhan".toUri()),
            ShadowMediaPlayer.MediaInfo(120_000, 10),
        )
        controller.startCommand(0, 1)
        assertTrue(AdhanService.isPlaying.value)
        assertEquals(1, shadowOf(service).lastForegroundNotification.actions.size)

        service.onStartCommand(AdhanService.stopIntent(app), 0, 2)
        assertTrue(!AdhanService.isPlaying.value)
        assertTrue(shadowOf(service).isStoppedBySelf)
        assertEquals(null, notifications.allNotifications.single().actions)
    }

    @Test
    fun `les reglages survivent a la fermeture`() {
        app.settings.update {
            it.copy(
                wilayaCode = 31, adjustments = mapOf(Prayer.FAJR to -2), hijriOffset = 1,
                modes = mapOf(Prayer.ISHA to AlertMode.NOTIFICATION), playInSilentMode = true,
            )
        }
        val reloaded = SettingsStore(app).settings.value
        assertEquals(31, reloaded.wilayaCode)
        assertEquals(mapOf(Prayer.FAJR to -2), reloaded.adjustments)
        assertEquals(1, reloaded.hijriOffset)
        assertEquals(AlertMode.NOTIFICATION, reloaded.mode(Prayer.ISHA))
        assertEquals(AlertMode.ADHAN, reloaded.mode(Prayer.FAJR))
        assertTrue(reloaded.playInSilentMode)
    }
}
