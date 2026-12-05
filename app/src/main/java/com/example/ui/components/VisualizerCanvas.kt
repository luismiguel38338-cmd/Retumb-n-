package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalRetumberoColors

/**
 * Colorful animated bar visualizer for Screen 2 (REPRODUCTOR), driven by real PCM spectrum data.
 */
@Composable
fun ColorfulSpectrumVisualizer(
    spectrumBars: FloatArray,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = listOf(
        Color(0xFFFF361A),
        Color(0xFFFF5924),
        Color(0xFFFF8A29),
        Color(0xFFFFC145),
        Color(0xFFFF6D3A),
        Color(0xFFE93E6F),
        Color(0xFFB8329E),
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        val barCount = 40
        val totalW = size.width
        val maxH = size.height
        val slotW = totalW / barCount
        val barW = (slotW * 0.56f).coerceAtLeast(2.dp.toPx())
        val offsetX = (slotW - barW) / 2f

        for (i in 0 until barCount) {
            val specIdx = ((i.toFloat() / barCount) * spectrumBars.size).toInt()
                .coerceIn(0, (spectrumBars.size - 1).coerceAtLeast(0))
            val raw = if (isPlaying && spectrumBars.isNotEmpty()) {
                spectrumBars[specIdx]
            } else {
                0.10f + 0.06f * kotlin.math.sin(i * 0.6f)
            }
            val barH = (maxH * raw.coerceIn(0.08f, 1.0f)).coerceAtLeast(4.dp.toPx())
            val colorFrac = (i.toFloat() / (barCount - 1)) * (palette.lastIndex)
            val idx0 = colorFrac.toInt().coerceIn(0, palette.lastIndex)
            val idx1 = (idx0 + 1).coerceIn(0, palette.lastIndex)
            val t = colorFrac - idx0
            val barColor = androidx.compose.ui.graphics.lerp(palette[idx0], palette[idx1], t)

            val x = i * slotW + offsetX
            val y = maxH - barH

            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}

/**
 * Animated mini equalizer bars shown beside the active playing song in Library (PDF page 6).
 */
@Composable
fun MiniEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val transition = rememberInfiniteTransition(label = "mini_eq")
    val b1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val b2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.20f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val b3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(490, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3",
    )
    val b4 by transition.animateFloat(
        initialValue = 0.70f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse),
        label = "b4",
    )

    val levels = if (isPlaying) listOf(b1, b2, b3, b4) else listOf(0.35f, 0.55f, 0.40f, 0.30f)

    Row(
        modifier = modifier
            .width(18.dp)
            .height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Canvas(modifier = Modifier.width(18.dp).height(16.dp)) {
            val barW = 3.dp.toPx()
            val gap = 2.dp.toPx()
            levels.forEachIndexed { idx, frac ->
                val h = (size.height * frac).coerceAtLeast(3.dp.toPx())
                drawRoundRect(
                    color = colors.accent,
                    topLeft = Offset(idx * (barW + gap), size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                )
            }
        }
    }
}
