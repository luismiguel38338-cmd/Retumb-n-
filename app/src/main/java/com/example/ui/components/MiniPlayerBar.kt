package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.model.Track
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors

/**
 * Mini reproductor fijo inferior en Mi Música que expande al Reproductor
 * completo con transición fluida de carátula.
 */
@Composable
fun MiniPlayerBar(
    track: Track,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onPlayPauseClick: () -> Unit,
    onBarClick: () -> Unit,
    modifier: Modifier = Modifier,
    artModifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = colors.accent.copy(alpha = 0.25f),
                spotColor = colors.accent.copy(alpha = 0.25f),
            )
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        colors.surfaceElevated,
                        colors.surface,
                    ),
                ),
            )
            .border(1.dp, colors.crimsonBorder, shape)
            .retumberoInteractive(
                cornerRadius = 18.dp,
                pressedScale = 0.98f,
                onClick = onBarClick,
            )
            .testTag("mini_player_bar")
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArtImage(
            artUri = track.albumArtUri,
            contentDescription = "Portada de ${track.title}",
            fallbackTitle = track.title,
            cornerRadius = 10.dp,
            iconSize = 20.dp,
            modifier = artModifier.size(46.dp),
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${track.title} • ${track.artist}",
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Reproduciendo ahora • ${formatDurationMs(positionMs)} / ${formatDurationMs(durationMs)}",
                color = colors.textSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        AnimatedPlayPauseMorphButton(
            isPlaying = isPlaying,
            onClick = onPlayPauseClick,
            size = 44.dp,
            iconSize = 22.dp,
            filledCircle = true,
            iconTint = Color.White,
            modifier = Modifier.testTag("mini_player_play_pause"),
        )
    }
}
