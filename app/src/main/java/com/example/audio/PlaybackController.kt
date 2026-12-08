package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.MediaStoreRepository
import com.example.model.AbLoopState
import com.example.model.RepeatModeState
import com.example.model.Track
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

data class PlaybackUiState(
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val volumeFraction: Float = 0.72f,
    val sleepTimerRemainingSec: Int = 0,
    val sleepTimerTotalSec: Int = 0,
    val sleepTimerEndOfTrack: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val pitchSemitones: Int = 0,
    val abLoop: AbLoopState = AbLoopState(),
)

class PlaybackController(
    private val context: Context,
    private val audioProcessor: RetumberoAudioProcessor,
    private val mediaStoreRepository: MediaStoreRepository,
    private val gaplessPlaybackFlow: MutableStateFlow<Boolean>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null

    private var activeTracks: List<Track> = emptyList()
    private var crossfadeSeconds: Int = 6
    private var gaplessEnabled: Boolean = true
    private var safeVolumeLimitPct: Int = 90
    private var lastLoadedArtTrackId: Long? = null
    private var lastAbJumpTimestampMs: Long = 0L

    private var speedVal: Float = 1.0f
    private var pitchSemi: Int = 0
    private var preSleepFadeVolume: Float? = null
    private var playPauseFadeEnabled: Boolean = true
    private var pauseFadeJob: Job? = null
    private var volumeSyncJob: Job? = null
    private var lastSliderTouchMs: Long = 0L

    var onTrackStartedCallback: ((Track) -> Unit)? = null
    var onSaveResumeCallback: ((Track, Long, Long) -> Unit)? = null
    var onSaveQueueSnapshotCallback: ((List<Track>, Track?, Long, Long) -> Unit)? = null
    var onWidgetSyncCallback: ((Track?, Boolean) -> Unit)? = null

    companion object {
        private const val PERCEPTUAL_CURVE_K = 2.2

        fun sliderFractionToPerceptualStreamFraction(sliderFraction: Float): Float {
            val s = sliderFraction.coerceIn(0f, 1f).toDouble()
            if (s <= 0.0) return 0f
            if (s >= 1.0) return 1f
            val expK = exp(PERCEPTUAL_CURVE_K)
            return ((exp(PERCEPTUAL_CURVE_K * s) - 1.0) / (expK - 1.0))
                .toFloat()
                .coerceIn(0f, 1f)
        }

        fun streamFractionToSliderFraction(streamFraction: Float): Float {
            val y = streamFraction.coerceIn(0f, 1f).toDouble()
            if (y <= 0.0) return 0f
            if (y >= 1.0) return 1f
            val expK = exp(PERCEPTUAL_CURVE_K)
            return (ln(1.0 + y * (expK - 1.0)) / PERCEPTUAL_CURVE_K)
                .toFloat()
                .coerceIn(0f, 1f)
        }
    }

    private var consecutiveErrorSkips = 0
    private var lastKnownSystemVolumeStep = -1

    private val _playbackErrorFlow = MutableStateFlow<String?>(null)
    val playbackErrorFlow: StateFlow<String?> = _playbackErrorFlow.asStateFlow()

    private val _state = MutableStateFlow(
        PlaybackUiState(volumeFraction = readSystemVolumeFraction())
    )
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            onWidgetSyncCallback?.invoke(_state.value.currentTrack, isPlaying)
            if (isPlaying) {
                consecutiveErrorSkips = 0
                _playbackErrorFlow.value = null
                if (playPauseFadeEnabled) {
                    audioProcessor.triggerPlayFadeIn(immediateStartZero = false)
                } else {
                    audioProcessor.restorePlayPauseGainImmediate()
                }
                startProgressLoop()
            } else {
                audioProcessor.clearSpectrum()
                _state.value.currentTrack?.let { tr ->
                    val pos = mediaController?.currentPosition?.coerceAtLeast(0L) ?: _state.value.positionMs
                    val dur = mediaController?.duration?.takeIf { d -> d > 0L } ?: _state.value.durationMs
                    onSaveResumeCallback?.invoke(tr, pos, dur)
                    onSaveQueueSnapshotCallback?.invoke(activeTracks, tr, pos, dur)
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val controller = mediaController ?: return
            val failedTitle = _state.value.currentTrack?.title ?: "pista"
            if (consecutiveErrorSkips < 5 && controller.hasNextMediaItem()) {
                consecutiveErrorSkips++
                _playbackErrorFlow.value = "Archivo dañado omitido: $failedTitle"
                controller.seekToNextMediaItem()
                controller.prepare()
                controller.play()
            } else {
                _playbackErrorFlow.value = "No se pudo reproducir: $failedTitle"
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val wasEndOfTrackSleep = _state.value.sleepTimerEndOfTrack &&
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
            clearAbLoop()
            syncCurrentTrackFromPlayer()
            refreshArtworkForNotification()
            if (wasEndOfTrackSleep) {
                // Pausa al terminar la canción cuando está activo ese modo del temporizador
                mediaController?.pause()
                finishSleepTimerAndRestore()
            } else {
                _state.value.currentTrack?.let { onTrackStartedCallback?.invoke(it) }
            }
            onWidgetSyncCallback?.invoke(_state.value.currentTrack, mediaController?.isPlaying == true)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncCurrentTrackFromPlayer()
            if (playbackState == Player.STATE_ENDED && _state.value.sleepTimerEndOfTrack) {
                finishSleepTimerAndRestore()
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            val mapped = when (repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
                Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
                else -> RepeatModeState.OFF
            }
            _state.update { it.copy(repeatMode = mapped) }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(
            context,
            ComponentName(context, RetumberoPlaybackService::class.java),
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    applySpeedAndPitchToPlayer(controller)
                    syncCurrentTrackFromPlayer()
                    if (controller.isPlaying) {
                        startProgressLoop()
                    }
                    onWidgetSyncCallback?.invoke(_state.value.currentTrack, controller.isPlaying)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun updatePlaybackSettings(
        crossfadeSec: Int,
        gapless: Boolean,
        safeVolumeLimitPercent: Int,
        speed: Float,
        pitchSemitones: Int,
        playPauseFade: Boolean = true,
    ) {
        crossfadeSeconds = crossfadeSec.coerceIn(0, 12)
        gaplessEnabled = gapless
        safeVolumeLimitPct = safeVolumeLimitPercent.coerceIn(50, 100)
        gaplessPlaybackFlow.value = gapless
        speedVal = speed.coerceIn(0.5f, 2.0f)
        pitchSemi = pitchSemitones.coerceIn(-6, 6)
        playPauseFadeEnabled = playPauseFade
        if (!playPauseFadeEnabled) {
            audioProcessor.restorePlayPauseGainImmediate()
        }
        _state.update { it.copy(playbackSpeed = speedVal, pitchSemitones = pitchSemi) }
        mediaController?.let { applySpeedAndPitchToPlayer(it) }
    }

    fun setSpeedAndPitch(speed: Float, semitones: Int) {
        speedVal = speed.coerceIn(0.5f, 2.0f)
        pitchSemi = semitones.coerceIn(-6, 6)
        _state.update { it.copy(playbackSpeed = speedVal, pitchSemitones = pitchSemi) }
        mediaController?.let { applySpeedAndPitchToPlayer(it) }
    }

    private fun applySpeedAndPitchToPlayer(controller: MediaController) {
        val pitchFactor = 2.0.pow(pitchSemi / 12.0).toFloat().coerceIn(0.5f, 2.0f)
        val current = controller.playbackParameters
        if (abs(current.speed - speedVal) < 0.005f && abs(current.pitch - pitchFactor) < 0.005f) {
            return
        }
        runCatching {
            controller.playbackParameters = PlaybackParameters(speedVal, pitchFactor)
        }
    }

    fun setQueueIfEmpty(tracks: List<Track>, preferredTrackId: Long?) {
        if (tracks.isEmpty()) return
        val controller = mediaController
        if (controller != null && controller.mediaItemCount > 0) {
            activeTracks = tracks
            return
        }
        activeTracks = tracks
        val startIndex = preferredTrackId?.let { id ->
            tracks.indexOfFirst { it.id == id }.takeIf { it >= 0 }
        } ?: 0

        if (controller != null) {
            val items = tracks.map { it.toMediaItem(null) }
            controller.setMediaItems(items, startIndex, 0L)
            controller.prepare()
            _state.update {
                it.copy(
                    currentTrack = tracks[startIndex],
                    queue = tracks,
                    currentIndex = startIndex,
                    durationMs = tracks[startIndex].durationMs,
                )
            }
            refreshArtworkForNotification()
            onWidgetSyncCallback?.invoke(tracks[startIndex], false)
        } else {
            _state.update {
                it.copy(
                    currentTrack = tracks[startIndex],
                    queue = tracks,
                    currentIndex = startIndex,
                    durationMs = tracks[startIndex].durationMs,
                )
            }
        }
    }

    fun refreshTracksMetadata(updatedTracks: List<Track>) {
        activeTracks = updatedTracks
        val current = _state.value.currentTrack ?: return
        val fresh = updatedTracks.firstOrNull { it.id == current.id } ?: return
        _state.update { it.copy(currentTrack = fresh, queue = updatedTracks) }
        lastLoadedArtTrackId = null
        refreshArtworkForNotification()
        onWidgetSyncCallback?.invoke(fresh, _state.value.isPlaying)
    }

    fun playTrackList(tracks: List<Track>, startIndex: Int, startPositionMs: Long = 0L) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        activeTracks = tracks
        clearAbLoop()

        val controller = mediaController
        if (controller == null) {
            connect()
            _state.update {
                it.copy(
                    currentTrack = tracks[safeIndex],
                    queue = tracks,
                    currentIndex = safeIndex,
                    durationMs = tracks[safeIndex].durationMs,
                )
            }
            return
        }

        val items = tracks.map { it.toMediaItem(null) }
        pauseFadeJob?.cancel()
        controller.setMediaItems(items, safeIndex, startPositionMs.coerceAtLeast(0L))
        controller.prepare()
        applySpeedAndPitchToPlayer(controller)
        if (playPauseFadeEnabled) {
            audioProcessor.triggerPlayFadeIn(immediateStartZero = true)
        } else {
            audioProcessor.restorePlayPauseGainImmediate()
        }
        controller.play()
        audioProcessor.setFadeGain(1f)
        _state.update {
            it.copy(
                currentTrack = tracks[safeIndex],
                queue = tracks,
                currentIndex = safeIndex,
                durationMs = tracks[safeIndex].durationMs,
                positionMs = startPositionMs.coerceAtLeast(0L),
                isPlaying = true,
            )
        }
        onTrackStartedCallback?.invoke(tracks[safeIndex])
        onSaveQueueSnapshotCallback?.invoke(
            tracks,
            tracks[safeIndex],
            startPositionMs.coerceAtLeast(0L),
            tracks[safeIndex].durationMs,
        )
        onWidgetSyncCallback?.invoke(tracks[safeIndex], true)
        refreshArtworkForNotification()
    }

    fun restoreSavedQueue(
        tracks: List<Track>,
        targetTrackId: Long?,
        positionMs: Long,
        autoPlay: Boolean = true,
    ) {
        if (tracks.isEmpty()) return
        val startIndex = targetTrackId?.let { id ->
            tracks.indexOfFirst { it.id == id }.takeIf { it >= 0 }
        } ?: 0
        if (autoPlay) {
            playTrackList(tracks, startIndex, positionMs.coerceAtLeast(0L))
        } else {
            activeTracks = tracks
            val controller = mediaController ?: run {
                connect()
                return
            }
            val items = tracks.map { it.toMediaItem(null) }
            controller.setMediaItems(items, startIndex, positionMs.coerceAtLeast(0L))
            controller.prepare()
            _state.update {
                it.copy(
                    currentTrack = tracks[startIndex],
                    queue = tracks,
                    currentIndex = startIndex,
                    durationMs = tracks[startIndex].durationMs,
                    positionMs = positionMs.coerceAtLeast(0L),
                    isPlaying = false,
                )
            }
        }
    }

    fun playSingleExternalTrack(track: Track) {
        val merged = listOf(track) + activeTracks.filter { it.id != track.id }
        playTrackList(merged, 0)
    }

    fun playNextInQueue(track: Track) {
        val controller = mediaController ?: return
        if (activeTracks.isEmpty()) {
            playTrackList(listOf(track), 0)
            return
        }
        val insertIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(controller.mediaItemCount)
        val mutable = activeTracks.toMutableList()
        mutable.add(insertIndex.coerceAtMost(mutable.size), track)
        activeTracks = mutable
        controller.addMediaItem(insertIndex, track.toMediaItem(null))
        _state.update { it.copy(queue = activeTracks) }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: run {
            connect()
            return
        }
        if (controller.mediaItemCount == 0 && activeTracks.isNotEmpty()) {
            playTrackList(activeTracks, _state.value.currentIndex.coerceAtLeast(0))
            return
        }
        if (controller.isPlaying) {
            pauseWithFade(controller)
        } else {
            pauseFadeJob?.cancel()
            if (controller.playbackState == Player.STATE_IDLE) {
                controller.prepare()
            }
            if (playPauseFadeEnabled) {
                audioProcessor.triggerPlayFadeIn(immediateStartZero = true)
            } else {
                audioProcessor.restorePlayPauseGainImmediate()
            }
            controller.play()
        }
    }

    private fun pauseWithFade(controller: MediaController) {
        if (!playPauseFadeEnabled) {
            controller.pause()
            return
        }
        pauseFadeJob?.cancel()
        audioProcessor.triggerPauseFadeOut()
        pauseFadeJob = scope.launch {
            delay(38L)
            if (controller.isPlaying) {
                controller.pause()
            }
        }
    }

    fun pauseIfPlaying() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            pauseWithFade(controller)
        }
    }

    fun resumeIfPaused() {
        val controller = mediaController ?: return
        pauseFadeJob?.cancel()
        if (!controller.isPlaying && controller.mediaItemCount > 0) {
            if (controller.playbackState == Player.STATE_IDLE) controller.prepare()
            if (playPauseFadeEnabled) {
                audioProcessor.triggerPlayFadeIn(immediateStartZero = true)
            } else {
                audioProcessor.restorePlayPauseGainImmediate()
            }
            controller.play()
        }
    }

    fun next() {
        val controller = mediaController ?: return
        clearAbLoop()
        pauseFadeJob?.cancel()
        if (controller.hasNextMediaItem()) {
            if (playPauseFadeEnabled) audioProcessor.triggerPlayFadeIn(immediateStartZero = true)
            controller.seekToNextMediaItem()
            if (!controller.isPlaying) controller.play()
        } else if (activeTracks.isNotEmpty()) {
            playTrackList(activeTracks, 0)
        }
    }

    fun previous() {
        val controller = mediaController ?: return
        clearAbLoop()
        pauseFadeJob?.cancel()
        if (controller.currentPosition > 3500L) {
            if (playPauseFadeEnabled) audioProcessor.triggerPlayFadeIn(immediateStartZero = true)
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            if (playPauseFadeEnabled) audioProcessor.triggerPlayFadeIn(immediateStartZero = true)
            controller.seekToPreviousMediaItem()
            if (!controller.isPlaying) controller.play()
        } else if (activeTracks.isNotEmpty()) {
            playTrackList(activeTracks, activeTracks.lastIndex)
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        if (controller.isPlaying && playPauseFadeEnabled) {
            audioProcessor.triggerPlayFadeIn(immediateStartZero = true)
        }
        controller.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    // --- Repetir A–B ---
    fun markAbPointA(customMs: Long? = null) {
        val dur = _state.value.durationMs.coerceAtLeast(1000L)
        val a = (customMs ?: _state.value.positionMs).coerceIn(0L, (dur - 600L).coerceAtLeast(0L))
        val curB = _state.value.abLoop.endMs
        val validB = if (curB != null && curB > a + 500L) curB else null
        _state.update { it.copy(abLoop = AbLoopState(startMs = a, endMs = validB, repeatCount = 0)) }
    }

    fun markAbPointB(customMs: Long? = null) {
        val dur = _state.value.durationMs.coerceAtLeast(1000L)
        val curA = _state.value.abLoop.startMs ?: 0L
        val rawB = (customMs ?: _state.value.positionMs).coerceIn(0L, dur)
        val safeB = rawB.coerceAtLeast((curA + 800L).coerceAtMost(dur))
        _state.update {
            it.copy(abLoop = AbLoopState(startMs = curA, endMs = safeB, repeatCount = 0))
        }
    }

    fun setAbPoints(startMs: Long, endMs: Long) {
        val dur = _state.value.durationMs.coerceAtLeast(1000L)
        val a = startMs.coerceIn(0L, (dur - 600L).coerceAtLeast(0L))
        val b = endMs.coerceIn(a + 500L, dur)
        _state.update { it.copy(abLoop = AbLoopState(startMs = a, endMs = b, repeatCount = 0)) }
    }

    fun clearAbLoop() {
        _state.update { it.copy(abLoop = AbLoopState()) }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setVolumeFraction(fraction: Float) {
        val ceiling = (safeVolumeLimitPct / 100f).coerceIn(0.5f, 1f)
        val clamped = fraction.coerceIn(0f, ceiling)
        lastSliderTouchMs = System.currentTimeMillis()
        _state.update { it.copy(volumeFraction = clamped) }

        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val perceptual = sliderFractionToPerceptualStreamFraction(clamped)
        val currentStep = runCatching {
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(lastKnownSystemVolumeStep).coerceIn(0, maxVol)
        lastKnownSystemVolumeStep = currentStep

        if (perceptual <= 0.002f) {
            audioProcessor.setDspVolumeGain(0f)
            volumeSyncJob?.cancel()
            volumeSyncJob = scope.launch {
                delay(120L)
                if (lastKnownSystemVolumeStep != 0) {
                    lastKnownSystemVolumeStep = 0
                    runCatching { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0) }
                }
            }
            return
        }

        val targetStep = (perceptual * maxVol).roundToInt().coerceIn(1, maxVol)
        val activeStep = if (currentStep == 0) {
            lastKnownSystemVolumeStep = 1
            runCatching { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 1, 0) }
            1
        } else {
            currentStep
        }

        val stepFraction = activeStep.toFloat() / maxVol.toFloat()
        val fineDspGain = (perceptual / stepFraction.coerceAtLeast(0.02f)).coerceIn(0.05f, 1.32f)
        audioProcessor.setDspVolumeGain(fineDspGain)

        // Sincroniza el paso entero de AudioManager al detener/bajar velocidad el dedo para evitar zipper noise
        volumeSyncJob?.cancel()
        volumeSyncJob = scope.launch {
            delay(130L)
            if (targetStep != lastKnownSystemVolumeStep) {
                lastKnownSystemVolumeStep = targetStep
                runCatching {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
                }
                val newBase = (targetStep.toFloat() / maxVol.toFloat()).coerceAtLeast(0.02f)
                audioProcessor.setDspVolumeGain((perceptual / newBase).coerceIn(0.05f, 1.32f))
            }
        }
    }

    fun syncVolumeFromSystem() {
        audioProcessor.setDspVolumeGain(1.0f)
        _state.update { it.copy(volumeFraction = readSystemVolumeFraction()) }
    }

    fun startSleepTimer(
        minutes: Int,
        endOfTrack: Boolean = false,
        fadeOutVolume: Boolean = true,
    ) {
        sleepTimerJob?.cancel()
        audioProcessor.setFadeGain(1f)
        preSleepFadeVolume = readSystemVolumeFraction()

        if (endOfTrack) {
            _state.update {
                it.copy(
                    sleepTimerRemainingSec = 0,
                    sleepTimerTotalSec = 0,
                    sleepTimerEndOfTrack = true,
                )
            }
            return
        }
        if (minutes <= 0) {
            _state.update {
                it.copy(
                    sleepTimerRemainingSec = 0,
                    sleepTimerTotalSec = 0,
                    sleepTimerEndOfTrack = false,
                )
            }
            return
        }
        val totalSeconds = minutes * 60
        _state.update {
            it.copy(
                sleepTimerRemainingSec = totalSeconds,
                sleepTimerTotalSec = totalSeconds,
                sleepTimerEndOfTrack = false,
            )
        }
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining--
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
                if (fadeOutVolume && remaining in 1..60) {
                    val fadeWindow = minOf(60, totalSeconds).toFloat().coerceAtLeast(1f)
                    audioProcessor.setFadeGain((remaining / fadeWindow).coerceIn(0.05f, 1f))
                } else if (!fadeOutVolume && remaining in 1..3) {
                    audioProcessor.setFadeGain(remaining / 3f)
                }
            }
            if (isActive) {
                mediaController?.pause()
                finishSleepTimerAndRestore()
            }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        audioProcessor.setFadeGain(1f)
        preSleepFadeVolume = null
        _state.update {
            it.copy(
                sleepTimerRemainingSec = 0,
                sleepTimerTotalSec = 0,
                sleepTimerEndOfTrack = false,
            )
        }
    }

    private fun finishSleepTimerAndRestore() {
        audioProcessor.setFadeGain(1f)
        preSleepFadeVolume?.let { origVol ->
            // Restaura el volumen del sistema original después de pausar
            setVolumeFraction(origVol)
            preSleepFadeVolume = null
        }
        _state.update {
            it.copy(
                sleepTimerRemainingSec = 0,
                sleepTimerTotalSec = 0,
                sleepTimerEndOfTrack = false,
            )
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var tickCount = 0
            while (isActive) {
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L }
                        ?: _state.value.currentTrack?.durationMs
                        ?: 0L

                    // Verifica bucle A-B durante reproducción
                    val ab = _state.value.abLoop
                    val nowMs = System.currentTimeMillis()
                    if (ab.isActive && controller.isPlaying && pos >= ab.endMs!! && (nowMs - lastAbJumpTimestampMs) > 400L) {
                        lastAbJumpTimestampMs = nowMs
                        controller.seekTo(ab.startMs!!)
                        _state.update {
                            it.copy(
                                positionMs = ab.startMs,
                                abLoop = ab.copy(repeatCount = ab.repeatCount + 1),
                            )
                        }
                    } else {
                        val timerFadeSec = _state.value.sleepTimerRemainingSec
                        if (timerFadeSec !in 1..60) {
                            val cfMs = crossfadeSeconds * 1000L
                            if (cfMs > 0L && dur > cfMs * 2L && controller.isPlaying) {
                                val fadeGain = when {
                                    pos < cfMs -> (pos.toFloat() / cfMs.toFloat()).coerceIn(0.15f, 1f)
                                    dur - pos < cfMs -> ((dur - pos).toFloat() / cfMs.toFloat()).coerceIn(0.15f, 1f)
                                    else -> 1f
                                }
                                audioProcessor.setFadeGain(fadeGain)
                            } else {
                                audioProcessor.setFadeGain(1f)
                            }
                        }

                        val isUserSlidingVol = (volumeSyncJob?.isActive == true) ||
                            (System.currentTimeMillis() - lastSliderTouchMs < 450L)
                        val currentSysStep = runCatching {
                            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        }.getOrDefault(lastKnownSystemVolumeStep)
                        val updatedVolume = if (!isUserSlidingVol && currentSysStep != lastKnownSystemVolumeStep) {
                            audioProcessor.setDspVolumeGain(1.0f)
                            readSystemVolumeFraction()
                        } else {
                            _state.value.volumeFraction
                        }

                        _state.update {
                            it.copy(
                                positionMs = pos,
                                durationMs = dur,
                                isPlaying = controller.isPlaying,
                                volumeFraction = updatedVolume,
                            )
                        }
                    }

                    tickCount++
                    if (tickCount % 25 == 0) {
                        _state.value.currentTrack?.let { tr ->
                            onSaveResumeCallback?.invoke(tr, pos, dur)
                            onSaveQueueSnapshotCallback?.invoke(activeTracks, tr, pos, dur)
                        }
                    }

                    if (!controller.isPlaying) break
                } else {
                    break
                }
                delay(180L)
            }
        }
    }

    private fun syncCurrentTrackFromPlayer() {
        val controller = mediaController ?: return
        val index = controller.currentMediaItemIndex
        val mediaId = controller.currentMediaItem?.mediaId?.toLongOrNull()
        val track = activeTracks.firstOrNull { it.id == mediaId }
            ?: activeTracks.getOrNull(index)
            ?: _state.value.currentTrack
        val dur = controller.duration.takeIf { it > 0L } ?: track?.durationMs ?: 0L
        _state.update {
            it.copy(
                currentTrack = track,
                currentIndex = if (index >= 0) index else it.currentIndex,
                durationMs = dur,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                isPlaying = controller.isPlaying,
            )
        }
    }

    private fun refreshArtworkForNotification() {
        // La portada inicial (albumArtUri) ya se adjunta en Track.toMediaItem().
        // Evitamos replaceMediaItem() en mitad de la reproducción para cero micro-cortes de audio.
        lastLoadedArtTrackId = _state.value.currentTrack?.id
    }

    private fun readSystemVolumeFraction(): Float {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curr = runCatching {
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(0).coerceIn(0, maxVol)
        lastKnownSystemVolumeStep = curr
        val rawFraction = (curr.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)
        return streamFractionToSliderFraction(rawFraction)
    }

    private fun Track.toMediaItem(artworkBytes: ByteArray?): MediaItem {
        val metaBuilder = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
        if (artworkBytes != null) {
            metaBuilder.setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        } else if (albumArtUri != null && albumArtUri.scheme != "file") {
            metaBuilder.setArtworkUri(albumArtUri)
        }
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metaBuilder.build())
            .build()
    }
}
