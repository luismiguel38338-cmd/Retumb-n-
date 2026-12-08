package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackUiState
import com.example.model.RepeatModeState
import com.example.model.UserPlaylist
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.AnimatedPlayPauseMorphButton
import com.example.ui.components.RetumbonLogo
import com.example.ui.components.formatDurationMs
import com.example.ui.components.retumberoInteractive
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoHaptics
import com.example.ui.theme.LocalRetumberoMotion
import com.example.ui.theme.ObsidianCardGradient
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.retumberoScreenBackgroundBrush

/**
 * Pantalla 3 (PDF pág. 5): REPRODUCTOR (INICIO).
 * - Barra superior: logo discreto + "RETUMBÓN RD", carpeta y menú de opciones (...)
 * - Etiqueta "Ahora reproduciendo"
 * - Portada grande cuadrada con bordes redondeados
 * - Título y artista centrados + botón favorito sutil
 * - Barra de progreso roja con tiempos
 * - Controles: Aleatorio, Anterior, Pausa/Reproducir en círculo rojo, Siguiente, Repetir
 * - Dos accesos directos inferiores: DSP (Motor de bajo) y ECUALIZADOR (31 bandas)
 * - Barra fija inferior con 5 pestañas: INICIO · MI MÚSICA · BUSCAR · DSP · AJUSTES
 */
@Composable
fun PlayerScreen(
    playbackState: PlaybackUiState,
    playbackErrorMessage: String?,
    isFavorite: Boolean,
    showLyricsSetting: Boolean,
    currentLyrics: String?,
    playlists: List<UserPlaylist>,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (String, Long) -> Unit,
    onNavigateBassEngine: () -> Unit,
    onNavigateEqualizer: () -> Unit,
    onNavigateEffects: () -> Unit,
    onNavigateFolders: () -> Unit,
    onNavigateToolsHub: () -> Unit,
    onNavigatePartyMode: () -> Unit,
    onNavigateRingtoneMaker: (Long?) -> Unit,
    onNavigateCarMode: () -> Unit,
    onNavigateSpeedPitch: () -> Unit,
    onNavigateEditTrack: (Long?) -> Unit,
    onNavigateShareTrack: (Long?) -> Unit,
    onNavigateCastToTv: () -> Unit,
    onNavigateFloatingPlayer: () -> Unit,
    onNavigateAbRepeat: () -> Unit,
    onNavigateVocalRemover: () -> Unit,
    onNavigateSongCutter: (Long?) -> Unit,
    artModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val motion = LocalRetumberoMotion.current
    val haptics = LocalRetumberoHaptics.current
    val track = playbackState.currentTrack

    var menuExpanded by remember { mutableStateOf(false) }
    var showingLyricsPanel by remember { mutableStateOf(false) }
    var showAddPlaylistDialog by remember { mutableStateOf(false) }

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekFraction by remember { mutableFloatStateOf(0f) }
    val currentFraction = if (isDraggingSeek) {
        dragSeekFraction
    } else {
        (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    val favTint by animateColorAsState(
        targetValue = if (isFavorite) colors.accentBright else colors.textMuted,
        animationSpec = tween(durationMillis = motion.duration(180)),
        label = "player_fav_tint",
    )
    val shuffleTint by animateColorAsState(
        targetValue = if (playbackState.shuffleEnabled) colors.accentBright else colors.textSecondary,
        animationSpec = tween(durationMillis = motion.duration(180)),
        label = "player_shuffle_tint",
    )
    val repeatTint by animateColorAsState(
        targetValue = if (playbackState.repeatMode != RepeatModeState.OFF) colors.accentBright else colors.textSecondary,
        animationSpec = tween(durationMillis = motion.duration(180)),
        label = "player_repeat_tint",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(retumberoScreenBackgroundBrush(hero = true))
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("player_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Encabezado superior: Logo + RETUMBÓN RD a la izquierda; Carpeta y Opciones a la derecha
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RetumbonLogo(size = 24.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = Color.White)) { append("RETUMBÓN ") }
                            withStyle(SpanStyle(color = colors.accentBright)) { append("RD") }
                        },
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        letterSpacing = 0.8.sp,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onNavigateFolders()
                        },
                        modifier = Modifier.testTag("player_folders_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = "Carpetas",
                            tint = colors.textSecondary,
                        )
                    }

                    Box {
                        IconButton(
                            onClick = {
                                haptics.tap()
                                menuExpanded = true
                            },
                            modifier = Modifier.testTag("player_more_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Opciones",
                                tint = colors.textSecondary,
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = colors.surfaceElevated,
                        ) {
                            if (showLyricsSetting) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (showingLyricsPanel) "Ver portada" else "Ver letra incrustada",
                                            color = Color.White,
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Lyrics, null, tint = colors.accentBright) },
                                    onClick = {
                                        menuExpanded = false
                                        showingLyricsPanel = !showingLyricsPanel
                                    },
                                )
                            }
                            if (track != null && playlists.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Añadir a lista", color = Color.White) },
                                    leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, null, tint = colors.accentBright) },
                                    onClick = {
                                        menuExpanded = false
                                        showAddPlaylistDialog = true
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Efectos espaciales", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accentBright) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateEffects()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Centro de herramientas", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Apps, null, tint = colors.accentBright) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateToolsHub()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Modo Fiesta", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accent) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigatePartyMode()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Modo Carro", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.DirectionsCar, null, tint = colors.accentBright) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateCarMode()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Repetir A–B", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Repeat, null, tint = colors.accentBright) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateAbRepeat()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Quita la voz (Pista)", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.RecordVoiceOver, null, tint = colors.accent) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateVocalRemover()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Recortar canción", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.ContentCut, null, tint = colors.accentBright) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateSongCutter(track?.id)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Crear tono", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.ContentCut, null, tint = colors.accent) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateRingtoneMaker(track?.id)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Velocidad y tono", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Speed, null, tint = colors.accentBright) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateSpeedPitch()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Editar canción", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = colors.accent) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateEditTrack(track?.id)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Compartir", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Share, null, tint = colors.accentBright) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateShareTrack(track?.id)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Enviar a TV", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Cast, null, tint = colors.accent) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateCastToTv()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Mini reproductor flotante", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.PictureInPictureAlt, null, tint = colors.accentBright) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateFloatingPlayer()
                                },
                            )
                        }
                    }
                }
            }

            // "Ahora reproduciendo" alineado a la izquierda sobre la portada
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Ahora reproduciendo",
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                )
                if (playbackErrorMessage != null) {
                    Text(
                        text = playbackErrorMessage,
                        color = colors.accentBright,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else if (!hasAudioPermission) {
                    Text(
                        text = "Permitir música local",
                        color = colors.accentBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onRequestAudioPermission),
                    )
                }
            }

            // Portada grande cuadrada o letra local al tocar
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = 320.dp)
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f)
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = Color.Black,
                        spotColor = colors.accent.copy(alpha = 0.25f),
                    )
                    .clickable(enabled = showLyricsSetting) {
                        showingLyricsPanel = !showingLyricsPanel
                    },
            ) {
                if (showingLyricsPanel && showLyricsSetting) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF121215))
                            .border(1.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                            .padding(16.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(
                                text = "LETRA LOCAL",
                                color = colors.accentBright,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = currentLyrics ?: "Este archivo local no incluye letra incrustada.\n\nFormato: ${track?.formatLabel ?: "Audio local"}",
                                color = Color.White,
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                            )
                        }
                    }
                } else {
                    AlbumArtImage(
                        artUri = track?.albumArtUri,
                        contentDescription = "Portada de ${track?.title ?: "canción"}",
                        fallbackTitle = track?.title,
                        cornerRadius = 18.dp,
                        iconSize = 80.dp,
                        modifier = artModifier.fillMaxSize(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Título + Artista + Corazón favorito sutil
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = track?.title ?: "Sin canción seleccionada",
                        color = Color.White,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = track?.artist ?: "Toca Mi Música para reproducir del teléfono",
                        color = colors.textSecondary,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }

                IconButton(
                    onClick = {
                        haptics.toggle()
                        onToggleFavorite()
                    },
                    enabled = track != null,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .testTag("player_favorite_button"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorito",
                        tint = favTint,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Barra de progreso roja + tiempos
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
                    inactiveTrackColor = Color(0xFF28282E),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .testTag("player_seek_slider"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDurationMs(
                        if (isDraggingSeek) (dragSeekFraction * durationMs).toLong()
                        else playbackState.positionMs
                    ),
                    color = colors.accentBright,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                )
                Text(
                    text = formatDurationMs(playbackState.durationMs),
                    color = colors.textSecondary,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 5 controles de transporte: Aleatorio, Anterior, Pausa/Play círculo rojo, Siguiente, Repetir
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        haptics.toggle()
                        onToggleShuffle()
                    },
                    modifier = Modifier.testTag("player_btn_shuffle"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Aleatorio",
                        tint = shuffleTint,
                        modifier = Modifier.size(24.dp),
                    )
                }

                IconButton(
                    onClick = {
                        haptics.tap()
                        onPreviousClick()
                    },
                    modifier = Modifier.testTag("player_btn_previous"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Anterior",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                }

                AnimatedPlayPauseMorphButton(
                    isPlaying = playbackState.isPlaying,
                    onClick = onPlayPauseClick,
                    size = 66.dp,
                    iconSize = 34.dp,
                    filledCircle = true,
                    iconTint = Color.White,
                    modifier = Modifier.testTag("player_btn_play_pause"),
                )

                IconButton(
                    onClick = {
                        haptics.tap()
                        onNextClick()
                    },
                    modifier = Modifier.testTag("player_btn_next"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Siguiente",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                }

                IconButton(
                    onClick = {
                        haptics.toggle()
                        onCycleRepeat()
                    },
                    modifier = Modifier.testTag("player_btn_repeat"),
                ) {
                    Icon(
                        imageVector = if (playbackState.repeatMode == RepeatModeState.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        },
                        contentDescription = "Repetir",
                        tint = repeatTint,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dos accesos directos: DSP (Motor de bajo) y ECUALIZADOR (31 bandas)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PlayerDspShortcutButton(
                    label = "DSP",
                    icon = Icons.Rounded.GraphicEq,
                    onClick = onNavigateBassEngine,
                    testTag = "player_shortcut_dsp",
                    modifier = Modifier.weight(1f),
                )
                PlayerDspShortcutButton(
                    label = "ECUALIZADOR",
                    icon = Icons.Rounded.Equalizer,
                    onClick = onNavigateEqualizer,
                    testTag = "player_shortcut_equalizer",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showAddPlaylistDialog && track != null) {
        AlertDialog(
            onDismissRequest = { showAddPlaylistDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Añadir a lista", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    playlists.forEach { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddToPlaylist(playlist.id, track.id)
                                    showAddPlaylistDialog = false
                                }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(playlist.name, color = Color.White, fontSize = 15.sp)
                            Text("${playlist.trackIds.size} canciones", color = colors.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddPlaylistDialog = false }) {
                    Text("Cerrar", color = colors.accentBright)
                }
            },
        )
    }
}

@Composable
private fun PlayerDspShortcutButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .height(48.dp)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(ObsidianCardGradient)
            .border(1.dp, colors.border, shape)
            .retumberoInteractive(
                cornerRadius = 24.dp,
                pressedScale = 0.96f,
                onClick = onClick,
            )
            .testTag(testTag)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = colors.accentBright,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = Color.White,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
        )
    }
}
