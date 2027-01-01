package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.rememberCoroutineScope
import coil.compose.AsyncImage
import com.example.model.DownloadStatus
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PlaylistEntity
import com.example.model.AppLanguage
import com.example.model.ListeningStats
import com.example.model.TrackItem
import com.example.ui.theme.LocalSkyWaveGlass
import com.example.ui.theme.LocalSkyWaveStrings

/**
 * Shared LastWave-style Liquid Glass ModalBottomSheet wrapper with rounded 30.dp top corners,
 * frosted Sky Blue surface, glowing top rim highlight, and safe navigation bar insets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiquidGlassModalSheet(
    onDismiss: () -> Unit,
    skipPartiallyExpanded: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = if (glass.isDark) Color(0xFF0A1D33).copy(alpha = 0.96f) else Color(0xFFF3FAFF).copy(alpha = 0.98f),
        scrimColor = Color(0xFF020814).copy(alpha = 0.64f),
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (glass.isDark) 0.50f else 0.90f),
                                    glass.accentBright.copy(alpha = 0.60f),
                                    Color(0xFFA78BFA).copy(alpha = 0.30f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 6.dp)
                        .width(44.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(glass.accentBright.copy(alpha = 0.58f))
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp),
            content = content
        )
    }
}

/**
 * Home top-right Profile Avatar Modal Sheet (LastWave v5.5.0 style):
 * Shows user emblem, listening summary, Wrapped shortcut, EQ, Downloads/Local, Language, and Settings.
 */
@Composable
fun ProfileModalSheet(
    stats: ListeningStats,
    downloadsCount: Int,
    localCount: Int,
    currentLanguage: AppLanguage,
    profileName: String = "SkyWave Profile",
    profileHandle: String = "@skywave",
    profileBadge: String = "SKYWAVE PRO",
    profileAvatarUri: String = "",
    onUpdateAvatar: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    onOpenWrapped: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenLibrary: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val strings = LocalSkyWaveStrings.current
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onUpdateAvatar?.invoke(uri.toString())
    }

    LiquidGlassModalSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(64.dp)) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .border(
                            2.dp,
                            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.7f), glass.accentBright, glass.accent)),
                            CircleShape
                        )
                        .padding(3.dp)
                        .clip(CircleShape)
                        .clickable {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                ) {
                    if (profileAvatarUri.isNotBlank()) {
                        AsyncImage(
                            model = profileAvatarUri,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.ic_skywave_fg),
                            contentDescription = stringResource(R.string.cd_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                if (onUpdateAvatar != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(glass.accentBright)
                            .border(1.5.dp, Color(0xFF061629), CircleShape)
                            .clickable {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Change photo", tint = Color(0xFF021626), modifier = Modifier.size(12.dp))
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profileName.ifBlank { "SkyWave Profile" },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = profileHandle.ifBlank { "@skywave" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = profileBadge.ifBlank { stats.musicPersonality },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = glass.accentBright
                    )
                    if (stats.streakDays > 0) {
                        Surface(color = glass.accent.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.LocalFireDepartment, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("${stats.streakDays}d", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }

        // Compact Stats Strip
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProfileStatPill("Minutes", "${stats.totalMinutes}", Modifier.weight(1f))
            ProfileStatPill("Plays", "${stats.totalPlays}", Modifier.weight(1f))
            ProfileStatPill("Offline", "${downloadsCount + localCount}", Modifier.weight(1f))
        }

        // Interactive Wrapped Card inside Profile Sheet
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF071B32))
                    )
                )
                .clickable {
                    onDismiss()
                    onOpenWrapped()
                }
                .testTag("profile_open_wrapped")
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.wrappedTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = "Swipe your 5-card recap • Music Age ${stats.musicAge}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFBAE6FD)
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Quick Actions Card
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                SheetActionRow(Icons.Filled.BarChart, "Listening Stats & Analytics", "Charts, top artists & streaks") {
                    onDismiss()
                    onOpenStats()
                }
                HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                SheetActionRow(Icons.Filled.GraphicEq, "Equalizer & AutoEQ", "15-band parametric EQ & Spatializer") {
                    onDismiss()
                    onOpenEqualizer()
                }
                HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                SheetActionRow(Icons.Filled.DownloadDone, "Downloads & Local Library", "$downloadsCount offline • $localCount local files") {
                    onDismiss()
                    onOpenLibrary()
                }
                HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                SheetActionRow(
                    Icons.Filled.Share,
                    "Share SkyWave App",
                    "Send website & direct signed APK link"
                ) {
                    ShareCardGenerator.launchShareApp(context)
                }
                HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                SheetActionRow(
                    Icons.Filled.Language,
                    "Language: ${currentLanguage.label}",
                    "Tap to switch EN / தமிழ்"
                ) {
                    onToggleLanguage()
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Button(
            onClick = {
                onDismiss()
                onOpenSettings()
            },
            colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("profile_open_settings")
        ) {
            Icon(Icons.Filled.Settings, contentDescription = null, tint = Color(0xFF031926), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Open ${strings.settings}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF031926)
            )
        }
    }
}

@Composable
private fun ProfileStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    val glass = LocalSkyWaveGlass.current
    LiquidGlassCard(modifier = modifier, shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = glass.accentBright
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * LastWave-style Track Action Modal Sheet replacing plain AlertDialogs.
 */
@Composable
fun TrackActionModalSheet(
    track: TrackItem,
    isLiked: Boolean,
    isDownloaded: Boolean,
    downloadStatus: DownloadStatus = if (isDownloaded) DownloadStatus.Completed else DownloadStatus.Idle,
    onDismiss: () -> Unit,
    onStartMix: () -> Unit,
    onPlayNext: () -> Unit,
    onWatchVideo: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleLike: () -> Unit,
    onDownload: () -> Unit,
    onDownloadVideo: (() -> Unit)? = null,
    onCancelDownload: (() -> Unit)? = null,
    onDeleteDownload: (() -> Unit)? = null,
    onAddToPlaylist: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val strings = LocalSkyWaveStrings.current
    val scope = rememberCoroutineScope()
    val isDownloading = downloadStatus is DownloadStatus.Downloading

    LiquidGlassModalSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkImage(
                url = track.thumbnailUrl,
                contentDescription = track.title,
                modifier = Modifier.size(56.dp),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.displaySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickStripButton(
                icon = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                label = if (isLiked) "Liked" else "Like",
                tint = if (isLiked) glass.accentBright else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            ) {
                onToggleLike()
                onDismiss()
            }
            QuickStripButton(
                icon = when {
                    isDownloading -> Icons.Filled.Close
                    isDownloaded -> Icons.Filled.DeleteOutline
                    else -> Icons.Filled.Download
                },
                label = when {
                    isDownloading -> "Cancel"
                    isDownloaded -> "Delete"
                    else -> "Save"
                },
                tint = when {
                    isDownloading || isDownloaded -> Color(0xFFFB7185)
                    else -> MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(1f)
            ) {
                when {
                    isDownloading -> onCancelDownload?.invoke() ?: onDownload()
                    isDownloaded -> onDeleteDownload?.invoke()
                    else -> onDownload()
                }
                onDismiss()
            }
            QuickStripButton(
                icon = Icons.Filled.Radio,
                label = "Mix",
                tint = glass.accentBright,
                modifier = Modifier.weight(1f)
            ) {
                onStartMix()
                onDismiss()
            }
            QuickStripButton(
                icon = Icons.Filled.Share,
                label = "Status",
                tint = Color(0xFF34D399),
                modifier = Modifier.weight(1f)
            ) {
                ShareCardGenerator.launchShareTrackCard(context, track, preferWhatsApp = true)
                onDismiss()
            }
        }

        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                SheetActionRow(Icons.Filled.PlaylistPlay, strings.playNext, "Insert right after current track") {
                    onPlayNext()
                    onDismiss()
                }
                HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                SheetActionRow(Icons.Filled.QueueMusic, strings.addToQueue, "Append to end of Up Next") {
                    onAddToQueue()
                    onDismiss()
                }
                HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                SheetActionRow(Icons.Filled.Videocam, "Watch as Music Video", "Switch player to HD video stream") {
                    onWatchVideo()
                    onDismiss()
                }
                if (isDownloading) {
                    HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                    SheetActionRow(Icons.Filled.Close, "Cancel Download", "Stop active download & clear temp file") {
                        onCancelDownload?.invoke() ?: onDownload()
                        onDismiss()
                    }
                } else {
                    if (onDownloadVideo != null && !isDownloaded) {
                        HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                        SheetActionRow(Icons.Filled.Download, "Download Video (MP4)", "Save offline with video + audio") {
                            onDownloadVideo()
                            onDismiss()
                        }
                    }
                    if (isDownloaded && onDeleteDownload != null) {
                        HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                        SheetActionRow(Icons.Filled.DeleteOutline, "Delete Offline Download", "Free device storage immediately") {
                            onDeleteDownload()
                            onDismiss()
                        }
                    }
                }
                HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                SheetActionRow(Icons.Filled.Share, "Share Story Card (WhatsApp Status)", "Spotify-style 3D SkyWave card PNG") {
                    ShareCardGenerator.launchShareTrackCard(context, track, preferWhatsApp = true)
                    onDismiss()
                }
                HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                SheetActionRow(Icons.Filled.PlaylistAdd, "Add to Playlist", "Save into a local playlist") {
                    onAddToPlaylist()
                }
            }
        }
    }
}

@Composable
private fun QuickStripButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        modifier = modifier.defaultMinSize(minHeight = 64.dp),
        shape = RoundedCornerShape(18.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

@Composable
fun PlaylistPickerModalSheet(
    playlists: List<PlaylistEntity>,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    LiquidGlassModalSheet(onDismiss = onDismiss) {
        Text(
            text = "Add to Playlist",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(bottom = 12.dp)
        )
        if (playlists.isEmpty()) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No playlists yet. Open Library and tap + to create one.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    playlists.forEachIndexed { idx, pl ->
                        SheetActionRow(Icons.Filled.QueueMusic, pl.name, pl.description.ifBlank { "Custom Playlist" }) {
                            onPick(pl.id)
                            onDismiss()
                        }
                        if (idx < playlists.lastIndex) {
                            HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Library (+) Action Modal Sheet for creating playlists, importing M3U/CSV, linking SAF folder, and clearing history.
 */
@Composable
fun LibraryActionModalSheet(
    localFolderLinked: Boolean,
    onCreatePlaylist: (String) -> Unit,
    onImportPlaylist: () -> Unit,
    onPickLocalFolder: () -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    var name by remember { mutableStateOf("") }

    LiquidGlassModalSheet(onDismiss = onDismiss) {
        Text(
            text = "Library Actions",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(bottom = 12.dp)
        )
        // Quick Create Playlist Card
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("New Playlist", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = glass.accent)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text("Playlist name…") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = glass.accent,
                            unfocusedBorderColor = glass.glassBorder
                        ),
                        modifier = Modifier.weight(1f).testTag("new_playlist_name_input")
                    )
                    Button(
                        onClick = {
                            val clean = name.trim()
                            if (clean.isNotEmpty()) {
                                onCreatePlaylist(clean)
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Create playlist", tint = Color(0xFF031926))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                SheetActionRow(Icons.Filled.UploadFile, "Import M3U / M3U8 / CSV", "Import external playlists safely (16 MB cap)") {
                    onDismiss()
                    onImportPlaylist()
                }
                HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                SheetActionRow(
                    Icons.Filled.FolderOpen,
                    if (localFolderLinked) "Rescan / Change Local Folder" else "Link Local Music Folder",
                    "Zero-permission Android SAF indexing"
                ) {
                    onDismiss()
                    onPickLocalFolder()
                }
                HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                SheetActionRow(Icons.Filled.DeleteSweep, "Clear Listening History", "Reset recent history & stats") {
                    onClearHistory()
                    onDismiss()
                }
            }
        }
    }
}

@Composable
fun SheetActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(glass.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = glass.accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
