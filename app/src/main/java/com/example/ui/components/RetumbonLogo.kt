package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Logo oficial discreto de RETUMBÓN RD (guía PDF pág. 2):
 * bocina gris dentro de círculo mate con la onda roja fina horizontal.
 */
@Composable
fun RetumbonLogo(
    size: Dp = 96.dp,
    modifier: Modifier = Modifier,
    showOuterCircle: Boolean = true,
    contentDesc: String? = "Logo RETUMBÓN RD",
) {
    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (contentDesc != null) Modifier.semantics { contentDescription = contentDesc }
                else Modifier
            ),
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = this.size.minDimension / 2f

        if (showOuterCircle) {
            drawCircle(
                color = Color(0xFF1A1A1D),
                radius = r * 0.94f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = Color(0xFF43434A),
                radius = r * 0.94f,
                center = Offset(cx, cy),
                style = Stroke(width = r * 0.08f),
            )
        }

        // Silueta discreta de bocina gris centrada ligeramente a la izquierda
        val speakerColor = Color(0xFF4D4D54)
        val boxLeft = cx - r * 0.44f
        val boxTop = cy - r * 0.19f
        val boxW = r * 0.22f
        val boxH = r * 0.38f

        drawRoundRect(
            color = speakerColor,
            topLeft = Offset(boxLeft, boxTop),
            size = Size(boxW, boxH),
            cornerRadius = CornerRadius(r * 0.05f, r * 0.05f),
        )

        val conePath = Path().apply {
            moveTo(boxLeft + boxW * 0.9f, boxTop)
            lineTo(cx + r * 0.14f, cy - r * 0.40f)
            lineTo(cx + r * 0.14f, cy + r * 0.40f)
            lineTo(boxLeft + boxW * 0.9f, boxTop + boxH)
            close()
        }
        drawPath(path = conePath, color = speakerColor)

        // Dos arcos de sonido discretos en gris a la derecha del cono
        val arcStroke = Stroke(width = (r * 0.055f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
        drawArc(
            color = Color(0xFF5C5C64),
            startAngle = -42f,
            sweepAngle = 84f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.02f, cy - r * 0.28f),
            size = Size(r * 0.46f, r * 0.56f),
            style = arcStroke,
        )
        drawArc(
            color = Color(0xFF47474E),
            startAngle = -46f,
            sweepAngle = 92f,
            useCenter = false,
            topLeft = Offset(cx + r * 0.08f, cy - r * 0.41f),
            size = Size(r * 0.56f, r * 0.82f),
            style = arcStroke,
        )

        // Onda roja fina característica cruzando la bocina horizontalmente
        val wavePath = Path()
        val steps = 48
        val startX = cx - r * 0.72f
        val endX = cx + r * 0.72f
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = startX + (endX - startX) * t
            val u = (t - 0.5f) * 2f // -1..1
            val env = exp((-u * u * 7.5).toDouble()).toFloat()
            val y = cy - sin(u * 2.4 * PI).toFloat() * (r * 0.22f) * env
            if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
        }
        drawPath(
            path = wavePath,
            color = Color(0xFFE51919),
            style = Stroke(
                width = (r * 0.048f).coerceAtLeast(1.5f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}
