package com.adhanislamic.app.adhkar

import android.content.Context
import com.adhanislamic.core.Prayer
import com.adhanislamic.core.PrayerSchedule
import java.time.Instant
import org.json.JSONObject

/** [periodStart] : prières qui ouvrent une nouvelle période, donc remettent les compteurs à zéro. */
enum class AdhkarCollection(val key: String, val periodStart: List<Prayer>) {
    MORNING("morning", listOf(Prayer.FAJR)),
    EVENING("evening", listOf(Prayer.ASR)),
    AFTER_PRAYER("after_prayer", Prayer.withAdhan);

    fun period(schedule: PrayerSchedule, now: Instant): Instant =
        checkNotNull(schedule.last(now, periodStart)).time

    companion object {
        /** Matin du Fajr à l'Asr, puis soir jusqu'au Fajr suivant. */
        fun current(schedule: PrayerSchedule, now: Instant): AdhkarCollection =
            when (schedule.last(now, listOf(Prayer.FAJR, Prayer.ASR))?.prayer) {
                Prayer.FAJR -> MORNING
                else -> EVENING
            }
    }
}

/** [number] : numéro du hadith ou du verset, vide quand la source n'en donne pas. */
data class Source(val book: String, val number: String)

data class Dhikr(val text: String, val count: Int, val sources: List<Source>, val note: String?) {
    /** Version à réciter après [prayer], ou `null` si ce dhikr ne suit pas cette prière. */
    fun after(prayer: Prayer): Dhikr? {
        val fajrOrMaghrib = prayer == Prayer.FAJR || prayer == Prayer.MAGHRIB
        return when (note) {
            "after_fajr" -> takeIf { prayer == Prayer.FAJR }
            "after_fajr_maghrib" -> takeIf { fajrOrMaghrib }
            "three_fajr_maghrib" -> if (fajrOrMaghrib) copy(count = 3) else this
            else -> this
        }
    }
}

/** Textes livrés avec l'application ; leur origine est décrite dans le README. */
fun loadAdhkar(context: Context): Map<AdhkarCollection, List<Dhikr>> {
    val json = JSONObject(context.assets.open("adhkar.json").bufferedReader().use { it.readText() })
    return AdhkarCollection.entries.associateWith { collection ->
        val items = json.getJSONArray(collection.key)
        List(items.length()) { index ->
            val item = items.getJSONObject(index)
            Dhikr(
                text = item.getString("text"),
                count = item.getInt("count"),
                sources = item.readSources(),
                note = item.optString("note").ifEmpty { null },
            )
        }
    }
}

/** Sources écrites « recueil:numéro ». */
fun JSONObject.readSources(): List<Source> {
    val sources = getJSONArray("sources")
    return List(sources.length()) {
        val source = sources.getString(it)
        Source(source.substringBefore(':'), source.substringAfter(':', ""))
    }
}
