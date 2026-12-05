package com.example.audio

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class ShakeDetectorManager(
    context: Context,
    private val onSingleShake: () -> Unit,
    private val onDoubleShake: () -> Unit,
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var isRegistered = false
    private var sensitivity: Float = 0.65f // 0.2 (hard shake) .. 1.0 (light shake)

    private var lastShakePeakMs = 0L
    private var pendingShakeCount = 0
    private var resolveShakeJob: Job? = null

    fun updateState(active: Boolean, sensitivityValue: Float) {
        sensitivity = sensitivityValue.coerceIn(0.15f, 1.0f)
        if (active && !isRegistered && accelerometer != null) {
            sensorManager?.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
            isRegistered = true
        } else if (!active && isRegistered) {
            unregister()
        }
    }

    fun unregister() {
        resolveShakeJob?.cancel()
        pendingShakeCount = 0
        if (isRegistered) {
            sensorManager?.unregisterListener(this)
            isRegistered = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0] / SensorManager.GRAVITY_EARTH
        val y = event.values[1] / SensorManager.GRAVITY_EARTH
        val z = event.values[2] / SensorManager.GRAVITY_EARTH
        val gForce = sqrt(x * x + y * y + z * z)

        // Higher sensitivity -> lower gForce threshold (from ~2.7g down to ~1.55g)
        val threshold = 2.85f - (sensitivity * 1.30f)
        val now = System.currentTimeMillis()
        if (gForce >= threshold && (now - lastShakePeakMs) > 220L) {
            lastShakePeakMs = now
            pendingShakeCount++
            resolveShakeJob?.cancel()
            resolveShakeJob = scope.launch {
                delay(420L)
                val count = pendingShakeCount
                pendingShakeCount = 0
                if (count >= 2) {
                    onDoubleShake()
                } else if (count == 1) {
                    onSingleShake()
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
