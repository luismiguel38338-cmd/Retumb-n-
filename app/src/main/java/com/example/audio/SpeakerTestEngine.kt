package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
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
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

enum class SpeakerChannelMode(val label: String) {
    BOTH("Ambas"),
    LEFT("Izquierda"),
    RIGHT("Derecha"),
}

/**
 * Real-time phase-continuous sine wave & bass sweep AudioTrack generator for Speaker Test.
 * Starts at a safe low gain (0.18f) to protect car speakers & amplifiers.
 */
class SpeakerTestEngine(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile private var targetFrequencyHz: Float = 40f
    @Volatile private var channelMode: SpeakerChannelMode = SpeakerChannelMode.BOTH
    @Volatile private var safeGain: Float = 0.18f
    @Volatile private var isRunning = false

    private var toneJob: Job? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _outputLevelDb = MutableStateFlow(-35f)
    val outputLevelDb: StateFlow<Float> = _outputLevelDb.asStateFlow()

    fun setFrequency(freqHz: Float) {
        targetFrequencyHz = freqHz.coerceIn(20f, 2000f)
    }

    fun setChannelMode(mode: SpeakerChannelMode) {
        channelMode = mode
    }

    fun start(freqHz: Float, mode: SpeakerChannelMode) {
        targetFrequencyHz = freqHz.coerceIn(20f, 2000f)
        channelMode = mode
        if (isRunning) return

        // Safety: cap initial hardware volume gently if user left phone at 100%
        runCatching {
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val safeCap = (maxVol * 0.45f).toInt().coerceAtLeast(1)
            if (curVol > safeCap) {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, safeCap, 0)
            }
        }

        isRunning = true
        _isPlaying.value = true

        toneJob = scope.launch {
            val sampleRate = 48000
            val bufferFrames = 1024
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(bufferFrames * 4)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBufBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val pcm = ShortArray(bufferFrames * 2)
            var phase = 0.0
            var smoothedFreq = targetFrequencyHz.toDouble()
            var rampEnv = 0.0

            runCatching { track.play() }

            try {
                while (isActive && isRunning) {
                    val goalFreq = targetFrequencyHz.toDouble()
                    val leftGain = if (channelMode == SpeakerChannelMode.RIGHT) 0.0 else 1.0
                    val rightGain = if (channelMode == SpeakerChannelMode.LEFT) 0.0 else 1.0
                    var sumSq = 0.0

                    for (i in 0 until bufferFrames) {
                        smoothedFreq += (goalFreq - smoothedFreq) * 0.0025
                        rampEnv += (1.0 - rampEnv) * 0.004
                        val sample = sin(phase) * safeGain.toDouble() * rampEnv
                        phase += 2.0 * PI * smoothedFreq / sampleRate
                        if (phase > 2.0 * PI) phase -= 2.0 * PI

                        val l = (sample * leftGain * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
                        val r = (sample * rightGain * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
                        pcm[i * 2] = l
                        pcm[i * 2 + 1] = r
                        sumSq += sample * sample
                    }

                    val rms = sqrt(sumSq / bufferFrames).coerceAtLeast(1e-5)
                    val sysVol = readSystemVolumeFraction()
                    val db = (20.0 * log10(rms * sysVol.coerceAtLeast(0.15f))).toFloat().coerceIn(-35f, -5f)
                    _outputLevelDb.value = db

                    track.write(pcm, 0, pcm.size)
                }
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.release()
                }
                _outputLevelDb.value = -35f
                _isPlaying.value = false
            }
        }
    }

    fun stop() {
        isRunning = false
        toneJob?.cancel()
        toneJob = null
        _isPlaying.value = false
        _outputLevelDb.value = -35f
    }

    private fun readSystemVolumeFraction(): Float {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (cur.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)
    }
}
