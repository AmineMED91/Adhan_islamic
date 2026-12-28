package com.adhanislamic.app.wird

import java.time.Instant
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

/**
 * Wird écrit par l'utilisateur, à réciter [count] fois par jour ou après chaque prière.
 * [recited] ne vaut que pour [period] : ensuite, le compteur repart à zéro.
 */
data class PersonalWird(
    val id: Long,
    val text: String,
    val count: Int,
    val afterPrayer: Boolean,
    val recited: Int = 0,
    val period: Long = 0,
) {
    fun recitedIn(current: Long): Int = if (period == current) recited else 0

    fun isDone(current: Long): Boolean = recitedIn(current) >= count

    fun recite(current: Long, times: Int): PersonalWird =
        copy(recited = times.coerceIn(0, count), period = current)

    companion object {
        const val MAX_COUNT = 9999

        fun period(day: LocalDate): Long = day.toEpochDay()

        fun period(prayer: Instant): Long = prayer.epochSecond
    }
}

/** Ajoute ce wird ou remplace celui qui a le même numéro ; le compteur reste si seul le texte change. */
fun Wird.save(item: PersonalWird): Wird {
    val old = personal.find { it.id == item.id }
        // Le premier wird personnel suffit à activer les rappels, sans imposer le reste.
        ?: return (if (active) this else copy(active = true, parts = emptySet())).copy(personal = personal + item)
    val keep = old.afterPrayer == item.afterPrayer
    val saved = item.copy(recited = if (keep) minOf(old.recited, item.count) else 0, period = old.period)
    return copy(personal = personal.map { if (it.id == item.id) saved else it })
}

fun Wird.remove(id: Long): Wird {
    val left = copy(personal = personal.filter { it.id != id })
    return if (left.parts.isEmpty() && left.personal.isEmpty()) left.copy(active = false, parts = Wird().parts) else left
}

fun Wird.recite(id: Long, period: Long, times: Int): Wird =
    copy(personal = personal.map { if (it.id == id) it.recite(period, times) else it })

internal fun List<PersonalWird>.toJson(): String = JSONArray(
    map {
        JSONObject().put("id", it.id).put("text", it.text).put("count", it.count)
            .put("after_prayer", it.afterPrayer).put("recited", it.recited).put("period", it.period)
    },
).toString()

internal fun readPersonalWirds(json: String): List<PersonalWird> {
    val items = JSONArray(json)
    return List(items.length()) { index ->
        val item = items.getJSONObject(index)
        PersonalWird(
            item.getLong("id"), item.getString("text"), item.getInt("count"),
            item.getBoolean("after_prayer"), item.getInt("recited"), item.getLong("period"),
        )
    }
}
