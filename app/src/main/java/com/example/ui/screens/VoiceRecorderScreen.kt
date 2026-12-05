package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.VoiceRecordingItem
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Screen 17 (PDF page 18): GRABADORA DE VOZ.
 */
@Composable
fun VoiceRecorderScreen(
    isRecording: Boolean,
    elapsedMs: Long,
    waveformBars: List<Float>,
    recordings: List<VoiceRecordingItem>,
    onStartRecording: () -> Boolean,
    onStopRecording: () -> Unit,
    onPlayRecording: (VoiceRecordingItem) -> Unit,
    onDeleteRecording: (VoiceRecordingItem) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val context = LocalContext.current
    var micNotice by remember { mutableStateOf<String?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                micNotice = null
                onStartRecording()
            } else {
                micNotice = "Permiso de micrófono denegado."
            }
        },
    )

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale("es", "DO")) }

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
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("recorder_back_button")) {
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

            Text(
                text = "Grabadora",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                modifier = Modifier.align(Alignment.Start),
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Orange audio waveform Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
            ) {
                val count = waveformBars.size.coerceAtLeast(1)
                val gap = 4.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                val midY = size.height / 2f
                waveformBars.forEachIndexed { idx, amp ->
                    val frac = if (isRecording) amp else 0.14f
                    val h = (size.height * frac).coerceIn(6f, size.height)
                    val x = idx * (barW + gap)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(colors.accentBright, colors.accent, colors.accentDeep)
                        ),
                        topLeft = Offset(x, midY - h / 2f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(3f, 3f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = formatDurationMs(elapsedMs),
                color = colors.textPrimary,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Big Circular Record/Stop Button
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(colors.accentBright, colors.accent, colors.accentDeep)
                        )
                    )
                    .testTag("recorder_toggle_button")
                    .clickable {
                        if (isRecording) {
                            onStopRecording()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                micNotice = null
                                onStartRecording()
                            } else {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isRecording) "Detener grabación" else "Grabar voz",
                    tint = Color.White,
                    modifier = Modifier.size(38.dp),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when {
                    micNotice != null -> micNotice!!
                    isRecording -> "Grabando tu voz…"
                    else -> "Toca para grabar ideas, coros o ensayos"
                },
                color = if (isRecording) colors.accentBright else colors.textSecondary,
                fontSize = 13.sp,
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Mis grabaciones",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.align(Alignment.Start),
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (recordings.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Aún no tienes grabaciones guardadas.",
                        color = colors.textMuted,
                        fontSize = 13.5.sp,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(recordings, key = { it.id }) { item ->
                        var menuOpen by remember { mutableStateOf(false) }
                        val shape = RoundedCornerShape(14.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(colors.surface)
                                .border(1.dp, colors.border.copy(alpha = 0.6f), shape)
                                .clickable { onPlayRecording(item) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent.copy(alpha = 0.18f))
                                    .border(1.dp, colors.accent, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.PlayArrow, "Reproducir", tint = colors.accentBright)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text(
                                    text = "${dateFormatter.format(Date(item.createdAtMs))} • ${formatDurationMs(item.durationMs)}",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                )
                            }
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(Icons.Rounded.MoreVert, "Opciones", tint = colors.textSecondary)
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false },
                                    containerColor = colors.surfaceElevated,
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Escuchar con ecualizador", color = colors.textPrimary) },
                                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = colors.accent) },
                                        onClick = {
                                            menuOpen = false
                                            onPlayRecording(item)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Compartir grabación", color = colors.textPrimary) },
                                        leadingIcon = { Icon(Icons.Rounded.Share, null, tint = colors.accentBright) },
                                        onClick = {
                                            menuOpen = false
                                            runCatching {
                                                val f = File(item.filePath)
                                                val uri = FileProvider.getUriForFile(
                                                    context,
                                                    "${context.packageName}.fileprovider",
                                                    f,
                                                )
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "audio/mp4"
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(share, item.title))
                                            }
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Eliminar", color = Color(0xFFFF6B6B)) },
                                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFFF6B6B)) },
                                        onClick = {
                                            menuOpen = false
                                            onDeleteRecording(item)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
