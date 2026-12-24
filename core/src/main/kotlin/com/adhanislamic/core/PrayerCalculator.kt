package com.adhanislamic.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.JulianFields
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

enum class Prayer {
    FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA;

    /** Le lever du soleil est affiché, mais il n'a pas d'adhan. */
    val hasAdhan: Boolean get() = this != SUNRISE

    companion object {
        val withAdhan = entries.filter { it.hasAdhan }
    }
}

data class Coordinates(val latitude: Double, val longitude: Double)

class PrayerTimes(val date: LocalDate, private val times: Map<Prayer, Instant>) {
    operator fun get(prayer: Prayer): Instant = times.getValue(prayer)
}

/**
 * Horaires de prière selon la règle du calendrier algérien.
 *
 * La règle a été déduite du calendrier 1448 du ministère des Affaires religieuses : Fajr à 18°,
 * Isha à 17°, Asr à une longueur d'ombre, arrondi à la minute supérieure et Maghrib retardé de 3 minutes.
 */
object PrayerCalculator {
    private const val FAJR_ANGLE = 18.0
    private const val ISHA_ANGLE = 17.0

    /** Réfraction atmosphérique et demi-diamètre du soleil. */
    private const val HORIZON_ANGLE = 0.833
    private const val MAGHRIB_DELAY_MINUTES = 3
    private const val MINUTES_PER_DAY = 24 * 60.0

    /** Part de la nuit utilisée quand le soleil ne descend pas assez bas (hautes latitudes, l'été). */
    private const val NIGHT_FRACTION = 1.0 / 7

    fun calculate(
        date: LocalDate,
        place: Coordinates,
        adjustments: Map<Prayer, Int> = emptyMap(),
    ): PrayerTimes {
        val day = SolarDay(date, place)
        val sunrise = day.crossing(HORIZON_ANGLE, beforeNoon = true) ?: (day.noon() - MINUTES_PER_DAY / 2)
        val sunset = day.crossing(HORIZON_ANGLE, beforeNoon = false) ?: (day.noon() + MINUTES_PER_DAY / 2)
        val twilight = (MINUTES_PER_DAY - (sunset - sunrise)) * NIGHT_FRACTION

        val minutes = mapOf(
            Prayer.FAJR to (day.crossing(FAJR_ANGLE, beforeNoon = true) ?: (sunrise - twilight)),
            Prayer.SUNRISE to sunrise,
            Prayer.DHUHR to day.noon(),
            Prayer.ASR to day.asr(),
            Prayer.MAGHRIB to sunset,
            Prayer.ISHA to (day.crossing(ISHA_ANGLE, beforeNoon = false) ?: (sunset + twilight)),
        )
        val midnightUtc = date.atStartOfDay().toInstant(ZoneOffset.UTC)
        return PrayerTimes(
            date,
            minutes.mapValues { (prayer, minute) ->
                val delay = if (prayer == Prayer.MAGHRIB) MAGHRIB_DELAY_MINUTES else 0
                val total = ceil(minute).toLong() + delay + (adjustments[prayer] ?: 0)
                midnightUtc.plusSeconds(total * 60)
            },
        )
    }

    /** Position du soleil pendant une journée ; les heures sont en minutes depuis minuit UTC. */
    private class SolarDay(date: LocalDate, private val place: Coordinates) {
        private val julianMidnight = date.getLong(JulianFields.JULIAN_DAY) - 0.5
        private val latitude = Math.toRadians(place.latitude)

        fun noon(): Double = iterate { sun -> meridian(sun) }

        fun crossing(angle: Double, beforeNoon: Boolean): Double? =
            iterateOrNull { sun ->
                val arc = hourAngleMinutes(Math.toRadians(-angle), sun) ?: return@iterateOrNull null
                meridian(sun) + if (beforeNoon) -arc else arc
            }

        fun asr(): Double = iterate { sun ->
            val altitude = atan(1 / (1 + tan(abs(latitude - sun.declination))))
            meridian(sun) + (hourAngleMinutes(altitude, sun) ?: 0.0)
        }

        private fun meridian(sun: Sun) = 12 * 60 - place.longitude * 4 - sun.equationOfTime

        private fun hourAngleMinutes(altitude: Double, sun: Sun): Double? {
            val cosine = (sin(altitude) - sin(latitude) * sin(sun.declination)) /
                (cos(latitude) * cos(sun.declination))
            return if (cosine in -1.0..1.0) Math.toDegrees(acos(cosine)) * 4 else null
        }

        private fun iterate(next: (Sun) -> Double): Double = checkNotNull(iterateOrNull(next))

        /** Le soleil bouge pendant la journée : on recalcule sa position à l'heure trouvée. */
        private fun iterateOrNull(next: (Sun) -> Double?): Double? {
            var minute = 12 * 60.0
            repeat(5) { minute = next(Sun.at(julianMidnight + minute / MINUTES_PER_DAY)) ?: return null }
            return minute
        }
    }

    private class Sun(val declination: Double, val equationOfTime: Double) {
        companion object {
            /** Formules de basse précision de l'almanach astronomique (quelques secondes d'erreur). */
            fun at(julianDay: Double): Sun {
                val d = julianDay - 2451545.0
                val anomaly = Math.toRadians(357.52911 + 0.98560028 * d)
                val meanLongitude = 280.46646 + 0.98564736 * d
                val longitude = Math.toRadians(
                    meanLongitude + 1.914602 * sin(anomaly) + 0.019993 * sin(2 * anomaly) +
                        0.000289 * sin(3 * anomaly) - 0.00569,
                )
                val obliquity = Math.toRadians(23.439291 - 0.00000036 * d)
                val rightAscension = Math.toDegrees(atan2(cos(obliquity) * sin(longitude), cos(longitude)))
                val difference = (meanLongitude - 0.0057183 - rightAscension + 180).mod(360.0) - 180
                return Sun(asin(sin(obliquity) * sin(longitude)), difference * 4)
            }
        }
    }
}
