package com.adhanislamic.app.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhanislamic.app.AdhanApp
import com.adhanislamic.app.R
import com.adhanislamic.app.alarm.WirdReminder
import com.adhanislamic.app.data.Language
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.quran.Ayah
import com.adhanislamic.app.quran.Passage
import com.adhanislamic.app.quran.Quran
import com.adhanislamic.app.quran.QuranPage
import com.adhanislamic.app.quran.QuranReader
import com.adhanislamic.app.quran.ReadingStore
import com.adhanislamic.app.quran.Surah
import com.adhanislamic.app.wird.Wird
import com.adhanislamic.app.wird.WirdPart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val QuranFont = FontFamily(Font(R.font.amiri_quran))

@Composable
fun QuranScreen(settings: Settings, wirdRequested: Boolean = false, onWirdOpened: () -> Unit = {}) {
    val context = LocalContext.current
    val store = remember { ReadingStore(context) }
    val loaded by produceState<Quran?>(null) {
        value = withContext(Dispatchers.Default) { QuranReader.load(context) }
    }
    var opened by rememberSaveable { mutableStateOf<Int?>(null) }
    var wirdOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(wirdRequested) {
        if (wirdRequested) {
            opened = null
            wirdOpened = true
            onWirdOpened()
        }
    }

    val wirdStore = remember { (context.applicationContext as AdhanApp).wird }
    val wird by wirdStore.wird.collectAsStateWithLifecycle()
    // Au retour dans l'application, un nouveau jour a pu commencer.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { wirdStore.update() }
    fun changeWird(transform: (Wird) -> Wird) {
        wirdStore.update(change = transform)
        WirdReminder.refresh(context)
    }

    val quran = loaded
    val page = opened
    when {
        quran == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        page == null && wirdOpened -> WirdScreen(
            wird, quran, settings.language, ::changeWird,
            // Reprend au milieu de la portion si la lecture a été interrompue.
            onRead = { opened = store.page?.takeIf { it in wird.portion } ?: wird.portion.first },
            onBack = { wirdOpened = false },
        )
        page == null -> SurahList(quran, store.page, wird, settings.language, { wirdOpened = true }) { opened = it }
        else -> {
            BackHandler { opened = null }
            val finish = {
                changeWird { it.mark(WirdPart.QURAN, finished = true) }
                opened = null
            }
            Reader(
                quran, page, settings.language, store,
                lastPage = wird.portion.last.takeIf { wirdOpened && WirdPart.QURAN in wird.remaining },
                onFinish = finish,
                onBack = { opened = null },
            )
        }
    }
}

internal fun Surah.name(language: Language) = if (language == Language.ARABIC) arabic else french

@Composable
private fun SurahList(
    quran: Quran,
    lastPage: Int?,
    wird: Wird,
    language: Language,
    onWird: () -> Unit,
    onOpen: (Int) -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
    ) {
        item {
            Text(
                stringResource(R.string.quran_title),
                Modifier.padding(bottom = 12.dp),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        item { WirdCard(wird, onWird) }
        if (lastPage != null) {
            item { ResumeCard(quran.pages[lastPage - 1], language) { onOpen(lastPage) } }
        }
        items(quran.surahs, key = { it.number }) { surah ->
            Row(
                Modifier.fillMaxWidth().clickable { onOpen(surah.firstPage) }.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    surah.number.toString(),
                    Modifier.widthIn(min = 40.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Column(Modifier.weight(1f)) {
                    Text(surah.name(language), style = MaterialTheme.typography.titleMedium)
                    Help(stringResource(R.string.surah_details, surah.ayahCount.toString(), surah.firstPage.toString()))
                }
                if (language != Language.ARABIC) Text(surah.arabic, style = MaterialTheme.typography.titleLarge)
            }
        }
        item {
            val context = LocalContext.current
            Help(stringResource(R.string.quran_source))
            TextButton({ context.open(Intent(Intent.ACTION_VIEW, "https://tanzil.net".toUri())) }) {
                Text("tanzil.net")
            }
        }
    }
}

@Composable
private fun ResumeCard(page: QuranPage, language: Language, onOpen: () -> Unit) {
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.quran_resume), style = MaterialTheme.typography.titleLarge)
            Text(
                "${page.passages.first().surah.name(language)} · ${pageLabel(page)}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun pageLabel(page: QuranPage) =
    stringResource(R.string.quran_page, page.number.toString(), page.juz.toString())

@Composable
private fun Reader(
    quran: Quran,
    firstPage: Int,
    language: Language,
    store: ReadingStore,
    /** Dernière page du wird en cours de lecture ; `null` pour une lecture libre. */
    lastPage: Int?,
    onFinish: () -> Unit,
    onBack: () -> Unit,
) {
    val pager = rememberPagerState(initialPage = firstPage - 1) { quran.pages.size }
    var textSize by remember { mutableIntStateOf(store.textSize) }
    LaunchedEffect(pager.settledPage) { store.page = pager.settledPage + 1 }

    fun resize(step: Int) {
        store.textSize = textSize + step
        textSize = store.textSize
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        val page = quran.pages[pager.currentPage]
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
            }
            Column(Modifier.weight(1f)) {
                Text(page.passages.first().surah.name(language), style = MaterialTheme.typography.titleMedium)
                Text(
                    pageLabel(page),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            SizeButton("\u200EA−\u200E", R.string.text_smaller, textSize > ReadingStore.SIZES.first) {
                resize(-ReadingStore.SIZE_STEP)
            }
            SizeButton("\u200EA+\u200E", R.string.text_larger, textSize < ReadingStore.SIZES.last) {
                resize(ReadingStore.SIZE_STEP)
            }
        }
        // Les pages se tournent de gauche à droite, comme dans un mushaf, quelle que soit la langue.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(pager, Modifier.fillMaxWidth().weight(1f), key = { it }) {
                PageText(quran.pages[it], textSize)
            }
        }
        if (page.number == lastPage) {
            Button(onFinish, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(stringResource(R.string.wird_finish_reading))
            }
        }
    }
}

@Composable
private fun SizeButton(label: String, description: Int, enabled: Boolean, onClick: () -> Unit) {
    val text = stringResource(description)
    TextButton(onClick, Modifier.semantics { contentDescription = text }, enabled) { Text(label) }
}

@Composable
private fun quranStyle(textSize: Int) = TextStyle(
    color = MaterialTheme.colorScheme.onSurface,
    fontFamily = QuranFont,
    fontSize = textSize.sp,
    lineHeight = (textSize * 2.3f).sp,
    textAlign = TextAlign.Justify,
    textDirection = TextDirection.Rtl,
    localeList = LocaleList("ar"),
)

@Composable
private fun PageText(page: QuranPage, textSize: Int) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        page.passages.forEach { passage ->
            if (passage.startsSurah) SurahHeading(passage, quranStyle(textSize))
            AyahText(passage.ayahs, textSize)
        }
    }
}

@Composable
internal fun AyahText(ayahs: List<Ayah>, textSize: Int) {
    // Espace insécable : le numéro du verset ne passe jamais seul à la ligne.
    val text = remember(ayahs) {
        ayahs.joinToString(" ") { "${attachPauseSigns(it.text)}\u00A0${ayahMark(it.number)}" }
    }
    val spoken = remember(ayahs) { ayahs.joinToString(" ") { "${it.text} (${it.number})" } }
    Text(text, Modifier.semantics { contentDescription = spoken }.fillMaxWidth(), style = quranStyle(textSize))
}

@Composable
private fun SurahHeading(passage: Passage, style: TextStyle) {
    val centered = style.copy(textAlign = TextAlign.Center)
    Surface(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Text(
            stringResource(R.string.surah_heading, passage.surah.arabic),
            Modifier.padding(vertical = 10.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
        )
    }
    passage.basmala?.let { Text(it, Modifier.fillMaxWidth(), style = centered) }
}

/**
 * Caractère de notre version d'Amiri Quran qui contient à la fois le signe et le numéro. Certains
 * téléphones n'assemblent pas le signe U+06DD et ses chiffres (voir tools/number_marks.py).
 */
private fun ayahMark(number: Int): Char = '\uE000' + number

/** Le fichier de Tanzil met une espace avant les signes de pause ; le mushaf les écrit sur le mot. */
private fun attachPauseSigns(text: String): String = text.replace(Regex(" (?=[\u06D6-\u06DB])"), "")
