package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSettings
import com.example.ui.components.BottomNavTab
import com.example.ui.components.RetumberoBottomBar
import com.example.ui.components.formatSleepRemaining
import com.example.ui.navigation.RetumberoRoute
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Pantalla 7 (PDF pág. 9): AJUSTES.
 * Únicamente las 9 filas exactas con interruptores rojos (SIN temas, SIN selectores de color,
 * SIN icono ni texto de versión al pie de pantalla):
 * 1. Motor de bajo activado
 * 2. Protección de bocinas
 * 3. Límite de volumen seguro 90%
 * 4. Cambios suaves
 * 5. Fundido cruzado
 * 6. Reproducción sin pausas
 * 7. Temporizador
 * 8. Mantener pantalla encendida
 * 9. Restablecer ajustes
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    bassEngineEnabled: Boolean,
    sleepRemainingSec: Int,
    onToggleBassEngine: (Boolean) -> Unit,
    onToggleSpeakerProtection: (Boolean) -> Unit,
    onSafeVolumeLimitChange: (Int) -> Unit,
    onToggleSmoothEq: (Boolean) -> Unit,
    onSelectCrossfade: (Int) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
    onSelectSleepTimer: (Int) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onResetAllSettings: () -> Unit,
    onWithdrawConsent: () -> Unit,
    onRedoInitialSetup: () -> Unit,
    onNavigateTab: (RetumberoRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    var showCrossfadeDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.statusBars),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "AJUSTES",
                color = Color.White,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(18.dp))

            val cardShape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(Color(0xFF121216))
                    .border(1.dp, Color(0xFF24242C), cardShape),
            ) {
                SettingsRedSwitchRow(
                    title = "Motor de bajo activado",
                    subtitle = null,
                    checked = bassEngineEnabled,
                    onCheckedChange = onToggleBassEngine,
                    testTag = "settings_bass_engine_switch",
                )
                SettingsRowDivider()

                SettingsRedSwitchRow(
                    title = "Protección de bocinas",
                    subtitle = null,
                    checked = settings.speakerProtection,
                    onCheckedChange = onToggleSpeakerProtection,
                    testTag = "settings_speaker_protection_switch",
                )
                SettingsRowDivider()

                SettingsRedSwitchRow(
                    title = "Límite de volumen seguro 90%",
                    subtitle = null,
                    checked = settings.safeVolumeLimitPercent <= 90,
                    onCheckedChange = { safeOn ->
                        onSafeVolumeLimitChange(if (safeOn) 90 else 100)
                    },
                    testTag = "settings_safe_volume_switch",
                )
                SettingsRowDivider()

                SettingsRedSwitchRow(
                    title = "Cambios suaves",
                    subtitle = null,
                    checked = settings.smoothEqTransitions,
                    onCheckedChange = onToggleSmoothEq,
                    testTag = "settings_smooth_eq_switch",
                )
                SettingsRowDivider()

                val crossfadeOn = settings.crossfadeSeconds > 0
                SettingsRedSwitchRow(
                    title = "Fundido cruzado",
                    subtitle = if (crossfadeOn) "${settings.crossfadeSeconds} s" else null,
                    checked = crossfadeOn,
                    onCheckedChange = { enabled ->
                        onSelectCrossfade(if (enabled) 6 else 0)
                    },
                    onRowClick = { showCrossfadeDialog = true },
                    testTag = "settings_crossfade_switch",
                )
                SettingsRowDivider()

                SettingsRedSwitchRow(
                    title = "Reproducción sin pausas",
                    subtitle = null,
                    checked = settings.gaplessPlayback,
                    onCheckedChange = onToggleGapless,
                    testTag = "settings_gapless_switch",
                )
                SettingsRowDivider()

                val timerOn = sleepRemainingSec > 0 || settings.sleepEndOfTrack
                val timerSubtitle = when {
                    settings.sleepEndOfTrack && sleepRemainingSec > 0 -> "Al fin de canción"
                    sleepRemainingSec > 0 -> formatSleepRemaining(sleepRemainingSec)
                    else -> null
                }
                SettingsRedSwitchRow(
                    title = "Temporizador",
                    subtitle = timerSubtitle,
                    checked = timerOn,
                    onCheckedChange = { enabled ->
                        onSelectSleepTimer(if (enabled) 30 else 0)
                    },
                    onRowClick = onOpenSleepTimer,
                    testTag = "settings_timer_switch",
                )
                SettingsRowDivider()

                SettingsRedSwitchRow(
                    title = "Mantener pantalla encendida",
                    subtitle = null,
                    checked = settings.keepScreenOn,
                    onCheckedChange = onToggleKeepScreenOn,
                    testTag = "settings_keep_screen_switch",
                )
                SettingsRowDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .testTag("settings_reset_button")
                        .clickable { showResetConfirmDialog = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Restablecer ajustes",
                        color = colors.textPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Opciones legales y de bienvenida inicial solicitadas en el flujo de Ajustes
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(Color(0xFF121216))
                    .border(1.dp, Color(0xFF24242C), cardShape),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("settings_view_terms_button")
                        .clickable { showTermsDialog = true }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Ver los términos",
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textSecondary,
                    )
                }
                SettingsRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("settings_redo_initial_setup_button")
                        .clickable(onClick = onRedoInitialSetup)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Rehacer configuración inicial",
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        RetumberoBottomBar(
            currentTab = BottomNavTab.SETTINGS,
            onTabSelected = onNavigateTab,
        )
    }

    if (showCrossfadeDialog) {
        val choices = listOf(0, 2, 4, 6, 8, 10, 12)
        AlertDialog(
            onDismissRequest = { showCrossfadeDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Fundido cruzado", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    choices.forEach { sec ->
                        val selected = settings.crossfadeSeconds == sec
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectCrossfade(sec)
                                    showCrossfadeDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    onSelectCrossfade(sec)
                                    showCrossfadeDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = colors.accentBright,
                                    unselectedColor = colors.textSecondary,
                                ),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (sec == 0) "Desactivado" else "$sec segundos",
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCrossfadeDialog = false }) {
                    Text("Cerrar", color = colors.accentBright)
                }
            },
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            containerColor = colors.surfaceElevated,
            title = {
                Text("¿Restablecer ajustes?", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Se restaurarán el motor de bajo, el ecualizador de 31 bandas, los efectos espaciales y las preferencias de seguridad.",
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetAllSettings()
                        showResetConfirmDialog = false
                    },
                ) {
                    Text("RESTABLECER", color = colors.accentBright, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            },
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            containerColor = colors.surfaceElevated,
            title = {
                Text("Términos y privacidad", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• Uso de datos locales para mejorar tu experiencia musical.",
                        color = colors.textSecondary,
                        fontSize = 13.5.sp,
                    )
                    Text(
                        "• Procesamos información conforme a nuestra política de privacidad.",
                        color = colors.textSecondary,
                        fontSize = 13.5.sp,
                    )
                    Text(
                        "• RETUMBÓN RD reproduce únicamente archivos locales guardados en tu teléfono.",
                        color = colors.textSecondary,
                        fontSize = 13.5.sp,
                    )
                    Text(
                        "• Edad mínima requerida: 13 años.",
                        color = colors.textSecondary,
                        fontSize = 13.5.sp,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text("Aceptar", color = colors.accentBright, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showTermsDialog = false
                        onWithdrawConsent()
                    },
                ) {
                    Text("Retirar consentimiento", color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun SettingsRedSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    onRowClick: (() -> Unit)? = null,
) {
    val colors = LocalRetumberoColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable {
                if (onRowClick != null) onRowClick() else onCheckedChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = colors.accentBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.accentBright,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = Color(0xFF26262F),
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        thickness = 0.7.dp,
        color = Color(0xFF202028),
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}
