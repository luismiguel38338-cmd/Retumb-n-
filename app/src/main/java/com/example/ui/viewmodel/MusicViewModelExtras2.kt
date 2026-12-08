package com.example.ui.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.model.RtaMeasurementState
import com.example.model.EQ_MAX_DB
import com.example.model.EQ_MIN_DB
import com.example.model.EqPreset
import com.example.model.OutputRouteCategory
import com.example.model.SongCutterResult
import com.example.model.TouchlessSensitivity
import com.example.model.Track
import com.example.model.applySingleLiveKnobTo10Bands
import com.example.model.downsample31To10
import com.example.model.interpolate10To31
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Extensiones modulares del ViewModel para las 21 funciones nuevas de Prompt 7

// --- Modo PRO (31 bandas) y Mini EQ ---

fun MusicViewModel.setEqProMode(enabled: Boolean) {
    val cur = equalizerState.value
    val proBands = if (enabled && cur.proBandGainsDb.size != 31) {
        interpolate10To31(cur.bandGainsDb)
    } else cur.proBandGainsDb
    val classicBands = if (!enabled && cur.proBandGainsDb.size == 31) {
        downsample31To10(cur.proBandGainsDb)
    } else cur.bandGainsDb
    updateEqualizer(
        cur.copy(
            isProMode = enabled,
            bandGainsDb = classicBands,
            proBandGainsDb = proBands,
        ),
        fromUserAdjustment = false,
    )
}

fun MusicViewModel.updateProEqBand(index: Int, gainDb: Float) {
    val cur = equalizerState.value
    val clamped = gainDb.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
    val mutable = if (cur.proBandGainsDb.size == 31) {
        cur.proBandGainsDb.toMutableList()
    } else {
        interpolate10To31(cur.bandGainsDb).toMutableList()
    }
    if (index in mutable.indices) {
        mutable[index] = clamped
        updateEqualizer(
            cur.copy(
                enabled = true,
                isProMode = true,
                preset = EqPreset.CUSTOM,
                proBandGainsDb = mutable,
                bandGainsDb = downsample31To10(mutable),
            ),
            fromUserAdjustment = true,
        )
    }
}

fun MusicViewModel.updateMiniEqMacroBand(macroIndex: Int, gainDb: Float) {
    val cur = equalizerState.value
    val clamped = gainDb.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
    val updated10 = cur.bandGainsDb.toMutableList()
    val startIdx = (macroIndex * 2).coerceIn(0, 8)
    updated10[startIdx] = clamped
    updated10[startIdx + 1] = clamped
    updateEqualizer(
        cur.copy(
            enabled = true,
            preset = EqPreset.CUSTOM,
            bandGainsDb = updated10,
            proBandGainsDb = interpolate10To31(updated10),
        ),
        fromUserAdjustment = true,
    )
}

// --- EQ por canción y EQ automático por género ---

fun MusicViewModel.setPerSongEqEnabled(enabled: Boolean) {
    updateSettings(appSettings.value.copy(perSongEqEnabled = enabled))
}

fun MusicViewModel.saveCurrentEqForTrack(trackId: Long) {
    viewModelScope.launch {
        container.preferencesRepository.saveTrackEq(trackId, equalizerState.value.bandGainsDb)
        flashStereoMessage("EQ GUARDADO PARA ESTA CANCIÓN")
    }
}

fun MusicViewModel.removeSavedTrackEq(trackId: Long) {
    viewModelScope.launch { container.preferencesRepository.removeTrackEq(trackId) }
}

fun MusicViewModel.clearAllSavedTrackEq() {
    viewModelScope.launch { container.preferencesRepository.clearAllTrackEq() }
}

fun MusicViewModel.setAutoGenreEqEnabled(enabled: Boolean) {
    updateSettings(appSettings.value.copy(autoGenreEqEnabled = enabled))
}

fun MusicViewModel.setGenrePresetMapping(genre: String, presetNameOrNull: String?) {
    viewModelScope.launch { container.preferencesRepository.saveGenrePreset(genre, presetNameOrNull) }
}

fun MusicViewModel.resolveTrackGenreLabel(track: Track): String {
    return container.mediaStoreRepository.resolveEffectiveGenre(track)
}

// --- Quita la voz (Modo Pista) ---

fun MusicViewModel.setVocalRemoverEnabled(enabled: Boolean) {
    updateEffects(soundEffectsState.value.copy(vocalRemoverEnabled = enabled))
}

fun MusicViewModel.setVocalRemoverPercent(percent: Int) {
    val p = percent.coerceIn(0, 100)
    updateEffects(soundEffectsState.value.copy(vocalRemoverEnabled = p > 0, vocalRemoverPercent = p))
}

// --- Repetir A–B ---

fun MusicViewModel.markAbPointA() = container.playbackController.markAbPointA()
fun MusicViewModel.markAbPointB() = container.playbackController.markAbPointB()
fun MusicViewModel.setAbPoints(startMs: Long, endMs: Long) = container.playbackController.setAbPoints(startMs, endMs)
fun MusicViewModel.clearAbLoop() = container.playbackController.clearAbLoop()

// --- Temporizador para dormir mejorado ---

fun MusicViewModel.activateSleepTimer(minutes: Int, endOfTrack: Boolean, fadeOut: Boolean) {
    updateSettings(
        appSettings.value.copy(
            sleepTimerMinutes = minutes,
            sleepEndOfTrack = endOfTrack,
            sleepFadeOutVolume = fadeOut,
        )
    )
    container.playbackController.startSleepTimer(
        minutes = minutes,
        endOfTrack = endOfTrack,
        fadeOutVolume = fadeOut,
    )
}

fun MusicViewModel.cancelSleepTimerNow() {
    updateSettings(appSettings.value.copy(sleepTimerMinutes = 0, sleepEndOfTrack = false))
    container.playbackController.cancelSleepTimer()
}

// --- Control sin tocar, Desconexión, Volumen que se recuerda, Bolsillo y Audífonos ---

val MusicViewModel.hasProximitySensor: Boolean
    get() = container.proximityGestureManager.hasProximitySensor

fun MusicViewModel.setTouchlessNextEnabled(enabled: Boolean) {
    updateSettings(appSettings.value.copy(touchlessNextEnabled = enabled))
}

fun MusicViewModel.setTouchlessPrevEnabled(enabled: Boolean) {
    updateSettings(appSettings.value.copy(touchlessPrevEnabled = enabled))
}

fun MusicViewModel.setTouchlessSensitivity(sens: TouchlessSensitivity) {
    updateSettings(appSettings.value.copy(touchlessSensitivity = sens))
}

fun MusicViewModel.setPauseOnWiredUnplug(enabled: Boolean) {
    updateSettings(appSettings.value.copy(pauseOnWiredUnplug = enabled))
}

fun MusicViewModel.setPauseOnBluetoothDisconnect(enabled: Boolean) {
    updateSettings(appSettings.value.copy(pauseOnBluetoothDisconnect = enabled))
}

fun MusicViewModel.setResumeOnReconnect(enabled: Boolean) {
    updateSettings(appSettings.value.copy(resumeOnReconnect = enabled))
}

fun MusicViewModel.setAutoScanNewSongs(enabled: Boolean) {
    updateSettings(appSettings.value.copy(autoScanNewSongs = enabled))
}

fun MusicViewModel.acknowledgeAllNewSongs() {
    viewModelScope.launch { container.preferencesRepository.acknowledgeAllNewSongs() }
}

fun MusicViewModel.setRememberVolumePerOutput(enabled: Boolean) {
    updateSettings(appSettings.value.copy(rememberVolumePerOutput = enabled))
}

fun MusicViewModel.setOutputVolumePreset(category: OutputRouteCategory, percent: Int) {
    val safeMax = appSettings.value.safeVolumeLimitPercent
    val clamped = percent.coerceIn(5, safeMax)
    viewModelScope.launch { container.preferencesRepository.saveOutputVolume(category.name, clamped) }
    if (activeAudioRoute.value.category == category) {
        container.playbackController.setVolumeFraction(clamped / 100f)
    }
}

fun MusicViewModel.setHeadsetMultiTapEnabled(enabled: Boolean) {
    updateSettings(appSettings.value.copy(headsetMultiTapEnabled = enabled))
}

fun MusicViewModel.setPocketModeEnabled(enabled: Boolean) {
    updateSettings(appSettings.value.copy(pocketModeEnabled = enabled))
}

fun MusicViewModel.dismissPocketLock() {
    container.proximityGestureManager.dismissPocketLockManually()
}

fun MusicViewModel.setGenreFilter(genre: String) {
    updateSettings(appSettings.value.copy(genreFilter = genre))
}

// --- Analizador RTA y Micrófono en vivo ---

val MusicViewModel.rtaState: StateFlow<RtaMeasurementState>
    get() = container.rtaAndLiveMicEngine.rtaState

val MusicViewModel.liveMicActive: StateFlow<Boolean>
    get() = container.rtaAndLiveMicEngine.isMicActive

val MusicViewModel.liveMicHowlingWarning: StateFlow<Boolean>
    get() = container.rtaAndLiveMicEngine.howlingWarning

fun MusicViewModel.startRtaAnalyzer() {
    val cur = equalizerState.value
    val base31 = if (cur.proBandGainsDb.size == 31) cur.proBandGainsDb else interpolate10To31(cur.bandGainsDb)
    container.rtaAndLiveMicEngine.startRta(base31)
}

fun MusicViewModel.stopRtaAnalyzer() {
    container.rtaAndLiveMicEngine.stopRta()
}

fun MusicViewModel.applyRtaSuggestionToEqualizer() {
    val suggested = container.rtaAndLiveMicEngine.rtaState.value.suggestedProGains
    if (suggested.size != 31) return
    val cur = equalizerState.value
    updateEqualizer(
        cur.copy(
            enabled = true,
            isProMode = true,
            preset = EqPreset.CUSTOM,
            proBandGainsDb = suggested,
            bandGainsDb = downsample31To10(suggested),
        ),
        fromUserAdjustment = true,
    )
    flashStereoMessage("RTA APLICADO AL ECUALIZADOR PRO")
}

fun MusicViewModel.toggleLiveMic(): Boolean {
    return if (container.rtaAndLiveMicEngine.isMicActive.value) {
        container.rtaAndLiveMicEngine.stopLiveMic()
        false
    } else {
        container.playbackController.pauseIfPlaying()
        container.rtaAndLiveMicEngine.startLiveMic()
        true
    }
}

fun MusicViewModel.stopLiveMic() = container.rtaAndLiveMicEngine.stopLiveMic()
fun MusicViewModel.setLiveMicVolume(pct: Int) { container.rtaAndLiveMicEngine.micVolumePercent = pct.coerceIn(0, 100) }
fun MusicViewModel.setLiveMicEcho(pct: Int) { container.rtaAndLiveMicEngine.micEchoPercent = pct.coerceIn(0, 100) }
fun MusicViewModel.setLiveMicReverb(pct: Int) { container.rtaAndLiveMicEngine.micReverbPercent = pct.coerceIn(0, 100) }

// --- Recortar canción ---

suspend fun MusicViewModel.extractCutterWaveform(track: Track): List<Float> =
    container.songCutterEngine.extractWaveformBars(track.contentUri)

suspend fun MusicViewModel.trimSongAndSaveNewFile(
    track: Track,
    startMs: Long,
    endMs: Long,
): SongCutterResult {
    val result = container.songCutterEngine.trimAndSaveNewSong(track, startMs, endMs)
    if (result.success) {
        rescanLibrary()
    }
    return result
}

// --- Procesador en Vivo (Pantalla 55 — «Epic Bass») ---

fun MusicViewModel.setLiveProcessorActive(active: Boolean) {
    updateLiveProcessorState(liveProcessorState.value.copy(active = active))
}

fun MusicViewModel.setLiveTubeStripEnabled(enabled: Boolean) {
    updateLiveProcessorState(liveProcessorState.value.copy(tubeStripEnabled = enabled))
}

fun MusicViewModel.setLiveTubeDrivePercent(percent: Int) {
    updateLiveProcessorState(liveProcessorState.value.copy(tubeDrivePercent = percent.coerceIn(0, 100)))
}

fun MusicViewModel.setLiveWarmthPercent(percent: Int) {
    updateLiveProcessorState(liveProcessorState.value.copy(warmthPercent = percent.coerceIn(0, 100)))
}

fun MusicViewModel.updateLiveEqKnob(knobIndex: Int, gainDb: Float) {
    val cur = equalizerState.value
    val updated10 = applySingleLiveKnobTo10Bands(cur.bandGainsDb, knobIndex, gainDb)
    updateEqualizer(
        cur.copy(
            enabled = true,
            preset = EqPreset.CUSTOM,
            bandGainsDb = updated10,
            proBandGainsDb = interpolate10To31(updated10),
        ),
        fromUserAdjustment = true,
    )
}

fun MusicViewModel.setLiveSweepHz(hz: Float) {
    updateLiveProcessorState(liveProcessorState.value.copy(sweepHz = hz.coerceIn(40f, 110f)))
}

fun MusicViewModel.setLiveWidePercent(percent: Int) {
    updateLiveProcessorState(liveProcessorState.value.copy(widePercent = percent.coerceIn(0, 100)))
}

fun MusicViewModel.setLiveRestorerLevelPercent(percent: Int) {
    updateLiveProcessorState(liveProcessorState.value.copy(restorerLevelPercent = percent.coerceIn(0, 100)))
}

// --- Apariencia, Fondo personalizado y Opciones de Desarrollador ---

fun MusicViewModel.setMinimalistStyle(enabled: Boolean) {
    updateSettings(appSettings.value.copy(minimalistStyle = enabled))
}

fun MusicViewModel.setCustomBackgroundFromUri(
    context: android.content.Context,
    uri: android.net.Uri,
    onDone: (Boolean) -> Unit = {},
) {
    viewModelScope.launch {
        val savedPath = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val dest = java.io.File(context.filesDir, "retumbon_custom_bg.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { out -> input.copyTo(out) }
                } ?: return@runCatching null
                dest.absolutePath
            }.getOrNull()
        }
        if (savedPath != null) {
            updateSettings(appSettings.value.copy(customBackgroundPath = savedPath))
            onDone(true)
        } else {
            onDone(false)
        }
    }
}

fun MusicViewModel.setCustomBackgroundOpacity(opacity: Float) {
    updateSettings(appSettings.value.copy(customBackgroundOpacity = opacity.coerceIn(0.10f, 0.55f)))
}

fun MusicViewModel.clearCustomBackground(context: android.content.Context) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            java.io.File(context.filesDir, "retumbon_custom_bg.jpg").delete()
        }
    }
    updateSettings(appSettings.value.copy(customBackgroundPath = null))
}

fun MusicViewModel.setPreferFloat32Pcm(enabled: Boolean) {
    updateSettings(appSettings.value.copy(preferFloat32Pcm = enabled))
    flashStereoMessage(
        if (enabled) "PCM 32-BIT FLOAT ACTIVADO (SE APLICA AL REINICIAR MOTOR)"
        else "PCM 16-BIT ACTIVADO (SE APLICA AL REINICIAR MOTOR)"
    )
}

fun MusicViewModel.setAudioBufferMode(mode: com.example.model.AudioBufferMode) {
    updateSettings(appSettings.value.copy(audioBufferMode = mode))
    flashStereoMessage("BÚFER DE AUDIO: ${mode.label.uppercase()}")
}

fun MusicViewModel.setShowDevAudioHud(enabled: Boolean) {
    updateSettings(appSettings.value.copy(showDevAudioHud = enabled))
}

fun MusicViewModel.setPlayPauseFadeEnabled(enabled: Boolean) {
    updateSettings(appSettings.value.copy(playPauseFadeEnabled = enabled))
}

