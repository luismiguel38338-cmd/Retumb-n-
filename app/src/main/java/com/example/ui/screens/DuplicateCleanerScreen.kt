package com.example.ui.screens

import android.app.Activity
import android.app.PendingIntent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DuplicateGroup
import com.example.model.Track
import com.example.ui.components.AlbumArtImage
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily
import java.util.Locale

/**
 * Screen 15 (PDF page 16): LIMPIAR DUPLICADOS.
 */
@Composable
fun DuplicateCleanerScreen(
    duplicateGroups: List<DuplicateGroup>,
    onBuildDeleteIntent: (List<Track>) -> PendingIntent?,
    onDeleteLegacy: (List<Track>, onComplete: (Int) -> Unit) -> Unit,
    onRefreshLibrary: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRetumberoColors.current

    // Default-select redundant copies (keep largest copy, select extra copies)
    val defaultSelectedIds = remember(duplicateGroups) {
        duplicateGroups.flatMap { grp -> grp.tracks.drop(1).map { it.id } }.toSet()
    }
    var selectedIds by remember(duplicateGroups) { mutableStateOf(defaultSelectedIds) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val deleteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
        onResult = { res ->
            if (res.resultCode == Activity.RESULT_OK) {
                statusMessage = "Copias eliminadas correctamente."
                onRefreshLibrary()
            }
        },
    )

    val allDuplicateTracks = duplicateGroups.flatMap { it.tracks }
    val selectedTracks = allDuplicateTracks.filter { it.id in selectedIds }
    val selectedMb = selectedTracks.sumOf { it.sizeBytes } / (1024f * 1024f)
    val totalExtraCopies = duplicateGroups.sumOf { (it.tracks.size - 1).coerceAtLeast(0) }
    val totalExtraMb = duplicateGroups.sumOf { grp -> grp.tracks.drop(1).sumOf { it.sizeBytes } } / (1024f * 1024f)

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
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("duplicates_back_button")) {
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

            Text(
                text = "Limpiar duplicados",
                color = colors.textPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
            )
            Text(
                text = "Selecciona las copias que deseas eliminar",
                color = colors.textSecondary,
                fontSize = 13.sp,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Hero Summary Card matching PDF page 16
            val heroShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(colors.surface, colors.accentDeep.copy(alpha = 0.45f))
                        )
                    )
                    .border(1.2.dp, colors.accent.copy(alpha = 0.8f), heroShape)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$totalExtraCopies",
                    color = colors.accentBright,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 46.sp,
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (totalExtraCopies == 1) "canción repetida encontrada" else "canciones repetidas encontradas",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f MB ocupados por copias", totalExtraMb),
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                    )
                    Text(
                        text = "Se conserva la versión de mayor calidad",
                        color = colors.accentBright,
                        fontSize = 11.5.sp,
                    )
                }
            }

            statusMessage?.let { msg ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(msg, color = Color(0xFF4ADE80), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (duplicateGroups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = colors.accentBright, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Tu biblioteca está limpia",
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                        )
                        Text(
                            text = "No encontramos canciones duplicadas en tu teléfono.",
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                        )
                    }
                }
            } else {
                Text(
                    text = "DUPLICADOS DETECTADOS • ${duplicateGroups.size} GRUPOS",
                    color = colors.textSecondary,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(duplicateGroups, key = { it.groupKey }) { group ->
                        val cardShape = RoundedCornerShape(14.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(colors.surface)
                                .border(1.dp, colors.border.copy(alpha = 0.7f), cardShape)
                                .padding(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AlbumArtImage(
                                    artUri = group.tracks.firstOrNull()?.albumArtUri,
                                    contentDescription = group.displayTitle,
                                    cornerRadius = 8.dp,
                                    modifier = Modifier.size(44.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = group.displayTitle,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = group.displayArtist,
                                        color = colors.textSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.accentDeep)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = "${group.tracks.size} copias",
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            group.tracks.forEachIndexed { idx, tr ->
                                val checked = tr.id in selectedIds
                                val mb = tr.sizeBytes / (1024f * 1024f)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedIds = if (checked) selectedIds - tr.id else selectedIds + tr.id
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (idx == 0) "Original recomendada (${tr.folderName})" else "Copia en ${tr.folderName}",
                                            color = if (idx == 0) colors.textSecondary else colors.textPrimary,
                                            fontSize = 12.5.sp,
                                        )
                                        Text(
                                            text = "${tr.formatLabel} • ${String.format(Locale.US, "%.1f MB", mb)}",
                                            color = colors.textMuted,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                        )
                                    }
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            selectedIds = if (isChecked) selectedIds + tr.id else selectedIds - tr.id
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = colors.accent,
                                            uncheckedColor = colors.textSecondary,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = String.format(Locale.US, "Se eliminarán %d archivos • %.1f MB", selectedTracks.size, selectedMb),
                    color = colors.textSecondary,
                    fontSize = 12.5.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        if (selectedTracks.isNotEmpty()) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                val pi = onBuildDeleteIntent(selectedTracks)
                                if (pi != null) {
                                    deleteRequestLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                                }
                            } else {
                                onDeleteLegacy(selectedTracks) { count ->
                                    statusMessage = "Se eliminaron $count archivos duplicados."
                                }
                            }
                        }
                    },
                    enabled = selectedTracks.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("duplicates_delete_button"),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ELIMINAR LAS COPIAS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
