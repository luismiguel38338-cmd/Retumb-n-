package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EqPreset
import com.example.model.StereoSourceMode
import com.example.model.Track
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors

/**
 * Panel realista de radio de carro nocturno (Pantalla 1 — INICIO, guía PDF pág. 3):
 * - Metal cepillado oscuro con 4 tornillos en las esquinas
 * - Izquierda: Pantalla LED de matriz de puntos ámbar con título y "TELÉFONO · MP3"
 * - Derecha: Perilla cromada giratoria de volumen con aro rojo-naranja encendido
 * - Fila inferior: 6 botones metálicos con micro-LED rojo (BASS, EQ, USB, SRC, BAND, MODE)
 */
@Composable
fun CarStereoPanel(
    currentTrack: Track?,
    positionMs: Long,
    volumeFraction: Float,
    bassBoostActive: Boolean,
    eqEnabled: Boolean,
    proModeActive: Boolean,
    retumbeActive: Boolean,
    activePreset: EqPreset,
    sourceMode: StereoSourceMode,
    statusFlash: String?,
    onVolumeChange: (Float) -> Unit,
    onBassClick: () -> Unit,
    onEqClick: () -> Unit,
    onUsbClick: () -> Unit,
    onSrcClick: () -> Unit,
    onBandClick: () -> Unit,
    onModeClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onDisplayClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val outerShape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF282830),
                        Color(0xFF17171C),
                        Color(0xFF0E0E12),
                    )
                )
            )
            .border(1.3.dp, Color(0xFF3E3E4A), outerShape),
    ) {
        // Textura metálica cepillada sutil y 4 tornillos de chasis
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            var lineY = 3.dp.toPx()
            while (lineY < h) {
                drawLine(
                    color = Color.White.copy(alpha = 0.018f),
                    start = Offset(0f, lineY),
                    end = Offset(w, lineY),
                    strokeWidth = 1f,
                )
                lineY += 3.5.dp.toPx()
            }

            val r = 4.2.dp.toPx()
            val inset = 9.dp.toPx()
            val screws = listOf(
                Offset(inset, inset),
                Offset(w - inset, inset),
                Offset(inset, h - inset),
                Offset(w - inset, h - inset),
            )
            screws.forEach { c ->
                drawCircle(color = Color(0xFF0A0A0D), radius = r + 1.2f, center = c)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF5D5D6A), Color(0xFF222229)),
                        center = Offset(c.x - 1.5f, c.y - 1.5f),
                        radius = r * 1.4f,
                    ),
                    radius = r,
                    center = c,
                )
                drawLine(
                    color = Color(0xFF111116),
                    start = Offset(c.x - r * 0.55f, c.y - r * 0.35f),
                    end = Offset(c.x + r * 0.55f, c.y + r * 0.35f),
                    strokeWidth = 1.4f,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            // Barra superior del bisel con tiempo, pistas rápidas y nivel de volumen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDurationMs(positionMs),
                    color = Color(0xFF9E9EA9),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.5.sp,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .retumberoInteractive(cornerRadius = 6.dp, onClick = onPreviousClick)
                            .testTag("stereo_btn_prev")
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FastRewind,
                            contentDescription = "Pista anterior",
                            tint = Color(0xFFD0D0DC),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = "VOL ${(volumeFraction * 100).toInt()}% • ${activePreset.label.uppercase()}",
                        color = colors.accent.copy(alpha = 0.9f),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .retumberoInteractive(cornerRadius = 6.dp, onClick = onNextClick)
                            .testTag("stereo_btn_next")
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = "Siguiente pista",
                            tint = Color(0xFFD0D0DC),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Carátula principal: Pantalla Dot-Matrix a la IZQUIERDA + Perilla grande a la DERECHA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val displayShape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(86.dp)
                        .clip(displayShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0A0604),
                                    Color(0xFF1A0B06),
                                    Color(0xFF090504),
                                )
                            )
                        )
                        .border(1.2.dp, Color(0xFF392B25), displayShape)
                        .clickable(onClick = onDisplayClick)
                        .testTag("car_stereo_dot_matrix")
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 4.5.dp.toPx()
                        var y = 2f
                        while (y < size.height) {
                            var x = 2f
                            while (x < size.width) {
                                drawCircle(
                                    color = Color(0xFFFF6D1F).copy(alpha = 0.08f),
                                    radius = 1.0f,
                                    center = Offset(x, y),
                                )
                                x += step
                            }
                            y += step
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val topLine = statusFlash ?: if (currentTrack != null) {
                            currentTrack.title.uppercase()
                        } else {
                            "SIN CANCIONES EN TELÉFONO"
                        }
                        Text(
                            text = topLine,
                            color = Color(0xFFFF8F2B),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            letterSpacing = 0.8.sp,
                        )

                        val sourceLine = if (currentTrack != null && sourceMode == StereoSourceMode.PHONE_MP3) {
                            "${currentTrack.artist.uppercase()} · TELÉFONO · ${currentTrack.formatLabel}"
                        } else {
                            sourceMode.displayLabel
                        }
                        Text(
                            text = sourceLine,
                            color = Color(0xFFFF6D1F).copy(alpha = 0.92f),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            letterSpacing = 0.7.sp,
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LedTag("BASS", active = bassBoostActive, accent = colors.ledGlow)
                            LedTag("EQ", active = eqEnabled, accent = colors.ledGlow)
                            LedTag(if (proModeActive) "PRO31" else "10B", active = proModeActive, accent = colors.ledGlow)
                            LedTag("RETUMBE", active = retumbeActive, accent = colors.accentBright)
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Perilla cromada grande con aro luminoso naranja-rojo a la DERECHA
                RotaryKnob(
                    value = volumeFraction,
                    onValueChange = onVolumeChange,
                    description = "Perilla de volumen",
                    size = 88.dp,
                    ringThickness = 5.5.dp,
                    modifier = Modifier.testTag("car_stereo_volume_knob"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 6 botones táctiles metálicos: BASS, EQ, USB, SRC, BAND, MODE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StereoMetalButton(
                    label = "BASS",
                    active = bassBoostActive,
                    onClick = onBassClick,
                    modifier = Modifier.weight(1f).testTag("stereo_btn_bass"),
                )
                StereoMetalButton(
                    label = "EQ",
                    active = eqEnabled,
                    onClick = onEqClick,
                    modifier = Modifier.weight(1f).testTag("stereo_btn_eq"),
                )
                StereoMetalButton(
                    label = "USB",
                    active = false,
                    onClick = onUsbClick,
                    modifier = Modifier.weight(1f).testTag("stereo_btn_usb"),
                )
                StereoMetalButton(
                    label = "SRC",
                    active = sourceMode != StereoSourceMode.PHONE_MP3,
                    onClick = onSrcClick,
                    modifier = Modifier.weight(1f).testTag("stereo_btn_src"),
                )
                StereoMetalButton(
                    label = "BAND",
                    active = proModeActive,
                    onClick = onBandClick,
                    modifier = Modifier.weight(1f).testTag("stereo_btn_band"),
                )
                StereoMetalButton(
                    label = "MODE",
                    active = retumbeActive,
                    onClick = onModeClick,
                    modifier = Modifier.weight(1f).testTag("stereo_btn_mode"),
                )
            }
        }
    }
}

@Composable
private fun LedTag(text: String, active: Boolean, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(4.5.dp)
                .clip(CircleShape)
                .background(if (active) accent else Color(0xFF36211A))
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = text,
            color = if (active) accent else Color(0xFF5D3A2D),
            fontFamily = JetBrainsMonoFamily,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun StereoMetalButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(7.dp)
    Column(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (active) {
                        listOf(Color(0xFF311B14), Color(0xFF1A110E))
                    } else {
                        listOf(Color(0xFF2B2B33), Color(0xFF17171D))
                    }
                )
            )
            .border(
                width = 1.dp,
                color = if (active) colors.accent.copy(alpha = 0.85f) else Color(0xFF393944),
                shape = shape,
            )
            .retumberoInteractive(cornerRadius = 7.dp, pressedScale = 0.95f, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Micro-LED rojo en la parte superior del botón metálico
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (active) colors.accentBright else Color(0xFF3F231E))
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = if (active) colors.accentBright else Color(0xFFD2D2DC),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            maxLines = 1,
        )
    }
}
