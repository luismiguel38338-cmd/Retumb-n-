package com.example.model

import kotlinx.serialization.Serializable
import kotlin.math.ln
import kotlin.math.roundToInt

// 10 bandas clásicas (Hz) para compatibilidad y modos rápidos
val EQ_FREQUENCIES_HZ = intArrayOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
val EQ_BAND_LABELS = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

// 31 bandas ISO exactas de 1/3 de octava (20 Hz a 20 kHz) para RETUMBÓN RD
val EQ_PRO_FREQUENCIES_HZ = intArrayOf(
    20, 25, 32, 40, 50, 63, 80, 100, 125, 160,
    200, 250, 315, 400, 500, 630, 800, 1000, 1250, 1600,
    2000, 2500, 3150, 4000, 5000, 6300, 8000, 10000, 12500, 16000, 20000,
)
val EQ_PRO_FREQUENCIES_HZ_DOUBLE = doubleArrayOf(
    20.0, 25.0, 31.5, 40.0, 50.0, 63.0, 80.0, 100.0, 125.0, 160.0,
    200.0, 250.0, 315.0, 400.0, 500.0, 630.0, 800.0, 1000.0, 1250.0, 1600.0,
    2000.0, 2500.0, 3150.0, 4000.0, 5000.0, 6300.0, 8000.0, 10000.0, 12500.0, 16000.0, 20000.0,
)
val EQ_PRO_BAND_LABELS = listOf(
    "20", "25", "31.5", "40", "50", "63", "80", "100", "125", "160",
    "200", "250", "315", "400", "500", "630", "800", "1k", "1.25k", "1.6k",
    "2k", "2.5k", "3.15k", "4k", "5k", "6.3k", "8k", "10k", "12.5k", "16k", "20k",
)

const val EQ_MIN_DB = -8f
const val EQ_MAX_DB = 8f

/**
 * Interpola suavemente 10 ganancias de banda a 31 bandas ISO (y viceversa) en escala logarítmica.
 */
fun interpolate10To31(gains10: List<Float>): List<Float> {
    if (gains10.isEmpty()) return List(EQ_PRO_FREQUENCIES_HZ.size) { 0f }
    val safe10 = List(10) { idx -> gains10.getOrElse(idx) { 0f } }
    val log10Freqs = EQ_FREQUENCIES_HZ.map { ln(it.toDouble()) }
    return EQ_PRO_FREQUENCIES_HZ_DOUBLE.map { fHz ->
        val lf = ln(fHz)
        when {
            lf <= log10Freqs.first() -> safe10.first().coerceIn(EQ_MIN_DB, EQ_MAX_DB)
            lf >= log10Freqs.last() -> safe10.last().coerceIn(EQ_MIN_DB, EQ_MAX_DB)
            else -> {
                var idx = 0
                while (idx < log10Freqs.lastIndex - 1 && lf > log10Freqs[idx + 1]) {
                    idx++
                }
                val f0 = log10Freqs[idx]
                val f1 = log10Freqs[idx + 1]
                val t = ((lf - f0) / (f1 - f0).coerceAtLeast(1e-6)).toFloat().coerceIn(0f, 1f)
                (safe10[idx] + (safe10[idx + 1] - safe10[idx]) * t).coerceIn(EQ_MIN_DB, EQ_MAX_DB)
            }
        }
    }
}

fun downsample31To10(gains31: List<Float>): List<Float> {
    if (gains31.size != EQ_PRO_FREQUENCIES_HZ.size) {
        return List(10) { gains31.getOrElse(it) { 0f }.coerceIn(EQ_MIN_DB, EQ_MAX_DB) }
    }
    // Índices en 31 bandas correspondientes a 31.5, 63, 125, 250, 500, 1k, 2k, 4k, 8k, 16k
    val mapIdx = intArrayOf(2, 5, 8, 11, 14, 17, 20, 23, 26, 29)
    return mapIdx.map { idx -> gains31[idx].coerceIn(EQ_MIN_DB, EQ_MAX_DB) }
}

@Serializable
enum class EqPreset(
    val label: String,
    val gainsDb: List<Float>,
    val proGains31Db: List<Float>,
) {
    FLAT(
        label = "Plano",
        gainsDb = List(10) { 0f },
        proGains31Db = List(31) { 0f },
    ),
    HEAVY_BASS(
        label = "Bajo",
        gainsDb = listOf(7f, 6.5f, 5f, 2f, 0f, -0.5f, 0.5f, 1.5f, 2f, 1.5f),
        proGains31Db = listOf(
            6.5f, 7f, 7.5f, 7f, 6.5f, 6f, 5.5f, 4.5f, 3.5f, 2.5f,
            1.5f, 0.5f, 0f, -0.5f, -0.5f, -0.5f, 0f, 0f, 0.5f, 0.5f,
            1f, 1f, 1.5f, 1.5f, 1.5f, 2f, 2f, 1.5f, 1.5f, 1f, 0.5f,
        ),
    ),
    MUSICOLOGO(
        label = "Musicólogo",
        gainsDb = listOf(6.5f, 5.5f, 3.5f, 1f, -1f, 0.5f, 2.5f, 4.5f, 5.5f, 4f),
        proGains31Db = listOf(
            5.5f, 6.5f, 7f, 6.5f, 6f, 5f, 4f, 3f, 2f, 1f,
            0f, -0.5f, -1f, -1f, -0.5f, 0f, 0.5f, 1.5f, 2f, 2.5f,
            3f, 3.5f, 4f, 4.5f, 5f, 5.5f, 5.5f, 5f, 4f, 3f, 2f,
        ),
    ),
    BACHATA(
        label = "Bachata",
        gainsDb = listOf(3.5f, 4.5f, 3f, 1f, 1.5f, 2.5f, 4.5f, 5f, 4f, 3f),
        proGains31Db = listOf(
            2.5f, 3f, 3.5f, 4f, 4.5f, 4.5f, 3.5f, 3f, 2.5f, 1.5f,
            1f, 1f, 1.5f, 1.5f, 2f, 2.5f, 3f, 3.5f, 4f, 4.5f,
            5f, 5.5f, 5f, 4.5f, 4f, 4f, 3.5f, 3f, 2.5f, 2f, 1.5f,
        ),
    ),
    DEMBOW(
        label = "Dembow",
        gainsDb = listOf(7.5f, 7f, 4.5f, 1.5f, -1.5f, 1f, 3f, 4.5f, 5f, 3.5f),
        proGains31Db = listOf(
            6.5f, 7.5f, 8f, 7.5f, 7f, 6f, 5f, 4f, 2.5f, 1.5f,
            0.5f, -0.5f, -1f, -1.5f, -1f, 0f, 1f, 1.5f, 2.5f, 3f,
            3.5f, 4f, 4.5f, 5f, 5f, 5f, 4.5f, 4f, 3.5f, 2.5f, 1.5f,
        ),
    ),
    MERENGUE(
        label = "Merengue",
        gainsDb = listOf(4.5f, 5.5f, 4f, 1f, -0.5f, 1.5f, 3.5f, 5f, 5f, 3.5f),
        proGains31Db = listOf(
            3.5f, 4f, 4.5f, 5f, 5.5f, 5.5f, 5f, 4f, 3f, 2f,
            1f, 0.5f, 0f, -0.5f, -0.5f, 0f, 1f, 1.5f, 2.5f, 3f,
            3.5f, 4f, 4.5f, 5f, 5.5f, 5.5f, 5f, 4.5f, 3.5f, 2.5f, 1.5f,
        ),
    ),
    SALSA(
        label = "Salsa",
        gainsDb = listOf(3.5f, 4.5f, 4f, 2.5f, 1f, 2f, 3.5f, 4.5f, 4f, 2.5f),
        proGains31Db = listOf(
            2.5f, 3f, 3.5f, 4f, 4.5f, 4.5f, 4f, 3.5f, 3f, 2.5f,
            2f, 1.5f, 1f, 1f, 1.5f, 1.5f, 2f, 2.5f, 3f, 3.5f,
            4f, 4.5f, 4.5f, 4.5f, 4f, 4f, 3.5f, 3f, 2.5f, 2f, 1.5f,
        ),
    ),
    PERICO_RIPIAO(
        label = "Perico Ripiao",
        gainsDb = listOf(5f, 5.5f, 3.5f, 0.5f, 1.5f, 3.5f, 4.5f, 4f, 5f, 3.5f),
        proGains31Db = listOf(
            4f, 4.5f, 5f, 5.5f, 5.5f, 5f, 4.5f, 3.5f, 2.5f, 1.5f,
            0.5f, 0.5f, 1f, 1.5f, 2f, 2.5f, 3.5f, 4f, 4.5f, 4.5f,
            4.5f, 4f, 4f, 4f, 4.5f, 5f, 5f, 4.5f, 3.5f, 2.5f, 1.5f,
        ),
    ),
    REGUETON(
        label = "Reguetón",
        gainsDb = listOf(7f, 7.5f, 5f, 1f, -1.5f, 0.5f, 2.5f, 4f, 4.5f, 3f),
        proGains31Db = listOf(
            6.5f, 7f, 7.5f, 7.5f, 7f, 6.5f, 5.5f, 4.5f, 3f, 2f,
            0.5f, -0.5f, -1.5f, -1.5f, -1f, -0.5f, 0.5f, 1f, 2f, 2.5f,
            3f, 3.5f, 4f, 4.5f, 4.5f, 4.5f, 4f, 3.5f, 3f, 2f, 1.5f,
        ),
    ),
    BALADA(
        label = "Balada",
        gainsDb = listOf(2f, 3f, 2.5f, 1.5f, 2.5f, 3.5f, 3.5f, 2.5f, 2f, 1.5f),
        proGains31Db = listOf(
            1.5f, 2f, 2.5f, 3f, 3f, 2.5f, 2.5f, 2f, 1.5f, 1.5f,
            1.5f, 2f, 2.5f, 2.5f, 3f, 3.5f, 3.5f, 4f, 3.5f, 3.5f,
            3f, 2.5f, 2.5f, 2f, 2f, 2f, 2f, 1.5f, 1.5f, 1f, 0.5f,
        ),
    ),
    ROCK(
        label = "Rock",
        gainsDb = listOf(4.5f, 4f, 2.5f, 0.5f, -1f, 0.5f, 3f, 4.5f, 4f, 3f),
        proGains31Db = listOf(
            3.5f, 4f, 4.5f, 4.5f, 4f, 3.5f, 3f, 2f, 1.5f, 0.5f,
            0f, -0.5f, -1f, -1f, -0.5f, 0f, 0.5f, 1.5f, 2.5f, 3.5f,
            4f, 4.5f, 4.5f, 4.5f, 4f, 4f, 3.5f, 3.5f, 3f, 2.5f, 1.5f,
        ),
    ),
    JAZZ(
        label = "Jazz",
        gainsDb = listOf(3f, 3.5f, 2.5f, 1.5f, 1f, 2f, 2.5f, 2f, 3f, 2.5f),
        proGains31Db = listOf(
            2f, 2.5f, 3f, 3.5f, 3.5f, 3f, 2.5f, 2f, 1.5f, 1.5f,
            1f, 1f, 1.5f, 1.5f, 2f, 2f, 2f, 2.5f, 2.5f, 2.5f,
            2.5f, 2f, 2f, 2.5f, 2.5f, 3f, 3f, 2.5f, 2.5f, 2f, 1.5f,
        ),
    ),
    CLASICA(
        label = "Clásica",
        gainsDb = listOf(2.5f, 2f, 1f, 0.5f, 0f, 0.5f, 1.5f, 2.5f, 3.5f, 3f),
        proGains31Db = listOf(
            2f, 2.5f, 2.5f, 2f, 2f, 1.5f, 1f, 0.5f, 0.5f, 0f,
            0f, 0f, 0f, 0.5f, 0.5f, 0.5f, 1f, 1f, 1.5f, 1.5f,
            2f, 2f, 2.5f, 2.5f, 3f, 3f, 3.5f, 3.5f, 3f, 2.5f, 2f,
        ),
    ),
    CUSTOM(
        label = "Personalizado",
        gainsDb = listOf(4f, 3f, 1.5f, 0f, -0.5f, -1f, 1f, 2.5f, 2f, 1.5f),
        proGains31Db = listOf(
            3.5f, 4f, 4.5f, 4f, 3.5f, 3f, 2.5f, 1.5f, 1f, 0.5f,
            0f, 0f, -0.5f, -0.5f, -1f, -0.5f, 0f, 0.5f, 1f, 1.5f,
            2f, 2.5f, 2.5f, 2f, 2f, 2f, 1.5f, 1.5f, 1f, 1f, 0.5f,
        ),
    ),
}

@Serializable
enum class ReverbType(val label: String, val androidPreset: Short) {
    SALA("Sala", 2.toShort()),   // PresetReverb.PRESET_MEDIUMROOM
    PLACA("Placa", 5.toShort()), // PresetReverb.PRESET_PLATE
    HALL("Hall", 4.toShort()),   // PresetReverb.PRESET_LARGEHALL
}

@Serializable
data class EqualizerState(
    val enabled: Boolean = true,
    val preset: EqPreset = EqPreset.FLAT,
    val bandGainsDb: List<Float> = EqPreset.FLAT.gainsDb,
    val isProMode: Boolean = true,
    val proBandGainsDb: List<Float> = EqPreset.FLAT.proGains31Db,
    val bassBoostPercent: Int = 70,
    val virtualizerPercent: Int = 40,
)

/**
 * Estado del Motor de Reconstrucción de Bajo (DSP principal de RETUMBÓN RD).
 * Valores de referencia: Intensidad 100%, Corte 45 Hz (35-80 Hz), Ancho 50%.
 */
@Serializable
data class BassEngineState(
    val enabled: Boolean = false,
    val intensityPercent: Int = 100,
    val sweepHz: Float = 45f,
    val widthPercent: Int = 50,
)

@Serializable
data class SoundEffectsState(
    val retumbeMode: Boolean = false,
    val bassBoostEnabled: Boolean = true,
    val bassBoostPercent: Int = 70,
    val surroundEnabled: Boolean = true,
    val surroundPercent: Int = 45,
    val reverbEnabled: Boolean = true,
    val reverbPercent: Int = 20,
    val reverbType: ReverbType = ReverbType.SALA,
    val volumeAmpEnabled: Boolean = true,
    val volumeAmpPercent: Int = 60,
    val nightCompressorEnabled: Boolean = false,
    val balance: Float = 0f, // -1f (Izquierda) .. 0f (Centro) .. 1f (Derecha)
    val subwooferMode: Boolean = false,
    val subwooferLevelPercent: Int = 80,
    val vocalRemoverEnabled: Boolean = false,
    val vocalRemoverPercent: Int = 80, // 0..100% cancelación de canal central
    // Efectos Espaciales dedicados de RETUMBÓN RD (Pantalla DSP Rack / Salida)
    val bassReverbEnabled: Boolean = true,
    val bassReverbAmountPercent: Int = 0, // 0..100% — Schroeder 14 ms pre-delay · 4 comb + 2 all-pass
    val stereoExpanderEnabled: Boolean = true,
    val stereoExpanderAmountPercent: Int = 0, // 0..100% — 35 ms pre-delay · RT60 1.5–2 s
)

@Serializable
enum class SortOption(val label: String) {
    TITLE("Por nombre (A–Z)"),
    ARTIST("Por artista"),
    ALBUM("Por álbum"),
    DATE_NEWEST("Por fecha (más nuevas primero)"),
    DURATION("Por duración"),
    SIZE_DESC("Por tamaño del archivo"),
}

enum class SleepTimerOption(val label: String, val minutes: Int) {
    OFF("Nunca", 0),
    MIN_15("15 minutos", 15),
    MIN_30("30 minutos", 30),
    MIN_45("45 minutos", 45),
    MIN_60("60 minutos", 60),
    MIN_90("90 minutos", 90),
}

@Serializable
enum class AudioBufferMode(
    val label: String,
    val description: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val minAudioTrackUs: Int,
    val maxAudioTrackUs: Int,
    val bufferMult: Int,
) {
    LOW_LATENCY(
        label = "Baja latencia",
        description = "Respuesta inmediata al mover EQ y perillas (búfer compacto)",
        minBufferMs = 12_000,
        maxBufferMs = 36_000,
        minAudioTrackUs = 320_000,
        maxAudioTrackUs = 640_000,
        bufferMult = 3,
    ),
    STANDARD(
        label = "Estándar",
        description = "Balance óptimo entre latencia fluida y estabilidad sin cortes",
        minBufferMs = 20_000,
        maxBufferMs = 50_000,
        minAudioTrackUs = 500_000,
        maxAudioTrackUs = 1_000_000,
        bufferMult = 4,
    ),
    HIGH_STABILITY(
        label = "Estabilidad alta",
        description = "Máxima reserva anti-cortes para Bluetooth o Bluetooth del carro",
        minBufferMs = 30_000,
        maxBufferMs = 75_000,
        minAudioTrackUs = 750_000,
        maxAudioTrackUs = 1_500_000,
        bufferMult = 6,
    ),
}

enum class RepeatModeState {
    OFF,
    ALL,
    ONE,
}

@Serializable
enum class TouchlessSensitivity(val label: String) {
    LOW("Baja"),
    MEDIUM("Media"),
    HIGH("Alta"),
}

@Serializable
data class AppSettings(
    val speakerProtection: Boolean = true,
    val dangerousLevelWarning: Boolean = true,
    val smoothEqTransitions: Boolean = true,
    val safeVolumeLimitPercent: Int = 90,
    val gaplessPlayback: Boolean = true,
    val crossfadeSeconds: Int = 6,
    val sleepTimerMinutes: Int = 0,
    val sleepEndOfTrack: Boolean = false,
    val sleepFadeOutVolume: Boolean = true,
    val keepScreenOn: Boolean = false,
    val showLyrics: Boolean = true,
    val highAudioQuality: Boolean = true,
    val sortOption: SortOption = SortOption.TITLE,
    val genreFilter: String = "Todas",
    val playbackNotifications: Boolean = true,
    val evenVolumeEnabled: Boolean = false,
    val shakeToChangeEnabled: Boolean = false,
    val shakeSensitivity: Float = 0.65f,
    val floatingPlayerEnabled: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val playbackPitchSemitones: Int = 0,
    // Nuevas preferencias de Prompt 7
    val perSongEqEnabled: Boolean = true,
    val autoGenreEqEnabled: Boolean = false,
    val touchlessNextEnabled: Boolean = false,
    val touchlessPrevEnabled: Boolean = false,
    val touchlessSensitivity: TouchlessSensitivity = TouchlessSensitivity.MEDIUM,
    val pauseOnWiredUnplug: Boolean = true,
    val pauseOnBluetoothDisconnect: Boolean = true,
    val resumeOnReconnect: Boolean = false,
    val autoScanNewSongs: Boolean = true,
    val rememberVolumePerOutput: Boolean = true,
    val headsetMultiTapEnabled: Boolean = true,
    val pocketModeEnabled: Boolean = false,
    val autoCoverArtEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    // Prompt 6 — Sistema de sonido profesional + apariencia + opciones de desarrollador
    val minimalistStyle: Boolean = false,
    val customBackgroundPath: String? = null,
    val customBackgroundOpacity: Float = 0.30f,
    val preferFloat32Pcm: Boolean = true,
    val audioBufferMode: AudioBufferMode = AudioBufferMode.STANDARD,
    val showDevAudioHud: Boolean = false,
    val playPauseFadeEnabled: Boolean = true,
)

/** Calcula 5 macros del Mini Ecualizador a partir de 10 bandas. */
fun computeMiniEqBandsFrom10(gains10: List<Float>): List<Float> {
    val g = List(10) { gains10.getOrElse(it) { 0f } }
    return listOf(
        ((g[0] + g[1]) / 2f).roundToInt().toFloat(),
        ((g[2] + g[3]) / 2f).roundToInt().toFloat(),
        ((g[4] + g[5]) / 2f).roundToInt().toFloat(),
        ((g[6] + g[7]) / 2f).roundToInt().toFloat(),
        ((g[8] + g[9]) / 2f).roundToInt().toFloat(),
    )
}

// --- Procesador en Vivo (Pantalla 55 — «Epic Bass») ---

val EQ_LIVE_KNOB_FREQUENCIES_HZ = intArrayOf(80, 250, 1000, 3500, 10000)
val EQ_LIVE_KNOB_LABELS = listOf("80 Hz", "250 Hz", "1 kHz", "3,5 kHz", "10 kHz")

@Serializable
data class LiveProcessorState(
    val active: Boolean = true,
    val tubeStripEnabled: Boolean = true,
    val tubeDrivePercent: Int = 30,
    val warmthPercent: Int = 35,
    val sweepHz: Float = 62f,
    val widePercent: Int = 55,
    val restorerLevelPercent: Int = 45,
)

data class LiveProcessorTelemetry(
    val fftSpectrum30To150Hz: List<Float> = List(32) { 0f },
    val bassEnergyFraction: Float = 0f,
    val bassEnergyDb: Float = -60f,
    val peakFraction: Float = 0f,
    val peakDb: Float = -60f,
    val limiterGrDb: Float = 0f,
)

/** Lee las 5 perillas del Procesador en Vivo interpoladas desde las 10 bandas reales del EQ. */
fun extract5KnobsFrom10Bands(gains10: List<Float>): List<Float> {
    val safe10 = List(10) { idx -> gains10.getOrElse(idx) { 0f } }
    val log10Freqs = EQ_FREQUENCIES_HZ.map { ln(it.toDouble()) }
    return EQ_LIVE_KNOB_FREQUENCIES_HZ.map { knobHz ->
        val lk = ln(knobHz.toDouble())
        var idx = 0
        while (idx < log10Freqs.lastIndex - 1 && lk > log10Freqs[idx + 1]) {
            idx++
        }
        val f0 = log10Freqs[idx]
        val f1 = log10Freqs[idx + 1]
        val t = ((lk - f0) / (f1 - f0).coerceAtLeast(1e-6)).toFloat().coerceIn(0f, 1f)
        (safe10[idx] + (safe10[idx + 1] - safe10[idx]) * t).coerceIn(EQ_MIN_DB, EQ_MAX_DB)
    }
}

/**
 * Aplica el movimiento de una de las 5 perillas (80 Hz, 250 Hz, 1 kHz, 3,5 kHz, 10 kHz)
 * directamente sobre la cadena real de 10 bandas usando interpolación suave entre perillas vecinas.
 */
fun applySingleLiveKnobTo10Bands(
    current10: List<Float>,
    knobIndex: Int,
    targetGainDb: Float,
): List<Float> {
    if (knobIndex !in EQ_LIVE_KNOB_FREQUENCIES_HZ.indices) return current10
    val clampedTarget = targetGainDb.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
    val knobs5 = extract5KnobsFrom10Bands(current10).toMutableList()
    knobs5[knobIndex] = clampedTarget

    val logKnobs = EQ_LIVE_KNOB_FREQUENCIES_HZ.map { ln(it.toDouble()) }
    return EQ_FREQUENCIES_HZ.mapIndexed { idx10, freqHz ->
        val lf = ln(freqHz.toDouble())
        val baseVal = when {
            lf <= logKnobs.first() -> knobs5.first()
            lf >= logKnobs.last() -> knobs5.last()
            else -> {
                var kIdx = 0
                while (kIdx < logKnobs.lastIndex - 1 && lf > logKnobs[kIdx + 1]) {
                    kIdx++
                }
                val f0 = logKnobs[kIdx]
                val f1 = logKnobs[kIdx + 1]
                val t = ((lf - f0) / (f1 - f0).coerceAtLeast(1e-6)).toFloat().coerceIn(0f, 1f)
                knobs5[kIdx] + (knobs5[kIdx + 1] - knobs5[kIdx]) * t
            }
        }
        // Conserva suavemente la forma previa donde no influye directamente esta perilla
        val dist = kotlin.math.abs(lf - logKnobs[knobIndex])
        val influence = if (dist < 1.35) (1.0 - dist / 1.35).toFloat() else 0f
        val prev = current10.getOrElse(idx10) { 0f }
        (prev + (baseVal - prev) * influence.coerceAtLeast(0.55f)).coerceIn(EQ_MIN_DB, EQ_MAX_DB)
    }
}

