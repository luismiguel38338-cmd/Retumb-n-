package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackUiState
import com.example.model.Track
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.DspCompactMiniPlayer
import com.example.ui.components.MiniEqualizerBars
import com.example.ui.components.formatDurationMs
import com.example.ui.components.retumberoInteractive
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoHaptics
import com.example.ui.theme.ObsidianCardGradient
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.retumberoScreenBackgroundBrush

private enum class SearchFilterChip(val label: String) {
    ALL("Todas"),
    FAVORITES("Favoritas"),
    HIGH_RES("Alta Resolución"),
}

/**
 * Pestaña fija 3: BUSCAR dentro de la música guardada en el teléfono.
 */
@Composable
fun SearchScreen(
    searchQuery: String,
    allTracks: List<Track>,
    filteredTracks: List<Track>,
    favoriteIds: Set<Long>,
    playbackState: PlaybackUiState,
    onSearchQueryChange: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNextInQueue: (Track) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenVoiceSearch: () -> Unit,
    onOpenSongCutter: (Long?) -> Unit,
    onOpenRingtoneMaker: (Long?) -> Unit,
    onEditTrack: (Long) -> Unit,
    artModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val haptics = LocalRetumberoHaptics.current
    var selectedChipName by rememberSaveable { mutableStateOf(SearchFilterChip.ALL.name) }
    val selectedChip = remember(selectedChipName) {
        SearchFilterChip.entries.firstOrNull { it.name == selectedChipName } ?: SearchFilterChip.ALL
    }
    val listState = rememberLazyListState()

    val displayedTracks = remember(searchQuery, filteredTracks, allTracks, favoriteIds, selectedChip) {
        val base = if (searchQuery.isBlank()) allTracks else filteredTracks
        when (selectedChip) {
            SearchFilterChip.ALL -> base
            SearchFilterChip.FAVORITES -> base.filter { it.id in favoriteIds }
            SearchFilterChip.HIGH_RES -> base.filter { it.isHighResolution }
        }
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
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Buscar",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                placeholder = {
                    Text(
                        "Canción, artista, álbum o carpeta…",
                        color = colors.textMuted,
                        fontSize = 14.sp,
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.accentBright)
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onSearchQueryChange("")
                                },
                                modifier = Modifier.testTag("search_clear_button"),
                            ) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Limpiar búsqueda", tint = colors.textSecondary)
                            }
                        }
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onOpenVoiceSearch()
                            },
                            modifier = Modifier.testTag("search_voice_button"),
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Buscar por voz", tint = colors.accentBright)
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentBright,
                    unfocusedBorderColor = Color(0xFF282830),
                    focusedContainerColor = Color(0xFF121216),
                    unfocusedContainerColor = Color(0xFF121216),
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.accentBright,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input_field"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(SearchFilterChip.entries) { chip ->
                    val selected = chip == selectedChip
                    val chipShape = RoundedCornerShape(50)
                    Box(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(chipShape)
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(listOf(colors.accentBright, colors.accent))
                                } else {
                                    ObsidianCardGradient
                                }
                            )
                            .border(
                                1.dp,
                                if (selected) colors.accentBright else colors.border,
                                chipShape,
                            )
                            .retumberoInteractive(
                                cornerRadius = 24.dp,
                                pressedScale = 0.96f,
                                onClick = { selectedChipName = chip.name },
                            )
                            .testTag("search_chip_${chip.name}")
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = chip.label,
                            color = if (selected) Color.White else colors.textSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "${displayedTracks.size} resultados en tu teléfono",
                color = colors.textMuted,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (displayedTracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (allTracks.isEmpty()) {
                            "Aún no hay música cargada en el teléfono."
                        } else {
                            "No encontramos canciones que coincidan con tu búsqueda."
                        },
                        color = colors.textSecondary,
                        fontSize = 14.sp,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    items(displayedTracks, key = { it.id }) { track ->
                        val isCurrent = playbackState.currentTrack?.id == track.id
                        var menuOpen by remember { mutableStateOf(false) }

                        Row(
                            modifier = Modifier
                                .animateItem()
                                .fillMaxWidth()
                                .shadow(if (isCurrent) 6.dp else 2.dp, RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isCurrent) {
                                        Brush.horizontalGradient(listOf(Color(0xFF211013), Color(0xFF141115)))
                                    } else {
                                        ObsidianCardGradient
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (isCurrent) colors.crimsonBorder else colors.border,
                                    RoundedCornerShape(14.dp),
                                )
                                .retumberoInteractive(
                                    cornerRadius = 14.dp,
                                    pressedScale = 0.98f,
                                    onClick = { onPlayTrack(track, displayedTracks) },
                                )
                                .testTag("search_track_${track.id}")
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtImage(
                                artUri = track.albumArtUri,
                                contentDescription = "Portada de ${track.title}",
                                fallbackTitle = track.title,
                                cornerRadius = 8.dp,
                                iconSize = 18.dp,
                                modifier = Modifier.size(44.dp),
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    color = if (isCurrent) colors.accentBright else colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${track.artist} · ${formatDurationMs(track.durationMs)}",
                                        color = colors.textSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (track.isHighResolution) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = track.formatLabel,
                                            color = colors.accentBright,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp,
                                        )
                                    }
                                }
                            }

                            if (isCurrent) {
                                MiniEqualizerBars(isPlaying = playbackState.isPlaying)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Reproducir",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Más opciones", tint = colors.textSecondary)
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false },
                                    containerColor = colors.surfaceElevated,
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Reproducir siguiente", color = colors.textPrimary) },
                                        onClick = {
                                            menuOpen = false
                                            onPlayNextInQueue(track)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            val fav = track.id in favoriteIds
                                            Text(if (fav) "Quitar de favoritas" else "Marcar favorita", color = colors.textPrimary)
                                        },
                                        onClick = {
                                            menuOpen = false
                                            onToggleFavorite(track.id)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Cortar pedazo / Crear tono", color = colors.textPrimary) },
                                        onClick = {
                                            menuOpen = false
                                            onOpenRingtoneMaker(track.id)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Cortador de canciones", color = colors.textPrimary) },
                                        onClick = {
                                            menuOpen = false
                                            onOpenSongCutter(track.id)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Editar información", color = colors.textPrimary) },
                                        onClick = {
                                            menuOpen = false
                                            onEditTrack(track.id)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (playbackState.currentTrack != null) {
            DspCompactMiniPlayer(
                playbackState = playbackState,
                isFavorite = playbackState.currentTrack.id in favoriteIds,
                onPlayPauseClick = onPlayPauseClick,
                onPreviousClick = onPreviousClick,
                onNextClick = onNextClick,
                onToggleFavorite = { onToggleFavorite(playbackState.currentTrack.id) },
                onBarClick = onOpenPlayer,
                showPreviousAndLabel = false,
                artModifier = artModifier,
                modifier = Modifier.widthIn(max = 620.dp),
            )
        }
    }
}
