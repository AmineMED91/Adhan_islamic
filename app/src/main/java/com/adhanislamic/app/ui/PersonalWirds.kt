package com.adhanislamic.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adhanislamic.app.R
import com.adhanislamic.app.alarm.WirdReminder
import com.adhanislamic.app.label
import com.adhanislamic.app.wird.PersonalWird
import com.adhanislamic.app.wird.Wird
import com.adhanislamic.app.wird.recite
import com.adhanislamic.app.wird.remove
import com.adhanislamic.app.wird.save
import com.adhanislamic.core.PrayerEvent

/** Formules courantes, proposées pour ne pas avoir à les écrire. */
private val SUGGESTIONS = listOf(
    "اللهم صل وسلم على نبينا محمد",
    "أستغفر الله وأتوب إليه",
    "سبحان الله وبحمده",
    "لا إله إلا الله",
)

@Composable
fun PersonalWirds(wird: Wird, lastPrayer: () -> PrayerEvent, change: ChangeWird, onEdit: (Long?) -> Unit) {
    Text(stringResource(R.string.personal_title), style = MaterialTheme.typography.titleMedium)
    if (wird.personal.isEmpty()) Help(stringResource(R.string.personal_help))
    wird.personal.forEach { item ->
        // La prière est relue à chaque appui : une nouvelle a pu commencer depuis l'affichage.
        fun period() = if (item.afterPrayer) PersonalWird.period(lastPrayer().time) else wird.dayPeriod
        PersonalCard(
            item = item,
            recited = item.recitedIn(period()),
            timing = if (item.afterPrayer) {
                stringResource(R.string.personal_after, stringResource(lastPrayer().prayer.label))
            } else {
                stringResource(R.string.personal_daily)
            },
            onRecite = {
                change { wird ->
                    val current = if (item.afterPrayer) period() else wird.dayPeriod
                    wird.recite(item.id, current, wird.personal.first { it.id == item.id }.recitedIn(current) + 1)
                }
            },
            onReset = { change { it.recite(item.id, period(), 0) } },
            onEdit = { onEdit(item.id) },
        )
    }
    OutlinedButton(onClick = { onEdit(null) }) { Text(stringResource(R.string.personal_add)) }
}

@Composable
private fun PersonalCard(
    item: PersonalWird,
    recited: Int,
    timing: String,
    onRecite: () -> Unit,
    onReset: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val done = recited >= item.count
    val shape = RoundedCornerShape(20.dp)
    Surface(
        Modifier.fillMaxWidth().clip(shape).clickable(enabled = !done) {
            // Vibration à la dernière répétition : on peut réciter sans regarder l'écran.
            if (recited + 1 == item.count) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onRecite()
        },
        shape = shape,
        color = if (done) colors.primaryContainer else colors.surfaceContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                item.text,
                Modifier.fillMaxWidth(),
                // Le texte est libre : son sens de lecture suit sa langue, pas celle de l'application.
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 21.sp, lineHeight = 36.sp, textDirection = TextDirection.Content,
                ),
            )
            LinearProgressIndicator(
                progress = { recited.toFloat() / item.count },
                modifier = Modifier.fillMaxWidth(),
                trackColor = colors.outlineVariant,
                drawStopIndicator = {},
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(timing, Modifier.weight(1f), color = colors.onSurfaceVariant)
                Text(
                    if (done) {
                        stringResource(R.string.adhkar_done)
                    } else {
                        stringResource(R.string.adhkar_count, recited.toString(), item.count.toString())
                    },
                    color = colors.primary,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            Row {
                TextButton(onClick = onEdit) { Text(stringResource(R.string.personal_edit)) }
                if (recited > 0) TextButton(onClick = onReset) { Text(stringResource(R.string.adhkar_reset)) }
            }
        }
    }
}

/** Création, ou modification de [item]. */
@Composable
fun PersonalWirdForm(item: PersonalWird?, wird: Wird, change: ChangeWird, onClose: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(item?.text.orEmpty()) }
    var count by rememberSaveable { mutableStateOf((item?.count ?: 100).toString()) }
    var afterPrayer by rememberSaveable { mutableStateOf(item?.afterPrayer ?: false) }
    var remind by rememberSaveable { mutableStateOf(wird.prayerReminder) }
    val times = count.toIntOrNull()?.takeIf { it in 1..PersonalWird.MAX_COUNT }

    PermissionWarnings()
    Section(stringResource(R.string.personal_text)) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(500) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.personal_text_label)) },
            textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
        )
        Help(stringResource(R.string.personal_suggestions))
        SUGGESTIONS.forEach { suggestion ->
            TextButton(onClick = { text = suggestion }) {
                Text(suggestion, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
    Section(stringResource(R.string.personal_count)) {
        NumberField(count, stringResource(R.string.personal_count_label), times != null, 4) { count = it }
        Choice(listOf(3, 10, 33, 100, 1000).map { it to it.toString() }, times ?: 0) { count = it.toString() }
    }
    Section(stringResource(R.string.personal_when)) {
        Choice(
            listOf(
                false to stringResource(R.string.personal_daily), true to stringResource(R.string.personal_each_prayer),
            ),
            afterPrayer,
        ) { afterPrayer = it }
        if (afterPrayer) {
            SwitchRow(
                stringResource(R.string.personal_remind, WirdReminder.AFTER_PRAYER.toMinutes().toString()), remind,
            ) { remind = it }
        } else {
            Help(stringResource(R.string.personal_daily_help, wird.reminder.toString()))
        }
    }
    Button(
        onClick = {
            change {
                val id = item?.id ?: ((it.personal.maxOfOrNull(PersonalWird::id) ?: 0) + 1)
                it.save(PersonalWird(id, text.trim(), checkNotNull(times), afterPrayer))
                    .copy(prayerReminder = if (afterPrayer) remind else it.prayerReminder)
            }
            onClose()
        },
        enabled = text.isNotBlank() && times != null,
    ) { Text(stringResource(R.string.wird_save)) }
    if (item != null) {
        TextButton(
            onClick = {
                change { it.remove(item.id) }
                onClose()
            },
        ) { Text(stringResource(R.string.personal_delete)) }
    }
}

@Composable
internal fun NumberField(
    value: String,
    label: String,
    isValid: Boolean,
    digits: Int,
    help: String? = null,
    onChange: (String) -> Unit,
) = OutlinedTextField(
    value = value,
    onValueChange = { text -> onChange(text.filter { it in '0'..'9' }.take(digits)) },
    label = { Text(label) },
    isError = !isValid,
    supportingText = help?.let { { Text(it) } },
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
)
