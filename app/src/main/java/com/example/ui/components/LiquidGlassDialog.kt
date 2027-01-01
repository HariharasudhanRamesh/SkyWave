package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalSkyWaveGlass
import kotlinx.coroutines.launch

/**
 * Broadcasts Android Picture-in-Picture state to the entire Compose hierarchy
 * so Video mode can render a pure YouTube-Premium-style full-bleed video window.
 */
val LocalIsInPip = compositionLocalOf { false }

/**
 * Universal Pure Sky Blue Liquid Glass Dialog with iridescent specular rim,
 * luminous top highlight sweep, and spring pop-in animation.
 */
@Composable
fun LiquidGlassDialog(
    onDismiss: () -> Unit,
    cornerRadius: Dp = 36.dp,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    val scaleAnim = remember { Animatable(0.86f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            alphaAnim.animateTo(1f, tween(180))
        }
    }

    val safeRadius = cornerRadius.coerceAtLeast(0.dp)
    val shape = RoundedCornerShape(safeRadius)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 20.dp)
                .graphicsLayer {
                    scaleX = scaleAnim.value.coerceAtLeast(0.5f)
                    scaleY = scaleAnim.value.coerceAtLeast(0.5f)
                    alpha = alphaAnim.value.coerceIn(0f, 1f)
                }
                .shadow(
                    elevation = 28.dp,
                    shape = shape,
                    ambientColor = Color(0xFF0EA5E9),
                    spotColor = Color(0xFF38BDF8)
                )
                .clip(shape)
                .background(
                    if (glass.isDark) {
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF1A4672).copy(alpha = 0.86f),
                                Color(0xFF081D36).copy(alpha = 0.90f),
                                Color(0xFF0E1736).copy(alpha = 0.94f)
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.94f),
                                Color(0xFFE0F2FE).copy(alpha = 0.88f),
                                Color(0xFFEDE9FE).copy(alpha = 0.90f)
                            )
                        )
                    }
                )
                .border(
                    width = 0.9.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = if (glass.isDark) 0.40f else 0.92f),
                            glass.accentBright.copy(alpha = if (glass.isDark) 0.36f else 0.42f),
                            Color.Transparent,
                            Color(0xFFA78BFA).copy(alpha = if (glass.isDark) 0.24f else 0.14f),
                            glass.accent.copy(alpha = 0.26f)
                        )
                    ),
                    shape = shape
                )
        ) {
            // Luminous inner top-edge glass shimmer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.6.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (glass.isDark) 0.72f else 0.95f),
                                glass.accentBright.copy(alpha = 0.55f),
                                Color.Transparent
                            )
                        )
                    )
            )
            CompositionLocalProvider(
                LocalContentColor provides if (glass.isDark) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}

/**
 * Tactile spring bounce click modifier for Pure Liquid Glass cards, pills, and buttons.
 */
fun Modifier.springClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    onClick: () -> Unit
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "spring_click_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interaction,
            indication = null,
            onClick = onClick
        )
}

/**
 * Custom Pure Liquid Glass animated Pull-to-Refresh indicator replacing the default spinner.
 * Renders a frosted Sky Blue glass orb with spinning gradient arc and bouncing equalizer wave bars.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkyWaveRefreshIndicator(
    isRefreshing: Boolean,
    state: PullToRefreshState,
    modifier: Modifier = Modifier
) {
    val glass = LocalSkyWaveGlass.current
    val pullFraction = state.distanceFraction.coerceIn(0f, 1.4f)
    val visible = isRefreshing || pullFraction > 0.05f
    if (!visible) return

    val targetScale = if (isRefreshing) 1f else pullFraction.coerceIn(0.45f, 1.08f)
    val springScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "refresh_spring_scale"
    )
    val infinite = rememberInfiniteTransition(label = "skywave_refresh_anim")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "refresh_spin"
    )
    val waveA by infinite.animateFloat(
        initialValue = 0.28f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse),
        label = "wave_a"
    )
    val waveB by infinite.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(460, easing = LinearEasing), RepeatMode.Reverse),
        label = "wave_b"
    )

    val offsetY = ((pullFraction * 58f).coerceIn(0f, 76f) + if (isRefreshing) 16f else 0f).dp

    Box(
        modifier = modifier
            .padding(top = offsetY)
            .graphicsLayer {
                scaleX = springScale
                scaleY = springScale
                alpha = if (isRefreshing) 1f else pullFraction.coerceIn(0f, 1f)
            }
            .size(50.dp)
            .shadow(16.dp, CircleShape, ambientColor = glass.accent, spotColor = glass.accentBright)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF143C66).copy(alpha = 0.88f),
                        Color(0xFF061B33).copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = 1.3.dp,
                brush = Brush.sweepGradient(
                    listOf(Color.White.copy(alpha = 0.8f), glass.accentBright, Color(0xFFA78BFA), glass.accent, Color.White.copy(alpha = 0.8f))
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(38.dp)) {
            val stroke = 3.dp.toPx()
            // Spinning iridescent ring arc
            drawArc(
                brush = Brush.sweepGradient(listOf(Color.Transparent, Color(0xFF7DD3FC), Color.White)),
                startAngle = if (isRefreshing) spin else pullFraction * 240f,
                sweepAngle = if (isRefreshing) 220f else (pullFraction * 270f).coerceIn(45f, 300f),
                useCenter = false,
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            // Center bouncing SkyWave equalizer bars
            val barVals = listOf(
                if (isRefreshing) waveA else 0.45f,
                if (isRefreshing) waveB else 0.82f,
                if (isRefreshing) waveA else 0.55f
            )
            val barW = 3.2.dp.toPx()
            val gap = 2.8.dp.toPx()
            val totalW = barW * 3 + gap * 2
            val startX = (size.width - totalW) / 2f
            val maxH = size.height * 0.42f
            barVals.forEachIndexed { i, f ->
                val h = maxH * f.coerceIn(0.25f, 1f)
                val x = startX + i * (barW + gap) + barW / 2f
                drawLine(
                    color = if (i == 1) Color.White else Color(0xFF7DD3FC),
                    start = Offset(x, size.height / 2f - h / 2f),
                    end = Offset(x, size.height / 2f + h / 2f),
                    strokeWidth = barW,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
