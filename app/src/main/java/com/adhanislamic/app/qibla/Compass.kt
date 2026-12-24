package com.adhanislamic.app.qibla

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import com.adhanislamic.core.Coordinates
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/** [heading] : direction du haut de l'écran, en degrés depuis le nord géographique vers l'est. */
data class CompassReading(val heading: Double, val reliable: Boolean)

class Compass(context: Context) {
    private val sensors = context.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        ?: sensors.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)

    val available: Boolean get() = sensor != null

    /** [displayRotation] est l'une des constantes `Surface.ROTATION_*`. */
    fun readings(place: Coordinates, displayRotation: Int): Flow<CompassReading> = callbackFlow {
        // L'aiguille suit le nord magnétique ; la qibla se mesure depuis le nord géographique.
        val declination = GeomagneticField(
            place.latitude.toFloat(), place.longitude.toFloat(), 0f, System.currentTimeMillis(),
        ).declination
        val listener = object : SensorEventListener {
            private val rotation = FloatArray(9)
            private val orientation = FloatArray(3)
            private var reliable = true

            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotation, event.values)
                SensorManager.getOrientation(rotation, orientation)
                val heading = Math.toDegrees(orientation[0].toDouble()) + declination + degrees(displayRotation)
                trySend(CompassReading(heading.mod(360.0), reliable))
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                reliable = accuracy > SensorManager.SENSOR_STATUS_ACCURACY_LOW
            }
        }
        sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { sensors.unregisterListener(listener) }
    }.conflate()

    private fun degrees(displayRotation: Int) = when (displayRotation) {
        Surface.ROTATION_90 -> 90
        Surface.ROTATION_180 -> 180
        Surface.ROTATION_270 -> 270
        else -> 0
    }
}
