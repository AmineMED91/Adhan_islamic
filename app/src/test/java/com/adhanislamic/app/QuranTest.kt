package com.adhanislamic.app

import android.content.Context
import android.graphics.Paint
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.quran.QuranReader
import com.adhanislamic.app.ui.AdhanTheme
import com.adhanislamic.app.ui.QuranScreen
import java.text.Normalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "fr-w411dp-h891dp")
class QuranTest {
    private companion object {
        const val TATWEEL = '\u0640'
    }

    @get:Rule
    val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val quran by lazy { QuranReader.load(context) }

    @Test
    fun `les 6236 versets se suivent sur les 604 pages`() {
        assertEquals(604, quran.pages.size)
        val read = quran.pages.flatMap { page ->
            page.passages.flatMap { passage -> passage.ayahs.map { passage.surah.number to it.number } }
        }
        val expected = quran.surahs.flatMap { surah -> (1..surah.ayahCount).map { surah.number to it } }
        assertEquals(6236, expected.size)
        assertEquals(expected, read)
    }

    @Test
    fun `aucun caractere du texte de Tanzil n'est perdu`() {
        val source = context.assets.open("quran-uthmani.txt").bufferedReader().readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { it.substringAfterLast('|') }
        val shown = quran.pages.flatMap { it.passages }.flatMap { passage ->
            passage.ayahs.mapIndexed { i, ayah ->
                if (i == 0 && passage.basmala != null) "${passage.basmala} ${ayah.text}" else ayah.text
            }
        }
        assertEquals(source, shown)
    }

    @Test
    fun `la basmala est separee dans 112 sourates`() {
        val openings = quran.pages.flatMap { it.passages }.filter { it.startsSurah }
        assertEquals(114, openings.size)
        openings.forEach {
            if (it.surah.number == 1 || it.surah.number == 9) {
                assertNull(it.basmala)
            } else {
                val letters = Normalizer.normalize(it.basmala, Normalizer.Form.NFD)
                    .filter { it.isLetter() && it != TATWEEL }
                assertEquals("sourate ${it.surah.number}", "بسمٱللهٱلرحمنٱلرحيم", letters)
            }
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `la police a un signe distinct pour chaque numero de verset`() {
        val paint = Paint().apply { typeface = context.resources.getFont(R.font.amiri_quran) }
        val longest = quran.surahs.maxOf { it.ayahCount }
        (1..longest).forEach { assertTrue("verset $it", paint.hasGlyph(('\uE000' + it).toString())) }
    }

    @Test
    fun `la notice de Tanzil est livree avec le texte`() {
        val text = context.assets.open("quran-uthmani.txt").bufferedReader().readText()
        assertTrue("Tanzil Quran Text" in text && "tanzil.net" in text)
    }

    @Test
    fun `la lecture reprend a la derniere page lue`() {
        QuranReader.load(context)
        compose.setContent { AdhanTheme { QuranScreen(Settings(onboarded = true)) } }
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithText("Coran").assertExists() }.isSuccess }
        compose.onNodeWithText(quran.surahs[0].french).performClick()
        compose.onNodeWithText("Page 1 · Juz 1").assertIsDisplayed()
        compose.onRoot().performTouchInput { swipeRight() }
        compose.onNodeWithText("Page 2 · Juz 1").assertIsDisplayed()
        compose.onNodeWithContentDescription("Retour").performClick()
        compose.onNodeWithText("Reprendre la lecture").performClick()
        compose.onNodeWithText("Page 2 · Juz 1").assertIsDisplayed()
    }
}
