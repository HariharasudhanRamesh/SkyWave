package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.model.ListeningStats
import com.example.model.TrackItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.sin

/**
 * Generates Spotify-Wrapped-style 1080x1920 vertical Story/Status PNG cards
 * and shares them directly to WhatsApp Status or the Android Share Sheet via FileProvider.
 */
object ShareCardGenerator {

    // Persistent scope so dismissing modal sheets never cancels card generation or WhatsApp launch!
    private val shareScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun launchShareText(context: Context, subject: String, text: String) {
        val appCtx = context.applicationContext
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appCtx.startActivity(
                Intent.createChooser(intent, subject).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure {
            Toast.makeText(appCtx, "Unable to open share sheet", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchShareApp(context: Context) {
        launchShareText(
            context,
            "Share SkyWave Music & Video",
            "Check out SkyWave — Pure Liquid Glass YouTube Music & Video streaming app for Android!\n" +
                "Website: https://skywave-app.vercel.app\n" +
                "Direct APK: https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk"
        )
    }

    fun launchShareTrackCard(
        context: Context,
        track: TrackItem,
        preferWhatsApp: Boolean,
        localAudioPath: String? = null
    ) {
        val appCtx = context.applicationContext
        Toast.makeText(
            appCtx,
            if (preferWhatsApp) "Preparing WhatsApp Status card…" else "Preparing SkyWave Story card…",
            Toast.LENGTH_SHORT
        ).show()
        shareScope.launch {
            shareTrackStoryCard(appCtx, track, preferWhatsApp, localAudioPath)
        }
    }

    fun launchShareWrappedCard(
        context: Context,
        stats: ListeningStats,
        rangeLabel: String,
        preferWhatsApp: Boolean,
        localAudioPath: String? = null,
        onDone: (() -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        Toast.makeText(
            appCtx,
            if (preferWhatsApp) "Preparing WhatsApp Status card…" else "Preparing Wrapped Story card…",
            Toast.LENGTH_SHORT
        ).show()
        shareScope.launch {
            try {
                shareWrappedStoryCard(appCtx, stats, rangeLabel, preferWhatsApp, localAudioPath)
            } finally {
                withContext(Dispatchers.Main) { onDone?.invoke() }
            }
        }
    }

    private suspend fun loadArtworkBitmap(context: Context, url: String): Bitmap? = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext null
        runCatching {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(720, 720)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) {
                (result.drawable as? BitmapDrawable)?.bitmap
            } else null
        }.getOrNull()
    }

    private fun saveCardAndShare(
        context: Context,
        bitmap: Bitmap,
        fileNamePrefix: String,
        caption: String,
        preferWhatsApp: Boolean,
        localAudioPath: String? = null
    ) {
        val appCtx = context.applicationContext
        val dir = File(appCtx.cacheDir, "share_cards").apply { mkdirs() }
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(4)?.forEach { it.delete() }
        val file = File(dir, "${fileNamePrefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val imageUri: Uri = FileProvider.getUriForFile(
            appCtx,
            "${appCtx.packageName}.fileprovider",
            file
        )

        val audioUri: Uri? = runCatching {
            val raw = localAudioPath?.trim().orEmpty()
            when {
                raw.isBlank() -> null
                raw.startsWith("content://") -> Uri.parse(raw)
                raw.startsWith("file://") -> {
                    val f = File(Uri.parse(raw).path.orEmpty())
                    if (f.exists() && f.length() > 10_000L && f.canonicalPath.startsWith(appCtx.filesDir.canonicalPath)) {
                        FileProvider.getUriForFile(appCtx, "${appCtx.packageName}.fileprovider", f)
                    } else null
                }
                else -> {
                    val f = File(raw)
                    if (f.exists() && f.length() > 10_000L && f.canonicalPath.startsWith(appCtx.filesDir.canonicalPath)) {
                        FileProvider.getUriForFile(appCtx, "${appCtx.packageName}.fileprovider", f)
                    } else null
                }
            }
        }.getOrNull()

        val shareIntent = if (audioUri != null && !preferWhatsApp) {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(imageUri, audioUri))
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        if (preferWhatsApp) {
            val pm = appCtx.packageManager
            val waPkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
                runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
            }
            if (waPkg != null) {
                val waIntent = Intent(shareIntent).apply {
                    setPackage(waPkg)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    appCtx.grantUriPermission(waPkg, imageUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    appCtx.startActivity(waIntent)
                    return
                }
            } else {
                Toast.makeText(appCtx, "WhatsApp not found — opening Share Sheet", Toast.LENGTH_SHORT).show()
            }
        }

        val chooser = Intent.createChooser(shareIntent, "Share SkyWave Story Card + Song").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appCtx.startActivity(chooser)
    }

    private fun drawSkyBackdropAndGlassCard(canvas: Canvas, w: Float, h: Float) {
        // Deep Sky Blue background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(
                    Color.parseColor("#020814"),
                    Color.parseColor("#072240"),
                    Color.parseColor("#041226"),
                    Color.parseColor("#020712")
                ),
                floatArrayOf(0f, 0.36f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Luminous aurora orbs
        val orb1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.2f, h * 0.18f, w * 0.65f,
                intArrayOf(Color.argb(115, 14, 165, 233), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.2f, h * 0.18f, w * 0.65f, orb1)

        val orb2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.85f, h * 0.78f, w * 0.72f,
                intArrayOf(Color.argb(95, 34, 211, 238), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.85f, h * 0.78f, w * 0.72f, orb2)

        val orb3 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.55f, h * 0.48f, w * 0.55f,
                intArrayOf(Color.argb(55, 167, 139, 250), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.55f, h * 0.48f, w * 0.55f, orb3)

        // Outer Liquid Glass Story Frame
        val cardRect = RectF(74f, 140f, w - 74f, h - 140f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                intArrayOf(
                    Color.argb(215, 15, 44, 77),
                    Color.argb(232, 7, 23, 42)
                ),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, 68f, 68f, fillPaint)

        // Specular iridescent border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                intArrayOf(
                    Color.argb(170, 255, 255, 255),
                    Color.argb(165, 125, 211, 252),
                    Color.argb(100, 167, 139, 250),
                    Color.argb(150, 56, 189, 248)
                ),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, 68f, 68f, borderPaint)
    }

    private fun drawRoundedArtwork(canvas: Canvas, bitmap: Bitmap?, rect: RectF, radius: Float) {
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, 56, 189, 248)
            setShadowLayer(44f, 0f, 16f, Color.argb(160, 14, 165, 233))
        }
        canvas.drawRoundRect(rect, radius, radius, glow)

        if (bitmap != null) {
            val scaled = Bitmap.createScaledBitmap(bitmap, rect.width().toInt(), rect.height().toInt(), true)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
            canvas.save()
            canvas.translate(rect.left, rect.top)
            canvas.drawRoundRect(0f, 0f, rect.width(), rect.height(), radius, radius, paint)
            canvas.restore()
        } else {
            val ph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    intArrayOf(Color.parseColor("#0EA5E9"), Color.parseColor("#0C4A6E")),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, radius, radius, ph)
        }

        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(155, 224, 242, 254)
        }
        canvas.drawRoundRect(rect, radius, radius, stroke)
    }

    private fun drawWaveform(canvas: Canvas, centerY: Float, startX: Float, endX: Float) {
        val bars = 38
        val gap = (endX - startX) / bars
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                startX, centerY, endX, centerY,
                intArrayOf(Color.parseColor("#0EA5E9"), Color.parseColor("#7DD3FC"), Color.parseColor("#A78BFA")),
                null, Shader.TileMode.CLAMP
            )
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 9f
        }
        for (i in 0 until bars) {
            val x = startX + i * gap + gap / 2f
            val env = sin(i * Math.PI / bars).toFloat()
            val h = (16f + (kotlin.math.abs(sin(i * 0.72)) * 68f).toFloat()) * (0.35f + env * 0.75f)
            canvas.drawLine(x, centerY - h, x, centerY + h, paint)
        }
    }

    private fun ellipsize(text: String, maxChars: Int): String =
        if (text.length > maxChars) text.take(maxChars - 1) + "…" else text

    suspend fun shareWrappedStoryCard(
        context: Context,
        stats: ListeningStats,
        rangeLabel: String,
        preferWhatsApp: Boolean,
        localAudioPath: String? = null
    ) {
        val topTrack = stats.topTracks.firstOrNull()?.first
        val art = loadArtworkBitmap(context, topTrack?.highResThumbnail.orEmpty())
        val bitmap = withContext(Dispatchers.Default) {
            val w = 1080
            val h = 1920
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawSkyBackdropAndGlassCard(canvas, w.toFloat(), h.toFloat())

            val center = w / 2f
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#7DD3FC")
                textSize = 34f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.14f
            }
            canvas.drawText("SKYWAVE WRAPPED • ${rangeLabel.uppercase()}", center, 260f, labelPaint)

            val artRect = RectF(center - 290f, 330f, center + 290f, 910f)
            drawRoundedArtwork(canvas, art, artRect, 54f)

            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(65, 56, 189, 248)
            }
            val badgeRect = RectF(center - 210f, 960f, center + 210f, 1026f)
            canvas.drawRoundRect(badgeRect, 33f, 33f, badgePaint)
            val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E0F2FE")
                textSize = 28f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("YOUR #1 SONG ON REPEAT", center, 1003f, badgeText)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 58f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val trackTitle = ellipsize(topTrack?.title ?: "SkyWave Listener", 22)
            canvas.drawText(trackTitle, center, 1110f, titlePaint)

            val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#BAE6FD")
                textSize = 36f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                ellipsize(topTrack?.artist ?: stats.musicPersonality, 30),
                center, 1170f, artistPaint
            )

            drawWaveform(canvas, 1280f, 180f, w - 180f)

            // 3 Glass Stat Pills
            val metrics = listOf(
                "${stats.totalMinutes}" to "MINUTES",
                "${stats.totalPlays}" to "PLAYS",
                "${stats.streakDays}d" to "STREAK"
            )
            val pillW = 250f
            val gap = 28f
            val startX = center - (pillW * 3 + gap * 2) / 2f
            val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 125, 211, 252) }
            val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = 2f; color = Color.argb(100, 186, 230, 253)
            }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE; textSize = 54f; textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#7DD3FC"); textSize = 24f; textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.08f
            }
            metrics.forEachIndexed { idx, (v, k) ->
                val left = startX + idx * (pillW + gap)
                val r = RectF(left, 1390f, left + pillW, 1550f)
                canvas.drawRoundRect(r, 34f, 34f, pillBg)
                canvas.drawRoundRect(r, 34f, 34f, pillBorder)
                canvas.drawText(v, r.centerX(), r.centerY() + 2f, valPaint)
                canvas.drawText(k, r.centerX(), r.centerY() + 48f, keyPaint)
            }

            val personaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E0F2FE")
                textSize = 36f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("✦ ${stats.musicPersonality} • Music Age ${stats.musicAge}", center, 1645f, personaPaint)

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#93C5FD")
                textSize = 30f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("skywave-app.vercel.app", center, 1720f, footerPaint)
            bmp
        }

        val caption = buildString {
            append("My SkyWave Wrapped ($rangeLabel) 🌊\n")
            if (topTrack != null) {
                append("♪ #1 Song: ${topTrack.title} — ${topTrack.artist}\n")
                append("Play song: https://music.youtube.com/watch?v=${topTrack.id}\n")
            }
            stats.topArtists.firstOrNull()?.let { append("★ Top Artist: ${it.first}\n") }
            append("${stats.totalMinutes} min • ${stats.totalPlays} plays • ${stats.musicPersonality}\n")
            append("Get SkyWave: https://skywave-app.vercel.app")
        }
        withContext(Dispatchers.Main) {
            runCatching {
                saveCardAndShare(context, bitmap, "skywave_wrapped", caption, preferWhatsApp, localAudioPath)
            }.onFailure {
                Toast.makeText(context, "Could not share card: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    suspend fun shareTrackStoryCard(
        context: Context,
        track: TrackItem,
        preferWhatsApp: Boolean,
        localAudioPath: String? = null
    ) {
        val art = loadArtworkBitmap(context, track.highResThumbnail)
        val bitmap = withContext(Dispatchers.Default) {
            val w = 1080
            val h = 1920
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawSkyBackdropAndGlassCard(canvas, w.toFloat(), h.toFloat())

            val center = w / 2f
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#7DD3FC")
                textSize = 34f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.14f
            }
            canvas.drawText(if (track.isVideo) "NOW WATCHING • SKYWAVE" else "NOW PLAYING • SKYWAVE", center, 275f, labelPaint)

            val artRect = RectF(center - 330f, 360f, center + 330f, 1020f)
            drawRoundedArtwork(canvas, art, artRect, 60f)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 62f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(ellipsize(track.title, 21), center, 1140f, titlePaint)

            val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#BAE6FD")
                textSize = 38f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(ellipsize(track.artist.ifBlank { "SkyWave" }, 28), center, 1205f, artistPaint)

            drawWaveform(canvas, 1345f, 180f, w - 180f)

            val ctaBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    center - 240f, 1480f, center + 240f, 1560f,
                    intArrayOf(Color.parseColor("#0EA5E9"), Color.parseColor("#7DD3FC")),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(center - 240f, 1480f, center + 240f, 1568f), 44f, 44f, ctaBg)
            val ctaText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#021626")
                textSize = 32f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Listen on SkyWave", center, 1536f, ctaText)

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#93C5FD")
                textSize = 28f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("skywave-app.vercel.app", center, 1690f, footerPaint)
            bmp
        }

        val caption = "♪ ${track.title} — ${track.artist}\nListen: https://music.youtube.com/watch?v=${track.id}\nSkyWave: https://skywave-app.vercel.app"
        withContext(Dispatchers.Main) {
            runCatching {
                saveCardAndShare(context, bitmap, "skywave_track", caption, preferWhatsApp, localAudioPath ?: track.localPath)
            }.onFailure {
                Toast.makeText(context, "Could not share track card: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
