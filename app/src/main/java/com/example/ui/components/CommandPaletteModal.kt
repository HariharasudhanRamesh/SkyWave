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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.os.AndroidOsHub
import com.example.playback.AmbientSoundscapeEngine
import com.example.ui.theme.LocalSkyWaveGlass
import java.util.Locale

data class PaletteCommand(
    val id: String,
    val title: String,
    val subtitle: String,
    val group: String,
    val icon: ImageVector,
    val action: () -> Unit
)

/**
 * SkyWave 2027 Quick Command Palette (Raycast / Spotlight style inside the app!).
 * Instant fuzzy search across playback shortcuts, Ambient Studio presets, HD wallpapers,
 * Android OS panels, pinned launcher shortcuts, and Settings hubs.
 */
@Composable
fun CommandPaletteModal(
    onOpenAmbientStudio: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateTab: (SkyWaveTab) -> Unit,
    onSurpriseMix: () -> Unit,
    onSelectVideoWallpaper: (String) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onClearCache: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    var query by remember { mutableStateOf("") }

    val commands = remember(context) {
        buildList {
            add(PaletteCommand("ambient", "Open Ambient & Focus Studio", "Mix 12 offline 48kHz soundscapes", "Studio", Icons.Filled.SelfImprovement) { onDismiss(); onOpenAmbientStudio() })
            add(PaletteCommand("surprise", "Play Surprise Mix", "Instant shuffle from your library & charts", "Playback", Icons.Filled.Shuffle) { onDismiss(); onSurpriseMix() })
            add(PaletteCommand("eq", "Open 15-Band EQ & +9dB Amp", "Tune bass, spatializer & loudness", "Playback", Icons.Filled.GraphicEq) { onDismiss(); onOpenEqualizer() })
            add(PaletteCommand("search", "Jump to Search", "Live YouTube Music & 7-tab discovery", "Navigate", Icons.Filled.Search) { onDismiss(); onNavigateTab(SkyWaveTab.SEARCH) })
            add(PaletteCommand("library", "Jump to Library", "Playlists, downloads & offline tracks", "Navigate", Icons.Filled.LibraryMusic) { onDismiss(); onNavigateTab(SkyWaveTab.LIBRARY) })
            add(PaletteCommand("settings", "Open Settings Hub", "2027 Pure Liquid Glass controls", "Navigate", Icons.Filled.Settings) { onDismiss(); onOpenSettings() })
            add(PaletteCommand("sleep15", "Sleep Timer: 15 Minutes", "Auto-pause playback after 15 min", "Timers", Icons.Filled.Timer) { onDismiss(); onSetSleepTimer(15) })
            add(PaletteCommand("sleep30", "Sleep Timer: 30 Minutes", "Auto-pause playback after 30 min", "Timers", Icons.Filled.Timer) { onDismiss(); onSetSleepTimer(30) })
            add(PaletteCommand("speed1", "Playback Speed: 1.0x Normal", "Reset audio/video speed to 1.0x", "Timers", Icons.Filled.Speed) { onDismiss(); onSetSpeed(1.0f) })
            add(PaletteCommand("speed125", "Playback Speed: 1.25x Crisp", "Best for podcasts & interviews", "Timers", Icons.Filled.Speed) { onDismiss(); onSetSpeed(1.25f) })
            add(PaletteCommand("wifi", "System Internet Panel", "Switch Wi-Fi / 5G quickly", "Android OS", Icons.Filled.Wifi) { onDismiss(); AndroidOsHub.openInternetPanel(context) })
            add(PaletteCommand("bt", "Bluetooth Audio Devices", "Manage earbuds & speakers", "Android OS", Icons.Filled.Bolt) { onDismiss(); AndroidOsHub.openBluetoothSettings(context) })
            add(PaletteCommand("pin_amb", "Pin Ambient Studio Shortcut", "Add to phone Home Screen", "Shortcuts", Icons.Filled.PushPin) {
                onDismiss()
                AndroidOsHub.pinCustomShortcut(context, "pin_ambient", "Ambient", "Ambient & Focus Studio", "skywave://tab/ambient")
            })
            add(PaletteCommand("pin_mix", "Pin Surprise Mix Shortcut", "1-tap instant shuffle on Home Screen", "Shortcuts", Icons.Filled.PushPin) {
                onDismiss()
                AndroidOsHub.pinCustomShortcut(context, "pin_shuffle", "Surprise Mix", "Play Surprise Mix", "skywave://action/shuffle")
            })
            add(PaletteCommand("pin_eq", "Pin EQ & Amp Shortcut", "Launch Equalizer from Home Screen", "Shortcuts", Icons.Filled.PushPin) {
                onDismiss()
                AndroidOsHub.pinCustomShortcut(context, "pin_eq", "EQ & Amp", "15-Band EQ & +9dB Amp", "skywave://action/eq")
            })
            add(PaletteCommand("cache", "Clear Stream Cache", "Fix stale stream URLs instantly", "System", Icons.Filled.Bolt) { onDismiss(); onClearCache() })
            AmbientSoundscapeEngine.PRESETS.forEach { preset ->
                add(PaletteCommand("preset_${preset.id}", "Ambient Mix: ${preset.label}", "Start layered offline soundscape", "Ambient Mix", Icons.Filled.SelfImprovement) {
                    AmbientSoundscapeEngine.applyPreset(context, preset)
                    onDismiss()
                    onOpenAmbientStudio()
                })
            }
            BUNDLED_VIDEO_WALLPAPERS.forEach { wp ->
                add(PaletteCommand("wp_${wp.id}", "Wallpaper: ${wp.name}", "Apply HD offline MP4 video loop", "Wallpapers", Icons.Filled.Palette) {
                    onSelectVideoWallpaper(wp.id)
                    onDismiss()
                })
            }
        }
    }

    val filtered = remember(query, commands) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) commands
        else commands.filter {
            it.title.lowercase(Locale.ROOT).contains(q) ||
                it.subtitle.lowercase(Locale.ROOT).contains(q) ||
                it.group.lowercase(Locale.ROOT).contains(q)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(if (glass.isDark) Color(0xF5071222) else Color(0xF8F0F9FF))
                .border(1.dp, glass.accentBright.copy(alpha = 0.42f), RoundedCornerShape(30.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(glass.accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Bolt, null, tint = glass.accentBright, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Quick Command Palette", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                    Text("${filtered.size} instant shortcuts & studio actions", style = MaterialTheme.typography.labelSmall, color = glass.accentBright)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Type command, mix, wallpaper, shortcut…") },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = glass.accentBright) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = glass.glassSurfaceStrong,
                    unfocusedContainerColor = glass.glassSurface,
                    focusedBorderColor = glass.accentBright,
                    unfocusedBorderColor = glass.glassBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { cmd ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(glass.glassSurface)
                            .border(0.8.dp, glass.glassBorder, RoundedCornerShape(18.dp))
                            .clickable(onClick = cmd.action)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(glass.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(cmd.icon, null, tint = glass.accentBright, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                cmd.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                cmd.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            cmd.group,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = glass.accentBright,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(glass.accent.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}
