package com.example.ui.viewmodel

import android.app.PendingIntent
import android.content.Context
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.example.model.AutoCoverResultItem
import com.example.model.ConvertFormat
import com.example.model.MusicAlarmConfig
import com.example.model.Track
import com.example.model.TrackMetadataOverride
import com.example.model.VoiceRecordingItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// --- Voice Recorder ---

val MusicViewModel.voiceIsRecording: StateFlow<Boolean>
    get() = container.voiceRecorderEngine.isRecording

val MusicViewModel.voiceElapsedMs: StateFlow<Long>
    get() = container.voiceRecorderEngine.elapsedMs

val MusicViewModel.voiceWaveformBars: StateFlow<List<Float>>
    get() = container.voiceRecorderEngine.waveformBars

fun MusicViewModel.startVoiceRecording(): Boolean {
    container.playbackController.pauseIfPlaying()
    return container.voiceRecorderEngine.startRecording()
}

fun MusicViewModel.stopVoiceRecordingAndSave() {
    val currentList = voiceRecordings.value
    val item = container.voiceRecorderEngine.stopRecording(currentList.size) ?: return
    viewModelScope.launch {
        container.preferencesRepository.saveVoiceRecordings(listOf(item) + currentList)
    }
}

fun MusicViewModel.playVoiceRecording(item: VoiceRecordingItem) {
    val file = File(item.filePath)
    if (!file.exists()) return
    val track = Track(
        id = -kotlin.math.abs(item.id.hashCode().toLong()).coerceAtLeast(1000L),
        title = item.title,
        artist = "Grabadora RETUMBÓN RD",
        album = "Mis grabaciones",
        albumId = -1L,
        durationMs = item.durationMs,
        contentUri = Uri.fromFile(file),
        albumArtUri = null,
        formatLabel = "M4A",
        filePath = file.name,
        folderName = "Grabaciones",
    )
    container.playbackController.playSingleExternalTrack(track)
}

fun MusicViewModel.deleteVoiceRecording(item: VoiceRecordingItem) {
    container.voiceRecorderEngine.deleteRecordingFile(item)
    viewModelScope.launch {
        container.preferencesRepository.saveVoiceRecordings(
            voiceRecordings.value.filterNot { it.id == item.id }
        )
    }
}

// --- Edit Song Metadata ---

fun MusicViewModel.saveEditedTrack(
    track: Track,
    title: String,
    artist: String,
    album: String,
    genre: String,
    year: String,
    pickedArtUri: Uri?,
    onDone: () -> Unit,
) {
    viewModelScope.launch {
        val existingOverride = metadataOverrides.value[track.id]
        val savedArtPath = if (pickedArtUri != null) {
            container.mediaStoreRepository.saveCustomCoverImage(track.id, pickedArtUri)
        } else {
            existingOverride?.customArtPath
        }
        val cleanTitle = title.trim().ifBlank { track.title }
        val cleanArtist = artist.trim().ifBlank { track.artist }
        val cleanAlbum = album.trim().ifBlank { track.album }
        val override = TrackMetadataOverride(
            trackId = track.id,
            title = cleanTitle,
            artist = cleanArtist,
            album = cleanAlbum,
            genre = genre.trim(),
            year = year.trim(),
            customArtPath = savedArtPath,
        )
        container.preferencesRepository.saveTrackOverride(override)
        container.mediaStoreRepository.attemptMediaStoreMetadataUpdate(
            track = track,
            title = cleanTitle,
            artist = cleanArtist,
            album = cleanAlbum,
        )
        onDone()
    }
}

// --- Duplicates Cleaner ---

fun MusicViewModel.buildDuplicateDeleteIntent(tracks: List<Track>): PendingIntent? {
    return container.mediaStoreRepository.buildMediaStoreDeletePendingIntent(
        tracks.map { it.contentUri }
    )
}

fun MusicViewModel.deleteDuplicatesLegacy(tracks: List<Track>, onComplete: (Int) -> Unit) {
    viewModelScope.launch {
        val count = container.mediaStoreRepository.deleteTracksLegacy(tracks.map { it.contentUri })
        rescanLibrary()
        onComplete(count)
    }
}

// --- Folders & Hidden Folders ---

fun MusicViewModel.toggleHiddenFolder(folderPath: String) {
    viewModelScope.launch {
        container.preferencesRepository.toggleHiddenFolder(folderPath)
    }
}

// --- Local Videos ---

fun MusicViewModel.refreshLocalVideos() {
    viewModelScope.launch {
        localVideos.value = container.mediaStoreRepository.loadLocalVideos()
    }
}

fun MusicViewModel.addPickedVideoUri(uri: Uri) {
    viewModelScope.launch {
        val video = container.mediaStoreRepository.loadVideoFromPickerUri(uri) ?: return@launch
        val current = localVideos.value
        if (current.none { it.contentUri == video.contentUri }) {
            localVideos.value = listOf(video) + current
        }
    }
}

// --- Backup & Restore ---

fun MusicViewModel.exportBackupToUri(context: Context, uri: Uri, onResult: (Boolean) -> Unit) {
    viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val jsonStr = container.preferencesRepository.createBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonStr.toByteArray(Charsets.UTF_8))
                } ?: return@runCatching false
                true
            }.getOrDefault(false)
        }
        onResult(ok)
    }
}

fun MusicViewModel.restoreBackupFromUri(context: Context, uri: Uri, onResult: (Boolean) -> Unit) {
    viewModelScope.launch {
        val raw = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
        }
        val ok = if (!raw.isNullOrBlank()) {
            container.preferencesRepository.restoreFromBackupJson(raw)
        } else false
        if (ok) {
            val eq = container.preferencesRepository.equalizerStateFlow.first()
            val bass = container.preferencesRepository.bassEngineStateFlow.first()
            val fx = container.preferencesRepository.soundEffectsFlow.first()
            val s = container.preferencesRepository.settingsFlow.first()
            updateEqualizer(eq)
            updateBassEngineState(bass)
            updateEffects(fx)
            updateSettings(s)
        }
        onResult(ok)
    }
}

// --- Compartir e Importar Ajustes DSP (.json / WhatsApp / Compartir) ---

fun MusicViewModel.exportDspPresetToUri(
    context: Context,
    uri: Uri,
    profileName: String,
    onResult: (Boolean) -> Unit,
) {
    viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val jsonStr = container.preferencesRepository.createDspShareJson(profileName)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonStr.toByteArray(Charsets.UTF_8))
                } ?: return@runCatching false
                true
            }.getOrDefault(false)
        }
        onResult(ok)
    }
}

fun MusicViewModel.shareDspPresetViaIntent(
    context: Context,
    profileName: String,
    preferWhatsApp: Boolean = false,
    onResult: (Boolean, String) -> Unit = { _, _ -> },
) {
    viewModelScope.launch {
        val cleanName = profileName.trim().ifBlank { "Mi_Ajuste_Retumbon_RD" }
        val fileSlug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "perfil_dsp" }
        val shareFile = withContext(Dispatchers.IO) {
            runCatching {
                val jsonStr = container.preferencesRepository.createDspShareJson(cleanName)
                val dir = File(context.cacheDir, "dsp_share").apply { mkdirs() }
                val outFile = File(dir, "retumbon_dsp_$fileSlug.json")
                outFile.writeText(jsonStr, Charsets.UTF_8)
                outFile
            }.getOrNull()
        }
        if (shareFile == null) {
            onResult(false, "No se pudo preparar el archivo DSP.")
            return@launch
        }
        val uri = runCatching {
            androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                shareFile,
            )
        }.getOrNull()
        if (uri == null) {
            onResult(false, "Error al generar enlace de archivo.")
            return@launch
        }

        val eq = equalizerState.value
        val bass = bassEngineState.value
        val summaryText = buildString {
            appendLine("🎛️ Ajuste DSP · RETUMBÓN RD ($cleanName)")
            appendLine("• Ecualizador: ${eq.preset.label} (${if (eq.isProMode) "31 bandas" else "10 bandas"})")
            appendLine("• Motor de Bajo: ${if (bass.enabled) "${bass.intensityPercent}% · Corte ${bass.sweepHz.toInt()} Hz · Ancho ${bass.widthPercent}%" else "Apagado"}")
            append("Abre este archivo .json en RETUMBÓN RD para aplicar el sonido.")
        }

        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            putExtra(android.content.Intent.EXTRA_SUBJECT, "Ajuste DSP RETUMBÓN RD - $cleanName")
            putExtra(android.content.Intent.EXTRA_TEXT, summaryText)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (preferWhatsApp) {
                setPackage("com.whatsapp")
            }
        }
        val started = runCatching {
            if (preferWhatsApp) {
                context.startActivity(intent)
            } else {
                context.startActivity(
                    android.content.Intent.createChooser(intent, "Compartir ajuste DSP")
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            true
        }.getOrElse {
            if (preferWhatsApp) {
                // Fallback al selector general si WhatsApp no está instalado
                runCatching {
                    intent.setPackage(null)
                    context.startActivity(
                        android.content.Intent.createChooser(intent, "Compartir ajuste DSP")
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    true
                }.getOrDefault(false)
            } else {
                false
            }
        }
        onResult(
            started,
            if (started) "Listo para compartir «$cleanName»." else "No se encontró una app para compartir.",
        )
    }
}

fun MusicViewModel.importDspPresetFromUri(
    context: Context,
    uri: Uri,
    onResult: (Boolean, String?) -> Unit,
) {
    viewModelScope.launch {
        val raw = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
        }
        val imported = if (!raw.isNullOrBlank()) {
            container.preferencesRepository.importDspShareJson(raw)
        } else null
        if (imported != null) {
            updateBassEngineState(imported.bassEngine)
            updateEqualizer(imported.equalizer, fromUserAdjustment = false)
            updateEffects(imported.effects)
            updateLiveProcessorState(imported.liveProcessor)
            flashStereoMessage("DSP IMPORTADO: ${imported.profileName.uppercase()}")
            onResult(true, imported.profileName)
        } else {
            onResult(false, null)
        }
    }
}

// --- Music Alarm ---

fun MusicViewModel.canScheduleExactAlarms(): Boolean =
    container.musicAlarmScheduler.canScheduleExact()

fun MusicViewModel.saveMusicAlarm(config: MusicAlarmConfig, onScheduled: (Long?) -> Unit) {
    viewModelScope.launch {
        container.preferencesRepository.saveAlarmConfig(config)
        val nextTrigger = if (config.enabled) {
            container.musicAlarmScheduler.scheduleAlarm(config)
        } else {
            container.musicAlarmScheduler.cancelAlarm()
            null
        }
        onScheduled(nextTrigger)
    }
}

fun MusicViewModel.stopRingingAlarm() = container.musicAlarmScheduler.stopRinging()
fun MusicViewModel.snoozeRingingAlarm() = container.musicAlarmScheduler.snoozeMinutes(5)

// --- Even Volume (ReplayGain) ---

fun MusicViewModel.analyzeAllTracksReplayGain() {
    if (evenVolumeScanning.value) return
    val tracks = allTracks.value
    if (tracks.isEmpty()) return
    viewModelScope.launch {
        evenVolumeScanning.value = true
        evenVolumeProgress.value = 0f
        val cached = replayGainCache.value
        val toAnalyze = tracks.filter { it.id !in cached }
        val total = toAnalyze.size.coerceAtLeast(1)
        toAnalyze.forEachIndexed { idx, track ->
            val gain = container.replayGainAnalyzer.analyzeTrackLinearGain(track.contentUri)
            container.preferencesRepository.saveReplayGainEntry(track.id, gain)
            evenVolumeProgress.value = (idx + 1).toFloat() / total.toFloat()
        }
        evenVolumeProgress.value = 1f
        playbackState.value.currentTrack?.let { tr ->
            val g = replayGainCache.value[tr.id] ?: 1.0f
            container.audioProcessor.setTrackReplayGainLinear(g)
        }
        evenVolumeScanning.value = false
    }
}

// --- Cast to TV / Bluetooth ---

val MusicViewModel.tvDevices get() = container.tvCastManager.tvDevices
val MusicViewModel.audioOutputs get() = container.tvCastManager.audioOutputs
val MusicViewModel.activeAudioSummary get() = container.tvCastManager.activeAudioSummary

fun MusicViewModel.startTvDiscovery() = container.tvCastManager.startDiscovery()
fun MusicViewModel.stopTvDiscovery() = container.tvCastManager.stopDiscovery()
fun MusicViewModel.refreshTvRoutes() = container.tvCastManager.refreshRoutes()
fun MusicViewModel.selectTvRoute(routeId: String) = container.tvCastManager.selectTvRoute(routeId)
fun MusicViewModel.openBluetoothSettings() = container.tvCastManager.openBluetoothSettings()
fun MusicViewModel.openCastSettings() = container.tvCastManager.openCastSettings()

// --- Auto Cover Art (MusicBrainz + Cover Art Archive) ---

fun MusicViewModel.isNetworkAvailable(): Boolean = container.coverArtFetcher.isOnline()

fun MusicViewModel.searchMissingCovers(missingTracks: List<Track>) {
    if (isSearchingCovers.value) return
    if (!isNetworkAvailable()) {
        coverSearchStatus.value = "Sin conexión a internet. Conecta WiFi o datos móviles para buscar portadas."
        return
    }
    viewModelScope.launch {
        isSearchingCovers.value = true
        coverSearchStatus.value = "Buscando portadas en MusicBrainz…"
        var foundCount = 0
        val foundItems = autoCoverResults.value.toMutableList()
        for (track in missingTracks.take(25)) {
            val localPath = container.coverArtFetcher.fetchCoverForTrack(track)
            if (localPath != null) {
                val existing = metadataOverrides.value[track.id]
                container.preferencesRepository.saveTrackOverride(
                    TrackMetadataOverride(
                        trackId = track.id,
                        title = existing?.title,
                        artist = existing?.artist,
                        album = existing?.album,
                        genre = existing?.genre,
                        year = existing?.year,
                        customArtPath = localPath,
                    )
                )
                foundItems.add(
                    0,
                    AutoCoverResultItem(
                        trackId = track.id,
                        title = track.title,
                        artist = track.artist,
                        coverUri = container.coverArtFetcher.fileUriFromPath(localPath),
                    )
                )
                autoCoverResults.value = foundItems.toList()
                foundCount++
            }
        }
        coverSearchStatus.value = if (foundCount > 0) {
            "Se descargaron $foundCount portadas nuevas."
        } else {
            "No se encontraron portadas nuevas para estas canciones."
        }
        isSearchingCovers.value = false
    }
}

// --- Offline Audio Converter ---

fun MusicViewModel.estimateConvertSizeMb(track: Track, format: ConvertFormat, bitrateKbps: Int): Float =
    container.audioConverterEngine.estimateOutputSizeMb(track.durationMs, format, bitrateKbps)

fun MusicViewModel.convertTrackOffline(track: Track, format: ConvertFormat, bitrateKbps: Int) {
    if (isConverting.value) return
    viewModelScope.launch {
        isConverting.value = true
        convertStatus.value = "Convirtiendo dentro de tu teléfono…"
        val res = container.audioConverterEngine.convertTrackOffline(track, format, bitrateKbps)
        convertStatus.value = res.message
        if (res.success) {
            rescanLibrary()
        }
        isConverting.value = false
    }
}

fun MusicViewModel.clearConvertStatus() {
    convertStatus.value = null
}

// --- Resume Listening ---

fun MusicViewModel.resumeTrackFromProgress(track: Track, positionMs: Long) {
    playTrack(track, allTracks.value, startPositionMs = positionMs)
}
