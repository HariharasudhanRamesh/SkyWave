package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PlaybackMode
import com.example.model.PlayerPreferences
import com.example.model.StreamFormat
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSkyWaveGlass
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

/**
 * LastWave v5.5.0 tactile Song / Video segmented toggle with a real spring-sliding glowing thumb.
 */
@Composable
fun SlidingModeToggle(
    selectedMode: PlaybackMode,
    onSelectMode: (PlaybackMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    val haptics = LocalHapticFeedback.current
    val width = 186.dp
    val height = 42.dp
    val padding = 4.dp
    val halfWidth = (width - padding * 2) / 2
    val thumbOffset by animateDpAsState(
        targetValue = if (selectedMode == PlaybackMode.AUDIO) 0.dp else halfWidth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "mode_thumb_x"
    )

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(glass.glassSurfaceStrong)
            .border(1.dp, glass.glassBorder, RoundedCornerShape(50))
            .padding(padding)
    ) {
        // Sliding glowing Sky Blue thumb
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(halfWidth)
                .fillMaxHeight()
                .shadow(10.dp, RoundedCornerShape(50), ambientColor = glass.accent, spotColor = glass.accent)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(glass.accentBright, glass.accent)))
        )

        Row(modifier = Modifier.fillMaxSize()) {
            listOf(
                PlaybackMode.AUDIO to R.string.mode_song,
                PlaybackMode.VIDEO to R.string.mode_video
            ).forEach { (mode, labelRes) ->
                val selected = selectedMode == mode
                val tint = if (selected) Color(0xFF031926) else MaterialTheme.colorScheme.onSurface
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMode(mode)
                        }
                        .testTag("player_mode_${mode.name.lowercase(Locale.ROOT)}"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (mode == PlaybackMode.AUDIO) Icons.Filled.MusicNote else Icons.Filled.Videocam,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Animated ambient Sky Blue radial glow aura pulsing softly behind the active artwork card.
 */
@Composable
fun AmbientArtworkGlow(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    val pulseTransition = rememberInfiniteTransition(label = "ambient_aura")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = AnimRepeatMode.Reverse
        ),
        label = "aura_scale"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (isPlaying) 0.42f else 0.16f,
        animationSpec = tween(700),
        label = "aura_alpha"
    )

    Canvas(modifier = modifier) {
        val radius = (size.minDimension / 2f) * (if (isPlaying) pulseScale else 0.92f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    glass.accentBright.copy(alpha = glowAlpha),
                    glass.accent.copy(alpha = glowAlpha * 0.48f),
                    Color.Transparent
                ),
                center = center,
                radius = radius.coerceAtLeast(10f)
            ),
            radius = radius.coerceAtLeast(10f),
            center = center
        )
    }
}

/**
 * Squiggly / Wavy glowing Canvas seekbar matching LastWave v5.5.0.
 * Smoothly animates while playing, flattens when paused or dragging, and supports tap + drag scrubbing.
 */
@Composable
fun SquigglySeekbar(
    progress: Float,
    isPlaying: Boolean,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress) }
    val activeFraction = if (isDragging) dragFraction else progress.coerceIn(0f, 1f)

    val phaseTransition = rememberInfiniteTransition(label = "squiggly_phase")
    val phase by phaseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(1900, easing = LinearEasing)),
        label = "wave_phase"
    )
    val amplitude by animateFloatAsState(
        targetValue = if (isPlaying && !isDragging) 1f else 0f,
        animationSpec = tween(320),
        label = "wave_amp"
    )
    val thumbRadiusDp by animateDpAsState(
        targetValue = if (isDragging) 9.dp else 7.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "thumb_size"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onSeekCommit(f)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragFraction = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onSeekPreview(dragFraction)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onSeekPreview(dragFraction)
                    },
                    onDragEnd = {
                        isDragging = false
                        onSeekCommit(dragFraction)
                    },
                    onDragCancel = {
                        isDragging = false
                        onSeekCommit(progress)
                    }
                )
            }
            .testTag("player_seek_slider"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
            val midY = size.height / 2f
            val totalW = size.width
            val activeW = totalW * activeFraction
            val waveHeightPx = 4.2.dp.toPx() * amplitude
            val waveFreq = 0.085f

            // Inactive background track
            drawLine(
                color = glass.accent.copy(alpha = 0.22f),
                start = Offset(activeW, midY),
                end = Offset(totalW, midY),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Active glowing squiggly path
            if (activeW > 1f) {
                val path = Path()
                path.moveTo(0f, midY + sin(phase) * waveHeightPx)
                val step = 5f
                var x = step
                while (x <= activeW) {
                    val y = midY + sin(x * waveFreq + phase) * waveHeightPx
                    path.lineTo(x, y)
                    x += step
                }
                path.lineTo(activeW, midY)

                // Soft glow under active wave
                drawPath(
                    path = path,
                    color = glass.accent.copy(alpha = 0.26f),
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(glass.accent, glass.accentBright)),
                    style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Glowing thumb
            val thumbCenter = Offset(activeW, midY)
            drawCircle(
                color = glass.accentBright.copy(alpha = 0.34f),
                radius = (thumbRadiusDp + 5.dp).toPx(),
                center = thumbCenter
            )
            drawCircle(
                color = glass.accentBright,
                radius = thumbRadiusDp.toPx(),
                center = thumbCenter
            )
        }
    }
}

/**
 * Tactile Play/Pause button that morphs smoothly between rounded squircle (playing) and circle (paused).
 */
@Composable
fun MorphingPlayPauseButton(
    isPlaying: Boolean,
    isBusy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    val haptics = LocalHapticFeedback.current
    val cornerRadius by animateDpAsState(
        targetValue = if (isPlaying) 22.dp else 36.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "play_morph_corner"
    )
    val buttonWidth by animateDpAsState(
        targetValue = if (isPlaying) 82.dp else 72.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "play_morph_width"
    )
    val shape = RoundedCornerShape(cornerRadius.coerceAtLeast(0.dp))

    Box(
        modifier = modifier
            .width(buttonWidth)
            .height(72.dp)
            .shadow(
                elevation = if (isPlaying) 24.dp else 14.dp,
                shape = shape,
                ambientColor = glass.accent,
                spotColor = glass.accentBright
            )
            .clip(shape)
            .background(Brush.linearGradient(listOf(glass.accentBright, glass.accent)))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("player_play_pause_button"),
        contentAlignment = Alignment.Center
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                color = Color(0xFF031926),
                strokeWidth = 3.dp,
                modifier = Modifier.size(28.dp)
            )
        } else {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                tint = Color(0xFF031926),
                modifier = Modifier.size(38.dp)
            )
        }
    }
}

@Composable
fun SignalPathModalSheet(
    sourceClient: String,
    activeStream: StreamFormat?,
    bufferLabel: String,
    prefs: PlayerPreferences,
    onOpenDiagnostics: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    LiquidGlassModalSheet(onDismiss = onDismiss) {
        Text(
            text = "Bit-Perfect Signal Path",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            modifier = Modifier.padding(bottom = 12.dp)
        )
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TelemetryRow("Source", sourceClient.ifBlank { "Multi-Source" })
                TelemetryRow("Codec / Bitrate", activeStream?.qualityBadge ?: "Resolving…")
                TelemetryRow("Protocol", if (activeStream?.isHls == true) "HLS (.m3u8)" else activeStream?.mimeType ?: "—")
                TelemetryRow("Sample Rate", "${(activeStream?.sampleRate ?: 48000) / 1000.0} kHz")
                TelemetryRow("Buffer", bufferLabel)
                TelemetryRow(
                    "DSP Pipeline",
                    when {
                        prefs.bitPerfectEnabled -> "Bypassed (Bit-Perfect)"
                        prefs.eqEnabled -> "15-Band EQ Active"
                        else -> "Direct"
                    }
                )
                TelemetryRow("DAC Output", prefs.dacDriverMode.label)
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                onDismiss()
                onOpenDiagnostics()
            },
            colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.Filled.BugReport, contentDescription = null, tint = Color(0xFF031926), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Open Stream Diagnostics Log", color = Color(0xFF031926), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TelemetryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
            color = LocalSkyWaveGlass.current.accentBright,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepSpeedModalSheet(
    sleepTimerRemainingSec: Long?,
    sleepAtEndOfTrack: Boolean,
    playbackSpeed: Float,
    onSetSleepTimer: (Int?) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    LiquidGlassModalSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sleep Timer & Speed",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
            )
            TextButton(onClick = onDismiss) { Text("Done", color = glass.accent) }
        }
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Sleep Timer", style = MaterialTheme.typography.labelLarge, color = glass.accent)
                val presets = listOf(
                    null to "Off",
                    15 to "15m",
                    30 to "30m",
                    45 to "45m",
                    60 to "60m",
                    -1 to "End of Track"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { (mins, label) ->
                        val active = when (mins) {
                            null -> sleepTimerRemainingSec == null && !sleepAtEndOfTrack
                            -1 -> sleepAtEndOfTrack
                            else -> sleepTimerRemainingSec != null && (sleepTimerRemainingSec / 60) in (mins - 1)..mins
                        }
                        Surface(
                            onClick = { onSetSleepTimer(mins) },
                            shape = RoundedCornerShape(50),
                            color = if (active) glass.accent else glass.glassSurfaceStrong,
                            border = BorderStroke(1.dp, if (active) glass.accentBright else glass.glassBorder)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color(0xFF031926) else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.45f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Playback Speed", style = MaterialTheme.typography.labelLarge, color = glass.accent)
                    Text(
                        text = String.format(Locale.US, "%.2fx", playbackSpeed),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily)
                    )
                }
                Slider(
                    value = playbackSpeed,
                    onValueChange = onSetPlaybackSpeed,
                    valueRange = 0.5f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = glass.accentBright,
                        activeTrackColor = glass.accent
                    )
                )
            }
        }
    }
}
