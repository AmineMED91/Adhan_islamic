package com.adhanislamic.core

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerCalculatorTest {
    private val algiers = ZoneId.of("Africa/Algiers")

    private fun assertTimes(city: String, date: String, expected: String, tolerance: Int = 0) {
        val wilaya = Wilayas.all.first { it.french == city }
        val times = PrayerCalculator.calculate(LocalDate.parse(date), wilaya.place)
        expected.split(" ").zip(Prayer.entries).forEach { (time, prayer) ->
            val actual = times[prayer].atZone(algiers).toLocalTime()
            val gap = abs(Duration.between(LocalTime.parse(time), actual).toMinutes())
            assertTrue("$city $date $prayer : attendu $time, calculé $actual", gap <= tolerance)
        }
    }

    @Test
    fun `identique au calendrier du ministere`() {
        assertTimes("Alger", "2026-06-16", "03:37 05:29 12:49 16:41 20:12 21:53")
        assertTimes("Alger", "2027-02-08", "06:17 07:44 13:02 15:58 18:24 19:44")
        assertTimes("Alger", "2027-03-09", "05:43 07:08 12:59 16:18 18:53 20:11")
        assertTimes("Djelfa", "2026-12-24", "06:22 07:52 12:47 15:24 17:45 19:07")
        assertTimes("Adrar", "2027-01-08", "06:31 07:54 13:08 16:03 18:26 19:41")
    }

    @Test
    fun `a une minute pres quand l'arrondi differe`() {
        assertTimes("Alger", "2026-12-24", "06:26 07:59 12:48 15:19 17:40 19:05", tolerance = 1)
        assertTimes("Adrar", "2026-12-24", "06:26 07:50 13:01 15:54 18:15 19:31", tolerance = 1)
    }

    @Test
    fun `les horaires se suivent toute l'annee dans chaque wilaya`() {
        for (wilaya in Wilayas.all) {
            for (day in 0L until 365L) {
                val times = PrayerCalculator.calculate(LocalDate.of(2027, 1, 1).plusDays(day), wilaya.place)
                val ordered = Prayer.entries.map { times[it] }
                assertEquals("${wilaya.french} jour $day", ordered.sorted(), ordered)
            }
        }
    }

    @Test
    fun `les corrections decalent l'horaire`() {
        val date = LocalDate.of(2027, 2, 8)
        val base = PrayerCalculator.calculate(date, Wilayas.algiers.place)
        val moved = PrayerCalculator.calculate(date, Wilayas.algiers.place, mapOf(Prayer.FAJR to -4))
        assertEquals(Duration.ofMinutes(-4), Duration.between(base[Prayer.FAJR], moved[Prayer.FAJR]))
        assertEquals(base[Prayer.ISHA], moved[Prayer.ISHA])
    }

    @Test
    fun `un horaire existe meme sans nuit complete`() {
        val stockholm = Coordinates(59.33, 18.07)
        val times = PrayerCalculator.calculate(LocalDate.of(2027, 6, 21), stockholm)
        assertTrue(times[Prayer.FAJR] < times[Prayer.SUNRISE])
        assertTrue(times[Prayer.ISHA] > times[Prayer.SUNRISE])
    }

    @Test
    fun `la prochaine priere apres Isha est le Fajr du lendemain`() {
        val schedule = PrayerSchedule(Wilayas.algiers.place, algiers)
        val next = schedule.next(Instant.parse("2027-02-08T21:00:00Z"))!!
        assertEquals(Prayer.FAJR, next.prayer)
        assertEquals(LocalDate.of(2027, 2, 9), next.time.atZone(algiers).toLocalDate())
    }

    @Test
    fun `une priere qui commence n'est plus la prochaine`() {
        val schedule = PrayerSchedule(Wilayas.algiers.place, algiers)
        val fajr = schedule.on(LocalDate.of(2027, 2, 8))[Prayer.FAJR]
        assertEquals(Prayer.DHUHR, schedule.next(fajr)!!.prayer)
        assertNull(schedule.next(fajr, emptyList()))
    }

    @Test
    fun `la derniere priere commencee peut dater de la veille`() {
        val schedule = PrayerSchedule(Wilayas.algiers.place, algiers)
        val times = schedule.on(LocalDate.parse("2027-02-08"))
        val beforeFajr = times[Prayer.FAJR].minusSeconds(1)
        assertEquals(Prayer.ISHA, schedule.last(beforeFajr)?.prayer)
        assertEquals(Prayer.FAJR, schedule.last(times[Prayer.FAJR])?.prayer)
        assertEquals(times[Prayer.ASR], schedule.last(times[Prayer.ISHA], listOf(Prayer.ASR))?.time)
        assertNull(schedule.last(beforeFajr, emptyList()))
    }

    @Test
    fun `dates hegiriennes du calendrier algerien`() {
        assertEquals(HijriDate(1448, 7, 14), HijriDate.of(LocalDate.of(2026, 12, 24)))
        assertEquals(HijriDate(1448, 9, 1), HijriDate.of(LocalDate.of(2027, 2, 8)))
        assertEquals(HijriDate(1448, 9, 30), HijriDate.of(LocalDate.of(2027, 3, 9)))
        assertEquals(HijriDate(1448, 7, 13), HijriDate.of(LocalDate.of(2026, 12, 24), offsetDays = -1))
    }

    @Test
    fun `wilaya la plus proche`() {
        assertEquals("Blida", Wilayas.nearest(Coordinates(36.48, 2.83))?.french)
        assertNull(Wilayas.nearest(Coordinates(48.85, 2.35)))
    }
}
