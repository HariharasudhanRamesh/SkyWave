package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.MediaItemType
import com.example.model.MiniPlayerTimelineStyle
import com.example.model.NavbarStyle
import com.example.model.TrackItem
import com.example.model.formatDuration
import com.example.playback.PlayerUiState
import com.example.ui.theme.LocalSkyWaveGlass
import com.example.ui.theme.LocalSkyWaveStrings
import kotlin.math.roundToInt
import kotlin.math.sin

enum class SkyWaveTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("Feed", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    STATS("Stats", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_stats"),
    SEARCH("Search", Icons.Filled.Search, Icons.Outlined.Search, "nav_search"),
    LIBRARY("Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library")
}

@Composable
fun SkyWaveBackdrop(
    modifier: Modifier = Modifier,
    accentOverride: Color? = null,
    content: @Composable () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    val glow = (accentOverride ?: glass.accent).copy(alpha = if (glass.isDark) 0.24f else 0.16f)
    val glowSecondary = glass.accentBright.copy(alpha = if (glass.isDark) 0.12f else 0.10f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(glass.backdropTop, glass.backdropBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow, Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.08f),
                    radius = size.width * 0.85f
                ),
                center = Offset(size.width * 0.18f, size.height * 0.08f),
                radius = size.width * 0.85f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowSecondary, Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.36f),
                    radius = size.width * 0.7f
                ),
                center = Offset(size.width * 0.92f, size.height * 0.36f),
                radius = size.width * 0.7f
            )
        }
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    strong: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    val fill = if (strong) glass.glassSurfaceStrong else glass.glassSurface
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (glass.isDark) 0.22f else 0.65f),
            glass.glassBorder,
            Color.Transparent
        )
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, borderBrush, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface
        ) {
            content()
        }
    }
}

@Composable
fun ArtworkImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp)
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_album_placeholder)
    } else null

    AsyncImage(
        model = url.ifBlank { R.drawable.img_album_placeholder },
        contentDescription = contentDescription,
        placeholder = previewPainter ?: painterResource(R.drawable.img_album_placeholder),
        error = painterResource(R.drawable.img_album_placeholder),
        contentScale = ContentScale.Crop,
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

@Composable
fun EqualizerBarsIndicator(
    isPlaying: Boolean,
    color: Color = LocalSkyWaveGlass.current.accent,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val p1 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val p2 by transition.animateFloat(
        initialValue = 0.9f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(540, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val p3 by transition.animateFloat(
        initialValue = 0.4f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(370, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3"
    )

    Canvas(modifier = modifier.size(16.dp)) {
        val bars = listOf(if (isPlaying) p1 else 0.35f, if (isPlaying) p2 else 0.65f, if (isPlaying) p3 else 0.45f)
        val gap = size.width * 0.14f
        val barW = (size.width - gap * 2) / 3f
        bars.forEachIndexed { idx, frac ->
            val h = size.height * frac.coerceIn(0.2f, 1f)
            val cr = (barW / 2f).coerceAtLeast(0f)
            drawRoundRect(
                color = color,
                topLeft = Offset(idx * (barW + gap), size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(cr, cr)
            )
        }
    }
}

@Composable
fun TrackRowItem(
    track: TrackItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: (() -> Unit)? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    val bg by animateColorAsState(
        targetValue = if (isCurrent) glass.accent.copy(alpha = 0.14f) else Color.Transparent,
        label = "row_bg"
    )
    val artSize = if (compact) 44.dp else 54.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = if (compact) 5.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(artSize)) {
            ArtworkImage(
                url = track.thumbnailUrl,
                contentDescription = track.title,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(12.dp)
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.46f)),
                    contentAlignment = Alignment.Center
                ) {
                    EqualizerBarsIndicator(isPlaying = isPlaying, color = glass.accentBright)
                }
            } else if (track.isVideo) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = null,
                        tint = glass.accentBright,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) glass.accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val badge = when {
                    track.localPath?.startsWith("content://") == true -> "LOCAL • "
                    track.localPath != null -> "OFFLINE • "
                    track.type == MediaItemType.ALBUM -> "Album • "
                    track.type == MediaItemType.PLAYLIST -> "Playlist • "
                    track.type == MediaItemType.ARTIST -> "Artist • "
                    track.isVideo -> "Video • "
                    else -> ""
                }
                Text(
                    text = badge + track.displaySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (track.durationSec > 0L) {
                    Text(
                        text = " • ${formatDuration(track.durationSec)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            }
        }
        if (onMoreClick != null) {
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("track_more_${track.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.cd_more),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun MediaShelfCard(
    track: TrackItem,
    isVideoStyle: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardWidth: Dp = if (isVideoStyle) 224.dp else 148.dp
    val glass = LocalSkyWaveGlass.current

    Column(
        modifier = modifier
            .width(cardWidth)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (isVideoStyle) 16f / 9f else 1f)
        ) {
            ArtworkImage(
                url = track.highResThumbnail,
                contentDescription = track.title,
                modifier = Modifier.fillMaxSize(),
                shape = if (track.type == MediaItemType.ARTIST) CircleShape else RoundedCornerShape(16.dp)
            )
            if (isVideoStyle || track.isVideo) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = null,
                            tint = glass.accentBright,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (track.durationSec > 0) formatDuration(track.durationSec) else "MV",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.displaySubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FloatingMiniPlayer(
    playerState: PlayerUiState,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    timelineStyle: MiniPlayerTimelineStyle = MiniPlayerTimelineStyle.GLOWING_WAVE,
    swipeSkipEnabled: Boolean = true,
    swipeDismissEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val track = playerState.currentTrack ?: return
    val glass = LocalSkyWaveGlass.current
    val progress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    val waveTransition = rememberInfiniteTransition(label = "mini_wave")
    val wavePhase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "wave_phase"
    )

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(dragX.roundToInt(), dragY.coerceAtLeast(0f).roundToInt()) }
            .pointerInput(swipeSkipEnabled) {
                if (!swipeSkipEnabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragX < -120f -> onSkipNext()
                            dragX > 120f -> onSkipPrevious?.invoke()
                        }
                        dragX = 0f
                    },
                    onDragCancel = { dragX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragX = (dragX + dragAmount).coerceIn(-190f, 190f)
                    }
                )
            }
            .pointerInput(swipeDismissEnabled) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        when {
                            dragY < -90f -> onOpenPlayer()
                            dragY > 110f && swipeDismissEnabled -> onDismiss?.invoke()
                        }
                        dragY = 0f
                    },
                    onDragCancel = { dragY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        dragY = (dragY + dragAmount).coerceIn(-140f, 180f)
                    }
                )
            }
            .testTag("mini_player"),
        shape = RoundedCornerShape(22.dp),
        strong = true,
        onClick = onOpenPlayer
    ) {
        Column(
            modifier = Modifier.background(
                if (playerState.isPlaying) {
                    Brush.horizontalGradient(
                        listOf(
                            glass.accent.copy(alpha = if (glass.isDark) 0.16f else 0.10f),
                            Color.Transparent,
                            glass.accentBright.copy(alpha = if (glass.isDark) 0.08f else 0.04f)
                        )
                    )
                } else {
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = if (playerState.isPlaying) 1.dp else 0.dp,
                            color = if (playerState.isPlaying) glass.accentBright.copy(alpha = 0.55f) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    ArtworkImage(
                        url = track.thumbnailUrl,
                        contentDescription = stringResource(R.string.cd_album_art),
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (playerState.isPlaying) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.36f)),
                            contentAlignment = Alignment.Center
                        ) {
                            EqualizerBarsIndicator(
                                isPlaying = true,
                                color = glass.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (playerState.isResolving || playerState.isBuffering) {
                            Text(
                                text = if (playerState.isResolving) "Connecting stream…" else "Buffering…",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accent
                            )
                        } else {
                            Text(
                                text = track.artist.ifBlank { "SkyWave" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_play_pause")
                ) {
                    if (playerState.isResolving || playerState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = glass.accent
                        )
                    } else {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(
                                if (playerState.isPlaying) R.string.cd_pause else R.string.cd_play
                            ),
                            tint = glass.accent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.testTag("mini_next")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Selectable MiniPlayer Timeline Style (LastWave v5.5.0)
            when (timelineStyle) {
                MiniPlayerTimelineStyle.MINIMAL -> Unit
                MiniPlayerTimelineStyle.SLIM_BAR -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(glass.accent.copy(alpha = 0.16f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .background(Brush.horizontalGradient(listOf(glass.accent, glass.accentBright)))
                        )
                    }
                }
                MiniPlayerTimelineStyle.SEGMENTED -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val segments = 20
                        val activeCount = (progress * segments).toInt()
                        repeat(segments) { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        if (idx <= activeCount && progress > 0f) glass.accent else glass.accent.copy(alpha = 0.18f)
                                    )
                            )
                        }
                    }
                }
                MiniPlayerTimelineStyle.GLOWING_WAVE -> {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .padding(horizontal = 6.dp)
                    ) {
                        val midY = size.height / 2f
                        drawLine(
                            color = glass.accent.copy(alpha = 0.2f),
                            start = Offset(0f, midY),
                            end = Offset(size.width, midY),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        val activeW = size.width * progress
                        if (activeW > 4f) {
                            val path = Path()
                            val amp = if (playerState.isPlaying) size.height * 0.28f else 0f
                            val step = 6f
                            var x = 0f
                            path.moveTo(0f, midY)
                            while (x <= activeW) {
                                val y = midY + sin((x / 22f) + wavePhase) * amp
                                path.lineTo(x, y)
                                x += step
                            }
                            if (playerState.isPlaying) {
                                drawPath(
                                    path = path,
                                    color = glass.accentBright.copy(alpha = 0.26f),
                                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            drawPath(
                                path = path,
                                brush = Brush.horizontalGradient(listOf(glass.accent, glass.accentBright)),
                                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawCircle(
                                color = glass.accentBright.copy(alpha = if (playerState.isPlaying) 0.42f else 0.18f),
                                radius = 4.dp.toPx(),
                                center = Offset(activeW, midY)
                            )
                            drawCircle(
                                color = glass.accentBright,
                                radius = 2.2.dp.toPx(),
                                center = Offset(activeW, midY)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingGlassBottomBar(
    currentTab: SkyWaveTab,
    onSelectTab: (SkyWaveTab) -> Unit,
    navbarStyle: NavbarStyle = NavbarStyle.LIQUID_GLASS,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    val strings = LocalSkyWaveStrings.current

    fun tabLabel(tab: SkyWaveTab): String = when (tab) {
        SkyWaveTab.HOME -> strings.feed
        SkyWaveTab.STATS -> strings.stats
        SkyWaveTab.SEARCH -> strings.search
        SkyWaveTab.LIBRARY -> strings.library
    }

    val outerPaddingH = if (navbarStyle == NavbarStyle.CLASSIC_M3) 0.dp else 16.dp
    val outerPaddingV = if (navbarStyle == NavbarStyle.CLASSIC_M3) 0.dp else 10.dp
    val corner = when (navbarStyle) {
        NavbarStyle.CLASSIC_M3 -> 0.dp
        NavbarStyle.COMPACT -> 24.dp
        NavbarStyle.LIQUID_GLASS -> 30.dp
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = outerPaddingH, vertical = outerPaddingV),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
            strong = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 8.dp,
                        vertical = if (navbarStyle == NavbarStyle.COMPACT) 4.dp else 6.dp
                    ),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkyWaveTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) glass.accent.copy(alpha = 0.22f) else Color.Transparent,
                        animationSpec = spring(
                            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                        ),
                        label = "nav_pill"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) glass.accentBright else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "nav_tint"
                    )
                    val iconScale by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (selected) 1.16f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                        ),
                        label = "nav_icon_bounce"
                    )
                    val pillWidthScale by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (selected) 1.0f else 0.92f,
                        animationSpec = spring(
                            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                        ),
                        label = "nav_pill_scale"
                    )
                    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = pillWidthScale
                                scaleY = pillWidthScale
                            }
                            .clip(RoundedCornerShape(22.dp))
                            .background(pillColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                            )
                            .testTag(tab.tag)
                            .padding(vertical = if (navbarStyle == NavbarStyle.COMPACT) 6.dp else 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tabLabel(tab),
                            tint = tint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        if (navbarStyle != NavbarStyle.COMPACT || selected) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tabLabel(tab),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    val bg by animateColorAsState(
        targetValue = if (selected) glass.accent else glass.glassSurface,
        label = "chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color(0xFF031926) else MaterialTheme.colorScheme.onSurface,
        label = "chip_fg"
    )
    val chipScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (selected) 1.04f else 1.0f,
        animationSpec = spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
        ),
        label = "chip_bounce"
    )
    val borderColor = if (selected) glass.accentBright else glass.glassBorder

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        modifier = modifier.graphicsLayer {
            scaleX = chipScale
            scaleY = chipScale
        }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            maxLines = 1
        )
    }
}
