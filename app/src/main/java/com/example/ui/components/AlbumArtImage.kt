package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun AlbumArtImage(
    artUri: Uri?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    iconSize: Dp = 24.dp,
    fallbackTitle: String? = null,
) {
    val colors = LocalRetumberoColors.current
    val shape = RoundedCornerShape(cornerRadius)

    val initialChar = (fallbackTitle ?: contentDescription.removePrefix("Portada de ").trim())
        .firstOrNull { it.isLetterOrDigit() }
        ?.uppercaseChar()

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF47080B),
                        Color(0xFF1D080C),
                        Color(0xFF0A0A0E),
                    ),
                ),
            )
            .border(0.9.dp, colors.crimsonBorder.copy(alpha = 0.55f), shape),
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
                    BrandedFallbackArtwork(
                        initialChar = initialChar,
                        iconSize = iconSize,
                        accent = colors.accentBright,
                    )
                },
                loading = {
                    BrandedFallbackArtwork(
                        initialChar = initialChar,
                        iconSize = iconSize,
                        accent = colors.accent.copy(alpha = 0.65f),
                    )
                },
            )
        } else {
            BrandedFallbackArtwork(
                initialChar = initialChar,
                iconSize = iconSize,
                accent = colors.accentBright,
            )
        }

        // Brillo sutil de reflejo vítreo en la esquina superior izquierda
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sheenPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width * 0.62f, 0f)
                lineTo(0f, size.height * 0.55f)
                close()
            }
            drawPath(
                path = sheenPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.11f),
                        Color.Transparent,
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width * 0.45f, size.height * 0.45f),
                ),
            )
        }
    }
}

@Composable
private fun BrandedFallbackArtwork(
    initialChar: Char?,
    iconSize: Dp,
    accent: Color,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 0.45f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                    center = c,
                    radius = maxR * 1.15f,
                ),
                radius = maxR * 1.15f,
                center = c,
            )
            drawCircle(
                color = accent.copy(alpha = 0.22f),
                radius = maxR,
                center = c,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = maxR * 0.68f,
                center = c,
                style = Stroke(width = 0.8.dp.toPx()),
            )
        }

        if (initialChar != null) {
            Text(
                text = initialChar.toString(),
                color = Color.White,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (iconSize.value * 0.88f).sp,
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
