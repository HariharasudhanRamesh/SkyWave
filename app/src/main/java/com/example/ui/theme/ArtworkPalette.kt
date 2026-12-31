package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lightweight zero-dependency artwork color extractor for LastWave-style dynamic glass tinting.
 * Downsamples the album artwork via Coil and extracts a balanced vibrant dominant swatch.
 */
@Composable
fun rememberArtworkDominantColor(imageUrl: String?, enabled: Boolean): Color? {
    val context = LocalContext.current
    var dominant by remember { mutableStateOf<Color?>(null) }

    LaunchedEffect(imageUrl, enabled) {
        if (!enabled || imageUrl.isNullOrBlank()) {
            dominant = null
            return@LaunchedEffect
        }
        dominant = extractDominantColor(context, imageUrl)
    }
    return dominant
}

private suspend fun extractDominantColor(context: Context, url: String): Color? =
    withContext(Dispatchers.IO) {
        runCatching {
            val req = ImageRequest.Builder(context)
                .data(url)
                .size(48, 48)
                .allowHardware(false)
                .build()
            val result = context.imageLoader.execute(req)
            val drawable = (result as? SuccessResult)?.drawable ?: return@runCatching null
            val bmp = (drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                ?: return@runCatching null
            sampleVibrantColor(bmp)
        }.getOrNull()
    }

private fun sampleVibrantColor(bitmap: Bitmap): Color? {
    val stepX = (bitmap.width / 12).coerceAtLeast(1)
    val stepY = (bitmap.height / 12).coerceAtLeast(1)
    var bestScore = -1f
    var bestColor: Int? = null
    val hsv = FloatArray(3)
    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0

    var x = 0
    while (x < bitmap.width) {
        var y = 0
        while (y < bitmap.height) {
            val pixel = bitmap.getPixel(x, y)
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            rSum += r
            gSum += g
            bSum += b
            count++
            android.graphics.Color.RGBToHSV(r, g, b, hsv)
            val sat = hsv[1]
            val valLum = hsv[2]
            if (valLum in 0.25f..0.95f && sat > 0.22f) {
                val score = sat * 0.7f + (1f - kotlin.math.abs(valLum - 0.62f)) * 0.3f
                if (score > bestScore) {
                    bestScore = score
                    bestColor = pixel
                }
            }
            y += stepY
        }
        x += stepX
    }

    val chosen = bestColor ?: if (count > 0) {
        android.graphics.Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
    } else return null

    return Color(chosen)
}
