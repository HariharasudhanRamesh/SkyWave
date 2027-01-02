package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.DownloadedTrackEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.toTrackItem
import com.example.model.DownloadStatus
import com.example.model.TrackItem
import com.example.ui.components.ArtworkImage
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.LibraryActionModalSheet
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.LocalSkyWaveGlass
import java.util.Locale

private enum class LibraryFilter(val label: String) {
    ALL("All"),
    LIKED("Liked"),
    YT_MUSIC("YT Music"),
    SPOTIFY("Spotify"),
    DOWNLOADS("Downloads"),
    LOCAL("Local"),
    HISTORY("History")
}

private enum class PlaylistSort(val label: String) {
    RECENT("Recent"),
    NAME("A–Z"),
    TRACKS("Tracks")
}

@Composable
fun LibraryScreen(
    likedTracks: List<TrackItem>,
    downloads: List<DownloadedTrackEntity>,
    activeDownloads: Map<String, TrackItem> = emptyMap(),
    downloadStatuses: Map<String, DownloadStatus> = emptyMap(),
    playlists: List<PlaylistEntity>,
    playlistMeta: Map<Long, Pair<Int, List<String>>> = emptyMap(),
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
    onSyncPlaylist: (PlaylistEntity) -> Unit = {},
    sharedImportUrl: String? = null,
    onSharedImportUrlConsumed: () -> Unit = {},
    onCancelDownload: (String) -> Unit = {},
    onPauseDownload: (String) -> Unit = {},
    onResumeDownload: (TrackItem) -> Unit = {},
    onRetryDownload: (TrackItem) -> Unit = {},
    onCancelAllDownloads: () -> Unit = {},
    onDeleteDownload: (DownloadedTrackEntity) -> Unit,
    onClearHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onGenerateAiPlaylist: ((com.example.data.AiMoodPreset, (Result<String>) -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(PlaylistSort.RECENT) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showAiMoodDialog by remember { mutableStateOf(false) }
    var isGeneratingAi by remember { mutableStateOf(false) }
    var aiGenMessage by remember { mutableStateOf("") }
    var showUrlImportDialog by remember { mutableStateOf(false) }
    var importUrlInput by remember { mutableStateOf("") }
    var isImportingUrl by remember { mutableStateOf(false) }
    var importProgress by remember { mutableStateOf(0f) }
    var importStatus by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(sharedImportUrl) {
        if (!sharedImportUrl.isNullOrBlank()) {
            importUrlInput = sharedImportUrl
            importError = null
            showUrlImportDialog = true
            onSharedImportUrlConsumed()
        }
    }

    val totalPlaylistTracks = remember(playlistMeta) { playlistMeta.values.sumOf { it.first } }
    val totalLibraryTracks = likedTracks.size + downloads.size + localTracks.size + totalPlaylistTracks

    val filteredPlaylists = remember(playlists, playlistMeta, selectedFilter, searchQuery, sortMode) {
        val q = searchQuery.trim().lowercase()
        val base = playlists.filter { pl ->
            val matchText = q.isEmpty() || pl.name.lowercase().contains(q) || pl.description.lowercase().contains(q)
            val matchFilter = when (selectedFilter) {
                LibraryFilter.ALL -> true
                LibraryFilter.YT_MUSIC -> pl.description.contains("YouTube", ignoreCase = true)
                LibraryFilter.SPOTIFY -> pl.description.contains("Spotify", ignoreCase = true)
                else -> false
            }
            matchText && matchFilter
        }
        when (sortMode) {
            PlaylistSort.RECENT -> base.sortedByDescending { it.createdAt }
            PlaylistSort.NAME -> base.sortedBy { it.name.lowercase() }
            PlaylistSort.TRACKS -> base.sortedByDescending { playlistMeta[it.id]?.first ?: 0 }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header: Library | X Playlists • Y Tracks | + | Sort pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Library",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        color = glass.accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(0.75.dp, glass.accentBright.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "${playlists.size} PL",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = glass.accentBright,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "$totalLibraryTracks Tracks • ${downloads.size} Offline • 20 Soundscapes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (onGenerateAiPlaylist != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981).copy(alpha = 0.22f))
                        .border(0.75.dp, Color(0xFF34D399).copy(alpha = 0.65f), CircleShape)
                        .clickable {
                            aiGenMessage = ""
                            showAiMoodDialog = true
                        }
                        .testTag("ai_mood_playlist_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = "AI Mood Playlist", tint = Color(0xFF6EE7B7), modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(6.dp))
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(glass.glassSurfaceStrong)
                    .border(0.75.dp, glass.accentBright.copy(alpha = 0.45f), CircleShape)
                    .clickable {
                        importError = null
                        importStatus = ""
                        importProgress = 0f
                        showUrlImportDialog = true
                    }
                    .testTag("import_url_playlist_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = "Import Spotify or YouTube playlist", tint = glass.accentBright, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(glass.glassSurfaceStrong)
                    .border(0.75.dp, glass.glassBorder, CircleShape)
                    .clickable { showCreateDialog = true }
                    .testTag("create_playlist_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create playlist", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                onClick = {
                    val all = PlaylistSort.entries
                    sortMode = all[(all.indexOf(sortMode) + 1) % all.size]
                },
                shape = RoundedCornerShape(50),
                color = glass.glassSurfaceStrong,
                border = androidx.compose.foundation.BorderStroke(1.dp, glass.glassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort", tint = glass.accentBright, modifier = Modifier.size(16.dp))
                    Text(sortMode.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // Filter Chips Row (All | Liked | YT Music | Spotify | Downloads | Local | History)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            items(LibraryFilter.entries) { filter ->
                GlassFilterChip(
                    label = filter.label,
                    selected = filter == selectedFilter,
                    onClick = { selectedFilter = filter },
                    modifier = Modifier.testTag("library_tab_${filter.name.lowercase()}")
                )
            }
        }

        // Inline Search Bar ("Search playlists...")
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search playlists…") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = glass.glassSurfaceStrong,
                unfocusedContainerColor = glass.glassSurface,
                focusedBorderColor = glass.accentBright,
                unfocusedBorderColor = glass.glassBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedFilter) {
                LibraryFilter.ALL, LibraryFilter.YT_MUSIC, LibraryFilter.SPOTIFY -> {
                    if (selectedFilter == LibraryFilter.ALL && searchQuery.isBlank()) {
                        // 2-Column Quick Access Cards: Local songs | Downloads
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QuickLibraryTile(
                                    icon = Icons.Filled.FolderOpen,
                                    title = "Local songs",
                                    subtitle = "${localTracks.size} tracks",
                                    onClick = { selectedFilter = LibraryFilter.LOCAL },
                                    modifier = Modifier.weight(1f)
                                )
                                QuickLibraryTile(
                                    icon = Icons.Filled.Download,
                                    title = "Downloads",
                                    subtitle = if (activeDownloads.isNotEmpty()) "${activeDownloads.size} active • ${downloads.size} saved" else "${downloads.size} tracks",
                                    onClick = { selectedFilter = LibraryFilter.DOWNLOADS },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Pinned Liked Songs Card with Artwork Cover + Play button
                        item {
                            val likedCovers = remember(likedTracks) {
                                likedTracks.mapNotNull { it.thumbnailUrl.takeIf { u -> u.isNotBlank() } }.distinct().take(4)
                            }
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                strong = true,
                                onClick = { selectedFilter = LibraryFilter.LIKED }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PlaylistCoverCollage(covers = likedCovers, fallbackIcon = Icons.Filled.Favorite)
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Liked Songs",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Icon(Icons.Filled.PushPin, contentDescription = "Pinned", tint = glass.accentBright, modifier = Modifier.size(14.dp))
                                        }
                                        Text(
                                            text = "${likedTracks.size} tracks • Pinned",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (likedTracks.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(glass.accentBright)
                                                .clickable { onPlayTrack(likedTracks.first(), likedTracks) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play liked", tint = Color(0xFF031926))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Playlist Rows with 2x2 Cover Artwork Collage & Track Count
                    if (filteredPlaylists.isEmpty()) {
                        item {
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                onClick = {
                                    importError = null
                                    importStatus = ""
                                    importProgress = 0f
                                    showUrlImportDialog = true
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null, tint = glass.accentBright, modifier = Modifier.size(28.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Import Spotify / YouTube Playlist", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text("Paste any public URL to add playlists with cover art", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredPlaylists, key = { "pl_${it.id}" }) { pl ->
                            val meta = playlistMeta[pl.id]
                            val count = meta?.first ?: 0
                            val covers = meta?.second.orEmpty()
                            val sourceLabel = when {
                                pl.description.contains("Spotify", ignoreCase = true) -> "Spotify"
                                pl.description.contains("YouTube", ignoreCase = true) -> "YouTube Music"
                                else -> pl.description.ifBlank { "Custom Playlist" }
                            }
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                onClick = { onOpenPlaylist(pl) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PlaylistCoverCollage(covers = covers, fallbackIcon = Icons.AutoMirrored.Filled.QueueMusic)
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$sourceLabel • $count tracks",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!pl.sourceYoutubePlaylistId.isNullOrBlank()) {
                                        IconButton(onClick = { onSyncPlaylist(pl) }) {
                                            Icon(Icons.Filled.Refresh, contentDescription = "Sync from YouTube", tint = glass.accentBright)
                                        }
                                    }
                                    IconButton(onClick = { onDeletePlaylist(pl) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete playlist", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryFilter.LIKED -> {
                    if (likedTracks.isEmpty()) {
                        item { EmptyLibraryCard(Icons.Filled.Favorite, "No liked songs yet", "Tap the heart icon inside the player to save favorites.") }
                    } else {
                        items(likedTracks, key = { "liked_${it.id}" }) { track ->
                            TrackRowItem(track = track, isCurrent = track.id == currentTrackId, isPlaying = isPlaying, onClick = { onPlayTrack(track, likedTracks) }, onMoreClick = { onTrackMoreClick(track) })
                        }
                    }
                }

                LibraryFilter.DOWNLOADS -> {
                    if (activeDownloads.isNotEmpty()) {
                        item(key = "active_dl_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Downloading Now (${activeDownloads.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = glass.accentBright,
                                    modifier = Modifier.weight(1f)
                                )
                                if (activeDownloads.size > 1) {
                                    TextButton(onClick = onCancelAllDownloads) {
                                        Text("Cancel All", color = Color(0xFFFB7185), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        items(activeDownloads.values.toList(), key = { "active_dl_${it.id}" }) { track ->
                            val st = downloadStatuses[track.id]
                            val isPaused = st is DownloadStatus.Paused
                            val isQueued = st is DownloadStatus.Queued
                            val isFailed = st is DownloadStatus.Failed
                            val prog = when (st) {
                                is DownloadStatus.Downloading -> st.progress
                                is DownloadStatus.Paused -> st.progress
                                else -> 0f
                            }
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                strong = true
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ArtworkImage(
                                        url = track.thumbnailUrl,
                                        contentDescription = track.title,
                                        modifier = Modifier.size(48.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = track.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                color = glass.accent.copy(alpha = 0.22f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (track.isVideo) "VIDEO" else "AUDIO",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = glass.accentBright,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { prog.coerceIn(0f, 1f) },
                                            color = when {
                                                isPaused -> Color(0xFFFBBF24)
                                                isFailed -> Color(0xFFFB7185)
                                                else -> glass.accentBright
                                            },
                                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
                                        )
                                        Text(
                                            text = when (st) {
                                                is DownloadStatus.Queued -> "Queued • Waiting for active slot"
                                                is DownloadStatus.Paused -> "Paused at ${(prog * 100).toInt()}% • Tap Resume"
                                                is DownloadStatus.Failed -> "Failed: ${st.reason.take(40)}"
                                                else -> "${(prog * 100).toInt().coerceIn(0, 100)}% • Downloading..."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    if (isPaused) {
                                        TextButton(onClick = { onResumeDownload(track) }) {
                                            Text("Resume", color = glass.accentBright, fontWeight = FontWeight.Bold)
                                        }
                                    } else if (isFailed) {
                                        TextButton(onClick = { onRetryDownload(track) }) {
                                            Text("Retry", color = glass.accentBright, fontWeight = FontWeight.Bold)
                                        }
                                    } else if (!isQueued) {
                                        TextButton(onClick = { onPauseDownload(track.id) }) {
                                            Text("Pause", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Surface(
                                        onClick = { onCancelDownload(track.id) },
                                        color = Color(0xFFFB7185).copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(50),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.48f))
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Cancel",
                                            tint = Color(0xFFFB7185),
                                            modifier = Modifier.padding(7.dp).size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (downloads.isEmpty() && activeDownloads.isEmpty()) {
                        item { EmptyLibraryCard(Icons.Filled.Download, "No offline downloads", "Download songs or music videos to play offline with synced lyrics.") }
                    } else if (downloads.isNotEmpty()) {
                        val trackList = downloads.map { it.toTrackItem() }
                        items(downloads, key = { "dl_${it.id}" }) { entity ->
                            val sizeMb = String.format(Locale.US, "%.1f MB", entity.fileSizeBytes / (1024.0 * 1024.0))
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                onClick = { onPlayTrack(entity.toTrackItem(), trackList) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ArtworkImage(
                                        url = entity.thumbnailUrl,
                                        contentDescription = entity.title,
                                        modifier = Modifier.size(50.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entity.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (entity.id == currentTrackId) glass.accentBright else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${if (entity.isVideo) "VIDEO" else "AUDIO"} • $sizeMb • ${entity.qualityBadge}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.accentBright.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onDeleteDownload(entity) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete download", tint = Color(0xFFFB7185))
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryFilter.LOCAL -> {
                    item {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onPickLocalFolderClick) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = glass.accentBright)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (localFolderLinked) "Change Local Music Folder" else "Select Local Music Folder", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("Uses Android Storage Access Framework", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    items(localTracks, key = { "loc_${it.id}" }) { track ->
                        TrackRowItem(track = track, isCurrent = track.id == currentTrackId, isPlaying = isPlaying, onClick = { onPlayTrack(track, localTracks) }, onMoreClick = { onTrackMoreClick(track) })
                    }
                }

                LibraryFilter.HISTORY -> {
                    if (historyTracks.isNotEmpty()) {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = onClearHistory) { Text("Clear history", color = glass.accentBright) }
                            }
                        }
                    }
                    if (historyTracks.isEmpty()) {
                        item { EmptyLibraryCard(Icons.Filled.History, "No listening history", "Played tracks appear here automatically.") }
                    } else {
                        items(historyTracks, key = { "hist_${it.id}" }) { track ->
                            TrackRowItem(track = track, isCurrent = track.id == currentTrackId, isPlaying = isPlaying, onClick = { onPlayTrack(track, historyTracks) }, onMoreClick = { onTrackMoreClick(track) })
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        LibraryActionModalSheet(
            localFolderLinked = localFolderLinked,
            onCreatePlaylist = { name -> onCreatePlaylist(name) },
            onImportPlaylist = onImportPlaylistClick,
            onPickLocalFolder = onPickLocalFolderClick,
            onClearHistory = onClearHistory,
            onDismiss = { showCreateDialog = false }
        )
    }

    if (showUrlImportDialog) {
        com.example.ui.components.LiquidGlassDialog(
            onDismiss = { if (!isImportingUrl) showUrlImportDialog = false },
            dismissOnBackPress = !isImportingUrl,
            dismissOnClickOutside = !isImportingUrl
        ) {
            Text(
                "Import Spotify / YouTube Playlist",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Text(
                "Paste any public Spotify or YouTube / YouTube Music playlist URL to import tracks with cover artwork directly into your Library.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCFE8FF)
            )
            OutlinedTextField(
                value = importUrlInput,
                onValueChange = { importUrlInput = it; importError = null },
                label = { Text("Playlist URL") },
                placeholder = { Text("https://open.spotify.com/playlist/...") },
                singleLine = true,
                enabled = !isImportingUrl,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF0A2440).copy(alpha = 0.72f),
                    unfocusedContainerColor = Color(0xFF06182C).copy(alpha = 0.62f),
                    focusedBorderColor = glass.accentBright,
                    unfocusedBorderColor = glass.accentBright.copy(alpha = 0.30f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (isImportingUrl) {
                LinearProgressIndicator(progress = { importProgress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = glass.accentBright)
            }
            if (importStatus.isNotBlank()) Text(importStatus, style = MaterialTheme.typography.bodySmall, color = glass.accentBright)
            importError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFB7185)) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                TextButton(enabled = !isImportingUrl, onClick = { showUrlImportDialog = false }) {
                    Text("Close", color = Color(0xFFBAE6FD), fontWeight = FontWeight.Bold)
                }
                Button(
                    enabled = !isImportingUrl && importUrlInput.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accentBright),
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
                                res.onSuccess {
                                    importUrlInput = ""
                                    selectedFilter = LibraryFilter.ALL
                                    showUrlImportDialog = false
                                }.onFailure { err ->
                                    importError = err.message ?: "Failed to import playlist."
                                    importStatus = ""
                                }
                            }
                        )
                    }
                ) {
                    Text(if (isImportingUrl) "Importing…" else "Import", color = Color(0xFF031926), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    AiMoodPlaylistDialogHost(
        visible = showAiMoodDialog,
        isGenerating = isGeneratingAi,
        message = aiGenMessage,
        onPickMood = { preset ->
            val gen = onGenerateAiPlaylist ?: return@AiMoodPlaylistDialogHost
            isGeneratingAi = true
            aiGenMessage = "Curating ${preset.title} from your history & YouTube Music…"
            gen(preset) { res ->
                isGeneratingAi = false
                res.onSuccess { msg ->
                    aiGenMessage = msg
                    selectedFilter = LibraryFilter.ALL
                    showAiMoodDialog = false
                }.onFailure { err ->
                    aiGenMessage = err.message ?: "Failed to generate playlist"
                }
            }
        },
        onDismiss = { showAiMoodDialog = false }
    )
}

@Composable
private fun QuickLibraryTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(glass.accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = glass.accentBright, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PlaylistCoverCollage(
    covers: List<String>,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector
) {
    val glass = LocalSkyWaveGlass.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(58.dp)
            .clip(shape)
            .background(glass.accent.copy(alpha = 0.2f))
            .border(1.dp, glass.glassBorder, shape),
        contentAlignment = Alignment.Center
    ) {
        when {
            covers.size >= 4 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f)) {
                        AsyncImage(model = covers[0], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                        AsyncImage(model = covers[1], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                    Row(modifier = Modifier.weight(1f)) {
                        AsyncImage(model = covers[2], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                        AsyncImage(model = covers[3], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
            covers.isNotEmpty() -> {
                AsyncImage(model = covers.first(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            else -> {
                Icon(fallbackIcon, contentDescription = null, tint = glass.accentBright, modifier = Modifier.size(26.dp))
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    val glass = LocalSkyWaveGlass.current
    LiquidGlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = glass.accentBright, modifier = Modifier.size(38.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AiMoodPlaylistDialogHost(
    visible: Boolean,
    isGenerating: Boolean,
    message: String,
    onPickMood: (com.example.data.AiMoodPreset) -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val glass = LocalSkyWaveGlass.current
    com.example.ui.components.LiquidGlassDialog(onDismiss = { if (!isGenerating) onDismiss() }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(20.dp))
            Text(
                "AI Mood Playlist",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
        }
        Text(
            "Pick a vibe — SkyWave mixes your history, likes & live YouTube Music tracks into a playable playlist saved to your Library.",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFCFE8FF)
        )
        if (isGenerating) {
            LinearProgressIndicator(color = Color(0xFF34D399), modifier = Modifier.fillMaxWidth())
        }
        if (message.isNotBlank()) {
            Text(message, style = MaterialTheme.typography.labelSmall, color = Color(0xFF6EE7B7))
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            com.example.data.AiMoodPreset.entries.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { preset ->
                        val tint = Color(preset.accentHex)
                        Surface(
                            onClick = { if (!isGenerating) onPickMood(preset) },
                            shape = RoundedCornerShape(14.dp),
                            color = tint.copy(alpha = 0.22f),
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, tint.copy(alpha = 0.55f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(preset.emoji, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    preset.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss, enabled = !isGenerating) {
                Text("Close", color = glass.accentBright, fontWeight = FontWeight.Bold)
            }
        }
    }
}
