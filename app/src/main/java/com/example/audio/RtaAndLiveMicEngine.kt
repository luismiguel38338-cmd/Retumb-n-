package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.PresetReverb
import com.example.model.EQ_MAX_DB
import com.example.model.EQ_MIN_DB
import com.example.model.EQ_PRO_BAND_LABELS
import com.example.model.EQ_PRO_FREQUENCIES_HZ
import com.example.model.RtaAdviceItem
import com.example.model.RtaMeasurementState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Calcula consejos concretos en español (máximo 3) y una curva sugerida de 31 bandas
 * comparando la respuesta medida en el micrófono contra una curva de referencia musical.
 */
fun computeRta31AdviceAndCurve(
    measuredSpectrum31: List<Float>,
    currentProGainsDb: List<Float>,
): Pair<List<RtaAdviceItem>, List<Float>> {
    if (measuredSpectrum31.size != EQ_PRO_FREQUENCIES_HZ.size) {
        return emptyList<RtaAdviceItem>() to currentProGainsDb
    }
    val avg = measuredSpectrum31.average().toFloat().coerceAtLeast(0.05f)
    val suggested = MutableList(EQ_PRO_FREQUENCIES_HZ.size) { idx ->
        val current = currentProGainsDb.getOrElse(idx) { 0f }
        // Curva objetivo suave con ligero calor en graves y claridad en agudos
        val targetBias = when {
            idx <= 7 -> 0.08f
            idx in 18..25 -> 0.04f
            else -> 0f
        }
        val diffNorm = (avg + targetBias) - measuredSpectrum31[idx]
        val deltaDb = (diffNorm * 14f).coerceIn(-6f, 6f)
        (current + deltaDb).coerceIn(EQ_MIN_DB, EQ_MAX_DB)
    }

    // Seleccionar hasta 3 frecuencias clave donde la corrección sea más útil
    val prioritizedIndices = listOf(4, 8, 11, 14, 17, 20, 23, 26)
    val advices = prioritizedIndices
        .map { idx ->
            val current = currentProGainsDb.getOrElse(idx) { 0f }
            val delta = ((suggested[idx] - current) * 2f).roundToInt() / 2f
            idx to delta
        }
        .filter { abs(it.second) >= 1.5f }
        .sortedByDescending { abs(it.second) }
        .take(3)
        .map { (idx, delta) ->
            val freq = EQ_PRO_FREQUENCIES_HZ[idx]
            val freqLabel = if (freq >= 1000) "${EQ_PRO_BAND_LABELS[idx]} Hz" else "$freq Hz"
            val absStr = if (abs(delta) % 1f == 0f) abs(delta).toInt().toString() else abs(delta).toString()
            val msg = if (delta > 0f) {
                "Consejo: sube $absStr dB en $freqLabel para equilibrar"
            } else {
                "Consejo: baja $absStr dB en $freqLabel por exceso de nivel"
            }
            RtaAdviceItem(freqHz = freq, label = freqLabel, deltaDb = delta, message = msg)
        }

    return advices to suggested
}

/**
 * Motor en tiempo real con AudioRecord / AudioTrack para:
 * - Pantalla 38: Analizador RTA del equipo de 31 bandas con consejos
 * - Pantalla 39: Micrófono en vivo con baja latencia, Eco, Reverberación y detector de acople (pitido)
 */
class RtaAndLiveMicEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var rtaJob: Job? = null
    private var liveMicJob: Job? = null

    private val _rtaState = MutableStateFlow(RtaMeasurementState())
    val rtaState: StateFlow<RtaMeasurementState> = _rtaState.asStateFlow()

    private val _isMicActive = MutableStateFlow(false)
    val isMicActive: StateFlow<Boolean> = _isMicActive.asStateFlow()

    private val _howlingWarning = MutableStateFlow(false)
    val howlingWarning: StateFlow<Boolean> = _howlingWarning.asStateFlow()

    @Volatile var micVolumePercent: Int = 75
    @Volatile var micEchoPercent: Int = 15
    @Volatile var micReverbPercent: Int = 20

    private val fftSize = 1024
    private val sampleRate = 44100
    private val cosRta = Array(EQ_PRO_FREQUENCIES_HZ.size) { DoubleArray(fftSize) }
    private val sinRta = Array(EQ_PRO_FREQUENCIES_HZ.size) { DoubleArray(fftSize) }

    init {
        for (b in EQ_PRO_FREQUENCIES_HZ.indices) {
            val omega = 2.0 * PI * EQ_PRO_FREQUENCIES_HZ[b].toDouble() / sampleRate
            for (n in 0 until fftSize) {
                val hann = 0.5 * (1.0 - cos(2.0 * PI * n / (fftSize - 1)))
                cosRta[b][n] = cos(omega * n) * hann
                sinRta[b][n] = sin(omega * n) * hann
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startRta(currentProGainsDb: List<Float>) {
        if (rtaJob?.isActive == true) return
        stopLiveMic()

        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(fftSize * 2)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )
        }.getOrNull() ?: return

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return
        }

        _rtaState.value = _rtaState.value.copy(isListening = true)
        rtaJob = scope.launch {
            val pcm = ShortArray(fftSize)
            val smooth = FloatArray(EQ_PRO_FREQUENCIES_HZ.size)
            runCatching { recorder.startRecording() }
            try {
                while (isActive) {
                    val read = recorder.read(pcm, 0, pcm.size)
                    if (read <= 0) continue

                    var maxAmp = 0
                    for (i in 0 until read) {
                        val a = abs(pcm[i].toInt())
                        if (a > maxAmp) maxAmp = a
                    }

                    val norm = 2.0 / read
                    for (b in EQ_PRO_FREQUENCIES_HZ.indices) {
                        var re = 0.0
                        var im = 0.0
                        val cRow = cosRta[b]
                        val sRow = sinRta[b]
                        for (n in 0 until read) {
                            val x = pcm[n] / 32768.0
                            re += x * cRow[n]
                            im -= x * sRow[n]
                        }
                        val mag = sqrt(re * re + im * im) * norm
                        val scaled = (ln(1.0 + mag * 34.0) / 2.6).toFloat().coerceIn(0.03f, 1f)
                        smooth[b] = if (scaled > smooth[b]) {
                            smooth[b] * 0.4f + scaled * 0.6f
                        } else {
                            smooth[b] * 0.78f + scaled * 0.22f
                        }
                    }

                    val spectrumList = smooth.toList()
                    val (advice, suggested) = computeRta31AdviceAndCurve(spectrumList, currentProGainsDb)
                    val dbApprox = if (maxAmp > 0) {
                        (20.0 * kotlin.math.log10(maxAmp / 32768.0)).roundToInt()
                    } else -60

                    _rtaState.value = RtaMeasurementState(
                        isListening = true,
                        spectrum31 = spectrumList,
                        advice = advice,
                        suggestedProGains = suggested,
                        peakDbLabel = "$dbApprox dBFS",
                    )
                }
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                _rtaState.value = _rtaState.value.copy(isListening = false)
            }
        }
    }

    fun stopRta() {
        rtaJob?.cancel()
        rtaJob = null
        _rtaState.value = _rtaState.value.copy(isListening = false)
    }

    @SuppressLint("MissingPermission")
    fun startLiveMic() {
        if (liveMicJob?.isActive == true) return
        stopRta()

        val inMin = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(1024)
        val outMin = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(1024)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                inMin * 2,
            )
        }.getOrNull() ?: return

        val audioTrack = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(outMin * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()
        }.getOrNull()

        if (recorder.state != AudioRecord.STATE_INITIALIZED || audioTrack == null || audioTrack.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { recorder.release() }
            runCatching { audioTrack?.release() }
            return
        }

        val reverb = runCatching {
            PresetReverb(0, audioTrack.audioSessionId).apply {
                preset = PresetReverb.PRESET_MEDIUMROOM
                enabled = micReverbPercent > 5
            }
        }.getOrNull()

        _isMicActive.value = true
        _howlingWarning.value = false

        liveMicJob = scope.launch {
            val buffer = ShortArray(512)
            // Búfer circular de eco (~180 ms)
            val delaySamples = (sampleRate * 0.18).toInt()
            val delayBuf = DoubleArray(delaySamples)
            var delayIdx = 0
            var hotBlocks = 0
            var autoAttenuation = 1.0

            runCatching {
                recorder.startRecording()
                audioTrack.play()
            }

            try {
                while (isActive) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read <= 0) continue

                    runCatching {
                        reverb?.enabled = micReverbPercent > 5
                    }

                    val gain = (micVolumePercent / 100.0) * 1.45 * autoAttenuation
                    val echoMix = (micEchoPercent / 100.0) * 0.55

                    var sqSum = 0.0
                    for (i in 0 until read) {
                        val dry = (buffer[i] / 32768.0) * gain
                        val delayed = delayBuf[delayIdx]
                        val wet = dry + delayed * echoMix
                        delayBuf[delayIdx] = dry + delayed * (echoMix * 0.45)
                        delayIdx = (delayIdx + 1) % delaySamples

                        val clipped = wet.coerceIn(-0.95, 0.95)
                        sqSum += clipped * clipped
                        buffer[i] = (clipped * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
                    }

                    val rms = sqrt(sqSum / read)
                    if (rms > 0.72) {
                        hotBlocks++
                        if (hotBlocks >= 4) {
                            _howlingWarning.value = true
                            // Baja suavemente la ganancia para cortar el pitido de acople
                            autoAttenuation = max(0.35, autoAttenuation * 0.85)
                        }
                    } else {
                        hotBlocks = max(0, hotBlocks - 1)
                        if (hotBlocks == 0) {
                            _howlingWarning.value = false
                            autoAttenuation = min(1.0, autoAttenuation + 0.02)
                        }
                    }

                    audioTrack.write(buffer, 0, read)
                }
            } finally {
                runCatching { reverb?.release() }
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                runCatching { audioTrack.stop() }
                runCatching { audioTrack.release() }
                _isMicActive.value = false
                _howlingWarning.value = false
            }
        }
    }

    fun stopLiveMic() {
        liveMicJob?.cancel()
        liveMicJob = null
        _isMicActive.value = false
        _howlingWarning.value = false
    }

    fun releaseAll() {
        stopRta()
        stopLiveMic()
    }
}
