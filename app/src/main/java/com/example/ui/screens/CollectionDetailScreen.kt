package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CollectionDetail
import com.example.model.DownloadStatus
import com.example.model.TrackItem
import com.example.ui.components.ArtworkImage
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ShareCardGenerator
import com.example.ui.components.SkyWaveBackdrop
import com.example.ui.components.springClickable
import com.example.ui.theme.LocalSkyWaveGlass
import kotlinx.coroutines.launch

private enum class PlaylistSortMode(val label: String) {
    CUSTOM("Custom order"),
    TITLE("Title A–Z"),
    ARTIST("Artist"),
    DURATION("Duration")
}

/**
 * Full-bleed Pure Liquid Glass Playlist / Album / Artist detail screen
 * matching the reference layout: hero blurred/faded artwork header, floating circular glass
 * Back / Search / Share / Download controls, Shuffle + Play pill + Locate + Share bar,
 * Sort pill + track count, and frosted Liquid Glass track rows with circular Sky Blue overflow pills.
 */
@Composable
fun CollectionDetailScreen(
    detail: CollectionDetail?,
    isLoading: Boolean,
    currentTrackId: String?,
    isPlaying: Boolean,
    bottomPadding: PaddingValues,
    downloadStatuses: Map<String, DownloadStatus> = emptyMap(),
    onBack: () -> Unit,
    onPlayTrack: (TrackItem, List<TrackItem>) -> Unit,
    onShufflePlay: (List<TrackItem>) -> Unit,
    onDownloadAll: (List<TrackItem>) -> Unit,
    onCancelDownloadAll: (List<TrackItem>) -> Unit = {},
    onSavePlaylistClick: ((CollectionDetail) -> Unit)? = null,
    onTrackMoreClick: (TrackItem) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showFilterBar by remember { mutableStateOf(false) }
    var filterQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(PlaylistSortMode.CUSTOM) }

    val activeDownloads = detail?.tracks?.mapNotNull { t ->
        (downloadStatuses[t.id] as? DownloadStatus.Downloading)?.progress
    }.orEmpty()
    val completedCount = detail?.tracks?.count { downloadStatuses[it.id] is DownloadStatus.Completed } ?: 0
    val isBatchDownloading = activeDownloads.isNotEmpty()
    val avgProgress = if (detail != null && detail.tracks.isNotEmpty() && isBatchDownloading) {
        ((completedCount + activeDownloads.sum()) / detail.tracks.size.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val displayedTracks = remember(detail?.tracks, filterQuery, sortMode) {
        val raw = detail?.tracks.orEmpty()
        val filtered = if (filterQuery.isBlank()) raw else raw.filter {
            it.title.contains(filterQuery, ignoreCase = true) ||
                it.artist.contains(filterQuery, ignoreCase = true)
        }
        when (sortMode) {
            PlaylistSortMode.CUSTOM -> filtered
            PlaylistSortMode.TITLE -> filtered.sortedBy { it.title.lowercase() }
            PlaylistSortMode.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
            PlaylistSortMode.DURATION -> filtered.sortedByDescending { it.durationSec }
        }
    }

    val shareCollection: () -> Unit = {
        if (detail != null) {
            val preview = detail.tracks.take(10).mapIndexed { i, t -> "${i + 1}. ${t.title} — ${t.artist}" }.joinToString("\n")
            ShareCardGenerator.launchShareText(
                context = context,
                subject = "Share ${detail.title}",
                text = "Listen to \"${detail.title}\" (${detail.tracks.size} songs) on SkyWave!\n\n$preview\n\nGet SkyWave: https://skywave-app.vercel.app"
            )
        }
    }

    SkyWaveBackdrop {
        if (isLoading && detail == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = glass.accentBright)
            }
        } else if (detail != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Full-bleed Hero Artwork fading seamlessly into deep Sky Blue glass backdrop
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(370.dp)
                ) {
                    AsyncImage(
                        model = detail.thumbnailUrl.ifBlank { R.drawable.img_album_placeholder },
                        contentDescription = null,
                        placeholder = painterResource(R.drawable.img_album_placeholder),
                        error = painterResource(R.drawable.img_album_placeholder),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF040D1B).copy(alpha = 0.34f),
                                        Color(0xFF041022).copy(alpha = 0.56f),
                                        glass.backdropTop.copy(alpha = 0.92f),
                                        glass.backdropTop
                                    )
                                )
                            )
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        bottom = bottomPadding.calculateBottomPadding() + 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Floating Glass Top Bar (Back | Search | Share | Download)
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            GlassCircleAction(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                desc = stringResource(R.string.cd_back),
                                tag = "collection_back_button",
                                onClick = onBack
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassCircleAction(
                                    icon = if (showFilterBar) Icons.Filled.Close else Icons.Filled.Search,
                                    desc = "Search in playlist",
                                    onClick = {
                                        showFilterBar = !showFilterBar
                                        if (!showFilterBar) filterQuery = ""
                                    }
                                )
                                GlassCircleAction(
                                    icon = Icons.Filled.Share,
                                    desc = "Share playlist",
                                    onClick = shareCollection
                                )
                                if (onSavePlaylistClick != null && !detail.browseId.startsWith("local_")) {
                                    GlassCircleAction(
                                        icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                                        desc = "Save to My Playlists",
                                        tag = "collection_save_to_library",
                                        onClick = { onSavePlaylistClick(detail) }
                                    )
                                }
                                GlassCircleAction(
                                    icon = Icons.Filled.Download,
                                    desc = if (isBatchDownloading) "Cancel downloads" else "Download all",
                                    tag = "collection_download_all",
                                    onClick = {
                                        if (isBatchDownloading) onCancelDownloadAll(detail.tracks)
                                        else onDownloadAll(detail.tracks)
                                    }
                                )
                            }
                        }
                    }

                    // Inline Spring Search Filter Bar
                    item {
                        AnimatedVisibility(
                            visible = showFilterBar,
                            enter = fadeIn() + expandVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy)),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            OutlinedTextField(
                                value = filterQuery,
                                onValueChange = { filterQuery = it },
                                placeholder = { Text("Filter tracks in ${detail.title}…", color = Color(0xFFBAE6FD)) },
                                singleLine = true,
                                shape = RoundedCornerShape(50),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color(0xFF0A223D).copy(alpha = 0.78f),
                                    unfocusedContainerColor = Color(0xFF061A30).copy(alpha = 0.68f),
                                    focusedBorderColor = glass.accentBright,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.30f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Hero Title, Subtitle, Shuffle / Play Pill / Locate / Share Controls
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .padding(top = 64.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = detail.title,
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = detail.subtitle.ifBlank { "${detail.tracks.size} songs • SkyWave" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFCFE8FF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Circular Glass Shuffle Button
                                GlassCircleAction(
                                    icon = Icons.Filled.Shuffle,
                                    desc = "Shuffle play",
                                    sizeDp = 52,
                                    tag = "collection_shuffle",
                                    onClick = { onShufflePlay(displayedTracks.ifEmpty { detail.tracks }) }
                                )
                                // Primary Sky Blue Liquid Glass Pill Play Button
                                Box(
                                    modifier = Modifier
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Brush.horizontalGradient(listOf(Color(0xFFBAE6FD), glass.accentBright)))
                                        .border(1.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(50))
                                        .springClickable(enabled = detail.tracks.isNotEmpty()) {
                                            displayedTracks.firstOrNull()?.let { onPlayTrack(it, displayedTracks) }
                                        }
                                        .testTag("collection_play_all")
                                        .padding(horizontal = 26.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color(0xFF021626), modifier = Modifier.size(24.dp))
                                        Text(
                                            "Play",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color(0xFF021626)
                                        )
                                    }
                                }
                                // Circular Glass Locate Current Track Button
                                GlassCircleAction(
                                    icon = Icons.Filled.MyLocation,
                                    desc = "Jump to playing song",
                                    sizeDp = 52,
                                    onClick = {
                                        val idx = displayedTracks.indexOfFirst { it.id == currentTrackId }
                                        if (idx >= 0) {
                                            scope.launch { listState.animateScrollToItem(idx + 3) }
                                        }
                                    }
                                )
                            }

                            // Sort Pill + Track Count + Lock/Offline Indicator
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = glass.accent.copy(alpha = 0.24f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, glass.accentBright.copy(alpha = 0.45f)),
                                    modifier = Modifier.springClickable {
                                        val all = PlaylistSortMode.entries
                                        sortMode = all[(all.indexOf(sortMode) + 1) % all.size]
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            sortMode.label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFFE0F2FE)
                                        )
                                        Icon(Icons.Filled.ArrowUpward, contentDescription = null, tint = glass.accentBright, modifier = Modifier.size(15.dp))
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "${displayedTracks.size} tracks",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFCFE8FF)
                                    )
                                    Icon(
                                        Icons.Filled.Lock,
                                        contentDescription = "Playlist privacy",
                                        tint = Color(0xFF93C5FD),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            if (isBatchDownloading) {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Downloading ($completedCount/${detail.tracks.size})",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = glass.accentBright
                                            )
                                            TextButton(onClick = { onCancelDownloadAll(detail.tracks) }) {
                                                Text("Cancel", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFB7185))
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { avgProgress },
                                            color = glass.accentBright,
                                            trackColor = Color.White.copy(alpha = 0.14f),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Individual Pure Liquid Glass Track Rows with circular Sky Blue overflow pills!
                    items(displayedTracks, key = { "${detail.browseId}_${it.id}" }) { track ->
                        val isCurrent = track.id == currentTrackId
                        Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                            LiquidGlassCard(
                                shape = RoundedCornerShape(18.dp),
                                strong = isCurrent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .springClickable(pressedScale = 0.975f) { onPlayTrack(track, displayedTracks) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ArtworkImage(
                                        url = track.highResThumbnail,
                                        contentDescription = track.title,
                                        modifier = Modifier.size(52.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isCurrent) glass.accentBright else Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist.ifBlank { track.subtitle },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFCFE8FF),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    // Reference-style circular Sky Blue overflow pill button
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(glass.accentBright.copy(alpha = 0.24f))
                                            .border(1.dp, glass.accentBright.copy(alpha = 0.55f), CircleShape)
                                            .springClickable(pressedScale = 0.88f) { onTrackMoreClick(track) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.MoreVert,
                                            contentDescription = "Track options",
                                            tint = Color(0xFFE0F2FE),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassCircleAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    sizeDp: Int = 44,
    tag: String = "",
    onClick: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color(0xFF0A2440).copy(alpha = 0.62f))
            .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape)
            .springClickable(pressedScale = 0.88f, onClick = onClick)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size((sizeDp * 0.48f).dp))
    }
}
