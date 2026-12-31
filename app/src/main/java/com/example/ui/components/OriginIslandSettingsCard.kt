package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.formatDurationMs
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSkyWaveGlass
import com.example.vivo.OriginIslandManager
import com.example.vivo.VivoOriginHelper

/**
 * Interactive Vivo Origin Island / Live Capsule Settings Card shown inside
 * Settings -> Appearance on all Android phones, featuring a live OS detection badge,
 * DataStore-backed toggles, and a tap-to-expand Collapsed Capsule <-> Expanded Island preview.
 */
@Composable
fun OriginIslandSettingsCard(
    enabled: Boolean,
    showWaveform: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onShowWaveformChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    val deviceInfo = remember { VivoOriginHelper.getDeviceOriginInfo() }
    val liveSnapshot by OriginIslandManager.snapshot.collectAsStateWithLifecycle()
    var previewExpanded by remember { mutableStateOf(false) }

    val previewTitle = if (liveSnapshot.isActive && liveSnapshot.title.isNotBlank()) {
        liveSnapshot.title
    } else "SkyWave Midnight Flow"
    val previewArtist = if (liveSnapshot.isActive && liveSnapshot.artist.isNotBlank()) {
        liveSnapshot.artist
    } else "Live Capsule Preview"
    val previewArt = if (liveSnapshot.isActive) liveSnapshot.artworkUrl else ""
    val previewPlaying = if (liveSnapshot.isActive) liveSnapshot.isPlaying else true
    val previewProgress = if (liveSnapshot.isActive) liveSnapshot.progressFraction else 0.42f
    val previewPosMs = if (liveSnapshot.isActive) liveSnapshot.positionMs else 86_000L
    val previewDurMs = if (liveSnapshot.isActive && liveSnapshot.durationMs > 0L) liveSnapshot.durationMs else 204_000L

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = Spring.DampingRatioLowBouncy)),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(glass.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Waves,
                        contentDescription = null,
                        tint = glass.accentBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.origin_island_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.origin_island_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF031926),
                        checkedTrackColor = glass.accentBright
                    ),
                    modifier = Modifier.testTag("switch_origin_island")
                )
            }

            // Live device / OriginOS detection pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (deviceInfo.isOriginOs) Color(0xFF22C55E).copy(alpha = 0.16f)
                    else glass.accent.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (deviceInfo.isOriginOs) Color(0xFF22C55E).copy(alpha = 0.45f)
                        else glass.accentBright.copy(alpha = 0.35f)
                    )
                ) {
                    Text(
                        text = if (deviceInfo.isOriginOs) {
                            "${deviceInfo.osDisplayLabel} • Native Capsule"
                        } else {
                            "${deviceInfo.osDisplayLabel} • Preview Active"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (deviceInfo.isOriginOs) Color(0xFF4ADE80) else glass.accentBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (previewExpanded) "Tap to collapse" else "Tap to expand",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Interactive Liquid Glass Origin Island Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF020617), Color(0xFF071A2E))
                        )
                    )
                    .border(1.dp, glass.accent.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                    .clickable { previewExpanded = !previewExpanded }
                    .testTag("origin_island_preview")
                    .padding(vertical = 14.dp, horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = previewExpanded,
                    transitionSpec = {
                        (scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy)) + fadeIn()) togetherWith
                            (scaleOut(spring(stiffness = Spring.StiffnessMedium)) + fadeOut())
                    },
                    label = "island_preview_morph"
                ) { expanded ->
                    if (!expanded) {
                        // Collapsed Origin Island Capsule
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF040B14))
                                .border(
                                    1.2.dp,
                                    Brush.horizontalGradient(
                                        listOf(glass.accent.copy(alpha = 0.65f), glass.accentBright.copy(alpha = 0.35f))
                                    ),
                                    RoundedCornerShape(50)
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ArtworkImage(
                                url = previewArt,
                                contentDescription = stringResource(R.string.cd_album_art),
                                modifier = Modifier.size(28.dp),
                                shape = CircleShape
                            )
                            Text(
                                text = previewTitle,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (enabled && showWaveform) {
                                EqualizerBarsIndicator(
                                    isPlaying = previewPlaying,
                                    color = glass.accentBright,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else {
                        // Expanded Origin Island Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF040C17))
                                .border(
                                    1.2.dp,
                                    Brush.linearGradient(
                                        listOf(
                                            glass.accentBright.copy(alpha = 0.65f),
                                            glass.accent.copy(alpha = 0.25f)
                                        )
                                    ),
                                    RoundedCornerShape(24.dp)
                                )
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ArtworkImage(
                                    url = previewArt,
                                    contentDescription = stringResource(R.string.cd_album_art),
                                    modifier = Modifier.size(48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = previewTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = previewArtist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (enabled && showWaveform) {
                                    EqualizerBarsIndicator(
                                        isPlaying = previewPlaying,
                                        color = glass.accentBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.16f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(previewProgress)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Brush.horizontalGradient(listOf(glass.accent, glass.accentBright)))
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = formatDurationMs(previewPosMs),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                    Text(
                                        text = formatDurationMs(previewDurMs),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipPrevious,
                                    contentDescription = stringResource(R.string.cd_previous),
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(22.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(glass.accentBright),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (previewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = stringResource(R.string.cd_play),
                                        tint = Color(0xFF031926),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = stringResource(R.string.cd_next),
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = glass.glassBorder.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Capsule Waveform",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Animate equalizer bars in capsule while playing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showWaveform && enabled,
                    enabled = enabled,
                    onCheckedChange = onShowWaveformChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF031926),
                        checkedTrackColor = glass.accentBright
                    ),
                    modifier = Modifier.testTag("switch_island_waveform")
                )
            }
        }
    }
}
