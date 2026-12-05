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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Pantalla 2 (PDF pág. 4): TÉRMINOS Y CONDICIONES.
 * Se muestra únicamente en el primer inicio antes de configurar la app y entrar a la Biblioteca.
 * Sin reproductor ni controles de música visibles.
 */
@Composable
fun TermsConditionsScreen(
    onAcceptAndContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    var acceptedChecked by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("terms_conditions_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "RETUMBÓN RD",
                tint = colors.accentBright,
                modifier = Modifier.size(30.dp),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "TÉRMINOS Y\nCONDICIONES",
                color = Color.White,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                textAlign = TextAlign.Center,
                letterSpacing = 0.6.sp,
            )

            Spacer(modifier = Modifier.height(22.dp))

            val cardShape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(Color(0xFF121216))
                    .border(1.dp, Color(0xFF24242C), cardShape)
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Al usar esta aplicación aceptas:",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                TermsBulletItem("Uso de datos locales para mejorar tu experiencia musical")
                TermsBulletItem("Procesamos información conforme a nuestra política de privacidad")
                TermsBulletItem("Puedes retirar tu consentimiento en cualquier momento desde Ajustes")
                TermsBulletItem("Edad mínima requerida: 13 años")
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .testTag("terms_accept_checkbox_row")
                    .clickable { acceptedChecked = !acceptedChecked }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = acceptedChecked,
                    onCheckedChange = { acceptedChecked = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.accentBright,
                        uncheckedColor = Color(0xFF5A5A64),
                        checkmarkColor = Color.White,
                    ),
                    modifier = Modifier.testTag("terms_accept_checkbox"),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Acepto los términos y la política de privacidad",
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onAcceptAndContinue,
                enabled = acceptedChecked,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFF2B1214),
                    disabledContentColor = Color(0xFF7B5B5E),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("terms_continue_button"),
            ) {
                Text(
                    text = "ACEPTAR Y CONTINUAR",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    letterSpacing = 0.8.sp,
                )
            }
        }
    }
}

@Composable
private fun TermsBulletItem(text: String) {
    val colors = LocalRetumberoColors.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            text = "•",
            color = colors.accentBright,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            modifier = Modifier.padding(end = 8.dp),
        )
        Text(
            text = text,
            color = colors.textSecondary,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            modifier = Modifier.weight(1f),
        )
    }
}
