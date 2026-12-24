package com.adhanislamic.app

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import com.adhanislamic.app.adhkar.AdhkarCollection
import com.adhanislamic.app.adhkar.loadAdhkar
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.qibla.CompassReading
import com.adhanislamic.app.ui.AdhanTheme
import com.adhanislamic.app.ui.AdhkarScreen
import com.adhanislamic.app.ui.QiblaContent
import com.adhanislamic.app.ui.QiblaScreen
import com.adhanislamic.core.Prayer
import com.adhanislamic.core.Qibla
import java.time.Instant
import java.time.ZoneId
import java.util.TimeZone
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "fr-w411dp-h891dp")
class QiblaAndAdhkarTest {
    @get:Rule
    val compose = createComposeRule()

    private val settings = Settings(onboarded = true)
    private val bearing = Qibla.bearing(settings.place)
    private val adhkar by lazy { loadAdhkar(ApplicationProvider.getApplicationContext()) }

    @Before
    fun algiersTime() = TimeZone.setDefault(TimeZone.getTimeZone(ZoneId.of("Africa/Algiers")))

    private fun openQibla(heading: Double, reliable: Boolean = true) = compose.setContent {
        AdhanTheme { QiblaContent(settings, CompassReading(heading, reliable), hasCompass = true) }
    }

    @Test
    fun `la boussole dit de quel cote tourner`() {
        openQibla(bearing - 30)
        compose.onNodeWithText("Tournez vers la droite : 30°").assertIsDisplayed()
    }

    @Test
    fun `la boussole annonce l'alignement et le besoin de calibrage`() {
        openQibla(bearing + 2, reliable = false)
        compose.onNodeWithText("Vous êtes face à la qibla").assertIsDisplayed()
        compose.onNodeWithText("Boussole imprécise", substring = true).assertExists()
    }

    @Test
    fun `sans capteur l'angle reste affiche`() {
        compose.setContent { AdhanTheme { QiblaScreen(settings) } }
        compose.onNodeWithText("${bearing.roundToInt()}° depuis le nord, vers la droite").assertIsDisplayed()
        compose.onNodeWithText("Ce téléphone n'a pas de boussole", substring = true).assertExists()
    }

    @Test
    fun `les textes livres sont complets`() {
        assertEquals(listOf(25, 23, 15), AdhkarCollection.entries.map { adhkar.getValue(it).size })
        adhkar.values.flatten().forEach {
            assertTrue(it.text, it.text.isNotBlank() && it.count >= 1 && it.sources.isNotEmpty())
        }
    }

    @Test
    fun `chaque liste s'affiche en entier`() {
        // Entre le Fajr et le Dhuhr, tous les adhkar d'après la prière sont à réciter.
        compose.setContent { AdhanTheme { AdhkarScreen(settings) { Instant.parse("2027-02-08T08:00:00Z") } } }
        listOf("Adhkar du matin", "Adhkar du soir", "Après la prière").forEachIndexed { index, title ->
            compose.onNodeWithText(title).performClick()
            val items = adhkar.getValue(AdhkarCollection.entries[index])
            items.indices.forEach { compose.onNode(hasScrollAction()).performScrollToIndex(it) }
            compose.onAllNodesWithText(items.last().text)[0].assertExists()
            compose.onNodeWithContentDescription("Retour").performClick()
        }
    }

    @Test
    fun `le compteur avance, se garde, puis repart a zero le lendemain`() {
        var now = Instant.parse("2027-02-08T08:00:00Z")
        val shown = mutableStateOf(true)
        compose.setContent { AdhanTheme { if (shown.value) AdhkarScreen(settings) { now } } }

        compose.onNodeWithText("Adhkar du matin").performClick()
        compose.onNodeWithText(adhkar.getValue(AdhkarCollection.MORNING)[0].text).performClick()
        compose.onNodeWithText(adhkar.getValue(AdhkarCollection.MORNING)[1].text).performClick()
        compose.onNodeWithText("1 / 3").assertIsDisplayed()
        compose.onNodeWithContentDescription("Retour").performClick()
        compose.onNodeWithText("1 sur 25").assertIsDisplayed()

        now = Instant.parse("2027-02-09T08:00:00Z")
        shown.value = false
        compose.waitForIdle()
        shown.value = true
        compose.onNodeWithText("0 sur 25").assertIsDisplayed()
    }

    @Test
    fun `les adhkar d'apres la priere dependent de la priere`() {
        fun after(prayer: Prayer) = adhkar.getValue(AdhkarCollection.AFTER_PRAYER).mapNotNull { it.after(prayer) }
        assertEquals(listOf(15, 13, 13, 14, 13), Prayer.withAdhan.map { after(it).size })
        assertEquals(3, after(Prayer.MAGHRIB).first { "الْفَلَقِ" in it.text }.count)
        assertEquals(1, after(Prayer.DHUHR).first { "الْفَلَقِ" in it.text }.count)
    }

    @Test
    fun `matin jusqu'a l'Asr puis soir jusqu'au Fajr`() {
        val schedule = settings.schedule(ZoneId.of("Africa/Algiers"))
        fun at(time: String) = AdhkarCollection.current(schedule, Instant.parse(time))
        assertEquals(AdhkarCollection.MORNING, at("2027-02-08T08:00:00Z"))
        assertEquals(AdhkarCollection.EVENING, at("2027-02-08T16:00:00Z"))
        assertEquals(AdhkarCollection.EVENING, at("2027-02-09T02:00:00Z"))
    }
}
