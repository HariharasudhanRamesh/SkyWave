package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DownloadedTrackEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.toTrackItem
import com.example.model.TrackItem
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.LibraryActionModalSheet
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.LocalSkyWaveGlass

private enum class LibraryTab(val label: String) {
    SONGS("Songs"),
    LIKED("Liked"),
    DOWNLOADS("Downloads"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    LOCAL("Local"),
    HISTORY("History")
}

@Composable
fun LibraryScreen(
    likedTracks: List<TrackItem>,
    downloads: List<DownloadedTrackEntity>,
    playlists: List<PlaylistEntity>,
    historyTracks: List<TrackItem>,
    localTracks: List<TrackItem> = emptyList(),
    localFolderLinked: Boolean = false,
    currentTrackId: String?,
    isPlaying: Boolean,
    bottomPadding: PaddingValues,
    onPlayTrack: (TrackItem, List<TrackItem>) -> Unit,
    onTrackMoreClick: (TrackItem) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onImportPlaylistClick: () -> Unit = {},
    onImportPlaylistUrl: (
        url: String,
        onProgress: (current: Int, total: Int, status: String) -> Unit,
        onResult: (Result<String>) -> Unit
    ) -> Unit = { _, _, _ -> },
    onPickLocalFolderClick: () -> Unit = {},
    onOpenPlaylist: (PlaylistEntity) -> Unit,
    onDeletePlaylist: (PlaylistEntity) -> Unit,
    onDeleteDownload: (DownloadedTrackEntity) -> Unit,
    onClearHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    var selectedTab by remember { mutableStateOf(LibraryTab.LIKED) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showUrlImportDialog by remember { mutableStateOf(false) }
    var importUrlInput by remember { mutableStateOf("") }
    var isImportingUrl by remember { mutableStateOf(false) }
    var importProgress by remember { mutableStateOf(0f) }
    var importStatus by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var newPlaylistName by remember { mutableStateOf("") }

    val allSongs = remember(likedTracks, downloads, localTracks) {
        (likedTracks + downloads.map { it.toTrackItem() } + localTracks).distinctBy { it.id }
    }
    val groupedAlbums = remember(allSongs) {
        allSongs.filter { it.album.isNotBlank() }.groupBy { it.album }.entries.sortedByDescending { it.value.size }
    }
    val groupedArtists = remember(allSongs) {
        allSongs.filter { it.artist.isNotBlank() }.groupBy { it.artist }.entries.sortedByDescending { it.value.size }
    }
    val totalDownloadMb = remember(downloads) {
        downloads.sumOf { it.fileSizeBytes } / (1024.0 * 1024.0)
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${likedTracks.size} liked • ${downloads.size} offline • ${localTracks.size} local",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = {
                    importError = null
                    importStatus = ""
                    importProgress = 0f
                    showUrlImportDialog = true
                },
                modifier = Modifier.testTag("import_url_playlist_button")
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = "Import Spotify or YouTube playlist", tint = glass.accentBright)
            }
            IconButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("create_playlist_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create playlist", tint = glass.accent)
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("library_settings_button")
            ) {
                Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.cd_settings))
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            items(LibraryTab.entries) { tab ->
                GlassFilterChip(
                    label = tab.label,
                    selected = tab == selectedTab,
                    onClick = { selectedTab = tab },
                    modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 6.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (selectedTab) {
                LibraryTab.SONGS -> {
                    if (allSongs.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                Icons.Filled.MusicNote,
                                "No songs in library yet",
                                "Like, download, or link a local SAF folder to gather all songs here."
                            )
                        }
                    } else {
                        items(allSongs, key = { "all_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying,
                                onClick = { onPlayTrack(track, allSongs) },
                                onMoreClick = { onTrackMoreClick(track) }
                            )
                        }
                    }
                }

                LibraryTab.LIKED -> {
                    if (likedTracks.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                Icons.Filled.Favorite,
                                "No liked songs yet",
                                "Tap the heart icon inside the player to save your favorites."
                            )
                        }
                    } else {
                        items(likedTracks, key = { "liked_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying,
                                onClick = { onPlayTrack(track, likedTracks) },
                                onMoreClick = { onTrackMoreClick(track) }
                            )
                        }
                    }
                }

                LibraryTab.DOWNLOADS -> {
                    if (downloads.isNotEmpty()) {
                        item {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.DownloadDone, contentDescription = null, tint = glass.accent)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = String.format("Offline storage: %.1f MB (%d tracks + synced LRC)", totalDownloadMb, downloads.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    if (downloads.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                Icons.Filled.DownloadDone,
                                "No offline downloads",
                                "Download any song or whole album to play offline with saved synced lyrics."
                            )
                        }
                    } else {
                        val trackList = downloads.map { it.toTrackItem() }
                        items(downloads, key = { "dl_${it.id}" }) { entity ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TrackRowItem(
                                    track = entity.toTrackItem(),
                                    isCurrent = entity.id == currentTrackId,
                                    isPlaying = isPlaying,
                                    onClick = { onPlayTrack(entity.toTrackItem(), trackList) },
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteDownload(entity) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete download", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                LibraryTab.ALBUMS -> {
                    if (groupedAlbums.isEmpty()) {
                        item {
                            EmptyLibraryCard(Icons.Filled.Album, "No albums saved", "Like or download tracks to group them by album.")
                        }
                    } else {
                        items(groupedAlbums, key = { "alb_${it.key}" }) { (album, tracks) ->
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                onClick = { onPlayTrack(tracks.first(), tracks) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(glass.accent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Album, contentDescription = null, tint = glass.accent)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(album, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                        Text("${tracks.size} track(s) • ${tracks.first().artist}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.ARTISTS -> {
                    if (groupedArtists.isEmpty()) {
                        item {
                            EmptyLibraryCard(Icons.Filled.Person, "No artists saved", "Your saved artists will automatically group here.")
                        }
                    } else {
                        items(groupedArtists, key = { "art_${it.key}" }) { (artist, tracks) ->
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                onClick = { onPlayTrack(tracks.first(), tracks) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(46.dp).clip(CircleShape).background(glass.accent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Person, contentDescription = null, tint = glass.accent)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(artist, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                        Text("${tracks.size} track(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.PLAYLISTS -> {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            onClick = {
                                importError = null
                                importStatus = ""
                                importProgress = 0f
                                showUrlImportDialog = true
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.QueueMusic, contentDescription = null, tint = glass.accent)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Import Spotify / YouTube Playlist", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("Paste any public Spotify or YouTube Music URL", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    item {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            onClick = onImportPlaylistClick
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, tint = glass.accentBright)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Import M3U / M3U8 / CSV Playlist", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("Zero-permission import with 16 MB safety cap", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (playlists.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                Icons.Filled.QueueMusic,
                                "No playlists yet",
                                "Create your own playlist with + or import an M3U/CSV file above."
                            )
                        }
                    } else {
                        items(playlists, key = { "pl_${it.id}" }) { pl ->
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                onClick = { onOpenPlaylist(pl) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(glass.accent.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.QueueMusic, contentDescription = null, tint = glass.accent)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text(pl.description.ifBlank { "Custom Playlist" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeletePlaylist(pl) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete playlist", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.LOCAL -> {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            onClick = onPickLocalFolderClick
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = glass.accent)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (localFolderLinked) "Change Local Music Folder" else "Select Local Music Folder",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        "Uses Android Storage Access Framework — no broad storage permission",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    if (localTracks.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                Icons.Filled.FolderOpen,
                                if (localFolderLinked) "No audio files found" else "Local Songs Folder",
                                "Pick any folder with MP3, M4A, FLAC, WAV, or OPUS files to play natively in SkyWave."
                            )
                        }
                    } else {
                        items(localTracks, key = { "loc_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying,
                                onClick = { onPlayTrack(track, localTracks) },
                                onMoreClick = { onTrackMoreClick(track) }
                            )
                        }
                    }
                }

                LibraryTab.HISTORY -> {
                    if (historyTracks.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = onClearHistory) {
                                    Text("Clear history", color = glass.accent)
                                }
                            }
                        }
                    }
                    if (historyTracks.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                Icons.Filled.History,
                                "No listening history",
                                "Songs and videos you play will appear here automatically."
                            )
                        }
                    } else {
                        items(historyTracks, key = { "hist_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying,
                                onClick = { onPlayTrack(track, historyTracks) },
                                onMoreClick = { onTrackMoreClick(track) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        LibraryActionModalSheet(
            localFolderLinked = localFolderLinked,
            onCreatePlaylist = { name ->
                onCreatePlaylist(name)
                newPlaylistName = ""
            },
            onImportPlaylist = onImportPlaylistClick,
            onPickLocalFolder = onPickLocalFolderClick,
            onClearHistory = onClearHistory,
            onDismiss = { showCreateDialog = false }
        )
    }

    if (showUrlImportDialog) {
        AlertDialog(
            onDismissRequest = { if (!isImportingUrl) showUrlImportDialog = false },
            title = {
                Text(
                    "Import Spotify / YouTube Playlist",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Paste any public Spotify or YouTube / YouTube Music playlist URL. Tracks will be matched and saved directly to your Library.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = importUrlInput,
                        onValueChange = {
                            importUrlInput = it
                            importError = null
                        },
                        label = { Text("Playlist URL") },
                        placeholder = { Text("https://open.spotify.com/playlist/...") },
                        singleLine = true,
                        enabled = !isImportingUrl,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isImportingUrl) {
                        LinearProgressIndicator(
                            progress = { importProgress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = glass.accent
                        )
                    }
                    if (importStatus.isNotBlank()) {
                        Text(
                            text = importStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.accent
                        )
                    }
                    importError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isImportingUrl && importUrlInput.isNotBlank(),
                    onClick = {
                        isImportingUrl = true
                        importError = null
                        importProgress = 0.05f
                        importStatus = "Starting import…"
                        onImportPlaylistUrl(
                            importUrlInput.trim(),
                            { cur, tot, msg ->
                                importProgress = if (tot > 0) cur.toFloat() / tot.toFloat() else 0.4f
                                importStatus = msg
                            },
                            { res ->
                                isImportingUrl = false
                                res.onSuccess { msg ->
                                    importStatus = msg
                                    importUrlInput = ""
                                    selectedTab = LibraryTab.PLAYLISTS
                                    showUrlImportDialog = false
                                }.onFailure { err ->
                                    importError = err.message ?: "Failed to import playlist."
                                    importStatus = ""
                                }
                            }
                        )
                    }
                ) {
                    Text(if (isImportingUrl) "Importing…" else "Import")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isImportingUrl,
                    onClick = { showUrlImportDialog = false }
                ) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun EmptyLibraryCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    val glass = LocalSkyWaveGlass.current
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = glass.accent, modifier = Modifier.size(38.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
