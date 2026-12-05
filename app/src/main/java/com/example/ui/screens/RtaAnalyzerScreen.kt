package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.RtaMeasurementState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Pantalla 38 (PDF p.40): ANALIZADOR RTA DEL EQUIPO (31 bandas en vivo + 3 consejos).
 */
@Composable
fun RtaAnalyzerScreen(
    rtaState: RtaMeasurementState,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onApplySuggestion: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalRetumberoColors.current
    var micDenied by remember { mutableStateOf(false) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        micDenied = !granted
        if (granted) onStartListening()
    }

    DisposableEffect(Unit) {
        onDispose { onStopListening() }
    }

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
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("rta_back_button"),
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
                            text = "Analizador RTA del equipo",
                            color = colors.textPrimary,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                        )
                    }
                }
                Text(
                    text = rtaState.peakDbLabel,
                    color = colors.accentBright,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
            }

            // Lienzo RTA de 31 bandas (naranja + verde + curva blanca de referencia)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(cardShape)
                    .background(Color(0xFF0A0A0D))
                    .border(
                        1.dp,
                        if (rtaState.isListening) colors.accent else colors.border,
                        cardShape,
                    )
                    .padding(10.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Rejilla
                    for (g in 1..4) {
                        val y = h * g / 5f
                        drawLine(Color(0xFF1E1E24), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    }

                    val bars = rtaState.spectrum31
                    val count = bars.size.coerceAtLeast(1)
                    val slotW = w / count
                    val barW = (slotW * 0.68f).coerceAtLeast(3f)

                    val refPath = Path()
                    bars.forEachIndexed { idx, value ->
                        val mag = value.coerceIn(0.03f, 1f)
                        val barH = h * mag
                        val left = idx * slotW + (slotW - barW) / 2f
                        val top = h - barH
                        val barBrush = Brush.verticalGradient(
                            colors = listOf(
                                colors.accentBright,
                                colors.accent,
                                Color(0xFF22C55E),
                            ),
                            startY = 0f,
                            endY = h,
                        )
                        drawRoundRect(
                            brush = barBrush,
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(3f, 3f),
                        )

                        // Curva blanca de referencia sugerida
                        val cx = left + barW / 2f
                        val refNorm = when {
                            idx <= 7 -> 0.64f
                            idx in 18..25 -> 0.56f
                            else -> 0.52f
                        }
                        val ry = h * (1f - refNorm)
                        if (idx == 0) refPath.moveTo(cx, ry) else refPath.lineTo(cx, ry)
                    }

                    drawPath(
                        path = refPath,
                        color = Color.White.copy(alpha = 0.85f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("20 Hz", color = colors.textMuted, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp)
                Text("160 Hz", color = colors.textMuted, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp)
                Text("1 kHz", color = colors.textMuted, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp)
                Text("6.3 kHz", color = colors.textMuted, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp)
                Text("16 kHz", color = colors.textMuted, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Botón Escuchar / Detener
            Button(
                onClick = {
                    if (rtaState.isListening) {
                        onStopListening()
                    } else {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) onStartListening()
                        else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (rtaState.isListening) Color(0xFFDC2626) else colors.accent,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("rta_toggle_button"),
            ) {
                Icon(
                    imageVector = if (rtaState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = Color.White,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (rtaState.isListening) "DETENER ANALIZADOR" else "ESCUCHAR SONIDO DEL EQUIPO",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }

            if (micDenied) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Se necesita permiso de micrófono para analizar el sonido del espacio.",
                    color = Color(0xFFFF453A),
                    fontSize = 12.sp,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "CONSEJOS DE AJUSTE (MÁX. 3)",
                color = colors.textSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (rtaState.advice.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(colors.surface)
                        .border(1.dp, colors.border.copy(alpha = 0.6f), cardShape)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = colors.accentBright)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Pon música en tu equipo y toca «Escuchar sonido del equipo» para detectar picos o huecos.",
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rtaState.advice.take(3).forEach { tip ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, null, tint = colors.accentBright, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(tip.message, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            if (rtaState.suggestedProGains.size == 31) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onApplySuggestion,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("rta_apply_eq_button"),
                ) {
                    Text(
                        text = "APLICAR AL ECUALIZADOR PRO (31 BANDAS)",
                        color = colors.accentBright,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.45f), cardShape)
                    .padding(12.dp),
            ) {
                Icon(Icons.Rounded.Info, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Medición orientativa con el micrófono del teléfono: refleja la respuesta del salón donde te encuentres y no sustituye un micrófono de medición calibrado.",
                    color = colors.textSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
