package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LiveProcessorTelemetry
import com.example.model.Track
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoHaptics
import com.example.ui.theme.LocalRetumberoMotion
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Paleta exclusiva tipo «Epic Bass» cristal azul oscuro para la Pantalla 55
object CrystalBassPalette {
    val BgTop = Color(0xFF040915)
    val BgBottom = Color(0xFF071124)
    val PanelDark = Color(0xFF09152B)
    val PanelLight = Color(0xFF102242)
    val CrystalBorder = Color(0xFF28609D)
    val CyanGlow = Color(0xFF34D2FF)
    val CobaltBright = Color(0xFF5CA8FF)
    val DeepBlue = Color(0xFF163D78)
    val TextPrimary = Color(0xFFEAF5FF)
    val TextSecondary = Color(0xFF94B8DE)
    val LedGreen = Color(0xFF2FE68E)
    val LimiterAmber = Color(0xFFFFB03A)
    val LimiterRed = Color(0xFFFF495C)
}

/**
 * Perilla rotatoria estilo cristal azul «Epic Bass».
 * Permite arrastre circular alrededor del centro O arrastre vertical/horizontal directo.
 */
@Composable
fun CrystalRotaryKnob(
    valueFraction: Float, // 0f..1f
    onValueFractionChange: (Float) -> Unit,
    label: String,
    valueText: String,
    modifier: Modifier = Modifier,
    knobSize: Dp = 62.dp,
    bipolarCenter: Boolean = false,
    accentColor: Color = CrystalBassPalette.CyanGlow,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    val haptics = LocalRetumberoHaptics.current
    val motion = LocalRetumberoMotion.current
    val scope = rememberCoroutineScope()
    val clampedVal = valueFraction.coerceIn(0f, 1f)
    val currentVal by rememberUpdatedState(clampedVal)
    val currentCallback by rememberUpdatedState(onValueFractionChange)
    var lastAngle by remember { mutableFloatStateOf(0f) }
    var lastVelocity by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    val displayAnim = remember { Animatable(clampedVal) }

    LaunchedEffect(clampedVal, isDragging) {
        if (isDragging || motion.durationScale == 0f) {
            displayAnim.snapTo(clampedVal)
        } else if (abs(displayAnim.value - clampedVal) > 0.002f) {
            displayAnim.animateTo(
                targetValue = clampedVal,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    val sizePx = with(LocalDensity.current) { knobSize.toPx() }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(knobSize)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .semantics { contentDescription = "$label: $valueText" }
                .pointerInput(sizePx, enabled) {
                    if (!enabled) return@pointerInput
                    val center = Offset(sizePx / 2f, sizePx / 2f)
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            isDragging = true
                            lastVelocity = 0f
                            lastAngle = atan2(startOffset.y - center.y, startOffset.x - center.x)
                            haptics.detent()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val dx = change.position.x - center.x
                            val dy = change.position.y - center.y
                            val distSq = dx * dx + dy * dy
                            val verticalDelta = (-dragAmount.y + dragAmount.x * 0.35f) / (sizePx * 1.65f)
                            val deltaStep = if (distSq > (sizePx * 0.24f) * (sizePx * 0.24f)) {
                                val newAngle = atan2(dy, dx)
                                var delta = newAngle - lastAngle
                                if (delta > PI) delta -= (2f * PI.toFloat())
                                if (delta < -PI) delta += (2f * PI.toFloat())
                                lastAngle = newAngle
                                val circularStep = delta / (1.5f * PI.toFloat())
                                if (abs(circularStep) < 0.25f) circularStep else verticalDelta
                            } else {
                                verticalDelta
                            }
                            lastVelocity = deltaStep.coerceIn(-0.08f, 0.08f)
                            val prev = currentVal
                            val next = (prev + deltaStep).coerceIn(0f, 1f)
                            if ((prev > 0f && next == 0f) || (prev < 1f && next == 1f) || (bipolarCenter && ((prev < 0.5f && next >= 0.5f) || (prev > 0.5f && next <= 0.5f)))) {
                                haptics.detent()
                            }
                            scope.launch { displayAnim.snapTo(next) }
                            currentCallback(next)
                        },
                        onDragEnd = {
                            isDragging = false
                            val coast = (currentVal + lastVelocity * 0.42f).coerceIn(0f, 1f)
                            currentCallback(coast)
                            scope.launch {
                                if (motion.durationScale > 0f) {
                                    displayAnim.animateTo(
                                        coast,
                                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                                    )
                                } else {
                                    displayAnim.snapTo(coast)
                                }
                            }
                        },
                        onDragCancel = { isDragging = false },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val shownVal = displayAnim.value.coerceIn(0f, 1f)
                val r = size.minDimension / 2f
                val center = Offset(r, r)
                val strokeW = 3.2.dp.toPx()
                val arcInset = strokeW * 1.4f
                val arcSize = Size(size.width - arcInset * 2f, size.height - arcInset * 2f)
                val startDeg = 135f
                val sweepTotal = 270f
                val activeColor = if (enabled) accentColor else CrystalBassPalette.TextSecondary.copy(alpha = 0.35f)

                // Resplandor cristalino exterior
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeColor.copy(alpha = if (enabled) (0.24f + if (isDragging) 0.12f else 0f) else 0.06f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = r,
                    ),
                    radius = r,
                    center = center,
                )

                // Pista base
                drawArc(
                    color = Color(0xFF15294C),
                    startAngle = startDeg,
                    sweepAngle = sweepTotal,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )

                // Arco activo (desde el extremo izquierdo o desde el centro en EQ ±12 dB)
                if (bipolarCenter) {
                    val centerDeg = startDeg + sweepTotal * 0.5f
                    val deltaSweep = (shownVal - 0.5f) * sweepTotal
                    if (abs(deltaSweep) > 0.5f) {
                        drawArc(
                            color = activeColor,
                            startAngle = centerDeg,
                            sweepAngle = deltaSweep,
                            useCenter = false,
                            topLeft = Offset(arcInset, arcInset),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }
                } else {
                    val activeSweep = sweepTotal * shownVal
                    if (activeSweep > 0.5f) {
                        drawArc(
                            color = activeColor,
                            startAngle = startDeg,
                            sweepAngle = activeSweep,
                            useCenter = false,
                            topLeft = Offset(arcInset, arcInset),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }
                }

                // Cuerpo metálico azul oscuro biselado
                val dialR = r - arcInset - strokeW * 0.85f
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF1B345F), Color(0xFF0B162C), Color(0xFF060E1D)),
                        start = Offset(center.x - dialR, center.y - dialR),
                        end = Offset(center.x + dialR, center.y + dialR),
                    ),
                    radius = dialR,
                    center = center,
                )
                drawCircle(
                    color = activeColor.copy(alpha = if (isDragging) 0.78f else 0.45f),
                    radius = dialR,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx()),
                )

                // Aguja luminosa
                val ptrDeg = startDeg + sweepTotal * shownVal
                val ptrRad = ptrDeg * (PI / 180.0)
                drawLine(
                    color = activeColor,
                    start = Offset(
                        center.x + (dialR * 0.32f) * cos(ptrRad).toFloat(),
                        center.y + (dialR * 0.32f) * sin(ptrRad).toFloat(),
                    ),
                    end = Offset(
                        center.x + (dialR * 0.86f) * cos(ptrRad).toFloat(),
                        center.y + (dialR * 0.86f) * sin(ptrRad).toFloat(),
                    ),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = CrystalBassPalette.TextPrimary,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            maxLines = 1,
        )
        Text(
            text = valueText,
            color = if (enabled) accentColor else CrystalBassPalette.TextSecondary,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            maxLines = 1,
        )
    }
}

/**
 * Panel «CRISTAL» — FFT en vivo de 30–150 Hz con marcas de frecuencia,
 * medidores «Grave» y «Pico», y reducción de ganancia real del limitador (LIMITER GR).
 */
@Composable
fun CrystalFftPanel(
    telemetry: LiveProcessorTelemetry,
    sweepHz: Float,
    processorActive: Boolean,
    masterEqEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    // Suavizado a ~30-60 fps en la interfaz para un movimiento sedoso de la curva FFT
    val smoothedBins = remember { FloatArray(32) }
    val renderTick = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(telemetry) {
        val bins = telemetry.fftSpectrum30To150Hz
        for (i in smoothedBins.indices) {
            val target = bins.getOrElse(i) { 0f }.coerceIn(0f, 1f)
            val prev = smoothedBins[i]
            smoothedBins[i] = if (target > prev) prev * 0.35f + target * 0.65f else prev * 0.68f + target * 0.32f
        }
        renderTick.floatValue = renderTick.floatValue + 1f
    }

    // Decaimiento visual continuo cuando no llegan nuevas muestras
    LaunchedEffect(processorActive, masterEqEnabled) {
        while (true) {
            withFrameNanos {
                var dirty = false
                for (i in smoothedBins.indices) {
                    if (smoothedBins[i] > 0.004f) {
                        smoothedBins[i] *= 0.965f
                        dirty = true
                    }
                }
                if (dirty) renderTick.floatValue = renderTick.floatValue + 0.01f
            }
        }
    }

    val panelShape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(panelShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0C1C3A), Color(0xFF061022))
                )
            )
            .border(1.3.dp, CrystalBassPalette.CrystalBorder, panelShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (processorActive && masterEqEnabled) CrystalBassPalette.CyanGlow
                            else CrystalBassPalette.TextSecondary.copy(alpha = 0.4f)
                        ),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CRISTAL · FFT EN VIVO",
                    color = CrystalBassPalette.CyanGlow,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp,
                )
            }

            // Reducción REAL del limitador (Protección de bocinas)
            val grDb = telemetry.limiterGrDb.coerceAtLeast(0f)
            val grFormatted = String.format(Locale("es", "DO"), "%.1f", grDb)
            val grColor = when {
                grDb >= 2.0f -> CrystalBassPalette.LimiterRed
                grDb > 0.1f -> CrystalBassPalette.LimiterAmber
                else -> CrystalBassPalette.CyanGlow
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(grColor.copy(alpha = 0.14f))
                    .border(1.dp, grColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("live_limiter_gr_badge"),
            ) {
                Text(
                    text = "LIMITER GR: $grFormatted dB",
                    color = grColor,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Lienzo FFT 30–150 Hz
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF030916))
                .border(1.dp, Color(0xFF193C70), RoundedCornerShape(12.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            val tickSnapshot = renderTick.floatValue
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_EXPRESSION")
                tickSnapshot
                val w = size.width
                val h = size.height

                // Cuadrícula horizontal
                for (row in 1..3) {
                    val y = h * (row / 4f)
                    drawLine(
                        color = Color(0xFF153463),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f,
                    )
                }

                // Marcas verticales para 30, 60, 100, 150 Hz (lineal 30..150 Hz igual al analizador)
                val markFreqs = listOf(30f, 60f, 100f, 150f)
                markFreqs.forEach { f ->
                    val frac = ((f - 30f) / 120f).coerceIn(0f, 1f)
                    val x = w * frac
                    drawLine(
                        color = Color(0xFF1B437C),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1f,
                    )
                }

                // Indicador de frecuencia Sweep del Restaurador de Bajos
                val sweepFrac = ((sweepHz - 30f) / 120f).coerceIn(0f, 1f)
                val sweepX = w * sweepFrac
                drawLine(
                    color = CrystalBassPalette.LedGreen.copy(alpha = 0.55f),
                    start = Offset(sweepX, 0f),
                    end = Offset(sweepX, h),
                    strokeWidth = 1.6.dp.toPx(),
                )

                // Curva FFT suave + relleno degradado azul cristal
                val points = smoothedBins.indices.map { idx ->
                    val x = w * (idx.toFloat() / (smoothedBins.size - 1))
                    val mag = smoothedBins[idx].coerceIn(0f, 1f)
                    val y = h - mag * (h * 0.88f) - 2.dp.toPx()
                    Offset(x, y.coerceIn(2f, h - 2f))
                }

                if (points.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 0 until points.lastIndex) {
                            val p0 = points[i]
                            val p1 = points[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(points.last().x, h)
                        lineTo(points.first().x, h)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                CrystalBassPalette.CyanGlow.copy(alpha = 0.38f),
                                CrystalBassPalette.DeepBlue.copy(alpha = 0.08f),
                                Color.Transparent,
                            )
                        ),
                    )
                    drawPath(
                        path = linePath,
                        color = CrystalBassPalette.CyanGlow,
                        style = Stroke(
                            width = 2.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Etiquetas del eje X: 30, 60, 100, 150 Hz
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("30 Hz", "60 Hz", "100 Hz", "150 Hz").forEach { label ->
                Text(
                    text = label,
                    color = CrystalBassPalette.TextSecondary,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Medidores en vivo: Grave (30–120 Hz) y Pico
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LiveMeterBar(
                title = "Grave",
                fraction = telemetry.bassEnergyFraction,
                dbValue = telemetry.bassEnergyDb,
                barColor = CrystalBassPalette.CyanGlow,
                modifier = Modifier.weight(1f),
            )
            LiveMeterBar(
                title = "Pico",
                fraction = telemetry.peakFraction,
                dbValue = telemetry.peakDb,
                barColor = if (telemetry.peakFraction > 0.85f) CrystalBassPalette.LimiterAmber else CrystalBassPalette.CobaltBright,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LiveMeterBar(
    title: String,
    fraction: Float,
    dbValue: Float,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    val pct = (fraction.coerceIn(0f, 1f) * 100f).roundToInt()
    val dbStr = String.format(Locale("es", "DO"), "%.1f dB", dbValue.coerceIn(-60f, 0f))
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                color = CrystalBassPalette.TextPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
            )
            Text(
                text = "$dbStr · $pct%",
                color = barColor,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF040B1A))
                .border(0.8.dp, Color(0xFF1D4177), RoundedCornerShape(4.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .height(7.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(CrystalBassPalette.DeepBlue, barColor)
                        )
                    ),
            )
        }
    }
}

/**
 * Radio estilo Pioneer en el centro de la Pantalla 55:
 * - Aro luminoso cuyo color cambia suavemente con el nivel de bajo en vivo (azul -> morado -> rosado -> rojo)
 * - Pantalla LED con título en marquesina desplazándose
 * - Controles funcionales: anterior, play/pausa, siguiente
 * - Al tocar el cuerpo del radio navega al Reproductor
 */
@Composable
fun CrystalCenterRadio(
    currentTrack: Track?,
    isPlaying: Boolean,
    bassEnergyFraction: Float,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Transición suave de color del aro luminoso según el nivel de bajo en vivo (30–120 Hz)
    val b = bassEnergyFraction.coerceIn(0f, 1f)
    val targetRingColor = when {
        b < 0.32f -> lerp(Color(0xFF28B9FF), Color(0xFF7B4DFF), b / 0.32f)
        b < 0.65f -> lerp(Color(0xFF7B4DFF), Color(0xFFFF3DA8), (b - 0.32f) / 0.33f)
        else -> lerp(Color(0xFFFF3DA8), Color(0xFFFF2B2B), ((b - 0.65f) / 0.35f).coerceIn(0f, 1f))
    }
    val ringColor by animateColorAsState(
        targetValue = targetRingColor,
        animationSpec = tween(durationMillis = 150),
        label = "radio_bass_ring_color",
    )

    val outerShape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF111B2E), Color(0xFF070C18), Color(0xFF040812))
                )
            )
            .border(1.5.dp, ringColor.copy(alpha = 0.72f), outerShape)
            .clickable(onClick = onOpenPlayer)
            .testTag("live_center_radio_card")
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Aro luminoso estilo car-audio con animación reactiva al bajo
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF080F1E))
                    .border(3.dp, ringColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ringColor.copy(alpha = 0.45f),
                                Color.Transparent,
                            ),
                        ),
                    )
                    drawRoundRect(
                        color = ringColor.copy(alpha = 0.9f),
                        topLeft = Offset(size.width * 0.28f, size.height * 0.43f),
                        size = Size(size.width * 0.44f, size.height * 0.14f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                }
            }

            // Pantalla LED de puntos con marquesina desplazándose
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF030812))
                    .border(1.dp, ringColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (isPlaying) "REPRODUCIENDO · TELÉFONO" else "RADIO PIONEER · TOCA PARA ABRIR",
                    color = ringColor,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                val marqueeTitle = if (currentTrack != null) {
                    "${currentTrack.title}  —  ${currentTrack.artist}     "
                } else {
                    "Sin canción seleccionada · Toca para ir al reproductor     "
                }
                Text(
                    text = marqueeTitle,
                    color = CrystalBassPalette.TextPrimary,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee(iterations = Int.MAX_VALUE),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Botonera de transporte funcional
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onPreviousClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("live_radio_prev"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Anterior",
                    tint = CrystalBassPalette.TextPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(ringColor.copy(alpha = 0.22f))
                    .border(1.5.dp, ringColor, CircleShape)
                    .clickable(onClick = onPlayPauseClick)
                    .testTag("live_radio_play_pause"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }

            IconButton(
                onClick = onNextClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("live_radio_next"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Siguiente",
                    tint = CrystalBassPalette.TextPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}
