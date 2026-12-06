package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.example.ui.navigation.RetumberoRoute
import com.example.ui.theme.LocalRetumberoColors

enum class BottomNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("INICIO", Icons.Rounded.Home, Icons.Outlined.Home, "nav_tab_home"),
    LIBRARY("MI MÚSICA", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_tab_library"),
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF070709))
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        HorizontalDivider(thickness = 0.8.dp, color = Color(0xFF1F1F24))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 62.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomNavTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val tint = if (selected) colors.accentBright else colors.textSecondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag(tab.testTag)
                        .clickable {
                            when (tab) {
                                BottomNavTab.HOME -> onTabSelected(RetumberoRoute.Player)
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
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(colors.accentBright),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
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
