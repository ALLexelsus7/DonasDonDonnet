package com.example.donasdondonnet.core.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

data class AmbientLightState(
    val lux: Float? = null,
    val isDark: Boolean = false,
    val isSensorAvailable: Boolean = false,
)

/**
 * Observes the device ambient light sensor (Lux) as a single shared StateFlow with
 * hysteresis and a sustained-duration timer so navigating screens or brief shadows
 * never cause theme flickering, while on-change hardware sensors still switch reliably.
 */
class AmbientLightObserver(
    context: Context,
    private val darkThresholdLux: Float = DEFAULT_DARK_THRESHOLD_LUX,
    private val lightThresholdLux: Float = DEFAULT_LIGHT_THRESHOLD_LUX,
    private val sustainedDurationMs: Long = DEFAULT_SUSTAINED_MS,
) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val lightSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val isAvailable: Boolean
        get() = lightSensor != null

    private val sharedState: StateFlow<AmbientLightState> = callbackFlow {
        val sensor = lightSensor
        if (sensor == null) {
            trySend(AmbientLightState(lux = null, isDark = false, isSensorAvailable = false))
            awaitClose { }
            return@callbackFlow
        }

        val stateLock = Any()
        var currentIsDark = false
        var latestLux: Float? = null
        var hasInitialReading = false
        var pendingTargetDark: Boolean? = null
        var pendingSwitchJob: Job? = null

        trySend(AmbientLightState(lux = null, isDark = false, isSensorAvailable = true))

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawLux = event.values.firstOrNull() ?: return
                val roundedLux = (rawLux * 10f).roundToInt() / 10f

                val stateToEmit: AmbientLightState
                synchronized(stateLock) {
                    latestLux = roundedLux

                    if (!hasInitialReading) {
                        hasInitialReading = true
                        currentIsDark = rawLux < darkThresholdLux
                        pendingTargetDark = null
                        pendingSwitchJob?.cancel()
                        pendingSwitchJob = null
                    } else {
                        val desiredDark: Boolean? = when {
                            (!currentIsDark) && rawLux < darkThresholdLux -> true
                            currentIsDark && rawLux > lightThresholdLux -> false
                            else -> null
                        }

                        if (desiredDark == null) {
                            pendingTargetDark = null
                            pendingSwitchJob?.cancel()
                            pendingSwitchJob = null
                        } else if (pendingTargetDark != desiredDark) {
                            pendingTargetDark = desiredDark
                            pendingSwitchJob?.cancel()
                            pendingSwitchJob = launch {
                                delay(sustainedDurationMs.milliseconds)
                                val updated = synchronized(stateLock) {
                                    if (pendingTargetDark == desiredDark) {
                                        currentIsDark = desiredDark
                                        pendingTargetDark = null
                                        AmbientLightState(
                                            lux = latestLux,
                                            isDark = currentIsDark,
                                            isSensorAvailable = true,
                                        )
                                    } else {
                                        null
                                    }
                                }
                                if (updated != null) {
                                    trySend(updated)
                                }
                            }
                        }
                    }

                    stateToEmit = AmbientLightState(
                        lux = roundedLux,
                        isDark = currentIsDark,
                        isSensorAvailable = true,
                    )
                }

                trySend(stateToEmit)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)

        awaitClose {
            synchronized(stateLock) {
                pendingSwitchJob?.cancel()
                pendingSwitchJob = null
            }
            sensorManager.unregisterListener(listener)
        }
    }
        .distinctUntilChanged()
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = 5_000L,
                replayExpirationMillis = Long.MAX_VALUE,
            ),
            initialValue = AmbientLightState(
                lux = null,
                isDark = false,
                isSensorAvailable = lightSensor != null,
            ),
        )

    fun observe(): StateFlow<AmbientLightState> = sharedState

    fun observeIsDark(fallbackDark: Boolean): Flow<Boolean> = sharedState
        .map { (lux, isDark, isSensorAvailable) ->
            if (isSensorAvailable && lux != null) isDark else fallbackDark
        }
        .distinctUntilChanged()

    companion object {
        const val DEFAULT_DARK_THRESHOLD_LUX = 12f
        const val DEFAULT_LIGHT_THRESHOLD_LUX = 40f
        const val DEFAULT_SUSTAINED_MS = 900L
    }
}
