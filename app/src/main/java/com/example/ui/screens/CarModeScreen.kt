package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun CarModeScreen(
    playbackState: PlaybackUiState,
    retumbeActive: Boolean,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleRetumbe: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenPartyMode: () -> Unit,
    onOpenSpeakerTest: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitCarMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val view = LocalView.current
    val activity = LocalContext.current as? Activity

    var menuExpanded by remember { mutableStateOf(false) }

    BackHandler { onExitCarMode() }

    // Lock landscape orientation & keep screen awake while Car Mode is active
    DisposableEffect(view, activity) {
        view.keepScreenOn = true
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            view.keepScreenOn = false
            activity?.requestedOrientation = prevOrientation
        }
    }

    val track = playbackState.currentTrack
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekFraction by remember { mutableFloatStateOf(0f) }
    val currentFraction = if (isDraggingSeek) {
        dragSeekFraction
    } else {
        (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }
    val currentPosMs = if (isDraggingSeek) (dragSeekFraction * durationMs).toLong() else playbackState.positionMs
    val remainingMs = (durationMs - currentPosMs).coerceAtLeast(0L)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF191210),
                        colors.background,
                        Color(0xFF0A0A0C),
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        // Top Header: RETUMBERO RD | Modo Carro | Car exit + Settings + Menu
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Speaker,
                    contentDescription = null,
                    tint = colors.accentBright,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    color = colors.accent,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.sp,
                )
            }

            Text(
                text = "Modo Carro",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onExitCarMode,
                    modifier = Modifier.testTag("car_exit_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = "Salir de Modo Carro",
                        tint = colors.accentBright,
                    )
                }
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
                            text = { Text("Prueba de bocinas", color = colors.textPrimary) },
                            onClick = {
                                menuExpanded = false
                                onOpenSpeakerTest()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Salir de Modo Carro", color = colors.accentBright) },
                            onClick = {
                                menuExpanded = false
                                onExitCarMode()
                            },
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 460.dp

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left Side: Large Album Art + Title + Artist + Album
                    Column(
                        modifier = Modifier
                            .weight(0.38f)
                            .fillMaxHeight()
                            .padding(end = 16.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        AlbumArtImage(
                            artUri = track?.albumArtUri,
                            contentDescription = "Portada",
                            cornerRadius = 16.dp,
                            iconSize = 56.dp,
                            modifier = Modifier
                                .size(156.dp)
                                .border(1.dp, colors.border, RoundedCornerShape(16.dp)),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = track?.title ?: "Sin canción",
                            color = colors.textPrimary,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = track?.let { "— ${it.artist}" } ?: "",
                            color = colors.textSecondary,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track?.let { "Álbum: ${it.album} • ${formatDurationMs(it.durationMs)}" } ?: "",
                            color = colors.textMuted,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Right Side: GIANT Transport Buttons + Wide Seekbar + Shortcut Cards
                    Column(
                        modifier = Modifier
                            .weight(0.62f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // GIANT Previous / Play-Pause / Next
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(colors.accent, colors.accentDeep))
                                    )
                                    .testTag("car_btn_prev")
                                    .clickable(onClick = onPreviousClick),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FastRewind,
                                    contentDescription = "Anterior",
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(104.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(colors.accentBright, colors.accent, colors.accentDeep)
                                        )
                                    )
                                    .testTag("car_btn_play_pause")
                                    .clickable(onClick = onPlayPauseClick),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playbackState.isPlaying) "Pausar" else "Reproducir",
                                    tint = Color.White,
                                    modifier = Modifier.size(54.dp),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(colors.accent, colors.accentDeep))
                                    )
                                    .testTag("car_btn_next")
                                    .clickable(onClick = onNextClick),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FastForward,
                                    contentDescription = "Siguiente",
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }

                        // Wide Seekbar with elapsed & remaining (-2:28)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Slider(
                                value = currentFraction,
                                onValueChange = { frac ->
                                    isDraggingSeek = true
                                    dragSeekFraction = frac
                                },
                                onValueChangeFinished = {
                                    isDraggingSeek = false
                                    onSeekTo((dragSeekFraction * durationMs).toLong())
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.accentBright,
                                    activeTrackColor = colors.accent,
                                    inactiveTrackColor = Color(0xFF2D2D35),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                                    .testTag("car_seek_slider"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = formatDurationMs(currentPosMs),
                                    color = colors.textPrimary,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                )
                                Text(
                                    text = "-${formatDurationMs(remainingMs)}",
                                    color = colors.textSecondary,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 14.sp,
                                )
                            }
                        }

                        // Shortcuts Row: Ecualizador + Modo Retumbe
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(0.95f)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(colors.surfaceElevated, colors.accent.copy(alpha = 0.28f))
                                        )
                                    )
                                    .border(1.2.dp, colors.accent.copy(alpha = 0.7f), RoundedCornerShape(50))
                                    .testTag("car_shortcut_eq")
                                    .clickable(onClick = onOpenEqualizer)
                                    .padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Equalizer,
                                    contentDescription = null,
                                    tint = colors.accentBright,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Ecualizador",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        if (retumbeActive) {
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFF4A190C), Color(0xFF28120B))
                                            )
                                        } else {
                                            Brush.horizontalGradient(
                                                listOf(colors.surface, colors.surfaceElevated)
                                            )
                                        }
                                    )
                                    .border(
                                        1.2.dp,
                                        if (retumbeActive) colors.accentBright else colors.border,
                                        RoundedCornerShape(18.dp),
                                    )
                                    .testTag("car_shortcut_retumbe")
                                    .clickable(onClick = onToggleRetumbe)
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            tint = colors.accentBright,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Modo Retumbe",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                        )
                                    }
                                    Text(
                                        text = if (retumbeActive) "Refuerzo activo — carretera" else "Toca para activar bajos",
                                        color = colors.textSecondary,
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                    )
                                }
                                Switch(
                                    checked = retumbeActive,
                                    onCheckedChange = { onToggleRetumbe() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = colors.accent,
                                        uncheckedThumbColor = colors.textSecondary,
                                        uncheckedTrackColor = colors.surfaceElevated,
                                    ),
                                )
                            }
                        }
                    }
                }
            } else {
                // Compact portrait fallback while orientation settles
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    AlbumArtImage(
                        artUri = track?.albumArtUri,
                        contentDescription = "Portada",
                        cornerRadius = 16.dp,
                        iconSize = 56.dp,
                        modifier = Modifier.size(160.dp),
                    )
                    Text(
                        text = track?.title ?: "Sin canción",
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        maxLines = 1,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onPreviousClick, modifier = Modifier.size(64.dp)) {
                            Icon(Icons.Rounded.FastRewind, "Anterior", tint = Color.White, modifier = Modifier.size(36.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                                .clickable(onClick = onPlayPauseClick),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Reproducir o pausar",
                                tint = Color.White,
                                modifier = Modifier.size(46.dp),
                            )
                        }
                        IconButton(onClick = onNextClick, modifier = Modifier.size(64.dp)) {
                            Icon(Icons.Rounded.FastForward, "Siguiente", tint = Color.White, modifier = Modifier.size(36.dp))
                        }
                    }
                }
            }
        }
    }
}
