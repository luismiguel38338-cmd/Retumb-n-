package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.audio.AudioConverterEngine
import com.example.audio.AudioEffectsManager
import com.example.audio.AudioRoutingMonitor
import com.example.audio.MusicAlarmScheduler
import com.example.audio.PlaybackController
import com.example.audio.ProximityGestureManager
import com.example.audio.ReplayGainAnalyzer
import com.example.audio.RetumberoAudioProcessor
import com.example.audio.RingtoneMakerEngine
import com.example.audio.RtaAndLiveMicEngine
import com.example.audio.SessionVisualizerMonitor
import com.example.audio.SongCutterEngine
import com.example.audio.SpeakerTestEngine
import com.example.audio.TvCastManager
import com.example.audio.VoiceRecorderEngine
import com.example.data.CoverArtFetcher
import com.example.data.MediaStoreRepository
import com.example.data.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

class RetumberoApp : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun newImageLoader(): ImageLoader {
        // Caché acotado para evitar saturación de memoria en bibliotecas de +10 000 carátulas
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "retumbon_covers_cache"))
                    .maxSizeBytes(48L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}

class AppContainer(application: Application) {
    val gaplessPlaybackFlow = MutableStateFlow(true)
    val preferFloat32Flow = MutableStateFlow(true)
    val audioBufferModeFlow = MutableStateFlow(com.example.model.AudioBufferMode.STANDARD)
    val audioSessionIdFlow = MutableStateFlow(0)
    val audioProcessor = RetumberoAudioProcessor()
    val audioEffectsManager = AudioEffectsManager(audioProcessor)
    val mediaStoreRepository = MediaStoreRepository(application)
    val preferencesRepository = PreferencesRepository(application)
    val playbackController = PlaybackController(
        context = application,
        audioProcessor = audioProcessor,
        mediaStoreRepository = mediaStoreRepository,
        gaplessPlaybackFlow = gaplessPlaybackFlow,
    )
    val visualizerMonitor = SessionVisualizerMonitor(application)
    val speakerTestEngine = SpeakerTestEngine(application)
    val ringtoneMakerEngine = RingtoneMakerEngine(application)
    val voiceRecorderEngine = VoiceRecorderEngine(application)
    val replayGainAnalyzer = ReplayGainAnalyzer(application)
    val coverArtFetcher = CoverArtFetcher(application)
    val audioConverterEngine = AudioConverterEngine(application)
    val tvCastManager = TvCastManager(application)
    val proximityGestureManager = ProximityGestureManager(application)
    val audioRoutingMonitor = AudioRoutingMonitor(application)
    val rtaAndLiveMicEngine = RtaAndLiveMicEngine()
    val songCutterEngine = SongCutterEngine(application)
    val musicAlarmScheduler = MusicAlarmScheduler(
        context = application,
        playbackController = playbackController,
        mediaStoreRepository = mediaStoreRepository,
        preferencesRepository = preferencesRepository,
    )
}
