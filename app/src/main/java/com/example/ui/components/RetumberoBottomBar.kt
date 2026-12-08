package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.example.ui.navigation.RetumberoRoute
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.LocalRetumberoHaptics
import com.example.ui.theme.LocalRetumberoMotion
import kotlin.math.roundToInt

enum class BottomNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("INICIO", Icons.Rounded.Home, Icons.Outlined.Home, "nav_tab_home"),
    LIBRARY("BIBLIOTECA", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_tab_library"),
    SEARCH("BUSCAR", Icons.Rounded.Search, Icons.Outlined.Search, "nav_tab_search"),
    DSP("DSP", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, "nav_tab_dsp"),
    SETTINGS("AJUSTES", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_tab_settings"),
}

fun bottomTabForDestination(destination: NavDestination?): BottomNavTab? {
    if (destination == null) return null
    return when {
        destination.hasRoute<RetumberoRoute.Player>() ||
            destination.hasRoute<RetumberoRoute.Home>() -> BottomNavTab.HOME
        destination.hasRoute<RetumberoRoute.Library>() -> BottomNavTab.LIBRARY
        destination.hasRoute<RetumberoRoute.Search>() -> BottomNavTab.SEARCH
        destination.hasRoute<RetumberoRoute.BassEngine>() ||
            destination.hasRoute<RetumberoRoute.Equalizer>() ||
            destination.hasRoute<RetumberoRoute.Effects>() -> BottomNavTab.DSP
        destination.hasRoute<RetumberoRoute.Settings>() -> BottomNavTab.SETTINGS
        else -> null
    }
}

@Composable
fun RetumberoBottomBar(
    currentTab: BottomNavTab,
    onTabSelected: (RetumberoRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val motion = LocalRetumberoMotion.current
    val haptics = LocalRetumberoHaptics.current

    val activeIndex by animateFloatAsState(
        targetValue = currentTab.ordinal.toFloat(),
        animationSpec = if (motion.durationScale == 0f) {
            tween(0)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        },
        label = "bottom_bar_indicator_x",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0A0D), Color(0xFF050507)),
                ),
            )
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        HorizontalDivider(thickness = 0.8.dp, color = Color(0xFF212128))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
        ) {
            val tabCount = BottomNavTab.entries.size
            val tabWidthPx = constraints.maxWidth.toFloat() / tabCount
            val pillWidth = 44.dp
            val pillWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) { pillWidth.toPx() }
            val indicatorX = ((activeIndex + 0.5f) * tabWidthPx - pillWidthPx / 2f).roundToInt()

            // Indicador rojo deslizante superior + píldora luminosa suave
            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorX, 0) }
                    .width(pillWidth)
                    .height(3.dp)
                    .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(colors.accent, colors.accentBright, colors.accent),
                        ),
                    ),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BottomNavTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val tint by animateColorAsState(
                        targetValue = if (selected) colors.accentBright else colors.textSecondary,
                        animationSpec = tween(durationMillis = motion.duration(180), easing = FastOutSlowInEasing),
                        label = "tab_tint_${tab.name}",
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = when {
                            isPressed -> 0.90f
                            selected -> 1.14f
                            else -> 1.0f
                        },
                        animationSpec = if (motion.durationScale == 0f) {
                            tween(0)
                        } else {
                            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                        },
                        label = "tab_scale_${tab.name}",
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag(tab.testTag)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                            ) {
                                haptics.tap()
                                when (tab) {
                                    BottomNavTab.HOME -> onTabSelected(RetumberoRoute.Home)
                                    BottomNavTab.LIBRARY -> onTabSelected(RetumberoRoute.Library())
                                    BottomNavTab.SEARCH -> onTabSelected(RetumberoRoute.Search)
                                    BottomNavTab.DSP -> onTabSelected(RetumberoRoute.BassEngine)
                                    BottomNavTab.SETTINGS -> onTabSelected(RetumberoRoute.Settings)
                                }
                            }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                                .drawBehind {
                                    if (selected) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    colors.accent.copy(alpha = 0.28f),
                                                    Color.Transparent,
                                                ),
                                                center = Offset(size.width / 2f, size.height / 2f),
                                                radius = size.maxDimension * 0.95f,
                                            ),
                                            radius = size.maxDimension * 0.95f,
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            color = tint,
                            fontSize = 9.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
