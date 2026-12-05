package com.example.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.example.model.VoiceRecordingItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class VoiceRecorderEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var recorder: MediaRecorder? = null
    private var currentOutputFile: File? = null
    private var recordStartMs: Long = 0L
    private var monitorJob: Job? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    private val _waveformBars = MutableStateFlow(List(28) { 0.1f })
    val waveformBars: StateFlow<List<Float>> = _waveformBars.asStateFlow()

    fun startRecording(): Boolean {
        if (_isRecording.value) return true
        val dir = File(context.filesDir, "recordings").apply { mkdirs() }
        val file = File(dir, "nota_voz_${System.currentTimeMillis()}.m4a")
        return runCatching {
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioEncodingBitRate(128_000)
            rec.setAudioSamplingRate(44_100)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()

            recorder = rec
            currentOutputFile = file
            recordStartMs = System.currentTimeMillis()
            _elapsedMs.value = 0L
            _isRecording.value = true
            startMonitorLoop()
            true
        }.getOrElse {
            runCatching { file.delete() }
            cleanupRecorder()
            false
        }
    }

    fun stopRecording(existingCount: Int): VoiceRecordingItem? {
        if (!_isRecording.value) return null
        monitorJob?.cancel()
        val duration = (System.currentTimeMillis() - recordStartMs).coerceAtLeast(500L)
        val file = currentOutputFile
        runCatching { recorder?.stop() }
        cleanupRecorder()
        _isRecording.value = false
        _waveformBars.value = List(28) { 0.1f }

        if (file == null || !file.exists() || file.length() < 512L) {
            runCatching { file?.delete() }
            return null
        }

        val index = existingCount + 1
        return VoiceRecordingItem(
            id = UUID.randomUUID().toString(),
            title = "Idea vocal $index",
            filePath = file.absolutePath,
            durationMs = duration,
            createdAtMs = System.currentTimeMillis(),
        )
    }

    fun deleteRecordingFile(item: VoiceRecordingItem) {
        runCatching {
            val f = File(item.filePath)
            if (f.exists()) f.delete()
        }
    }

    fun release() {
        monitorJob?.cancel()
        if (_isRecording.value) {
            runCatching { recorder?.stop() }
        }
        cleanupRecorder()
        _isRecording.value = false
    }

    private fun startMonitorLoop() {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            while (isActive && _isRecording.value) {
                _elapsedMs.value = System.currentTimeMillis() - recordStartMs
                val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                val normalized = (amp.toFloat() / 24000f).coerceIn(0.08f, 1.0f)
                val prev = _waveformBars.value
                _waveformBars.value = prev.drop(1) + normalized
                delay(65L)
            }
        }
    }

    private fun cleanupRecorder() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
        currentOutputFile = null
    }
}
