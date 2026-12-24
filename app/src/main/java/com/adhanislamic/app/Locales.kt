package com.adhanislamic.app

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import com.adhanislamic.app.data.Language
import com.adhanislamic.core.Prayer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Contexte dans la langue choisie dans l'application, qui peut différer de celle du téléphone. */
fun Context.localized(language: Language): Context {
    val configuration = Configuration(resources.configuration)
    configuration.setLocale(language.locale)
    configuration.setLayoutDirection(language.locale)
    return createConfigurationContext(configuration)
}

@get:StringRes
val Prayer.label: Int
    get() = when (this) {
        Prayer.FAJR -> R.string.prayer_fajr
        Prayer.SUNRISE -> R.string.prayer_sunrise
        Prayer.DHUHR -> R.string.prayer_dhuhr
        Prayer.ASR -> R.string.prayer_asr
        Prayer.MAGHRIB -> R.string.prayer_maghrib
        Prayer.ISHA -> R.string.prayer_isha
    }

/** Chiffres 0-9 dans les deux langues, comme c'est l'usage en Algérie. */
private val hourFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

fun Instant.clock(zone: ZoneId): String = atZone(zone).format(hourFormat)
