package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.example.model.ConvertFormat
import com.example.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.resume

data class ConvertResult(
    val success: Boolean,
    val message: String,
    val outputPath: String? = null,
)

@UnstableApi
class AudioConverterEngine(private val context: Context) {

    fun estimateOutputSizeMb(durationMs: Long, format: ConvertFormat, bitrateKbps: Int): Float {
        val sec = (durationMs / 1000f).coerceAtLeast(1f)
        return when (format) {
            ConvertFormat.WAV -> (sec * 176_400f) / (1024f * 1024f) // 44.1kHz stereo 16-bit
            ConvertFormat.MP3, ConvertFormat.AAC, ConvertFormat.OGG -> {
                ((bitrateKbps * 1000f / 8f) * sec) / (1024f * 1024f)
            }
        }
    }

    suspend fun convertTrackOffline(
        track: Track,
        targetFormat: ConvertFormat,
        bitrateKbps: Int,
    ): ConvertResult = withContext(Dispatchers.IO) {
        val safeName = track.title.replace(Regex("[^a-zA-Z0-9áéíóúÁÉÍÓÚñÑ _-]"), "").trim()
            .ifBlank { "pista" }
            .take(36)

        val tempDir = File(context.cacheDir, "convert_tmp").apply { mkdirs() }
        var effectiveFormat = targetFormat
        var actualExt = targetFormat.extension
        var actualMime = targetFormat.mimeType

        // Check device codec support for MP3 / OGG; fallback cleanly to high-compatibility AAC if missing
        if (targetFormat == ConvertFormat.MP3 && !hasEncoderForMime(MimeTypes.AUDIO_MPEG)) {
            effectiveFormat = ConvertFormat.AAC
            actualExt = "m4a"
            actualMime = "audio/mp4"
        } else if (targetFormat == ConvertFormat.OGG && !hasEncoderForMime(MimeTypes.AUDIO_OPUS)) {
            effectiveFormat = ConvertFormat.AAC
            actualExt = "m4a"
            actualMime = "audio/mp4"
        }

        val outFile = File(tempDir, "${safeName}_${System.currentTimeMillis()}.$actualExt")

        val ok = when (effectiveFormat) {
            ConvertFormat.WAV -> decodeToWavFile(track.contentUri, outFile)
            ConvertFormat.AAC -> transcodeWithMedia3Transformer(track.contentUri, outFile, MimeTypes.AUDIO_AAC)
            ConvertFormat.MP3 -> transcodeWithMedia3Transformer(track.contentUri, outFile, MimeTypes.AUDIO_MPEG)
            ConvertFormat.OGG -> transcodeWithMedia3Transformer(track.contentUri, outFile, MimeTypes.AUDIO_OPUS)
        }

        if (!ok || !outFile.exists() || outFile.length() < 512L) {
            runCatching { outFile.delete() }
            return@withContext ConvertResult(
                success = false,
                message = "No se pudo convertir este archivo en el dispositivo.",
            )
        }

        val displayFileName = "${safeName}_${bitrateKbps}kbps.$actualExt"
        val savedUri = publishToMusicRetumbero(outFile, displayFileName, actualMime, track)
        runCatching { outFile.delete() }

        if (savedUri != null) {
            val note = if (effectiveFormat != targetFormat) {
                "Tu teléfono no incluye codificador ${targetFormat.label}; se guardó en M4A (AAC) de alta compatibilidad en /Music/RETUMBERO/$displayFileName"
            } else {
                "Convertido y guardado en /Music/RETUMBERO/$displayFileName"
            }
            ConvertResult(success = true, message = note, outputPath = "/Music/RETUMBERO/$displayFileName")
        } else {
            ConvertResult(success = false, message = "Error al guardar en /Music/RETUMBERO/")
        }
    }

    private fun hasEncoderForMime(mime: String): Boolean {
        val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        return list.codecInfos.any { info ->
            info.isEncoder && info.supportedTypes.any { it.equals(mime, ignoreCase = true) }
        }
    }

    private suspend fun transcodeWithMedia3Transformer(
        sourceUri: Uri,
        outputFile: File,
        audioMimeType: String,
    ): Boolean = withContext(Dispatchers.Main.immediate) {
        suspendCancellableCoroutine { cont ->
            val listener = object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    if (cont.isActive) cont.resume(true)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException,
                ) {
                    if (cont.isActive) cont.resume(false)
                }
            }
            val transformer = runCatching {
                Transformer.Builder(context)
                    .setAudioMimeType(audioMimeType)
                    .addListener(listener)
                    .build()
            }.getOrNull()

            if (transformer == null) {
                if (cont.isActive) cont.resume(false)
                return@suspendCancellableCoroutine
            }

            cont.invokeOnCancellation {
                runCatching { transformer.cancel() }
            }

            runCatching {
                transformer.start(MediaItem.fromUri(sourceUri), outputFile.absolutePath)
            }.onFailure {
                if (cont.isActive) cont.resume(false)
            }
        }
    }

    private fun decodeToWavFile(uri: Uri, outFile: File): Boolean {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        val pcmStream = ByteArrayOutputStream()
        return try {
            extractor.setDataSource(context, uri, null)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = fmt
                    break
                }
            }
            if (trackIndex < 0 || format == null) return false

            extractor.selectTrack(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return false
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var sawIn = false
            var sawOut = false
            while (!sawOut) {
                if (!sawIn) {
                    val inIdx = codec.dequeueInputBuffer(8_000L)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        if (buf != null) {
                            val sz = extractor.readSampleData(buf, 0)
                            if (sz < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawIn = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sz, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 8_000L)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val outFmt = codec.outputFormat
                    if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }
                    if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                } else if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        val chunk = ByteArray(info.size)
                        outBuf.position(info.offset)
                        outBuf.get(chunk)
                        pcmStream.write(chunk)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) sawOut = true
                }
            }

            val pcm = pcmStream.toByteArray()
            if (pcm.isEmpty()) return false
            FileOutputStream(outFile).use { fos ->
                fos.write(createWavHeader(pcm.size, sampleRate, channels))
                fos.write(pcm)
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun createWavHeader(pcmBytes: Int, sampleRate: Int, channels: Int): ByteArray {
        val totalDataLen = pcmBytes + 36
        val byteRate = sampleRate * channels * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(totalDataLen)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1.toShort())
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort((channels * 2).toShort())
        header.putShort(16.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(pcmBytes)
        return header.array()
    }

    private fun publishToMusicRetumbero(
        sourceFile: File,
        displayName: String,
        mimeType: String,
        track: Track,
    ): Uri? {
        val resolver = context.contentResolver
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Audio.Media.TITLE, "${track.title} (Convertida)")
                put(MediaStore.Audio.Media.ARTIST, track.artist)
                put(MediaStore.Audio.Media.ALBUM, track.album)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/RETUMBERO")
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            }.getOrNull()
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                "RETUMBERO",
            ).apply { mkdirs() }
            val dest = File(dir, displayName)
            runCatching {
                FileInputStream(sourceFile).use { input ->
                    FileOutputStream(dest).use { out -> input.copyTo(out) }
                }
                Uri.fromFile(dest)
            }.getOrNull()
        }
    }
}
