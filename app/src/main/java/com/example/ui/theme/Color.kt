package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Paleta oficial RETUMBÓN RD: fondo negro puro y acento rojo profesional
val RetumberoOrange = Color(0xFFE51919)
val RetumberoOrangeBright = Color(0xFFFF3636)
val RetumberoOrangeDeep = Color(0xFF9F0A0A)

val ObsidianBg = Color(0xFF000000)
val ObsidianBgTop = Color(0xFF070709)
val ObsidianBgElevatedTop = Color(0xFF0C080A)
val CharcoalSurface = Color(0xFF121216)
val ElevatedCard = Color(0xFF1A1A20)
val SubtleBorder = Color(0xFF282832)
val CrimsonGlowBorder = Color(0x66FF3636)
val CrimsonAura = Color(0x38E51919)

val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFB6B6C2)
val TextMuted = Color(0xFF888894)

val LedScreenBg = Color(0xFF050507)
val LedAmberGlow = Color(0xFFFF3636)
val LedAmberDim = Color(0xFF3A0C0C)

val ObsidianScreenGradient: Brush = Brush.verticalGradient(
    colors = listOf(
        ObsidianBgTop,
        ObsidianBg,
        Color(0xFF060203),
    ),
)

val ObsidianHeroScreenGradient: Brush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF140507),
        ObsidianBg,
        Color(0xFF050203),
    ),
)

val ObsidianCardGradient: Brush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF18181E),
        Color(0xFF111115),
    ),
)
