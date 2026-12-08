package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.model.EqualizerState
import com.example.model.PlaybackResumeSnapshot
import com.example.model.SoundEffectsState
import com.example.model.StereoSourceMode
import com.example.model.Track
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.CarStereoPanel
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatSleepRemaining
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.retumberoScreenBackgroundBrush

@Composable
fun HomeScreen(
    playbackState: PlaybackUiState,
    tracks: List<Track>,
    equalizerState: EqualizerState,
    effectsState: SoundEffectsState,
    sourceMode: StereoSourceMode,
    stereoFlash: String?,
    isScanning: Boolean,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onBassClick: () -> Unit,
    onEqClick: () -> Unit,
    onOpenLocalAudioFile: (Uri) -> Unit,
    onSrcClick: () -> Unit,
    onBandClick: () -> Unit,
    onModeClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onTrackClick: (Track) -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCarMode: () -> Unit,
    onOpenPartyMode: () -> Unit,
    onOpenSpeakerTest: () -> Unit,
    onOpenRingtoneMaker: () -> Unit,
    onOpenSubwoofer: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenVoiceRecorder: () -> Unit,
    onOpenLiveProcessor: () -> Unit = {},
    onOpenToolsHub: () -> Unit,
    onRescanClick: () -> Unit,
    favoriteIds: Set<Long> = emptySet(),
    resumeSnapshot: PlaybackResumeSnapshot? = null,
    onResumeLastPlayback: () -> Unit = {},
    onToggleFavorite: (Long) -> Unit = {},
    onPlayAllShuffled: (List<Track>) -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    onTutorialZoneBounds: (Int, Rect) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    var showCarStereo by rememberSaveable { mutableStateOf(false) }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) onOpenLocalAudioFile(uri)
        },
    )

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekFraction by remember { mutableFloatStateOf(0f) }
    val currentFraction = if (isDraggingSeek) {
        dragSeekFraction
    } else {
        (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    val resumableTrack = remember(resumeSnapshot, tracks) {
        val snapId = resumeSnapshot?.currentTrackId ?: return@remember null
        tracks.firstOrNull { it.id == snapId }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(retumberoScreenBackgroundBrush())
            .windowInsetsPadding(WindowInsets.statusBars),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize(),
        ) {
            // Top Brand Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onOpenToolsHub,
                        modifier = Modifier.testTag("home_tools_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "Todas las herramientas",
                            tint = colors.accentBright,
                        )
                    }
                    if (playbackState.sleepTimerRemainingSec > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.accent.copy(alpha = 0.18f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = "Temporizador activo",
                                tint = colors.accentBright,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = formatSleepRemaining(playbackState.sleepTimerRemainingSec),
                                color = colors.accentBright,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        color = colors.accent,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.subtitle_phone_music),
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenLibrary,
                        modifier = Modifier.testTag("home_library_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = "Biblioteca",
                            tint = colors.accentBright,
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Ajustes",
                            tint = colors.textSecondary,
                        )
                    }
                }
            }

            // Seguir donde ibas banner (solo si hay canciones y estado previo)
            if (resumableTrack != null &&
                (playbackState.currentTrack == null ||
                    (playbackState.currentTrack.id != resumableTrack.id && !playbackState.isPlaying))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onResumeLastPlayback)
                        .testTag("home_resume_card")
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArtImage(
                        artUri = resumableTrack.albumArtUri,
                        contentDescription = "Portada de ${resumableTrack.title}",
                        cornerRadius = 8.dp,
                        iconSize = 18.dp,
                        modifier = Modifier.size(36.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SEGUIR DONDE IBAS",
                            color = colors.accentBright,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                        )
                        Text(
                            text = "${resumableTrack.title} · ${formatDurationMs(resumeSnapshot?.positionMs ?: 0L)}",
                            color = colors.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.accent)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "Reanudar",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                        )
                    }
                }
            }

            // Sección principal: CANCIONES EN TU TELÉFONO de inmediato (Tutorial Zone 0)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        onTutorialZoneBounds(0, coords.boundsInRoot())
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.songs_on_phone),
                            color = colors.textPrimary,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (tracks.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.accent.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "${tracks.size}",
                                    color = colors.accentBright,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (tracks.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.accent)
                                    .testTag("home_shuffle_all_button")
                                    .clickable { onPlayAllShuffled(tracks) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "Reproducir aleatorio",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Mezclar",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        IconButton(
                            onClick = onRescanClick,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("home_rescan_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Actualizar canciones",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                if (tracks.isEmpty()) {
                    // Sin canciones -> no mostrar canciones ni tarjetas de relleno
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = colors.accent.copy(alpha = 0.7f),
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = when {
                                    !hasAudioPermission -> "Necesitamos acceso al audio del teléfono para cargar tu música."
                                    isScanning -> "Buscando música en tu teléfono…"
                                    else -> "No hay canciones guardadas en tu teléfono."
                                },
                                color = colors.textSecondary,
                                fontSize = 14.5.sp,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            if (!hasAudioPermission) {
                                Button(
                                    onClick = onRequestAudioPermission,
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                    modifier = Modifier.testTag("home_request_permission_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.LockOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Permitir audio del teléfono", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(onClick = onRescanClick) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(17.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Actualizar", color = colors.textPrimary)
                                    }
                                    OutlinedButton(
                                        onClick = { audioFilePicker.launch(arrayOf("audio/*")) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FolderOpen,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(17.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Abrir audio", color = colors.textPrimary)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_tracks_list"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        items(tracks, key = { it.id }) { track ->
                            val isCurrent = playbackState.currentTrack?.id == track.id
                            HomeTrackRow(
                                track = track,
                                isCurrent = isCurrent,
                                isPlaying = isCurrent && playbackState.isPlaying,
                                isFavorite = track.id in favoriteIds,
                                onToggleFavorite = { onToggleFavorite(track.id) },
                                onClick = { onTrackClick(track) },
                            )
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = colors.border.copy(alpha = 0.45f),
                            )
                        }
                    }
                }
            }

            // Panel Car Stereo desplegable bajo demanda (colapsado al iniciar para priorizar canciones)
            AnimatedVisibility(
                visible = showCarStereo,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    CarStereoPanel(
                        currentTrack = playbackState.currentTrack,
                        positionMs = playbackState.positionMs,
                        volumeFraction = playbackState.volumeFraction,
                        bassBoostActive = effectsState.bassBoostEnabled || effectsState.retumbeMode,
                        eqEnabled = equalizerState.enabled,
                        proModeActive = equalizerState.isProMode,
                        retumbeActive = effectsState.retumbeMode,
                        activePreset = equalizerState.preset,
                        sourceMode = sourceMode,
                        statusFlash = stereoFlash,
                        onVolumeChange = onVolumeChange,
                        onBassClick = onBassClick,
                        onEqClick = onEqClick,
                        onUsbClick = { audioFilePicker.launch(arrayOf("audio/*")) },
                        onSrcClick = onSrcClick,
                        onBandClick = onBandClick,
                        onModeClick = onModeClick,
                        onPreviousClick = onPreviousClick,
                        onNextClick = onNextClick,
                        onDisplayClick = {
                            if (playbackState.currentTrack != null) onOpenPlayer()
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    if (playbackState.currentTrack != null) {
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
                                inactiveTrackColor = Color(0xFF2B2B33),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(26.dp)
                                .testTag("home_seek_slider"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Quick Tools Bar (Tutorial Step 3 & Step 4 highlight zone)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        onTutorialZoneBounds(2, coords.boundsInRoot())
                        onTutorialZoneBounds(3, coords.boundsInRoot())
                        if (playbackState.currentTrack == null) {
                            onTutorialZoneBounds(1, coords.boundsInRoot())
                        }
                    }
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HomeQuickToolChip(
                    icon = Icons.Rounded.LibraryMusic,
                    label = "Biblioteca",
                    onClick = onOpenLibrary,
                    highlighted = true,
                    testTag = "home_chip_library",
                )
                HomeQuickToolChip(
                    icon = Icons.Rounded.Tune,
                    label = if (showCarStereo) "Ocultar estéreo" else "Panel estéreo",
                    onClick = { showCarStereo = !showCarStereo },
                    highlighted = showCarStereo,
                    testTag = "home_chip_stereo",
                )
                HomeQuickToolChip(
                    icon = Icons.Rounded.GraphicEq,
                    label = "En vivo",
                    onClick = onOpenLiveProcessor,
                    testTag = "home_chip_live_processor",
                )
                HomeQuickToolChip(
                    icon = Icons.Rounded.DirectionsCar,
                    label = "Modo Carro",
                    onClick = onOpenCarMode,
                    testTag = "home_chip_car_mode",
                )
                HomeQuickToolChip(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Modo Fiesta",
                    onClick = onOpenPartyMode,
                    testTag = "home_chip_party",
                )
                HomeQuickToolChip(
                    icon = Icons.Rounded.BluetoothAudio,
                    label = "Subwoofer",
                    onClick = onOpenSubwoofer,
                    testTag = "home_chip_subwoofer",
                )
                HomeQuickToolChip(
                    icon = Icons.Rounded.Speaker,
                    label = "Bocinas",
                    onClick = onOpenSpeakerTest,
                    testTag = "home_chip_speaker_test",
                )
                HomeQuickToolChip(
                    icon = Icons.Rounded.ContentCut,
                    label = "Crear tono",
                    onClick = onOpenRingtoneMaker,
                    testTag = "home_chip_ringtone",
                )
                HomeQuickToolChip(
                    icon = Icons.Rounded.Folder,
                    label = "Carpetas",
                    onClick = onOpenFolders,
                    testTag = "home_chip_folders",
                )
                HomeQuickToolChip(
                    icon = Icons.Rounded.VideoLibrary,
                    label = "Videos",
                    onClick = onOpenVideos,
                    testTag = "home_chip_videos",
                )
                HomeQuickToolChip(
                    icon = Icons.Rounded.Mic,
                    label = "Grabadora",
                    onClick = onOpenVoiceRecorder,
                    testTag = "home_chip_recorder",
                )
                HomeQuickToolChip(
                    icon = Icons.Rounded.Apps,
                    label = "Herramientas",
                    onClick = onOpenToolsHub,
                    testTag = "home_chip_tools",
                )
            }

            // Compact Now Playing Mini-Player (solo aparece cuando hay una canción activa)
            val currentTrack = playbackState.currentTrack
            if (currentTrack != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .onGloballyPositioned { coords ->
                            onTutorialZoneBounds(1, coords.boundsInRoot())
                        }
                        .clickable(onClick = onOpenPlayer)
                        .testTag("home_mini_player"),
                ) {
                    // Barra de progreso fina superior
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(Color(0xFF25252E)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(currentFraction)
                                .height(2.5.dp)
                                .background(colors.accentBright),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AlbumArtImage(
                            artUri = currentTrack.albumArtUri,
                            contentDescription = "Portada de ${currentTrack.title}",
                            cornerRadius = 10.dp,
                            iconSize = 20.dp,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentTrack.title,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${currentTrack.artist} · ${formatDurationMs(playbackState.positionMs)} / ${formatDurationMs(playbackState.durationMs)}",
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onPreviousClick,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("home_btn_previous"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Anterior",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(colors.accentBright, colors.accent, colors.accentDeep),
                                    ),
                                )
                                .testTag("home_btn_play_pause")
                                .clickable(onClick = onPlayPauseClick),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playbackState.isPlaying) "Pausar" else "Reproducir",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        IconButton(
                            onClick = onNextClick,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("home_btn_next"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Siguiente",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun HomeTrackRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = LocalRetumberoColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("home_track_${track.id}")
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) {
            AlbumArtImage(
                artUri = track.albumArtUri,
                contentDescription = "Portada de ${track.title}",
                cornerRadius = 9.dp,
                iconSize = 22.dp,
                modifier = Modifier
                    .size(50.dp)
                    .then(
                        if (isCurrent) {
                            Modifier.border(1.5.dp, colors.accentBright, RoundedCornerShape(9.dp))
                        } else {
                            Modifier
                        },
                    ),
            )
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Reproduciendo",
                        tint = colors.accentBright,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isCurrent) colors.accentBright else colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${track.artist} — ${track.album}",
                color = colors.textSecondary,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = formatDurationMs(track.durationMs),
            color = if (isCurrent) colors.accent else colors.textSecondary,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 12.sp,
        )
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Quitar de favoritos" else "Agregar a favoritos",
                tint = if (isFavorite) colors.accentBright else colors.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun HomeQuickToolChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    testTag: String,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (highlighted) colors.accent else colors.surfaceElevated)
            .border(
                1.dp,
                if (highlighted) colors.accentBright else colors.accent.copy(alpha = 0.4f),
                shape,
            )
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) Color.White else colors.accentBright,
            modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (highlighted) Color.White else colors.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
