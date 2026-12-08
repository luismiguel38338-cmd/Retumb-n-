package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoHaptics
import com.example.ui.theme.LocalRetumberoMotion
import com.example.ui.theme.LocalRetumberoShapes
import com.example.ui.theme.LocalRetumberoStyle
import com.example.ui.theme.ObsidianCardGradient
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Hace cualquier botón o tarjeta interactiva de RETUMBÓN RD viva:
 * - Al presionar se hunde suavemente (0.96f) con resorte físico
 * - Al mantener presionado ilumina sutilmente el borde en rojo carmesí
 * - Dispara micro-háptico opcional al tocar
 */
fun Modifier.retumberoInteractive(
    enabled: Boolean = true,
    cornerRadius: Dp = 14.dp,
    pressedScale: Float = 0.96f,
    enableGlowOnHold: Boolean = true,
    hapticOnClick: Boolean = true,
    onClick: (() -> Unit)? = null,
): Modifier = composed {
    val colors = LocalRetumberoColors.current
    val motion = LocalRetumberoMotion.current
    val haptics = LocalRetumberoHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) pressedScale else 1f,
        animationSpec = if (motion.durationScale == 0f) {
            tween(0)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            )
        },
        label = "retumbero_press_scale",
    )

    val holdGlowAlpha by animateFloatAsState(
        targetValue = if (enabled && isPressed && enableGlowOnHold) 1f else 0f,
        animationSpec = tween(durationMillis = motion.duration(130), easing = FastOutSlowInEasing),
        label = "retumbero_hold_glow",
    )

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = {
                if (hapticOnClick) haptics.tap()
                onClick()
            },
        )
    } else {
        Modifier
    }

    this
        .minimumInteractiveComponentSize()
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            if (holdGlowAlpha > 0.01f) {
                val radiusPx = cornerRadius.toPx()
                drawRoundRect(
                    color = colors.accentBright.copy(alpha = 0.55f * holdGlowAlpha),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = 1.6.dp.toPx()),
                )
                drawRoundRect(
                    color = colors.accent.copy(alpha = 0.10f * holdGlowAlpha),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                )
            }
        }
        .then(clickableMod)
}

/**
 * Botón CTA principal con brillo carmesí que respira suavemente en acciones clave
 * ("Aceptar y continuar", "Empezar a escuchar", "Guardar").
 */
@Composable
fun PrimaryActionGlowButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val colors = LocalRetumberoColors.current
    val motion = LocalRetumberoMotion.current
    val haptics = LocalRetumberoHaptics.current
    val uiStyle = LocalRetumberoStyle.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.96f else 1f,
        animationSpec = if (motion.durationScale == 0f) {
            tween(0)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "cta_scale",
    )

    val breathe = if (enabled && motion.enableContinuousGlow && !uiStyle.minimalistMode) {
        val infinite = rememberInfiniteTransition(label = "cta_glow_breathe")
        infinite.animateFloat(
            initialValue = 0.24f,
            targetValue = 0.62f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "cta_alpha",
        ).value
    } else {
        if (enabled && !uiStyle.minimalistMode) 0.35f else 0f
    }

    Button(
        onClick = {
            haptics.success()
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        contentPadding = contentPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accent,
            contentColor = Color.White,
            disabledContainerColor = Color(0xFF28181A),
            disabledContentColor = Color(0xFF888894),
        ),
        border = BorderStroke(
            width = if (isPressed) 1.4.dp else 1.dp,
            color = if (enabled) {
                colors.accentBright.copy(alpha = if (isPressed) 0.95f else 0.45f + breathe * 0.4f)
            } else {
                Color(0xFF342225)
            },
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (enabled && breathe > 0.01f) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.accentBright.copy(alpha = breathe * 0.42f),
                                colors.accent.copy(alpha = breathe * 0.16f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.maxDimension * 0.72f,
                        ),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    )
                }
            },
        content = content,
    )
}

/**
 * Botón circular Reproducir / Pausa con transformación geométrica fluida
 * (el triángulo se transforma en barras de pausa y viceversa sin corte).
 */
@Composable
fun AnimatedPlayPauseMorphButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    iconSize: Dp = 28.dp,
    filledCircle: Boolean = true,
    iconTint: Color = Color.White,
) {
    val colors = LocalRetumberoColors.current
    val motion = LocalRetumberoMotion.current
    val haptics = LocalRetumberoHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = if (motion.durationScale == 0f) {
            tween(0)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "play_morph_scale",
    )

    val morph by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = motion.duration(220), easing = FastOutSlowInEasing),
        label = "play_pause_morph",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (filledCircle) {
                    Modifier
                        .shadow(
                            elevation = if (isPlaying) 14.dp else 8.dp,
                            shape = CircleShape,
                            ambientColor = colors.accent,
                            spotColor = colors.accentBright,
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(colors.accentBright, colors.accent, colors.accentDeep),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            color = colors.accentBright.copy(alpha = if (isPressed) 0.95f else 0.55f),
                            shape = CircleShape,
                        )
                } else {
                    Modifier.clip(CircleShape)
                },
            )
            .semantics {
                contentDescription = if (isPlaying) "Pausar" else "Reproducir"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.tap()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(iconSize)) {
            val w = this.size.width
            val h = this.size.height
            val m = morph.coerceIn(0f, 1f)

            // Barra izquierda <-> mitad izquierda del triángulo Play
            val leftBarTopY = lerp(h * 0.14f, h * 0.18f, m)
            val leftBarBotY = lerp(h * 0.86f, h * 0.82f, m)
            val leftBarLeftX = lerp(w * 0.22f, w * 0.22f, m)
            val leftBarRightX = lerp(w * 0.56f, w * 0.41f, m)
            val leftEdgeTopY = lerp(h * 0.32f, h * 0.18f, m)
            val leftEdgeBotY = lerp(h * 0.68f, h * 0.82f, m)

            val leftPath = Path().apply {
                moveTo(leftBarLeftX, leftBarTopY)
                lineTo(leftBarRightX, leftEdgeTopY)
                lineTo(leftBarRightX, leftEdgeBotY)
                lineTo(leftBarLeftX, leftBarBotY)
                close()
            }
            drawPath(path = leftPath, color = iconTint)

            // Barra derecha <-> punta derecha del triángulo Play
            val rightLeftX = lerp(w * 0.54f, w * 0.59f, m)
            val rightRightX = lerp(w * 0.86f, w * 0.78f, m)
            val rightLeftTopY = lerp(h * 0.31f, h * 0.18f, m)
            val rightLeftBotY = lerp(h * 0.69f, h * 0.82f, m)
            val rightTipTopY = lerp(h * 0.50f, h * 0.18f, m)
            val rightTipBotY = lerp(h * 0.50f, h * 0.82f, m)

            val rightPath = Path().apply {
                moveTo(rightLeftX, rightLeftTopY)
                lineTo(rightRightX, rightTipTopY)
                lineTo(rightRightX, rightTipBotY)
                lineTo(rightLeftX, rightLeftBotY)
                close()
            }
            drawPath(path = rightPath, color = iconTint)
        }
    }
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float {
    return start + (stop - start) * fraction
}

/**
 * Interruptor táctil con resorte físico suave, transición fluida de color y
 * brillo carmesí discreto cuando está activo.
 */
@Composable
fun RetumberoSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color? = null,
) {
    val colors = LocalRetumberoColors.current
    val motion = LocalRetumberoMotion.current
    val haptics = LocalRetumberoHaptics.current
    val activeColor = accentColor ?: colors.accentBright

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = if (motion.durationScale == 0f) {
            tween(0)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        },
        label = "switch_thumb_x",
    )

    val thumbSize by animateDpAsState(
        targetValue = if (checked) 22.dp else 18.dp,
        animationSpec = tween(durationMillis = motion.duration(160), easing = FastOutSlowInEasing),
        label = "switch_thumb_size",
    )

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled && checked -> activeColor.copy(alpha = 0.38f)
            !enabled -> Color(0xFF1A1A22)
            checked -> activeColor
            else -> Color(0xFF25252E)
        },
        animationSpec = tween(durationMillis = motion.duration(200), easing = FastOutSlowInEasing),
        label = "switch_track_color",
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            checked && enabled -> activeColor.copy(alpha = 0.9f)
            else -> Color(0xFF393944)
        },
        animationSpec = tween(durationMillis = motion.duration(200)),
        label = "switch_border_color",
    )

    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color.White else colors.textSecondary,
        animationSpec = tween(durationMillis = motion.duration(180)),
        label = "switch_thumb_color",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { next ->
                    haptics.toggle()
                    onCheckedChange(next)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(28.dp)
                .drawBehind {
                    if (checked && enabled) {
                        drawRoundRect(
                            color = activeColor.copy(alpha = 0.25f),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        )
                    }
                }
                .clip(RoundedCornerShape(50))
                .background(trackColor)
                .border(1.dp, borderColor, RoundedCornerShape(50))
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                    .size(thumbSize)
                    .shadow(elevation = if (checked) 6.dp else 2.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(thumbColor),
            )
        }
    }
}

/**
 * Superficie oscura redondeada con gradiente vertical sutil, sombra suave y
 * borde rojo luminoso muy fino en estado activo o estándar oscuro.
 */
@Composable
fun RetumberoSurfaceCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    cornerRadius: Dp? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalRetumberoColors.current
    val shapes = LocalRetumberoShapes.current
    val uiStyle = LocalRetumberoStyle.current
    val shape = cornerRadius?.let { RoundedCornerShape(it) } ?: shapes.card

    val cardBg = when {
        uiStyle.hasCustomBackground -> Brush.verticalGradient(
            listOf(Color(0xC916161C), Color(0xC90E0E12)),
        )
        uiStyle.minimalistMode -> Brush.verticalGradient(
            listOf(Color(0xFF0E0E12), Color(0xFF0B0B0F)),
        )
        else -> ObsidianCardGradient
    }

    val shadowMod = if (uiStyle.minimalistMode) {
        Modifier
    } else {
        Modifier.shadow(
            elevation = if (highlighted) 10.dp else 4.dp,
            shape = shape,
            ambientColor = if (highlighted) colors.accent.copy(alpha = 0.35f) else Color.Black,
            spotColor = if (highlighted) colors.accent.copy(alpha = 0.35f) else Color.Black,
        )
    }

    Column(
        modifier = modifier
            .then(shadowMod)
            .clip(shape)
            .background(cardBg)
            .border(
                width = when {
                    uiStyle.minimalistMode && highlighted -> 1.dp
                    uiStyle.minimalistMode -> 0.7.dp
                    highlighted -> 1.15.dp
                    else -> 0.9.dp
                },
                color = if (highlighted) colors.crimsonBorder else colors.border,
                shape = shape,
            )
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Entrada escalonada ligera para primeros ítems visibles en pantallas y listas
 * (usa graphicsLayer para no provocar recomposiciones ni frenar el scroll).
 */
@Composable
fun StaggeredEntranceBox(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val motion = LocalRetumberoMotion.current
    val cappedIndex = index.coerceAtMost(8)
    val progress = remember { Animatable(if (motion.durationScale == 0f || index > 10) 1f else 0f) }

    LaunchedEffect(index, motion.durationScale) {
        if (motion.durationScale > 0f && index <= 10 && progress.value < 1f) {
            delay((cappedIndex * 24L * motion.durationScale).toLong())
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = motion.duration(220),
                    easing = FastOutSlowInEasing,
                ),
            )
        } else {
            progress.snapTo(1f)
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            alpha = p
            translationY = (1f - p) * 14.dp.toPx()
        },
    ) {
        content()
    }
}
