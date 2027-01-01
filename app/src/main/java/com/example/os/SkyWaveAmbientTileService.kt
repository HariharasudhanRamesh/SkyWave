package com.example.os

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.playback.AmbientSoundscapeEngine

/**
 * 2nd Android Quick Settings Tile (v4.2.0): toggle offline Rainy Study ambient mix
 * straight from the notification shade with 0 MB mobile data!
 */
class SkyWaveAmbientTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val isActive = AmbientSoundscapeEngine.state.value.activeVolumes.isNotEmpty()
        if (isActive) {
            AmbientSoundscapeEngine.stopAll()
        } else {
            val preset = AmbientSoundscapeEngine.PRESETS.first()
            AmbientSoundscapeEngine.applyPreset(applicationContext, preset)
        }
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val count = AmbientSoundscapeEngine.state.value.activeVolumes.size
        val active = count > 0
        tile.label = "Ambient"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (active) "$count layer(s) active" else "Tap for Rain"
        }
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        runCatching { tile.updateTile() }
    }
}
