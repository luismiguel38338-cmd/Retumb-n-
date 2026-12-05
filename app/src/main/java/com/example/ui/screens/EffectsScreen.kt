package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackUiState
import com.example.model.SoundEffectsState
import com.example.ui.components.BottomNavTab
import com.example.ui.components.DspCompactMiniPlayer
import com.example.ui.components.DspRackSwitcher
import com.example.ui.components.DspRackTab
import com.example.ui.components.RetumberoBottomBar
import com.example.ui.components.RotaryKnob
import com.example.ui.navigation.RetumberoRoute
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt

/**
 * Pantalla 6 (PDF pág. 8): EFECTOS ESPACIALES.
 * - Barra superior: «<- DSP RACK» a la izquierda y «SALIDA» en rojo a la derecha
 * - Título grande «EFECTOS ESPACIALES» + subtítulo «Reverb y sala de concierto»
 * - Tarjeta 1: REFUERZO DE BAJO / REVERB (14 MS PRE-DELAY · 4 COMB + 2 ALL-PASS), interruptor rojo + perilla de cantidad
 * - Tarjeta 2: MEJORADOR / EXPANSOR ESTÉREO (35 MS PRE-DELAY · RT60 1.5–2 S), interruptor rojo + perilla de cantidad
 * - Mini reproductor inferior + barra de 5 pestañas fijas
 */
@Composable
fun EffectsScreen(
    fxState: SoundEffectsState,
    eqMasterEnabled: Boolean,
    playbackState: PlaybackUiState,
    isFavorite: Boolean,
    onBackToDspRack: () -> Unit,
    onOpenOutputRoute: () -> Unit,
    onToggleBassReverb: (Boolean) -> Unit,
    onBassReverbAmountChange: (Int) -> Unit,
    onToggleStereoExpander: (Boolean) -> Unit,
    onStereoExpanderAmountChange: (Int) -> Unit,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenPlayer: () -> Unit,
    onSelectDspRoute: (RetumberoRoute) -> Unit,
    onNavigateTab: (RetumberoRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current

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
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Barra superior: <- DSP RACK   ...   SALIDA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .testTag("effects_back_dsp_rack")
                        .clickable(onClick = onBackToDspRack)
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver a DSP Rack",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DSP RACK",
                        color = colors.textPrimary,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 0.8.sp,
                    )
                }

                Text(
                    text = "SALIDA",
                    color = colors.accentBright,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    letterSpacing = 1.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .testTag("effects_output_button")
                        .clickable(onClick = onOpenOutputRoute)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            DspRackSwitcher(
                activeTab = DspRackTab.ESPACIAL,
                onSelectRoute = onSelectDspRoute,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "EFECTOS ESPACIALES",
                color = Color.White,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 25.sp,
                letterSpacing = 0.4.sp,
            )
            Text(
                text = if (eqMasterEnabled) {
                    "Reverb y sala de concierto"
                } else {
                    "Reverb y sala de concierto (EQ general apagado)"
                },
                color = colors.textSecondary,
                fontSize = 13.sp,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Tarjeta 1: REFUERZO DE BAJO / REVERB (Schroeder 14 ms · 4 comb + 2 all-pass)
            SpatialEffectCard(
                title = "REFUERZO DE BAJO /\nREVERB",
                techSubtitle = "14 MS PRE-DELAY · 4 COMB + 2 ALL-PASS",
                enabled = fxState.bassReverbEnabled,
                amountPercent = fxState.bassReverbAmountPercent,
                onToggle = onToggleBassReverb,
                onAmountChange = onBassReverbAmountChange,
                knobDescription = "Perilla cantidad de reverb de bajo",
                switchTag = "effects_bass_reverb_switch",
                knobTag = "effects_bass_reverb_knob",
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Tarjeta 2: MEJORADOR / EXPANSOR ESTÉREO (35 ms · RT60 1.5–2 s)
            SpatialEffectCard(
                title = "MEJORADOR / EXPANSOR\nESTÉREO",
                techSubtitle = "35 MS PRE-DELAY · RT60 1.5–2 S",
                enabled = fxState.stereoExpanderEnabled,
                amountPercent = fxState.stereoExpanderAmountPercent,
                onToggle = onToggleStereoExpander,
                onAmountChange = onStereoExpanderAmountChange,
                knobDescription = "Perilla cantidad de expansor estéreo",
                switchTag = "effects_stereo_expander_switch",
                knobTag = "effects_stereo_expander_knob",
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        DspCompactMiniPlayer(
            playbackState = playbackState,
            isFavorite = isFavorite,
            onPlayPauseClick = onPlayPauseClick,
            onPreviousClick = onPreviousClick,
            onNextClick = onNextClick,
            onToggleFavorite = onToggleFavorite,
            onBarClick = onOpenPlayer,
            showPreviousAndLabel = false,
            modifier = Modifier.widthIn(max = 620.dp),
        )

        RetumberoBottomBar(
            currentTab = BottomNavTab.DSP,
            onTabSelected = onNavigateTab,
        )
    }
}

@Composable
private fun SpatialEffectCard(
    title: String,
    techSubtitle: String,
    enabled: Boolean,
    amountPercent: Int,
    onToggle: (Boolean) -> Unit,
    onAmountChange: (Int) -> Unit,
    knobDescription: String,
    switchTag: String,
    knobTag: String,
) {
    val colors = LocalRetumberoColors.current
    val cardShape = RoundedCornerShape(18.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Color(0xFF121216))
            .border(
                width = 1.dp,
                color = if (enabled && amountPercent > 0) colors.accent.copy(alpha = 0.55f) else Color(0xFF26262F),
                shape = cardShape,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = title,
                color = Color.White,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
                lineHeight = 20.sp,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            )
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = colors.accentBright,
                    uncheckedThumbColor = colors.textSecondary,
                    uncheckedTrackColor = Color(0xFF23232B),
                ),
                modifier = Modifier.testTag(switchTag),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = techSubtitle,
            color = colors.textSecondary,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            letterSpacing = 0.6.sp,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column {
                Text(
                    text = if (enabled) "ACTIVO" else "APAGADO",
                    color = if (enabled) colors.accentBright else colors.textMuted,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = "Cantidad de efecto",
                    color = colors.textMuted,
                    fontSize = 11.5.sp,
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RotaryKnob(
                    value = amountPercent / 100f,
                    onValueChange = { frac ->
                        onAmountChange((frac * 100f).roundToInt().coerceIn(0, 100))
                    },
                    description = knobDescription,
                    size = 74.dp,
                    ringThickness = 4.5.dp,
                    showTickDots = false,
                    modifier = Modifier.testTag(knobTag),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$amountPercent%",
                    color = if (enabled) colors.accentBright else colors.textMuted,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}
