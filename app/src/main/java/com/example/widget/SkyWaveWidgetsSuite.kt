package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.SkyWaveApp
import com.example.data.PersonalizationEngine
import com.example.playback.AmbientSoundscapeEngine
import com.example.playback.SkyWavePlaybackService

/**
 * SkyWave v4.2.0 Widget Suite — 9 additional real Android Home Screen Widgets
 * (combined with SkyWaveWidgetProvider = 10 total distinct Home Screen widgets!).
 */
object SkyWaveWidgetsHelper {
    const val ACTION_PLAY_PAUSE = "com.example.skywave.widget.PLAY_PAUSE"
    const val ACTION_NEXT = "com.example.skywave.widget.NEXT"
    const val ACTION_PREV = "com.example.skywave.widget.PREV"
    const val ACTION_AMBIENT_RAIN = "com.example.skywave.widget.AMBIENT_RAIN"
    const val ACTION_AMBIENT_OCEAN = "com.example.skywave.widget.AMBIENT_OCEAN"
    const val ACTION_AMBIENT_LOFI = "com.example.skywave.widget.AMBIENT_LOFI"
    const val ACTION_SLEEP_15 = "com.example.skywave.widget.SLEEP_15"
    const val ACTION_SLEEP_30 = "com.example.skywave.widget.SLEEP_30"
    const val ACTION_SLEEP_OFF = "com.example.skywave.widget.SLEEP_OFF"

    val ALL_PROVIDERS: List<Class<out AppWidgetProvider>> = listOf(
        SkyWaveWidgetProvider::class.java,
        SkyWaveLargePlayerWidget::class.java,
        SkyWaveMiniPillWidget::class.java,
        SkyWaveSearchWidget::class.java,
        SkyWaveMoodsWidget::class.java,
        SkyWaveStatsWidget::class.java,
        SkyWaveAmbientWidget::class.java,
        SkyWaveQuickDockWidget::class.java,
        SkyWaveSurpriseWidget::class.java,
        SkyWaveEqTimerWidget::class.java
    )

    data class WidgetSpec(
        val id: String,
        val title: String,
        val size: String,
        val desc: String,
        val providerClass: Class<out AppWidgetProvider>
    )

    val WIDGET_CATALOG: List<WidgetSpec> = listOf(
        WidgetSpec("w1", "Compact Glass Player", "4x1", "Title, artist & Prev / Play / Next", SkyWaveWidgetProvider::class.java),
        WidgetSpec("w2", "Large Card Player", "4x2", "Expanded card with source badge & controls", SkyWaveLargePlayerWidget::class.java),
        WidgetSpec("w3", "Mini Control Pill", "2x1", "Ultra-compact floating Play / Next pill", SkyWaveMiniPillWidget::class.java),
        WidgetSpec("w4", "Search & Voice Bar", "4x1", "Quick Search, Command Palette & Studio", SkyWaveSearchWidget::class.java),
        WidgetSpec("w5", "Personalized Mood Mixes", "4x2", "4 one-tap tailored language & mood pills", SkyWaveMoodsWidget::class.java),
        WidgetSpec("w6", "Personal Listening Stats", "4x2", "Live plays, minutes, top artist & streak", SkyWaveStatsWidget::class.java),
        WidgetSpec("w7", "Ambient Focus Studio", "4x1", "1-tap Rain, Ocean, Lo-Fi offline toggles", SkyWaveAmbientWidget::class.java),
        WidgetSpec("w8", "Quick Actions Dock", "4x1", "5 medium shortcuts: Feed/Search/Lib/EQ/Cmd", SkyWaveQuickDockWidget::class.java),
        WidgetSpec("w9", "Surprise Mix / Jump Back", "2x2", "Your top track & instant shuffle launcher", SkyWaveSurpriseWidget::class.java),
        WidgetSpec("w10", "EQ & Sleep Timer", "4x1", "15-Band EQ + 15m / 30m / Off timers", SkyWaveEqTimerWidget::class.java)
    )

    fun updateEveryWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        runCatching { SkyWaveWidgetProvider.updateAll(context) }
        ALL_PROVIDERS.drop(1).forEach { cls ->
            runCatching {
                val ids = manager.getAppWidgetIds(ComponentName(context, cls))
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, cls).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                }
            }
        }
    }

    fun pinWidgetByClass(context: Context, cls: Class<out AppWidgetProvider>): Boolean {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val awm = context.getSystemService(AppWidgetManager::class.java)
            val provider = ComponentName(context, cls)
            if (awm != null && awm.isRequestPinAppWidgetSupported) {
                return runCatching { awm.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
            }
        }
        return false
    }

    fun openUriPi(context: Context, uri: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(uri)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(context, reqCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun openNowPlayingPi(context: Context, reqCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(SkyWavePlaybackService.EXTRA_OPEN_NOW_PLAYING, true)
        }
        return PendingIntent.getActivity(context, reqCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun broadcastPi(context: Context, cls: Class<out AppWidgetProvider>, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, cls).apply { this.action = action }
        return PendingIntent.getBroadcast(context, reqCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun handleControlBroadcast(context: Context, action: String?) {
        val app = context.applicationContext as? SkyWaveApp ?: return
        when (action) {
            ACTION_PLAY_PAUSE -> app.playerController.togglePlayPause()
            ACTION_NEXT -> app.playerController.skipNext()
            ACTION_PREV -> app.playerController.skipPrevious()
            ACTION_AMBIENT_RAIN -> AmbientSoundscapeEngine.toggleSound(context, "rain_glass")
            ACTION_AMBIENT_OCEAN -> AmbientSoundscapeEngine.toggleSound(context, "ocean_waves")
            ACTION_AMBIENT_LOFI -> AmbientSoundscapeEngine.toggleSound(context, "lofi_vinyl")
            ACTION_SLEEP_15 -> app.playerController.setSleepTimerMinutes(15)
            ACTION_SLEEP_30 -> app.playerController.setSleepTimerMinutes(30)
            ACTION_SLEEP_OFF -> app.playerController.setSleepTimerMinutes(null)
        }
        updateEveryWidget(context)
    }
}

// #2 Large Card Player (4x2)
class SkyWaveLargePlayerWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action?.startsWith("com.example.skywave.widget.") == true) {
            SkyWaveWidgetsHelper.handleControlBroadcast(context, intent.action)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val app = context.applicationContext as? SkyWaveApp
        val st = app?.playerController?.state?.value
        val track = st?.currentTrack
        val isPlaying = st?.isPlaying == true
        val badge = st?.activeStreamFormat?.qualityBadge?.ifBlank { "SKYWAVE" } ?: "SKYWAVE 2027"
        ids.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_large_player)
            v.setTextViewText(R.id.w_large_badge, badge)
            v.setTextViewText(R.id.w_large_title, track?.title ?: "SkyWave Studio")
            v.setTextViewText(R.id.w_large_artist, track?.artist?.ifBlank { "Pure Liquid Glass" } ?: "Tap to start listening")
            v.setImageViewResource(R.id.w_large_play, if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
            v.setOnClickPendingIntent(R.id.w_large_root, SkyWaveWidgetsHelper.openNowPlayingPi(context, 501))
            v.setOnClickPendingIntent(R.id.w_large_prev, SkyWaveWidgetsHelper.broadcastPi(context, javaClass, SkyWaveWidgetsHelper.ACTION_PREV, 502))
            v.setOnClickPendingIntent(R.id.w_large_play, SkyWaveWidgetsHelper.broadcastPi(context, javaClass, SkyWaveWidgetsHelper.ACTION_PLAY_PAUSE, 503))
            v.setOnClickPendingIntent(R.id.w_large_next, SkyWaveWidgetsHelper.broadcastPi(context, javaClass, SkyWaveWidgetsHelper.ACTION_NEXT, 504))
            manager.updateAppWidget(id, v)
        }
    }
}

// #3 Mini Control Pill (2x1)
class SkyWaveMiniPillWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action?.startsWith("com.example.skywave.widget.") == true) {
            SkyWaveWidgetsHelper.handleControlBroadcast(context, intent.action)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val st = (context.applicationContext as? SkyWaveApp)?.playerController?.state?.value
        val title = st?.currentTrack?.title ?: "SkyWave"
        val isPlaying = st?.isPlaying == true
        ids.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_mini_pill)
            v.setTextViewText(R.id.w_mini_title, title)
            v.setImageViewResource(R.id.w_mini_play, if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
            v.setOnClickPendingIntent(R.id.w_mini_root, SkyWaveWidgetsHelper.openNowPlayingPi(context, 511))
            v.setOnClickPendingIntent(R.id.w_mini_play, SkyWaveWidgetsHelper.broadcastPi(context, javaClass, SkyWaveWidgetsHelper.ACTION_PLAY_PAUSE, 512))
            v.setOnClickPendingIntent(R.id.w_mini_next, SkyWaveWidgetsHelper.broadcastPi(context, javaClass, SkyWaveWidgetsHelper.ACTION_NEXT, 513))
            manager.updateAppWidget(id, v)
        }
    }
}

// #4 Search & Voice Bar (4x1)
class SkyWaveSearchWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_search_bar)
            v.setOnClickPendingIntent(R.id.w_search_root, SkyWaveWidgetsHelper.openUriPi(context, "skywave://tab/search", 521))
            v.setOnClickPendingIntent(R.id.w_search_palette, SkyWaveWidgetsHelper.openUriPi(context, "skywave://tab/palette", 522))
            v.setOnClickPendingIntent(R.id.w_search_ambient, SkyWaveWidgetsHelper.openUriPi(context, "skywave://tab/ambient", 523))
            manager.updateAppWidget(id, v)
        }
    }
}

// #5 Personalized Mood Mixes (4x2)
class SkyWaveMoodsWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val snap = PersonalizationEngine.readSnapshot(context)
        ids.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_mood_mixes)
            v.setTextViewText(R.id.w_mood_header, "For You • ${snap.vibeTitle}")
            v.setTextViewText(R.id.w_mood_1, "${snap.primaryLanguage} Hits")
            v.setOnClickPendingIntent(R.id.w_mood_1, SkyWaveWidgetsHelper.openUriPi(context, "skywave://tab/home", 531))
            v.setOnClickPendingIntent(R.id.w_mood_2, SkyWaveWidgetsHelper.openUriPi(context, "skywave://tab/ambient", 532))
            v.setOnClickPendingIntent(R.id.w_mood_3, SkyWaveWidgetsHelper.openUriPi(context, "skywave://action/shuffle", 533))
            v.setOnClickPendingIntent(R.id.w_mood_4, SkyWaveWidgetsHelper.openUriPi(context, "skywave://tab/search", 534))
            manager.updateAppWidget(id, v)
        }
    }
}

// #6 Personal Listening Stats (4x2)
class SkyWaveStatsWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val snap = PersonalizationEngine.readSnapshot(context)
        ids.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_stats_card)
            v.setTextViewText(R.id.w_stats_plays, "${snap.totalPlays}")
            v.setTextViewText(R.id.w_stats_mins, "${snap.totalMinutes}m")
            v.setTextViewText(R.id.w_stats_streak, "${snap.streakDays}d")
            v.setTextViewText(R.id.w_stats_artist, "Top: ${snap.topArtist} • ${snap.vibeTitle}")
            v.setOnClickPendingIntent(R.id.w_stats_root, SkyWaveWidgetsHelper.openUriPi(context, "skywave://tab/stats", 541))
            manager.updateAppWidget(id, v)
        }
    }
}

// #7 Ambient Focus Studio (4x1)
class SkyWaveAmbientWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action?.startsWith("com.example.skywave.widget.") == true) {
            SkyWaveWidgetsHelper.handleControlBroadcast(context, intent.action)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val active = AmbientSoundscapeEngine.state.value.activeVolumes.keys
        ids.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_ambient_studio)
            v.setTextViewText(R.id.w_amb_rain, if ("rain_glass" in active) "Rain ON" else "Rain")
            v.setTextViewText(R.id.w_amb_ocean, if ("ocean_waves" in active) "Ocean ON" else "Ocean")
            v.setTextViewText(R.id.w_amb_lofi, if ("lofi_vinyl" in active) "Lo-Fi ON" else "Lo-Fi")
            v.setOnClickPendingIntent(R.id.w_amb_rain, SkyWaveWidgetsHelper.broadcastPi(context, javaClass, SkyWaveWidgetsHelper.ACTION_AMBIENT_RAIN, 551))
            v.setOnClickPendingIntent(R.id.w_amb_ocean, SkyWaveWidgetsHelper.broadcastPi(context, javaClass, SkyWaveWidgetsHelper.ACTION_AMBIENT_OCEAN, 552))
            v.setOnClickPendingIntent(R.id.w_amb_lofi, SkyWaveWidgetsHelper.broadcastPi(context, javaClass, SkyWaveWidgetsHelper.ACTION_AMBIENT_LOFI, 553))
            v.setOnClickPendingIntent(R.id.w_amb_open, SkyWaveWidgetsHelper.openUriPi(context, "skywave://tab/ambient", 554))
            manager.updateAppWidget(id, v)
        }
    }
}

// #8 Quick Actions Dock (4x1)
class SkyWaveQuickDockWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_quick_dock)
            v.setOnClickPendingIntent(R.id.w_dock_feed, SkyWaveWidgetsHelper.openUriPi(context, "skywave://tab/home", 561))
            v.setOnClickPendingIntent(R.id.w_dock_search, SkyWaveWidgetsHelper.openUriPi(context, "skywave://tab/search", 562))
            v.setOnClickPendingIntent(R.id.w_dock_library, SkyWaveWidgetsHelper.openUriPi(context, "skywave://tab/library", 563))
            v.setOnClickPendingIntent(R.id.w_dock_eq, SkyWaveWidgetsHelper.openUriPi(context, "skywave://action/eq", 564))
            v.setOnClickPendingIntent(R.id.w_dock_cmd, SkyWaveWidgetsHelper.openUriPi(context, "skywave://tab/palette", 565))
            manager.updateAppWidget(id, v)
        }
    }
}

// #9 Surprise Mix / Jump Back In (2x2)
class SkyWaveSurpriseWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val snap = PersonalizationEngine.readSnapshot(context)
        ids.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_surprise_mix)
            v.setTextViewText(R.id.w_surp_title, snap.topTrack)
            v.setTextViewText(R.id.w_surp_artist, snap.topTrackArtist)
            v.setOnClickPendingIntent(R.id.w_surp_root, SkyWaveWidgetsHelper.openUriPi(context, "skywave://action/shuffle", 571))
            manager.updateAppWidget(id, v)
        }
    }
}

// #10 EQ & Sleep Timer (4x1)
class SkyWaveEqTimerWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action?.startsWith("com.example.skywave.widget.") == true) {
            SkyWaveWidgetsHelper.handleControlBroadcast(context, intent.action)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val remSec = (context.applicationContext as? SkyWaveApp)?.playerController?.state?.value?.sleepTimerRemainingSec
        val status = remSec?.let { String.format("Sleep %02d:%02d", it / 60, it % 60) } ?: "EQ & Sleep"
        ids.forEach { id ->
            val v = RemoteViews(context.packageName, R.layout.widget_eq_timer)
            v.setTextViewText(R.id.w_eq_label, status)
            v.setOnClickPendingIntent(R.id.w_eq_open, SkyWaveWidgetsHelper.openUriPi(context, "skywave://action/eq", 581))
            v.setOnClickPendingIntent(R.id.w_eq_15, SkyWaveWidgetsHelper.broadcastPi(context, javaClass, SkyWaveWidgetsHelper.ACTION_SLEEP_15, 582))
            v.setOnClickPendingIntent(R.id.w_eq_30, SkyWaveWidgetsHelper.broadcastPi(context, javaClass, SkyWaveWidgetsHelper.ACTION_SLEEP_30, 583))
            v.setOnClickPendingIntent(R.id.w_eq_off, SkyWaveWidgetsHelper.broadcastPi(context, javaClass, SkyWaveWidgetsHelper.ACTION_SLEEP_OFF, 584))
            manager.updateAppWidget(id, v)
        }
    }
}
