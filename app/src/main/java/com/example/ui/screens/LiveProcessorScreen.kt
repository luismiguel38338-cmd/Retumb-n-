package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackUiState
import com.example.model.EQ_LIVE_KNOB_LABELS
import com.example.model.EQ_MAX_DB
import com.example.model.EQ_MIN_DB
import com.example.model.EqualizerState
import com.example.model.LiveProcessorState
import com.example.model.LiveProcessorTelemetry
import com.example.model.extract5KnobsFrom10Bands
import com.example.ui.components.CrystalBassPalette
import com.example.ui.components.CrystalCenterRadio
import com.example.ui.components.CrystalFftPanel
import com.example.ui.components.CrystalRotaryKnob
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pantalla 55 — «PROCESADOR EN VIVO» (temática cristal azul oscuro tipo «Epic Bass»).
 * Excepción visual aprobada sobre el tema naranja-rojo; actúa en tiempo real sobre
 * la misma cadena DSP, respetando interruptor general del EQ, Protección de bocinas y Límite seguro.
 */
@Composable
fun LiveProcessorScreen(
    liveState: LiveProcessorState,
    telemetry: LiveProcessorTelemetry,
    equalizerState: EqualizerState,
    playbackState: PlaybackUiState,
    onBack: () -> Unit,
    onToggleMasterEq: (Boolean) -> Unit,
    onSetLiveActive: (Boolean) -> Unit,
    onSetTubeStripEnabled: (Boolean) -> Unit,
    onSetTubeDrivePercent: (Int) -> Unit,
    onSetWarmthPercent: (Int) -> Unit,
    onUpdateLiveEqKnob: (Int, Float) -> Unit,
    onSetSweepHz: (Float) -> Unit,
    onSetWidePercent: (Int) -> Unit,
    onSetRestorerLevelPercent: (Int) -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val eqEnabled = equalizerState.enabled
    val controlsInteractable = eqEnabled && liveState.active
    val eqKnobs5 = extract5KnobsFrom10Bands(equalizerState.bandGainsDb)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        CrystalBassPalette.BgTop,
                        CrystalBassPalette.BgBottom,
                        Color(0xFF030710),
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            // 0) Encabezado: Volver + Flama + RETUMBERO RD + Interruptor «Activo»
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("live_processor_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = CrystalBassPalette.TextPrimary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CrystalBassPalette.CyanGlow.copy(alpha = 0.16f))
                            .border(1.dp, CrystalBassPalette.CyanGlow.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = CrystalBassPalette.CyanGlow,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "RETUMBERO RD",
                            color = CrystalBassPalette.CyanGlow,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                        )
                        Text(
                            text = "PROCESADOR EN VIVO",
                            color = CrystalBassPalette.TextPrimary,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(CrystalBassPalette.PanelDark)
                        .border(
                            1.dp,
                            if (liveState.active) CrystalBassPalette.CyanGlow.copy(alpha = 0.65f)
                            else CrystalBassPalette.CrystalBorder.copy(alpha = 0.45f),
                            RoundedCornerShape(14.dp),
                        )
                        .padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                ) {
                    Text(
                        text = "Activo",
                        color = if (liveState.active) CrystalBassPalette.CyanGlow else CrystalBassPalette.TextSecondary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = liveState.active,
                        onCheckedChange = onSetLiveActive,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = CrystalBassPalette.CyanGlow.copy(alpha = 0.7f),
                            uncheckedThumbColor = CrystalBassPalette.TextSecondary,
                            uncheckedTrackColor = Color(0xFF0A1935),
                        ),
                        modifier = Modifier.testTag("live_processor_master_switch"),
                    )
                }
            }

            // Aviso si el interruptor general del Ecualizador está apagado
            if (!eqEnabled) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF281915))
                        .border(1.2.dp, CrystalBassPalette.LimiterAmber, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("live_master_eq_disabled_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = CrystalBassPalette.LimiterAmber,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "El ecualizador está desactivado",
                                color = Color.White,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = "Enciéndelo para procesar el sonido en vivo",
                                color = Color(0xFFFFD8A8),
                                fontSize = 11.sp,
                            )
                        }
                    }
                    Switch(
                        checked = false,
                        onCheckedChange = { onToggleMasterEq(true) },
                        colors = SwitchDefaults.colors(
                            uncheckedThumbColor = CrystalBassPalette.LimiterAmber,
                            uncheckedTrackColor = Color(0xFF3E261B),
                        ),
                        modifier = Modifier.testTag("live_enable_master_eq_switch"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Cuerpo atenuado si el EQ maestro está desactivado o el procesador está en bypass
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (eqEnabled) (if (liveState.active) 1f else 0.62f) else 0.42f),
            ) {
                // 1) PANEL «CRISTAL» — FFT EN VIVO
                CrystalFftPanel(
                    telemetry = telemetry,
                    sweepHz = liveState.sweepHz,
                    processorActive = liveState.active,
                    masterEqEnabled = eqEnabled,
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 2) FRANJA «RETUMBE · TUBE-58» — TUBO Y EQ DE 5 PERILLAS
                val stripShape = RoundedCornerShape(18.dp)
                val stripInteractive = controlsInteractable && liveState.tubeStripEnabled
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(stripShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF0E2042), Color(0xFF071228))
                            )
                        )
                        .border(1.3.dp, CrystalBassPalette.CrystalBorder, stripShape)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "RETUMBE · TUBE-58",
                                color = CrystalBassPalette.TextPrimary,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 0.8.sp,
                            )
                            Text(
                                text = "Saturación cálida y EQ real de 5 perillas",
                                color = CrystalBassPalette.TextSecondary,
                                fontSize = 10.5.sp,
                            )
                        }

                        // Display LED «ON/OFF» de la franja Tube-58
                        val stripOn = liveState.tubeStripEnabled
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (stripOn) Color(0xFF082D22) else Color(0xFF171E2E))
                                .border(
                                    1.2.dp,
                                    if (stripOn) CrystalBassPalette.LedGreen else CrystalBassPalette.TextSecondary.copy(alpha = 0.4f),
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable(enabled = controlsInteractable) {
                                    onSetTubeStripEnabled(!stripOn)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("live_tube_strip_toggle"),
                        ) {
                            Text(
                                text = if (stripOn) "LED ON" else "LED OFF",
                                color = if (stripOn) CrystalBassPalette.LedGreen else CrystalBassPalette.TextSecondary,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Perillas Tube y Calidez
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        CrystalRotaryKnob(
                            valueFraction = liveState.tubeDrivePercent / 100f,
                            onValueFractionChange = { f -> onSetTubeDrivePercent((f * 100f).roundToInt()) },
                            label = "Tube",
                            valueText = "${liveState.tubeDrivePercent}%",
                            knobSize = 68.dp,
                            enabled = stripInteractive,
                            testTag = "live_knob_tube",
                        )
                        CrystalRotaryKnob(
                            valueFraction = liveState.warmthPercent / 100f,
                            onValueFractionChange = { f -> onSetWarmthPercent((f * 100f).roundToInt()) },
                            label = "Calidez",
                            valueText = "${liveState.warmthPercent}%",
                            knobSize = 68.dp,
                            enabled = stripInteractive,
                            testTag = "live_knob_warmth",
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Cinco perillas de EQ (80 Hz, 250 Hz, 1 kHz, 3,5 kHz, 10 kHz) conectadas al EQ real
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        EQ_LIVE_KNOB_LABELS.forEachIndexed { idx, freqLabel ->
                            val gainDb = eqKnobs5.getOrElse(idx) { 0f }
                            val norm = ((gainDb - EQ_MIN_DB) / (EQ_MAX_DB - EQ_MIN_DB)).coerceIn(0f, 1f)
                            val sign = if (gainDb > 0.05f) "+" else ""
                            val dbText = "$sign${String.format(Locale("es", "DO"), "%.1f", gainDb)} dB"
                            CrystalRotaryKnob(
                                valueFraction = norm,
                                onValueFractionChange = { f ->
                                    val nextGain = EQ_MIN_DB + f * (EQ_MAX_DB - EQ_MIN_DB)
                                    onUpdateLiveEqKnob(idx, nextGain)
                                },
                                label = freqLabel,
                                valueText = dbText,
                                knobSize = 52.dp,
                                bipolarCenter = true,
                                accentColor = CrystalBassPalette.CobaltBright,
                                enabled = stripInteractive,
                                testTag = "live_eq_knob_$idx",
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3) EL RADIO (VISUAL, EN EL CENTRO)
                CrystalCenterRadio(
                    currentTrack = playbackState.currentTrack,
                    isPlaying = playbackState.isPlaying,
                    bassEnergyFraction = telemetry.bassEnergyFraction,
                    onPreviousClick = onPreviousClick,
                    onPlayPauseClick = onPlayPauseClick,
                    onNextClick = onNextClick,
                    onOpenPlayer = onOpenPlayer,
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 4) PANEL «Bass Restorer» — RESTAURADOR ARMÓNICO DE BAJOS
                val restorerShape = RoundedCornerShape(18.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(restorerShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF0E2042), Color(0xFF061022))
                            )
                        )
                        .border(1.3.dp, CrystalBassPalette.CrystalBorder, restorerShape)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Bass Restorer",
                                color = CrystalBassPalette.CyanGlow,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                letterSpacing = 0.6.sp,
                            )
                            Text(
                                text = "Restaurador armónico bajo Protección de bocinas",
                                color = CrystalBassPalette.TextSecondary,
                                fontSize = 10.5.sp,
                            )
                        }
                        Text(
                            text = "${liveState.sweepHz.roundToInt()} Hz",
                            color = CrystalBassPalette.LedGreen,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        CrystalRotaryKnob(
                            valueFraction = ((liveState.sweepHz - 40f) / 70f).coerceIn(0f, 1f),
                            onValueFractionChange = { f -> onSetSweepHz(40f + f * 70f) },
                            label = "Sweep",
                            valueText = "${liveState.sweepHz.roundToInt()} Hz",
                            knobSize = 68.dp,
                            accentColor = CrystalBassPalette.LedGreen,
                            enabled = controlsInteractable,
                            testTag = "live_knob_sweep",
                        )
                        CrystalRotaryKnob(
                            valueFraction = liveState.widePercent / 100f,
                            onValueFractionChange = { f -> onSetWidePercent((f * 100f).roundToInt()) },
                            label = "Wide",
                            valueText = "${liveState.widePercent}%",
                            knobSize = 68.dp,
                            accentColor = CrystalBassPalette.CyanGlow,
                            enabled = controlsInteractable,
                            testTag = "live_knob_wide",
                        )
                        CrystalRotaryKnob(
                            valueFraction = liveState.restorerLevelPercent / 100f,
                            onValueFractionChange = { f -> onSetRestorerLevelPercent((f * 100f).roundToInt()) },
                            label = "Level",
                            valueText = "${liveState.restorerLevelPercent}%",
                            knobSize = 68.dp,
                            accentColor = CrystalBassPalette.CyanGlow,
                            enabled = controlsInteractable,
                            testTag = "live_knob_level",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}
