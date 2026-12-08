package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.audio.EXTRA_ALARM_RING
import com.example.ui.components.RetumberoBottomBar
import com.example.ui.components.ToolsHubSheet
import com.example.ui.components.bottomTabForDestination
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
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoMotion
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
import com.example.ui.viewmodel.clearCustomBackground
import com.example.ui.viewmodel.convertTrackOffline
import com.example.ui.viewmodel.deleteDuplicatesLegacy
import com.example.ui.viewmodel.deleteVoiceRecording
import com.example.ui.viewmodel.dismissPocketLock
import com.example.ui.viewmodel.estimateConvertSizeMb
import com.example.ui.viewmodel.exportBackupToUri
import com.example.ui.viewmodel.exportDspPresetToUri
import com.example.ui.viewmodel.extractCutterWaveform
import com.example.ui.viewmodel.hasProximitySensor
import com.example.ui.viewmodel.importDspPresetFromUri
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
import com.example.ui.viewmodel.setAudioBufferMode
import com.example.ui.viewmodel.setAutoGenreEqEnabled
import com.example.ui.viewmodel.setAutoScanNewSongs
import com.example.ui.viewmodel.setCustomBackgroundFromUri
import com.example.ui.viewmodel.setCustomBackgroundOpacity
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
import com.example.ui.viewmodel.setMinimalistStyle
import com.example.ui.viewmodel.setOutputVolumePreset
import com.example.ui.viewmodel.setPauseOnBluetoothDisconnect
import com.example.ui.viewmodel.setPauseOnWiredUnplug
import com.example.ui.viewmodel.setPerSongEqEnabled
import com.example.ui.viewmodel.setPlayPauseFadeEnabled
import com.example.ui.viewmodel.setPocketModeEnabled
import com.example.ui.viewmodel.setPreferFloat32Pcm
import com.example.ui.viewmodel.setRememberVolumePerOutput
import com.example.ui.viewmodel.setResumeOnReconnect
import com.example.ui.viewmodel.setShowDevAudioHud
import com.example.ui.viewmodel.setTouchlessNextEnabled
import com.example.ui.viewmodel.setTouchlessPrevEnabled
import com.example.ui.viewmodel.setTouchlessSensitivity
import com.example.ui.viewmodel.setVocalRemoverEnabled
import com.example.ui.viewmodel.setVocalRemoverPercent
import com.example.ui.viewmodel.shareDspPresetViaIntent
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

            RetumberoTheme(
                hapticsEnabled = settings.hapticFeedbackEnabled,
                minimalistMode = settings.minimalistStyle,
                hasCustomBackground = !settings.customBackgroundPath.isNullOrBlank(),
                backgroundOpacity = settings.customBackgroundOpacity,
            ) {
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

    // Flujo de entrada RETUMBÓN RD dentro del único NavHost:
    // 1. Bienvenida (~1s) -> 2. Términos (solo 1ra vez) -> 3. Configura tu App (solo 1ra vez) -> 4. Inicio (Canciones)
    val termsAccepted by viewModel.termsAccepted.collectAsStateWithLifecycle()
    val initialSetupCompleted by viewModel.initialSetupCompleted.collectAsStateWithLifecycle()
    var showTutorialOverlay by rememberSaveable { mutableStateOf(false) }
    var tutorialStepIndex by remember { mutableIntStateOf(0) }
    val tutorialZoneBounds = remember { mutableStateMapOf<Int, Rect>() }

    val navController = rememberNavController()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val activeBottomTab = remember(currentBackStackEntry) {
        bottomTabForDestination(currentBackStackEntry?.destination)
    }
    val isOnboardingDestination = remember(currentBackStackEntry) {
        val dest = currentBackStackEntry?.destination
        dest == null ||
            dest.hasRoute<RetumberoRoute.Splash>() ||
            dest.hasRoute<RetumberoRoute.TermsConditions>() ||
            dest.hasRoute<RetumberoRoute.InitialSetup>()
    }

    // En inicios posteriores ya aceptados, si falta el permiso de audio al entrar a la app lo solicita una vez
    LaunchedEffect(isOnboardingDestination, hasAudioPermission, initialSetupCompleted) {
        if (!isOnboardingDestination && initialSetupCompleted == true && !hasAudioPermission && !askedRuntimeOnce) {
            askedRuntimeOnce = true
            launchAudioPermissionDialog()
        }
    }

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
    val devAudioTelemetry by viewModel.devAudioTelemetry.collectAsStateWithLifecycle()
    val playbackResumeSnapshot by viewModel.playbackResumeSnapshot.collectAsStateWithLifecycle()

    var showToolsHubSheet by rememberSaveable { mutableStateOf(false) }
    var lastNavigationMs by remember { mutableLongStateOf(0L) }

    fun canDispatchNav(debounceMs: Long = 280L): Boolean {
        val now = SystemClock.elapsedRealtime()
        val entry = navController.currentBackStackEntry
        val started = entry == null || entry.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        if (!started || now - lastNavigationMs < debounceMs) return false
        lastNavigationMs = now
        return true
    }

    fun navigateTopLevel(route: RetumberoRoute) {
        if (!canDispatchNav()) return
        val currentDest = navController.currentBackStackEntry?.destination
        if (currentDest?.hasRoute(route::class) == true) return
        navController.navigate(route) {
            popUpTo<RetumberoRoute.Home> {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun safeNavigate(route: RetumberoRoute) {
        if (!canDispatchNav()) return
        val currentDest = navController.currentBackStackEntry?.destination
        val allowParameterizedReopen = route is RetumberoRoute.RingtoneMaker ||
            route is RetumberoRoute.EditTrack ||
            route is RetumberoRoute.ShareTrack ||
            route is RetumberoRoute.SongCutter
        if (!allowParameterizedReopen && currentDest?.hasRoute(route::class) == true) return
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    fun safePopBackStack() {
        if (!canDispatchNav(250L)) return
        if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        }
    }

    val motion = LocalRetumberoMotion.current
    val animDurationMs = motion.standardMs
    val activeTrackId = playbackState.currentTrack?.id

    @OptIn(ExperimentalSharedTransitionApi::class)
    SharedTransitionLayout {
        val sharedTransitionScope = this

        @Composable
        fun sharedArtModifier(animatedVisibilityScope: AnimatedVisibilityScope): Modifier {
            if (activeTrackId == null || animDurationMs == 0) return Modifier
            return with(sharedTransitionScope) {
                Modifier.sharedElement(
                    sharedContentState = rememberSharedContentState(key = "active_track_art_$activeTrackId"),
                    animatedVisibilityScope = animatedVisibilityScope,
                )
            }
        }

        val customBgFile = remember(settings.customBackgroundPath) {
            settings.customBackgroundPath?.let { java.io.File(it) }?.takeIf { it.exists() }
        }

        Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
            if (customBgFile != null && !isOnboardingDestination) {
                coil.compose.AsyncImage(
                    model = customBgFile,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    alpha = settings.customBackgroundOpacity.coerceIn(0.10f, 0.55f),
                )
            }

            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (activeBottomTab != null) {
                        RetumberoBottomBar(
                            currentTab = activeBottomTab,
                            onTabSelected = ::navigateTopLevel,
                        )
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = RetumberoRoute.Splash,
                        enterTransition = {
                            if (animDurationMs == 0) {
                                EnterTransition.None
                            } else {
                                slideIntoContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(animDurationMs, easing = FastOutSlowInEasing),
                                    initialOffset = { it / 6 },
                                ) + fadeIn(tween(animDurationMs, easing = FastOutSlowInEasing))
                            }
                        },
                        exitTransition = {
                            if (animDurationMs == 0) {
                                ExitTransition.None
                            } else {
                                slideOutOfContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(animDurationMs, easing = FastOutSlowInEasing),
                                    targetOffset = { it / 10 },
                                ) + fadeOut(tween((animDurationMs * 0.8f).toInt(), easing = FastOutSlowInEasing))
                            }
                        },
                        popEnterTransition = {
                            if (animDurationMs == 0) {
                                EnterTransition.None
                            } else {
                                slideIntoContainer(
                                    AnimatedContentTransitionScope.SlideDirection.End,
                                    animationSpec = tween(animDurationMs, easing = FastOutSlowInEasing),
                                    initialOffset = { it / 6 },
                                ) + fadeIn(tween(animDurationMs, easing = FastOutSlowInEasing))
                            }
                        },
                        popExitTransition = {
                            if (animDurationMs == 0) {
                                ExitTransition.None
                            } else {
                                slideOutOfContainer(
                                    AnimatedContentTransitionScope.SlideDirection.End,
                                    animationSpec = tween(animDurationMs, easing = FastOutSlowInEasing),
                                    targetOffset = { it / 10 },
                                ) + fadeOut(tween((animDurationMs * 0.8f).toInt(), easing = FastOutSlowInEasing))
                            }
                        },
                    ) {
                    composable<RetumberoRoute.Splash> {
                        SplashScreen(
                            readyToAdvance = termsAccepted != null && initialSetupCompleted != null,
                            onFinished = {
                                val currentIsSplash = navController.currentBackStackEntry?.destination
                                    ?.hasRoute<RetumberoRoute.Splash>() == true
                                if (!currentIsSplash) return@SplashScreen
                                val target = when {
                                    termsAccepted != true -> RetumberoRoute.TermsConditions
                                    initialSetupCompleted != true -> RetumberoRoute.InitialSetup
                                    else -> RetumberoRoute.Home
                                }
                                navController.navigate(target) {
                                    popUpTo<RetumberoRoute.Splash> { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                        )
                    }

                    composable<RetumberoRoute.TermsConditions> {
                        TermsConditionsScreen(
                            onAcceptAndContinue = {
                                if (!canDispatchNav()) return@TermsConditionsScreen
                                viewModel.acceptTermsAndContinue()
                                if (navController.previousBackStackEntry != null) {
                                    navController.popBackStack()
                                } else {
                                    val target = if (initialSetupCompleted == true) {
                                        RetumberoRoute.Home
                                    } else {
                                        RetumberoRoute.InitialSetup
                                    }
                                    navController.navigate(target) {
                                        popUpTo<RetumberoRoute.TermsConditions> { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            },
                        )
                    }

                    composable<RetumberoRoute.InitialSetup> {
                        InitialSetupScreen(
                            hasAudioPermission = hasAudioPermission,
                            initialBassEngineEnabled = bassEngineState.enabled,
                            initialSafeVolume90Enabled = settings.safeVolumeLimitPercent <= 90,
                            initialSpeakerProtectionEnabled = settings.speakerProtection,
                            initialAutoCoverArtEnabled = settings.autoCoverArtEnabled,
                            onRequestAudioPermission = ::launchAudioPermissionDialog,
                            onStartListening = { bassOn, safe90On, protectOn, autoCoversOn ->
                                if (!canDispatchNav()) return@InitialSetupScreen
                                viewModel.completeInitialSetup(
                                    bassEngineEnabled = bassOn,
                                    safeVolume90Enabled = safe90On,
                                    speakerProtectionEnabled = protectOn,
                                    autoCoverArtEnabled = autoCoversOn,
                                )
                                if (navController.previousBackStackEntry != null) {
                                    navController.navigate(RetumberoRoute.Home) {
                                        popUpTo<RetumberoRoute.Home> { inclusive = false }
                                        launchSingleTop = true
                                    }
                                } else {
                                    navController.navigate(RetumberoRoute.Home) {
                                        popUpTo<RetumberoRoute.InitialSetup> { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            },
                        )
                    }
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
                            onOpenCarMode = { safeNavigate(RetumberoRoute.CarMode) },
                            onOpenPartyMode = { safeNavigate(RetumberoRoute.PartyMode) },
                            onOpenSpeakerTest = { safeNavigate(RetumberoRoute.SpeakerTest) },
                            onOpenRingtoneMaker = {
                                safeNavigate(RetumberoRoute.RingtoneMaker(playbackState.currentTrack?.id))
                            },
                            onOpenSubwoofer = { safeNavigate(RetumberoRoute.SubwooferConnection) },
                            onOpenFolders = { safeNavigate(RetumberoRoute.Folders) },
                            onOpenVideos = { safeNavigate(RetumberoRoute.Videos) },
                            onOpenVoiceRecorder = { safeNavigate(RetumberoRoute.VoiceRecorder) },
                            onOpenLiveProcessor = { safeNavigate(RetumberoRoute.LiveProcessor) },
                            onOpenToolsHub = { showToolsHubSheet = true },
                            onRescanClick = viewModel::rescanLibrary,
                            favoriteIds = favoriteIds,
                            resumeSnapshot = playbackResumeSnapshot,
                            onResumeLastPlayback = viewModel::resumeLastPlaybackSnapshot,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onPlayAllShuffled = { list ->
                                if (list.isNotEmpty()) {
                                    viewModel.playTracksFromStart(list.shuffled())
                                }
                            },
                            onOpenLibrary = { navigateTopLevel(RetumberoRoute.Library()) },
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
                            onNavigateFolders = { safeNavigate(RetumberoRoute.Folders) },
                            onNavigateToolsHub = { showToolsHubSheet = true },
                            onNavigatePartyMode = { safeNavigate(RetumberoRoute.PartyMode) },
                            onNavigateRingtoneMaker = { tid ->
                                safeNavigate(RetumberoRoute.RingtoneMaker(tid))
                            },
                            onNavigateCarMode = { safeNavigate(RetumberoRoute.CarMode) },
                            onNavigateSpeedPitch = { safeNavigate(RetumberoRoute.SpeedPitch) },
                            onNavigateEditTrack = { tid ->
                                safeNavigate(RetumberoRoute.EditTrack(tid))
                            },
                            onNavigateShareTrack = { tid ->
                                safeNavigate(RetumberoRoute.ShareTrack(tid))
                            },
                            onNavigateCastToTv = { safeNavigate(RetumberoRoute.CastToTv) },
                            onNavigateFloatingPlayer = { safeNavigate(RetumberoRoute.FloatingPlayer) },
                            onNavigateAbRepeat = { safeNavigate(RetumberoRoute.AbRepeat) },
                            onNavigateVocalRemover = { safeNavigate(RetumberoRoute.VocalRemover) },
                            onNavigateSongCutter = { tid -> safeNavigate(RetumberoRoute.SongCutter(tid)) },
                            artModifier = sharedArtModifier(this),
                        )
                    }

                    composable<RetumberoRoute.BassEngine> {
                        val isFav = playbackState.currentTrack?.id?.let { it in favoriteIds } ?: false
                        BassEngineScreen(
                            bassState = bassEngineState,
                            eqMasterEnabled = eqState.enabled,
                            bassMeterBars = bassMeterBars,
                            bassPunch = bassPunch,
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
                            artModifier = sharedArtModifier(this),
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
                            onOpenEqPerSong = { safeNavigate(RetumberoRoute.EqPerSong) },
                            onOpenAutoGenreEq = { safeNavigate(RetumberoRoute.AutoGenreEq) },
                            onOpenRtaAnalyzer = { safeNavigate(RetumberoRoute.RtaAnalyzer) },
                            onSelectDspRoute = ::navigateTopLevel,
                            onShareDspViaIntent = viewModel::shareDspPresetViaIntent,
                            onExportDspToUri = viewModel::exportDspPresetToUri,
                            onImportDspFromUri = viewModel::importDspPresetFromUri,
                            artModifier = sharedArtModifier(this),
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
                            onOpenOutputRoute = { safeNavigate(RetumberoRoute.SubwooferConnection) },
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
                            artModifier = sharedArtModifier(this),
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
                            onOpenVoiceSearch = { safeNavigate(RetumberoRoute.VoiceSearch) },
                            onOpenSortLibrary = { safeNavigate(RetumberoRoute.SortLibrary) },
                            onOpenNewSongsScan = { safeNavigate(RetumberoRoute.NewSongsScan) },
                            onOpenGenresExplore = { safeNavigate(RetumberoRoute.GenresExplore) },
                            onOpenSongCutter = { tid -> safeNavigate(RetumberoRoute.SongCutter(tid)) },
                            onOpenRingtoneMaker = { tid ->
                                safeNavigate(RetumberoRoute.RingtoneMaker(tid))
                            },
                            onEditTrack = { tid -> safeNavigate(RetumberoRoute.EditTrack(tid)) },
                            onShareTrack = { tid -> safeNavigate(RetumberoRoute.ShareTrack(tid)) },
                            onOpenFolders = { safeNavigate(RetumberoRoute.Folders) },
                            onOpenSettings = { navigateTopLevel(RetumberoRoute.Settings) },
                            onOpenToolsHub = { showToolsHubSheet = true },
                            onRescanLibrary = viewModel::rescanLibrary,
                            resumeSnapshot = playbackResumeSnapshot,
                            onResumeLastPlayback = viewModel::resumeLastPlaybackSnapshot,
                            artModifier = sharedArtModifier(this),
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
                            onOpenVoiceSearch = { safeNavigate(RetumberoRoute.VoiceSearch) },
                            onOpenSongCutter = { tid -> safeNavigate(RetumberoRoute.SongCutter(tid)) },
                            onOpenRingtoneMaker = { tid ->
                                safeNavigate(RetumberoRoute.RingtoneMaker(tid))
                            },
                            onEditTrack = { tid -> safeNavigate(RetumberoRoute.EditTrack(tid)) },
                            artModifier = sharedArtModifier(this),
                        )
                    }

                    composable<RetumberoRoute.Settings> {
                        SettingsScreen(
                            settings = settings,
                            bassEngineEnabled = bassEngineState.enabled,
                            sleepRemainingSec = playbackState.sleepTimerRemainingSec,
                            devTelemetry = devAudioTelemetry,
                            trackCount = allTracks.size,
                            onToggleBassEngine = viewModel::setBassEngineEnabled,
                            onToggleSpeakerProtection = viewModel::setSpeakerProtection,
                            onSafeVolumeLimitChange = viewModel::setSafeVolumeLimitPercent,
                            onToggleSmoothEq = viewModel::setSmoothEqTransitions,
                            onToggleEvenVolume = viewModel::setEvenVolumeEnabled,
                            onOpenEvenVolume = { safeNavigate(RetumberoRoute.EvenVolume) },
                            onToggleHapticFeedback = viewModel::setHapticFeedbackEnabled,
                            onSelectCrossfade = viewModel::setCrossfadeSeconds,
                            onToggleGapless = viewModel::setGaplessPlayback,
                            onSelectSleepTimer = viewModel::setSleepTimer,
                            onOpenSleepTimer = { safeNavigate(RetumberoRoute.SleepTimer) },
                            onToggleKeepScreenOn = viewModel::setKeepScreenOn,
                            onToggleMinimalistStyle = viewModel::setMinimalistStyle,
                            onPickCustomBackground = viewModel::setCustomBackgroundFromUri,
                            onBackgroundOpacityChange = viewModel::setCustomBackgroundOpacity,
                            onClearCustomBackground = viewModel::clearCustomBackground,
                            onTogglePreferFloat32 = viewModel::setPreferFloat32Pcm,
                            onSelectAudioBufferMode = viewModel::setAudioBufferMode,
                            onToggleShowDevHud = viewModel::setShowDevAudioHud,
                            onTogglePlayPauseFade = viewModel::setPlayPauseFadeEnabled,
                            onRefreshUpdateClick = viewModel::refreshLibraryAndAudioState,
                            onResetAllSettings = viewModel::resetAllSettings,
                            onWithdrawConsent = {
                                viewModel.withdrawTermsConsent()
                                safeNavigate(RetumberoRoute.TermsConditions)
                            },
                            onRedoInitialSetup = {
                                safeNavigate(RetumberoRoute.InitialSetup)
                            },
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
                            onBack = { safePopBackStack() },
                            onOpenCarMode = { safeNavigate(RetumberoRoute.CarMode) },
                            onOpenSpeakerTest = { safeNavigate(RetumberoRoute.SpeakerTest) },
                            onOpenRingtoneMaker = {
                                safeNavigate(RetumberoRoute.RingtoneMaker(playbackState.currentTrack?.id))
                            },
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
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
                            onBack = { safePopBackStack() },
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onOpenPartyMode = { safeNavigate(RetumberoRoute.PartyMode) },
                            onOpenRingtoneMaker = {
                                safeNavigate(RetumberoRoute.RingtoneMaker(playbackState.currentTrack?.id))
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
                            onBack = { safePopBackStack() },
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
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
                            onOpenPartyMode = { safeNavigate(RetumberoRoute.PartyMode) },
                            onOpenSpeakerTest = { safeNavigate(RetumberoRoute.SpeakerTest) },
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onExitCarMode = { safePopBackStack() },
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
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
                            onOpenElBajo = { safeNavigate(RetumberoRoute.ElBajo) },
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
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.DuplicateCleaner> {
                        DuplicateCleanerScreen(
                            duplicateGroups = duplicateGroups,
                            onBuildDeleteIntent = viewModel::buildDuplicateDeleteIntent,
                            onDeleteLegacy = viewModel::deleteDuplicatesLegacy,
                            onRefreshLibrary = viewModel::rescanLibrary,
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.SpeedPitch> {
                        SpeedPitchScreen(
                            currentSpeed = settings.playbackSpeed,
                            currentPitchSemitones = settings.playbackPitchSemitones,
                            onApplySpeedPitch = viewModel::setSpeedAndPitch,
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.BackupRestore> {
                        BackupRestoreScreen(
                            lastBackupMs = lastBackupMs,
                            onExportBackup = viewModel::exportBackupToUri,
                            onImportBackup = viewModel::restoreBackupFromUri,
                            onShareDspViaIntent = viewModel::shareDspPresetViaIntent,
                            onImportDspFromUri = viewModel::importDspPresetFromUri,
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.MusicAlarm> {
                        MusicAlarmScreen(
                            config = alarmConfig,
                            allTracks = allTracks,
                            canScheduleExact = viewModel::canScheduleExactAlarms,
                            onSaveAlarm = viewModel::saveMusicAlarm,
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.Folders> {
                        FoldersScreen(
                            folders = folders,
                            allTracks = allTracks,
                            currentTrackId = playbackState.currentTrack?.id,
                            onPlayTrack = viewModel::playTrack,
                            onOpenHiddenFolders = { safeNavigate(RetumberoRoute.HiddenFolders) },
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.Videos> {
                        VideosScreen(
                            videos = localVideos,
                            onRefreshVideos = viewModel::refreshLocalVideos,
                            onAddPickedVideoUri = viewModel::addPickedVideoUri,
                            onPauseMusicPlayback = viewModel::pauseIfPlaying,
                            onOpenEqualizer = { navigateTopLevel(RetumberoRoute.Equalizer) },
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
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
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.HiddenFolders> {
                        HiddenFoldersScreen(
                            folders = folders,
                            onToggleHiddenFolder = viewModel::toggleHiddenFolder,
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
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
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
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
                            onOpenCarMode = { safeNavigate(RetumberoRoute.CarMode) },
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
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
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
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
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.ShakeToSkip> {
                        ShakeToSkipScreen(
                            enabled = settings.shakeToChangeEnabled,
                            sensitivity = settings.shakeSensitivity,
                            onToggleEnabled = viewModel::setShakeToChangeEnabled,
                            onSensitivityChange = viewModel::setShakeSensitivity,
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.History> {
                        HistoryScreen(
                            history = playbackHistory,
                            allTracks = allTracks,
                            onPlayTrack = viewModel::playTrack,
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.ResumeListening> {
                        ResumeListeningScreen(
                            resumeItems = resumeItems,
                            allTracks = allTracks,
                            onResumeTrack = viewModel::resumeTrackFromProgress,
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.FloatingPlayer> {
                        FloatingPlayerScreen(
                            enabled = settings.floatingPlayerEnabled,
                            currentTrack = playbackState.currentTrack,
                            isPlaying = playbackState.isPlaying,
                            onSetFloatingEnabled = viewModel::setFloatingPlayerEnabled,
                            onOpenSettings = { safeNavigate(RetumberoRoute.Settings) },
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.VoiceSearch> {
                        VoiceSearchScreen(
                            allTracks = allTracks,
                            onPlayTrack = viewModel::playTrack,
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.RtaAnalyzer> {
                        RtaAnalyzerScreen(
                            rtaState = rtaState,
                            onStartListening = viewModel::startRtaAnalyzer,
                            onStopListening = viewModel::stopRtaAnalyzer,
                            onApplySuggestion = viewModel::applyRtaSuggestionToEqualizer,
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.VocalRemover> {
                        VocalRemoverScreen(
                            fxState = fxState,
                            playbackState = playbackState,
                            onToggleVocalRemover = viewModel::setVocalRemoverEnabled,
                            onVocalRemoverPercentChange = viewModel::setVocalRemoverPercent,
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.GenresExplore> {
                        GenresExploreScreen(
                            genres = genres,
                            allTracks = allTracks,
                            resolveGenre = viewModel::resolveTrackGenreLabel,
                            onPlayTrack = viewModel::playTrack,
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.WidgetGuide> {
                        WidgetGuideScreen(
                            playbackState = playbackState,
                            retumbeActive = fxState.retumbeMode,
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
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
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.HeadsetButtons> {
                        HeadsetButtonsScreen(
                            headsetMultiTapEnabled = settings.headsetMultiTapEnabled,
                            onToggleHeadsetMultiTap = viewModel::setHeadsetMultiTapEnabled,
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.PocketMode> {
                        PocketModeScreen(
                            pocketModeEnabled = settings.pocketModeEnabled,
                            hasProximitySensor = viewModel.hasProximitySensor,
                            proximityNear = proximityNear,
                            onTogglePocketMode = viewModel::setPocketModeEnabled,
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.ElBajo> {
                        ElBajoScreen(
                            playbackState = playbackState,
                            bassPunch = bassPunch,
                            onBack = { safePopBackStack() },
                        )
                    }

                    composable<RetumberoRoute.LiveProcessor> {
                        LiveProcessorScreen(
                            liveState = liveProcessorState,
                            telemetry = liveTelemetry,
                            equalizerState = eqState,
                            playbackState = playbackState,
                            onBack = { safePopBackStack() },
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
                            onOpenPlayer = { safeNavigate(RetumberoRoute.Player) },
                        )
                    }
                }
            }
        }

        // Global Dangerous Audio Level Warning Banner
        AnimatedVisibility(
            visible = dangerousLevelAlert && settings.dangerousLevelWarning && !isOnboardingDestination,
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

        // Optional Tutorial Overlay ("Luis Miguel", 4 steps)
        if (showTutorialOverlay) {
            TutorialOverlay(
                highlightRect = tutorialZoneBounds[tutorialStepIndex],
                currentStepIndex = tutorialStepIndex,
                onStepChange = { tutorialStepIndex = it },
                onFinish = {
                    viewModel.markTutorialSeen()
                    showTutorialOverlay = false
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

        // HUD flotante de telemetría DSP en vivo (Opciones de desarrollador)
        AnimatedVisibility(
            visible = settings.showDevAudioHud && !isOnboardingDestination,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            val enc = if (devAudioTelemetry.isFloat32Active) "PCM32F" else "PCM16"
            val rateKhz = String.format(java.util.Locale.US, "%.1f", devAudioTelemetry.sampleRateHz / 1000.0)
            val hd = String.format(java.util.Locale.US, "%.1f", devAudioTelemetry.headroomDb)
            val gr = String.format(java.util.Locale.US, "%.1f", devAudioTelemetry.limiterGrDb)
            val pk = String.format(java.util.Locale.US, "%.1f", devAudioTelemetry.peakDbfs)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(androidx.compose.ui.graphics.Color(0xCC0B0B10))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$enc · ${rateKhz}kHz · HD ${hd}dB · GR ${gr}dB · ${pk}dBFS",
                    color = androidx.compose.ui.graphics.Color(0xFFFF5252),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                )
            }
        }

        // Overlay de bloqueo accidental en Modo bolsillo durante reproducción
        AnimatedVisibility(
            visible = isPocketLocked && playbackState.isPlaying && !isOnboardingDestination,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            PocketLockOverlay(
                currentTrack = playbackState.currentTrack,
                onUnlock = viewModel::dismissPocketLock,
            )
        }
        }
    }

    if (showToolsHubSheet) {
        ToolsHubSheet(
            currentTrackId = playbackState.currentTrack?.id,
            onDismiss = { showToolsHubSheet = false },
            onNavigate = { route ->
                showToolsHubSheet = false
                if (route is RetumberoRoute.Library) {
                    navigateTopLevel(route)
                } else {
                    safeNavigate(route)
                }
            },
            onReplayTutorial = {
                showToolsHubSheet = false
                tutorialStepIndex = 0
                navigateTopLevel(RetumberoRoute.Home)
                showTutorialOverlay = true
            },
        )
    }
}
