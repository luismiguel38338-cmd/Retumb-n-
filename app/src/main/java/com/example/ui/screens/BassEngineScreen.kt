package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackUiState
import com.example.model.BassEngineState
import com.example.ui.components.BottomNavTab
import com.example.ui.components.DspCompactMiniPlayer
import com.example.ui.components.DspRackSwitcher
import com.example.ui.components.DspRackTab
import com.example.ui.components.RetumberoBottomBar
import com.example.ui.components.RotaryKnob
import com.example.ui.navigation.RetumberoRoute
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt

/**
 * Pantalla 4 (PDF pág. 6): DSP — MOTOR DE BAJO.
 * - Pastilla superior «MOTOR DE BAJO ACTIVO» con interruptor maestro del sintetizador sub-armónico
 * - Porcentaje gigante blanco (ej. 100%)
 * - Perilla central grande INTENSIDAD (0–100%) con aro rojo brillante
 * - Medidor horizontal de nivel de bajo en vivo (24 barras rojas reaccionando al audio real)
 * - Dos perillas inferiores: CORTE (35–80 Hz, ref. 45 Hz) y ANCHO (0–100%, ref. 50%)
 * - Mini reproductor inferior + barra de 5 pestañas fijas
 */
@Composable
fun BassEngineScreen(
    bassState: BassEngineState,
    eqMasterEnabled: Boolean,
    bassMeterBars: List<Float>,
    playbackState: PlaybackUiState,
    isFavorite: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onIntensityChange: (Int) -> Unit,
    onSweepHzChange: (Float) -> Unit,
    onWidthChange: (Int) -> Unit,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenPlayer: () -> Unit,
    onSelectDspRoute: (RetumberoRoute) -> Unit,
    onNavigateTab: (RetumberoRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val effectiveActive = bassState.enabled && eqMasterEnabled
    val pillShape = RoundedCornerShape(50)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.statusBars),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            DspRackSwitcher(
                activeTab = DspRackTab.MOTOR,
                onSelectRoute = onSelectDspRoute,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Pastilla «MOTOR DE BAJO ACTIVO» (tocar para activar o desactivar)
            Box(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(pillShape)
                    .background(
                        if (effectiveActive) colors.accent.copy(alpha = 0.14f) else Color(0xFF141418)
                    )
                    .border(
                        width = 1.2.dp,
                        color = if (effectiveActive) colors.accentBright.copy(alpha = 0.78f) else Color(0xFF34343E),
                        shape = pillShape,
                    )
                    .testTag("bass_engine_pill_toggle")
                    .clickable { onToggleEnabled(!bassState.enabled) }
                    .padding(horizontal = 20.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                val pillText = when {
                    !eqMasterEnabled -> "EQ GENERAL APAGADO (ORIGINAL)"
                    bassState.enabled -> "MOTOR DE BAJO ACTIVO"
                    else -> "MOTOR DE BAJO APAGADO"
                }
                Text(
                    text = pillText,
                    color = if (effectiveActive) Color(0xFFFF6D6D) else colors.textMuted,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    letterSpacing = 1.1.sp,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Valor gigante de intensidad
            Text(
                text = "${bassState.intensityPercent}%",
                color = if (effectiveActive) Color.White else colors.textMuted,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 54.sp,
                letterSpacing = (-1).sp,
                modifier = Modifier.testTag("bass_engine_intensity_readout"),
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Perilla grande central INTENSIDAD (0–100%)
            RotaryKnob(
                value = bassState.intensityPercent / 100f,
                onValueChange = { fraction ->
                    onIntensityChange((fraction * 100f).roundToInt().coerceIn(0, 100))
                },
                description = "Perilla de intensidad del motor de bajo",
                size = 152.dp,
                ringThickness = 7.dp,
                showTickDots = false,
                modifier = Modifier.testTag("bass_engine_intensity_knob"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "INTENSIDAD",
                color = if (effectiveActive) colors.accentBright else colors.textMuted,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.5.sp,
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Medidor en vivo de nivel de bajo (barras rojas que reaccionan al audio real)
            BassLiveBarMeter(
                bars = bassMeterBars,
                active = effectiveActive,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .height(48.dp)
                    .testTag("bass_engine_live_meter"),
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Perillas inferiores: CORTE (35–80 Hz) y ANCHO (0–100%)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    val sweepNorm = ((bassState.sweepHz - 35f) / 45f).coerceIn(0f, 1f)
                    RotaryKnob(
                        value = sweepNorm,
                        onValueChange = { frac ->
                            val hz = (35f + frac * 45f).roundToInt().toFloat()
                            onSweepHzChange(hz)
                        },
                        description = "Perilla de frecuencia de corte",
                        size = 86.dp,
                        ringThickness = 4.5.dp,
                        showTickDots = false,
                        modifier = Modifier.testTag("bass_engine_sweep_knob"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "CORTE",
                        color = colors.textSecondary,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        letterSpacing = 1.1.sp,
                    )
                    Text(
                        text = "${bassState.sweepHz.roundToInt()} Hz",
                        color = if (effectiveActive) colors.accentBright else colors.textMuted,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    RotaryKnob(
                        value = bassState.widthPercent / 100f,
                        onValueChange = { frac ->
                            onWidthChange((frac * 100f).roundToInt().coerceIn(0, 100))
                        },
                        description = "Perilla de ancho estéreo del bajo",
                        size = 86.dp,
                        ringThickness = 4.5.dp,
                        showTickDots = false,
                        modifier = Modifier.testTag("bass_engine_width_knob"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "ANCHO",
                        color = colors.textSecondary,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        letterSpacing = 1.1.sp,
                    )
                    Text(
                        text = "${bassState.widthPercent}%",
                        color = if (effectiveActive) colors.accentBright else colors.textMuted,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }

        DspCompactMiniPlayer(
            playbackState = playbackState,
            isFavorite = isFavorite,
            onPlayPauseClick = onPlayPauseClick,
            onPreviousClick = onPreviousClick,
            onNextClick = onNextClick,
            onToggleFavorite = onToggleFavorite,
            onBarClick = onOpenPlayer,
            showPreviousAndLabel = false,
            modifier = Modifier.widthIn(max = 620.dp),
        )

        RetumberoBottomBar(
            currentTab = BottomNavTab.DSP,
            onTabSelected = onNavigateTab,
        )
    }
}

@Composable
private fun BassLiveBarMeter(
    bars: List<Float>,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    Canvas(modifier = modifier) {
        val barCount = bars.size.coerceAtLeast(16)
        val totalW = size.width
        val totalH = size.height
        val slotW = totalW / barCount
        val barW = (slotW * 0.62f).coerceAtLeast(3f)
        val corner = CornerRadius(barW / 2f, barW / 2f)

        for (i in 0 until barCount) {
            val amp = if (active) bars.getOrElse(i) { 0f }.coerceIn(0.06f, 1f) else 0.08f
            val x = i * slotW + (slotW - barW) / 2f

            // Fondo tenue oscuro de cada columna
            drawRoundRect(
                color = Color(0xFF280A0C),
                topLeft = Offset(x, 0f),
                size = Size(barW, totalH),
                cornerRadius = corner,
            )

            // Barra activa roja encendida proporcional a la energía del bajo real
            val activeH = (totalH * amp).coerceAtLeast(barW)
            val topY = totalH - activeH
            val barColor = if (active) {
                if (amp > 0.65f) colors.accentBright else colors.accent
            } else {
                Color(0xFF431618)
            }
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(barColor, colors.accentDeep),
                    startY = topY,
                    endY = totalH,
                ),
                topLeft = Offset(x, topY),
                size = Size(barW, activeH),
                cornerRadius = corner,
            )
        }
    }
}
