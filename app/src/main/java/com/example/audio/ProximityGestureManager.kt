package com.example.audio

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.model.TouchlessSensitivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Administrador unificado del sensor de proximidad del teléfono para:
 * 1) Control sin tocar (pasar la mano 1 vez = siguiente, 2 veces = anterior)
 * 2) Modo bolsillo (bloqueo automático tras ~1.2s cubierto mientras suena la música)
 */
class ProximityGestureManager(context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val proximitySensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val hasProximitySensor: Boolean = proximitySensor != null

    private var touchlessNextEnabled = false
    private var touchlessPrevEnabled = false
    private var touchlessSensitivity = TouchlessSensitivity.MEDIUM
    private var pocketModeEnabled = false
    private var isPlayingNow = false
    private var isRegistered = false

    private var nearStartedAtMs = 0L
    private var isCurrentlyNear = false
    private var waveCount = 0
    private var waveDispatchJob: Job? = null
    private var pocketHoldJob: Job? = null

    private val _isPocketLocked = MutableStateFlow(false)
    val isPocketLocked: StateFlow<Boolean> = _isPocketLocked.asStateFlow()

    private val _sensorNearFlow = MutableStateFlow(false)
    val sensorNearFlow: StateFlow<Boolean> = _sensorNearFlow.asStateFlow()

    var onWaveNextCallback: (() -> Unit)? = null
    var onWavePrevCallback: (() -> Unit)? = null

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val sensor = proximitySensor ?: return
            val threshold = sensor.maximumRange.coerceAtMost(5f)
            val near = event.values.firstOrNull()?.let { it < threshold } ?: false
            if (near == isCurrentlyNear) return
            isCurrentlyNear = near
            _sensorNearFlow.value = near

            val now = System.currentTimeMillis()
            if (near) {
                nearStartedAtMs = now
                // Iniciar conteo continuo para Modo bolsillo si está sonando
                pocketHoldJob?.cancel()
                if (pocketModeEnabled && isPlayingNow) {
                    pocketHoldJob = scope.launch {
                        delay(1150L)
                        if (isCurrentlyNear && pocketModeEnabled && isPlayingNow) {
                            _isPocketLocked.value = true
                            waveCount = 0
                            waveDispatchJob?.cancel()
                        }
                    }
                }
            } else {
                pocketHoldJob?.cancel()
                if (_isPocketLocked.value) {
                    // Al sacarlo del bolsillo o descubrir el sensor se desbloquea automáticamente
                    _isPocketLocked.value = false
                    nearStartedAtMs = 0L
                    return
                }
                // Evaluar pasada de mano rápida (Control sin tocar)
                val coveredDuration = now - nearStartedAtMs
                val maxWaveMs = when (touchlessSensitivity) {
                    TouchlessSensitivity.LOW -> 480L
                    TouchlessSensitivity.MEDIUM -> 650L
                    TouchlessSensitivity.HIGH -> 850L
                }
                if (coveredDuration in 25L..maxWaveMs && (touchlessNextEnabled || touchlessPrevEnabled)) {
                    waveCount++
                    waveDispatchJob?.cancel()
                    if (waveCount >= 2 && touchlessPrevEnabled) {
                        waveCount = 0
                        onWavePrevCallback?.invoke()
                    } else {
                        val windowMs = when (touchlessSensitivity) {
                            TouchlessSensitivity.LOW -> 420L
                            TouchlessSensitivity.MEDIUM -> 600L
                            TouchlessSensitivity.HIGH -> 780L
                        }
                        waveDispatchJob = scope.launch {
                            delay(windowMs)
                            val count = waveCount
                            waveCount = 0
                            if (count >= 2 && touchlessPrevEnabled) {
                                onWavePrevCallback?.invoke()
                            } else if (count == 1 && touchlessNextEnabled) {
                                onWaveNextCallback?.invoke()
                            }
                        }
                    }
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun updateConfiguration(
        nextEnabled: Boolean,
        prevEnabled: Boolean,
        sensitivity: TouchlessSensitivity,
        pocketEnabled: Boolean,
        isPlaying: Boolean,
    ) {
        touchlessNextEnabled = nextEnabled
        touchlessPrevEnabled = prevEnabled
        touchlessSensitivity = sensitivity
        pocketModeEnabled = pocketEnabled
        isPlayingNow = isPlaying

        if (!pocketEnabled || !isPlaying) {
            pocketHoldJob?.cancel()
            if (!pocketEnabled) _isPocketLocked.value = false
        }

        val shouldListen = hasProximitySensor && (nextEnabled || prevEnabled || pocketEnabled)
        if (shouldListen && !isRegistered) {
            sensorManager.registerListener(listener, proximitySensor, SensorManager.SENSOR_DELAY_UI)
            isRegistered = true
        } else if (!shouldListen && isRegistered) {
            sensorManager.unregisterListener(listener)
            isRegistered = false
            isCurrentlyNear = false
            _sensorNearFlow.value = false
            _isPocketLocked.value = false
            waveCount = 0
            waveDispatchJob?.cancel()
            pocketHoldJob?.cancel()
        }
    }

    fun dismissPocketLockManually() {
        pocketHoldJob?.cancel()
        _isPocketLocked.value = false
    }

    fun release() {
        if (isRegistered) {
            sensorManager.unregisterListener(listener)
            isRegistered = false
        }
        waveDispatchJob?.cancel()
        pocketHoldJob?.cancel()
    }
}
