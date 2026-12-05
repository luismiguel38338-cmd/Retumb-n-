package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.model.EQ_MAX_DB
import com.example.model.EQ_MIN_DB
import com.example.ui.theme.LocalRetumberoColors

/**
 * Live glowing orange-red frequency response curve rendered over a dark studio grid
 * (Screen 3 — ECUALIZADOR, PDF page 4).
 */
@Composable
fun EqCurveCanvas(
    bandGainsDb: List<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val animatedGains = bandGainsDb.map { target ->
        animateFloatAsState(
            targetValue = if (enabled) target else 0f,
            animationSpec = tween(durationMillis = 160),
            label = "eq_curve_band",
        ).value
    }

    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(shape)
            .background(Color(0xFF0E0E11))
            .border(1.dp, colors.border.copy(alpha = 0.65f), shape),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val padH = 16.dp.toPx()
            val padV = 14.dp.toPx()
            val usableW = (w - padH * 2).coerceAtLeast(1f)
            val usableH = (h - padV * 2).coerceAtLeast(1f)

            // Grid lines
            val hLines = 4
            for (i in 0..hLines) {
                val y = padV + (usableH * i / hLines)
                drawLine(
                    color = if (i == 2) Color(0xFF2D2D36) else Color(0xFF1A1A20),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = if (i == 2) 1.2f else 0.8f,
                )
            }
            val count = animatedGains.size.coerceAtLeast(2)
            val points = animatedGains.mapIndexed { idx, db ->
                val x = padH + usableW * (idx.toFloat() / (count - 1))
                val norm = ((db - EQ_MIN_DB) / (EQ_MAX_DB - EQ_MIN_DB)).coerceIn(0f, 1f)
                val y = padV + usableH * (1f - norm)
                drawLine(
                    color = Color(0xFF1A1A20),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 0.8f,
                )
                Offset(x, y)
            }

            // Build smooth cubic Bezier curve
            val strokePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(strokePath)
                lineTo(points.last().x, h)
                lineTo(points.first().x, h)
                close()
            }

            val lineColor = if (enabled) colors.accentBright else colors.textMuted

            // Under-curve glow fill
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = if (enabled) 0.32f else 0.10f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = h,
                ),
            )

            // Outer bloom stroke
            drawPath(
                path = strokePath,
                color = lineColor.copy(alpha = if (enabled) 0.35f else 0.12f),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
            )

            // Sharp bright core stroke
            drawPath(
                path = strokePath,
                color = lineColor,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
            )

            // Glowing node dots
            points.forEach { pt ->
                drawCircle(
                    color = lineColor.copy(alpha = 0.35f),
                    radius = 5.dp.toPx(),
                    center = pt,
                )
                drawCircle(
                    color = if (enabled) Color(0xFFFFB28A) else colors.textMuted,
                    radius = 2.3.dp.toPx(),
                    center = pt,
                )
            }
        }
    }
}
