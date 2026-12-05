package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AudioOutputDevice
import com.example.model.SoundEffectsState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt

/**
 * Screen 11 (PDF page 12): CONEXIÓN Y BAJO (SUBWOOFER).
 */
@Composable
fun SubwooferConnectionScreen(
    fxState: SoundEffectsState,
    audioOutputs: List<AudioOutputDevice>,
    activeAudioSummary: String,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onApplyChanges: (subwooferEnabled: Boolean, levelPercent: Int) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenElBajo: () -> Unit = {},
) {
    val colors = LocalRetumberoColors.current
    var draftEnabled by remember(fxState.subwooferMode) { mutableStateOf(fxState.subwooferMode) }
    var draftLevel by remember(fxState.subwooferLevelPercent) { mutableIntStateOf(fxState.subwooferLevelPercent) }

    DisposableEffect(Unit) {
        onStartDiscovery()
        onDispose { onStopDiscovery() }
    }

    val activeBt = audioOutputs.firstOrNull { it.isBluetooth && it.isActive }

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("subwoofer_back_button")) {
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
                text = "Conexión y bajo",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
            )
            Text(
                text = "Gestiona la conexión de audio y el subwoofer",
                color = colors.textSecondary,
                fontSize = 13.sp,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Bluetooth / Audio Connection Card
            val cardShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(
                        1.dp,
                        if (activeBt != null) colors.accent else colors.border,
                        cardShape,
                    )
                    .clickable { onOpenBluetoothSettings() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        tint = colors.accentBright,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeBt != null) "Conectado por Bluetooth" else "Salida de audio activa",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Text(
                        text = activeBt?.let { "${it.name} • Conectado" } ?: "$activeAudioSummary • Toca para Bluetooth",
                        color = if (activeBt != null) Color(0xFF4ADE80) else colors.textSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // CADENA DE AUDIO diagram (Teléfono -> Radio -> Amplificador -> Subwoofer)
            Text(
                text = "CADENA DE AUDIO",
                color = colors.textSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AudioChainNode(Icons.Rounded.PhoneAndroid, "Teléfono", highlighted = false, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                AudioChainNode(Icons.Rounded.DirectionsCar, "Radio", highlighted = activeBt != null, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                AudioChainNode(Icons.Rounded.Radio, "Amplificador", highlighted = fxState.volumeAmpEnabled, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                AudioChainNode(Icons.Rounded.SpeakerGroup, "Subwoofer", highlighted = draftEnabled, modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(14.dp))

            // MODO SUBWOOFER Toggle Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                if (draftEnabled) colors.accentDeep.copy(alpha = 0.45f) else colors.surface,
                                colors.surface,
                            )
                        )
                    )
                    .border(
                        1.dp,
                        if (draftEnabled) colors.accent else colors.border,
                        cardShape,
                    )
                    .clickable { draftEnabled = !draftEnabled }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Bolt, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MODO SUBWOOFER",
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Text(
                        text = "Sub-bajos extremos 30–60 Hz",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                    )
                }
                Switch(
                    checked = draftEnabled,
                    onCheckedChange = { draftEnabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.textSecondary,
                        uncheckedTrackColor = colors.surfaceElevated,
                    ),
                    modifier = Modifier.testTag("subwoofer_mode_switch"),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // SALIDA DE AUDIO & Nivel de subwoofer
            Text(
                text = "SALIDA DE AUDIO",
                color = colors.textSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .padding(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Nivel de subwoofer", color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(
                        text = "$draftLevel%",
                        color = colors.accentBright,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    Slider(
                        value = draftLevel.toFloat(),
                        onValueChange = { draftLevel = it.roundToInt() },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accentBright,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = Color(0xFF2B2B33),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .testTag("subwoofer_level_slider"),
                    )
                }
                Text(
                    text = "Nivel recomendado: 70–90% para sub-bajos profundos",
                    color = colors.textSecondary,
                    fontSize = 11.5.sp,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            audioOutputs.forEach { dev ->
                val rowShape = RoundedCornerShape(12.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(rowShape)
                        .background(if (dev.isActive) colors.accent.copy(alpha = 0.14f) else colors.surface)
                        .border(
                            1.dp,
                            if (dev.isActive) colors.accent else colors.border.copy(alpha = 0.6f),
                            rowShape,
                        )
                        .clickable { onOpenBluetoothSettings() }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = when {
                            dev.isBluetooth -> Icons.Rounded.DirectionsCar
                            dev.name.contains("Audífonos") -> Icons.Rounded.Headphones
                            else -> Icons.Rounded.Speaker
                        },
                        contentDescription = null,
                        tint = if (dev.isActive) colors.accentBright else colors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dev.name, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(
                            text = dev.subtitle,
                            color = if (dev.isActive) colors.accentBright else colors.textSecondary,
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onBack,
                    border = BorderStroke(1.dp, colors.border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp),
                ) {
                    Text("DESCARTAR", color = colors.textSecondary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Button(
                    onClick = {
                        onApplyChanges(draftEnabled, draftLevel)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("subwoofer_apply_button"),
                ) {
                    Text("APLICAR CAMBIOS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onOpenElBajo,
                border = BorderStroke(1.2.dp, colors.accentBright),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("subwoofer_open_el_bajo_button"),
            ) {
                Icon(Icons.Rounded.SpeakerGroup, null, tint = colors.accentBright, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("VER EL BAJO EN VIVO", color = colors.accentBright, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@Composable
private fun AudioChainNode(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .clip(shape)
            .background(if (highlighted) colors.accent.copy(alpha = 0.2f) else colors.surface)
            .border(
                1.2.dp,
                if (highlighted) colors.accentBright else colors.border,
                shape,
            )
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) colors.accentBright else colors.textSecondary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = if (highlighted) Color.White else colors.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
