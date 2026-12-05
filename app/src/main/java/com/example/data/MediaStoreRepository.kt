package com.example.data

import android.app.PendingIntent
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.model.Album
import com.example.model.Artist
import com.example.model.DuplicateGroup
import com.example.model.GenreSummary
import com.example.model.LocalVideo
import com.example.model.MusicFolder
import com.example.model.SortOption
import com.example.model.Track
import com.example.model.TrackMetadataOverride
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class MediaStoreRepository(private val context: Context) {

    private val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

    suspend fun loadAllRawTracks(sortOption: SortOption): List<Track> {
        val full = mutableListOf<Track>()
        loadRawTracksProgressive(sortOption) { batch ->
            full.addAll(batch)
        }
        return full
    }

    /**
     * Carga las canciones del teléfono por lotes en segundo plano:
     * emite primero ~150 pistas para mostrar música al instante y luego lotes de 500
     * para soportar bibliotecas de 10 000+ canciones sin trabarse ni agotar la memoria.
     */
    suspend fun loadRawTracksProgressive(
        sortOption: SortOption,
        onBatch: suspend (List<Track>) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        val projectionList = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.YEAR,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projectionList.add(MediaStore.Audio.Media.RELATIVE_PATH)
        } else {
            @Suppress("DEPRECATION")
            projectionList.add(MediaStore.Audio.Media.DATA)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            projectionList.add(MediaStore.Audio.Media.GENRE)
        }

        val genreLookup = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            loadAudioGenreMap(resolver)
        } else {
            emptyMap()
        }
        val selection = "${MediaStore.Audio.Media.DURATION} > 0"
        val sortOrder = when (sortOption) {
            SortOption.TITLE -> "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
            SortOption.ARTIST -> "${MediaStore.Audio.Media.ARTIST} COLLATE NOCASE ASC, ${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
            SortOption.ALBUM -> "${MediaStore.Audio.Media.ALBUM} COLLATE NOCASE ASC, ${MediaStore.Audio.Media.TRACK} ASC"
            SortOption.DATE_NEWEST -> "${MediaStore.Audio.Media.DATE_ADDED} DESC, ${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
            SortOption.DURATION -> "${MediaStore.Audio.Media.DURATION} DESC"
            SortOption.SIZE_DESC -> "${MediaStore.Audio.Media.SIZE} DESC"
        }

        val batch = ArrayList<Track>(500)
        var emittedInitial = false

        runCatching {
            resolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projectionList.toTypedArray(),
                selection,
                null,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1
                @Suppress("DEPRECATION")
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else -1

                while (cursor.moveToNext()) {
                    val track = runCatching {
                        val id = cursor.getLong(idCol)
                        val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Sin título"
                        val rawArtist = cursor.getString(artistCol)
                        val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") {
                            "Artista desconocido"
                        } else {
                            rawArtist
                        }
                        val rawAlbum = cursor.getString(albumCol)
                        val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") {
                            "Álbum desconocido"
                        } else {
                            rawAlbum
                        }
                        val albumId = cursor.getLong(albumIdCol)
                        val duration = cursor.getLong(durationCol).coerceAtLeast(0L)
                        val displayName = if (nameCol >= 0) cursor.getString(nameCol) else null
                        val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                        val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                        val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                        val yearVal = if (yearCol >= 0) cursor.getInt(yearCol).takeIf { it > 1900 }?.toString().orEmpty() else ""
                        val rawGenre = if (genreCol >= 0) cursor.getString(genreCol).orEmpty() else ""
                        val genreVal = normalizeGenreLabel(rawGenre.ifBlank { genreLookup[id].orEmpty() })

                        val relPath = when {
                            relPathCol >= 0 -> cursor.getString(relPathCol)
                            dataCol >= 0 -> cursor.getString(dataCol)?.substringBeforeLast('/', "")
                            else -> null
                        }
                        val folderPath = normalizeFolderPath(relPath)
                        val folderName = friendlyFolderName(folderPath)

                        val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                        val artUri = if (albumId > 0L) ContentUris.withAppendedId(albumArtBaseUri, albumId) else null
                        val format = extractFormatLabel(displayName, mimeType)

                        Track(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            durationMs = duration,
                            contentUri = contentUri,
                            albumArtUri = artUri,
                            formatLabel = format,
                            filePath = displayName,
                            dateAdded = dateAdded,
                            sizeBytes = sizeBytes,
                            genre = genreVal,
                            year = yearVal,
                            folderName = folderName,
                            folderPath = folderPath,
                        )
                    }.getOrNull() ?: continue

                    batch.add(track)
                    val targetChunk = if (!emittedInitial) 150 else 500
                    if (batch.size >= targetChunk) {
                        emittedInitial = true
                        onBatch(batch.toList())
                        batch.clear()
                    }
                }
            }
        }
        if (batch.isNotEmpty()) {
            onBatch(batch.toList())
        }
    }

    fun applyOverridesAndFilter(
        rawTracks: List<Track>,
        overrides: Map<Long, TrackMetadataOverride>,
        hiddenFolders: Set<String>,
    ): List<Track> {
        return rawTracks
            .filter { it.folderPath !in hiddenFolders }
            .map { tr ->
                val ov = overrides[tr.id] ?: return@map tr
                val customArt = ov.customArtPath?.let { path ->
                    val file = File(path)
                    if (file.exists()) Uri.fromFile(file) else null
                }
                tr.copy(
                    title = ov.title?.takeIf { it.isNotBlank() } ?: tr.title,
                    artist = ov.artist?.takeIf { it.isNotBlank() } ?: tr.artist,
                    album = ov.album?.takeIf { it.isNotBlank() } ?: tr.album,
                    genre = ov.genre?.takeIf { it.isNotBlank() } ?: tr.genre,
                    year = ov.year?.takeIf { it.isNotBlank() } ?: tr.year,
                    albumArtUri = customArt ?: tr.albumArtUri,
                )
            }
    }

    fun buildFoldersList(rawTracks: List<Track>, hiddenFolders: Set<String>): List<MusicFolder> {
        return rawTracks
            .groupBy { it.folderPath }
            .map { (path, items) ->
                MusicFolder(
                    path = path,
                    name = items.firstOrNull()?.folderName ?: friendlyFolderName(path),
                    trackCount = items.size,
                    isHidden = path in hiddenFolders,
                )
            }
            .sortedByDescending { it.trackCount }
    }

    fun findDuplicateGroups(tracks: List<Track>): List<DuplicateGroup> {
        val normalizedGroups = tracks.groupBy { tr ->
            val t = tr.title.lowercase().replace(Regex("\\s+"), " ").trim()
            val a = tr.artist.lowercase().replace(Regex("\\s+"), " ").trim()
            val durSec = (tr.durationMs / 2000L)
            "$t|$a|$durSec"
        }
        return normalizedGroups.values
            .filter { it.size > 1 }
            .map { list ->
                val first = list.first()
                DuplicateGroup(
                    groupKey = "${first.title}_${first.artist}_${first.durationMs}",
                    displayTitle = first.title,
                    displayArtist = first.artist,
                    tracks = list.sortedByDescending { it.sizeBytes },
                )
            }
    }

    fun buildMediaStoreDeletePendingIntent(uris: List<Uri>): PendingIntent? {
        if (uris.isEmpty()) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            MediaStore.createDeleteRequest(context.contentResolver, uris)
        } else {
            null
        }
    }

    suspend fun deleteTracksLegacy(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        uris.forEach { uri ->
            runCatching {
                if (context.contentResolver.delete(uri, null, null) > 0) deleted++
            }
        }
        deleted
    }

    suspend fun saveCustomCoverImage(trackId: Long, sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: return@withContext null
            val compressed = compressArtworkIfNeeded(raw)
            val dir = File(context.filesDir, "covers").apply { mkdirs() }
            val outFile = File(dir, "cover_${trackId}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { it.write(compressed) }
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun attemptMediaStoreMetadataUpdate(
        track: Track,
        title: String,
        artist: String,
        album: String,
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.TITLE, title)
                put(MediaStore.Audio.Media.ARTIST, artist)
                put(MediaStore.Audio.Media.ALBUM, album)
            }
            context.contentResolver.update(track.contentUri, values, null, null)
        }
    }

    suspend fun loadLocalVideos(): List<LocalVideo> = withContext(Dispatchers.IO) {
        val videos = mutableListOf<LocalVideo>()
        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.TITLE)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
        }.toTypedArray()

        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Video.Media.DURATION} > 0",
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Video"
                    val dur = cursor.getLong(durCol).coerceAtLeast(0L)
                    val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val added = cursor.getLong(dateCol)
                    val bucket = if (bucketCol >= 0) cursor.getString(bucketCol) ?: "Galería" else "Galería"
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    videos.add(LocalVideo(id, title, dur, uri, size, added, bucket))
                }
            }
        }
        videos
    }

    suspend fun loadVideoFromPickerUri(uri: Uri): LocalVideo? = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, uri)
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            retriever.release()
            val name = queryDisplayName(context.contentResolver, uri)?.substringBeforeLast('.') ?: "Video seleccionado"
            LocalVideo(
                id = uri.toString().hashCode().toLong(),
                title = name,
                durationMs = dur,
                contentUri = uri,
                sizeBytes = 0L,
                dateAdded = System.currentTimeMillis() / 1000L,
                folderName = "Galería",
            )
        }.getOrNull()
    }

    suspend fun loadTrackFromUri(uri: Uri): Track? = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?: queryDisplayName(context.contentResolver, uri)?.substringBeforeLast('.')
                ?: "Audio local"
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }
                ?: "Archivo del teléfono"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() }
                ?: "USB / Carpeta local"
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
            retriever.release()

            Track(
                id = uri.toString().hashCode().toLong(),
                title = title,
                artist = artist,
                album = album,
                albumId = -1L,
                durationMs = duration,
                contentUri = uri,
                albumArtUri = null,
                formatLabel = extractFormatLabel(queryDisplayName(context.contentResolver, uri), mime),
                filePath = queryDisplayName(context.contentResolver, uri),
            )
        }.getOrNull()
    }

    suspend fun extractArtworkBytes(track: Track): ByteArray? = withContext(Dispatchers.IO) {
        val artUri = track.albumArtUri
        if (artUri != null && artUri.scheme == "file") {
            val fileBytes = runCatching {
                File(artUri.path ?: "").takeIf { it.exists() }?.readBytes()
            }.getOrNull()
            if (fileBytes != null && fileBytes.isNotEmpty()) {
                return@withContext compressArtworkIfNeeded(fileBytes)
            }
        }

        val embedded = runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, track.contentUri)
            val bytes = retriever.embeddedPicture
            retriever.release()
            bytes
        }.getOrNull()
        if (embedded != null && embedded.isNotEmpty()) {
            return@withContext compressArtworkIfNeeded(embedded)
        }

        if (artUri == null) return@withContext null
        runCatching {
            context.contentResolver.openInputStream(artUri)?.use { input ->
                val raw = input.readBytes()
                if (raw.isNotEmpty()) compressArtworkIfNeeded(raw) else null
            }
        }.getOrNull()
    }

    suspend fun extractLyrics(track: Track): String? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(track.contentUri)?.use { input ->
                val header = ByteArray(10)
                if (input.read(header) == 10 &&
                    header[0] == 'I'.code.toByte() &&
                    header[1] == 'D'.code.toByte() &&
                    header[2] == '3'.code.toByte()
                ) {
                    val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
                        ((header[7].toInt() and 0x7F) shl 14) or
                        ((header[8].toInt() and 0x7F) shl 7) or
                        (header[9].toInt() and 0x7F)
                    val safeSize = tagSize.coerceAtMost(512 * 1024)
                    val tagData = ByteArray(safeSize)
                    var readTotal = 0
                    while (readTotal < safeSize) {
                        val r = input.read(tagData, readTotal, safeSize - readTotal)
                        if (r <= 0) break
                        readTotal += r
                    }
                    parseUsltFromId3(tagData, readTotal)
                } else null
            }
        }.getOrNull()
    }

    private fun parseUsltFromId3(data: ByteArray, length: Int): String? {
        var pos = 0
        while (pos + 10 < length) {
            val frameId = String(data, pos, 4, Charsets.ISO_8859_1)
            if (frameId.isBlank() || frameId[0] == '\u0000') break
            val frameSize = ((data[pos + 4].toInt() and 0xFF) shl 24) or
                ((data[pos + 5].toInt() and 0xFF) shl 16) or
                ((data[pos + 6].toInt() and 0xFF) shl 8) or
                (data[pos + 7].toInt() and 0xFF)
            if (frameSize <= 0 || pos + 10 + frameSize > length) break
            if (frameId == "USLT" && frameSize > 5) {
                val payloadStart = pos + 10
                val encoding = data[payloadStart].toInt() and 0xFF
                var textStart = payloadStart + 4
                val charset = when (encoding) {
                    1, 2 -> Charsets.UTF_16
                    3 -> Charsets.UTF_8
                    else -> Charsets.ISO_8859_1
                }
                if (encoding == 1 || encoding == 2) {
                    while (textStart + 1 < payloadStart + frameSize) {
                        if (data[textStart] == 0.toByte() && data[textStart + 1] == 0.toByte()) {
                            textStart += 2
                            break
                        }
                        textStart += 2
                    }
                } else {
                    while (textStart < payloadStart + frameSize) {
                        if (data[textStart] == 0.toByte()) {
                            textStart++
                            break
                        }
                        textStart++
                    }
                }
                val textLen = (payloadStart + frameSize) - textStart
                if (textLen > 0) {
                    return String(data, textStart, textLen, charset).trim().takeIf { it.isNotBlank() }
                }
            }
            pos += 10 + frameSize
        }
        return null
    }

    fun groupAlbums(tracks: List<Track>): List<Album> {
        return tracks.groupBy { it.albumId to it.album }
            .map { (key, albumTracks) ->
                Album(
                    id = key.first,
                    title = key.second,
                    artist = albumTracks.firstOrNull()?.artist ?: "Artista desconocido",
                    artUri = albumTracks.firstNotNullOfOrNull { it.albumArtUri },
                    trackCount = albumTracks.size,
                )
            }
            .sortedBy { it.title.lowercase() }
    }

    fun groupArtists(tracks: List<Track>): List<Artist> {
        return tracks.groupBy { it.artist }
            .map { (artistName, artistTracks) ->
                Artist(
                    name = artistName,
                    trackCount = artistTracks.size,
                    albumCount = artistTracks.map { it.album }.distinct().size,
                    sampleArtUri = artistTracks.firstNotNullOfOrNull { it.albumArtUri },
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    /** Agrupa las canciones locales por género no vacío para la pantalla Explora por género. */
    fun groupGenres(tracks: List<Track>): List<GenreSummary> {
        return tracks.groupBy { resolveEffectiveGenre(it) }
            .filterValues { it.isNotEmpty() }
            .map { (genreName, list) ->
                GenreSummary(
                    name = genreName,
                    trackCount = list.size,
                    sampleArtUri = list.firstNotNullOfOrNull { it.albumArtUri },
                )
            }
            .sortedByDescending { it.trackCount }
    }

    fun resolveEffectiveGenre(track: Track): String {
        val raw = normalizeGenreLabel(track.genre)
        if (raw.isNotBlank()) return raw
        val haystack = "${track.folderName} ${track.album} ${track.title} ${track.artist}".lowercase()
        return when {
            haystack.contains("bachata") -> "Bachata"
            haystack.contains("merengue") -> "Merengue"
            haystack.contains("dembow") -> "Dembow"
            haystack.contains("salsa") -> "Salsa"
            haystack.contains("reggaeton") || haystack.contains("reggaetón") || haystack.contains("urbano") -> "Urbano"
            haystack.contains("balada") -> "Balada"
            haystack.contains("electronic") || haystack.contains("house") || haystack.contains("edm") -> "Electrónica"
            haystack.contains("rock") -> "Rock"
            haystack.contains("hip hop") || haystack.contains("rap") -> "Hip Hop"
            else -> "Sin género"
        }
    }

    private fun loadAudioGenreMap(resolver: ContentResolver): Map<Long, String> {
        val map = mutableMapOf<Long, String>()
        runCatching {
            val genresUri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
            resolver.query(
                genresUri,
                arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME),
                null,
                null,
                null,
            )?.use { gc ->
                val gidCol = gc.getColumnIndex(MediaStore.Audio.Genres._ID)
                val gnameCol = gc.getColumnIndex(MediaStore.Audio.Genres.NAME)
                if (gidCol < 0 || gnameCol < 0) return@use
                while (gc.moveToNext()) {
                    val gid = gc.getLong(gidCol)
                    val gname = gc.getString(gnameCol)?.trim().orEmpty()
                    if (gname.isBlank() || gname.startsWith("<")) continue
                    val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", gid)
                    resolver.query(
                        membersUri,
                        arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID),
                        null,
                        null,
                        null,
                    )?.use { mc ->
                        val aidCol = mc.getColumnIndex(MediaStore.Audio.Genres.Members.AUDIO_ID)
                        if (aidCol >= 0) {
                            while (mc.moveToNext()) {
                                val audioId = mc.getLong(aidCol)
                                if (!map.containsKey(audioId)) map[audioId] = gname
                            }
                        }
                    }
                }
            }
        }
        return map
    }

    private fun normalizeGenreLabel(raw: String): String {
        val clean = raw.trim()
        if (clean.isBlank() || clean.equals("<unknown>", ignoreCase = true)) return ""
        return when {
            clean.contains("bachata", ignoreCase = true) -> "Bachata"
            clean.contains("merengue", ignoreCase = true) -> "Merengue"
            clean.contains("dembow", ignoreCase = true) -> "Dembow"
            clean.contains("salsa", ignoreCase = true) -> "Salsa"
            clean.contains("reggaet", ignoreCase = true) || clean.contains("urban", ignoreCase = true) -> "Urbano"
            clean.contains("balad", ignoreCase = true) || clean.contains("bolero", ignoreCase = true) -> "Balada"
            clean.contains("electr", ignoreCase = true) || clean.contains("house", ignoreCase = true) -> "Electrónica"
            else -> clean.replaceFirstChar { it.uppercaseChar() }
        }
    }

    private fun normalizeFolderPath(raw: String?): String {
        val cleaned = raw?.trim('/')?.takeIf { it.isNotBlank() } ?: return "Music"
        return cleaned.removePrefix("storage/emulated/0/").ifBlank { "Music" }
    }

    private fun friendlyFolderName(folderPath: String): String {
        val lower = folderPath.lowercase()
        return when {
            lower.contains("whatsapp") -> "Audios de WhatsApp"
            lower.contains("ringtone") -> "Tonos de llamada"
            lower.contains("call") && lower.contains("record") -> "Grabaciones de llamadas"
            lower.contains("download") -> "Descargas"
            lower == "music" || lower.startsWith("music/") -> {
                val sub = folderPath.removePrefix("Music").trim('/')
                if (sub.isEmpty()) "Música" else sub.substringAfterLast('/')
            }
            lower.contains("record") -> "Grabaciones"
            else -> folderPath.substringAfterLast('/').ifBlank { folderPath }
        }
    }

    private fun extractFormatLabel(displayName: String?, mimeType: String?): String {
        val ext = displayName?.substringAfterLast('.', "")?.uppercase()
        if (!ext.isNullOrBlank() && ext.length in 2..5 && ext != displayName.uppercase()) return ext
        return when {
            mimeType?.contains("flac", ignoreCase = true) == true -> "FLAC"
            mimeType?.contains("mp4", ignoreCase = true) == true ||
                mimeType?.contains("aac", ignoreCase = true) == true -> "M4A"
            mimeType?.contains("wav", ignoreCase = true) == true -> "WAV"
            mimeType?.contains("ogg", ignoreCase = true) == true -> "OGG"
            else -> "MP3"
        }
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
        return runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun compressArtworkIfNeeded(raw: ByteArray): ByteArray {
        if (raw.size <= 350_000) return raw
        val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return raw
        val maxDim = 512
        val scale = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height, 1f)
        val targetW = (bmp.width * scale).toInt().coerceAtLeast(1)
        val targetH = (bmp.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bmp, targetW, targetH, true)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        if (scaled != bmp) bmp.recycle()
        return out.toByteArray()
    }
}
