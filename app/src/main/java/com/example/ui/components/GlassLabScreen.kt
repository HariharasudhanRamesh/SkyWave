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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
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
    val isAction: Boolean = false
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
    LabFeatureItem("f40_feedback_card", "40. Send Live Feedback", "Rate & message developer via Supabase or Email", "Utility & Focus", isAction = true)
)

/**
 * Pure Sky Blue Liquid Glass "40 Features Lab" modal dialog with real working toggles & actions.
 */
@Composable
fun GlassLab40Dialog(
    onActionTriggered: (String) -> Unit,
    onOpenFeedback: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val clipboard = LocalClipboardManager.current
    val toggleMap by SkyWaveExtrasPrefs.toggles.collectAsState()
    val dailyGoal by SkyWaveExtrasPrefs.dailyGoalMin.collectAsState()
    val balance by SkyWaveExtrasPrefs.audioBalance.collectAsState()
    val dim by SkyWaveExtrasPrefs.ambientDim.collectAsState()

    val categories = listOf("All (40)", "Visual & Motion", "Playback & Audio", "Discovery & Social", "Utility & Focus")
    var selectedCat by remember { mutableStateOf(categories.first()) }
    LaunchedEffect(Unit) { SkyWaveExtrasPrefs.load(context) }

    val visibleItems = remember(selectedCat) {
        if (selectedCat == categories.first()) SKYWAVE_40_FEATURES
        else SKYWAVE_40_FEATURES.filter { it.category == selectedCat }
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
                    "SkyWave Glass Lab",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
                Text(
                    "40 Liquid Glass features, animations & audio tweaks",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFBAE6FD)
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color(0xFFE0F2FE))
            }
        }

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
                                        Toast.makeText(context, "Reset all 40 Glass Lab defaults", Toast.LENGTH_SHORT).show()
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
                        Text(
                            feat.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                    Icon(Icons.Filled.Send, contentDescription = null, tint = Color(0xFF021626), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Submit", color = Color(0xFF021626), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
