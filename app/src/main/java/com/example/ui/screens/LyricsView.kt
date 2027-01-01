package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LyricLine
import com.example.model.LyricsAnimationStyle
import com.example.model.LyricsData
import com.example.model.TrackItem
import com.example.ui.components.ArtworkImage
import com.example.ui.theme.LocalSkyWaveGlass

@Composable
fun LyricsView(
    track: TrackItem,
    lyrics: LyricsData?,
    isLoading: Boolean,
    positionMs: Long,
    syncOffsetMs: Long,
    fontScale: Float,
    onSeekTo: (Long) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onOffsetChange: (Long) -> Unit,
    animationStyle: LyricsAnimationStyle = LyricsAnimationStyle.WAVE,
    karaokeWordSync: Boolean = true,
    blurInactiveLyrics: Boolean = true,
    showRomanization: Boolean = true,
    showTranslation: Boolean = true,
    contributeLyricsEnabled: Boolean = false,
    onCycleStyle: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    val context = LocalContext.current
    var quoteToShare by remember { mutableStateOf<String?>(null) }

    val haloTransition = rememberInfiniteTransition(label = "halo_glow")
    val haloAlpha by haloTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "halo_a"
    )

    Column(modifier = modifier.fillMaxSize()) {
        // Lyrics Toolbar (Source badge, style chip, sync offset nudge, font size)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = glass.accent.copy(alpha = 0.18f),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = when {
                        lyrics?.isSynced == true -> "${lyrics.source} • SYNCED"
                        lyrics != null -> "${lyrics.source} • PLAIN"
                        else -> "LRCLIB"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = glass.accentBright,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            if (onCycleStyle != null) {
                Spacer(Modifier.width(6.dp))
                Surface(
                    onClick = onCycleStyle,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("lyrics_style_chip")
                ) {
                    Text(
                        text = animationStyle.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (lyrics?.isSynced == true) {
                TextButton(onClick = { onOffsetChange(syncOffsetMs - 250L) }) {
                    Text("-0.25s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = "${if (syncOffsetMs >= 0) "+" else ""}${syncOffsetMs / 1000f}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.accent
                )
                TextButton(onClick = { onOffsetChange(syncOffsetMs + 250L) }) {
                    Text("+0.25s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = { onFontScaleChange((fontScale - 0.1f).coerceAtLeast(0.8f)) }) {
                Icon(Icons.Filled.TextDecrease, contentDescription = "Smaller lyrics", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { onFontScaleChange((fontScale + 0.1f).coerceAtMost(1.4f)) }) {
                Icon(Icons.Filled.TextIncrease, contentDescription = "Larger lyrics", modifier = Modifier.size(18.dp))
            }
        }

        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = glass.accent)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Fetching synced lyrics…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            lyrics == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Lyrics, contentDescription = null, tint = glass.accent, modifier = Modifier.size(40.dp))
                        Text(
                            "No lyrics found for this track",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Synced lyrics are fetched live from LRCLIB",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (contributeLyricsEnabled) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                onClick = {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Lyrics contribution request for ${track.title} by ${track.artist}")
                                    }
                                    context.startActivity(Intent.createChooser(send, "Contribute Lyrics"))
                                },
                                color = glass.accent.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.EditNote, contentDescription = null, tint = glass.accentBright, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Contribute Lyrics", style = MaterialTheme.typography.labelMedium, color = glass.accentBright)
                                }
                            }
                        }
                    }
                }
            }

            lyrics.isSynced -> {
                val adjustedPos = positionMs + syncOffsetMs
                val activeIndex = remember(adjustedPos, lyrics.syncedLines) {
                    val idx = lyrics.syncedLines.indexOfLast { it.timeMs <= adjustedPos }
                    if (idx < 0) 0 else idx
                }
                val listState = rememberLazyListState()
                LaunchedEffect(activeIndex) {
                    if (activeIndex >= 0 && activeIndex < lyrics.syncedLines.size) {
                        listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    itemsIndexed(lyrics.syncedLines) { idx, line ->
                        val isActive = idx == activeIndex
                        val distance = kotlin.math.abs(idx - activeIndex)
                        val targetAlpha = when {
                            isActive -> 1f
                            distance == 1 -> 0.58f
                            else -> 0.30f
                        }
                        val animAlpha by animateFloatAsState(targetAlpha, label = "lyric_alpha")
                        val targetScale = when {
                            isActive && animationStyle == LyricsAnimationStyle.WAVE -> 1.05f
                            isActive -> 1.02f
                            else -> 0.96f
                        }
                        val animScale by animateFloatAsState(targetScale, label = "lyric_scale")
                        val textColor by animateColorAsState(
                            if (isActive) glass.accentBright else MaterialTheme.colorScheme.onSurface,
                            label = "lyric_color"
                        )
                        val shouldBlur = !isActive && blurInactiveLyrics && glass.gpuBlurEnabled && distance >= 2
                        val nextLineTimeMs = lyrics.syncedLines.getOrNull(idx + 1)?.timeMs ?: (line.timeMs + 4000L)

                        val rowBg = if (isActive && animationStyle == LyricsAnimationStyle.HALO) {
                            Modifier.background(
                                Brush.horizontalGradient(
                                    listOf(
                                        glass.accent.copy(alpha = haloAlpha),
                                        glass.accentBright.copy(alpha = haloAlpha * 0.45f),
                                        Color.Transparent
                                    )
                                ),
                                shape = RoundedCornerShape(16.dp)
                            )
                        } else Modifier

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .then(rowBg)
                                .clickable { onSeekTo(line.timeMs) }
                                .padding(vertical = 6.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .alpha(animAlpha)
                                    .scale(animScale)
                                    .then(if (shouldBlur) Modifier.blur(2.5.dp) else Modifier),
                                horizontalAlignment = if (animationStyle == LyricsAnimationStyle.CLASSIC) Alignment.CenterHorizontally else Alignment.Start
                            ) {
                                LyricLineText(
                                    line = line,
                                    isActive = isActive,
                                    adjustedPosMs = adjustedPos,
                                    nextLineTimeMs = nextLineTimeMs,
                                    karaokeWordSync = karaokeWordSync,
                                    activeColor = glass.accentBright,
                                    upcomingColor = if (isActive) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f) else textColor,
                                    fontSizeSp = 22f * fontScale,
                                    textAlign = if (animationStyle == LyricsAnimationStyle.CLASSIC) TextAlign.Center else TextAlign.Start
                                )
                                if (showRomanization && !line.romanized.isNullOrBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = line.romanized,
                                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                        color = glass.accent.copy(alpha = if (isActive) 0.9f else 0.55f)
                                    )
                                }
                                if (showTranslation && !line.translation.isNullOrBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = line.translation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isActive) 0.85f else 0.5f)
                                    )
                                }
                            }
                            if (isActive) {
                                IconButton(
                                    onClick = { quoteToShare = line.text },
                                    modifier = Modifier.testTag("share_lyric_quote_button")
                                ) {
                                    Icon(
                                        Icons.Filled.FormatQuote,
                                        contentDescription = "Share lyric quote card",
                                        tint = glass.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp)
                ) {
                    item {
                        Text(
                            text = lyrics.plainLyrics,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = (18f * fontScale).sp,
                                lineHeight = (28f * fontScale).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
        }
    }

    quoteToShare?.let { quote ->
        com.example.ui.components.LiquidGlassDialog(onDismiss = { quoteToShare = null }) {
            Text(
                "Share Lyric Card",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF0B2E4E), Color(0xFF061629))))
                    .border(1.dp, glass.accentBright.copy(alpha = 0.42f), RoundedCornerShape(22.dp))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "“$quote”",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ArtworkImage(
                            url = track.thumbnailUrl,
                            contentDescription = track.title,
                            modifier = Modifier.size(38.dp),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
                            Text(track.artist, style = MaterialTheme.typography.labelSmall, color = Color(0xFF7DD3FC), maxLines = 1)
                        }
                        Text(
                            "SkyWave",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFF38BDF8)
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                TextButton(onClick = { quoteToShare = null }) {
                    Text("Close", color = Color(0xFFBAE6FD), fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "“$quote”\n— ${track.title} by ${track.artist} (via SkyWave)"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Lyric Quote"))
                        quoteToShare = null
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accentBright)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = Color(0xFF031926), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share", color = Color(0xFF031926), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun LyricLineText(
    line: LyricLine,
    isActive: Boolean,
    adjustedPosMs: Long,
    nextLineTimeMs: Long,
    karaokeWordSync: Boolean,
    activeColor: Color,
    upcomingColor: Color,
    fontSizeSp: Float,
    textAlign: TextAlign
) {
    if (!isActive || !karaokeWordSync) {
        Text(
            text = line.text,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp + 8f).sp,
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold
            ),
            color = if (isActive) activeColor else upcomingColor,
            textAlign = textAlign
        )
        return
    }

    val annotated = if (line.words.isNotEmpty()) {
        buildAnnotatedString {
            line.words.forEachIndexed { i, w ->
                val sung = adjustedPosMs >= w.startMs
                withStyle(
                    SpanStyle(
                        color = if (sung) activeColor else upcomingColor,
                        fontWeight = if (sung) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                ) {
                    append(w.text)
                }
                if (i < line.words.lastIndex) append(" ")
            }
        }
    } else {
        // Smooth proportional karaoke sweep when exact word timestamps aren't bundled
        val tokens = line.text.split(" ")
        val spanMs = (nextLineTimeMs - line.timeMs).coerceAtLeast(800L)
        val frac = ((adjustedPosMs - line.timeMs).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)
        val activeWordCount = (frac * tokens.size).toInt().coerceIn(0, tokens.size)
        buildAnnotatedString {
            tokens.forEachIndexed { i, w ->
                val sung = i <= activeWordCount
                withStyle(
                    SpanStyle(
                        color = if (sung) activeColor else upcomingColor,
                        fontWeight = if (sung) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                ) {
                    append(w)
                }
                if (i < tokens.lastIndex) append(" ")
            }
        }
    }

    Text(
        text = annotated,
        style = MaterialTheme.typography.headlineSmall.copy(
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp + 8f).sp
        ),
        textAlign = textAlign
    )
}
