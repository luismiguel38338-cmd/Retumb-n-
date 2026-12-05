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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.audio.ActiveAudioRouteInfo
import com.example.model.OutputRouteCategory
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt

/**
 * Pantalla 48 (PDF p.50): VOLUMEN QUE SE RECUERDA POR SALIDA DE AUDIO.
 */
@Composable
fun VolumeMemoryScreen(
    rememberVolumeEnabled: Boolean,
    safeVolumeLimitPercent: Int,
    activeRoute: ActiveAudioRouteInfo,
    outputVolumeMap: Map<String, Int>,
    onToggleRememberVolume: (Boolean) -> Unit,
    onChangeRouteVolume: (OutputRouteCategory, Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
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
                    modifier = Modifier.testTag("volume_memory_back_button"),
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
                        text = "Volumen que se recuerda",
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                    .clickable { onToggleRememberVolume(!rememberVolumeEnabled) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Recordar volumen por cada salida",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Text(
                        text = "Respetando el límite de volumen seguro ($safeVolumeLimitPercent%)",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                    )
                }
                Switch(
                    checked = rememberVolumeEnabled,
                    onCheckedChange = onToggleRememberVolume,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.textSecondary,
                        uncheckedTrackColor = colors.surfaceElevated,
                    ),
                    modifier = Modifier.testTag("volume_memory_switch"),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutputRouteCategory.entries.forEach { category ->
                    val isActive = activeRoute.category == category
                    val savedPct = (outputVolumeMap[category.name] ?: category.defaultPercent)
                        .coerceIn(5, safeVolumeLimitPercent)
                    val icon = when (category) {
                        OutputRouteCategory.WIRED_HEADPHONES -> Icons.Rounded.Headphones
                        OutputRouteCategory.BLUETOOTH_AUDIO -> Icons.Rounded.Bluetooth
                        OutputRouteCategory.CAR_BLUETOOTH -> Icons.Rounded.DirectionsCar
                        OutputRouteCategory.SPEAKER -> Icons.Rounded.Speaker
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(if (isActive) colors.surfaceElevated else colors.surface)
                            .border(
                                1.2.dp,
                                if (isActive) colors.accent else colors.border.copy(alpha = 0.65f),
                                cardShape,
                            )
                            .padding(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isActive) colors.accentBright else colors.textSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = category.label,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                                if (isActive) {
                                    Text(
                                        text = "Salida activa: ${activeRoute.deviceName}",
                                        color = colors.accentBright,
                                        fontSize = 11.5.sp,
                                    )
                                }
                            }
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.accent.copy(alpha = 0.22f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "ACTIVA",
                                        color = colors.accentBright,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = "$savedPct%",
                                color = colors.accentBright,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Slider(
                            value = savedPct.toFloat(),
                            onValueChange = { onChangeRouteVolume(category, it.roundToInt()) },
                            valueRange = 5f..safeVolumeLimitPercent.toFloat().coerceAtLeast(10f),
                            enabled = rememberVolumeEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.accentBright,
                                activeTrackColor = colors.accent,
                                inactiveTrackColor = Color(0xFF2B2B33),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .testTag("volume_memory_slider_${category.name}"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
