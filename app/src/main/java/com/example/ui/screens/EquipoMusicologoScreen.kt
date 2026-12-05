package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.audio.ActiveAudioRouteInfo
import com.example.audio.PlaybackUiState
import com.example.model.EQ_MAX_DB
import com.example.model.EQ_MIN_DB
import com.example.model.EqualizerState
import com.example.model.SoundEffectsState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt

/**
 * Pantalla 33 (PDF p.35): Equipo de Musicólogo (pared de chipeo en vivo).
 */
@Composable
fun EquipoMusicologoScreen(
    playbackState: PlaybackUiState,
    eqState: EqualizerState,
    fxState: SoundEffectsState,
    bassPunch: Float,
    dangerousLevelAlert: Boolean,
    activeAudioRoute: ActiveAudioRouteInfo,
    speakerProtectionEnabled: Boolean,
    onAdjustLows: (Float) -> Unit,
    onAdjustMids: (Float) -> Unit,
    onAdjustHighs: (Float) -> Unit,
    onToggleRetumbeMode: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val smoothPunch by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) bassPunch.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 80),
        label = "musicologo_bass_punch",
    )

    // Promedios reales de bandas bajas, medias y altas
    val lowDb = eqState.bandGainsDb.take(3).average().toFloat()
    val midDb = eqState.bandGainsDb.drop(3).take(4).average().toFloat()
    val highDb = eqState.bandGainsDb.drop(7).take(3).average().toFloat()

    // Medidor de potencia estimado hasta 2200W
    val rawPowerNorm = (
        (if (playbackState.isPlaying) 0.36f else 0.08f) +
            (playbackState.volumeFraction * 0.25f) +
            (if (fxState.bassBoostEnabled) fxState.bassBoostPercent / 100f * 0.16f else 0f) +
            (if (fxState.retumbeMode) 0.22f else 0f) +
            (smoothPunch * 0.18f)
        ).coerceIn(0.05f, 1f)
    val clampedNorm = if (speakerProtectionEnabled && !fxState.retumbeMode) {
        rawPowerNorm.coerceAtMost(0.88f)
    } else rawPowerNorm
    val watts = (clampedNorm * 2200f).roundToInt()
    val inRedZone = dangerousLevelAlert || clampedNorm >= 0.84f

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A100E), colors.background, colors.background)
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
            // Encabezado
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
                        modifier = Modifier.testTag("musicologo_back_button"),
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
                            text = "Equipo de Musicólogo",
                            color = colors.textPrimary,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                        )
                    }
                }

                // Indicador de conexión verde
                val btOrExternal = activeAudioRoute.isBluetoothConnected || activeAudioRoute.isWiredConnected
                val statusColor = if (btOrExternal) Color(0xFF4ADE80) else colors.accentBright
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(statusColor.copy(alpha = 0.15f))
                        .border(1.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (activeAudioRoute.isBluetoothConnected) "Conectado · Bluetooth" else activeAudioRoute.deviceName,
                        color = statusColor,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Vitrina pared de chipeo con vibración de bajos en vivo
            val showcaseShape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(showcaseShape)
                    .background(Color(0xFF0A0A0D))
                    .border(
                        1.5.dp,
                        if (fxState.retumbeMode) colors.accentBright else colors.border,
                        showcaseShape,
                    ),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_equipo_musicologo),
                    contentDescription = "Pared de equipo de musicólogo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Pulso LED naranja alrededor del cajón según los bajos
                    val pulseAlpha = (0.14f + smoothPunch * 0.42f).coerceIn(0f, 0.7f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                colors.accent.copy(alpha = pulseAlpha * 0.6f),
                                Color.Transparent,
                                colors.accentBright.copy(alpha = pulseAlpha),
                            )
                        )
                    )
                    val radiusBase = size.minDimension * (0.16f + smoothPunch * 0.09f)
                    val leftCenter = Offset(size.width * 0.25f, size.height * 0.55f)
                    val rightCenter = Offset(size.width * 0.75f, size.height * 0.55f)
                    listOf(leftCenter, rightCenter).forEach { c ->
                        drawCircle(
                            color = colors.accentBright.copy(alpha = smoothPunch * 0.65f),
                            radius = radiusBase,
                            center = c,
                            style = Stroke(width = (2.dp + 3.dp * smoothPunch).toPx()),
                        )
                    }
                }
                if (playbackState.currentTrack != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xD80A0A0C))
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "Sonando: ${playbackState.currentTrack.title} · ${playbackState.currentTrack.artist}",
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Controles de Bajos, Medios y Brillos
            val cardShape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EquipoToneSliderRow(
                    label = "Bajos (Sub & Pegada)",
                    dbValue = lowDb,
                    onValueChange = onAdjustLows,
                    testTag = "musicologo_slider_lows",
                )
                EquipoToneSliderRow(
                    label = "Medios (Voz & Percusión)",
                    dbValue = midDb,
                    onValueChange = onAdjustMids,
                    testTag = "musicologo_slider_mids",
                )
                EquipoToneSliderRow(
                    label = "Brillos (Agudos & Claridad)",
                    dbValue = highDb,
                    onValueChange = onAdjustHighs,
                    testTag = "musicologo_slider_highs",
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Botón grande MODO RETUMBE
            Button(
                onClick = onToggleRetumbeMode,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (fxState.retumbeMode) colors.accentBright else colors.surfaceElevated,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .border(
                        1.5.dp,
                        if (fxState.retumbeMode) colors.accentBright else colors.accent,
                        RoundedCornerShape(14.dp),
                    )
                    .testTag("musicologo_retumbe_button"),
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (fxState.retumbeMode) "MODO RETUMBE: ACTIVADO" else "ACTIVAR MODO RETUMBE",
                    color = Color.White,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Medidor de Potencia 2200W + ZONA ROJA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(
                        1.dp,
                        if (inRedZone) Color(0xFFFF453A) else colors.border.copy(alpha = 0.7f),
                        cardShape,
                    )
                    .padding(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "POTENCIA DE SALIDA",
                        color = colors.textSecondary,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (inRedZone) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Zona roja",
                                tint = Color(0xFFFF453A),
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ZONA ROJA",
                                color = Color(0xFFFF453A),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = "$watts W / 2200 W",
                            color = if (inRedZone) Color(0xFFFF453A) else colors.accentBright,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                ) {
                    drawRoundRect(
                        color = Color(0xFF101014),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF4ADE80), colors.accent, Color(0xFFFF3B30))
                        ),
                        size = Size(size.width * clampedNorm, size.height),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                    )
                }
                if (speakerProtectionEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Protección de bocinas activa: suaviza picos extremos automáticamente",
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Cadena de señal: Teléfono -> Retumbero RD -> Planta -> Equipo
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                EquipoChainBadge(Icons.Rounded.PhoneAndroid, "Teléfono", false, Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                EquipoChainBadge(Icons.Rounded.Tune, "Retumbero RD", eqState.enabled, Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                EquipoChainBadge(Icons.Rounded.Equalizer, "Planta", fxState.volumeAmpEnabled || fxState.retumbeMode, Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                EquipoChainBadge(Icons.Rounded.SpeakerGroup, "Equipo", playbackState.isPlaying, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun EquipoToneSliderRow(
    label: String,
    dbValue: Float,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    val colors = LocalRetumberoColors.current
    val dbRounded = dbValue.roundToInt()
    val sign = if (dbRounded >= 0) "+$dbRounded" else "$dbRounded"
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Text(
                text = "$sign dB",
                color = colors.accentBright,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            )
        }
        Slider(
            value = dbValue.coerceIn(EQ_MIN_DB, EQ_MAX_DB),
            onValueChange = onValueChange,
            valueRange = EQ_MIN_DB..EQ_MAX_DB,
            colors = SliderDefaults.colors(
                thumbColor = colors.accentBright,
                activeTrackColor = colors.accent,
                inactiveTrackColor = Color(0xFF2B2B33),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .testTag(testTag),
        )
    }
}

@Composable
private fun EquipoChainBadge(
    icon: ImageVector,
    label: String,
    lit: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .clip(shape)
            .background(if (lit) colors.accent.copy(alpha = 0.2f) else colors.surface)
            .border(1.dp, if (lit) colors.accentBright else colors.border, shape)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (lit) colors.accentBright else colors.textSecondary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = if (lit) Color.White else colors.textSecondary,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
