package com.example.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.model.AppSettings
import com.example.model.BassEngineState
import com.example.model.EQ_FREQUENCIES_HZ
import com.example.model.EQ_PRO_FREQUENCIES_HZ
import com.example.model.EQ_PRO_FREQUENCIES_HZ_DOUBLE
import com.example.model.EqualizerState
import com.example.model.LiveProcessorState
import com.example.model.LiveProcessorTelemetry
import com.example.model.SoundEffectsState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Procesador de audio Media3 en tiempo real para RETUMBÓN RD:
 * - Motor de Reconstrucción de Bajo (octava inferior sub-armónica + filtro de corte 35–80 Hz + ancho)
 * - Ecualizador gráfico de 31 bandas ISO exactas (20 Hz – 20 kHz, ±8 dB) + modo 10 bandas
 * - Pre-amplificador anti-distorsión automático según la ganancia positiva de las bandas EQ
 * - Reverb de Bajos tipo Schroeder (14 ms pre-delay · 4 filtros comb + 2 all-pass de cola corta)
 * - Expansor Estéreo tipo Sala de Conciertos (35 ms pre-delay · RT60 1.5–2 s · amortiguación HF + limitador wet)
 * - Limitador brick-wall + Protección de bocinas + Límite de volumen seguro + Rampas suaves sin chasquidos
 * - Cero asignaciones de memoria (zero-alloc) dentro de queueInput().
 */
@UnstableApi
class RetumberoAudioProcessor : BaseAudioProcessor() {

    private val bandFilters = Array(EQ_FREQUENCIES_HZ.size) { BiquadFilter() }
    private val proBandFilters = Array(EQ_PRO_FREQUENCIES_HZ.size) { BiquadFilter() }
    private val bassShelfFilter = BiquadFilter()
    private val subShelfFilter = BiquadFilter()

    // Filtros del Motor de Reconstrucción de Bajo
    private val bassEngineExtractBandPass = BiquadFilter()
    private val bassEngineSubLowPass = BiquadFilter()
    private val bassEngineSweepShelf = BiquadFilter()

    // Filtros del Procesador en Vivo («Epic Bass»)
    private val warmthLowShelfFilter = BiquadFilter()
    private val warmthHighShelfFilter = BiquadFilter()
    private val restorerInBandPassFilter = BiquadFilter()
    private val restorerHarmonicBandPassFilter = BiquadFilter()

    // Líneas de retardo pre-asignadas (cero asignaciones en tiempo real hasta 192 kHz)
    private val schroederReverb = PreAllocatedSpatialProcessor(
        preDelayMs = 14.0,
        combDelaysMs = doubleArrayOf(29.7, 37.1, 41.1, 43.7),
        allPassDelaysMs = doubleArrayOf(5.0, 1.7),
        combFeedback = 0.62,
        hfDampCoeff = 0.58,
        stereoOffsetSamples = 19,
        softLimitWet = false,
    )
    private val stereoExpander = PreAllocatedSpatialProcessor(
        preDelayMs = 35.0,
        combDelaysMs = doubleArrayOf(45.3, 51.7, 58.9, 64.1),
        allPassDelaysMs = doubleArrayOf(7.1, 2.3),
        combFeedback = 0.81, // RT60 ≈ 1.75 s en 44.1/48 kHz con amortiguación HF
        hfDampCoeff = 0.42,
        stereoOffsetSamples = 37,
        softLimitWet = true,
    )

    @Volatile private var eqState = EqualizerState()
    @Volatile private var bassEngineState = BassEngineState()
    @Volatile private var effectsState = SoundEffectsState()
    @Volatile private var appSettings = AppSettings()
    @Volatile private var liveState = LiveProcessorState()
    @Volatile private var fadeGain = 1f
    @Volatile private var currentTrackGainLinear = 1.0

    @Volatile private var nativeBassAvailable = false
    @Volatile private var nativeVirtualizerAvailable = false
    @Volatile private var nativeLoudnessAvailable = false

    private var currentSampleRate = 44100
    private var currentChannelCount = 2

    private var compressorEnv = 0.0
    private var smoothedPreampLinear = 1.0
    private var smoothedBassEngineMix = 1.0
    private var smoothedBassReverbMix = 0.0
    private var smoothedStereoExpanderMix = 0.0
    private var smoothedLiveMasterMix = 1.0
    private var smoothedTubeStripMix = 1.0
    private var smoothedTubeDrive = 0.3
    private var smoothedRestorerMix = 0.45
    private var vocalLowPreserveState = 0.0
    private var peakDangerHoldCount = 0
    private var lastDangerEmitMs = 0L

    // Estado del divisor sub-armónico de octava por canal (L/R + extra)
    private val octaveLastSign = IntArray(8) { 1 }
    private val octaveFlipState = DoubleArray(8) { 1.0 }
    private val octaveEnv = DoubleArray(8) { 0.0 }

    private val _dangerousLevelFlow = MutableStateFlow(false)
    val dangerousLevelFlow: StateFlow<Boolean> = _dangerousLevelFlow.asStateFlow()

    private val spectrumSize = 36
    private val _spectrumFlow = MutableStateFlow(FloatArray(spectrumSize))
    val spectrumFlow: StateFlow<FloatArray> = _spectrumFlow.asStateFlow()

    // Pulso exclusivo de bajos (20–120 Hz) para mover bocinas animadas en vivo
    private val _bassPunchFlow = MutableStateFlow(0f)
    val bassPunchFlow: StateFlow<Float> = _bassPunchFlow.asStateFlow()

    // Medidor de nivel del bajo en vivo (24 barras rojas para pantalla DSP Motor de Bajo)
    private val bassMeterBarCount = 24
    private val _bassMeterBarsFlow = MutableStateFlow(List(bassMeterBarCount) { 0f })
    val bassMeterBarsFlow: StateFlow<List<Float>> = _bassMeterBarsFlow.asStateFlow()
    private val smoothedBassBars = FloatArray(bassMeterBarCount)

    // Telemetría en vivo 30–150 Hz + Grave + Pico + LIMITER GR dB real del motor DSP
    private val _liveTelemetryFlow = MutableStateFlow(LiveProcessorTelemetry())
    val liveTelemetryFlow: StateFlow<LiveProcessorTelemetry> = _liveTelemetryFlow.asStateFlow()

    private val fftWindowSize = 128
    private val pcmWindow = DoubleArray(fftWindowSize)
    private var pcmWindowIndex = 0
    private var lastSpectrumEmitTimeMs = 0L
    private val smoothedSpectrum = FloatArray(spectrumSize)

    private val cosTable = Array(spectrumSize) { DoubleArray(fftWindowSize) }
    private val sinTable = Array(spectrumSize) { DoubleArray(fftWindowSize) }
    private var tablesSampleRate = 0

    // Analizador de alta resolución 30–150 Hz por decimación 4:1 sobre señal YA procesada
    private val liveBinCount = 32
    private val liveWindowSize = 512
    private val liveDecimWindow = DoubleArray(liveWindowSize)
    private var liveDecimWriteIdx = 0
    private var liveDecimFactor = 4
    private var liveDecimAccum = 0.0
    private var liveDecimStep = 0
    private var liveHopCounter = 0
    private val smoothedLiveFft = FloatArray(liveBinCount)
    private var smoothedPeakLinear = 0.0
    private var smoothedLimiterGrDb = 0.0
    private val liveCosTable = Array(liveBinCount) { DoubleArray(liveWindowSize) }
    private val liveSinTable = Array(liveBinCount) { DoubleArray(liveWindowSize) }
    private var liveTablesSampleRate = 0

    // Pools rotativos pre-asignados para cero asignaciones al emitir telemetría en vivo
    private val spectrumOutPool = Array(3) { FloatArray(spectrumSize) }
    private var spectrumPoolIdx = 0
    private val bassMeterOutPool = Array(3) { MutableList(bassMeterBarCount) { 0f } }
    private var bassMeterPoolIdx = 0
    private val liveFftOutPool = Array(3) { MutableList(liveBinCount) { 0f } }
    private var liveFftPoolIdx = 0

    fun setHardwareCapabilities(
        bassSupported: Boolean,
        virtualizerSupported: Boolean,
        loudnessSupported: Boolean,
    ) {
        nativeBassAvailable = bassSupported
        nativeVirtualizerAvailable = virtualizerSupported
        nativeLoudnessAvailable = loudnessSupported
        recomputeFilters()
    }

    fun updateSettings(
        equalizer: EqualizerState,
        effects: SoundEffectsState,
        settings: AppSettings,
        liveProcessor: LiveProcessorState = liveState,
        bassEngine: BassEngineState = bassEngineState,
    ) {
        eqState = equalizer
        effectsState = effects
        appSettings = settings
        liveState = liveProcessor
        bassEngineState = bassEngine
        val smooth = settings.smoothEqTransitions
        bandFilters.forEach { it.setSmoothTransitions(smooth) }
        proBandFilters.forEach { it.setSmoothTransitions(smooth) }
        bassShelfFilter.setSmoothTransitions(smooth)
        subShelfFilter.setSmoothTransitions(smooth)
        bassEngineExtractBandPass.setSmoothTransitions(smooth)
        bassEngineSubLowPass.setSmoothTransitions(smooth)
        bassEngineSweepShelf.setSmoothTransitions(smooth)
        warmthLowShelfFilter.setSmoothTransitions(smooth)
        warmthHighShelfFilter.setSmoothTransitions(smooth)
        restorerInBandPassFilter.setSmoothTransitions(smooth)
        restorerHarmonicBandPassFilter.setSmoothTransitions(smooth)
        recomputeFilters()
    }

    fun updateBassEngine(bassEngine: BassEngineState) {
        bassEngineState = bassEngine
        recomputeFilters()
    }

    fun updateLiveProcessor(liveProcessor: LiveProcessorState) {
        liveState = liveProcessor
        recomputeFilters()
    }

    fun setTrackReplayGainLinear(linear: Float) {
        currentTrackGainLinear = linear.toDouble().coerceIn(0.4, 2.2)
    }

    fun setFadeGain(gain: Float) {
        fadeGain = gain.coerceIn(0f, 1f)
    }

    fun clearSpectrum() {
        smoothedSpectrum.fill(0f)
        smoothedBassBars.fill(0f)
        smoothedLiveFft.fill(0f)
        smoothedPeakLinear = 0.0
        smoothedLimiterGrDb = 0.0
        _spectrumFlow.value = FloatArray(spectrumSize)
        _bassPunchFlow.value = 0f
        _bassMeterBarsFlow.value = List(bassMeterBarCount) { 0f }
        _dangerousLevelFlow.value = false
        _liveTelemetryFlow.value = LiveProcessorTelemetry()
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        currentSampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        currentChannelCount = inputAudioFormat.channelCount.coerceIn(1, 8)
        liveDecimFactor = if (currentSampleRate >= 32000) 4 else 2
        schroederReverb.configure(currentSampleRate)
        stereoExpander.configure(currentSampleRate)
        recomputeFilters()
        buildAnalyzerTables(currentSampleRate)
        return inputAudioFormat
    }

    override fun onFlush() {
        bandFilters.forEach { it.reset() }
        proBandFilters.forEach { it.reset() }
        bassShelfFilter.reset()
        subShelfFilter.reset()
        bassEngineExtractBandPass.reset()
        bassEngineSubLowPass.reset()
        bassEngineSweepShelf.reset()
        warmthLowShelfFilter.reset()
        warmthHighShelfFilter.reset()
        restorerInBandPassFilter.reset()
        restorerHarmonicBandPassFilter.reset()
        schroederReverb.reset()
        stereoExpander.reset()
        octaveLastSign.fill(1)
        octaveFlipState.fill(1.0)
        octaveEnv.fill(0.0)
        compressorEnv = 0.0
        vocalLowPreserveState = 0.0
        pcmWindowIndex = 0
        liveDecimWriteIdx = 0
        liveDecimAccum = 0.0
        liveDecimStep = 0
        liveHopCounter = 0
        liveDecimWindow.fill(0.0)
        peakDangerHoldCount = 0
    }

    override fun onReset() {
        onFlush()
        clearSpectrum()
    }

    private fun recomputeFilters() {
        val eq = eqState
        val fx = effectsState
        val live = liveState
        val bass = bassEngineState
        val masterActive = eq.enabled
        val q10 = if (appSettings.highAudioQuality) 1.414 else 1.25
        val q31 = 4.3

        for (i in EQ_FREQUENCIES_HZ.indices) {
            var gainDb = if (masterActive) eq.bandGainsDb.getOrElse(i) { 0f }.toDouble() else 0.0
            if (masterActive && fx.retumbeMode) {
                gainDb += when (i) {
                    0 -> 4.0
                    1 -> 3.5
                    2 -> 2.0
                    7 -> 1.5
                    8 -> 1.5
                    else -> 0.0
                }
            }
            bandFilters[i].configurePeaking(
                sampleRate = currentSampleRate,
                centerFreqHz = EQ_FREQUENCIES_HZ[i].toDouble(),
                q = q10,
                gainDb = gainDb.coerceIn(-12.0, 12.0),
            )
        }

        for (i in EQ_PRO_FREQUENCIES_HZ_DOUBLE.indices) {
            var gainDb = if (masterActive && eq.isProMode) eq.proBandGainsDb.getOrElse(i) { 0f }.toDouble() else 0.0
            if (masterActive && eq.isProMode && fx.retumbeMode) {
                gainDb += when {
                    i <= 6 -> 3.5
                    i in 7..10 -> 1.8
                    i in 22..27 -> 1.2
                    else -> 0.0
                }
            }
            proBandFilters[i].configurePeaking(
                sampleRate = currentSampleRate,
                centerFreqHz = EQ_PRO_FREQUENCIES_HZ_DOUBLE[i],
                q = q31,
                gainDb = gainDb.coerceIn(-12.0, 12.0),
            )
        }

        // Motor de Bajo (Corte 35–80 Hz, Ancho 0–100%)
        val sweepHz = bass.sweepHz.toDouble().coerceIn(35.0, 80.0)
        val widthNorm = bass.widthPercent.coerceIn(0, 100) / 100.0
        val bassQ = 3.2 - widthNorm * 2.35 // Ancho 0% -> Q=3.2 (foco estrecho), 100% -> Q=0.85 (ancho amplio)
        val extractFreq = (sweepHz * 1.85).coerceIn(65.0, 145.0)
        bassEngineExtractBandPass.configureBandPass(
            sampleRate = currentSampleRate,
            centerFreqHz = extractFreq,
            q = bassQ,
        )
        bassEngineSubLowPass.configureLowPass(
            sampleRate = currentSampleRate,
            cutoffFreqHz = (sweepHz * 2.15).coerceIn(75.0, 130.0),
            q = 0.707,
        )
        val sweepShelfGainDb = if (masterActive && bass.enabled) {
            (bass.intensityPercent.coerceIn(0, 100) / 100.0) * 6.5
        } else {
            0.0
        }
        bassEngineSweepShelf.configureLowShelf(
            sampleRate = currentSampleRate,
            shelfFreqHz = sweepHz + 15.0,
            slope = 0.75,
            gainDb = sweepShelfGainDb,
        )

        val effectiveBassPct = if (!masterActive) {
            0
        } else {
            when {
                fx.retumbeMode -> max(fx.bassBoostPercent, 90)
                fx.bassBoostEnabled -> fx.bassBoostPercent
                else -> eq.bassBoostPercent
            }
        }
        val bassScale = if (nativeBassAvailable) 0.25 else 0.75
        val bassDb = (effectiveBassPct / 100.0) * 7.5 * bassScale
        bassShelfFilter.configureLowShelf(
            sampleRate = currentSampleRate,
            shelfFreqHz = 85.0,
            slope = 0.75,
            gainDb = bassDb,
        )

        val subDb = if (masterActive && fx.subwooferMode) {
            (fx.subwooferLevelPercent.coerceIn(0, 100) / 100.0) * 9.0
        } else {
            0.0
        }
        subShelfFilter.configureLowShelf(
            sampleRate = currentSampleRate,
            shelfFreqHz = 48.0,
            slope = 0.85,
            gainDb = subDb,
        )

        // Calidez («RETUMBE · TUBE-58»)
        val warmthNorm = if (masterActive && live.active && live.tubeStripEnabled) {
            (live.warmthPercent.coerceIn(0, 100) / 100.0)
        } else {
            0.0
        }
        warmthLowShelfFilter.configureLowShelf(
            sampleRate = currentSampleRate,
            shelfFreqHz = 185.0,
            slope = 0.70,
            gainDb = warmthNorm * 4.0,
        )
        warmthHighShelfFilter.configureHighShelf(
            sampleRate = currentSampleRate,
            shelfFreqHz = 6200.0,
            slope = 0.70,
            gainDb = -warmthNorm * 2.8,
        )

        // Restaurador secundario en Vivo
        val liveSweepHz = live.sweepHz.toDouble().coerceIn(40.0, 110.0)
        val liveWideNorm = live.widePercent.coerceIn(0, 100) / 100.0
        val qRestorer = 3.4 - liveWideNorm * 2.5
        restorerInBandPassFilter.configureBandPass(
            sampleRate = currentSampleRate,
            centerFreqHz = liveSweepHz,
            q = qRestorer,
        )
        restorerHarmonicBandPassFilter.configureBandPass(
            sampleRate = currentSampleRate,
            centerFreqHz = (liveSweepHz * 1.28).coerceAtMost(155.0),
            q = (qRestorer * 0.72).coerceIn(0.65, 2.5),
        )
    }

    private fun buildAnalyzerTables(sampleRate: Int) {
        if (tablesSampleRate != sampleRate) {
            tablesSampleRate = sampleRate
            val minFreq = 35.0
            val maxFreq = min(14000.0, sampleRate * 0.45)
            for (bin in 0 until spectrumSize) {
                val frac = bin.toDouble() / (spectrumSize - 1)
                val freq = minFreq * (maxFreq / minFreq).pow(frac)
                val omega = 2.0 * PI * freq / sampleRate
                for (n in 0 until fftWindowSize) {
                    val hann = 0.5 * (1.0 - cos(2.0 * PI * n / (fftWindowSize - 1)))
                    cosTable[bin][n] = cos(omega * n) * hann
                    sinTable[bin][n] = sin(omega * n) * hann
                }
            }
        }

        if (liveTablesSampleRate != sampleRate) {
            liveTablesSampleRate = sampleRate
            val effRate = sampleRate.toDouble() / liveDecimFactor.coerceAtLeast(1)
            val minLive = 30.0
            val maxLive = 150.0
            for (bin in 0 until liveBinCount) {
                val frac = bin.toDouble() / (liveBinCount - 1)
                val freq = minLive * (maxLive / minLive).pow(frac)
                val omega = 2.0 * PI * freq / effRate
                for (n in 0 until liveWindowSize) {
                    val hann = 0.5 * (1.0 - cos(2.0 * PI * n / (liveWindowSize - 1)))
                    liveCosTable[bin][n] = cos(omega * n) * hann
                    liveSinTable[bin][n] = sin(omega * n) * hann
                }
            }
        }
    }

    /**
     * Calcula automáticamente la compensación de pre-amplificación anti-distorsión (dB negativos)
     * cuando las bandas del ecualizador superan 0 dB para evitar saturación digital antes del limitador.
     */
    private fun computeAntiDistortionPreampLinear(eq: EqualizerState, masterActive: Boolean): Double {
        if (!masterActive) return 1.0
        val activeGains = if (eq.isProMode) eq.proBandGainsDb else eq.bandGainsDb
        var maxPos = 0.0
        var sumPos = 0.0
        for (i in activeGains.indices) {
            val g = activeGains[i].toDouble()
            if (g > 0.0) {
                if (g > maxPos) maxPos = g
                sumPos += g
            }
        }
        val avgAllPos = if (activeGains.isNotEmpty()) sumPos / activeGains.size else 0.0
        val eqCompensationDb = -(maxPos * 0.22 + avgAllPos * 0.68).coerceIn(0.0, 9.0)
        return 10.0.pow(eqCompensationDb / 20.0)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val fx = effectsState
        val eq = eqState
        val bass = bassEngineState
        val s = appSettings
        val live = liveState
        val channels = currentChannelCount
        val masterActive = eq.enabled
        val useProFilters = masterActive && eq.isProMode

        val balance = if (masterActive) fx.balance.coerceIn(-1f, 1f) else 0f
        val leftGain = if (balance > 0f) (1f - balance).toDouble() else 1.0
        val rightGain = if (balance < 0f) (1f + balance).toDouble() else 1.0

        val surroundPct = if (!masterActive) {
            0
        } else if (fx.surroundEnabled) {
            fx.surroundPercent
        } else {
            eq.virtualizerPercent
        }
        val expanderStereoBoost = if (masterActive && fx.stereoExpanderEnabled) {
            (fx.stereoExpanderAmountPercent.coerceIn(0, 100) / 100.0) * 0.72
        } else {
            0.0
        }
        val stereoWidth = if (nativeVirtualizerAvailable) {
            1.0 + (surroundPct / 100.0) * 0.25 + expanderStereoBoost
        } else {
            1.0 + (surroundPct / 100.0) * 0.65 + expanderStereoBoost
        }

        val ampDb = if (!masterActive) {
            0.0
        } else {
            when {
                fx.retumbeMode -> 3.5 + (fx.volumeAmpPercent / 100.0) * 2.5
                fx.volumeAmpEnabled -> (fx.volumeAmpPercent / 100.0) * (if (nativeLoudnessAvailable) 1.5 else 3.8)
                else -> 0.0
            }
        }
        val autoPreampLinear = computeAntiDistortionPreampLinear(eq, masterActive)
        val evenGain = if (s.evenVolumeEnabled) currentTrackGainLinear else 1.0
        val safeCap = (s.safeVolumeLimitPercent.coerceIn(50, 100) / 100.0)
        val targetPreamp = 10.0.pow(ampDb / 20.0) * autoPreampLinear * fadeGain.toDouble() * evenGain * safeCap

        val targetBassEngineMix = if (masterActive && bass.enabled) {
            (bass.intensityPercent.coerceIn(0, 100) / 100.0)
        } else {
            0.0
        }
        val targetBassReverbMix = if (masterActive && fx.bassReverbEnabled) {
            (fx.bassReverbAmountPercent.coerceIn(0, 100) / 100.0) * 0.42
        } else {
            0.0
        }
        val targetStereoExpanderMix = if (masterActive && fx.stereoExpanderEnabled) {
            (fx.stereoExpanderAmountPercent.coerceIn(0, 100) / 100.0) * 0.46
        } else {
            0.0
        }

        val targetLiveMaster = if (masterActive && live.active) 1.0 else 0.0
        val targetTubeStrip = if (masterActive && live.active && live.tubeStripEnabled) 1.0 else 0.0
        val targetTubeDrive = if (masterActive && live.active && live.tubeStripEnabled) {
            live.tubeDrivePercent.coerceIn(0, 100) / 100.0
        } else {
            0.0
        }
        val targetRestorerMix = if (masterActive && live.active) {
            (live.restorerLevelPercent.coerceIn(0, 100) / 100.0) * 0.35
        } else {
            0.0
        }

        val vocalMix = if (masterActive && fx.vocalRemoverEnabled && channels == 2) {
            (fx.vocalRemoverPercent.coerceIn(0, 100) / 100.0)
        } else {
            0.0
        }
        val lowPassAlpha = (2.0 * PI * 135.0 / currentSampleRate).coerceIn(0.005, 0.25)

        val nightComp = masterActive && fx.nightCompressorEnabled
        val attackCoeff = exp(-1.0 / (0.005 * currentSampleRate))
        val releaseCoeff = exp(-1.0 / (0.120 * currentSampleRate))
        val protectSpeakers = s.speakerProtection
        val warnEnabled = s.dangerousLevelWarning
        val smoothGainSlew = if (s.smoothEqTransitions) 0.004 else 1.0

        val frameBytes = channels * 2
        val frameCount = remaining / frameBytes
        var blockDangerHits = 0
        var blockMinLimiterRatio = 1.0
        var blockPeakLinear = 0.0

        for (frame in 0 until frameCount) {
            smoothedPreampLinear += (targetPreamp - smoothedPreampLinear) * smoothGainSlew
            smoothedBassEngineMix += (targetBassEngineMix - smoothedBassEngineMix) * smoothGainSlew
            smoothedBassReverbMix += (targetBassReverbMix - smoothedBassReverbMix) * smoothGainSlew
            smoothedStereoExpanderMix += (targetStereoExpanderMix - smoothedStereoExpanderMix) * smoothGainSlew
            smoothedLiveMasterMix += (targetLiveMaster - smoothedLiveMasterMix) * smoothGainSlew
            smoothedTubeStripMix += (targetTubeStrip - smoothedTubeStripMix) * smoothGainSlew
            smoothedTubeDrive += (targetTubeDrive - smoothedTubeDrive) * smoothGainSlew
            smoothedRestorerMix += (targetRestorerMix - smoothedRestorerMix) * smoothGainSlew

            if (masterActive) {
                if (useProFilters) {
                    for (b in proBandFilters.indices) proBandFilters[b].stepRamp(true)
                } else {
                    for (b in bandFilters.indices) bandFilters[b].stepRamp(true)
                }
                bassShelfFilter.stepRamp(true)
                subShelfFilter.stepRamp(true)
                bassEngineExtractBandPass.stepRamp(true)
                bassEngineSubLowPass.stepRamp(true)
                bassEngineSweepShelf.stepRamp(true)
                warmthLowShelfFilter.stepRamp(true)
                warmthHighShelfFilter.stepRamp(true)
                restorerInBandPassFilter.stepRamp(true)
                restorerHarmonicBandPassFilter.stepRamp(true)
            }

            if (channels == 2) {
                var l = inputBuffer.getShort().toDouble() / 32768.0
                var r = inputBuffer.getShort().toDouble() / 32768.0

                if (masterActive) {
                    if (vocalMix > 0.01) {
                        val monoMid = 0.5 * (l + r)
                        vocalLowPreserveState += lowPassAlpha * (monoMid - vocalLowPreserveState)
                        val sideDiff = (l - r) * 0.85
                        val pistaSample = sideDiff + vocalLowPreserveState * 0.55
                        l = l * (1.0 - vocalMix) + pistaSample * vocalMix
                        r = r * (1.0 - vocalMix) + pistaSample * vocalMix
                    }

                    // 1) Motor de Reconstrucción de Bajo (octava sub-armónica real)
                    if (smoothedBassEngineMix > 0.002) {
                        val subL = synthesizeSubHarmonicBass(0, l, smoothedBassEngineMix)
                        val subR = synthesizeSubHarmonicBass(1, r, smoothedBassEngineMix)
                        l = bassEngineSweepShelf.processSample(0, l + subL)
                        r = bassEngineSweepShelf.processSample(1, r + subR)
                    }

                    // 2) Ecualizador de 31 bandas ISO (20 Hz – 20 kHz, ±8 dB) o 10 bandas
                    if (useProFilters) {
                        for (b in proBandFilters.indices) {
                            l = proBandFilters[b].processSample(0, l)
                            r = proBandFilters[b].processSample(1, r)
                        }
                    } else {
                        for (b in bandFilters.indices) {
                            l = bandFilters[b].processSample(0, l)
                            r = bandFilters[b].processSample(1, r)
                        }
                    }
                    l = bassShelfFilter.processSample(0, l)
                    r = bassShelfFilter.processSample(1, r)
                    l = subShelfFilter.processSample(0, l)
                    r = subShelfFilter.processSample(1, r)

                    // 3) Procesador cálido opcional (Tube + Calidez + Restaurador secundario)
                    if (smoothedTubeStripMix > 0.002) {
                        if (smoothedTubeDrive > 0.005) {
                            l = applyTubeWarmthWaveshaper(l, smoothedTubeDrive * smoothedTubeStripMix * 0.45)
                            r = applyTubeWarmthWaveshaper(r, smoothedTubeDrive * smoothedTubeStripMix * 0.45)
                        }
                        l = warmthLowShelfFilter.processSample(0, l)
                        r = warmthLowShelfFilter.processSample(1, r)
                        l = warmthHighShelfFilter.processSample(0, l)
                        r = warmthHighShelfFilter.processSample(1, r)
                    }
                    if (smoothedRestorerMix > 0.005) {
                        l += processBassRestorerChannel(0, l, smoothedRestorerMix)
                        r += processBassRestorerChannel(1, r, smoothedRestorerMix)
                    }

                    // 4) Efectos Espaciales pre-asignados (Schroeder 14ms + Expansor 35ms RT60 ~1.75s)
                    if (smoothedBassReverbMix > 0.001) {
                        val revL = schroederReverb.processSample(0, l)
                        val revR = schroederReverb.processSample(1, r)
                        l += revL * smoothedBassReverbMix
                        r += revR * smoothedBassReverbMix
                    }
                    if (smoothedStereoExpanderMix > 0.001) {
                        val expL = stereoExpander.processSample(0, l)
                        val expR = stereoExpander.processSample(1, r)
                        l += expL * smoothedStereoExpanderMix
                        r += expR * smoothedStereoExpanderMix
                    }

                    if (stereoWidth > 1.01 && vocalMix < 0.5) {
                        val mid = 0.5 * (l + r)
                        val side = 0.5 * (l - r) * stereoWidth
                        l = mid + side
                        r = mid - side
                    }

                    if (nightComp) {
                        val peak = max(abs(l), abs(r))
                        compressorEnv = if (peak > compressorEnv) {
                            attackCoeff * compressorEnv + (1.0 - attackCoeff) * peak
                        } else {
                            releaseCoeff * compressorEnv + (1.0 - releaseCoeff) * peak
                        }
                        val threshold = 0.14
                        val compGain = if (compressorEnv > threshold) {
                            val over = compressorEnv / threshold
                            (1.0 / over.pow(0.72)) * 1.45
                        } else {
                            1.45
                        }
                        l *= compGain
                        r *= compGain
                    }
                }

                val preLimitL = l * leftGain * smoothedPreampLinear
                val preLimitR = r * rightGain * smoothedPreampLinear
                if (max(abs(preLimitL), abs(preLimitR)) > 0.96) {
                    blockDangerHits++
                }

                // 5) Limitador brick-wall final + Protección de bocinas + Volumen seguro
                l = applyProtectionLimiter(preLimitL, protectSpeakers, safeCap)
                r = applyProtectionLimiter(preLimitR, protectSpeakers, safeCap)

                if (abs(preLimitL) > 1e-4 && abs(l) < abs(preLimitL)) {
                    blockMinLimiterRatio = min(blockMinLimiterRatio, abs(l) / abs(preLimitL))
                }
                if (abs(preLimitR) > 1e-4 && abs(r) < abs(preLimitR)) {
                    blockMinLimiterRatio = min(blockMinLimiterRatio, abs(r) / abs(preLimitR))
                }
                val postMono = (l + r) * 0.5
                blockPeakLinear = max(blockPeakLinear, max(abs(l), abs(r)))
                feedAnalyzer(postMono)

                outputBuffer.putShort((l * 32767.0).toInt().coerceIn(-32768, 32767).toShort())
                outputBuffer.putShort((r * 32767.0).toInt().coerceIn(-32768, 32767).toShort())
            } else {
                var monoAccum = 0.0
                for (ch in 0 until channels) {
                    var sIn = inputBuffer.getShort().toDouble() / 32768.0
                    if (masterActive) {
                        if (smoothedBassEngineMix > 0.002) {
                            val sub = synthesizeSubHarmonicBass(ch, sIn, smoothedBassEngineMix)
                            sIn = bassEngineSweepShelf.processSample(ch, sIn + sub)
                        }
                        if (useProFilters) {
                            for (b in proBandFilters.indices) {
                                sIn = proBandFilters[b].processSample(ch, sIn)
                            }
                        } else {
                            for (b in bandFilters.indices) {
                                sIn = bandFilters[b].processSample(ch, sIn)
                            }
                        }
                        sIn = bassShelfFilter.processSample(ch, sIn)
                        sIn = subShelfFilter.processSample(ch, sIn)
                        if (smoothedTubeStripMix > 0.002) {
                            if (smoothedTubeDrive > 0.005) {
                                sIn = applyTubeWarmthWaveshaper(sIn, smoothedTubeDrive * smoothedTubeStripMix * 0.45)
                            }
                            sIn = warmthLowShelfFilter.processSample(ch, sIn)
                            sIn = warmthHighShelfFilter.processSample(ch, sIn)
                        }
                        if (smoothedRestorerMix > 0.005) {
                            sIn += processBassRestorerChannel(ch, sIn, smoothedRestorerMix)
                        }
                        if (smoothedBassReverbMix > 0.001 && ch < 2) {
                            sIn += schroederReverb.processSample(ch, sIn) * smoothedBassReverbMix
                        }
                        if (smoothedStereoExpanderMix > 0.001 && ch < 2) {
                            sIn += stereoExpander.processSample(ch, sIn) * smoothedStereoExpanderMix
                        }
                    }
                    val chGain = when (ch) {
                        0 -> leftGain
                        1 -> rightGain
                        else -> 1.0
                    }
                    val preLimit = sIn * chGain * smoothedPreampLinear
                    if (abs(preLimit) > 0.96) blockDangerHits++
                    val sOut = applyProtectionLimiter(preLimit, protectSpeakers, safeCap)
                    if (abs(preLimit) > 1e-4 && abs(sOut) < abs(preLimit)) {
                        blockMinLimiterRatio = min(blockMinLimiterRatio, abs(sOut) / abs(preLimit))
                    }
                    blockPeakLinear = max(blockPeakLinear, abs(sOut))
                    monoAccum += sOut
                    outputBuffer.putShort((sOut * 32767.0).toInt().coerceIn(-32768, 32767).toShort())
                }
                feedAnalyzer(monoAccum / channels)
            }
        }

        val rawGrDb = if (blockMinLimiterRatio < 0.999) {
            (-20.0 * log10(blockMinLimiterRatio.coerceIn(0.05, 1.0))).coerceIn(0.0, 24.0)
        } else {
            0.0
        }
        smoothedLimiterGrDb = if (rawGrDb > smoothedLimiterGrDb) {
            rawGrDb * 0.75 + smoothedLimiterGrDb * 0.25
        } else {
            smoothedLimiterGrDb * 0.65 + rawGrDb * 0.35
        }
        if (smoothedLimiterGrDb < 0.04) smoothedLimiterGrDb = 0.0

        smoothedPeakLinear = max(blockPeakLinear, smoothedPeakLinear * 0.90)

        val now = System.currentTimeMillis()
        if (!warnEnabled) {
            _dangerousLevelFlow.value = false
            peakDangerHoldCount = 0
        } else if (blockDangerHits > (frameCount / 16).coerceAtLeast(4)) {
            peakDangerHoldCount = (peakDangerHoldCount + 1).coerceAtMost(20)
            if (peakDangerHoldCount >= 3) {
                lastDangerEmitMs = now
                _dangerousLevelFlow.value = true
            }
        } else {
            peakDangerHoldCount = (peakDangerHoldCount - 1).coerceAtLeast(0)
            if (now - lastDangerEmitMs > 1800L && _dangerousLevelFlow.value) {
                _dangerousLevelFlow.value = false
            }
        }

        while (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer.get())
        }
        outputBuffer.flip()
    }

    /**
     * Sintetizador sub-armónico de octava inferior para el Motor de Reconstrucción de Bajo:
     * extrae la banda de transición sobre el corte (35–80 Hz), detecta cruces por cero para dividir
     * la frecuencia a la mitad (1 octava abajo), sigue la envolvente dinámica y limpia armónicos altos.
     */
    private fun synthesizeSubHarmonicBass(channel: Int, sample: Double, intensityMix: Double): Double {
        val band = bassEngineExtractBandPass.processSample(channel, sample)
        val envTrack = octaveEnv[channel]
        val env = envTrack * 0.992 + abs(band) * 0.008
        octaveEnv[channel] = env

        val sign = if (band >= 0.0) 1 else -1
        if (sign != octaveLastSign[channel] && sign > 0) {
            octaveFlipState[channel] = -octaveFlipState[channel]
        }
        octaveLastSign[channel] = sign

        val subRaw = octaveFlipState[channel] * env * 1.85 + tanh(band * 1.4) * 0.35
        val cleanSub = bassEngineSubLowPass.processSample(channel, subRaw)
        return cleanSub * (intensityMix * 0.72)
    }

    /** Saturador armónico cálido tipo válvula con sesgo asimétrico suave (0 = sin efecto). */
    private fun applyTubeWarmthWaveshaper(sample: Double, driveMix: Double): Double {
        val drive = 1.0 + driveMix * 2.6
        val bias = 0.09 * driveMix
        val norm = 1.0 / max(1.0, tanh(drive) * 1.08)
        val shaped = (tanh(sample * drive + bias) - tanh(bias)) * norm
        return sample * (1.0 - driveMix * 0.75) + shaped * (driveMix * 0.75)
    }

    /** Restaurador armónico secundario de bajos. */
    private fun processBassRestorerChannel(channel: Int, sample: Double, levelMix: Double): Double {
        val fundamental = restorerInBandPassFilter.processSample(channel, sample) * 1.8
        val harmonicRaw = tanh(fundamental * 2.1) * 0.5 + (fundamental * abs(fundamental)) * 0.22
        val harmonicClean = restorerHarmonicBandPassFilter.processSample(channel, harmonicRaw) * 1.25
        return (fundamental * 0.65 + harmonicClean * 0.42) * levelMix
    }

    private fun applyProtectionLimiter(sample: Double, protect: Boolean, safeCap: Double): Double {
        val ceiling = if (protect) min(0.94, safeCap) else safeCap
        val knee = ceiling * 0.80
        val mag = abs(sample)
        if (mag <= knee) return sample
        if (!protect) return sample.coerceIn(-ceiling, ceiling)
        val sign = if (sample >= 0.0) 1.0 else -1.0
        val excess = (mag - knee) / (ceiling - knee).coerceAtLeast(0.05)
        val compressed = knee + (ceiling - knee) * tanh(excess)
        return (sign * compressed).coerceIn(-ceiling, ceiling)
    }

    private fun feedAnalyzer(sample: Double) {
        pcmWindow[pcmWindowIndex++] = sample
        if (pcmWindowIndex >= fftWindowSize) {
            pcmWindowIndex = 0
            val now = System.currentTimeMillis()
            if (now - lastSpectrumEmitTimeMs >= 32L) {
                lastSpectrumEmitTimeMs = now
                computeAndEmitSpectrum()
            }
        }

        liveDecimAccum += sample
        liveDecimStep++
        if (liveDecimStep >= liveDecimFactor) {
            liveDecimWindow[liveDecimWriteIdx] = liveDecimAccum / liveDecimFactor
            liveDecimWriteIdx = (liveDecimWriteIdx + 1) % liveWindowSize
            liveDecimAccum = 0.0
            liveDecimStep = 0
            liveHopCounter++
            if (liveHopCounter >= 256) {
                liveHopCounter = 0
                computeAndEmitLiveTelemetry()
            }
        }
    }

    private fun computeAndEmitSpectrum() {
        val spIdx = spectrumPoolIdx
        spectrumPoolIdx = (spIdx + 1) % spectrumOutPool.size
        val next = spectrumOutPool[spIdx]

        val norm = 2.0 / fftWindowSize
        var bassAccum = 0f
        val bassBins = 6
        for (bin in 0 until spectrumSize) {
            var re = 0.0
            var im = 0.0
            val cRow = cosTable[bin]
            val sRow = sinTable[bin]
            for (n in 0 until fftWindowSize) {
                val x = pcmWindow[n]
                re += x * cRow[n]
                im -= x * sRow[n]
            }
            val mag = sqrt(re * re + im * im) * norm
            val scaled = (ln(1.0 + mag * 18.0) / 2.2).toFloat().coerceIn(0.04f, 1.0f)
            val prev = smoothedSpectrum[bin]
            val smooth = if (scaled > prev) prev * 0.35f + scaled * 0.65f else prev * 0.72f + scaled * 0.28f
            smoothedSpectrum[bin] = smooth
            next[bin] = smooth
            if (bin < bassBins) {
                bassAccum += smooth
            }
        }
        _spectrumFlow.value = next
        val punch = ((bassAccum / bassBins) * 1.15f).coerceIn(0f, 1f)
        _bassPunchFlow.value = punch

        // Actualiza las 24 barras rojas del medidor de bajo en vivo (20..120 Hz + pulso del motor)
        val bmIdx = bassMeterPoolIdx
        bassMeterPoolIdx = (bmIdx + 1) % bassMeterOutPool.size
        val updatedBars = bassMeterOutPool[bmIdx]
        val bassWeightBoost = if (bassEngineState.enabled) {
            0.75f + (bassEngineState.intensityPercent / 100f) * 0.5f
        } else {
            0.65f
        }
        for (i in 0 until bassMeterBarCount) {
            val srcIdx = ((i.toFloat() / (bassMeterBarCount - 1)) * 10f).roundToInt().coerceIn(0, spectrumSize - 1)
            val raw = (next[srcIdx] * bassWeightBoost * (0.92f + 0.16f * sin(i * 0.45).toFloat()))
                .coerceIn(0.06f, 1f)
            val prevBar = smoothedBassBars[i]
            val sBar = if (raw > prevBar) prevBar * 0.25f + raw * 0.75f else prevBar * 0.65f + raw * 0.35f
            smoothedBassBars[i] = sBar
            updatedBars[i] = sBar
        }
        _bassMeterBarsFlow.value = updatedBars
    }

    private fun computeAndEmitLiveTelemetry() {
        val lfIdx = liveFftPoolIdx
        liveFftPoolIdx = (lfIdx + 1) % liveFftOutPool.size
        val nextBins = liveFftOutPool[lfIdx]

        val norm = 2.0 / liveWindowSize
        var bassSum = 0.0
        var bassMagAccum = 0.0
        val bassEndBin = 27
        for (bin in 0 until liveBinCount) {
            var re = 0.0
            var im = 0.0
            val cRow = liveCosTable[bin]
            val sRow = liveSinTable[bin]
            for (n in 0 until liveWindowSize) {
                val sampleIdx = (liveDecimWriteIdx + n) % liveWindowSize
                val x = liveDecimWindow[sampleIdx]
                re += x * cRow[n]
                im -= x * sRow[n]
            }
            val mag = sqrt(re * re + im * im) * norm
            val scaled = (ln(1.0 + mag * 16.0) / 2.45).toFloat().coerceIn(0.02f, 1.0f)
            val prev = smoothedLiveFft[bin]
            val smooth = if (scaled > prev) prev * 0.30f + scaled * 0.70f else prev * 0.68f + scaled * 0.32f
            smoothedLiveFft[bin] = smooth
            nextBins[bin] = smooth
            if (bin <= bassEndBin) {
                bassSum += smooth
                bassMagAccum += mag
            }
        }

        val bassFraction = (bassSum / (bassEndBin + 1)).toFloat().coerceIn(0f, 1f)
        val bassRms = (bassMagAccum / (bassEndBin + 1)).coerceAtLeast(1e-4)
        val bassDb = (20.0 * log10(bassRms)).toFloat().coerceIn(-60f, 0f)

        val peakLin = smoothedPeakLinear.coerceAtLeast(1e-4)
        val peakFraction = smoothedPeakLinear.toFloat().coerceIn(0f, 1f)
        val peakDb = (20.0 * log10(peakLin)).toFloat().coerceIn(-60f, 0f)

        _liveTelemetryFlow.value = LiveProcessorTelemetry(
            fftSpectrum30To150Hz = nextBins,
            bassEnergyFraction = bassFraction,
            bassEnergyDb = bassDb,
            peakFraction = peakFraction,
            peakDb = peakDb,
            limiterGrDb = smoothedLimiterGrDb.toFloat(),
        )
    }

    /**
     * Procesador espacial con buffers circulares pre-asignados para cero asignaciones en tiempo real.
     * Implementa pre-delay + 4 filtros comb en paralelo con amortiguación HF + 2 filtros all-pass en serie.
     */
    private class PreAllocatedSpatialProcessor(
        private val preDelayMs: Double,
        private val combDelaysMs: DoubleArray,
        private val allPassDelaysMs: DoubleArray,
        private val combFeedback: Double,
        private val hfDampCoeff: Double,
        private val stereoOffsetSamples: Int,
        private val softLimitWet: Boolean,
    ) {
        private val maxSampleRateKhz = 192
        private val preDelayCap = (preDelayMs * maxSampleRateKhz).toInt() + 128
        private val preBuffers = Array(2) { DoubleArray(preDelayCap) }
        private val preIdx = IntArray(2)
        private var preLen = 640

        private val combCaps = IntArray(combDelaysMs.size) { i ->
            (combDelaysMs[i] * maxSampleRateKhz).toInt() + stereoOffsetSamples + 128
        }
        private val combBuffers = Array(2) {
            Array(combDelaysMs.size) { c -> DoubleArray(combCaps[c]) }
        }
        private val combIdx = Array(2) { IntArray(combDelaysMs.size) }
        private val combLen = Array(2) { IntArray(combDelaysMs.size) { 1024 } }
        private val combDampState = Array(2) { DoubleArray(combDelaysMs.size) }

        private val apCaps = IntArray(allPassDelaysMs.size) { i ->
            (allPassDelaysMs[i] * maxSampleRateKhz).toInt() + stereoOffsetSamples + 64
        }
        private val apBuffers = Array(2) {
            Array(allPassDelaysMs.size) { a -> DoubleArray(apCaps[a]) }
        }
        private val apIdx = Array(2) { IntArray(allPassDelaysMs.size) }
        private val apLen = Array(2) { IntArray(allPassDelaysMs.size) { 256 } }

        fun configure(sampleRate: Int) {
            val sr = sampleRate.coerceIn(8000, 192000)
            preLen = ((preDelayMs * sr / 1000.0).toInt()).coerceIn(1, preDelayCap - 1)
            for (ch in 0 until 2) {
                val chOffset = if (ch == 1) stereoOffsetSamples else 0
                for (c in combDelaysMs.indices) {
                    val target = ((combDelaysMs[c] * sr / 1000.0).toInt() + chOffset)
                    combLen[ch][c] = target.coerceIn(16, combCaps[c] - 1)
                }
                for (a in allPassDelaysMs.indices) {
                    val target = ((allPassDelaysMs[a] * sr / 1000.0).toInt() + (chOffset / 2))
                    apLen[ch][a] = target.coerceIn(8, apCaps[a] - 1)
                }
            }
        }

        fun reset() {
            for (ch in 0 until 2) {
                preBuffers[ch].fill(0.0)
                preIdx[ch] = 0
                for (c in combDelaysMs.indices) {
                    combBuffers[ch][c].fill(0.0)
                    combIdx[ch][c] = 0
                    combDampState[ch][c] = 0.0
                }
                for (a in allPassDelaysMs.indices) {
                    apBuffers[ch][a].fill(0.0)
                    apIdx[ch][a] = 0
                }
            }
        }

        fun processSample(channel: Int, input: Double): Double {
            val ch = channel.coerceIn(0, 1)
            // 1) Pre-delay circular
            val pBuf = preBuffers[ch]
            val pIndex = preIdx[ch]
            val delayed = pBuf[pIndex]
            pBuf[pIndex] = input
            preIdx[ch] = if (pIndex + 1 >= preLen) 0 else pIndex + 1

            // 2) 4 filtros comb en paralelo con amortiguación de altas frecuencias (un polo)
            var combSum = 0.0
            val cBufs = combBuffers[ch]
            val cIndices = combIdx[ch]
            val cLengths = combLen[ch]
            val cDamp = combDampState[ch]
            for (c in combDelaysMs.indices) {
                val buf = cBufs[c]
                val idx = cIndices[c]
                val y = buf[idx]
                cDamp[c] = y * (1.0 - hfDampCoeff) + cDamp[c] * hfDampCoeff
                buf[idx] = delayed + cDamp[c] * combFeedback
                cIndices[c] = if (idx + 1 >= cLengths[c]) 0 else idx + 1
                combSum += y
            }
            var wet = combSum * 0.25

            // 3) 2 filtros all-pass en serie
            val aBufs = apBuffers[ch]
            val aIndices = apIdx[ch]
            val aLengths = apLen[ch]
            val apG = 0.5
            for (a in allPassDelaysMs.indices) {
                val buf = aBufs[a]
                val idx = aIndices[a]
                val bufOut = buf[idx]
                val out = -wet * apG + bufOut
                buf[idx] = wet + bufOut * apG
                aIndices[a] = if (idx + 1 >= aLengths[a]) 0 else idx + 1
                wet = out
            }

            return if (softLimitWet) tanh(wet * 1.15) * 0.85 else wet
        }
    }
}
