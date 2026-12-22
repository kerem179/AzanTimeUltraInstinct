package com.example.azantimeultrainstinct.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

class QiblaCompassManager(context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun getAzimuthFlow(): Flow<Float> = callbackFlow {
        val rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magneticSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        // Pre-allocate arrays once to avoid GC churn on every sensor tick
        val rotationMatrix = FloatArray(9)
        val inclinationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false

        var smoothedAzimuth = Float.NaN
        var lastEmitted = Float.NaN

        fun emitFiltered(rawDegrees: Float) {
            val normalized = (rawDegrees + 360f) % 360f
            if (smoothedAzimuth.isNaN()) {
                smoothedAzimuth = normalized
            } else {
                // Smooth shortest angular path (handles 359° -> 0° wrap cleanly)
                val delta = shortestAngleDelta(smoothedAzimuth, normalized)
                smoothedAzimuth = (smoothedAzimuth + delta * SMOOTHING_ALPHA + 360f) % 360f
            }

            if (lastEmitted.isNaN() || abs(shortestAngleDelta(lastEmitted, smoothedAzimuth)) >= MIN_EMIT_DELTA_DEG) {
                lastEmitted = smoothedAzimuth
                trySend(smoothedAzimuth)
            }
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    emitFiltered(Math.toDegrees(orientation[0].toDouble()).toFloat())
                } else {
                    if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasGeomagnetic = true
                    }
                    if (hasGravity && hasGeomagnetic &&
                        SensorManager.getRotationMatrix(rotationMatrix, inclinationMatrix, gravity, geomagnetic)
                    ) {
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        emitFiltered(Math.toDegrees(orientation[0].toDouble()).toFloat())
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (rotationVectorSensor != null) {
            sensorManager.registerListener(listener, rotationVectorSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            gravitySensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            magneticSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }.conflate()

    private fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
        var delta = (toDeg - fromDeg) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return delta
    }

    companion object {
        private const val SMOOTHING_ALPHA = 0.22f
        private const val MIN_EMIT_DELTA_DEG = 0.5f

        const val MECCA_LATITUDE = 21.422487
        const val MECCA_LONGITUDE = 39.826206

        fun calculateQiblaBearing(userLat: Double, userLon: Double): Float {
            val meccaLatRad = Math.toRadians(MECCA_LATITUDE)
            val meccaLonRad = Math.toRadians(MECCA_LONGITUDE)
            val userLatRad = Math.toRadians(userLat)
            val userLonRad = Math.toRadians(userLon)

            val dLon = meccaLonRad - userLonRad

            val y = sin(dLon)
            val x = cos(userLatRad) * tan(meccaLatRad) - sin(userLatRad) * cos(dLon)

            val qiblaRad = atan2(y, x)
            val qiblaDeg = Math.toDegrees(qiblaRad)
            return ((qiblaDeg + 360) % 360).toFloat()
        }

        fun calculateDistanceToMecca(userLat: Double, userLon: Double): Int {
            val earthRadiusKm = 6371.0
            val dLat = Math.toRadians(MECCA_LATITUDE - userLat)
            val dLon = Math.toRadians(MECCA_LONGITUDE - userLon)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(userLat)) * cos(Math.toRadians(MECCA_LATITUDE)) *
                sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1.0 - a))
            return (earthRadiusKm * c).toInt()
        }
    }
}
