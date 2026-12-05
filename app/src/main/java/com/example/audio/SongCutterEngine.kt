package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.example.model.SongCutterResult
import com.example.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.abs

/**
 * Motor para Recortar canción (Pantalla 49):
 * - Extrae la envolvente de forma de onda real del archivo
 * - Recorta [startMs, endMs] creando "<Título> (recorte).m4a" en Music/RETUMBERO/
 *   sin tocar ni borrar el archivo original.
 */
@OptIn(UnstableApi::class)
class SongCutterEngine(private val context: Context) {

    suspend fun extractWaveformBars(uri: Uri, barCount: Int = 64): List<Float> = withContext(Dispatchers.IO) {
        val bars = FloatArray(barCount) { 0.25f }
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var durationUs = 0L
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    durationUs = if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                        fmt.getLong(MediaFormat.KEY_DURATION)
                    } else 0L
                    break
                }
            }
            if (audioTrackIndex < 0) return@withContext bars.toList()
            extractor.selectTrack(audioTrackIndex)

            val safeDur = durationUs.coerceAtLeast(1_000_000L)
            val stepUs = safeDur / barCount
            val sampleBuf = java.nio.ByteBuffer.allocate(4096)

            for (barIdx in 0 until barCount) {
                val targetUs = barIdx * stepUs
                extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                val readBytes = extractor.readSampleData(sampleBuf, 0)
                if (readBytes > 16) {
                    var sum = 0.0
                    val count = minOf(readBytes, 512)
                    for (j in 0 until count step 2) {
                        val b0 = sampleBuf.get(j).toInt() and 0xFF
                        val b1 = sampleBuf.get(j + 1).toInt()
                        val sample = (b1 shl 8) or b0
                        sum += abs(sample.toDouble())
                    }
                    val avgNorm = (sum / (count / 2) / 18000.0).toFloat()
                    bars[barIdx] = avgNorm.coerceIn(0.14f, 1.0f)
                }
                sampleBuf.clear()
            }
        } catch (_: Throwable) {
            // Mantiene forma de onda suave si el contenedor no permite lectura directa por seek
        } finally {
            runCatching { extractor.release() }
        }
        bars.toList()
    }

    suspend fun trimAndSaveNewSong(
        track: Track,
        startMs: Long,
        endMs: Long,
    ): SongCutterResult = withContext(Dispatchers.Main) {
        if (endMs <= startMs + 500L) {
            return@withContext SongCutterResult(
                success = false,
                message = "Selecciona un tramo de al menos 1 segundo para recortar.",
            )
        }

        val cleanTitle = track.title.replace(Regex("[^A-Za-z0-9áéíóúÁÉÍÓÚñÑ _-]"), "").trim()
            .ifBlank { "Canción" }
        val outputBaseTitle = "$cleanTitle (recorte)"
        val tempOutFile = File(context.cacheDir, "cut_${System.currentTimeMillis()}.m4a")
        if (tempOutFile.exists()) tempOutFile.delete()

        val clipping = MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(startMs.coerceAtLeast(0L))
            .setEndPositionMs(endMs.coerceAtLeast(startMs + 500L))
            .build()

        val clippedMediaItem = MediaItem.Builder()
            .setUri(track.contentUri)
            .setClippingConfiguration(clipping)
            .build()

        val editedItem = EditedMediaItem.Builder(clippedMediaItem).build()

        val exportSuccess = suspendCancellableCoroutine<Result<Unit>> { cont ->
            val transformer = Transformer.Builder(context)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) cont.resume(Result.success(Unit))
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        if (cont.isActive) cont.resume(Result.failure(exportException))
                    }
                })
                .build()

            transformer.start(editedItem, tempOutFile.absolutePath)
            cont.invokeOnCancellation {
                runCatching { transformer.cancel() }
            }
        }

        if (exportSuccess.isFailure || !tempOutFile.exists() || tempOutFile.length() == 0L) {
            runCatching { tempOutFile.delete() }
            return@withContext SongCutterResult(
                success = false,
                message = "No se pudo recortar este formato de archivo.",
            )
        }

        // Publicar en Music/RETUMBERO/ mediante MediaStore sin tocar el archivo original
        val savedUri = withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.TITLE, outputBaseTitle)
                    put(MediaStore.Audio.Media.DISPLAY_NAME, "$outputBaseTitle.m4a")
                    put(MediaStore.Audio.Media.ARTIST, track.artist)
                    put(MediaStore.Audio.Media.ALBUM, track.album)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                    put(MediaStore.Audio.Media.IS_MUSIC, 1)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/RETUMBERO")
                        put(MediaStore.Audio.Media.IS_PENDING, 1)
                    }
                }
                val itemUri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching null
                resolver.openOutputStream(itemUri)?.use { out ->
                    tempOutFile.inputStream().use { input -> input.copyTo(out) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val done = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
                    resolver.update(itemUri, done, null, null)
                }
                itemUri
            }.getOrNull()
        }
        runCatching { tempOutFile.delete() }

        if (savedUri != null) {
            SongCutterResult(
                success = true,
                message = "Guardado como «$outputBaseTitle.m4a» en Música/RETUMBERO.",
                outputUri = savedUri,
            )
        } else {
            SongCutterResult(
                success = false,
                message = "Error al guardar el recorte en la carpeta Música/RETUMBERO.",
            )
        }
    }
}
