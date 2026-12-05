package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.model.Track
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
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.nio.ByteOrder
import kotlin.math.abs

enum class ToneSaveAction {
    SAVE_ONLY,
    SET_RINGTONE,
    SET_NOTIFICATION,
}

data class ToneSaveResult(
    val success: Boolean,
    val message: String,
    val savedUri: Uri? = null,
    val needsWriteSettingsPermission: Boolean = false,
)

/**
 * Decodes local audio waveforms, previews trimmed slices, writes clean PCM WAV ringtones
 * into /Ringtones/RETUMBERO/ via MediaStore, and sets default Ringtone / Notification.
 */
class RingtoneMakerEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var previewPlayer: ExoPlayer? = null
    private var previewStopJob: Job? = null

    private val _isPreviewPlaying = MutableStateFlow(false)
    val isPreviewPlaying: StateFlow<Boolean> = _isPreviewPlaying.asStateFlow()

    suspend fun extractWaveform(uri: Uri, barCount: Int = 64): List<Float> = withContext(Dispatchers.IO) {
        val peaks = FloatArray(barCount)
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            val trackIdx = findAudioTrackIndex(extractor)
            if (trackIdx < 0) return@withContext defaultFallbackWaveform(barCount)

            extractor.selectTrack(trackIdx)
            val format = extractor.getTrackFormat(trackIdx)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext defaultFallbackWaveform(barCount)
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1L)
            } else {
                180_000_000L
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            // Sample across barCount positions quickly using seekTo!
            val stepUs = (durationUs / barCount).coerceAtLeast(100_000L)
            for (bar in 0 until barCount) {
                val targetUs = (bar * stepUs).coerceAtMost(durationUs - 1L)
                extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                codec.flush()

                var maxAmp = 0f
                var framesDecoded = 0
                var inputDone = false

                while (framesDecoded < 3) {
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(8_000L)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                val read = extractor.readSampleData(inBuf, 0)
                                if (read < 0) {
                                    codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 8_000L)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            while (shortBuf.hasRemaining()) {
                                val amp = abs(shortBuf.get().toInt()) / 32768f
                                if (amp > maxAmp) maxAmp = amp
                            }
                            framesDecoded++
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                    } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (inputDone) break
                    }
                }
                peaks[bar] = maxAmp.coerceIn(0.12f, 1f)
            }

            val maxPeak = peaks.maxOrNull()?.coerceAtLeast(0.1f) ?: 1f
            peaks.map { (it / maxPeak).coerceIn(0.12f, 1f) }
        } catch (_: Exception) {
            defaultFallbackWaveform(barCount)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    fun togglePreview(uri: Uri, startMs: Long, endMs: Long) {
        if (_isPreviewPlaying.value) {
            stopPreview()
            return
        }
        val safeStart = startMs.coerceAtLeast(0L)
        val safeEnd = endMs.coerceAtLeast(safeStart + 1000L)

        val player = previewPlayer ?: ExoPlayer.Builder(context).build().also {
            previewPlayer = it
            it.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _isPreviewPlaying.value = isPlaying
                }
            })
        }

        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.seekTo(safeStart)
        player.play()
        _isPreviewPlaying.value = true

        previewStopJob?.cancel()
        previewStopJob = scope.launch {
            while (isActive && (player.isPlaying || player.playWhenReady)) {
                if (player.currentPosition >= safeEnd) {
                    stopPreview()
                    break
                }
                delay(100L)
            }
        }
    }

    fun stopPreview() {
        previewStopJob?.cancel()
        previewStopJob = null
        previewPlayer?.pause()
        _isPreviewPlaying.value = false
    }

    fun releasePreview() {
        stopPreview()
        previewPlayer?.release()
        previewPlayer = null
    }

    suspend fun trimAndSaveTone(
        track: Track,
        startMs: Long,
        endMs: Long,
        action: ToneSaveAction,
    ): ToneSaveResult = withContext(Dispatchers.IO) {
        if (action != ToneSaveAction.SAVE_ONLY && !Settings.System.canWrite(context)) {
            return@withContext ToneSaveResult(
                success = false,
                message = "Se necesita permiso para modificar ajustes del sistema.",
                needsWriteSettingsPermission = true,
            )
        }

        val safeStartMs = startMs.coerceAtLeast(0L)
        val safeEndMs = endMs.coerceAtLeast(safeStartMs + 1000L)
        val decoded = decodePcmSlice(track.contentUri, safeStartMs * 1000L, safeEndMs * 1000L)
            ?: return@withContext ToneSaveResult(
                success = false,
                message = "No se pudo decodificar este archivo de audio.",
            )

        val cleanTitle = track.title
            .replace(Regex("[^a-zA-Z0-9áéíóúÁÉÍÓÚñÑ _-]"), "")
            .trim()
            .ifBlank { "Tono_Retumbero" }
        val fileName = "${cleanTitle}_${safeStartMs / 1000}s_${System.currentTimeMillis() % 10000}.wav"

        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Audio.Media.TITLE, "$cleanTitle (Retumbero)")
            put(MediaStore.Audio.Media.ARTIST, track.artist)
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
            put(MediaStore.Audio.Media.IS_RINGTONE, 1)
            put(MediaStore.Audio.Media.IS_NOTIFICATION, 1)
            put(MediaStore.Audio.Media.IS_ALARM, 1)
            put(MediaStore.Audio.Media.IS_MUSIC, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_RINGTONES}/RETUMBERO")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_RINGTONES),
                    "RETUMBERO",
                )
                dir.mkdirs()
                put(MediaStore.Audio.Media.DATA, File(dir, fileName).absolutePath)
            }
        }

        val collectionUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val itemUri = resolver.insert(collectionUri, values)
            ?: return@withContext ToneSaveResult(
                success = false,
                message = "No se pudo crear el archivo en /Ringtones/RETUMBERO/.",
            )

        val writeOk = runCatching {
            resolver.openOutputStream(itemUri)?.use { out ->
                writeWavFile(out, decoded.pcmBytes, decoded.sampleRate, decoded.channels)
            } ?: error("OutputStream nulo")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
                resolver.update(itemUri, done, null, null)
            }
            true
        }.getOrElse {
            runCatching { resolver.delete(itemUri, null, null) }
            false
        }

        if (!writeOk) {
            return@withContext ToneSaveResult(
                success = false,
                message = "Error al guardar el tono en el almacenamiento.",
            )
        }

        return@withContext when (action) {
            ToneSaveAction.SAVE_ONLY -> ToneSaveResult(
                success = true,
                message = "Tono guardado en /Ringtones/RETUMBERO/$fileName",
                savedUri = itemUri,
            )
            ToneSaveAction.SET_RINGTONE -> {
                val setOk = runCatching {
                    RingtoneManager.setActualDefaultRingtoneUri(
                        context,
                        RingtoneManager.TYPE_RINGTONE,
                        itemUri,
                    )
                    true
                }.getOrDefault(false)
                ToneSaveResult(
                    success = setOk,
                    message = if (setOk) "Establecido como tono de llamada." else "Guardado, pero no se pudo asignar como tono.",
                    savedUri = itemUri,
                )
            }
            ToneSaveAction.SET_NOTIFICATION -> {
                val setOk = runCatching {
                    RingtoneManager.setActualDefaultRingtoneUri(
                        context,
                        RingtoneManager.TYPE_NOTIFICATION,
                        itemUri,
                    )
                    true
                }.getOrDefault(false)
                ToneSaveResult(
                    success = setOk,
                    message = if (setOk) "Establecido como tono de notificación." else "Guardado, pero no se pudo asignar como notificación.",
                    savedUri = itemUri,
                )
            }
        }
    }

    private data class DecodedPcm(
        val pcmBytes: ByteArray,
        val sampleRate: Int,
        val channels: Int,
    )

    private fun decodePcmSlice(uri: Uri, startUs: Long, endUs: Long): DecodedPcm? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        val outStream = ByteArrayOutputStream()
        return try {
            extractor.setDataSource(context, uri, null)
            val trackIdx = findAudioTrackIndex(extractor)
            if (trackIdx < 0) return null

            extractor.selectTrack(trackIdx)
            val format = extractor.getTrackFormat(trackIdx)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var loopSafety = 0

            while (!outputDone && loopSafety++ < 30_000) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            val sampleTime = extractor.sampleTime
                            if (sampleSize < 0 || sampleTime > endUs + 200_000L) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0 && info.presentationTimeUs >= startUs) {
                            if (info.presentationTimeUs <= endUs) {
                                val chunk = ByteArray(info.size)
                                outBuf.position(info.offset)
                                outBuf.get(chunk)
                                outStream.write(chunk)
                            } else {
                                outputDone = true
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            val bytes = outStream.toByteArray()
            if (bytes.isEmpty()) null else DecodedPcm(bytes, sampleRate, channels)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun writeWavFile(out: OutputStream, pcmData: ByteArray, sampleRate: Int, channels: Int) {
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val totalDataLen = pcmData.size + 36
        val header = ByteArray(44)

        fun writeIntLE(offset: Int, v: Int) {
            header[offset] = (v and 0xFF).toByte()
            header[offset + 1] = ((v shr 8) and 0xFF).toByte()
            header[offset + 2] = ((v shr 16) and 0xFF).toByte()
            header[offset + 3] = ((v shr 24) and 0xFF).toByte()
        }

        fun writeShortLE(offset: Int, v: Int) {
            header[offset] = (v and 0xFF).toByte()
            header[offset + 1] = ((v shr 8) and 0xFF).toByte()
        }

        "RIFF".toByteArray().copyInto(header, 0)
        writeIntLE(4, totalDataLen)
        "WAVEfmt ".toByteArray().copyInto(header, 8)
        writeIntLE(16, 16)
        writeShortLE(20, 1) // PCM
        writeShortLE(22, channels)
        writeIntLE(24, sampleRate)
        writeIntLE(28, byteRate)
        writeShortLE(32, blockAlign)
        writeShortLE(34, bitsPerSample)
        "data".toByteArray().copyInto(header, 36)
        writeIntLE(40, pcmData.size)

        out.write(header)
        out.write(pcmData)
    }

    private fun findAudioTrackIndex(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
            if (mime?.startsWith("audio/") == true) return i
        }
        return -1
    }

    private fun defaultFallbackWaveform(barCount: Int): List<Float> {
        return List(barCount) { idx ->
            val wave = kotlin.math.sin(idx * 0.35) * 0.32 + kotlin.math.cos(idx * 0.14) * 0.28 + 0.52
            wave.toFloat().coerceIn(0.15f, 1.0f)
        }
    }
}
