package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalRetumberoColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive tactile rotary knob with glowing red-orange ring.
 * Supports circular drag around center OR vertical/horizontal drag to adjust smoothly.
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
    val currentValue by rememberUpdatedState(value.coerceIn(0f, 1f))
    val currentCallback by rememberUpdatedState(onValueChange)
    var lastAngle by remember { mutableFloatStateOf(0f) }

    val sizePx = with(LocalDensity.current) { size.toPx() }
    val strokePx = with(LocalDensity.current) { ringThickness.toPx() }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = description }
            .pointerInput(sizePx) {
                val center = Offset(sizePx / 2f, sizePx / 2f)
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val dx = startOffset.x - center.x
                        val dy = startOffset.y - center.y
                        lastAngle = atan2(dy, dx)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val dx = change.position.x - center.x
                        val dy = change.position.y - center.y
                        val distSq = dx * dx + dy * dy
                        if (distSq > 64f) {
                            val newAngle = atan2(dy, dx)
                            var delta = newAngle - lastAngle
                            if (delta > PI) delta -= (2 * PI).toFloat()
                            if (delta < -PI) delta += (2 * PI).toFloat()
                            lastAngle = newAngle
                            // 270 degrees (1.5 * PI) full sweep
                            val nextVal = (currentValue + delta / (1.5f * PI.toFloat())).coerceIn(0f, 1f)
                            currentCallback(nextVal)
                        } else {
                            val verticalDelta = (-dragAmount.y + dragAmount.x) / (sizePx * 1.4f)
                            currentCallback((currentValue + verticalDelta).coerceIn(0f, 1f))
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val radius = this.size.minDimension / 2f
            val center = Offset(radius, radius)
            val arcInset = strokePx * 1.3f
            val arcSize = Size(this.size.width - arcInset * 2f, this.size.height - arcInset * 2f)
            val startAngle = 135f
            val totalSweep = 270f
            val activeSweep = totalSweep * currentValue

            // Outer ambient red-orange glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = 0.28f * (0.35f + 0.65f * currentValue)),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )

            // Background track arc (carved metallic channel)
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

            // Glowing active red arc
            if (activeSweep > 0.5f) {
                drawArc(
                    color = colors.accent.copy(alpha = 0.36f),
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

            // Outer recessed shadow well around knob body
            val knobRadius = radius - arcInset - strokePx * 0.9f
            drawCircle(
                color = Color(0xFF060608),
                radius = knobRadius + 2.5f,
                center = center,
            )

            // Metallic brushed inner dial
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF31313A),
                        Color(0xFF18181E),
                        Color(0xFF0B0B0F),
                    ),
                    start = Offset(center.x - knobRadius, center.y - knobRadius),
                    end = Offset(center.x + knobRadius, center.y + knobRadius),
                ),
                radius = knobRadius,
                center = center,
            )

            // Chamfered metallic rim highlight
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF4C4C58), Color(0xFF202026)),
                    start = Offset(center.x - knobRadius, center.y - knobRadius),
                    end = Offset(center.x + knobRadius, center.y + knobRadius),
                ),
                radius = knobRadius,
                center = center,
                style = Stroke(width = 1.8f),
            )

            // Concentric machined groove + recessed center cap
            drawCircle(
                color = Color(0xFF0C0C10),
                radius = knobRadius * 0.78f,
                center = center,
                style = Stroke(width = 1.6f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1B1B22), Color(0xFF101014)),
                    center = Offset(center.x - knobRadius * 0.18f, center.y - knobRadius * 0.18f),
                    radius = knobRadius * 0.9f,
                ),
                radius = knobRadius * 0.74f,
                center = center,
            )

            // Rotating position marker line with soft red LED halo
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
                color = colors.accent.copy(alpha = 0.42f),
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

            // Machined tick dots around dial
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
                        color = if (frac <= currentValue + 0.01f) colors.accentBright else Color(0xFF3C3C46),
                        radius = 1.9f,
                        center = pt,
                    )
                }
            }
        }
    }
}
