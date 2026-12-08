package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackUiState
import com.example.model.BassEngineState
import com.example.ui.components.DspCompactMiniPlayer
import com.example.ui.components.DspRackSwitcher
import com.example.ui.components.DspRackTab
import com.example.ui.components.RetumberoSurfaceCard
import com.example.ui.components.RotaryKnob
import com.example.ui.components.retumberoInteractive
import com.example.ui.navigation.RetumberoRoute
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoHaptics
import com.example.ui.theme.LocalRetumberoMotion
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.retumberoScreenBackgroundBrush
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
    bassPunch: Float = 0f,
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
    artModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val motion = LocalRetumberoMotion.current
    val haptics = LocalRetumberoHaptics.current
    val effectiveActive = bassState.enabled && eqMasterEnabled
    val pillShape = RoundedCornerShape(50)

    val pillFill by animateColorAsState(
        targetValue = if (effectiveActive) colors.accent.copy(alpha = 0.16f) else Color(0xFF141418),
        animationSpec = tween(durationMillis = motion.duration(220)),
        label = "bass_pill_fill",
    )
    val pillBorder by animateColorAsState(
        targetValue = if (effectiveActive) colors.accentBright.copy(alpha = 0.85f) else Color(0xFF34343E),
        animationSpec = tween(durationMillis = motion.duration(220)),
        label = "bass_pill_border",
    )
    val readoutColor by animateColorAsState(
        targetValue = if (effectiveActive) Color.White else colors.textMuted,
        animationSpec = tween(durationMillis = motion.duration(200)),
        label = "bass_readout_color",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(retumberoScreenBackgroundBrush(hero = true))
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

            Spacer(modifier = Modifier.height(14.dp))

            // Pastilla «MOTOR DE BAJO ACTIVO» (tocar para activar o desactivar)
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(pillShape)
                    .background(pillFill)
                    .border(
                        width = 1.2.dp,
                        color = pillBorder,
                        shape = pillShape,
                    )
                    .retumberoInteractive(
                        cornerRadius = 24.dp,
                        pressedScale = 0.96f,
                        hapticOnClick = false,
                        onClick = {
                            haptics.toggle()
                            onToggleEnabled(!bassState.enabled)
                        },
                    )
                    .testTag("bass_engine_pill_toggle")
                    .padding(horizontal = 20.dp, vertical = 10.dp),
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

            Spacer(modifier = Modifier.height(12.dp))

            // Valor gigante de intensidad
            Text(
                text = "${bassState.intensityPercent}%",
                color = readoutColor,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 54.sp,
                letterSpacing = (-1).sp,
                modifier = Modifier.testTag("bass_engine_intensity_readout"),
            )

            Spacer(modifier = Modifier.height(6.dp))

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

            Spacer(modifier = Modifier.height(16.dp))

            // Medidor en vivo + conos de subwoofer reaccionando en tiempo real al golpe de bajo
            RetumberoSurfaceCard(
                highlighted = effectiveActive,
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val livePulse = if (effectiveActive) bassPunch else 0f
                    val intensityScale = bassState.intensityPercent / 100f

                    SubwooferConePulse(
                        bassPunch = livePulse,
                        intensityFraction = intensityScale,
                        active = effectiveActive,
                    )

                    BassLiveBarMeter(
                        bars = bassMeterBars,
                        active = effectiveActive,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("bass_engine_live_meter"),
                    )

                    SubwooferConePulse(
                        bassPunch = livePulse,
                        intensityFraction = intensityScale,
                        active = effectiveActive,
                    )
                }
            }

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
            artModifier = artModifier,
            modifier = Modifier.widthIn(max = 620.dp),
        )
    }
}

@Composable
private fun SubwooferConePulse(
    bassPunch: Float,
    intensityFraction: Float,
    active: Boolean,
) {
    val colors = LocalRetumberoColors.current
    val motion = LocalRetumberoMotion.current

    val targetScale = if (active) {
        1f + (bassPunch.coerceIn(0f, 1f) * (0.09f + 0.08f * intensityFraction))
    } else {
        1f
    }
    val coneScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (motion.durationScale == 0f) {
            tween(0)
        } else {
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessHigh)
        },
        label = "woofer_cone_scale",
    )

    Canvas(
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = coneScale
                scaleY = coneScale
            },
    ) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Aro exterior de suspensión del woofer
        drawCircle(
            color = Color(0xFF0A0A0E),
            radius = radius,
            center = center,
        )
        drawCircle(
            color = if (active) colors.accentBright.copy(alpha = 0.45f + bassPunch * 0.45f) else Color(0xFF282832),
            radius = radius - 1.5.dp.toPx(),
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
        // Cono interior
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF23232B), Color(0xFF101014)),
                center = center,
                radius = radius * 0.78f,
            ),
            radius = radius * 0.76f,
            center = center,
        )
        // Domo central con brillo rojo reactivo
        drawCircle(
            color = if (active) colors.accent.copy(alpha = 0.4f + bassPunch * 0.6f) else Color(0xFF331418),
            radius = radius * 0.30f,
            center = center,
        )
        drawCircle(
            color = if (active) colors.accentBright else colors.textMuted,
            radius = radius * 0.13f,
            center = center,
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
