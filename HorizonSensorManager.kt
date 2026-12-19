package com.example.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.atan2

data class HorizonReading(
    val rollDegrees: Float = 0f,
    val isLevel: Boolean = true,
    val isSensorAvailable: Boolean = false
)

/**
 * Lightweight accelerometer-based horizon tilt listener with low-pass smoothing.
 */
class HorizonSensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val isAvailable: Boolean get() = sensor != null

    private var smoothedRoll = 0f
    private var listener: ((HorizonReading) -> Unit)? = null

    fun start(onReading: (HorizonReading) -> Unit) {
        listener = onReading
        val s = sensor ?: run {
            onReading(HorizonReading(0f, isLevel = true, isSensorAvailable = false))
            return
        }
        sensorManager.registerListener(this, s, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        listener = null
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        // Compute deviation from nearest 90-degree orientation axis so both portrait & landscape work.
        val rawAngle = Math.toDegrees(atan2(x.toDouble(), y.toDouble())).toFloat()
        val rollRelative = when {
            rawAngle in -45f..45f -> rawAngle
            rawAngle in 45f..135f -> rawAngle - 90f
            rawAngle in -135f..-45f -> rawAngle + 90f
            rawAngle > 135f -> rawAngle - 180f
            else -> rawAngle + 180f
        }
        smoothedRoll = smoothedRoll * 0.80f + rollRelative * 0.20f
        val level = abs(smoothedRoll) <= 1.5f
        listener?.invoke(
            HorizonReading(
                rollDegrees = smoothedRoll,
                isLevel = level,
                isSensorAvailable = true
            )
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
