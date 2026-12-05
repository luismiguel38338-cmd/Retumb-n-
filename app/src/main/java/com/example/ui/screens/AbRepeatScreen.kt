package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.model.Track
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Pantalla 42 (PDF p.44): REPETIR A–B (practicar o repetir un tramo exacto de la canción).
 */
@Composable
fun AbRepeatScreen(
    playbackState: PlaybackUiState,
    onExtractWaveform: suspend (Track) -> List<Float>,
    onMarkA: () -> Unit,
    onMarkB: () -> Unit,
    onClearAb: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPlayPauseClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val track = playbackState.currentTrack
    val ab = playbackState.abLoop
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)

    var waveformBars by remember {
        mutableStateOf(List(56) { i -> 0.25f + ((i * 17) % 60) / 100f })
    }

    LaunchedEffect(track?.id) {
        if (track != null) {
            waveformBars = onExtractWaveform(track)
        }
    }

    val cardShape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF171313), colors.background, colors.background)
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
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("ab_repeat_back_button"),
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
                        text = "Repetir A–B",
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                    )
                }
            }

            // Canción actual + progreso + contador de repeticiones
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track?.title ?: "Sin canción seleccionada",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${formatDurationMs(playbackState.positionMs)} / ${formatDurationMs(durationMs)}",
                        color = colors.accentBright,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                        .testTag("ab_play_pause_button")
                        .clickable(enabled = track != null, onClick = onPlayPauseClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pausar" else "Reproducir",
                        tint = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Onda interactiva con marcadores A y B sombreados en naranja
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(cardShape)
                    .background(Color(0xFF0B0B0E))
                    .border(1.dp, colors.border.copy(alpha = 0.8f), cardShape)
                    .padding(12.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(durationMs) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                onSeekTo((frac * durationMs).toLong())
                            }
                        },
                ) {
                    val w = size.width
                    val h = size.height
                    val aFrac = ab.startMs?.let { (it.toFloat() / durationMs).coerceIn(0f, 1f) }
                    val bFrac = ab.endMs?.let { (it.toFloat() / durationMs).coerceIn(0f, 1f) }
                    val curFrac = (playbackState.positionMs.toFloat() / durationMs).coerceIn(0f, 1f)

                    if (aFrac != null && bFrac != null && bFrac > aFrac) {
                        drawRect(
                            color = colors.accent.copy(alpha = 0.22f),
                            topLeft = Offset(w * aFrac, 0f),
                            size = Size(w * (bFrac - aFrac), h),
                        )
                    }

                    val count = waveformBars.size.coerceAtLeast(1)
                    val slotW = w / count
                    val barW = (slotW * 0.6f).coerceAtLeast(2f)
                    waveformBars.forEachIndexed { idx, amp ->
                        val frac = idx.toFloat() / count
                        val inRange = aFrac != null && bFrac != null && frac in aFrac..bFrac
                        val bh = (h * 0.85f * amp.coerceIn(0.1f, 1f))
                        drawRoundRect(
                            color = when {
                                inRange -> colors.accentBright
                                frac <= curFrac -> colors.accent.copy(alpha = 0.65f)
                                else -> Color(0xFF34343E)
                            },
                            topLeft = Offset(idx * slotW + (slotW - barW) / 2f, (h - bh) / 2f),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(3f, 3f),
                        )
                    }

                    if (aFrac != null) {
                        val ax = w * aFrac
                        drawLine(Color(0xFF4ADE80), Offset(ax, 0f), Offset(ax, h), strokeWidth = 4f)
                    }
                    if (bFrac != null) {
                        val bx = w * bFrac
                        drawLine(colors.accentBright, Offset(bx, 0f), Offset(bx, h), strokeWidth = 4f)
                    }
                    // Cabezal de reproducción actual
                    val cx = w * curFrac
                    drawLine(Color.White, Offset(cx, 0f), Offset(cx, h), strokeWidth = 2.5f)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Lecturas de puntos A, B y repeticiones
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "A: ${ab.startMs?.let { formatDurationMs(it) } ?: "--:--"}",
                    color = Color(0xFF4ADE80),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
                Text(
                    text = "Repitiendo: ${ab.repeatCount} veces",
                    color = colors.textPrimary,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                )
                Text(
                    text = "B: ${ab.endMs?.let { formatDurationMs(it) } ?: "--:--"}",
                    color = colors.accentBright,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Botones Marcar A / Marcar B
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onMarkA,
                    enabled = track != null,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated),
                    border = BorderStroke(1.5.dp, Color(0xFF4ADE80)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("ab_mark_a_button"),
                ) {
                    Text("MARCAR A", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Button(
                    onClick = onMarkB,
                    enabled = track != null,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("ab_mark_b_button"),
                ) {
                    Icon(Icons.Rounded.Repeat, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("MARCAR B", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onClearAb,
                enabled = ab.startMs != null || ab.endMs != null,
                border = BorderStroke(1.dp, colors.border),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("ab_clear_button"),
            ) {
                Icon(Icons.Rounded.Clear, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Limpiar A–B", color = colors.textSecondary, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
