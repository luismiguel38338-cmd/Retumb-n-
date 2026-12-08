package com.example.audio

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.DefaultAudioTrackBufferSizeProvider
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.example.RetumberoApp
import com.example.model.SortOption
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Clasificador de toques múltiples del botón de los audífonos (1=Play/Pausa, 2=Siguiente, 3=Anterior). */
enum class HeadsetTapAction {
    PLAY_PAUSE,
    NEXT_TRACK,
    PREVIOUS_TRACK,
}

fun classifyHeadsetTapCount(tapCount: Int): HeadsetTapAction = when {
    tapCount >= 3 -> HeadsetTapAction.PREVIOUS_TRACK
    tapCount == 2 -> HeadsetTapAction.NEXT_TRACK
    else -> HeadsetTapAction.PLAY_PAUSE
}

/**
 * Servicio MediaLibraryService para reproducción en segundo plano, controles de bloqueo,
 * botones de audífonos y botones rápidos de Ecualizador / Retumbe.
 */
@OptIn(UnstableApi::class)
class RetumberoPlaybackService : MediaLibraryService() {

    private var mediaLibrarySession: MediaLibrarySession? = null
    private var exoPlayer: ExoPlayer? = null
    private var playbackWakeLock: PowerManager.WakeLock? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile private var headsetMultiTapEnabled = true
    private var headsetTapCount = 0
    private var headsetTapJob: Job? = null

    companion object {
        private const val ROOT_ID = "retumbero_root"
        private const val NODE_ALL = "retumbero_all_songs"
        private const val NODE_RECENT = "retumbero_recent"
        private const val CMD_TOGGLE_RETUMBE = "com.lmproduce.retumberord.CMD_RETUMBE"
        private const val CMD_TOGGLE_EQ = "com.lmproduce.retumberord.CMD_EQ"
    }

    override fun onCreate() {
        super.onCreate()
        val app = application as RetumberoApp
        val audioProcessor = app.container.audioProcessor
        val effectsManager = app.container.audioEffectsManager

        val bufferMode = app.container.audioBufferModeFlow.value
        val useFloat32 = app.container.preferFloat32Flow.value

        val bufferSizeProvider = DefaultAudioTrackBufferSizeProvider.Builder()
            .setMinPcmBufferDurationUs(bufferMode.minAudioTrackUs)
            .setMaxPcmBufferDurationUs(bufferMode.maxAudioTrackUs)
            .setPcmBufferMultiplicationFactor(bufferMode.bufferMult)
            .build()

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: android.content.Context,
                enableFloatOutput: Boolean,
                enableAudioOutputPlaybackParams: Boolean,
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(audioProcessor))
                    .setAudioTrackBufferSizeProvider(bufferSizeProvider)
                    .setEnableFloatOutput(useFloat32)
                    .setEnableAudioTrackPlaybackParams(enableAudioOutputPlaybackParams)
                    .build()
            }
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(bufferMode.minBufferMs, bufferMode.maxBufferMs, 1_500, 3_000)
            .build()

        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        playbackWakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "RetumbonRD::PlaybackWakeLock",
        )?.apply {
            setReferenceCounted(false)
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                app.container.audioSessionIdFlow.value = audioSessionId
                effectsManager.attachToSession(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    runCatching {
                        playbackWakeLock?.let { wl ->
                            if (!wl.isHeld) wl.acquire(4 * 60 * 60 * 1000L)
                        }
                    }
                } else {
                    audioProcessor.clearSpectrum()
                    runCatching {
                        playbackWakeLock?.let { wl ->
                            if (wl.isHeld) wl.release()
                        }
                    }
                }
            }

            override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
                if (playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS) {
                    audioProcessor.setDuckingGain(0.28f)
                } else {
                    audioProcessor.setDuckingGain(1.0f)
                }
            }
        })

        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            app.container.audioSessionIdFlow.value = player.audioSessionId
            effectsManager.attachToSession(player.audioSessionId)
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        exoPlayer = player
        serviceScope.launch {
            app.container.gaplessPlaybackFlow.collect { gapless ->
                player.pauseAtEndOfMediaItems = !gapless
            }
        }
        serviceScope.launch {
            app.container.preferencesRepository.settingsFlow.collect { settings ->
                headsetMultiTapEnabled = settings.headsetMultiTapEnabled
                app.container.preferFloat32Flow.value = settings.preferFloat32Pcm
                app.container.audioBufferModeFlow.value = settings.audioBufferMode
            }
        }
        serviceScope.launch {
            val prefs = app.container.preferencesRepository
            val eq = prefs.equalizerStateFlow.first()
            val bass = prefs.bassEngineStateFlow.first()
            val fx = prefs.soundEffectsFlow.first()
            val settings = prefs.settingsFlow.first()
            val live = prefs.liveProcessorStateFlow.first()
            app.container.preferFloat32Flow.value = settings.preferFloat32Pcm
            app.container.audioBufferModeFlow.value = settings.audioBufferMode
            effectsManager.applyStates(eq, fx, settings, bass)
            audioProcessor.updateLiveProcessor(live)
        }

        val customButtons = listOf(
            CommandButton.Builder(CommandButton.ICON_RADIO)
                .setDisplayName("Retumbe")
                .setSessionCommand(SessionCommand(CMD_TOGGLE_RETUMBE, Bundle.EMPTY))
                .build(),
            CommandButton.Builder(CommandButton.ICON_UNDEFINED)
                .setDisplayName("Ecualizador")
                .setCustomIconResId(R.drawable.ic_launcher_foreground)
                .setSessionCommand(SessionCommand(CMD_TOGGLE_EQ, Bundle.EMPTY))
                .build(),
        )

        val callback = object : MediaLibrarySession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
            ): MediaSession.ConnectionResult {
                val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                    .buildUpon()
                    .add(SessionCommand(CMD_TOGGLE_RETUMBE, Bundle.EMPTY))
                    .add(SessionCommand(CMD_TOGGLE_EQ, Bundle.EMPTY))
                    .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(sessionCommands)
                    .build()
            }

            override fun onMediaButtonEvent(
                session: MediaSession,
                controllerInfo: MediaSession.ControllerInfo,
                intent: Intent,
            ): Boolean {
                if (!headsetMultiTapEnabled) {
                    return super.onMediaButtonEvent(session, controllerInfo, intent)
                }
                val keyEvent: KeyEvent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                }
                if (keyEvent != null &&
                    keyEvent.action == KeyEvent.ACTION_DOWN &&
                    keyEvent.repeatCount == 0 &&
                    (keyEvent.keyCode == KeyEvent.KEYCODE_HEADSETHOOK ||
                        keyEvent.keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                ) {
                    headsetTapCount++
                    headsetTapJob?.cancel()
                    headsetTapJob = serviceScope.launch {
                        delay(460L)
                        val action = classifyHeadsetTapCount(headsetTapCount)
                        headsetTapCount = 0
                        when (action) {
                            HeadsetTapAction.PLAY_PAUSE -> {
                                if (player.isPlaying) player.pause() else player.play()
                            }
                            HeadsetTapAction.NEXT_TRACK -> {
                                if (player.hasNextMediaItem()) {
                                    player.seekToNextMediaItem()
                                    if (!player.isPlaying) player.play()
                                }
                            }
                            HeadsetTapAction.PREVIOUS_TRACK -> {
                                if (player.hasPreviousMediaItem()) {
                                    player.seekToPreviousMediaItem()
                                    if (!player.isPlaying) player.play()
                                } else {
                                    player.seekTo(0L)
                                }
                            }
                        }
                    }
                    return true
                }
                return super.onMediaButtonEvent(session, controllerInfo, intent)
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle,
            ): ListenableFuture<SessionResult> {
                serviceScope.launch {
                    val eq = app.container.preferencesRepository.equalizerStateFlow.first()
                    val fx = app.container.preferencesRepository.soundEffectsFlow.first()
                    val settings = app.container.preferencesRepository.settingsFlow.first()
                    when (customCommand.customAction) {
                        CMD_TOGGLE_RETUMBE -> {
                            val updatedFx = fx.copy(retumbeMode = !fx.retumbeMode)
                            app.container.preferencesRepository.saveSoundEffects(updatedFx)
                            effectsManager.applyStates(eq, updatedFx, settings)
                        }
                        CMD_TOGGLE_EQ -> {
                            val updatedEq = eq.copy(enabled = !eq.enabled)
                            app.container.preferencesRepository.saveEqualizer(updatedEq)
                            effectsManager.applyStates(updatedEq, fx, settings)
                        }
                    }
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            override fun onGetLibraryRoot(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                params: LibraryParams?,
            ): ListenableFuture<LibraryResult<MediaItem>> {
                val rootItem = MediaItem.Builder()
                    .setMediaId(ROOT_ID)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle("RETUMBÓN RD")
                            .setIsBrowsable(true)
                            .setIsPlayable(false)
                            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                            .build()
                    )
                    .build()
                return Futures.immediateFuture(LibraryResult.ofItem(rootItem, params))
            }

            override fun onGetChildren(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                parentId: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?,
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
                val future = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
                serviceScope.launch(Dispatchers.IO) {
                    val result = when (parentId) {
                        ROOT_ID -> listOf(
                            browsableNode(NODE_ALL, "Canciones en tu teléfono"),
                            browsableNode(NODE_RECENT, "Lo último que sonó"),
                        )
                        NODE_ALL, NODE_RECENT -> {
                            val raw = app.container.mediaStoreRepository.loadAllRawTracks(SortOption.TITLE)
                            val ov = app.container.preferencesRepository.metadataOverridesFlow.first()
                            val hidden = app.container.preferencesRepository.hiddenFoldersFlow.first()
                            val tracks = app.container.mediaStoreRepository.applyOverridesAndFilter(raw, ov, hidden)
                            val list = if (parentId == NODE_RECENT) tracks.sortedByDescending { it.dateAdded } else tracks
                            list.take(50).map { tr ->
                                MediaItem.Builder()
                                    .setMediaId(tr.id.toString())
                                    .setUri(tr.contentUri)
                                    .setMediaMetadata(
                                        MediaMetadata.Builder()
                                            .setTitle(tr.title)
                                            .setArtist(tr.artist)
                                            .setAlbumTitle(tr.album)
                                            .setIsBrowsable(false)
                                            .setIsPlayable(true)
                                            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                                            .build()
                                    )
                                    .build()
                            }
                        }
                        else -> emptyList()
                    }
                    future.set(LibraryResult.ofItemList(ImmutableList.copyOf(result), params))
                }
                return future
            }

            override fun onGetSearchResult(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                query: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?,
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
                val future = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
                serviceScope.launch(Dispatchers.IO) {
                    val q = query.trim().lowercase()
                    val raw = app.container.mediaStoreRepository.loadAllRawTracks(SortOption.TITLE)
                    val tracks = raw.filter {
                        it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
                    }.take(25).map { tr ->
                        MediaItem.Builder()
                            .setMediaId(tr.id.toString())
                            .setUri(tr.contentUri)
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(tr.title)
                                    .setArtist(tr.artist)
                                    .setIsBrowsable(false)
                                    .setIsPlayable(true)
                                    .build()
                            )
                            .build()
                    }
                    future.set(LibraryResult.ofItemList(ImmutableList.copyOf(tracks), params))
                }
                return future
            }
        }

        mediaLibrarySession = MediaLibrarySession.Builder(this, player, callback)
            .setSessionActivity(pendingIntent)
            .setMediaButtonPreferences(customButtons)
            .build()
    }

    private fun browsableNode(id: String, title: String): MediaItem {
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS)
                    .build()
            )
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaLibrarySession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        runCatching {
            playbackWakeLock?.let { wl ->
                if (wl.isHeld) wl.release()
            }
            playbackWakeLock = null
        }
        val app = application as? RetumberoApp
        app?.container?.audioEffectsManager?.releaseEffects()
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        exoPlayer = null
        super.onDestroy()
    }
}
