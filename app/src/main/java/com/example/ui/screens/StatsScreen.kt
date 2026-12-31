package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.ListeningStats
import com.example.model.StatsRange
import com.example.model.TrackItem
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.LocalSkyWaveGlass
import kotlinx.coroutines.launch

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
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Live listening status & on-device analytics",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenEqualizer) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = stringResource(R.string.cd_equalizer), tint = glass.accent)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.cd_settings))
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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricCard("Minutes", "${stats.totalMinutes}", Modifier.weight(1f))
                StatMetricCard("Plays", "${stats.totalPlays}", Modifier.weight(1f))
                StatMetricCard("Artists", "${stats.uniqueArtists}", Modifier.weight(1f))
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
        }
    }

    if (showWrapped) {
        SkyWaveWrappedDialog(stats = stats, rangeLabel = selectedRange.label, onDismiss = { showWrapped = false })
    }
}

@Composable
private fun StatMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    val glass = LocalSkyWaveGlass.current
    LiquidGlassCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 12.dp),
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

@Composable
fun SkyWaveWrappedDialog(stats: ListeningStats, rangeLabel: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val scope = rememberCoroutineScope()

    val cards = listOf(
        Triple(
            "TOTAL LISTENING TIME • ${rangeLabel.uppercase()}",
            "${stats.totalMinutes} min",
            "Across ${stats.totalPlays} plays and ${stats.uniqueTracks} unique tracks on SkyWave."
        ),
        Triple(
            "YOUR #1 TRACK",
            stats.topTracks.firstOrNull()?.first?.title ?: "Start listening!",
            stats.topTracks.firstOrNull()?.let { "by ${it.first.artist} • Played ${it.second}× on repeat." }
                ?: "Play your favorite tracks to crown your top song."
        ),
        Triple(
            "TOP ARTIST",
            stats.topArtists.firstOrNull()?.first ?: "Explore Artists",
            stats.topArtists.firstOrNull()?.let { "Played ${it.second} times — your signature Sky Blue sound." }
                ?: "Play songs to unlock your #1 artist."
        ),
        Triple(
            "SOUND PERSONALITY",
            stats.musicPersonality,
            "Estimated Music Age: ${stats.musicAge} • ${stats.uniqueArtists} artists explored."
        ),
        Triple(
            "ACTIVE STREAK",
            "${stats.streakDays} day${if (stats.streakDays == 1) "" else "s"}",
            "${stats.activeDaysCount} active listening day(s) tracked offline on your device."
        )
    )
    val pagerState = rememberPagerState(pageCount = { cards.size })

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF061B33), Color(0xFF030A14))))
                .padding(24.dp)
        ) {
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd)) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize().padding(vertical = 56.dp)
            ) { page ->
                val card = cards[page]
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        card.first,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = glass.accentBright,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        card.second,
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        card.third,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFBAE6FD),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    cards.indices.forEach { i ->
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (i == pagerState.currentPage) 28.dp else 10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (i == pagerState.currentPage) glass.accentBright else Color.White.copy(alpha = 0.25f))
                                .clickable { scope.launch { pagerState.animateScrollToPage(i) } }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                val next = (pagerState.currentPage + 1) % cards.size
                                pagerState.animateScrollToPage(next)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (pagerState.currentPage == cards.lastIndex) "Replay Deck" else "Next Card", color = Color(0xFF031926))
                    }
                    Button(
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "My SkyWave Wrapped ($rangeLabel): ${stats.totalMinutes} min, ${stats.totalPlays} plays, #1 Artist: ${stats.topArtists.firstOrNull()?.first ?: "N/A"}, Streak: ${stats.streakDays}d (${stats.musicPersonality})"
                                )
                            }
                            context.startActivity(Intent.createChooser(share, "Share Wrapped"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.16f))
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share Wrapped", tint = Color.White)
                    }
                }
            }
        }
    }
}
