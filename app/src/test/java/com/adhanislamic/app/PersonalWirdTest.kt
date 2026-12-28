package com.adhanislamic.app

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.adhanislamic.app.alarm.Notifications
import com.adhanislamic.app.alarm.WirdReceiver
import com.adhanislamic.app.alarm.WirdReminder
import com.adhanislamic.app.data.Language
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.ui.AdhanRoot
import com.adhanislamic.app.ui.AdhanTheme
import com.adhanislamic.app.wird.PersonalWird
import com.adhanislamic.app.wird.Wird
import com.adhanislamic.app.wird.WirdStore
import com.adhanislamic.app.wird.recite
import com.adhanislamic.app.wird.remove
import com.adhanislamic.app.wird.save
import com.adhanislamic.core.Prayer
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class PersonalWirdTest {
    @get:Rule
    val compose = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<AdhanApp>()
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val monday = LocalDate.parse("2027-02-08")
    private val salat = "الصلاة على النبي"
    private val daily = PersonalWird(1, salat, 100, afterPrayer = false)
    private val afterPrayer = PersonalWird(2, "سبحان الله", 33, afterPrayer = true)
    private val maghrib = Instant.parse("2027-02-08T17:24:00Z")
    private val isha = Instant.parse("2027-02-08T18:44:00Z")

    @Before
    fun setUp() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        app.settings.update { it.copy(onboarded = true, language = Language.FRENCH) }
    }

    @Test
    fun `un wird personnel suffit a activer le rappel du jour`() {
        val wird = Wird(date = monday).save(daily)
        assertTrue(wird.active && wird.parts.isEmpty() && wird.hasDaily)
        assertFalse(wird.isDayDone)

        val recited = wird.recite(1, wird.dayPeriod, 100)
        assertTrue(recited.isDayDone)
        assertFalse(recited.on(monday.plusDays(1)).isDayDone)
        assertEquals(recited, wird.finish())
    }

    @Test
    fun `le compteur d'apres la priere repart a chaque priere`() {
        val wird = Wird(date = monday).save(afterPrayer)
        assertFalse(wird.hasDaily)
        val done = wird.finishAfter(maghrib)
        assertTrue(done.remainingAfter(maghrib).isEmpty())
        assertEquals(1, done.remainingAfter(isha).size)
    }

    @Test
    fun `modifier garde le compteur et supprimer le dernier arrete les rappels`() {
        val wird = Wird(date = monday).save(daily).let { it.recite(1, it.dayPeriod, 40) }
        val edited = wird.save(daily.copy(count = 50))
        assertEquals(40, edited.personal.single().recitedIn(wird.dayPeriod))
        assertEquals(0, wird.save(daily.copy(afterPrayer = true)).personal.single().recited)
        assertFalse(wird.remove(1).active)
    }

    @Test
    fun `les wirds personnels survivent a la fermeture de l'application`() {
        val saved = Wird(date = monday, prayerReminder = false).save(daily).save(afterPrayer).finish()
        WirdStore(app).update(monday) { saved }
        assertEquals(saved, WirdStore(app).wird.value)
    }

    @Test
    fun `le rappel vient 30 minutes apres chaque priere`() {
        fun refreshAt(time: String): List<Instant> {
            WirdReminder.refresh(app, ZonedDateTime.parse("2027-02-08T$time+01:00[Africa/Algiers]"))
            return alarms.scheduledAlarms
                .filter { shadowOf(it.operation).savedIntent.action != null }
                .map { Instant.ofEpochMilli(it.triggerAtMs) }
        }
        app.wird.update { it.save(afterPrayer) }
        assertEquals(listOf(maghrib.plusSeconds(1800)), refreshAt("18:30:00"))
        assertEquals(listOf(isha.plusSeconds(1800)), refreshAt("18:54:00"))

        app.wird.update { it.copy(prayerReminder = false) }
        assertTrue(refreshAt("18:30:00").isEmpty())
    }

    @Test
    fun `la notification d'apres la priere disparait une fois le wird termine`() {
        app.wird.update { it.save(afterPrayer) }
        fun remind() = WirdReceiver().onReceive(app, WirdReceiver.afterPrayerIntent(app))
        fun shown() = notifications.getNotification(Notifications.PRAYER_WIRD_ID)
        remind()
        val prayer = app.settings.settings.value.schedule().last(Instant.now(), Prayer.withAdhan)!!.prayer
        assertEquals(
            "Votre wird après la prière : ${app.localized(Language.FRENCH).getString(prayer.label)}",
            shown().extras.getString(Notification.EXTRA_TITLE),
        )
        assertTrue(shown().extras.getString(Notification.EXTRA_TEXT)!!.contains("0/33"))

        WirdReceiver().onReceive(app, WirdReceiver.doneAfterPrayerIntent(app))
        assertNull(shown())
        remind()
        assertNull(shown())
    }

    @Test
    fun `le rappel du jour cite le wird personnel`() {
        app.wird.update { it.save(daily).let { wird -> wird.recite(1, wird.dayPeriod, 40) } }
        WirdReceiver().onReceive(app, Intent(app, WirdReceiver::class.java))
        val text = notifications.getNotification(Notifications.WIRD_ID).extras.getString(Notification.EXTRA_TEXT)!!
        assertTrue(text, salat in text && "40/100" in text)
    }

    @Test
    fun `on ecrit son wird puis on le recite`() {
        compose.setContent {
            AdhanTheme { AdhanRoot(MutableStateFlow(Settings(onboarded = true)), wirdRequested = true) {} }
        }
        compose.waitUntil(20_000) { compose.onAllNodesWithText("Ajouter un wird").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Ajouter un wird").performClick()
        compose.onNode(hasSetTextAction() and hasText("Ce que vous récitez")).performTextInput(salat)
        compose.onNodeWithText("33").performScrollTo().performClick()
        compose.onNodeWithText("Enregistrer").performScrollTo().performClick()

        compose.onNodeWithText(salat).assertIsDisplayed().performClick()
        compose.onNodeWithText("1 / 33").assertIsDisplayed()
        assertEquals(1, app.wird.wird.value.personal.single().recited)

        compose.onNodeWithText("Modifier").performClick()
        compose.onNodeWithText("Supprimer ce wird").performScrollTo().performClick()
        assertFalse(app.wird.wird.value.active)
    }
}
