package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.SongCutterResult
import com.example.model.Track
import com.example.ui.components.PrimaryActionGlowButton
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Pantalla 49 (PDF p.51): RECORTAR CANCIÓN (guardar recorte como archivo M4A nuevo en Music/RETUMBERO).
 */
@Composable
fun SongCutterScreen(
    allTracks: List<Track>,
    initialTrackId: Long?,
    currentTrack: Track?,
    isPreviewPlaying: Boolean,
    onExtractWaveform: suspend (Track) -> List<Float>,
    onTogglePreview: (Track, Long, Long) -> Unit,
    onStopPreview: () -> Unit,
    onSaveTrimmed: suspend (Track, Long, Long) -> SongCutterResult,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val scope = rememberCoroutineScope()

    var selectedTrack by remember(initialTrackId, currentTrack?.id, allTracks) {
        mutableStateOf(
            allTracks.firstOrNull { it.id == initialTrackId }
                ?: currentTrack
                ?: allTracks.firstOrNull()
        )
    }
    var trackMenuOpen by remember { mutableStateOf(false) }
    var bars by remember { mutableStateOf(List(64) { 0.35f }) }
    var startFrac by remember { mutableFloatStateOf(0.15f) }
    var endFrac by remember { mutableFloatStateOf(0.75f) }
    var isSaving by remember { mutableStateOf(false) }
    var statusResult by remember { mutableStateOf<SongCutterResult?>(null) }

    DisposableEffect(Unit) {
        onDispose { onStopPreview() }
    }

    LaunchedEffect(selectedTrack?.id) {
        selectedTrack?.let { tr ->
            bars = onExtractWaveform(tr)
            startFrac = 0.1f
            endFrac = 0.7f
            statusResult = null
        }
    }

    val durMs = (selectedTrack?.durationMs ?: 60_000L).coerceAtLeast(5_000L)
    val startMs = (startFrac * durMs).toLong().coerceIn(0L, durMs - 2000L)
    val endMs = (endFrac * durMs).toLong().coerceIn(startMs + 2000L, durMs)
    val clipDurationMs = (endMs - startMs).coerceAtLeast(1000L)

    val cardShape = RoundedCornerShape(16.dp)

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
                .verticalScroll(rememberScrollState())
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
                    modifier = Modifier.testTag("song_cutter_back_button"),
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
                        text = "Recortar canción",
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                    )
                }
            }

            // Selector de canción
            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, cardShape)
                        .clickable(enabled = allTracks.isNotEmpty()) { trackMenuOpen = true }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CANCIÓN SELECCIONADA",
                            color = colors.accentBright,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = selectedTrack?.title ?: "Sin canciones disponibles",
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(Icons.Rounded.ExpandMore, null, tint = colors.textSecondary)
                }

                DropdownMenu(
                    expanded = trackMenuOpen,
                    onDismissRequest = { trackMenuOpen = false },
                    containerColor = colors.surfaceElevated,
                ) {
                    allTracks.take(40).forEach { track ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${track.title} · ${track.artist}",
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            onClick = {
                                trackMenuOpen = false
                                onStopPreview()
                                selectedTrack = track
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Onda de 64 barras con bloque naranja sólido y manijas arrastrables
            var draggingStart by remember { mutableStateOf(true) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(166.dp)
                    .clip(cardShape)
                    .background(Color(0xFF0B0B0E))
                    .border(1.dp, colors.accent.copy(alpha = 0.45f), cardShape)
                    .padding(12.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(selectedTrack?.id) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    val touchFrac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    draggingStart = abs(touchFrac - startFrac) <= abs(touchFrac - endFrac)
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    val delta = dragAmount / size.width.toFloat().coerceAtLeast(1f)
                                    val minGap = (2000f / durMs.toFloat()).coerceIn(0.03f, 0.25f)
                                    if (draggingStart) {
                                        startFrac = (startFrac + delta).coerceIn(0f, (endFrac - minGap).coerceAtLeast(0f))
                                    } else {
                                        endFrac = (endFrac + delta).coerceIn((startFrac + minGap).coerceAtMost(1f), 1f)
                                    }
                                },
                            )
                        },
                ) {
                    val w = size.width
                    val h = size.height
                    val leftX = w * startFrac
                    val rightX = w * endFrac

                    drawRect(
                        color = colors.accent.copy(alpha = 0.24f),
                        topLeft = Offset(leftX, 0f),
                        size = Size((rightX - leftX).coerceAtLeast(2f), h),
                    )

                    val count = bars.size.coerceAtLeast(1)
                    val slotW = w / count
                    val barW = (slotW * 0.62f).coerceAtLeast(2f)
                    bars.forEachIndexed { idx, amp ->
                        val frac = idx.toFloat() / count
                        val inside = frac in startFrac..endFrac
                        val bh = (h * 0.82f * amp.coerceIn(0.08f, 1f))
                        drawRoundRect(
                            color = if (inside) colors.accentBright else Color(0xFF33333D),
                            topLeft = Offset(idx * slotW + (slotW - barW) / 2f, (h - bh) / 2f),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(3f, 3f),
                        )
                    }

                    // Manijas sólidas naranja
                    drawLine(colors.accentBright, Offset(leftX, 0f), Offset(leftX, h), strokeWidth = 5f)
                    drawCircle(colors.accentBright, radius = 9.dp.toPx(), center = Offset(leftX, 14.dp.toPx()))
                    drawLine(colors.accentBright, Offset(rightX, 0f), Offset(rightX, h), strokeWidth = 5f)
                    drawCircle(colors.accentBright, radius = 9.dp.toPx(), center = Offset(rightX, h - 14.dp.toPx()))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Inicio: ${formatDurationMs(startMs)}", color = colors.textPrimary, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp)
                Text(
                    text = "Duración del corte: ${formatDurationMs(clipDurationMs)}",
                    color = colors.accentBright,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
                Text("Fin: ${formatDurationMs(endMs)}", color = colors.textPrimary, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Botones Escuchar corte y Guardar como archivo nuevo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        selectedTrack?.let { onTogglePreview(it, startMs, endMs) }
                    },
                    enabled = selectedTrack != null && !isSaving,
                    border = BorderStroke(1.2.dp, colors.accent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("cutter_preview_button"),
                ) {
                    Icon(
                        imageVector = if (isPreviewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = colors.accentBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPreviewPlaying) "Detener" else "Escuchar el corte",
                        color = colors.accentBright,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }

                PrimaryActionGlowButton(
                    onClick = {
                        val tr = selectedTrack ?: return@PrimaryActionGlowButton
                        isSaving = true
                        statusResult = null
                        scope.launch {
                            val res = onSaveTrimmed(tr, startMs, endMs)
                            isSaving = false
                            statusResult = res
                        }
                    },
                    enabled = selectedTrack != null && !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(50.dp)
                        .testTag("cutter_save_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(Icons.Rounded.Save, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar archivo nuevo", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }

            statusResult?.let { res ->
                Spacer(modifier = Modifier.height(12.dp))
                val c = if (res.success) Color(0xFF4ADE80) else Color(0xFFFF453A)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.copy(alpha = 0.14f))
                        .border(1.dp, c.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.ContentCut, null, tint = c, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(res.message, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
