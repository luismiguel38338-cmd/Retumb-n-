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
        if (sessionId == currentSessionId && bassBoost != null) {
            applyStates(lastEqState, lastEffectsState, lastSettings, lastBassEngine)
            return
        }

        releaseEffects()
        currentSessionId = sessionId

        var bassOk = false
        var virtOk = false
        var loudOk = false

        runCatching {
            bassBoost = BassBoost(0, sessionId).also {
                bassOk = it.strengthSupported
            }
        }
        runCatching {
            virtualizer = Virtualizer(0, sessionId).also {
                virtOk = it.strengthSupported
            }
        }
        runCatching {
            presetReverb = PresetReverb(0, sessionId)
        }
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(sessionId).also {
                loudOk = true
            }
        }

        audioProcessor.setHardwareCapabilities(
            bassSupported = bassOk,
            virtualizerSupported = virtOk,
            loudnessSupported = loudOk,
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

        val masterActive = equalizer.enabled

        runCatching {
            bassBoost?.let { bb ->
                val enabled = masterActive && (effects.retumbeMode || effects.subwooferMode || effects.bassBoostEnabled)
                val pct = when {
                    !masterActive -> 0
                    effects.retumbeMode -> max(effects.bassBoostPercent, 95)
                    effects.subwooferMode -> max(effects.subwooferLevelPercent, effects.bassBoostPercent)
                    effects.bassBoostEnabled -> effects.bassBoostPercent
                    else -> equalizer.bassBoostPercent
                }
                bb.enabled = enabled && pct > 0
                if (bb.enabled && bb.strengthSupported) {
                    bb.setStrength(((pct.coerceIn(0, 100) / 100f) * 1000f).toInt().toShort())
                }
            }
        }

        runCatching {
            virtualizer?.let { virt ->
                val pct = when {
                    !masterActive -> 0
                    effects.surroundEnabled -> effects.surroundPercent
                    else -> equalizer.virtualizerPercent
                }
                virt.enabled = masterActive && pct > 0
                if (virt.enabled && virt.strengthSupported) {
                    virt.setStrength(((pct.coerceIn(0, 100) / 100f) * 1000f).toInt().toShort())
                }
            }
        }

        runCatching {
            presetReverb?.let { rev ->
                val active = masterActive && effects.reverbEnabled && effects.reverbPercent > 0
                rev.enabled = active
                if (active) {
                    rev.preset = effects.reverbType.androidPreset
                }
            }
        }

        runCatching {
            loudnessEnhancer?.let { le ->
                val active = masterActive && (effects.retumbeMode || (effects.volumeAmpEnabled && effects.volumeAmpPercent > 0))
                le.enabled = active
                if (active) {
                    val safeScale = (settings.safeVolumeLimitPercent.coerceIn(50, 100) / 100f)
                    val gainMb = if (effects.retumbeMode) {
                        (750 + (effects.volumeAmpPercent * 4)) * safeScale
                    } else {
                        (effects.volumeAmpPercent * 9) * safeScale
                    }
                    le.setTargetGain(gainMb.toInt().coerceIn(0, 1200))
                }
            }
        }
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
