package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoHaptics
import com.example.ui.theme.LocalRetumberoMotion
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Perilla rotatoria táctil con aro luminoso rojo carmesí:
 * - Gira siguiendo el dedo con respuesta inmediata
 * - Al soltar aplica leve inercia y rebote elástico suave (sin saltos)
 * - Vibra suavemente al tocar los topes (0% / 100%) o punto medio
 */
@Composable
fun RotaryKnob(
    value: Float, // 0f..1f
    onValueChange: (Float) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    ringThickness: Dp = 5.dp,
    showTickDots: Boolean = true,
) {
    val colors = LocalRetumberoColors.current
    val motion = LocalRetumberoMotion.current
    val haptics = LocalRetumberoHaptics.current
    val scope = rememberCoroutineScope()

    val clampedTarget = value.coerceIn(0f, 1f)
    val currentValue by rememberUpdatedState(clampedTarget)
    val currentCallback by rememberUpdatedState(onValueChange)
    var lastAngle by remember { mutableFloatStateOf(0f) }
    var lastVelocity by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val displayAnim = remember { Animatable(clampedTarget) }
    val touchScale = remember { Animatable(1f) }

    LaunchedEffect(clampedTarget, isDragging) {
        if (isDragging || motion.durationScale == 0f) {
            displayAnim.snapTo(clampedTarget)
        } else if (abs(displayAnim.value - clampedTarget) > 0.002f) {
            displayAnim.animateTo(
                targetValue = clampedTarget,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    val sizePx = with(LocalDensity.current) { size.toPx() }
    val strokePx = with(LocalDensity.current) { ringThickness.toPx() }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                val s = touchScale.value
                scaleX = s
                scaleY = s
            }
            .semantics { contentDescription = description }
            .pointerInput(sizePx) {
                val center = Offset(sizePx / 2f, sizePx / 2f)
                detectDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        lastVelocity = 0f
                        val dx = startOffset.x - center.x
                        val dy = startOffset.y - center.y
                        lastAngle = atan2(dy, dx)
                        haptics.detent()
                        scope.launch {
                            touchScale.animateTo(0.97f, tween(motion.duration(90)))
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val dx = change.position.x - center.x
                        val dy = change.position.y - center.y
                        val distSq = dx * dx + dy * dy
                        val deltaVal = if (distSq > 64f) {
                            val newAngle = atan2(dy, dx)
                            var delta = newAngle - lastAngle
                            if (delta > PI) delta -= (2 * PI).toFloat()
                            if (delta < -PI) delta += (2 * PI).toFloat()
                            lastAngle = newAngle
                            delta / (1.5f * PI.toFloat())
                        } else {
                            (-dragAmount.y + dragAmount.x) / (sizePx * 1.4f)
                        }
                        lastVelocity = deltaVal.coerceIn(-0.08f, 0.08f)
                        val prevVal = currentValue
                        val nextVal = (prevVal + deltaVal).coerceIn(0f, 1f)
                        if ((prevVal > 0f && nextVal == 0f) || (prevVal < 1f && nextVal == 1f)) {
                            haptics.detent()
                        } else if ((prevVal < 0.5f && nextVal >= 0.5f) || (prevVal > 0.5f && nextVal <= 0.5f)) {
                            haptics.detent()
                        }
                        scope.launch { displayAnim.snapTo(nextVal) }
                        currentCallback(nextVal)
                    },
                    onDragEnd = {
                        isDragging = false
                        val coastTarget = (currentValue + lastVelocity * 0.45f).coerceIn(0f, 1f)
                        currentCallback(coastTarget)
                        scope.launch {
                            touchScale.animateTo(
                                1f,
                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            )
                        }
                        scope.launch {
                            if (motion.durationScale > 0f) {
                                val overshoot = (coastTarget + lastVelocity * 0.16f).coerceIn(0f, 1f)
                                if (abs(overshoot - coastTarget) > 0.004f) {
                                    displayAnim.animateTo(overshoot, tween(70))
                                }
                                displayAnim.animateTo(
                                    coastTarget,
                                    spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                            } else {
                                displayAnim.snapTo(coastTarget)
                            }
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        scope.launch { touchScale.animateTo(1f, tween(90)) }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val shownValue = displayAnim.value.coerceIn(0f, 1f)
            val radius = this.size.minDimension / 2f
            val center = Offset(radius, radius)
            val arcInset = strokePx * 1.3f
            val arcSize = Size(this.size.width - arcInset * 2f, this.size.height - arcInset * 2f)
            val startAngle = 135f
            val totalSweep = 270f
            val activeSweep = totalSweep * shownValue

            // Resplandor ambiental rojo-carmesí
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = (0.30f + if (isDragging) 0.12f else 0f) * (0.35f + 0.65f * shownValue)),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )

            // Canal metálico de fondo
            drawArc(
                color = Color(0xFF1D1D24),
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = strokePx * 1.15f, cap = StrokeCap.Round),
            )
            drawArc(
                color = Color(0xFF282830),
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Arco rojo activo con halo
            if (activeSweep > 0.5f) {
                drawArc(
                    color = colors.accent.copy(alpha = if (isDragging) 0.48f else 0.36f),
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = strokePx * 2.2f, cap = StrokeCap.Round),
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(colors.accentDeep, colors.accent, colors.accentBright),
                        center = center,
                    ),
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }

            // Hueco exterior sombreado
            val knobRadius = radius - arcInset - strokePx * 0.9f
            drawCircle(
                color = Color(0xFF060608),
                radius = knobRadius + 2.5f,
                center = center,
            )

            // Dial metálico cepillado
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF33333D),
                        Color(0xFF18181E),
                        Color(0xFF0B0B0F),
                    ),
                    start = Offset(center.x - knobRadius, center.y - knobRadius),
                    end = Offset(center.x + knobRadius, center.y + knobRadius),
                ),
                radius = knobRadius,
                center = center,
            )

            // Bisel metálico superior
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        if (isDragging) colors.accentBright.copy(alpha = 0.65f) else Color(0xFF525260),
                        Color(0xFF202026),
                    ),
                    start = Offset(center.x - knobRadius, center.y - knobRadius),
                    end = Offset(center.x + knobRadius, center.y + knobRadius),
                ),
                radius = knobRadius,
                center = center,
                style = Stroke(width = 1.8f),
            )

            // Surco concéntrico y tapa central
            drawCircle(
                color = Color(0xFF0C0C10),
                radius = knobRadius * 0.78f,
                center = center,
                style = Stroke(width = 1.6f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1D1D25), Color(0xFF101014)),
                    center = Offset(center.x - knobRadius * 0.18f, center.y - knobRadius * 0.18f),
                    radius = knobRadius * 0.9f,
                ),
                radius = knobRadius * 0.74f,
                center = center,
            )

            // Aguja indicadora rotatoria con halo LED rojo
            val pointerDeg = startAngle + activeSweep
            val pointerRad = pointerDeg * (PI / 180.0)
            val pStart = Offset(
                center.x + (knobRadius * 0.38f) * cos(pointerRad).toFloat(),
                center.y + (knobRadius * 0.38f) * sin(pointerRad).toFloat(),
            )
            val pEnd = Offset(
                center.x + (knobRadius * 0.84f) * cos(pointerRad).toFloat(),
                center.y + (knobRadius * 0.84f) * sin(pointerRad).toFloat(),
            )
            drawLine(
                color = colors.accent.copy(alpha = 0.45f),
                start = pStart,
                end = pEnd,
                strokeWidth = strokePx * 1.45f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = colors.accentBright,
                start = pStart,
                end = pEnd,
                strokeWidth = strokePx * 0.68f,
                cap = StrokeCap.Round,
            )

            // Puntos guía alrededor del dial
            if (showTickDots) {
                val ticks = 9
                val tickR = radius - strokePx * 0.25f
                for (i in 0..ticks) {
                    val frac = i.toFloat() / ticks
                    val deg = startAngle + frac * totalSweep
                    val rad = deg * (PI / 180.0)
                    val pt = Offset(
                        center.x + tickR * cos(rad).toFloat(),
                        center.y + tickR * sin(rad).toFloat(),
                    )
                    drawCircle(
                        color = if (frac <= shownValue + 0.01f) colors.accentBright else Color(0xFF3C3C46),
                        radius = 1.9f,
                        center = pt,
                    )
                }
            }
        }
    }
}
