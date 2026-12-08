package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.audio.ActiveAudioRouteInfo
import com.example.audio.FloatingMiniPlayerService
import com.example.audio.PlaybackUiState
import com.example.audio.ShakeDetectorManager
import com.example.audio.RetumberoAudioProcessor
import com.example.audio.SpeakerChannelMode
import com.example.audio.ToneSaveAction
import com.example.audio.ToneSaveResult
import com.example.model.Album
import com.example.model.AppSettings
import com.example.model.Artist
import com.example.model.AutoCoverResultItem
import com.example.model.BassEngineState
import com.example.model.DuplicateGroup
import com.example.model.EQ_MAX_DB
import com.example.model.EQ_MIN_DB
import com.example.model.EqPreset
import com.example.model.EqualizerState
import com.example.model.GenreSummary
import com.example.model.LiveProcessorState
import com.example.model.LiveProcessorTelemetry
import com.example.model.LocalVideo
import com.example.model.MusicAlarmConfig
import com.example.model.MusicFolder
import com.example.model.OutputRouteCategory
import com.example.model.PlaybackHistoryItem
import com.example.model.PlaybackResumeSnapshot
import com.example.model.ResumeProgressItem
import com.example.model.ReverbType
import com.example.model.SortOption
import com.example.model.SoundEffectsState
import com.example.model.StereoSourceMode
import com.example.model.Track
import com.example.model.TrackMetadataOverride
import com.example.model.UserPlaylist
import com.example.model.VoiceRecordingItem
import com.example.model.interpolate10To31
import com.example.widget.RetumberoWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class MusicViewModel(val container: AppContainer) : ViewModel() {

    private val mediaStore = container.mediaStoreRepository
    private val prefs = container.preferencesRepository
    private val playback = container.playbackController
    private val effectsManager = container.audioEffectsManager
    private val audioProcessor = container.audioProcessor

    val tutorialSeen: StateFlow<Boolean?> = prefs.tutorialSeenFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val termsAccepted: StateFlow<Boolean?> = prefs.termsAcceptedFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val initialSetupCompleted: StateFlow<Boolean?> = prefs.initialSetupCompletedFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _rawTracks = MutableStateFlow<List<Track>>(emptyList())

    val metadataOverrides: StateFlow<Map<Long, TrackMetadataOverride>> = prefs.metadataOverridesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val hiddenFolders: StateFlow<Set<String>> = prefs.hiddenFoldersFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val allTracks: StateFlow<List<Track>> = combine(
        _rawTracks,
        metadataOverrides,
        hiddenFolders,
    ) { raw, overrides, hidden ->
        mediaStore.applyOverridesAndFilter(raw, overrides, hidden)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folders: StateFlow<List<MusicFolder>> = combine(_rawTracks, hiddenFolders) { raw, hidden ->
        mediaStore.buildFoldersList(raw, hidden)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val albums: StateFlow<List<Album>> = combine(allTracks) { arr ->
        mediaStore.groupAlbums(arr[0])
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val artists: StateFlow<List<Artist>> = combine(allTracks) { arr ->
        mediaStore.groupArtists(arr[0])
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val highResTracks: StateFlow<List<Track>> = combine(allTracks) { arr ->
        arr[0].filter { it.isHighResolution }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val genres: StateFlow<List<GenreSummary>> = combine(allTracks) { arr ->
        mediaStore.groupGenres(arr[0])
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val duplicateGroups: StateFlow<List<DuplicateGroup>> = combine(allTracks) { arr ->
        mediaStore.findDuplicateGroups(arr[0])
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sourceMode = MutableStateFlow(StereoSourceMode.PHONE_MP3)
    val sourceMode: StateFlow<StereoSourceMode> = _sourceMode.asStateFlow()

    private val _stereoStatusFlash = MutableStateFlow<String?>(null)
    val stereoStatusFlash: StateFlow<String?> = _stereoStatusFlash.asStateFlow()

    private val _currentLyrics = MutableStateFlow<String?>(null)
    val currentLyrics: StateFlow<String?> = _currentLyrics.asStateFlow()

    private val _eqState = MutableStateFlow(EqualizerState())
    val equalizerState: StateFlow<EqualizerState> = _eqState.asStateFlow()

    private val _bassEngineState = MutableStateFlow(BassEngineState())
    val bassEngineState: StateFlow<BassEngineState> = _bassEngineState.asStateFlow()

    private val _fxState = MutableStateFlow(SoundEffectsState())
    val soundEffectsState: StateFlow<SoundEffectsState> = _fxState.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val appSettings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _liveProcessorState = MutableStateFlow(LiveProcessorState())
    val liveProcessorState: StateFlow<LiveProcessorState> = _liveProcessorState.asStateFlow()

    val favoriteIds: StateFlow<Set<Long>> = prefs.favoriteIdsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val playlists: StateFlow<List<UserPlaylist>> = prefs.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val playbackHistory: StateFlow<List<PlaybackHistoryItem>> = prefs.playbackHistoryFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val resumeItems: StateFlow<List<ResumeProgressItem>> = combine(prefs.resumeProgressFlow) { arr ->
        arr[0].values.sortedByDescending { it.updatedAtMs }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val alarmConfig: StateFlow<MusicAlarmConfig> = prefs.alarmConfigFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, MusicAlarmConfig())

    val voiceRecordings: StateFlow<List<VoiceRecordingItem>> = prefs.voiceRecordingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val replayGainCache: StateFlow<Map<Long, Float>> = prefs.replayGainCacheFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val lastBackupMs: StateFlow<Long> = prefs.lastBackupMsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    // Nuevos flujos de estado Prompt 7
    val perTrackEqMap: StateFlow<Map<Long, List<Float>>> = prefs.perTrackEqFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val genrePresetMap: StateFlow<Map<String, String?>> = prefs.genrePresetMapFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val outputVolumeMap: StateFlow<Map<String, Int>> = prefs.outputVolumeMapFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val lastScanTimestampMs: StateFlow<Long> = prefs.lastScanTimestampMsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    val knownTrackDiscoveredMap: StateFlow<Map<Long, Long>> = prefs.knownTrackDiscoveredFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val newTracksList: StateFlow<List<Track>> = combine(allTracks, knownTrackDiscoveredMap) { tracks, map ->
        val sevenDaysMs = 7L * 24L * 3600L * 1000L
        val now = System.currentTimeMillis()
        tracks.filter { tr ->
            val ts = map[tr.id] ?: 0L
            ts > 1L && (now - ts) <= sevenDaysMs
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val playbackState: StateFlow<PlaybackUiState> = playback.state
    val playbackErrorMessage: StateFlow<String?> = playback.playbackErrorFlow
    val spectrumBars: StateFlow<FloatArray> = audioProcessor.spectrumFlow
    val bassPunchFlow: StateFlow<Float> = audioProcessor.bassPunchFlow
    val bassMeterBars: StateFlow<List<Float>> = audioProcessor.bassMeterBarsFlow
    val liveTelemetry: StateFlow<LiveProcessorTelemetry> = audioProcessor.liveTelemetryFlow
    val devAudioTelemetry: StateFlow<RetumberoAudioProcessor.AudioEngineDevTelemetry> = audioProcessor.devTelemetryFlow
    val playbackResumeSnapshot: StateFlow<PlaybackResumeSnapshot?> = prefs.playbackResumeSnapshotFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val dangerousLevelAlert: StateFlow<Boolean> = audioProcessor.dangerousLevelFlow
    val isAlarmRinging: StateFlow<Boolean> = container.musicAlarmScheduler.isRinging
    val isPocketLocked: StateFlow<Boolean> = container.proximityGestureManager.isPocketLocked
    val proximityNear: StateFlow<Boolean> = container.proximityGestureManager.sensorNearFlow
    val activeAudioRoute: StateFlow<ActiveAudioRouteInfo> = container.audioRoutingMonitor.routeInfo

    val localVideos = MutableStateFlow<List<LocalVideo>>(emptyList())
    val autoCoverResults = MutableStateFlow<List<AutoCoverResultItem>>(emptyList())
    val isSearchingCovers = MutableStateFlow(false)
    val coverSearchStatus = MutableStateFlow<String?>(null)
    val isConverting = MutableStateFlow(false)
    val convertStatus = MutableStateFlow<String?>(null)
    val evenVolumeScanning = MutableStateFlow(false)
    val evenVolumeProgress = MutableStateFlow(0f)

    // Estado visual de qué regla automática aplicó EQ a la canción actual
    private val _activeAutoEqReason = MutableStateFlow<String?>(null)
    val activeAutoEqReason: StateFlow<String?> = _activeAutoEqReason.asStateFlow()

    val homeVisibleTracks: StateFlow<List<Track>> = combine(
        allTracks,
        _sourceMode,
        favoriteIds,
    ) { tracks, mode, favs ->
        when (mode) {
            StereoSourceMode.PHONE_MP3, StereoSourceMode.PHONE_ALL -> tracks
            StereoSourceMode.FAVORITES_MIX -> tracks.filter { it.id in favs }.ifEmpty { tracks }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val filteredLibraryTracks: StateFlow<List<Track>> = combine(
        allTracks,
        _searchQuery,
        _settings,
    ) { tracks, query, settings ->
        val genreFilter = settings.genreFilter
        val byGenre = if (genreFilter == "Todas" || genreFilter.isBlank()) {
            tracks
        } else {
            tracks.filter { mediaStore.resolveEffectiveGenre(it).equals(genreFilter, ignoreCase = true) }
        }
        val q = query.trim().lowercase()
        if (q.isEmpty()) byGenre
        else byGenre.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q) ||
                it.genre.lowercase().contains(q)
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var flashJob: Job? = null
    private var scanJob: Job? = null
    private var preRetumbeFxSnapshot: SoundEffectsState? = null
    private var preRetumbeEqSnapshot: EqualizerState? = null
    private var baseManualEqSnapshot: EqualizerState? = null
    private var shakeManager: ShakeDetectorManager? = null
    private var appContextRef: Context? = null

    private var activeQueueLabel: String = "Biblioteca"

    init {
        playback.connect()

        playback.onTrackStartedCallback = { track ->
            viewModelScope.launch { prefs.recordPlaybackHistory(track) }
            val gain = replayGainCache.value[track.id] ?: 1.0f
            audioProcessor.setTrackReplayGainLinear(gain)
            applyAutomaticEqForTrack(track)
        }
        playback.onSaveResumeCallback = { track, posMs, durMs ->
            viewModelScope.launch { prefs.saveResumePosition(track.id, posMs, durMs) }
        }
        playback.onSaveQueueSnapshotCallback = { queue, track, posMs, durMs ->
            if (track != null && queue.isNotEmpty()) {
                viewModelScope.launch {
                    prefs.savePlaybackResumeSnapshot(
                        PlaybackResumeSnapshot(
                            queueTrackIds = queue.map { it.id }.take(250),
                            currentTrackId = track.id,
                            positionMs = posMs.coerceAtLeast(0L),
                            durationMs = durMs.coerceAtLeast(track.durationMs),
                            queueLabel = activeQueueLabel,
                            updatedAtMs = System.currentTimeMillis(),
                        )
                    )
                }
            }
        }

        // Configurar monitor de salida de audio (Pausa al desconectar + Volumen que se recuerda)
        container.audioRoutingMonitor.isPlayingProvider = { playbackState.value.isPlaying }
        container.audioRoutingMonitor.onPauseRequested = { reason ->
            playback.pauseIfPlaying()
            flashStereoMessage(reason.uppercase())
        }
        container.audioRoutingMonitor.onResumeRequested = { reason ->
            playback.resumeIfPaused()
            flashStereoMessage(reason.uppercase())
        }
        container.audioRoutingMonitor.onRouteCategoryChanged = { category ->
            applyRememberedVolumeForRoute(category)
        }
        container.audioRoutingMonitor.start()

        // Configurar gestos sin tocar por sensor de proximidad
        container.proximityGestureManager.onWaveNextCallback = {
            playback.next()
            flashStereoMessage("SIN TOCAR: SIGUIENTE")
        }
        container.proximityGestureManager.onWavePrevCallback = {
            playback.previous()
            flashStereoMessage("SIN TOCAR: ANTERIOR")
        }

        viewModelScope.launch {
            _eqState.value = prefs.equalizerStateFlow.first()
            baseManualEqSnapshot = _eqState.value
            _bassEngineState.value = prefs.bassEngineStateFlow.first()
            _fxState.value = prefs.soundEffectsFlow.first()
            _settings.value = prefs.settingsFlow.first()
            _liveProcessorState.value = prefs.liveProcessorStateFlow.first()
            syncDspAndPlayback()
            syncHardwareMonitorsWithState()
        }

        viewModelScope.launch {
            allTracks.collect { list ->
                if (list.isNotEmpty()) {
                    playback.refreshTracksMetadata(list)
                    val lastId = prefs.lastTrackIdFlow.first()
                    playback.setQueueIfEmpty(list, lastId)
                }
            }
        }

        viewModelScope.launch {
            var lastId: Long? = null
            playbackState.collect { st ->
                val track = st.currentTrack
                if (track != null && track.id != lastId) {
                    lastId = track.id
                    prefs.saveLastTrackId(track.id)
                    _currentLyrics.value = mediaStore.extractLyrics(track)
                    val gain = replayGainCache.value[track.id] ?: 1.0f
                    audioProcessor.setTrackReplayGainLinear(gain)
                    applyAutomaticEqForTrack(track)
                }
                syncHardwareMonitorsWithState()
            }
        }
    }

    fun attachShakeContext(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        playback.onWidgetSyncCallback = { track, playing ->
            RetumberoWidgetUpdater.updateAll(appCtx, track, playing, _fxState.value.retumbeMode)
        }
        if (shakeManager != null) return
        shakeManager = ShakeDetectorManager(
            context = appCtx,
            onSingleShake = {
                flashStereoMessage("AGITADO: SIGUIENTE")
                playback.next()
            },
            onDoubleShake = {
                flashStereoMessage("DOBLE AGITE: ANTERIOR")
                playback.previous()
            },
        )
        shakeManager?.updateState(
            active = playbackState.value.isPlaying && _settings.value.shakeToChangeEnabled,
            sensitivityValue = _settings.value.shakeSensitivity,
        )
    }

    fun markTutorialSeen() {
        viewModelScope.launch { prefs.setTutorialSeen(true) }
    }

    fun acceptTermsAndContinue() {
        viewModelScope.launch { prefs.setTermsAccepted(true) }
    }

    fun withdrawTermsConsent() {
        viewModelScope.launch { prefs.setTermsAccepted(false) }
    }

    fun completeInitialSetup(
        bassEngineEnabled: Boolean,
        safeVolume90Enabled: Boolean,
        speakerProtectionEnabled: Boolean,
        autoCoverArtEnabled: Boolean,
    ) {
        updateBassEngineState(_bassEngineState.value.copy(enabled = bassEngineEnabled))
        val targetVolLimit = if (safeVolume90Enabled) 90 else 100
        val nextSettings = _settings.value.copy(
            safeVolumeLimitPercent = targetVolLimit,
            speakerProtection = speakerProtectionEnabled,
            autoCoverArtEnabled = autoCoverArtEnabled,
        )
        updateSettings(nextSettings)
        if (playbackState.value.volumeFraction > targetVolLimit / 100f) {
            playback.setVolumeFraction(targetVolLimit / 100f)
        }
        viewModelScope.launch {
            prefs.setInitialSetupCompleted(true)
        }
        if (autoCoverArtEnabled && _hasPermission.value && allTracks.value.isNotEmpty()) {
            val overrides = metadataOverrides.value
            val missing = allTracks.value.filter { track ->
                overrides[track.id]?.customArtPath.isNullOrBlank() && track.albumArtUri == null
            }
            if (missing.isNotEmpty() && isNetworkAvailable()) {
                searchMissingCovers(missing)
            }
        }
    }

    fun onPermissionUpdated(granted: Boolean) {
        _hasPermission.value = granted
        if (granted) rescanLibrary()
    }

    fun rescanLibrary() {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _isScanning.value = true
            val sort = _settings.value.sortOption
            val accumulated = ArrayList<Track>(512)
            mediaStore.loadRawTracksProgressive(sort) { batch ->
                accumulated.addAll(batch)
                _rawTracks.value = accumulated.toList()
            }
            if (accumulated.isEmpty()) {
                _rawTracks.value = emptyList()
            } else {
                val existingKnown = prefs.knownTrackDiscoveredFlow.first()
                prefs.recordDiscoveredTracks(accumulated.map { it.id }, isInitialBaseline = existingKnown.isEmpty())
            }
            _isScanning.value = false
        }
    }

    fun openExternalAudioUri(uri: Uri) {
        viewModelScope.launch {
            mediaStore.loadTrackFromUri(uri)?.let { track ->
                flashStereoMessage("USB / ARCHIVO: ${track.formatLabel}")
                playback.playSingleExternalTrack(track)
            }
        }
    }

    fun updateSearchQuery(query: String) { _searchQuery.value = query }

    fun playTrack(
        track: Track,
        list: List<Track> = homeVisibleTracks.value,
        startPositionMs: Long = 0L,
        queueLabel: String = "Biblioteca",
    ) {
        activeQueueLabel = queueLabel
        val targetList = list.ifEmpty { allTracks.value }
        val index = targetList.indexOfFirst { it.id == track.id }.takeIf { it >= 0 } ?: 0
        playback.playTrackList(targetList, index, startPositionMs)
    }

    fun playTracksFromStart(list: List<Track>, queueLabel: String = "Lista") {
        activeQueueLabel = queueLabel
        if (list.isNotEmpty()) playback.playTrackList(list, 0)
    }

    fun resumeLastPlaybackSnapshot() {
        val snap = playbackResumeSnapshot.value ?: return
        val catalog = allTracks.value
        if (catalog.isEmpty()) return
        val byId = catalog.associateBy { it.id }
        val restoredQueue = snap.queueTrackIds.mapNotNull { byId[it] }.ifEmpty { catalog }
        val targetTrackId = snap.currentTrackId?.takeIf { byId.containsKey(it) }
            ?: restoredQueue.firstOrNull()?.id
        activeQueueLabel = snap.queueLabel.ifBlank { "Biblioteca" }
        playback.restoreSavedQueue(
            tracks = restoredQueue,
            targetTrackId = targetTrackId,
            positionMs = snap.positionMs.coerceAtLeast(0L),
            autoPlay = true,
        )
        flashStereoMessage("REANUDANDO DONDE IBAS")
    }

    fun refreshLibraryAndAudioState(): String {
        if (_hasPermission.value) rescanLibrary()
        syncDspAndPlayback()
        playback.syncVolumeFromSystem()
        val tracksCount = allTracks.value.size
        val dev = devAudioTelemetry.value
        val summary = "Actualizado · $tracksCount canciones · ${dev.encodingLabel} ${dev.sampleRateHz} Hz"
        flashStereoMessage("BIBLIOTECA Y MOTOR DSP ACTUALIZADOS")
        return summary
    }

    fun playNextInQueue(track: Track) = playback.playNextInQueue(track)
    fun togglePlayPause() = playback.togglePlayPause()
    fun pauseIfPlaying() = playback.pauseIfPlaying()
    fun nextTrack() = playback.next()
    fun previousTrack() = playback.previous()
    fun seekTo(ms: Long) = playback.seekTo(ms)
    fun toggleShuffle() = playback.toggleShuffle()
    fun cycleRepeatMode() = playback.cycleRepeatMode()

    fun setCarVolume(fraction: Float) {
        val safeMax = _settings.value.safeVolumeLimitPercent / 100f
        playback.setVolumeFraction(fraction)
        val pct = (fraction.coerceIn(0f, safeMax) * 100).toInt()
        flashStereoMessage("VOLUMEN: $pct%")
        if (_settings.value.rememberVolumePerOutput) {
            val cat = activeAudioRoute.value.category
            viewModelScope.launch { prefs.saveOutputVolume(cat.name, pct) }
        }
    }

    fun syncSystemVolume() = playback.syncVolumeFromSystem()

    private fun applyRememberedVolumeForRoute(category: OutputRouteCategory) {
        val s = _settings.value
        if (!s.rememberVolumePerOutput) return
        val savedPct = outputVolumeMap.value[category.name] ?: return
        val clampedPct = savedPct.coerceIn(5, s.safeVolumeLimitPercent)
        playback.setVolumeFraction(clampedPct / 100f)
        flashStereoMessage("VOLUMEN ${category.label.uppercase()}: $clampedPct%")
    }

    fun toggleBassFromStereo() {
        val current = _fxState.value
        val nextEnabled = !current.bassBoostEnabled
        val nextPct = if (nextEnabled && current.bassBoostPercent < 30) 75 else current.bassBoostPercent
        updateEffects(current.copy(bassBoostEnabled = nextEnabled, bassBoostPercent = nextPct))
        flashStereoMessage(if (nextEnabled) "BASS BOOST: ON ($nextPct%)" else "BASS BOOST: OFF")
    }

    fun cycleEqPresetFromStereo() {
        val presets = EqPreset.entries
        val nextPreset = presets[(presets.indexOf(_eqState.value.preset) + 1) % presets.size]
        selectEqPreset(nextPreset)
        flashStereoMessage("EQ: ${nextPreset.label.uppercase()}")
    }

    fun cycleSourceModeFromStereo() {
        val modes = StereoSourceMode.entries
        val next = modes[(modes.indexOf(_sourceMode.value) + 1) % modes.size]
        _sourceMode.value = next
        flashStereoMessage(next.displayLabel)
    }

    fun flashStereoMessage(message: String) {
        flashJob?.cancel()
        _stereoStatusFlash.value = message
        flashJob = viewModelScope.launch {
            delay(2100L)
            _stereoStatusFlash.value = null
        }
    }

    // --- Ecualizador (10 bandas + Modo PRO 31 bandas + EQ por canción / Auto por género) ---

    fun toggleEqualizerEnabled() = setEqualizerEnabled(!_eqState.value.enabled)

    fun setEqualizerEnabled(enabled: Boolean) {
        updateEqualizer(_eqState.value.copy(enabled = enabled), fromUserAdjustment = false)
    }

    fun selectEqPreset(preset: EqPreset) {
        if (preset == EqPreset.CUSTOM) {
            viewModelScope.launch {
                val (custom10, custom31) = prefs.customEqBandsFlow.first()
                updateEqualizer(
                    _eqState.value.copy(
                        enabled = true,
                        preset = EqPreset.CUSTOM,
                        bandGainsDb = custom10,
                        proBandGainsDb = custom31,
                    ),
                    fromUserAdjustment = true,
                )
            }
            return
        }
        updateEqualizer(
            _eqState.value.copy(
                enabled = true,
                preset = preset,
                bandGainsDb = preset.gainsDb.toList(),
                proBandGainsDb = preset.proGains31Db.toList(),
            ),
            fromUserAdjustment = true,
        )
    }

    fun updateEqBand(index: Int, gainDb: Float) {
        val current = _eqState.value
        val clamped = gainDb.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
        val updated = current.bandGainsDb.toMutableList()
        if (index in updated.indices) {
            updated[index] = clamped
            updateEqualizer(
                current.copy(
                    enabled = true,
                    preset = EqPreset.CUSTOM,
                    bandGainsDb = updated,
                    proBandGainsDb = interpolate10To31(updated),
                ),
                fromUserAdjustment = true,
            )
        }
    }

    fun setEqBassBoostKnob(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        updateEqualizer(_eqState.value.copy(bassBoostPercent = clamped))
        updateEffects(_fxState.value.copy(bassBoostEnabled = clamped > 0, bassBoostPercent = clamped))
    }

    fun setEqVirtualizerKnob(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        updateEqualizer(_eqState.value.copy(virtualizerPercent = clamped))
        updateEffects(_fxState.value.copy(surroundEnabled = clamped > 0, surroundPercent = clamped))
    }

    private fun applyAutomaticEqForTrack(track: Track) {
        val s = _settings.value
        val currentEq = _eqState.value
        if (!currentEq.enabled) {
            _activeAutoEqReason.value = null
            return
        }

        // Prioridad 1: EQ guardado específicamente para esta canción
        val trackSpecific = perTrackEqMap.value[track.id]
        if (s.perSongEqEnabled && trackSpecific != null && trackSpecific.size == 10) {
            _activeAutoEqReason.value = "EQ guardado para esta canción"
            applyEqStateInMemoryOnly(
                currentEq.copy(
                    preset = EqPreset.CUSTOM,
                    bandGainsDb = trackSpecific,
                    proBandGainsDb = interpolate10To31(trackSpecific),
                )
            )
            return
        }

        // Prioridad 2: EQ automático por género detectado
        if (s.autoGenreEqEnabled) {
            val detectedGenre = mediaStore.resolveEffectiveGenre(track)
            val mappedPresetName = genrePresetMap.value.entries
                .firstOrNull { it.key.equals(detectedGenre, ignoreCase = true) }
                ?.value
            val mappedPreset = mappedPresetName?.let { name ->
                runCatching { EqPreset.valueOf(name) }.getOrNull()
            }
            if (mappedPreset != null) {
                _activeAutoEqReason.value = "EQ automático: $detectedGenre (${mappedPreset.label})"
                applyEqStateInMemoryOnly(
                    currentEq.copy(
                        preset = mappedPreset,
                        bandGainsDb = mappedPreset.gainsDb.toList(),
                        proBandGainsDb = mappedPreset.proGains31Db.toList(),
                    )
                )
                return
            }
        }

        // Volver al ajuste manual base del usuario si la canción anterior tenía regla automática
        if (_activeAutoEqReason.value != null) {
            _activeAutoEqReason.value = null
            baseManualEqSnapshot?.let { base ->
                applyEqStateInMemoryOnly(
                    currentEq.copy(
                        preset = base.preset,
                        bandGainsDb = base.bandGainsDb,
                        proBandGainsDb = base.proBandGainsDb,
                    )
                )
            }
        }
    }

    // --- Motor de Bajo (DSP principal de RETUMBÓN RD) y Efectos Espaciales ---

    fun setBassEngineEnabled(enabled: Boolean) {
        updateBassEngineState(_bassEngineState.value.copy(enabled = enabled))
    }

    fun setBassEngineIntensity(percent: Int) {
        updateBassEngineState(_bassEngineState.value.copy(intensityPercent = percent.coerceIn(0, 100)))
    }

    fun setBassEngineSweepHz(hz: Float) {
        updateBassEngineState(_bassEngineState.value.copy(sweepHz = hz.coerceIn(35f, 80f)))
    }

    fun setBassEngineWidth(percent: Int) {
        updateBassEngineState(_bassEngineState.value.copy(widthPercent = percent.coerceIn(0, 100)))
    }

    fun setBassReverbEnabled(enabled: Boolean) {
        updateEffects(_fxState.value.copy(bassReverbEnabled = enabled))
    }

    fun setBassReverbAmountPercent(percent: Int) {
        val p = percent.coerceIn(0, 100)
        updateEffects(_fxState.value.copy(bassReverbAmountPercent = p))
    }

    fun setStereoExpanderEnabled(enabled: Boolean) {
        updateEffects(_fxState.value.copy(stereoExpanderEnabled = enabled))
    }

    fun setStereoExpanderAmountPercent(percent: Int) {
        val p = percent.coerceIn(0, 100)
        updateEffects(_fxState.value.copy(stereoExpanderAmountPercent = p))
    }

    // --- Efectos y Subwoofer ---

    fun toggleRetumbeMode() {
        val fx = _fxState.value
        val eq = _eqState.value
        if (!fx.retumbeMode) {
            preRetumbeFxSnapshot = fx
            preRetumbeEqSnapshot = eq
            updateEffects(fx.copy(retumbeMode = true, bassBoostEnabled = true, bassBoostPercent = 95, volumeAmpEnabled = true, volumeAmpPercent = 85))
            updateEqualizer(
                eq.copy(
                    enabled = true,
                    preset = EqPreset.HEAVY_BASS,
                    bandGainsDb = EqPreset.HEAVY_BASS.gainsDb,
                    proBandGainsDb = EqPreset.HEAVY_BASS.proGains31Db,
                    bassBoostPercent = 95,
                ),
                fromUserAdjustment = false,
            )
            flashStereoMessage("MODO RETUMBE: ACTIVADO")
        } else {
            updateEffects((preRetumbeFxSnapshot ?: fx).copy(retumbeMode = false))
            updateEqualizer(preRetumbeEqSnapshot ?: eq, fromUserAdjustment = false)
            flashStereoMessage("MODO RETUMBE: APAGADO")
        }
    }

    fun toggleBassEffect() = updateEffects(_fxState.value.copy(bassBoostEnabled = !_fxState.value.bassBoostEnabled))
    fun setBassEffectPercent(percent: Int) {
        val p = percent.coerceIn(0, 100)
        updateEffects(_fxState.value.copy(bassBoostEnabled = p > 0, bassBoostPercent = p))
        updateEqualizer(_eqState.value.copy(bassBoostPercent = p), fromUserAdjustment = false)
    }
    fun toggleSurroundEffect() = updateEffects(_fxState.value.copy(surroundEnabled = !_fxState.value.surroundEnabled))
    fun setSurroundPercent(percent: Int) {
        val p = percent.coerceIn(0, 100)
        updateEffects(_fxState.value.copy(surroundEnabled = p > 0, surroundPercent = p))
        updateEqualizer(_eqState.value.copy(virtualizerPercent = p), fromUserAdjustment = false)
    }
    fun toggleReverbEffect() = updateEffects(_fxState.value.copy(reverbEnabled = !_fxState.value.reverbEnabled))
    fun setReverbPercent(percent: Int) {
        val p = percent.coerceIn(0, 100)
        updateEffects(_fxState.value.copy(reverbEnabled = p > 0, reverbPercent = p))
    }
    fun setReverbType(type: ReverbType) = updateEffects(_fxState.value.copy(reverbEnabled = true, reverbType = type))
    fun toggleVolumeAmp() = updateEffects(_fxState.value.copy(volumeAmpEnabled = !_fxState.value.volumeAmpEnabled))
    fun setVolumeAmpPercent(percent: Int) {
        val p = percent.coerceIn(0, 100)
        updateEffects(_fxState.value.copy(volumeAmpEnabled = p > 0, volumeAmpPercent = p))
    }
    fun toggleNightCompressor() = updateEffects(_fxState.value.copy(nightCompressorEnabled = !_fxState.value.nightCompressorEnabled))
    fun setBalance(balance: Float) {
        val snapped = if (kotlin.math.abs(balance) < 0.05f) 0f else balance.coerceIn(-1f, 1f)
        updateEffects(_fxState.value.copy(balance = snapped))
    }
    fun applySubwooferAndOutput(enabled: Boolean, levelPercent: Int) {
        updateEffects(_fxState.value.copy(subwooferMode = enabled, subwooferLevelPercent = levelPercent.coerceIn(0, 100)))
    }

    // --- Favoritos y Listas ---

    fun toggleFavorite(trackId: Long) { viewModelScope.launch { prefs.toggleFavorite(trackId) } }

    fun createPlaylist(name: String, initialTrackId: Long? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val current = playlists.value.toMutableList()
            current.add(UserPlaylist(UUID.randomUUID().toString(), clean, if (initialTrackId != null) listOf(initialTrackId) else emptyList()))
            prefs.savePlaylists(current)
        }
    }

    fun addTrackToPlaylist(playlistId: String, trackId: Long) {
        viewModelScope.launch {
            prefs.savePlaylists(playlists.value.map { pl ->
                if (pl.id == playlistId && trackId !in pl.trackIds) pl.copy(trackIds = pl.trackIds + trackId) else pl
            })
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: Long) {
        viewModelScope.launch {
            prefs.savePlaylists(playlists.value.map { pl ->
                if (pl.id == playlistId) pl.copy(trackIds = pl.trackIds - trackId) else pl
            })
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch { prefs.savePlaylists(playlists.value.filterNot { it.id == playlistId }) }
    }

    // --- Ajustes ---

    fun setSpeakerProtection(enabled: Boolean) = updateSettings(_settings.value.copy(speakerProtection = enabled))
    fun setDangerousLevelWarning(enabled: Boolean) = updateSettings(_settings.value.copy(dangerousLevelWarning = enabled))
    fun setSmoothEqTransitions(enabled: Boolean) = updateSettings(_settings.value.copy(smoothEqTransitions = enabled))
    fun setSafeVolumeLimitPercent(percent: Int) {
        val clamped = percent.coerceIn(50, 100)
        updateSettings(_settings.value.copy(safeVolumeLimitPercent = clamped))
        val curr = playbackState.value.volumeFraction
        if (curr > clamped / 100f) playback.setVolumeFraction(clamped / 100f)
    }
    fun setGaplessPlayback(gapless: Boolean) = updateSettings(_settings.value.copy(gaplessPlayback = gapless))
    fun setCrossfadeSeconds(seconds: Int) = updateSettings(_settings.value.copy(crossfadeSeconds = seconds.coerceIn(0, 12)))
    fun setSleepTimer(minutes: Int) {
        val s = _settings.value
        updateSettings(s.copy(sleepTimerMinutes = minutes, sleepEndOfTrack = false))
        playback.startSleepTimer(minutes, endOfTrack = false, fadeOutVolume = s.sleepFadeOutVolume)
    }
    fun setKeepScreenOn(enabled: Boolean) = updateSettings(_settings.value.copy(keepScreenOn = enabled))
    fun setShowLyrics(show: Boolean) = updateSettings(_settings.value.copy(showLyrics = show))
    fun setHighAudioQuality(high: Boolean) = updateSettings(_settings.value.copy(highAudioQuality = high))
    fun setSortOption(sort: SortOption) {
        updateSettings(_settings.value.copy(sortOption = sort))
        if (_hasPermission.value) rescanLibrary()
    }
    fun setPlaybackNotifications(enabled: Boolean) = updateSettings(_settings.value.copy(playbackNotifications = enabled))
    fun setEvenVolumeEnabled(enabled: Boolean) = updateSettings(_settings.value.copy(evenVolumeEnabled = enabled))
    fun setHapticFeedbackEnabled(enabled: Boolean) = updateSettings(_settings.value.copy(hapticFeedbackEnabled = enabled))
    fun setShakeToChangeEnabled(enabled: Boolean) = updateSettings(_settings.value.copy(shakeToChangeEnabled = enabled))
    fun setShakeSensitivity(sens: Float) = updateSettings(_settings.value.copy(shakeSensitivity = sens.coerceIn(0.2f, 1.0f)))
    fun setSpeedAndPitch(speed: Float, semitones: Int) {
        val sp = speed.coerceIn(0.5f, 2.0f)
        val semi = semitones.coerceIn(-6, 6)
        updateSettings(_settings.value.copy(playbackSpeed = sp, playbackPitchSemitones = semi))
        playback.setSpeedAndPitch(sp, semi)
    }
    fun setFloatingPlayerEnabled(context: Context, enabled: Boolean) {
        val canDraw = Settings.canDrawOverlays(context)
        val finalEnabled = enabled && canDraw
        updateSettings(_settings.value.copy(floatingPlayerEnabled = finalEnabled))
        val svcIntent = Intent(context, FloatingMiniPlayerService::class.java)
        if (finalEnabled) {
            runCatching { context.startService(svcIntent) }
        } else {
            runCatching { context.stopService(svcIntent) }
        }
    }
    fun resetAllSettings() {
        viewModelScope.launch {
            prefs.resetAllSettings()
            _eqState.value = EqualizerState()
            baseManualEqSnapshot = _eqState.value
            _bassEngineState.value = BassEngineState()
            _fxState.value = SoundEffectsState()
            _settings.value = AppSettings()
            _liveProcessorState.value = LiveProcessorState()
            playback.cancelSleepTimer()
            syncDspAndPlayback()
            syncHardwareMonitorsWithState()
        }
    }

    // --- Modo Fiesta, Prueba de Bocinas, Crear Tono ---

    val audioSessionIdFlow: StateFlow<Int> = container.audioSessionIdFlow.asStateFlow()
    val partyVisualizerFrame: StateFlow<com.example.audio.PartyVisualizerFrame> = container.visualizerMonitor.frame
    val speakerTestPlaying: StateFlow<Boolean> = container.speakerTestEngine.isPlaying
    val speakerTestDb: StateFlow<Float> = container.speakerTestEngine.outputLevelDb
    val ringtonePreviewPlaying: StateFlow<Boolean> = container.ringtoneMakerEngine.isPreviewPlaying
    val partyBassLights = MutableStateFlow(true)
    val partySensitivity = MutableStateFlow(0.85f)
    val speakerFreqHz = MutableStateFlow(40f)
    val speakerChannelMode = MutableStateFlow(SpeakerChannelMode.BOTH)

    fun startPartyVisualizer() = container.visualizerMonitor.start(container.audioSessionIdFlow.value)
    fun stopPartyVisualizer() = container.visualizerMonitor.stop()
    fun setPartyBassLights(enabled: Boolean) { partyBassLights.value = enabled }
    fun setPartySensitivity(value: Float) { partySensitivity.value = value.coerceIn(0.1f, 1.5f) }

    fun setSpeakerFrequency(freqHz: Float) {
        val clamped = freqHz.coerceIn(20f, 1000f)
        speakerFreqHz.value = clamped
        container.speakerTestEngine.setFrequency(clamped)
    }
    fun selectQuickSpeakerFrequency(freqHz: Float) {
        val clamped = freqHz.coerceIn(20f, 1000f)
        speakerFreqHz.value = clamped
        playback.pauseIfPlaying()
        container.speakerTestEngine.start(clamped, speakerChannelMode.value)
    }
    fun toggleSpeakerChannel(mode: SpeakerChannelMode) {
        val next = if (speakerChannelMode.value == mode) SpeakerChannelMode.BOTH else mode
        speakerChannelMode.value = next
        container.speakerTestEngine.setChannelMode(next)
        if (!speakerTestPlaying.value) {
            playback.pauseIfPlaying()
            container.speakerTestEngine.start(speakerFreqHz.value, next)
        }
    }
    fun toggleSpeakerTest() {
        if (speakerTestPlaying.value) container.speakerTestEngine.stop()
        else {
            playback.pauseIfPlaying()
            container.speakerTestEngine.start(speakerFreqHz.value, speakerChannelMode.value)
        }
    }
    fun stopSpeakerTest() = container.speakerTestEngine.stop()

    suspend fun extractWaveformForTrack(track: Track) = container.ringtoneMakerEngine.extractWaveform(track.contentUri)
    fun toggleRingtonePreview(track: Track, startMs: Long, endMs: Long) {
        if (!ringtonePreviewPlaying.value) playback.pauseIfPlaying()
        container.ringtoneMakerEngine.togglePreview(track.contentUri, startMs, endMs)
    }
    fun stopRingtonePreview() = container.ringtoneMakerEngine.stopPreview()
    suspend fun saveRingtone(track: Track, startMs: Long, endMs: Long, action: ToneSaveAction): ToneSaveResult {
        container.ringtoneMakerEngine.stopPreview()
        return container.ringtoneMakerEngine.trimAndSaveTone(track, startMs, endMs, action)
    }

    internal fun updateEqualizer(next: EqualizerState, fromUserAdjustment: Boolean = true) {
        _eqState.value = next
        if (fromUserAdjustment) {
            val activeTrack = playbackState.value.currentTrack
            if (_settings.value.perSongEqEnabled && activeTrack != null && next.enabled) {
                viewModelScope.launch { prefs.saveTrackEq(activeTrack.id, next.bandGainsDb) }
                _activeAutoEqReason.value = "EQ guardado para esta canción"
            } else {
                baseManualEqSnapshot = next
                _activeAutoEqReason.value = null
            }
        }
        syncDspAndPlayback()
        viewModelScope.launch { prefs.saveEqualizer(next) }
    }

    private fun applyEqStateInMemoryOnly(next: EqualizerState) {
        _eqState.value = next
        syncDspAndPlayback()
    }

    internal fun updateEffects(next: SoundEffectsState) {
        _fxState.value = next
        syncDspAndPlayback()
        viewModelScope.launch { prefs.saveSoundEffects(next) }
        appContextRef?.let { ctx ->
            val pb = playbackState.value
            RetumberoWidgetUpdater.updateAll(ctx, pb.currentTrack, pb.isPlaying, next.retumbeMode)
        }
    }

    internal fun updateSettings(next: AppSettings) {
        _settings.value = next
        syncDspAndPlayback()
        syncHardwareMonitorsWithState()
        viewModelScope.launch { prefs.saveSettings(next) }
    }

    internal fun updateBassEngineState(next: BassEngineState) {
        _bassEngineState.value = next
        syncDspAndPlayback()
        viewModelScope.launch { prefs.saveBassEngine(next) }
    }

    internal fun updateLiveProcessorState(next: LiveProcessorState) {
        _liveProcessorState.value = next
        syncDspAndPlayback()
        viewModelScope.launch { prefs.saveLiveProcessor(next) }
    }

    internal fun syncDspAndPlayback() {
        val s = _settings.value
        container.preferFloat32Flow.value = s.preferFloat32Pcm
        container.audioBufferModeFlow.value = s.audioBufferMode
        effectsManager.applyStates(_eqState.value, _fxState.value, s, _bassEngineState.value)
        audioProcessor.updateLiveProcessor(_liveProcessorState.value)
        playback.updatePlaybackSettings(
            crossfadeSec = s.crossfadeSeconds,
            gapless = s.gaplessPlayback,
            safeVolumeLimitPercent = s.safeVolumeLimitPercent,
            speed = s.playbackSpeed,
            pitchSemitones = s.playbackPitchSemitones,
            playPauseFade = s.playPauseFadeEnabled,
        )
    }

    private fun syncHardwareMonitorsWithState() {
        val s = _settings.value
        val isPlaying = playbackState.value.isPlaying
        shakeManager?.updateState(active = isPlaying && s.shakeToChangeEnabled, sensitivityValue = s.shakeSensitivity)
        container.audioRoutingMonitor.pauseOnWiredUnplug = s.pauseOnWiredUnplug
        container.audioRoutingMonitor.pauseOnBluetoothDisconnect = s.pauseOnBluetoothDisconnect
        container.audioRoutingMonitor.resumeOnReconnect = s.resumeOnReconnect
        container.proximityGestureManager.updateConfiguration(
            nextEnabled = s.touchlessNextEnabled,
            prevEnabled = s.touchlessPrevEnabled,
            sensitivity = s.touchlessSensitivity,
            pocketEnabled = s.pocketModeEnabled,
            isPlaying = isPlaying,
        )
    }

    override fun onCleared() {
        shakeManager?.unregister()
        container.proximityGestureManager.release()
        container.audioRoutingMonitor.stop()
        container.rtaAndLiveMicEngine.releaseAll()
        container.visualizerMonitor.stop()
        container.speakerTestEngine.stop()
        container.ringtoneMakerEngine.releasePreview()
        container.voiceRecorderEngine.release()
        container.tvCastManager.stopDiscovery()
        super.onCleared()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MusicViewModel(container) as T
        }
    }
}
