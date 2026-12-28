package com.adhanislamic.app.ui

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.adhanislamic.app.R
import com.adhanislamic.app.data.Language
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.portionText
import com.adhanislamic.app.quran.PAGE_COUNT
import com.adhanislamic.app.quran.Quran
import com.adhanislamic.app.remainingText
import com.adhanislamic.app.wird.Wird
import com.adhanislamic.app.wird.WirdPart
import com.adhanislamic.app.wird.ayahs
import com.adhanislamic.app.wird.duaOf
import com.adhanislamic.app.wird.loadHadiths
import com.adhanislamic.app.wird.of
import java.time.Instant
import java.time.LocalTime

typealias ChangeWird = ((Wird) -> Wird) -> Unit

private const val MAX_PAGES = 60

private const val NEW = 0L

/** Carte en tête de l'onglet Coran. */
@Composable
fun WirdCard(wird: Wird, onOpen: () -> Unit) {
    val finished = wird.active && wird.isDayDone
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        shape = RoundedCornerShape(20.dp),
        color = if (wird.active && !finished) colors.primaryContainer else colors.surfaceContainer,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.wird_title), style = MaterialTheme.typography.titleLarge)
            Text(
                when {
                    !wird.active -> stringResource(R.string.wird_invite)
                    !wird.hasDaily -> stringResource(R.string.personal_each_prayer)
                    finished -> stringResource(R.string.wird_finished)
                    else -> stringResource(R.string.wird_remaining, remainingText(LocalResources.current, wird))
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
fun WirdScreen(
    wird: Wird,
    quran: Quran,
    settings: Settings,
    change: ChangeWird,
    onRead: () -> Unit,
    onBack: () -> Unit,
) {
    val schedule = remember(settings) { settings.schedule() }
    val lastPrayer = { checkNotNull(schedule.last(Instant.now())) }
    var editing by rememberSaveable { mutableStateOf(!wird.active) }
    // Wird personnel ouvert dans le formulaire ; NEW pour une création.
    var form by rememberSaveable { mutableStateOf<Long?>(null) }
    val openForm = { id: Long? -> form = id ?: NEW }
    val close = {
        when {
            form != null -> form = null
            editing && wird.active -> editing = false
            else -> onBack()
        }
    }
    BackHandler(onBack = close)
    // Chaque vue garde son propre défilement : le wird enregistré s'ouvre en haut.
    key(editing, form) {
        ScreenColumn {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = close) {
                    Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
                }
                Text(
                    stringResource(if (form == null) R.string.wird_title else R.string.personal_form),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            when {
                form != null -> PersonalWirdForm(wird.personal.find { it.id == form }, wird, change) {
                    form = null
                    editing = false
                }
                editing -> {
                    if (!wird.active) PersonalWirds(wird, lastPrayer, change, openForm)
                    WirdSetup(wird) { transform ->
                        change(transform)
                        editing = false
                    }
                    if (wird.active) {
                        TextButton(
                            onClick = {
                                change { it.copy(active = false) }
                                onBack()
                            },
                        ) { Text(stringResource(R.string.wird_stop)) }
                    }
                }
                else -> {
                    WirdToday(wird, quran, settings.language, change, onRead) {
                        PersonalWirds(wird, lastPrayer, change, openForm)
                    }
                    OutlinedButton(onClick = { editing = true }) { Text(stringResource(R.string.wird_edit)) }
                }
            }
        }
    }
}

@Composable
private fun WirdToday(
    wird: Wird,
    quran: Quran,
    language: Language,
    change: ChangeWird,
    onRead: () -> Unit,
    personal: @Composable () -> Unit,
) {
    if (wird.hasDaily && wird.isDayDone) {
        Text(stringResource(R.string.wird_finished), style = MaterialTheme.typography.titleMedium)
    }
    if (WirdPart.QURAN in wird.parts) {
        Section(stringResource(R.string.wird_quran)) {
            val surah = quran.pages[wird.portion.first - 1].passages.first().surah
            Text(
                "${portionText(LocalResources.current, wird.portion)} · ${surah.name(language)}",
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(onClick = onRead) { Text(stringResource(R.string.wird_read)) }
            DoneSwitch(wird, WirdPart.QURAN, change)
        }
    }
    personal()
    if (WirdPart.DUA in wird.parts) {
        Section(stringResource(R.string.wird_dua)) {
            val dua = remember(wird.date) { duaOf(wird.date) }
            val ayahs = remember(dua) { quran.ayahs(dua) }
            AyahText(ayahs, 26)
            val first = dua.ayahs.first
            val verses = if (first == dua.ayahs.last) "$first" else "$first-${dua.ayahs.last}"
            // Le caractère invisible garde « 25:65-66 » dans l'ordre à l'intérieur d'un texte arabe.
            Help("${quran.surahs[dua.surah - 1].name(language)} \u200E${dua.surah}:$verses")
            DoneSwitch(wird, WirdPart.DUA, change)
        }
    }
    if (WirdPart.HADITH in wird.parts) {
        Section(stringResource(R.string.wird_hadith)) {
            val context = LocalContext.current
            val hadith = remember(wird.date) { loadHadiths(context).of(wird.date) }
            ArabicText(hadith.text)
            Help(
                stringResource(
                    R.string.wird_hadith_source,
                    hadith.sources.map { it.label() }.joinToString(" · "),
                    hadith.number.toString(),
                ),
            )
            DoneSwitch(wird, WirdPart.HADITH, change)
        }
    }
    if (wird.hasDaily) Help(stringResource(R.string.wird_reminder_at, wird.reminder.toString()))
}

@Composable
private fun DoneSwitch(wird: Wird, part: WirdPart, change: ChangeWird) =
    SwitchRow(stringResource(R.string.wird_done), part in wird.done) { done -> change { it.mark(part, done) } }

@Composable
internal fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
private fun WirdSetup(wird: Wird, onSave: ChangeWird) {
    var quran by rememberSaveable { mutableStateOf(WirdPart.QURAN in wird.parts) }
    var dua by rememberSaveable { mutableStateOf(WirdPart.DUA in wird.parts) }
    var hadith by rememberSaveable { mutableStateOf(WirdPart.HADITH in wird.parts) }
    var pages by rememberSaveable { mutableIntStateOf(wird.pages) }
    var start by rememberSaveable { mutableStateOf(wird.startPage.toString()) }
    var reminder by rememberSaveable { mutableStateOf(wird.reminder) }
    val parts = setOfNotNull(
        WirdPart.QURAN.takeIf { quran }, WirdPart.DUA.takeIf { dua }, WirdPart.HADITH.takeIf { hadith },
    )
    val startPage = start.toIntOrNull()?.takeIf { it in 1..PAGE_COUNT }

    PermissionWarnings()
    Section(stringResource(R.string.wird_quran)) {
        SwitchRow(stringResource(R.string.wird_quran_choice), quran) { quran = it }
        if (quran) {
            Stepper(stringResource(R.string.wird_pages), pages, unit = null, 1..MAX_PAGES) { pages = it }
            Choice(listOf(1, 2, 5, 10, 20).map { it to it.toString() }, pages) { pages = it }
            Help(stringResource(R.string.wird_pages_help, ((PAGE_COUNT + pages - 1) / pages).toString()))
            NumberField(
                start, stringResource(R.string.wird_start), startPage != null, 3,
                help = stringResource(R.string.wird_start_help, PAGE_COUNT.toString()),
            ) { start = it }
        }
    }
    Section(stringResource(R.string.wird_dua)) {
        SwitchRow(stringResource(R.string.wird_dua_choice), dua) { dua = it }
    }
    Section(stringResource(R.string.wird_hadith)) {
        SwitchRow(stringResource(R.string.wird_hadith_choice), hadith) { hadith = it }
    }
    Section(stringResource(R.string.wird_reminder)) {
        val context = LocalContext.current
        Help(stringResource(R.string.wird_reminder_help))
        OutlinedButton(
            onClick = {
                TimePickerDialog(
                    context, { _, hour, minute -> reminder = LocalTime.of(hour, minute) },
                    reminder.hour, reminder.minute, true,
                ).show()
            },
        ) { Text(reminder.toString()) }
    }
    Button(
        onClick = {
            onSave {
                it.copy(
                    active = true,
                    parts = parts,
                    pages = pages,
                    reminder = reminder,
                ).startAt(startPage ?: it.startPage)
            }
        },
        enabled = (parts.isNotEmpty() || wird.personal.isNotEmpty()) && (!quran || startPage != null),
    ) { Text(stringResource(R.string.wird_save)) }
}
