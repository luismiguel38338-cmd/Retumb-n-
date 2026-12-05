package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Pantalla 54 (PDF p.56): EL BAJO — TU SUBWOOFER.
 * Pantalla puramente informativa / visual en tiempo real (sin deslizadores ni botones de ajuste).
 */
@Composable
fun ElBajoScreen(
    playbackState: PlaybackUiState,
    bassPunch: Float,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val smoothPunch by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) bassPunch.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 75),
        label = "el_bajo_pump",
    )

    val isPulsing = playbackState.isPlaying
    val statusColor = if (isPulsing) Color(0xFF4ADE80) else colors.textMuted
    val cardShape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF180F0D), colors.background, Color(0xFF09090B))
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("el_bajo_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", tint = colors.textPrimary)
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            color = colors.accent,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp,
                        )
                        Text(
                            text = "El Bajo — Tu Subwoofer",
                            color = colors.textPrimary,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Insignia de estado ACTIVO · PULSANDO / EN ESPERA
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(statusColor.copy(alpha = 0.14f))
                    .border(1.dp, statusColor.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isPulsing) "ACTIVO · PULSANDO" else "EN ESPERA",
                    color = statusColor,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Caja de subwoofer doble con ondas expansivas sincronizadas a bassPunch
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(cardShape)
                    .background(Color(0xFF0A0A0D))
                    .border(
                        1.5.dp,
                        if (isPulsing) colors.accent.copy(alpha = 0.45f + smoothPunch * 0.55f) else colors.border,
                        cardShape,
                    ),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_el_bajo_box),
                    contentDescription = "Cajón doble de subwoofer El Bajo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftCone = Offset(size.width * 0.30f, size.height * 0.52f)
                    val rightCone = Offset(size.width * 0.70f, size.height * 0.52f)
                    val baseR = size.minDimension * 0.18f

                    listOf(leftCone, rightCone).forEach { center ->
                        if (smoothPunch > 0.02f) {
                            drawCircle(
                                color = colors.accentBright.copy(alpha = smoothPunch * 0.45f),
                                radius = baseR + size.minDimension * 0.14f * smoothPunch,
                                center = center,
                                style = Stroke(width = (2.dp + 4.dp * smoothPunch).toPx()),
                            )
                            drawCircle(
                                color = colors.accent.copy(alpha = smoothPunch * 0.75f),
                                radius = baseR + size.minDimension * 0.05f * smoothPunch,
                                center = center,
                                style = Stroke(width = 3.dp.toPx()),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Estado actual de pista
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .padding(16.dp),
            ) {
                Text(
                    text = "RESPUESTA EN TIEMPO REAL",
                    color = colors.accent,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                )
                Spacer(modifier = Modifier.height(6.dp))
                val songLabel = playbackState.currentTrack?.title ?: "Sin canción en reproducción"
                Text(
                    text = "Sonando con el radio · $songLabel",
                    color = colors.textPrimary,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Cadena de señal visual: Teléfono -> Radio -> Planta -> El Bajo
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BajoChainNode(Icons.Rounded.PhoneAndroid, "Teléfono", isPulsing, Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                BajoChainNode(Icons.Rounded.DirectionsCar, "Radio", isPulsing, Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                BajoChainNode(Icons.Rounded.Equalizer, "Planta", isPulsing, Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                BajoChainNode(Icons.Rounded.SpeakerGroup, "El Bajo", isPulsing && smoothPunch > 0.1f, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun BajoChainNode(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .clip(shape)
            .background(if (active) colors.accent.copy(alpha = 0.2f) else colors.surface)
            .border(1.dp, if (active) colors.accentBright else colors.border, shape)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) colors.accentBright else colors.textSecondary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = if (active) Color.White else colors.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
