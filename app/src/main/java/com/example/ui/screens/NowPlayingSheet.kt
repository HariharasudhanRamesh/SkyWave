package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MoreHoriz
import android.widget.Toast
import com.example.playback.BestPartAnalyzer
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.model.DacDriverMode
import com.example.model.DownloadStatus
import com.example.model.LyricsAnimationStyle
import com.example.model.PlaybackMode
import com.example.model.PlayerPreferences
import com.example.model.PlayerVisualStyle
import com.example.model.RepeatMode
import com.example.model.TrackItem
import com.example.model.VideoQuality
import com.example.model.formatDurationMs
import com.example.playback.PlayerUiState
import com.example.ui.components.AmbientArtworkGlow
import com.example.ui.components.ArtworkImage
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassDialog
import com.example.ui.components.LocalIsInPip
import com.example.ui.components.MorphingPlayPauseButton
import com.example.ui.components.ShareCardGenerator
import com.example.ui.components.SignalPathModalSheet
import com.example.ui.components.springClickable
import com.example.ui.components.SkyWaveBackdrop
import com.example.ui.components.SleepSpeedModalSheet
import com.example.ui.components.SlidingModeToggle
import com.example.ui.components.SquigglySeekbar
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSkyWaveGlass

private enum class PlayerPane {
    MAIN,
    LYRICS,
    QUEUE
}

@OptIn(UnstableApi::class)
@Composable
fun NowPlayingSheet(
    playerState: PlayerUiState,
    exoPlayer: ExoPlayer,
    prefs: PlayerPreferences,
    isLiked: Boolean,
    downloadStatus: DownloadStatus,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSwitchMode: (PlaybackMode) -> Unit,
    onToggleLike: (TrackItem) -> Unit,
    onDownloadClick: (TrackItem) -> Unit,
    onDeleteDownloadClick: ((TrackItem) -> Unit)? = null,
    onAddToPlaylistClick: (TrackItem) -> Unit,
    onSaveQueueAsPlaylist: (String, List<TrackItem>) -> Unit = { _, _ -> },
    onOpenMoreSheet: (TrackItem) -> Unit = {},
    onOpenEqualizer: () -> Unit,
    onPlayFromQueue: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onLyricFontScaleChange: (Float) -> Unit,
    onLyricOffsetChange: (Long) -> Unit,
    onLyricStyleChange: (LyricsAnimationStyle) -> Unit = {},
    onStartMix: (TrackItem) -> Unit = {},
    onVideoQualityChange: (VideoQuality) -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    playCount: Int = 0,
    onOpenAi: (() -> Unit)? = null,
    onRetryStream: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val glass = LocalSkyWaveGlass.current
    val haptics = LocalHapticFeedback.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val maxMusicVol = remember(audioManager) {
        audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
    }

    var activePane by remember { mutableStateOf(PlayerPane.MAIN) }
    var isVideoFullscreen by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showSignalPathSheet by remember { mutableStateOf(false) }
    var showDownloadMenu by remember { mutableStateOf(false) }
    var showVolumeSheet by remember { mutableStateOf(false) }
    var showVideoQualitySheet by remember { mutableStateOf(false) }
    var currentVol by remember {
        mutableStateOf(audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxMusicVol / 2))
    }
    var lastNonZeroVol by remember { mutableStateOf(currentVol.coerceAtLeast(1)) }
    var previewSeekFraction by remember { mutableStateOf<Float?>(null) }
    var artDragX by remember { mutableFloatStateOf(0f) }
    var loopStartMs by remember { mutableStateOf<Long?>(null) }
    var loopEndMs by remember { mutableStateOf<Long?>(null) }

    // Reset A-B loop whenever switching tracks
    LaunchedEffect(playerState.currentTrack?.id) {
        loopStartMs = null
        loopEndMs = null
    }
    // Enforce active A-B loop cleanly inside the player
    LaunchedEffect(playerState.positionMs, loopStartMs, loopEndMs, playerState.isPlaying) {
        val a = loopStartMs
        val b = loopEndMs
        if (playerState.isPlaying && a != null && b != null && b > a + 800L && playerState.positionMs >= b) {
            onSeekTo(a)
        }
    }

    val keepOn = prefs.keepScreenOnPlayer ||
        playerState.playbackMode == PlaybackMode.VIDEO ||
        activePane == PlayerPane.LYRICS
    DisposableEffect(keepOn, view) {
        val prev = view.keepScreenOn
        view.keepScreenOn = keepOn
        onDispose {
            view.keepScreenOn = prev
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    BackHandler {
        when {
            isVideoFullscreen -> {
                isVideoFullscreen = false
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            activePane != PlayerPane.MAIN -> activePane = PlayerPane.MAIN
            else -> onCollapse()
        }
    }

    val track = playerState.currentTrack ?: return
    val isInPip = LocalIsInPip.current

    // Pure edge-to-edge Video-Only PiP (YouTube Premium style — zero overlays or pills!)
    if (isInPip && (playerState.playbackMode == PlaybackMode.VIDEO || playerState.hasVideoStream)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { pv -> if (pv.player !== exoPlayer) pv.player = exoPlayer },
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    val spinTransition = rememberInfiniteTransition(label = "canvas_spin")
    val vinylAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "vinyl_rot"
    )
    val canvasBreath by spinTransition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.032f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), AnimRepeatMode.Reverse),
        label = "canvas_breath"
    )

    // Fullscreen Landscape Video Mode
    if (isVideoFullscreen && playerState.playbackMode == PlaybackMode.VIDEO) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { pv -> if (pv.player !== exoPlayer) pv.player = exoPlayer },
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = {
                    isVideoFullscreen = false
                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(12.dp)
            ) {
                Icon(Icons.Filled.FullscreenExit, contentDescription = stringResource(R.string.cd_fullscreen), tint = Color.White)
            }
        }
        return
    }

    SkyWaveBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp)
        ) {
            // Subtle Sheet Drag Handle Pill
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp, bottom = 2.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(glass.accent.copy(alpha = 0.45f))
            )

            // Top Header: Collapse Chevron | Spring-Sliding Song/Video Pill | Overflow Sheet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.testTag("player_collapse_button")
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(30.dp)
                    )
                }

                SlidingModeToggle(
                    selectedMode = playerState.playbackMode,
                    onSelectMode = { mode ->
                        activePane = PlayerPane.MAIN
                        onSwitchMode(mode)
                    }
                )

                IconButton(
                    onClick = { onOpenMoreSheet(track) },
                    modifier = Modifier.testTag("player_top_more_button")
                ) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.cd_more),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Center Stage: Ambient Artwork Glow + Swipe-to-Skip Art / Live Video / Lyrics / Queue
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = activePane,
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                    label = "player_pane"
                ) { pane ->
                    when (pane) {
                        PlayerPane.MAIN -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (playerState.playbackMode == PlaybackMode.VIDEO) {
                                    // Swipe-to-skip Video Card with animated glowing Liquid Glass aura!
                                    val videoDragX by animateFloatAsState(
                                        targetValue = artDragX,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                        label = "video_swipe_x"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .graphicsLayer {
                                                translationX = videoDragX
                                                rotationZ = (videoDragX / 48f).coerceIn(-5f, 5f)
                                            }
                                            .pointerInput(Unit) {
                                                detectHorizontalDragGestures(
                                                    onDragEnd = {
                                                        when {
                                                            artDragX < -130f -> {
                                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                onSkipNext()
                                                            }
                                                            artDragX > 130f -> {
                                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                onSkipPrevious()
                                                            }
                                                        }
                                                        artDragX = 0f
                                                    },
                                                    onDragCancel = { artDragX = 0f },
                                                    onHorizontalDrag = { _, dragAmount ->
                                                        artDragX = (artDragX + dragAmount).coerceIn(-190f, 190f)
                                                    }
                                                )
                                            }
                                            .shadow(
                                                elevation = if (playerState.isPlaying) 28.dp else 18.dp,
                                                shape = RoundedCornerShape(24.dp),
                                                ambientColor = Color(0xFF22D3EE),
                                                spotColor = glass.accentBright
                                            )
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(Color.Black)
                                            .border(
                                                width = if (playerState.isPlaying) 1.8.dp else 1.dp,
                                                brush = Brush.linearGradient(
                                                    listOf(glass.accentBright, Color(0xFF34D399), Color(0xFF818CF8))
                                                ),
                                                shape = RoundedCornerShape(24.dp)
                                            )
                                    ) {
                                        AndroidView(
                                            factory = { ctx ->
                                                PlayerView(ctx).apply {
                                                    player = exoPlayer
                                                    useController = false
                                                    keepScreenOn = true
                                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                                }
                                            },
                                            update = { pv ->
                                                if (pv.player !== exoPlayer) pv.player = exoPlayer
                                                pv.keepScreenOn = playerState.isPlaying || playerState.isSwitchingToVideo
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (playerState.isSwitchingToVideo || playerState.isResolving || playerState.isBuffering) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = if (playerState.isSwitchingToVideo || playerState.isResolving) 0.72f else 0.32f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    CircularProgressIndicator(color = glass.accentBright)
                                                    if (playerState.isSwitchingToVideo || playerState.isResolving) {
                                                        Text(
                                                            "Loading official music video…",
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                isVideoFullscreen = true
                                                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                            },
                                            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                        ) {
                                            Icon(Icons.Filled.Fullscreen, contentDescription = stringResource(R.string.cd_fullscreen), tint = Color.White)
                                        }
                                    }
                                } else {
                                    val baseScale by animateFloatAsState(
                                        targetValue = if (playerState.isPlaying) 1.0f else 0.91f,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                                        label = "art_scale"
                                    )
                                    val motionScale = if (playerState.isPlaying && prefs.canvasArtworkLoop) baseScale * canvasBreath else baseScale
                                    val animatedDragX by animateFloatAsState(
                                        targetValue = artDragX,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                        label = "art_swipe_x"
                                    )
                                    val isVinyl = prefs.playerVisualStyle == PlayerVisualStyle.VINYL_ORBIT
                                    val artShape = if (isVinyl) CircleShape else RoundedCornerShape(
                                        if (prefs.playerVisualStyle == PlayerVisualStyle.STUDIO_FLAT) 18.dp else 32.dp
                                    )

                                    Box(
                                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        // Pulsing Ambient Artwork Glow behind the card
                                        AmbientArtworkGlow(
                                            isPlaying = playerState.isPlaying,
                                            modifier = Modifier.fillMaxSize(1.08f)
                                        )

                                        // Swipe-to-Skip Artwork Card
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(if (isVinyl) 0.78f else 0.85f)
                                                .aspectRatio(1f)
                                                .graphicsLayer {
                                                    translationX = animatedDragX
                                                    rotationZ = (animatedDragX / 34f).coerceIn(-8f, 8f)
                                                    scaleX = motionScale
                                                    scaleY = motionScale
                                                }
                                                .pointerInput(Unit) {
                                                    detectHorizontalDragGestures(
                                                        onDragEnd = {
                                                            when {
                                                                artDragX < -130f -> {
                                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    onSkipNext()
                                                                }
                                                                artDragX > 130f -> {
                                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    onSkipPrevious()
                                                                }
                                                            }
                                                            artDragX = 0f
                                                        },
                                                        onDragCancel = { artDragX = 0f },
                                                        onHorizontalDrag = { _, dragAmount ->
                                                            artDragX = (artDragX + dragAmount).coerceIn(-210f, 210f)
                                                        }
                                                    )
                                                }
                                                .shadow(
                                                    elevation = if (prefs.playerVisualStyle == PlayerVisualStyle.STUDIO_FLAT) 10.dp else if (playerState.isPlaying) 38.dp else 26.dp,
                                                    shape = artShape,
                                                    ambientColor = glass.accentBright,
                                                    spotColor = if (playerState.isPlaying) Color(0xFF22D3EE) else glass.accent
                                                )
                                                .then(
                                                    if (isVinyl) {
                                                        Modifier
                                                            .border(6.dp, Color(0xFF0A1424), CircleShape)
                                                            .border(
                                                                width = 2.dp,
                                                                brush = Brush.linearGradient(
                                                                    listOf(glass.accentBright, Color(0xFF34D399), Color(0xFFA78BFA))
                                                                ),
                                                                shape = CircleShape
                                                            )
                                                            .rotate(if (playerState.isPlaying) vinylAngle else 0f)
                                                    } else {
                                                        Modifier.border(
                                                            width = if (playerState.isPlaying) 1.8.dp else 1.dp,
                                                            brush = Brush.linearGradient(
                                                                listOf(
                                                                    glass.accentBright.copy(alpha = 0.78f),
                                                                    Color.White.copy(alpha = 0.28f),
                                                                    Color(0xFFA78BFA).copy(alpha = 0.45f)
                                                                )
                                                            ),
                                                            shape = artShape
                                                        )
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            ArtworkImage(
                                                url = track.highResThumbnail,
                                                contentDescription = stringResource(R.string.cd_album_art),
                                                modifier = Modifier.fillMaxSize(),
                                                shape = artShape
                                            )
                                            if (isVinyl) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(56.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF060E1B))
                                                        .border(2.dp, glass.accent.copy(alpha = 0.65f), CircleShape)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Interactive Bit-Perfect Signal Path Banner / Error + Diagnostics Pill
                                Spacer(Modifier.height(10.dp))
                                val badgeText = when {
                                    playerState.errorMessage != null -> "Stream issue • Tap to retry"
                                    playerState.isResolving -> "Resolving ${if (playerState.playbackMode == PlaybackMode.VIDEO) "video" else "audio"} stream…"
                                    prefs.showSignalPathBanner && playerState.activeStreamFormat != null -> {
                                        val f = playerState.activeStreamFormat
                                        val dsp = if (prefs.bitPerfectEnabled) "BIT-PERFECT" else if (prefs.eqEnabled) "15-EQ" else "DIRECT"
                                        val out = when (prefs.dacDriverMode) {
                                            DacDriverMode.USBDEVFS_EXCLUSIVE -> "USB DAC"
                                            DacDriverMode.BIT_PERFECT_MIXER -> "BP MIXER"
                                            DacDriverMode.ANDROID_MIXER -> "AUDIOTRACK"
                                        }
                                        "${f.qualityBadge} → $dsp → $out"
                                    }
                                    playerState.activeStreamFormat != null -> "${playerState.activeStreamFormat.qualityBadge} • ${playerState.streamSourceClient.substringBefore(" •")}"
                                    else -> "Swipe artwork to skip • SkyWave"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            if (playerState.errorMessage != null) onRetryStream()
                                            else showSignalPathSheet = true
                                        },
                                        color = if (playerState.errorMessage != null) MaterialTheme.colorScheme.error.copy(alpha = 0.22f) else glass.glassSurfaceStrong,
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, glass.glassBorder),
                                        modifier = Modifier.testTag("signal_path_banner")
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = JetBrainsMonoFamily
                                            ),
                                            color = if (playerState.errorMessage != null) MaterialTheme.colorScheme.error else glass.accentBright,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (playerState.playbackMode == PlaybackMode.VIDEO) {
                                        Surface(
                                            onClick = { showVideoQualitySheet = true },
                                            color = glass.glassSurfaceStrong,
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, glass.accentBright.copy(alpha = 0.5f)),
                                            modifier = Modifier.testTag("video_quality_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.HighQuality,
                                                    contentDescription = "Video quality",
                                                    tint = glass.accentBright,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = prefs.videoQuality.label.substringBefore(" "),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                    // Instant 1-Tap Stream Reload pill (forces clean fresh URL on any glitch!)
                                    Surface(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRetryStream()
                                            Toast.makeText(context, "Reloading fresh HD stream…", Toast.LENGTH_SHORT).show()
                                        },
                                        color = glass.glassSurfaceStrong,
                                        shape = CircleShape,
                                        border = BorderStroke(0.9.dp, Color(0xFF34D399).copy(alpha = 0.55f)),
                                        modifier = Modifier.size(30.dp).testTag("player_force_reload_stream")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Refresh,
                                                contentDescription = "Reload fresh stream",
                                                tint = Color(0xFF6EE7B7),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    if (playerState.errorMessage != null) {
                                        Surface(
                                            onClick = onOpenDiagnostics,
                                            color = glass.glassSurfaceStrong,
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, glass.glassBorder),
                                            modifier = Modifier.testTag("error_diagnostics_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Filled.BugReport, contentDescription = "View diagnostics", tint = glass.accentBright, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Log", style = MaterialTheme.typography.labelSmall, color = glass.accentBright)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        PlayerPane.LYRICS -> {
                            LyricsView(
                                track = track,
                                lyrics = playerState.lyrics,
                                isLoading = playerState.isLyricsLoading,
                                positionMs = playerState.positionMs,
                                syncOffsetMs = prefs.lyricSyncOffsetMs,
                                fontScale = prefs.lyricFontScale,
                                animationStyle = prefs.lyricsAnimationStyle,
                                karaokeWordSync = prefs.karaokeWordSync,
                                blurInactiveLyrics = prefs.blurInactiveLyrics,
                                showRomanization = prefs.showRomanization,
                                showTranslation = prefs.showTranslation,
                                contributeLyricsEnabled = prefs.contributeLyricsEnabled,
                                onCycleStyle = {
                                    val all = LyricsAnimationStyle.entries
                                    val next = all[(all.indexOf(prefs.lyricsAnimationStyle) + 1) % all.size]
                                    onLyricStyleChange(next)
                                },
                                onSeekTo = onSeekTo,
                                onFontScaleChange = onLyricFontScaleChange,
                                onOffsetChange = onLyricOffsetChange
                            )
                        }

                        PlayerPane.QUEUE -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Up Next (${playerState.queue.size})",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        onClick = { onStartMix(track) },
                                        color = glass.accent.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Radio, contentDescription = null, tint = glass.accentBright, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Mix", style = MaterialTheme.typography.labelSmall, color = glass.accentBright)
                                        }
                                    }
                                    if (playerState.queue.isNotEmpty()) {
                                        Surface(
                                            onClick = { onSaveQueueAsPlaylist("${track.title.take(18)} Queue", playerState.queue) },
                                            color = glass.glassSurfaceStrong,
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, glass.glassBorder),
                                            modifier = Modifier.testTag("save_queue_playlist_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Filled.PlaylistAdd, contentDescription = "Save queue", tint = glass.accent, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Save", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                    }
                                }
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    itemsIndexed(playerState.queue, key = { idx, it -> "q_${idx}_${it.id}" }) { idx, item ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TrackRowItem(
                                                track = item,
                                                isCurrent = idx == playerState.currentIndex,
                                                isPlaying = playerState.isPlaying,
                                                compact = prefs.compactTrackCards,
                                                onClick = { onPlayFromQueue(idx) },
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (idx != playerState.currentIndex) {
                                                IconButton(onClick = { onRemoveFromQueue(idx) }) {
                                                    Icon(
                                                        Icons.Filled.Close,
                                                        contentDescription = "Remove from queue",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Centered Pure Liquid Glass "♪ Best part" pill + Media Volume Control pill
            val volPct = ((currentVol.toFloat() / maxMusicVol.toFloat()) * 100f).toInt().coerceIn(0, 100)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF14365B).copy(alpha = 0.62f),
                                    Color(0xFF0A223D).copy(alpha = 0.72f)
                                )
                            )
                        )
                        .border(
                            width = 1.1.dp,
                            brush = Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.56f), glass.accentBright.copy(alpha = 0.55f), Color.White.copy(alpha = 0.25f))
                            ),
                            shape = RoundedCornerShape(50)
                        )
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val best = BestPartAnalyzer.analyze(
                                track = track,
                                lyrics = playerState.lyrics,
                                durationMs = playerState.durationMs
                            )
                            onSeekTo(best.positionMs)
                            if (!playerState.isPlaying) onTogglePlayPause()
                            val label = buildString {
                                append("♪ Best part • ${formatDurationMs(best.positionMs)}")
                                if (!best.lyricPreview.isNullOrBlank()) append(" — \"${best.lyricPreview.take(36)}\"")
                            }
                            Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                        }
                        .testTag("player_best_part_button")
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = "Jump to best part",
                            tint = Color(0xFFE0F2FE),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Best part",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }

                // Pure Liquid Glass Volume Control Button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF14365B).copy(alpha = 0.62f),
                                    Color(0xFF0A223D).copy(alpha = 0.72f)
                                )
                            )
                        )
                        .border(
                            width = 1.1.dp,
                            brush = Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.56f), glass.accentBright.copy(alpha = 0.55f), Color.White.copy(alpha = 0.25f))
                            ),
                            shape = RoundedCornerShape(50)
                        )
                        .clickable {
                            currentVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: currentVol
                            if (currentVol > 0) lastNonZeroVol = currentVol
                            showVolumeSheet = true
                        }
                        .testTag("player_volume_button")
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (currentVol == 0) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Adjust media volume",
                            tint = if (currentVol == 0) Color(0xFFFB7185) else glass.accentBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$volPct%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }

                // Quick Speed Cycle Pill (1× -> 1.25× -> 1.5× -> 2× -> 0.75×)
                val speedSteps = listOf(1.0f, 1.25f, 1.5f, 2.0f, 0.75f)
                val speedLabel = if (playerState.playbackSpeed == 1.0f) "1×" else "${playerState.playbackSpeed}×"
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(glass.glassSurfaceStrong)
                        .border(0.95.dp, glass.accentBright.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val curIdx = speedSteps.indexOfFirst { kotlin.math.abs(it - playerState.playbackSpeed) < 0.05f }
                            val next = speedSteps[(curIdx + 1) % speedSteps.size]
                            onSetPlaybackSpeed(next)
                            Toast.makeText(context, "Speed: ${next}×", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = speedLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (playerState.playbackSpeed != 1.0f) Color(0xFF6EE7B7) else Color(0xFFE0F2FE)
                    )
                }

                // Interactive A–B Loop Repeat Pill
                val loopLabel = when {
                    loopStartMs == null -> "A–B"
                    loopEndMs == null -> "Set B"
                    else -> "Loop"
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (loopEndMs != null) Color(0xFF10B981).copy(alpha = 0.28f)
                            else if (loopStartMs != null) glass.accent.copy(alpha = 0.28f)
                            else glass.glassSurfaceStrong
                        )
                        .border(
                            0.95.dp,
                            if (loopEndMs != null) Color(0xFF34D399) else glass.accentBright.copy(alpha = 0.45f),
                            RoundedCornerShape(50)
                        )
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            when {
                                loopStartMs == null -> {
                                    loopStartMs = playerState.positionMs.coerceAtLeast(0L)
                                    Toast.makeText(context, "Loop A set at ${formatDurationMs(loopStartMs!!)} — tap again for B", Toast.LENGTH_SHORT).show()
                                }
                                loopEndMs == null -> {
                                    val b = playerState.positionMs.coerceAtLeast(0L)
                                    if (b > loopStartMs!! + 1000L) {
                                        loopEndMs = b
                                        Toast.makeText(context, "Looping ${formatDurationMs(loopStartMs!!)} ↔ ${formatDurationMs(b)}", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Move at least 1s ahead to set B", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                else -> {
                                    loopStartMs = null
                                    loopEndMs = null
                                    Toast.makeText(context, "A–B Loop cleared", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = loopLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (loopEndMs != null) Color(0xFF6EE7B7) else Color(0xFFE0F2FE)
                    )
                }

                // Glowing Ask SkyWave AI Button
                if (onOpenAi != null) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .shadow(10.dp, CircleShape, ambientColor = Color(0xFF34D399), spotColor = glass.accentBright)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFF34D399), glass.accentBright)))
                            .border(0.9.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                            .clickable(onClick = onOpenAi)
                            .testTag("player_ai_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Ask SkyWave AI",
                            tint = Color(0xFF021626),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Track Metadata & Quick Like / Download Row
            val likeBounce by animateFloatAsState(
                targetValue = if (isLiked) 1.18f else 1.0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "like_bounce"
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist.ifBlank { "YouTube Music" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val aiSummary = remember(track.id, playCount, isLiked, playerState.lyrics?.isSynced) {
                        com.example.data.SkyWaveAiEngine.summarizeTrack(
                            track = track,
                            playCount = playCount,
                            isLiked = isLiked,
                            hasSyncedLyrics = playerState.lyrics?.isSynced == true
                        )
                    }
                    Text(
                        text = aiSummary,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = glass.accentBright.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        ShareCardGenerator.launchShareTrackCard(context, track, preferWhatsApp = true)
                    },
                    modifier = Modifier.testTag("player_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share Story Card",
                        tint = Color(0xFF34D399)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleLike(track)
                    },
                    modifier = Modifier.testTag("player_like_button")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_like),
                        tint = if (isLiked) glass.accentBright else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer {
                            scaleX = likeBounce
                            scaleY = likeBounce
                        }
                    )
                }
                IconButton(
                    onClick = {
                        when (downloadStatus) {
                            is DownloadStatus.Downloading -> onDownloadClick(track) // Cancels active download immediately!
                            DownloadStatus.Completed -> showDownloadMenu = true
                            else -> onDownloadClick(track.copy(isVideo = playerState.playbackMode == PlaybackMode.VIDEO))
                        }
                    },
                    modifier = Modifier.testTag("player_download_button")
                ) {
                    when (downloadStatus) {
                        is DownloadStatus.Downloading -> Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { downloadStatus.progress.coerceIn(0.03f, 1f) },
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.4.dp,
                                color = glass.accentBright
                            )
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Cancel download",
                                tint = Color(0xFFFB7185),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        DownloadStatus.Completed -> Icon(
                            Icons.Filled.DownloadDone,
                            contentDescription = "Downloaded (tap to manage or delete)",
                            tint = glass.accentBright
                        )
                        else -> Icon(
                            Icons.Filled.Download,
                            contentDescription = stringResource(R.string.cd_download),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Squiggly Animated Seekbar + Monospace Timers
            val dur = playerState.durationMs.coerceAtLeast(1L)
            val baseFrac = (playerState.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            val displayFrac = previewSeekFraction ?: baseFrac

            SquigglySeekbar(
                progress = baseFrac,
                isPlaying = playerState.isPlaying,
                onSeekPreview = { previewSeekFraction = it },
                onSeekCommit = { frac ->
                    previewSeekFraction = null
                    onSeekTo((frac * dur).toLong())
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (playerState.isLiveStream) {
                    Surface(
                        color = Color(0xFFEF4444),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "● LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "Live Broadcast",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = Color(0xFFFCA5A5)
                    )
                } else {
                    Text(
                        text = formatDurationMs((displayFrac * dur).toLong()),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatDurationMs(playerState.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Reference Video Focus Transport Controls: Prev | Wide Play/Pause | Next
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSkipPrevious,
                    modifier = Modifier.size(52.dp).testTag("player_prev_button")
                ) {
                    Icon(
                        Icons.Filled.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(36.dp)
                    )
                }
                MorphingPlayPauseButton(
                    isPlaying = playerState.isPlaying,
                    isBusy = playerState.isResolving || playerState.isBuffering,
                    onClick = onTogglePlayPause
                )
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.size(52.dp).testTag("player_next_button")
                ) {
                    Icon(
                        Icons.Filled.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            // Reference Video 3-Button Action Capsule Row: Shuffle | Volume | Repeat
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (playerState.shuffleEnabled) glass.accent.copy(alpha = 0.24f) else glass.glassSurfaceStrong.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(
                        0.75.dp,
                        if (playerState.shuffleEnabled) glass.accentBright.copy(alpha = 0.6f) else glass.glassBorder.copy(alpha = 0.36f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onToggleShuffle)
                        .testTag("player_shuffle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Shuffle,
                            contentDescription = stringResource(R.string.cd_shuffle),
                            tint = if (playerState.shuffleEnabled) glass.accentBright else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    color = glass.glassSurfaceStrong.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.75.dp, glass.glassBorder.copy(alpha = 0.36f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            currentVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: currentVol
                            if (currentVol > 0) lastNonZeroVol = currentVol
                            showVolumeSheet = true
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (currentVol == 0) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Audio Output & Volume",
                            tint = if (currentVol == 0) Color(0xFFFB7185) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    color = if (playerState.repeatMode != RepeatMode.OFF) glass.accent.copy(alpha = 0.24f) else glass.glassSurfaceStrong.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(
                        0.75.dp,
                        if (playerState.repeatMode != RepeatMode.OFF) glass.accentBright.copy(alpha = 0.6f) else glass.glassBorder.copy(alpha = 0.36f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onCycleRepeat)
                        .testTag("player_repeat_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playerState.repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                            contentDescription = stringResource(R.string.cd_repeat),
                            tint = if (playerState.repeatMode != RepeatMode.OFF) glass.accentBright else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 2027 Glowing Frosted Pill Bottom Dock: Lyrics | Queue | EQ | Sleep | More
            LiquidGlassCard(
                shape = RoundedCornerShape(26.dp),
                strong = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .shadow(
                        elevation = 18.dp,
                        shape = RoundedCornerShape(26.dp),
                        ambientColor = glass.accent,
                        spotColor = glass.accentBright
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                glass.accentBright.copy(alpha = 0.55f),
                                Color.White.copy(alpha = 0.22f),
                                Color(0xFF34D399).copy(alpha = 0.42f)
                            )
                        ),
                        shape = RoundedCornerShape(26.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    PlayerDockItem(
                        icon = Icons.Filled.Lyrics,
                        label = stringResource(R.string.tab_lyrics),
                        selected = activePane == PlayerPane.LYRICS,
                        onClick = { activePane = if (activePane == PlayerPane.LYRICS) PlayerPane.MAIN else PlayerPane.LYRICS },
                        tag = "dock_lyrics"
                    )
                    PlayerDockItem(
                        icon = Icons.AutoMirrored.Filled.QueueMusic,
                        label = stringResource(R.string.tab_up_next),
                        selected = activePane == PlayerPane.QUEUE,
                        onClick = { activePane = if (activePane == PlayerPane.QUEUE) PlayerPane.MAIN else PlayerPane.QUEUE },
                        tag = "dock_queue"
                    )
                    PlayerDockItem(
                        icon = Icons.Filled.GraphicEq,
                        label = "EQ",
                        selected = prefs.eqEnabled,
                        onClick = onOpenEqualizer,
                        tag = "dock_eq"
                    )
                    PlayerDockItem(
                        icon = Icons.Filled.Timer,
                        label = playerState.sleepTimerRemainingSec?.let { "${it / 60}m" }
                            ?: if (playerState.sleepAtEndOfTrack) "End" else "Sleep",
                        selected = playerState.sleepTimerRemainingSec != null || playerState.sleepAtEndOfTrack,
                        onClick = { showSleepSheet = true },
                        tag = "dock_sleep"
                    )
                    PlayerDockItem(
                        icon = Icons.Filled.MoreHoriz,
                        label = "More",
                        selected = false,
                        onClick = { onOpenMoreSheet(track) },
                        tag = "dock_more"
                    )
                }
            }
        }
    }

    if (showSignalPathSheet) {
        SignalPathModalSheet(
            sourceClient = playerState.streamSourceClient,
            activeStream = playerState.activeStreamFormat,
            bufferLabel = playerState.activeBufferPreset.label,
            prefs = prefs,
            onOpenDiagnostics = {
                showSignalPathSheet = false
                onOpenDiagnostics()
            },
            onDismiss = { showSignalPathSheet = false }
        )
    }

    if (showSleepSheet) {
        SleepSpeedModalSheet(
            sleepTimerRemainingSec = playerState.sleepTimerRemainingSec,
            sleepAtEndOfTrack = playerState.sleepAtEndOfTrack,
            playbackSpeed = playerState.playbackSpeed,
            onSetSleepTimer = onSetSleepTimer,
            onSetPlaybackSpeed = onSetPlaybackSpeed,
            onDismiss = { showSleepSheet = false }
        )
    }

    if (showVolumeSheet) {
        val volPercent = ((currentVol.toFloat() / maxMusicVol.toFloat()) * 100f).toInt().coerceIn(0, 100)
        LiquidGlassDialog(onDismiss = { showVolumeSheet = false }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (currentVol == 0) Color(0xFFFB7185).copy(alpha = 0.22f) else glass.accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (currentVol == 0) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = if (currentVol == 0) Color(0xFFFB7185) else glass.accentBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Media Volume • $volPercent%",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text("Live device audio output", style = MaterialTheme.typography.labelSmall, color = Color(0xFFBAE6FD))
                }
            }
            Slider(
                value = currentVol.toFloat(),
                onValueChange = { raw ->
                    val target = raw.toInt().coerceIn(0, maxMusicVol)
                    currentVol = target
                    if (target > 0) lastNonZeroVol = target
                    audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                },
                valueRange = 0f..maxMusicVol.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = glass.accentBright,
                    inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, glass.accentBright.copy(alpha = 0.42f)),
                    modifier = Modifier.springClickable {
                        val next = if (currentVol > 0) {
                            lastNonZeroVol = currentVol
                            0
                        } else {
                            lastNonZeroVol.coerceIn(1, maxMusicVol)
                        }
                        currentVol = next
                        audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                    }
                ) {
                    Text(
                        if (currentVol == 0) "Unmute" else "Mute",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (currentVol == 0) Color(0xFFFB7185) else glass.accentBright,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, glass.accentBright.copy(alpha = 0.40f)),
                        modifier = Modifier.springClickable {
                            val next = (currentVol - 1).coerceAtLeast(0)
                            currentVol = next
                            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                        }
                    ) {
                        Text("−", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White, modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp))
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, glass.accentBright.copy(alpha = 0.40f)),
                        modifier = Modifier.springClickable {
                            val next = (currentVol + 1).coerceAtMost(maxMusicVol)
                            currentVol = next
                            if (next > 0) lastNonZeroVol = next
                            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                        }
                    ) {
                        Text("+", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White, modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp))
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = glass.accentBright,
                    modifier = Modifier.springClickable { showVolumeSheet = false }
                ) {
                    Text("Done", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color(0xFF021626), modifier = Modifier.padding(horizontal = 24.dp, vertical = 9.dp))
                }
            }
        }
    }

    if (showVideoQualitySheet) {
        LiquidGlassDialog(onDismiss = { showVideoQualitySheet = false }) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(glass.accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.HighQuality, contentDescription = null, tint = glass.accentBright)
                }
                Column {
                    Text("Video Quality", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                    Text("Switches seamlessly at current timestamp", style = MaterialTheme.typography.labelSmall, color = Color(0xFFBAE6FD))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                VideoQuality.entries.forEach { q ->
                    val selected = q == prefs.videoQuality
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) glass.accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f))
                            .border(1.dp, if (selected) glass.accentBright.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                            .springClickable {
                                showVideoQualitySheet = false
                                onVideoQualityChange(q)
                                Toast.makeText(context, "Switching video quality to ${q.label}…", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = q.label,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                            color = if (selected) Color.White else Color(0xFFE0F2FE)
                        )
                        if (selected) {
                            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = glass.accentBright, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                androidx.compose.material3.TextButton(onClick = { showVideoQualitySheet = false }) {
                    Text("Close", color = glass.accentBright, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDownloadMenu) {
        LiquidGlassDialog(onDismiss = { showDownloadMenu = false }) {
            Text("Manage Offline Copy", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
            Text("\"${track.title}\" is saved offline on your device. Remove it to free space?", color = Color(0xFFCFE8FF))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                androidx.compose.material3.TextButton(onClick = { showDownloadMenu = false }) {
                    Text("Keep", color = glass.accentBright, fontWeight = FontWeight.Bold)
                }
                androidx.compose.material3.Button(
                    onClick = {
                        onDeleteDownloadClick?.invoke(track)
                        showDownloadMenu = false
                    },
                    shape = RoundedCornerShape(50),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFFFB7185))
                ) {
                    Text("Delete", color = Color(0xFF28060D), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun PlayerDockItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    val glass = LocalSkyWaveGlass.current
    val haptics = LocalHapticFeedback.current
    val pillBg by animateColorAsState(
        targetValue = if (selected) glass.accent.copy(alpha = 0.22f) else Color.Transparent,
        label = "dock_pill_bg"
    )
    val tint by animateColorAsState(
        targetValue = if (selected) glass.accentBright else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "dock_tint"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dock_scale"
    )

    Column(
        modifier = Modifier
            .defaultMinSize(minWidth = 54.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .background(pillBg)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(tag)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = tint,
            maxLines = 1
        )
    }
}
