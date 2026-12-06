package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.RetumbonLogo
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.delay

/**
 * Pantalla 1 (PDF pág. 3): BIENVENIDA — Fondo negro puro, logo discreto (bocina gris + onda roja),
 * "RETUMBÓN RD" con RD en rojo, "POTENCIA PARA TU MÚSICA" y al pie "Tecnología de reconstrucción de bajos".
 * Dura ~1 segundo sin bloquear mientras la biblioteca carga por detrás.
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    readyToAdvance: Boolean = true,
    durationMs: Long = 1000L,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    var visible by remember { mutableStateOf(false) }
    var minDelayElapsed by rememberSaveable { mutableStateOf(false) }
    var dispatched by rememberSaveable { mutableStateOf(false) }
    val latestOnFinished by rememberUpdatedState(onFinished)
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "splash_alpha",
    )

    LaunchedEffect(Unit) {
        visible = true
        if (!minDelayElapsed) {
            delay(durationMs)
            minDelayElapsed = true
        }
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
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("splash_screen"),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(alpha)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            RetumbonLogo(size = 112.dp)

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

        Text(
            text = "Tecnología de reconstrucción de bajos",
            color = colors.textMuted,
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .alpha(alpha)
                .padding(bottom = 28.dp),
        )
    }
}
