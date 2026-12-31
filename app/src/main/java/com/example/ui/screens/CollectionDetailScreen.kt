package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CollectionDetail
import com.example.model.DownloadStatus
import com.example.model.TrackItem
import com.example.ui.components.ArtworkImage
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SkyWaveBackdrop
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.LocalSkyWaveGlass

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
    onTrackMoreClick: (TrackItem) -> Unit
) {
    BackHandler { onBack() }
    val glass = LocalSkyWaveGlass.current

    val activeDownloads = detail?.tracks?.mapNotNull { t ->
        (downloadStatuses[t.id] as? DownloadStatus.Downloading)?.progress
    }.orEmpty()
    val completedCount = detail?.tracks?.count { downloadStatuses[it.id] is DownloadStatus.Completed } ?: 0
    val isBatchDownloading = activeDownloads.isNotEmpty()
    val avgProgress = if (detail != null && detail.tracks.isNotEmpty() && isBatchDownloading) {
        ((completedCount + activeDownloads.sum()) / detail.tracks.size.toFloat()).coerceIn(0f, 1f)
    } else 0f

    SkyWaveBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("collection_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = detail?.title ?: "Loading…",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (isLoading && detail == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = glass.accent)
                }
            } else if (detail != null) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = bottomPadding.calculateBottomPadding() + 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ArtworkImage(
                                url = detail.thumbnailUrl,
                                contentDescription = detail.title,
                                modifier = Modifier.size(196.dp),
                                shape = RoundedCornerShape(24.dp)
                            )
                            Text(
                                text = detail.title,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (detail.subtitle.isNotBlank()) {
                                Text(
                                    text = detail.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.accent
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        detail.tracks.firstOrNull()?.let { onPlayTrack(it, detail.tracks) }
                                    },
                                    enabled = detail.tracks.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                                    modifier = Modifier.weight(1f).testTag("collection_play_all")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color(0xFF031926))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Play", color = Color(0xFF031926))
                                }
                                OutlinedButton(
                                    onClick = { onShufflePlay(detail.tracks) },
                                    enabled = detail.tracks.isNotEmpty(),
                                    modifier = Modifier.weight(1f).testTag("collection_shuffle")
                                ) {
                                    Icon(Icons.Filled.Shuffle, contentDescription = null, tint = glass.accent)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Shuffle", color = glass.accent)
                                }
                                IconButton(
                                    onClick = {
                                        if (isBatchDownloading) onCancelDownloadAll(detail.tracks)
                                        else onDownloadAll(detail.tracks)
                                    },
                                    enabled = detail.tracks.isNotEmpty(),
                                    modifier = Modifier.testTag("collection_download_all")
                                ) {
                                    Icon(
                                        Icons.Filled.Download,
                                        contentDescription = if (isBatchDownloading) "Cancel downloads" else "Download whole album",
                                        tint = glass.accent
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
                                                "Downloading album ($completedCount/${detail.tracks.size})",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = glass.accentBright
                                            )
                                            TextButton(onClick = { onCancelDownloadAll(detail.tracks) }) {
                                                Text("Cancel", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { avgProgress },
                                            color = glass.accent,
                                            trackColor = glass.accent.copy(alpha = 0.2f),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(detail.tracks, key = { "${detail.browseId}_${it.id}" }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = isPlaying,
                            onClick = { onPlayTrack(track, detail.tracks) },
                            onMoreClick = { onTrackMoreClick(track) }
                        )
                    }
                }
            }
        }
    }
}
