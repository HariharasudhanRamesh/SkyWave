package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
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
    APPEARANCE("Appearance", Icons.Filled.Palette, "theme dark oled light sky blue accent font picker 20 navbar glass tint compact vivo origin island capsule live video wallpaper"),
    AMBIENT_STUDIO("Ambient & Focus Studio", Icons.Filled.GraphicEq, "ambient focus sleep soundscapes rain ocean fireplace thunder lofi 432hz binaural offline"),
    WIDGETS_STUDIO("Widgets Studio (10)", Icons.Filled.Widgets, "widgets home screen pin compact large pill search moods stats ambient dock surprise eq timer"),
    SHORTCUTS("Shortcuts & Palette", Icons.Filled.AutoAwesome, "shortcuts pin home widget quick settings tile command palette launcher"),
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
    SettingsSearchEntry("Offline Ambient & Focus Soundscapes (20)", "Ambient & Focus Studio", SettingsCategory.AMBIENT_STUDIO),
    SettingsSearchEntry("20 HD Offline Video Wallpapers (MP4)", "Appearance", SettingsCategory.APPEARANCE),
    SettingsSearchEntry("Pin Home Screen Shortcuts & Widget", "Shortcuts & Palette", SettingsCategory.SHORTCUTS),
    SettingsSearchEntry("10 Android Home Screen Widgets Gallery", "Widgets Studio (10)", SettingsCategory.WIDGETS_STUDIO),
    SettingsSearchEntry("Quick Command Palette", "Shortcuts & Palette", SettingsCategory.SHORTCUTS),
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
    onClearStreamCache: () -> Unit = {},
    onQuickTab: (com.example.ui.components.SkyWaveTab) -> Unit = {},
    onOpenAmbientStudio: () -> Unit = {},
    onOpenCommandPalette: () -> Unit = {},
    networkStatus: com.example.data.NetworkStatus = com.example.data.NetworkStatus()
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
                                            // 2027 Studio Live System Status Strip
                                            LiquidGlassCard(shape = RoundedCornerShape(22.dp)) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "SkyWave v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE}",
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                            color = glass.accentBright
                                                        )
                                                        Text(
                                                            text = if (networkStatus.isOnline) "${networkStatus.connectionType} • Fast" else "Offline Mode",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = if (networkStatus.isOnline) Color(0xFF4ADE80) else Color(0xFFFDE68A)
                                                        )
                                                    }
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        androidx.compose.material3.Surface(
                                                            onClick = onOpenAmbientStudio,
                                                            color = glass.accent.copy(alpha = 0.20f),
                                                            shape = RoundedCornerShape(50),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Text(
                                                                "Ambient Studio",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = Color.White,
                                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                                modifier = Modifier.padding(vertical = 8.dp)
                                                            )
                                                        }
                                                        androidx.compose.material3.Surface(
                                                            onClick = onOpenCommandPalette,
                                                            color = glass.accent.copy(alpha = 0.20f),
                                                            shape = RoundedCornerShape(50),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Text(
                                                                "Quick Palette",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = Color.White,
                                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                                modifier = Modifier.padding(vertical = 8.dp)
                                                            )
                                                        }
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
                                                title = "SkyWave 2027 Lab • 710 Features",
                                                subtitle = "500 NEW 2027 Studio & Low-Data controls • 190 Lab • 20 OS",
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
                                SettingsCategory.AMBIENT_STUDIO -> item {
                                    SettingsCategoryCard(
                                        icon = Icons.Filled.GraphicEq,
                                        title = "Launch Ambient & Focus Studio",
                                        subtitle = "Mix 20 offline 48 kHz soundscapes + 20 HD MP4 loops",
                                        tag = "settings_open_ambient_studio",
                                        onClick = onOpenAmbientStudio
                                    )
                                }
                                SettingsCategory.WIDGETS_STUDIO -> item {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        SettingSectionHeader("Tap any widget to pin onto Home Screen (10 Total)")
                                        val widgetStyles = listOf(
                                            Triple(R.drawable.img_skywave_hero, Icons.Filled.PlayCircle, Color(0xFF38BDF8)),
                                            Triple(R.drawable.img_album_placeholder, Icons.Filled.MusicNote, Color(0xFF22D3EE)),
                                            Triple(R.drawable.ic_skywave_fg, Icons.Filled.PlayArrow, Color(0xFF818CF8)),
                                            Triple(R.drawable.img_skywave_hero, Icons.Filled.Search, Color(0xFF34D399)),
                                            Triple(R.drawable.img_album_placeholder, Icons.Filled.AutoAwesome, Color(0xFFEC4899)),
                                            Triple(R.drawable.img_skywave_hero, Icons.Filled.GraphicEq, Color(0xFFF59E0B)),
                                            Triple(R.drawable.img_album_placeholder, Icons.Filled.Spa, Color(0xFF10B981)),
                                            Triple(R.drawable.ic_skywave_fg, Icons.Filled.Apps, Color(0xFF0EA5E9)),
                                            Triple(R.drawable.img_album_placeholder, Icons.Filled.Shuffle, Color(0xFFA78BFA)),
                                            Triple(R.drawable.img_skywave_hero, Icons.Filled.Timer, Color(0xFFF43F5E))
                                        )
                                        com.example.widget.SkyWaveWidgetsHelper.WIDGET_CATALOG.forEachIndexed { idx, spec ->
                                            val (thumbRes, iconVec, accentCol) = widgetStyles[idx % widgetStyles.size]
                                            LiquidGlassCard(
                                                shape = RoundedCornerShape(18.dp),
                                                onClick = {
                                                    val ok = com.example.widget.SkyWaveWidgetsHelper.pinWidgetByClass(
                                                        settingsContext, spec.providerClass
                                                    )
                                                    val msg = if (ok) {
                                                        "Confirm prompt to add ${spec.title} (${spec.size})"
                                                    } else {
                                                        "Long-press Home Screen -> Widgets -> SkyWave"
                                                    }
                                                    android.widget.Toast.makeText(settingsContext, msg, android.widget.Toast.LENGTH_LONG).show()
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(
                                                        0.85.dp,
                                                        Brush.linearGradient(listOf(accentCol.copy(alpha = 0.65f), Color.White.copy(alpha = 0.18f), accentCol.copy(alpha = 0.25f))),
                                                        RoundedCornerShape(18.dp)
                                                    )
                                                    .testTag("pin_widget_${spec.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    // Real artwork thumbnail preview + glowing icon badge + widget size pill
                                                    Box(
                                                        modifier = Modifier
                                                            .size(52.dp)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .border(1.dp, accentCol.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                                                    ) {
                                                        Image(
                                                            painter = painterResource(thumbRes),
                                                            contentDescription = spec.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(
                                                                    Brush.linearGradient(
                                                                        listOf(accentCol.copy(alpha = 0.42f), Color(0xFF031020).copy(alpha = 0.66f))
                                                                    )
                                                                ),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = iconVec,
                                                                contentDescription = null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(22.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(
                                                                text = spec.title,
                                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Surface(
                                                                color = accentCol.copy(alpha = 0.22f),
                                                                shape = RoundedCornerShape(50),
                                                                border = androidx.compose.foundation.BorderStroke(0.6.dp, accentCol.copy(alpha = 0.55f))
                                                            ) {
                                                                Text(
                                                                    text = spec.size,
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                                    color = accentCol,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                                )
                                                            }
                                                        }
                                                        Spacer(Modifier.height(2.dp))
                                                        Text(
                                                            text = spec.desc,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Filled.ChevronRight,
                                                        contentDescription = "Pin widget",
                                                        tint = accentCol,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                SettingsCategory.SHORTCUTS -> item {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        SettingsCategoryCard(
                                            icon = Icons.Filled.AutoAwesome,
                                            title = "Open Quick Command Palette",
                                            subtitle = "Search actions, presets, wallpapers & OS panels",
                                            tag = "settings_open_palette",
                                            onClick = onOpenCommandPalette
                                        )
                                        SettingsCategoryCard(
                                            icon = Icons.Filled.Info,
                                            title = "Pin Ambient Studio Shortcut",
                                            subtitle = "Add direct 1-tap icon to Android Home Screen",
                                            tag = "settings_pin_ambient",
                                            onClick = {
                                                com.example.os.AndroidOsHub.pinCustomShortcut(
                                                    settingsContext, "pin_ambient_s", "Ambient", "Ambient & Focus Studio", "skywave://tab/ambient"
                                                )
                                            }
                                        )
                                        SettingsCategoryCard(
                                            icon = Icons.Filled.PlayCircle,
                                            title = "Pin Surprise Mix Shortcut",
                                            subtitle = "Start shuffled listening straight from Home Screen",
                                            tag = "settings_pin_mix",
                                            onClick = {
                                                com.example.os.AndroidOsHub.pinCustomShortcut(
                                                    settingsContext, "pin_shuffle_s", "Surprise Mix", "Play Surprise Mix", "skywave://action/shuffle"
                                                )
                                            }
                                        )
                                        SettingsCategoryCard(
                                            icon = Icons.Filled.GraphicEq,
                                            title = "Pin EQ & +9dB Amp Shortcut",
                                            subtitle = "Open 15-Band Equalizer directly from launcher",
                                            tag = "settings_pin_eq",
                                            onClick = {
                                                com.example.os.AndroidOsHub.pinCustomShortcut(
                                                    settingsContext, "pin_eq_s", "EQ & Amp", "15-Band EQ & +9dB Amp", "skywave://action/eq"
                                                )
                                            }
                                        )
                                        SettingsCategoryCard(
                                            icon = Icons.Filled.Widgets,
                                            title = "Pin Home Screen Music Widget",
                                            subtitle = "Sky Blue Liquid Glass player widget",
                                            tag = "settings_pin_widget",
                                            onClick = { com.example.os.AndroidOsHub.pinHomeWidget(settingsContext) }
                                        )
                                        SettingsCategoryCard(
                                            icon = Icons.Filled.Notifications,
                                            title = "Refresh Dynamic App Shortcuts",
                                            subtitle = "Updates long-press launcher icon shortcuts",
                                            tag = "settings_refresh_shortcuts",
                                            onClick = {
                                                com.example.os.AndroidOsHub.registerDynamicShortcuts(settingsContext)
                                                android.widget.Toast.makeText(settingsContext, "Refreshed 4 launcher shortcuts!", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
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
        val labScope = androidx.compose.runtime.rememberCoroutineScope()
        GlassLab40Dialog(
            downloadsCount = downloadsCount,
            onActionTriggered = { actionId ->
                com.example.ui.components.GlassLabActionHandler.handle(
                    actionId = actionId,
                    context = settingsContext,
                    scope = labScope,
                    prefs = prefs,
                    callbacks = callbacks,
                    activeTrack = activeTrack,
                    downloadsCount = downloadsCount,
                    networkStatus = networkStatus,
                    onQuickSearch = onQuickSearch,
                    onSetPlaybackSpeed = onSetPlaybackSpeed,
                    onSetSleepTimer = onSetSleepTimer,
                    onClearStreamCache = onClearStreamCache,
                    onQuickTab = onQuickTab,
                    onCloseDialog = { showGlassLab40 = false },
                    onOpenFeedback = { showFeedbackDialog = true }
                )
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
    SettingsCategory.APPEARANCE -> "${prefs.themeMode.label} • ${prefs.fontOption.label} • 52 Live BGs"
    SettingsCategory.AMBIENT_STUDIO -> "14 offline 48 kHz soundscapes • 3-layer mixer"
    SettingsCategory.WIDGETS_STUDIO -> "10 real Android Home Screen widgets • 1-tap pin"
    SettingsCategory.SHORTCUTS -> "4 static + 4 dynamic + 2 QS tiles"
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
