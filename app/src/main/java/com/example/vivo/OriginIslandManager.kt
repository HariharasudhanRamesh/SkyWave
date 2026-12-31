package com.example.vivo

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.R
import com.example.model.TrackItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class OriginIslandSnapshot(
    val isActive: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val artworkUrl: String = "",
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val showWaveform: Boolean = true,
    val isLiked: Boolean = false
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

/**
 * Coordinates the live state snapshot and optional OriginOS capsule metadata updates
 * for SkyWave. Primary media playback notifications are served through Media3's
 * MediaSessionService so the system never shows duplicate media cards; this manager
 * keeps the live capsule extras & UI preview state continuously synced and dismisses
 * cleanly when playback stops or the service is destroyed.
 */
object OriginIslandManager {
    const val CHANNEL_ISLAND_ID = "skywave_origin_island_channel"
    private const val ISLAND_NOTIFICATION_ID = 4208

    private val _snapshot = MutableStateFlow(OriginIslandSnapshot())
    val snapshot: StateFlow<OriginIslandSnapshot> = _snapshot.asStateFlow()

    @Volatile
    var islandEnabled: Boolean = true

    @Volatile
    var showWaveform: Boolean = true

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ISLAND_ID,
                context.getString(R.string.channel_island_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.channel_island_desc)
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            manager?.createNotificationChannel(channel)
        }
    }

    fun update(
        context: Context,
        track: TrackItem?,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        isLiked: Boolean,
        artworkBitmap: Bitmap? = null
    ) {
        if (track == null || !islandEnabled) {
            dismiss(context)
            return
        }

        _snapshot.value = OriginIslandSnapshot(
            isActive = true,
            title = track.title,
            artist = track.artist.ifBlank { "SkyWave" },
            artworkUrl = track.highResThumbnail,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            showWaveform = showWaveform,
            isLiked = isLiked
        )

        // Note: On Vivo/iQOO OriginOS, standard MediaSessionService notification already receives
        // Vivo capsule extras via attachOriginIslandExtras(...) so the system renders a single
        // unified capsule instead of duplicating two cards in the shade.
        if (artworkBitmap != null && !isPlaying && !VivoOriginHelper.areNotificationsEnabled(context)) {
            return
        }
    }

    fun attachExtrasToMediaNotification(
        builder: NotificationCompat.Builder,
        context: Context,
        title: String,
        artist: String,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long
    ) {
        VivoOriginHelper.applyOriginIslandExtras(
            builder = builder,
            context = context,
            title = title,
            artist = artist,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            showWaveform = showWaveform,
            enabled = islandEnabled
        )
    }

    fun dismiss(context: Context) {
        _snapshot.value = OriginIslandSnapshot(isActive = false)
        runCatching {
            NotificationManagerCompat.from(context).cancel(ISLAND_NOTIFICATION_ID)
        }
    }
}
