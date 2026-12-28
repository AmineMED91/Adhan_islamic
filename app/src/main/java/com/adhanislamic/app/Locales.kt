package com.adhanislamic.app

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import com.adhanislamic.app.data.Language
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.wird.PersonalWird
import com.adhanislamic.app.wird.Wird
import com.adhanislamic.app.wird.WirdPart
import com.adhanislamic.core.HijriDate
import com.adhanislamic.core.Prayer
import com.adhanislamic.core.Wilayas
import java.time.Instant
import java.time.LocalDate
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

fun Settings.placeName(resources: Resources): String {
    val wilaya = wilayaCode?.let(Wilayas::find) ?: Wilayas.nearest(place)
    return when {
        wilaya == null -> resources.getString(R.string.my_position)
        language == Language.ARABIC -> wilaya.arabic
        else -> wilaya.french
    }
}

fun hijriText(resources: Resources, date: LocalDate, offset: Int): String {
    val hijri = HijriDate.of(date, offset)
    val month = resources.getStringArray(R.array.hijri_months)[hijri.month - 1]
    return resources.getString(R.string.hijri_date, hijri.day.toString(), month, hijri.year.toString())
}

fun portionText(resources: Resources, pages: IntRange): String =
    if (pages.first == pages.last) {
        resources.getString(R.string.wird_one_page, pages.first.toString())
    } else {
        resources.getString(R.string.wird_page_range, pages.first.toString(), pages.last.toString())
    }

/** Ce qu'il reste à terminer aujourd'hui, par exemple « Coran, pages 3 à 7 · Doua du jour ». */
fun remainingText(resources: Resources, wird: Wird): String {
    val parts = WirdPart.entries.filter { it in wird.remaining }.map {
        when (it) {
            WirdPart.QURAN -> portionText(resources, wird.portion)
            WirdPart.DUA -> resources.getString(R.string.wird_dua)
            WirdPart.HADITH -> resources.getString(R.string.wird_hadith)
        }
    }
    val personal = personalText(wird.remainingPersonal, wird.dayPeriod)
    return (parts + personal).filter { it.isNotEmpty() }.joinToString(" · ")
}

/** Par exemple « سبحان الله 40/100 ». Les caractères invisibles isolent chaque texte, arabe ou français. */
fun personalText(items: List<PersonalWird>, period: Long): String = items.joinToString(" · ") {
    val text = if (it.text.length > 60) it.text.take(60) + "…" else it.text
    "\u2068$text\u2069 \u200E${it.recitedIn(period)}/${it.count}"
}
