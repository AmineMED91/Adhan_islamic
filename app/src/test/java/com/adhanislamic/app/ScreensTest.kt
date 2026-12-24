package com.adhanislamic.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.adhanislamic.app.data.AlertMode
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.ui.AdhanRoot
import com.adhanislamic.app.ui.AdhanTheme
import com.adhanislamic.app.ui.TimesContent
import com.adhanislamic.app.ui.searchWilayas
import com.adhanislamic.core.Prayer
import com.adhanislamic.core.Wilayas
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "fr-w411dp-h891dp")
class ScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private val settings = MutableStateFlow(Settings(onboarded = true))

    private fun open() = compose.setContent {
        AdhanTheme { AdhanRoot(settings) { change -> settings.update(change) } }
    }

    private fun openTimesAt(now: String) = compose.setContent {
        AdhanTheme { TimesContent(Settings(onboarded = true), Instant.parse(now), ZoneId.of("Africa/Algiers")) }
    }

    @Test
    fun `l'accueil montre la prochaine priere et le compte a rebours`() {
        openTimesAt("2027-02-08T17:00:00Z")
        compose.onNodeWithText("Prochaine prière : Maghrib").assertIsDisplayed()
        compose.onNodeWithText("00:24:00").assertIsDisplayed()
        compose.onNodeWithText("18:24").assertExists()
        compose.onNodeWithText("Lundi 8 février 2027\n1 Ramadan 1448").assertIsDisplayed()
    }

    @Test
    fun `apres Isha aucune priere du jour n'est surlignee mais la suivante est annoncee`() {
        openTimesAt("2027-02-08T22:00:00Z")
        compose.onNodeWithText("Prochaine prière : Fajr").assertIsDisplayed()
    }

    @Test
    fun `chaque priere a son mode d'alerte`() {
        open()
        compose.onNodeWithText("Réglages").performClick()
        compose.onNodeWithText("Régler l'adhan").performClick()
        compose.onAllNodesWithText("Notification").assertCountEquals(5)
        compose.onAllNodesWithText("Notification")[0].performClick()
        assertEquals(AlertMode.NOTIFICATION, settings.value.mode(Prayer.FAJR))
        assertEquals(AlertMode.ADHAN, settings.value.mode(Prayer.DHUHR))
    }

    @Test
    fun `on choisit sa wilaya au premier lancement`() {
        settings.value = Settings()
        open()
        compose.onNodeWithText("Choisir ma wilaya").performScrollTo().performClick()
        compose.onNodeWithText("2.  Chlef").performClick()
        assertEquals(2, settings.value.wilayaCode)
        assertEquals(Wilayas.find(2)!!.place, settings.value.place)
        compose.onNodeWithText("Chlef").assertIsDisplayed()
    }

    @Test
    fun `la recherche ignore les accents`() {
        assertEquals("Béjaïa", searchWilayas("bejaia").single().french)
        assertEquals("M'Sila", searchWilayas("m sila").single().french)
        assertEquals("Adrar", searchWilayas("ادرار").single().french)
        assertEquals("Oran", searchWilayas("31").single().french)
        assertEquals(69, searchWilayas(" ").size)
    }
}
