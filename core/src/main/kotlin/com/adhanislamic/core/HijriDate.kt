package com.adhanislamic.core

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

/** Date hégirienne ; [month] va de 1 (mouharram) à 12 (dhou al-hijja). */
data class HijriDate(val year: Int, val month: Int, val day: Int) {
    companion object {
        /** Débuts de mois du calendrier algérien 1448 qui s'écartent parfois d'Umm al-Qura. */
        private val algerianMonths = listOf(
            LocalDate.of(2026, 12, 11) to 7,
            LocalDate.of(2027, 1, 9) to 8,
            LocalDate.of(2027, 2, 8) to 9,
            LocalDate.of(2027, 3, 10) to 10,
            LocalDate.of(2027, 4, 8) to 11,
            LocalDate.of(2027, 5, 8) to 12,
        )
        private val algerianEnd = LocalDate.of(2027, 6, 6)

        fun of(date: LocalDate, offsetDays: Int = 0): HijriDate {
            val shifted = date.plusDays(offsetDays.toLong())
            if (shifted < algerianEnd) {
                algerianMonths.lastOrNull { it.first <= shifted }?.let { (start, month) ->
                    return HijriDate(1448, month, ChronoUnit.DAYS.between(start, shifted).toInt() + 1)
                }
            }
            val hijrah = HijrahDate.from(shifted)
            return HijriDate(
                hijrah.get(ChronoField.YEAR),
                hijrah.get(ChronoField.MONTH_OF_YEAR),
                hijrah.get(ChronoField.DAY_OF_MONTH),
            )
        }
    }
}
