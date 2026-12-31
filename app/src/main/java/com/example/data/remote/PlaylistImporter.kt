package com.example.data.remote

import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.SkyWaveDao
import com.example.model.CollectionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Imports public YouTube / YouTube Music and Spotify playlists straight into the local Room DB
 * with live progress callbacks. Spotify playlists are parsed from the public embed endpoint
 * without requiring paid API credentials.
 */
class PlaylistImporter(
    private val innerTubeClient: InnerTubeClient,
    private val dao: SkyWaveDao,
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    suspend fun importFromUrl(
        rawUrl: String,
        onProgress: (current: Int, total: Int, status: String) -> Unit = { _, _, _ -> }
    ): Result<String> = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        when {
            url.contains("spotify.com/playlist/", ignoreCase = true) -> importSpotifyPlaylist(url, onProgress)
            url.contains("list=", ignoreCase = true) -> importYouTubePlaylist(url, onProgress)
            else -> Result.failure(IllegalArgumentException("Please paste a valid YouTube or Spotify playlist URL."))
        }
    }

    private suspend fun importYouTubePlaylist(
        url: String,
        onProgress: (Int, Int, String) -> Unit
    ): Result<String> = runCatching {
        val listId = url.substringAfter("list=").substringBefore("&").trim()
        if (listId.isBlank()) error("Invalid YouTube playlist ID.")
        val browseId = if (listId.startsWith("VL")) listId else "VL$listId"
        onProgress(0, 1, "Fetching YouTube playlist…")
        val detail = innerTubeClient.fetchCollection(
            browseId = browseId,
            titleHint = "YouTube Import",
            typeHint = CollectionType.PLAYLIST
        ).getOrThrow()
        if (detail.tracks.isEmpty()) error("No playable tracks found in playlist.")
        val plId = dao.insertPlaylist(
            PlaylistEntity(name = detail.title, description = "Imported from YouTube")
        )
        detail.tracks.forEachIndexed { idx, track ->
            dao.insertPlaylistTrack(
                PlaylistTrackEntity(
                    playlistId = plId,
                    trackId = track.id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    thumbnailUrl = track.thumbnailUrl,
                    durationSec = track.durationSec,
                    isVideo = track.isVideo
                )
            )
            onProgress(idx + 1, detail.tracks.size, "Importing ${track.title}…")
        }
        "Imported \"${detail.title}\" (${detail.tracks.size} tracks)"
    }

    private suspend fun importSpotifyPlaylist(
        url: String,
        onProgress: (Int, Int, String) -> Unit
    ): Result<String> = runCatching {
        val playlistId = url.substringAfter("playlist/").substringBefore("?").substringBefore("/").trim()
        if (playlistId.isBlank()) error("Invalid Spotify playlist ID.")
        onProgress(0, 1, "Fetching Spotify playlist…")

        val req = Request.Builder()
            .url("https://open.spotify.com/embed/playlist/$playlistId")
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36")
            .build()

        val html = okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Spotify embed returned HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }

        val nextDataMatch = Regex("<script id=\"__NEXT_DATA__\" type=\"application/json\">(.*?)</script>", RegexOption.DOT_MATCHES_ALL)
            .find(html) ?: error("Could not parse public Spotify playlist data.")
        val root = JSONObject(nextDataMatch.groupValues[1])
        val entity = root.optJSONObject("props")
            ?.optJSONObject("pageProps")
            ?.optJSONObject("state")
            ?.optJSONObject("data")
            ?.optJSONObject("entity") ?: error("Spotify playlist entity missing.")

        val name = entity.optString("name").ifBlank { "Spotify Import" }
        val trackList = entity.optJSONArray("trackList") ?: error("Playlist has no visible tracks.")
        val plId = dao.insertPlaylist(
            PlaylistEntity(name = name, description = "Imported from Spotify")
        )

        var imported = 0
        for (i in 0 until trackList.length()) {
            val t = trackList.optJSONObject(i) ?: continue
            val title = t.optString("title").ifBlank { continue }
            val artist = t.optString("subtitle").ifBlank { "Spotify" }
            val durSec = (t.optLong("duration", 0L) / 1000L).coerceAtLeast(0L)
            onProgress(i + 1, trackList.length(), "Matching $title…")
            val matched = innerTubeClient.search("$title $artist").getOrNull()?.firstOrNull()
            dao.insertPlaylistTrack(
                PlaylistTrackEntity(
                    playlistId = plId,
                    trackId = matched?.id ?: "sp_${(title + artist).hashCode()}",
                    title = title,
                    artist = artist,
                    album = matched?.album.orEmpty(),
                    thumbnailUrl = matched?.thumbnailUrl.orEmpty(),
                    durationSec = if (durSec > 0L) durSec else (matched?.durationSec ?: 0L),
                    isVideo = false
                )
            )
            imported++
        }
        "Imported \"$name\" ($imported tracks from Spotify)"
    }
}
