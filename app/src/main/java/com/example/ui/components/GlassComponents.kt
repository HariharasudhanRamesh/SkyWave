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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
    val glow = (accentOverride ?: glass.accent).copy(alpha = if (glass.isDark) 0.28f else 0.18f)
    val glowSecondary = glass.accentBright.copy(alpha = if (glass.isDark) 0.16f else 0.12f)
    val glowPrism = Color(0xFFA78BFA).copy(alpha = if (glass.isDark) 0.13f else 0.08f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(glass.backdropTop, glass.backdropBottom)
                )
            )
    ) {
        // 2027 Pure Liquid Glass Triple-Orb Aurora Depth (lightweight GPU radial lenses)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow, Color.Transparent),
                    center = Offset(size.width * 0.16f, size.height * 0.06f),
                    radius = size.width * 0.90f
                ),
                center = Offset(size.width * 0.16f, size.height * 0.06f),
                radius = size.width * 0.90f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowSecondary, Color.Transparent),
                    center = Offset(size.width * 0.94f, size.height * 0.34f),
                    radius = size.width * 0.78f
                ),
                center = Offset(size.width * 0.94f, size.height * 0.34f),
                radius = size.width * 0.78f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowPrism, Color.Transparent),
                    center = Offset(size.width * 0.26f, size.height * 0.88f),
                    radius = size.width * 0.80f
                ),
                center = Offset(size.width * 0.26f, size.height * 0.88f),
                radius = size.width * 0.80f
            )
        }
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(34.dp),
    strong: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    // 2026 Fluid Pebble Liquid Glass: organic translucent fill with diagonal aurora refraction
    // and whisper-thin fading edge rim (eliminates rigid rectangular/boxy outlines).
    val fillBrush = if (glass.isDark) {
        val topA = if (strong) 0.72f else 0.44f
        val midA = if (strong) 0.56f else 0.30f
        val botA = if (strong) 0.64f else 0.36f
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF1D4E7A).copy(alpha = topA),
                Color(0xFF0A223D).copy(alpha = midA),
                Color(0xFF111C3B).copy(alpha = botA)
            )
        )
    } else {
        val topA = if (strong) 0.88f else 0.68f
        val botA = if (strong) 0.72f else 0.48f
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = topA),
                Color(0xFFE0F2FE).copy(alpha = botA),
                Color(0xFFEDE9FE).copy(alpha = botA * 0.82f)
            )
        )
    }
    // Fading optical rim dissolves cleanly along mid-edges so cards feel fluid, not boxy
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (glass.isDark) (if (strong) 0.38f else 0.24f) else 0.86f),
            glass.accentBright.copy(alpha = if (glass.isDark) (if (strong) 0.30f else 0.16f) else 0.36f),
            Color.Transparent,
            Color(0xFFA78BFA).copy(alpha = if (glass.isDark && strong) 0.18f else 0.06f),
            glass.accentBright.copy(alpha = if (glass.isDark) 0.14f else 0.20f)
        )
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(if (strong) 0.9.dp else 0.75.dp, borderBrush, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        // Soft curved inner crown sheen (replaces hard full-width straight edge line)
        Box(
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .height(1.2.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (glass.isDark) 0.34f else 0.78f),
                            glass.accentBright.copy(alpha = if (glass.isDark) 0.22f else 0.36f),
                            Color.Transparent
                        )
                    )
                )
        )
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
    val artSize = if (compact) 40.dp else 46.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = if (compact) 4.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(artSize)) {
            ArtworkImage(
                url = track.thumbnailUrl,
                contentDescription = track.title,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(10.dp)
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
                    track.type == MediaItemType.PODCAST -> "Podcast • "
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
                modifier = Modifier.size(34.dp).testTag("track_more_${track.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.cd_more),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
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
    badgeLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val cardWidth: Dp = if (isVideoStyle) 198.dp else 132.dp
    val glass = LocalSkyWaveGlass.current
    val cardShape = RoundedCornerShape(20.dp)
    val artShape = if (track.type == MediaItemType.ARTIST) CircleShape else RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .width(cardWidth)
            .clip(cardShape)
            .background(
                if (glass.isDark) {
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF1A4673).copy(alpha = 0.50f),
                            Color(0xFF091F38).copy(alpha = 0.52f),
                            Color(0xFF0F1B38).copy(alpha = 0.62f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.84f),
                            Color(0xFFE0F2FE).copy(alpha = 0.66f),
                            Color(0xFFEDE9FE).copy(alpha = 0.52f)
                        )
                    )
                }
            )
            .border(
                width = 0.75.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (glass.isDark) 0.28f else 0.86f),
                        glass.accentBright.copy(alpha = 0.20f),
                        Color.Transparent,
                        glass.accent.copy(alpha = 0.14f)
                    )
                ),
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .padding(7.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (isVideoStyle) 16f / 9f else 1f)
            ) {
                ArtworkImage(
                    url = track.highResThumbnail,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize(),
                    shape = artShape
                )
                // Top-left Pure Glass badge (LIVE / NEW / PLAYLIST / ALBUM)
                val pillText = badgeLabel ?: when {
                    track.isLive -> "● LIVE"
                    track.type == MediaItemType.PLAYLIST -> "PLAYLIST"
                    track.type == MediaItemType.ALBUM -> "ALBUM"
                    else -> null
                }
                if (pillText != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (track.isLive) Color(0xFFEF4444).copy(alpha = 0.94f) else Color(0xFF061B33).copy(alpha = 0.76f))
                            .border(1.dp, Color.White.copy(alpha = if (track.isLive) 0.55f else 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = pillText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (track.isLive) Color.White else glass.accentBright
                        )
                    }
                }
                // Floating Glass Play Orb or Video Duration Badge
                if (isVideoStyle || track.isVideo) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Videocam,
                                contentDescription = null,
                                tint = glass.accentBright,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (track.durationSec > 0) formatDuration(track.durationSec) else "MV",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                } else if (track.type != MediaItemType.ARTIST) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(5.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A2440).copy(alpha = 0.78f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = glass.accentBright,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.displaySubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (glass.isDark) Color(0xFFC4E1FA) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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

    val wavePhase = if (playerState.isPlaying && timelineStyle == MiniPlayerTimelineStyle.GLOWING_WAVE) {
        val waveTransition = rememberInfiniteTransition(label = "mini_wave")
        val phase by waveTransition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2).toFloat(),
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
            label = "wave_phase"
        )
        phase
    } else 0f

    val capsuleShape = RoundedCornerShape(36.dp)
    val rimBrush = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = if (glass.isDark) 0.34f else 0.86f),
            glass.accentBright.copy(alpha = 0.36f),
            Color.Transparent,
            Color(0xFFA78BFA).copy(alpha = if (glass.isDark) 0.22f else 0.12f),
            glass.accent.copy(alpha = 0.22f)
        )
    )

    Box(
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
            .shadow(
                elevation = if (playerState.isPlaying) 24.dp else 14.dp,
                shape = capsuleShape,
                ambientColor = glass.accent,
                spotColor = if (playerState.isPlaying) Color(0xFF22D3EE) else glass.accentBright
            )
            .clip(capsuleShape)
            .background(
                if (glass.isDark) {
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF0A2440).copy(alpha = 0.92f),
                            Color(0xFF061527).copy(alpha = 0.94f),
                            Color(0xFF0B2542).copy(alpha = 0.92f)
                        )
                    )
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.95f),
                            Color(0xFFEAF6FF).copy(alpha = 0.96f),
                            Color.White.copy(alpha = 0.95f)
                        )
                    )
                }
            )
            .border(0.85.dp, rimBrush, capsuleShape)
            .clickable(onClick = onOpenPlayer)
            .testTag("mini_player")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = if (glass.isDark) 0.55f else 0.9f), glass.accentBright.copy(alpha = 0.45f), Color.Transparent)
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(start = 9.dp, end = 9.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = if (playerState.isPlaying) 1.4.dp else 0.9.dp,
                            color = if (playerState.isPlaying) glass.accentBright.copy(alpha = 0.78f) else glass.glassBorder,
                            shape = RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    ArtworkImage(
                        url = track.thumbnailUrl,
                        contentDescription = stringResource(R.string.cd_album_art),
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (glass.isDark) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (playerState.isResolving || playerState.isBuffering) {
                            Text(
                                text = if (playerState.isResolving) "Connecting stream…" else "Buffering…",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accentBright
                            )
                        } else {
                            Text(
                                text = track.artist.ifBlank { "SkyWave" },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (glass.isDark) Color(0xFFCFE8FF) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(glass.accentBright, glass.accent)))
                        .border(0.8.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("mini_play_pause"),
                    contentAlignment = Alignment.Center
                ) {
                    if (playerState.isResolving || playerState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF021626)
                        )
                    } else {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(
                                if (playerState.isPlaying) R.string.cd_pause else R.string.cd_play
                            ),
                            tint = Color(0xFF021626),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (glass.isDark) Color.White.copy(alpha = 0.12f) else glass.accent.copy(alpha = 0.14f))
                        .border(0.8.dp, glass.glassBorder, CircleShape)
                        .clickable(onClick = onSkipNext)
                        .testTag("mini_next"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = if (glass.isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            when (timelineStyle) {
                MiniPlayerTimelineStyle.MINIMAL -> Unit
                MiniPlayerTimelineStyle.SLIM_BAR -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(glass.accent.copy(alpha = 0.20f))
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
                            .padding(horizontal = 16.dp, vertical = 3.dp),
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
                                        if (idx <= activeCount && progress > 0f) glass.accentBright else glass.accent.copy(alpha = 0.20f)
                                    )
                            )
                        }
                    }
                }
                MiniPlayerTimelineStyle.GLOWING_WAVE -> {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .padding(horizontal = 18.dp)
                    ) {
                        val midY = size.height / 2f
                        drawLine(
                            color = glass.accent.copy(alpha = 0.24f),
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
                                    color = glass.accentBright.copy(alpha = 0.30f),
                                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            drawPath(
                                path = path,
                                brush = Brush.horizontalGradient(listOf(glass.accent, glass.accentBright)),
                                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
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
    pagerPosition: Float = currentTab.ordinal.toFloat(),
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

    val outerPaddingH = if (navbarStyle == NavbarStyle.CLASSIC_M3) 0.dp else 14.dp
    val outerPaddingV = if (navbarStyle == NavbarStyle.CLASSIC_M3) 0.dp else 6.dp
    val corner = when (navbarStyle) {
        NavbarStyle.CLASSIC_M3 -> 0.dp
        NavbarStyle.COMPACT -> 24.dp
        NavbarStyle.LIQUID_GLASS -> 30.dp
    }
    val tabCount = SkyWaveTab.entries.size
    var isDraggingLens by remember { mutableStateOf(false) }
    var dragLensPos by remember { mutableFloatStateOf(currentTab.ordinal.toFloat()) }
    var lastHapticIdx by remember { mutableStateOf(currentTab.ordinal) }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current

    val targetPos = if (isDraggingLens) dragLensPos else pagerPosition.coerceIn(0f, (tabCount - 1).toFloat())
    val clampedPos = targetPos.coerceIn(0f, (tabCount - 1).toFloat())
    val slideVelocityFactor = (kotlin.math.abs(clampedPos - kotlin.math.round(clampedPos)) * 2f).coerceIn(0f, 1f)
    // Pop taller & refract stronger when dragging finger OR actively sliding across tabs (matches video_20270101_102306!)
    val liftAmount by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isDraggingLens) 1f else slideVelocityFactor * 0.72f,
        animationSpec = spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessHigh
        ),
        label = "lens_lift"
    )
    val lensShape = RoundedCornerShape(28.dp)
    val dockShape = RoundedCornerShape(corner.coerceAtLeast(0.dp))

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = outerPaddingH, vertical = outerPaddingV),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Transparent)
                .clip(dockShape)
                .background(
                    if (glass.isDark) {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0C233C).copy(alpha = 0.88f),
                                Color(0xFF061322).copy(alpha = 0.93f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.92f),
                                Color(0xFFE7F4FE).copy(alpha = 0.95f)
                            )
                        )
                    }
                )
                .border(
                    width = 0.8.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = if (glass.isDark) 0.28f else 0.84f),
                            glass.accentBright.copy(alpha = 0.24f),
                            Color.Transparent,
                            Color.White.copy(alpha = if (glass.isDark) 0.14f else 0.58f)
                        )
                    ),
                    shape = dockShape
                )
        ) {
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = if (navbarStyle == NavbarStyle.COMPACT) 4.dp else 5.dp)
                    .pointerInput(tabCount) {
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                val slotW = (size.width / tabCount.toFloat()).coerceAtLeast(1f)
                                dragLensPos = ((startOffset.x / slotW) - 0.5f).coerceIn(0f, (tabCount - 1).toFloat())
                                isDraggingLens = true
                                lastHapticIdx = kotlin.math.round(dragLensPos).toInt().coerceIn(0, tabCount - 1)
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            },
                            onDragCancel = {
                                isDraggingLens = false
                            },
                            onDragEnd = {
                                val targetIdx = kotlin.math.round(dragLensPos).toInt().coerceIn(0, tabCount - 1)
                                isDraggingLens = false
                                onSelectTab(SkyWaveTab.entries[targetIdx])
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val slotW = (size.width / tabCount.toFloat()).coerceAtLeast(1f)
                                dragLensPos = (dragLensPos + dragAmount / slotW).coerceIn(0f, (tabCount - 1).toFloat())
                                val nearest = kotlin.math.round(dragLensPos).toInt().coerceIn(0, tabCount - 1)
                                if (nearest != lastHapticIdx) {
                                    lastHapticIdx = nearest
                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                }
                            }
                        )
                    }
            ) {
                val density = androidx.compose.ui.platform.LocalDensity.current
                val itemWidth = maxWidth / tabCount
                val itemWidthPx = with(density) { itemWidth.toPx() }
                val stretchPx = with(density) { 14.dp.toPx() * liftAmount }

                // Chromatic iridescent dispersion rim (intensifies into rainbow droplet lens while dragging!)
                val prismBorder = Brush.sweepGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.72f + 0.25f * liftAmount),
                        Color(0xFF7DD3FC).copy(alpha = 0.80f + 0.18f * liftAmount),
                        Color(0xFFA78BFA).copy(alpha = 0.45f + 0.45f * liftAmount),
                        Color(0xFFFDE68A).copy(alpha = 0.30f + 0.55f * liftAmount),
                        Color(0xFF34D399).copy(alpha = 0.38f + 0.45f * liftAmount),
                        Color(0xFF38BDF8).copy(alpha = 0.80f + 0.18f * liftAmount),
                        Color.White.copy(alpha = 0.72f + 0.25f * liftAmount)
                    )
                )

                // Tracking Magnifying Liquid Glass Droplet Lens Pill
                Box(modifier = Modifier.matchParentSize()) {
                    Box(
                        modifier = Modifier
                            .width(itemWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                translationX = clampedPos * itemWidthPx
                                scaleX = 1f + (stretchPx / itemWidthPx.coerceAtLeast(1f))
                                scaleY = 1f + (0.18f * liftAmount)
                                shadowElevation = 18f * liftAmount
                            }
                            .clip(lensShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        if (glass.isDark) Color(0xFFBAE6FD).copy(alpha = 0.22f + 0.18f * liftAmount) else Color.White.copy(alpha = 0.85f),
                                        if (glass.isDark) Color(0xFF0E2F52).copy(alpha = 0.58f - 0.10f * liftAmount) else glass.accent.copy(alpha = 0.18f),
                                        if (glass.isDark) Color(0xFF7DD3FC).copy(alpha = 0.18f + 0.20f * liftAmount) else glass.accentBright.copy(alpha = 0.25f)
                                    )
                                )
                            )
                            .border(
                                width = (1.35f + 0.7f * liftAmount).dp,
                                brush = prismBorder,
                                shape = lensShape
                            )
                    ) {
                        // Top specular droplet glare arc
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .padding(horizontal = 16.dp)
                                .align(Alignment.TopCenter)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color.White.copy(alpha = 0.45f + 0.40f * liftAmount), Color.Transparent)
                                    )
                                )
                        )
                        // Bottom prismatic counter-glare
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .padding(horizontal = 18.dp)
                                .align(Alignment.BottomCenter)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color(0xFF7DD3FC).copy(alpha = 0.35f + 0.45f * liftAmount),
                                            Color(0xFFA78BFA).copy(alpha = 0.25f * liftAmount),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkyWaveTab.entries.forEach { tab ->
                        val dist = kotlin.math.abs(clampedPos - tab.ordinal).coerceIn(0f, 1f)
                        val selectedFactor = 1f - dist
                        val selected = tab == currentTab
                        val tint = androidx.compose.ui.graphics.lerp(
                            if (glass.isDark) Color(0xFFB6D2EB) else MaterialTheme.colorScheme.onSurfaceVariant,
                            if (glass.isDark) glass.accentBright else glass.accent,
                            selectedFactor
                        )
                        val iconScale = 1f + (0.16f * selectedFactor) + (0.06f * selectedFactor * liftAmount)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(lensShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                        onSelectTab(tab)
                                    }
                                )
                                .testTag(tab.tag)
                                .padding(vertical = if (navbarStyle == NavbarStyle.COMPACT) 4.dp else 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selectedFactor > 0.5f) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tabLabel(tab),
                                tint = tint,
                                modifier = Modifier
                                    .size(20.dp)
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
                                        fontWeight = if (selectedFactor > 0.5f) FontWeight.ExtraBold else FontWeight.Medium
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
}

@Composable
fun GlassFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    val chipScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (selected) 1.04f else 1.0f,
        animationSpec = spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessHigh
        ),
        label = "chip_bounce"
    )
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFF7DD3FC)))
    } else if (glass.isDark) {
        Brush.verticalGradient(listOf(Color(0xFF173A60).copy(alpha = 0.62f), Color(0xFF091E36).copy(alpha = 0.62f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.80f), Color(0xFFE0F2FE).copy(alpha = 0.72f)))
    }
    val borderBrush = if (selected) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), Color(0xFFBAE6FD).copy(alpha = 0.45f)))
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (glass.isDark) 0.22f else 0.78f),
                Color.Transparent,
                glass.accentBright.copy(alpha = 0.18f)
            )
        )
    }
    val fg = when {
        selected -> Color(0xFF021626)
        glass.isDark -> Color(0xFFE0F2FE)
        else -> Color(0xFF062033)
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = chipScale
                scaleY = chipScale
            }
            .clip(RoundedCornerShape(50))
            .background(bgBrush)
            .border(0.75.dp, borderBrush, RoundedCornerShape(50))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            maxLines = 1
        )
    }
}
