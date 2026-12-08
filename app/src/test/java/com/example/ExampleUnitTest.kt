package com.example

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.example.audio.BiquadFilter
import com.example.audio.HeadsetTapAction
import com.example.audio.PlaybackController
import com.example.audio.RetumberoAudioProcessor
import com.example.audio.classifyHeadsetTapCount
import com.example.audio.computeRta31AdviceAndCurve
import com.example.model.AppSettings
import com.example.model.AudioBufferMode
import com.example.model.BassEngineState
import com.example.model.DspPresetShareBundle
import com.example.model.EQ_FREQUENCIES_HZ
import com.example.model.EQ_MAX_DB
import com.example.model.EQ_MIN_DB
import com.example.model.EQ_PRO_BAND_LABELS
import com.example.model.EQ_PRO_FREQUENCIES_HZ
import com.example.model.EQ_PRO_FREQUENCIES_HZ_DOUBLE
import com.example.model.EqPreset
import com.example.model.EqualizerState
import com.example.model.LiveProcessorState
import com.example.model.PlaybackResumeSnapshot
import com.example.model.SleepTimerOption
import com.example.model.SortOption
import com.example.model.SoundEffectsState
import com.example.model.applySingleLiveKnobTo10Bands
import com.example.model.computeMiniEqBandsFrom10
import com.example.model.downsample31To10
import com.example.model.extract5KnobsFrom10Bands
import com.example.model.interpolate10To31
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

class ExampleUnitTest {
    @Test
    fun all_presets_and_31_iso_bands_match_specification() {
        assertEquals(10, EQ_FREQUENCIES_HZ.size)
        assertEquals(31, EQ_PRO_FREQUENCIES_HZ.size)
        assertEquals(31, EQ_PRO_FREQUENCIES_HZ_DOUBLE.size)
        assertEquals(31, EQ_PRO_BAND_LABELS.size)
        assertEquals(20.0, EQ_PRO_FREQUENCIES_HZ_DOUBLE.first(), 0.001)
        assertEquals(31.5, EQ_PRO_FREQUENCIES_HZ_DOUBLE[2], 0.001)
        assertEquals(20000.0, EQ_PRO_FREQUENCIES_HZ_DOUBLE.last(), 0.001)
        assertEquals(-8f, EQ_MIN_DB, 0.001f)
        assertEquals(8f, EQ_MAX_DB, 0.001f)

        val expectedLabels = listOf(
            "Plano",
            "Bajo",
            "Musicólogo",
            "Bachata",
            "Dembow",
            "Merengue",
            "Salsa",
            "Perico Ripiao",
            "Reguetón",
            "Balada",
            "Rock",
            "Jazz",
            "Clásica",
            "Personalizado",
        )
        assertEquals(expectedLabels, EqPreset.entries.map { it.label })

        EqPreset.entries.forEach { preset ->
            assertEquals(10, preset.gainsDb.size)
            assertEquals(31, preset.proGains31Db.size)
            preset.proGains31Db.forEach { g ->
                assertTrue("Ganancia fuera de rango ±8 dB en ${preset.label}: $g", g in EQ_MIN_DB..EQ_MAX_DB)
            }
        }
    }

    @Test
    fun bass_engine_defaults_match_reference_capture() {
        val defaults = BassEngineState()
        assertFalse(defaults.enabled)
        assertEquals(100, defaults.intensityPercent)
        assertEquals(45f, defaults.sweepHz, 0.001f)
        assertEquals(50, defaults.widthPercent)
    }

    @Test
    fun biquad_peaking_boosts_target_frequency() {
        val sampleRate = 48000
        val filter = BiquadFilter()
        filter.setSmoothTransitions(false)
        filter.configurePeaking(sampleRate, 1000.0, 1.414, 8.0)

        var peakOut = 0.0
        for (i in 0 until 2048) {
            val input = 0.25 * sin(2.0 * Math.PI * 1000.0 * i / sampleRate)
            val output = filter.processSample(0, input)
            if (i > 512) {
                peakOut = maxOf(peakOut, abs(output))
            }
        }
        assertTrue("Expected 1kHz boost > 0.50, was $peakOut", peakOut > 0.50)
    }

    @Test
    fun heavy_bass_preset_boosts_low_bands() {
        val heavyBass = EqPreset.HEAVY_BASS.gainsDb
        assertTrue(heavyBass[0] > 0f && heavyBass[1] > 0f)
        assertEquals(0f, EqPreset.FLAT.gainsDb.maxOf { abs(it) }, 0.001f)
    }

    @Test
    fun equalizer_disabled_preserves_original_audio_even_with_bass_engine_and_spatial_on() {
        val processor = RetumberoAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        processor.updateSettings(
            equalizer = EqualizerState(
                enabled = false,
                preset = EqPreset.HEAVY_BASS,
                bandGainsDb = EqPreset.HEAVY_BASS.gainsDb,
                isProMode = true,
                proBandGainsDb = List(31) { 8f },
            ),
            effects = SoundEffectsState(
                retumbeMode = true,
                bassBoostEnabled = true,
                surroundEnabled = true,
                reverbEnabled = true,
                volumeAmpEnabled = true,
                nightCompressorEnabled = true,
                subwooferMode = true,
                vocalRemoverEnabled = true,
                bassReverbEnabled = true,
                bassReverbAmountPercent = 90,
                stereoExpanderEnabled = true,
                stereoExpanderAmountPercent = 90,
            ),
            settings = AppSettings(
                speakerProtection = false,
                safeVolumeLimitPercent = 100,
                smoothEqTransitions = false,
            ),
            liveProcessor = LiveProcessorState(active = true),
            bassEngine = BassEngineState(enabled = true, intensityPercent = 100, sweepHz = 45f, widthPercent = 50),
        )

        val frames = 128
        val inBuf = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        val inputSamples = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val sample = (12000.0 * sin(2.0 * Math.PI * 440.0 * i / 44100.0)).toInt().toShort()
            inputSamples[i * 2] = sample
            inputSamples[i * 2 + 1] = sample
            inBuf.putShort(sample)
            inBuf.putShort(sample)
        }
        inBuf.flip()

        processor.queueInput(inBuf)
        val outBuf = processor.output.order(ByteOrder.LITTLE_ENDIAN)
        var maxDiff = 0
        for (i in 0 until frames * 2) {
            val outSample = outBuf.short.toInt()
            maxDiff = maxOf(maxDiff, abs(outSample - inputSamples[i].toInt()))
        }
        assertTrue("Bypassed audio should match input closely, maxDiff=$maxDiff", maxDiff <= 3)
        assertFalse(processor.dangerousLevelFlow.value)
    }

    @Test
    fun bass_engine_and_spatial_effects_produce_bounded_clean_tail_and_meter_bars() {
        val processor = RetumberoAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        processor.updateSettings(
            equalizer = EqualizerState(
                enabled = true,
                preset = EqPreset.FLAT,
                bandGainsDb = EqPreset.FLAT.gainsDb,
                isProMode = true,
                proBandGainsDb = EqPreset.FLAT.proGains31Db,
                bassBoostPercent = 0,
                virtualizerPercent = 0,
            ),
            effects = SoundEffectsState(
                retumbeMode = false,
                bassBoostEnabled = false,
                surroundEnabled = false,
                reverbEnabled = false,
                volumeAmpEnabled = false,
                nightCompressorEnabled = false,
                subwooferMode = false,
                vocalRemoverEnabled = false,
                bassReverbEnabled = true,
                bassReverbAmountPercent = 80,
                stereoExpanderEnabled = true,
                stereoExpanderAmountPercent = 75,
            ),
            settings = AppSettings(
                speakerProtection = true,
                safeVolumeLimitPercent = 90,
                smoothEqTransitions = false,
            ),
            liveProcessor = LiveProcessorState(active = false),
            bassEngine = BassEngineState(enabled = true, intensityPercent = 100, sweepHz = 45f, widthPercent = 50),
        )

        // Bloque inicial con señal de 80 Hz -> luego silencio para comprobar cola de reverb/expansor
        val frames = 2048
        val inBuf = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val sample = (14000.0 * sin(2.0 * Math.PI * 80.0 * i / 44100.0)).toInt().toShort()
            inBuf.putShort(sample)
            inBuf.putShort(sample)
        }
        inBuf.flip()
        processor.queueInput(inBuf)
        val out1 = processor.output.order(ByteOrder.LITTLE_ENDIAN)
        while (out1.remaining() >= 2) {
            assertTrue(abs(out1.short.toInt()) <= 32767)
        }

        // Verificar que las 24 barras rojas del medidor de bajo reaccionan en vivo
        val bars = processor.bassMeterBarsFlow.value
        assertEquals(24, bars.size)
        assertTrue("El medidor de bajos debe mostrar señal > 0.1", bars.maxOrNull() ?: 0f > 0.1f)

        // Bloque silencioso posterior (>35ms después) -> la cola Schroeder/Expansor debe tener energía no nula y segura
        repeat(2) {
            val silBuf = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
            repeat(frames * 2) { silBuf.putShort(0) }
            silBuf.flip()
            processor.queueInput(silBuf)
            val tailOut = processor.output.order(ByteOrder.LITTLE_ENDIAN)
            var tailPeak = 0
            while (tailOut.remaining() >= 2) {
                val s = abs(tailOut.short.toInt())
                tailPeak = maxOf(tailPeak, s)
            }
            if (it == 1) {
                assertTrue("Cola espacial debe existir tras el impulso, peak=$tailPeak", tailPeak in 15..32767)
            }
        }
    }

    @Test
    fun speaker_protection_limits_overdriven_signal() {
        val processor = RetumberoAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        processor.updateSettings(
            equalizer = EqualizerState(enabled = true, preset = EqPreset.HEAVY_BASS, bandGainsDb = EqPreset.HEAVY_BASS.gainsDb),
            effects = SoundEffectsState(
                retumbeMode = true,
                bassBoostEnabled = true,
                bassBoostPercent = 100,
                volumeAmpEnabled = true,
                volumeAmpPercent = 100,
            ),
            settings = AppSettings(
                speakerProtection = true,
                dangerousLevelWarning = true,
                smoothEqTransitions = false,
                safeVolumeLimitPercent = 100,
            ),
        )

        val frames = 512
        val inBuf = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val sample = (30000.0 * sin(2.0 * Math.PI * 60.0 * i / 48000.0)).toInt().toShort()
            inBuf.putShort(sample)
            inBuf.putShort(sample)
        }
        inBuf.flip()

        processor.queueInput(inBuf)
        val outBuf = processor.output.order(ByteOrder.LITTLE_ENDIAN)
        var peakOut = 0
        while (outBuf.remaining() >= 2) {
            peakOut = maxOf(peakOut, abs(outBuf.short.toInt()))
        }
        assertTrue("Limiter must keep output <= 32767, was $peakOut", peakOut <= 32767)
    }

    @Test
    fun interpolate_and_downsample_roundtrip_preserves_anchor_bands() {
        val original10 = EqPreset.CUSTOM.gainsDb
        val pro31 = interpolate10To31(original10)
        assertEquals(31, pro31.size)
        pro31.forEach { g ->
            assertTrue(g in EQ_MIN_DB..EQ_MAX_DB)
        }
        val back10 = downsample31To10(pro31)
        assertEquals(10, back10.size)
        for (i in original10.indices) {
            assertEquals("Anchor band $i mismatch", original10[i], back10[i], 0.25f)
        }
    }

    @Test
    fun mini_eq_computes_5_macro_averages() {
        val gains = listOf(8f, 6f, 4f, 2f, 0f, -2f, 2f, 4f, 6f, 8f)
        val mini = computeMiniEqBandsFrom10(gains)
        assertEquals(listOf(7f, 3f, -1f, 3f, 7f), mini)
    }

    @Test
    fun pro_31_band_eq_boosts_1khz_band_when_enabled() {
        val frames = 1536
        fun measure1KhzPeak(proGains: List<Float>): Int {
            val processor = RetumberoAudioProcessor()
            processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_16BIT))
            processor.flush()
            processor.updateSettings(
                equalizer = EqualizerState(
                    enabled = true,
                    preset = EqPreset.CUSTOM,
                    bandGainsDb = List(10) { 0f },
                    isProMode = true,
                    proBandGainsDb = proGains,
                    bassBoostPercent = 0,
                    virtualizerPercent = 0,
                ),
                effects = SoundEffectsState(
                    retumbeMode = false,
                    bassBoostEnabled = false,
                    surroundEnabled = false,
                    reverbEnabled = false,
                    volumeAmpEnabled = false,
                    nightCompressorEnabled = false,
                    subwooferMode = false,
                    vocalRemoverEnabled = false,
                    bassReverbEnabled = false,
                    stereoExpanderEnabled = false,
                ),
                settings = AppSettings(
                    speakerProtection = false,
                    safeVolumeLimitPercent = 100,
                    smoothEqTransitions = false,
                ),
                liveProcessor = LiveProcessorState(active = false),
                bassEngine = BassEngineState(enabled = false),
            )

            val inBuf = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frames) {
                val sample = (4000.0 * sin(2.0 * Math.PI * 1000.0 * i / 48000.0)).toInt().toShort()
                inBuf.putShort(sample)
                inBuf.putShort(sample)
            }
            inBuf.flip()

            processor.queueInput(inBuf)
            val outBuf = processor.output.order(ByteOrder.LITTLE_ENDIAN)
            var peakOut = 0
            var idx = 0
            while (outBuf.remaining() >= 4) {
                val l = abs(outBuf.short.toInt())
                outBuf.short // R
                if (idx > 512) {
                    peakOut = maxOf(peakOut, l)
                }
                idx++
            }
            return peakOut
        }

        // Con headroom obligatorio de -6 dB + compensación negativa, el tono de 1 kHz con +8 dB
        // debe superar claramente (> +6 dB) al nivel de referencia cuando solo está activo un efecto neutro.
        val boostGains = MutableList(31) { 0f }.apply { this[17] = 8f }
        val peakBoosted = measure1KhzPeak(boostGains)
        assertTrue(
            "Expected 31-band PRO 1kHz boost (> 3600 con headroom -6 dB), was $peakBoosted",
            peakBoosted > 3600,
        )
    }

    @Test
    fun vocal_remover_cancels_centered_midrange_signal() {
        val processor = RetumberoAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        processor.updateSettings(
            equalizer = EqualizerState(
                enabled = true,
                preset = EqPreset.FLAT,
                bandGainsDb = EqPreset.FLAT.gainsDb,
                bassBoostPercent = 0,
                virtualizerPercent = 0,
            ),
            effects = SoundEffectsState(
                retumbeMode = false,
                bassBoostEnabled = false,
                surroundEnabled = false,
                reverbEnabled = false,
                volumeAmpEnabled = false,
                nightCompressorEnabled = false,
                subwooferMode = false,
                vocalRemoverEnabled = true,
                vocalRemoverPercent = 100,
                bassReverbEnabled = false,
                stereoExpanderEnabled = false,
            ),
            settings = AppSettings(
                speakerProtection = false,
                safeVolumeLimitPercent = 100,
                smoothEqTransitions = false,
            ),
            liveProcessor = LiveProcessorState(active = false),
            bassEngine = BassEngineState(enabled = false),
        )

        val frames = 1024
        val inBuf = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val sample = (16000.0 * sin(2.0 * Math.PI * 1200.0 * i / 44100.0)).toInt().toShort()
            inBuf.putShort(sample)
            inBuf.putShort(sample)
        }
        inBuf.flip()

        processor.queueInput(inBuf)
        val outBuf = processor.output.order(ByteOrder.LITTLE_ENDIAN)
        var peakOut = 0
        var idx = 0
        while (outBuf.remaining() >= 4) {
            val l = abs(outBuf.short.toInt())
            outBuf.short
            if (idx > 256) {
                peakOut = maxOf(peakOut, l)
            }
            idx++
        }
        assertTrue("Centered 1.2kHz vocal must be strongly attenuated (< 2500), was $peakOut", peakOut < 2500)
    }

    @Test
    fun headset_multi_tap_classifier_maps_1_2_3_taps() {
        assertEquals(HeadsetTapAction.PLAY_PAUSE, classifyHeadsetTapCount(1))
        assertEquals(HeadsetTapAction.NEXT_TRACK, classifyHeadsetTapCount(2))
        assertEquals(HeadsetTapAction.PREVIOUS_TRACK, classifyHeadsetTapCount(3))
        assertEquals(HeadsetTapAction.PREVIOUS_TRACK, classifyHeadsetTapCount(4))
    }

    @Test
    fun rta_advice_returns_at_most_3_tips_and_31_bounded_gains() {
        val measured = List(31) { idx -> if (idx < 6) 0.95f else 0.10f }
        val current = List(31) { 0f }
        val (advice, suggested) = computeRta31AdviceAndCurve(measured, current)
        assertTrue("Expected <= 3 tips, got ${advice.size}", advice.size in 1..3)
        assertEquals(31, suggested.size)
        suggested.forEach { g ->
            assertTrue("Gain out of bounds: $g", g in EQ_MIN_DB..EQ_MAX_DB)
        }
    }

    @Test
    fun sort_options_and_sleep_timer_options_cover_all_entries() {
        assertEquals(6, SortOption.entries.size)
        assertEquals(6, SleepTimerOption.entries.size)
        assertEquals(listOf(0, 15, 30, 45, 60, 90), SleepTimerOption.entries.map { it.minutes })
    }

    @Test
    fun live_processor_5_knobs_sync_with_10_band_eq() {
        val flat10 = List(10) { 0f }
        val updated10 = applySingleLiveKnobTo10Bands(flat10, knobIndex = 0, targetGainDb = 8.0f)
        assertEquals(10, updated10.size)
        assertTrue("La banda de 62 Hz debe subir (${updated10[1]})", updated10[1] > 3.5f)
        assertTrue("La banda de 125 Hz debe subir (${updated10[2]})", updated10[2] > 2.5f)

        val readBack5 = extract5KnobsFrom10Bands(updated10)
        assertEquals(5, readBack5.size)
        assertTrue("La perilla de 80 Hz leída debe reflejar el aumento (${readBack5[0]})", readBack5[0] > 4.0f)
    }

    @Test
    fun live_processor_bypass_when_inactive_or_master_eq_disabled() {
        val processor = RetumberoAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        processor.updateSettings(
            equalizer = EqualizerState(
                enabled = true,
                bandGainsDb = List(10) { 0f },
                isProMode = false,
                bassBoostPercent = 0,
                virtualizerPercent = 0,
            ),
            effects = SoundEffectsState(
                retumbeMode = false,
                bassBoostEnabled = false,
                surroundEnabled = false,
                reverbEnabled = false,
                volumeAmpEnabled = false,
                nightCompressorEnabled = false,
                subwooferMode = false,
                vocalRemoverEnabled = false,
                bassReverbEnabled = false,
                stereoExpanderEnabled = false,
            ),
            settings = AppSettings(
                speakerProtection = false,
                safeVolumeLimitPercent = 100,
                smoothEqTransitions = false,
            ),
            liveProcessor = LiveProcessorState(
                active = false,
                tubeStripEnabled = true,
                tubeDrivePercent = 100,
                warmthPercent = 100,
                sweepHz = 60f,
                widePercent = 80,
                restorerLevelPercent = 100,
            ),
            bassEngine = BassEngineState(enabled = false),
        )

        val frames = 256
        val inBuf = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        val inputSamples = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val sample = (14000.0 * sin(2.0 * Math.PI * 65.0 * i / 44100.0)).toInt().toShort()
            inputSamples[i * 2] = sample
            inputSamples[i * 2 + 1] = sample
            inBuf.putShort(sample)
            inBuf.putShort(sample)
        }
        inBuf.flip()

        processor.queueInput(inBuf)
        val outBuf = processor.output.order(ByteOrder.LITTLE_ENDIAN)
        var maxDiff = 0
        for (i in 0 until frames * 2) {
            val outSample = outBuf.short.toInt()
            maxDiff = maxOf(maxDiff, abs(outSample - inputSamples[i].toInt()))
        }
        assertTrue("Con active=false el Procesador en Vivo debe quedar en bypass, maxDiff=$maxDiff", maxDiff <= 3)
        assertEquals(0f, processor.liveTelemetryFlow.value.limiterGrDb, 0.01f)
    }

    @Test
    fun live_processor_bass_restorer_and_real_limiter_gr_db_and_fft_respond() {
        val processor = RetumberoAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        processor.updateSettings(
            equalizer = EqualizerState(
                enabled = true,
                preset = EqPreset.HEAVY_BASS,
                bandGainsDb = EqPreset.HEAVY_BASS.gainsDb,
                proBandGainsDb = EqPreset.HEAVY_BASS.proGains31Db,
            ),
            effects = SoundEffectsState(
                retumbeMode = true,
                bassBoostEnabled = true,
                bassBoostPercent = 100,
                volumeAmpEnabled = true,
                volumeAmpPercent = 100,
            ),
            settings = AppSettings(
                speakerProtection = true,
                dangerousLevelWarning = true,
                smoothEqTransitions = false,
                safeVolumeLimitPercent = 100,
            ),
            liveProcessor = LiveProcessorState(
                active = true,
                tubeStripEnabled = true,
                tubeDrivePercent = 85,
                warmthPercent = 70,
                sweepHz = 60f,
                widePercent = 65,
                restorerLevelPercent = 95,
            ),
            bassEngine = BassEngineState(enabled = true, intensityPercent = 100, sweepHz = 45f, widthPercent = 50),
        )

        val frames = 2048
        repeat(4) {
            val inBuf = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frames) {
                val sample = (28000.0 * sin(2.0 * Math.PI * 60.0 * (it * frames + i) / 44100.0)).toInt().toShort()
                inBuf.putShort(sample)
                inBuf.putShort(sample)
            }
            inBuf.flip()
            processor.queueInput(inBuf)
            val outBuf = processor.output.order(ByteOrder.LITTLE_ENDIAN)
            while (outBuf.remaining() >= 2) {
                val sample = abs(outBuf.short.toInt())
                assertTrue("Limitador debe acotar la señal por protección de bocinas", sample <= 32767)
            }
        }

        val telemetry = processor.liveTelemetryFlow.value
        assertEquals(32, telemetry.fftSpectrum30To150Hz.size)
        assertTrue("La energía de graves 30–120 Hz debe ser notable (> 0.2), fue ${telemetry.bassEnergyFraction}", telemetry.bassEnergyFraction > 0.2f)
        assertTrue("El LIMITER GR real debe ser > 0 dB bajo sobrecarga, fue ${telemetry.limiterGrDb}", telemetry.limiterGrDb > 0.05f)
        val near60Peak = telemetry.fftSpectrum30To150Hz.subList(5, 12).maxOrNull() ?: 0f
        assertTrue("El espectro CRISTAL alrededor de 60 Hz debe responder (> 0.25), fue $near60Peak", near60Peak > 0.25f)
    }

    @Test
    fun onboarding_settings_defaults_and_custom_preset_are_valid() {
        val defaults = AppSettings()
        assertTrue(defaults.autoCoverArtEnabled)
        assertTrue(defaults.speakerProtection)
        assertTrue(defaults.hapticFeedbackEnabled)
        assertEquals(90, defaults.safeVolumeLimitPercent)
        assertTrue(defaults.smoothEqTransitions)
        assertEquals(10, EqPreset.CUSTOM.gainsDb.size)
        assertEquals(31, EqPreset.CUSTOM.proGains31Db.size)
        EqPreset.CUSTOM.proGains31Db.forEach { gain ->
            assertTrue(gain in EQ_MIN_DB..EQ_MAX_DB)
        }
    }

    @Test
    fun mandatory_6db_headroom_and_envelope_limiter_prevent_clipping_at_minus_1_dbfs() {
        val processor = RetumberoAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        processor.updateSettings(
            equalizer = EqualizerState(
                enabled = true,
                preset = EqPreset.HEAVY_BASS,
                bandGainsDb = EqPreset.HEAVY_BASS.gainsDb,
            ),
            effects = SoundEffectsState(
                retumbeMode = true,
                bassBoostEnabled = true,
                bassBoostPercent = 100,
                volumeAmpEnabled = true,
                volumeAmpPercent = 100,
            ),
            settings = AppSettings(
                speakerProtection = true,
                dangerousLevelWarning = true,
                smoothEqTransitions = false,
                safeVolumeLimitPercent = 100,
            ),
            bassEngine = BassEngineState(enabled = true, intensityPercent = 100, sweepHz = 45f, widthPercent = 50),
        )

        val ceilingPcm = (32767.0 * RetumberoAudioProcessor.LIMITER_CEILING_MINUS_0_3DB).toInt() + 2
        val frames = 2048
        repeat(3) { block ->
            val inBuf = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frames) {
                val sample = (32767.0 * sin(2.0 * Math.PI * 65.0 * (block * frames + i) / 48000.0)).toInt().toShort()
                inBuf.putShort(sample)
                inBuf.putShort(sample)
            }
            inBuf.flip()
            processor.queueInput(inBuf)
            val outBuf = processor.output.order(ByteOrder.LITTLE_ENDIAN)
            while (outBuf.remaining() >= 2) {
                val mag = abs(outBuf.short.toInt())
                assertTrue("Salida debe respetar techo -0.3 dBFS ($ceilingPcm), fue $mag", mag <= ceilingPcm)
            }
        }
    }

    @Test
    fun even_volume_replay_gain_applies_pre_dsp_and_still_respects_limiter_ceiling() {
        val processor = RetumberoAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        processor.setTrackReplayGainLinear(2.0f)
        processor.updateSettings(
            equalizer = EqualizerState(enabled = true, preset = EqPreset.HEAVY_BASS, bandGainsDb = EqPreset.HEAVY_BASS.gainsDb),
            effects = SoundEffectsState(),
            settings = AppSettings(evenVolumeEnabled = true, speakerProtection = true, smoothEqTransitions = false),
            bassEngine = BassEngineState(enabled = true, intensityPercent = 100, sweepHz = 45f, widthPercent = 50),
        )

        val ceilingPcm = (32767.0 * RetumberoAudioProcessor.LIMITER_CEILING_MINUS_0_3DB).toInt() + 2
        val frames = 1024
        val inBuf = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val sample = (30000.0 * sin(2.0 * Math.PI * 70.0 * i / 44100.0)).toInt().toShort()
            inBuf.putShort(sample)
            inBuf.putShort(sample)
        }
        inBuf.flip()
        processor.queueInput(inBuf)
        val outBuf = processor.output.order(ByteOrder.LITTLE_ENDIAN)
        while (outBuf.remaining() >= 2) {
            val mag = abs(outBuf.short.toInt())
            assertTrue("Con Volumen Parejo pre-DSP y limitador -0.3 dBFS nunca debe clipear ($ceilingPcm), fue $mag", mag <= ceilingPcm)
        }
    }

    @Test
    fun smooth_ramp_slew_coefficient_targets_40ms_window_and_biquad_ramps_gradually() {
        val sr44 = 44100
        val sr48 = 48000
        val slew44 = RetumberoAudioProcessor.computeRampSlewCoeff(sr44)
        val slew48 = RetumberoAudioProcessor.computeRampSlewCoeff(sr48)
        // En ~40.5 ms (3 * tau), la respuesta exponencial debe completar ~95% del cambio
        val residualAt35Ms = (1.0 - slew44).pow(sr44 * 0.035)
        val residualAt45Ms = (1.0 - slew44).pow(sr44 * 0.045)
        val residual48At45Ms = (1.0 - slew48).pow(sr48 * 0.045)
        assertTrue("A 35 ms aún debe estar en rampa (> 0.05), fue $residualAt35Ms", residualAt35Ms > 0.05)
        assertTrue("A 45 ms debe estar >= 95% asentado (< 0.05), fue $residualAt45Ms", residualAt45Ms < 0.05)
        assertTrue("A 48 kHz en 45 ms debe estar >= 95% asentado (< 0.05), fue $residual48At45Ms", residual48At45Ms < 0.05)

        val filter = BiquadFilter()
        filter.setSmoothTransitions(true)
        filter.configurePeaking(sr48, 100.0, 1.4, 8.0)
        // Con rampa activa, tras unas pocas muestras el salto es mínimo y tras ~45 ms converge
        repeat(10) { filter.stepRamp(true, slew48) }
        val earlyOut = abs(filter.processSample(0, 1.0))
        repeat((sr48 * 0.05).toInt()) { filter.stepRamp(true, slew48) }
        assertTrue("La rampa inicial debe evitar saltos bruscos, earlyOut=$earlyOut", earlyOut < 1.35)
    }

    @Test
    fun perceptual_logarithmic_volume_curve_is_monotonic_and_reversible() {
        assertEquals(0f, PlaybackController.sliderFractionToPerceptualStreamFraction(0f), 0.0001f)
        assertEquals(1f, PlaybackController.sliderFractionToPerceptualStreamFraction(1f), 0.0001f)

        val midStream = PlaybackController.sliderFractionToPerceptualStreamFraction(0.5f)
        assertTrue("A 50% de barra la curva perceptual debe atenuar (< 0.35), fue $midStream", midStream < 0.35f)

        var prev = -0.01f
        for (pct in 0..100) {
            val slider = pct / 100f
            val stream = PlaybackController.sliderFractionToPerceptualStreamFraction(slider)
            assertTrue("La curva debe ser monótona creciente en $pct%", stream >= prev)
            val roundTrip = PlaybackController.streamFractionToSliderFraction(stream)
            assertEquals("Round-trip falló en $pct%", slider, roundTrip, 0.0005f)
            prev = stream
        }
    }

    @Test
    fun float32_pcm_dsp_chain_processes_cleanly_within_minus_0_3db_ceiling() {
        val processor = RetumberoAudioProcessor()
        val outFormat = processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_FLOAT))
        assertEquals(C.ENCODING_PCM_FLOAT, outFormat.encoding)
        processor.flush()
        processor.updateSettings(
            equalizer = EqualizerState(
                enabled = true,
                preset = EqPreset.DEMBOW,
                bandGainsDb = EqPreset.DEMBOW.gainsDb,
                isProMode = true,
                proBandGainsDb = List(31) { 8f },
            ),
            effects = SoundEffectsState(
                bassReverbEnabled = true,
                bassReverbAmountPercent = 80,
                stereoExpanderEnabled = true,
                stereoExpanderAmountPercent = 70,
            ),
            settings = AppSettings(speakerProtection = true, smoothEqTransitions = false),
            bassEngine = BassEngineState(enabled = true, intensityPercent = 100, sweepHz = 45f, widthPercent = 50),
        )

        val frames = 2048
        val inBuf = ByteBuffer.allocateDirect(frames * 8).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val sample = (0.98 * sin(2.0 * Math.PI * 55.0 * i / 48000.0)).toFloat()
            inBuf.putFloat(sample)
            inBuf.putFloat(sample)
        }
        inBuf.flip()
        processor.queueInput(inBuf)

        val outBuf = processor.output.order(ByteOrder.LITTLE_ENDIAN)
        var maxSample = 0f
        while (outBuf.remaining() >= 4) {
            val v = abs(outBuf.float)
            assertFalse("La salida Float32 no debe tener NaN", v.isNaN())
            maxSample = maxOf(maxSample, v)
        }
        val ceiling = RetumberoAudioProcessor.LIMITER_CEILING_MINUS_0_3DB.toFloat() + 0.002f
        assertTrue("PCM Float32 debe respetar techo -0.3 dBFS ($ceiling), fue $maxSample", maxSample <= ceiling)
        assertTrue(processor.devTelemetryFlow.value.isFloat32Active)
    }

    @Test
    fun dsp_volume_gain_ramps_smoothly_without_abrupt_steps() {
        val processor = RetumberoAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_FLOAT))
        processor.flush()
        processor.updateSettings(
            equalizer = EqualizerState(enabled = false),
            effects = SoundEffectsState(),
            settings = AppSettings(smoothEqTransitions = true),
            bassEngine = BassEngineState(enabled = false),
        )
        processor.setDspVolumeGain(0.20f)

        val frames = 1024
        val inBuf = ByteBuffer.allocateDirect(frames * 8).order(ByteOrder.LITTLE_ENDIAN)
        repeat(frames * 2) { inBuf.putFloat(0.5f) }
        inBuf.flip()
        processor.queueInput(inBuf)

        val outBuf = processor.output.order(ByteOrder.LITTLE_ENDIAN)
        val samples = mutableListOf<Float>()
        while (outBuf.remaining() >= 8) {
            samples.add(outBuf.float)
            outBuf.float // R
        }
        assertTrue("El primer frame no debe saltar bruscamente a 0.1", samples.first() > 0.45f)
        assertTrue("Al final del bloque (~21 ms) debe haber atenuado progresivamente", samples.last() < samples.first())
    }

    @Test
    fun dsp_preset_share_bundle_and_resume_snapshot_serialize_roundtrip() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val bundle = DspPresetShareBundle(
            profileName = "CarAudio RD",
            createdAtMs = 123456789L,
            bassEngine = BassEngineState(enabled = true, intensityPercent = 85, sweepHz = 45f, widthPercent = 50),
            equalizer = EqualizerState(enabled = true, preset = EqPreset.MERENGUE, bandGainsDb = EqPreset.MERENGUE.gainsDb),
        )
        val encoded = json.encodeToString(bundle)
        val decoded = json.decodeFromString<DspPresetShareBundle>(encoded)
        assertEquals("CarAudio RD", decoded.profileName)
        assertEquals(EqPreset.MERENGUE, decoded.equalizer.preset)
        assertEquals(45f, decoded.bassEngine.sweepHz, 0.001f)

        val snap = PlaybackResumeSnapshot(
            queueTrackIds = listOf(10L, 20L, 30L),
            currentTrackId = 20L,
            positionMs = 45_000L,
            durationMs = 180_000L,
            queueLabel = "Bachata Mix",
        )
        val snapDecoded = json.decodeFromString<PlaybackResumeSnapshot>(json.encodeToString(snap))
        assertEquals(20L, snapDecoded.currentTrackId)
        assertEquals(AudioBufferMode.STANDARD, AppSettings().audioBufferMode)
        assertTrue(AppSettings().preferFloat32Pcm)
    }
}
