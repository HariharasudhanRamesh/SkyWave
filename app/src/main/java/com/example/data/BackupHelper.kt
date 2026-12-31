package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.local.HistoryTrackEntity
import com.example.data.local.LikedTrackEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.SkyWaveDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Cookie-free JSON Backup/Restore & M3U/M3U8/CSV playlist import/export helper
 * enforcing a strict 16 MB streaming read cap (matching LastWave-Native v5.5.0).
 */
class BackupHelper(private val dao: SkyWaveDao) {

    companion object {
        const val MAX_IMPORT_BYTES = 16 * 1024 * 1024 // 16 MB safety cap

        fun readStreamCapped(input: InputStream, maxBytes: Int = MAX_IMPORT_BYTES): Result<String> = runCatching {
            val buffer = ByteArray(16 * 1024)
            val out = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val n = input.read(buffer)
                if (n == -1) break
                total += n
                if (total > maxBytes) {
                    error("File exceeds 16 MB safety limit.")
                }
                out.write(buffer, 0, n)
            }
            out.toString(Charsets.UTF_8.name())
        }
    }

    suspend fun exportJsonBackup(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "SkyWave")
        root.put("version", 2)
        root.put("cookieFree", true)
        root.put("exportedAt", System.currentTimeMillis())

        val likedArr = JSONArray()
        dao.getAllLikedSnapshot().forEach { t ->
            likedArr.put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("artist", t.artist)
                put("album", t.album)
                put("thumbnailUrl", t.thumbnailUrl)
                put("durationSec", t.durationSec)
                put("isVideo", t.isVideo)
                put("likedAt", t.likedAt)
            })
        }
        root.put("liked", likedArr)

        val histArr = JSONArray()
        dao.getAllHistorySnapshot().forEach { h ->
            histArr.put(JSONObject().apply {
                put("id", h.id)
                put("title", h.title)
                put("artist", h.artist)
                put("album", h.album)
                put("thumbnailUrl", h.thumbnailUrl)
                put("durationSec", h.durationSec)
                put("isVideo", h.isVideo)
                put("playCount", h.playCount)
                put("playedAt", h.playedAt)
            })
        }
        root.put("history", histArr)

        val plArr = JSONArray()
        dao.getAllPlaylistsSnapshot().forEach { pl ->
            val tracksArr = JSONArray()
            dao.getPlaylistTracksSnapshot(pl.id).forEach { pt ->
                tracksArr.put(JSONObject().apply {
                    put("trackId", pt.trackId)
                    put("title", pt.title)
                    put("artist", pt.artist)
                    put("album", pt.album)
                    put("thumbnailUrl", pt.thumbnailUrl)
                    put("durationSec", pt.durationSec)
                    put("isVideo", pt.isVideo)
                    put("addedAt", pt.addedAt)
                })
            }
            plArr.put(JSONObject().apply {
                put("name", pl.name)
                put("description", pl.description)
                put("createdAt", pl.createdAt)
                put("tracks", tracksArr)
            })
        }
        root.put("playlists", plArr)
        root.toString(2)
    }

    suspend fun importJsonBackupFromUri(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                readStreamCapped(stream).getOrThrow()
            } ?: error("Cannot open selected file")
        }.getOrElse { return@withContext Result.failure(it) }
        importJsonBackup(text)
    }

    suspend fun importJsonBackup(jsonText: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonText)
            var restoredLiked = 0
            var restoredPlaylists = 0
            var restoredHistory = 0

            root.optJSONArray("liked")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    dao.upsertLiked(
                        LikedTrackEntity(
                            id = id,
                            title = o.optString("title"),
                            artist = o.optString("artist"),
                            album = o.optString("album"),
                            thumbnailUrl = o.optString("thumbnailUrl"),
                            durationSec = o.optLong("durationSec", 0L),
                            isVideo = o.optBoolean("isVideo", false),
                            likedAt = o.optLong("likedAt", System.currentTimeMillis())
                        )
                    )
                    restoredLiked++
                }
            }

            root.optJSONArray("history")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    dao.upsertHistory(
                        HistoryTrackEntity(
                            id = id,
                            title = o.optString("title"),
                            artist = o.optString("artist"),
                            album = o.optString("album"),
                            thumbnailUrl = o.optString("thumbnailUrl"),
                            durationSec = o.optLong("durationSec", 0L),
                            isVideo = o.optBoolean("isVideo", false),
                            playCount = o.optInt("playCount", 1),
                            playedAt = o.optLong("playedAt", System.currentTimeMillis())
                        )
                    )
                    restoredHistory++
                }
            }

            root.optJSONArray("playlists")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val newId = dao.insertPlaylist(
                        PlaylistEntity(
                            name = o.optString("name", "Imported Playlist"),
                            description = o.optString("description"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    val tArr = o.optJSONArray("tracks") ?: JSONArray()
                    for (j in 0 until tArr.length()) {
                        val t = tArr.optJSONObject(j) ?: continue
                        val tId = t.optString("trackId").ifBlank { continue }
                        dao.insertPlaylistTrack(
                            PlaylistTrackEntity(
                                playlistId = newId,
                                trackId = tId,
                                title = t.optString("title"),
                                artist = t.optString("artist"),
                                album = t.optString("album"),
                                thumbnailUrl = t.optString("thumbnailUrl"),
                                durationSec = t.optLong("durationSec", 0L),
                                isVideo = t.optBoolean("isVideo", false),
                                addedAt = t.optLong("addedAt", System.currentTimeMillis())
                            )
                        )
                    }
                    restoredPlaylists++
                }
            }
            "Restored $restoredLiked liked, $restoredPlaylists playlists, $restoredHistory history tracks"
        }
    }

    suspend fun importPlaylistFromUri(
        context: Context,
        uri: Uri,
        fallbackName: String = "Imported Playlist"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                readStreamCapped(stream).getOrThrow()
            } ?: error("Unable to open playlist file")
            val trimmed = content.trim()
            if (trimmed.startsWith("#EXTM3U") || trimmed.contains("#EXTINF:")) {
                importM3u8(trimmed, fallbackName)
            } else {
                importCsv(trimmed, fallbackName)
            }
        }
    }

    private suspend fun importM3u8(text: String, fallbackName: String): String {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        var currentPlaylistId: Long? = null
        var pendingTitle = ""
        var pendingArtist = ""
        var pendingDur = 0L
        var importedCount = 0
        var playlistCount = 0

        suspend fun ensurePlaylist(name: String): Long {
            val id = dao.insertPlaylist(PlaylistEntity(name = name, description = "Imported from M3U8"))
            playlistCount++
            return id
        }

        for (line in lines) {
            when {
                line.startsWith("#PLAYLIST:", ignoreCase = true) -> {
                    val plName = line.substringAfter(":").trim().ifBlank { fallbackName }
                    currentPlaylistId = ensurePlaylist(plName)
                }
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val meta = line.substringAfter("#EXTINF:")
                    pendingDur = meta.substringBefore(",").toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                    val label = meta.substringAfter(",", "").trim()
                    if (label.contains(" - ")) {
                        pendingArtist = label.substringBefore(" - ").trim()
                        pendingTitle = label.substringAfter(" - ").trim()
                    } else {
                        pendingArtist = "Imported"
                        pendingTitle = label
                    }
                }
                line.startsWith("#") -> Unit
                else -> {
                    val targetPl = currentPlaylistId ?: ensurePlaylist(fallbackName).also { currentPlaylistId = it }
                    val extractedId = when {
                        line.contains("v=") -> line.substringAfter("v=").substringBefore("&")
                        line.startsWith("saavn_") -> line
                        else -> "imp_${line.hashCode()}"
                    }
                    dao.insertPlaylistTrack(
                        PlaylistTrackEntity(
                            playlistId = targetPl,
                            trackId = extractedId,
                            title = pendingTitle.ifBlank { line.substringAfterLast('/') },
                            artist = pendingArtist.ifBlank { "Imported" },
                            album = "",
                            thumbnailUrl = "",
                            durationSec = pendingDur,
                            isVideo = false
                        )
                    )
                    pendingTitle = ""
                    pendingArtist = ""
                    pendingDur = 0L
                    importedCount++
                }
            }
        }
        return "Imported $importedCount tracks into $playlistCount playlist(s)"
    }

    private suspend fun importCsv(text: String, fallbackName: String): String {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) error("CSV file is empty")
        val hasHeader = lines.first().contains("title", ignoreCase = true) ||
            lines.first().contains("track", ignoreCase = true)
        val dataLines = if (hasHeader) lines.drop(1) else lines
        val plId = dao.insertPlaylist(PlaylistEntity(name = fallbackName, description = "Imported from CSV"))
        var imported = 0
        for (row in dataLines) {
            val cols = parseCsvLine(row)
            val title = cols.getOrNull(0)?.trim().orEmpty()
            if (title.isBlank()) continue
            val artist = cols.getOrNull(1)?.trim().orEmpty().ifBlank { "Imported" }
            val album = cols.getOrNull(2)?.trim().orEmpty()
            val id = cols.getOrNull(3)?.trim().orEmpty().ifBlank { "csv_${(title + artist).hashCode()}" }
            dao.insertPlaylistTrack(
                PlaylistTrackEntity(
                    playlistId = plId,
                    trackId = id,
                    title = title,
                    artist = artist,
                    album = album,
                    thumbnailUrl = "",
                    durationSec = 0L,
                    isVideo = false
                )
            )
            imported++
        }
        return "Imported $imported tracks from CSV into \"$fallbackName\""
    }

    private fun parseCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    out.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        out.add(sb.toString())
        return out
    }

    suspend fun exportM3u8Playlists(): String = withContext(Dispatchers.IO) {
        buildString {
            appendLine("#EXTM3U")
            appendLine("#PLAYLIST:SkyWave Export")
            val liked = dao.getAllLikedSnapshot()
            liked.forEach { t ->
                appendLine("#EXTINF:${t.durationSec},${t.artist} - ${t.title}")
                appendLine(if (t.id.startsWith("saavn_")) t.id else "https://music.youtube.com/watch?v=${t.id}")
            }
            dao.getAllPlaylistsSnapshot().forEach { pl ->
                appendLine("#PLAYLIST:${pl.name}")
                dao.getPlaylistTracksSnapshot(pl.id).forEach { pt ->
                    appendLine("#EXTINF:${pt.durationSec},${pt.artist} - ${pt.title}")
                    appendLine(if (pt.trackId.startsWith("saavn_")) pt.trackId else "https://music.youtube.com/watch?v=${pt.trackId}")
                }
            }
        }
    }
}
