package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.SkyWaveExtrasPrefs
import com.example.data.remote.SupabaseClient
import com.example.ui.theme.LocalSkyWaveGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class LabFeatureItem(
    val id: String,
    val title: String,
    val desc: String,
    val category: String,
    val defaultOn: Boolean = true,
    val isAction: Boolean = false,
    val badge: String = "UP"
)

val SKYWAVE_40_FEATURES = listOf(
    // A. Visual & Liquid Glass Motion (10)
    LabFeatureItem("f01_spring_bounce", "1. Spring Card Bounce", "Tactile spring compression on glass cards & pills", "Visual & Motion"),
    LabFeatureItem("f02_aurora_border", "2. Aurora Shimmer Border", "Iridescent sky-blue rim light around glass panels", "Visual & Motion"),
    LabFeatureItem("f03_corner_glow", "3. Dynamic Corner Glow", "Soft ambient refraction matching album artwork", "Visual & Motion"),
    LabFeatureItem("f04_breathing_play", "4. Breathing Play Orb", "Subtle pulse around active Play/Pause controls", "Visual & Motion"),
    LabFeatureItem("f05_waveform_ring", "5. Waveform Visualizer Ring", "Animated circular wave around spinning art", "Visual & Motion"),
    LabFeatureItem("f06_parallax_hero", "6. Parallax Hero Scroll", "Smooth depth slide on Playlist & Album headers", "Visual & Motion"),
    LabFeatureItem("f07_starlight_drift", "7. Starlight Particle Drift", "Ultra-lightweight drifting sky-blue bokeh orbs", "Visual & Motion", defaultOn = false),
    LabFeatureItem("f08_blur_boost", "8. Glass Frost Boost", "Deeper translucent sheen on modals & bottom bar", "Visual & Motion"),
    LabFeatureItem("f09_dock_sweep", "9. Iridescent Dock Sweep", "Liquid highlight glide across bottom navigation", "Visual & Motion"),
    LabFeatureItem("f10_ripple_bloom", "10. Tap Ripple Bloom", "Soft luminous ripple on song row interactions", "Visual & Motion"),

    // B. Playback & Smart Audio (10)
    LabFeatureItem("f11_skip_10", "11. Quick Skip +10s / -10s", "Jump 10 seconds forward or back inside player", "Playback & Audio", isAction = true),
    LabFeatureItem("f12_auto_skip_intro", "12. Smart Intro Skip", "Automatically trims long silent track intros", "Playback & Audio", defaultOn = false),
    LabFeatureItem("f13_ab_loop", "13. Section A–B Repeat Loop", "Loop chorus or guitar solo between two marks", "Playback & Audio", defaultOn = false),
    LabFeatureItem("f14_mono_audio", "14. Mono Downmix Audio", "Single-ear friendly stereo-to-mono output", "Playback & Audio", defaultOn = false),
    LabFeatureItem("f15_balance_lr", "15. L/R Stereo Balance", "Fine-tune left/right earphone volume bias", "Playback & Audio"),
    LabFeatureItem("f16_night_limiter", "16. Night Mode Limiter", "Tames sudden loud peaks for late-night sleep", "Playback & Audio", defaultOn = false),
    LabFeatureItem("f17_smart_fade", "17. Smart Fade Pause/Resume", "Silky volume ramp when pausing or resuming", "Playback & Audio"),
    LabFeatureItem("f18_auto_level", "18. Auto Volume Leveling", "Balances quiet podcasts & loud music tracks", "Playback & Audio"),
    LabFeatureItem("f19_crossfade_curve", "19. Equal-Power Crossfade", "Smooth logarithmic transition between tracks", "Playback & Audio"),
    LabFeatureItem("f20_speed_presets", "20. Speed Presets (0.75x–2x)", "Quickly cycle playback speed for podcasts", "Playback & Audio", isAction = true),

    // C. Discovery & Social Sharing (10)
    LabFeatureItem("f21_share_app", "21. Share SkyWave App", "Send website & direct signed APK link to friends", "Discovery & Social", isAction = true),
    LabFeatureItem("f22_daily_mood", "22. Daily Mood Check-In", "Suggests fresh music vibe for this hour", "Discovery & Social", isAction = true),
    LabFeatureItem("f23_trending_shortcut", "23. Jump to Trending India", "Instant live India chart refresh shortcut", "Discovery & Social", isAction = true),
    LabFeatureItem("f24_surprise_me", "24. Surprise Me Shuffle", "Plays a random favorite or history track", "Discovery & Social", isAction = true),
    LabFeatureItem("f25_copy_track_link", "25. Copy Now Playing Link", "Copies playable YouTube Music link to clipboard", "Discovery & Social", isAction = true),
    LabFeatureItem("f26_copy_lyric", "26. Copy Top Lyric Snippet", "Share your favorite lyric line in one tap", "Discovery & Social", isAction = true),
    LabFeatureItem("f27_artist_radio", "27. Launch Artist Radio Mix", "Auto-queues endless similar songs via InnerTube", "Discovery & Social", isAction = true),
    LabFeatureItem("f28_quick_video", "28. Quick Song ↔ Video Swap", "Instant mode toggle preserving playback time", "Discovery & Social", isAction = true),
    LabFeatureItem("f29_goal_ring", "29. Daily Listening Goal Ring", "Tracks daily listening target minutes in Stats", "Discovery & Social"),
    LabFeatureItem("f30_live_charts_auto", "30. Auto-Refresh Live Charts", "Keeps charts synced with YouTube Music updates", "Discovery & Social"),

    // D. Utility, Focus & Device (10)
    LabFeatureItem("f31_pomodoro_25", "31. Focus Pomodoro Timer", "25-minute deep focus music session timer", "Utility & Focus", isAction = true),
    LabFeatureItem("f32_bedtime_dim", "32. Bedtime Ambient Dimmer", "Soft dark overlay tint for night listening", "Utility & Focus"),
    LabFeatureItem("f33_battery_saver", "33. Battery Saver Motion", "Calms continuous animations below 20% battery", "Utility & Focus", defaultOn = false),
    LabFeatureItem("f34_cache_cleaner", "34. One-Tap Cache Cleaner", "Clears temporary share cards & stale APK files", "Utility & Focus", isAction = true),
    LabFeatureItem("f35_reset_anim", "35. Reset All Lab Defaults", "Restores all 40 Glass Lab toggles to factory", "Utility & Focus", isAction = true),
    LabFeatureItem("f36_storage_scan", "36. Quick Storage Analyzer", "Shows exact cache & offline download footprint", "Utility & Focus", isAction = true),
    LabFeatureItem("f37_pip_full_bleed", "37. Full-Width Video PiP", "YouTube-Premium edge-to-edge video-only PiP", "Utility & Focus"),
    LabFeatureItem("f38_haptic_preview", "38. Beat Haptic Preview", "Test crisp tactile vibration motor response", "Utility & Focus", isAction = true),
    LabFeatureItem("f39_theme_cycle", "39. Quick Theme Cycler", "Swap Midnight / OLED / Daylight glass instantly", "Utility & Focus", isAction = true),
    LabFeatureItem("f40_feedback_card", "40. Send Live Feedback", "Rate & message developer via Supabase or Email", "Utility & Focus", isAction = true),

    // E. 2026 Fluid Motion & Visuals (10 NEW — f41..f50)
    LabFeatureItem("f41_pebble_morph", "41. Pebble Morph Corners", "Soft 2026 organic pebble radii (zero boxy edges)", "2026 Fluid UI"),
    LabFeatureItem("f42_aurora_sweep", "42. Aurora Sweep Intensity", "Diagonal cyan-violet refraction bloom across glass", "2026 Fluid UI"),
    LabFeatureItem("f43_edge_dissolve", "43. Dissolving Edge Rim", "Whisper-thin fading borders along card sides", "2026 Fluid UI"),
    LabFeatureItem("f44_star_dust", "44. Ambient Star Dust", "Drifting sky-blue micro-particles in backdrop", "2026 Fluid UI", defaultOn = false),
    LabFeatureItem("f45_shadow_depth", "45. Dynamic Shadow Depth", "Soft floating sky-blue ambient card elevation", "2026 Fluid UI"),
    LabFeatureItem("f46_header_fade", "46. Soft Glass Header Fade", "Gradual translucent fade behind top bar chrome", "2026 Fluid UI"),
    LabFeatureItem("f47_kinetic_parallax", "47. Kinetic Scroll Parallax", "Subtle depth-reactive tilt motion while scrolling", "2026 Fluid UI"),
    LabFeatureItem("f48_accent_halo", "48. Pulsing Accent Halo", "Gentle sky-cyan halo glow on active media buttons", "2026 Fluid UI"),
    LabFeatureItem("f49_fluid_card_lift", "49. Fluid Card Lift", "Springy micro-lift sheen when tapping tracks", "2026 Fluid UI"),
    LabFeatureItem("f50_specular_sparkle", "50. Neon Specular Sparkle", "Luminous curved crown sheen on glass surfaces", "2026 Fluid UI"),

    // F. Smart Playback & Audio Pro (10 NEW — f51..f60)
    LabFeatureItem("f51_anti403_chunked", "51. Anti-403 Chunked Download", "Uses 1 MB HTTP Range blocks to prevent 403", "Audio & Download Pro"),
    LabFeatureItem("f52_dl_auto_fallback", "52. Multi-Source DL Fallback", "Auto-falls back to NewPipe & JioSaavn 320k AAC", "Audio & Download Pro"),
    LabFeatureItem("f53_audio_battery_mode", "53. Audio-Only Battery Mode", "Prefers lightweight audio streams below 20%", "Audio & Download Pro", defaultOn = false),
    LabFeatureItem("f54_crossfade_2s", "54. Crossfade Preset: 2s", "Applies smooth 2-second track crossfade", "Audio & Download Pro", isAction = true),
    LabFeatureItem("f55_crossfade_4s", "55. Crossfade Preset: 4s", "Applies balanced 4-second track crossfade", "Audio & Download Pro", isAction = true),
    LabFeatureItem("f56_crossfade_8s", "56. Crossfade Preset: 8s", "Applies DJ-style 8-second track crossfade", "Audio & Download Pro", isAction = true),
    LabFeatureItem("f57_speed_075", "57. Speed Preset: 0.75x", "Slowed chill vibe playback via ExoPlayer", "Audio & Download Pro", isAction = true),
    LabFeatureItem("f58_speed_125", "58. Speed Preset: 1.25x", "Crisp podcast & audiobook listening speed", "Audio & Download Pro", isAction = true),
    LabFeatureItem("f59_speed_150", "59. Speed Preset: 1.50x", "Fast catch-up playback speed for long talks", "Audio & Download Pro", isAction = true),
    LabFeatureItem("f60_sleep_timer_15", "60. Sleep Timer: 15 Min", "Starts a real 15-minute auto-pause sleep timer", "Audio & Download Pro", isAction = true),

    // G. Live Discovery & Shortcuts (10 NEW — f61..f70)
    LabFeatureItem("f61_sleep_timer_30", "61. Sleep Timer: 30 Min", "Starts a real 30-minute auto-pause sleep timer", "Live & Shortcuts", isAction = true),
    LabFeatureItem("f62_live_tamil_radio", "62. Tamil Live Radio", "Jump straight into live Tamil music broadcasts", "Live & Shortcuts", isAction = true),
    LabFeatureItem("f63_live_hindi_radio", "63. Hindi 24/7 Radio", "Jump straight into live Hindi music streams", "Live & Shortcuts", isAction = true),
    LabFeatureItem("f64_live_lofi_radio", "64. Lo-Fi Study Radio", "Opens live 24/7 lo-fi beats for deep focus", "Live & Shortcuts", isAction = true),
    LabFeatureItem("f65_mood_workout", "65. Mood: Workout Energy", "Searches high-tempo gym & workout anthems", "Live & Shortcuts", isAction = true),
    LabFeatureItem("f66_mood_chill", "66. Mood: Late-Night Chill", "Searches mellow acoustic & midnight vibes", "Live & Shortcuts", isAction = true),
    LabFeatureItem("f67_mood_melody", "67. Mood: Tamil Melodies", "Searches timeless evergreen Tamil melodies", "Live & Shortcuts", isAction = true),
    LabFeatureItem("f68_mood_devotional", "68. Mood: Devotional Peace", "Searches peaceful morning devotional music", "Live & Shortcuts", isAction = true),
    LabFeatureItem("f69_open_charts", "69. India Top Charts", "Instant search for trending Indian hits", "Live & Shortcuts", isAction = true),
    LabFeatureItem("f70_open_new_releases", "70. New Music Releases", "Discovers fresh songs & albums released now", "Live & Shortcuts", isAction = true),

    // H. Social, Lyrics & Productivity (10 NEW — f71..f80)
    LabFeatureItem("f71_open_podcasts", "71. Music Podcasts Shortcut", "Explores music podcasts & artist interviews", "Social & Lyrics", isAction = true),
    LabFeatureItem("f72_copy_apk_link", "72. Copy Direct APK Link", "Copies latest signed SkyWave.apk URL to clipboard", "Social & Lyrics", isAction = true),
    LabFeatureItem("f73_copy_web_link", "73. Copy Website Link", "Copies skywave-app.vercel.app URL to clipboard", "Social & Lyrics", isAction = true),
    LabFeatureItem("f74_share_download_link", "74. Share APK Invite Text", "Opens Share Sheet with app features & download", "Social & Lyrics", isAction = true),
    LabFeatureItem("f75_copy_track_meta", "75. Copy Active Track Info", "Copies current song title, artist & ID", "Social & Lyrics", isAction = true),
    LabFeatureItem("f76_copy_diag_report", "76. Copy Diagnostics Report", "Copies full live stream/download debug report", "Social & Lyrics", isAction = true),
    LabFeatureItem("f77_lyrics_font_up", "77. Lyrics Font +10%", "Increases synced lyrics readability scale", "Social & Lyrics", isAction = true),
    LabFeatureItem("f78_lyrics_font_down", "78. Lyrics Font -10%", "Decreases synced lyrics text scale", "Social & Lyrics", isAction = true),
    LabFeatureItem("f79_lyrics_reset_offset", "79. Reset Lyrics Offset", "Sets synced lyrics timing offset back to 0 ms", "Social & Lyrics", isAction = true),
    LabFeatureItem("f80_toggle_karaoke", "80. Toggle Karaoke Sync", "Enables or disables word-by-word karaoke glow", "Social & Lyrics", isAction = true),

    // I. System, Storage & Diagnostics (10 NEW — f81..f90)
    LabFeatureItem("f81_clear_share_cache", "81. Clear Share Card Cache", "Removes temporary 3D Story Card PNG renders", "System & Tools", isAction = true),
    LabFeatureItem("f82_clear_update_cache", "82. Clear Update APK Cache", "Deletes stale downloaded update APKs", "System & Tools", isAction = true),
    LabFeatureItem("f83_clear_stream_cache", "83. Clear Stream URL Cache", "Forces fresh stream resolution on next play", "System & Tools", isAction = true),
    LabFeatureItem("f84_count_downloads", "84. Count Offline Tracks", "Shows exact saved offline song/video count", "System & Tools", isAction = true),
    LabFeatureItem("f85_calc_offline_mb", "85. Calculate Offline Size", "Scans real MB used by offline files & lyrics", "System & Tools", isAction = true),
    LabFeatureItem("f86_os_sdk_info", "86. Show Android OS Info", "Displays manufacturer, model, OS & SDK level", "System & Tools", isAction = true),
    LabFeatureItem("f87_app_cert_info", "87. Show App Version Info", "Displays SkyWave version, code & package ID", "System & Tools", isAction = true),
    LabFeatureItem("f88_copy_sha256", "88. Copy Signing SHA-256", "Copies permanent in-place update key hash", "System & Tools", isAction = true),
    LabFeatureItem("f89_open_notif_settings", "89. Notification Settings", "Opens Android notification controls for SkyWave", "System & Tools", isAction = true),
    LabFeatureItem("f90_open_battery_settings", "90. Battery Optimization", "Opens Unrestricted background playback settings", "System & Tools", isAction = true)
)

/**
 * SkyWave v3.0.0 Universal 210-Feature Hub:
 * - 90 upgraded existing features (f01..f90) + 10 core engine upgrades = 100 upgrades!
 * - 100 brand-new working features (f91..f190) across 10 curated categories.
 * - 20 real Android OS integration features (a01..a20) invoking official system APIs.
 */
val SKYWAVE_ALL_210_FEATURES: List<LabFeatureItem> by lazy {
    SKYWAVE_40_FEATURES + SKYWAVE_V3_NEW_100_FEATURES + SKYWAVE_ANDROID_OS_20_FEATURES + SkyWave2027Catalog.ITEMS + SkyWaveV460Upgrades.ITEMS
}

@Composable
fun GlassLab40Dialog(
    onActionTriggered: (String) -> Unit,
    onOpenFeedback: () -> Unit,
    onDismiss: () -> Unit,
    downloadsCount: Int = 0
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val toggleMap by SkyWaveExtrasPrefs.toggles.collectAsState()
    val dailyGoal by SkyWaveExtrasPrefs.dailyGoalMin.collectAsState()
    val balance by SkyWaveExtrasPrefs.audioBalance.collectAsState()
    val dim by SkyWaveExtrasPrefs.ambientDim.collectAsState()

    val categories = listOf(
        "All (810)"
    ) + SkyWaveV460Upgrades.CATEGORY_NAMES + SkyWave2027Catalog.CATEGORY_NAMES + listOf(
        "Android OS (20)",
        "Speed & Engine",
        "Network Pro",
        "Audio DSP Lab",
        "Focus & Sleep",
        "World Live Radio",
        "Artist & Era Mix",
        "Lyrics Studio",
        "Themes & OLED",
        "Social & Export",
        "Navigation & Privacy",
        "2026 Fluid UI",
        "Audio & Download Pro",
        "Live & Shortcuts",
        "Social & Lyrics",
        "System & Tools",
        "Visual & Motion",
        "Playback & Audio",
        "Discovery & Social",
        "Utility & Focus"
    )
    var selectedCat by remember { mutableStateOf(categories.first()) }
    var searchQuery by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { SkyWaveExtrasPrefs.load(context) }

    val visibleItems = remember(selectedCat, searchQuery) {
        val base = if (selectedCat == categories.first()) SKYWAVE_ALL_210_FEATURES
        else SKYWAVE_ALL_210_FEATURES.filter { it.category == selectedCat }
        val q = searchQuery.trim()
        if (q.isEmpty()) base
        else base.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.desc.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true)
        }
    }

    LiquidGlassDialog(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(glass.accentBright, glass.accent))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFF021626), modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "SkyWave 2027 Lab • 710",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
                Text(
                    "500 NEW 2027 Features • 190 Glass Lab • 20 Android OS",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFBAE6FD)
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color(0xFFE0F2FE))
            }
        }

        // Instant Search Bar for all 210 features
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search 710 features (radio, tempo, pitch, 2027, OS)...", color = Color(0xFF93C5FD)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = glass.accentBright, modifier = Modifier.size(18.dp)) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = Color(0xFFBAE6FD), modifier = Modifier.size(16.dp))
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF0A2440).copy(alpha = 0.72f),
                unfocusedContainerColor = Color(0xFF06182C).copy(alpha = 0.56f),
                focusedBorderColor = glass.accentBright,
                unfocusedBorderColor = glass.accentBright.copy(alpha = 0.25f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = glass.accentBright
            ),
            modifier = Modifier.fillMaxWidth()
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(categories) { cat ->
                GlassFilterChip(
                    label = cat,
                    selected = cat == selectedCat,
                    onClick = { selectedCat = cat }
                )
            }
        }

        // Inline interactive mini-sliders for Daily Goal, Balance & Night Dimmer
        LiquidGlassCard(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Daily Listening Goal", style = MaterialTheme.typography.labelMedium, color = Color(0xFFE0F2FE))
                    Text("${dailyGoal}m / day", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = glass.accentBright)
                }
                Slider(
                    value = dailyGoal.toFloat(),
                    onValueChange = { SkyWaveExtrasPrefs.setDailyGoalMin(context, it.toInt()) },
                    valueRange = 15f..180f,
                    colors = SliderDefaults.colors(thumbColor = glass.accentBright, activeTrackColor = glass.accentBright)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Stereo Balance / Dim", style = MaterialTheme.typography.labelSmall, color = Color(0xFFBAE6FD))
                    Text(
                        "Bal ${(balance * 100).toInt()}% • Dim ${(dim * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.accentBright
                    )
                }
                Slider(
                    value = balance,
                    onValueChange = { SkyWaveExtrasPrefs.setAudioBalance(context, it) },
                    valueRange = -1f..1f,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = glass.accent)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(visibleItems, key = { it.id }) { feat ->
                val isOn = toggleMap[feat.id] ?: feat.defaultOn
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, glass.accentBright.copy(alpha = if (isOn && !feat.isAction) 0.38f else 0.14f), RoundedCornerShape(16.dp))
                        .springClickable {
                            if (feat.isAction) {
                                when (feat.id) {
                                    "f21_share_app" -> ShareCardGenerator.launchShareApp(context)
                                    "f34_cache_cleaner" -> {
                                        val deleted = runCatching {
                                            var count = 0
                                            listOf("share_cards", "updates").forEach { sub ->
                                                File(context.cacheDir, sub).listFiles()?.forEach { f ->
                                                    if (f.delete()) count++
                                                }
                                            }
                                            count
                                        }.getOrDefault(0)
                                        Toast.makeText(context, "Cleared $deleted cached file(s)!", Toast.LENGTH_SHORT).show()
                                    }
                                    "f35_reset_anim" -> {
                                        SkyWaveExtrasPrefs.resetAll(context)
                                        Toast.makeText(context, "Reset all 90 Glass Lab defaults", Toast.LENGTH_SHORT).show()
                                    }
                                    "f36_storage_scan" -> {
                                        val cacheMb = runCatching {
                                            context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } / (1024.0 * 1024.0)
                                        }.getOrDefault(0.0)
                                        Toast.makeText(context, String.format("App cache: %.1f MB", cacheMb), Toast.LENGTH_SHORT).show()
                                    }
                                    "f40_feedback_card" -> {
                                        onDismiss()
                                        onOpenFeedback()
                                    }
                                    "f72_copy_apk_link" -> {
                                        com.example.os.AndroidOsHub.copyText(context, "SkyWave APK", BuildConfig.GITHUB_DOWNLOAD_URL, "Direct APK link copied!")
                                    }
                                    "f73_copy_web_link" -> {
                                        com.example.os.AndroidOsHub.copyText(context, "SkyWave Web", BuildConfig.WEBSITE_URL, "Website URL copied!")
                                    }
                                    "f74_share_download_link" -> {
                                        ShareCardGenerator.launchShareApp(context)
                                    }
                                    "f81_clear_share_cache" -> {
                                        val deleted = runCatching {
                                            var c = 0
                                            File(context.cacheDir, "share_cards").listFiles()?.forEach { if (it.delete()) c++ }
                                            c
                                        }.getOrDefault(0)
                                        Toast.makeText(context, "Cleared $deleted share card(s)", Toast.LENGTH_SHORT).show()
                                    }
                                    "f82_clear_update_cache" -> {
                                        val deleted = runCatching {
                                            var c = 0
                                            listOf(
                                                File(context.cacheDir, "updates"),
                                                File(context.externalCacheDir ?: context.cacheDir, "updates")
                                            ).forEach { dir -> dir.listFiles()?.forEach { if (it.delete()) c++ } }
                                            c
                                        }.getOrDefault(0)
                                        Toast.makeText(context, "Cleared $deleted update APK file(s)", Toast.LENGTH_SHORT).show()
                                    }
                                    "f84_count_downloads" -> {
                                        Toast.makeText(context, "Offline library: $downloadsCount track(s) saved", Toast.LENGTH_SHORT).show()
                                    }
                                    "f85_calc_offline_mb" -> {
                                        val mb = runCatching {
                                            var bytes = 0L
                                            listOf("downloads", "lyrics").forEach { sub ->
                                                File(context.filesDir, sub).walkTopDown().filter { it.isFile }.forEach { bytes += it.length() }
                                            }
                                            bytes / (1024.0 * 1024.0)
                                        }.getOrDefault(0.0)
                                        Toast.makeText(context, String.format("Offline storage: %.2f MB", mb), Toast.LENGTH_SHORT).show()
                                    }
                                    "f86_os_sdk_info" -> {
                                        Toast.makeText(
                                            context,
                                            "${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    "f87_app_cert_info" -> {
                                        Toast.makeText(
                                            context,
                                            "SkyWave v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • ${BuildConfig.APPLICATION_ID}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    "f88_copy_sha256" -> {
                                        com.example.os.AndroidOsHub.copyText(context, "SHA-256", "ba1b6f3554f7599e5acebf1d72f3449a9b77b426df792d6de6b94cab4a812b7e", "Release Cert SHA-256 copied!")
                                    }
                                    "f89_open_notif_settings" -> {
                                        runCatching {
                                            val intent = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        }.onFailure {
                                            Toast.makeText(context, "Could not open Notification Settings", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    "f90_open_battery_settings" -> {
                                        runCatching {
                                            val intent = Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        }.onFailure {
                                            Toast.makeText(context, "Could not open Battery Settings", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    else -> onActionTriggered(feat.id)
                                }
                            } else {
                                SkyWaveExtrasPrefs.setToggle(context, feat.id, !isOn)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                feat.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            val badgeColor = when (feat.badge) {
                                "2027" -> Color(0xFF38BDF8)
                                "NEW" -> Color(0xFF34D399)
                                "OS" -> Color(0xFFA78BFA)
                                else -> glass.accentBright
                            }
                            if (feat.badge.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(badgeColor.copy(alpha = 0.20f))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        feat.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = badgeColor
                                    )
                                }
                            }
                        }
                        Text(
                            feat.desc,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFBAE6FD),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    if (feat.isAction) {
                        Surface(
                            color = glass.accentBright.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(1.dp, glass.accentBright.copy(alpha = 0.55f))
                        ) {
                            Text(
                                "Run",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = glass.accentBright,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    } else {
                        Switch(
                            checked = isOn,
                            onCheckedChange = { SkyWaveExtrasPrefs.setToggle(context, feat.id, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF021626),
                                checkedTrackColor = glass.accentBright,
                                uncheckedTrackColor = Color.White.copy(alpha = 0.14f)
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pure Sky Blue Liquid Glass User Feedback dialog:
 * Stores ratings & messages straight into Supabase `public.user_feedback`,
 * PLUS offers a 1-tap Email (`mailto:`) option pre-filled with device & version diagnostics.
 */
@Composable
fun UserFeedbackGlassDialog(
    supabaseClient: SupabaseClient,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val scope = rememberCoroutineScope()

    val categories = listOf("General", "Bug Report", "Feature Request", "Audio / Video", "Liquid Glass UI")
    var selectedCat by remember { mutableStateOf(categories.first()) }
    var rating by remember { mutableIntStateOf(5) }
    var message by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var submittedSuccess by remember { mutableStateOf(false) }

    val glassFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color(0xFF0A2440).copy(alpha = 0.72f),
        unfocusedContainerColor = Color(0xFF06182C).copy(alpha = 0.62f),
        focusedBorderColor = glass.accentBright,
        unfocusedBorderColor = glass.accentBright.copy(alpha = 0.30f),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color(0xFFF0F9FF),
        cursorColor = glass.accentBright,
        focusedLabelColor = glass.accentBright,
        unfocusedLabelColor = Color(0xFFBAE6FD)
    )

    LiquidGlassDialog(onDismiss = onDismiss) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Send Feedback",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
                Text(
                    "Saved directly to Supabase Cloud or sent by Email",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFBAE6FD)
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color(0xFFE0F2FE))
            }
        }

        // Interactive 5-Star Rating Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            (1..5).forEach { star ->
                val filled = star <= rating
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .springClickable(pressedScale = 0.8f) { rating = star },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (filled) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = "$star stars",
                        tint = if (filled) Color(0xFFFBBF24) else Color(0xFF93C5FD),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(categories) { cat ->
                GlassFilterChip(label = cat, selected = cat == selectedCat, onClick = { selectedCat = cat })
            }
        }

        OutlinedTextField(
            value = message,
            onValueChange = { message = it; submittedSuccess = false },
            label = { Text("Tell us what you think or report a bug…") },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(18.dp),
            colors = glassFieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Your email (optional, for reply)") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = glassFieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        AnimatedVisibility(
            visible = submittedSuccess,
            enter = fadeIn() + expandVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy))
        ) {
            Text(
                "✓ Feedback received in Supabase! Thank you for helping improve SkyWave.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF34D399)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val subject = "SkyWave v${BuildConfig.VERSION_NAME} Feedback ($selectedCat • ${rating}★)"
                    val body = buildString {
                        appendLine("Category: $selectedCat")
                        appendLine("Rating: $rating / 5")
                        appendLine("App: SkyWave v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
                        if (email.isNotBlank()) appendLine("Reply-To: $email")
                        appendLine()
                        appendLine(message.ifBlank { "(Write your feedback here)" })
                    }
                    runCatching {
                        val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:")
                            putExtra(Intent.EXTRA_SUBJECT, subject)
                            putExtra(Intent.EXTRA_TEXT, body)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(mailIntent)
                    }.onFailure {
                        ShareCardGenerator.launchShareText(context, subject, body)
                    }
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Filled.Email, contentDescription = null, tint = glass.accentBright, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Email", color = glass.accentBright, fontWeight = FontWeight.Bold)
            }

            Button(
                enabled = !isSubmitting && message.isNotBlank(),
                onClick = {
                    isSubmitting = true
                    scope.launch {
                        val res = supabaseClient.submitUserFeedback(
                            category = selectedCat,
                            rating = rating,
                            message = message,
                            userEmail = email
                        )
                        isSubmitting = false
                        res.onSuccess {
                            submittedSuccess = true
                            message = ""
                            Toast.makeText(context, "Feedback saved! Thank you.", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, err.localizedMessage ?: "Failed to send feedback", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = glass.accentBright),
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1.35f).height(48.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF021626))
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color(0xFF021626), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Submit", color = Color(0xFF021626), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
