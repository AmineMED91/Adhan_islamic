package com.adhanislamic.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaTest {
    @Test
    fun `la direction correspond aux valeurs connues`() {
        assertEquals(118.99, Qibla.bearing(Coordinates(51.5074, -0.1278)), 0.1) // Londres
        assertEquals(58.48, Qibla.bearing(Coordinates(40.7128, -74.0060)), 0.1) // New York
        assertEquals(295.15, Qibla.bearing(Coordinates(-6.2088, 106.8456)), 0.1) // Jakarta
    }

    @Test
    fun `depuis toute l'Algerie la Kaaba est vers l'est`() {
        Wilayas.all.forEach {
            val bearing = Qibla.bearing(it.place)
            assertTrue("${it.french} : $bearing", bearing in 65.0..115.0)
        }
    }

    @Test
    fun `on tourne toujours par le plus court cote`() {
        assertEquals(20.0, Qibla.turn(350.0, 10.0), 1e-9)
        assertEquals(-20.0, Qibla.turn(10.0, 350.0), 1e-9)
        assertEquals(0.0, Qibla.turn(105.0, 105.0), 1e-9)
    }
}
