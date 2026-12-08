package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackUiState
import com.example.ui.navigation.RetumberoRoute
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoHaptics
import com.example.ui.theme.LocalRetumberoMotion
import com.example.ui.theme.ObsidianCardGradient
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt

enum class DspRackTab(val label: String, val route: RetumberoRoute, val testTag: String) {
    MOTOR("MOTOR", RetumberoRoute.BassEngine, "dsp_rack_tab_motor"),
    EQ31("EQ 31", RetumberoRoute.Equalizer, "dsp_rack_tab_eq31"),
    ESPACIAL("ESPACIAL", RetumberoRoute.Effects, "dsp_rack_tab_espacial"),
}

/**
 * Selector superior del Rack DSP (MOTOR · EQ 31 · ESPACIAL) con píldora
 * indicadora deslizante y respuesta táctil dinámica.
 */
@Composable
fun DspRackSwitcher(
    activeTab: DspRackTab,
    onSelectRoute: (RetumberoRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val motion = LocalRetumberoMotion.current
    val haptics = LocalRetumberoHaptics.current
    val containerShape = RoundedCornerShape(14.dp)
    val pillShape = RoundedCornerShape(11.dp)

    val slideIndex by animateFloatAsState(
        targetValue = activeTab.ordinal.toFloat(),
        animationSpec = if (motion.durationScale == 0f) {
            tween(0)
        } else {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "dsp_rack_slide",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(Color(0xFF0E0E12))
            .border(1.dp, Color(0xFF24242E), containerShape)
            .padding(3.dp),
    ) {
        val gapPx = with(LocalDensity.current) { 4.dp.toPx() }
        val totalW = constraints.maxWidth.toFloat()
        val tabW = ((totalW - gapPx * 2f) / DspRackTab.entries.size).coerceAtLeast(1f)
        val indicatorOffsetX = (slideIndex * (tabW + gapPx)).roundToInt()

        // Píldora indicadora roja deslizante detrás del texto
        Box(
            modifier = Modifier
                .offset { IntOffset(indicatorOffsetX, 0) }
                .width(with(LocalDensity.current) { tabW.toDp() })
                .height(38.dp)
                .clip(pillShape)
                .background(Brush.horizontalGradient(listOf(colors.accentBright, colors.accentDeep)))
                .border(0.8.dp, colors.accentBright.copy(alpha = 0.6f), pillShape),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DspRackTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val textColor by animateColorAsState(
                    targetValue = if (selected) Color.White else colors.textSecondary,
                    animationSpec = tween(durationMillis = motion.duration(160)),
                    label = "dsp_tab_color_${tab.name}",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(pillShape)
                        .retumberoInteractive(
                            cornerRadius = 11.dp,
                            pressedScale = 0.96f,
                            enableGlowOnHold = !selected,
                            hapticOnClick = false,
                            onClick = {
                                if (!selected) {
                                    haptics.tap()
                                    onSelectRoute(tab.route)
                                }
                            },
                        )
                        .testTag(tab.testTag),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.label,
                        color = textColor,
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
}

/**
 * Mini reproductor inferior oscuro para controlar la canción en curso desde
 * el rack DSP o Búsqueda, con botón Play/Pausa transformable y portada compartida.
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
    artModifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val haptics = LocalRetumberoHaptics.current
    val track = playbackState.currentTrack
    val cardShape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .shadow(
                elevation = 8.dp,
                shape = cardShape,
                ambientColor = if (playbackState.isPlaying) colors.accent.copy(alpha = 0.25f) else Color.Black,
                spotColor = if (playbackState.isPlaying) colors.accent.copy(alpha = 0.25f) else Color.Black,
            )
            .clip(cardShape)
            .background(ObsidianCardGradient)
            .border(
                width = 1.dp,
                color = if (playbackState.isPlaying) colors.crimsonBorder else colors.border,
                shape = cardShape,
            )
            .retumberoInteractive(
                cornerRadius = 16.dp,
                pressedScale = 0.98f,
                onClick = onBarClick,
            )
            .testTag("dsp_mini_player")
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArtImage(
            artUri = track?.albumArtUri,
            contentDescription = track?.let { "Portada de ${it.title}" } ?: "Sin canción",
            fallbackTitle = track?.title,
            cornerRadius = 10.dp,
            iconSize = 18.dp,
            modifier = artModifier.size(44.dp),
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
            AnimatedPlayPauseMorphButton(
                isPlaying = playbackState.isPlaying,
                onClick = onPlayPauseClick,
                size = 38.dp,
                iconSize = 20.dp,
                filledCircle = true,
                iconTint = Color.White,
                modifier = Modifier.testTag("dsp_mini_play_pause"),
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .retumberoInteractive(cornerRadius = 10.dp, onClick = onPreviousClick)
                    .testTag("dsp_mini_prev"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Anterior",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .retumberoInteractive(cornerRadius = 10.dp, onClick = onNextClick)
                    .testTag("dsp_mini_next"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Siguiente",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            AnimatedPlayPauseMorphButton(
                isPlaying = playbackState.isPlaying,
                onClick = onPlayPauseClick,
                size = 40.dp,
                iconSize = 22.dp,
                filledCircle = false,
                iconTint = colors.accentBright,
                modifier = Modifier.testTag("dsp_mini_play_pause"),
            )
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .retumberoInteractive(cornerRadius = 10.dp, onClick = onNextClick)
                    .testTag("dsp_mini_next"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Siguiente",
                    tint = colors.accentBright,
                    modifier = Modifier.size(22.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .retumberoInteractive(
                        cornerRadius = 10.dp,
                        hapticOnClick = false,
                        onClick = {
                            haptics.toggle()
                            onToggleFavorite()
                        },
                    )
                    .testTag("dsp_mini_favorite"),
                contentAlignment = Alignment.Center,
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
