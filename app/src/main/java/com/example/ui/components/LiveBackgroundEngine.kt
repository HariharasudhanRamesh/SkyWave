package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.LocalSkyWaveGlass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class LiveBgCategory(val label: String) {
    VIDEO_PACK("HD Videos (12)"),
    CLASSIC("Default & Classic"),
    NARUTO("Naruto"),
    SOLO_LEVELING("Solo Leveling"),
    JJK("Jujutsu Kaisen"),
    BLACK_CLOVER("Black Clover"),
    DEATH_NOTE("Death Note")
}

data class BundledVideoWallpaper(
    val id: String,
    val name: String,
    val fileName: String,
    val category: String
)

/**
 * 12 real offline H.264 looping HD video wallpapers bundled right inside `assets/wallpapers/`
 * so SkyWave plays fluid live video backgrounds with zero internet usage!
 */
val BUNDLED_VIDEO_WALLPAPERS: List<BundledVideoWallpaper> = listOf(
    BundledVideoWallpaper("video_aurora_skywave", "Aurora SkyWave", "aurora_skywave", "Studio Glass"),
    BundledVideoWallpaper("video_liquid_cyan", "Liquid Cyan", "liquid_cyan", "Studio Glass"),
    BundledVideoWallpaper("video_cosmic_nebula", "Cosmic Nebula", "cosmic_nebula", "Studio Glass"),
    BundledVideoWallpaper("video_cyber_horizon", "Cyber Horizon", "cyber_horizon", "Studio Glass"),
    BundledVideoWallpaper("video_rain_glass_night", "Midnight Rain", "rain_glass_night", "Studio Glass"),
    BundledVideoWallpaper("video_golden_dusk", "Golden Dusk", "golden_dusk", "Studio Glass"),
    BundledVideoWallpaper("video_emerald_mist", "Emerald Mist", "emerald_mist", "Studio Glass"),
    BundledVideoWallpaper("video_minimal_obsidian", "Obsidian Silk", "minimal_obsidian", "Studio Glass"),
    BundledVideoWallpaper("video_anime_rasengan", "Rasengan Vortex", "anime_rasengan", "Anime Energy"),
    BundledVideoWallpaper("video_anime_shadow_monarch", "Shadow Monarch", "anime_shadow_monarch", "Anime Energy"),
    BundledVideoWallpaper("video_anime_hollow_purple", "Hollow Purple", "anime_hollow_purple", "Anime Energy"),
    BundledVideoWallpaper("video_anime_sakura_breeze", "Sakura Breeze", "anime_sakura_breeze", "Anime Energy"),
    BundledVideoWallpaper("video_prisma_aurora", "Prisma Aurora", "prisma_aurora", "2027 Neon Glass"),
    BundledVideoWallpaper("video_velvet_gold", "Velvet Gold", "velvet_gold", "2027 Neon Glass"),
    BundledVideoWallpaper("video_arctic_pulse", "Arctic Pulse", "arctic_pulse", "2027 Neon Glass"),
    BundledVideoWallpaper("video_crimson_echo", "Crimson Echo", "crimson_echo", "2027 Neon Glass"),
    BundledVideoWallpaper("video_neon_lotus", "Neon Lotus", "neon_lotus", "2027 Neon Glass"),
    BundledVideoWallpaper("video_midnight_synth", "Midnight Synth", "midnight_synth", "2027 Neon Glass"),
    BundledVideoWallpaper("video_plasma_mist", "Plasma Mist", "plasma_mist", "2027 Neon Glass"),
    BundledVideoWallpaper("video_ocean_abyss", "Ocean Abyss", "ocean_abyss", "2027 Neon Glass")
)

enum class LiveBgPattern { WAVE, ORB, PARTICLES, LIGHTNING, PORTAL, SLASH }

data class LiveBackgroundTheme(
    val id: String,
    val name: String,
    val category: LiveBgCategory,
    val primaryColor: Long,
    val secondaryColor: Long,
    val accentColor: Long,
    val pattern: LiveBgPattern
)

/**
 * 40 curated hardware-accelerated animated live backgrounds across 6 categories:
 * Default & Classic (10), Naruto (6), Solo Leveling (6), Jujutsu Kaisen (6),
 * Black Clover (6), and Death Note (6).
 */
val LIVE_BACKGROUND_THEMES: List<LiveBackgroundTheme> = listOf(
    // 1. Default & Classic (10)
    LiveBackgroundTheme("default_liquid_wave", "Liquid Glass Wave", LiveBgCategory.CLASSIC, 0xFF0EA5E9, 0xFF38BDF8, 0xFF818CF8, LiveBgPattern.WAVE),
    LiveBackgroundTheme("classic_minimal_dark", "Minimal Dark Glow", LiveBgCategory.CLASSIC, 0xFF0F172A, 0xFF1E293B, 0xFF38BDF8, LiveBgPattern.ORB),
    LiveBackgroundTheme("classic_cyber_neon", "Cyber Neon Horizon", LiveBgCategory.CLASSIC, 0xFF06B6D4, 0xFFEC4899, 0xFF8B5CF6, LiveBgPattern.WAVE),
    LiveBackgroundTheme("classic_aurora", "Aurora Borealis", LiveBgCategory.CLASSIC, 0xFF10B981, 0xFF06B6D4, 0xFF8B5CF6, LiveBgPattern.WAVE),
    LiveBackgroundTheme("classic_midnight_rain", "Midnight Rain", LiveBgCategory.CLASSIC, 0xFF1D4ED8, 0xFF38BDF8, 0xFF93C5FD, LiveBgPattern.PARTICLES),
    LiveBackgroundTheme("classic_tokyo_lights", "Tokyo City Lights", LiveBgCategory.CLASSIC, 0xFFF43F5E, 0xFF8B5CF6, 0xFF22D3EE, LiveBgPattern.PARTICLES),
    LiveBackgroundTheme("classic_cosmos", "Deep Cosmos Drift", LiveBgCategory.CLASSIC, 0xFF312E81, 0xFF6366F1, 0xFFA855F7, LiveBgPattern.PARTICLES),
    LiveBackgroundTheme("classic_ocean_caustics", "Ocean Caustics", LiveBgCategory.CLASSIC, 0xFF0284C7, 0xFF22D3EE, 0xFF34D399, LiveBgPattern.ORB),
    LiveBackgroundTheme("classic_emerald_prism", "Emerald Prism", LiveBgCategory.CLASSIC, 0xFF059669, 0xFF34D399, 0xFF22D3EE, LiveBgPattern.PORTAL),
    LiveBackgroundTheme("classic_vaporwave", "Sunset Vaporwave", LiveBgCategory.CLASSIC, 0xFFF97316, 0xFFEC4899, 0xFF6366F1, LiveBgPattern.WAVE),

    // 2. Naruto (6)
    LiveBackgroundTheme("naruto_rasengan", "Rasengan Swirl", LiveBgCategory.NARUTO, 0xFF0284C7, 0xFF38BDF8, 0xFFE0F2FE, LiveBgPattern.PORTAL),
    LiveBackgroundTheme("naruto_sharingan", "Sharingan Mangekyou", LiveBgCategory.NARUTO, 0xFF991B1B, 0xFFEF4444, 0xFF18181B, LiveBgPattern.PORTAL),
    LiveBackgroundTheme("naruto_kurama", "Kurama Chakra Cloak", LiveBgCategory.NARUTO, 0xFFEA580C, 0xFFF59E0B, 0xFFFDE047, LiveBgPattern.PARTICLES),
    LiveBackgroundTheme("naruto_akatsuki", "Akatsuki Crimson Clouds", LiveBgCategory.NARUTO, 0xFF7F1D1D, 0xFFDC2626, 0xFF09090B, LiveBgPattern.ORB),
    LiveBackgroundTheme("naruto_sage", "Sage Mode Aura", LiveBgCategory.NARUTO, 0xFFD97706, 0xFFFBBF24, 0xFF38BDF8, LiveBgPattern.WAVE),
    LiveBackgroundTheme("naruto_chidori", "Lightning Blade (Chidori)", LiveBgCategory.NARUTO, 0xFF1D4ED8, 0xFF60A5FA, 0xFFE0F2FE, LiveBgPattern.LIGHTNING),

    // 3. Solo Leveling (6)
    LiveBackgroundTheme("sl_arise", "Shadow Monarch Arise", LiveBgCategory.SOLO_LEVELING, 0xFF4C1D95, 0xFF7C3AED, 0xFFC084FC, LiveBgPattern.PORTAL),
    LiveBackgroundTheme("sl_system_gate", "Blue System Gate", LiveBgCategory.SOLO_LEVELING, 0xFF0369A1, 0xFF0EA5E9, 0xFF7DD3FC, LiveBgPattern.PORTAL),
    LiveBackgroundTheme("sl_igris", "Igris Crimson Embers", LiveBgCategory.SOLO_LEVELING, 0xFF881337, 0xFFE11D48, 0xFFFB7185, LiveBgPattern.PARTICLES),
    LiveBackgroundTheme("sl_shadow_army", "Shadow Soldiers Mist", LiveBgCategory.SOLO_LEVELING, 0xFF1E1B4B, 0xFF4338CA, 0xFF818CF8, LiveBgPattern.WAVE),
    LiveBackgroundTheme("sl_monarch_domain", "Monarch's Domain", LiveBgCategory.SOLO_LEVELING, 0xFF3B0764, 0xFF9333EA, 0xFF38BDF8, LiveBgPattern.LIGHTNING),
    LiveBackgroundTheme("sl_daggers", "Daggers Slash Glow", LiveBgCategory.SOLO_LEVELING, 0xFF0F172A, 0xFF38BDF8, 0xFFA855F7, LiveBgPattern.SLASH),

    // 4. Jujutsu Kaisen (6)
    LiveBackgroundTheme("jjk_hollow_purple", "Gojo Hollow Purple", LiveBgCategory.JJK, 0xFF581C87, 0xFFA855F7, 0xFF38BDF8, LiveBgPattern.PORTAL),
    LiveBackgroundTheme("jjk_malevolent_shrine", "Malevolent Shrine", LiveBgCategory.JJK, 0xFF7F1D1D, 0xFFDC2626, 0xFFF97316, LiveBgPattern.SLASH),
    LiveBackgroundTheme("jjk_cursed_orb", "Blue / Red Cursed Orb", LiveBgCategory.JJK, 0xFF2563EB, 0xFFEF4444, 0xFF9333EA, LiveBgPattern.ORB),
    LiveBackgroundTheme("jjk_black_flash", "Black Flash Impact", LiveBgCategory.JJK, 0xFF09090B, 0xFFDC2626, 0xFFF43F5E, LiveBgPattern.LIGHTNING),
    LiveBackgroundTheme("jjk_ten_shadows", "Ten Shadows Ink Swirl", LiveBgCategory.JJK, 0xFF111827, 0xFF14B8A6, 0xFF0F766E, LiveBgPattern.WAVE),
    LiveBackgroundTheme("jjk_yuta", "Yuta Dark Blue Aura", LiveBgCategory.JJK, 0xFF1E3A8A, 0xFF3B82F6, 0xFF67E8F9, LiveBgPattern.ORB),

    // 5. Black Clover (6)
    LiveBackgroundTheme("bc_anti_magic", "Asta Anti-Magic Aura", LiveBgCategory.BLACK_CLOVER, 0xFF09090B, 0xFFB91C1C, 0xFFEF4444, LiveBgPattern.LIGHTNING),
    LiveBackgroundTheme("bc_five_leaf", "Five-Leaf Grimoire", LiveBgCategory.BLACK_CLOVER, 0xFF450A0A, 0xFFDC2626, 0xFFF59E0B, LiveBgPattern.PARTICLES),
    LiveBackgroundTheme("bc_yuno_wind", "Yuno Wind Spirit", LiveBgCategory.BLACK_CLOVER, 0xFF065F46, 0xFF10B981, 0xFF6EE7B7, LiveBgPattern.WAVE),
    LiveBackgroundTheme("bc_yami_dimension", "Dimension Slash Void", LiveBgCategory.BLACK_CLOVER, 0xFF2E1065, 0xFF6D28D9, 0xFF09090B, LiveBgPattern.SLASH),
    LiveBackgroundTheme("bc_mereoleona", "Mereoleona Hellfire", LiveBgCategory.BLACK_CLOVER, 0xFF9A3412, 0xFFF97316, 0xFFFACC15, LiveBgPattern.PARTICLES),
    LiveBackgroundTheme("bc_crest_glow", "Magic Knight Crest", LiveBgCategory.BLACK_CLOVER, 0xFF1E40AF, 0xFF60A5FA, 0xFFFBBF24, LiveBgPattern.PORTAL),

    // 6. Death Note (6)
    LiveBackgroundTheme("dn_black_feathers", "Falling Black Feathers", LiveBgCategory.DEATH_NOTE, 0xFF09090B, 0xFF334155, 0xFF94A3B8, LiveBgPattern.PARTICLES),
    LiveBackgroundTheme("dn_red_pages", "Crimson Death Note", LiveBgCategory.DEATH_NOTE, 0xFF450A0A, 0xFF991B1B, 0xFFEF4444, LiveBgPattern.WAVE),
    LiveBackgroundTheme("dn_l_gothic_rain", "L Gothic Blue Rain", LiveBgCategory.DEATH_NOTE, 0xFF0F172A, 0xFF1D4ED8, 0xFF38BDF8, LiveBgPattern.PARTICLES),
    LiveBackgroundTheme("dn_ryuk_apple", "Ryuk Apple & Shadow", LiveBgCategory.DEATH_NOTE, 0xFF18181B, 0xFFB91C1C, 0xFFF43F5E, LiveBgPattern.ORB),
    LiveBackgroundTheme("dn_kira_lightning", "Kira Crimson Lightning", LiveBgCategory.DEATH_NOTE, 0xFF09090B, 0xFFDC2626, 0xFFFB7185, LiveBgPattern.LIGHTNING),
    LiveBackgroundTheme("dn_tokyo_noir", "Midnight Tokyo Noir", LiveBgCategory.DEATH_NOTE, 0xFF020617, 0xFF4F46E5, 0xFFEC4899, LiveBgPattern.SLASH)
)

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun LiveBackgroundCanvas(
    themeId: String,
    enabled: Boolean,
    opacity: Float,
    modifier: Modifier = Modifier
) {
    if (!enabled || opacity <= 0.02f) return

    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isResumed = when (event) {
                Lifecycle.Event.ON_RESUME -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> isResumed
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Real bundled offline H.264 MP4 Live Video Wallpaper mode (zero network, auto-pauses in background!)
    val videoSpec = remember(themeId) {
        BUNDLED_VIDEO_WALLPAPERS.firstOrNull { it.id == themeId }
    }
    if (videoSpec != null) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val bgPlayer = remember(videoSpec.fileName) {
            runCatching {
                androidx.media3.exoplayer.ExoPlayer.Builder(context).build().apply {
                    volume = 0f
                    repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
                    val item = androidx.media3.common.MediaItem.fromUri(
                        android.net.Uri.parse("asset:///wallpapers/${videoSpec.fileName}.mp4")
                    )
                    setMediaItem(item)
                    prepare()
                    playWhenReady = true
                }
            }.getOrNull()
        }
        DisposableEffect(bgPlayer) {
            onDispose { runCatching { bgPlayer?.release() } }
        }
        androidx.compose.runtime.LaunchedEffect(bgPlayer, isResumed) {
            runCatching { bgPlayer?.playWhenReady = isResumed }
        }
        if (bgPlayer != null) {
            Box(modifier = modifier.fillMaxSize()) {
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { ctx ->
                        android.view.TextureView(ctx).apply {
                            alpha = opacity.coerceIn(0.20f, 0.92f)
                            bgPlayer.setVideoTextureView(this)
                        }
                    },
                    update = { tv ->
                        tv.alpha = opacity.coerceIn(0.20f, 0.92f)
                    },
                    modifier = Modifier.fillMaxSize()
                )
                // Soft readability veil so foreground Liquid Glass typography stays crisp!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF030B1A).copy(alpha = 0.28f),
                                    Color(0xFF030B1A).copy(alpha = 0.44f),
                                    Color(0xFF030B1A).copy(alpha = 0.62f)
                                )
                            )
                        )
                )
            }
            return
        }
    }

    val theme = remember(themeId) {
        LIVE_BACKGROUND_THEMES.firstOrNull { it.id == themeId } ?: LIVE_BACKGROUND_THEMES.first()
    }

    val phase = if (isResumed) {
        val transition = rememberInfiniteTransition(label = "live_bg")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        p
    } else 0.25f

    val c1 = Color(theme.primaryColor)
    val c2 = Color(theme.secondaryColor)
    val c3 = Color(theme.accentColor)
    val alpha = opacity.coerceIn(0.1f, 0.95f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val rad = phase * 2f * PI.toFloat()

        // Base ambient glow + flowing horizontal aurora ribbon
        drawRect(
            brush = Brush.verticalGradient(
                listOf(c1.copy(alpha = alpha * 0.34f), c2.copy(alpha = alpha * 0.14f), c3.copy(alpha = alpha * 0.24f))
            )
        )
        val waveY = h * (0.45f + 0.08f * sin(rad))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(c2.copy(alpha = alpha * 0.36f), Color.Transparent),
                Offset(w * (0.5f + 0.26f * cos(rad)), waveY),
                w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * (0.5f + 0.26f * cos(rad)), waveY)
        )

        when (theme.pattern) {
            LiveBgPattern.WAVE, LiveBgPattern.ORB -> {
                val x1 = w * (0.28f + 0.18f * cos(rad))
                val y1 = h * (0.24f + 0.12f * sin(rad))
                drawCircle(
                    brush = Brush.radialGradient(listOf(c2.copy(alpha = alpha * 0.42f), Color.Transparent), Offset(x1, y1), w * 0.62f),
                    radius = w * 0.62f,
                    center = Offset(x1, y1)
                )
                val x2 = w * (0.74f + 0.16f * sin(rad))
                val y2 = h * (0.70f + 0.14f * cos(rad))
                drawCircle(
                    brush = Brush.radialGradient(listOf(c3.copy(alpha = alpha * 0.34f), Color.Transparent), Offset(x2, y2), w * 0.58f),
                    radius = w * 0.58f,
                    center = Offset(x2, y2)
                )
            }
            LiveBgPattern.PARTICLES -> {
                for (i in 0 until 18) {
                    val t = (phase + i * 0.055f) % 1f
                    val px = w * (((i * 73) % 100) / 100f + 0.04f * sin(rad + i))
                    val py = h * (1f - t)
                    val col = if (i % 2 == 0) c2 else c3
                    drawCircle(
                        color = col.copy(alpha = alpha * (1f - t) * 0.55f),
                        radius = (3f + (i % 5) * 2.2f),
                        center = Offset(px, py)
                    )
                }
            }
            LiveBgPattern.PORTAL -> {
                val center = Offset(w * 0.5f, h * 0.38f)
                for (ring in 1..4) {
                    val r = (w * 0.14f * ring) * (0.94f + 0.08f * sin(rad + ring))
                    drawCircle(
                        color = (if (ring % 2 == 0) c2 else c3).copy(alpha = alpha * 0.28f),
                        radius = r,
                        center = center,
                        style = Stroke(width = 3f)
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(listOf(c3.copy(alpha = alpha * 0.42f), Color.Transparent), center, w * 0.55f),
                    radius = w * 0.55f,
                    center = center
                )
            }
            LiveBgPattern.LIGHTNING -> {
                val flash = (sin(rad * 3f) * sin(rad * 3f)).coerceIn(0f, 1f)
                drawLine(
                    color = c3.copy(alpha = alpha * (0.20f + 0.45f * flash)),
                    start = Offset(w * 0.15f, 0f),
                    end = Offset(w * 0.62f, h * 0.45f),
                    strokeWidth = 4f
                )
                drawLine(
                    color = c2.copy(alpha = alpha * (0.18f + 0.40f * flash)),
                    start = Offset(w * 0.62f, h * 0.45f),
                    end = Offset(w * 0.36f, h * 0.88f),
                    strokeWidth = 3f
                )
            }
            LiveBgPattern.SLASH -> {
                val offset = (phase * w * 0.4f) - (w * 0.2f)
                drawLine(
                    brush = Brush.linearGradient(listOf(Color.Transparent, c2.copy(alpha = alpha * 0.55f), c3.copy(alpha = alpha * 0.6f), Color.Transparent)),
                    start = Offset(-w * 0.1f + offset, h * 0.18f),
                    end = Offset(w * 1.1f + offset, h * 0.72f),
                    strokeWidth = 10f
                )
            }
        }
    }
}

@Composable
fun LiveBackgroundSettingsCard(
    enabled: Boolean,
    selectedThemeId: String,
    opacity: Float,
    onEnabledChange: (Boolean) -> Unit,
    onSelectTheme: (String) -> Unit,
    onOpacityChange: (Float) -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    var selectedCategory by remember { mutableStateOf(LiveBgCategory.VIDEO_PACK) }
    val filtered = remember(selectedCategory) {
        LIVE_BACKGROUND_THEMES.filter { it.category == selectedCategory }
    }

    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = glass.accent, modifier = Modifier.size(20.dp))
                    Column {
                        Text("52 Live Backgrounds (12 HD Videos)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("12 offline MP4 loops + 40 motion themes • Auto-pause", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(checked = enabled, onCheckedChange = onEnabledChange, colors = SwitchDefaults.colors(checkedTrackColor = glass.accent))
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LiveBgCategory.entries) { cat ->
                    GlassFilterChip(
                        label = cat.label,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }

            if (selectedCategory == LiveBgCategory.VIDEO_PACK) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(BUNDLED_VIDEO_WALLPAPERS, key = { it.id }) { video ->
                        val isSelected = selectedThemeId == video.id
                        Box(
                            modifier = Modifier
                                .size(width = 112.dp, height = 148.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) glass.accentBright else Color.White.copy(alpha = 0.24f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    onEnabledChange(true)
                                    onSelectTheme(video.id)
                                }
                        ) {
                            coil.compose.AsyncImage(
                                model = "file:///android_asset/themes/${video.fileName}.webp",
                                contentDescription = video.name,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC030B1A))))
                            )
                            Text(
                                text = "MP4",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFF031926),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(glass.accentBright)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                            if (isSelected) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    null,
                                    tint = Color.White,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp).size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)) {
                                Text(
                                    text = video.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = video.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFBAE6FD),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { theme ->
                    val isSelected = selectedThemeId == theme.id
                    Box(
                        modifier = Modifier
                            .size(width = 132.dp, height = 74.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(theme.primaryColor), Color(theme.secondaryColor), Color(theme.accentColor).copy(alpha = 0.7f))
                                )
                            )
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectTheme(theme.id) }
                            .padding(8.dp)
                    ) {
                        if (isSelected) {
                            Icon(Icons.Filled.CheckCircle, null, tint = Color.White, modifier = Modifier.size(18.dp).align(Alignment.TopEnd))
                        }
                        Text(
                            text = theme.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart)
                        )
                    }
                }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Background Intensity", style = MaterialTheme.typography.bodySmall)
                Text("${(opacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = glass.accent)
            }
            Slider(
                value = opacity,
                onValueChange = onOpacityChange,
                valueRange = 0.15f..0.95f,
                colors = SliderDefaults.colors(thumbColor = glass.accent, activeTrackColor = glass.accent)
            )
            Spacer(Modifier.height(2.dp))
        }
    }
}
