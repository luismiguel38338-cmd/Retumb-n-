package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt

/**
 * Pantalla 39 (PDF p.41): MICRÓFONO EN VIVO (hablar por el equipo con eco, reverb y alerta de pitido).
 */
@Composable
fun LiveMicScreen(
    isMicActive: Boolean,
    howlingWarning: Boolean,
    onToggleMic: () -> Unit,
    onStopMic: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onEchoChange: (Int) -> Unit,
    onReverbChange: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalRetumberoColors.current

    var volumePct by remember { mutableIntStateOf(75) }
    var echoPct by remember { mutableIntStateOf(15) }
    var reverbPct by remember { mutableIntStateOf(20) }
    var micDenied by remember { mutableStateOf(false) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        micDenied = !granted
        if (granted && !isMicActive) onToggleMic()
    }

    DisposableEffect(Unit) {
        onDispose { onStopMic() }
    }

    val pulse = rememberInfiniteTransition(label = "live_mic_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (isMicActive) 1.12f else 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "live_mic_ring",
    )

    val cardShape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A100E), colors.background, colors.background)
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
                    modifier = Modifier.testTag("live_mic_back_button"),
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
                        text = "Micrófono en vivo",
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                    )
                }
            }

            AnimatedVisibility(visible = howlingWarning) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x38EF4444))
                        .border(1.dp, Color(0xFFFF453A), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.WarningAmber, null, tint = Color(0xFFFF453A))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Cuidado con el acople (pitido): aléjate un poco de la bocina o baja el volumen.",
                        color = Color(0xFFFFD6D3),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Botón gigante TOCA PARA HABLAR POR EL EQUIPO
            Box(
                modifier = Modifier.size(164.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(156.dp)
                        .scale(ringScale)
                        .clip(CircleShape)
                        .background(
                            if (isMicActive) colors.accent.copy(alpha = 0.25f)
                            else colors.surfaceElevated.copy(alpha = 0.6f)
                        )
                )
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(
                            if (isMicActive) {
                                Brush.linearGradient(listOf(colors.accentBright, Color(0xFFDC2626)))
                            } else {
                                Brush.linearGradient(listOf(colors.surfaceElevated, colors.surface))
                            }
                        )
                        .border(
                            2.dp,
                            if (isMicActive) colors.accentBright else colors.accent,
                            CircleShape,
                        )
                        .testTag("live_mic_talk_button")
                        .clickable {
                            if (isMicActive) {
                                onToggleMic()
                            } else {
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) onToggleMic()
                                else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isMicActive) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        contentDescription = "Activar micrófono en vivo",
                        tint = Color.White,
                        modifier = Modifier.size(46.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isMicActive) "EN VIVO POR EL EQUIPO — TOCA PARA APAGAR" else "TOCA PARA HABLAR POR EL EQUIPO",
                color = if (isMicActive) colors.accentBright else colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
            if (micDenied) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Permiso de micrófono requerido",
                    color = Color(0xFFFF453A),
                    fontSize = 12.sp,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Controles de Volumen, Eco y Reverberación
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MicSliderRow(
                    label = "Volumen del micrófono",
                    valuePct = volumePct,
                    onChange = {
                        volumePct = it
                        onVolumeChange(it)
                    },
                    testTag = "live_mic_volume_slider",
                )
                MicSliderRow(
                    label = "Eco",
                    valuePct = echoPct,
                    onChange = {
                        echoPct = it
                        onEchoChange(it)
                    },
                    testTag = "live_mic_echo_slider",
                )
                MicSliderRow(
                    label = "Reverberación",
                    valuePct = reverbPct,
                    onChange = {
                        reverbPct = it
                        onReverbChange(it)
                    },
                    testTag = "live_mic_reverb_slider",
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MicSliderRow(
    label: String,
    valuePct: Int,
    onChange: (Int) -> Unit,
    testTag: String,
) {
    val colors = LocalRetumberoColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = "$valuePct%",
                color = colors.accentBright,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
            )
        }
        Slider(
            value = valuePct.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = colors.accentBright,
                activeTrackColor = colors.accent,
                inactiveTrackColor = Color(0xFF2B2B33),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .testTag(testTag),
        )
    }
}
