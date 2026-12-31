package com.example.playback

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.HapticStrength

/**
 * Hardware-aware Music Haptics & tactile UI feedback engine (disabled by default for Music Haptics,
 * matching LastWave-Native v5.5.0). Reports device capability/status cleanly to Settings.
 */
class HapticsEngine(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = context.getSystemService(VibratorManager::class.java)
        mgr?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    val isAvailable: Boolean
        get() = vibrator?.hasVibrator() == true

    val supportsAmplitude: Boolean
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.hasAmplitudeControl() == true
        } else {
            false
        }

    val statusSummary: String
        get() = when {
            !isAvailable -> "No vibrator hardware detected"
            supportsAmplitude -> "Ready • Amplitude-controlled actuator"
            else -> "Ready • Basic pulse actuator"
        }

    fun pulse(strength: HapticStrength, durationMs: Long = 16L): Boolean {
        val v = vibrator ?: return false
        if (!v.hasVibrator()) return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (supportsAmplitude) strength.amplitude else VibrationEffect.DEFAULT_AMPLITUDE
                v.vibrate(VibrationEffect.createOneShot(durationMs, amp))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
            true
        }.getOrDefault(false)
    }

    fun musicBeatTick(strength: HapticStrength): Boolean = pulse(strength, durationMs = 12L)
}
