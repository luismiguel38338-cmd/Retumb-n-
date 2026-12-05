package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.ToneSaveAction
import com.example.model.Track
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun RingtoneMakerScreen(
    allTracks: List<Track>,
    initialTrack: Track?,
    isPreviewPlaying: Boolean,
    onExtractWaveform: suspend (Track) -> List<Float>,
    onTogglePreview: (Track, Long, Long) -> Unit,
    onStopPreview: () -> Unit,
    onSaveTone: suspend (Track, Long, Long, ToneSaveAction) -> com.example.audio.ToneSaveResult,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTrack by remember(initialTrack, allTracks) {
        mutableStateOf(initialTrack ?: allTracks.firstOrNull())
    }
    var waveformBars by remember { mutableStateOf(List(64) { 0.4f }) }
    var isLoadingWave by remember { mutableStateOf(false) }

    var startFraction by remember { mutableFloatStateOf(0.20f) }
    var endFraction by remember { mutableFloatStateOf(0.42f) }
    var activeHandle by remember { mutableStateOf<Int?>(null) } // 0 = start, 1 = end

    var showSongPicker by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showWriteSettingsDialog by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { onStopPreview() }
    }

    LaunchedEffect(selectedTrack?.id) {
        val tr = selectedTrack ?: return@LaunchedEffect
        onStopPreview()
        isLoadingWave = true
        waveformBars = onExtractWaveform(tr)
        isLoadingWave = false
        val dur = tr.durationMs.coerceAtLeast(10_000L)
        val defaultClip = minOf(30_000L, (dur * 0.4f).toLong().coerceAtLeast(5_000L))
        startFraction = 0.2f.coerceAtMost(1f - defaultClip.toFloat() / dur)
        endFraction = (startFraction + defaultClip.toFloat() / dur).coerceIn(startFraction + 0.05f, 1f)
    }

    val trackDurationMs = selectedTrack?.durationMs?.coerceAtLeast(3000L) ?: 180_000L
    val startMs = (startFraction * trackDurationMs).toLong()
    val endMs = (endFraction * trackDurationMs).toLong().coerceAtLeast(startMs + 2000L)
    val clipSeconds = ((endMs - startMs) / 1000L).coerceAtLeast(1L)

    fun triggerSave(action: ToneSaveAction) {
        val tr = selectedTrack ?: return
        if (isSaving) return
        scope.launch {
            isSaving = true
            val res = onSaveTone(tr, startMs, endMs, action)
            isSaving = false
            if (res.needsWriteSettingsPermission) {
                showWriteSettingsDialog = true
            } else {
                statusMessage = res.message
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF21110D),
                        colors.background,
                        colors.background,
                    )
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ringtone_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = colors.textPrimary,
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = 1.sp,
                    )
                }

                Row {
                    IconButton(
                        onClick = { showSongPicker = true },
                        modifier = Modifier.testTag("ringtone_search_song_button"),
                    ) {
                        Icon(Icons.Rounded.Search, "Elegir canción", tint = colors.textPrimary)
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, "Opciones", tint = colors.textPrimary)
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = colors.surfaceElevated,
                        ) {
                            DropdownMenuItem(
                                text = { Text("Elegir canción del teléfono", color = colors.textPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    showSongPicker = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Ajustes", color = colors.textPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenSettings()
                                },
                            )
                        }
                    }
                }
            }

            Text(
                text = "Crear tono",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Selected Song Card
            val cardShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .clickable { showSongPicker = true }
                    .testTag("ringtone_song_selector")
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedTrack?.let { "${it.title} — ${it.artist}" }
                            ?: "Selecciona una canción del teléfono",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = selectedTrack?.let {
                            "${it.formatLabel} • ${formatDurationMs(it.durationMs)}"
                        } ?: "Sin pistas locales",
                        color = colors.textSecondary,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.5.sp,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Cambiar canción",
                    tint = colors.textSecondary,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "RECORTE",
                color = colors.textSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.5.sp,
                letterSpacing = 1.2.sp,
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Interactive Waveform with 2 Draggable Markers (Inicio / Fin)
            val currentStart by rememberUpdatedState(startFraction)
            val currentEnd by rememberUpdatedState(endFraction)
            val minSpanFraction = (2000f / trackDurationMs.toFloat()).coerceIn(0.03f, 0.35f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0E0D10))
                    .border(1.dp, colors.border.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoadingWave) {
                    CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(28.dp))
                } else {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("ringtone_waveform_canvas")
                            .pointerInput(selectedTrack?.id, trackDurationMs) {
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        val touchFrac = (offset.x / size.width).coerceIn(0f, 1f)
                                        val distStart = abs(touchFrac - currentStart)
                                        val distEnd = abs(touchFrac - currentEnd)
                                        activeHandle = if (distStart <= distEnd) 0 else 1
                                    },
                                    onDragEnd = { activeHandle = null },
                                    onDragCancel = { activeHandle = null },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                                        if (activeHandle == 0) {
                                            startFraction = frac.coerceAtMost(currentEnd - minSpanFraction)
                                        } else if (activeHandle == 1) {
                                            endFraction = frac.coerceAtLeast(currentStart + minSpanFraction)
                                        }
                                    },
                                )
                            },
                    ) {
                        val w = size.width
                        val h = size.height
                        val centerY = h / 2f
                        val count = waveformBars.size.coerceAtLeast(1)
                        val slotW = w / count
                        val barW = (slotW * 0.55f).coerceAtLeast(2.dp.toPx())
                        val startX = currentStart * w
                        val endX = currentEnd * w

                        // Highlight selected range glow
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    colors.accent.copy(alpha = 0.08f),
                                    colors.accent.copy(alpha = 0.24f),
                                    colors.accent.copy(alpha = 0.08f),
                                ),
                                startX = startX,
                                endX = endX,
                            ),
                            topLeft = Offset(startX, 14.dp.toPx()),
                            size = Size((endX - startX).coerceAtLeast(1f), h - 28.dp.toPx()),
                        )

                        // Waveform symmetric bars
                        for (i in 0 until count) {
                            val barX = i * slotW + (slotW - barW) / 2f
                            val barCenterFrac = (barX + barW / 2f) / w
                            val inside = barCenterFrac in currentStart..currentEnd
                            val amp = waveformBars[i].coerceIn(0.1f, 1f)
                            val barH = (h * 0.70f) * amp
                            drawRoundRect(
                                color = if (inside) colors.accentBright else Color(0xFF45302B),
                                topLeft = Offset(barX, centerY - barH / 2f),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            )
                        }

                        // Start Marker Line + Handle Dot
                        drawLine(
                            color = colors.accentBright,
                            start = Offset(startX, 10.dp.toPx()),
                            end = Offset(startX, h - 10.dp.toPx()),
                            strokeWidth = 2.5.dp.toPx(),
                        )
                        drawCircle(
                            color = colors.accentBright,
                            radius = 6.dp.toPx(),
                            center = Offset(startX, 10.dp.toPx()),
                        )
                        drawCircle(
                            color = colors.accentBright,
                            radius = 6.dp.toPx(),
                            center = Offset(startX, h - 10.dp.toPx()),
                        )

                        // End Marker Line + Handle Dot
                        drawLine(
                            color = colors.accentBright,
                            start = Offset(endX, 10.dp.toPx()),
                            end = Offset(endX, h - 10.dp.toPx()),
                            strokeWidth = 2.5.dp.toPx(),
                        )
                        drawCircle(
                            color = colors.accentBright,
                            radius = 6.dp.toPx(),
                            center = Offset(endX, 10.dp.toPx()),
                        )
                        drawCircle(
                            color = colors.accentBright,
                            radius = 6.dp.toPx(),
                            center = Offset(endX, h - 10.dp.toPx()),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Start & End timestamps + Duration Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDurationMs(startMs),
                    color = colors.accentBright,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = colors.accentBright,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$clipSeconds segundos",
                        color = colors.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = formatDurationMs(endMs),
                    color = colors.accentBright,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Big Orange Preview Button ("Escuchar el pedazo")
            Button(
                onClick = {
                    selectedTrack?.let { onTogglePreview(it, startMs, endMs) }
                },
                enabled = selectedTrack != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("ringtone_preview_button"),
            ) {
                Icon(
                    imageVector = if (isPreviewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isPreviewPlaying) "Detener muestra" else "Escuchar el pedazo",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action 1: Poner como tono de llamada
            ToneActionRow(
                icon = Icons.Rounded.Call,
                label = "Poner como tono de llamada",
                highlighted = true,
                enabled = selectedTrack != null && !isSaving,
                onClick = { triggerSave(ToneSaveAction.SET_RINGTONE) },
                testTag = "ringtone_set_call_button",
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Action 2: Tono de notificación
            ToneActionRow(
                icon = Icons.Rounded.Notifications,
                label = "Tono de notificación",
                highlighted = false,
                enabled = selectedTrack != null && !isSaving,
                onClick = { triggerSave(ToneSaveAction.SET_NOTIFICATION) },
                testTag = "ringtone_set_notif_button",
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Action 3: Guardar tono
            ToneActionRow(
                icon = Icons.Rounded.Download,
                label = if (isSaving) "Guardando tono…" else "Guardar tono",
                highlighted = false,
                enabled = selectedTrack != null && !isSaving,
                onClick = { triggerSave(ToneSaveAction.SAVE_ONLY) },
                testTag = "ringtone_save_only_button",
            )

            if (!statusMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = statusMessage!!,
                    color = colors.accentBright,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accent.copy(alpha = 0.14f))
                        .padding(10.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "El tono se guardará en /Ringtones/RETUMBERO/",
                color = colors.textMuted,
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
            )
        }
    }

    // Song Picker Dialog
    if (showSongPicker) {
        AlertDialog(
            onDismissRequest = { showSongPicker = false },
            containerColor = colors.surfaceElevated,
            title = {
                Text("Elegir canción", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    items(allTracks, key = { it.id }) { tr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedTrack = tr
                                    showSongPicker = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.MusicNote, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr.title, color = colors.textPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(tr.artist, color = colors.textSecondary, fontSize = 12.sp, maxLines = 1)
                            }
                            Text(formatDurationMs(tr.durationMs), color = colors.textMuted, fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSongPicker = false }) {
                    Text("Cerrar", color = colors.accent)
                }
            },
        )
    }

    // WRITE_SETTINGS Permission Dialog
    if (showWriteSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showWriteSettingsDialog = false },
            containerColor = colors.surfaceElevated,
            title = {
                Text("Permiso de ajustes del sistema", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Para establecer el recorte como tono de llamada o notificación del teléfono, activa «Permitir modificar ajustes del sistema» para Retumbero RD.",
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWriteSettingsDialog = false
                        val intent = Intent(
                            Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            Uri.parse("package:${context.packageName}"),
                        )
                        context.startActivity(intent)
                    },
                ) {
                    Text("Ir a Ajustes", color = colors.accentBright, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWriteSettingsDialog = false }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun ToneActionRow(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(shape)
            .background(colors.surface)
            .border(
                width = 1.dp,
                color = if (highlighted) colors.accent else colors.border,
                shape = shape,
            )
            .testTag(testTag)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) colors.accentBright else colors.textSecondary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = colors.textPrimary,
            fontWeight = FontWeight.Medium,
            fontSize = 14.5.sp,
        )
    }
}
