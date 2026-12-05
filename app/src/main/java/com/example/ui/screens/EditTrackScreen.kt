package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Track
import com.example.ui.components.AlbumArtImage
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Screen 14 (PDF page 15): EDITAR CANCIÓN.
 */
@Composable
fun EditTrackScreen(
    allTracks: List<Track>,
    initialTrack: Track?,
    onSaveChanges: (
        track: Track,
        title: String,
        artist: String,
        album: String,
        genre: String,
        year: String,
        pickedArtUri: Uri?,
        onDone: () -> Unit,
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current
    var selectedTrack by remember(initialTrack?.id, allTracks) {
        mutableStateOf(initialTrack ?: allTracks.firstOrNull())
    }
    var trackPickerExpanded by remember { mutableStateOf(false) }

    var title by remember(selectedTrack?.id) { mutableStateOf(selectedTrack?.title.orEmpty()) }
    var artist by remember(selectedTrack?.id) { mutableStateOf(selectedTrack?.artist.orEmpty()) }
    var album by remember(selectedTrack?.id) { mutableStateOf(selectedTrack?.album.orEmpty()) }
    var genre by remember(selectedTrack?.id) { mutableStateOf(selectedTrack?.genre.orEmpty()) }
    var year by remember(selectedTrack?.id) { mutableStateOf(selectedTrack?.year.orEmpty()) }
    var pickedArtUri by remember(selectedTrack?.id) { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) pickedArtUri = uri
        },
    )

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
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("edit_back_button")) {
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

                if (allTracks.size > 1) {
                    Box {
                        TextButton(onClick = { trackPickerExpanded = true }) {
                            Text("Cambiar pista", color = colors.accentBright, fontSize = 13.sp)
                        }
                        DropdownMenu(
                            expanded = trackPickerExpanded,
                            onDismissRequest = { trackPickerExpanded = false },
                            containerColor = colors.surfaceElevated,
                        ) {
                            allTracks.take(25).forEach { tr ->
                                DropdownMenuItem(
                                    text = { Text("${tr.title} — ${tr.artist}", color = colors.textPrimary) },
                                    onClick = {
                                        selectedTrack = tr
                                        trackPickerExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Editar canción",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                modifier = Modifier.align(Alignment.Start),
            )

            Spacer(modifier = Modifier.height(14.dp))

            val track = selectedTrack
            if (track == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.MusicNote, null, tint = colors.accent, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No hay canciones disponibles para editar.", color = colors.textSecondary)
                    }
                }
            } else {
                AlbumArtImage(
                    artUri = pickedArtUri ?: track.albumArtUri,
                    contentDescription = "Portada de ${track.title}",
                    cornerRadius = 16.dp,
                    iconSize = 54.dp,
                    modifier = Modifier.size(154.dp),
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("edit_change_cover_button"),
                ) {
                    Icon(Icons.Rounded.CameraAlt, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("CAMBIAR PORTADA", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                EditMetaField("Título", title, { title = it }, testTag = "edit_title_field")
                Spacer(modifier = Modifier.height(10.dp))
                EditMetaField("Artista", artist, { artist = it }, testTag = "edit_artist_field")
                Spacer(modifier = Modifier.height(10.dp))
                EditMetaField("Álbum", album, { album = it }, testTag = "edit_album_field")
                Spacer(modifier = Modifier.height(10.dp))
                EditMetaField("Género", genre, { genre = it }, placeholder = "Bachata, Merengue, Urbano…", testTag = "edit_genre_field")
                Spacer(modifier = Modifier.height(10.dp))
                EditMetaField("Año", year, { year = it }, placeholder = "2025", testTag = "edit_year_field")

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        onSaveChanges(track, title, artist, album, genre, year, pickedArtUri, onBack)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("edit_save_button"),
                ) {
                    Text(
                        text = "GUARDAR CAMBIOS",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 0.8.sp,
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun EditMetaField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    testTag: String,
) {
    val colors = LocalRetumberoColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = colors.textSecondary, fontSize = 12.sp) },
        placeholder = if (placeholder.isNotEmpty()) {
            { Text(placeholder, color = colors.textMuted) }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.accent.copy(alpha = 0.45f),
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    )
}
