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

    companion object {
        const val SAFETY_HEADROOM_MINUS_6DB = 0.5011872336272722 // 10^(-6 / 20)
        const val LIMITER_CEILING_MINUS_0_3DB = 0.9660508789898134 // 10^(-0.3 / 20)
        const val LIMITER_CEILING_MINUS_1DB = 0.8912509381337456 // Compatibilidad histórica (-1 dBFS)
        const val RAMP_TAU_SECONDS = 0.0135 // 3 * tau ≈ 40.5 ms settle time (35–50 ms)

        fun computeRampSlewCoeff(sampleRate: Int, tauSeconds: Double = RAMP_TAU_SECONDS): Double {
            val sr = sampleRate.coerceAtLeast(8000)
            return (1.0 - exp(-1.0 / (tauSeconds * sr))).coerceIn(0.0002, 1.0)
        }
    }

    data class AudioEngineDevTelemetry(
        val encodingLabel: String = "PCM 16-bit",
        val sampleRateHz: Int = 44100,
        val channelCount: Int = 2,
        val isFloat32Active: Boolean = false,
        val headroomDb: Float = 0f,
        val limiterGrDb: Float = 0f,
        val peakDbfs: Float = -60f,
        val limiterCeilingDb: Float = -0.3f,
        val dspBypassed: Boolean = false,
    )

    private val bandFilters = Array(EQ_FREQUENCIES_HZ.size) { BiquadFilter() }
    private val proBandFilters = Array(EQ_PRO_FREQUENCIES_HZ.size) { BiquadFilter() }
    private val bassShelfFilter = BiquadFilter()
    private val subShelfFilter = BiquadFilter()

    // Filtros del Motor de Reconstrucción de Bajo
    private val bassEngineExtractBandPass = BiquadFilter()
    private val bassEngineSubLowPass = BiquadFilter()
    private val bassEngineHarmonicLowPass = BiquadFilter()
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

    // Parámetros DSP pre-calculados fuera de queueInput() (cero pow/exp/loops por búfer en audio thread)
    @Volatile private var hasActiveDspProcessing = false
    @Volatile private var targetInputNormGain = 1.0
    @Volatile private var targetDspHeadroomLinear = 1.0
    @Volatile private var targetDspHeadroomDb = 0.0
    @Volatile private var targetOutputFadeGain = 1.0
    @Volatile private var targetDspVolumeGain = 1.0
    @Volatile private var targetPlayPauseFadeGain = 1.0
    @Volatile private var targetDuckingGain = 1.0
    @Volatile private var targetLeftGain = 1.0
    @Volatile private var targetRightGain = 1.0
    @Volatile private var targetStereoWidth = 1.0
    @Volatile private var targetBassEngineMix = 0.0
    @Volatile private var targetBassReverbMix = 0.0
    @Volatile private var targetStereoExpanderMix = 0.0
    @Volatile private var targetLiveMaster = 0.0
    @Volatile private var targetTubeStrip = 0.0
    @Volatile private var targetTubeDrive = 0.0
    @Volatile private var targetRestorerMix = 0.0
    @Volatile private var targetVocalMix = 0.0
    @Volatile private var targetNightComp = false
    @Volatile private var cachedProtectSpeakers = true
    @Volatile private var cachedWarnEnabled = true
    @Volatile private var cachedSmoothTransitions = true
    @Volatile private var cachedUseProFilters = false
    @Volatile private var cachedMasterActive = false

    private var currentSampleRate = 44100
    private var currentChannelCount = 2
    private var currentInputEncoding = C.ENCODING_PCM_16BIT

    // Coeficientes calibrados por sampleRate en onConfigure()
    private var rampSlewCoeff = computeRampSlewCoeff(44100)
    private var fastPlayRampSlewCoeff = computeRampSlewCoeff(44100, 0.010) // ~30 ms rampa Play/Pausa
    private var limiterAttackCoeff = exp(-1.0 / (0.0004 * 44100))
    private var limiterReleaseCoeff = exp(-1.0 / (0.085 * 44100))
    private var nightAttackCoeff = exp(-1.0 / (0.005 * 44100))
    private var nightReleaseCoeff = exp(-1.0 / (0.120 * 44100))
    private var vocalLowPassAlpha = (2.0 * PI * 135.0 / 44100).coerceIn(0.005, 0.25)
    private var spectrumEmitIntervalFrames = 44100 / 30
    private var dangerHoldResetFrames = (44100 * 1.8).toInt()

    private var compressorEnv = 0.0
    private var limiterEnvGain = 1.0
    private var smoothedInputNormGain = 1.0
    private var smoothedDspHeadroomLinear = 1.0
    private var smoothedOutputFadeGain = 1.0
    private var smoothedDspVolumeGain = 1.0
    private var smoothedPlayPauseFadeGain = 1.0
    private var smoothedDuckingGain = 1.0
    private var smoothedLeftGain = 1.0
    private var smoothedRightGain = 1.0
    private var smoothedStereoWidth = 1.0
    private var smoothedBassEngineMix = 0.0
    private var smoothedBassReverbMix = 0.0
    private var smoothedStereoExpanderMix = 0.0
    private var smoothedLiveMasterMix = 0.0
    private var smoothedTubeStripMix = 0.0
    private var smoothedTubeDrive = 0.0
    private var smoothedRestorerMix = 0.0
    private var vocalLowPreserveState = 0.0
    private var peakDangerHoldCount = 0
    private var framesSinceDangerPeak = 0

    private val _devTelemetryFlow = MutableStateFlow(AudioEngineDevTelemetry())
    val devTelemetryFlow: StateFlow<AudioEngineDevTelemetry> = _devTelemetryFlow.asStateFlow()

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
    private var framesSinceSpectrumEmit = 0
    private val smoothedSpectrum = FloatArray(spectrumSize)

    private val cosTable = Array(spectrumSize) { DoubleArray(fftWindowSize) }
    private val sinTable = Array(spectrumSize) { DoubleArray(fftWindowSize) }
    private var tablesSampleRate = 0

    // Analizador 30–150 Hz por decimación 4:1 sobre señal YA procesada
    private val liveBinCount = 32
    private val liveWindowSize = 256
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
        bassEngineHarmonicLowPass.setSmoothTransitions(smooth)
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
        recomputeFilters()
    }

    fun setFadeGain(gain: Float) {
        fadeGain = gain.coerceIn(0f, 1f)
        targetOutputFadeGain = fadeGain.toDouble()
    }

    /** Ganancia de volumen perceptual suavizada dentro del propio DSP (cero chasquidos al deslizar). */
    fun setDspVolumeGain(linearGain: Float) {
        targetDspVolumeGain = linearGain.toDouble().coerceIn(0.0, 1.35)
    }

    /** Rampa breve Play/Pausa (~30-40 ms) sin cortes bruscos. */
    fun triggerPlayFadeIn(immediateStartZero: Boolean = true) {
        if (immediateStartZero) {
            smoothedPlayPauseFadeGain = 0.02
        }
        targetPlayPauseFadeGain = 1.0
    }

    fun triggerPauseFadeOut() {
        targetPlayPauseFadeGain = 0.0
    }

    fun restorePlayPauseGainImmediate() {
        smoothedPlayPauseFadeGain = 1.0
        targetPlayPauseFadeGain = 1.0
    }

    fun setDuckingGain(duckGain: Float) {
        targetDuckingGain = duckGain.toDouble().coerceIn(0.0, 1.0)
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
        emitDevTelemetry()
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        currentInputEncoding = inputAudioFormat.encoding
        currentSampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        currentChannelCount = inputAudioFormat.channelCount.coerceIn(1, 8)
        liveDecimFactor = if (currentSampleRate >= 32000) 4 else 2

        rampSlewCoeff = computeRampSlewCoeff(currentSampleRate)
        fastPlayRampSlewCoeff = computeRampSlewCoeff(currentSampleRate, 0.010)
        limiterAttackCoeff = exp(-1.0 / (0.0004 * currentSampleRate))
        limiterReleaseCoeff = exp(-1.0 / (0.085 * currentSampleRate))
        nightAttackCoeff = exp(-1.0 / (0.005 * currentSampleRate))
        nightReleaseCoeff = exp(-1.0 / (0.120 * currentSampleRate))
        vocalLowPassAlpha = (2.0 * PI * 135.0 / currentSampleRate).coerceIn(0.005, 0.25)
        spectrumEmitIntervalFrames = (currentSampleRate / 30).coerceAtLeast(256)
        dangerHoldResetFrames = (currentSampleRate * 1.8).toInt()

        schroederReverb.configure(currentSampleRate)
        stereoExpander.configure(currentSampleRate)
        recomputeFilters()
        buildAnalyzerTables(currentSampleRate)
        emitDevTelemetry()
        return inputAudioFormat
    }

    override fun onFlush() {
        bandFilters.forEach { it.reset() }
        proBandFilters.forEach { it.reset() }
        bassShelfFilter.reset()
        subShelfFilter.reset()
        bassEngineExtractBandPass.reset()
        bassEngineSubLowPass.reset()
        bassEngineHarmonicLowPass.reset()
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
        limiterEnvGain = 1.0
        smoothedInputNormGain = targetInputNormGain
        smoothedDspHeadroomLinear = targetDspHeadroomLinear
        smoothedOutputFadeGain = targetOutputFadeGain
        smoothedDspVolumeGain = targetDspVolumeGain
        smoothedPlayPauseFadeGain = targetPlayPauseFadeGain
        smoothedDuckingGain = targetDuckingGain
        smoothedLeftGain = targetLeftGain
        smoothedRightGain = targetRightGain
        smoothedStereoWidth = targetStereoWidth
        smoothedBassEngineMix = targetBassEngineMix
        smoothedBassReverbMix = targetBassReverbMix
        smoothedStereoExpanderMix = targetStereoExpanderMix
        smoothedLiveMasterMix = targetLiveMaster
        smoothedTubeStripMix = targetTubeStrip
        smoothedTubeDrive = targetTubeDrive
        smoothedRestorerMix = targetRestorerMix
        vocalLowPreserveState = 0.0
        pcmWindowIndex = 0
        framesSinceSpectrumEmit = 0
        framesSinceDangerPeak = 0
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

    private fun emitDevTelemetry() {
        val peakLin = smoothedPeakLinear.coerceAtLeast(1e-4)
        val peakDb = (20.0 * log10(peakLin)).toFloat().coerceIn(-60f, 0f)
        val isFloat = currentInputEncoding == C.ENCODING_PCM_FLOAT
        _devTelemetryFlow.value = AudioEngineDevTelemetry(
            encodingLabel = if (isFloat) "PCM 32-bit Float" else "PCM 16-bit",
            sampleRateHz = currentSampleRate,
            channelCount = currentChannelCount,
            isFloat32Active = isFloat,
            headroomDb = targetDspHeadroomDb.toFloat(),
            limiterGrDb = smoothedLimiterGrDb.toFloat(),
            peakDbfs = peakDb,
            limiterCeilingDb = -0.3f,
            dspBypassed = !cachedMasterActive,
        )
    }

    private fun recomputeFilters() {
        val eq = eqState
        val fx = effectsState
        val live = liveState
        val bass = bassEngineState
        val masterActive = eq.enabled
        val q10 = if (appSettings.highAudioQuality) 1.414 else 1.25
        val q31 = 3.25 // Fase mínima suave entre bandas ISO vecinas sin picos ni resonancias artificiales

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
        bassEngineHarmonicLowPass.configureLowPass(
            sampleRate = currentSampleRate,
            cutoffFreqHz = (sweepHz * 3.8).coerceIn(135.0, 210.0),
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

        // Pre-cálculo completo de parámetros para queueInput() (cero pow/exp en el hilo de audio)
        val s = appSettings
        val usePro = masterActive && eq.isProMode
        val activeEqGains = if (usePro) eq.proBandGainsDb else eq.bandGainsDb
        val hasAnyEqChange = masterActive && (activeEqGains.any { abs(it) >= 0.05f } || fx.retumbeMode)
        val bassActive = masterActive && bass.enabled && bass.intensityPercent > 0
        val bassBoostActive = masterActive && effectiveBassPct > 0
        val subActive = masterActive && fx.subwooferMode && fx.subwooferLevelPercent > 0
        val liveActive = masterActive && live.active &&
            (live.tubeStripEnabled || live.restorerLevelPercent > 0)
        val bassRevActive = masterActive && fx.bassReverbEnabled && fx.bassReverbAmountPercent > 0
        val stereoExpActive = masterActive && fx.stereoExpanderEnabled && fx.stereoExpanderAmountPercent > 0
        val surroundPct = if (!masterActive) 0 else if (fx.surroundEnabled) fx.surroundPercent else eq.virtualizerPercent
        val vocalActive = masterActive && fx.vocalRemoverEnabled && fx.vocalRemoverPercent > 0
        val nightActive = masterActive && fx.nightCompressorEnabled
        val balanceVal = if (masterActive) fx.balance.coerceIn(-1f, 1f) else 0f
        val normActive = masterActive && s.evenVolumeEnabled && abs(currentTrackGainLinear - 1.0) > 0.005

        val anyDspActive = masterActive && (
            hasAnyEqChange ||
                bassActive ||
                bassBoostActive ||
                subActive ||
                liveActive ||
                bassRevActive ||
                stereoExpActive ||
                surroundPct > 0 ||
                vocalActive ||
                nightActive ||
                abs(balanceVal) > 0.01f ||
                normActive
            )

        hasActiveDspProcessing = anyDspActive
        cachedMasterActive = masterActive
        cachedUseProFilters = usePro
        cachedProtectSpeakers = s.speakerProtection
        cachedWarnEnabled = s.dangerousLevelWarning
        cachedSmoothTransitions = s.smoothEqTransitions

        // Normalización («Volumen parejo») actúa ANTES del EQ/Motor de Bajo
        targetInputNormGain = if (anyDspActive && s.evenVolumeEnabled) currentTrackGainLinear else 1.0

        // Headroom obligatorio de -6 dB + compensación negativa dinámica ANTES de EQ y Motor de Bajo
        val totalHeadroomDb = if (anyDspActive) {
            -6.0 + computeAntiDistortionPreampDb(eq, bass, fx, masterActive)
        } else {
            0.0
        }
        targetDspHeadroomDb = totalHeadroomDb
        targetDspHeadroomLinear = if (anyDspActive) {
            10.0.pow(totalHeadroomDb / 20.0)
        } else {
            1.0
        }

        // Control de ganancia por fade/temporizador únicamente; el volumen general usa STREAM_MUSIC logarítmico
        targetOutputFadeGain = fadeGain.toDouble().coerceIn(0.0, 1.0)
        targetLeftGain = if (balanceVal > 0f) (1f - balanceVal).toDouble() else 1.0
        targetRightGain = if (balanceVal < 0f) (1f + balanceVal).toDouble() else 1.0

        val expanderStereoBoost = if (stereoExpActive) {
            (fx.stereoExpanderAmountPercent.coerceIn(0, 100) / 100.0) * 0.72
        } else {
            0.0
        }
        targetStereoWidth = if (nativeVirtualizerAvailable) {
            1.0 + (surroundPct / 100.0) * 0.25 + expanderStereoBoost
        } else {
            1.0 + (surroundPct / 100.0) * 0.65 + expanderStereoBoost
        }

        targetBassEngineMix = if (bassActive) (bass.intensityPercent.coerceIn(0, 100) / 100.0) else 0.0
        targetBassReverbMix = if (bassRevActive) (fx.bassReverbAmountPercent.coerceIn(0, 100) / 100.0) * 0.42 else 0.0
        targetStereoExpanderMix = if (stereoExpActive) (fx.stereoExpanderAmountPercent.coerceIn(0, 100) / 100.0) * 0.46 else 0.0
        targetLiveMaster = if (masterActive && live.active) 1.0 else 0.0
        targetTubeStrip = if (masterActive && live.active && live.tubeStripEnabled) 1.0 else 0.0
        targetTubeDrive = if (masterActive && live.active && live.tubeStripEnabled) {
            live.tubeDrivePercent.coerceIn(0, 100) / 100.0
        } else {
            0.0
        }
        targetRestorerMix = if (masterActive && live.active) {
            (live.restorerLevelPercent.coerceIn(0, 100) / 100.0) * 0.35
        } else {
            0.0
        }
        targetVocalMix = if (vocalActive) (fx.vocalRemoverPercent.coerceIn(0, 100) / 100.0) else 0.0
        targetNightComp = nightActive

        if (!s.smoothEqTransitions) {
            smoothedInputNormGain = targetInputNormGain
            smoothedDspHeadroomLinear = targetDspHeadroomLinear
            smoothedOutputFadeGain = targetOutputFadeGain
            smoothedLeftGain = targetLeftGain
            smoothedRightGain = targetRightGain
            smoothedStereoWidth = targetStereoWidth
            smoothedBassEngineMix = targetBassEngineMix
            smoothedBassReverbMix = targetBassReverbMix
            smoothedStereoExpanderMix = targetStereoExpanderMix
            smoothedLiveMasterMix = targetLiveMaster
            smoothedTubeStripMix = targetTubeStrip
            smoothedTubeDrive = targetTubeDrive
            smoothedRestorerMix = targetRestorerMix
        }
        emitDevTelemetry()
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
     * Compensación negativa automática (dB <= 0) según las bandas positivas del EQ y el Motor de Bajo,
     * sumada al headroom fijo obligatorio de -6 dB antes de procesar la señal.
     */
    private fun computeAntiDistortionPreampDb(
        eq: EqualizerState,
        bass: BassEngineState,
        fx: SoundEffectsState,
        masterActive: Boolean,
    ): Double {
        if (!masterActive) return 0.0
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
        val bassBoostExtra = if (bass.enabled && bass.intensityPercent > 0) {
            (bass.intensityPercent / 100.0) * 1.6
        } else {
            0.0
        }
        val retumbeExtra = if (fx.retumbeMode) 1.5 else 0.0
        return -(maxPos * 0.22 + avgAllPos * 0.55 + bassBoostExtra + retumbeExtra).coerceIn(0.0, 8.0)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val channels = currentChannelCount
        val isFloatInput = currentInputEncoding == C.ENCODING_PCM_FLOAT
        val bytesPerSample = if (isFloatInput) 4 else 2
        val masterActive = cachedMasterActive
        val dspActive = hasActiveDspProcessing
        val useProFilters = cachedUseProFilters
        val smoothEnabled = cachedSmoothTransitions
        val protectSpeakers = cachedProtectSpeakers
        val warnEnabled = cachedWarnEnabled

        val slew = if (smoothEnabled) rampSlewCoeff else 1.0
        val playSlew = fastPlayRampSlewCoeff
        val limAttack = limiterAttackCoeff
        val limRelease = limiterReleaseCoeff
        val nAttack = nightAttackCoeff
        val nRelease = nightReleaseCoeff
        val lpAlpha = vocalLowPassAlpha
        val ceiling = LIMITER_CEILING_MINUS_0_3DB

        val tgtNorm = targetInputNormGain
        val tgtHeadroom = targetDspHeadroomLinear
        val tgtFade = targetOutputFadeGain
        val tgtDspVol = targetDspVolumeGain
        val tgtPlayPause = targetPlayPauseFadeGain
        val tgtDuck = targetDuckingGain
        val tgtLeft = targetLeftGain
        val tgtRight = targetRightGain
        val tgtWidth = targetStereoWidth
        val tgtBassMix = targetBassEngineMix
        val tgtRevMix = targetBassReverbMix
        val tgtExpMix = targetStereoExpanderMix
        val tgtLive = targetLiveMaster
        val tgtTube = targetTubeStrip
        val tgtDrive = targetTubeDrive
        val tgtRestorer = targetRestorerMix
        val vocalMix = if (channels == 2) targetVocalMix else 0.0
        val nightComp = targetNightComp

        val frameBytes = channels * bytesPerSample
        val frameCount = remaining / frameBytes
        var blockDangerHits = 0
        var blockMinLimiterRatio = 1.0
        var blockPeakLinear = 0.0

        for (frame in 0 until frameCount) {
            smoothedInputNormGain += (tgtNorm - smoothedInputNormGain) * slew
            smoothedDspHeadroomLinear += (tgtHeadroom - smoothedDspHeadroomLinear) * slew
            smoothedOutputFadeGain += (tgtFade - smoothedOutputFadeGain) * slew
            smoothedDspVolumeGain += (tgtDspVol - smoothedDspVolumeGain) * slew
            smoothedPlayPauseFadeGain += (tgtPlayPause - smoothedPlayPauseFadeGain) * playSlew
            smoothedDuckingGain += (tgtDuck - smoothedDuckingGain) * slew
            smoothedLeftGain += (tgtLeft - smoothedLeftGain) * slew
            smoothedRightGain += (tgtRight - smoothedRightGain) * slew
            smoothedStereoWidth += (tgtWidth - smoothedStereoWidth) * slew
            smoothedBassEngineMix += (tgtBassMix - smoothedBassEngineMix) * slew
            smoothedBassReverbMix += (tgtRevMix - smoothedBassReverbMix) * slew
            smoothedStereoExpanderMix += (tgtExpMix - smoothedStereoExpanderMix) * slew
            smoothedLiveMasterMix += (tgtLive - smoothedLiveMasterMix) * slew
            smoothedTubeStripMix += (tgtTube - smoothedTubeStripMix) * slew
            smoothedTubeDrive += (tgtDrive - smoothedTubeDrive) * slew
            smoothedRestorerMix += (tgtRestorer - smoothedRestorerMix) * slew

            if (dspActive) {
                if (useProFilters) {
                    for (b in proBandFilters.indices) proBandFilters[b].stepRamp(true, slew)
                } else {
                    for (b in bandFilters.indices) bandFilters[b].stepRamp(true, slew)
                }
                bassShelfFilter.stepRamp(true, slew)
                subShelfFilter.stepRamp(true, slew)
                bassEngineExtractBandPass.stepRamp(true, slew)
                bassEngineSubLowPass.stepRamp(true, slew)
                bassEngineHarmonicLowPass.stepRamp(true, slew)
                bassEngineSweepShelf.stepRamp(true, slew)
                warmthLowShelfFilter.stepRamp(true, slew)
                warmthHighShelfFilter.stepRamp(true, slew)
                restorerInBandPassFilter.stepRamp(true, slew)
                restorerHarmonicBandPassFilter.stepRamp(true, slew)
            }

            val outputEnvGain = smoothedOutputFadeGain * smoothedDspVolumeGain * smoothedPlayPauseFadeGain * smoothedDuckingGain

            if (channels == 2) {
                var l = if (isFloatInput) {
                    inputBuffer.getFloat().toDouble()
                } else {
                    inputBuffer.getShort().toDouble() / 32768.0
                }
                var r = if (isFloatInput) {
                    inputBuffer.getFloat().toDouble()
                } else {
                    inputBuffer.getShort().toDouble() / 32768.0
                }

                if (dspActive) {
                    // 1) Preamp: Normalización (Volumen parejo) + Headroom (-6 dB + comp negativa)
                    val inputStageGain = smoothedInputNormGain * smoothedDspHeadroomLinear
                    l *= inputStageGain
                    r *= inputStageGain

                    if (vocalMix > 0.01) {
                        val monoMid = 0.5 * (l + r)
                        vocalLowPreserveState += lpAlpha * (monoMid - vocalLowPreserveState)
                        val sideDiff = (l - r) * 0.85
                        val pistaSample = sideDiff + vocalLowPreserveState * 0.55
                        l = l * (1.0 - vocalMix) + pistaSample * vocalMix
                        r = r * (1.0 - vocalMix) + pistaSample * vocalMix
                    }

                    // 2) Motor de Bajo (octava sub-armónica + armónicos superiores limpios para bocina)
                    if (smoothedBassEngineMix > 0.002) {
                        val subL = synthesizeSubHarmonicBass(0, l, smoothedBassEngineMix)
                        val subR = synthesizeSubHarmonicBass(1, r, smoothedBassEngineMix)
                        l = bassEngineSweepShelf.processSample(0, l + subL)
                        r = bassEngineSweepShelf.processSample(1, r + subR)
                    }

                    // 3) Ecualizador 31 bandas ISO (o 10 bandas) + refuerzos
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

                    // 4) Reverb Schroeder (14 ms pre-delay · 4 comb + 2 all-pass)
                    if (smoothedBassReverbMix > 0.001) {
                        val revL = schroederReverb.processSample(0, l)
                        val revR = schroederReverb.processSample(1, r)
                        l += revL * smoothedBassReverbMix
                        r += revR * smoothedBassReverbMix
                    }

                    // 5) Expansor Estéreo (35 ms pre-delay · RT60 1.5–2 s)
                    if (smoothedStereoExpanderMix > 0.001) {
                        val expL = stereoExpander.processSample(0, l)
                        val expR = stereoExpander.processSample(1, r)
                        l += expL * smoothedStereoExpanderMix
                        r += expR * smoothedStereoExpanderMix
                    }

                    if (smoothedStereoWidth > 1.01 && vocalMix < 0.5) {
                        val mid = 0.5 * (l + r)
                        val side = 0.5 * (l - r) * smoothedStereoWidth
                        l = mid + side
                        r = mid - side
                    }

                    if (nightComp) {
                        val peak = max(abs(l), abs(r))
                        compressorEnv = if (peak > compressorEnv) {
                            nAttack * compressorEnv + (1.0 - nAttack) * peak
                        } else {
                            nRelease * compressorEnv + (1.0 - nRelease) * peak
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

                val preLimitL = l * smoothedLeftGain * outputEnvGain
                val preLimitR = r * smoothedRightGain * outputEnvGain
                val prePeak = max(abs(preLimitL), abs(preLimitR))
                if (prePeak > ceiling) {
                    blockDangerHits++
                }

                // 6) Limitador final con soft-clipping al techo -0.3 dB (0.96605)
                val skipLimiter = !masterActive && prePeak <= ceiling && limiterEnvGain >= 0.9999
                if (skipLimiter) {
                    l = preLimitL
                    r = preLimitR
                } else {
                    val limGain = stepPeakLimiterEnvelope(
                        peak = prePeak,
                        ceiling = ceiling,
                        attackCoeff = limAttack,
                        releaseCoeff = limRelease,
                        protectSoftly = protectSpeakers,
                    )
                    l = applySoftClipCeiling(preLimitL * limGain, ceiling)
                    r = applySoftClipCeiling(preLimitR * limGain, ceiling)
                    if (limGain < blockMinLimiterRatio) {
                        blockMinLimiterRatio = limGain
                    }
                }

                val postMono = (l + r) * 0.5
                blockPeakLinear = max(blockPeakLinear, max(abs(l), abs(r)))
                feedAnalyzer(postMono)

                if (isFloatInput) {
                    outputBuffer.putFloat(l.coerceIn(-ceiling, ceiling).toFloat())
                    outputBuffer.putFloat(r.coerceIn(-ceiling, ceiling).toFloat())
                } else {
                    outputBuffer.putShort((l * 32767.0).roundToInt().coerceIn(-32768, 32767).toShort())
                    outputBuffer.putShort((r * 32767.0).roundToInt().coerceIn(-32768, 32767).toShort())
                }
            } else {
                var monoAccum = 0.0
                for (ch in 0 until channels) {
                    var sIn = if (isFloatInput) {
                        inputBuffer.getFloat().toDouble()
                    } else {
                        inputBuffer.getShort().toDouble() / 32768.0
                    }
                    if (dspActive) {
                        sIn *= smoothedInputNormGain * smoothedDspHeadroomLinear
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
                        0 -> smoothedLeftGain
                        1 -> smoothedRightGain
                        else -> 1.0
                    }
                    val preLimit = sIn * chGain * outputEnvGain
                    val mag = abs(preLimit)
                    if (mag > ceiling) blockDangerHits++

                    val sOut = if (!masterActive && mag <= ceiling && limiterEnvGain >= 0.9999) {
                        preLimit
                    } else {
                        val limGain = stepPeakLimiterEnvelope(
                            peak = mag,
                            ceiling = ceiling,
                            attackCoeff = limAttack,
                            releaseCoeff = limRelease,
                            protectSoftly = protectSpeakers,
                        )
                        if (limGain < blockMinLimiterRatio) {
                            blockMinLimiterRatio = limGain
                        }
                        applySoftClipCeiling(preLimit * limGain, ceiling)
                    }
                    blockPeakLinear = max(blockPeakLinear, abs(sOut))
                    monoAccum += sOut
                    if (isFloatInput) {
                        outputBuffer.putFloat(sOut.coerceIn(-ceiling, ceiling).toFloat())
                    } else {
                        outputBuffer.putShort((sOut * 32767.0).roundToInt().coerceIn(-32768, 32767).toShort())
                    }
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

        framesSinceDangerPeak += frameCount
        if (!warnEnabled) {
            _dangerousLevelFlow.value = false
            peakDangerHoldCount = 0
            framesSinceDangerPeak = 0
        } else if (blockDangerHits > (frameCount / 16).coerceAtLeast(4)) {
            peakDangerHoldCount = (peakDangerHoldCount + 1).coerceAtMost(20)
            if (peakDangerHoldCount >= 3) {
                framesSinceDangerPeak = 0
                _dangerousLevelFlow.value = true
            }
        } else {
            peakDangerHoldCount = (peakDangerHoldCount - 1).coerceAtLeast(0)
            if (framesSinceDangerPeak >= dangerHoldResetFrames && _dangerousLevelFlow.value) {
                _dangerousLevelFlow.value = false
            }
        }

        while (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer.get())
        }
        outputBuffer.flip()
    }

    /**
     * Soft-clipping transparente en la zona superior (92%–100% del techo -0.3 dB)
     * para garantizar que la salida NUNCA supere -0.3 dB ni suene quebrada.
     */
    private fun applySoftClipCeiling(sample: Double, ceiling: Double): Double {
        val softKnee = ceiling * 0.92
        val mag = abs(sample)
        if (mag <= softKnee) return sample
        val margin = (ceiling - softKnee).coerceAtLeast(1e-5)
        val excess = mag - softKnee
        val shapedMag = softKnee + margin * tanh(excess / margin)
        val clampedMag = min(shapedMag, ceiling)
        return if (sample >= 0.0) clampedMag else -clampedMag
    }

    /**
     * Limitador envolvente de pico (techo -0.3 dB = 0.96605) con ataque rápido (~0.4 ms)
     * y liberación suave (~85 ms) para evitar distorsión/bombeo.
     */
    private fun stepPeakLimiterEnvelope(
        peak: Double,
        ceiling: Double,
        attackCoeff: Double,
        releaseCoeff: Double,
        protectSoftly: Boolean,
    ): Double {
        val kneeStart = if (protectSoftly) ceiling * 0.90 else ceiling * 0.96
        val targetGain = when {
            peak <= kneeStart -> 1.0
            peak <= ceiling -> {
                val over = (peak - kneeStart) / (ceiling - kneeStart).coerceAtLeast(1e-4)
                val compressionSlope = if (protectSoftly) 0.58 else 0.78
                val softTarget = kneeStart + (ceiling - kneeStart) * (over * compressionSlope)
                (softTarget / peak).coerceAtMost(1.0)
            }
            else -> (ceiling / peak).coerceAtMost(1.0)
        }

        limiterEnvGain = if (targetGain < limiterEnvGain) {
            attackCoeff * limiterEnvGain + (1.0 - attackCoeff) * targetGain
        } else {
            releaseCoeff * limiterEnvGain + (1.0 - releaseCoeff) * targetGain
        }

        if (peak * limiterEnvGain > ceiling && peak > 1e-6) {
            limiterEnvGain = (ceiling / peak).coerceAtMost(limiterEnvGain)
        }
        return limiterEnvGain.coerceIn(0.05, 1.0)
    }

    /**
     * Sintetizador sub-armónico de octava inferior + generador sutil de 2º/3º armónico superior
     * para que el bajo suene lleno en subwoofers y también perceptible en la bocina pequeña del teléfono
     * sin inflar la ganancia total de salida.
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

        val subOctave = octaveFlipState[channel] * env * 1.45
        val upperHarmonicsRaw = tanh(band * 1.65) * 0.28 + (band * abs(band)) * 0.14
        val cleanSub = bassEngineSubLowPass.processSample(channel, subOctave)
        val cleanUpper = bassEngineHarmonicLowPass.processSample(channel, upperHarmonicsRaw)
        return (cleanSub * 0.68 + cleanUpper * 0.26) * intensityMix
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

    private fun feedAnalyzer(sample: Double) {
        framesSinceSpectrumEmit++
        pcmWindow[pcmWindowIndex++] = sample
        if (pcmWindowIndex >= fftWindowSize) {
            pcmWindowIndex = 0
            if (framesSinceSpectrumEmit >= spectrumEmitIntervalFrames) {
                framesSinceSpectrumEmit = 0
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
            if (liveHopCounter >= 128) {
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
        emitDevTelemetry()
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
