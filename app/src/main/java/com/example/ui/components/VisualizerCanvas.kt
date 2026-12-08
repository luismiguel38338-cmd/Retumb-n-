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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoMotion
import kotlin.math.abs
import kotlin.math.sin

/**
 * Visualizador colorido de barras interpoladas a 60 fps reales en el DrawScope,
 * guiado por el espectro PCM del audio.
 */
@Composable
fun ColorfulSpectrumVisualizer(
    spectrumBars: FloatArray,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = LocalRetumberoMotion.current
    val palette = remember {
        listOf(
            Color(0xFFFF1F1F),
            Color(0xFFFF3B24),
            Color(0xFFFF6629),
            Color(0xFFFFA538),
            Color(0xFFFF4B3A),
            Color(0xFFE9264F),
            Color(0xFFC4184E),
        )
    }

    val barCount = 40
    val latestBars by rememberUpdatedState(spectrumBars)
    val playingNow by rememberUpdatedState(isPlaying)
    val smoothed = remember { FloatArray(barCount) { 0.12f } }
    var drawTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying, motion.durationScale) {
        if (motion.durationScale == 0f) {
            for (i in 0 until barCount) {
                val specIdx = ((i.toFloat() / barCount) * latestBars.size).toInt()
                    .coerceIn(0, (latestBars.size - 1).coerceAtLeast(0))
                smoothed[i] = if (playingNow && latestBars.isNotEmpty()) {
                    latestBars[specIdx].coerceIn(0.08f, 1f)
                } else {
                    0.10f + 0.06f * sin(i * 0.6f)
                }
            }
            drawTick++
            return@LaunchedEffect
        }
        while (true) {
            withFrameNanos {
                val src = latestBars
                var moving = playingNow
                for (i in 0 until barCount) {
                    val specIdx = ((i.toFloat() / barCount) * src.size).toInt()
                        .coerceIn(0, (src.size - 1).coerceAtLeast(0))
                    val target = if (playingNow && src.isNotEmpty()) {
                        src[specIdx].coerceIn(0.08f, 1.0f)
                    } else {
                        0.10f + 0.06f * sin(i * 0.6f)
                    }
                    val coeff = if (target > smoothed[i]) 0.42f else 0.18f
                    smoothed[i] += (target - smoothed[i]) * coeff
                    if (abs(target - smoothed[i]) > 0.01f) moving = true
                }
                drawTick++
                if (!moving) return@withFrameNanos
            }
            if (!playingNow) {
                // Cuando está pausado termina suavemente de caer y deja de consumir frames
                var stillFalling = false
                for (i in 0 until barCount) {
                    val target = 0.10f + 0.06f * sin(i * 0.6f)
                    if (abs(target - smoothed[i]) > 0.01f) stillFalling = true
                }
                if (!stillFalling) break
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        @Suppress("UNUSED_VARIABLE")
        val tick = drawTick
        val totalW = size.width
        val maxH = size.height
        val slotW = totalW / barCount
        val barW = (slotW * 0.56f).coerceAtLeast(2.dp.toPx())
        val offsetX = (slotW - barW) / 2f

        for (i in 0 until barCount) {
            val raw = smoothed[i].coerceIn(0.08f, 1.0f)
            val barH = (maxH * raw).coerceAtLeast(4.dp.toPx())
            val colorFrac = (i.toFloat() / (barCount - 1)) * (palette.lastIndex)
            val idx0 = colorFrac.toInt().coerceIn(0, palette.lastIndex)
            val idx1 = (idx0 + 1).coerceIn(0, palette.lastIndex)
            val t = colorFrac - idx0
            val barColor = lerp(palette[idx0], palette[idx1], t)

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
 * Mini barras animadas junto a la canción en curso dentro de Mi Música.
 */
@Composable
fun MiniEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val motion = LocalRetumberoMotion.current

    val levels = if (isPlaying && motion.enableContinuousGlow) {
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
        listOf(b1, b2, b3, b4)
    } else if (isPlaying) {
        listOf(0.8f, 0.5f, 0.95f, 0.6f)
    } else {
        listOf(0.35f, 0.55f, 0.40f, 0.30f)
    }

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
                    color = colors.accentBright,
                    topLeft = Offset(idx * (barW + gap), size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                )
            }
        }
    }
}
