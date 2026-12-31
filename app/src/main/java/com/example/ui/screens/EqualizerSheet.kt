package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BUILT_IN_EQ_PRESETS
import com.example.model.EQ_FREQUENCIES_15
import com.example.model.EqPreset
import com.example.model.PlayerPreferences
import com.example.model.StreamFormat
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SkyWaveBackdrop
import com.example.ui.theme.LocalSkyWaveGlass

@Composable
fun EqualizerScreen(
    prefs: PlayerPreferences,
    activeStream: StreamFormat?,
    sourceClient: String,
    onBack: () -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassChange: (Float) -> Unit,
    onVirtualizerChange: (Float) -> Unit,
    onLoudnessBoostChange: (Float) -> Unit = {},
    onCrossfadeChange: (Int) -> Unit,
    onGaplessChange: (Boolean) -> Unit,
    onNormalizeChange: (Boolean) -> Unit
) {
    BackHandler { onBack() }
    val glass = LocalSkyWaveGlass.current

    SkyWaveBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("eq_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = glass.accent)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.equalizer_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = prefs.eqEnabled,
                    onCheckedChange = onToggleEq,
                    colors = SwitchDefaults.colors(checkedTrackColor = glass.accent),
                    modifier = Modifier.padding(end = 8.dp).testTag("eq_master_switch")
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Live Audio Pipeline Card
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "AUDIO PIPELINE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = glass.accent
                            )
                            Text(
                                text = activeStream?.qualityBadge ?: "Waiting for playback stream",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = buildString {
                                    append(sourceClient.ifBlank { "YouTube Music InnerTube" })
                                    if (activeStream != null) {
                                        append(" • ${activeStream.sampleRate / 1000} kHz • ${activeStream.mimeType}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 15-Band Smooth Sky Blue Curve Visualization
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("15-Band Parametric Curve", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (prefs.eqEnabled) "ACTIVE" else "BYPASSED",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (prefs.eqEnabled) glass.accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            EqCurveCanvas(
                                bands = prefs.eqBands15,
                                enabled = prefs.eqEnabled,
                                accent = glass.accent,
                                accentBright = glass.accentBright,
                                modifier = Modifier.fillMaxWidth().height(128.dp)
                            )
                        }
                    }
                }

                // AutoEQ & Studio Presets
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "AutoEQ & Studio Presets",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(BUILT_IN_EQ_PRESETS, key = { it.id }) { preset ->
                                GlassFilterChip(
                                    label = preset.name,
                                    selected = prefs.activeEqPresetId == preset.id && prefs.eqEnabled,
                                    onClick = { onSelectPreset(preset) },
                                    modifier = Modifier.testTag("eq_preset_${preset.id}")
                                )
                            }
                        }
                    }
                }

                // Bass Boost & Spatial Virtualizer
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Spatial & Low-End", style = MaterialTheme.typography.titleMedium)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Audio Amplifier (Loudness Boost)", style = MaterialTheme.typography.bodySmall)
                                Text("+${String.format("%.1f", prefs.loudnessBoost * 9f)} dB", style = MaterialTheme.typography.labelMedium, color = glass.accent)
                            }
                            Slider(
                                value = prefs.loudnessBoost,
                                onValueChange = onLoudnessBoostChange,
                                colors = SliderDefaults.colors(thumbColor = glass.accent, activeTrackColor = glass.accent)
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Bass Boost", style = MaterialTheme.typography.bodySmall)
                                Text("${(prefs.bassBoost * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = glass.accent)
                            }
                            Slider(
                                value = prefs.bassBoost,
                                onValueChange = onBassChange,
                                colors = SliderDefaults.colors(thumbColor = glass.accent, activeTrackColor = glass.accent)
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Sky Spatial Virtualizer", style = MaterialTheme.typography.bodySmall)
                                Text("${(prefs.virtualizer * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = glass.accent)
                            }
                            Slider(
                                value = prefs.virtualizer,
                                onValueChange = onVirtualizerChange,
                                colors = SliderDefaults.colors(thumbColor = glass.accent, activeTrackColor = glass.accent)
                            )
                        }
                    }
                }

                // Automix & Playback FX
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Automix & Transitions", style = MaterialTheme.typography.titleMedium)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Crossfade Duration", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    if (prefs.crossfadeSeconds == 0) "Off" else "${prefs.crossfadeSeconds}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.accent
                                )
                            }
                            Slider(
                                value = prefs.crossfadeSeconds.toFloat(),
                                onValueChange = { onCrossfadeChange(it.toInt()) },
                                valueRange = 0f..12f,
                                steps = 11,
                                colors = SliderDefaults.colors(thumbColor = glass.accent, activeTrackColor = glass.accent)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Gapless Playback", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = prefs.gaplessPlayback,
                                    onCheckedChange = onGaplessChange,
                                    colors = SwitchDefaults.colors(checkedTrackColor = glass.accent)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Volume Normalization", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = prefs.normalizeVolume,
                                    onCheckedChange = onNormalizeChange,
                                    colors = SwitchDefaults.colors(checkedTrackColor = glass.accent)
                                )
                            }
                        }
                    }
                }

                // 15-Band Sliders
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Fine 15-Band Adjustment", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            EQ_FREQUENCIES_15.forEachIndexed { idx, freq ->
                                val db = prefs.eqBands15.getOrElse(idx) { 0f }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${freq}Hz",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(44.dp)
                                    )
                                    Slider(
                                        value = db,
                                        onValueChange = { onBandChange(idx, it) },
                                        valueRange = -12f..12f,
                                        modifier = Modifier.weight(1f).height(34.dp),
                                        colors = SliderDefaults.colors(
                                            thumbColor = if (prefs.eqEnabled) glass.accent else Color.Gray,
                                            activeTrackColor = if (prefs.eqEnabled) glass.accent else Color.Gray
                                        )
                                    )
                                    Text(
                                        text = String.format("%+.1f", db),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.accent,
                                        modifier = Modifier.width(38.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(32.dp)) }
            }
        }
    }
}

@Composable
private fun EqCurveCanvas(
    bands: List<Float>,
    enabled: Boolean,
    accent: Color,
    accentBright: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val lineColor = if (enabled) accent else Color.Gray.copy(alpha = 0.5f)
        val gridColor = Color.White.copy(alpha = 0.08f)

        // Subtle horizontal dB gridlines
        listOf(0.15f, 0.5f, 0.85f).forEach { frac ->
            drawLine(
                color = gridColor,
                start = Offset(0f, size.height * frac),
                end = Offset(size.width, size.height * frac),
                strokeWidth = 1.5f
            )
        }

        if (bands.isEmpty()) return@Canvas
        val stepX = size.width / (bands.size - 1).coerceAtLeast(1)
        val path = Path()
        val fillPath = Path()
        bands.forEachIndexed { i, db ->
            val x = i * stepX
            val norm = (db / 12f).coerceIn(-1f, 1f)
            val y = midY - (norm * (size.height * 0.42f))
            if (i == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                val prevX = (i - 1) * stepX
                val prevNorm = (bands[i - 1] / 12f).coerceIn(-1f, 1f)
                val prevY = midY - (prevNorm * (size.height * 0.42f))
                val cx = (prevX + x) / 2f
                path.cubicTo(cx, prevY, cx, y, x, y)
                fillPath.cubicTo(cx, prevY, cx, y, x, y)
            }
            if (i == bands.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.34f), Color.Transparent)
            )
        )
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(listOf(lineColor, if (enabled) accentBright else lineColor)),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
        bands.forEachIndexed { i, db ->
            val x = i * stepX
            val norm = (db / 12f).coerceIn(-1f, 1f)
            val y = midY - (norm * (size.height * 0.42f))
            drawCircle(color = accentBright.copy(alpha = if (enabled) 0.9f else 0.4f), radius = 4.5f, center = Offset(x, y))
        }
    }
}
