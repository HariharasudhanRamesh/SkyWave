package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.ListeningStats
import com.example.model.StatsRange
import com.example.model.TrackItem
import com.example.ui.components.ArtworkImage
import com.example.ui.components.EqualizerBarsIndicator
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ShareCardGenerator
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.LocalSkyWaveGlass
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@Composable
fun StatsScreen(
    stats: ListeningStats,
    selectedRange: StatsRange = StatsRange.ALL,
    onSelectRange: (StatsRange) -> Unit = {},
    currentTrackId: String?,
    isPlaying: Boolean,
    bottomPadding: PaddingValues,
    onPlayTrack: (TrackItem, List<TrackItem>) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEqualizer: () -> Unit,
    personalized: com.example.data.PersonalizedProfile? = null,
    onPlayPersonalizedMix: () -> Unit = {},
    recentHistoryRows: List<com.example.data.local.HistoryTrackEntity> = emptyList(),
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    var showWrapped by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Stats & Wrapped",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = personalized?.let { "${it.vibeTitle} • ${it.primaryLanguage} affinity" }
                            ?: "Live listening status & on-device analytics",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenEqualizer) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = stringResource(R.string.cd_equalizer), tint = glass.accent, modifier = Modifier.size(22.dp))
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.cd_settings), modifier = Modifier.size(22.dp))
                }
            }
        }

        // Time-range filter chips (7D / 30D / All Time)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StatsRange.entries) { range ->
                    GlassFilterChip(
                        label = range.label,
                        selected = range == selectedRange,
                        onClick = { onSelectRange(range) },
                        modifier = Modifier.testTag("stats_range_${range.name.lowercase()}")
                    )
                }
            }
        }

        // Per-User Analyzed Insights Card (v4.2.0)
        if (personalized != null) {
            item {
                LiquidGlassCard(shape = RoundedCornerShape(22.dp), strong = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "PERSONALIZED FOR YOU",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = glass.accentBright
                            )
                            Text(
                                text = "${personalized.topArtist} • ${personalized.primaryLanguage}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (personalized.topArtistSharePct > 0) {
                                    "${personalized.topArtistSharePct}% of your plays • ${personalized.vibeTitle}"
                                } else {
                                    "Play songs to deepen your live analytics • ${personalized.vibeTitle}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = onPlayPersonalizedMix,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = glass.accentBright),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, tint = Color(0xFF021626), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("My Mix", color = Color(0xFF021626), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }

        // Interactive SkyWave Wrapped Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF061629))
                        )
                    )
                    .clickable { showWrapped = true }
                    .testTag("open_wrapped_card")
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = Color.White.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("SKYWAVE WRAPPED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            }
                        }
                        if (stats.streakDays > 0) {
                            Surface(color = glass.accentBright.copy(alpha = 0.25f), shape = RoundedCornerShape(50)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("${stats.streakDays}d streak", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }
                    Text(
                        text = stats.musicPersonality,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = "Swipe your 5-card Wrapped deck • Music Age ${stats.musicAge}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFBAE6FD)
                    )
                }
            }
        }

        // Overview Metrics Grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMetricCard("Minutes", "${stats.totalMinutes}", Modifier.weight(1f))
                StatMetricCard("Plays", "${stats.totalPlays}", Modifier.weight(1f))
                StatMetricCard("Artists", "${stats.uniqueArtists}", Modifier.weight(1f))
            }
        }

        // Last.fm-style AI Listening Insights & Inferred Genre Breakdown
        if (stats.totalPlays > 0) {
            item(key = "stats_ai_insights") {
                val aiInsights = remember(stats) {
                    com.example.data.SkyWaveAiEngine.computeInsights(stats)
                }
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), strong = true) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(15.dp))
                            Text(
                                "AI LISTENING INSIGHTS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFF6EE7B7)
                            )
                        }
                        Text(
                            aiInsights.summaryLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatMetricCard("Loyalty", "${aiInsights.artistLoyaltyPct}%", Modifier.weight(1f))
                            StatMetricCard("Discovery", "${aiInsights.discoveryScore}", Modifier.weight(1f))
                            StatMetricCard("Peak Day", aiInsights.peakDayLabel, Modifier.weight(1f))
                        }
                        if (aiInsights.topGenres.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text("Genre Breakdown", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            aiInsights.topGenres.forEach { g ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(g.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${g.sharePct}% • ${g.plays} plays", style = MaterialTheme.typography.labelSmall, color = glass.accentBright)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(glass.accent.copy(alpha = 0.14f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((g.sharePct / 100f).coerceIn(0.05f, 1f))
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(50))
                                                .background(Brush.horizontalGradient(listOf(Color(0xFF34D399), glass.accentBright)))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (stats.totalPlays == 0) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.BarChart, contentDescription = null, tint = glass.accent, modifier = Modifier.size(38.dp))
                        Text("Start listening to unlock Stats", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Every song and music video you play builds your offline stats, top artists, albums, activity rhythm, and Wrapped recap automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            // Weekday Activity Chart
            item {
                val days = listOf("M", "T", "W", "T", "F", "S", "S")
                val maxDay = stats.weekdayCounts.maxOrNull()?.coerceAtLeast(1) ?: 1
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Weekly Rhythm", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth().height(92.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            days.forEachIndexed { i, day ->
                                val c = stats.weekdayCounts.getOrElse(i) { 0 }
                                val frac = (c.toFloat() / maxDay.toFloat()).coerceIn(0.08f, 1f)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .fillMaxHeight(frac * 0.78f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (c > 0) Brush.verticalGradient(listOf(glass.accentBright, glass.accent))
                                                else Brush.verticalGradient(listOf(glass.accent.copy(alpha = 0.16f), glass.accent.copy(alpha = 0.16f)))
                                            )
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(day, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Top Artists Breakdown
            if (stats.topArtists.isNotEmpty()) {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Top Artists", style = MaterialTheme.typography.titleLarge)
                            val maxPlays = stats.topArtists.maxOf { it.second }.coerceAtLeast(1)
                            stats.topArtists.take(6).forEachIndexed { idx, (artist, plays) ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "${idx + 1}. $artist",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text("$plays plays", style = MaterialTheme.typography.labelSmall, color = glass.accent)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(glass.accent.copy(alpha = 0.14f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(plays.toFloat() / maxPlays.toFloat())
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(50))
                                                .background(Brush.horizontalGradient(listOf(glass.accent, glass.accentBright)))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Top Albums Breakdown
            if (stats.topAlbums.isNotEmpty()) {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Top Albums", style = MaterialTheme.typography.titleLarge)
                            stats.topAlbums.take(5).forEachIndexed { idx, (album, plays) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${idx + 1}. $album",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("$plays×", style = MaterialTheme.typography.labelMedium, color = glass.accentBright)
                                }
                            }
                        }
                    }
                }
            }

            // Top Tracks
            if (stats.topTracks.isNotEmpty()) {
                item {
                    Text(
                        "Most Played Tracks",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                val topList = stats.topTracks.map { it.first }
                itemsIndexed(stats.topTracks, key = { _, pair -> "stat_t_${pair.first.id}" }) { idx, (track, plays) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = glass.accent,
                            modifier = Modifier.width(24.dp)
                        )
                        TrackRowItem(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = isPlaying,
                            compact = true,
                            onClick = { onPlayTrack(track, topList) },
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${plays}×",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = glass.accentBright
                        )
                    }
                }
            }

            // Last.fm-style Recent Scrobbles Timeline with relative timestamps
            if (recentHistoryRows.isNotEmpty()) {
                item(key = "stats_recent_scrobbles_header") {
                    Text(
                        "Recent Scrobbles",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                val scrobbleTracks = recentHistoryRows.take(12).map {
                    com.example.model.TrackItem(
                        id = it.id,
                        title = it.title,
                        artist = it.artist,
                        album = it.album,
                        thumbnailUrl = it.thumbnailUrl,
                        durationSec = it.durationSec,
                        isVideo = it.isVideo
                    )
                }
                itemsIndexed(recentHistoryRows.take(12), key = { _, row -> "scr_${row.id}" }) { idx, row ->
                    val t = scrobbleTracks[idx]
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TrackRowItem(
                            track = t,
                            isCurrent = t.id == currentTrackId,
                            isPlaying = isPlaying,
                            compact = true,
                            onClick = { onPlayTrack(t, scrobbleTracks) },
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = com.example.data.SkyWaveAiEngine.formatRelativeTime(row.playedAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                }
            }
        }
    }

    if (showWrapped) {
        SkyWaveWrappedDialog(
            stats = stats,
            rangeLabel = selectedRange.label,
            isPlaying = isPlaying,
            currentTrackId = currentTrackId,
            onPlayTopTrack = { top -> onPlayTrack(top, stats.topTracks.map { it.first }) },
            onDismiss = { showWrapped = false }
        )
    }
}

@Composable
private fun StatMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    val glass = LocalSkyWaveGlass.current
    LiquidGlassCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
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
 * Interactive 3D Perspective SkyWave Wrapped Deck:
 * - Displays 5 glossy visual Liquid Glass 3D cards (NOT plain text!) with live touch-tilt & swipe depth
 * - Automatically plays your #1 most-played song on open (just like Spotify Wrapped)
 * - Generates & shares a 1080x1920 vertical PNG card directly to WhatsApp Status or Share Sheet!
 */
@Composable
fun SkyWaveWrappedDialog(
    stats: ListeningStats,
    rangeLabel: String,
    isPlaying: Boolean = false,
    currentTrackId: String? = null,
    topTrackLocalAudioPath: String? = null,
    onPlayTopTrack: ((TrackItem) -> Unit)? = null,
    onTogglePlayPause: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val year = remember { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) }
    val topTrackPair = stats.topTracks.firstOrNull()
    val topTrack = topTrackPair?.first
    val topArtistPair = stats.topArtists.firstOrNull()
    val topArtistName = topArtistPair?.first ?: "Explore Artists"
    val topArtistPlays = topArtistPair?.second ?: 0
    val topArtistSharePct = if (stats.totalPlays > 0) {
        (topArtistPlays * 100f / stats.totalPlays.toFloat()).coerceIn(1f, 100f)
    } else 0f
    val topArtistMins = if (stats.totalPlays > 0) {
        (stats.totalMinutes * (topArtistPlays.toFloat() / stats.totalPlays.toFloat())).toInt().coerceAtLeast(1)
    } else 0
    val playfulQuote = remember(topTrackPair?.second, stats.totalPlays) {
        when {
            (topTrackPair?.second ?: 0) >= 15 -> "Commitment issues? Apparently, they don't apply to music."
            (topTrackPair?.second ?: 0) >= 6 -> "You didn't just play this track — you lived inside it."
            stats.totalPlays >= 10 -> "A fresh wave every day. Your vibe never stands still."
            else -> "Every great soundtrack starts with a single play."
        }
    }

    val slideTitles = remember(year) {
        listOf(
            "Your Year in Sound",
            "Most Played Song",
            "Artist of the Year",
            "Top Five Artists",
            "$year in One Frame",
            "The Final Verdict",
            "Share Your Sound"
        )
    }
    val pagerState = rememberPagerState(pageCount = { slideTitles.size })
    var isSharingCard by remember { mutableStateOf(false) }

    // Auto-play the user's #1 most-played song on open (mirrors video_20270101_112337!)
    LaunchedEffect(topTrack?.id) {
        if (topTrack != null && onPlayTopTrack != null && currentTrackId != topTrack.id) {
            onPlayTopTrack(topTrack)
        }
    }

    val isTopPlaying = topTrack != null && currentTrackId == topTrack.id && isPlaying
    val animTracks by animateIntAsState(
        targetValue = if (pagerState.currentPage == 0 || pagerState.currentPage == 4) stats.uniqueTracks else stats.uniqueTracks,
        animationSpec = tween(750), label = "roll_tracks"
    )
    val animArtists by animateIntAsState(
        targetValue = stats.uniqueArtists,
        animationSpec = tween(750), label = "roll_artists"
    )
    val animMinutes by animateIntAsState(
        targetValue = stats.totalMinutes.toInt(),
        animationSpec = tween(850), label = "roll_mins"
    )
    val animAge by animateIntAsState(
        targetValue = stats.musicAge,
        animationSpec = tween(800), label = "roll_age"
    )

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF030B1A), Color(0xFF082747), Color(0xFF041428), Color(0xFF020712))
                    )
                )
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            // Top segmented story progress bars + header (logo, slide title, mute/unmute, share, close)
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    slideTitles.indices.forEach { idx ->
                        val active = idx <= pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) Brush.horizontalGradient(listOf(glass.accentBright, Color.White))
                                    else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.24f)))
                                )
                                .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_skywave_fg),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(30.dp).clip(CircleShape)
                    )
                    Text(
                        text = slideTitles[pagerState.currentPage],
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Speaker Mute/Play toggle (for auto-playing #1 song!)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                            .clickable {
                                if (topTrack != null) {
                                    if (currentTrackId == topTrack.id) onTogglePlayPause?.invoke()
                                    else onPlayTopTrack?.invoke(topTrack)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isTopPlaying) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Mute or play #1 song",
                            tint = if (isTopPlaying) glass.accentBright else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    // Direct Share Story + Song button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                            .clickable(enabled = !isSharingCard) {
                                isSharingCard = true
                                ShareCardGenerator.launchShareWrappedCard(
                                    context = context,
                                    stats = stats,
                                    rangeLabel = rangeLabel,
                                    preferWhatsApp = false,
                                    localAudioPath = topTrackLocalAudioPath,
                                    onDone = { isSharingCard = false }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share Wrapped with Song", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    // Close button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // 7 Animated Story Slides (Pure Liquid Glass + 3D tilt depth!)
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 4.dp),
                pageSpacing = 12.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .fillMaxHeight(0.76f)
            ) { page ->
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                var tiltX by remember { mutableFloatStateOf(0f) }
                var tiltY by remember { mutableFloatStateOf(0f) }
                val animTiltX by animateFloatAsState(tiltX, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium), label = "tx")
                val animTiltY by animateFloatAsState(tiltY, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium), label = "ty")
                val cardShape = RoundedCornerShape(32.dp)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            cameraDistance = 14f * density.density
                            val absOff = pageOffset.absoluteValue
                            rotationY = (pageOffset * -18f) + animTiltY
                            rotationX = animTiltX
                            val scale = 1f - absOff * 0.08f
                            scaleX = scale
                            scaleY = scale
                            alpha = (1f - absOff * 0.28f).coerceIn(0.65f, 1f)
                        }
                        .pointerInput(page) {
                            detectDragGestures(
                                onDragEnd = { tiltX = 0f; tiltY = 0f },
                                onDragCancel = { tiltX = 0f; tiltY = 0f },
                                onDrag = { _, drag ->
                                    tiltY = (tiltY + drag.x * 0.05f).coerceIn(-10f, 10f)
                                    tiltX = (tiltX - drag.y * 0.05f).coerceIn(-8f, 8f)
                                }
                            )
                        }
                        .clip(cardShape)
                        .background(
                            Brush.linearGradient(
                                when (page) {
                                    0 -> listOf(Color(0xFF0E3964).copy(alpha = 0.85f), Color(0xFF05182E).copy(alpha = 0.92f))
                                    1 -> listOf(Color(0xFF103F6E).copy(alpha = 0.84f), Color(0xFF061B33).copy(alpha = 0.92f))
                                    2 -> listOf(Color(0xFF143563).copy(alpha = 0.84f), Color(0xFF071A30).copy(alpha = 0.92f))
                                    3 -> listOf(Color(0xFF172F5F).copy(alpha = 0.85f), Color(0xFF051326).copy(alpha = 0.92f))
                                    4 -> listOf(Color(0xFF0C3A60).copy(alpha = 0.88f), Color(0xFF041428).copy(alpha = 0.94f))
                                    5 -> listOf(Color(0xFF1C2D61).copy(alpha = 0.85f), Color(0xFF051326).copy(alpha = 0.93f))
                                    else -> listOf(Color(0xFF0C4159).copy(alpha = 0.86f), Color(0xFF041529).copy(alpha = 0.94f))
                                }
                            )
                        )
                        .border(
                            width = 1.4.dp,
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.72f),
                                    Color(0xFF7DD3FC).copy(alpha = 0.85f),
                                    Color(0xFFA78BFA).copy(alpha = 0.52f),
                                    Color(0xFF34D399).copy(alpha = 0.45f),
                                    Color(0xFF38BDF8).copy(alpha = 0.80f),
                                    Color.White.copy(alpha = 0.72f)
                                )
                            ),
                            shape = cardShape
                        )
                        .padding(22.dp)
                ) {
                    when (page) {
                        // Slide 0: Your Year in Sound (mirrors s_04.jpg!)
                        0 -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Your", style = MaterialTheme.typography.headlineMedium, color = Color(0xFFCFE8FF))
                                Text("$year", style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Black), color = Color.White)
                                Text(
                                    "Wrapped ✦",
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFF7DD3FC)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Every year has a soundtrack.\nThis was yours.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFE0F2FE)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                WrappedGlassTile(value = "$animTracks", label = "tracks", modifier = Modifier.weight(1f))
                                WrappedGlassTile(value = "$animArtists", label = "artists", modifier = Modifier.weight(1f))
                            }
                        }

                        // Slide 1: Most Played Song (mirrors s_07.jpg!)
                        1 -> Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Your song of the year", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFFBAE6FD))
                            Box(
                                modifier = Modifier
                                    .size(216.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .border(2.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                            ) {
                                ArtworkImage(
                                    url = topTrack?.highResThumbnail.orEmpty(),
                                    contentDescription = topTrack?.title ?: "Top song",
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(28.dp)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = topTrack?.title ?: "Start listening!",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                                Text(
                                    text = topTrack?.artist ?: "Your #1 song unlocks automatically",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFBAE6FD),
                                    maxLines = 1
                                )
                                Surface(
                                    color = glass.accentBright,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "${topTrackPair?.second ?: 0} plays",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color(0xFF021626),
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(18.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "“$playfulQuote”",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = Color(0xFFE0F2FE),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        }

                        // Slide 2: Artist of the Year (mirrors s_10.jpg!)
                        2 -> Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Artist of the year", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFFBAE6FD))
                            Box(
                                modifier = Modifier
                                    .size(196.dp)
                                    .clip(CircleShape)
                                    .border(3.dp, Brush.linearGradient(listOf(Color.White, Color(0xFF7DD3FC), Color(0xFFA78BFA))), CircleShape)
                                    .padding(6.dp)
                                    .clip(CircleShape)
                            ) {
                                ArtworkImage(
                                    url = topTrack?.highResThumbnail.orEmpty(),
                                    contentDescription = topArtistName,
                                    modifier = Modifier.fillMaxSize(),
                                    shape = CircleShape
                                )
                            }
                            Text(
                                text = topArtistName,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                WrappedGlassTile(value = "$topArtistMins", label = "minutes together", modifier = Modifier.weight(1f))
                                WrappedGlassTile(value = String.format(java.util.Locale.US, "%.1f%%", topArtistSharePct), label = "of listening time", modifier = Modifier.weight(1f))
                            }
                        }

                        // Slide 3: Top Five Artists Ranked Glass Card
                        3 -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Your Top 5 Artists", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                            val maxP = stats.topArtists.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f).padding(vertical = 12.dp)) {
                                if (stats.topArtists.isEmpty()) {
                                    Text("Play songs across artists to unlock your personal Top 5.", style = MaterialTheme.typography.bodyLarge, color = Color(0xFFBAE6FD))
                                } else {
                                    stats.topArtists.take(5).forEachIndexed { idx, (name, plays) ->
                                        LiquidGlassCard(shape = RoundedCornerShape(18.dp), strong = idx == 0) {
                                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text("${idx + 1}. $name", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, modifier = Modifier.weight(1f))
                                                    Text("$plays plays", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = glass.accentBright)
                                                }
                                                Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.14f))) {
                                                    Box(modifier = Modifier.fillMaxWidth(plays.toFloat() / maxP.toFloat()).fillMaxHeight().clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF7DD3FC)))))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Text("Personalized automatically from your listening history.", style = MaterialTheme.typography.labelSmall, color = Color(0xFFBAE6FD))
                        }

                        // Slide 4: "2027 in one frame" Bento Card (mirrors s_16.jpg!)
                        4 -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("$year", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Black), color = glass.accentBright)
                                Text("in one frame", style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.padding(bottom = 4.dp))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF7DD3FC))))
                                        .padding(14.dp)
                                ) {
                                    Column {
                                        Text("$animMinutes", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black), color = Color(0xFF021626))
                                        Text("minutes listened", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF062033))
                                    }
                                }
                                WrappedGlassTile(value = rangeLabel, label = "time window", modifier = Modifier.weight(1f))
                            }
                            LiquidGlassCard(shape = RoundedCornerShape(20.dp), strong = true) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ArtworkImage(url = topTrack?.thumbnailUrl.orEmpty(), contentDescription = null, modifier = Modifier.size(56.dp), shape = RoundedCornerShape(14.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Song of the year", style = MaterialTheme.typography.labelSmall, color = Color(0xFFBAE6FD))
                                        Text(topTrack?.title ?: "Start listening", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(topTrack?.artist ?: "SkyWave", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCFE8FF), maxLines = 1)
                                    }
                                }
                            }
                            LiquidGlassCard(shape = RoundedCornerShape(20.dp)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(glass.accent.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                                        Text(topArtistName.take(1).uppercase(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = glass.accentBright)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Artist of the year", style = MaterialTheme.typography.labelSmall, color = Color(0xFFBAE6FD))
                                        Text(topArtistName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color.White, maxLines = 1)
                                        Text("$topArtistMins minutes together", style = MaterialTheme.typography.labelSmall, color = Color(0xFFCFE8FF))
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WrappedGlassTile(value = "$animTracks", label = "tracks", modifier = Modifier.weight(1f))
                                WrappedGlassTile(value = "$animArtists", label = "artists", modifier = Modifier.weight(1f))
                                WrappedGlassTile(value = stats.musicPersonality.substringBefore(" "), label = "listener", modifier = Modifier.weight(1.25f))
                            }
                        }

                        // Slide 5: The Final Verdict — Music Age (mirrors s_17.jpg!)
                        5 -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "We ran the numbers.\nHere's what we found.",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("MUSIC AGE", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFF7DD3FC))
                                Text("$animAge", style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Black), color = Color.White)
                                Text("YEARS", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFFBAE6FD))
                            }
                            LiquidGlassCard(shape = RoundedCornerShape(22.dp), strong = true) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Filled.LocalFireDepartment, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(30.dp))
                                    Column {
                                        Text(stats.musicPersonality, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                                        Text("${stats.streakDays}-day listening streak • ${stats.activeDaysCount} active days", style = MaterialTheme.typography.labelSmall, color = Color(0xFFBAE6FD))
                                    }
                                }
                            }
                        }

                        // Slide 6: 3D Shareable Story Card + WhatsApp Status & Share w/ Song!
                        else -> Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Share Your Soundtrack", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White, textAlign = TextAlign.Center)
                            Box(
                                modifier = Modifier
                                    .size(164.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .border(2.dp, Brush.linearGradient(listOf(Color.White, glass.accentBright)), RoundedCornerShape(26.dp))
                            ) {
                                ArtworkImage(
                                    url = topTrack?.highResThumbnail.orEmpty(),
                                    contentDescription = topTrack?.title,
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(26.dp)
                                )
                            }
                            Text(
                                text = if (topTrackLocalAudioPath != null) {
                                    "Drag to tilt 3D! Shares your Bento Story PNG + offline audio song file + playable link."
                                } else {
                                    "Drag to tilt 3D! Shares your personalized Story PNG + direct playable link to ${topTrack?.title ?: "your #1 song"}."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCFE8FF),
                                textAlign = TextAlign.Center
                            )
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    enabled = !isSharingCard,
                                    onClick = {
                                        isSharingCard = true
                                        ShareCardGenerator.launchShareWrappedCard(
                                            context = context,
                                            stats = stats,
                                            rangeLabel = rangeLabel,
                                            preferWhatsApp = true,
                                            localAudioPath = topTrackLocalAudioPath,
                                            onDone = { isSharingCard = false }
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.fillMaxWidth().height(50.dp)
                                ) {
                                    if (isSharingCard) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF02200D))
                                    } else {
                                        Icon(Icons.Filled.Share, contentDescription = null, tint = Color(0xFF02200D), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Post to WhatsApp Status", color = Color(0xFF02200D), fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                Button(
                                    enabled = !isSharingCard,
                                    onClick = {
                                        isSharingCard = true
                                        ShareCardGenerator.launchShareWrappedCard(
                                            context = context,
                                            stats = stats,
                                            rangeLabel = rangeLabel,
                                            preferWhatsApp = false,
                                            localAudioPath = topTrackLocalAudioPath,
                                            onDone = { isSharingCard = false }
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = glass.accentBright),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Share Card + Song", color = Color(0xFF021626), fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Story Controls: Circular Back Arrow + Primary Action Pill (mirrors s_04–s_17!)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (pagerState.currentPage > 0) 0.16f else 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .clickable(enabled = pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = if (pagerState.currentPage > 0) Color.White else Color.White.copy(alpha = 0.35f)
                    )
                }

                val isLast = pagerState.currentPage == slideTitles.lastIndex
                val ctaLabel = when (pagerState.currentPage) {
                    0 -> "Let's go"
                    4 -> "Verdict"
                    slideTitles.lastIndex -> "Replay"
                    else -> "Next"
                }
                Button(
                    onClick = {
                        scope.launch {
                            val next = if (isLast) 0 else pagerState.currentPage + 1
                            pagerState.animateScrollToPage(next)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBAE6FD)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(50.dp)
                ) {
                    Text(ctaLabel, color = Color(0xFF021626), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 6.dp))
                    Icon(
                        imageVector = if (isLast) Icons.Filled.Refresh else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF021626),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WrappedGlassTile(value: String, label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Column {
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = Color.White, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFBAE6FD), maxLines = 1)
        }
    }
}
