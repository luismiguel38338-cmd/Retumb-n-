package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot
import kotlin.math.ln

data class PartyVisualizerFrame(
    val bassEnergy: Float = 0f,
    val spectrum: FloatArray = FloatArray(36),
    val usingAndroidVisualizer: Boolean = false,
)

/**
 * Wraps Android's android.media.audiofx.Visualizer on the active ExoPlayer audioSessionId.
 * Falls back cleanly to PCM spectrum data when RECORD_AUDIO is not granted or hardware Visualizer is unavailable.
 */
class SessionVisualizerMonitor(private val context: Context) {

    private var visualizer: Visualizer? = null
    private val _frame = MutableStateFlow(PartyVisualizerFrame())
    val frame: StateFlow<PartyVisualizerFrame> = _frame.asStateFlow()

    fun start(audioSessionId: Int) {
        stop()
        if (audioSessionId <= 0) return

        val hasRecordAudio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasRecordAudio) {
            _frame.value = PartyVisualizerFrame(usingAndroidVisualizer = false)
            return
        }

        runCatching {
            val maxRate = Visualizer.getMaxCaptureRate()
            val captureRange = Visualizer.getCaptureSizeRange()
            val targetSize = 1024.coerceIn(captureRange[0], captureRange[1])

            val vis = Visualizer(audioSessionId).apply {
                captureSize = targetSize
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int,
                        ) = Unit

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int,
                        ) {
                            if (fft == null || fft.size < 8) return
                            processFftBytes(fft)
                        }
                    },
                    maxRate / 2,
                    false,
                    true,
                )
                enabled = true
            }
            visualizer = vis
            _frame.value = _frame.value.copy(usingAndroidVisualizer = true)
        }.onFailure {
            _frame.value = PartyVisualizerFrame(usingAndroidVisualizer = false)
        }
    }

    private fun processFftBytes(fft: ByteArray) {
        val bins = 36
        val out = FloatArray(bins)
        val totalPairs = (fft.size / 2).coerceAtLeast(1)

        // Sub-bass & bass energy from lowest FFT bins (bins 1..8)
        var bassSum = 0f
        val bassCount = minOf(8, totalPairs - 1).coerceAtLeast(1)
        for (k in 1..bassCount) {
            val re = fft[2 * k].toFloat()
            val im = fft[2 * k + 1].toFloat()
            val mag = hypot(re, im)
            bassSum += (ln(1f + mag * 0.25f) / 3.8f).coerceIn(0f, 1f)
        }
        val bassEnergy = (bassSum / bassCount).coerceIn(0f, 1f)

        for (i in 0 until bins) {
            val k = 1 + ((i.toFloat() / bins) * (totalPairs - 2)).toInt().coerceIn(0, totalPairs - 2)
            val re = fft[2 * k].toFloat()
            val im = fft[2 * k + 1].toFloat()
            val mag = hypot(re, im)
            out[i] = (ln(1f + mag * 0.3f) / 3.8f).coerceIn(0.05f, 1f)
        }

        _frame.value = PartyVisualizerFrame(
            bassEnergy = bassEnergy,
            spectrum = out,
            usingAndroidVisualizer = true,
        )
    }

    fun stop() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
    }
}
