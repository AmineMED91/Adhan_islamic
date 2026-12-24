package com.adhanislamic.core

import java.time.Instant
import java.time.ZoneId

data class PrayerEvent(val prayer: Prayer, val time: Instant)

class PrayerSchedule(
    private val place: Coordinates,
    private val zone: ZoneId,
    private val adjustments: Map<Prayer, Int> = emptyMap(),
) {
    fun on(date: java.time.LocalDate): PrayerTimes = PrayerCalculator.calculate(date, place, adjustments)

    /** Première prière strictement après [now] parmi [prayers], ou `null` si la liste est vide. */
    fun next(now: Instant, prayers: Collection<Prayer> = Prayer.withAdhan): PrayerEvent? =
        around(now, prayers).filter { it.time > now }.minByOrNull { it.time }

    /** Dernière prière commencée à l'instant [now] parmi [prayers], ou `null` si la liste est vide. */
    fun last(now: Instant, prayers: Collection<Prayer> = Prayer.withAdhan): PrayerEvent? =
        around(now, prayers).filter { it.time <= now }.maxByOrNull { it.time }

    /** Les jours voisins sont inclus : Isha peut tomber après minuit. */
    private fun around(now: Instant, prayers: Collection<Prayer>): List<PrayerEvent> {
        val today = now.atZone(zone).toLocalDate()
        return (-2L..2L).flatMap { offset ->
            val times = on(today.plusDays(offset))
            prayers.map { PrayerEvent(it, times[it]) }
        }
    }
}
