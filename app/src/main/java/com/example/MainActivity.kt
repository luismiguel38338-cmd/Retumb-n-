package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.audio.EXTRA_ALARM_RING
import com.example.ui.components.ToolsHubSheet
import com.example.ui.navigation.RetumberoRoute
import com.example.ui.screens.AbRepeatScreen
import com.example.ui.screens.AlarmRingingScreen
import com.example.ui.screens.AndroidAutoScreen
import com.example.ui.screens.AutoCoverArtScreen
import com.example.ui.screens.AutoGenreEqScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.BassEngineScreen
import com.example.ui.screens.CarModeScreen
import com.example.ui.screens.CastToTvScreen
import com.example.ui.screens.ConverterScreen
import com.example.ui.screens.DisconnectPauseScreen
import com.example.ui.screens.DuplicateCleanerScreen
import com.example.ui.screens.EditTrackScreen
import com.example.ui.screens.EffectsScreen
import com.example.ui.screens.ElBajoScreen
import com.example.ui.screens.EqPerSongScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.EquipoMusicologoScreen
import com.example.ui.screens.EvenVolumeScreen
import com.example.ui.screens.FloatingPlayerScreen
import com.example.ui.screens.FoldersScreen
import com.example.ui.screens.GenresExploreScreen
import com.example.ui.screens.HeadsetButtonsScreen
import com.example.ui.screens.HiddenFoldersScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InitialSetupScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LiveMicScreen
import com.example.ui.screens.LiveProcessorScreen
import com.example.ui.screens.MusicAlarmScreen
import com.example.ui.screens.NewSongsScanScreen
import com.example.ui.screens.PartyModeScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PocketLockOverlay
import com.example.ui.screens.PocketModeScreen
import com.example.ui.screens.ResumeListeningScreen
import com.example.ui.screens.RingtoneMakerScreen
import com.example.ui.screens.RtaAnalyzerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShakeToSkipScreen
import com.example.ui.screens.ShareTrackScreen
import com.example.ui.screens.SleepTimerScreen
import com.example.ui.screens.SongCutterScreen
import com.example.ui.screens.SortLibraryScreen
import com.example.ui.screens.SpeakerTestScreen
import com.example.ui.screens.SpeedPitchScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SubwooferConnectionScreen
import com.example.ui.screens.TermsConditionsScreen
import com.example.ui.screens.TouchlessControlScreen
import com.example.ui.screens.TutorialOverlay
import com.example.ui.screens.VideosScreen
import com.example.ui.screens.VocalRemoverScreen
import com.example.ui.screens.VoiceRecorderScreen
import com.example.ui.screens.VoiceSearchScreen
import com.example.ui.screens.VolumeMemoryScreen
import com.example.ui.screens.WidgetGuideScreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RetumberoTheme
import com.example.ui.viewmodel.MusicViewModel
import com.example.ui.viewmodel.acknowledgeAllNewSongs
import com.example.ui.viewmodel.activateSleepTimer
import com.example.ui.viewmodel.activeAudioSummary
import com.example.ui.viewmodel.addPickedVideoUri
import com.example.ui.viewmodel.analyzeAllTracksReplayGain
import com.example.ui.viewmodel.applyRtaSuggestionToEqualizer
import com.example.ui.viewmodel.audioOutputs
import com.example.ui.viewmodel.buildDuplicateDeleteIntent
import com.example.ui.viewmodel.canScheduleExactAlarms
import com.example.ui.viewmodel.cancelSleepTimerNow
import com.example.ui.viewmodel.clearAbLoop
import com.example.ui.viewmodel.clearAllSavedTrackEq
import com.example.ui.viewmodel.clearConvertStatus
import com.example.ui.viewmodel.convertTrackOffline
import com.example.ui.viewmodel.deleteDuplicatesLegacy
import com.example.ui.viewmodel.deleteVoiceRecording
import com.example.ui.viewmodel.dismissPocketLock
import com.example.ui.viewmodel.estimateConvertSizeMb
import com.example.ui.viewmodel.exportBackupToUri
import com.example.ui.viewmodel.extractCutterWaveform
import com.example.ui.viewmodel.hasProximitySensor
import com.example.ui.viewmodel.isNetworkAvailable
import com.example.ui.viewmodel.liveMicActive
import com.example.ui.viewmodel.liveMicHowlingWarning
import com.example.ui.viewmodel.markAbPointA
import com.example.ui.viewmodel.markAbPointB
import com.example.ui.viewmodel.openBluetoothSettings
import com.example.ui.viewmodel.openCastSettings
import com.example.ui.viewmodel.playVoiceRecording
import com.example.ui.viewmodel.refreshLocalVideos
import com.example.ui.viewmodel.refreshTvRoutes
import com.example.ui.viewmodel.removeSavedTrackEq
import com.example.ui.viewmodel.resolveTrackGenreLabel
import com.example.ui.viewmodel.restoreBackupFromUri
import com.example.ui.viewmodel.resumeTrackFromProgress
import com.example.ui.viewmodel.rtaState
import com.example.ui.viewmodel.saveCurrentEqForTrack
import com.example.ui.viewmodel.saveEditedTrack
import com.example.ui.viewmodel.saveMusicAlarm
import com.example.ui.viewmodel.searchMissingCovers
import com.example.ui.viewmodel.selectTvRoute
import com.example.ui.viewmodel.setAutoGenreEqEnabled
import com.example.ui.viewmodel.setAutoScanNewSongs
import com.example.ui.viewmodel.setEqProMode
import com.example.ui.viewmodel.setGenreFilter
import com.example.ui.viewmodel.setGenrePresetMapping
import com.example.ui.viewmodel.setHeadsetMultiTapEnabled
import com.example.ui.viewmodel.setLiveMicEcho
import com.example.ui.viewmodel.setLiveMicReverb
import com.example.ui.viewmodel.setLiveMicVolume
import com.example.ui.viewmodel.setLiveProcessorActive
import com.example.ui.viewmodel.setLiveRestorerLevelPercent
import com.example.ui.viewmodel.setLiveSweepHz
import com.example.ui.viewmodel.setLiveTubeDrivePercent
import com.example.ui.viewmodel.setLiveTubeStripEnabled
import com.example.ui.viewmodel.setLiveWarmthPercent
import com.example.ui.viewmodel.setLiveWidePercent
import com.example.ui.viewmodel.setOutputVolumePreset
import com.example.ui.viewmodel.setPauseOnBluetoothDisconnect
import com.example.ui.viewmodel.setPauseOnWiredUnplug
import com.example.ui.viewmodel.setPerSongEqEnabled
import com.example.ui.viewmodel.setPocketModeEnabled
import com.example.ui.viewmodel.setRememberVolumePerOutput
import com.example.ui.viewmodel.setResumeOnReconnect
import com.example.ui.viewmodel.setTouchlessNextEnabled
import com.example.ui.viewmodel.setTouchlessPrevEnabled
import com.example.ui.viewmodel.setTouchlessSensitivity
import com.example.ui.viewmodel.setVocalRemoverEnabled
import com.example.ui.viewmodel.setVocalRemoverPercent
import com.example.ui.viewmodel.snoozeRingingAlarm
import com.example.ui.viewmodel.startRtaAnalyzer
import com.example.ui.viewmodel.startTvDiscovery
import com.example.ui.viewmodel.startVoiceRecording
import com.example.ui.viewmodel.stopLiveMic
import com.example.ui.viewmodel.stopRingingAlarm
import com.example.ui.viewmodel.stopRtaAnalyzer
import com.example.ui.viewmodel.stopTvDiscovery
import com.example.ui.viewmodel.stopVoiceRecordingAndSave
import com.example.ui.viewmodel.toggleHiddenFolder
import com.example.ui.viewmodel.toggleLiveMic
import com.example.ui.viewmodel.trimSongAndSaveNewFile
import com.example.ui.viewmodel.tvDevices
import com.example.ui.viewmodel.updateLiveEqKnob
import com.example.ui.viewmodel.updateMiniEqMacroBand
import com.example.ui.viewmodel.updateProEqBand
import com.example.ui.viewmodel.voiceElapsedMs
import com.example.ui.viewmodel.voiceIsRecording
import com.example.ui.viewmodel.voiceWaveformBars

class MainActivity : ComponentActivity() {

    private val viewModel: MusicViewModel by viewModels {
        MusicViewModel.Factory((application as RetumberoApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.attachShakeContext(this)
        handleAlarmIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            val settings by viewModel.appSettings.collectAsStateWithLifecycle()

            DisposableEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            RetumberoTheme {
                RetumberoRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAlarmIntent(intent)
    }

    private fun handleAlarmIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_ALARM_RING, false) == true) {
            (application as RetumberoApp).container.musicAlarmScheduler.onAlarmFired()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val result = super.onKeyDown(keyCode, event)
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            viewModel.syncSystemVolume()
        }
        return result
    }
}

private enum class StartupPhase {
    SPLASH,
    TERMS,
    INITIAL_SETUP,
    TUTORIAL_ON_HOME,
    READY,
}

@Composable
private fun RetumberoRoot(viewModel: MusicViewModel) {
    val context = LocalContext.current

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    fun checkAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
    }

    var hasAudioPermission by remember { mutableStateOf(checkAudioPermission()) }
    var askedRuntimeOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { results ->
            val granted = results[audioPermission] == true || checkAudioPermission()
            hasAudioPermission = granted
            viewModel.onPermissionUpdated(granted)
        },
    )

    fun launchAudioPermissionDialog() {
        val perms = buildList {
            add(audioPermission)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permissionLauncher.launch(perms)
    }

    LaunchedEffect(Unit) {
        val initial = checkAudioPermission()
        hasAudioPermission = initial
        viewModel.onPermissionUpdated(initial)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val current = checkAudioPermission()
        if (current != hasAudioPermission) {
            hasAudioPermission = current
            viewModel.onPermissionUpdated(current)
        }
        viewModel.syncSystemVolume()
    }

    // Flujo de entrada RETUMBÓN RD:
    // 1. Bienvenida (~1s) mientras carga la biblioteca detrás ->
    // 2. Términos y Condiciones (solo primera vez) ->
    // 3. Panel Configura tu App (solo primera vez) ->
    // 4. Biblioteca (y en inicios siguientes, Bienvenida -> Biblioteca directo)
    val termsAccepted by viewModel.termsAccepted.collectAsStateWithLifecycle()
    val initialSetupCompleted by viewModel.initialSetupCompleted.collectAsStateWithLifecycle()
    var splashTimerFinished by remember { mutableStateOf(false) }
    var startupPhase by remember { mutableStateOf(StartupPhase.SPLASH) }
    var tutorialStepIndex by remember { mutableIntStateOf(0) }
    val tutorialZoneBounds = remember { mutableStateMapOf<Int, Rect>() }

    LaunchedEffect(splashTimerFinished, termsAccepted, initialSetupCompleted) {
        if (splashTimerFinished && startupPhase == StartupPhase.SPLASH) {
            val accepted = termsAccepted ?: return@LaunchedEffect
            val configured = initialSetupCompleted ?: return@LaunchedEffect
            startupPhase = when {
                !accepted -> StartupPhase.TERMS
                !configured -> StartupPhase.INITIAL_SETUP
                else -> StartupPhase.READY
            }
        }
    }

    // En inicios posteriores ya aceptados, si falta el permiso de audio al entrar a READY lo solicita una vez
    LaunchedEffect(startupPhase, hasAudioPermission, initialSetupCompleted) {
        if (startupPhase == StartupPhase.READY && initialSetupCompleted == true && !hasAudioPermission && !askedRuntimeOnce) {
            askedRuntimeOnce = true
            launchAudioPermissionDialog()
        }
    }

    val navController = rememberNavController()

    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val playbackErrorMessage by viewModel.playbackErrorMessage.collectAsStateWithLifecycle()
    val homeTracks by viewModel.homeVisibleTracks.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val highResTracks by viewModel.highResTracks.collectAsStateWithLifecycle()
    val filteredLibraryTracks by viewModel.filteredLibraryTracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val eqState by viewModel.equalizerState.collectAsStateWithLifecycle()
    val bassEngineState by viewModel.bassEngineState.collectAsStateWithLifecycle()
    val bassMeterBars by viewModel.bassMeterBars.collectAsStateWithLifecycle()
    val fxState by viewModel.soundEffectsState.collectAsStateWithLifecycle()
    val settings by viewModel.appSettings.collectAsStateWithLifecycle()
    val sourceMode by viewModel.sourceMode.collectAsStateWithLifecycle()
    val stereoFlash by viewModel.stereoStatusFlash.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val spectrumBars by viewModel.spectrumBars.collectAsStateWithLifecycle()
    val currentLyrics by viewModel.currentLyrics.collectAsStateWithLifecycle()
    val audioSessionId by viewModel.audioSessionIdFlow.collectAsStateWithLifecycle()
    val partyVisualizerFrame by viewModel.partyVisualizerFrame.collectAsStateWithLifecycle()
    val partyBassLights by viewModel.partyBassLights.collectAsStateWithLifecycle()
    val partySensitivity by viewModel.partySensitivity.collectAsStateWithLifecycle()
    val speakerFreqHz by viewModel.speakerFreqHz.collectAsStateWithLifecycle()
    val speakerChannelMode by viewModel.speakerChannelMode.collectAsStateWithLifecycle()
    val speakerTestPlaying by viewModel.speakerTestPlaying.collectAsStateWithLifecycle()
    val speakerTestDb by viewModel.speakerTestDb.collectAsStateWithLifecycle()
    val ringtonePreviewPlaying by viewModel.ringtonePreviewPlaying.collectAsStateWithLifecycle()
    val dangerousLevelAlert by viewModel.dangerousLevelAlert.collectAsStateWithLifecycle()
    val isAlarmRinging by viewModel.isAlarmRinging.collectAsStateWithLifecycle()

    // Extra 20 features states
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val duplicateGroups by viewModel.duplicateGroups.collectAsStateWithLifecycle()
    val metadataOverrides by viewModel.metadataOverrides.collectAsStateWithLifecycle()
    val playbackHistory by viewModel.playbackHistory.collectAsStateWithLifecycle()
    val resumeItems by viewModel.resumeItems.collectAsStateWithLifecycle()
    val alarmConfig by viewModel.alarmConfig.collectAsStateWithLifecycle()
    val voiceRecordings by viewModel.voiceRecordings.collectAsStateWithLifecycle()
    val voiceIsRecording by viewModel.voiceIsRecording.collectAsStateWithLifecycle()
    val voiceElapsedMs by viewModel.voiceElapsedMs.collectAsStateWithLifecycle()
    val voiceWaveformBars by viewModel.voiceWaveformBars.collectAsStateWithLifecycle()
    val replayGainCache by viewModel.replayGainCache.collectAsStateWithLifecycle()
    val lastBackupMs by viewModel.lastBackupMs.collectAsStateWithLifecycle()
    val localVideos by viewModel.localVideos.collectAsStateWithLifecycle()
    val autoCoverResults by viewModel.autoCoverResults.collectAsStateWithLifecycle()
    val isSearchingCovers by viewModel.isSearchingCovers.collectAsStateWithLifecycle()
    val coverSearchStatus by viewModel.coverSearchStatus.collectAsStateWithLifecycle()
    val isConverting by viewModel.isConverting.collectAsStateWithLifecycle()
    val convertStatus by viewModel.convertStatus.collectAsStateWithLifecycle()
    val evenVolumeScanning by viewModel.evenVolumeScanning.collectAsStateWithLifecycle()
    val evenVolumeProgress by viewModel.evenVolumeProgress.collectAsStateWithLifecycle()
    val tvDevices by viewModel.tvDevices.collectAsStateWithLifecycle()
    val audioOutputs by viewModel.audioOutputs.collectAsStateWithLifecycle()
    val activeAudioSummary by viewModel.activeAudioSummary.collectAsStateWithLifecycle()

    // Estados Prompt 7 (Pantallas 33–54)
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val newTracksList by viewModel.newTracksList.collectAsStateWithLifecycle()
    val bassPunch by viewModel.bassPunchFlow.collectAsStateWithLifecycle()
    val perTrackEqMap by viewModel.perTrackEqMap.collectAsStateWithLifecycle()
    val genrePresetMap by viewModel.genrePresetMap.collectAsStateWithLifecycle()
    val outputVolumeMap by viewModel.outputVolumeMap.collectAsStateWithLifecycle()
    val activeAutoEqReason by viewModel.activeAutoEqReason.collectAsStateWithLifecycle()
    val activeAudioRoute by viewModel.activeAudioRoute.collectAsStateWithLifecycle()
    val isPocketLocked by viewModel.isPocketLocked.collectAsStateWithLifecycle()
    val proximityNear by viewModel.proximityNear.collectAsStateWithLifecycle()
    val lastScanTimestampMs by viewModel.lastScanTimestampMs.collectAsStateWithLifecycle()
    val rtaState by viewModel.rtaState.collectAsStateWithLifecycle()
    val liveMicActive by viewModel.liveMicActive.collectAsStateWithLifecycle()
    val liveMicHowlingWarning by viewModel.liveMicHowlingWarning.collectAsStateWithLifecycle()
    val liveProcessorState by viewModel.liveProcessorState.collectAsStateWithLifecycle()
    val liveTelemetry by viewModel.liveTelemetry.collectAsStateWithLifecycle()

    var showToolsHubSheet by remember { mutableStateOf(false) }

    fun navigateTopLevel(route: RetumberoRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        if (startupPhase == StartupPhase.READY || startupPhase == StartupPhase.TUTORIAL_ON_HOME) {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = RetumberoRoute.Library(),
                    ) {
                    composable<RetumberoRoute.Home> {
                        HomeScreen(
                            playbackState = playbackState,
                            tracks = homeTracks,
                            equalizerState = eqState,
                            effectsState = fxState,
                            sourceMode = sourceMode,
                            stereoFlash = stereoFlash,
                            isScanning = isScanning,
                            hasAudioPermission = hasAudioPermission,
                            onRequestAudioPermission = ::launchAudioPermissionDialog,
                            onVolumeChange = viewModel::setCarVolume,
                            onBassClick = viewModel::toggleBassFromStereo,
                            onEqClick = viewModel::cycleEqPresetFromStereo,
                            onOpenLocalAudioFile = viewModel::openExternalAudioUri,
                            onSrcClick = viewModel::cycleSourceModeFromStereo,
                            onBandClick = { viewModel.setEqProMode(!eqState.isProMode) },
                            onModeClick = viewModel::toggleRetumbeMode,
                            onPlayPauseClick = viewModel::togglePlayPause,
                            onPreviousClick = viewModel::previousTrack,
                            onNextClick = viewModel::nextTrack,
                            onSeekTo = viewModel::seekTo,
                            onTrackClick = { track ->
                                viewModel.playTrack(track, homeTracks)
                            },
                            onOpenPlayer = { navigateTopLevel(RetumberoRoute.Player) },
                            onOpenSettings = { navigateTopLevel(RetumberoRoute.Settings) },
                            onOpenCarMode = { navController.navigate(RetumberoRoute.CarMode) },
                            onOpenPartyMode = { navController.navigate(RetumberoRoute.PartyMode) },
                            onOpenSpeakerTest = { navController.navigate(RetumberoRoute.SpeakerTest) },
                            onOpenRingtoneMaker = {
                                navController.navigate(RetumberoRoute.RingtoneMaker(playbackState.currentTrack?.id))
                            },
                            onOpenSubwoofer = { navController.navigate(RetumberoRoute.SubwooferConnection) },
                            onOpenFolders = { navController.navigate(RetumberoRoute.Folders) },
                            onOpenVideos = { navController.navigate(RetumberoRoute.Videos) },
                            onOpenVoiceRecorder = { navController.navigate(RetumberoRoute.VoiceRecorder) },
                            onOpenLiveProcessor = { navController.navigate(RetumberoRoute.LiveProcessor) },
                            onOpenToolsHub = { showToolsHubSheet = true },
                            onRescanClick = viewModel::rescanLibrary,
                            onTutorialZoneBounds = { zoneIdx, rect ->
                                tutorialZoneBounds[zoneIdx] = rect
                            },
                        )
                    }

                    composable<RetumberoRoute.Player> {
                        val isFav = playbackState.currentTrack?.id?.let { it in favoriteIds } ?: false
                        PlayerScreen(
                            playbackState = playbackState,
                            playbackErrorMessage = playbackErrorMessage,
                            isFavorite = isFav,
                            showLyricsSetting = settings.showLyrics,
                            currentLyrics = currentLyrics,
                            playlists = playlists,
                            hasAudioPermission = hasAudioPermission,
                            onRequestAudioPermission = ::launchAudioPermissionDialog,
                            onPlayPauseClick = viewModel::togglePlayPause,
                            onPreviousClick = viewModel::previousTrack,
                            onNextClick = viewModel::nextTrack,
                            onSeekTo = viewModel::seekTo,
                            onToggleShuffle = viewModel::toggleShuffle,
                            onCycleRepeat = viewModel::cycleRepeatMode,
                            onToggleFavorite = {
                                playbackState.currentTrack?.let { viewModel.toggleFavorite(it.id) }
                            },
                            onAddToPlaylist = viewModel::addTrackToPlaylist,
                            onNavigateBassEngine = { navigateTopLevel(RetumberoRoute.BassEngine) },
                            onNavigateEqualizer = { navigateTopLevel(RetumberoRoute.Equalizer) },
                            onNavigateEffects = { navigateTopLevel(RetumberoRoute.Effects) },
                            onNavigateFolders = { navController.navigate(RetumberoRoute.Folders) },
                            onNavigateToolsHub = { showToolsHubSheet = true },
                            onNavigatePartyMode = { navController.navigate(RetumberoRoute.PartyMode) },
                            onNavigateRingtoneMaker = { tid ->
                                navController.navigate(RetumberoRoute.RingtoneMaker(tid))
                            },
                            onNavigateCarMode = { navController.navigate(RetumberoRoute.CarMode) },
                            onNavigateSpeedPitch = { navController.navigate(RetumberoRoute.SpeedPitch) },
                            onNavigateEditTrack = { tid ->
                                navController.navigate(RetumberoRoute.EditTrack(tid))
                            },
                            onNavigateShareTrack = { tid ->
                                navController.navigate(RetumberoRoute.ShareTrack(tid))
                            },
                            onNavigateCastToTv = { navController.navigate(RetumberoRoute.CastToTv) },
                            onNavigateFloatingPlayer = { navController.navigate(RetumberoRoute.FloatingPlayer) },
                            onNavigateAbRepeat = { navController.navigate(RetumberoRoute.AbRepeat) },
                            onNavigateVocalRemover = { navController.navigate(RetumberoRoute.VocalRemover) },
                            onNavigateSongCutter = { tid -> navController.navigate(RetumberoRoute.SongCutter(tid)) },
                            onNavigateTab = ::navigateTopLevel,
                        )
                    }

                    composable<RetumberoRoute.BassEngine> {
                        val isFav = playbackState.currentTrack?.id?.let { it in favoriteIds } ?: false
                        BassEngineScreen(
                            bassState = bassEngineState,
                            eqMasterEnabled = eqState.enabled,
                            bassMeterBars = bassMeterBars,
                            playbackState = playbackState,
                            isFavorite = isFav,
                            onToggleEnabled = viewModel::setBassEngineEnabled,
                            onIntensityChange = viewModel::setBassEngineIntensity,
                            onSweepHzChange = viewModel::setBassEngineSweepHz,
                            onWidthChange = viewModel::setBassEngineWidth,
                            onPlayPauseClick = viewModel::togglePlayPause,
                            onPreviousClick = viewModel::previousTrack,
                            onNextClick = viewModel::nextTrack,
                            onToggleFavorite = {
                                playbackState.currentTrack?.let { viewModel.toggleFavorite(it.id) }
                            },
                            onOpenPlayer = { navigateTopLevel(RetumberoRoute.Player) },
                            onSelectDspRoute = ::navigateTopLevel,
                            onNavigateTab = ::navigateTopLevel,
                        )
                    }

                    composable<RetumberoRoute.Equalizer> {
                        val isFav = playbackState.currentTrack?.id?.let { it in favoriteIds } ?: false
                        EqualizerScreen(
                            eqState = eqState,
                            playbackState = playbackState,
                            isFavorite = isFav,
                            activeAutoEqReason = activeAutoEqReason,
                            onToggleEnabled = viewModel::toggleEqualizerEnabled,
                            onSelectPreset = viewModel::selectEqPreset,
                            onProBandChange = viewModel::updateProEqBand,
                            onPlayPauseClick = viewModel::togglePlayPause,
                            onPreviousClick = viewModel::previousTrack,
                            onNextClick = viewModel::nextTrack,
                            onToggleFavorite = {
                                playbackState.currentTrack?.let { viewModel.toggleFavorite(it.id) }
                            },
                            onOpenPlayer = { navigateTopLevel(RetumberoRoute.Player) },
                            onOpenSettings = { navigateTopLevel(RetumberoRoute.Settings) },
                            onOpenEqPerSong = { navController.navigate(RetumberoRoute.EqPerSong) },
                            onOpenAutoGenreEq = { navController.navigate(RetumberoRoute.AutoGenreEq) },
                            onOpenRtaAnalyzer = { navController.navigate(RetumberoRoute.RtaAnalyzer) },
                            onSelectDspRoute = ::navigateTopLevel,
                            onNavigateTab = ::navigateTopLevel,
                        )
                    }

                    composable<RetumberoRoute.Effects> {
                        val isFav = playbackState.currentTrack?.id?.let { it in favoriteIds } ?: false
                        EffectsScreen(
                            fxState = fxState,
                            eqMasterEnabled = eqState.enabled,
                            playbackState = playbackState,
                            isFavorite = isFav,
                            onBackToDspRack = { navigateTopLevel(RetumberoRoute.BassEngine) },
                            onOpenOutputRoute = { navController.navigate(RetumberoRoute.SubwooferConnection) },
                            onToggleBassReverb = viewModel::setBassReverbEnabled,
                            onBassReverbAmountChange = viewModel::setBassReverbAmountPercent,
                            onToggleStereoExpander = viewModel::setStereoExpanderEnabled,
                            onStereoExpanderAmountChange = viewModel::setStereoExpanderAmountPercent,
                            onPlayPauseClick = viewModel::togglePlayPause,
                            onPreviousClick = viewModel::previousTrack,
                            onNextClick = viewModel::nextTrack,
                            onToggleFavorite = {
                                playbackState.currentTrack?.let { viewModel.toggleFavorite(it.id) }
                            },
                            onOpenPlayer = { navigateTopLevel(RetumberoRoute.Player) },
                            onSelectDspRoute = ::navigateTopLevel,
                            onNavigateTab = ::navigateTopLevel,
                        )
                    }

                    composable<RetumberoRoute.Library> { entry ->
                        val args = entry.toRoute<RetumberoRoute.Library>()
                        val newIds = remember(newTracksList) { newTracksList.map { it.id }.toSet() }
                        LibraryScreen(
                            focusSearchOnStart = args.focusSearch,
                            searchQuery = searchQuery,
                            activeGenreFilter = settings.genreFilter,
                            tracks = filteredLibraryTracks,
                            allTracks = allTracks,
                            highResTracks = highResTracks,
                            newTrackIds = newIds,
                            albums = albums,
                            artists = artists,
                            genres = genres,
                            playlists = playlists,
                            favoriteIds = favoriteIds,
                            playbackState = playbackState,
                            hasAudioPermission = hasAudioPermission,
                            isScanning = isScanning,
                            onRequestAudioPermission = ::launchAudioPermissionDialog,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onClearGenreFilter = { viewModel.setGenreFilter("Todas") },
                            onPlayTrack = viewModel::playTrack,
                            onPlayAllShuffled = { list ->
                                if (list.isNotEmpty()) {
                                    viewModel.playTracksFromStart(list.shuffled())
                                }
                            },
                            onPlayNextInQueue = viewModel::playNextInQueue,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onCreatePlaylist = viewModel::createPlaylist,
                            onAddTrackToPlaylist = viewModel::addTrackToPlaylist,
                            onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onPlayPauseClick = viewModel::togglePlayPause,
                            onOpenPlayer = { navigateTopLevel(RetumberoRoute.Player) },
                            onOpenVoiceSearch = { navController.navigate(RetumberoRoute.VoiceSearch) },
                            onOpenSortLibrary = { navController.navigate(RetumberoRoute.SortLibrary) },
                            onOpenNewSongsScan = { navController.navigate(RetumberoRoute.NewSongsScan) },
                            onOpenGenresExplore = { navController.navigate(RetumberoRoute.GenresExplore) },
                            onOpenSongCutter = { tid -> navController.navigate(RetumberoRoute.SongCutter(tid)) },
                            onOpenRingtoneMaker = { tid ->
                                navController.navigate(RetumberoRoute.RingtoneMaker(tid))
                            },
                            onEditTrack = { tid -> navController.navigate(RetumberoRoute.EditTrack(tid)) },
                            onShareTrack = { tid -> navController.navigate(RetumberoRoute.ShareTrack(tid)) },
                            onOpenFolders = { navController.navigate(RetumberoRoute.Folders) },
                            onOpenSettings = { navigateTopLevel(RetumberoRoute.Settings) },
                            onOpenToolsHub = { showToolsHubSheet = true },
                            onRescanLibrary = viewModel::rescanLibrary,
                            onNavigateTab = ::navigateTopLevel,
                        )
                    }

                    composable<RetumberoRoute.Search> {
                        SearchScreen(
                            searchQuery = searchQuery,
                            allTracks = allTracks,
                            filteredTracks = filteredLibraryTracks,
                            favoriteIds = favoriteIds,
                            playbackState = playbackState,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onPlayTrack = viewModel::playTrack,
                            onPlayNextInQueue = viewModel::playNextInQueue,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onPlayPauseClick = viewModel::togglePlayPause,
                            onPreviousClick = viewModel::previousTrack,
                            onNextClick = viewModel::nextTrack,
                            onOpenPlayer = { navigateTopLevel(RetumberoRoute.Player) },
                            onOpenVoiceSearch = { navController.navigate(RetumberoRoute.VoiceSearch) },
                            onOpenSongCutter = { tid -> navController.navigate(RetumberoRoute.SongCutter(tid)) },
                            onOpenRingtoneMaker = { tid ->
                                navController.navigate(RetumberoRoute.RingtoneMaker(tid))
                            },
                            onEditTrack = { tid -> navController.navigate(RetumberoRoute.EditTrack(tid)) },
                            onNavigateTab = ::navigateTopLevel,
                        )
                    }

                    composable<RetumberoRoute.Settings> {
                        SettingsScreen(
                            settings = settings,
                            bassEngineEnabled = bassEngineState.enabled,
                            sleepRemainingSec = playbackState.sleepTimerRemainingSec,
                            onToggleBassEngine = viewModel::setBassEngineEnabled,
                            onToggleSpeakerProtection = viewModel::setSpeakerProtection,
                            onSafeVolumeLimitChange = viewModel::setSafeVolumeLimitPercent,
                            onToggleSmoothEq = viewModel::setSmoothEqTransitions,
                            onSelectCrossfade = viewModel::setCrossfadeSeconds,
                            onToggleGapless = viewModel::setGaplessPlayback,
                            onSelectSleepTimer = viewModel::setSleepTimer,
                            onOpenSleepTimer = { navController.navigate(RetumberoRoute.SleepTimer) },
                            onToggleKeepScreenOn = viewModel::setKeepScreenOn,
                            onResetAllSettings = viewModel::resetAllSettings,
                            onWithdrawConsent = {
                                viewModel.withdrawTermsConsent()
                                startupPhase = StartupPhase.TERMS
                            },
                            onRedoInitialSetup = {
                                startupPhase = StartupPhase.INITIAL_SETUP
                            },
                            onNavigateTab = ::navigateTopLevel,
                        )
                    }

                    composable<RetumberoRoute.PartyMode> {
                        PartyModeScreen(
                            playbackState = playbackState,
                            audioSessionId = audioSessionId,
                            visualizerFrame = partyVisualizerFrame,
                            pcmSpectrumBars = spectrumBars,
                            bassLightsEnabled = partyBassLights,
                            sensitivity = partySensitivity,
                            onStartVisualizer = viewModel::startPartyVisualizer,
                            onStopVisualizer = viewModel::stopPartyVisualizer,
                            onBassLightsChange = viewModel::setPartyBassLights,
                            onSensitivityChange = viewModel::setPartySensitivity,
                            onPlayPauseClick = viewModel::togglePlayPause,
                            onBack = { navController.popBackStack() },
                            onOpenCarMode = { navController.navigate(RetumberoRoute.CarMode) },
                            onOpenSpeakerTest = { navController.navigate(RetumberoRoute.SpeakerTest) },
                            onOpenRingtoneMaker = {
                                navController.navigate(RetumberoRoute.RingtoneMaker(playbackState.currentTrack?.id))
                            },
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                        )
                    }

                    composable<RetumberoRoute.SpeakerTest> {
                        SpeakerTestScreen(
                            frequencyHz = speakerFreqHz,
                            channelMode = speakerChannelMode,
                            isPlaying = speakerTestPlaying,
                            outputLevelDb = speakerTestDb,
                            onFrequencyChange = viewModel::setSpeakerFrequency,
                            onQuickFrequencyClick = viewModel::selectQuickSpeakerFrequency,
                            onToggleTone = viewModel::toggleSpeakerTest,
                            onSelectChannel = viewModel::toggleSpeakerChannel,
                            onStopTone = viewModel::stopSpeakerTest,
                            onBack = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onOpenPartyMode = { navController.navigate(RetumberoRoute.PartyMode) },
                            onOpenRingtoneMaker = {
                                navController.navigate(RetumberoRoute.RingtoneMaker(playbackState.currentTrack?.id))
                            },
                        )
                    }

                    composable<RetumberoRoute.RingtoneMaker> { entry ->
                        val args = entry.toRoute<RetumberoRoute.RingtoneMaker>()
                        val initialTrack = remember(args.trackId, allTracks, playbackState.currentTrack) {
                            args.trackId?.let { id -> allTracks.firstOrNull { it.id == id } }
                                ?: playbackState.currentTrack
                                ?: allTracks.firstOrNull()
                        }
                        RingtoneMakerScreen(
                            allTracks = allTracks,
                            initialTrack = initialTrack,
                            isPreviewPlaying = ringtonePreviewPlaying,
                            onExtractWaveform = viewModel::extractWaveformForTrack,
                            onTogglePreview = viewModel::toggleRingtonePreview,
                            onStopPreview = viewModel::stopRingtonePreview,
                            onSaveTone = viewModel::saveRingtone,
                            onBack = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                        )
                    }

                    composable<RetumberoRoute.CarMode> {
                        CarModeScreen(
                            playbackState = playbackState,
                            retumbeActive = fxState.retumbeMode,
                            onPlayPauseClick = viewModel::togglePlayPause,
                            onPreviousClick = viewModel::previousTrack,
                            onNextClick = viewModel::nextTrack,
                            onSeekTo = viewModel::seekTo,
                            onToggleRetumbe = viewModel::toggleRetumbeMode,
                            onOpenEqualizer = { navigateTopLevel(RetumberoRoute.Equalizer) },
                            onOpenPartyMode = { navController.navigate(RetumberoRoute.PartyMode) },
                            onOpenSpeakerTest = { navController.navigate(RetumberoRoute.SpeakerTest) },
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onExitCarMode = { navController.popBackStack() },
                        )
                    }

                    // --- Screens 11..32 (20 New Prompt 5 Features) ---

                    composable<RetumberoRoute.SubwooferConnection> {
                        SubwooferConnectionScreen(
                            fxState = fxState,
                            audioOutputs = audioOutputs,
                            activeAudioSummary = activeAudioSummary,
                            onStartDiscovery = viewModel::startTvDiscovery,
                            onStopDiscovery = viewModel::stopTvDiscovery,
                            onOpenBluetoothSettings = viewModel::openBluetoothSettings,
                            onApplyChanges = viewModel::applySubwooferAndOutput,
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                            onOpenElBajo = { navController.navigate(RetumberoRoute.ElBajo) },
                        )
                    }

                    composable<RetumberoRoute.EditTrack> { entry ->
                        val args = entry.toRoute<RetumberoRoute.EditTrack>()
                        val initialTrack = remember(args.trackId, allTracks, playbackState.currentTrack) {
                            args.trackId?.let { id -> allTracks.firstOrNull { it.id == id } }
                                ?: playbackState.currentTrack
                                ?: allTracks.firstOrNull()
                        }
                        EditTrackScreen(
                            allTracks = allTracks,
                            initialTrack = initialTrack,
                            onSaveChanges = viewModel::saveEditedTrack,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.DuplicateCleaner> {
                        DuplicateCleanerScreen(
                            duplicateGroups = duplicateGroups,
                            onBuildDeleteIntent = viewModel::buildDuplicateDeleteIntent,
                            onDeleteLegacy = viewModel::deleteDuplicatesLegacy,
                            onRefreshLibrary = viewModel::rescanLibrary,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.ShareTrack> { entry ->
                        val args = entry.toRoute<RetumberoRoute.ShareTrack>()
                        val initialTrack = remember(args.trackId, allTracks, playbackState.currentTrack) {
                            args.trackId?.let { id -> allTracks.firstOrNull { it.id == id } }
                                ?: playbackState.currentTrack
                                ?: allTracks.firstOrNull()
                        }
                        ShareTrackScreen(
                            allTracks = allTracks,
                            initialTrack = initialTrack,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.VoiceRecorder> {
                        VoiceRecorderScreen(
                            isRecording = voiceIsRecording,
                            elapsedMs = voiceElapsedMs,
                            waveformBars = voiceWaveformBars,
                            recordings = voiceRecordings,
                            onStartRecording = viewModel::startVoiceRecording,
                            onStopRecording = viewModel::stopVoiceRecordingAndSave,
                            onPlayRecording = viewModel::playVoiceRecording,
                            onDeleteRecording = viewModel::deleteVoiceRecording,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.SpeedPitch> {
                        SpeedPitchScreen(
                            currentSpeed = settings.playbackSpeed,
                            currentPitchSemitones = settings.playbackPitchSemitones,
                            onApplySpeedPitch = viewModel::setSpeedAndPitch,
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.BackupRestore> {
                        BackupRestoreScreen(
                            lastBackupMs = lastBackupMs,
                            onExportBackup = viewModel::exportBackupToUri,
                            onImportBackup = viewModel::restoreBackupFromUri,
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.MusicAlarm> {
                        MusicAlarmScreen(
                            config = alarmConfig,
                            allTracks = allTracks,
                            canScheduleExact = viewModel::canScheduleExactAlarms,
                            onSaveAlarm = viewModel::saveMusicAlarm,
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.Folders> {
                        FoldersScreen(
                            folders = folders,
                            allTracks = allTracks,
                            currentTrackId = playbackState.currentTrack?.id,
                            onPlayTrack = viewModel::playTrack,
                            onOpenHiddenFolders = { navController.navigate(RetumberoRoute.HiddenFolders) },
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.Videos> {
                        VideosScreen(
                            videos = localVideos,
                            onRefreshVideos = viewModel::refreshLocalVideos,
                            onAddPickedVideoUri = viewModel::addPickedVideoUri,
                            onPauseMusicPlayback = viewModel::pauseIfPlaying,
                            onOpenEqualizer = { navigateTopLevel(RetumberoRoute.Equalizer) },
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.EvenVolume> {
                        EvenVolumeScreen(
                            enabled = settings.evenVolumeEnabled,
                            analyzedCount = replayGainCache.size,
                            totalCount = allTracks.size,
                            isScanning = evenVolumeScanning,
                            scanProgress = evenVolumeProgress,
                            onToggleEnabled = viewModel::setEvenVolumeEnabled,
                            onAnalyzeLibrary = viewModel::analyzeAllTracksReplayGain,
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.HiddenFolders> {
                        HiddenFoldersScreen(
                            folders = folders,
                            onToggleHiddenFolder = viewModel::toggleHiddenFolder,
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.CastToTv> {
                        CastToTvScreen(
                            devices = tvDevices,
                            currentTrackTitle = playbackState.currentTrack?.title,
                            onStartDiscovery = viewModel::startTvDiscovery,
                            onStopDiscovery = viewModel::stopTvDiscovery,
                            onRefreshRoutes = viewModel::refreshTvRoutes,
                            onSelectDevice = viewModel::selectTvRoute,
                            onOpenCastSettings = viewModel::openCastSettings,
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.AndroidAuto> {
                        AndroidAutoScreen(
                            playbackState = playbackState,
                            eqEnabled = eqState.enabled,
                            retumbeActive = fxState.retumbeMode,
                            trackCount = allTracks.size,
                            onToggleEq = viewModel::toggleEqualizerEnabled,
                            onToggleRetumbe = viewModel::toggleRetumbeMode,
                            onOpenCarMode = { navController.navigate(RetumberoRoute.CarMode) },
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.AutoCoverArt> {
                        AutoCoverArtScreen(
                            allTracks = allTracks,
                            metadataOverrides = metadataOverrides,
                            results = autoCoverResults,
                            isSearching = isSearchingCovers,
                            statusMessage = coverSearchStatus,
                            isOnline = viewModel::isNetworkAvailable,
                            onSearchMissingCovers = viewModel::searchMissingCovers,
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.Converter> {
                        ConverterScreen(
                            allTracks = allTracks,
                            currentTrack = playbackState.currentTrack,
                            isConverting = isConverting,
                            convertStatus = convertStatus,
                            estimateSizeMb = viewModel::estimateConvertSizeMb,
                            onConvertTrack = viewModel::convertTrackOffline,
                            onClearStatus = viewModel::clearConvertStatus,
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.ShakeToSkip> {
                        ShakeToSkipScreen(
                            enabled = settings.shakeToChangeEnabled,
                            sensitivity = settings.shakeSensitivity,
                            onToggleEnabled = viewModel::setShakeToChangeEnabled,
                            onSensitivityChange = viewModel::setShakeSensitivity,
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.History> {
                        HistoryScreen(
                            history = playbackHistory,
                            allTracks = allTracks,
                            onPlayTrack = viewModel::playTrack,
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.ResumeListening> {
                        ResumeListeningScreen(
                            resumeItems = resumeItems,
                            allTracks = allTracks,
                            onResumeTrack = viewModel::resumeTrackFromProgress,
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.FloatingPlayer> {
                        FloatingPlayerScreen(
                            enabled = settings.floatingPlayerEnabled,
                            currentTrack = playbackState.currentTrack,
                            isPlaying = playbackState.isPlaying,
                            onSetFloatingEnabled = viewModel::setFloatingPlayerEnabled,
                            onOpenSettings = { navController.navigate(RetumberoRoute.Settings) },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    // --- Pantallas Prompt 7 (33..54) ---

                    composable<RetumberoRoute.EquipoMusicologo> {
                        EquipoMusicologoScreen(
                            playbackState = playbackState,
                            eqState = eqState,
                            fxState = fxState,
                            bassPunch = bassPunch,
                            dangerousLevelAlert = dangerousLevelAlert,
                            activeAudioRoute = activeAudioRoute,
                            speakerProtectionEnabled = settings.speakerProtection,
                            onAdjustLows = { db ->
                                (0..2).forEach { viewModel.updateEqBand(it, db) }
                            },
                            onAdjustMids = { db ->
                                (3..6).forEach { viewModel.updateEqBand(it, db) }
                            },
                            onAdjustHighs = { db ->
                                (7..9).forEach { viewModel.updateEqBand(it, db) }
                            },
                            onToggleRetumbeMode = viewModel::toggleRetumbeMode,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.EqPerSong> {
                        EqPerSongScreen(
                            perSongEqEnabled = settings.perSongEqEnabled,
                            currentTrack = playbackState.currentTrack,
                            currentEqGainsDb = eqState.bandGainsDb,
                            allTracks = allTracks,
                            savedPerTrackEq = perTrackEqMap,
                            onTogglePerSongEq = viewModel::setPerSongEqEnabled,
                            onSaveCurrentForTrack = viewModel::saveCurrentEqForTrack,
                            onRemoveSavedTrack = viewModel::removeSavedTrackEq,
                            onClearAllSaved = viewModel::clearAllSavedTrackEq,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.VoiceSearch> {
                        VoiceSearchScreen(
                            allTracks = allTracks,
                            onPlayTrack = viewModel::playTrack,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.TouchlessControl> {
                        TouchlessControlScreen(
                            nextEnabled = settings.touchlessNextEnabled,
                            prevEnabled = settings.touchlessPrevEnabled,
                            sensitivity = settings.touchlessSensitivity,
                            hasProximitySensor = viewModel.hasProximitySensor,
                            proximityNear = proximityNear,
                            pocketModeEnabled = settings.pocketModeEnabled,
                            onToggleNext = viewModel::setTouchlessNextEnabled,
                            onTogglePrev = viewModel::setTouchlessPrevEnabled,
                            onSelectSensitivity = viewModel::setTouchlessSensitivity,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.RtaAnalyzer> {
                        RtaAnalyzerScreen(
                            rtaState = rtaState,
                            onStartListening = viewModel::startRtaAnalyzer,
                            onStopListening = viewModel::stopRtaAnalyzer,
                            onApplySuggestion = viewModel::applyRtaSuggestionToEqualizer,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.LiveMic> {
                        LiveMicScreen(
                            isMicActive = liveMicActive,
                            howlingWarning = liveMicHowlingWarning,
                            onToggleMic = { viewModel.toggleLiveMic() },
                            onStopMic = viewModel::stopLiveMic,
                            onVolumeChange = viewModel::setLiveMicVolume,
                            onEchoChange = viewModel::setLiveMicEcho,
                            onReverbChange = viewModel::setLiveMicReverb,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.VocalRemover> {
                        VocalRemoverScreen(
                            fxState = fxState,
                            playbackState = playbackState,
                            onToggleVocalRemover = viewModel::setVocalRemoverEnabled,
                            onVocalRemoverPercentChange = viewModel::setVocalRemoverPercent,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.GenresExplore> {
                        GenresExploreScreen(
                            genres = genres,
                            allTracks = allTracks,
                            resolveGenre = viewModel::resolveTrackGenreLabel,
                            onPlayTrack = viewModel::playTrack,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.AbRepeat> {
                        AbRepeatScreen(
                            playbackState = playbackState,
                            onExtractWaveform = viewModel::extractCutterWaveform,
                            onMarkA = viewModel::markAbPointA,
                            onMarkB = viewModel::markAbPointB,
                            onClearAb = viewModel::clearAbLoop,
                            onSeekTo = viewModel::seekTo,
                            onPlayPauseClick = viewModel::togglePlayPause,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.WidgetGuide> {
                        WidgetGuideScreen(
                            playbackState = playbackState,
                            retumbeActive = fxState.retumbeMode,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.AutoGenreEq> {
                        val detected = playbackState.currentTrack?.let {
                            viewModel.resolveTrackGenreLabel(it)
                        } ?: "Sin detectar"
                        AutoGenreEqScreen(
                            autoGenreEqEnabled = settings.autoGenreEqEnabled,
                            currentTrack = playbackState.currentTrack,
                            detectedGenreForCurrent = detected,
                            genres = genres,
                            genrePresetMap = genrePresetMap,
                            onToggleAutoGenreEq = viewModel::setAutoGenreEqEnabled,
                            onSetGenrePreset = viewModel::setGenrePresetMapping,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.SleepTimer> {
                        SleepTimerScreen(
                            settings = settings,
                            remainingSec = playbackState.sleepTimerRemainingSec,
                            totalSec = playbackState.sleepTimerTotalSec,
                            endOfTrackActive = playbackState.sleepTimerEndOfTrack,
                            onActivateTimer = viewModel::activateSleepTimer,
                            onCancelTimer = viewModel::cancelSleepTimerNow,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.DisconnectPause> {
                        DisconnectPauseScreen(
                            activeRoute = activeAudioRoute,
                            pauseOnWiredUnplug = settings.pauseOnWiredUnplug,
                            pauseOnBluetoothDisconnect = settings.pauseOnBluetoothDisconnect,
                            resumeOnReconnect = settings.resumeOnReconnect,
                            onToggleWiredUnplug = viewModel::setPauseOnWiredUnplug,
                            onToggleBluetoothDisconnect = viewModel::setPauseOnBluetoothDisconnect,
                            onToggleResumeOnReconnect = viewModel::setResumeOnReconnect,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.NewSongsScan> {
                        NewSongsScanScreen(
                            newTracks = newTracksList,
                            allTracks = allTracks,
                            isScanning = isScanning,
                            lastScanMs = lastScanTimestampMs,
                            autoScanEnabled = settings.autoScanNewSongs,
                            onRescanNow = viewModel::rescanLibrary,
                            onAcknowledgeAll = viewModel::acknowledgeAllNewSongs,
                            onToggleAutoScan = viewModel::setAutoScanNewSongs,
                            onPlayTrack = viewModel::playTrack,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.VolumeMemory> {
                        VolumeMemoryScreen(
                            rememberVolumeEnabled = settings.rememberVolumePerOutput,
                            safeVolumeLimitPercent = settings.safeVolumeLimitPercent,
                            activeRoute = activeAudioRoute,
                            outputVolumeMap = outputVolumeMap,
                            onToggleRememberVolume = viewModel::setRememberVolumePerOutput,
                            onChangeRouteVolume = viewModel::setOutputVolumePreset,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.SongCutter> { entry ->
                        val args = entry.toRoute<RetumberoRoute.SongCutter>()
                        SongCutterScreen(
                            allTracks = allTracks,
                            initialTrackId = args.trackId,
                            currentTrack = playbackState.currentTrack,
                            isPreviewPlaying = ringtonePreviewPlaying,
                            onExtractWaveform = viewModel::extractCutterWaveform,
                            onTogglePreview = viewModel::toggleRingtonePreview,
                            onStopPreview = viewModel::stopRingtonePreview,
                            onSaveTrimmed = viewModel::trimSongAndSaveNewFile,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.SortLibrary> {
                        SortLibraryScreen(
                            currentSort = settings.sortOption,
                            currentGenreFilter = settings.genreFilter,
                            genres = genres,
                            filteredCount = filteredLibraryTracks.size,
                            onSelectSort = viewModel::setSortOption,
                            onSelectGenreFilter = viewModel::setGenreFilter,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.HeadsetButtons> {
                        HeadsetButtonsScreen(
                            headsetMultiTapEnabled = settings.headsetMultiTapEnabled,
                            onToggleHeadsetMultiTap = viewModel::setHeadsetMultiTapEnabled,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.PocketMode> {
                        PocketModeScreen(
                            pocketModeEnabled = settings.pocketModeEnabled,
                            hasProximitySensor = viewModel.hasProximitySensor,
                            proximityNear = proximityNear,
                            onTogglePocketMode = viewModel::setPocketModeEnabled,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.ElBajo> {
                        ElBajoScreen(
                            playbackState = playbackState,
                            bassPunch = bassPunch,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<RetumberoRoute.LiveProcessor> {
                        LiveProcessorScreen(
                            liveState = liveProcessorState,
                            telemetry = liveTelemetry,
                            equalizerState = eqState,
                            playbackState = playbackState,
                            onBack = { navController.popBackStack() },
                            onToggleMasterEq = viewModel::setEqualizerEnabled,
                            onSetLiveActive = viewModel::setLiveProcessorActive,
                            onSetTubeStripEnabled = viewModel::setLiveTubeStripEnabled,
                            onSetTubeDrivePercent = viewModel::setLiveTubeDrivePercent,
                            onSetWarmthPercent = viewModel::setLiveWarmthPercent,
                            onUpdateLiveEqKnob = viewModel::updateLiveEqKnob,
                            onSetSweepHz = viewModel::setLiveSweepHz,
                            onSetWidePercent = viewModel::setLiveWidePercent,
                            onSetRestorerLevelPercent = viewModel::setLiveRestorerLevelPercent,
                            onPreviousClick = viewModel::previousTrack,
                            onPlayPauseClick = viewModel::togglePlayPause,
                            onNextClick = viewModel::nextTrack,
                            onOpenPlayer = { navController.navigate(RetumberoRoute.Player) },
                        )
                    }
                }
            }
        }
        }

        // Global Dangerous Audio Level Warning Banner
        AnimatedVisibility(
            visible = dangerousLevelAlert && settings.dangerousLevelWarning && startupPhase == StartupPhase.READY,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(androidx.compose.ui.graphics.Color(0xFFD93814))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Nivel peligroso",
                    tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Nivel peligroso: baja un poco el volumen o reduce los bajos",
                    color = androidx.compose.ui.graphics.Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
            }
        }

        // First-launch Tutorial Overlay over Home ("Luis Miguel", 4 steps)
        if (startupPhase == StartupPhase.TUTORIAL_ON_HOME) {
            TutorialOverlay(
                highlightRect = tutorialZoneBounds[tutorialStepIndex],
                currentStepIndex = tutorialStepIndex,
                onStepChange = { tutorialStepIndex = it },
                onFinish = {
                    viewModel.markTutorialSeen()
                    startupPhase = StartupPhase.SPLASH
                },
            )
        }

        // Pantallas del primer inicio: sin reproductor ni controles visibles
        AnimatedVisibility(
            visible = startupPhase == StartupPhase.SPLASH,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            SplashScreen(
                onFinished = { splashTimerFinished = true },
            )
        }

        AnimatedVisibility(
            visible = startupPhase == StartupPhase.TERMS,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            TermsConditionsScreen(
                onAcceptAndContinue = {
                    viewModel.acceptTermsAndContinue()
                    startupPhase = if (initialSetupCompleted == true) {
                        StartupPhase.READY
                    } else {
                        StartupPhase.INITIAL_SETUP
                    }
                },
            )
        }

        AnimatedVisibility(
            visible = startupPhase == StartupPhase.INITIAL_SETUP,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            InitialSetupScreen(
                hasAudioPermission = hasAudioPermission,
                initialBassEngineEnabled = bassEngineState.enabled,
                initialSafeVolume90Enabled = settings.safeVolumeLimitPercent <= 90,
                initialSpeakerProtectionEnabled = settings.speakerProtection,
                initialAutoCoverArtEnabled = settings.autoCoverArtEnabled,
                onRequestAudioPermission = ::launchAudioPermissionDialog,
                onStartListening = { bassOn, safe90On, protectOn, autoCoversOn ->
                    viewModel.completeInitialSetup(
                        bassEngineEnabled = bassOn,
                        safeVolume90Enabled = safe90On,
                        speakerProtectionEnabled = protectOn,
                        autoCoverArtEnabled = autoCoversOn,
                    )
                    startupPhase = StartupPhase.READY
                },
            )
        }

        // Music Alarm Ringing Overlay
        if (isAlarmRinging) {
            AlarmRingingScreen(
                currentTrack = playbackState.currentTrack,
                onSnooze = viewModel::snoozeRingingAlarm,
                onDismiss = viewModel::stopRingingAlarm,
            )
        }

        // Overlay de bloqueo accidental en Modo bolsillo durante reproducción
        AnimatedVisibility(
            visible = isPocketLocked && playbackState.isPlaying && startupPhase == StartupPhase.READY,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            PocketLockOverlay(
                currentTrack = playbackState.currentTrack,
                onUnlock = viewModel::dismissPocketLock,
            )
        }
    }

    if (showToolsHubSheet) {
        ToolsHubSheet(
            currentTrackId = playbackState.currentTrack?.id,
            onDismiss = { showToolsHubSheet = false },
            onNavigate = { route -> navController.navigate(route) },
            onReplayTutorial = {
                tutorialStepIndex = 0
                navigateTopLevel(RetumberoRoute.Home)
                startupPhase = StartupPhase.TUTORIAL_ON_HOME
            },
        )
    }
}
