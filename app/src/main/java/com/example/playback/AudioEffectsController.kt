package com.example.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import kotlin.math.abs
import kotlin.math.ln

/**
 * Hardware-backed Android audio FX & amplification pipeline attached to ExoPlayer's audioSessionId.
 * Combines 15-band parametric Equalizer, BassBoost, Spatial Virtualizer, and LoudnessEnhancer
 * (clean +0 to +9 dB output gain with soft anti-clipping headroom) to match LastWave's loud,
 * crisp, distortion-free playback.
 */
class AudioEffectsController {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var currentSessionId: Int = 0

    private val refFreqsHz = floatArrayOf(
        25f, 40f, 63f, 100f, 160f, 250f, 400f, 630f,
        1000f, 1600f, 2500f, 4000f, 6300f, 10000f, 16000f
    )

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == currentSessionId) return
        release()
        currentSessionId = audioSessionId
        try { equalizer = Equalizer(0, audioSessionId) } catch (_: Throwable) { equalizer = null }
        try { bassBoost = BassBoost(0, audioSessionId) } catch (_: Throwable) { bassBoost = null }
        try { virtualizer = Virtualizer(0, audioSessionId) } catch (_: Throwable) { virtualizer = null }
        try { loudnessEnhancer = LoudnessEnhancer(audioSessionId) } catch (_: Throwable) { loudnessEnhancer = null }
    }

    fun apply(
        enabled: Boolean,
        bands15Db: List<Float>,
        bassBoostLevel: Float,
        virtualizerLevel: Float,
        loudnessBoostLevel: Float = 0.25f,
        bitPerfect: Boolean = false
    ) {
        try {
            equalizer?.let { eq ->
                eq.enabled = enabled && !bitPerfect
                if (enabled && !bitPerfect && bands15Db.isNotEmpty()) {
                    val range = eq.bandLevelRange
                    val minMb = range[0].toInt()
                    val maxMb = range[1].toInt()
                    val count = eq.numberOfBands.toInt()
                    for (b in 0 until count) {
                        val bandHz = eq.getCenterFreq(b.toShort()) / 1000f
                        val db = interpolateDb(bandHz, bands15Db)
                        val mb = (db * 100f).toInt().coerceIn(minMb, maxMb)
                        eq.setBandLevel(b.toShort(), mb.toShort())
                    }
                }
            }
        } catch (_: Throwable) {}
        try {
            bassBoost?.let { bb ->
                bb.enabled = enabled && !bitPerfect && bassBoostLevel > 0.01f
                if (bb.strengthSupported) {
                    val strength = (bassBoostLevel.coerceIn(0f, 1f) * 1000f).toInt().toShort()
                    bb.setStrength(strength)
                }
            }
        } catch (_: Throwable) {}
        try {
            virtualizer?.let { virt ->
                virt.enabled = enabled && !bitPerfect && virtualizerLevel > 0.01f
                if (virt.strengthSupported) {
                    val strength = (virtualizerLevel.coerceIn(0f, 1f) * 1000f).toInt().toShort()
                    virt.setStrength(strength)
                }
            }
        } catch (_: Throwable) {}
        // Clean LastWave-style loudness amplification (always available unless bit-perfect mode)
        try {
            loudnessEnhancer?.let { le ->
                val active = !bitPerfect && loudnessBoostLevel > 0.01f
                le.enabled = active
                if (active) {
                    // Max +900 mB (+9 dB); apply slight anti-clipping headroom when BassBoost is aggressive
                    val bassHeadroom = if (enabled) (bassBoostLevel.coerceIn(0f, 1f) * 180f).toInt() else 0
                    val gainMb = (loudnessBoostLevel.coerceIn(0f, 1f) * 900f).toInt()
                        .minus(bassHeadroom)
                        .coerceIn(0, 900)
                    le.setTargetGain(gainMb)
                }
            }
        } catch (_: Throwable) {}
    }

    private fun interpolateDb(targetHz: Float, bands15Db: List<Float>): Float {
        if (bands15Db.size < refFreqsHz.size) return bands15Db.firstOrNull() ?: 0f
        val logTarget = ln(targetHz.coerceAtLeast(20f))
        var bestIdx = 0
        var bestDist = Float.MAX_VALUE
        for (i in refFreqsHz.indices) {
            val d = abs(ln(refFreqsHz[i]) - logTarget)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        return bands15Db[bestIdx]
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        currentSessionId = 0
    }
}
