package com.example.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.ln

@Immutable
data class AudioEffectsCapabilities(
    val attachedSessionId: Int = 0,
    val eqSupported: Boolean = false,
    val hardwareBandCount: Int = 0,
    val minDb: Float = -12f,
    val maxDb: Float = 12f,
    val bassBoostSupported: Boolean = false,
    val virtualizerSupported: Boolean = false,
    val loudnessEnhancerSupported: Boolean = false,
    val stereoBalanceSupported: Boolean = true
)

/**
 * Hardware-backed Android audio FX & amplification pipeline attached to ExoPlayer's audioSessionId.
 * Combines Equalizer (5 / 10 / 15-band interpolation with Treble shelf), BassBoost,
 * Spatial Virtualizer, and LoudnessEnhancer (clean +0 to +9 dB output gain with soft
 * anti-clipping headroom). Exposes real device hardware capabilities — never simulates
 * unavailable audio effects.
 */
class AudioEffectsController {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var currentSessionId: Int = 0

    private val _capabilities = MutableStateFlow(AudioEffectsCapabilities())
    val capabilities: StateFlow<AudioEffectsCapabilities> = _capabilities.asStateFlow()

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == currentSessionId) return
        release()
        currentSessionId = audioSessionId
        try { equalizer = Equalizer(0, audioSessionId) } catch (_: Throwable) { equalizer = null }
        try { bassBoost = BassBoost(0, audioSessionId) } catch (_: Throwable) { bassBoost = null }
        try { virtualizer = Virtualizer(0, audioSessionId) } catch (_: Throwable) { virtualizer = null }
        try { loudnessEnhancer = LoudnessEnhancer(audioSessionId) } catch (_: Throwable) { loudnessEnhancer = null }

        val eq = equalizer
        val range = runCatching { eq?.bandLevelRange }.getOrNull()
        _capabilities.value = AudioEffectsCapabilities(
            attachedSessionId = audioSessionId,
            eqSupported = eq != null && runCatching { eq.numberOfBands > 0 }.getOrDefault(false),
            hardwareBandCount = runCatching { eq?.numberOfBands?.toInt() ?: 0 }.getOrDefault(0),
            minDb = (range?.getOrNull(0)?.toFloat() ?: -1200f) / 100f,
            maxDb = (range?.getOrNull(1)?.toFloat() ?: 1200f) / 100f,
            bassBoostSupported = bassBoost != null && runCatching { bassBoost?.strengthSupported == true }.getOrDefault(false),
            virtualizerSupported = virtualizer != null && runCatching { virtualizer?.strengthSupported == true }.getOrDefault(false),
            loudnessEnhancerSupported = loudnessEnhancer != null,
            stereoBalanceSupported = true
        )
    }

    fun apply(
        enabled: Boolean,
        bands15Db: List<Float>,
        bassBoostLevel: Float,
        virtualizerLevel: Float,
        loudnessBoostLevel: Float = 0.25f,
        trebleBoostLevel: Float = 0f,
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
                        val baseDb = interpolateDbForFreq(bandHz, bands15Db)
                        val trebleOffset = effectiveTrebleOffsetDb(bandHz, trebleBoostLevel)
                        val mb = ((baseDb + trebleOffset) * 100f).toInt().coerceIn(minMb, maxMb)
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
        // Clean loudness amplification (always available unless bit-perfect mode)
        try {
            loudnessEnhancer?.let { le ->
                val active = !bitPerfect && loudnessBoostLevel > 0.01f
                le.enabled = active
                if (active) {
                    // Max +900 mB (+9 dB); apply slight anti-clipping headroom when BassBoost/Treble is aggressive
                    val bassHeadroom = if (enabled) (bassBoostLevel.coerceIn(0f, 1f) * 180f).toInt() else 0
                    val trebleHeadroom = if (enabled && trebleBoostLevel > 0f) (trebleBoostLevel.coerceIn(0f, 1f) * 120f).toInt() else 0
                    val gainMb = (loudnessBoostLevel.coerceIn(0f, 1f) * 900f).toInt()
                        .minus(bassHeadroom)
                        .minus(trebleHeadroom)
                        .coerceIn(0, 900)
                    le.setTargetGain(gainMb)
                }
            }
        } catch (_: Throwable) {}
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
        _capabilities.value = AudioEffectsCapabilities()
    }

    companion object {
        val REF_FREQS_HZ = floatArrayOf(
            25f, 40f, 63f, 100f, 160f, 250f, 400f, 630f,
            1000f, 1600f, 2500f, 4000f, 6300f, 10000f, 16000f
        )

        /**
         * Maps any hardware equalizer band center frequency onto the nearest log-spaced
         * reference band inside our 15-band curve.
         */
        fun interpolateDbForFreq(targetHz: Float, bands15Db: List<Float>): Float {
            if (bands15Db.isEmpty()) return 0f
            if (bands15Db.size < REF_FREQS_HZ.size) return bands15Db.first()
            val logTarget = ln(targetHz.coerceAtLeast(20f))
            var bestIdx = 0
            var bestDist = Float.MAX_VALUE
            for (i in REF_FREQS_HZ.indices) {
                val d = abs(ln(REF_FREQS_HZ[i]) - logTarget)
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = i
                }
            }
            return bands15Db[bestIdx]
        }

        /**
         * Applies a smooth high-shelf treble offset (-6..+6 dB) above 2.5 kHz.
         */
        fun effectiveTrebleOffsetDb(bandHz: Float, trebleBoost: Float): Float {
            val clamped = trebleBoost.coerceIn(-1f, 1f)
            if (abs(clamped) < 0.01f) return 0f
            val weight = when {
                bandHz >= 8000f -> 1.0f
                bandHz >= 4000f -> 0.72f
                bandHz >= 2500f -> 0.35f
                else -> 0f
            }
            return clamped * 6f * weight
        }

        /**
         * Linear attenuation stereo L/R balance gains for [-1.0 (Left) .. +1.0 (Right)].
         */
        fun computeStereoGains(balance: Float): Pair<Float, Float> {
            val b = balance.coerceIn(-1f, 1f)
            val left = if (b > 0f) (1f - b).coerceIn(0f, 1f) else 1f
            val right = if (b < 0f) (1f + b).coerceIn(0f, 1f) else 1f
            return left to right
        }
    }
}
