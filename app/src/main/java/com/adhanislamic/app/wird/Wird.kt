package com.adhanislamic.app.wird

import com.adhanislamic.app.quran.Ayah
import com.adhanislamic.app.quran.PAGE_COUNT
import com.adhanislamic.app.quran.Quran
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

enum class WirdPart { QURAN, DUA, HADITH }

/** Portion quotidienne choisie par l'utilisateur, et ce qu'il en a terminé le jour [date]. */
data class Wird(
    val active: Boolean = false,
    val parts: Set<WirdPart> = WirdPart.entries.toSet(),
    val pages: Int = 2,
    val startPage: Int = 1,
    val reminder: LocalTime = LocalTime.of(20, 0),
    val date: LocalDate = LocalDate.ofEpochDay(0),
    val done: Set<WirdPart> = emptySet(),
    /** Dernière page lue le jour [date] ; fixée à la fin de la lecture, même si [pages] change ensuite. */
    val readTo: Int? = null,
    val personal: List<PersonalWird> = emptyList(),
    /** Rappel des wirds personnels à faire après chaque prière. */
    val prayerReminder: Boolean = true,
) {
    val portion: IntRange
        get() = startPage..(readTo ?: minOf(startPage + pages - 1, PAGE_COUNT))

    val remaining: Set<WirdPart> get() = if (active) parts - done else emptySet()

    val dayPeriod: Long get() = PersonalWird.period(date)

    val remainingPersonal: List<PersonalWird>
        get() = if (active) personal.filter { !it.afterPrayer && !it.isDone(dayPeriod) } else emptyList()

    /** Faux quand il n'y a que des wirds à faire après les prières. */
    val hasDaily: Boolean get() = active && (parts.isNotEmpty() || personal.any { !it.afterPrayer })

    val isDayDone: Boolean get() = remaining.isEmpty() && remainingPersonal.isEmpty()

    fun remainingAfter(prayer: Instant): List<PersonalWird> =
        if (active) personal.filter { it.afterPrayer && !it.isDone(PersonalWird.period(prayer)) } else emptyList()

    /** Un nouveau jour avance dans le Coran seulement si la portion précédente a été lue. */
    fun on(today: LocalDate): Wird = when {
        today == date -> this
        readTo == null -> copy(date = today, done = emptySet())
        else -> copy(date = today, done = emptySet(), startPage = readTo % PAGE_COUNT + 1, readTo = null)
    }

    fun mark(part: WirdPart, finished: Boolean): Wird {
        val next = copy(done = if (finished) done + part else done - part)
        return if (part == WirdPart.QURAN) next.copy(readTo = if (finished) portion.last else null) else next
    }

    fun finish(): Wird = remaining.fold(finish(remainingPersonal, dayPeriod)) { wird, part ->
        wird.mark(part, finished = true)
    }

    fun finishAfter(prayer: Instant): Wird = finish(remainingAfter(prayer), PersonalWird.period(prayer))

    private fun finish(items: List<PersonalWird>, period: Long): Wird =
        items.fold(this) { wird, item -> wird.recite(item.id, period, item.count) }

    fun startAt(page: Int): Wird =
        if (page == startPage) this else copy(startPage = page, readTo = null, done = done - WirdPart.QURAN)

    /** Prochain rappel, ou `null` sans wird. Une fois tout terminé, le suivant est demain. */
    fun nextReminder(now: ZonedDateTime): ZonedDateTime? {
        if (!active) return null
        val today = now.toLocalDate()
        val time = today.atTime(reminder).atZone(now.zone)
        val stillToday = time > now && !on(today).isDayDone
        return if (stillToday) time else today.plusDays(1).atTime(reminder).atZone(now.zone)
    }
}

/** Versets du Coran qui contiennent une invocation, cités en entier. */
data class Dua(val surah: Int, val ayahs: IntRange)

val DUAS = listOf(
    Dua(2, 201..201), Dua(2, 250..250), Dua(2, 286..286), Dua(3, 8..8), Dua(3, 16..16),
    Dua(3, 53..53), Dua(3, 147..147), Dua(3, 191..194), Dua(7, 23..23), Dua(10, 85..86),
    Dua(11, 47..47), Dua(14, 40..41), Dua(17, 24..24), Dua(17, 80..80), Dua(18, 10..10),
    Dua(20, 25..28), Dua(20, 114..114), Dua(21, 83..83), Dua(21, 87..87), Dua(21, 89..89),
    Dua(23, 97..98), Dua(23, 118..118), Dua(25, 65..66), Dua(25, 74..74), Dua(26, 83..85),
    Dua(27, 19..19), Dua(28, 24..24), Dua(59, 10..10), Dua(66, 8..8), Dua(71, 28..28),
)

fun duaOf(date: LocalDate): Dua = DUAS[Math.floorMod(date.toEpochDay(), DUAS.size)]

fun Quran.ayahs(dua: Dua): List<Ayah> = pages.asSequence()
    .flatMap { it.passages }
    .filter { it.surah.number == dua.surah }
    .flatMap { it.ayahs }
    .filter { it.number in dua.ayahs }
    .toList()
