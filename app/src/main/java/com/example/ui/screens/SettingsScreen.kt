package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.BuildConfig
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IntegrationStatus
import com.example.model.PlayerPreferences
import com.example.model.SourceHealth
import com.example.model.StreamDiagnosticEntry
import com.example.model.StreamFormat
import com.example.ui.components.GlassLab40Dialog
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ShareCardGenerator
import com.example.ui.components.SkyWaveBackdrop
import com.example.ui.components.UserFeedbackGlassDialog
import com.example.ui.theme.LocalSkyWaveGlass
import com.example.ui.theme.LocalSkyWaveStrings
import java.util.Locale

enum class SettingsCategory(
    val title: String,
    val icon: ImageVector,
    val keywords: String
) {
    APPEARANCE("Appearance", Icons.Filled.Palette, "theme dark oled light sky blue accent font picker 20 navbar glass tint compact vivo origin island capsule live"),
    PLAYER("Player & MiniPlayer", Icons.Filled.PlayCircle, "player vinyl orbit immersive miniplayer timeline swipe dismiss canvas screen headset"),
    PLAYBACK("Playback & Audio", Icons.Filled.HighQuality, "audio video quality stream priority invidious piped saavn dac bit-perfect buffer crossfade gapless pitch normalize silence"),
    LYRICS("Lyrics", Icons.Filled.Lyrics, "lyrics lrclib wave classic halo karaoke word sync romanization translation blur offset contribute lrc"),
    HAPTICS("Music Haptics", Icons.Filled.Vibration, "haptics vibrate beat feedback pulse strength"),
    ADDONS("Lossless Addons & Sources", Icons.Filled.Extension, "addon lossless mirror flac health endpoint ping invidious piped"),
    INTEGRATIONS("Integrations", Icons.Filled.Hub, "lastfm listenbrainz scrobble discord rpc token verify"),
    NOTIFICATIONS("Notifications & Privacy", Icons.Filled.Notifications, "notification wavy privacy local only diagnostic log"),
    EXPERIMENTAL("Experimental", Icons.Filled.Science, "experimental gpu blur early lyrics infinite radio precache"),
    BACKUP("Data, Downloads & Backup", Icons.Filled.Backup, "backup restore json youtube spotify playlist import export local folder saf storage cache"),
    LANGUAGE("Language", Icons.Filled.Language, "language english tamil தமிழ் locale"),
    DIAGNOSTICS("About & Diagnostics", Icons.Filled.Info, "about version diagnostics stream log codec signal path report")
}

private data class SettingsSearchEntry(
    val label: String,
    val sectionLabel: String,
    val target: SettingsCategory
)

private val SETTINGS_SEARCH_INDEX = listOf(
    SettingsSearchEntry("Theme Mode (Midnight, OLED, Daylight)", "Appearance", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("Signature Sky Blue Accent", "Appearance", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("App Font Picker (20 Fonts)", "Appearance", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("Navbar Style (Liquid Glass / Classic / Compact)", "Appearance", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("Dynamic Artwork Tint", "Appearance", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("Compact Track Cards", "Appearance", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("Vivo Origin Island & Live Capsule", "Appearance", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("Player Visual Style (Immersive / Vinyl Orbit)", "Player & MiniPlayer", SettingsCategory.PLAYER),
    SettingsSearchEntry("MiniPlayer Timeline Style & Swipes", "Player & MiniPlayer", SettingsCategory.PLAYER),
    SettingsSearchEntry("Keep Screen On & Headset Disconnect", "Player & MiniPlayer", SettingsCategory.PLAYER),
    SettingsSearchEntry("Streaming Source Priority & Invidious", "Playback & Audio", SettingsCategory.PLAYBACK),
    SettingsSearchEntry("Audio Buffer Size (Live Reload)", "Playback & Audio", SettingsCategory.PLAYBACK),
    SettingsSearchEntry("Bit-Perfect USB DAC Driver", "Playback & Audio", SettingsCategory.PLAYBACK),
    SettingsSearchEntry("Crossfade, Pitch, Gapless & Skip Silence", "Playback & Audio", SettingsCategory.PLAYBACK),
    SettingsSearchEntry("Lyrics Style (Wave / Classic / Halo)", "Lyrics", SettingsCategory.LYRICS),
    SettingsSearchEntry("Karaoke Word-Sync & Romanization", "Lyrics", SettingsCategory.LYRICS),
    SettingsSearchEntry("Blur Inactive Lyrics & Sync Offset", "Lyrics", SettingsCategory.LYRICS),
    SettingsSearchEntry("Music Beat Haptics & Test Pulse", "Music Haptics", SettingsCategory.HAPTICS),
    SettingsSearchEntry("Custom Lossless Addon URL & Health Check", "Addons & Sources", SettingsCategory.ADDONS),
    SettingsSearchEntry("Last.fm, ListenBrainz & Discord RPC", "Integrations", SettingsCategory.INTEGRATIONS),
    SettingsSearchEntry("Wavy Notification & Privacy Mode", "Notifications & Privacy", SettingsCategory.NOTIFICATIONS),
    SettingsSearchEntry("GPU Blur & Infinite Radio Refill", "Experimental", SettingsCategory.EXPERIMENTAL),
    SettingsSearchEntry("Cookie-Free JSON Backup & Restore", "Data & Backup", SettingsCategory.BACKUP),
    SettingsSearchEntry("Import YouTube / Spotify Playlist (Online)", "Data & Backup", SettingsCategory.BACKUP),
    SettingsSearchEntry("Import M3U / M3U8 / CSV Playlist", "Data & Backup", SettingsCategory.BACKUP),
    SettingsSearchEntry("Local Music Folder (Zero-Permission SAF)", "Data & Backup", SettingsCategory.BACKUP),
    SettingsSearchEntry("Language (English / தமிழ்)", "Language", SettingsCategory.LANGUAGE),
    SettingsSearchEntry("Live Stream Diagnostics Log", "About & Diagnostics", SettingsCategory.DIAGNOSTICS)
)

@Composable
fun SettingsScreen(
    prefs: PlayerPreferences,
    downloadsCount: Int,
    downloadsSizeMb: Double,
    localTracksCount: Int,
    sourceHealth: List<SourceHealth>,
    isCheckingHealth: Boolean,
    activeStream: StreamFormat?,
    sourceClient: String,
    diagnosticsLog: List<StreamDiagnosticEntry>,
    lastFmStatus: IntegrationStatus,
    listenBrainzStatus: IntegrationStatus,
    hapticsStatus: String,
    initialCategory: SettingsCategory? = null,
    callbacks: SettingsCallbacks,
    onBack: () -> Unit,
    activeTrack: com.example.model.TrackItem? = null,
    onQuickSearch: (String) -> Unit = {},
    onSetPlaybackSpeed: (Float) -> Unit = {},
    onSetSleepTimer: (Int?) -> Unit = {},
    onClearStreamCache: () -> Unit = {}
) {
    val glass = LocalSkyWaveGlass.current
    val strings = LocalSkyWaveStrings.current
    var activeCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var searchQuery by remember { mutableStateOf("") }
    var showFontPicker by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showGlassLab40 by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var headerDragY by remember { mutableFloatStateOf(0f) }
    val settingsContext = androidx.compose.ui.platform.LocalContext.current
    val settingsSupabase = remember { com.example.data.remote.SupabaseClient() }

    BackHandler {
        if (activeCategory != null) activeCategory = null else onBack()
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) callbacks.onExportBackupJson(uri) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) callbacks.onImportBackupJson(uri) }

    val exportM3uLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri -> if (uri != null) callbacks.onExportM3u8(uri) }

    val filteredCategories = remember(searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) SettingsCategory.entries
        else SettingsCategory.entries.filter {
            it.title.lowercase(Locale.ROOT).contains(q) || it.keywords.contains(q)
        }
    }
    val matchingItems = remember(searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) emptyList()
        else SETTINGS_SEARCH_INDEX.filter {
            it.label.lowercase(Locale.ROOT).contains(q) || it.sectionLabel.lowercase(Locale.ROOT).contains(q)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(glass.accentBright.copy(alpha = 0.4f), Color.Transparent)),
                shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
            )
    ) {
        SkyWaveBackdrop {
            Column(modifier = Modifier.fillMaxSize()) {
                // Sheet Drag Handle + Swipe-down to dismiss Settings Sheet
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(activeCategory) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (headerDragY > 120f) {
                                        if (activeCategory != null) activeCategory = null else onBack()
                                    }
                                    headerDragY = 0f
                                },
                                onDragCancel = { headerDragY = 0f },
                                onVerticalDrag = { _, amt -> headerDragY = (headerDragY + amt).coerceAtLeast(0f) }
                            )
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 10.dp, bottom = 2.dp)
                            .width(42.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(glass.accent.copy(alpha = 0.45f))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (activeCategory != null) activeCategory = null else onBack() },
                            modifier = Modifier.testTag("settings_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }
                        Text(
                            text = activeCategory?.title ?: strings.settings,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onBack, modifier = Modifier.testTag("settings_close_button")) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
                        }
                    }
                }

                // Spring-animated transition between Settings hub and 12 modal sub-pages
                AnimatedContent(
                    targetState = activeCategory,
                    transitionSpec = {
                        if (targetState != null) {
                            (slideInHorizontally(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)) { it / 2 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 4 } + fadeOut())
                        } else {
                            (slideInHorizontally(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)) { -it / 3 } + fadeIn()) togetherWith
                                (slideOutHorizontally { it / 2 } + fadeOut())
                        }
                    },
                    label = "settings_nav",
                    modifier = Modifier.fillMaxSize()
                ) { catState ->
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (catState == null) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(strings.searchSettings) },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = glass.accent) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear_search))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(50),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = glass.glassSurfaceStrong,
                                    unfocusedContainerColor = glass.glassSurface,
                                    focusedBorderColor = glass.accent,
                                    unfocusedBorderColor = glass.glassBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 10.dp)
                                    .testTag("settings_search_input")
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            when (catState) {
                                null -> {
                                    if (searchQuery.isNotBlank() && matchingItems.isNotEmpty()) {
                                        item { SettingSectionHeader("Matching Settings") }
                                        items(matchingItems) { item ->
                                            SettingsCategoryCard(
                                                icon = item.target.icon,
                                                title = item.label,
                                                subtitle = item.sectionLabel,
                                                tag = "settings_match_${item.target.name.lowercase(Locale.ROOT)}",
                                                onClick = {
                                                    activeCategory = item.target
                                                    if (item.target == SettingsCategory.ADDONS) callbacks.onCheckHealth()
                                                }
                                            )
                                        }
                                    }

                                    if (searchQuery.isBlank()) {
                                        // Editable Profile Card (LastWave v6.0.0 Reference UI)
                                        item {
                                            LiquidGlassCard(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(24.dp),
                                                strong = true
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(62.dp)
                                                            .clip(CircleShape)
                                                            .background(glass.accent.copy(alpha = 0.22f))
                                                            .border(2.dp, glass.accentBright.copy(alpha = 0.7f), CircleShape)
                                                            .clickable { showEditProfileDialog = true },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (prefs.profileAvatarUri.isNotBlank()) {
                                                            AsyncImage(
                                                                model = prefs.profileAvatarUri,
                                                                contentDescription = "Profile photo",
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                        } else {
                                                            Icon(
                                                                imageVector = Icons.Filled.Person,
                                                                contentDescription = "Profile",
                                                                tint = glass.accentBright,
                                                                modifier = Modifier.size(32.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(Modifier.width(14.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = prefs.profileName,
                                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = prefs.profileHandle,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                        Spacer(Modifier.height(3.dp))
                                                        Text(
                                                            text = prefs.profileBadge.uppercase(Locale.ROOT),
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = glass.accentBright,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(42.dp)
                                                            .clip(CircleShape)
                                                            .background(glass.glassSurfaceStrong)
                                                            .border(1.dp, glass.glassBorder, CircleShape)
                                                            .clickable { showEditProfileDialog = true }
                                                            .testTag("edit_profile_button"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Edit,
                                                            contentDescription = "Edit profile",
                                                            tint = glass.accentBright,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        item {
                                            SettingsCategoryCard(
                                                icon = Icons.Filled.GraphicEq,
                                                title = "Equalizer & AutoEQ",
                                                subtitle = if (prefs.eqEnabled) "Active (${prefs.activeEqPresetId})" else "15-band parametric EQ & Spatializer",
                                                tag = "settings_eq_shortcut",
                                                onClick = callbacks.onOpenEqualizer
                                            )
                                        }
                                        item {
                                            SettingsCategoryCard(
                                                icon = Icons.Filled.AutoAwesome,
                                                title = "Glass Lab • 90 Features",
                                                subtitle = "50 NEW in v2.5.0 • 2026 fluid UI, speed, sleep, shortcuts & tools",
                                                tag = "settings_glass_lab_40",
                                                onClick = { showGlassLab40 = true }
                                            )
                                        }
                                        item {
                                            SettingsCategoryCard(
                                                icon = Icons.Filled.Feedback,
                                                title = "Send Feedback",
                                                subtitle = "Rate SkyWave • Saved to Supabase Cloud or Email",
                                                tag = "settings_feedback_button",
                                                onClick = { showFeedbackDialog = true }
                                            )
                                        }
                                        item {
                                            SettingsCategoryCard(
                                                icon = Icons.Filled.Share,
                                                title = "Share SkyWave App",
                                                subtitle = "Send website & direct signed APK link to friends",
                                                tag = "settings_share_app",
                                                onClick = { ShareCardGenerator.launchShareApp(settingsContext) }
                                            )
                                        }
                                    }

                                    if (filteredCategories.isNotEmpty()) {
                                        if (searchQuery.isNotBlank()) item { SettingSectionHeader("Categories") }
                                        items(filteredCategories) { cat ->
                                            SettingsCategoryCard(
                                                icon = cat.icon,
                                                title = cat.title,
                                                subtitle = categorySubtitle(cat, prefs, downloadsCount, downloadsSizeMb, localTracksCount, diagnosticsLog.size),
                                                tag = "settings_cat_${cat.name.lowercase(Locale.ROOT)}",
                                                onClick = {
                                                    activeCategory = cat
                                                    if (cat == SettingsCategory.ADDONS) callbacks.onCheckHealth()
                                                }
                                            )
                                        }
                                    }
                                    if (filteredCategories.isEmpty() && matchingItems.isEmpty()) {
                                        item {
                                            Text(
                                                text = "No settings match \"$searchQuery\".",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(24.dp)
                                            )
                                        }
                                    }
                                }

                                SettingsCategory.APPEARANCE -> item {
                                    AppearanceSettingsSection(prefs, callbacks, onOpenFontPicker = { showFontPicker = true })
                                }
                                SettingsCategory.PLAYER -> item { PlayerSettingsSection(prefs, callbacks) }
                                SettingsCategory.PLAYBACK -> item { PlaybackSettingsSection(prefs, callbacks) }
                                SettingsCategory.LYRICS -> item { LyricsSettingsSection(prefs, callbacks) }
                                SettingsCategory.HAPTICS -> item { HapticsSettingsSection(prefs, hapticsStatus, callbacks) }
                                SettingsCategory.ADDONS -> item { AddonsSettingsSection(prefs, sourceHealth, isCheckingHealth, callbacks) }
                                SettingsCategory.INTEGRATIONS -> item {
                                    IntegrationsSettingsSection(prefs, lastFmStatus, listenBrainzStatus, callbacks)
                                }
                                SettingsCategory.NOTIFICATIONS -> item { NotificationsPrivacySection(prefs, callbacks) }
                                SettingsCategory.EXPERIMENTAL -> item { ExperimentalSettingsSection(prefs, callbacks) }
                                SettingsCategory.BACKUP -> item {
                                    BackupStorageSection(
                                        prefs = prefs,
                                        downloadsCount = downloadsCount,
                                        downloadsSizeMb = downloadsSizeMb,
                                        localTracksCount = localTracksCount,
                                        onExportJsonClick = { exportJsonLauncher.launch("skywave_backup.json") },
                                        onImportJsonClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                                        onExportM3uClick = { exportM3uLauncher.launch("skywave_playlists.m3u8") },
                                        cb = callbacks
                                    )
                                }
                                SettingsCategory.LANGUAGE -> item { LanguageSettingsSection(prefs, callbacks) }
                                SettingsCategory.DIAGNOSTICS -> item {
                                    DiagnosticsSettingsSection(
                                        prefs = prefs,
                                        activeStream = activeStream,
                                        sourceClient = sourceClient,
                                        diagnosticsLog = diagnosticsLog,
                                        onOpenDiagnosticsDialog = { showDiagnosticsDialog = true }
                                    )
                                }
                            }
                            item { Spacer(Modifier.height(32.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (showFontPicker) {
        FontPickerDialog(
            selectedFont = prefs.fontOption,
            onSelectFont = { callbacks.onFontChange(it) },
            onDismiss = { showFontPicker = false }
        )
    }

    if (showDiagnosticsDialog) {
        StreamDiagnosticsDialog(
            entries = diagnosticsLog,
            onClear = callbacks.onClearDiagnostics,
            onExportReport = callbacks.onExportDiagnosticsReport,
            onDismiss = { showDiagnosticsDialog = false }
        )
    }

    if (showGlassLab40) {
        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
        GlassLab40Dialog(
            downloadsCount = downloadsCount,
            onActionTriggered = { actionId ->
                when (actionId) {
                    "f31_pomodoro_25" -> {
                        onSetSleepTimer(25)
                        android.widget.Toast.makeText(settingsContext, "Focus Pomodoro timer set for 25 min", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f38_haptic_preview" -> callbacks.onTestHapticPulse()
                    "f39_theme_cycle" -> {
                        val allModes = com.example.model.ThemeMode.entries
                        val next = allModes[(allModes.indexOf(prefs.themeMode) + 1) % allModes.size]
                        callbacks.onThemeModeChange(next)
                        android.widget.Toast.makeText(settingsContext, "Theme: ${next.label}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f54_crossfade_2s" -> {
                        callbacks.onCrossfadeChange(2)
                        android.widget.Toast.makeText(settingsContext, "Crossfade set to 2s", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f55_crossfade_4s" -> {
                        callbacks.onCrossfadeChange(4)
                        android.widget.Toast.makeText(settingsContext, "Crossfade set to 4s", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f56_crossfade_8s" -> {
                        callbacks.onCrossfadeChange(8)
                        android.widget.Toast.makeText(settingsContext, "Crossfade set to 8s", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f57_speed_075" -> {
                        onSetPlaybackSpeed(0.75f)
                        android.widget.Toast.makeText(settingsContext, "Playback speed: 0.75x", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f58_speed_125" -> {
                        onSetPlaybackSpeed(1.25f)
                        android.widget.Toast.makeText(settingsContext, "Playback speed: 1.25x", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f59_speed_150" -> {
                        onSetPlaybackSpeed(1.50f)
                        android.widget.Toast.makeText(settingsContext, "Playback speed: 1.50x", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f60_sleep_timer_15" -> {
                        onSetSleepTimer(15)
                        android.widget.Toast.makeText(settingsContext, "Sleep timer set: 15 min", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f61_sleep_timer_30" -> {
                        onSetSleepTimer(30)
                        android.widget.Toast.makeText(settingsContext, "Sleep timer set: 30 min", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f62_live_tamil_radio" -> { showGlassLab40 = false; onQuickSearch("Tamil live music radio") }
                    "f63_live_hindi_radio" -> { showGlassLab40 = false; onQuickSearch("Hindi 24/7 live music") }
                    "f64_live_lofi_radio" -> { showGlassLab40 = false; onQuickSearch("lofi hip hop live radio") }
                    "f65_mood_workout" -> { showGlassLab40 = false; onQuickSearch("high energy workout gym songs") }
                    "f66_mood_chill" -> { showGlassLab40 = false; onQuickSearch("chill late night acoustic vibes") }
                    "f67_mood_melody" -> { showGlassLab40 = false; onQuickSearch("evergreen tamil melody hits") }
                    "f68_mood_devotional" -> { showGlassLab40 = false; onQuickSearch("peaceful devotional morning songs") }
                    "f69_open_charts" -> { showGlassLab40 = false; onQuickSearch("top trending india songs") }
                    "f70_open_new_releases" -> { showGlassLab40 = false; onQuickSearch("latest new music releases 2026") }
                    "f71_open_podcasts" -> { showGlassLab40 = false; onQuickSearch("music podcast india") }
                    "f75_copy_track_meta" -> {
                        val t = activeTrack
                        if (t != null) {
                            val txt = "${t.title} — ${t.artist}\nAlbum: ${t.album.ifBlank { "Single" }}\nID: ${t.id}"
                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(txt))
                            android.widget.Toast.makeText(settingsContext, "Copied active track info!", android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            android.widget.Toast.makeText(settingsContext, "Play a track first to copy its info", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                    "f76_copy_diag_report" -> {
                        val report = callbacks.onExportDiagnosticsReport()
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(report))
                        android.widget.Toast.makeText(settingsContext, "Diagnostics report copied!", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f77_lyrics_font_up" -> {
                        val next = (prefs.lyricFontScale + 0.1f).coerceAtMost(1.8f)
                        callbacks.onLyricFontScaleChange(next)
                        android.widget.Toast.makeText(settingsContext, "Lyrics scale: ${(next * 100).toInt()}%", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f78_lyrics_font_down" -> {
                        val next = (prefs.lyricFontScale - 0.1f).coerceAtLeast(0.7f)
                        callbacks.onLyricFontScaleChange(next)
                        android.widget.Toast.makeText(settingsContext, "Lyrics scale: ${(next * 100).toInt()}%", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f79_lyrics_reset_offset" -> {
                        callbacks.onLyricOffsetChange(0L)
                        android.widget.Toast.makeText(settingsContext, "Lyrics sync offset reset to 0 ms", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f80_toggle_karaoke" -> {
                        val next = !prefs.karaokeWordSync
                        callbacks.onKaraokeSyncChange(next)
                        android.widget.Toast.makeText(settingsContext, "Karaoke Word-Sync: ${if (next) "ON" else "OFF"}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    "f83_clear_stream_cache" -> {
                        onClearStreamCache()
                        android.widget.Toast.makeText(settingsContext, "Stream URL cache cleared!", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    else -> {
                        android.widget.Toast.makeText(
                            settingsContext,
                            "Activated: ${actionId.substringAfter('_').replace('_', ' ')}",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            onOpenFeedback = { showFeedbackDialog = true },
            onDismiss = { showGlassLab40 = false }
        )
    }

    if (showFeedbackDialog) {
        UserFeedbackGlassDialog(
            supabaseClient = settingsSupabase,
            onDismiss = { showFeedbackDialog = false }
        )
    }

    if (showEditProfileDialog) {
        var nameInput by remember { mutableStateOf(prefs.profileName) }
        var handleInput by remember { mutableStateOf(prefs.profileHandle) }
        var badgeInput by remember { mutableStateOf(prefs.profileBadge) }
        var avatarUriInput by remember { mutableStateOf(prefs.profileAvatarUri) }
        val photoPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) avatarUriInput = uri.toString()
        }
        val dialogShape = RoundedCornerShape(30.dp)
        val fieldShape = RoundedCornerShape(18.dp)
        val glassFieldColors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color(0xFF0A2440).copy(alpha = 0.78f),
            unfocusedContainerColor = Color(0xFF071A30).copy(alpha = 0.65f),
            focusedBorderColor = Color(0xFF7DD3FC),
            unfocusedBorderColor = Color(0xFF7DD3FC).copy(alpha = 0.28f),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color(0xFFF0F9FF),
            cursorColor = Color(0xFF7DD3FC),
            focusedLabelColor = Color(0xFF7DD3FC),
            unfocusedLabelColor = Color(0xFFBAE6FD)
        )
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showEditProfileDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(dialogShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF102E4F).copy(alpha = 0.90f),
                                Color(0xFF071729).copy(alpha = 0.94f)
                            )
                        )
                    )
                    .border(
                        width = 1.25.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.50f),
                                Color(0xFF7DD3FC).copy(alpha = 0.55f),
                                Color(0xFFA78BFA).copy(alpha = 0.30f),
                                Color(0xFF38BDF8).copy(alpha = 0.38f)
                            )
                        ),
                        shape = dialogShape
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.60f), Color(0xFF7DD3FC).copy(alpha = 0.45f), Color.Transparent)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Edit Profile",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFFF8FAFC)
                            )
                            Text(
                                text = "Personalize your SkyWave identity",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFBAE6FD)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(1.dp, Color(0xFFBAE6FD).copy(alpha = 0.28f), CircleShape)
                                .clickable { showEditProfileDialog = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color(0xFFE0F2FE), modifier = Modifier.size(18.dp))
                        }
                    }

                    // Glowing Avatar Ring + Camera Badge
                    Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color(0xFF38BDF8).copy(alpha = 0.36f), Color(0xFF0A2440).copy(alpha = 0.85f))
                                    )
                                )
                                .border(
                                    2.dp,
                                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.72f), Color(0xFF7DD3FC), Color(0xFF0EA5E9))),
                                    CircleShape
                                )
                                .clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarUriInput.isNotBlank()) {
                                AsyncImage(
                                    model = avatarUriInput,
                                    contentDescription = "Pick avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = Color(0xFFBAE6FD),
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xFF7DD3FC), Color(0xFF0EA5E9))))
                                .border(1.5.dp, Color(0xFF071729), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, tint = Color(0xFF021626), modifier = Modifier.size(15.dp))
                        }
                    }

                    androidx.compose.material3.Surface(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        color = Color(0xFF38BDF8).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.42f))
                    ) {
                        Text(
                            text = "Change Photo",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF7DD3FC),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
                        )
                    }

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        shape = fieldShape,
                        colors = glassFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it },
                        label = { Text("Handle (@name)") },
                        singleLine = true,
                        shape = fieldShape,
                        colors = glassFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = badgeInput,
                        onValueChange = { badgeInput = it },
                        label = { Text("Status Badge") },
                        singleLine = true,
                        shape = fieldShape,
                        colors = glassFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.Surface(
                            onClick = { showEditProfileDialog = false },
                            color = Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBAE6FD).copy(alpha = 0.28f)),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("Cancel", color = Color(0xFFE0F2FE), fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFF7DD3FC))))
                                .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .clickable {
                                    callbacks.onUpdateProfile(nameInput, handleInput, badgeInput, avatarUriInput)
                                    showEditProfileDialog = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Save Profile", color = Color(0xFF021626), fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

private fun categorySubtitle(
    cat: SettingsCategory,
    prefs: PlayerPreferences,
    downloadsCount: Int,
    downloadsSizeMb: Double,
    localTracksCount: Int,
    diagnosticsCount: Int
): String = when (cat) {
    SettingsCategory.APPEARANCE -> "${prefs.themeMode.label} • ${prefs.fontOption.label} • ${prefs.navbarStyle.label}"
    SettingsCategory.PLAYER -> "${prefs.playerVisualStyle.label} • ${prefs.miniPlayerTimelineStyle.label}"
    SettingsCategory.PLAYBACK -> "${prefs.streamSourcePriority.label} • ${if (prefs.bitPerfectEnabled) "Bit-Perfect" else prefs.bufferPreset.label.substringBefore(" (")}"
    SettingsCategory.LYRICS -> "${prefs.lyricsAnimationStyle.label} • ${prefs.lyricsProviderMode.label.substringBefore(" (")}"
    SettingsCategory.HAPTICS -> if (prefs.musicHapticsEnabled) "Active (${prefs.hapticStrength.label})" else "Disabled by default"
    SettingsCategory.ADDONS -> "Custom mirror URL & live endpoint status"
    SettingsCategory.INTEGRATIONS -> "Last.fm • ListenBrainz • Discord RPC"
    SettingsCategory.NOTIFICATIONS -> "Wavy bar • Local privacy • Diagnostics toggle"
    SettingsCategory.EXPERIMENTAL -> "GPU blur • Early lyrics • Infinite radio"
    SettingsCategory.BACKUP -> String.format(Locale.US, "%d offline (%.1f MB) • %d local files", downloadsCount, downloadsSizeMb, localTracksCount)
    SettingsCategory.LANGUAGE -> prefs.appLanguage.label
    SettingsCategory.DIAGNOSTICS -> "SkyWave v${BuildConfig.VERSION_NAME} • $diagnosticsCount stream event(s)"
}

@Composable
private fun SettingsCategoryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth().testTag(tag),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(glass.accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = glass.accent, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
