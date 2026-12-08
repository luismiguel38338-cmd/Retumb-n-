package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FiberNew
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.navigation.RetumberoRoute
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetumberoColors
import com.example.ui.theme.SpaceGroteskFamily

private data class ToolEntry(
    val title: String,
    val icon: ImageVector,
    val route: RetumberoRoute,
    val tag: String,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ToolsHubSheet(
    currentTrackId: Long?,
    onDismiss: () -> Unit,
    onNavigate: (RetumberoRoute) -> Unit,
    onReplayTutorial: () -> Unit,
) {
    val colors = LocalRetumberoColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val audioProTools = listOf(
        ToolEntry("En vivo (DSP)", Icons.Rounded.Tune, RetumberoRoute.LiveProcessor, "tool_live_processor"),
        ToolEntry("Equipo Chipeo", Icons.Rounded.SpeakerGroup, RetumberoRoute.EquipoMusicologo, "tool_musicologo"),
        ToolEntry("El Bajo vivo", Icons.Rounded.SpeakerGroup, RetumberoRoute.ElBajo, "tool_el_bajo"),
        ToolEntry("Conexión y bajo", Icons.Rounded.BluetoothAudio, RetumberoRoute.SubwooferConnection, "tool_subwoofer"),
        ToolEntry("Analizador RTA", Icons.Rounded.GraphicEq, RetumberoRoute.RtaAnalyzer, "tool_rta"),
        ToolEntry("EQ por canción", Icons.Rounded.MusicNote, RetumberoRoute.EqPerSong, "tool_eq_song"),
        ToolEntry("EQ auto género", Icons.Rounded.AutoAwesome, RetumberoRoute.AutoGenreEq, "tool_auto_genre"),
        ToolEntry("Quita la voz", Icons.Rounded.RecordVoiceOver, RetumberoRoute.VocalRemover, "tool_vocal_remover"),
        ToolEntry("Repetir A–B", Icons.Rounded.Repeat, RetumberoRoute.AbRepeat, "tool_ab_repeat"),
        ToolEntry("Volumen parejo", Icons.Rounded.GraphicEq, RetumberoRoute.EvenVolume, "tool_even_vol"),
    )

    val partyCarMicTools = listOf(
        ToolEntry("Modo Fiesta", Icons.Rounded.AutoAwesome, RetumberoRoute.PartyMode, "tool_party"),
        ToolEntry("Micrófono vivo", Icons.Rounded.Mic, RetumberoRoute.LiveMic, "tool_live_mic"),
        ToolEntry("Prueba bocinas", Icons.Rounded.Speaker, RetumberoRoute.SpeakerTest, "tool_speaker"),
        ToolEntry("Modo Carro", Icons.Rounded.DirectionsCar, RetumberoRoute.CarMode, "tool_car"),
        ToolEntry("Android Auto", Icons.Rounded.DirectionsCar, RetumberoRoute.AndroidAuto, "tool_auto"),
        ToolEntry("Velocidad y tono", Icons.Rounded.Speed, RetumberoRoute.SpeedPitch, "tool_speed"),
        ToolEntry("Enviar a la TV", Icons.Rounded.Cast, RetumberoRoute.CastToTv, "tool_tv"),
        ToolEntry("Mini flotante", Icons.Rounded.PictureInPictureAlt, RetumberoRoute.FloatingPlayer, "tool_floating"),
        ToolEntry("Busca con voz", Icons.Rounded.Mic, RetumberoRoute.VoiceSearch, "tool_voice_search"),
    )

    val smartLibraryTools = listOf(
        ToolEntry("Biblioteca", Icons.Rounded.LibraryMusic, RetumberoRoute.Library(), "tool_library"),
        ToolEntry("Por género", Icons.Rounded.Category, RetumberoRoute.GenresExplore, "tool_genres"),
        ToolEntry("Canciones nuevas", Icons.Rounded.FiberNew, RetumberoRoute.NewSongsScan, "tool_new_songs"),
        ToolEntry("Ordenar lista", Icons.AutoMirrored.Rounded.Sort, RetumberoRoute.SortLibrary, "tool_sort_library"),
        ToolEntry("Recortar canción", Icons.Rounded.ContentCut, RetumberoRoute.SongCutter(currentTrackId), "tool_song_cutter"),
        ToolEntry("Crear tono", Icons.Rounded.ContentCut, RetumberoRoute.RingtoneMaker(currentTrackId), "tool_ringtone"),
        ToolEntry("Mis carpetas", Icons.Rounded.Folder, RetumberoRoute.Folders, "tool_folders"),
        ToolEntry("Videos", Icons.Rounded.VideoLibrary, RetumberoRoute.Videos, "tool_videos"),
        ToolEntry("Carpetas ocultas", Icons.Rounded.FolderOff, RetumberoRoute.HiddenFolders, "tool_hidden"),
        ToolEntry("Editar canción", Icons.Rounded.Edit, RetumberoRoute.EditTrack(currentTrackId), "tool_edit"),
        ToolEntry("Duplicados", Icons.Rounded.CleaningServices, RetumberoRoute.DuplicateCleaner, "tool_duplicates"),
        ToolEntry("Portadas auto", Icons.Rounded.ImageSearch, RetumberoRoute.AutoCoverArt, "tool_covers"),
        ToolEntry("Convertidor", Icons.Rounded.Transform, RetumberoRoute.Converter, "tool_converter"),
    )

    val automationTools = listOf(
        ToolEntry("Control sin tocar", Icons.Rounded.PanTool, RetumberoRoute.TouchlessControl, "tool_touchless"),
        ToolEntry("Modo bolsillo", Icons.Rounded.PhonelinkLock, RetumberoRoute.PocketMode, "tool_pocket"),
        ToolEntry("Pausa desconectar", Icons.Rounded.BluetoothDisabled, RetumberoRoute.DisconnectPause, "tool_disconnect"),
        ToolEntry("Botones audífono", Icons.Rounded.Headset, RetumberoRoute.HeadsetButtons, "tool_headset"),
        ToolEntry("Volumen memoria", Icons.AutoMirrored.Rounded.VolumeUp, RetumberoRoute.VolumeMemory, "tool_volume_memory"),
        ToolEntry("Agita cambiar", Icons.Rounded.Vibration, RetumberoRoute.ShakeToSkip, "tool_shake"),
    )

    val utilityTools = listOf(
        ToolEntry("Temporizador", Icons.Rounded.NightsStay, RetumberoRoute.SleepTimer, "tool_sleep_timer"),
        ToolEntry("Widget inicio", Icons.Rounded.Widgets, RetumberoRoute.WidgetGuide, "tool_widget_guide"),
        ToolEntry("Grabadora voz", Icons.Rounded.Mic, RetumberoRoute.VoiceRecorder, "tool_recorder"),
        ToolEntry("Despertador", Icons.Rounded.Alarm, RetumberoRoute.MusicAlarm, "tool_alarm"),
        ToolEntry("Último sonado", Icons.Rounded.History, RetumberoRoute.History, "tool_history"),
        ToolEntry("Sigue donde ibas", Icons.Rounded.PlayCircleOutline, RetumberoRoute.ResumeListening, "tool_resume"),
        ToolEntry("Compartir", Icons.Rounded.Share, RetumberoRoute.ShareTrack(currentTrackId), "tool_share"),
        ToolEntry("Copia seguridad", Icons.Rounded.Backup, RetumberoRoute.BackupRestore, "tool_backup"),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "HERRAMIENTAS",
                        color = colors.accent,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        text = "Todas las funciones",
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, RoundedCornerShape(50))
                        .clickable {
                            onDismiss()
                            onReplayTutorial()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.HelpOutline, null, tint = colors.accentBright, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guía", color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ToolSection("AUDIO PRO Y EQUIPO", audioProTools, onSelect = {
                onDismiss()
                onNavigate(it)
            })
            Spacer(modifier = Modifier.height(14.dp))
            ToolSection("FIESTA, CARRO Y VOZ", partyCarMicTools, onSelect = {
                onDismiss()
                onNavigate(it)
            })
            Spacer(modifier = Modifier.height(14.dp))
            ToolSection("BIBLIOTECA INTELIGENTE", smartLibraryTools, onSelect = {
                onDismiss()
                onNavigate(it)
            })
            Spacer(modifier = Modifier.height(14.dp))
            ToolSection("AUTOMATIZACIÓN Y HARDWARE", automationTools, onSelect = {
                onDismiss()
                onNavigate(it)
            })
            Spacer(modifier = Modifier.height(14.dp))
            ToolSection("SISTEMA, COPIAS Y WIDGET", utilityTools, onSelect = {
                onDismiss()
                onNavigate(it)
            })
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolSection(
    title: String,
    items: List<ToolEntry>,
    onSelect: (RetumberoRoute) -> Unit,
) {
    val colors = LocalRetumberoColors.current
    Text(
        text = title,
        color = colors.textSecondary,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
    )
    Spacer(modifier = Modifier.height(8.dp))
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 3,
    ) {
        items.forEach { entry ->
            val shape = RoundedCornerShape(14.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.border.copy(alpha = 0.7f), shape)
                    .testTag(entry.tag)
                    .clickable { onSelect(entry.route) }
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = entry.icon,
                        contentDescription = entry.title,
                        tint = colors.accentBright,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = entry.title,
                    color = colors.textPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
