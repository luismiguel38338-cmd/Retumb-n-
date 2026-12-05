package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.LocalRetumberoColors

@Composable
fun AlbumArtImage(
    artUri: Uri?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    iconSize: Dp = 24.dp,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF2B1814),
                        Color(0xFF17171D),
                        Color(0xFF0E0E12),
                    )
                )
            )
            .border(0.75.dp, colors.border.copy(alpha = 0.6f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (artUri != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(artUri)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = {
                    FallbackArtworkIcon(iconSize = iconSize, tint = colors.accent)
                },
                loading = {
                    FallbackArtworkIcon(iconSize = iconSize, tint = colors.accent.copy(alpha = 0.55f))
                },
            )
        } else {
            FallbackArtworkIcon(iconSize = iconSize, tint = colors.accent)
        }
    }
}

@Composable
private fun FallbackArtworkIcon(
    iconSize: Dp,
    tint: Color,
) {
    Icon(
        imageVector = Icons.Rounded.MusicNote,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(iconSize),
    )
}
