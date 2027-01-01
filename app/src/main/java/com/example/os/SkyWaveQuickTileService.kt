package com.example.os

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.SkyWaveApp
import com.example.playback.SkyWaveMediaEngine

/**
 * Real Android Quick Settings Tile (API 24+) to toggle SkyWave Play/Pause
 * directly from the notification shade or Control Center!
 */
class SkyWaveQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val app = application as? SkyWaveApp
        val pc = app?.playerController
        if (pc != null && pc.state.value.currentTrack != null) {
            pc.togglePlayPause()
            refreshTile()
        } else {
            // Open SkyWave if nothing is queued yet
            val openIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pi = android.app.PendingIntent.getActivity(
                    this, 0, openIntent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                )
                startActivityAndCollapse(pi)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(openIntent)
            }
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val track = SkyWaveMediaEngine.currentTrackProvider?.invoke()
        val isPlaying = (application as? SkyWaveApp)?.playerController?.state?.value?.isPlaying == true
        tile.label = track?.title?.take(18)?.ifBlank { "SkyWave" } ?: "SkyWave"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                isPlaying -> "Playing • Tap Pause"
                track != null -> "Paused • Tap Play"
                else -> "Open Music"
            }
        }
        tile.state = if (isPlaying) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        runCatching { tile.updateTile() }
    }
}
