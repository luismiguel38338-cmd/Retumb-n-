package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.RetumbonLogo
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoMotion
import com.example.ui.theme.ObsidianHeroScreenGradient
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.delay

/**
 * Pantalla 1: BIENVENIDA — Fondo negro obsidiana, logo con aparición suave
 * (fade + scale), "RETUMBÓN RD", "POTENCIA PARA TU MÚSICA" y barra de progreso continua.
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    readyToAdvance: Boolean = true,
    durationMs: Long = 1000L,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val motion = LocalRetumberoMotion.current
    var visible by remember { mutableStateOf(false) }
    var minDelayElapsed by rememberSaveable { mutableStateOf(false) }
    var dispatched by rememberSaveable { mutableStateOf(false) }
    val latestOnFinished by rememberUpdatedState(onFinished)

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = motion.duration(380), easing = FastOutSlowInEasing),
        label = "splash_alpha",
    )
    val logoScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.84f,
        animationSpec = tween(durationMillis = motion.duration(440), easing = FastOutSlowInEasing),
        label = "splash_logo_scale",
    )
    val progressAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        visible = true
        if (motion.durationScale > 0f) {
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs.toInt().coerceAtLeast(300), easing = LinearEasing),
            )
        } else {
            progressAnim.snapTo(1f)
            delay(durationMs)
        }
        minDelayElapsed = true
    }

    LaunchedEffect(minDelayElapsed, readyToAdvance) {
        if (minDelayElapsed && readyToAdvance && !dispatched) {
            dispatched = true
            latestOnFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianHeroScreenGradient)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("splash_screen"),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    this.alpha = alpha
                    scaleX = logoScale
                    scaleY = logoScale
                }
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            RetumbonLogo(size = 114.dp)

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color.White)) { append("RETUMBÓN ") }
                    withStyle(SpanStyle(color = colors.accentBright)) { append("RD") }
                },
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                letterSpacing = 1.2.sp,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "POTENCIA PARA TU MÚSICA",
                color = colors.textSecondary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                letterSpacing = 1.4.sp,
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .alpha(alpha)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF1F1F26)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressAnim.value.coerceIn(0.06f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(colors.accentDeep, colors.accent, colors.accentBright),
                            ),
                        ),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Tecnología de reconstrucción de bajos",
                color = colors.textMuted,
                fontSize = 12.sp,
            )
        }
    }
}
