package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Settings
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
    onPlayTopTrack: ((TrackItem) -> Unit)? = null,
    onTogglePlayPause: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val topTrackPair = stats.topTracks.firstOrNull()
    val topTrack = topTrackPair?.first
    val pagerState = rememberPagerState(pageCount = { 5 })
    var isSharingCard by remember { mutableStateOf(false) }

    // Auto-play the user's #1 most-played song when Wrapped opens (Spotify Wrapped style!)
    LaunchedEffect(topTrack?.id) {
        if (topTrack != null && onPlayTopTrack != null && currentTrackId != topTrack.id) {
            onPlayTopTrack(topTrack)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF030B1A), Color(0xFF072240), Color(0xFF041226), Color(0xFF020712))
                    )
                )
                .padding(horizontal = 18.dp, vertical = 20.dp)
        ) {
            // Top bar: Auto-playing #1 song capsule + Close button
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (topTrack != null) {
                    val isThisPlaying = currentTrackId == topTrack.id && isPlaying
                    Surface(
                        onClick = {
                            if (currentTrackId == topTrack.id) onTogglePlayPause?.invoke()
                            else onPlayTopTrack?.invoke(topTrack)
                        },
                        color = Color(0xFF0C2744).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(1.dp, glass.accentBright.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArtworkImage(
                                url = topTrack.thumbnailUrl,
                                contentDescription = topTrack.title,
                                modifier = Modifier.size(28.dp),
                                shape = CircleShape
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = topTrack.title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isThisPlaying) "Playing #1 song" else "Tap to play #1 song",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.accentBright,
                                    maxLines = 1
                                )
                            }
                            if (isThisPlaying) {
                                EqualizerBarsIndicator(isPlaying = true, color = glass.accentBright, modifier = Modifier.size(16.dp))
                            }
                            Icon(
                                imageVector = if (isThisPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Toggle playback",
                                tint = glass.accentBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color(0xFFBAE6FD).copy(alpha = 0.35f), CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }

            // Interactive 3D Perspective Story Card Pager
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 10.dp),
                pageSpacing = 14.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(500.dp)
            ) { page ->
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                var tiltX by remember { mutableFloatStateOf(0f) }
                var tiltY by remember { mutableFloatStateOf(0f) }
                val animTiltX by animateFloatAsState(tiltX, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium), label = "tx")
                val animTiltY by animateFloatAsState(tiltY, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium), label = "ty")
                val cardShape = RoundedCornerShape(34.dp)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            cameraDistance = 14f * density.density
                            val absOff = pageOffset.absoluteValue
                            rotationY = (pageOffset * -22f) + animTiltY
                            rotationX = animTiltX
                            val scale = 1f - absOff * 0.11f
                            scaleX = scale
                            scaleY = scale
                            alpha = (1f - absOff * 0.32f).coerceIn(0.6f, 1f)
                            shadowElevation = (1f - absOff) * 28f
                        }
                        .pointerInput(page) {
                            detectDragGestures(
                                onDragEnd = { tiltX = 0f; tiltY = 0f },
                                onDragCancel = { tiltX = 0f; tiltY = 0f },
                                onDrag = { _, drag ->
                                    tiltY = (tiltY + drag.x * 0.06f).coerceIn(-12f, 12f)
                                    tiltX = (tiltX - drag.y * 0.06f).coerceIn(-10f, 10f)
                                }
                            )
                        }
                        .clip(cardShape)
                        .background(
                            Brush.linearGradient(
                                when (page) {
                                    0 -> listOf(Color(0xFF0E3A63), Color(0xFF061B33), Color(0xFF040E1F))
                                    1 -> listOf(Color(0xFF10325A), Color(0xFF0B2142), Color(0xFF050F21))
                                    2 -> listOf(Color(0xFF0B3F5E), Color(0xFF06233D), Color(0xFF04101E))
                                    3 -> listOf(Color(0xFF1D2B5E), Color(0xFF0A2444), Color(0xFF051122))
                                    else -> listOf(Color(0xFF0B4154), Color(0xFF08243E), Color(0xFF041120))
                                }
                            )
                        )
                        .border(
                            width = 1.6.dp,
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.75f),
                                    Color(0xFF7DD3FC).copy(alpha = 0.85f),
                                    Color(0xFFA78BFA).copy(alpha = 0.60f),
                                    Color(0xFF34D399).copy(alpha = 0.45f),
                                    Color(0xFF38BDF8).copy(alpha = 0.80f),
                                    Color.White.copy(alpha = 0.75f)
                                )
                            ),
                            shape = cardShape
                        )
                        .padding(24.dp)
                ) {
                    when (page) {
                        // Card 0: Hero #1 Most-Played Track 3D Visual Card
                        0 -> Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(color = Color(0xFF38BDF8).copy(alpha = 0.22f), shape = RoundedCornerShape(50)) {
                                Text(
                                    text = "SKYWAVE WRAPPED • ${rangeLabel.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFFE0F2FE),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(210.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .border(2.dp, Color(0xFFBAE6FD).copy(alpha = 0.65f), RoundedCornerShape(28.dp))
                            ) {
                                ArtworkImage(
                                    url = topTrack?.highResThumbnail.orEmpty(),
                                    contentDescription = topTrack?.title ?: "Top Song",
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(28.dp)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("YOUR #1 SONG ON REPEAT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF7DD3FC))
                                Text(
                                    text = topTrack?.title ?: "Start Listening!",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = topTrack?.artist ?: "Your top track appears here",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFBAE6FD),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Surface(color = Color(0xFF7DD3FC).copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = "${topTrackPair?.second ?: 0} Plays • Auto-Playing",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Card 1: Top Artist 3D Halo Card
                        1 -> Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("SIGNATURE ARTIST", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color(0xFF7DD3FC))
                            Box(
                                modifier = Modifier
                                    .size(200.dp)
                                    .clip(CircleShape)
                                    .border(3.dp, Brush.linearGradient(listOf(Color.White, Color(0xFF7DD3FC), Color(0xFFA78BFA))), CircleShape)
                                    .padding(6.dp)
                                    .clip(CircleShape)
                            ) {
                                ArtworkImage(
                                    url = topTrack?.highResThumbnail.orEmpty(),
                                    contentDescription = "Top Artist",
                                    modifier = Modifier.fillMaxSize(),
                                    shape = CircleShape
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stats.topArtists.firstOrNull()?.first ?: "Explore Artists",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                                Text(
                                    text = "${stats.topArtists.firstOrNull()?.second ?: 0} plays • ${stats.uniqueArtists} artists explored",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFBAE6FD)
                                )
                                if (stats.topArtists.size >= 2) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                                        stats.topArtists.drop(1).take(2).forEach { (artist, _) ->
                                            Surface(color = Color.White.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
                                                Text(artist.take(14), style = MaterialTheme.typography.labelSmall, color = Color(0xFFE0F2FE), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Card 2: Total Listening Time Visual Glass Card
                        2 -> Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Text("TOTAL LISTENING TIME", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color(0xFF7DD3FC))
                            Box(
                                modifier = Modifier
                                    .size(190.dp)
                                    .clip(CircleShape)
                                    .background(Brush.radialGradient(listOf(Color(0xFF38BDF8).copy(alpha = 0.42f), Color(0xFF0A223D).copy(alpha = 0.7f))))
                                    .border(3.dp, Color(0xFF7DD3FC), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${stats.totalMinutes}", style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                                    Text("MINUTES", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFFBAE6FD))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatMetricCard("Plays", "${stats.totalPlays}", Modifier.weight(1f))
                                StatMetricCard("Tracks", "${stats.uniqueTracks}", Modifier.weight(1f))
                                StatMetricCard("Days", "${stats.activeDaysCount}", Modifier.weight(1f))
                            }
                        }

                        // Card 3: Sound Personality & Top 3 Visual Collage Card
                        3 -> Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(42.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("SOUND PERSONALITY", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFF7DD3FC))
                                Text(
                                    text = stats.musicPersonality,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Surface(color = Color(0xFFA78BFA).copy(alpha = 0.25f), shape = RoundedCornerShape(50)) {
                                    Text("Music Age: ${stats.musicAge}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color.White, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                stats.topTracks.take(3).forEach { (tr, _) ->
                                    ArtworkImage(
                                        url = tr.thumbnailUrl,
                                        contentDescription = tr.title,
                                        modifier = Modifier.size(84.dp).border(1.5.dp, Color(0xFFBAE6FD).copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                }
                            }
                        }

                        // Card 4: Active Streak & Weekly 3D Bar Chart Card
                        else -> Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(34.dp))
                                Text("${stats.streakDays} Day Streak", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                            }
                            val days = listOf("M", "T", "W", "T", "F", "S", "S")
                            val maxDay = stats.weekdayCounts.maxOrNull()?.coerceAtLeast(1) ?: 1
                            Row(
                                modifier = Modifier.fillMaxWidth().height(170.dp).padding(horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                days.forEachIndexed { idx, d ->
                                    val c = stats.weekdayCounts.getOrElse(idx) { 0 }
                                    val frac = (c.toFloat() / maxDay.toFloat()).coerceIn(0.12f, 1f)
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom, modifier = Modifier.fillMaxHeight()) {
                                        Box(
                                            modifier = Modifier
                                                .width(22.dp)
                                                .fillMaxHeight(frac * 0.80f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Brush.verticalGradient(listOf(Color(0xFF7DD3FC), Color(0xFF0EA5E9))))
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(d, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFFBAE6FD))
                                    }
                                }
                            }
                            Text(
                                text = "Drag cards to tilt in 3D • Share as WhatsApp Status",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCFE8FF),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Bottom indicator dots + WhatsApp Status PNG Share + Share Card controls
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(5) { i ->
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (i == pagerState.currentPage) 30.dp else 10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (i == pagerState.currentPage) glass.accentBright else Color.White.copy(alpha = 0.25f))
                                .clickable { scope.launch { pagerState.animateScrollToPage(i) } }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        enabled = !isSharingCard,
                        onClick = {
                            isSharingCard = true
                            scope.launch {
                                ShareCardGenerator.shareWrappedStoryCard(context, stats, rangeLabel, preferWhatsApp = true)
                                isSharingCard = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1.35f).height(50.dp)
                    ) {
                        if (isSharingCard) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF02200D))
                        } else {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = Color(0xFF02200D), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("WhatsApp Status", color = Color(0xFF02200D), fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Button(
                        enabled = !isSharingCard,
                        onClick = {
                            isSharingCard = true
                            scope.launch {
                                ShareCardGenerator.shareWrappedStoryCard(context, stats, rangeLabel, preferWhatsApp = false)
                                isSharingCard = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = glass.accentBright),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text("Share Card", color = Color(0xFF021626), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
