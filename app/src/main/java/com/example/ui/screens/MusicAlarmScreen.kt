package com.example.ui.screens

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MusicAlarmConfig
import com.example.model.Track
import com.example.ui.components.AlbumArtImage
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Screen 20 (PDF page 21): DESPERTADOR MUSICAL.
 */
@Composable
fun MusicAlarmScreen(
    config: MusicAlarmConfig,
    allTracks: List<Track>,
    canScheduleExact: () -> Boolean,
    onSaveAlarm: (MusicAlarmConfig, onScheduled: (Long?) -> Unit) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val context = LocalContext.current

    var enabled by remember(config.enabled) { mutableStateOf(config.enabled) }
    var hour by remember(config.hour) { mutableIntStateOf(config.hour) }
    var minute by remember(config.minute) { mutableIntStateOf(config.minute) }
    val days = remember(config.daysEnabled) {
        mutableStateListOf<Boolean>().apply {
            val base = config.daysEnabled
            for (i in 0 until 7) add(base.getOrElse(i) { i < 5 })
        }
    }
    var selectedTrackId by remember(config.trackId, allTracks) {
        mutableStateOf(config.trackId ?: allTracks.firstOrNull()?.id)
    }
    var fadeInVolume by remember(config.fadeInVolume) { mutableStateOf(config.fadeInVolume) }
    var showTrackPicker by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var needsExactPermission by remember { mutableStateOf(!canScheduleExact()) }

    val selectedTrack = remember(selectedTrackId, allTracks) {
        allTracks.firstOrNull { it.id == selectedTrackId } ?: allTracks.firstOrNull()
    }

    val dayLabels = listOf("L", "M", "X", "J", "V", "S", "D")
    val formattedHour12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val amPm = if (hour < 12) "AM" else "PM"
    val timeText = String.format(Locale.US, "%d:%02d", formattedHour12, minute)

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("alarm_back_button")) {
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Despertador musical",
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                    )
                    Text(
                        text = if (enabled) "Alarma activada" else "Alarma apagada",
                        color = if (enabled) colors.accentBright else colors.textSecondary,
                        fontSize = 13.sp,
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.textSecondary,
                        uncheckedTrackColor = colors.surfaceElevated,
                    ),
                    modifier = Modifier.testTag("alarm_enabled_switch"),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Glowing Bell + Big Time Card (tappable to open native TimePickerDialog)
            val cardShape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF221410), colors.surface)
                        )
                    )
                    .border(1.2.dp, colors.accent.copy(alpha = 0.5f), cardShape)
                    .clickable {
                        TimePickerDialog(
                            context,
                            { _, pickedH, pickedM ->
                                hour = pickedH
                                minute = pickedM
                            },
                            hour,
                            minute,
                            false,
                        ).show()
                    }
                    .padding(vertical = 20.dp, horizontal = 16.dp)
                    .testTag("alarm_time_card"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.18f))
                        .border(1.dp, colors.accentBright.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = colors.accentBright,
                        modifier = Modifier.size(34.dp),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText,
                        color = colors.textPrimary,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 52.sp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = amPm,
                        color = colors.accentBright,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                Text(
                    text = "Toca aquí para cambiar la hora",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Weekday pills L M X J V S D
            Text(
                text = "DÍAS DE LA SEMANA",
                color = colors.textSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                dayLabels.forEachIndexed { idx, label ->
                    val active = days[idx]
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (active) colors.accent else colors.surface)
                            .border(1.dp, if (active) colors.accentBright else colors.border, CircleShape)
                            .clickable { days[idx] = !days[idx] }
                            .testTag("alarm_day_$idx"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            color = if (active) Color.White else colors.textSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Selected song picker
            Text(
                text = "CANCIÓN DEL DESPERTADOR",
                color = colors.textSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                    .clickable(enabled = allTracks.isNotEmpty()) { showTrackPicker = true }
                    .padding(12.dp)
                    .testTag("alarm_track_picker"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectedTrack != null) {
                    AlbumArtImage(
                        artUri = selectedTrack.albumArtUri,
                        contentDescription = selectedTrack.title,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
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
                        text = selectedTrack?.title ?: "Sin canciones en tu teléfono",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = selectedTrack?.artist ?: "Agrega canciones locales para elegir una",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "CAMBIAR",
                    color = colors.accentBright,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Gradual volume ramp toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                    .clickable { fadeInVolume = !fadeInVolume }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = colors.accentBright, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Subir el volumen poco a poco",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                    )
                    Text(
                        text = "Comienza suave y sube progresivamente",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                    )
                }
                Switch(
                    checked = fadeInVolume,
                    onCheckedChange = { fadeInVolume = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.textSecondary,
                        uncheckedTrackColor = colors.surfaceElevated,
                    ),
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && needsExactPermission) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.accent.copy(alpha = 0.14f))
                        .border(1.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Permiso de alarma exacta",
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                        Text(
                            text = "Actívalo para que suene a la hora exacta incluso en reposo.",
                            color = colors.textSecondary,
                            fontSize = 11.5.sp,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { context.startActivity(intent) }
                            needsExactPermission = !canScheduleExact()
                        },
                    ) {
                        Text("PERMITIR", color = colors.accentBright, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    val newCfg = MusicAlarmConfig(
                        enabled = enabled,
                        hour = hour,
                        minute = minute,
                        daysEnabled = days.toList(),
                        trackId = selectedTrack?.id,
                        fadeInVolume = fadeInVolume,
                    )
                    onSaveAlarm(newCfg) { triggerMs ->
                        needsExactPermission = !canScheduleExact()
                        statusMessage = if (!enabled) {
                            "Alarma desactivada."
                        } else if (triggerMs != null) {
                            val fmt = SimpleDateFormat("EEE dd MMM, hh:mm a", Locale("es", "DO"))
                            "Alarma programada: ${fmt.format(Date(triggerMs))}"
                        } else {
                            "Selecciona al menos un día de la semana."
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("alarm_save_button"),
            ) {
                Text(
                    text = "GUARDAR ALARMA",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 0.6.sp,
                )
            }

            statusMessage?.let { msg ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = msg,
                    color = colors.accentBright,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showTrackPicker) {
        AlertDialog(
            onDismissRequest = { showTrackPicker = false },
            containerColor = colors.surface,
            title = { Text("Elegir canción", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(allTracks, key = { it.id }) { item ->
                        val isChosen = item.id == selectedTrack?.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedTrackId = item.id
                                    showTrackPicker = false
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    color = if (isChosen) colors.accentBright else colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.artist,
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isChosen) {
                                Icon(Icons.Rounded.Check, null, tint = colors.accentBright)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTrackPicker = false }) {
                    Text("Cerrar", color = colors.accent)
                }
            },
        )
    }
}

/**
 * Full-screen overlay shown when the Music Alarm fires.
 */
@Composable
fun AlarmRingingScreen(
    currentTrack: Track?,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val infinite = rememberInfiniteTransition(label = "alarm_ring")
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(colors.accentDeep.copy(alpha = 0.6f), colors.background, Color.Black)
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(118.dp)
                    .scale(pulse)
                    .clip(CircleShape)
                    .background(colors.accent.copy(alpha = 0.25f))
                    .border(2.dp, colors.accentBright, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Alarm, null, tint = colors.accentBright, modifier = Modifier.size(58.dp))
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "DESPERTADOR MUSICAL",
                color = colors.accentBright,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.4.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = currentTrack?.title ?: "¡Hora de levantarse!",
                color = Color.White,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = currentTrack?.artist ?: "RETUMBERO RD",
                color = colors.textSecondary,
                fontSize = 15.sp,
            )

            Spacer(modifier = Modifier.height(34.dp))

            OutlinedButton(
                onClick = onSnooze,
                border = BorderStroke(1.4.dp, colors.accent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("alarm_snooze_button"),
            ) {
                Icon(Icons.Rounded.Snooze, null, tint = colors.accentBright)
                Spacer(modifier = Modifier.width(8.dp))
                Text("POSPONER 5 MINUTOS", color = colors.accentBright, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("alarm_stop_button"),
            ) {
                Icon(Icons.Rounded.AlarmOff, null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("DETENER ALARMA", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
