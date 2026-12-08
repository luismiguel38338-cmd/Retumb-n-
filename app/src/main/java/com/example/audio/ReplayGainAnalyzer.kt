package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.sqrt

class ReplayGainAnalyzer(private val context: Context) {

    /**
     * Decodes a representative slice of a local audio track to PCM and computes a ReplayGain-like
     * linear multiplier targeting an even perceived loudness level (~ -14 dBFS RMS).
     */
    suspend fun analyzeTrackLinearGain(uri: Uri): Float = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFmt = extractor.getTrackFormat(i)
                val mime = trackFmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFmt
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return@withContext 1.0f

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext 1.0f
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }
            // Jump ~20% into the track to skip quiet intros
            if (durationUs > 15_000_000L) {
                extractor.seekTo(durationUs / 5L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            var isFloatPcm = format.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                format.getInteger(MediaFormat.KEY_PCM_ENCODING) == android.media.AudioFormat.ENCODING_PCM_FLOAT
            val info = MediaCodec.BufferInfo()
            var sumSq = 0.0
            var sampleCount = 0L
            val maxSamplesToAnalyze = 44100L * 8L // up to ~4s stereo / 8s mono
            var sawInputEos = false
            var sawOutputEos = false

            while (!sawOutputEos && sampleCount < maxSamplesToAnalyze) {
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(5_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val readSize = extractor.readSampleData(inBuf, 0)
                            if (readSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawInputEos = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, readSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 5_000L)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val outFmt = codec.outputFormat
                    isFloatPcm = outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                        outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING) == android.media.AudioFormat.ENCODING_PCM_FLOAT
                } else if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val ordered = outBuf.order(ByteOrder.LITTLE_ENDIAN)
                        if (isFloatPcm) {
                            val floatBuf = ordered.asFloatBuffer()
                            while (floatBuf.hasRemaining() && sampleCount < maxSamplesToAnalyze) {
                                val s = floatBuf.get().toDouble().coerceIn(-1.0, 1.0)
                                sumSq += s * s
                                sampleCount++
                            }
                        } else {
                            val shortBuf = ordered.asShortBuffer()
                            while (shortBuf.hasRemaining() && sampleCount < maxSamplesToAnalyze) {
                                val s = shortBuf.get().toDouble() / 32768.0
                                sumSq += s * s
                                sampleCount++
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        sawOutputEos = true
                    }
                }
            }

            if (sampleCount < 1000L) return@withContext 1.0f
            val rms = sqrt(sumSq / sampleCount.toDouble()).coerceAtLeast(0.01)
            val targetRms = 0.19 // ~ -14.4 dBFS balanced loudness target
            (targetRms / rms).toFloat().coerceIn(0.45f, 1.95f)
        } catch (_: Exception) {
            1.0f
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
