package com.example.azantimeultrainstinct.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

class QiblaCompassManager(context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun getAzimuthFlow(): Flow<Float> = callbackFlow {
        val rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

        val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magneticSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        var gravity: FloatArray? = null
        var geomagnetic: FloatArray? = null

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    val rotationMatrix = FloatArray(9)
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    val orientation = FloatArray(3)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    val azimuthInDegrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    val normalizedAzimuth = (azimuthInDegrees + 360) % 360
                    trySend(normalizedAzimuth)
                } else {
                    if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                        gravity = event.values.clone()
                    }
                    if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                        geomagnetic = event.values.clone()
                    }
                    if (gravity != null && geomagnetic != null) {
                        val R = FloatArray(9)
                        val I = FloatArray(9)
                        if (SensorManager.getRotationMatrix(R, I, gravity, geomagnetic)) {
                            val orientation = FloatArray(3)
                            SensorManager.getOrientation(R, orientation)
                            val azimuthInDegrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
                            val normalizedAzimuth = (azimuthInDegrees + 360) % 360
                            trySend(normalizedAzimuth)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (rotationVectorSensor != null) {
            sensorManager.registerListener(listener, rotationVectorSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            sensorManager.registerListener(listener, gravitySensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magneticSensor, SensorManager.SENSOR_DELAY_UI)
        }

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    companion object {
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
            val c = 2 * atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1.0 - a))
            return (earthRadiusKm * c).toInt()
        }
    }
}
