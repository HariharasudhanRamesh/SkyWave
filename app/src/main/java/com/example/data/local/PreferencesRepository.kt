package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentPreset
import com.example.model.AppFontOption
import com.example.model.AppLanguage
import com.example.model.AudioQuality
import com.example.model.BufferPreset
import com.example.model.DacDriverMode
import com.example.model.EqBandMode
import com.example.model.EqPreset
import com.example.model.EqPresetCodec
import com.example.model.HapticStrength
import com.example.model.LyricsAnimationStyle
import com.example.model.LyricsProviderMode
import com.example.model.MiniPlayerTimelineStyle
import com.example.model.NavbarStyle
import com.example.model.PlayerPreferences
import com.example.model.PlayerVisualStyle
import com.example.model.StreamSourcePriority
import com.example.model.ThemeMode
import com.example.model.VideoQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "skywave_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val FONT_OPTION = stringPreferencesKey("font_option")
        val NAVBAR_STYLE = stringPreferencesKey("navbar_style")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val DYNAMIC_ART_TINT = booleanPreferencesKey("dynamic_art_tint")
        val SIGNAL_PATH_BANNER = booleanPreferencesKey("signal_path_banner")
        val COMPACT_CARDS = booleanPreferencesKey("compact_cards")

        val PLAYER_VISUAL_STYLE = stringPreferencesKey("player_visual_style")
        val MINI_TIMELINE_STYLE = stringPreferencesKey("mini_timeline_style")
        val MINI_SWIPE_SKIP = booleanPreferencesKey("mini_swipe_skip")
        val MINI_SWIPE_DISMISS = booleanPreferencesKey("mini_swipe_dismiss")
        val CANVAS_ARTWORK_LOOP = booleanPreferencesKey("canvas_artwork_loop")
        val KEEP_SCREEN_ON_PLAYER = booleanPreferencesKey("keep_screen_on_player")
        val PAUSE_ON_HEADSET_DISCONNECT = booleanPreferencesKey("pause_on_headset_disconnect")

        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val STREAM_PRIORITY = stringPreferencesKey("stream_priority")
        val BIT_PERFECT = booleanPreferencesKey("bit_perfect")
        val DAC_DRIVER = stringPreferencesKey("dac_driver")
        val BUFFER_PRESET = stringPreferencesKey("buffer_preset")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_sec")
        val GAPLESS = booleanPreferencesKey("gapless")
        val NORMALIZE = booleanPreferencesKey("normalize")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val STOP_ON_TASK_CLEAR = booleanPreferencesKey("stop_on_task_clear")
        val PITCH = floatPreferencesKey("playback_pitch")

        val LYRICS_PROVIDER = stringPreferencesKey("lyrics_provider")
        val LYRICS_ANIM_STYLE = stringPreferencesKey("lyrics_anim_style")
        val KARAOKE_SYNC = booleanPreferencesKey("karaoke_sync")
        val ROMANIZATION = booleanPreferencesKey("romanization")
        val TRANSLATION = booleanPreferencesKey("translation")
        val AUTO_SAVE_LYRICS = booleanPreferencesKey("auto_save_lyrics")
        val BLUR_LYRICS = booleanPreferencesKey("blur_lyrics")
        val CONTRIBUTE_LYRICS = booleanPreferencesKey("contribute_lyrics")
        val LYRIC_OFFSET_MS = longPreferencesKey("lyric_offset_ms")
        val LYRIC_FONT_SCALE = floatPreferencesKey("lyric_font_scale")

        val MUSIC_HAPTICS = booleanPreferencesKey("music_haptics")
        val UI_HAPTICS = booleanPreferencesKey("ui_haptics")
        val HAPTIC_STRENGTH = stringPreferencesKey("haptic_strength")

        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_BAND_MODE = stringPreferencesKey("eq_band_mode")
        val EQ_PRESET_ID = stringPreferencesKey("eq_preset_id")
        val EQ_BANDS = stringPreferencesKey("eq_bands_15")
        val CUSTOM_EQ_PRESETS_JSON = stringPreferencesKey("custom_eq_presets_json")
        val BASS_BOOST = floatPreferencesKey("bass_boost")
        val TREBLE_BOOST = floatPreferencesKey("treble_boost")
        val STEREO_BALANCE = floatPreferencesKey("stereo_balance")
        val VIRTUALIZER = floatPreferencesKey("virtualizer")
        val LOUDNESS_BOOST = floatPreferencesKey("loudness_boost")

        val CUSTOM_ADDON_URL = stringPreferencesKey("custom_addon_url")
        val LASTFM_USER = stringPreferencesKey("lastfm_user")
        val LASTFM_ENABLED = booleanPreferencesKey("lastfm_enabled")
        val LB_TOKEN = stringPreferencesKey("listenbrainz_token")
        val LB_ENABLED = booleanPreferencesKey("listenbrainz_enabled")
        val DISCORD_RPC = booleanPreferencesKey("discord_rpc")

        val WAVY_NOTIFICATION = booleanPreferencesKey("wavy_notification")
        val LOCAL_ONLY_PRIVACY = booleanPreferencesKey("local_only_privacy")
        val DISABLE_DIAG_LOGS = booleanPreferencesKey("disable_diag_logs")

        val ORIGIN_ISLAND_ENABLED = booleanPreferencesKey("origin_island_enabled")
        val ORIGIN_ISLAND_WAVEFORM = booleanPreferencesKey("origin_island_waveform")
        val ONBOARDING_PERMS_DONE = booleanPreferencesKey("onboarding_perms_done")

        val GPU_BLUR = booleanPreferencesKey("gpu_blur")
        val EARLY_LYRICS_ANIM = booleanPreferencesKey("early_lyrics_anim")
        val INFINITE_RADIO = booleanPreferencesKey("infinite_radio")
        val AGGRESSIVE_PRECACHE = booleanPreferencesKey("aggressive_precache")

        val LIVE_BG_ENABLED = booleanPreferencesKey("live_bg_enabled")
        val LIVE_BG_THEME_ID = stringPreferencesKey("live_bg_theme_id")
        val LIVE_BG_OPACITY = floatPreferencesKey("live_bg_opacity")

        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_HANDLE = stringPreferencesKey("profile_handle")
        val PROFILE_BADGE = stringPreferencesKey("profile_badge")
        val PROFILE_AVATAR_URI = stringPreferencesKey("profile_avatar_uri")
        val SKIPPED_UPDATE_CODE = intPreferencesKey("skipped_update_version_code")

        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LOCAL_MUSIC_TREE_URI = stringPreferencesKey("local_music_tree_uri")
    }

    val preferences: Flow<PlayerPreferences> = context.dataStore.data.map { p ->
        val bands = p[Keys.EQ_BANDS]
            ?.split(",")
            ?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.size == 15 }
            ?: List(15) { 0f }

        PlayerPreferences(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "") }.getOrDefault(ThemeMode.DARK),
            accentPreset = runCatching { AccentPreset.valueOf(p[Keys.ACCENT_PRESET] ?: "") }.getOrDefault(AccentPreset.SKY_BLUE),
            fontOption = AppFontOption.entries.firstOrNull { it.id == p[Keys.FONT_OPTION] } ?: AppFontOption.PLUS_JAKARTA_SANS,
            navbarStyle = runCatching { NavbarStyle.valueOf(p[Keys.NAVBAR_STYLE] ?: "") }.getOrDefault(NavbarStyle.LIQUID_GLASS),
            glassIntensity = p[Keys.GLASS_INTENSITY] ?: 0.72f,
            dynamicArtTint = p[Keys.DYNAMIC_ART_TINT] ?: true,
            showSignalPathBanner = p[Keys.SIGNAL_PATH_BANNER] ?: true,
            compactTrackCards = p[Keys.COMPACT_CARDS] ?: false,

            playerVisualStyle = runCatching { PlayerVisualStyle.valueOf(p[Keys.PLAYER_VISUAL_STYLE] ?: "") }.getOrDefault(PlayerVisualStyle.IMMERSIVE),
            miniPlayerTimelineStyle = runCatching { MiniPlayerTimelineStyle.valueOf(p[Keys.MINI_TIMELINE_STYLE] ?: "") }.getOrDefault(MiniPlayerTimelineStyle.GLOWING_WAVE),
            miniPlayerSwipeSkip = p[Keys.MINI_SWIPE_SKIP] ?: true,
            miniPlayerSwipeDismiss = p[Keys.MINI_SWIPE_DISMISS] ?: true,
            canvasArtworkLoop = p[Keys.CANVAS_ARTWORK_LOOP] ?: true,
            keepScreenOnPlayer = p[Keys.KEEP_SCREEN_ON_PLAYER] ?: true,
            pauseOnHeadsetDisconnect = p[Keys.PAUSE_ON_HEADSET_DISCONNECT] ?: true,

            audioQuality = runCatching { AudioQuality.valueOf(p[Keys.AUDIO_QUALITY] ?: "") }.getOrDefault(AudioQuality.HIGH),
            videoQuality = runCatching { VideoQuality.valueOf(p[Keys.VIDEO_QUALITY] ?: "") }.getOrDefault(VideoQuality.HD),
            streamSourcePriority = runCatching { StreamSourcePriority.valueOf(p[Keys.STREAM_PRIORITY] ?: "") }.getOrDefault(StreamSourcePriority.AUTO),
            bitPerfectEnabled = p[Keys.BIT_PERFECT] ?: false,
            dacDriverMode = runCatching { DacDriverMode.valueOf(p[Keys.DAC_DRIVER] ?: "") }.getOrDefault(DacDriverMode.ANDROID_MIXER),
            bufferPreset = runCatching { BufferPreset.valueOf(p[Keys.BUFFER_PRESET] ?: "") }.getOrDefault(BufferPreset.NORMAL),
            crossfadeSeconds = p[Keys.CROSSFADE_SEC] ?: 4,
            gaplessPlayback = p[Keys.GAPLESS] ?: true,
            normalizeVolume = p[Keys.NORMALIZE] ?: true,
            skipSilence = p[Keys.SKIP_SILENCE] ?: false,
            stopOnTaskClear = p[Keys.STOP_ON_TASK_CLEAR] ?: true,
            playbackPitch = p[Keys.PITCH] ?: 1.0f,

            lyricsProviderMode = runCatching { LyricsProviderMode.valueOf(p[Keys.LYRICS_PROVIDER] ?: "") }.getOrDefault(LyricsProviderMode.LRCLIB_AUTO),
            lyricsAnimationStyle = runCatching { LyricsAnimationStyle.valueOf(p[Keys.LYRICS_ANIM_STYLE] ?: "") }.getOrDefault(LyricsAnimationStyle.WAVE),
            karaokeWordSync = p[Keys.KARAOKE_SYNC] ?: true,
            showRomanization = p[Keys.ROMANIZATION] ?: true,
            showTranslation = p[Keys.TRANSLATION] ?: true,
            autoSaveLyrics = p[Keys.AUTO_SAVE_LYRICS] ?: true,
            blurInactiveLyrics = p[Keys.BLUR_LYRICS] ?: true,
            contributeLyricsEnabled = p[Keys.CONTRIBUTE_LYRICS] ?: false,
            lyricSyncOffsetMs = p[Keys.LYRIC_OFFSET_MS] ?: 0L,
            lyricFontScale = p[Keys.LYRIC_FONT_SCALE] ?: 1.0f,

            musicHapticsEnabled = p[Keys.MUSIC_HAPTICS] ?: false,
            uiHapticsEnabled = p[Keys.UI_HAPTICS] ?: true,
            hapticStrength = runCatching { HapticStrength.valueOf(p[Keys.HAPTIC_STRENGTH] ?: "") }.getOrDefault(HapticStrength.MEDIUM),

            eqEnabled = p[Keys.EQ_ENABLED] ?: false,
            eqBandMode = runCatching { EqBandMode.valueOf(p[Keys.EQ_BAND_MODE] ?: "") }.getOrDefault(EqBandMode.BAND_10),
            activeEqPresetId = p[Keys.EQ_PRESET_ID] ?: "flat",
            eqBands15 = bands,
            customEqPresetsJson = p[Keys.CUSTOM_EQ_PRESETS_JSON] ?: "",
            bassBoost = p[Keys.BASS_BOOST] ?: 0.15f,
            trebleBoost = p[Keys.TREBLE_BOOST] ?: 0f,
            stereoBalance = p[Keys.STEREO_BALANCE] ?: 0f,
            virtualizer = p[Keys.VIRTUALIZER] ?: 0.25f,
            loudnessBoost = p[Keys.LOUDNESS_BOOST] ?: 0.25f,

            customAddonUrl = p[Keys.CUSTOM_ADDON_URL] ?: "",
            lastFmUsername = p[Keys.LASTFM_USER] ?: "",
            lastFmScrobbleEnabled = p[Keys.LASTFM_ENABLED] ?: false,
            listenBrainzToken = p[Keys.LB_TOKEN] ?: "",
            listenBrainzEnabled = p[Keys.LB_ENABLED] ?: false,
            discordRpcEnabled = p[Keys.DISCORD_RPC] ?: false,

            wavyNotificationEnabled = p[Keys.WAVY_NOTIFICATION] ?: true,
            localOnlyPrivacyMode = p[Keys.LOCAL_ONLY_PRIVACY] ?: false,
            disableDiagnosticLogs = p[Keys.DISABLE_DIAG_LOGS] ?: false,

            originIslandEnabled = p[Keys.ORIGIN_ISLAND_ENABLED] ?: true,
            originIslandShowWaveform = p[Keys.ORIGIN_ISLAND_WAVEFORM] ?: true,
            onboardingPermissionsCompleted = p[Keys.ONBOARDING_PERMS_DONE] ?: false,

            gpuBlurEnabled = p[Keys.GPU_BLUR] ?: true,
            earlyLyricsAnimations = p[Keys.EARLY_LYRICS_ANIM] ?: true,
            infiniteRadioRefill = p[Keys.INFINITE_RADIO] ?: true,
            aggressivePrecache = p[Keys.AGGRESSIVE_PRECACHE] ?: false,

            liveBgEnabled = p[Keys.LIVE_BG_ENABLED] ?: true,
            liveBgThemeId = p[Keys.LIVE_BG_THEME_ID] ?: "default_liquid_wave",
            liveBgOpacity = p[Keys.LIVE_BG_OPACITY] ?: 0.65f,

            profileName = p[Keys.PROFILE_NAME]?.takeIf { it.isNotBlank() } ?: "SkyWave Listener",
            profileHandle = p[Keys.PROFILE_HANDLE]?.takeIf { it.isNotBlank() } ?: "@skywave",
            profileBadge = p[Keys.PROFILE_BADGE]?.takeIf { it.isNotBlank() } ?: "SKYWAVE PRO",
            profileAvatarUri = p[Keys.PROFILE_AVATAR_URI] ?: "",
            skippedUpdateVersionCode = p[Keys.SKIPPED_UPDATE_CODE] ?: -1,

            appLanguage = runCatching { AppLanguage.valueOf(p[Keys.APP_LANGUAGE] ?: "") }.getOrDefault(AppLanguage.EN),
            localMusicTreeUri = p[Keys.LOCAL_MUSIC_TREE_URI] ?: ""
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) { context.dataStore.edit { it[Keys.THEME_MODE] = mode.name } }
    suspend fun setAccentPreset(accent: AccentPreset) { context.dataStore.edit { it[Keys.ACCENT_PRESET] = accent.name } }
    suspend fun setFontOption(font: AppFontOption) { context.dataStore.edit { it[Keys.FONT_OPTION] = font.id } }
    suspend fun setNavbarStyle(style: NavbarStyle) { context.dataStore.edit { it[Keys.NAVBAR_STYLE] = style.name } }
    suspend fun setGlassIntensity(value: Float) { context.dataStore.edit { it[Keys.GLASS_INTENSITY] = value.coerceIn(0.25f, 1.0f) } }
    suspend fun setDynamicArtTint(v: Boolean) { context.dataStore.edit { it[Keys.DYNAMIC_ART_TINT] = v } }
    suspend fun setShowSignalPathBanner(v: Boolean) { context.dataStore.edit { it[Keys.SIGNAL_PATH_BANNER] = v } }
    suspend fun setCompactTrackCards(v: Boolean) { context.dataStore.edit { it[Keys.COMPACT_CARDS] = v } }

    suspend fun setPlayerVisualStyle(s: PlayerVisualStyle) { context.dataStore.edit { it[Keys.PLAYER_VISUAL_STYLE] = s.name } }
    suspend fun setMiniPlayerTimelineStyle(s: MiniPlayerTimelineStyle) { context.dataStore.edit { it[Keys.MINI_TIMELINE_STYLE] = s.name } }
    suspend fun setMiniPlayerSwipeSkip(v: Boolean) { context.dataStore.edit { it[Keys.MINI_SWIPE_SKIP] = v } }
    suspend fun setMiniPlayerSwipeDismiss(v: Boolean) { context.dataStore.edit { it[Keys.MINI_SWIPE_DISMISS] = v } }
    suspend fun setCanvasArtworkLoop(v: Boolean) { context.dataStore.edit { it[Keys.CANVAS_ARTWORK_LOOP] = v } }
    suspend fun setKeepScreenOnPlayer(v: Boolean) { context.dataStore.edit { it[Keys.KEEP_SCREEN_ON_PLAYER] = v } }
    suspend fun setPauseOnHeadsetDisconnect(v: Boolean) { context.dataStore.edit { it[Keys.PAUSE_ON_HEADSET_DISCONNECT] = v } }

    suspend fun setAudioQuality(q: AudioQuality) { context.dataStore.edit { it[Keys.AUDIO_QUALITY] = q.name } }
    suspend fun setVideoQuality(q: VideoQuality) { context.dataStore.edit { it[Keys.VIDEO_QUALITY] = q.name } }
    suspend fun setStreamSourcePriority(p: StreamSourcePriority) { context.dataStore.edit { it[Keys.STREAM_PRIORITY] = p.name } }
    suspend fun setBitPerfect(v: Boolean) { context.dataStore.edit { it[Keys.BIT_PERFECT] = v } }
    suspend fun setDacDriver(d: DacDriverMode) { context.dataStore.edit { it[Keys.DAC_DRIVER] = d.name } }
    suspend fun setBufferPreset(b: BufferPreset) { context.dataStore.edit { it[Keys.BUFFER_PRESET] = b.name } }
    suspend fun setCrossfadeSeconds(sec: Int) { context.dataStore.edit { it[Keys.CROSSFADE_SEC] = sec.coerceIn(0, 12) } }
    suspend fun setGapless(enabled: Boolean) { context.dataStore.edit { it[Keys.GAPLESS] = enabled } }
    suspend fun setNormalize(enabled: Boolean) { context.dataStore.edit { it[Keys.NORMALIZE] = enabled } }
    suspend fun setSkipSilence(enabled: Boolean) { context.dataStore.edit { it[Keys.SKIP_SILENCE] = enabled } }
    suspend fun setStopOnTaskClear(enabled: Boolean) { context.dataStore.edit { it[Keys.STOP_ON_TASK_CLEAR] = enabled } }
    suspend fun setPlaybackPitch(pitch: Float) { context.dataStore.edit { it[Keys.PITCH] = pitch.coerceIn(0.75f, 1.5f) } }

    suspend fun setLyricsProvider(m: LyricsProviderMode) { context.dataStore.edit { it[Keys.LYRICS_PROVIDER] = m.name } }
    suspend fun setLyricsAnimationStyle(s: LyricsAnimationStyle) { context.dataStore.edit { it[Keys.LYRICS_ANIM_STYLE] = s.name } }
    suspend fun setKaraokeWordSync(v: Boolean) { context.dataStore.edit { it[Keys.KARAOKE_SYNC] = v } }
    suspend fun setShowRomanization(enabled: Boolean) { context.dataStore.edit { it[Keys.ROMANIZATION] = enabled } }
    suspend fun setShowTranslation(enabled: Boolean) { context.dataStore.edit { it[Keys.TRANSLATION] = enabled } }
    suspend fun setAutoSaveLyrics(enabled: Boolean) { context.dataStore.edit { it[Keys.AUTO_SAVE_LYRICS] = enabled } }
    suspend fun setBlurInactiveLyrics(v: Boolean) { context.dataStore.edit { it[Keys.BLUR_LYRICS] = v } }
    suspend fun setContributeLyrics(v: Boolean) { context.dataStore.edit { it[Keys.CONTRIBUTE_LYRICS] = v } }
    suspend fun setLyricOffsetMs(offsetMs: Long) { context.dataStore.edit { it[Keys.LYRIC_OFFSET_MS] = offsetMs.coerceIn(-3000L, 3000L) } }
    suspend fun setLyricFontScale(scale: Float) { context.dataStore.edit { it[Keys.LYRIC_FONT_SCALE] = scale.coerceIn(0.8f, 1.4f) } }

    suspend fun setMusicHaptics(v: Boolean) { context.dataStore.edit { it[Keys.MUSIC_HAPTICS] = v } }
    suspend fun setUiHaptics(v: Boolean) { context.dataStore.edit { it[Keys.UI_HAPTICS] = v } }
    suspend fun setHapticStrength(s: HapticStrength) { context.dataStore.edit { it[Keys.HAPTIC_STRENGTH] = s.name } }

    suspend fun setEqEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.EQ_ENABLED] = enabled } }
    suspend fun setEqBandMode(mode: EqBandMode) { context.dataStore.edit { it[Keys.EQ_BAND_MODE] = mode.name } }
    suspend fun saveCustomEqPreset(name: String, bands15: List<Float>, bassBoost: Float, virtualizer: Float) {
        val clean = name.trim().take(28)
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = EqPresetCodec.decode(prefs[Keys.CUSTOM_EQ_PRESETS_JSON].orEmpty()).toMutableList()
            val id = "custom_${System.currentTimeMillis()}"
            current.add(EqPreset(id = id, name = clean, category = "Custom", bands15 = bands15.take(15), bassBoost = bassBoost, virtualizer = virtualizer))
            prefs[Keys.CUSTOM_EQ_PRESETS_JSON] = EqPresetCodec.encode(current.takeLast(16))
            prefs[Keys.EQ_PRESET_ID] = id
            prefs[Keys.EQ_ENABLED] = true
        }
    }
    suspend fun deleteCustomEqPreset(presetId: String) {
        context.dataStore.edit { prefs ->
            val current = EqPresetCodec.decode(prefs[Keys.CUSTOM_EQ_PRESETS_JSON].orEmpty())
            val filtered = current.filterNot { it.id == presetId }
            prefs[Keys.CUSTOM_EQ_PRESETS_JSON] = EqPresetCodec.encode(filtered)
            if (prefs[Keys.EQ_PRESET_ID] == presetId) {
                prefs[Keys.EQ_PRESET_ID] = "flat"
            }
        }
    }
    suspend fun applyEqPreset(preset: EqPreset) {
        context.dataStore.edit {
            it[Keys.EQ_ENABLED] = true
            it[Keys.EQ_PRESET_ID] = preset.id
            it[Keys.EQ_BANDS] = preset.bands15.joinToString(",")
            it[Keys.BASS_BOOST] = preset.bassBoost
            it[Keys.VIRTUALIZER] = preset.virtualizer
        }
    }
    suspend fun setEqBand(index: Int, dbValue: Float, currentBands: List<Float>) {
        if (index !in 0 until 15) return
        val updated = currentBands.toMutableList()
        updated[index] = dbValue.coerceIn(-12f, 12f)
        context.dataStore.edit {
            it[Keys.EQ_ENABLED] = true
            it[Keys.EQ_PRESET_ID] = "custom"
            it[Keys.EQ_BANDS] = updated.joinToString(",")
        }
    }
    suspend fun setBassBoost(value: Float) { context.dataStore.edit { it[Keys.BASS_BOOST] = value.coerceIn(0f, 1f) } }
    suspend fun setTrebleBoost(value: Float) { context.dataStore.edit { it[Keys.TREBLE_BOOST] = value.coerceIn(-1f, 1f) } }
    suspend fun setStereoBalance(value: Float) { context.dataStore.edit { it[Keys.STEREO_BALANCE] = value.coerceIn(-1f, 1f) } }
    suspend fun setVirtualizer(value: Float) { context.dataStore.edit { it[Keys.VIRTUALIZER] = value.coerceIn(0f, 1f) } }
    suspend fun setLoudnessBoost(value: Float) { context.dataStore.edit { it[Keys.LOUDNESS_BOOST] = value.coerceIn(0f, 1f) } }

    suspend fun setCustomAddonUrl(url: String) { context.dataStore.edit { it[Keys.CUSTOM_ADDON_URL] = url.trim() } }
    suspend fun setLastFm(user: String, enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.LASTFM_USER] = user.trim()
            it[Keys.LASTFM_ENABLED] = enabled
        }
    }
    suspend fun setListenBrainz(token: String, enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.LB_TOKEN] = token.trim()
            it[Keys.LB_ENABLED] = enabled
        }
    }
    suspend fun setDiscordRpc(enabled: Boolean) { context.dataStore.edit { it[Keys.DISCORD_RPC] = enabled } }

    suspend fun setWavyNotification(v: Boolean) { context.dataStore.edit { it[Keys.WAVY_NOTIFICATION] = v } }
    suspend fun setLocalOnlyPrivacy(v: Boolean) { context.dataStore.edit { it[Keys.LOCAL_ONLY_PRIVACY] = v } }
    suspend fun setDisableDiagnosticLogs(v: Boolean) { context.dataStore.edit { it[Keys.DISABLE_DIAG_LOGS] = v } }

    suspend fun setOriginIslandEnabled(v: Boolean) { context.dataStore.edit { it[Keys.ORIGIN_ISLAND_ENABLED] = v } }
    suspend fun setOriginIslandShowWaveform(v: Boolean) { context.dataStore.edit { it[Keys.ORIGIN_ISLAND_WAVEFORM] = v } }
    suspend fun setOnboardingPermissionsCompleted(v: Boolean) { context.dataStore.edit { it[Keys.ONBOARDING_PERMS_DONE] = v } }

    suspend fun setGpuBlur(v: Boolean) { context.dataStore.edit { it[Keys.GPU_BLUR] = v } }
    suspend fun setEarlyLyricsAnimations(v: Boolean) { context.dataStore.edit { it[Keys.EARLY_LYRICS_ANIM] = v } }
    suspend fun setInfiniteRadioRefill(v: Boolean) { context.dataStore.edit { it[Keys.INFINITE_RADIO] = v } }
    suspend fun setAggressivePrecache(v: Boolean) { context.dataStore.edit { it[Keys.AGGRESSIVE_PRECACHE] = v } }

    suspend fun setLiveBgEnabled(v: Boolean) { context.dataStore.edit { it[Keys.LIVE_BG_ENABLED] = v } }
    suspend fun setLiveBgThemeId(id: String) { context.dataStore.edit { it[Keys.LIVE_BG_THEME_ID] = id } }
    suspend fun setLiveBgOpacity(v: Float) { context.dataStore.edit { it[Keys.LIVE_BG_OPACITY] = v.coerceIn(0.15f, 0.95f) } }

    suspend fun setProfile(name: String, handle: String, badge: String, avatarUri: String) {
        context.dataStore.edit {
            it[Keys.PROFILE_NAME] = name.trim().ifBlank { "SkyWave Listener" }
            val cleanHandle = handle.trim().removePrefix("@").ifBlank { "skywave" }
            it[Keys.PROFILE_HANDLE] = "@$cleanHandle"
            it[Keys.PROFILE_BADGE] = badge.trim().ifBlank { "SKYWAVE PRO" }
            it[Keys.PROFILE_AVATAR_URI] = avatarUri.trim()
        }
    }
    suspend fun setSkippedUpdateVersionCode(code: Int) {
        context.dataStore.edit { it[Keys.SKIPPED_UPDATE_CODE] = code }
    }

    suspend fun setAppLanguage(lang: AppLanguage) { context.dataStore.edit { it[Keys.APP_LANGUAGE] = lang.name } }
    suspend fun setLocalMusicTreeUri(uri: String) { context.dataStore.edit { it[Keys.LOCAL_MUSIC_TREE_URI] = uri } }
}
