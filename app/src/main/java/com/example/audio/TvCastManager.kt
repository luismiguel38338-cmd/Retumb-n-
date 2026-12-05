package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.provider.Settings
import androidx.mediarouter.media.MediaControlIntent
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.example.model.AudioOutputDevice
import com.example.model.TvCastDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TvCastManager(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mediaRouter = runCatching { MediaRouter.getInstance(context) }.getOrNull()

    private val _audioOutputs = MutableStateFlow<List<AudioOutputDevice>>(emptyList())
    val audioOutputs: StateFlow<List<AudioOutputDevice>> = _audioOutputs.asStateFlow()

    private val _tvDevices = MutableStateFlow<List<TvCastDevice>>(emptyList())
    val tvDevices: StateFlow<List<TvCastDevice>> = _tvDevices.asStateFlow()

    private val _activeAudioSummary = MutableStateFlow("Altavoz del teléfono")
    val activeAudioSummary: StateFlow<String> = _activeAudioSummary.asStateFlow()

    private val routeSelector = MediaRouteSelector.Builder()
        .addControlCategory(MediaControlIntent.CATEGORY_LIVE_AUDIO)
        .addControlCategory(MediaControlIntent.CATEGORY_REMOTE_PLAYBACK)
        .build()

    private val routerCallback = object : MediaRouter.Callback() {
        override fun onRouteAdded(router: MediaRouter, route: MediaRouter.RouteInfo) = refreshRoutes()
        override fun onRouteRemoved(router: MediaRouter, route: MediaRouter.RouteInfo) = refreshRoutes()
        override fun onRouteChanged(router: MediaRouter, route: MediaRouter.RouteInfo) = refreshRoutes()
        override fun onRouteSelected(router: MediaRouter, route: MediaRouter.RouteInfo, reason: Int) = refreshRoutes()
    }

    fun startDiscovery() {
        runCatching {
            mediaRouter?.addCallback(
                routeSelector,
                routerCallback,
                MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY,
            )
        }
        refreshRoutes()
    }

    fun stopDiscovery() {
        runCatching {
            mediaRouter?.removeCallback(routerCallback)
        }
    }

    fun refreshRoutes() {
        val outs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val mappedOutputs = mutableListOf<AudioOutputDevice>()
        var summary = "Altavoz del teléfono"

        val selectedRouteName = mediaRouter?.selectedRoute?.name?.toString()
        val hasBt = outs.any {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }
        val hasWired = outs.any {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_AUX_LINE
        }

        outs.filter {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER ||
                it.type == AudioDeviceInfo.TYPE_HDMI
        }.distinctBy { it.type to it.productName?.toString() }
            .forEach { info ->
                val isBt = info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    info.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
                val label = when (info.type) {
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_BLE_SPEAKER ->
                        info.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Radio del carro / Bluetooth"
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    AudioDeviceInfo.TYPE_WIRED_HEADSET,
                    AudioDeviceInfo.TYPE_USB_HEADSET -> "Audífonos / Auxiliar"
                    AudioDeviceInfo.TYPE_HDMI -> "Salida HDMI / TV"
                    else -> "Altavoz del teléfono"
                }
                val isActive = when {
                    hasBt -> isBt
                    hasWired -> !isBt && info.type != AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                    else -> info.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                }
                if (isActive) {
                    summary = label
                }
                mappedOutputs.add(
                    AudioOutputDevice(
                        id = info.id,
                        name = label,
                        subtitle = if (isActive) "Conectado • Activo" else "Disponible",
                        isBluetooth = isBt,
                        isActive = isActive,
                    )
                )
            }

        if (mappedOutputs.isEmpty()) {
            mappedOutputs.add(
                AudioOutputDevice(
                    id = 0,
                    name = "Altavoz del teléfono",
                    subtitle = "Conectado • Activo",
                    isBluetooth = false,
                    isActive = true,
                )
            )
        }
        _audioOutputs.value = mappedOutputs
        _activeAudioSummary.value = selectedRouteName?.takeIf { hasBt || it.isNotBlank() } ?: summary

        val routes = mediaRouter?.routes.orEmpty()
        val selectedId = mediaRouter?.selectedRoute?.id
        val tvMapped = routes.filter { !it.isDefault }.map { r ->
            TvCastDevice(
                id = r.id,
                name = r.name?.toString() ?: "Dispositivo multimedia",
                subtitle = when {
                    r.id == selectedId -> "Conectado • Activo ahora"
                    r.isConnecting -> "Conectando…"
                    else -> r.description?.toString()?.takeIf { it.isNotBlank() } ?: "Disponible en red / audio"
                },
                isConnected = r.id == selectedId,
                isWifiRemote = !r.isDeviceSpeaker,
            )
        }
        _tvDevices.value = tvMapped
    }

    fun selectTvRoute(routeId: String): Boolean {
        val router = mediaRouter ?: return false
        val route = router.routes.firstOrNull { it.id == routeId } ?: return false
        return runCatching {
            router.selectRoute(route)
            refreshRoutes()
            true
        }.getOrDefault(false)
    }

    fun openBluetoothSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openCastSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_CAST_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SOUND_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }
}
