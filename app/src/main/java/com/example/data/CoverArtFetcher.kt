package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import com.example.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class CoverArtFetcher(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /**
     * Queries public MusicBrainz + Cover Art Archive APIs (the ONLY internet feature in Retumbero RD).
     * Returns local file path in filesDir/covers/ or null if not found.
     */
    suspend fun fetchCoverForTrack(track: Track): String? = withContext(Dispatchers.IO) {
        if (!isOnline()) return@withContext null

        val cleanTitle = track.title.replace(Regex("\\([^)]*\\)"), "").trim()
        val cleanArtist = if (track.artist.contains("desconocido", ignoreCase = true)) "" else track.artist.trim()
        val query = buildString {
            append("recording:\"")
            append(cleanTitle)
            append("\"")
            if (cleanArtist.isNotEmpty()) {
                append(" AND artist:\"")
                append(cleanArtist)
                append("\"")
            }
        }
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val searchUrl = "https://musicbrainz.org/ws/2/recording/?query=$encodedQuery&limit=5&fmt=json"

        val searchJson = httpGetString(searchUrl) ?: return@withContext null
        val releaseIds = extractReleaseIds(searchJson)

        for (releaseId in releaseIds) {
            val coverUrl = "https://coverartarchive.org/release/$releaseId/front-500"
            val bytes = httpGetBytesFollowRedirects(coverUrl)
            if (bytes != null && bytes.size > 1024) {
                val dir = File(context.filesDir, "covers").apply { mkdirs() }
                val file = File(dir, "auto_cover_${track.id}_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { it.write(bytes) }
                return@withContext file.absolutePath
            }
        }
        null
    }

    private fun extractReleaseIds(rawJson: String): List<String> {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val recordings = root["recordings"]?.jsonArray ?: return emptyList()
            val ids = linkedSetOf<String>()
            for (rec in recordings) {
                val releases = rec.jsonObject["releases"]?.jsonArray ?: continue
                for (rel in releases) {
                    val id = rel.jsonObject["id"]?.jsonPrimitive?.content
                    if (!id.isNullOrBlank()) ids.add(id)
                }
            }
            ids.take(4)
        }.getOrDefault(emptyList())
    }

    private fun httpGetString(urlStr: String): String? {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 8000
                setRequestProperty("User-Agent", "RetumberoRD/1.0 (LMProduce)")
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun httpGetBytesFollowRedirects(urlStr: String, depth: Int = 0): ByteArray? {
        if (depth > 4) return null
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 7000
                readTimeout = 10000
                setRequestProperty("User-Agent", "RetumberoRD/1.0 (LMProduce)")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: return null
                    conn.disconnect()
                    return httpGetBytesFollowRedirects(loc, depth + 1)
                }
                if (code in 200..299) {
                    conn.inputStream.use { it.readBytes() }
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    fun fileUriFromPath(path: String): Uri = Uri.fromFile(File(path))
}
