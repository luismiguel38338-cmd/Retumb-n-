package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Track
import com.example.ui.components.AlbumArtImage
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Screen 16 (PDF page 17): COMPARTIR CANCIÓN.
 */
@Composable
fun ShareTrackScreen(
    allTracks: List<Track>,
    initialTrack: Track?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTrack by remember(initialTrack?.id, allTracks) {
        mutableStateOf(initialTrack ?: allTracks.firstOrNull())
    }
    var pickerOpen by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val saveCopyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/*"),
        onResult = { destUri ->
            val tr = selectedTrack
            if (destUri != null && tr != null) {
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openInputStream(tr.contentUri)?.use { input ->
                                context.contentResolver.openOutputStream(destUri)?.use { output ->
                                    input.copyTo(output)
                                }
                            }
                            true
                        }.getOrDefault(false)
                    }
                    statusMsg = if (ok) "Copia guardada correctamente." else "No se pudo guardar la copia."
                }
            }
        },
    )

    fun shareTrackVia(targetPackage: String? = null, smsOnly: Boolean = false) {
        val tr = selectedTrack ?: return
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, tr.contentUri)
            putExtra(Intent.EXTRA_SUBJECT, "${tr.title} — ${tr.artist}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (targetPackage != null) {
                `package` = targetPackage
            }
        }
        if (smsOnly) {
            val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = android.net.Uri.parse("smsto:")
                putExtra("sms_body", "Escucha: ${tr.title} — ${tr.artist} (enviado desde RETUMBERO RD)")
            }
            runCatching { context.startActivity(smsIntent) }
                .onFailure { context.startActivity(Intent.createChooser(baseIntent, "Compartir canción")) }
            return
        }
        val launchedTargeted = if (targetPackage != null) {
            runCatching {
                context.startActivity(baseIntent)
                true
            }.getOrDefault(false)
        } else false

        if (!launchedTargeted) {
            val chooser = Intent(Intent.ACTION_SEND).apply {
                type = "audio/*"
                putExtra(Intent.EXTRA_STREAM, tr.contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching {
                context.startActivity(Intent.createChooser(chooser, "Compartir ${tr.title}"))
            }.onFailure {
                statusMsg = "No hay ninguna app disponible para esta acción."
            }
        }
    }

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("share_back_button")) {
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

                if (allTracks.size > 1) {
                    Box {
                        TextButton(onClick = { pickerOpen = true }) {
                            Text("Elegir otra", color = colors.accentBright)
                        }
                        DropdownMenu(
                            expanded = pickerOpen,
                            onDismissRequest = { pickerOpen = false },
                            containerColor = colors.surfaceElevated,
                        ) {
                            allTracks.take(25).forEach { tr ->
                                DropdownMenuItem(
                                    text = { Text("${tr.title} — ${tr.artist}", color = colors.textPrimary) },
                                    onClick = {
                                        selectedTrack = tr
                                        pickerOpen = false
                                    },
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Compartir canción",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
            )

            Spacer(modifier = Modifier.height(16.dp))

            val track = selectedTrack
            if (track == null) {
                Text("Selecciona una canción de tu biblioteca.", color = colors.textSecondary)
            } else {
                val cardShape = RoundedCornerShape(18.dp)
                val mb = (track.sizeBytes / (1024f * 1024f)).coerceAtLeast(0.1f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(colors.accentDeep.copy(alpha = 0.28f), colors.surface)
                            )
                        )
                        .border(1.2.dp, colors.accent.copy(alpha = 0.6f), cardShape)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArtImage(
                        artUri = track.albumArtUri,
                        contentDescription = track.title,
                        cornerRadius = 12.dp,
                        modifier = Modifier.size(84.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = colors.textPrimary,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = track.artist,
                            color = colors.textSecondary,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = String.format(Locale.US, "%s • %.1f MB", track.formatLabel, mb),
                            color = colors.accentBright,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // First row of 3 Share targets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ShareCircleTarget(
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        label = "WhatsApp",
                        bgColor = Color(0xFF22C55E),
                        onClick = { shareTrackVia("com.whatsapp") },
                        testTag = "share_whatsapp",
                    )
                    ShareCircleTarget(
                        icon = Icons.Rounded.Bluetooth,
                        label = "Bluetooth",
                        bgColor = Color(0xFF2563EB),
                        onClick = { shareTrackVia("com.android.bluetooth") },
                        testTag = "share_bluetooth",
                    )
                    ShareCircleTarget(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        label = "Telegram",
                        bgColor = Color(0xFF0EA5E9),
                        onClick = { shareTrackVia("org.telegram.messenger") },
                        testTag = "share_telegram",
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Second row of 3 Share targets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ShareCircleTarget(
                        icon = Icons.Rounded.Sms,
                        label = "Mensajes",
                        bgColor = colors.accent,
                        onClick = { shareTrackVia(smsOnly = true) },
                        testTag = "share_sms",
                    )
                    ShareCircleTarget(
                        icon = Icons.Rounded.Download,
                        label = "Guardar copia",
                        bgColor = colors.surfaceElevated,
                        borderColor = colors.accent,
                        iconTint = colors.accentBright,
                        onClick = {
                            val ext = track.formatLabel.lowercase()
                            saveCopyLauncher.launch("${track.title}.$ext")
                        },
                        testTag = "share_save_copy",
                    )
                    ShareCircleTarget(
                        icon = Icons.Rounded.MoreHoriz,
                        label = "Más opciones",
                        bgColor = colors.surfaceElevated,
                        borderColor = colors.border,
                        onClick = { shareTrackVia(null) },
                        testTag = "share_more",
                    )
                }

                statusMsg?.let { msg ->
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = msg,
                        color = colors.accentBright,
                        fontSize = 13.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = "Se envía el archivo de la canción desde tu teléfono",
                    color = colors.textMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

@Composable
private fun ShareCircleTarget(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    borderColor: Color = Color.Transparent,
    iconTint: Color = Color.White,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = LocalRetumberoColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .background(bgColor)
                .border(1.5.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(30.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = label, color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
    }
}
