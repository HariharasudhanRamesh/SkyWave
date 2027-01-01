package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.SkyWaveApp
import com.example.playback.SkyWavePlaybackService

/**
 * Liquid Glass Home Screen Media Widget for SkyWave.
 * Displays active track title, artist, and interactive Prev / Play-Pause / Next controls.
 */
class SkyWaveWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(appWidgetId, buildViews(context))
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val app = context.applicationContext as? SkyWaveApp ?: return
        when (intent.action) {
            ACTION_PLAY_PAUSE -> app.playerController.togglePlayPause()
            ACTION_NEXT -> app.playerController.skipNext()
            ACTION_PREV -> app.playerController.skipPrevious()
        }
        updateAll(context)
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.skywave.widget.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.skywave.widget.NEXT"
        const val ACTION_PREV = "com.example.skywave.widget.PREV"

        fun updateAll(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, SkyWaveWidgetProvider::class.java))
                if (ids.isEmpty()) return
                val views = buildViews(context)
                for (id in ids) {
                    manager.updateAppWidget(id, views)
                }
            }
        }

        private fun buildViews(context: Context): RemoteViews {
            val app = context.applicationContext as? SkyWaveApp
            val st = app?.playerController?.state?.value
            val track = st?.currentTrack
            val isPlaying = st?.isPlaying == true

            val views = RemoteViews(context.packageName, R.layout.widget_skywave_player)
            views.setTextViewText(R.id.widget_title, track?.title ?: context.getString(R.string.app_name))
            views.setTextViewText(R.id.widget_artist, track?.artist?.ifBlank { "SkyWave Audio" } ?: "Tap to play music")
            views.setImageViewResource(
                R.id.widget_play_pause,
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(SkyWavePlaybackService.EXTRA_OPEN_NOW_PLAYING, true)
            }
            val openPi = PendingIntent.getActivity(
                context,
                400,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)
            views.setOnClickPendingIntent(R.id.widget_prev, actionPendingIntent(context, ACTION_PREV, 401))
            views.setOnClickPendingIntent(R.id.widget_play_pause, actionPendingIntent(context, ACTION_PLAY_PAUSE, 402))
            views.setOnClickPendingIntent(R.id.widget_next, actionPendingIntent(context, ACTION_NEXT, 403))
            return views
        }

        private fun actionPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
            val intent = Intent(context, SkyWaveWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
