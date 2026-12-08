package com.example.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Immutable
data class RetumberoColors(
    val background: Color = ObsidianBg,
    val backgroundTop: Color = ObsidianBgTop,
    val surface: Color = CharcoalSurface,
    val surfaceElevated: Color = ElevatedCard,
    val border: Color = SubtleBorder,
    val crimsonBorder: Color = CrimsonGlowBorder,
    val crimsonAura: Color = CrimsonAura,
    val accent: Color = RetumberoOrange,
    val accentBright: Color = RetumberoOrangeBright,
    val accentDeep: Color = RetumberoOrangeDeep,
    val textPrimary: Color = TextPrimary,
    val textSecondary: Color = TextSecondary,
    val textMuted: Color = TextMuted,
    val ledBg: Color = LedScreenBg,
    val ledGlow: Color = LedAmberGlow,
)

@Immutable
data class RetumberoShapes(
    val card: RoundedCornerShape = RoundedCornerShape(18.dp),
    val row: RoundedCornerShape = RoundedCornerShape(14.dp),
    val chip: RoundedCornerShape = RoundedCornerShape(12.dp),
    val thumb: RoundedCornerShape = RoundedCornerShape(12.dp),
    val pill: RoundedCornerShape = RoundedCornerShape(50),
)

val RetumberoMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Immutable
data class RetumberoMotion(
    val durationScale: Float = 1f,
    val isLowPowerMode: Boolean = false,
    val enableContinuousGlow: Boolean = true,
) {
    fun duration(baseMs: Int): Int {
        if (durationScale <= 0f) return 0
        return (baseMs * durationScale).roundToInt().coerceIn(0, 1200)
    }

    val fastMs: Int get() = duration(140)
    val standardMs: Int get() = duration(250)
}

@Immutable
data class RetumberoUiStyle(
    val minimalistMode: Boolean = false,
    val hasCustomBackground: Boolean = false,
    val backgroundOpacity: Float = 0.30f,
)

@Stable
class RetumberoHaptics(
    val enabled: Boolean,
    private val view: View?,
    private val composeHaptic: HapticFeedback?,
) {
    fun tap() {
        if (!enabled) return
        val performed = view?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                it.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            } else {
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
        } ?: false
        if (!performed) {
            composeHaptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun toggle() {
        if (!enabled) return
        val performed = view?.let {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        } ?: false
        if (!performed) {
            composeHaptic?.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    fun detent() {
        if (!enabled) return
        val performed = view?.let {
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        } ?: false
        if (!performed) {
            composeHaptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun success() {
        if (!enabled) return
        val performed = view?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                it.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
        } ?: false
        if (!performed) {
            composeHaptic?.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
}

val LocalRetumberoColors = staticCompositionLocalOf { RetumberoColors() }
val LocalRetumberoShapes = staticCompositionLocalOf { RetumberoShapes() }
val LocalRetumberoMotion = staticCompositionLocalOf { RetumberoMotion() }
val LocalRetumberoHaptics = staticCompositionLocalOf { RetumberoHaptics(enabled = false, view = null, composeHaptic = null) }
val LocalRetumberoStyle = staticCompositionLocalOf { RetumberoUiStyle() }

@Composable
fun retumberoScreenBackgroundBrush(hero: Boolean = false): Brush {
    val style = LocalRetumberoStyle.current
    return when {
        style.hasCustomBackground -> Brush.verticalGradient(
            colors = listOf(
                Color(0xBF050507),
                Color(0xAD000000),
                Color(0xC6050203),
            ),
        )
        style.minimalistMode -> Brush.verticalGradient(
            colors = listOf(ObsidianBg, ObsidianBg, ObsidianBg),
        )
        hero -> ObsidianHeroScreenGradient
        else -> ObsidianScreenGradient
    }
}

@Composable
fun RetumberoTheme(
    hapticsEnabled: Boolean = true,
    minimalistMode: Boolean = false,
    hasCustomBackground: Boolean = false,
    backgroundOpacity: Float = 0.30f,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val composeHaptic = LocalHapticFeedback.current

    val motion = remember(context) {
        val sysScale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f).coerceIn(0f, 1.5f)
        val am = runCatching { context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager }.getOrNull()
        val lowRam = am?.isLowRamDevice == true
        val effectiveScale = when {
            sysScale <= 0.05f -> 0f
            lowRam -> (sysScale * 0.65f).coerceAtMost(0.75f)
            else -> sysScale.coerceAtMost(1f)
        }
        RetumberoMotion(
            durationScale = effectiveScale,
            isLowPowerMode = lowRam || sysScale < 0.5f,
            enableContinuousGlow = !lowRam && sysScale > 0.1f,
        )
    }

    val haptics = remember(hapticsEnabled, view, composeHaptic) {
        RetumberoHaptics(
            enabled = hapticsEnabled,
            view = view,
            composeHaptic = composeHaptic,
        )
    }

    val uiStyle = remember(minimalistMode, hasCustomBackground, backgroundOpacity) {
        RetumberoUiStyle(
            minimalistMode = minimalistMode,
            hasCustomBackground = hasCustomBackground,
            backgroundOpacity = backgroundOpacity,
        )
    }

    val customColors = remember { RetumberoColors() }
    val customShapes = remember { RetumberoShapes() }

    val colorScheme = remember {
        darkColorScheme(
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
    }

    CompositionLocalProvider(
        LocalRetumberoColors provides customColors,
        LocalRetumberoShapes provides customShapes,
        LocalRetumberoMotion provides motion,
        LocalRetumberoHaptics provides haptics,
        LocalRetumberoStyle provides uiStyle,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RetumberoTypography,
            shapes = RetumberoMaterialShapes,
            content = content,
        )
    }
}
