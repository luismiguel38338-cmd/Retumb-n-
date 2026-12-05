package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class RetumberoColors(
    val background: Color = ObsidianBg,
    val surface: Color = CharcoalSurface,
    val surfaceElevated: Color = ElevatedCard,
    val border: Color = SubtleBorder,
    val accent: Color = RetumberoOrange,
    val accentBright: Color = RetumberoOrangeBright,
    val accentDeep: Color = RetumberoOrangeDeep,
    val textPrimary: Color = TextPrimary,
    val textSecondary: Color = TextSecondary,
    val textMuted: Color = TextMuted,
    val ledBg: Color = LedScreenBg,
    val ledGlow: Color = LedAmberGlow,
)

val LocalRetumberoColors = staticCompositionLocalOf { RetumberoColors() }

@Composable
fun RetumberoTheme(
    content: @Composable () -> Unit,
) {
    val customColors = RetumberoColors()

    val colorScheme = darkColorScheme(
        primary = RetumberoOrange,
        onPrimary = Color.White,
        primaryContainer = RetumberoOrangeDeep,
        onPrimaryContainer = Color.White,
        secondary = RetumberoOrangeBright,
        onSecondary = Color.White,
        background = ObsidianBg,
        onBackground = TextPrimary,
        surface = CharcoalSurface,
        onSurface = TextPrimary,
        surfaceVariant = ElevatedCard,
        onSurfaceVariant = TextSecondary,
        outline = SubtleBorder,
        error = Color(0xFFFF3B30),
    )

    CompositionLocalProvider(LocalRetumberoColors provides customColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RetumberoTypography,
            content = content,
        )
    }
}
