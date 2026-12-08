package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EQ_MAX_DB
import com.example.model.EQ_MIN_DB
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoHaptics
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Deslizador vertical de banda EQ estilo RETUMBÓN RD:
 * escala +8 / 0 / -8 dB continua y sin saltos (60 fps fluidos),
 * relleno carmesí intenso desde el fondo y etiqueta de frecuencia ISO.
 */
@Composable
fun VerticalEqSlider(
    label: String,
    gainDb: Float,
    enabled: Boolean,
    onGainChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    compactWidth: Boolean = false,
) {
    val colors = LocalRetumberoColors.current
    val haptics = LocalRetumberoHaptics.current
    val currentGain by rememberUpdatedState(gainDb.coerceIn(EQ_MIN_DB, EQ_MAX_DB))
    val currentCallback by rememberUpdatedState(onGainChange)
    var isDragging by remember { mutableStateOf(false) }
    val thumbH = with(LocalDensity.current) { 8.dp.toPx() }
    val colWidth = if (compactWidth) 28.dp else 34.dp

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val roundedDb = currentGain.roundToInt()
        val dbText = when {
            abs(currentGain) < 0.2f -> "0"
            roundedDb > 0 -> "+$roundedDb"
            else -> "$roundedDb"
        }
        Text(
            text = dbText,
            color = if (enabled) colors.textSecondary else colors.textMuted,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 8.5.sp,
            maxLines = 1,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Canvas(
            modifier = Modifier
                .width(colWidth)
                .weight(1f)
                .semantics { contentDescription = "Banda $label Hz: $dbText dB" }
                .testTag("eq_band_$label")
                .pointerInput(label) {
                    detectTapGestures { offset ->
                        val usableH = (size.height - thumbH).coerceAtLeast(1f)
                        val norm = 1f - ((offset.y - thumbH / 2f) / usableH).coerceIn(0f, 1f)
                        val nextDb = (EQ_MIN_DB + norm * (EQ_MAX_DB - EQ_MIN_DB)).coerceIn(EQ_MIN_DB, EQ_MAX_DB)
                        haptics.detent()
                        currentCallback(nextDb)
                    }
                }
                .pointerInput(label) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            isDragging = true
                            haptics.detent()
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val usableH = (size.height - thumbH).coerceAtLeast(1f)
                            val norm = 1f - ((change.position.y - thumbH / 2f) / usableH).coerceIn(0f, 1f)
                            val prev = currentGain
                            val nextDb = (EQ_MIN_DB + norm * (EQ_MAX_DB - EQ_MIN_DB)).coerceIn(EQ_MIN_DB, EQ_MAX_DB)
                            if ((prev < 0f && nextDb >= 0f) || (prev > 0f && nextDb <= 0f)) {
                                haptics.detent()
                            }
                            currentCallback(nextDb)
                        },
                    )
                },
        ) {
            val w = size.width
            val h = size.height
            val trackWidth = if (compactWidth) 4.5.dp.toPx() else 6.dp.toPx()
            val trackX = (w - trackWidth) / 2f
            val usableH = (h - thumbH).coerceAtLeast(1f)

            val norm = ((currentGain - EQ_MIN_DB) / (EQ_MAX_DB - EQ_MIN_DB)).coerceIn(0f, 1f)
            val thumbCenterY = thumbH / 2f + usableH * (1f - norm)
            val centerZeroY = h / 2f

            // Ranura vertical oscura + línea guía sutil de 0 dB
            drawRoundRect(
                color = Color(0xFF1A1A20),
                topLeft = Offset(trackX, 0f),
                size = Size(trackWidth, h),
                cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f),
            )
            drawLine(
                color = Color(0xFF34343E),
                start = Offset(0f, centerZeroY),
                end = Offset(w, centerZeroY),
                strokeWidth = 1f,
            )

            // Relleno rojo brillante continuo desde la base hasta el nivel
            val fillHeight = (h - thumbCenterY).coerceAtLeast(0f)
            val activeColor = if (enabled) colors.accent else colors.textMuted
            val activeBright = if (enabled) colors.accentBright else colors.textMuted
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(activeBright, activeColor, Color(0xFF5A0606)),
                    startY = thumbCenterY,
                    endY = h,
                ),
                topLeft = Offset(trackX, thumbCenterY),
                size = Size(trackWidth, fillHeight),
                cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f),
            )

            // Indicador píldora luminoso en la punta (halo más intenso al arrastrar)
            val thumbW = if (compactWidth) 12.dp.toPx() else 16.dp.toPx()
            val thumbX = (w - thumbW) / 2f
            drawRoundRect(
                color = activeBright.copy(alpha = if (isDragging) 0.45f else 0.25f),
                topLeft = Offset(thumbX - 2.dp.toPx(), thumbCenterY - thumbH / 2f - 2.dp.toPx()),
                size = Size(thumbW + 4.dp.toPx(), thumbH + 4.dp.toPx()),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            )
            drawRoundRect(
                color = if (enabled) activeBright else Color(0xFF555562),
                topLeft = Offset(thumbX, thumbCenterY - thumbH / 2f),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx()),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = label,
            color = colors.textSecondary,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (compactWidth) 8.5.sp else 9.5.sp,
            maxLines = 1,
        )
    }
}
