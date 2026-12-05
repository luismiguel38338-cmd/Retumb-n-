package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

enum class TutorialStep(
    val stepNumber: Int,
    val title: String,
    val message: String,
    val nextLabel: String,
) {
    STEP_1_MUSIC(
        stepNumber = 1,
        title = "¡Hola! Soy Luis Miguel.",
        message = "Te enseño cómo funciona Retumbero RD en menos de un minuto.\n\n1) Tu música: la app carga automáticamente las canciones guardadas en tu teléfono, sin internet ni emisoras.",
        nextLabel = "SIGUIENTE",
    ),
    STEP_2_EQ(
        stepNumber = 2,
        title = "Ecualizador y Modo Retumbe",
        message = "2) Ajusta tus 10 bandas reales, usa presets dominicanos como Bachata o Merengue, y activa el Modo Retumbe para bajos potentes.",
        nextLabel = "SIGUIENTE",
    ),
    STEP_3_PROTECTION(
        stepNumber = 3,
        title = "Efectos y protección",
        message = "3) Aplica sonido envolvente, subwoofer y protección de bocinas integrada para evitar distorsiones y cuidar tu equipo.",
        nextLabel = "SIGUIENTE",
    ),
    STEP_4_READY(
        stepNumber = 4,
        title = "¡Listo para retumbar!",
        message = "4) Explora Modo Fiesta, Modo Carro, Grabadora, Videos, Copias de seguridad y mucho más desde Herramientas.",
        nextLabel = "SIGUIENTE",
    ),
}

/**
 * Screen 13 (PDF page 14): TUTORIAL — EL MUÑEQUITO «LUIS MIGUEL».
 * Compact overlay card over Home highlighting the relevant Home zone per step.
 */
@Composable
fun TutorialOverlay(
    highlightRect: Rect?,
    currentStepIndex: Int,
    onStepChange: (Int) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val steps = TutorialStep.entries
    val step = steps[currentStepIndex.coerceIn(0, steps.lastIndex)]
    val cardAtTop = highlightRect != null && highlightRect.top > 520f

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .testTag("tutorial_overlay"),
    ) {
        // Darkened scrim with clear orange-outlined spotlight cutout around target Home zone
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.72f))
            if (highlightRect != null) {
                val pad = 10.dp.toPx()
                val left = (highlightRect.left - pad).coerceAtLeast(4f)
                val top = (highlightRect.top - pad).coerceAtLeast(4f)
                val w = (highlightRect.width + pad * 2).coerceAtLeast(40f)
                val h = (highlightRect.height + pad * 2).coerceAtLeast(40f)
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                    blendMode = BlendMode.Clear,
                )
                drawRoundRect(
                    color = colors.accentBright,
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                    style = Stroke(width = 2.8.dp.toPx()),
                )
            }
        }

        // Small compact window with cartoon "Luis Miguel"
        val cardShape = RoundedCornerShape(22.dp)
        Column(
            modifier = Modifier
                .align(if (cardAtTop) Alignment.TopCenter else Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 22.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(cardShape)
                .background(colors.surface)
                .border(1.4.dp, colors.accent.copy(alpha = 0.7f), cardShape)
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.size(92.dp)) {
                    LuisMiguelCartoonAvatar(
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Emblema nuevo de bocina con flama como insignia oficial en el tutorial
                    Image(
                        painter = painterResource(id = R.drawable.img_retumbero_emblem),
                        contentDescription = "Emblema Retumbero RD",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, colors.accentBright, RoundedCornerShape(8.dp)),
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = step.title,
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.5.sp,
                        lineHeight = 22.sp,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = step.message,
                        color = colors.textSecondary,
                        fontSize = 13.5.sp,
                        lineHeight = 18.5.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4 step dots + "Paso X de 4"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in steps.indices) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i == currentStepIndex) colors.accent
                                    else Color.Transparent
                                )
                                .border(
                                    1.2.dp,
                                    if (i == currentStepIndex) colors.accentBright else colors.textMuted,
                                    CircleShape,
                                ),
                        )
                    }
                }
                Text(
                    text = "Paso ${step.stepNumber} de ${steps.size}",
                    color = colors.textSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier
                        .weight(0.8f)
                        .height(46.dp)
                        .testTag("tutorial_skip_button"),
                ) {
                    Text(
                        text = "Saltar",
                        color = colors.textSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Button(
                    onClick = {
                        if (currentStepIndex < steps.lastIndex) {
                            onStepChange(currentStepIndex + 1)
                        } else {
                            onFinish()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(46.dp)
                        .testTag("tutorial_next_button"),
                ) {
                    Text(
                        text = if (currentStepIndex == steps.lastIndex) "ENTRAR" else step.nextLabel,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 0.6.sp,
                    )
                }
            }
        }
    }
}

/**
 * Custom Compose Canvas cartoon of "Luis Miguel" wearing headphones & an orange shirt, waving hello,
 * matching PDF page 14.
 */
@Composable
fun LuisMiguelCartoonAvatar(modifier: Modifier = Modifier) {
    val colors = LocalRetumberoColors.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Dark circular card backing
        drawRoundRect(
            color = Color(0xFF1F1F26),
            topLeft = Offset(0f, 0f),
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.2f, w * 0.2f),
        )

        // Orange shirt body
        val shirtPath = Path().apply {
            moveTo(w * 0.16f, h * 0.94f)
            quadraticTo(w * 0.22f, h * 0.72f, w * 0.50f, h * 0.72f)
            quadraticTo(w * 0.78f, h * 0.72f, w * 0.80f, h * 0.94f)
            close()
        }
        drawPath(shirtPath, color = colors.accent)
        drawPath(
            shirtPath,
            color = Color(0xFF0E0E12),
            style = Stroke(width = w * 0.028f),
        )

        // Shirt collar V-neck
        val collar = Path().apply {
            moveTo(w * 0.39f, h * 0.73f)
            lineTo(w * 0.48f, h * 0.84f)
            lineTo(w * 0.57f, h * 0.73f)
        }
        drawPath(collar, color = Color(0xFF0E0E12), style = Stroke(width = w * 0.025f))

        // Waving right hand + forearm
        drawLine(
            color = Color(0xFFF3BA93),
            start = Offset(w * 0.75f, h * 0.84f),
            end = Offset(w * 0.85f, h * 0.57f),
            strokeWidth = w * 0.10f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = Color(0xFFF3BA93),
            radius = w * 0.085f,
            center = Offset(w * 0.86f, h * 0.54f),
        )
        drawCircle(
            color = Color(0xFF0E0E12),
            radius = w * 0.085f,
            center = Offset(w * 0.86f, h * 0.54f),
            style = Stroke(width = w * 0.025f),
        )

        // Headphone headband over top of hair
        drawArc(
            color = Color(0xFF33363F),
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(w * 0.19f, h * 0.11f),
            size = Size(w * 0.58f, h * 0.52f),
            style = Stroke(width = w * 0.065f, cap = StrokeCap.Round),
        )

        // Face
        val faceCenter = Offset(w * 0.48f, h * 0.46f)
        drawCircle(
            color = Color(0xFFF6C49E),
            radius = w * 0.24f,
            center = faceCenter,
        )
        drawCircle(
            color = Color(0xFF0E0E12),
            radius = w * 0.24f,
            center = faceCenter,
            style = Stroke(width = w * 0.028f),
        )

        // Brown wavy hair on top
        val hairPath = Path().apply {
            moveTo(w * 0.25f, h * 0.41f)
            cubicTo(w * 0.26f, h * 0.18f, w * 0.68f, h * 0.17f, w * 0.71f, h * 0.40f)
            cubicTo(w * 0.62f, h * 0.30f, w * 0.36f, h * 0.28f, w * 0.25f, h * 0.41f)
            close()
        }
        drawPath(hairPath, color = Color(0xFF4F2B16))

        // Eyes & joyful eyebrows
        drawCircle(color = Color(0xFF1A1412), radius = w * 0.028f, center = Offset(w * 0.40f, h * 0.45f))
        drawCircle(color = Color(0xFF1A1412), radius = w * 0.028f, center = Offset(w * 0.56f, h * 0.45f))
        drawCircle(color = Color.White, radius = w * 0.01f, center = Offset(w * 0.393f, h * 0.442f))
        drawCircle(color = Color.White, radius = w * 0.01f, center = Offset(w * 0.553f, h * 0.442f))

        // Warm Smile
        drawArc(
            color = Color(0xFF1A1412),
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.39f, h * 0.49f),
            size = Size(w * 0.18f, h * 0.11f),
            style = Stroke(width = w * 0.026f, cap = StrokeCap.Round),
        )

        // Left & Right headphone ear cups with orange accent rings
        drawRoundRect(
            color = Color(0xFF282A31),
            topLeft = Offset(w * 0.17f, h * 0.36f),
            size = Size(w * 0.09f, h * 0.20f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        )
        drawRoundRect(
            color = colors.accent,
            topLeft = Offset(w * 0.19f, h * 0.40f),
            size = Size(w * 0.04f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
        )
        drawRoundRect(
            color = Color(0xFF282A31),
            topLeft = Offset(w * 0.70f, h * 0.36f),
            size = Size(w * 0.09f, h * 0.20f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        )
        drawRoundRect(
            color = colors.accent,
            topLeft = Offset(w * 0.73f, h * 0.40f),
            size = Size(w * 0.04f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
        )
    }
}
