package com.adhanislamic.app.ui

import android.content.Intent
import android.provider.Settings as AndroidSettings
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.adhanislamic.app.R
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.label
import com.adhanislamic.core.Prayer
import java.time.LocalDate

@Composable
fun SettingsScreen(settings: Settings, change: ChangeSettings) {
    val context = LocalContext.current
    ScreenColumn {
        Section(stringResource(R.string.place_title)) { PlacePicker(settings, change) }
        Section(stringResource(R.string.language_title)) {
            LanguageChoice(settings.language) { language -> change { it.copy(language = language) } }
        }
        Section(stringResource(R.string.adjust_title)) {
            Help(stringResource(R.string.adjust_help))
            Prayer.entries.forEach { prayer ->
                Stepper(
                    stringResource(prayer.label), settings.adjustments[prayer] ?: 0, R.string.minutes, -30..30,
                ) { minutes -> change { it.copy(adjustments = it.adjustments + (prayer to minutes)) } }
            }
        }
        Section(stringResource(R.string.hijri_title)) {
            Stepper(
                hijriText(LocalDate.now(), settings.hijriOffset), settings.hijriOffset, R.string.days, -2..2,
            ) { days -> change { it.copy(hijriOffset = days) } }
        }
        Section(stringResource(R.string.battery_title)) {
            Help(stringResource(R.string.battery_help))
            OutlinedButton(
                onClick = { context.open(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) },
            ) { Text(stringResource(R.string.battery_open)) }
        }
        Help(stringResource(R.string.about))
    }
}
