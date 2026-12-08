package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.RetumberoAudioProcessor.AudioEngineDevTelemetry
import com.example.model.AppSettings
import com.example.model.AudioBufferMode
import com.example.ui.components.RetumberoSurfaceCard
import com.example.ui.components.RetumberoSwitch
import com.example.ui.components.StaggeredEntranceBox
import com.example.ui.components.formatSleepRemaining
import com.example.ui.components.retumberoInteractive
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoHaptics
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.retumberoScreenBackgroundBrush
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pantalla 7: AJUSTES.
 * Tarjeta principal de audio/DSP/seguridad (incluyendo Volumen parejo y Temporizador 15–90 min),
 * Apariencia (estilo minimalista + fondo personalizado sin permisos extra),
 * Botón Actualizar en cabecera, y Opciones de Desarrollador sincronizadas con Android.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    bassEngineEnabled: Boolean,
    sleepRemainingSec: Int,
    devTelemetry: AudioEngineDevTelemetry = AudioEngineDevTelemetry(),
    trackCount: Int = 0,
    onToggleBassEngine: (Boolean) -> Unit,
    onToggleSpeakerProtection: (Boolean) -> Unit,
    onSafeVolumeLimitChange: (Int) -> Unit,
    onToggleSmoothEq: (Boolean) -> Unit,
    onToggleEvenVolume: (Boolean) -> Unit = {},
    onOpenEvenVolume: () -> Unit = {},
    onSelectCrossfade: (Int) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
    onSelectSleepTimer: (Int) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleHapticFeedback: (Boolean) -> Unit,
    onToggleMinimalistStyle: (Boolean) -> Unit = {},
    onPickCustomBackground: (Context, Uri, (Boolean) -> Unit) -> Unit = { _, _, _ -> },
    onBackgroundOpacityChange: (Float) -> Unit = {},
    onClearCustomBackground: (Context) -> Unit = {},
    onTogglePreferFloat32: (Boolean) -> Unit = {},
    onSelectAudioBufferMode: (AudioBufferMode) -> Unit = {},
    onToggleShowDevHud: (Boolean) -> Unit = {},
    onTogglePlayPauseFade: (Boolean) -> Unit = {},
    onRefreshUpdateClick: () -> String = { "" },
    onResetAllSettings: () -> Unit,
    onWithdrawConsent: () -> Unit,
    onRedoInitialSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val haptics = LocalRetumberoHaptics.current
    val context = LocalContext.current

    var showCrossfadeDialog by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateSummaryText by remember { mutableStateOf<String?>(null) }

    val backgroundPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                onPickCustomBackground(context, uri) { _ -> }
            }
        },
    )

    val systemDevEnabled = remember(context) {
        runCatching {
            AndroidSettings.Global.getInt(
                context.contentResolver,
                AndroidSettings.Global.DEVELOPMENT_SETTINGS_ENABLED,
                0,
            ) == 1
        }.getOrDefault(false)
    }

    val systemAnimScale = remember(context) {
        runCatching {
            AndroidSettings.Global.getFloat(
                context.contentResolver,
                AndroidSettings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(retumberoScreenBackgroundBrush())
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
            Spacer(modifier = Modifier.height(14.dp))

            StaggeredEntranceBox(index = 0) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "AJUSTES",
                        color = Color.White,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        letterSpacing = 1.sp,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .clip(RoundedCornerShape(50))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .retumberoInteractive(
                                cornerRadius = 50.dp,
                                pressedScale = 0.95f,
                                onClick = {
                                    updateSummaryText = onRefreshUpdateClick().ifBlank {
                                        "Motor DSP sincronizado · $trackCount canciones locales"
                                    }
                                    showUpdateDialog = true
                                },
                            )
                            .testTag("settings_update_button")
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = "Actualizar",
                            tint = colors.accentBright,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Actualizar",
                            color = colors.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tarjeta 1: Audio, DSP y Seguridad
            StaggeredEntranceBox(index = 1) {
                RetumberoSurfaceCard(
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxWidth(),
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

                    SettingsRedSwitchRow(
                        title = "Volumen parejo",
                        subtitle = if (settings.evenVolumeEnabled) {
                            "Nivelado automático activo · Toca para analizar"
                        } else {
                            "Toca para analizar canciones y nivelar volumen"
                        },
                        checked = settings.evenVolumeEnabled,
                        onCheckedChange = onToggleEvenVolume,
                        onRowClick = onOpenEvenVolume,
                        testTag = "settings_even_volume_switch",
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
                        else -> "15 · 30 · 45 · 60 · 90 min"
                    }
                    SettingsRedSwitchRow(
                        title = "Temporizador",
                        subtitle = timerSubtitle,
                        checked = timerOn,
                        onCheckedChange = { enabled ->
                            onSelectSleepTimer(if (enabled) 30 else 0)
                        },
                        onRowClick = { showTimerDialog = true },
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
                            .retumberoInteractive(
                                cornerRadius = 14.dp,
                                pressedScale = 0.99f,
                                onClick = { showResetConfirmDialog = true },
                            )
                            .testTag("settings_reset_button")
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
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tarjeta 2: Apariencia (Minimalismo + Fondo de pantalla personalizado)
            StaggeredEntranceBox(index = 2) {
                val hasCustomBg = !settings.customBackgroundPath.isNullOrBlank()
                RetumberoSurfaceCard(
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SettingsRedSwitchRow(
                        title = "Estilo minimalista",
                        subtitle = "Tarjetas limpias sin brillos ni sombras pesadas",
                        checked = settings.minimalistStyle,
                        onCheckedChange = onToggleMinimalistStyle,
                        testTag = "settings_minimalist_switch",
                    )
                    SettingsRowDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .retumberoInteractive(
                                cornerRadius = 14.dp,
                                pressedScale = 0.99f,
                                onClick = {
                                    backgroundPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            )
                            .testTag("settings_pick_background_button")
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = colors.accentBright,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Fondo de pantalla personalizado",
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = if (hasCustomBg) "Imagen activa · Toca para cambiar" else "Elige una foto de tu galería",
                                color = if (hasCustomBg) colors.accentBright else colors.textSecondary,
                                fontSize = 12.sp,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textSecondary,
                        )
                    }

                    if (hasCustomBg) {
                        SettingsRowDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Visibilidad del fondo",
                                    color = colors.textSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "${(settings.customBackgroundOpacity * 100f).roundToInt()}%",
                                    color = colors.accentBright,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                )
                            }
                            Slider(
                                value = settings.customBackgroundOpacity,
                                onValueChange = onBackgroundOpacityChange,
                                valueRange = 0.10f..0.55f,
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.accentBright,
                                    activeTrackColor = colors.accent,
                                    inactiveTrackColor = colors.surfaceElevated,
                                ),
                                modifier = Modifier.testTag("settings_background_opacity_slider"),
                            )
                            OutlinedButton(
                                onClick = {
                                    haptics.tap()
                                    onClearCustomBackground(context)
                                },
                                border = BorderStroke(1.dp, colors.border),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_clear_background_button"),
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Quitar fondo personalizado", color = colors.textPrimary, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tarjeta 3: Opciones de Desarrollador (motor 32-bit, búfer, HUD DSP y vínculo con Android)
            StaggeredEntranceBox(index = 3) {
                RetumberoSurfaceCard(
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = null,
                                tint = colors.accentBright,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Opciones de desarrollador",
                                color = Color.White,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (systemDevEnabled) colors.accent.copy(alpha = 0.22f) else colors.surfaceElevated
                                )
                                .border(
                                    1.dp,
                                    if (systemDevEnabled) colors.accentBright else colors.border,
                                    RoundedCornerShape(50),
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = if (systemDevEnabled) "Android ON" else "Android OFF",
                                color = if (systemDevEnabled) colors.accentBright else colors.textSecondary,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            )
                        }
                    }

                    // Telemetría viva de audio para desarrolladores
                    val peakStr = String.format(Locale.US, "%.1f", devTelemetry.peakDbfs)
                    val grStr = String.format(Locale.US, "%.1f", devTelemetry.limiterGrDb)
                    val hdStr = String.format(Locale.US, "%.1f", devTelemetry.headroomDb)
                    Text(
                        text = "${devTelemetry.encodingLabel} · ${devTelemetry.sampleRateHz} Hz · HD $hdStr dB · GR $grStr dB · Pico $peakStr dBFS · Anim ${systemAnimScale}x",
                        color = colors.textSecondary,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp),
                    )
                    SettingsRowDivider()

                    SettingsRedSwitchRow(
                        title = "Salida audio PCM 32-bit Float",
                        subtitle = "Mayor precisión y rango dinámico interno en Media3",
                        checked = settings.preferFloat32Pcm,
                        onCheckedChange = onTogglePreferFloat32,
                        testTag = "settings_dev_float32_switch",
                    )
                    SettingsRowDivider()

                    SettingsRedSwitchRow(
                        title = "Rampa Play/Pausa sin chasquidos",
                        subtitle = "Atenuación rápida de 35 ms al pausar, reanudar o buscar",
                        checked = settings.playPauseFadeEnabled,
                        onCheckedChange = onTogglePlayPauseFade,
                        testTag = "settings_dev_fade_switch",
                    )
                    SettingsRowDivider()

                    SettingsRedSwitchRow(
                        title = "HUD de telemetría DSP en vivo",
                        subtitle = "Muestra formato PCM, headroom y limitador en pantalla",
                        checked = settings.showDevAudioHud,
                        onCheckedChange = onToggleShowDevHud,
                        testTag = "settings_dev_hud_switch",
                    )
                    SettingsRowDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Tune, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tamaño de búfer de audio",
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AudioBufferMode.entries.forEach { mode ->
                                val selected = settings.audioBufferMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) colors.accent else colors.surfaceElevated)
                                        .border(
                                            1.dp,
                                            if (selected) colors.accentBright else colors.border,
                                            RoundedCornerShape(10.dp),
                                        )
                                        .retumberoInteractive(
                                            cornerRadius = 10.dp,
                                            pressedScale = 0.96f,
                                            onClick = { onSelectAudioBufferMode(mode) },
                                        )
                                        .testTag("settings_buffer_${mode.name}")
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = when (mode) {
                                            AudioBufferMode.LOW_LATENCY -> "Baja lat."
                                            AudioBufferMode.STANDARD -> "Estándar"
                                            AudioBufferMode.HIGH_STABILITY -> "Sin cortes"
                                        },
                                        color = if (selected) Color.White else colors.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    SettingsRowDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .retumberoInteractive(
                                cornerRadius = 14.dp,
                                pressedScale = 0.99f,
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(AndroidSettings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }.onFailure {
                                        runCatching {
                                            context.startActivity(
                                                Intent(AndroidSettings.ACTION_SETTINGS)
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                },
                            )
                            .testTag("settings_open_android_dev_button")
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Abrir opciones de desarrollador de Android",
                            color = colors.textPrimary,
                            fontSize = 13.5.sp,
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
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tarjeta 4: Hápticos, términos y configuración inicial
            StaggeredEntranceBox(index = 4) {
                RetumberoSurfaceCard(
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SettingsRedSwitchRow(
                        title = "Vibración táctil",
                        subtitle = "Respuesta sutil al tocar controles y perillas",
                        checked = settings.hapticFeedbackEnabled,
                        onCheckedChange = onToggleHapticFeedback,
                        testTag = "settings_haptic_feedback_switch",
                    )
                    SettingsRowDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .retumberoInteractive(
                                cornerRadius = 14.dp,
                                pressedScale = 0.99f,
                                onClick = { showTermsDialog = true },
                            )
                            .testTag("settings_view_terms_button")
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
                            .retumberoInteractive(
                                cornerRadius = 14.dp,
                                pressedScale = 0.99f,
                                onClick = onRedoInitialSetup,
                            )
                            .testTag("settings_redo_initial_setup_button")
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
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }

    if (showTimerDialog) {
        val choices = listOf(0, 15, 30, 45, 60, 90)
        AlertDialog(
            onDismissRequest = { showTimerDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Temporizador", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    choices.forEach { mins ->
                        val selected = (sleepRemainingSec <= 0 && mins == 0) ||
                            (sleepRemainingSec > 0 && settings.sleepTimerMinutes == mins)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .retumberoInteractive(
                                    cornerRadius = 10.dp,
                                    pressedScale = 0.985f,
                                    onClick = {
                                        onSelectSleepTimer(mins)
                                        showTimerDialog = false
                                    },
                                )
                                .testTag("settings_timer_option_$mins")
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    haptics.tap()
                                    onSelectSleepTimer(mins)
                                    showTimerDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = colors.accentBright,
                                    unselectedColor = colors.textSecondary,
                                ),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (mins == 0) "Desactivado" else "$mins minutos",
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            showTimerDialog = false
                            onOpenSleepTimer()
                        },
                        border = BorderStroke(1.dp, colors.accent),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Opciones avanzadas (fin de canción)", color = colors.accentBright, fontSize = 12.5.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimerDialog = false }) {
                    Text("Cerrar", color = colors.textSecondary)
                }
            },
        )
    }

    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            containerColor = colors.surfaceElevated,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Refresh, null, tint = colors.accentBright, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Estado y actualización", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "RETUMBÓN RD · Versión 1.0 (LM Produce)",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = updateSummaryText ?: "Biblioteca local y cadena DSP de 32 bits actualizadas.",
                        color = colors.accentBright,
                        fontSize = 13.sp,
                    )
                    Text(
                        text = "Motor 32-bit Float activo · Techo limitador -0.3 dB · Sin cortes en segundo plano.",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpdateDialog = false
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.lmproduce.retumbonrd"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }.onFailure {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://play.google.com/store/apps/details?id=com.lmproduce.retumbonrd"),
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                ) {
                    Text("Ver en Play Store", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) {
                    Text("Listo", color = colors.textSecondary)
                }
            },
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
                                .retumberoInteractive(
                                    cornerRadius = 10.dp,
                                    pressedScale = 0.985f,
                                    onClick = {
                                        onSelectCrossfade(sec)
                                        showCrossfadeDialog = false
                                    },
                                )
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    haptics.tap()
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
                        haptics.success()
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
    val haptics = LocalRetumberoHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .retumberoInteractive(
                cornerRadius = 14.dp,
                pressedScale = 0.99f,
                enableGlowOnHold = false,
                hapticOnClick = false,
                onClick = {
                    if (onRowClick != null) {
                        haptics.tap()
                        onRowClick()
                    } else {
                        haptics.toggle()
                        onCheckedChange(!checked)
                    }
                },
            )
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
        RetumberoSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        thickness = 0.7.dp,
        color = Color(0xFF22222A),
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}
