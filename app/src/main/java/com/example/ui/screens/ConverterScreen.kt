package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.model.ConvertFormat
import com.example.model.Track
import com.example.ui.components.AlbumArtImage
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import java.util.Locale

/**
 * Screen 28 (PDF page 29): CONVERTIDOR OFFLINE DE AUDIO.
 */
@Composable
fun ConverterScreen(
    allTracks: List<Track>,
    currentTrack: Track?,
    isConverting: Boolean,
    convertStatus: String?,
    estimateSizeMb: (Track, ConvertFormat, Int) -> Float,
    onConvertTrack: (Track, ConvertFormat, Int) -> Unit,
    onClearStatus: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    var selectedTrackId by remember(currentTrack, allTracks) {
        mutableStateOf((currentTrack ?: allTracks.firstOrNull())?.id)
    }
    val selectedTrack = remember(selectedTrackId, allTracks, currentTrack) {
        allTracks.firstOrNull { it.id == selectedTrackId } ?: currentTrack ?: allTracks.firstOrNull()
    }
    var targetFormat by remember { mutableStateOf(ConvertFormat.AAC) }
    var bitrateKbps by remember { mutableIntStateOf(256) }
    var showTrackDialog by remember { mutableStateOf(false) }

    val bitrates = listOf(128, 192, 256, 320)
    val estimatedMb = selectedTrack?.let { estimateSizeMb(it, targetFormat, bitrateKbps) } ?: 0f

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF171313), colors.background, colors.background))
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("converter_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", tint = colors.textPrimary)
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        color = colors.accent,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.sp,
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, "Ajustes", tint = colors.textSecondary)
                }
            }

            Text(
                text = "Convertidor",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
            )
            Text(
                text = "Transforma canciones a otro formato directamente en el teléfono",
                color = colors.textSecondary,
                fontSize = 13.sp,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Song selector card
            val cardShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border, cardShape)
                    .clickable(enabled = allTracks.isNotEmpty() && !isConverting) { showTrackDialog = true }
                    .padding(14.dp)
                    .testTag("converter_track_selector"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectedTrack != null) {
                    AlbumArtImage(
                        artUri = selectedTrack.albumArtUri,
                        contentDescription = selectedTrack.title,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.MusicNote, null, tint = colors.accent)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedTrack?.title ?: "Sin canciones locales",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = selectedTrack?.artist ?: "Agrega canciones para convertir",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text("ELEGIR", color = colors.accentBright, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Format Flow Banner: ACTUAL >> DESTINO
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("FORMATO ACTUAL", color = colors.textSecondary, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = selectedTrack?.formatLabel ?: "AUDIO",
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                    )
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.accentBright, modifier = Modifier.size(28.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("DESTINO", color = colors.accentBright, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = targetFormat.label,
                        color = colors.accentBright,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Format Chips
            Text(
                text = "FORMATO DE SALIDA",
                color = colors.textSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ConvertFormat.entries.forEach { fmt ->
                    val chosen = targetFormat == fmt
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (chosen) colors.accent else colors.surface)
                            .border(1.dp, if (chosen) colors.accentBright else colors.border, RoundedCornerShape(12.dp))
                            .clickable(enabled = !isConverting) {
                                targetFormat = fmt
                                onClearStatus()
                            }
                            .padding(vertical = 12.dp)
                            .testTag("convert_fmt_${fmt.name}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = fmt.label,
                            color = if (chosen) Color.White else colors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Bitrate selector
            Text(
                text = "CALIDAD DE AUDIO",
                color = colors.textSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                bitrates.forEach { kbps ->
                    val chosen = bitrateKbps == kbps
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (chosen) colors.accent.copy(alpha = 0.22f) else colors.surface)
                            .border(1.dp, if (chosen) colors.accent else colors.border, RoundedCornerShape(12.dp))
                            .clickable(enabled = !isConverting) { bitrateKbps = kbps }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "$kbps",
                            color = if (chosen) colors.accentBright else colors.textPrimary,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }

            if (selectedTrack != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        "Tamaño estimado: %.1f MB (%d kbps)",
                        estimatedMb,
                        bitrateKbps,
                    ),
                    color = colors.textSecondary,
                    fontSize = 12.5.sp,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    selectedTrack?.let { onConvertTrack(it, targetFormat, bitrateKbps) }
                },
                enabled = selectedTrack != null && !isConverting,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("converter_start_button"),
            ) {
                if (isConverting) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("CONVIRTIENDO...", color = Color.White, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.Transform, null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("CONVERTIR CANCIÓN", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            convertStatus?.let { msg ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = msg,
                    color = colors.accentBright,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.OfflineBolt, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Convierte sin internet, dentro de tu teléfono",
                    color = colors.textSecondary,
                    fontSize = 12.5.sp,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showTrackDialog) {
        AlertDialog(
            onDismissRequest = { showTrackDialog = false },
            containerColor = colors.surface,
            title = { Text("Elegir canción a convertir", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(allTracks, key = { it.id }) { item ->
                        val chosen = item.id == selectedTrack?.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedTrackId = item.id
                                    onClearStatus()
                                    showTrackDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    color = if (chosen) colors.accentBright else colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${item.artist} • ${item.formatLabel}",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (chosen) {
                                Icon(Icons.Rounded.Check, null, tint = colors.accentBright)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTrackDialog = false }) {
                    Text("Cerrar", color = colors.accent)
                }
            },
        )
    }
}
