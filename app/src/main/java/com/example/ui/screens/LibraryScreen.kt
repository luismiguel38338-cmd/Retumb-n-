package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackUiState
import com.example.model.Album
import com.example.model.Artist
import com.example.model.GenreSummary
import com.example.model.PlaybackResumeSnapshot
import com.example.model.Track
import com.example.model.UserPlaylist
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.MiniEqualizerBars
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.StaggeredEntranceBox
import com.example.ui.components.formatDurationMs
import com.example.ui.components.retumberoInteractive
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoHaptics
import com.example.ui.theme.ObsidianCardGradient
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.retumberoScreenBackgroundBrush

private enum class LibraryHubSection {
    PLAYLISTS,
    SONGS,
    ARTISTS,
    ALBUMS,
    HIGH_RES,
}

/**
 * Pantalla 2 (PDF pág. 4): BIBLIOTECA (Mi Música).
 * - 6 tarjetas oscuras con insignias circulares rojas:
 *   REPRODUCIR TODO, LISTAS, CANCIONES, ARTISTAS, ÁLBUMES y ALTA RESOLUCIÓN.
 * - Sub-vistas virtualizadas con LazyColumn fluidas incluso para +10 000 canciones.
 * - Barra fija inferior con 5 pestañas: INICIO · MI MÚSICA · BUSCAR · DSP · AJUSTES.
 */
@Composable
fun LibraryScreen(
    focusSearchOnStart: Boolean,
    searchQuery: String,
    activeGenreFilter: String,
    tracks: List<Track>,
    allTracks: List<Track>,
    highResTracks: List<Track>,
    newTrackIds: Set<Long>,
    albums: List<Album>,
    artists: List<Artist>,
    genres: List<GenreSummary>,
    playlists: List<UserPlaylist>,
    favoriteIds: Set<Long>,
    playbackState: PlaybackUiState,
    hasAudioPermission: Boolean,
    isScanning: Boolean,
    onRequestAudioPermission: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearGenreFilter: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayAllShuffled: (List<Track>) -> Unit,
    onPlayNextInQueue: (Track) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onCreatePlaylist: (String, Long?) -> Unit,
    onAddTrackToPlaylist: (String, Long) -> Unit,
    onRemoveTrackFromPlaylist: (String, Long) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlayPauseClick: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenVoiceSearch: () -> Unit,
    onOpenSortLibrary: () -> Unit,
    onOpenNewSongsScan: () -> Unit,
    onOpenGenresExplore: () -> Unit,
    onOpenSongCutter: (Long?) -> Unit,
    onOpenRingtoneMaker: (Long?) -> Unit,
    onEditTrack: (Long) -> Unit,
    onShareTrack: (Long) -> Unit,
    onOpenFolders: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenToolsHub: () -> Unit,
    onRescanLibrary: () -> Unit,
    resumeSnapshot: PlaybackResumeSnapshot? = null,
    onResumeLastPlayback: () -> Unit = {},
    artModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val haptics = LocalRetumberoHaptics.current

    var activeSectionName by rememberSaveable {
        mutableStateOf<String?>(if (focusSearchOnStart) LibraryHubSection.SONGS.name else null)
    }
    var selectedAlbumId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedAlbumTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedArtistName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }

    val activeSection = remember(activeSectionName) {
        LibraryHubSection.entries.firstOrNull { it.name == activeSectionName }
    }
    val selectedAlbum = remember(selectedAlbumId, selectedAlbumTitle, albums) {
        selectedAlbumId?.let { id ->
            albums.firstOrNull { it.id == id && (selectedAlbumTitle == null || it.title == selectedAlbumTitle) }
        }
    }
    val selectedArtist = remember(selectedArtistName, artists) {
        selectedArtistName?.let { name -> artists.firstOrNull { it.name == name } }
    }

    val hubScrollState = rememberScrollState()
    val songsListState = rememberLazyListState()
    val highResListState = rememberLazyListState()
    val albumsListState = rememberLazyListState()
    val artistsListState = rememberLazyListState()
    val playlistsListState = rememberLazyListState()

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var pendingTrackForPlaylist by remember { mutableStateOf<Track?>(null) }
    var detailsTrack by remember { mutableStateOf<Track?>(null) }

    BackHandler(enabled = activeSection != null) {
        when {
            selectedAlbum != null -> {
                selectedAlbumId = null
                selectedAlbumTitle = null
            }
            selectedArtist != null -> selectedArtistName = null
            selectedPlaylistId != null -> selectedPlaylistId = null
            else -> activeSectionName = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(retumberoScreenBackgroundBrush())
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("library_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 620.dp)
                .fillMaxWidth(),
        ) {
            if (activeSection == null) {
                // Encabezado limpio "Biblioteca" + botón discreto de herramientas/re-escaneo
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onRescanLibrary()
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .testTag("library_rescan_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Actualizar biblioteca",
                            tint = if (isScanning) colors.accentBright else colors.textSecondary,
                        )
                    }

                    Text(
                        text = "Biblioteca",
                        color = Color.White,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        modifier = Modifier.align(Alignment.Center),
                    )

                    IconButton(
                        onClick = {
                            haptics.tap()
                            onOpenToolsHub()
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .testTag("library_tools_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "Herramientas",
                            tint = colors.textSecondary,
                        )
                    }
                }

                if (!hasAudioPermission) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Permiso necesario para leer tu música local",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "RETUMBÓN RD solo reproduce archivos guardados en tu teléfono.",
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onRequestAudioPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("library_grant_permission_btn"),
                        ) {
                            Text("Permitir música", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Las 6 tarjetas exactas de PDF pág. 4 + tarjeta rápida «SEGUIR DONDE IBAS»
                val resumeTrack = remember(resumeSnapshot, allTracks) {
                    val targetId = resumeSnapshot?.currentTrackId ?: return@remember null
                    allTracks.firstOrNull { it.id == targetId }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(hubScrollState)
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (resumeTrack != null && resumeSnapshot != null) {
                        val resumeShape = RoundedCornerShape(18.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(4.dp, resumeShape)
                                .clip(resumeShape)
                                .background(ObsidianCardGradient)
                                .border(1.dp, colors.accent.copy(alpha = 0.6f), resumeShape)
                                .retumberoInteractive(
                                    cornerRadius = 18.dp,
                                    pressedScale = 0.985f,
                                    onClick = {
                                        onResumeLastPlayback()
                                        onOpenPlayer()
                                    },
                                )
                                .testTag("library_resume_where_you_left")
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtImage(
                                artUri = resumeTrack.albumArtUri,
                                contentDescription = resumeTrack.title,
                                fallbackTitle = resumeTrack.title,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SEGUIR DONDE IBAS · ${resumeSnapshot.queueLabel.uppercase()}",
                                    color = colors.accentBright,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = resumeTrack.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${resumeTrack.artist} · ${formatDurationMs(resumeSnapshot.positionMs)} / ${formatDurationMs(resumeTrack.durationMs)}",
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.accent)
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = "REANUDAR",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                )
                            }
                        }
                    }

                    StaggeredEntranceBox(index = 0) {
                        LibraryHubCard(
                            title = "REPRODUCIR TODO",
                            subtitle = "${allTracks.size} canciones",
                            icon = Icons.Rounded.PlayArrow,
                            highlighted = true,
                            testTag = "hub_card_play_all",
                            onClick = {
                                if (allTracks.isNotEmpty()) {
                                    onPlayAllShuffled(allTracks)
                                    onOpenPlayer()
                                } else if (!hasAudioPermission) {
                                    onRequestAudioPermission()
                                }
                            },
                        )
                    }
                    StaggeredEntranceBox(index = 1) {
                        LibraryHubCard(
                            title = "LISTAS",
                            subtitle = "${playlists.size} listas",
                            icon = Icons.AutoMirrored.Rounded.List,
                            testTag = "hub_card_playlists",
                            onClick = { activeSectionName = LibraryHubSection.PLAYLISTS.name },
                        )
                    }
                    StaggeredEntranceBox(index = 2) {
                        LibraryHubCard(
                            title = "CANCIONES",
                            subtitle = "${allTracks.size} canciones",
                            icon = Icons.Rounded.MusicNote,
                            testTag = "hub_card_songs",
                            onClick = { activeSectionName = LibraryHubSection.SONGS.name },
                        )
                    }
                    StaggeredEntranceBox(index = 3) {
                        LibraryHubCard(
                            title = "ARTISTAS",
                            subtitle = "${artists.size} artistas",
                            icon = Icons.Rounded.Headset,
                            testTag = "hub_card_artists",
                            onClick = { activeSectionName = LibraryHubSection.ARTISTS.name },
                        )
                    }
                    StaggeredEntranceBox(index = 4) {
                        LibraryHubCard(
                            title = "ÁLBUMES",
                            subtitle = "${albums.size} álbumes",
                            icon = Icons.Rounded.Album,
                            testTag = "hub_card_albums",
                            onClick = { activeSectionName = LibraryHubSection.ALBUMS.name },
                        )
                    }
                    StaggeredEntranceBox(index = 5) {
                        LibraryHubCard(
                            title = "ALTA RESOLUCIÓN",
                            subtitle = "${highResTracks.size} canciones",
                            icon = Icons.Rounded.Hd,
                            testTag = "hub_card_hires",
                            onClick = { activeSectionName = LibraryHubSection.HIGH_RES.name },
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            } else {
                // Sub-pantalla detallada de la sección seleccionada
                val sectionTitle = when (activeSection) {
                    LibraryHubSection.PLAYLISTS -> "Listas"
                    LibraryHubSection.SONGS -> "Canciones"
                    LibraryHubSection.ARTISTS -> "Artistas"
                    LibraryHubSection.ALBUMS -> "Álbumes"
                    LibraryHubSection.HIGH_RES -> "Alta Resolución"
                    null -> "Biblioteca"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            when {
                                selectedAlbum != null -> {
                                    selectedAlbumId = null
                                    selectedAlbumTitle = null
                                }
                                selectedArtist != null -> selectedArtistName = null
                                selectedPlaylistId != null -> selectedPlaylistId = null
                                else -> activeSectionName = null
                            }
                        },
                        modifier = Modifier.testTag("library_sub_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver a Biblioteca",
                            tint = Color.White,
                        )
                    }
                    Text(
                        text = sectionTitle,
                        color = Color.White,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        modifier = Modifier.weight(1f),
                    )
                    if (activeSection == LibraryHubSection.SONGS) {
                        IconButton(onClick = onOpenSortLibrary) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Ordenar canciones",
                                tint = colors.textSecondary,
                            )
                        }
                    }
                    IconButton(onClick = onOpenToolsHub) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "Herramientas",
                            tint = colors.textSecondary,
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeSection) {
                        LibraryHubSection.SONGS -> {
                            val listToShow = if (searchQuery.isNotBlank() || activeGenreFilter != "Todas") tracks else allTracks
                            if (listToShow.isEmpty()) {
                                EmptyLibraryBox("No hay canciones locales disponibles en el teléfono.")
                            } else {
                                LazyColumn(
                                    state = songsListState,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    items(listToShow, key = { it.id }) { track ->
                                        LibraryTrackRow(
                                            track = track,
                                            isActive = playbackState.currentTrack?.id == track.id,
                                            isPlaying = playbackState.isPlaying,
                                            isNew = track.id in newTrackIds,
                                            isFavorite = track.id in favoriteIds,
                                            onPlayClick = { onPlayTrack(track, listToShow) },
                                            onPlayNext = { onPlayNextInQueue(track) },
                                            onToggleFavorite = { onToggleFavorite(track.id) },
                                            onAddToPlaylist = { pendingTrackForPlaylist = track },
                                            onCropSong = { onOpenSongCutter(track.id) },
                                            onMakeRingtone = { onOpenRingtoneMaker(track.id) },
                                            onEditTrack = { onEditTrack(track.id) },
                                            onShareTrack = { onShareTrack(track.id) },
                                            onShowDetails = { detailsTrack = track },
                                            modifier = Modifier.animateItem(),
                                        )
                                    }
                                }
                            }
                        }

                        LibraryHubSection.HIGH_RES -> {
                            if (highResTracks.isEmpty()) {
                                EmptyLibraryBox("No se encontraron pistas FLAC, WAV, ALAC o 24-bit en el teléfono.")
                            } else {
                                LazyColumn(
                                    state = highResListState,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    items(highResTracks, key = { it.id }) { track ->
                                        LibraryTrackRow(
                                            track = track,
                                            isActive = playbackState.currentTrack?.id == track.id,
                                            isPlaying = playbackState.isPlaying,
                                            isNew = false,
                                            isFavorite = track.id in favoriteIds,
                                            onPlayClick = { onPlayTrack(track, highResTracks) },
                                            onPlayNext = { onPlayNextInQueue(track) },
                                            onToggleFavorite = { onToggleFavorite(track.id) },
                                            onAddToPlaylist = { pendingTrackForPlaylist = track },
                                            onCropSong = { onOpenSongCutter(track.id) },
                                            onMakeRingtone = { onOpenRingtoneMaker(track.id) },
                                            onEditTrack = { onEditTrack(track.id) },
                                            onShareTrack = { onShareTrack(track.id) },
                                            onShowDetails = { detailsTrack = track },
                                            modifier = Modifier.animateItem(),
                                        )
                                    }
                                }
                            }
                        }

                        LibraryHubSection.ALBUMS -> {
                            val activeAlbum = selectedAlbum
                            if (activeAlbum != null) {
                                val albumTracks = allTracks.filter {
                                    it.albumId == activeAlbum.id && it.album == activeAlbum.title
                                }
                                SubTrackDrillList(
                                    title = activeAlbum.title,
                                    subtitle = "${activeAlbum.artist} • ${albumTracks.size} canciones",
                                    tracks = albumTracks,
                                    activeTrackId = playbackState.currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    newTrackIds = newTrackIds,
                                    favoriteIds = favoriteIds,
                                    onPlayAll = { albumTracks.firstOrNull()?.let { onPlayTrack(it, albumTracks) } },
                                    onPlayTrack = { onPlayTrack(it, albumTracks) },
                                    onPlayNext = onPlayNextInQueue,
                                    onToggleFavorite = onToggleFavorite,
                                    onAddToPlaylist = { pendingTrackForPlaylist = it },
                                    onCropSong = { onOpenSongCutter(it.id) },
                                    onMakeRingtone = { onOpenRingtoneMaker(it.id) },
                                    onEditTrack = { onEditTrack(it.id) },
                                    onShareTrack = { onShareTrack(it.id) },
                                    onShowDetails = { detailsTrack = it },
                                )
                            } else if (albums.isEmpty()) {
                                EmptyLibraryBox("No hay álbumes disponibles.")
                            } else {
                                LazyColumn(
                                    state = albumsListState,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(albums, key = { "${it.id}_${it.title}" }) { album ->
                                        CollectionRowCard(
                                            title = album.title,
                                            subtitle = "${album.artist} • ${album.trackCount} canciones",
                                            artUri = album.artUri,
                                            fallbackIcon = Icons.Rounded.Album,
                                            onClick = {
                                                selectedAlbumId = album.id
                                                selectedAlbumTitle = album.title
                                            },
                                            modifier = Modifier.animateItem(),
                                        )
                                    }
                                }
                            }
                        }

                        LibraryHubSection.ARTISTS -> {
                            val activeArtist = selectedArtist
                            if (activeArtist != null) {
                                val artistTracks = allTracks.filter { it.artist == activeArtist.name }
                                SubTrackDrillList(
                                    title = activeArtist.name,
                                    subtitle = "${artistTracks.size} canciones",
                                    tracks = artistTracks,
                                    activeTrackId = playbackState.currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    newTrackIds = newTrackIds,
                                    favoriteIds = favoriteIds,
                                    onPlayAll = { artistTracks.firstOrNull()?.let { onPlayTrack(it, artistTracks) } },
                                    onPlayTrack = { onPlayTrack(it, artistTracks) },
                                    onPlayNext = onPlayNextInQueue,
                                    onToggleFavorite = onToggleFavorite,
                                    onAddToPlaylist = { pendingTrackForPlaylist = it },
                                    onCropSong = { onOpenSongCutter(it.id) },
                                    onMakeRingtone = { onOpenRingtoneMaker(it.id) },
                                    onEditTrack = { onEditTrack(it.id) },
                                    onShareTrack = { onShareTrack(it.id) },
                                    onShowDetails = { detailsTrack = it },
                                )
                            } else if (artists.isEmpty()) {
                                EmptyLibraryBox("No hay artistas disponibles.")
                            } else {
                                LazyColumn(
                                    state = artistsListState,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(artists, key = { it.name }) { artist ->
                                        CollectionRowCard(
                                            title = artist.name,
                                            subtitle = "${artist.trackCount} canciones • ${artist.albumCount} álbumes",
                                            artUri = artist.sampleArtUri,
                                            fallbackIcon = Icons.Rounded.Headset,
                                            onClick = { selectedArtistName = artist.name },
                                            modifier = Modifier.animateItem(),
                                        )
                                    }
                                }
                            }
                        }

                        LibraryHubSection.PLAYLISTS -> {
                            val activePlId = selectedPlaylistId
                            if (activePlId != null) {
                                val isFav = activePlId == "FAV"
                                val customPl = playlists.firstOrNull { it.id == activePlId }
                                val plTitle = if (isFav) "Favoritas" else customPl?.name ?: "Lista"
                                val plTracks = when {
                                    isFav -> allTracks.filter { it.id in favoriteIds }
                                    customPl != null -> customPl.trackIds.mapNotNull { id -> allTracks.firstOrNull { it.id == id } }
                                    else -> emptyList()
                                }
                                SubTrackDrillList(
                                    title = plTitle,
                                    subtitle = "${plTracks.size} canciones",
                                    tracks = plTracks,
                                    activeTrackId = playbackState.currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    newTrackIds = newTrackIds,
                                    favoriteIds = favoriteIds,
                                    onPlayAll = { plTracks.firstOrNull()?.let { onPlayTrack(it, plTracks) } },
                                    onPlayTrack = { onPlayTrack(it, plTracks) },
                                    onPlayNext = onPlayNextInQueue,
                                    onToggleFavorite = onToggleFavorite,
                                    onAddToPlaylist = { pendingTrackForPlaylist = it },
                                    onCropSong = { onOpenSongCutter(it.id) },
                                    onMakeRingtone = { onOpenRingtoneMaker(it.id) },
                                    onEditTrack = { onEditTrack(it.id) },
                                    onShareTrack = { onShareTrack(it.id) },
                                    onShowDetails = { detailsTrack = it },
                                    onRemoveFromPlaylist = if (customPl != null) {
                                        { tr -> onRemoveTrackFromPlaylist(customPl.id, tr.id) }
                                    } else null,
                                )
                            } else {
                                LazyColumn(
                                    state = playlistsListState,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    item {
                                        Button(
                                            onClick = {
                                                pendingTrackForPlaylist = null
                                                showCreatePlaylistDialog = true
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.accent.copy(alpha = 0.22f),
                                                contentColor = colors.accentBright,
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().testTag("library_new_playlist_button"),
                                        ) {
                                            Icon(Icons.Rounded.Add, null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Crear nueva lista", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    item {
                                        PlaylistRowCard(
                                            name = "Favoritas",
                                            count = allTracks.count { it.id in favoriteIds },
                                            icon = Icons.Rounded.Favorite,
                                            onClick = { selectedPlaylistId = "FAV" },
                                        )
                                    }
                                    item {
                                        PlaylistRowCard(
                                            name = "Carpetas del teléfono",
                                            count = allTracks.map { it.folderPath }.distinct().size,
                                            icon = Icons.Rounded.Folder,
                                            onClick = onOpenFolders,
                                        )
                                    }
                                    items(playlists, key = { it.id }) { pl ->
                                        PlaylistRowCard(
                                            name = pl.name,
                                            count = pl.trackIds.size,
                                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                            onClick = { selectedPlaylistId = pl.id },
                                            onDelete = { onDeletePlaylist(pl.id) },
                                            modifier = Modifier.animateItem(),
                                        )
                                    }
                                }
                            }
                        }

                        null -> Unit
                    }
                }
            }
        }

        if (playbackState.currentTrack != null) {
            MiniPlayerBar(
                track = playbackState.currentTrack,
                isPlaying = playbackState.isPlaying,
                positionMs = playbackState.positionMs,
                durationMs = playbackState.durationMs,
                onPlayPauseClick = onPlayPauseClick,
                onBarClick = onOpenPlayer,
                artModifier = artModifier,
                modifier = Modifier.widthIn(max = 620.dp),
            )
        }
    }

    if (showCreatePlaylistDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Nueva lista", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("Ej. Bajo Duro RD", color = colors.textMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        onCreatePlaylist(newName, pendingTrackForPlaylist?.id)
                        pendingTrackForPlaylist = null
                        showCreatePlaylistDialog = false
                    }
                }) { Text("Crear", color = colors.accentBright, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            },
        )
    }

    val trackToAdd = pendingTrackForPlaylist
    if (trackToAdd != null && !showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { pendingTrackForPlaylist = null },
            containerColor = colors.surfaceElevated,
            title = { Text("Añadir a lista", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddTrackToPlaylist(pl.id, trackToAdd.id)
                                    pendingTrackForPlaylist = null
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(pl.name, color = Color.White, fontSize = 15.sp)
                            Text("${pl.trackIds.size}", color = colors.textSecondary)
                        }
                    }
                    HorizontalDivider(color = colors.border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCreatePlaylistDialog = true }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = colors.accent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Crear lista nueva…", color = colors.accentBright, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingTrackForPlaylist = null }) {
                    Text("Cerrar", color = colors.textSecondary)
                }
            },
        )
    }

    detailsTrack?.let { dt ->
        AlertDialog(
            onDismissRequest = { detailsTrack = null },
            containerColor = colors.surfaceElevated,
            title = { Text(dt.title, color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Artista: ${dt.artist}", color = colors.textSecondary, fontSize = 13.5.sp)
                    Text("Álbum: ${dt.album}", color = colors.textSecondary, fontSize = 13.5.sp)
                    Text("Duración: ${formatDurationMs(dt.durationMs)}", color = colors.textSecondary, fontSize = 13.5.sp)
                    Text("Formato: ${dt.formatLabel}", color = colors.textSecondary, fontSize = 13.5.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { detailsTrack = null }) {
                    Text("Listo", color = colors.accentBright)
                }
            },
        )
    }
}

@Composable
private fun LibraryHubCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(18.dp)
    val borderColor = if (highlighted) colors.crimsonBorder else colors.border

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (highlighted) 8.dp else 4.dp,
                shape = shape,
                ambientColor = if (highlighted) colors.accent.copy(alpha = 0.25f) else Color.Black,
                spotColor = if (highlighted) colors.accent.copy(alpha = 0.25f) else Color.Black,
            )
            .clip(shape)
            .background(ObsidianCardGradient)
            .border(1.dp, borderColor, shape)
            .retumberoInteractive(
                cornerRadius = 18.dp,
                pressedScale = 0.96f,
                onClick = onClick,
            )
            .testTag(testTag)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(colors.accentBright, colors.accentDeep))
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
                letterSpacing = 0.5.sp,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 12.5.sp,
            )
        }
    }
}

@Composable
private fun EmptyLibraryBox(message: String) {
    val colors = LocalRetumberoColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            color = colors.textSecondary,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun LibraryTrackRow(
    track: Track,
    isActive: Boolean,
    isPlaying: Boolean,
    isNew: Boolean,
    isFavorite: Boolean,
    onPlayClick: () -> Unit,
    onPlayNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onCropSong: () -> Unit,
    onMakeRingtone: () -> Unit,
    onEditTrack: () -> Unit,
    onShareTrack: () -> Unit,
    onShowDetails: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    var menuOpen by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (isActive) {
                    Brush.horizontalGradient(listOf(Color(0xFF211013), Color(0xFF141013)))
                } else {
                    Brush.horizontalGradient(listOf(Color(0xFF101014), Color(0xFF0C0C10)))
                }
            )
            .then(
                if (isActive) Modifier.border(0.9.dp, colors.crimsonBorder, shape) else Modifier
            )
            .retumberoInteractive(
                cornerRadius = 12.dp,
                pressedScale = 0.98f,
                onClick = onPlayClick,
            )
            .testTag("library_track_${track.id}")
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArtImage(
            artUri = track.albumArtUri,
            contentDescription = "Portada de ${track.title}",
            fallbackTitle = track.title,
            cornerRadius = 8.dp,
            iconSize = 20.dp,
            modifier = Modifier.size(46.dp),
        )
        if (isActive) {
            Spacer(modifier = Modifier.width(8.dp))
            MiniEqualizerBars(isPlaying = isPlaying)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = track.title,
                    color = if (isActive) colors.accentBright else Color.White,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isNew) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "NUEVA",
                        color = Color.White,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.accent)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
            Text(
                text = "${track.artist} • ${track.formatLabel}",
                color = colors.textSecondary,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = formatDurationMs(track.durationMs),
            color = if (isActive) colors.accentBright else colors.textSecondary,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 12.sp,
        )
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.MoreVert, "Opciones", tint = colors.textMuted, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = colors.surfaceElevated) {
                DropdownMenuItem(text = { Text("Reproducir siguiente", color = Color.White) }, onClick = { menuOpen = false; onPlayNext() })
                DropdownMenuItem(text = { Text(if (isFavorite) "Quitar de favoritos" else "Agregar a favoritos", color = Color.White) }, onClick = { menuOpen = false; onToggleFavorite() })
                DropdownMenuItem(text = { Text("Añadir a lista", color = Color.White) }, leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, null, tint = colors.accent) }, onClick = { menuOpen = false; onAddToPlaylist() })
                DropdownMenuItem(text = { Text("Recortar canción", color = Color.White) }, leadingIcon = { Icon(Icons.Rounded.ContentCut, null, tint = colors.accentBright) }, onClick = { menuOpen = false; onCropSong() })
                DropdownMenuItem(text = { Text("Crear tono", color = Color.White) }, onClick = { menuOpen = false; onMakeRingtone() })
                DropdownMenuItem(text = { Text("Editar canción", color = Color.White) }, leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = colors.accent) }, onClick = { menuOpen = false; onEditTrack() })
                DropdownMenuItem(text = { Text("Compartir", color = Color.White) }, leadingIcon = { Icon(Icons.Rounded.Share, null, tint = colors.accentBright) }, onClick = { menuOpen = false; onShareTrack() })
                if (onRemoveFromPlaylist != null) {
                    DropdownMenuItem(text = { Text("Quitar de la lista", color = Color(0xFFFF6B6B)) }, onClick = { menuOpen = false; onRemoveFromPlaylist() })
                }
                DropdownMenuItem(text = { Text("Detalles", color = Color.White) }, onClick = { menuOpen = false; onShowDetails() })
            }
        }
    }
}

@Composable
private fun CollectionRowCard(
    title: String,
    subtitle: String,
    artUri: android.net.Uri?,
    fallbackIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(2.dp, shape)
            .clip(shape)
            .background(ObsidianCardGradient)
            .border(1.dp, colors.border, shape)
            .retumberoInteractive(
                cornerRadius = 14.dp,
                pressedScale = 0.98f,
                onClick = onClick,
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (artUri != null) {
            AlbumArtImage(
                artUri = artUri,
                contentDescription = title,
                fallbackTitle = title,
                modifier = Modifier.size(50.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(colors.accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(fallbackIcon, null, tint = colors.accentBright)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = colors.textSecondary, fontSize = 12.5.sp, maxLines = 1)
        }
    }
}

@Composable
private fun SubTrackDrillList(
    title: String,
    subtitle: String,
    tracks: List<Track>,
    activeTrackId: Long?,
    isPlaying: Boolean,
    newTrackIds: Set<Long>,
    favoriteIds: Set<Long>,
    onPlayAll: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onCropSong: (Track) -> Unit,
    onMakeRingtone: (Track) -> Unit,
    onEditTrack: (Track) -> Unit,
    onShareTrack: (Track) -> Unit,
    onShowDetails: (Track) -> Unit,
    onRemoveFromPlaylist: ((Track) -> Unit)? = null,
) {
    val colors = LocalRetumberoColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
                Text(subtitle, color = colors.textSecondary, fontSize = 12.sp)
            }
            if (tracks.isNotEmpty()) {
                Button(
                    onClick = onPlayAll,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tocar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(tracks, key = { it.id }) { track ->
                LibraryTrackRow(
                    track = track,
                    isActive = track.id == activeTrackId,
                    isPlaying = isPlaying,
                    isNew = track.id in newTrackIds,
                    isFavorite = track.id in favoriteIds,
                    onPlayClick = { onPlayTrack(track) },
                    onPlayNext = { onPlayNext(track) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onCropSong = { onCropSong(track) },
                    onMakeRingtone = { onMakeRingtone(track) },
                    onEditTrack = { onEditTrack(track) },
                    onShareTrack = { onShareTrack(track) },
                    onShowDetails = { onShowDetails(track) },
                    onRemoveFromPlaylist = onRemoveFromPlaylist?.let { fn -> { fn(track) } },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun PlaylistRowCard(
    name: String,
    count: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(2.dp, shape)
            .clip(shape)
            .background(ObsidianCardGradient)
            .border(1.dp, colors.border, shape)
            .retumberoInteractive(
                cornerRadius = 14.dp,
                pressedScale = 0.98f,
                onClick = onClick,
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = colors.accentBright)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            if (count > 0) {
                Text("$count canciones", color = colors.textSecondary, fontSize = 12.sp)
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, "Eliminar lista", tint = colors.textMuted)
            }
        }
    }
}
