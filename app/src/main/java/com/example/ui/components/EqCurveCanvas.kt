package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import com.example.ui.theme.LocalRetumberoMotion
import kotlin.math.abs

/**
 * Curva de respuesta EQ animada a 60 fps reales usando un único bucle de frame
 * sobre FloatArray para transiciones suaves entre presets y bandas.
 */
@Composable
fun EqCurveCanvas(
    bandGainsDb: List<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val motion = LocalRetumberoMotion.current

    val bandCount = bandGainsDb.size.coerceAtLeast(2)
    val displayed = remember(bandCount) { FloatArray(bandCount) { idx -> if (enabled) bandGainsDb.getOrElse(idx) { 0f } else 0f } }
    var drawTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(bandGainsDb, enabled, motion.durationScale) {
        if (motion.durationScale == 0f) {
            for (i in 0 until bandCount) {
                displayed[i] = if (enabled) bandGainsDb.getOrElse(i) { 0f } else 0f
            }
            drawTick++
            return@LaunchedEffect
        }
        var settling = true
        while (settling) {
            withFrameNanos {
                var maxDiff = 0f
                for (i in 0 until bandCount) {
                    val target = if (enabled) bandGainsDb.getOrElse(i) { 0f } else 0f
                    val next = displayed[i] + (target - displayed[i]) * 0.28f
                    val diff = abs(target - next)
                    if (diff > maxDiff) maxDiff = diff
                    displayed[i] = if (diff < 0.02f) target else next
                }
                drawTick++
                settling = maxDiff >= 0.02f
            }
        }
    }

    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(shape)
            .background(Color(0xFF0E0E12))
            .border(1.dp, if (enabled) colors.crimsonBorder.copy(alpha = 0.7f) else colors.border, shape),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Lee drawTick dentro de DrawScope para redibujar a 60 fps sin recomponer el padre
            @Suppress("UNUSED_VARIABLE")
            val tick = drawTick
            val w = size.width
            val h = size.height
            val padH = 14.dp.toPx()
            val padV = 12.dp.toPx()
            val usableW = (w - padH * 2).coerceAtLeast(1f)
            val usableH = (h - padV * 2).coerceAtLeast(1f)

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

            val points = ArrayList<Offset>(displayed.size)
            val verticalStep = (displayed.size / 10).coerceAtLeast(1)
            for (idx in displayed.indices) {
                val x = padH + usableW * (idx.toFloat() / (displayed.size - 1))
                val db = displayed[idx]
                val norm = ((db - EQ_MIN_DB) / (EQ_MAX_DB - EQ_MIN_DB)).coerceIn(0f, 1f)
                val y = padV + usableH * (1f - norm)
                if (idx % verticalStep == 0 || idx == displayed.lastIndex) {
                    drawLine(
                        color = Color(0xFF1A1A20),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 0.8f,
                    )
                }
                points.add(Offset(x, y))
            }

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

            drawPath(
                path = strokePath,
                color = lineColor.copy(alpha = if (enabled) 0.38f else 0.12f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
            )

            drawPath(
                path = strokePath,
                color = lineColor,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
            )

            if (points.size <= 16) {
                points.forEach { pt ->
                    drawCircle(
                        color = lineColor.copy(alpha = 0.35f),
                        radius = 4.5.dp.toPx(),
                        center = pt,
                    )
                    drawCircle(
                        color = if (enabled) Color(0xFFFFB28A) else colors.textMuted,
                        radius = 2.dp.toPx(),
                        center = pt,
                    )
                }
            }
        }
    }
}
