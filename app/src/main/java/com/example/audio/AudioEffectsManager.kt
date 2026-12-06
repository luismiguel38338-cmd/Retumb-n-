package com.example.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import androidx.media3.common.C
import com.example.model.AppSettings
import com.example.model.BassEngineState
import com.example.model.EqualizerState
import com.example.model.SoundEffectsState
import kotlin.math.max

/**
 * Administra los efectos nativos de Android (BassBoost, Virtualizer, PresetReverb, LoudnessEnhancer)
 * enlazados al audioSessionId de ExoPlayer en coordinación con RetumberoAudioProcessor.
 */
class AudioEffectsManager(
    private val audioProcessor: RetumberoAudioProcessor,
) {
    private var currentSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var presetReverb: PresetReverb? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private var lastEqState = EqualizerState()
    private var lastEffectsState = SoundEffectsState()
    private var lastSettings = AppSettings()
    private var lastBassEngine = BassEngineState()

    fun attachToSession(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return
        if (sessionId == currentSessionId) {
            applyStates(lastEqState, lastEffectsState, lastSettings, lastBassEngine)
            return
        }

        releaseEffects()
        currentSessionId = sessionId

        // Desactivamos los efectos nativos que actúan DESPUÉS del AudioProcessor (como LoudnessEnhancer +12 dB
        // o BassBoost apilado) para eliminar por completo la doble amplificación y la saturación post-limitador.
        runCatching {
            bassBoost = BassBoost(0, sessionId).apply { enabled = false }
        }
        runCatching {
            virtualizer = Virtualizer(0, sessionId).apply { enabled = false }
        }
        runCatching {
            presetReverb = PresetReverb(0, sessionId).apply { enabled = false }
        }
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(sessionId).apply {
                enabled = false
                setTargetGain(0)
            }
        }

        audioProcessor.setHardwareCapabilities(
            bassSupported = false,
            virtualizerSupported = false,
            loudnessSupported = false,
        )
        applyStates(lastEqState, lastEffectsState, lastSettings, lastBassEngine)
    }

    fun applyStates(
        equalizer: EqualizerState,
        effects: SoundEffectsState,
        settings: AppSettings,
        bassEngine: BassEngineState = lastBassEngine,
    ) {
        lastEqState = equalizer
        lastEffectsState = effects
        lastSettings = settings
        lastBassEngine = bassEngine

        audioProcessor.updateSettings(
            equalizer = equalizer,
            effects = effects,
            settings = settings,
            bassEngine = bassEngine,
        )
    }

    fun releaseEffects() {
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { presetReverb?.release() }
        runCatching { loudnessEnhancer?.release() }
        bassBoost = null
        virtualizer = null
        presetReverb = null
        loudnessEnhancer = null
        currentSessionId = C.AUDIO_SESSION_ID_UNSET
    }
}
