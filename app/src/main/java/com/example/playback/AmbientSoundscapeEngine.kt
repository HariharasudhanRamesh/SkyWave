package com.example.playback

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SoundscapeTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val assetPath: String,
    val accentHex: Long,
    val category: String
)

data class AmbientPreset(
    val id: String,
    val label: String,
    val layers: Map<String, Float>
)

data class AmbientStudioState(
    val activeVolumes: Map<String, Float> = emptyMap(),
    val masterVolume: Float = 0.72f,
    val activePresetId: String? = null,
    val sleepTimerMinutes: Int? = null,
    val sleepRemainingSec: Long? = null,
    val maxLayers: Int = 3
)

/**
 * SkyWave 2027 Offline Ambient & Focus Soundscapes Studio.
 * Plays up to 3 simultaneous high-quality stereo 48 kHz 192 kbps AAC seamless loops
 * directly from bundled APK assets (`assets/soundscapes/`) with zero internet usage!
 */
object AmbientSoundscapeEngine {

    val SOUNDSCAPES: List<SoundscapeTrack> = listOf(
        SoundscapeTrack("rain_glass", "Window Rain", "Soft stereo rain on glass", "soundscapes/rain_glass.m4a", 0xFF38BDF8, "Nature"),
        SoundscapeTrack("ocean_waves", "Ocean Surf", "Rolling deep coastal waves", "soundscapes/ocean_waves.m4a", 0xFF0EA5E9, "Nature"),
        SoundscapeTrack("forest_night", "Midnight Forest", "Night breeze & distant crickets", "soundscapes/forest_night.m4a", 0xFF34D399, "Nature"),
        SoundscapeTrack("fireplace", "Hearth Fireplace", "Warm crackling timber embers", "soundscapes/fireplace.m4a", 0xFFF97316, "Cozy"),
        SoundscapeTrack("thunder_storm", "Rolling Thunder", "Heavy rain & distant thunder", "soundscapes/thunder_storm.m4a", 0xFF818CF8, "Nature"),
        SoundscapeTrack("lofi_vinyl", "Lo-Fi Vinyl Warmth", "Soft Rhodes pad & tape hiss", "soundscapes/lofi_vinyl.m4a", 0xFFA855F7, "Focus"),
        SoundscapeTrack("cosmic_drone", "Cosmic Nebula", "Deep drifting space harmonies", "soundscapes/cosmic_drone.m4a", 0xFF6366F1, "Sleep"),
        SoundscapeTrack("singing_bowl", "432 Hz Bowl", "Tibetan healing overtones", "soundscapes/singing_bowl.m4a", 0xFFFACC15, "Meditation"),
        SoundscapeTrack("night_train", "Midnight Train", "Rhythmic cabin hum & rails", "soundscapes/night_train.m4a", 0xFF22D3EE, "Travel"),
        SoundscapeTrack("cafe_murmur", "Rainy Coffeehouse", "Warm acoustic cafe murmur", "soundscapes/cafe_murmur.m4a", 0xFFFB7185, "Focus"),
        SoundscapeTrack("binaural_focus", "40 Hz Gamma Focus", "200/240 Hz binaural pad (headphones)", "soundscapes/binaural_focus.m4a", 0xFF2DD4BF, "Focus"),
        SoundscapeTrack("sleep_brown", "Velvet Brown Noise", "Ultra-smooth deep sleep blanket", "soundscapes/sleep_brown.m4a", 0xFF64748B, "Sleep"),
        SoundscapeTrack("mountain_stream", "Mountain Stream", "Crisp flowing alpine river waters", "soundscapes/mountain_stream.m4a", 0xFF38BDF8, "Nature"),
        SoundscapeTrack("soft_chimes", "528 Hz Wind Chimes", "Gentle shimmering resonant chimes", "soundscapes/soft_chimes.m4a", 0xFFE879F9, "Meditation"),
        SoundscapeTrack("bamboo_zen", "Bamboo Zen Garden", "Calm resonant wooden chimes & air", "soundscapes/bamboo_zen.m4a", 0xFF10B981, "Meditation"),
        SoundscapeTrack("summer_meadow", "Summer Meadow", "Warm afternoon breeze & field glow", "soundscapes/summer_meadow.m4a", 0xFF84CC16, "Nature"),
        SoundscapeTrack("celestial_choir", "Celestial Choir", "Ethereal harmonic ambient voices", "soundscapes/celestial_choir.m4a", 0xFFA78BFA, "Sleep"),
        SoundscapeTrack("deep_sub_warm", "Deep Sub Warmth", "Low-frequency grounding sub bass", "soundscapes/deep_sub_warm.m4a", 0xFF6366F1, "Sleep"),
        SoundscapeTrack("city_rain_drive", "City Rain Drive", "Late night highway hum & soft rain", "soundscapes/city_rain_drive.m4a", 0xFF06B6D4, "Travel"),
        SoundscapeTrack("tibetan_drone", "Tibetan Temple Drone", "Deep 108 Hz resonant meditation drone", "soundscapes/tibetan_drone.m4a", 0xFFF59E0B, "Meditation")
    )

    val PRESETS: List<AmbientPreset> = listOf(
        AmbientPreset("rainy_study", "Rainy Study", mapOf("rain_glass" to 0.65f, "lofi_vinyl" to 0.55f, "cafe_murmur" to 0.35f)),
        AmbientPreset("deep_sleep", "Deep Sleep 432Hz", mapOf("sleep_brown" to 0.60f, "singing_bowl" to 0.40f, "ocean_waves" to 0.35f)),
        AmbientPreset("cosmic_code", "Cosmic Flow", mapOf("cosmic_drone" to 0.55f, "binaural_focus" to 0.50f, "rain_glass" to 0.25f)),
        AmbientPreset("hearth_storm", "Cozy Storm", mapOf("fireplace" to 0.72f, "thunder_storm" to 0.55f)),
        AmbientPreset("night_express", "Night Express", mapOf("night_train" to 0.65f, "rain_glass" to 0.45f, "lofi_vinyl" to 0.30f))
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val players = mutableMapOf<String, MediaPlayer>()
    private var sleepJob: Job? = null

    private val _state = MutableStateFlow(AmbientStudioState())
    val state: StateFlow<AmbientStudioState> = _state.asStateFlow()

    fun toggleSound(context: Context, id: String, defaultVolume: Float = 0.62f) {
        if (_state.value.activeVolumes.containsKey(id)) {
            stopSound(id)
        } else {
            val active = _state.value.activeVolumes
            if (active.size >= _state.value.maxLayers) {
                val oldestKey = active.keys.firstOrNull()
                if (oldestKey != null) stopSound(oldestKey)
            }
            startSound(context, id, defaultVolume)
        }
    }

    fun startSound(context: Context, id: String, volume: Float) {
        val spec = SOUNDSCAPES.firstOrNull { it.id == id } ?: return
        val clampedVol = volume.coerceIn(0.02f, 1f)
        val existing = players[id]
        if (existing != null) {
            runCatching {
                val gain = clampedVol * _state.value.masterVolume
                existing.setVolume(gain, gain)
                if (!existing.isPlaying) existing.start()
            }
            _state.update { it.copy(activeVolumes = it.activeVolumes + (id to clampedVol), activePresetId = null) }
            return
        }
        runCatching {
            val afd = context.applicationContext.assets.openFd(spec.assetPath)
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = true
                val gain = clampedVol * _state.value.masterVolume
                setVolume(gain, gain)
                prepare()
                start()
            }
            players[id] = mp
            _state.update { it.copy(activeVolumes = it.activeVolumes + (id to clampedVol)) }
        }
    }

    fun setLayerVolume(id: String, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        if (clamped <= 0.01f) {
            stopSound(id)
            return
        }
        players[id]?.let { mp ->
            runCatching {
                val gain = clamped * _state.value.masterVolume
                mp.setVolume(gain, gain)
            }
        }
        _state.update { it.copy(activeVolumes = it.activeVolumes + (id to clamped)) }
    }

    fun setMasterVolume(master: Float) {
        val clamped = master.coerceIn(0f, 1f)
        _state.update { it.copy(masterVolume = clamped) }
        _state.value.activeVolumes.forEach { (id, vol) ->
            players[id]?.let { mp ->
                runCatching {
                    val gain = vol * clamped
                    mp.setVolume(gain, gain)
                }
            }
        }
    }

    fun applyPreset(context: Context, preset: AmbientPreset) {
        stopAll()
        preset.layers.entries.take(_state.value.maxLayers).forEach { (id, vol) ->
            startSound(context, id, vol)
        }
        _state.update { it.copy(activePresetId = preset.id) }
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerMinutes = null, sleepRemainingSec = null) }
            return
        }
        var remaining = minutes * 60L
        _state.update { it.copy(sleepTimerMinutes = minutes, sleepRemainingSec = remaining) }
        sleepJob = scope.launch {
            while (remaining > 0L && isActive) {
                delay(1000L)
                remaining -= 1L
                _state.update { it.copy(sleepRemainingSec = remaining) }
            }
            if (isActive) {
                stopAll()
                _state.update { it.copy(sleepTimerMinutes = null, sleepRemainingSec = null) }
            }
        }
    }

    fun stopSound(id: String) {
        players.remove(id)?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        _state.update { it.copy(activeVolumes = it.activeVolumes - id, activePresetId = null) }
    }

    fun stopAll() {
        sleepJob?.cancel()
        sleepJob = null
        val copy = players.values.toList()
        players.clear()
        copy.forEach { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        _state.update {
            it.copy(
                activeVolumes = emptyMap(),
                activePresetId = null,
                sleepTimerMinutes = null,
                sleepRemainingSec = null
            )
        }
    }
}
