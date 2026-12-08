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
import com.example.ui.components.PrimaryActionGlowButton
import com.example.ui.components.RetumberoSurfaceCard
import com.example.ui.components.StaggeredEntranceBox
import com.example.ui.components.retumberoInteractive
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoHaptics
import com.example.ui.theme.ObsidianHeroScreenGradient
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Pantalla 2: TÉRMINOS Y CONDICIONES (solo primer inicio antes de configurar la app).
 */
@Composable
fun TermsConditionsScreen(
    onAcceptAndContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val haptics = LocalRetumberoHaptics.current
    var acceptedChecked by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianHeroScreenGradient)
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
            StaggeredEntranceBox(index = 0) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "RETUMBÓN RD",
                    tint = colors.accentBright,
                    modifier = Modifier.size(32.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            StaggeredEntranceBox(index = 1) {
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
            }

            Spacer(modifier = Modifier.height(22.dp))

            StaggeredEntranceBox(index = 2) {
                RetumberoSurfaceCard(
                    highlighted = acceptedChecked,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Al usar esta aplicación aceptas:",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TermsBulletItem("Uso de datos locales para mejorar tu experiencia musical")
                    Spacer(modifier = Modifier.height(10.dp))
                    TermsBulletItem("Procesamos información conforme a nuestra política de privacidad")
                    Spacer(modifier = Modifier.height(10.dp))
                    TermsBulletItem("Puedes retirar tu consentimiento en cualquier momento desde Ajustes")
                    Spacer(modifier = Modifier.height(10.dp))
                    TermsBulletItem("Edad mínima requerida: 13 años")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            StaggeredEntranceBox(index = 3) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("terms_accept_checkbox_row")
                        .retumberoInteractive(
                            cornerRadius = 14.dp,
                            pressedScale = 0.985f,
                            hapticOnClick = false,
                            onClick = {
                                haptics.toggle()
                                acceptedChecked = !acceptedChecked
                            },
                        )
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = acceptedChecked,
                        onCheckedChange = {
                            haptics.toggle()
                            acceptedChecked = it
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.accentBright,
                            uncheckedColor = Color(0xFF6B6B78),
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
            }

            Spacer(modifier = Modifier.height(18.dp))

            StaggeredEntranceBox(index = 4) {
                PrimaryActionGlowButton(
                    onClick = onAcceptAndContinue,
                    enabled = acceptedChecked,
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
