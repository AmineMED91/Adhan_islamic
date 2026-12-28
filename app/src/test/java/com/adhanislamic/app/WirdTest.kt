package com.adhanislamic.app

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.adhanislamic.app.alarm.Notifications
import com.adhanislamic.app.alarm.RescheduleReceiver
import com.adhanislamic.app.alarm.WirdReceiver
import com.adhanislamic.app.alarm.WirdReminder
import com.adhanislamic.app.data.Language
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.quran.QuranReader
import com.adhanislamic.app.ui.AdhanRoot
import com.adhanislamic.app.ui.AdhanTheme
import com.adhanislamic.app.wird.DUAS
import com.adhanislamic.app.wird.Wird
import com.adhanislamic.app.wird.WirdPart
import com.adhanislamic.app.wird.WirdStore
import com.adhanislamic.app.wird.ayahs
import com.adhanislamic.app.wird.loadHadiths
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "fr-w411dp-h891dp")
class WirdTest {
    @get:Rule
    val compose = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<AdhanApp>()
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val monday = LocalDate.parse("2027-02-08")
    private val wird = Wird(active = true, pages = 5, startPage = 3, reminder = LocalTime.of(20, 0), date = monday)
    private val evening = ZonedDateTime.parse("2027-02-08T21:00:00+01:00[Africa/Algiers]")

    @Before
    fun setUp() = ShadowAlarmManager.setCanScheduleExactAlarms(true)

    private fun reminder(): Notification? = notifications.getNotification(Notifications.WIRD_ID)

    private fun remind() = WirdReceiver().onReceive(app, Intent(app, WirdReceiver::class.java))

    @Test
    fun `la portion avance le lendemain seulement si elle a ete lue`() {
        assertEquals(3..7, wird.portion)
        assertEquals(3..7, wird.on(monday.plusDays(1)).portion)

        val read = wird.mark(WirdPart.QURAN, finished = true)
        assertEquals(3..7, read.on(monday).portion)
        val tomorrow = read.on(monday.plusDays(1))
        assertEquals(8..12, tomorrow.portion)
        assertTrue(tomorrow.done.isEmpty())
        assertEquals(wird, read.mark(WirdPart.QURAN, finished = false))
    }

    @Test
    fun `apres la derniere page la lecture reprend au debut`() {
        val last = wird.copy(startPage = 602)
        assertEquals(602..604, last.portion)
        assertEquals(1..5, last.finish().on(monday.plusDays(1)).portion)
    }

    @Test
    fun `changer le nombre de pages ne saute rien`() {
        val changed = wird.mark(WirdPart.QURAN, finished = true).copy(pages = 20)
        assertEquals(3..7, changed.portion)
        assertEquals(8..27, changed.on(monday.plusDays(1)).portion)
    }

    @Test
    fun `le rappel est a l'heure choisie sauf si tout est termine`() {
        val morning = evening.withHour(9)
        assertEquals(evening.withHour(20), wird.nextReminder(morning))
        assertEquals(evening.withHour(20).plusDays(1), wird.nextReminder(evening))
        assertEquals(evening.withHour(20).plusDays(1), wird.finish().nextReminder(morning))
        assertNull(wird.copy(active = false).nextReminder(morning))
    }

    @Test
    fun `le wird survit a la fermeture de l'application`() {
        val saved = wird.copy(parts = setOf(WirdPart.QURAN)).finish()
        WirdStore(app).update(monday) { saved }
        assertEquals(saved, WirdStore(app).wird.value)
    }

    @Test
    fun `une alarme exacte est posee et reposee au redemarrage`() {
        app.wird.update { wird.copy(date = LocalDate.now()) }
        WirdReminder.refresh(app, evening)
        val expected = Instant.parse("2027-02-09T19:00:00Z")
        assertEquals(listOf(expected), alarms.scheduledAlarms.map { Instant.ofEpochMilli(it.triggerAtMs) })
        assertTrue(alarms.scheduledAlarms.single().isAllowWhileIdle)

        alarms.scheduledAlarms.clear()
        RescheduleReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals(1, alarms.scheduledAlarms.size)

        app.wird.update { it.copy(active = false) }
        WirdReminder.refresh(app, evening)
        assertTrue(alarms.scheduledAlarms.isEmpty())
    }

    @Test
    fun `la notification dit ce qu'il reste et son bouton termine le wird`() {
        app.settings.update { it.copy(language = Language.FRENCH) }
        app.wird.update { it.copy(active = true, pages = 5, startPage = 3).mark(WirdPart.DUA, finished = true) }
        remind()
        val shown = checkNotNull(reminder())
        assertEquals("Pensez à terminer votre wird", shown.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Coran, pages 3 à 7 · Hadith du jour", shown.extras.getString(Notification.EXTRA_TEXT))
        assertEquals("Terminé", shown.actions.single().title)

        WirdReceiver().onReceive(app, WirdReceiver.doneIntent(app))
        assertTrue(app.wird.wird.value.remaining.isEmpty())
        assertNull(reminder())
        remind()
        assertNull(reminder())
    }

    @Test
    fun `les douas et les hadiths sont complets`() {
        val quran = QuranReader.load(app)
        DUAS.forEach { dua ->
            val ayahs = quran.ayahs(dua)
            assertEquals(dua.ayahs.toList(), ayahs.map { it.number })
        }
        val hadiths = loadHadiths(app)
        assertEquals(27, hadiths.size)
        assertTrue(hadiths.all { it.sources.isNotEmpty() && it.text.length > 100 })
    }

    @Test
    fun `on definit son wird puis on le termine`() {
        compose.setContent {
            AdhanTheme { AdhanRoot(MutableStateFlow(Settings(onboarded = true))) {} }
        }
        compose.onNodeWithText("Coran").performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithText("Mon wird quotidien").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Mon wird quotidien").performClick()
        compose.onNodeWithText("5").performScrollTo().performClick()
        compose.onNodeWithText("Coran entier en 121 jours", substring = true).assertExists()
        compose.onNodeWithText("Enregistrer").performScrollTo().performClick()

        compose.onNodeWithText("Coran, pages 1 à 5", substring = true).assertIsDisplayed()
        assertEquals(1, alarms.scheduledAlarms.size)
        compose.onNodeWithText("Lire").performClick()
        compose.onNodeWithText("Page 1 · Juz 1").assertIsDisplayed()
        compose.onNodeWithText("J'ai terminé ma portion").assertDoesNotExist()
        assertEquals(WirdPart.entries.toSet(), app.wird.wird.value.remaining)
    }

    @Test
    fun `le rappel ouvre le wird et la derniere page le termine`() {
        app.wird.update { it.copy(active = true, pages = 1, parts = setOf(WirdPart.QURAN)) }
        compose.setContent {
            AdhanTheme { AdhanRoot(MutableStateFlow(Settings(onboarded = true)), wirdRequested = true) {} }
        }
        compose.waitUntil(20_000) { compose.onAllNodesWithText("Lire").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Lire").performClick()
        compose.onNodeWithText("J'ai terminé ma portion").performClick()
        compose.onNodeWithText("Votre wird du jour est terminé.").assertIsDisplayed()
    }
}
