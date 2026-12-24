package com.adhanislamic.core

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

object Qibla {
    private val kaaba = Coordinates(21.4225, 39.8262)

    /** Direction de la Kaaba par le plus court chemin, en degrés depuis le nord géographique vers l'est. */
    fun bearing(from: Coordinates): Double {
        val latitude = Math.toRadians(from.latitude)
        val delta = Math.toRadians(kaaba.longitude - from.longitude)
        val x = cos(latitude) * tan(Math.toRadians(kaaba.latitude)) - sin(latitude) * cos(delta)
        return (Math.toDegrees(atan2(sin(delta), x)) + 360) % 360
    }

    /** Angle à tourner pour passer de [heading] à [target], entre -180 (à gauche) et 180 (à droite). */
    fun turn(heading: Double, target: Double): Double = (target - heading).mod(360.0).let { if (it > 180) it - 360 else it }
}
