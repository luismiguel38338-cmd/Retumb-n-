package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackUiState
import com.example.ui.navigation.RetumberoRoute
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

enum class DspRackTab(val label: String, val route: RetumberoRoute, val testTag: String) {
    MOTOR("MOTOR", RetumberoRoute.BassEngine, "dsp_rack_tab_motor"),
    EQ31("EQ 31", RetumberoRoute.Equalizer, "dsp_rack_tab_eq31"),
    ESPACIAL("ESPACIAL", RetumberoRoute.Effects, "dsp_rack_tab_espacial"),
}

/**
 * Selector superior del Rack DSP (MOTOR · EQ 31 · ESPACIAL) para alternar
 * rápidamente entre las pantallas 4, 5 y 6 dentro de la pestaña DSP.
 */
@Composable
fun DspRackSwitcher(
    activeTab: DspRackTab,
    onSelectRoute: (RetumberoRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val containerShape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(Color(0xFF0E0E12))
            .border(1.dp, Color(0xFF22222A), containerShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DspRackTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val pillShape = RoundedCornerShape(11.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
                    .clip(pillShape)
                    .background(
                        if (selected) {
                            Brush.horizontalGradient(listOf(colors.accent, colors.accentDeep))
                        } else {
                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .testTag(tab.testTag)
                    .clickable { if (!selected) onSelectRoute(tab.route) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tab.label,
                    color = if (selected) Color.White else colors.textSecondary,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Mini reproductor inferior oscuro estilo PDF págs. 6–8 para controlar la canción
 * en curso sin salir del rack DSP o de Búsqueda.
 */
@Composable
fun DspCompactMiniPlayer(
    playbackState: PlaybackUiState,
    isFavorite: Boolean,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onBarClick: () -> Unit,
    modifier: Modifier = Modifier,
    showPreviousAndLabel: Boolean = false,
) {
    val colors = LocalRetumberoColors.current
    val track = playbackState.currentTrack
    val cardShape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(cardShape)
            .background(Color(0xFF121216))
            .border(1.dp, Color(0xFF26262E), cardShape)
            .testTag("dsp_mini_player")
            .clickable(onClick = onBarClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArtImage(
            artUri = track?.albumArtUri,
            contentDescription = track?.let { "Portada de ${it.title}" } ?: "Sin canción",
            cornerRadius = 8.dp,
            iconSize = 18.dp,
            modifier = Modifier.size(42.dp),
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            if (showPreviousAndLabel) {
                Text(
                    text = "REPRODUCIENDO AHORA",
                    color = colors.accentBright,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.7.sp,
                )
            }
            Text(
                text = track?.title ?: "Sin canción seleccionada",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val artistAndTime = if (track != null) {
                "${track.artist} · ${formatDurationMs(playbackState.positionMs)} / ${formatDurationMs(playbackState.durationMs)}"
            } else {
                "Elige una canción en Mi Música"
            }
            Text(
                text = artistAndTime,
                color = colors.textSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        if (showPreviousAndLabel) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(colors.accentBright, colors.accent))
                    )
                    .testTag("dsp_mini_play_pause")
                    .clickable(onClick = onPlayPauseClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playbackState.isPlaying) "Pausar" else "Reproducir",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onPreviousClick,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("dsp_mini_prev"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Anterior",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onNextClick,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("dsp_mini_next"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Siguiente",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            IconButton(
                onClick = onPlayPauseClick,
                modifier = Modifier
                    .size(38.dp)
                    .testTag("dsp_mini_play_pause"),
            ) {
                Icon(
                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playbackState.isPlaying) "Pausar" else "Reproducir",
                    tint = colors.accentBright,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(
                onClick = onNextClick,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("dsp_mini_next"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Siguiente",
                    tint = colors.accentBright,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("dsp_mini_favorite"),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorita",
                    tint = if (isFavorite) colors.accentBright else colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
