package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PlaylistEntity
import com.example.model.CollectionDetail
import com.example.ui.theme.LocalSkyWaveGlass

/**
 * Pure 2026 Fluid Liquid Glass Dialog to save any YouTube / YouTube Music / Piped / JioSaavn
 * playlist into SkyWave Library:
 * 1. Save as New Playlist (editable title + cover art + links sourceYoutubePlaylistId for Sync!)
 * 2. Add / Merge into Existing Playlist(s) (multi-select checkboxes + smart deduplication!)
 */
@Composable
fun SaveYouTubePlaylistDialog(
    detail: CollectionDetail,
    existingPlaylists: List<PlaylistEntity>,
    onSaveNew: (
        name: String,
        onProgress: (Int, Int, String) -> Unit,
        onDone: (Result<String>) -> Unit
    ) -> Unit,
    onMergeIntoExisting: (
        targetIds: List<Long>,
        onProgress: (Int, Int, String) -> Unit,
        onDone: (Result<String>) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    var saveModeNew by remember { mutableStateOf(true) }
    var customName by remember(detail.title) { mutableStateOf(detail.title.ifBlank { "Saved Playlist" }) }
    val selectedIds = remember { mutableStateListOf<Long>() }
    var isSaving by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    LiquidGlassDialog(
        onDismiss = { if (!isSaving) onDismiss() },
        dismissOnBackPress = !isSaving,
        dismissOnClickOutside = !isSaving
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkImage(
                url = detail.thumbnailUrl,
                contentDescription = detail.title,
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Save to My Playlists",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
                Text(
                    "${detail.title} • ${detail.tracks.size} songs",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFBAE6FD),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isSaving) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color(0xFFE0F2FE))
                }
            }
        }

        // Mode Switch Pills (New Playlist vs Existing Playlists)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassFilterChip(
                label = "New Playlist",
                selected = saveModeNew,
                onClick = { if (!isSaving) { saveModeNew = true; errorText = null } },
                modifier = Modifier.weight(1f)
            )
            GlassFilterChip(
                label = "Existing (${existingPlaylists.size})",
                selected = !saveModeNew,
                onClick = { if (!isSaving) { saveModeNew = false; errorText = null } },
                modifier = Modifier.weight(1f)
            )
        }

        if (saveModeNew) {
            OutlinedTextField(
                value = customName,
                onValueChange = { customName = it; errorText = null },
                label = { Text("Playlist Name") },
                singleLine = true,
                enabled = !isSaving,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF0A2440).copy(alpha = 0.72f),
                    unfocusedContainerColor = Color(0xFF06182C).copy(alpha = 0.60f),
                    focusedBorderColor = glass.accentBright,
                    unfocusedBorderColor = glass.accentBright.copy(alpha = 0.28f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = glass.accentBright
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Saves all ${detail.tracks.size} songs and links this YouTube playlist so you can Sync new songs later!",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFBAE6FD)
            )
        } else {
            if (existingPlaylists.isEmpty()) {
                Text(
                    "No playlists yet — switch to \"New Playlist\" to create your first one!",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFBAE6FD)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(existingPlaylists, key = { it.id }) { pl ->
                        val checked = pl.id in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (checked) glass.accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                                .border(
                                    width = 0.8.dp,
                                    color = if (checked) glass.accentBright.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable(enabled = !isSaving) {
                                    if (checked) selectedIds.remove(pl.id) else selectedIds.add(pl.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (checked) glass.accentBright else Color(0xFF93C5FD),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(pl.description.ifBlank { "Custom Library Playlist" }, style = MaterialTheme.typography.labelSmall, color = Color(0xFFBAE6FD), maxLines = 1)
                            }
                        }
                    }
                }
                Text(
                    "Duplicate songs already inside selected playlist(s) will be automatically skipped.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFBAE6FD)
                )
            }
        }

        if (isSaving) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = glass.accentBright,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                )
                Text(statusText, style = MaterialTheme.typography.labelSmall, color = Color(0xFFE0F2FE))
            }
        }

        errorText?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = Color(0xFFFCA5A5))
        }

        Button(
            enabled = !isSaving && (saveModeNew || selectedIds.isNotEmpty()),
            onClick = {
                isSaving = true
                errorText = null
                progress = 0.05f
                if (saveModeNew) {
                    onSaveNew(
                        customName,
                        { cur, tot, st ->
                            progress = if (tot > 0) cur.toFloat() / tot.toFloat() else 0.5f
                            statusText = st
                        },
                        { res ->
                            isSaving = false
                            res.onSuccess { onDismiss() }
                                .onFailure { errorText = it.localizedMessage ?: "Failed to save playlist" }
                        }
                    )
                } else {
                    onMergeIntoExisting(
                        selectedIds.toList(),
                        { cur, tot, st ->
                            progress = if (tot > 0) cur.toFloat() / tot.toFloat() else 0.5f
                            statusText = st
                        },
                        { res ->
                            isSaving = false
                            res.onSuccess { onDismiss() }
                                .onFailure { errorText = it.localizedMessage ?: "Failed to merge tracks" }
                        }
                    )
                }
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = glass.accentBright),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            if (isSaving) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF021626))
                Spacer(Modifier.width(8.dp))
                Text("Saving…", color = Color(0xFF021626), fontWeight = FontWeight.ExtraBold)
            } else {
                Icon(
                    imageVector = if (saveModeNew) Icons.AutoMirrored.Filled.PlaylistAdd else Icons.Filled.LibraryAdd,
                    contentDescription = null,
                    tint = Color(0xFF021626),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (saveModeNew) "Save as New Playlist" else "Add to ${selectedIds.size} Playlist(s)",
                    color = Color(0xFF021626),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
