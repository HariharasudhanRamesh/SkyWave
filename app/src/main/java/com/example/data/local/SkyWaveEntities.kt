package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.MediaItemType
import com.example.model.TrackItem

@Entity(tableName = "liked_tracks")
data class LikedTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val thumbnailUrl: String,
    val durationSec: Long,
    val isVideo: Boolean,
    val likedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history_tracks")
data class HistoryTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val thumbnailUrl: String,
    val durationSec: Long,
    val isVideo: Boolean,
    val playCount: Int = 1,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val sourceYoutubePlaylistId: String? = null,
    val coverUrl: String = ""
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"]
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val thumbnailUrl: String,
    val durationSec: Long,
    val isVideo: Boolean,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloaded_tracks")
data class DownloadedTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val thumbnailUrl: String,
    val durationSec: Long,
    val isVideo: Boolean,
    val localFilePath: String,
    val localLyricsPath: String? = null,
    val fileSizeBytes: Long = 0L,
    val qualityBadge: String = "AAC",
    val downloadedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)

fun LikedTrackEntity.toTrackItem() = TrackItem(
    id = id, title = title, artist = artist, album = album,
    thumbnailUrl = thumbnailUrl, durationSec = durationSec, isVideo = isVideo,
    type = if (isVideo) MediaItemType.VIDEO else MediaItemType.SONG
)

fun TrackItem.toLikedEntity() = LikedTrackEntity(
    id = id, title = title, artist = artist, album = album,
    thumbnailUrl = thumbnailUrl, durationSec = durationSec, isVideo = isVideo
)

fun HistoryTrackEntity.toTrackItem() = TrackItem(
    id = id, title = title, artist = artist, album = album,
    thumbnailUrl = thumbnailUrl, durationSec = durationSec, isVideo = isVideo,
    type = if (isVideo) MediaItemType.VIDEO else MediaItemType.SONG
)

fun TrackItem.toHistoryEntity(playCount: Int = 1) = HistoryTrackEntity(
    id = id, title = title, artist = artist, album = album,
    thumbnailUrl = thumbnailUrl, durationSec = durationSec, isVideo = isVideo,
    playCount = playCount
)

fun PlaylistTrackEntity.toTrackItem() = TrackItem(
    id = trackId, title = title, artist = artist, album = album,
    thumbnailUrl = thumbnailUrl, durationSec = durationSec, isVideo = isVideo,
    type = if (isVideo) MediaItemType.VIDEO else MediaItemType.SONG
)

fun DownloadedTrackEntity.toTrackItem() = TrackItem(
    id = id, title = title, artist = artist, album = album,
    thumbnailUrl = thumbnailUrl, durationSec = durationSec, isVideo = isVideo,
    type = if (isVideo) MediaItemType.VIDEO else MediaItemType.SONG,
    localPath = localFilePath,
    localLyricsPath = localLyricsPath
)
