package com.adhanislamic.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.adhanislamic.app.R
import com.adhanislamic.app.adhkar.AdhkarCollection
import com.adhanislamic.app.adhkar.AdhkarProgress
import com.adhanislamic.app.adhkar.Dhikr
import com.adhanislamic.app.adhkar.Source
import com.adhanislamic.app.adhkar.loadAdhkar
import com.adhanislamic.app.data.Settings
import java.time.Instant

@Composable
fun AdhkarScreen(settings: Settings, clock: () -> Instant = Instant::now) {
    val context = LocalContext.current
    val adhkar = remember { loadAdhkar(context) }
    val progress = remember { AdhkarProgress(context) }
    val schedule = remember(settings) { settings.schedule() }
    var now by remember { mutableStateOf(clock()) }
    var opened by rememberSaveable { mutableStateOf<AdhkarCollection?>(null) }
    // Au retour dans l'application, une nouvelle période a pu commencer.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { now = clock() }

    fun itemsOf(collection: AdhkarCollection): List<Dhikr> {
        val items = adhkar.getValue(collection)
        if (collection != AdhkarCollection.AFTER_PRAYER) return items
        val prayer = checkNotNull(schedule.last(now)).prayer
        return items.mapNotNull { it.after(prayer) }
    }

    val collection = opened
    if (collection == null) {
        ScreenColumn {
            Text(stringResource(R.string.adhkar_title), style = MaterialTheme.typography.headlineSmall)
            val current = AdhkarCollection.current(schedule, now)
            AdhkarCollection.entries.forEach {
                val items = itemsOf(it)
                val counts = progress.read(it, it.period(schedule, now), items.size)
                CollectionCard(
                    title = stringResource(it.title),
                    done = items.indices.count { index -> counts[index] >= items[index].count },
                    total = items.size,
                    highlighted = it == current,
                ) {
                    now = clock()
                    opened = it
                }
            }
            Help(stringResource(R.string.adhkar_help))
        }
    } else {
        BackHandler { opened = null }
        val items = itemsOf(collection)
        val period = collection.period(schedule, now)
        var counts by remember(collection, period) { mutableStateOf(progress.read(collection, period, items.size)) }
        fun save(next: List<Int>) {
            counts = next
            progress.write(collection, period, next)
        }
        CollectionList(
            title = stringResource(collection.title),
            items = items,
            counts = counts,
            onBack = { opened = null },
            onReset = { save(List(items.size) { 0 }) },
            onCount = { index -> save(counts.mapIndexed { i, count -> if (i == index) count + 1 else count }) },
        )
    }
}

private val AdhkarCollection.title: Int
    get() = when (this) {
        AdhkarCollection.MORNING -> R.string.adhkar_morning
        AdhkarCollection.EVENING -> R.string.adhkar_evening
        AdhkarCollection.AFTER_PRAYER -> R.string.adhkar_after_prayer
    }

@Composable
private fun CollectionCard(title: String, done: Int, total: Int, highlighted: Boolean, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (highlighted) colors.primaryContainer else colors.surfaceContainer,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (highlighted) Text(stringResource(R.string.adhkar_now), style = MaterialTheme.typography.bodyMedium)
            LinearProgressIndicator(
                progress = { done.toFloat() / total },
                modifier = Modifier.fillMaxWidth(),
                trackColor = colors.outlineVariant,
                drawStopIndicator = {},
            )
            Text(
                if (done == total) {
                    stringResource(R.string.adhkar_done)
                } else {
                    stringResource(R.string.adhkar_progress, done.toString(), total.toString())
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun CollectionList(
    title: String,
    items: List<Dhikr>,
    counts: List<Int>,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onCount: (Int) -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
            }
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            if (counts.any { it > 0 }) {
                TextButton(onClick = onReset) { Text(stringResource(R.string.adhkar_reset)) }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(items) { index, dhikr -> DhikrCard(dhikr, counts[index]) { onCount(index) } }
        }
    }
}

@Composable
private fun DhikrCard(dhikr: Dhikr, count: Int, onCount: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val done = count >= dhikr.count
    val shape = RoundedCornerShape(20.dp)
    Surface(
        Modifier.fillMaxWidth().clip(shape).clickable(enabled = !done) {
            // Vibration à la dernière répétition : on peut réciter sans regarder l'écran.
            if (count + 1 == dhikr.count) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onCount()
        },
        shape = shape,
        color = if (done) colors.primaryContainer else colors.surfaceContainer,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            dhikr.note?.let { Help(stringResource(noteLabel(it))) }
            Text(
                dhikr.text,
                Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 23.sp,
                    lineHeight = 42.sp,
                    textAlign = TextAlign.Start,
                    // Le texte reste arabe, donc de droite à gauche, même quand l'application est en français.
                    textDirection = TextDirection.Rtl,
                    localeList = LocaleList("ar"),
                ),
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    dhikr.sources.map { it.label() }.joinToString(" · "),
                    Modifier.weight(1f).padding(end = 12.dp),
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    if (done) {
                        stringResource(R.string.adhkar_done)
                    } else {
                        stringResource(R.string.adhkar_count, count.toString(), dhikr.count.toString())
                    },
                    color = colors.primary,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
    }
}

private fun noteLabel(note: String): Int = when (note) {
    "three_fajr_maghrib" -> R.string.note_three_fajr_maghrib
    "after_fajr_maghrib" -> R.string.note_after_fajr_maghrib
    "after_fajr" -> R.string.note_after_fajr
    else -> error("Note inconnue : $note")
}

@Composable
private fun Source.label(): String {
    val name = stringResource(
        when (book) {
            "quran" -> R.string.source_quran
            "bukhari" -> R.string.source_bukhari
            "muslim" -> R.string.source_muslim
            "abudawud" -> R.string.source_abudawud
            "tirmidhi" -> R.string.source_tirmidhi
            "nasai" -> R.string.source_nasai
            "ibnmajah" -> R.string.source_ibnmajah
            "ahmad" -> R.string.source_ahmad
            "ibnsunni" -> R.string.source_ibnsunni
            "hakim" -> R.string.source_hakim
            "tabarani" -> R.string.source_tabarani
            else -> error("Source inconnue : $book")
        },
    )
    // Le caractère invisible garde « 2:255 » dans l'ordre à l'intérieur d'un texte arabe.
    return if (number.isEmpty()) name else "$name \u200E$number"
}
