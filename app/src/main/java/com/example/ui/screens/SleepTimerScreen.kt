package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppSettings
import com.example.ui.components.formatSleepRemaining
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Pantalla 45 (PDF p.47): TEMPORIZADOR PARA DORMIR (con cuenta regresiva, fin de canción y bajada suave).
 */
@Composable
fun SleepTimerScreen(
    settings: AppSettings,
    remainingSec: Int,
    totalSec: Int,
    endOfTrackActive: Boolean,
    onActivateTimer: (minutes: Int, endOfTrack: Boolean, fadeOut: Boolean) -> Unit,
    onCancelTimer: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current

    val initialMinutes = if (settings.sleepTimerMinutes in listOf(10, 20, 30, 45, 60)) {
        settings.sleepTimerMinutes
    } else 30

    var selectedMinutes by remember(settings.sleepTimerMinutes) { mutableIntStateOf(initialMinutes) }
    var endOfTrackDraft by remember(settings.sleepEndOfTrack) { mutableStateOf(settings.sleepEndOfTrack) }
    var fadeOutDraft by remember(settings.sleepFadeOutVolume) { mutableStateOf(settings.sleepFadeOutVolume) }

    val isTimerRunning = remainingSec > 0 || endOfTrackActive
    val progress = when {
        endOfTrackActive -> 1f
        remainingSec > 0 && totalSec > 0 -> (remainingSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }

    val cardShape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF141118), colors.background, colors.background)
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("sleep_timer_back_button"),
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
                        text = "Temporizador para dormir",
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Anillo luminoso con luna creciente
            Box(
                modifier = Modifier.size(188.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 10.dp.toPx()
                    drawCircle(
                        color = Color(0xFF24222A),
                        style = Stroke(width = strokeW),
                    )
                    if (progress > 0f) {
                        drawArc(
                            brush = Brush.sweepGradient(listOf(colors.accent, colors.accentBright, colors.accent)),
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = if (isTimerRunning) colors.accentBright else colors.textSecondary,
                        modifier = Modifier.size(32.dp),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            endOfTrackActive -> "FIN PISTA"
                            remainingSec > 0 -> formatSleepRemaining(remainingSec)
                            endOfTrackDraft -> "FIN PISTA"
                            else -> "$selectedMinutes:00"
                        },
                        color = colors.textPrimary,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                    )
                    Text(
                        text = if (isTimerRunning) "Activo" else "Listo para activar",
                        color = if (isTimerRunning) colors.accentBright else colors.textSecondary,
                        fontSize = 11.5.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Chips rápidos 10, 20, 30, 45, 60 min
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(10, 20, 30, 45, 60).forEach { mins ->
                    val selected = !endOfTrackDraft && selectedMinutes == mins
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colors.accent else colors.surface)
                            .border(
                                1.dp,
                                if (selected) colors.accentBright else colors.border,
                                RoundedCornerShape(12.dp),
                            )
                            .testTag("sleep_chip_$mins")
                            .clickable {
                                endOfTrackDraft = false
                                selectedMinutes = mins
                                onActivateTimer(mins, false, fadeOutDraft)
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${mins}m",
                            color = if (selected) Color.White else colors.textPrimary,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Switch Al terminar la canción
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .clickable {
                        val next = !endOfTrackDraft
                        endOfTrackDraft = next
                        if (next || isTimerRunning) {
                            onActivateTimer(if (next) 0 else selectedMinutes, next, fadeOutDraft)
                        }
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Al terminar la canción",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Text(
                        text = "Detiene la música automáticamente cuando acabe la pista actual",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                    )
                }
                Switch(
                    checked = endOfTrackDraft,
                    onCheckedChange = { next ->
                        endOfTrackDraft = next
                        onActivateTimer(if (next) 0 else selectedMinutes, next, fadeOutDraft)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.textSecondary,
                        uncheckedTrackColor = colors.surfaceElevated,
                    ),
                    modifier = Modifier.testTag("sleep_end_of_track_switch"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Switch El volumen baja poco a poco al final
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .clickable {
                        val next = !fadeOutDraft
                        fadeOutDraft = next
                        if (isTimerRunning) onActivateTimer(selectedMinutes, endOfTrackDraft, next)
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "El volumen baja poco a poco al final",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Text(
                        text = "Atenúa suavemente los últimos 60 segundos y restaura el volumen después",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                    )
                }
                Switch(
                    checked = fadeOutDraft,
                    onCheckedChange = { next ->
                        fadeOutDraft = next
                        if (isTimerRunning) onActivateTimer(selectedMinutes, endOfTrackDraft, next)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.textSecondary,
                        uncheckedTrackColor = colors.surfaceElevated,
                    ),
                    modifier = Modifier.testTag("sleep_fade_out_switch"),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isTimerRunning) {
                    OutlinedButton(
                        onClick = onCancelTimer,
                        border = BorderStroke(1.2.dp, colors.accent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("sleep_cancel_button"),
                    ) {
                        Text("CANCELAR TEMPORIZADOR", color = colors.accentBright, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            onActivateTimer(
                                if (endOfTrackDraft) 0 else selectedMinutes,
                                endOfTrackDraft,
                                fadeOutDraft,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("sleep_activate_button"),
                    ) {
                        Text("ACTIVAR TEMPORIZADOR", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
