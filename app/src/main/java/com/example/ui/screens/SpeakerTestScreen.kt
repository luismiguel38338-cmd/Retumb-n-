package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SpeakerChannelMode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeakerTestScreen(
    frequencyHz: Float,
    channelMode: SpeakerChannelMode,
    isPlaying: Boolean,
    outputLevelDb: Float,
    onFrequencyChange: (Float) -> Unit,
    onQuickFrequencyClick: (Float) -> Unit,
    onToggleTone: () -> Unit,
    onSelectChannel: (SpeakerChannelMode) -> Unit,
    onStopTone: () -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPartyMode: () -> Unit,
    onOpenRingtoneMaker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            onStopTone()
        }
    }

    val freqDisplay = if (frequencyHz >= 1000f) {
        "1 kHz"
    } else {
        "${frequencyHz.roundToInt()} Hz"
    }

    val quickFreqs = listOf(
        30f to "30 Hz",
        40f to "40 Hz",
        50f to "50 Hz",
        60f to "60 Hz",
        80f to "80 Hz",
        100f to "100 Hz",
        1000f to "1 kHz",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A120E),
                        colors.background,
                        colors.background,
                    )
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
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("speaker_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = colors.textPrimary,
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        color = colors.accent,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = 1.sp,
                    )
                }

                Row {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, "Ajustes", tint = colors.textSecondary)
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, "Más opciones", tint = colors.textSecondary)
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = colors.surfaceElevated,
                        ) {
                            DropdownMenuItem(
                                text = { Text("Modo Fiesta", color = colors.textPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenPartyMode()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Crear tono", color = colors.textPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenRingtoneMaker()
                                },
                            )
                        }
                    }
                }
            }

            Text(
                text = "Prueba de bocinas",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 27.sp,
            )
            Text(
                text = "Herramienta de prueba de audio — comprueba tus bocinas",
                color = colors.textSecondary,
                fontSize = 12.5.sp,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Main Tone Control Card
            val cardShape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = freqDisplay,
                    color = colors.accentBright,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 44.sp,
                )
                Text(
                    text = "Frecuencia actual",
                    color = colors.textSecondary,
                    fontSize = 12.5.sp,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Barrido de bajos",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Start),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "20 Hz",
                        color = colors.textSecondary,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                    )
                    Slider(
                        value = frequencyHz.coerceIn(20f, 100f),
                        onValueChange = onFrequencyChange,
                        valueRange = 20f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accentBright,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = Color(0xFF2B2B33),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .testTag("speaker_sweep_slider"),
                    )
                    Text(
                        text = "100 Hz",
                        color = colors.textSecondary,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onToggleTone,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlaying) Color(0xFFD9261C) else colors.accent,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("speaker_play_tone_button"),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPlaying) "Detener tono" else "Tono de prueba",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ChannelButton(
                        label = "Izquierda",
                        selected = channelMode == SpeakerChannelMode.LEFT,
                        onClick = { onSelectChannel(SpeakerChannelMode.LEFT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("speaker_channel_left"),
                    )
                    ChannelButton(
                        label = "Derecha",
                        selected = channelMode == SpeakerChannelMode.RIGHT,
                        onClick = { onSelectChannel(SpeakerChannelMode.RIGHT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("speaker_channel_right"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Tones Card (30, 40, 50, 60, 80, 100 Hz, 1 kHz)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .padding(14.dp),
            ) {
                Text(
                    text = "Tonos rápidos",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                Text(
                    text = "Pulsa para reproducir un tono fijo",
                    color = colors.textSecondary,
                    fontSize = 11.5.sp,
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickFreqs.forEach { (hz, label) ->
                        val active = kotlin.math.abs(frequencyHz - hz) < 1f
                        val chipShape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .clip(chipShape)
                                .background(if (active) colors.accent else colors.surfaceElevated)
                                .border(
                                    1.dp,
                                    if (active) colors.accentBright else colors.border,
                                    chipShape,
                                )
                                .testTag("speaker_quick_${hz.toInt()}")
                                .clickable { onQuickFrequencyClick(hz) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else colors.textPrimary,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Real-time Output Level Meter Card (-35 dB .. -5 dB)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .padding(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Nivel de salida",
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                        )
                        Text(
                            text = "Salida de audio en tiempo real",
                            color = colors.textSecondary,
                            fontSize = 11.5.sp,
                        )
                    }
                    Text(
                        text = "${outputLevelDb.roundToInt()} dB",
                        color = if (isPlaying) colors.accentBright else colors.textMuted,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val segments = 20
                val norm = ((outputLevelDb - (-35f)) / 30f).coerceIn(0f, 1f)
                val litSegments = if (isPlaying) (norm * segments).roundToInt().coerceAtLeast(1) else 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    for (i in 0 until segments) {
                        val lit = i < litSegments
                        val segColor = when {
                            !lit -> Color(0xFF25252D)
                            i > 16 -> Color(0xFFFF2E2E)
                            i > 11 -> Color(0xFFFF6E24)
                            else -> Color(0xFFFF9800)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(segColor),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("-35 dB", color = colors.textMuted, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp)
                    Text("-5 dB", color = colors.textMuted, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Safety Warning Card
            val warnShape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(warnShape)
                    .background(Color(0xFF2B1C0E))
                    .border(1.dp, Color(0xFFFF8C1A).copy(alpha = 0.6f), warnShape)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Advertencia",
                    tint = Color(0xFFFF9F2E),
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Cuidado: sube el volumen poco a poco para no dañar tus bocinas",
                        color = Color(0xFFFFC178),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Mantén el volumen bajo durante la prueba y detén si escuchas distorsión.",
                        color = Color(0xFFD6A874),
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun ChannelButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(if (selected) colors.accent.copy(alpha = 0.22f) else colors.surfaceElevated)
            .border(
                1.dp,
                if (selected) colors.accent else colors.border,
                shape,
            )
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Headphones,
            contentDescription = null,
            tint = if (selected) colors.accentBright else colors.accent,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) Color.White else colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
