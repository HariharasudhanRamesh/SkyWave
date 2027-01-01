package com.example.data.remote

import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.SkyWaveDao
import com.example.model.CollectionDetail
import com.example.model.CollectionType
import com.example.model.TrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Imports, saves, merges (with smart videoId deduplication), and re-syncs public YouTube /
 * YouTube Music and Spotify playlists directly into SkyWave's local Room DB with live progress.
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
    /**
     * Saves any in-app Collection (YouTube / YT Music / Piped / JioSaavn) as a brand-new
     * Library playlist preserving `sourceYoutubePlaylistId` for future Sync / Refresh!
     */
    suspend fun saveCollectionAsNewPlaylist(
        detail: CollectionDetail,
        customName: String,
        onProgress: (current: Int, total: Int, status: String) -> Unit = { _, _, _ -> }
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = customName.trim().ifBlank { detail.title.ifBlank { "Saved Playlist" } }
            val tracks = detail.tracks.distinctBy { it.id }
            if (tracks.isEmpty()) error("No tracks found to save.")
            val plId = dao.insertPlaylist(
                PlaylistEntity(
                    name = cleanName,
                    description = "Saved from YouTube • ${tracks.size} tracks",
                    sourceYoutubePlaylistId = detail.browseId.takeIf { it.isNotBlank() },
                    coverUrl = detail.thumbnailUrl
                )
            )
            val baseTime = System.currentTimeMillis()
            tracks.forEachIndexed { idx, track ->
                dao.insertPlaylistTrack(
                    PlaylistTrackEntity(
                        playlistId = plId,
                        trackId = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        thumbnailUrl = track.thumbnailUrl,
                        durationSec = track.durationSec,
                        isVideo = track.isVideo,
                        addedAt = baseTime - idx // preserve original playlist order!
                    )
                )
                onProgress(idx + 1, tracks.size, "Adding ${idx + 1}/${tracks.size} songs…")
            }
            "Saved \"$cleanName\" (${tracks.size} songs) to Library!"
        }
    }

    /**
     * Merges tracks into one or more existing Library playlists, skipping duplicate `trackId`s!
     */
    suspend fun mergeTracksIntoPlaylists(
        tracks: List<TrackItem>,
        targetPlaylistIds: List<Long>,
        onProgress: (current: Int, total: Int, status: String) -> Unit = { _, _, _ -> }
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (targetPlaylistIds.isEmpty()) error("Select at least one playlist.")
            val cleanTracks = tracks.distinctBy { it.id }
            if (cleanTracks.isEmpty()) error("No tracks to add.")
            var totalAdded = 0
            var totalSkipped = 0
            var lastPlaylistName = "playlist"
            val totalOps = cleanTracks.size * targetPlaylistIds.size
            var doneOps = 0
            val baseTime = System.currentTimeMillis()

            for (plId in targetPlaylistIds) {
                val pl = dao.getPlaylistById(plId) ?: continue
                lastPlaylistName = pl.name
                val existingIds = dao.getPlaylistTrackIds(plId).toSet()
                var addedHere = 0
                cleanTracks.forEachIndexed { idx, track ->
                    doneOps++
                    if (track.id in existingIds) {
                        totalSkipped++
                    } else {
                        dao.insertPlaylistTrack(
                            PlaylistTrackEntity(
                                playlistId = plId,
                                trackId = track.id,
                                title = track.title,
                                artist = track.artist,
                                album = track.album,
                                thumbnailUrl = track.thumbnailUrl,
                                durationSec = track.durationSec,
                                isVideo = track.isVideo,
                                addedAt = baseTime - idx
                            )
                        )
                        totalAdded++
                        addedHere++
                    }
                    onProgress(doneOps, totalOps, "Adding $doneOps/$totalOps songs…")
                }
                if (pl.coverUrl.isBlank() && cleanTracks.firstOrNull()?.thumbnailUrl?.isNotBlank() == true) {
                    dao.updatePlaylist(pl.copy(coverUrl = cleanTracks.first().thumbnailUrl))
                }
            }
            if (targetPlaylistIds.size == 1) {
                val dupNote = if (totalSkipped > 0) " ($totalSkipped duplicate${if (totalSkipped == 1) "" else "s"} skipped)" else ""
                "Added $totalAdded song${if (totalAdded == 1) "" else "s"} to \"$lastPlaylistName\"$dupNote"
            } else {
                val dupNote = if (totalSkipped > 0) " ($totalSkipped duplicates skipped)" else ""
                "Added $totalAdded songs across ${targetPlaylistIds.size} playlists$dupNote"
            }
        }
    }

    /**
     * Re-syncs a previously saved YouTube playlist (`sourceYoutubePlaylistId`) and pulls newly added songs!
     */
    suspend fun syncYoutubePlaylist(
        playlist: PlaylistEntity,
        onProgress: (current: Int, total: Int, status: String) -> Unit = { _, _, _ -> }
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceId = playlist.sourceYoutubePlaylistId?.takeIf { it.isNotBlank() }
                ?: error("This playlist is not linked to a YouTube playlist.")
            onProgress(0, 1, "Checking YouTube for new songs…")
            val detail = innerTubeClient.fetchCollection(
                browseId = sourceId,
                titleHint = playlist.name,
                thumbHint = playlist.coverUrl,
                typeHint = CollectionType.PLAYLIST
            ).getOrThrow()
            mergeTracksIntoPlaylists(detail.tracks, listOf(playlist.id), onProgress).getOrThrow()
        }
    }

    suspend fun importFromUrl(
        rawUrl: String,
        targetPlaylistId: Long? = null,
        onProgress: (current: Int, total: Int, status: String) -> Unit = { _, _, _ -> }
    ): Result<String> = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        when {
            url.contains("spotify.com/playlist/", ignoreCase = true) -> importSpotifyPlaylist(url, targetPlaylistId, onProgress)
            url.contains("list=", ignoreCase = true) -> importYouTubePlaylist(url, targetPlaylistId, onProgress)
            else -> Result.failure(IllegalArgumentException("Please paste a valid YouTube or Spotify playlist URL."))
        }
    }

    private suspend fun importYouTubePlaylist(
        url: String,
        targetPlaylistId: Long?,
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
        if (targetPlaylistId != null) {
            mergeTracksIntoPlaylists(detail.tracks, listOf(targetPlaylistId), onProgress).getOrThrow()
        } else {
            saveCollectionAsNewPlaylist(detail, detail.title, onProgress).getOrThrow()
        }
    }

    private suspend fun importSpotifyPlaylist(
        url: String,
        targetPlaylistId: Long?,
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
        val plId = targetPlaylistId ?: dao.insertPlaylist(
            PlaylistEntity(name = name, description = "Imported from Spotify")
        )
        val existingIds = if (targetPlaylistId != null) dao.getPlaylistTrackIds(targetPlaylistId).toSet() else emptySet()

        var imported = 0
        var skipped = 0
        val baseTime = System.currentTimeMillis()
        for (i in 0 until trackList.length()) {
            val t = trackList.optJSONObject(i) ?: continue
            val title = t.optString("title").ifBlank { continue }
            val artist = t.optString("subtitle").ifBlank { "Spotify" }
            val durSec = (t.optLong("duration", 0L) / 1000L).coerceAtLeast(0L)
            onProgress(i + 1, trackList.length(), "Matching ${i + 1}/${trackList.length()}: $title…")
            val matched = innerTubeClient.search("$title $artist").getOrNull()?.firstOrNull()
            val tid = matched?.id ?: "sp_${(title + artist).hashCode()}"
            if (tid in existingIds) {
                skipped++
                continue
            }
            dao.insertPlaylistTrack(
                PlaylistTrackEntity(
                    playlistId = plId,
                    trackId = tid,
                    title = title,
                    artist = artist,
                    album = matched?.album.orEmpty(),
                    thumbnailUrl = matched?.thumbnailUrl.orEmpty(),
                    durationSec = if (durSec > 0L) durSec else (matched?.durationSec ?: 0L),
                    isVideo = false,
                    addedAt = baseTime - i
                )
            )
            imported++
        }
        val dupNote = if (skipped > 0) " ($skipped duplicates skipped)" else ""
        "Imported $imported tracks from Spotify$dupNote"
    }
}
