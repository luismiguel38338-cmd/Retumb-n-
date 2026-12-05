package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.EqPreset
import com.example.model.GenreSummary
import com.example.model.Track
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Pantalla 44 (PDF p.46): EQ AUTOMÁTICO POR GÉNERO.
 */
@Composable
fun AutoGenreEqScreen(
    autoGenreEqEnabled: Boolean,
    currentTrack: Track?,
    detectedGenreForCurrent: String,
    genres: List<GenreSummary>,
    genrePresetMap: Map<String, String?>,
    onToggleAutoGenreEq: (Boolean) -> Unit,
    onSetGenrePreset: (String, String?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val cardShape = RoundedCornerShape(16.dp)
    var editingGenre by remember { mutableStateOf<String?>(null) }

    val baseGenres = listOf(
        "Bachata", "Merengue", "Dembow", "Reggaetón", "Urbano",
        "Salsa", "Balada", "Pop", "Rock", "Electrónica", "Otros",
    )
    val allGenres = (baseGenres + genres.map { it.name })
        .distinctBy { it.lowercase() }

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
                    modifier = Modifier.testTag("auto_genre_eq_back_button"),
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
                        text = "EQ automático por género",
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .clickable { onToggleAutoGenreEq(!autoGenreEqEnabled) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Activar EQ automático",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                    )
                    Text(
                        text = "Cambia el preset automáticamente según el género de cada canción",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                    )
                }
                Switch(
                    checked = autoGenreEqEnabled,
                    onCheckedChange = onToggleAutoGenreEq,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.textSecondary,
                        uncheckedTrackColor = colors.surfaceElevated,
                    ),
                    modifier = Modifier.testTag("auto_genre_eq_switch"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Género detectado ahora
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.accent.copy(alpha = 0.5f), cardShape)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accentBright)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GÉNERO DETECTADO AHORA",
                        color = colors.accentBright,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                    )
                    Text(
                        text = currentTrack?.let { "${it.title} → $detectedGenreForCurrent" }
                            ?: "Sin reproducción activa",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "PRESETS POR GÉNERO (Toca para editar)",
                color = colors.textSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(allGenres, key = { it.lowercase() }) { genreName ->
                    val presetName = genrePresetMap.entries
                        .firstOrNull { it.key.equals(genreName, ignoreCase = true) }
                        ?.value
                    val presetObj = presetName?.let { runCatching { EqPreset.valueOf(it) }.getOrNull() }
                    val displayLabel = presetObj?.label ?: "Sin cambio"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .testTag("auto_genre_row_${genreName.lowercase()}")
                            .clickable { editingGenre = genreName }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = genreName,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                        )
                        Text(
                            text = displayLabel,
                            color = if (presetObj != null) colors.accentBright else colors.textSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                        )
                    }
                }
            }
        }
    }

    editingGenre?.let { genreName ->
        val currentVal = genrePresetMap.entries
            .firstOrNull { it.key.equals(genreName, ignoreCase = true) }
            ?.value

        AlertDialog(
            onDismissRequest = { editingGenre = null },
            containerColor = colors.surfaceElevated,
            title = {
                Text("Preset para $genreName", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSetGenrePreset(genreName, null)
                                editingGenre = null
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = currentVal == null,
                            onClick = {
                                onSetGenrePreset(genreName, null)
                                editingGenre = null
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = colors.accent),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sin cambio", color = colors.textPrimary, fontSize = 15.sp)
                    }
                    EqPreset.entries.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetGenrePreset(genreName, preset.name)
                                    editingGenre = null
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = currentVal == preset.name,
                                onClick = {
                                    onSetGenrePreset(genreName, preset.name)
                                    editingGenre = null
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.accent),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(preset.label, color = colors.textPrimary, fontSize = 15.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingGenre = null }) {
                    Text("Cerrar", color = colors.accent)
                }
            },
        )
    }
}
