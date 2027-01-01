package com.example.ui.components

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.TrackItem

/**
 * Centralized Android Notification Hub for SkyWave.
 * Delivers clean, deduplicated alerts for downloads, new YouTube Music releases,
 * playlist imports, backups, and general app activity while respecting POST_NOTIFICATIONS.
 */
object SkyWaveNotificationHelper {
    const val CHANNEL_DOWNLOADS = "skywave_downloads_channel"
    const val CHANNEL_RELEASES = "skywave_releases_channel"
    const val CHANNEL_ACTIVITY = "skywave_activity_channel"

    private const val PREFS_NAME = "skywave_notif_state"
    private const val KEY_SEEN_RELEASE_IDS = "seen_release_ids"
    private const val NOTIF_NEW_RELEASE_ID = 5201
    private const val NOTIF_ACTIVITY_BASE_ID = 5300

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_DOWNLOADS,
                "Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Offline audio and video download progress & completion alerts"
                setShowBadge(false)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_RELEASES,
                "New Releases",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts when brand-new songs or music videos are added to SkyWave"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ACTIVITY,
                "App Activity",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Playlist imports, backups, and SkyWave status alerts"
            }
        )
    }

    private fun mainPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun downloadNotifId(trackId: String): Int = 6000 + (trackId.hashCode() and 0x0FFF)

    fun notifyDownloadProgress(context: Context, track: TrackItem, percent: Int, isVideo: Boolean) {
        if (!canPostNotifications(context)) return
        runCatching {
            ensureChannels(context)
            val safePct = percent.coerceIn(0, 100)
            val notif = NotificationCompat.Builder(context, CHANNEL_DOWNLOADS)
                .setSmallIcon(R.drawable.ic_skywave_fg)
                .setContentTitle("Downloading ${if (isVideo) "video" else "audio"} ($safePct%)")
                .setContentText("${track.title} • ${track.artist}")
                .setProgress(100, safePct, safePct <= 3)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setContentIntent(mainPendingIntent(context, downloadNotifId(track.id)))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
            NotificationManagerCompat.from(context).notify(downloadNotifId(track.id), notif)
        }
    }

    fun notifyDownloadCompleted(context: Context, track: TrackItem, isVideo: Boolean) {
        if (!canPostNotifications(context)) return
        runCatching {
            ensureChannels(context)
            val notif = NotificationCompat.Builder(context, CHANNEL_DOWNLOADS)
                .setSmallIcon(R.drawable.ic_skywave_fg)
                .setContentTitle("Downloaded ${if (isVideo) "Video" else "Audio"} Offline")
                .setContentText("${track.title} • ${track.artist}")
                .setAutoCancel(true)
                .setOngoing(false)
                .setContentIntent(mainPendingIntent(context, downloadNotifId(track.id)))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            NotificationManagerCompat.from(context).notify(downloadNotifId(track.id), notif)
        }
    }

    fun notifyDownloadCancelled(context: Context, trackId: String, title: String? = null) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(downloadNotifId(trackId))
            if (!title.isNullOrBlank() && canPostNotifications(context)) {
                ensureChannels(context)
                val notif = NotificationCompat.Builder(context, CHANNEL_DOWNLOADS)
                    .setSmallIcon(R.drawable.ic_skywave_fg)
                    .setContentTitle("Download Cancelled")
                    .setContentText(title)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .build()
                NotificationManagerCompat.from(context).notify(downloadNotifId(trackId), notif)
            }
        }
    }

    fun notifyDownloadFailed(context: Context, track: TrackItem, reason: String) {
        if (!canPostNotifications(context)) return
        runCatching {
            ensureChannels(context)
            val notif = NotificationCompat.Builder(context, CHANNEL_DOWNLOADS)
                .setSmallIcon(R.drawable.ic_skywave_fg)
                .setContentTitle("Download Failed")
                .setContentText("${track.title} • $reason")
                .setAutoCancel(true)
                .setContentIntent(mainPendingIntent(context, downloadNotifId(track.id)))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            NotificationManagerCompat.from(context).notify(downloadNotifId(track.id), notif)
        }
    }

    /**
     * Checks freshly fetched YouTube Music New Releases against seen IDs in SharedPreferences.
     * On first run, seeds seen IDs silently so existing songs never spam the user.
     */
    fun checkAndNotifyNewReleases(context: Context, releases: List<TrackItem>) {
        if (releases.isEmpty()) return
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val seen = prefs.getStringSet(KEY_SEEN_RELEASE_IDS, null)
            val currentIds = releases.map { it.id }.filter { it.isNotBlank() }.toSet()
            if (seen == null) {
                prefs.edit().putStringSet(KEY_SEEN_RELEASE_IDS, currentIds.take(120).toSet()).apply()
                return
            }
            val brandNew = releases.filter { it.id.isNotBlank() && it.id !in seen }
            if (brandNew.isEmpty()) return

            val mergedSeen = (currentIds + seen).toList().take(180).toSet()
            prefs.edit().putStringSet(KEY_SEEN_RELEASE_IDS, mergedSeen).apply()

            if (!canPostNotifications(context)) return
            ensureChannels(context)
            val first = brandNew.first()
            val title = if (brandNew.size == 1) {
                "New Release on SkyWave"
            } else {
                "${brandNew.size} New Releases Added"
            }
            val body = if (brandNew.size == 1) {
                "${first.title} • ${first.artist}"
            } else {
                "${first.title} by ${first.artist} & ${brandNew.size - 1} more"
            }
            val notif = NotificationCompat.Builder(context, CHANNEL_RELEASES)
                .setSmallIcon(R.drawable.ic_skywave_fg)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(mainPendingIntent(context, NOTIF_NEW_RELEASE_ID))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIF_NEW_RELEASE_ID, notif)
        }
    }

    fun notifyAppActivity(context: Context, title: String, message: String, tag: String = title) {
        if (!canPostNotifications(context)) return
        runCatching {
            ensureChannels(context)
            val id = NOTIF_ACTIVITY_BASE_ID + (tag.hashCode() and 0xFF)
            val notif = NotificationCompat.Builder(context, CHANNEL_ACTIVITY)
                .setSmallIcon(R.drawable.ic_skywave_fg)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setAutoCancel(true)
                .setContentIntent(mainPendingIntent(context, id))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            NotificationManagerCompat.from(context).notify(id, notif)
        }
    }
}
