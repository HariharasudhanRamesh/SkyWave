package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AccentPreset
import com.example.model.AppFontOption
import com.example.model.AppLanguage
import com.example.model.AudioQuality
import com.example.model.BufferPreset
import com.example.model.DacDriverMode
import com.example.model.HapticStrength
import com.example.model.IntegrationStatus
import com.example.model.LyricsAnimationStyle
import com.example.model.LyricsProviderMode
import com.example.model.MiniPlayerTimelineStyle
import com.example.model.NavbarStyle
import com.example.model.PlayerPreferences
import com.example.model.PlayerVisualStyle
import com.example.model.SourceHealth
import com.example.model.StreamDiagnosticEntry
import com.example.model.StreamFormat
import com.example.model.StreamSourcePriority
import com.example.model.ThemeMode
import com.example.model.VideoQuality
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassModalSheet
import com.example.ui.components.OriginIslandSettingsCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSkyWaveGlass
import com.example.ui.theme.fontFamilyFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SettingsCallbacks(
    val onThemeModeChange: (ThemeMode) -> Unit,
    val onAccentChange: (AccentPreset) -> Unit,
    val onFontChange: (AppFontOption) -> Unit,
    val onNavbarStyleChange: (NavbarStyle) -> Unit,
    val onGlassIntensityChange: (Float) -> Unit,
    val onDynamicArtTintChange: (Boolean) -> Unit,
    val onSignalPathBannerChange: (Boolean) -> Unit,
    val onCompactCardsChange: (Boolean) -> Unit,
    val onPlayerVisualStyleChange: (PlayerVisualStyle) -> Unit,
    val onMiniTimelineStyleChange: (MiniPlayerTimelineStyle) -> Unit,
    val onMiniSwipeSkipChange: (Boolean) -> Unit,
    val onMiniSwipeDismissChange: (Boolean) -> Unit,
    val onCanvasArtworkLoopChange: (Boolean) -> Unit,
    val onKeepScreenOnChange: (Boolean) -> Unit,
    val onPauseOnHeadsetDisconnectChange: (Boolean) -> Unit,
    val onAudioQualityChange: (AudioQuality) -> Unit,
    val onVideoQualityChange: (VideoQuality) -> Unit,
    val onStreamPriorityChange: (StreamSourcePriority) -> Unit,
    val onBitPerfectChange: (Boolean) -> Unit,
    val onDacDriverChange: (DacDriverMode) -> Unit,
    val onBufferPresetChange: (BufferPreset) -> Unit,
    val onCrossfadeChange: (Int) -> Unit,
    val onGaplessChange: (Boolean) -> Unit,
    val onNormalizeChange: (Boolean) -> Unit,
    val onSkipSilenceChange: (Boolean) -> Unit,
    val onStopOnClearChange: (Boolean) -> Unit,
    val onPitchChange: (Float) -> Unit,
    val onLyricsProviderChange: (LyricsProviderMode) -> Unit,
    val onLyricsAnimationStyleChange: (LyricsAnimationStyle) -> Unit,
    val onKaraokeSyncChange: (Boolean) -> Unit,
    val onAutoSaveLyricsChange: (Boolean) -> Unit,
    val onRomanizationChange: (Boolean) -> Unit,
    val onTranslationChange: (Boolean) -> Unit,
    val onBlurLyricsChange: (Boolean) -> Unit,
    val onContributeLyricsChange: (Boolean) -> Unit,
    val onLyricOffsetChange: (Long) -> Unit,
    val onLyricFontScaleChange: (Float) -> Unit,
    val onMusicHapticsChange: (Boolean) -> Unit,
    val onUiHapticsChange: (Boolean) -> Unit,
    val onHapticStrengthChange: (HapticStrength) -> Unit,
    val onTestHapticPulse: () -> Boolean,
    val onCustomAddonUrlSave: (String) -> Unit,
    val onCheckHealth: () -> Unit,
    val onSaveLastFm: (String, Boolean) -> Unit,
    val onSaveListenBrainz: (String, Boolean) -> Unit,
    val onDiscordRpcChange: (Boolean) -> Unit,
    val onWavyNotificationChange: (Boolean) -> Unit,
    val onLocalOnlyPrivacyChange: (Boolean) -> Unit,
    val onDisableDiagnosticLogsChange: (Boolean) -> Unit,
    val onOriginIslandEnabledChange: (Boolean) -> Unit = {},
    val onOriginIslandWaveformChange: (Boolean) -> Unit = {},
    val onLiveBgEnabledChange: (Boolean) -> Unit = {},
    val onLiveBgThemeChange: (String) -> Unit = {},
    val onLiveBgOpacityChange: (Float) -> Unit = {},
    val onUpdateProfile: (name: String, handle: String, badge: String, avatarUri: String) -> Unit = { _, _, _, _ -> },
    val onGpuBlurChange: (Boolean) -> Unit,
    val onEarlyLyricsAnimationsChange: (Boolean) -> Unit,
    val onInfiniteRadioRefillChange: (Boolean) -> Unit,
    val onAggressivePrecacheChange: (Boolean) -> Unit,
    val onLanguageChange: (AppLanguage) -> Unit,
    val onPickLocalFolder: () -> Unit,
    val onImportPlaylistFile: () -> Unit,
    val onExportBackupJson: (Uri) -> Unit,
    val onImportBackupJson: (Uri) -> Unit,
    val onExportM3u8: (Uri) -> Unit,
    val onOpenEqualizer: () -> Unit,
    val onClearDownloads: () -> Unit,
    val onClearHistory: () -> Unit,
    val onClearDiagnostics: () -> Unit,
    val onExportDiagnosticsReport: () -> String
)

@Composable
fun SettingSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = LocalSkyWaveGlass.current.accent,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
fun SettingToggleRow(
    label: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = glass.accent)
        )
    }
}

@Composable
fun SettingSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = glass.accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = glass.accent, activeTrackColor = glass.accent)
        )
    }
}

@Composable
fun SettingChoiceRow(
    title: String,
    description: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) glass.accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) glass.accent else MaterialTheme.colorScheme.onSurface
            )
            if (!description.isNullOrBlank()) {
                Text(description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (selected) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = glass.accent, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun AppearanceSettingsSection(prefs: PlayerPreferences, cb: SettingsCallbacks, onOpenFontPicker: () -> Unit) {
    val glass = LocalSkyWaveGlass.current
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingSectionHeader("Theme & Signature Accent")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ThemeMode.entries) { mode ->
                    GlassFilterChip(mode.label, prefs.themeMode == mode, { cb.onThemeModeChange(mode) })
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AccentPreset.entries.forEach { preset ->
                    val c = Color(preset.primaryHex)
                    val selected = prefs.accentPreset == preset
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { cb.onAccentChange(preset) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (selected) 3.dp else 0.dp, if (selected) Color.White else Color.Transparent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) Icon(Icons.Filled.CheckCircle, null, tint = Color(0xFF031926), modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(preset.label.substringAfter(" "), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
            SettingSectionHeader("Navigation Bar Style")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(NavbarStyle.entries) { style ->
                    GlassFilterChip(style.label, prefs.navbarStyle == style, { cb.onNavbarStyleChange(style) })
                }
            }
            SettingSliderRow("Liquid Glass Depth", "${(prefs.glassIntensity * 100).toInt()}%", prefs.glassIntensity, 0.25f..1f, cb.onGlassIntensityChange)
            SettingToggleRow("Dynamic Artwork Tint", "Blend playing album hues into glass backdrop", prefs.dynamicArtTint, cb.onDynamicArtTintChange)
            SettingToggleRow("Signal Path Telemetry Banner", "Show codec & source pill on Now Playing", prefs.showSignalPathBanner, cb.onSignalPathBannerChange)
            SettingToggleRow("Compact Track Cards", "Fit more tracks on screen in lists & feeds", prefs.compactTrackCards, cb.onCompactCardsChange)
        }
    }
    Spacer(Modifier.height(12.dp))
    com.example.ui.components.LiveBackgroundSettingsCard(
        enabled = prefs.liveBgEnabled,
        selectedThemeId = prefs.liveBgThemeId,
        opacity = prefs.liveBgOpacity,
        onEnabledChange = cb.onLiveBgEnabledChange,
        onSelectTheme = cb.onLiveBgThemeChange,
        onOpacityChange = cb.onLiveBgOpacityChange
    )
    Spacer(Modifier.height(12.dp))
    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenFontPicker) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.FontDownload, contentDescription = null, tint = glass.accent, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("App Font (20 Bundled Fonts)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${prefs.fontOption.label} — ${prefs.fontOption.description}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamilyFor(prefs.fontOption)),
                    color = glass.accent
                )
            }
            TextButton(onClick = onOpenFontPicker, modifier = Modifier.testTag("open_font_picker_button")) {
                Text("Change", color = glass.accent)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    OriginIslandSettingsCard(
        enabled = prefs.originIslandEnabled,
        showWaveform = prefs.originIslandShowWaveform,
        onEnabledChange = cb.onOriginIslandEnabledChange,
        onShowWaveformChange = cb.onOriginIslandWaveformChange
    )
}

@Composable
fun PlayerSettingsSection(prefs: PlayerPreferences, cb: SettingsCallbacks) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingSectionHeader("Now Playing Style")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PlayerVisualStyle.entries) { style ->
                    GlassFilterChip(style.label, prefs.playerVisualStyle == style, { cb.onPlayerVisualStyleChange(style) })
                }
            }
            SettingSectionHeader("MiniPlayer Timeline Style")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MiniPlayerTimelineStyle.entries) { style ->
                    GlassFilterChip(style.label, prefs.miniPlayerTimelineStyle == style, { cb.onMiniTimelineStyleChange(style) })
                }
            }
            SettingToggleRow("MiniPlayer Swipe to Skip", "Swipe left/right to jump tracks", prefs.miniPlayerSwipeSkip, cb.onMiniSwipeSkipChange)
            SettingToggleRow("MiniPlayer Swipe Down to Dismiss", "Clear session by swiping down", prefs.miniPlayerSwipeDismiss, cb.onMiniSwipeDismissChange)
            SettingToggleRow("Subtle Artwork Motion Loop", "Gentle breathing canvas animation", prefs.canvasArtworkLoop, cb.onCanvasArtworkLoopChange)
            SettingToggleRow("Keep Screen On in Player", "Prevent sleep on lyrics & Now Playing", prefs.keepScreenOnPlayer, cb.onKeepScreenOnChange)
            SettingToggleRow("Pause on Headset Disconnect", "Stop audio immediately when unplugged", prefs.pauseOnHeadsetDisconnect, cb.onPauseOnHeadsetDisconnectChange)
        }
    }
}

@Composable
fun PlaybackSettingsSection(prefs: PlayerPreferences, cb: SettingsCallbacks) {
    val glass = LocalSkyWaveGlass.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingSectionHeader("Streaming Source Priority")
                StreamSourcePriority.entries.forEach { sp ->
                    SettingChoiceRow(sp.label, sp.description, prefs.streamSourcePriority == sp) {
                        cb.onStreamPriorityChange(sp)
                    }
                }
            }
        }
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingSectionHeader("Quality & Live Buffer")
                Text("Audio Stream Quality", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AudioQuality.entries) { q ->
                        GlassFilterChip(q.label.substringBefore(" ("), prefs.audioQuality == q, { cb.onAudioQualityChange(q) })
                    }
                }
                Text("Music Video Quality", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VideoQuality.entries) { vq ->
                        GlassFilterChip(vq.label, prefs.videoQuality == vq, { cb.onVideoQualityChange(vq) })
                    }
                }
                Text("Audio Buffer Size (Applies Live)", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BufferPreset.entries) { bp ->
                        GlassFilterChip(bp.label.substringBefore(" ("), prefs.bufferPreset == bp, { cb.onBufferPresetChange(bp) })
                    }
                }
            }
        }
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingSectionHeader("Bit-Perfect USB DAC & DSP")
                SettingToggleRow("Bit-Perfect Output Mode", "Bypasses software EQ for native rate output", prefs.bitPerfectEnabled, cb.onBitPerfectChange)
                DacDriverMode.entries.forEach { d ->
                    SettingChoiceRow(d.label, d.description, prefs.dacDriverMode == d) {
                        cb.onDacDriverChange(d)
                    }
                }
                SettingSliderRow("Automix Crossfade", if (prefs.crossfadeSeconds == 0) "Off" else "${prefs.crossfadeSeconds}s", prefs.crossfadeSeconds.toFloat(), 0f..12f) { cb.onCrossfadeChange(it.toInt()) }
                SettingSliderRow("Playback Pitch", String.format(Locale.US, "%.2fx", prefs.playbackPitch), prefs.playbackPitch, 0.75f..1.5f, cb.onPitchChange)
                SettingToggleRow("Gapless Playback", checked = prefs.gaplessPlayback, onCheckedChange = cb.onGaplessChange)
                SettingToggleRow("Volume Normalization (LUFS)", checked = prefs.normalizeVolume, onCheckedChange = cb.onNormalizeChange)
                SettingToggleRow("Skip Silence", checked = prefs.skipSilence, onCheckedChange = cb.onSkipSilenceChange)
                TextButton(onClick = cb.onOpenEqualizer) {
                    Icon(Icons.Filled.GraphicEq, null, tint = glass.accent)
                    Spacer(Modifier.width(6.dp))
                    Text("Open 15-Band Parametric EQ & AutoEQ", color = glass.accent)
                }
            }
        }
    }
}

@Composable
fun LyricsSettingsSection(prefs: PlayerPreferences, cb: SettingsCallbacks) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingSectionHeader("Provider & Animation Style")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LyricsProviderMode.entries) { m ->
                    GlassFilterChip(m.label.substringBefore(" ("), prefs.lyricsProviderMode == m, { cb.onLyricsProviderChange(m) })
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LyricsAnimationStyle.entries) { s ->
                    GlassFilterChip(s.label, prefs.lyricsAnimationStyle == s, { cb.onLyricsAnimationStyleChange(s) })
                }
            }
            SettingToggleRow("Karaoke Word-Sync Highlight", checked = prefs.karaokeWordSync, onCheckedChange = cb.onKaraokeSyncChange)
            SettingToggleRow("Romanization Subtitle", checked = prefs.showRomanization, onCheckedChange = cb.onRomanizationChange)
            SettingToggleRow("Simultaneous Translation", checked = prefs.showTranslation, onCheckedChange = cb.onTranslationChange)
            SettingToggleRow("Auto-save Enhanced .lrc with Downloads", checked = prefs.autoSaveLyrics, onCheckedChange = cb.onAutoSaveLyricsChange)
            SettingToggleRow("Blur Inactive Lines", "Uses GPU blur on Android 12+", prefs.blurInactiveLyrics, cb.onBlurLyricsChange)
            SettingToggleRow("Contribute Lyrics Shortcut", "Show contribute action when lyrics missing", prefs.contributeLyricsEnabled, cb.onContributeLyricsChange)
            SettingSliderRow(
                "Sync Offset",
                "${if (prefs.lyricSyncOffsetMs >= 0) "+" else ""}${String.format(Locale.US, "%.1f", prefs.lyricSyncOffsetMs / 1000f)}s",
                prefs.lyricSyncOffsetMs.toFloat(),
                -3000f..3000f
            ) { cb.onLyricOffsetChange(it.toLong()) }
            SettingSliderRow("Lyrics Font Size", "${(prefs.lyricFontScale * 100).toInt()}%", prefs.lyricFontScale, 0.8f..1.4f, cb.onLyricFontScaleChange)
        }
    }
}

@Composable
fun HapticsSettingsSection(prefs: PlayerPreferences, hapticsStatus: String, cb: SettingsCallbacks) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingSectionHeader("Music Haptics Engine")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Vibration, contentDescription = null, tint = glass.accent)
                Text(hapticsStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SettingToggleRow("Music Beat Haptics", "Off by default; pulses gently with playback", prefs.musicHapticsEnabled, cb.onMusicHapticsChange)
            SettingToggleRow("UI Touch Haptics", "Subtle feedback on player gestures", prefs.uiHapticsEnabled, cb.onUiHapticsChange)
            Text("Vibration Strength", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HapticStrength.entries) { strength ->
                    GlassFilterChip(strength.label, prefs.hapticStrength == strength, { cb.onHapticStrengthChange(strength) })
                }
            }
            OutlinedButton(
                onClick = {
                    val ok = cb.onTestHapticPulse()
                    Toast.makeText(context, if (ok) "Haptic pulse sent" else "No vibrator detected on device", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth().testTag("test_haptics_button")
            ) {
                Text("Test Haptic Pulse", color = glass.accent)
            }
        }
    }
}

@Composable
fun AddonsSettingsSection(prefs: PlayerPreferences, sourceHealth: List<SourceHealth>, isCheckingHealth: Boolean, cb: SettingsCallbacks) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    var addonInput by remember(prefs.customAddonUrl) { mutableStateOf(prefs.customAddonUrl) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingSectionHeader("Custom Lossless / Mirror Addon URL")
                Text("Optionally connect your own HTTPS Piped, Invidious, or FLAC provider endpoint.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = addonInput,
                    onValueChange = { addonInput = it },
                    label = { Text("https://your-addon.example") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            cb.onCustomAddonUrlSave(addonInput)
                            Toast.makeText(context, "Addon URL saved", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = glass.accent)
                    ) { Text("Save", color = Color(0xFF031926)) }
                    OutlinedButton(onClick = cb.onCheckHealth) {
                        Icon(Icons.Filled.Refresh, null, tint = glass.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Check All", color = glass.accent)
                    }
                }
            }
        }
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingSectionHeader("Live Source Health")
                if (isCheckingHealth) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = glass.accent)
                        Spacer(Modifier.width(10.dp))
                        Text("Pinging InnerTube, Piped, Invidious, Saavn & LRCLIB…", style = MaterialTheme.typography.bodySmall)
                    }
                }
                sourceHealth.forEach { sh ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sh.name, style = MaterialTheme.typography.bodyMedium)
                            Text(sh.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = if (sh.isOnline) "ONLINE • ${sh.latencyMs}ms" else "OFFLINE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (sh.isOnline) Color(0xFF34D399) else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IntegrationsSettingsSection(
    prefs: PlayerPreferences,
    lastFmStatus: IntegrationStatus,
    listenBrainzStatus: IntegrationStatus,
    cb: SettingsCallbacks
) {
    val glass = LocalSkyWaveGlass.current
    var lastFmUser by remember(prefs.lastFmUsername) { mutableStateOf(prefs.lastFmUsername) }
    var lbToken by remember(prefs.listenBrainzToken) { mutableStateOf(prefs.listenBrainzToken) }

    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Last.fm Scrobbling", style = MaterialTheme.typography.titleMedium)
                IntegrationBadge(lastFmStatus)
            }
            OutlinedTextField(
                value = lastFmUser,
                onValueChange = { lastFmUser = it },
                label = { Text("Last.fm Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            SettingToggleRow("Enable & Verify Last.fm", checked = prefs.lastFmScrobbleEnabled) {
                cb.onSaveLastFm(lastFmUser, it)
            }
            HorizontalDivider(color = glass.glassBorder)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ListenBrainz Sync", style = MaterialTheme.typography.titleMedium)
                IntegrationBadge(listenBrainzStatus)
            }
            OutlinedTextField(
                value = lbToken,
                onValueChange = { lbToken = it },
                label = { Text("ListenBrainz User Token") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            SettingToggleRow("Enable & Validate Token", checked = prefs.listenBrainzEnabled) {
                cb.onSaveListenBrainz(lbToken, it)
            }
            HorizontalDivider(color = glass.glassBorder)
            SettingToggleRow("Discord Rich Presence", "Expose listening status to compatible bridges", prefs.discordRpcEnabled, cb.onDiscordRpcChange)
        }
    }
}

@Composable
private fun IntegrationBadge(status: IntegrationStatus) {
    val bg = when (status) {
        IntegrationStatus.VERIFIED -> Color(0xFF10B981).copy(alpha = 0.2f)
        IntegrationStatus.REJECTED -> MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
        IntegrationStatus.VALIDATING -> LocalSkyWaveGlass.current.accent.copy(alpha = 0.2f)
        IntegrationStatus.UNCONFIGURED -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when (status) {
        IntegrationStatus.VERIFIED -> Color(0xFF34D399)
        IntegrationStatus.REJECTED -> MaterialTheme.colorScheme.error
        IntegrationStatus.VALIDATING -> LocalSkyWaveGlass.current.accent
        IntegrationStatus.UNCONFIGURED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun NotificationsPrivacySection(prefs: PlayerPreferences, cb: SettingsCallbacks) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingSectionHeader("Notifications")
            SettingToggleRow("Wavy Progress Notification", "Animated playback bar inside media notification", prefs.wavyNotificationEnabled, cb.onWavyNotificationChange)
            SettingSectionHeader("Privacy")
            SettingToggleRow("Local-Only Privacy Mode", "Keep history & stats strictly on device", prefs.localOnlyPrivacyMode, cb.onLocalOnlyPrivacyChange)
            SettingToggleRow("Disable Stream Diagnostics Log", "Do not record HTTP stream resolution traces", prefs.disableDiagnosticLogs, cb.onDisableDiagnosticLogsChange)
        }
    }
}

@Composable
fun ExperimentalSettingsSection(prefs: PlayerPreferences, cb: SettingsCallbacks) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingSectionHeader("Experimental Features")
            SettingToggleRow("GPU Glass & Lyrics Blur", "Enable hardware blur on Android 12+ devices", prefs.gpuBlurEnabled, cb.onGpuBlurChange)
            SettingToggleRow("Early Lyrics Animations", "Lead active line highlight by 180ms", prefs.earlyLyricsAnimations, cb.onEarlyLyricsAnimationsChange)
            SettingToggleRow("Infinite Radio Queue Refill", "Auto-append similar songs at end of queue", prefs.infiniteRadioRefill, cb.onInfiniteRadioRefillChange)
            SettingToggleRow("Aggressive Next-Track Precache", "Pre-buffer upcoming stream URL faster", prefs.aggressivePrecache, cb.onAggressivePrecacheChange)
        }
    }
}

@Composable
fun BackupStorageSection(
    prefs: PlayerPreferences,
    downloadsCount: Int,
    downloadsSizeMb: Double,
    localTracksCount: Int,
    onExportJsonClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onExportM3uClick: () -> Unit,
    cb: SettingsCallbacks
) {
    val glass = LocalSkyWaveGlass.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Automatic Supabase Cloud Backup & Cross-Device Restore Card (v4.4.1)
        val syncCtx = LocalContext.current
        val syncApp = syncCtx.applicationContext as? com.example.SkyWaveApp
        if (syncApp != null) {
            val syncStatus by syncApp.cloudSyncManager.status.collectAsStateWithLifecycle()
            val syncScope = rememberCoroutineScope()
            val lastTimeLabel = remember(syncStatus.lastSyncedAtMs, syncStatus.lastRestoreAtMs) {
                val ts = maxOf(syncStatus.lastSyncedAtMs, syncStatus.lastRestoreAtMs)
                if (ts > 0L) {
                    java.text.SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(java.util.Date(ts))
                } else "Pending first sync"
            }
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), strong = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingSectionHeader("Auto Cloud Backup & Restore")
                        Icon(
                            Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = if (syncStatus.isSignedIn) Color(0xFF34D399) else glass.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (syncStatus.isSignedIn) {
                            "Signed in as ${syncStatus.email.ifBlank { "your account" }}\nEverything (profile photo, playlists, likes, history, searches & EQ) auto-saves to Supabase and restores automatically after reinstall or on any new phone."
                        } else {
                            "Sign in with your email/Gmail account to automatically back up your profile photo, playlists, likes, history, and settings across uninstalls and devices."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (syncStatus.isSignedIn) {
                        Text(
                            text = "${syncStatus.statusMessage} • Last: $lastTimeLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (syncStatus.lastError != null) MaterialTheme.colorScheme.error else glass.accent
                        )
                        if (syncStatus.isSyncing) {
                            androidx.compose.material3.LinearProgressIndicator(
                                color = glass.accent,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    syncScope.launch {
                                        syncApp.cloudSyncManager.backupNow(force = true)
                                            .onSuccess { Toast.makeText(syncCtx, it, Toast.LENGTH_SHORT).show() }
                                            .onFailure { Toast.makeText(syncCtx, it.localizedMessage ?: "Backup failed", Toast.LENGTH_SHORT).show() }
                                    }
                                },
                                enabled = !syncStatus.isSyncing,
                                colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Backup, null, tint = Color(0xFF031926), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Backup Now", color = Color(0xFF031926), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    syncScope.launch {
                                        syncApp.cloudSyncManager.restoreNow(silent = false)
                                            .onSuccess { Toast.makeText(syncCtx, it, Toast.LENGTH_LONG).show() }
                                            .onFailure { Toast.makeText(syncCtx, it.localizedMessage ?: "Restore failed", Toast.LENGTH_SHORT).show() }
                                    }
                                },
                                enabled = !syncStatus.isSyncing,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Restore, null, tint = glass.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore Now", color = glass.accent)
                            }
                        }
                    } else {
                        Button(
                            onClick = { syncScope.launch { syncApp.authRepository.clearSession() } },
                            colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Sign In to Enable Cloud Backup", color = Color(0xFF031926), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingSectionHeader("Cookie-Free Backup & Restore")
                Text("Export or restore Liked songs, Playlists, History & Stats (16 MB safety limit, zero cookies included).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onExportJsonClick,
                        colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Backup, null, tint = Color(0xFF031926), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Backup", color = Color(0xFF031926))
                    }
                    OutlinedButton(onClick = onImportJsonClick, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Restore, null, tint = glass.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore", color = glass.accent)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onExportM3uClick, modifier = Modifier.weight(1f)) {
                        Text("Export .m3u8", color = glass.accent)
                    }
                    OutlinedButton(onClick = cb.onImportPlaylistFile, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.UploadFile, null, tint = glass.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import M3U/CSV", color = glass.accent)
                    }
                }
            }
        }
        // YouTube & Spotify Online Playlist Importer Card
        val importCtx = LocalContext.current
        val importApp = importCtx.applicationContext as? com.example.SkyWaveApp
        if (importApp != null) {
            var playlistUrl by remember { mutableStateOf("") }
            var isImporting by remember { mutableStateOf(false) }
            var importStatus by remember { mutableStateOf("") }
            var importProgress by remember { mutableStateOf(0f) }
            val importScope = rememberCoroutineScope()
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingSectionHeader("Import YouTube / Spotify Playlist")
                    OutlinedTextField(
                        value = playlistUrl,
                        onValueChange = { playlistUrl = it; importStatus = "" },
                        label = { Text("Paste public YouTube or Spotify playlist URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isImporting) {
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { importProgress },
                            color = glass.accent,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (importStatus.isNotBlank()) {
                        Text(importStatus, style = MaterialTheme.typography.labelSmall, color = glass.accent)
                    }
                    Button(
                        onClick = {
                            if (playlistUrl.isBlank()) return@Button
                            isImporting = true
                            importProgress = 0.05f
                            importStatus = "Starting import…"
                            importScope.launch {
                                val importer = com.example.data.remote.PlaylistImporter(
                                    innerTubeClient = importApp.innerTubeClient,
                                    dao = importApp.database.skyWaveDao()
                                )
                                importer.importFromUrl(playlistUrl) { cur, tot, msg ->
                                    importProgress = if (tot > 0) cur.toFloat() / tot.toFloat() else 0.5f
                                    importStatus = msg
                                }.onSuccess { summary ->
                                    isImporting = false
                                    importProgress = 1f
                                    importStatus = "$summary — open Library → Playlists to play!"
                                    Toast.makeText(importCtx, "$summary — ready to play in Library!", Toast.LENGTH_LONG).show()
                                    playlistUrl = ""
                                }.onFailure { err ->
                                    isImporting = false
                                    val msg = err.localizedMessage ?: "Import failed"
                                    importStatus = msg
                                    Toast.makeText(importCtx, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = !isImporting && playlistUrl.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isImporting) "Importing…" else "Import to Library", color = Color(0xFF031926), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingSectionHeader("Local Music Folder (Zero-Permission SAF)")
                Text(
                    if (prefs.localMusicTreeUri.isBlank()) "Select any folder to index offline MP3/FLAC/M4A files without storage permissions."
                    else "Linked • $localTracksCount local audio file(s) indexed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = cb.onPickLocalFolder, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.FolderOpen, null, tint = glass.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (prefs.localMusicTreeUri.isBlank()) "Link Music Folder" else "Change / Rescan Folder", color = glass.accent)
                }
            }
        }
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingSectionHeader("Storage & Cache")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(String.format(Locale.US, "Offline Downloads: %d (%.1f MB)", downloadsCount, downloadsSizeMb), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = cb.onClearDownloads) {
                        Icon(Icons.Filled.DeleteSweep, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Text("Clear", color = MaterialTheme.colorScheme.error)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Playback History & Stats", style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = cb.onClearHistory) { Text("Clear", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

@Composable
fun LanguageSettingsSection(prefs: PlayerPreferences, cb: SettingsCallbacks) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingSectionHeader("App Language")
            AppLanguage.entries.forEach { lang ->
                SettingChoiceRow(
                    title = lang.label,
                    description = if (lang == AppLanguage.TA) "முகப்பு, தேடல், நூலகம் மற்றும் அமைப்புகள்" else "English interface labels",
                    selected = prefs.appLanguage == lang
                ) { cb.onLanguageChange(lang) }
            }
        }
    }
}

@Composable
fun DiagnosticsSettingsSection(
    prefs: PlayerPreferences,
    activeStream: StreamFormat?,
    sourceClient: String,
    diagnosticsLog: List<StreamDiagnosticEntry>,
    onOpenDiagnosticsDialog: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val supabaseConfigured = com.example.BuildConfig.SUPABASE_URL.startsWith("https://") &&
        com.example.BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()
    val repoUrl = com.example.BuildConfig.GITHUB_REPO_URL
    val downloadUrl = com.example.BuildConfig.GITHUB_DOWNLOAD_URL

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.ic_skywave_fg),
                        contentDescription = stringResource(R.string.cd_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("SkyWave v${com.example.BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleLarge)
                        Text("Sky Blue Liquid Glass Edition", style = MaterialTheme.typography.bodySmall, color = glass.accent)
                        Text("© 2026–2027 HariharasudhanRamesh (2027-01-02)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("License: Apache-2.0 • Open Source", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    "Catalog: YouTube Music InnerTube\nFallback: Piped + Invidious + Saavn 320k\nLyrics: LRCLIB • Cloud: Supabase (HTTPS + RLS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Filled.CloudDone,
                        contentDescription = null,
                        tint = if (supabaseConfigured) Color(0xFF34D399) else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        if (supabaseConfigured) "Supabase Cloud Connected (HTTPS / TLS)" else "Supabase Not Configured",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (supabaseConfigured) Color(0xFF34D399) else MaterialTheme.colorScheme.error
                    )
                }
                val appInstance = context.applicationContext as? com.example.SkyWaveApp
                if (appInstance != null) {
                    val authState by appInstance.authRepository.authState.collectAsStateWithLifecycle(
                        initialValue = com.example.data.local.AuthState()
                    )
                    val scope = rememberCoroutineScope()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (authState.isSignedIn) "Account: ${authState.email}" else "Account: Guest Mode",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { scope.launch { appInstance.authRepository.clearSession() } }) {
                            Text(
                                text = if (authState.isSignedIn) "Sign Out" else "Sign In",
                                color = if (authState.isSignedIn) MaterialTheme.colorScheme.error else glass.accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                    Text(
                        "Cleartext blocked • Backup exclusions active • 16 MB import cap",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)))
                        }.onFailure {
                            Toast.makeText(context, "Unable to open download link", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Download, null, tint = Color(0xFF031926), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download Latest APK (GitHub)", color = Color(0xFF031926))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(repoUrl))) }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.OpenInNew, null, tint = glass.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("GitHub", color = glass.accent)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$repoUrl/blob/main/SECURITY.md"))) }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Security, null, tint = glass.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Security", color = glass.accent)
                    }
                }
            }
        }
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingSectionHeader("Active Signal Diagnostics")
                Text("Source: ${sourceClient.ifBlank { "Idle" }}", style = MaterialTheme.typography.bodySmall)
                Text("Codec / Bitrate: ${activeStream?.qualityBadge ?: "None"}", style = MaterialTheme.typography.bodySmall)
                Text("Sample Rate: ${activeStream?.let { "${it.sampleRate} Hz" } ?: "—"}", style = MaterialTheme.typography.bodySmall)
                Text("DAC Mode: ${prefs.dacDriverMode.label}", style = MaterialTheme.typography.bodySmall)
                Text("Buffer: ${prefs.bufferPreset.label}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onOpenDiagnosticsDialog,
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                    modifier = Modifier.fillMaxWidth().testTag("open_diagnostics_log_button")
                ) {
                    Icon(Icons.Filled.BugReport, null, tint = Color(0xFF031926), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Stream Log (${diagnosticsLog.size} events)", color = Color(0xFF031926))
                }
            }
        }
    }
}

@Composable
fun FontPickerDialog(
    selectedFont: AppFontOption,
    onSelectFont: (AppFontOption) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    LiquidGlassModalSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Choose Font (${AppFontOption.entries.size})",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            TextButton(onClick = onDismiss) {
                Text("Done", color = glass.accent)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(AppFontOption.entries) { font ->
                val selected = selectedFont == font
                val fam = fontFamilyFor(font)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) glass.accent.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onSelectFont(font) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = font.label,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = fam),
                            color = if (selected) glass.accent else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "SkyWave • ${font.description}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = fam),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (selected) Icon(Icons.Filled.CheckCircle, null, tint = glass.accent, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
fun StreamDiagnosticsDialog(
    entries: List<StreamDiagnosticEntry>,
    onClear: () -> Unit,
    onExportReport: () -> String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    LiquidGlassModalSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Stream Diagnostics Log",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            TextButton(onClick = onDismiss) { Text("Close", color = glass.accent) }
        }
        if (entries.isEmpty()) {
            Text(
                text = "No stream events recorded yet. Play any track to trace InnerTube, Piped, Invidious & Saavn probes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(entries) { entry ->
                    val statusColor = if (entry.isSuccess) Color(0xFF34D399) else MaterialTheme.colorScheme.error
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(statusColor.copy(alpha = 0.09f))
                            .padding(10.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${entry.stage} • ${entry.source}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFamily),
                                color = statusColor
                            )
                            Text(
                                fmt.format(Date(entry.timestampMs)),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "${entry.trackTitle.ifBlank { entry.trackId }}${entry.httpCode?.let { " [HTTP $it]" } ?: ""}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = entry.detail,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onClear, modifier = Modifier.weight(1f)) {
                Text("Clear Log", color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    val report = onExportReport()
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "SkyWave Stream Diagnostics")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Diagnostics"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp), tint = Color(0xFF031926))
                Spacer(Modifier.width(6.dp))
                Text("Share", color = Color(0xFF031926))
            }
        }
    }
}
