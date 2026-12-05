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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Screen 18 (PDF page 19): VELOCIDAD Y TONO.
 */
@Composable
fun SpeedPitchScreen(
    currentSpeed: Float,
    currentPitchSemitones: Int,
    onApplySpeedPitch: (speed: Float, pitchSemitones: Int) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    var draftSpeed by remember(currentSpeed) { mutableFloatStateOf(currentSpeed) }
    var draftPitch by remember(currentPitchSemitones) { mutableIntStateOf(currentPitchSemitones) }

    val speedPresets = listOf(
        0.5f to "Lento",
        1.0f to "Normal",
        1.25f to "Rápido",
        2.0f to "Muy rápido",
    )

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("speed_back_button")) {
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
                text = "Velocidad y tono",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Speed, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Ajusta la velocidad y el tono de la reproducción",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Speed Hero Display Card
            val cardShape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = String.format(Locale.US, "%.2fx", draftSpeed),
                    color = colors.accentBright,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 48.sp,
                )
                Text("Velocidad", color = colors.textSecondary, fontSize = 13.sp)

                Spacer(modifier = Modifier.height(10.dp))

                Slider(
                    value = draftSpeed,
                    onValueChange = {
                        draftSpeed = (it * 20f).roundToInt() / 20f
                        onApplySpeedPitch(draftSpeed, draftPitch)
                    },
                    valueRange = 0.5f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accentBright,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = Color(0xFF2B2B33),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("speed_slider"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf("0.5x", "1.0x", "1.5x", "2.0x").forEach {
                        Text(it, color = colors.textMuted, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2x2 Speed Preset Pills matching PDF page 19
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                speedPresets.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { (speedVal, label) ->
                            val selected = abs(draftSpeed - speedVal) < 0.04f
                            val pillShape = RoundedCornerShape(50)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(pillShape)
                                    .background(if (selected) colors.accent else colors.surface)
                                    .border(
                                        1.dp,
                                        if (selected) colors.accentBright else colors.accent.copy(alpha = 0.5f),
                                        pillShape,
                                    )
                                    .clickable {
                                        draftSpeed = speedVal
                                        onApplySpeedPitch(draftSpeed, draftPitch)
                                    }
                                    .padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "${speedVal}x",
                                    color = if (selected) Color.White else colors.textPrimary,
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                                Text(
                                    text = label,
                                    color = if (selected) Color.White.copy(alpha = 0.9f) else colors.accentBright,
                                    fontSize = 11.5.sp,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Pitch Section (-6 to +6 semitones)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MusicNote, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tono (semitonos)", color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (draftPitch > 0) "+$draftPitch" else "$draftPitch",
                        color = Color.White,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
            }

            Slider(
                value = draftPitch.toFloat(),
                onValueChange = {
                    draftPitch = it.roundToInt()
                    onApplySpeedPitch(draftSpeed, draftPitch)
                },
                valueRange = -6f..6f,
                steps = 11,
                colors = SliderDefaults.colors(
                    thumbColor = colors.accentBright,
                    activeTrackColor = colors.accent,
                    inactiveTrackColor = Color(0xFF2B2B33),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pitch_slider"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf("-6", "-4", "-2", "0", "+2", "+4", "+6").forEach { lbl ->
                    Text(lbl, color = colors.textMuted, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Ideal para ensayar, practicar y aprenderte las canciones sin detener la música",
                color = colors.textSecondary,
                fontSize = 12.sp,
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    onApplySpeedPitch(draftSpeed, draftPitch)
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("speed_apply_button"),
            ) {
                Text("Aplicar ajustes", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
