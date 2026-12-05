package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.PartyVisualizerFrame
import com.example.audio.PlaybackUiState
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PartyModeScreen(
    playbackState: PlaybackUiState,
    audioSessionId: Int,
    visualizerFrame: PartyVisualizerFrame,
    pcmSpectrumBars: FloatArray,
    bassLightsEnabled: Boolean,
    sensitivity: Float,
    onStartVisualizer: () -> Unit,
    onStopVisualizer: () -> Unit,
    onBassLightsChange: (Boolean) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onPlayPauseClick: () -> Unit,
    onBack: () -> Unit,
    onOpenCarMode: () -> Unit,
    onOpenSpeakerTest: () -> Unit,
    onOpenRingtoneMaker: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val view = LocalView.current
    val context = LocalContext.current

    var menuExpanded by remember { mutableStateOf(false) }
    var hasRecordPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val recordPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasRecordPerm = granted
            if (granted) onStartVisualizer()
        },
    )

    // Keep screen awake while Party Mode is open
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            onStopVisualizer()
        }
    }

    LaunchedEffect(audioSessionId, hasRecordPerm) {
        onStartVisualizer()
    }

    // Compute active bass energy + spectrum (using Android Visualizer when active, or real PCM DSP spectrum)
    val activeSpectrum = if (visualizerFrame.usingAndroidVisualizer) {
        visualizerFrame.spectrum
    } else {
        pcmSpectrumBars
    }
    val rawBass = if (!playbackState.isPlaying || !bassLightsEnabled) {
        0.08f
    } else if (visualizerFrame.usingAndroidVisualizer) {
        visualizerFrame.bassEnergy
    } else {
        var bassAccum = 0f
        val count = minOf(6, pcmSpectrumBars.size).coerceAtLeast(1)
        for (i in 0 until count) bassAccum += pcmSpectrumBars[i]
        (bassAccum / count).coerceIn(0f, 1f)
    }

    val pulsedBass by animateFloatAsState(
        targetValue = (rawBass * sensitivity).coerceIn(0.05f, 1.35f),
        animationSpec = tween(durationMillis = 80),
        label = "party_bass_pulse",
    )

    val rotation by rememberInfiniteTransition(label = "party_spin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Restart),
        label = "spin_angle",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070608))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize(),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("party_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = colors.textPrimary,
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        color = colors.textSecondary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.2.sp,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenCarMode) {
                        Icon(Icons.Rounded.DirectionsCar, "Modo Carro", tint = colors.textSecondary)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, "Ajustes", tint = colors.textSecondary)
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, "Más herramientas", tint = colors.textSecondary)
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = colors.surfaceElevated,
                        ) {
                            DropdownMenuItem(
                                text = { Text("Prueba de bocinas", color = colors.textPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenSpeakerTest()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Crear tono", color = colors.textPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenRingtoneMaker()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Modo Carro", color = colors.textPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenCarMode()
                                },
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Modo Fiesta",
                    color = colors.textPrimary,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                )
                if (!hasRecordPerm) {
                    TextButton(onClick = { recordPermLauncher.launch(Manifest.permission.RECORD_AUDIO) }) {
                        Text(
                            text = "Sync Visualizer",
                            color = colors.accentBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Fullscreen Spectrum Rings & Radial Light Bars Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val minDim = size.minDimension
                    val baseR = minDim * (0.26f + pulsedBass * 0.05f)

                    // Outer ambient radial burst glow (orange -> red -> magenta -> black)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFF4D1A).copy(alpha = (0.30f * pulsedBass).coerceIn(0.08f, 0.55f)),
                                Color(0xFFE01E5A).copy(alpha = (0.18f * pulsedBass).coerceIn(0.04f, 0.35f)),
                                Color.Transparent,
                            ),
                            center = Offset(cx, cy),
                            radius = minDim * 0.65f,
                        ),
                        radius = minDim * 0.65f,
                        center = Offset(cx, cy),
                    )

                    // 72 Radial light bars bursting outward in orange, red, magenta
                    val rayCount = 72
                    val palette = listOf(
                        Color(0xFFFF7A18),
                        Color(0xFFFF3B1F),
                        Color(0xFFE91E63),
                        Color(0xFFFF5722),
                        Color(0xFFC2185B),
                    )
                    for (i in 0 until rayCount) {
                        val specIdx = ((i.toFloat() / rayCount) * activeSpectrum.size).toInt()
                            .coerceIn(0, (activeSpectrum.size - 1).coerceAtLeast(0))
                        val energy = if (playbackState.isPlaying && bassLightsEnabled && activeSpectrum.isNotEmpty()) {
                            (activeSpectrum[specIdx] * sensitivity).coerceIn(0.1f, 1.4f)
                        } else {
                            0.18f
                        }

                        val angleRad = ((i * (360f / rayCount)) + rotation * 0.35f) * (PI / 180.0)
                        val barLen = minDim * (0.07f + energy * 0.22f)
                        val rStart = baseR * 0.94f
                        val rEnd = baseR + barLen
                        val x1 = cx + rStart * cos(angleRad).toFloat()
                        val y1 = cy + rStart * sin(angleRad).toFloat()
                        val x2 = cx + rEnd * cos(angleRad).toFloat()
                        val y2 = cy + rEnd * sin(angleRad).toFloat()
                        val rayColor = palette[i % palette.size]

                        drawLine(
                            color = rayColor.copy(alpha = (0.45f + energy * 0.45f).coerceIn(0.3f, 0.98f)),
                            start = Offset(x1, y1),
                            end = Offset(x2, y2),
                            strokeWidth = if (i % 3 == 0) 3.4.dp.toPx() else 2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )

                        // Sparkle dot tip on strong beats
                        if (i % 2 == 0 && energy > 0.35f) {
                            val dotR = rEnd + 6.dp.toPx() * energy
                            drawCircle(
                                color = Color(0xFFFFC178).copy(alpha = 0.75f),
                                radius = 1.8.dp.toPx(),
                                center = Offset(
                                    cx + dotR * cos(angleRad).toFloat(),
                                    cy + dotR * sin(angleRad).toFloat(),
                                ),
                            )
                        }
                    }

                    // Pulsing concentric spectrum rings
                    drawCircle(
                        color = Color(0xFFE01E5A).copy(alpha = 0.35f),
                        radius = baseR * 1.12f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.dp.toPx()),
                    )
                    drawCircle(
                        color = colors.accent.copy(alpha = 0.5f),
                        radius = baseR * 1.02f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 5.dp.toPx()),
                    )
                    drawCircle(
                        color = Color(0xFFFFD0A8),
                        radius = baseR * 0.95f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.8.dp.toPx()),
                    )
                }

                // Centered Song Title & Artist inside the glowing rings
                val track = playbackState.currentTrack
                Column(
                    modifier = Modifier
                        .widthIn(max = 220.dp)
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = track?.title ?: "Sin reproducción",
                        color = Color.White,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = track?.let { "— ${it.artist}" } ?: "Elige una canción",
                        color = Color(0xFFE0E0E8),
                        fontSize = 13.5.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${formatDurationMs(playbackState.positionMs)} / ${formatDurationMs(playbackState.durationMs)}",
                        color = colors.textSecondary,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                    )
                }
            }

            // Bottom Control Panel (Luces al ritmo de los bajos + Sensibilidad + Big Pause)
            val panelShape = RoundedCornerShape(22.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clip(panelShape)
                    .background(Color(0xE616161B))
                    .border(1.dp, colors.border.copy(alpha = 0.7f), panelShape)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Luces al ritmo de los bajos",
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Switch(
                        checked = bassLightsEnabled,
                        onCheckedChange = onBassLightsChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.accent,
                            uncheckedThumbColor = colors.textSecondary,
                            uncheckedTrackColor = colors.surfaceElevated,
                        ),
                        modifier = Modifier.testTag("party_bass_lights_switch"),
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Sensibilidad del golpe",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.Start),
                )
                Slider(
                    value = sensitivity,
                    onValueChange = onSensitivityChange,
                    valueRange = 0.25f..1.45f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accentBright,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = Color(0xFF2B2B33),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("party_sensitivity_slider"),
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(colors.accentBright, colors.accent, colors.accentDeep)
                            )
                        )
                        .testTag("party_play_pause_button")
                        .clickable(onClick = onPlayPauseClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pausar" else "Reproducir",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
        }
    }
}
