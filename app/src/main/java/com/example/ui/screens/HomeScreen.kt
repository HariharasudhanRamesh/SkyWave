package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.ShareCardGenerator
import com.example.ui.components.SkyWaveRefreshIndicator
import com.example.ui.components.springClickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.HomeSection
import com.example.model.ListeningStats
import com.example.model.TrackItem
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.MediaShelfCard
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.LocalSkyWaveGlass
import com.example.ui.theme.LocalSkyWaveStrings
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.defaultMinSize

private val HOME_MOOD_CHIPS = listOf(
    "All",
    "Tamil",
    "Telugu",
    "Hindi",
    "Malayalam",
    "Kannada",
    "Punjabi",
    "English",
    "Trending",
    "Positive Vibes",
    "Feel Good",
    "Chill",
    "Melody / Romance",
    "Workout",
    "Party / Energy",
    "Focus / Study",
    "Late Night Drive",
    "Sad / Soulful",
    "Devotional / Peaceful",
    "Videos"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    sections: List<HomeSection>,
    recentlyPlayed: List<TrackItem>,
    topTracks: List<TrackItem> = emptyList(),
    stats: ListeningStats = ListeningStats(),
    selectedMood: String,
    isLoading: Boolean,
    errorMessage: String?,
    currentTrackId: String?,
    isPlaying: Boolean,
    profileAvatarUri: String = "",
    bottomPadding: PaddingValues,
    onMoodSelected: (String) -> Unit,
    onItemClick: (TrackItem, List<TrackItem>) -> Unit,
    onItemMoreClick: (TrackItem) -> Unit,
    onOpenProfile: () -> Unit = {},
    onOpenWrapped: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenAmbientStudio: () -> Unit = {},
    onOpenCommandPalette: () -> Unit = {},
    onSurpriseMix: () -> Unit = {},
    personalized: com.example.data.PersonalizedProfile? = null,
    onPersonalizedChipClick: (String) -> Unit = {},
    onRetry: () -> Unit,
    compactCards: Boolean = false,
    onStartMix: ((TrackItem) -> Unit)? = null,
    onOpenAi: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val strings = LocalSkyWaveStrings.current
    val refreshState = rememberPullToRefreshState()
    val quickPicks = remember(recentlyPlayed, topTracks, sections) {
        (recentlyPlayed.take(4) + topTracks.take(4) + sections.firstOrNull()?.items.orEmpty().take(6))
            .distinctBy { it.id }
            .take(6)
    }

    PullToRefreshBox(
        isRefreshing = isLoading && sections.isNotEmpty(),
        onRefresh = { if (selectedMood == "All") onRetry() else onMoodSelected(selectedMood) },
        state = refreshState,
        indicator = {
            SkyWaveRefreshIndicator(
                isRefreshing = isLoading && sections.isNotEmpty(),
                state = refreshState,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        // Compact Apple Music / Liquid Glass Brand Header
        item(key = "home_brand_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = glass.glassSurfaceStrong,
                    modifier = Modifier
                        .size(34.dp)
                        .border(
                            width = 1.4.dp,
                            brush = Brush.linearGradient(
                                listOf(glass.accentBright, Color(0xFF34D399), Color(0xFF818CF8))
                            ),
                            shape = CircleShape
                        )
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_skywave_fg),
                        contentDescription = stringResource(R.string.cd_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Surface(
                            color = Color(0xFF10B981).copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(0.65.dp, Color(0xFF34D399).copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "● AI",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFF6EE7B7),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = personalized?.let { "${it.greeting} • ${it.vibeTitle}" } ?: "SkyWave v${com.example.BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.accentBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Glowing Ask SkyWave AI orb button right inside Home header
                if (onOpenAi != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFF34D399), glass.accentBright)))
                            .border(0.9.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                            .springClickable(pressedScale = 0.88f, onClick = onOpenAi)
                            .testTag("home_ai_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Ask SkyWave AI",
                            tint = Color(0xFF021626),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                // Quick Share SkyWave App button (compact Liquid Glass circle)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(glass.glassSurfaceStrong)
                        .border(0.8.dp, glass.accentBright.copy(alpha = 0.45f), CircleShape)
                        .springClickable(pressedScale = 0.88f) {
                            ShareCardGenerator.launchShareApp(context)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share SkyWave",
                        tint = glass.accentBright,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                // Top-Right Profile Avatar (opens Stats, Wrapped, EQ & Settings modal sheet)
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile)
                        .testTag("home_profile_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(glass.glassSurfaceStrong)
                            .border(
                                width = 1.6.dp,
                                brush = Brush.linearGradient(listOf(glass.accentBright, glass.accent)),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profileAvatarUri.isNotBlank()) {
                            AsyncImage(
                                model = profileAvatarUri,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Profile & Settings",
                                tint = glass.accentBright,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // Reference-style Quick Dial 3x3 Visual Grid (when 6+ quick picks are available)
        if (quickPicks.size >= 6) {
            item(key = "home_quick_dial_3x3") {
                val dialItems = remember(quickPicks, recentlyPlayed) {
                    (quickPicks + recentlyPlayed).distinctBy { it.id }.take(9)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(glass.glassSurface.copy(alpha = 0.72f))
                        .border(0.75.dp, glass.glassBorder.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quick Dial",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Instant Play",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.accentBright
                        )
                    }
                    dialItems.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { item ->
                                val isActive = item.id == currentTrackId
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (isActive) 1.5.dp else 0.5.dp,
                                            color = if (isActive) glass.accentBright else Color.White.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onItemClick(item, dialItems) }
                                ) {
                                    AsyncImage(
                                        model = item.highResThumbnail.ifBlank { R.drawable.img_album_placeholder },
                                        contentDescription = item.title,
                                        placeholder = painterResource(R.drawable.img_album_placeholder),
                                        error = painterResource(R.drawable.img_album_placeholder),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.25f),
                                                        Color.Black.copy(alpha = 0.86f)
                                                    )
                                                )
                                            )
                                    )
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isActive) glass.accentBright else Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(horizontal = 7.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    // Subtle pagination dot indicator matching reference design
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(width = 18.dp, height = 5.dp).clip(RoundedCornerShape(50)).background(glass.accentBright))
                        Box(Modifier.size(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.30f)))
                        Box(Modifier.size(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.30f)))
                    }
                }
            }
        } else if (quickPicks.size >= 2) {
            item(key = "home_quick_picks_grid") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPicks.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEach { item ->
                                val isActive = item.id == currentTrackId
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isActive) glass.accent.copy(alpha = 0.24f)
                                            else glass.glassSurfaceStrong.copy(alpha = 0.72f)
                                        )
                                        .border(
                                            width = 0.65.dp,
                                            color = if (isActive) glass.accentBright.copy(alpha = 0.6f) else glass.glassBorder.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onItemClick(item, quickPicks) }
                                        .padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = item.highResThumbnail.ifBlank { R.drawable.img_album_placeholder },
                                        contentDescription = item.title,
                                        placeholder = painterResource(R.drawable.img_album_placeholder),
                                        error = painterResource(R.drawable.img_album_placeholder),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (isActive) glass.accentBright else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Compact Interactive Wrapped Card
        item(key = "home_wrapped_card_item") {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_skywave_hero)
            } else null

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(114.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(glass.accentBright.copy(alpha = 0.55f), Color.Transparent)
                        ),
                        RoundedCornerShape(26.dp)
                    )
                    .clickable(onClick = onOpenWrapped)
                    .testTag("home_wrapped_card")
            ) {
                AsyncImage(
                    model = R.drawable.img_skywave_hero,
                    contentDescription = strings.wrappedTitle,
                    placeholder = previewPainter ?: painterResource(R.drawable.img_skywave_hero),
                    error = painterResource(R.drawable.img_skywave_hero),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF03101F).copy(alpha = 0.92f),
                                    Color(0xFF062A4C).copy(alpha = 0.72f),
                                    Color(0xFF03101F).copy(alpha = 0.28f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = glass.accent.copy(alpha = 0.28f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, null, tint = glass.accentBright, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = strings.wrappedTitle.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = glass.accentBright
                                    )
                                }
                            }
                            if (stats.streakDays > 0) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.LocalFireDepartment, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(2.dp))
                                        Text("${stats.streakDays}d", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                }
                            }
                        }
                        Text(
                            text = stats.musicPersonality,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = if (stats.totalPlays > 0) {
                                "${stats.totalMinutes} min • ${stats.totalPlays} plays • Tap to open recap"
                            } else {
                                "Your live recap • Tap to swipe 5 Wrapped cards"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFBAE6FD),
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(glass.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Open Wrapped",
                            tint = Color(0xFF031926),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }

        // Personalized For You Strip (dynamically analyzed per user from Room history!)
        if (personalized != null && personalized.recommendedMoodChips.isNotEmpty()) {
            item(key = "home_personalized_for_you") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Picked For You",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${personalized.primaryLanguage} • ${personalized.vibeTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.accentBright
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(personalized.recommendedMoodChips, key = { "pfy_$it" }) { chip ->
                            GlassFilterChip(
                                label = chip,
                                selected = false,
                                onClick = { onPersonalizedChipClick(chip) }
                            )
                        }
                    }
                }
            }
        }

        // 2027 Studio Quick Action Pills (1-tap Ambient Studio, Command Palette, EQ & Surprise Mix)
        item(key = "home_studio_quick_actions") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    GlassFilterChip(
                        label = "Ambient Studio",
                        selected = true,
                        onClick = onOpenAmbientStudio
                    )
                }
                item {
                    GlassFilterChip(
                        label = "Quick Palette",
                        selected = false,
                        onClick = onOpenCommandPalette
                    )
                }
                item {
                    GlassFilterChip(
                        label = "Surprise Mix",
                        selected = false,
                        onClick = onSurpriseMix
                    )
                }
                item {
                    GlassFilterChip(
                        label = "EQ & +9dB",
                        selected = false,
                        onClick = onOpenEqualizer
                    )
                }
            }
        }

        // Mood / Quick Filter Chips (Pure Liquid Glass pills — instant cached switching!)
        item(key = "home_mood_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HOME_MOOD_CHIPS, key = { "chip_$it" }) { mood ->
                    GlassFilterChip(
                        label = mood,
                        selected = mood == selectedMood,
                        onClick = { onMoodSelected(mood) },
                        modifier = Modifier.testTag("mood_chip_${mood.lowercase()}")
                    )
                }
            }
        }

        // Quick Dial 3x2 Unique Liquid Glass Grid (inspired by LastWave s_18.jpg!)
        if (selectedMood == "All") {
            val quickDialPool = (recentlyPlayed.take(6) + sections.flatMap { it.items }).distinctBy { it.id }.take(6)
            if (quickDialPool.size >= 3) {
                item(key = "home_quick_dial", contentType = "quick_dial") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 16.dp)) {
                        Column {
                            Text(
                                text = "INSTANT REPLAY & PICKS",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accentBright
                            )
                            Text(
                                text = "Quick Dial",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        val rows = quickDialPool.chunked(3)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { track ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(114.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .border(
                                                    1.dp,
                                                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.40f), glass.accentBright.copy(alpha = 0.28f))),
                                                    RoundedCornerShape(18.dp)
                                                )
                                                .clickable { onItemClick(track, quickDialPool) }
                                        ) {
                                            AsyncImage(
                                                model = track.highResThumbnail,
                                                contentDescription = track.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color.Transparent, Color(0xFF030B1A).copy(alpha = 0.86f))
                                                        )
                                                    )
                                            )
                                            Text(
                                                text = track.title,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(horizontal = 8.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                    repeat((3 - rowItems.size).coerceAtLeast(0)) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Jump Back In + Recently Played shelves (from Room history)
        if (recentlyPlayed.isNotEmpty()) {
            item(key = "home_jump_back_in", contentType = "shelf") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = "PICK UP WHERE YOU LEFT OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.accentBright
                        )
                        Text(
                            text = "Jump Back In",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(recentlyPlayed.take(12), key = { "jump_${it.id}" }, contentType = { "card" }) { track ->
                            MediaShelfCard(
                                track = track,
                                isVideoStyle = track.isVideo,
                                onClick = { onItemClick(track, recentlyPlayed) }
                            )
                        }
                    }
                }
            }
            if (recentlyPlayed.size >= 3) {
                item(key = "home_recently_played", contentType = "recent_list") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text(
                                text = "YOUR LISTENING HISTORY",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accentBright
                            )
                            Text(
                                text = "Recently Played",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(24.dp),
                            strong = true
                        ) {
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                recentlyPlayed.take(5).forEach { track ->
                                    TrackRowItem(
                                        track = track,
                                        isCurrent = track.id == currentTrackId,
                                        isPlaying = isPlaying,
                                        compact = true,
                                        onClick = { onItemClick(track, recentlyPlayed) },
                                        onMoreClick = { onItemMoreClick(track) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Personalized Recaps Shelf (from user's real most-played history!)
        if (selectedMood == "All" && topTracks.isNotEmpty()) {
            item(key = "home_recaps", contentType = "shelf") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = "YOUR PERSONAL ANALYSIS",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.accentBright
                        )
                        Text(
                            text = "Recaps",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(topTracks.take(12), key = { "recap_${it.id}" }, contentType = { "card" }) { track ->
                            MediaShelfCard(
                                track = track,
                                isVideoStyle = track.isVideo,
                                badgeLabel = "RECAP",
                                onClick = { onItemClick(track, topTracks) }
                            )
                        }
                    }
                }
            }
        }

        // Loading / Error States
        if (isLoading && sections.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = glass.accent)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Tuning into YouTube Music…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (errorMessage != null && sections.isEmpty()) {
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = glass.accent,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = stringResource(R.string.offline_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                            modifier = Modifier.testTag("home_retry_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color(0xFF031926))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.retry), color = Color(0xFF031926))
                        }
                    }
                }
            }
        }

        // Dynamic Home Shelves from YouTube Music InnerTube
        items(sections, key = { it.id }, contentType = { "shelf" }) { section ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    if (section.subtitle.isNotBlank()) {
                        Text(
                            text = section.subtitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.accent
                        )
                    }
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (section.items.size >= 4 && !section.isVideoRow && section.title.contains("quick", ignoreCase = true)) {
                    // Quick Picks vertical list styled inside glass card with one-tap Start Mix
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onStartMix != null && section.items.isNotEmpty()) {
                            Surface(
                                onClick = { onStartMix(section.items.first()) },
                                color = glass.accent.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.padding(horizontal = 16.dp).testTag("home_start_mix_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Radio, contentDescription = null, tint = glass.accentBright, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Start Mix", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = glass.accentBright)
                                }
                            }
                        }
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                section.items.take(6).forEach { item ->
                                    TrackRowItem(
                                        track = item,
                                        isCurrent = item.id == currentTrackId,
                                        isPlaying = isPlaying,
                                        compact = compactCards,
                                        onClick = { onItemClick(item, section.items) },
                                        onMoreClick = { onItemMoreClick(item) }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(section.items, key = { "${section.id}_${it.id}" }, contentType = { "card" }) { item ->
                            MediaShelfCard(
                                track = item,
                                isVideoStyle = section.isVideoRow || item.isVideo,
                                badgeLabel = if (section.id == "new_releases") "NEW" else null,
                                onClick = { onItemClick(item, section.items) }
                            )
                        }
                    }
                }
            }
        }
    }
    }
}
