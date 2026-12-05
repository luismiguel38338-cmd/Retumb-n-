package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.RetumberoApp
import com.example.model.LocalVideo
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Screen 22 (PDF page 23): VIDEOS LOCALES CON AUDIO ECUALIZADO.
 */
@OptIn(UnstableApi::class)
@Composable
fun VideosScreen(
    videos: List<LocalVideo>,
    onRefreshVideos: () -> Unit,
    onAddPickedVideoUri: (Uri) -> Unit,
    onPauseMusicPlayback: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    val context = LocalContext.current

    val videoPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_VIDEO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasVideoPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, videoPermission) == PackageManager.PERMISSION_GRANTED
        )
    }
    var activeVideo by remember { mutableStateOf<LocalVideo?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasVideoPermission = granted
            if (granted) onRefreshVideos()
        },
    )

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                onAddPickedVideoUri(uri)
                activeVideo = LocalVideo(
                    id = uri.hashCode().toLong(),
                    title = uri.lastPathSegment ?: "Video del teléfono",
                    durationMs = 0L,
                    contentUri = uri,
                    sizeBytes = 0L,
                    dateAdded = System.currentTimeMillis(),
                    folderName = "Galería",
                )
            }
        },
    )

    LaunchedEffect(Unit) {
        if (hasVideoPermission) {
            onRefreshVideos()
        } else {
            permissionLauncher.launch(videoPermission)
        }
    }

    BackHandler(enabled = activeVideo != null) {
        activeVideo = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF171313), colors.background, colors.background))
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (activeVideo != null) activeVideo = null else onBack()
                        },
                        modifier = Modifier.testTag("videos_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", tint = colors.textPrimary)
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        color = colors.accent,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.sp,
                    )
                }
                Row {
                    IconButton(onClick = onOpenEqualizer) {
                        Icon(Icons.Rounded.Equalizer, "Ecualizador", tint = colors.accentBright)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, "Ajustes", tint = colors.textSecondary)
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "Videos",
                    color = colors.textPrimary,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                )
                Text(
                    text = "Reproduce tus videos guardados con tu ecualizador y bajos",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Active Inline Video Player sharing RetumberoAudioProcessor
            activeVideo?.let { playing ->
                val videoPlayer = remember(playing.contentUri) {
                    onPauseMusicPlayback()
                    val app = context.applicationContext as? RetumberoApp
                    val audioProcessor = app?.container?.audioProcessor
                    val renderersFactory = object : DefaultRenderersFactory(context) {
                        override fun buildAudioSink(
                            ctx: android.content.Context,
                            enableFloatOutput: Boolean,
                            enableAudioOutputPlaybackParams: Boolean,
                        ): AudioSink {
                            val builder = DefaultAudioSink.Builder(ctx)
                                .setEnableFloatOutput(false)
                                .setEnableAudioTrackPlaybackParams(enableAudioOutputPlaybackParams)
                            if (audioProcessor != null) {
                                builder.setAudioProcessors(arrayOf(audioProcessor))
                            }
                            return builder.build()
                        }
                    }
                    ExoPlayer.Builder(context, renderersFactory)
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(C.USAGE_MEDIA)
                                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                                .build(),
                            true,
                        )
                        .build()
                        .apply {
                            setMediaItem(MediaItem.fromUri(playing.contentUri))
                            prepare()
                            playWhenReady = true
                        }
                }

                DisposableEffect(videoPlayer) {
                    onDispose { videoPlayer.release() }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .border(1.2.dp, colors.accent, RoundedCornerShape(16.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = videoPlayer
                                    layoutParams = FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    )
                                }
                            },
                            update = { it.player = videoPlayer },
                            modifier = Modifier.fillMaxSize(),
                        )
                        IconButton(
                            onClick = { activeVideo = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f)),
                        ) {
                            Icon(Icons.Rounded.Close, "Cerrar video", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = playing.title,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Audio pasando por el ecualizador de Retumbero RD",
                                color = colors.accentBright,
                                fontSize = 11.5.sp,
                            )
                        }
                        TextButton(onClick = onOpenEqualizer) {
                            Text("EQ", color = colors.accentBright, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    border = BorderStroke(1.dp, colors.accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("videos_pick_button"),
                ) {
                    Icon(Icons.Rounded.VideoLibrary, null, tint = colors.accentBright, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Elegir video del teléfono", color = colors.accentBright, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            if (!hasVideoPermission && videos.isEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Permite ver los videos del teléfono para listarlos aquí automáticamente, o usa «Elegir video del teléfono».",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { permissionLauncher.launch(videoPermission) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("PERMITIR VIDEOS", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (videos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No se encontraron videos locales.",
                        color = colors.textSecondary,
                        fontSize = 14.sp,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(videos, key = { it.id }) { video ->
                        val selected = activeVideo?.id == video.id
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surface)
                                .border(
                                    1.dp,
                                    if (selected) colors.accent else colors.border.copy(alpha = 0.7f),
                                    RoundedCornerShape(14.dp),
                                )
                                .clickable { activeVideo = video }
                                .testTag("video_card_${video.id}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 10f)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF281814), Color(0xFF141418))
                                        )
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent.copy(alpha = 0.85f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(26.dp))
                                }
                                if (video.durationMs > 0L) {
                                    Text(
                                        text = formatDurationMs(video.durationMs),
                                        color = Color.White,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.5.sp,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(6.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Black.copy(alpha = 0.75f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = video.title,
                                    color = if (selected) colors.accentBright else colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = video.folderName,
                                    color = colors.textSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
