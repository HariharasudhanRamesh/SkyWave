package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.os.AndroidOsHub
import com.example.playback.AmbientSoundscapeEngine
import com.example.ui.components.BUNDLED_VIDEO_WALLPAPERS
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SkyWaveBackdrop
import com.example.ui.theme.LocalSkyWaveGlass

/**
 * SkyWave 2027 Offline Ambient & Focus Studio (v4.1.0).
 * - Mix up to 3 bundled 48 kHz stereo 192 kbps AAC soundscapes offline (0 MB mobile data!)
 * - 1-tap Mood Mix presets (Rainy Study, Deep Sleep 432Hz, Cosmic Flow, Cozy Storm, Night Express)
 * - Apply any of 12 bundled HD looping MP4 live video wallpapers instantaneously
 * - Dedicated Ambient Sleep / Pomodoro timer + Pin Home Screen Shortcut
 */
@Composable
fun AmbientStudioScreen(
    liveBgEnabled: Boolean,
    liveBgThemeId: String,
    onSelectVideoWallpaper: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val studio by AmbientSoundscapeEngine.state.collectAsStateWithLifecycle()

    BackHandler(onBack = onBack)

    SkyWaveBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            // Glass Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ambient & Focus Studio",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "14 Offline HQ Soundscapes • 12 HD Video Loops",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.accentBright
                    )
                }
                IconButton(
                    onClick = {
                        AndroidOsHub.pinCustomShortcut(
                            context = context,
                            id = "pin_ambient_studio",
                            shortLabel = "Ambient",
                            longLabel = "Ambient & Focus Studio",
                            deepLinkUri = "skywave://tab/ambient"
                        )
                    }
                ) {
                    Icon(Icons.Filled.PushPin, contentDescription = "Pin shortcut", tint = glass.accentBright)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Master Mixer Card
                item {
                    LiquidGlassCard(shape = RoundedCornerShape(28.dp), strong = true) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(glass.accent.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.SelfImprovement, null, tint = glass.accentBright)
                                    }
                                    Column {
                                        Text(
                                            text = if (studio.activeVolumes.isEmpty()) "Ready to Mix Offline"
                                            else "${studio.activeVolumes.size} / ${studio.maxLayers} Active Layers",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "Plays alongside your music • 48 kHz Stereo AAC",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (studio.activeVolumes.isNotEmpty()) {
                                    Button(
                                        onClick = { AmbientSoundscapeEngine.stopAll() },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444).copy(alpha = 0.85f)),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Filled.Stop, null, modifier = Modifier.size(16.dp), tint = Color.White)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Stop", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.VolumeUp, null, tint = glass.accentBright, modifier = Modifier.size(20.dp))
                                Slider(
                                    value = studio.masterVolume,
                                    onValueChange = { AmbientSoundscapeEngine.setMasterVolume(it) },
                                    colors = SliderDefaults.colors(
                                        thumbColor = glass.accentBright,
                                        activeTrackColor = glass.accent
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${(studio.masterVolume * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = glass.accentBright
                                )
                            }

                            // Ambient Sleep / Pomodoro Timer Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Timer, null, tint = glass.accentBright, modifier = Modifier.size(18.dp))
                                Text(
                                    text = studio.sleepRemainingSec?.let { sec ->
                                        String.format("Auto-off %02d:%02d", sec / 60, sec % 60)
                                    } ?: "Timer:",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(2.dp))
                                listOf(15, 25, 45, 60).forEach { mins ->
                                    GlassFilterChip(
                                        label = "${mins}m",
                                        selected = studio.sleepTimerMinutes == mins,
                                        onClick = {
                                            if (studio.sleepTimerMinutes == mins) AmbientSoundscapeEngine.setSleepTimerMinutes(null)
                                            else AmbientSoundscapeEngine.setSleepTimerMinutes(mins)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // 1-Tap Mood Mix Presets
                item {
                    Text(
                        text = "1-Tap Focus & Sleep Mixes",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AmbientSoundscapeEngine.PRESETS, key = { it.id }) { preset ->
                            GlassFilterChip(
                                label = preset.label,
                                selected = studio.activePresetId == preset.id,
                                onClick = { AmbientSoundscapeEngine.applyPreset(context, preset) }
                            )
                        }
                    }
                }

                // 12 Offline HQ Soundscapes
                item {
                    Text(
                        text = "Offline Soundscapes (Layer up to 3)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                items(AmbientSoundscapeEngine.SOUNDSCAPES, key = { it.id }) { track ->
                    val vol = studio.activeVolumes[track.id]
                    val isActive = vol != null
                    val accent = Color(track.accentHex)
                    val borderCol by animateColorAsState(
                        if (isActive) accent else glass.glassBorder,
                        label = "sound_border"
                    )
                    LiquidGlassCard(
                        shape = RoundedCornerShape(24.dp),
                        strong = isActive,
                        onClick = { AmbientSoundscapeEngine.toggleSound(context, track.id) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(if (isActive) 1.5.dp else 0.5.dp, borderCol, RoundedCornerShape(24.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = if (isActive) 0.28f else 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isActive) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = accent
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${track.category} • ${track.subtitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isActive) {
                                    Icon(Icons.Filled.GraphicEq, null, tint = accent, modifier = Modifier.size(20.dp))
                                }
                            }
                            if (vol != null) {
                                Slider(
                                    value = vol,
                                    onValueChange = { AmbientSoundscapeEngine.setLayerVolume(track.id, it) },
                                    colors = SliderDefaults.colors(
                                        thumbColor = accent,
                                        activeTrackColor = accent
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Integrated 12 HD Offline Looping Video Wallpapers Picker
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "HD Offline Video Wallpapers (12)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Real H.264 MP4 loops behind SkyWave Liquid Glass • Zero data usage",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(BUNDLED_VIDEO_WALLPAPERS, key = { it.id }) { wp ->
                            val selected = liveBgEnabled && liveBgThemeId == wp.id
                            Box(
                                modifier = Modifier
                                    .size(width = 112.dp, height = 152.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) glass.accentBright else Color.White.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .clickable { onSelectVideoWallpaper(wp.id) }
                            ) {
                                AsyncImage(
                                    model = "file:///android_asset/themes/${wp.fileName}.webp",
                                    contentDescription = wp.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC030B1A))))
                                )
                                if (selected) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        null,
                                        tint = glass.accentBright,
                                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(20.dp)
                                    )
                                }
                                Text(
                                    text = wp.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(120.dp))
                }
            }
        }
    }
}
