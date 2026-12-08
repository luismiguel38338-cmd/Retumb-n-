package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.AudioBufferMode
import com.example.model.BassEngineState
import com.example.model.DspPresetShareBundle
import com.example.model.EQ_MAX_DB
import com.example.model.EQ_MIN_DB
import com.example.model.EQ_PRO_FREQUENCIES_HZ
import com.example.model.EqPreset
import com.example.model.EqualizerState
import com.example.model.LiveProcessorState
import com.example.model.MusicAlarmConfig
import com.example.model.PlaybackHistoryItem
import com.example.model.PlaybackResumeSnapshot
import com.example.model.ResumeProgressItem
import com.example.model.RetumberoBackupBundle
import com.example.model.ReverbType
import com.example.model.SortOption
import com.example.model.SoundEffectsState
import com.example.model.TouchlessSensitivity
import com.example.model.Track
import com.example.model.TrackMetadataOverride
import com.example.model.UserPlaylist
import com.example.model.VoiceRecordingItem
import com.example.model.interpolate10To31
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.retumberoDataStore: DataStore<Preferences> by preferencesDataStore(name = "retumbero_rd_prefs")

class PreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    private object Keys {
        val TUTORIAL_SEEN = booleanPreferencesKey("tutorial_seen")
        val TERMS_ACCEPTED = booleanPreferencesKey("terms_accepted")
        val INITIAL_SETUP_COMPLETED = booleanPreferencesKey("initial_setup_completed")

        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val EQ_PRO_MODE = booleanPreferencesKey("eq_pro_mode")
        val EQ_PRO_BANDS = stringPreferencesKey("eq_pro_bands")
        val EQ_CUSTOM_BANDS = stringPreferencesKey("eq_custom_bands")
        val EQ_CUSTOM_PRO_BANDS = stringPreferencesKey("eq_custom_pro_bands")
        val EQ_BASS_BOOST = intPreferencesKey("eq_bass_boost")
        val EQ_VIRTUALIZER = intPreferencesKey("eq_virtualizer")

        val FX_RETUMBE = booleanPreferencesKey("fx_retumbe")
        val FX_BASS_ENABLED = booleanPreferencesKey("fx_bass_enabled")
        val FX_BASS_PCT = intPreferencesKey("fx_bass_pct")
        val FX_SURROUND_ENABLED = booleanPreferencesKey("fx_surround_enabled")
        val FX_SURROUND_PCT = intPreferencesKey("fx_surround_pct")
        val FX_REVERB_ENABLED = booleanPreferencesKey("fx_reverb_enabled")
        val FX_REVERB_PCT = intPreferencesKey("fx_reverb_pct")
        val FX_REVERB_TYPE = stringPreferencesKey("fx_reverb_type")
        val FX_AMP_ENABLED = booleanPreferencesKey("fx_amp_enabled")
        val FX_AMP_PCT = intPreferencesKey("fx_amp_pct")
        val FX_NIGHT_COMP = booleanPreferencesKey("fx_night_comp")
        val FX_BALANCE = floatPreferencesKey("fx_balance")
        val FX_SUBWOOFER_MODE = booleanPreferencesKey("fx_subwoofer_mode")
        val FX_SUBWOOFER_PCT = intPreferencesKey("fx_subwoofer_pct")
        val FX_VOCAL_REMOVER_ENABLED = booleanPreferencesKey("fx_vocal_remover_enabled")
        val FX_VOCAL_REMOVER_PCT = intPreferencesKey("fx_vocal_remover_pct")

        val SET_SPEAKER_PROTECTION = booleanPreferencesKey("set_speaker_protection")
        val SET_DANGER_WARN = booleanPreferencesKey("set_danger_warn")
        val SET_SMOOTH_EQ = booleanPreferencesKey("set_smooth_eq")
        val SET_SAFE_VOL_PCT = intPreferencesKey("set_safe_vol_pct")
        val SET_GAPLESS = booleanPreferencesKey("set_gapless")
        val SET_CROSSFADE = intPreferencesKey("set_crossfade")
        val SET_SLEEP_TIMER = intPreferencesKey("set_sleep_timer")
        val SET_SLEEP_END_TRACK = booleanPreferencesKey("set_sleep_end_track")
        val SET_SLEEP_FADE_OUT = booleanPreferencesKey("set_sleep_fade_out")
        val SET_KEEP_SCREEN_ON = booleanPreferencesKey("set_keep_screen_on")
        val SET_SHOW_LYRICS = booleanPreferencesKey("set_show_lyrics")
        val SET_HIGH_QUALITY = booleanPreferencesKey("set_high_quality")
        val SET_SORT = stringPreferencesKey("set_sort")
        val SET_GENRE_FILTER = stringPreferencesKey("set_genre_filter")
        val SET_NOTIFICATIONS = booleanPreferencesKey("set_notifications")
        val SET_EVEN_VOLUME = booleanPreferencesKey("set_even_volume")
        val SET_SHAKE_SKIP = booleanPreferencesKey("set_shake_skip")
        val SET_SHAKE_SENS = floatPreferencesKey("set_shake_sens")
        val SET_FLOATING_PLAYER = booleanPreferencesKey("set_floating_player")
        val SET_SPEED = floatPreferencesKey("set_speed")
        val SET_PITCH = intPreferencesKey("set_pitch")

        // Claves nuevas de Prompt 7
        val SET_PER_SONG_EQ = booleanPreferencesKey("set_per_song_eq")
        val SET_AUTO_GENRE_EQ = booleanPreferencesKey("set_auto_genre_eq")
        val SET_TOUCHLESS_NEXT = booleanPreferencesKey("set_touchless_next")
        val SET_TOUCHLESS_PREV = booleanPreferencesKey("set_touchless_prev")
        val SET_TOUCHLESS_SENS = stringPreferencesKey("set_touchless_sens")
        val SET_PAUSE_WIRED = booleanPreferencesKey("set_pause_wired")
        val SET_PAUSE_BT = booleanPreferencesKey("set_pause_bt")
        val SET_RESUME_RECONNECT = booleanPreferencesKey("set_resume_reconnect")
        val SET_AUTO_SCAN = booleanPreferencesKey("set_auto_scan")
        val SET_REMEMBER_VOL = booleanPreferencesKey("set_remember_vol")
        val SET_HEADSET_MULTITAP = booleanPreferencesKey("set_headset_multitap")
        val SET_POCKET_MODE = booleanPreferencesKey("set_pocket_mode")
        val SET_AUTO_COVER_ART = booleanPreferencesKey("set_auto_cover_art")
        val SET_HAPTIC_FEEDBACK = booleanPreferencesKey("set_haptic_feedback")

        val FAVORITE_IDS = stringPreferencesKey("favorite_ids")
        val PLAYLISTS_JSON = stringPreferencesKey("playlists_json")
        val LAST_TRACK_ID = stringPreferencesKey("last_track_id")
        val METADATA_OVERRIDES_JSON = stringPreferencesKey("metadata_overrides_json")
        val HIDDEN_FOLDERS_JSON = stringPreferencesKey("hidden_folders_json")
        val HISTORY_JSON = stringPreferencesKey("playback_history_json")
        val RESUME_JSON = stringPreferencesKey("resume_progress_json")
        val ALARM_JSON = stringPreferencesKey("music_alarm_json")
        val VOICE_RECORDINGS_JSON = stringPreferencesKey("voice_recordings_json")
        val REPLAY_GAIN_JSON = stringPreferencesKey("replay_gain_json")
        val LAST_BACKUP_MS = longPreferencesKey("last_backup_ms")

        val PER_TRACK_EQ_JSON = stringPreferencesKey("per_track_eq_json")
        val GENRE_PRESET_MAP_JSON = stringPreferencesKey("genre_preset_map_json")
        val OUTPUT_VOLUME_MAP_JSON = stringPreferencesKey("output_volume_map_json")
        val LAST_SCAN_MS = longPreferencesKey("last_scan_ms")
        val KNOWN_TRACK_DISCOVERED_JSON = stringPreferencesKey("known_track_discovered_json")

        // Claves del Motor de Bajo (DSP principal RETUMBÓN RD)
        val BASS_ENGINE_ENABLED = booleanPreferencesKey("bass_engine_enabled")
        val BASS_ENGINE_INTENSITY = intPreferencesKey("bass_engine_intensity")
        val BASS_ENGINE_SWEEP_HZ = floatPreferencesKey("bass_engine_sweep_hz")
        val BASS_ENGINE_WIDTH = intPreferencesKey("bass_engine_width")

        // Claves de Efectos Espaciales (DSP Rack / Salida)
        val FX_BASS_REVERB_ENABLED = booleanPreferencesKey("fx_bass_reverb_enabled")
        val FX_BASS_REVERB_AMT = intPreferencesKey("fx_bass_reverb_amt")
        val FX_STEREO_EXP_ENABLED = booleanPreferencesKey("fx_stereo_exp_enabled")
        val FX_STEREO_EXP_AMT = intPreferencesKey("fx_stereo_exp_amt")

        // Claves del Procesador en Vivo (Pantalla 55)
        val LIVE_ACTIVE = booleanPreferencesKey("live_proc_active")
        val LIVE_TUBE_STRIP = booleanPreferencesKey("live_proc_tube_strip")
        val LIVE_TUBE_DRIVE = intPreferencesKey("live_proc_tube_drive")
        val LIVE_WARMTH = intPreferencesKey("live_proc_warmth")
        val LIVE_SWEEP_HZ = floatPreferencesKey("live_proc_sweep_hz")
        val LIVE_WIDE_PCT = intPreferencesKey("live_proc_wide_pct")
        val LIVE_RESTORER_LEVEL = intPreferencesKey("live_proc_restorer_level")

        // Prompt 6 — Apariencia, Opciones de desarrollador y Reanudar cola
        val SET_MINIMALIST_STYLE = booleanPreferencesKey("set_minimalist_style")
        val SET_CUSTOM_BG_PATH = stringPreferencesKey("set_custom_bg_path")
        val SET_CUSTOM_BG_OPACITY = floatPreferencesKey("set_custom_bg_opacity")
        val SET_PREFER_FLOAT32 = booleanPreferencesKey("set_prefer_float32")
        val SET_AUDIO_BUFFER_MODE = stringPreferencesKey("set_audio_buffer_mode")
        val SET_SHOW_DEV_AUDIO_HUD = booleanPreferencesKey("set_show_dev_audio_hud")
        val SET_PLAY_PAUSE_FADE = booleanPreferencesKey("set_play_pause_fade")
        val PLAYBACK_RESUME_SNAPSHOT_JSON = stringPreferencesKey("playback_resume_snapshot_json")
    }

    val tutorialSeenFlow: Flow<Boolean> = context.retumberoDataStore.data.map { prefs ->
        prefs[Keys.TUTORIAL_SEEN] ?: false
    }

    val termsAcceptedFlow: Flow<Boolean> = context.retumberoDataStore.data.map { prefs ->
        prefs[Keys.TERMS_ACCEPTED] ?: false
    }

    val initialSetupCompletedFlow: Flow<Boolean> = context.retumberoDataStore.data.map { prefs ->
        prefs[Keys.INITIAL_SETUP_COMPLETED] ?: false
    }

    val customEqBandsFlow: Flow<Pair<List<Float>, List<Float>>> = context.retumberoDataStore.data.map { prefs ->
        val b10 = prefs[Keys.EQ_CUSTOM_BANDS]?.split(",")
            ?.mapNotNull { it.toFloatOrNull()?.coerceIn(EQ_MIN_DB, EQ_MAX_DB) }
            ?.takeIf { it.size == 10 }
            ?: EqPreset.CUSTOM.gainsDb
        val b31 = prefs[Keys.EQ_CUSTOM_PRO_BANDS]?.split(",")
            ?.mapNotNull { it.toFloatOrNull()?.coerceIn(EQ_MIN_DB, EQ_MAX_DB) }
            ?.takeIf { it.size == EQ_PRO_FREQUENCIES_HZ.size }
            ?: EqPreset.CUSTOM.proGains31Db
        b10 to b31
    }

    val equalizerStateFlow: Flow<EqualizerState> = context.retumberoDataStore.data.map { prefs ->
        val presetName = prefs[Keys.EQ_PRESET] ?: EqPreset.FLAT.name
        val preset = runCatching { EqPreset.valueOf(presetName) }.getOrDefault(EqPreset.FLAT)
        val rawBands = prefs[Keys.EQ_BANDS]
        val bands = if (!rawBands.isNullOrBlank()) {
            rawBands.split(",").mapNotNull { it.toFloatOrNull()?.coerceIn(EQ_MIN_DB, EQ_MAX_DB) }
                .takeIf { it.size == 10 }
                ?: preset.gainsDb
        } else {
            preset.gainsDb
        }
        val rawProBands = prefs[Keys.EQ_PRO_BANDS]
        val proBands = if (!rawProBands.isNullOrBlank()) {
            rawProBands.split(",").mapNotNull { it.toFloatOrNull()?.coerceIn(EQ_MIN_DB, EQ_MAX_DB) }
                .takeIf { it.size == EQ_PRO_FREQUENCIES_HZ.size }
                ?: preset.proGains31Db
        } else {
            preset.proGains31Db
        }
        EqualizerState(
            enabled = prefs[Keys.EQ_ENABLED] ?: true,
            preset = preset,
            bandGainsDb = bands,
            isProMode = prefs[Keys.EQ_PRO_MODE] ?: true,
            proBandGainsDb = proBands,
            bassBoostPercent = prefs[Keys.EQ_BASS_BOOST] ?: 70,
            virtualizerPercent = prefs[Keys.EQ_VIRTUALIZER] ?: 40,
        )
    }

    val bassEngineStateFlow: Flow<BassEngineState> = context.retumberoDataStore.data.map { prefs ->
        BassEngineState(
            enabled = prefs[Keys.BASS_ENGINE_ENABLED] ?: false,
            intensityPercent = (prefs[Keys.BASS_ENGINE_INTENSITY] ?: 100).coerceIn(0, 100),
            sweepHz = (prefs[Keys.BASS_ENGINE_SWEEP_HZ] ?: 45f).coerceIn(35f, 80f),
            widthPercent = (prefs[Keys.BASS_ENGINE_WIDTH] ?: 50).coerceIn(0, 100),
        )
    }

    val soundEffectsFlow: Flow<SoundEffectsState> = context.retumberoDataStore.data.map { prefs ->
        val reverbTypeName = prefs[Keys.FX_REVERB_TYPE] ?: ReverbType.SALA.name
        val reverbType = runCatching { ReverbType.valueOf(reverbTypeName) }.getOrDefault(ReverbType.SALA)
        SoundEffectsState(
            retumbeMode = prefs[Keys.FX_RETUMBE] ?: false,
            bassBoostEnabled = prefs[Keys.FX_BASS_ENABLED] ?: true,
            bassBoostPercent = prefs[Keys.FX_BASS_PCT] ?: 70,
            surroundEnabled = prefs[Keys.FX_SURROUND_ENABLED] ?: true,
            surroundPercent = prefs[Keys.FX_SURROUND_PCT] ?: 45,
            reverbEnabled = prefs[Keys.FX_REVERB_ENABLED] ?: true,
            reverbPercent = prefs[Keys.FX_REVERB_PCT] ?: 20,
            reverbType = reverbType,
            volumeAmpEnabled = prefs[Keys.FX_AMP_ENABLED] ?: true,
            volumeAmpPercent = prefs[Keys.FX_AMP_PCT] ?: 60,
            nightCompressorEnabled = prefs[Keys.FX_NIGHT_COMP] ?: false,
            balance = prefs[Keys.FX_BALANCE] ?: 0f,
            subwooferMode = prefs[Keys.FX_SUBWOOFER_MODE] ?: false,
            subwooferLevelPercent = prefs[Keys.FX_SUBWOOFER_PCT] ?: 80,
            vocalRemoverEnabled = prefs[Keys.FX_VOCAL_REMOVER_ENABLED] ?: false,
            vocalRemoverPercent = prefs[Keys.FX_VOCAL_REMOVER_PCT] ?: 80,
            bassReverbEnabled = prefs[Keys.FX_BASS_REVERB_ENABLED] ?: true,
            bassReverbAmountPercent = (prefs[Keys.FX_BASS_REVERB_AMT] ?: 0).coerceIn(0, 100),
            stereoExpanderEnabled = prefs[Keys.FX_STEREO_EXP_ENABLED] ?: true,
            stereoExpanderAmountPercent = (prefs[Keys.FX_STEREO_EXP_AMT] ?: 0).coerceIn(0, 100),
        )
    }

    val liveProcessorStateFlow: Flow<LiveProcessorState> = context.retumberoDataStore.data.map { prefs ->
        LiveProcessorState(
            active = prefs[Keys.LIVE_ACTIVE] ?: true,
            tubeStripEnabled = prefs[Keys.LIVE_TUBE_STRIP] ?: true,
            tubeDrivePercent = (prefs[Keys.LIVE_TUBE_DRIVE] ?: 30).coerceIn(0, 100),
            warmthPercent = (prefs[Keys.LIVE_WARMTH] ?: 35).coerceIn(0, 100),
            sweepHz = (prefs[Keys.LIVE_SWEEP_HZ] ?: 62f).coerceIn(40f, 110f),
            widePercent = (prefs[Keys.LIVE_WIDE_PCT] ?: 55).coerceIn(0, 100),
            restorerLevelPercent = (prefs[Keys.LIVE_RESTORER_LEVEL] ?: 45).coerceIn(0, 100),
        )
    }

    val settingsFlow: Flow<AppSettings> = context.retumberoDataStore.data.map { prefs ->
        val sort = runCatching {
            SortOption.valueOf(prefs[Keys.SET_SORT] ?: SortOption.TITLE.name)
        }.getOrDefault(SortOption.TITLE)
        val sens = runCatching {
            TouchlessSensitivity.valueOf(prefs[Keys.SET_TOUCHLESS_SENS] ?: TouchlessSensitivity.MEDIUM.name)
        }.getOrDefault(TouchlessSensitivity.MEDIUM)

        val bufMode = runCatching {
            AudioBufferMode.valueOf(prefs[Keys.SET_AUDIO_BUFFER_MODE] ?: AudioBufferMode.STANDARD.name)
        }.getOrDefault(AudioBufferMode.STANDARD)

        AppSettings(
            speakerProtection = prefs[Keys.SET_SPEAKER_PROTECTION] ?: true,
            dangerousLevelWarning = prefs[Keys.SET_DANGER_WARN] ?: true,
            smoothEqTransitions = prefs[Keys.SET_SMOOTH_EQ] ?: true,
            safeVolumeLimitPercent = prefs[Keys.SET_SAFE_VOL_PCT] ?: 90,
            gaplessPlayback = prefs[Keys.SET_GAPLESS] ?: true,
            crossfadeSeconds = prefs[Keys.SET_CROSSFADE] ?: 6,
            sleepTimerMinutes = prefs[Keys.SET_SLEEP_TIMER] ?: 0,
            sleepEndOfTrack = prefs[Keys.SET_SLEEP_END_TRACK] ?: false,
            sleepFadeOutVolume = prefs[Keys.SET_SLEEP_FADE_OUT] ?: true,
            keepScreenOn = prefs[Keys.SET_KEEP_SCREEN_ON] ?: false,
            showLyrics = prefs[Keys.SET_SHOW_LYRICS] ?: true,
            highAudioQuality = prefs[Keys.SET_HIGH_QUALITY] ?: true,
            sortOption = sort,
            genreFilter = prefs[Keys.SET_GENRE_FILTER] ?: "Todas",
            playbackNotifications = prefs[Keys.SET_NOTIFICATIONS] ?: true,
            evenVolumeEnabled = prefs[Keys.SET_EVEN_VOLUME] ?: false,
            shakeToChangeEnabled = prefs[Keys.SET_SHAKE_SKIP] ?: false,
            shakeSensitivity = prefs[Keys.SET_SHAKE_SENS] ?: 0.65f,
            floatingPlayerEnabled = prefs[Keys.SET_FLOATING_PLAYER] ?: false,
            playbackSpeed = prefs[Keys.SET_SPEED] ?: 1.0f,
            playbackPitchSemitones = prefs[Keys.SET_PITCH] ?: 0,
            perSongEqEnabled = prefs[Keys.SET_PER_SONG_EQ] ?: true,
            autoGenreEqEnabled = prefs[Keys.SET_AUTO_GENRE_EQ] ?: false,
            touchlessNextEnabled = prefs[Keys.SET_TOUCHLESS_NEXT] ?: false,
            touchlessPrevEnabled = prefs[Keys.SET_TOUCHLESS_PREV] ?: false,
            touchlessSensitivity = sens,
            pauseOnWiredUnplug = prefs[Keys.SET_PAUSE_WIRED] ?: true,
            pauseOnBluetoothDisconnect = prefs[Keys.SET_PAUSE_BT] ?: true,
            resumeOnReconnect = prefs[Keys.SET_RESUME_RECONNECT] ?: false,
            autoScanNewSongs = prefs[Keys.SET_AUTO_SCAN] ?: true,
            rememberVolumePerOutput = prefs[Keys.SET_REMEMBER_VOL] ?: true,
            headsetMultiTapEnabled = prefs[Keys.SET_HEADSET_MULTITAP] ?: true,
            pocketModeEnabled = prefs[Keys.SET_POCKET_MODE] ?: false,
            autoCoverArtEnabled = prefs[Keys.SET_AUTO_COVER_ART] ?: true,
            hapticFeedbackEnabled = prefs[Keys.SET_HAPTIC_FEEDBACK] ?: true,
            minimalistStyle = prefs[Keys.SET_MINIMALIST_STYLE] ?: false,
            customBackgroundPath = prefs[Keys.SET_CUSTOM_BG_PATH]?.takeIf { it.isNotBlank() },
            customBackgroundOpacity = (prefs[Keys.SET_CUSTOM_BG_OPACITY] ?: 0.30f).coerceIn(0.10f, 0.55f),
            preferFloat32Pcm = prefs[Keys.SET_PREFER_FLOAT32] ?: true,
            audioBufferMode = bufMode,
            showDevAudioHud = prefs[Keys.SET_SHOW_DEV_AUDIO_HUD] ?: false,
            playPauseFadeEnabled = prefs[Keys.SET_PLAY_PAUSE_FADE] ?: true,
        )
    }

    val playbackResumeSnapshotFlow: Flow<PlaybackResumeSnapshot?> = context.retumberoDataStore.data.map { prefs ->
        val raw = prefs[Keys.PLAYBACK_RESUME_SNAPSHOT_JSON]
        if (raw.isNullOrBlank()) null
        else runCatching { json.decodeFromString<PlaybackResumeSnapshot>(raw) }.getOrNull()
    }

    val favoriteIdsFlow: Flow<Set<Long>> = context.retumberoDataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_IDS]
            ?.split(",")
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            ?: emptySet()
    }

    val playlistsFlow: Flow<List<UserPlaylist>> = context.retumberoDataStore.data.map { prefs ->
        val raw = prefs[Keys.PLAYLISTS_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<UserPlaylist>>(raw) }.getOrDefault(emptyList())
    }

    val lastTrackIdFlow: Flow<Long?> = context.retumberoDataStore.data.map { prefs ->
        prefs[Keys.LAST_TRACK_ID]?.toLongOrNull()
    }

    val metadataOverridesFlow: Flow<Map<Long, TrackMetadataOverride>> = context.retumberoDataStore.data.map { prefs ->
        val raw = prefs[Keys.METADATA_OVERRIDES_JSON]
        if (raw.isNullOrBlank()) emptyMap()
        else runCatching {
            json.decodeFromString<List<TrackMetadataOverride>>(raw).associateBy { it.trackId }
        }.getOrDefault(emptyMap())
    }

    val hiddenFoldersFlow: Flow<Set<String>> = context.retumberoDataStore.data.map { prefs ->
        val raw = prefs[Keys.HIDDEN_FOLDERS_JSON]
        if (raw.isNullOrBlank()) emptySet()
        else runCatching { json.decodeFromString<Set<String>>(raw) }.getOrDefault(emptySet())
    }

    val playbackHistoryFlow: Flow<List<PlaybackHistoryItem>> = context.retumberoDataStore.data.map { prefs ->
        val raw = prefs[Keys.HISTORY_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<PlaybackHistoryItem>>(raw) }.getOrDefault(emptyList())
    }

    val resumeProgressFlow: Flow<Map<Long, ResumeProgressItem>> = context.retumberoDataStore.data.map { prefs ->
        val raw = prefs[Keys.RESUME_JSON]
        if (raw.isNullOrBlank()) emptyMap()
        else runCatching {
            json.decodeFromString<List<ResumeProgressItem>>(raw).associateBy { it.trackId }
        }.getOrDefault(emptyMap())
    }

    val alarmConfigFlow: Flow<MusicAlarmConfig> = context.retumberoDataStore.data.map { prefs ->
        val raw = prefs[Keys.ALARM_JSON]
        if (raw.isNullOrBlank()) MusicAlarmConfig()
        else runCatching { json.decodeFromString<MusicAlarmConfig>(raw) }.getOrDefault(MusicAlarmConfig())
    }

    val voiceRecordingsFlow: Flow<List<VoiceRecordingItem>> = context.retumberoDataStore.data.map { prefs ->
        val raw = prefs[Keys.VOICE_RECORDINGS_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<VoiceRecordingItem>>(raw) }.getOrDefault(emptyList())
    }

    val replayGainCacheFlow: Flow<Map<Long, Float>> = context.retumberoDataStore.data.map { prefs ->
        val raw = prefs[Keys.REPLAY_GAIN_JSON]
        if (raw.isNullOrBlank()) emptyMap()
        else runCatching { json.decodeFromString<Map<Long, Float>>(raw) }.getOrDefault(emptyMap())
    }

    val lastBackupMsFlow: Flow<Long> = context.retumberoDataStore.data.map { prefs ->
        prefs[Keys.LAST_BACKUP_MS] ?: 0L
    }

    // EQ personalizado guardado por ID de canción
    val perTrackEqFlow: Flow<Map<Long, List<Float>>> = context.retumberoDataStore.data.map { prefs ->
        val raw = prefs[Keys.PER_TRACK_EQ_JSON]
        if (raw.isNullOrBlank()) emptyMap()
        else runCatching { json.decodeFromString<Map<Long, List<Float>>>(raw) }.getOrDefault(emptyMap())
    }

    // Mapa de género -> nombre de EqPreset (null = "Sin cambio")
    val genrePresetMapFlow: Flow<Map<String, String?>> = context.retumberoDataStore.data.map { prefs ->
        val raw = prefs[Keys.GENRE_PRESET_MAP_JSON]
        if (raw.isNullOrBlank()) defaultGenrePresetMap()
        else runCatching { json.decodeFromString<Map<String, String?>>(raw) }.getOrDefault(defaultGenrePresetMap())
    }

    // Memoria de volumen por tipo de salida de audio
    val outputVolumeMapFlow: Flow<Map<String, Int>> = context.retumberoDataStore.data.map { prefs ->
        val raw = prefs[Keys.OUTPUT_VOLUME_MAP_JSON]
        if (raw.isNullOrBlank()) emptyMap()
        else runCatching { json.decodeFromString<Map<String, Int>>(raw) }.getOrDefault(emptyMap())
    }

    val lastScanTimestampMsFlow: Flow<Long> = context.retumberoDataStore.data.map { prefs ->
        prefs[Keys.LAST_SCAN_MS] ?: 0L
    }

    // Mapa trackId -> timestamp (ms) en que se descubrió como nueva para mantener insignia 7 días
    val knownTrackDiscoveredFlow: Flow<Map<Long, Long>> = context.retumberoDataStore.data.map { prefs ->
        val raw = prefs[Keys.KNOWN_TRACK_DISCOVERED_JSON]
        if (raw.isNullOrBlank()) emptyMap()
        else runCatching { json.decodeFromString<Map<Long, Long>>(raw) }.getOrDefault(emptyMap())
    }

    private fun defaultGenrePresetMap(): Map<String, String?> = mapOf(
        "Bachata" to EqPreset.BACHATA.name,
        "Merengue" to EqPreset.MERENGUE.name,
        "Salsa" to EqPreset.SALSA.name,
        "Perico Ripiao" to EqPreset.PERICO_RIPIAO.name,
        "Dembow" to EqPreset.DEMBOW.name,
        "Urbano" to EqPreset.MUSICOLOGO.name,
        "Reguetón" to EqPreset.REGUETON.name,
        "Reggaetón" to EqPreset.REGUETON.name,
        "Balada" to EqPreset.BALADA.name,
        "Rock" to EqPreset.ROCK.name,
        "Jazz" to EqPreset.JAZZ.name,
        "Clásica" to EqPreset.CLASICA.name,
        "Electrónica" to EqPreset.HEAVY_BASS.name,
    )

    suspend fun setTutorialSeen(seen: Boolean) {
        context.retumberoDataStore.edit { it[Keys.TUTORIAL_SEEN] = seen }
    }

    suspend fun setTermsAccepted(accepted: Boolean) {
        context.retumberoDataStore.edit { it[Keys.TERMS_ACCEPTED] = accepted }
    }

    suspend fun setInitialSetupCompleted(completed: Boolean) {
        context.retumberoDataStore.edit { it[Keys.INITIAL_SETUP_COMPLETED] = completed }
    }

    suspend fun saveCustomEqCurve(gains10: List<Float>, gains31: List<Float>) {
        context.retumberoDataStore.edit { prefs ->
            prefs[Keys.EQ_CUSTOM_BANDS] = gains10.joinToString(",")
            prefs[Keys.EQ_CUSTOM_PRO_BANDS] = gains31.joinToString(",")
        }
    }

    suspend fun saveEqualizer(state: EqualizerState) {
        context.retumberoDataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = state.enabled
            prefs[Keys.EQ_PRESET] = state.preset.name
            prefs[Keys.EQ_BANDS] = state.bandGainsDb.joinToString(",")
            prefs[Keys.EQ_PRO_MODE] = state.isProMode
            prefs[Keys.EQ_PRO_BANDS] = state.proBandGainsDb.joinToString(",")
            if (state.preset == EqPreset.CUSTOM) {
                prefs[Keys.EQ_CUSTOM_BANDS] = state.bandGainsDb.joinToString(",")
                prefs[Keys.EQ_CUSTOM_PRO_BANDS] = state.proBandGainsDb.joinToString(",")
            }
            prefs[Keys.EQ_BASS_BOOST] = state.bassBoostPercent
            prefs[Keys.EQ_VIRTUALIZER] = state.virtualizerPercent
        }
    }

    suspend fun saveBassEngine(state: BassEngineState) {
        context.retumberoDataStore.edit { prefs ->
            prefs[Keys.BASS_ENGINE_ENABLED] = state.enabled
            prefs[Keys.BASS_ENGINE_INTENSITY] = state.intensityPercent.coerceIn(0, 100)
            prefs[Keys.BASS_ENGINE_SWEEP_HZ] = state.sweepHz.coerceIn(35f, 80f)
            prefs[Keys.BASS_ENGINE_WIDTH] = state.widthPercent.coerceIn(0, 100)
        }
    }

    suspend fun saveSoundEffects(state: SoundEffectsState) {
        context.retumberoDataStore.edit { prefs ->
            prefs[Keys.FX_RETUMBE] = state.retumbeMode
            prefs[Keys.FX_BASS_ENABLED] = state.bassBoostEnabled
            prefs[Keys.FX_BASS_PCT] = state.bassBoostPercent
            prefs[Keys.FX_SURROUND_ENABLED] = state.surroundEnabled
            prefs[Keys.FX_SURROUND_PCT] = state.surroundPercent
            prefs[Keys.FX_REVERB_ENABLED] = state.reverbEnabled
            prefs[Keys.FX_REVERB_PCT] = state.reverbPercent
            prefs[Keys.FX_REVERB_TYPE] = state.reverbType.name
            prefs[Keys.FX_AMP_ENABLED] = state.volumeAmpEnabled
            prefs[Keys.FX_AMP_PCT] = state.volumeAmpPercent
            prefs[Keys.FX_NIGHT_COMP] = state.nightCompressorEnabled
            prefs[Keys.FX_BALANCE] = state.balance
            prefs[Keys.FX_SUBWOOFER_MODE] = state.subwooferMode
            prefs[Keys.FX_SUBWOOFER_PCT] = state.subwooferLevelPercent
            prefs[Keys.FX_VOCAL_REMOVER_ENABLED] = state.vocalRemoverEnabled
            prefs[Keys.FX_VOCAL_REMOVER_PCT] = state.vocalRemoverPercent
            prefs[Keys.FX_BASS_REVERB_ENABLED] = state.bassReverbEnabled
            prefs[Keys.FX_BASS_REVERB_AMT] = state.bassReverbAmountPercent.coerceIn(0, 100)
            prefs[Keys.FX_STEREO_EXP_ENABLED] = state.stereoExpanderEnabled
            prefs[Keys.FX_STEREO_EXP_AMT] = state.stereoExpanderAmountPercent.coerceIn(0, 100)
        }
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.retumberoDataStore.edit { prefs ->
            prefs[Keys.SET_SPEAKER_PROTECTION] = settings.speakerProtection
            prefs[Keys.SET_DANGER_WARN] = settings.dangerousLevelWarning
            prefs[Keys.SET_SMOOTH_EQ] = settings.smoothEqTransitions
            prefs[Keys.SET_SAFE_VOL_PCT] = settings.safeVolumeLimitPercent
            prefs[Keys.SET_GAPLESS] = settings.gaplessPlayback
            prefs[Keys.SET_CROSSFADE] = settings.crossfadeSeconds
            prefs[Keys.SET_SLEEP_TIMER] = settings.sleepTimerMinutes
            prefs[Keys.SET_SLEEP_END_TRACK] = settings.sleepEndOfTrack
            prefs[Keys.SET_SLEEP_FADE_OUT] = settings.sleepFadeOutVolume
            prefs[Keys.SET_KEEP_SCREEN_ON] = settings.keepScreenOn
            prefs[Keys.SET_SHOW_LYRICS] = settings.showLyrics
            prefs[Keys.SET_HIGH_QUALITY] = settings.highAudioQuality
            prefs[Keys.SET_SORT] = settings.sortOption.name
            prefs[Keys.SET_GENRE_FILTER] = settings.genreFilter
            prefs[Keys.SET_NOTIFICATIONS] = settings.playbackNotifications
            prefs[Keys.SET_EVEN_VOLUME] = settings.evenVolumeEnabled
            prefs[Keys.SET_SHAKE_SKIP] = settings.shakeToChangeEnabled
            prefs[Keys.SET_SHAKE_SENS] = settings.shakeSensitivity
            prefs[Keys.SET_FLOATING_PLAYER] = settings.floatingPlayerEnabled
            prefs[Keys.SET_SPEED] = settings.playbackSpeed
            prefs[Keys.SET_PITCH] = settings.playbackPitchSemitones
            prefs[Keys.SET_PER_SONG_EQ] = settings.perSongEqEnabled
            prefs[Keys.SET_AUTO_GENRE_EQ] = settings.autoGenreEqEnabled
            prefs[Keys.SET_TOUCHLESS_NEXT] = settings.touchlessNextEnabled
            prefs[Keys.SET_TOUCHLESS_PREV] = settings.touchlessPrevEnabled
            prefs[Keys.SET_TOUCHLESS_SENS] = settings.touchlessSensitivity.name
            prefs[Keys.SET_PAUSE_WIRED] = settings.pauseOnWiredUnplug
            prefs[Keys.SET_PAUSE_BT] = settings.pauseOnBluetoothDisconnect
            prefs[Keys.SET_RESUME_RECONNECT] = settings.resumeOnReconnect
            prefs[Keys.SET_AUTO_SCAN] = settings.autoScanNewSongs
            prefs[Keys.SET_REMEMBER_VOL] = settings.rememberVolumePerOutput
            prefs[Keys.SET_HEADSET_MULTITAP] = settings.headsetMultiTapEnabled
            prefs[Keys.SET_POCKET_MODE] = settings.pocketModeEnabled
            prefs[Keys.SET_AUTO_COVER_ART] = settings.autoCoverArtEnabled
            prefs[Keys.SET_HAPTIC_FEEDBACK] = settings.hapticFeedbackEnabled
            prefs[Keys.SET_MINIMALIST_STYLE] = settings.minimalistStyle
            if (settings.customBackgroundPath.isNullOrBlank()) {
                prefs.remove(Keys.SET_CUSTOM_BG_PATH)
            } else {
                prefs[Keys.SET_CUSTOM_BG_PATH] = settings.customBackgroundPath
            }
            prefs[Keys.SET_CUSTOM_BG_OPACITY] = settings.customBackgroundOpacity.coerceIn(0.10f, 0.55f)
            prefs[Keys.SET_PREFER_FLOAT32] = settings.preferFloat32Pcm
            prefs[Keys.SET_AUDIO_BUFFER_MODE] = settings.audioBufferMode.name
            prefs[Keys.SET_SHOW_DEV_AUDIO_HUD] = settings.showDevAudioHud
            prefs[Keys.SET_PLAY_PAUSE_FADE] = settings.playPauseFadeEnabled
        }
    }

    suspend fun saveLiveProcessor(state: LiveProcessorState) {
        context.retumberoDataStore.edit { prefs ->
            prefs[Keys.LIVE_ACTIVE] = state.active
            prefs[Keys.LIVE_TUBE_STRIP] = state.tubeStripEnabled
            prefs[Keys.LIVE_TUBE_DRIVE] = state.tubeDrivePercent.coerceIn(0, 100)
            prefs[Keys.LIVE_WARMTH] = state.warmthPercent.coerceIn(0, 100)
            prefs[Keys.LIVE_SWEEP_HZ] = state.sweepHz.coerceIn(40f, 110f)
            prefs[Keys.LIVE_WIDE_PCT] = state.widePercent.coerceIn(0, 100)
            prefs[Keys.LIVE_RESTORER_LEVEL] = state.restorerLevelPercent.coerceIn(0, 100)
        }
    }

    suspend fun resetAllSettings() {
        saveEqualizer(EqualizerState())
        saveBassEngine(BassEngineState())
        saveSoundEffects(SoundEffectsState())
        saveSettings(AppSettings())
        saveLiveProcessor(LiveProcessorState())
    }

    suspend fun saveTrackEq(trackId: Long, gains10: List<Float>) {
        context.retumberoDataStore.edit { prefs ->
            val current = prefs[Keys.PER_TRACK_EQ_JSON]?.let {
                runCatching { json.decodeFromString<Map<Long, List<Float>>>(it) }.getOrDefault(emptyMap())
            }.orEmpty().toMutableMap()
            current[trackId] = gains10
            prefs[Keys.PER_TRACK_EQ_JSON] = json.encodeToString(current)
        }
    }

    suspend fun removeTrackEq(trackId: Long) {
        context.retumberoDataStore.edit { prefs ->
            val current = prefs[Keys.PER_TRACK_EQ_JSON]?.let {
                runCatching { json.decodeFromString<Map<Long, List<Float>>>(it) }.getOrDefault(emptyMap())
            }.orEmpty().toMutableMap()
            current.remove(trackId)
            prefs[Keys.PER_TRACK_EQ_JSON] = json.encodeToString(current)
        }
    }

    suspend fun clearAllTrackEq() {
        context.retumberoDataStore.edit { prefs ->
            prefs.remove(Keys.PER_TRACK_EQ_JSON)
        }
    }

    suspend fun saveGenrePreset(genreName: String, presetNameOrNull: String?) {
        context.retumberoDataStore.edit { prefs ->
            val current = prefs[Keys.GENRE_PRESET_MAP_JSON]?.let {
                runCatching { json.decodeFromString<Map<String, String?>>(it) }.getOrDefault(defaultGenrePresetMap())
            }.orEmpty().toMutableMap()
            current[genreName] = presetNameOrNull
            prefs[Keys.GENRE_PRESET_MAP_JSON] = json.encodeToString(current)
        }
    }

    suspend fun saveOutputVolume(categoryKey: String, percent: Int) {
        context.retumberoDataStore.edit { prefs ->
            val current = prefs[Keys.OUTPUT_VOLUME_MAP_JSON]?.let {
                runCatching { json.decodeFromString<Map<String, Int>>(it) }.getOrDefault(emptyMap())
            }.orEmpty().toMutableMap()
            current[categoryKey] = percent.coerceIn(5, 100)
            prefs[Keys.OUTPUT_VOLUME_MAP_JSON] = json.encodeToString(current)
        }
    }

    suspend fun recordDiscoveredTracks(trackIds: List<Long>, isInitialBaseline: Boolean) {
        val now = System.currentTimeMillis()
        context.retumberoDataStore.edit { prefs ->
            val existing = prefs[Keys.KNOWN_TRACK_DISCOVERED_JSON]?.let {
                runCatching { json.decodeFromString<Map<Long, Long>>(it) }.getOrDefault(emptyMap())
            }.orEmpty().toMutableMap()
            val sevenDaysMs = 7L * 24L * 3600L * 1000L
            // Mantener registros vigentes (conocidas antiguas marcan timestamp 1L para no mostrarse como NUEVA)
            trackIds.forEach { id ->
                if (!existing.containsKey(id)) {
                    existing[id] = if (isInitialBaseline) 1L else now
                }
            }
            // Limpiar marcas de "NUEVA" que excedan 7 días convirtiéndolas en vistas antiguas
            existing.keys.toList().forEach { id ->
                val ts = existing[id] ?: 1L
                if (ts > 1L && now - ts > sevenDaysMs) {
                    existing[id] = 1L
                }
            }
            prefs[Keys.KNOWN_TRACK_DISCOVERED_JSON] = json.encodeToString(existing)
            prefs[Keys.LAST_SCAN_MS] = now
        }
    }

    suspend fun acknowledgeAllNewSongs() {
        val now = System.currentTimeMillis()
        context.retumberoDataStore.edit { prefs ->
            val existing = prefs[Keys.KNOWN_TRACK_DISCOVERED_JSON]?.let {
                runCatching { json.decodeFromString<Map<Long, Long>>(it) }.getOrDefault(emptyMap())
            }.orEmpty().mapValues { 1L }
            prefs[Keys.KNOWN_TRACK_DISCOVERED_JSON] = json.encodeToString(existing)
            prefs[Keys.LAST_SCAN_MS] = now
        }
    }

    suspend fun toggleFavorite(trackId: Long) {
        context.retumberoDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_IDS]
                ?.split(",")
                ?.mapNotNull { it.toLongOrNull() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (!current.add(trackId)) current.remove(trackId)
            prefs[Keys.FAVORITE_IDS] = current.joinToString(",")
        }
    }

    suspend fun savePlaylists(playlists: List<UserPlaylist>) {
        context.retumberoDataStore.edit { prefs ->
            prefs[Keys.PLAYLISTS_JSON] = json.encodeToString(playlists)
        }
    }

    suspend fun saveLastTrackId(trackId: Long) {
        context.retumberoDataStore.edit { prefs ->
            prefs[Keys.LAST_TRACK_ID] = trackId.toString()
        }
    }

    suspend fun saveTrackOverride(override: TrackMetadataOverride) {
        context.retumberoDataStore.edit { prefs ->
            val current = prefs[Keys.METADATA_OVERRIDES_JSON]?.let {
                runCatching { json.decodeFromString<List<TrackMetadataOverride>>(it) }.getOrDefault(emptyList())
            }.orEmpty().associateBy { it.trackId }.toMutableMap()
            current[override.trackId] = override
            prefs[Keys.METADATA_OVERRIDES_JSON] = json.encodeToString(current.values.toList())
        }
    }

    suspend fun toggleHiddenFolder(folderPath: String) {
        context.retumberoDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_FOLDERS_JSON]?.let {
                runCatching { json.decodeFromString<Set<String>>(it) }.getOrDefault(emptySet())
            }.orEmpty().toMutableSet()
            if (!current.add(folderPath)) current.remove(folderPath)
            prefs[Keys.HIDDEN_FOLDERS_JSON] = json.encodeToString(current)
        }
    }

    suspend fun recordPlaybackHistory(track: Track) {
        context.retumberoDataStore.edit { prefs ->
            val now = System.currentTimeMillis()
            val list = prefs[Keys.HISTORY_JSON]?.let {
                runCatching { json.decodeFromString<List<PlaybackHistoryItem>>(it) }.getOrDefault(emptyList())
            }.orEmpty().toMutableList()
            val head = list.firstOrNull()
            if (head != null && head.trackId == track.id && (now - head.playedAtMs) < 120_000L) {
                list[0] = head.copy(playedAtMs = now)
            } else {
                list.add(
                    0,
                    PlaybackHistoryItem(
                        trackId = track.id,
                        title = track.title,
                        artist = track.artist,
                        albumArtUri = track.albumArtUri?.toString(),
                        playedAtMs = now,
                    ),
                )
            }
            prefs[Keys.HISTORY_JSON] = json.encodeToString(list.take(100))
        }
    }

    suspend fun saveResumePosition(trackId: Long, positionMs: Long, durationMs: Long) {
        if (durationMs <= 10_000L) return
        context.retumberoDataStore.edit { prefs ->
            val map = prefs[Keys.RESUME_JSON]?.let {
                runCatching { json.decodeFromString<List<ResumeProgressItem>>(it) }.getOrDefault(emptyList())
            }.orEmpty().associateBy { it.trackId }.toMutableMap()

            if (positionMs < 3000L || positionMs > durationMs - 4000L) {
                map.remove(trackId)
            } else {
                map[trackId] = ResumeProgressItem(
                    trackId = trackId,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    updatedAtMs = System.currentTimeMillis(),
                )
            }
            val sorted = map.values.sortedByDescending { it.updatedAtMs }.take(40)
            prefs[Keys.RESUME_JSON] = json.encodeToString(sorted)
        }
    }

    suspend fun saveAlarmConfig(config: MusicAlarmConfig) {
        context.retumberoDataStore.edit { prefs ->
            prefs[Keys.ALARM_JSON] = json.encodeToString(config)
        }
    }

    suspend fun saveVoiceRecordings(recordings: List<VoiceRecordingItem>) {
        context.retumberoDataStore.edit { prefs ->
            prefs[Keys.VOICE_RECORDINGS_JSON] = json.encodeToString(recordings)
        }
    }

    suspend fun saveReplayGainEntry(trackId: Long, gainLinear: Float) {
        context.retumberoDataStore.edit { prefs ->
            val map = prefs[Keys.REPLAY_GAIN_JSON]?.let {
                runCatching { json.decodeFromString<Map<Long, Float>>(it) }.getOrDefault(emptyMap())
            }.orEmpty().toMutableMap()
            map[trackId] = gainLinear
            prefs[Keys.REPLAY_GAIN_JSON] = json.encodeToString(map)
        }
    }

    suspend fun createBackupJson(): String {
        val now = System.currentTimeMillis()
        val bundle = RetumberoBackupBundle(
            createdAtMs = now,
            equalizer = equalizerStateFlow.first(),
            effects = soundEffectsFlow.first(),
            settings = settingsFlow.first(),
            playlists = playlistsFlow.first(),
            favoriteIds = favoriteIdsFlow.first(),
            hiddenFolders = hiddenFoldersFlow.first(),
            metadataOverrides = metadataOverridesFlow.first().values.toList(),
            alarmConfig = alarmConfigFlow.first(),
            perTrackEqGains = perTrackEqFlow.first(),
            genrePresetMap = genrePresetMapFlow.first(),
            outputVolumes = outputVolumeMapFlow.first(),
            bassEngine = bassEngineStateFlow.first(),
        )
        context.retumberoDataStore.edit { it[Keys.LAST_BACKUP_MS] = now }
        return json.encodeToString(bundle)
    }

    suspend fun restoreFromBackupJson(rawJson: String): Boolean {
        val bundle = runCatching { json.decodeFromString<RetumberoBackupBundle>(rawJson) }.getOrNull()
            ?: return false
        saveEqualizer(bundle.equalizer)
        saveBassEngine(bundle.bassEngine)
        saveSoundEffects(bundle.effects)
        saveSettings(bundle.settings)
        savePlaylists(bundle.playlists)
        saveAlarmConfig(bundle.alarmConfig)
        context.retumberoDataStore.edit { prefs ->
            prefs[Keys.FAVORITE_IDS] = bundle.favoriteIds.joinToString(",")
            prefs[Keys.HIDDEN_FOLDERS_JSON] = json.encodeToString(bundle.hiddenFolders)
            prefs[Keys.METADATA_OVERRIDES_JSON] = json.encodeToString(bundle.metadataOverrides)
            if (bundle.perTrackEqGains.isNotEmpty()) {
                prefs[Keys.PER_TRACK_EQ_JSON] = json.encodeToString(bundle.perTrackEqGains)
            }
            if (bundle.genrePresetMap.isNotEmpty()) {
                prefs[Keys.GENRE_PRESET_MAP_JSON] = json.encodeToString(bundle.genrePresetMap)
            }
            if (bundle.outputVolumes.isNotEmpty()) {
                prefs[Keys.OUTPUT_VOLUME_MAP_JSON] = json.encodeToString(bundle.outputVolumes)
            }
        }
        return true
    }

    suspend fun savePlaybackResumeSnapshot(snapshot: PlaybackResumeSnapshot) {
        context.retumberoDataStore.edit { prefs ->
            prefs[Keys.PLAYBACK_RESUME_SNAPSHOT_JSON] = json.encodeToString(snapshot)
        }
    }

    suspend fun createDspShareJson(profileName: String): String {
        val bundle = DspPresetShareBundle(
            version = 1,
            profileName = profileName.trim().ifBlank { "Perfil RETUMBÓN RD" },
            createdAtMs = System.currentTimeMillis(),
            bassEngine = bassEngineStateFlow.first(),
            equalizer = equalizerStateFlow.first(),
            effects = soundEffectsFlow.first(),
            liveProcessor = liveProcessorStateFlow.first(),
        )
        return json.encodeToString(bundle)
    }

    suspend fun importDspShareJson(rawJson: String): DspPresetShareBundle? {
        val bundle = runCatching { json.decodeFromString<DspPresetShareBundle>(rawJson) }.getOrNull()
            ?: return null
        saveBassEngine(bundle.bassEngine)
        saveEqualizer(bundle.equalizer)
        saveSoundEffects(bundle.effects)
        saveLiveProcessor(bundle.liveProcessor)
        return bundle
    }
}
