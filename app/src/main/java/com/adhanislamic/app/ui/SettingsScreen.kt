package com.adhanislamic.app.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.provider.Settings as AndroidSettings
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.adhanislamic.app.R
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.label
import com.adhanislamic.app.widget.DayTimesWidget
import com.adhanislamic.app.widget.NextPrayerWidget
import com.adhanislamic.core.Prayer
import java.time.LocalDate

@Composable
fun SettingsScreen(settings: Settings, change: ChangeSettings) {
    val context = LocalContext.current
    var adhan by rememberSaveable { mutableStateOf(false) }
    if (adhan) {
        AdhanScreen(settings, change) { adhan = false }
        return
    }
    ScreenColumn {
        PermissionWarnings()
        Section(stringResource(R.string.mode_adhan)) {
            Help(stringResource(R.string.adhan_settings_help))
            Button(onClick = { adhan = true }) { Text(stringResource(R.string.adhan_settings_open)) }
        }
        Section(stringResource(R.string.place_title)) { PlacePicker(settings, change) }
        Section(stringResource(R.string.language_title)) {
            LanguageChoice(settings.language) { language -> change { it.copy(language = language) } }
        }
        WidgetSection()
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

@Composable
private fun WidgetSection() {
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    Section(stringResource(R.string.widget_title)) {
        Help(stringResource(R.string.widget_help))
        if (manager?.isRequestPinAppWidgetSupported == true) {
            OutlinedButton(
                onClick = {
                    manager.requestPinAppWidget(ComponentName(context, NextPrayerWidget::class.java), null, null)
                },
            ) { Text(stringResource(R.string.widget_next)) }
            OutlinedButton(
                onClick = {
                    manager.requestPinAppWidget(ComponentName(context, DayTimesWidget::class.java), null, null)
                },
            ) { Text(stringResource(R.string.widget_day)) }
        }
    }
}
