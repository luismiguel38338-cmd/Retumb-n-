package com.example.audio

import android.app.UiModeManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.example.model.OutputRouteCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveAudioRouteInfo(
    val category: OutputRouteCategory = OutputRouteCategory.SPEAKER,
    val deviceName: String = "Bocina del teléfono",
    val isBluetoothConnected: Boolean = false,
    val isWiredConnected: Boolean = false,
)

/**
 * Monitoriza salidas de audio activas (cable, Bluetooth, radio del carro, bocina),
 * pausa al desconectar audífonos/Bluetooth sin dejar escapar sonido por la bocina,
 * y notifica cambios de salida para Volumen que se recuerda.
 */
class AudioRoutingMonitor(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as UiModeManager

    private val _routeInfo = MutableStateFlow(readCurrentRouteInfo())
    val routeInfo: StateFlow<ActiveAudioRouteInfo> = _routeInfo.asStateFlow()

    @Volatile var pauseOnWiredUnplug: Boolean = true
    @Volatile var pauseOnBluetoothDisconnect: Boolean = true
    @Volatile var resumeOnReconnect: Boolean = false
    @Volatile var isPlayingProvider: () -> Boolean = { false }

    var onPauseRequested: ((String) -> Unit)? = null
    var onResumeRequested: ((String) -> Unit)? = null
    var onRouteCategoryChanged: ((OutputRouteCategory) -> Unit)? = null

    private var wasPlayingWhenExternalDisconnected = false
    private var lastCategory: OutputRouteCategory = _routeInfo.value.category
    private var registered = false

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            val prevCat = lastCategory
            val updated = readCurrentRouteInfo()
            _routeInfo.value = updated

            val addedExternal = addedDevices.orEmpty().any { isExternalAudioOutput(it) }
            if (updated.category != prevCat) {
                lastCategory = updated.category
                onRouteCategoryChanged?.invoke(updated.category)
            }
            if (addedExternal && wasPlayingWhenExternalDisconnected && resumeOnReconnect) {
                wasPlayingWhenExternalDisconnected = false
                onResumeRequested?.invoke("Reconectado a ${updated.deviceName}")
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            val removedWired = removedDevices.orEmpty().any { isWiredType(it.type) }
            val removedBt = removedDevices.orEmpty().any { isBluetoothType(it.type) }

            val prevCat = lastCategory
            val updated = readCurrentRouteInfo()
            _routeInfo.value = updated

            val currentlyPlaying = isPlayingProvider()
            if (removedWired && !updated.isWiredConnected && pauseOnWiredUnplug && currentlyPlaying) {
                wasPlayingWhenExternalDisconnected = true
                onPauseRequested?.invoke("Audífonos desconectados")
            } else if (removedBt && !updated.isBluetoothConnected && pauseOnBluetoothDisconnect && currentlyPlaying) {
                wasPlayingWhenExternalDisconnected = true
                onPauseRequested?.invoke("Bluetooth desconectado")
            }

            if (updated.category != prevCat) {
                lastCategory = updated.category
                onRouteCategoryChanged?.invoke(updated.category)
            }
        }
    }

    private val disconnectReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                AudioManager.ACTION_AUDIO_BECOMING_NOISY -> {
                    val info = readCurrentRouteInfo()
                    val shouldPause = pauseOnWiredUnplug || pauseOnBluetoothDisconnect
                    if (shouldPause && isPlayingProvider()) {
                        wasPlayingWhenExternalDisconnected = true
                        onPauseRequested?.invoke("Salida de audio desconectada")
                    }
                    _routeInfo.value = info
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val updated = readCurrentRouteInfo()
                    _routeInfo.value = updated
                    if (pauseOnBluetoothDisconnect && !updated.isBluetoothConnected && isPlayingProvider()) {
                        wasPlayingWhenExternalDisconnected = true
                        onPauseRequested?.invoke("Bluetooth desconectado")
                    }
                }
            }
        }
    }

    fun start() {
        if (registered) return
        registered = true
        _routeInfo.value = readCurrentRouteInfo().also { lastCategory = it.category }
        audioManager.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
        val filter = IntentFilter().apply {
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(disconnectReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(disconnectReceiver, filter)
        }
    }

    fun stop() {
        if (!registered) return
        registered = false
        runCatching { audioManager.unregisterAudioDeviceCallback(deviceCallback) }
        runCatching { context.unregisterReceiver(disconnectReceiver) }
    }

    fun refreshNow(): ActiveAudioRouteInfo {
        val info = readCurrentRouteInfo()
        _routeInfo.value = info
        return info
    }

    private fun readCurrentRouteInfo(): ActiveAudioRouteInfo {
        val outputs = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrDefault(emptyArray())
        val wired = outputs.firstOrNull { isWiredType(it.type) }
        val bt = outputs.firstOrNull { isBluetoothType(it.type) }

        val inCarMode = runCatching {
            uiModeManager.currentModeType == Configuration.UI_MODE_TYPE_CAR
        }.getOrDefault(false)
        return when {
            wired != null -> {
                val label = wired.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Audífonos de cable"
                ActiveAudioRouteInfo(
                    category = OutputRouteCategory.WIRED_HEADPHONES,
                    deviceName = label,
                    isBluetoothConnected = bt != null,
                    isWiredConnected = true,
                )
            }
            bt != null -> {
                val label = bt.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth"
                val isCarBt = inCarMode || looksLikeCarRadio(label)
                ActiveAudioRouteInfo(
                    category = if (isCarBt) OutputRouteCategory.CAR_BLUETOOTH else OutputRouteCategory.BLUETOOTH_AUDIO,
                    deviceName = label,
                    isBluetoothConnected = true,
                    isWiredConnected = false,
                )
            }
            else -> ActiveAudioRouteInfo(
                category = OutputRouteCategory.SPEAKER,
                deviceName = "Bocina del teléfono",
                isBluetoothConnected = false,
                isWiredConnected = false,
            )
        }
    }

    private fun looksLikeCarRadio(name: String): Boolean {
        val n = name.lowercase()
        val keywords = listOf(
            "car", "auto", "radio", "carro", "pioneer", "kenwood",
            "alpine", "sony", "jvc", "sync", "uconnect", "carplay",
            "toyota", "honda", "kia", "hyundai", "chevrolet", "ford", "planta"
        )
        return keywords.any { n.contains(it) }
    }

    private fun isWiredType(type: Int): Boolean {
        return type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
            type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            type == AudioDeviceInfo.TYPE_USB_HEADSET ||
            type == AudioDeviceInfo.TYPE_AUX_LINE
    }

    private fun isBluetoothType(type: Int): Boolean {
        return type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && type == AudioDeviceInfo.TYPE_BLE_HEADSET)
    }

    private fun isExternalAudioOutput(info: AudioDeviceInfo): Boolean {
        return isWiredType(info.type) || isBluetoothType(info.type)
    }
}
