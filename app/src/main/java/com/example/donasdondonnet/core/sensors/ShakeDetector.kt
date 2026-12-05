package com.example.donasdondonnet.core.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.sqrt

/**
 * Detects intentional device shakes using the accelerometer for "Shake to Surprise".
 * Unregisters automatically when the collecting coroutine is cancelled.
 */
class ShakeDetector(
    context: Context,
    private val gForceThreshold: Float = DEFAULT_G_FORCE_THRESHOLD,
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val isAvailable: Boolean
        get() = accelerometer != null

    fun observeShakes(): Flow<Unit> = callbackFlow {
        val sensor = accelerometer
        if (sensor == null) {
            close()
            return@callbackFlow
        }

        var lastShakeTimestampMs = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0] / SensorManager.GRAVITY_EARTH
                val y = event.values[1] / SensorManager.GRAVITY_EARTH
                val z = event.values[2] / SensorManager.GRAVITY_EARTH
                val gForce = sqrt(x * x + y * y + z * z)

                val now = SystemClock.elapsedRealtime()
                if (gForce >= gForceThreshold && now - lastShakeTimestampMs >= cooldownMs) {
                    lastShakeTimestampMs = now
                    trySend(Unit)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    companion object {
        const val DEFAULT_G_FORCE_THRESHOLD = 2.3f
        const val DEFAULT_COOLDOWN_MS = 1800L
    }
}
