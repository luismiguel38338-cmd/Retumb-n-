package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.PrimaryActionGlowButton
import com.example.ui.components.RetumberoSurfaceCard
import com.example.ui.components.RetumberoSwitch
import com.example.ui.components.StaggeredEntranceBox
import com.example.ui.components.retumberoInteractive
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoHaptics
import com.example.ui.theme.ObsidianHeroScreenGradient
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Pantalla 3: PANEL DE CONFIGURACIÓN INICIAL («CONFIGURA TU APP — Solo la primera vez»).
 */
@Composable
fun InitialSetupScreen(
    hasAudioPermission: Boolean,
    initialBassEngineEnabled: Boolean,
    initialSafeVolume90Enabled: Boolean,
    initialSpeakerProtectionEnabled: Boolean,
    initialAutoCoverArtEnabled: Boolean,
    onRequestAudioPermission: () -> Unit,
    onStartListening: (
        bassEngineEnabled: Boolean,
        safeVolume90Enabled: Boolean,
        speakerProtectionEnabled: Boolean,
        autoCoverArtEnabled: Boolean,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    var bassEnabled by rememberSaveable { mutableStateOf(initialBassEngineEnabled) }
    var safeVolume90 by rememberSaveable { mutableStateOf(initialSafeVolume90Enabled) }
    var speakerProtection by rememberSaveable { mutableStateOf(initialSpeakerProtectionEnabled) }
    var autoCoverArt by rememberSaveable { mutableStateOf(initialAutoCoverArtEnabled) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianHeroScreenGradient)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("initial_setup_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            StaggeredEntranceBox(index = 0) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "CONFIGURA TU APP",
                        color = Color.White,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        letterSpacing = 0.7.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Solo la primera vez",
                        color = colors.textSecondary,
                        fontSize = 13.5.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            StaggeredEntranceBox(index = 1) {
                RetumberoSurfaceCard(
                    highlighted = hasAudioPermission,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    InitialSetupSwitchRow(
                        title = "Permitir acceso a mi música",
                        checked = hasAudioPermission,
                        onCheckedChange = {
                            if (!hasAudioPermission) {
                                onRequestAudioPermission()
                            }
                        },
                        testTag = "setup_permission_switch",
                    )
                    InitialSetupDivider()

                    InitialSetupSwitchRow(
                        title = "Motor de bajo activado",
                        checked = bassEnabled,
                        onCheckedChange = { bassEnabled = it },
                        testTag = "setup_bass_engine_switch",
                    )
                    InitialSetupDivider()

                    InitialSetupSwitchRow(
                        title = "Límite de volumen seguro 90%",
                        checked = safeVolume90,
                        onCheckedChange = { safeVolume90 = it },
                        testTag = "setup_safe_volume_switch",
                    )
                    InitialSetupDivider()

                    InitialSetupSwitchRow(
                        title = "Protección de bocinas",
                        checked = speakerProtection,
                        onCheckedChange = { speakerProtection = it },
                        testTag = "setup_speaker_protection_switch",
                    )
                    InitialSetupDivider()

                    InitialSetupSwitchRow(
                        title = "Buscar portadas automáticamente",
                        checked = autoCoverArt,
                        onCheckedChange = { autoCoverArt = it },
                        testTag = "setup_auto_covers_switch",
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            StaggeredEntranceBox(index = 2) {
                PrimaryActionGlowButton(
                    onClick = {
                        onStartListening(
                            bassEnabled,
                            safeVolume90,
                            speakerProtection,
                            autoCoverArt,
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("setup_start_listening_button"),
                ) {
                    Text(
                        text = "EMPEZAR A ESCUCHAR",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun InitialSetupSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val haptics = LocalRetumberoHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .retumberoInteractive(
                cornerRadius = 12.dp,
                pressedScale = 0.99f,
                enableGlowOnHold = false,
                hapticOnClick = false,
                onClick = {
                    haptics.toggle()
                    onCheckedChange(!checked)
                },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 20.sp,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(10.dp))
        RetumberoSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun InitialSetupDivider() {
    HorizontalDivider(
        thickness = 0.7.dp,
        color = Color(0xFF22222A),
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}
