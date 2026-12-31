package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * Fresh instant-on SkyWave splash intro:
 * - Logo appears immediately on frame 1 with a crisp spring settle + subtle tilt-snap.
 * - Concentric sonar audio ripple rings radiate outward behind the logo.
 * - Glossy liquid-glass light shimmer sweeps across the icon.
 * - Live mini soundwave equalizer bars dance below the wordmark.
 */
@Composable
fun SplashIntroScreen(
    onFinished: () -> Unit
) {
    // Start visible immediately (no empty fade-from-black wait!)
    val logoScale = remember { Animatable(0.84f) }
    val logoRotation = remember { Animatable(-10f) }
    val wordmarkOffset = remember { Animatable(18f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val lineFraction = remember { Animatable(0f) }
    val shimmerProgress = remember { Animatable(-0.5f) }

    val transition = rememberInfiniteTransition(label = "splash_motion")
    val ripplePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple"
    )
    val eqPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq"
    )

    LaunchedEffect(Unit) {
        // Immediate logo entrance: spring pop + gentle rotation snap straight on frame 1
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.56f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            logoRotation.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        // Glossy light sheen sweeping diagonally across the logo
        launch {
            delay(180L)
            shimmerProgress.animateTo(
                targetValue = 1.6f,
                animationSpec = tween(720, easing = FastOutSlowInEasing)
            )
        }
        // Wordmark slides up & expanding gradient underline draws out
        launch {
            delay(160L)
            wordmarkAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
        launch {
            delay(160L)
            wordmarkOffset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
            delay(320L)
            lineFraction.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        delay(1750L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0A2444), Color(0xFF050B14), Color(0xFF030712)),
                    radius = 1100f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Expanding concentric audio sonar ripples behind logo
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f - 36.dp.toPx())
            val maxRadius = size.minDimension * 0.48f
            val ringColors = listOf(
                Color(0xFF38BDF8),
                Color(0xFF818CF8),
                Color(0xFFC084FC)
            )
            for (i in 0 until 3) {
                val t = (ripplePhase + i / 3f) % 1f
                val r = 58.dp.toPx() + t * (maxRadius - 58.dp.toPx())
                val a = (1f - t) * 0.42f
                drawCircle(
                    color = ringColors[i].copy(alpha = a),
                    radius = r,
                    center = center,
                    style = Stroke(width = (3.5f - t * 2.2f).dp.toPx())
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Animated Logo Tile with Diagonal Liquid-Glass Shimmer
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .scale(logoScale.value)
                    .graphicsLayer {
                        rotationZ = logoRotation.value
                    }
                    .clip(RoundedCornerShape(32.dp))
                    .border(
                        width = 1.6.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color(0xFF7DD3FC).copy(alpha = 0.85f),
                                Color(0xFFA78BFA).copy(alpha = 0.55f),
                                Color(0xFFF472B6).copy(alpha = 0.70f)
                            )
                        ),
                        shape = RoundedCornerShape(32.dp)
                    )
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_skywave_fg),
                    contentDescription = "SkyWave Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Diagonal glass sheen overlay
                val sx = shimmerProgress.value
                if (sx > -0.45f && sx < 1.55f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val startX = sx * size.width - size.width * 0.35f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.42f),
                                    Color.Transparent
                                ),
                                start = Offset(startX, 0f),
                                end = Offset(startX + size.width * 0.45f, size.height)
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // Crisp staggered wordmark
            Text(
                text = "SkyWave",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                ),
                color = Color(0xFFF0F9FF),
                modifier = Modifier
                    .alpha(wordmarkAlpha.value)
                    .graphicsLayer { translationY = wordmarkOffset.value }
            )

            Spacer(Modifier.height(8.dp))

            // Expanding gradient accent line under wordmark
            Box(
                modifier = Modifier
                    .width((124f * lineFraction.value).dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFFF472B6))
                        )
                    )
            )

            Spacer(Modifier.height(14.dp))

            // Mini dancing soundwave equalizer bars
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(22.dp)
                    .alpha(wordmarkAlpha.value)
            ) {
                val barColors = listOf(
                    Color(0xFF38BDF8),
                    Color(0xFF22D3EE),
                    Color(0xFF818CF8),
                    Color(0xFFC084FC),
                    Color(0xFFF472B6)
                )
                for (i in 0 until 5) {
                    val hFrac = 0.35f + 0.65f * ((sin(eqPhase + i * 0.9f) + 1f) / 2f)
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height((20f * hFrac).dp)
                            .clip(RoundedCornerShape(50))
                            .background(barColors[i])
                    )
                }
            }
        }
    }
}
