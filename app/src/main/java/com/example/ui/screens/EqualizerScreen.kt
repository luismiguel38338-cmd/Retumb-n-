package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackUiState
import com.example.model.EQ_PRO_BAND_LABELS
import com.example.model.EqPreset
import com.example.model.EqualizerState
import com.example.ui.components.BottomNavTab
import com.example.ui.components.DspCompactMiniPlayer
import com.example.ui.components.DspRackSwitcher
import com.example.ui.components.DspRackTab
import com.example.ui.components.RetumberoBottomBar
import com.example.ui.components.VerticalEqSlider
import com.example.ui.navigation.RetumberoRoute
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Pantalla 5 (PDF pág. 7): EQ 31 BANDAS.
 * - Todas las 31 bandas ISO exactas (20 Hz – 20 kHz, +8 / 0 / -8 dB) en UNA sola rejilla
 *   con desplazamiento horizontal suave.
 * - Presets exactos: Plano, Bajo, Musicólogo, Bachata, Dembow y Personalizado.
 * - Interruptor general del EQ (apagado = sonido original sin procesamiento).
 * - Mini reproductor inferior + barra de 5 pestañas fijas.
 */
@Composable
fun EqualizerScreen(
    eqState: EqualizerState,
    playbackState: PlaybackUiState,
    isFavorite: Boolean,
    activeAutoEqReason: String?,
    onToggleEnabled: () -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onProBandChange: (Int, Float) -> Unit,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEqPerSong: () -> Unit,
    onOpenAutoGenreEq: () -> Unit,
    onOpenRtaAnalyzer: () -> Unit,
    onSelectDspRoute: (RetumberoRoute) -> Unit,
    onNavigateTab: (RetumberoRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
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
            Spacer(modifier = Modifier.height(10.dp))

            // Encabezado estilo captura: «Ecualizador 31 Bandas» + interruptor maestro + engranaje
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Ecualizador 31 Bandas",
                    color = Color.White,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (eqState.enabled) "ON" else "OFF",
                        color = if (eqState.enabled) colors.accentBright else colors.textMuted,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                    Switch(
                        checked = eqState.enabled,
                        onCheckedChange = { onToggleEnabled() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.accent,
                            uncheckedThumbColor = colors.textSecondary,
                            uncheckedTrackColor = Color(0xFF1F1F26),
                        ),
                        modifier = Modifier.testTag("eq_master_switch"),
                    )
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("eq_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Ajustes",
                            tint = colors.accentBright,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            DspRackSwitcher(
                activeTab = DspRackTab.EQ31,
                onSelectRoute = onSelectDspRoute,
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Fila de presets exactos: Plano, Bajo, Musicólogo, Bachata, Dembow, Personalizado
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(EqPreset.entries) { preset ->
                    val selected = eqState.preset == preset
                    val pillShape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(pillShape)
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(listOf(colors.accentBright, colors.accent))
                                } else {
                                    Brush.horizontalGradient(listOf(Color(0xFF121216), Color(0xFF121216)))
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) colors.accentBright else Color(0xFF282832),
                                shape = pillShape,
                            )
                            .testTag("eq_preset_${preset.name}")
                            .clickable { onSelectPreset(preset) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = preset.label,
                            color = if (selected) Color.White else colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (!activeAutoEqReason.isNullOrBlank() && eqState.enabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accent.copy(alpha = 0.14f))
                        .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.accentBright,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = activeAutoEqReason,
                        color = colors.accentBright,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Rejilla ÚNICA con desplazamiento horizontal de las 31 bandas ISO (+8 / 0 / -8 dB)
            val gridShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(gridShape)
                    .background(Color(0xFF0A0A0D))
                    .border(1.dp, Color(0xFF22222A), gridShape)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Escala fija izquierda: +8 dB · 0 dB · -8 dB
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(top = 18.dp, bottom = 22.dp, end = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = "+8 dB",
                        color = colors.accentBright,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                    )
                    Text(
                        text = "0 dB",
                        color = colors.textSecondary,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.5.sp,
                    )
                    Text(
                        text = "-8 dB",
                        color = colors.textMuted,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.5.sp,
                    )
                }

                // Rejilla continua de 31 bandas ISO (20 Hz – 20 kHz)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .drawBehind {
                            val topY = 18.dp.toPx()
                            val bottomY = size.height - 22.dp.toPx()
                            val midY = (topY + bottomY) / 2f
                            val quarterTop = (topY + midY) / 2f
                            val quarterBot = (midY + bottomY) / 2f

                            drawLine(Color(0xFF1A1A22), Offset(0f, topY), Offset(size.width, topY), 1f)
                            drawLine(Color(0xFF16161C), Offset(0f, quarterTop), Offset(size.width, quarterTop), 1f)
                            drawLine(colors.accent.copy(alpha = 0.25f), Offset(0f, midY), Offset(size.width, midY), 1.2f)
                            drawLine(Color(0xFF16161C), Offset(0f, quarterBot), Offset(size.width, quarterBot), 1f)
                            drawLine(Color(0xFF1A1A22), Offset(0f, bottomY), Offset(size.width, bottomY), 1f)
                        },
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                    ) {
                        itemsIndexed(EQ_PRO_BAND_LABELS) { idx, label ->
                            VerticalEqSlider(
                                label = label,
                                gainDb = eqState.proBandGainsDb.getOrElse(idx) { 0f },
                                enabled = eqState.enabled,
                                onGainChange = { db -> onProBandChange(idx, db) },
                                compactWidth = true,
                                modifier = Modifier
                                    .width(30.dp)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Accesos rápidos compactos a herramientas inteligentes del EQ
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EqQuickActionChip(
                    label = "EQ por canción",
                    icon = Icons.Rounded.MusicNote,
                    onClick = onOpenEqPerSong,
                    modifier = Modifier.weight(1f),
                    testTag = "eq_link_per_song",
                )
                EqQuickActionChip(
                    label = "EQ automático",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = onOpenAutoGenreEq,
                    modifier = Modifier.weight(1f),
                    testTag = "eq_link_auto_genre",
                )
                EqQuickActionChip(
                    label = "Analizador RTA",
                    icon = Icons.Rounded.GraphicEq,
                    onClick = onOpenRtaAnalyzer,
                    modifier = Modifier.weight(1f),
                    testTag = "eq_link_rta",
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        DspCompactMiniPlayer(
            playbackState = playbackState,
            isFavorite = isFavorite,
            onPlayPauseClick = onPlayPauseClick,
            onPreviousClick = onPreviousClick,
            onNextClick = onNextClick,
            onToggleFavorite = onToggleFavorite,
            onBarClick = onOpenPlayer,
            showPreviousAndLabel = true,
            modifier = Modifier.widthIn(max = 620.dp),
        )

        RetumberoBottomBar(
            currentTab = BottomNavTab.DSP,
            onTabSelected = onNavigateTab,
        )
    }
}

@Composable
private fun EqQuickActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF121216))
            .border(1.dp, Color(0xFF24242C), shape)
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accentBright,
            modifier = Modifier.size(13.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = colors.textPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
