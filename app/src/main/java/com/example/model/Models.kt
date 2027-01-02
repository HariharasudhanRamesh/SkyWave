package com.example.model

enum class MediaItemType {
    SONG,
    VIDEO,
    PODCAST,
    ALBUM,
    PLAYLIST,
    ARTIST
}

data class TrackItem(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val thumbnailUrl: String = "",
    val durationSec: Long = 0L,
    val isVideo: Boolean = false,
    val type: MediaItemType = if (isVideo) MediaItemType.VIDEO else MediaItemType.SONG,
    val browseId: String? = null,
    val subtitle: String = "",
    val views: String = "",
    val isLive: Boolean = false,
    val localPath: String? = null,
    val localLyricsPath: String? = null
) {
    val displaySubtitle: String
        get() = when {
            artist.isNotBlank() && album.isNotBlank() -> "$artist • $album"
            artist.isNotBlank() -> artist
            subtitle.isNotBlank() -> subtitle
            else -> if (isVideo) "Music Video" else "Track"
        }

    val highResThumbnail: String
        get() = upgradeThumbnailUrl(thumbnailUrl)
}

fun upgradeThumbnailUrl(url: String): String {
    if (url.isBlank()) return url
    if (url.startsWith("content://") || url.startsWith("file://")) return url
    return url
        .replace(Regex("=w\\d+-h\\d+[^&]*"), "=w544-h544-l90-rj")
        .replace(Regex("=s\\d+[^&]*"), "=s544-c-k-c0x00ffffff-no-rj")
        .replace("http://", "https://")
}

data class HomeSection(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val items: List<TrackItem>,
    val isVideoRow: Boolean = false,
    val isGridStyle: Boolean = false
)

enum class SearchFilter(val label: String, val params: String?, val heroBadge: String) {
    ALL("All", null, "TOP RESULT"),
    SONGS("Songs", "EgWKAQIIAWoKEAMQBBAJEAoQBQ%3D%3D", "TOP SONG"),
    VIDEOS("Videos", "EgWKAQIQAWoKEAMQBBAJEAoQBQ%3D%3D", "TOP VIDEO"),
    LIVE("Live", "EgJAAQ%3D%3D", "LIVE NOW"),
    PODCASTS("Podcasts", "EgWKAQJQAWoKEAMQBBAJEAoQBQ%3D%3D", "TOP PODCAST"),
    ARTISTS("Artists", "EgWKAQIgAWoKEAMQBBAJEAoQBQ%3D%3D", "TOP ARTIST"),
    ALBUMS("Albums", "EgWKAQIYAWoKEAMQBBAJEAoQBQ%3D%3D", "TOP ALBUM"),
    PLAYLISTS("Playlists", "EgeKAQQoAEABagoQAxAEEAkQChAF", "TOP PLAYLIST"),
    LOCAL("Local", null, "LOCAL")
}

data class SearchPage(
    val items: List<TrackItem>,
    val continuationToken: String? = null
)

data class ExploreGenreChip(
    val title: String,
    val query: String,
    val browseId: String? = null,
    val params: String? = null,
    val accentHex: Long = 0xFF38BDF8
)

enum class CollectionType {
    ALBUM,
    PLAYLIST,
    ARTIST
}

data class CollectionDetail(
    val browseId: String,
    val title: String,
    val subtitle: String,
    val description: String = "",
    val thumbnailUrl: String = "",
    val type: CollectionType = CollectionType.PLAYLIST,
    val tracks: List<TrackItem> = emptyList()
)

data class StreamFormat(
    val url: String,
    val mimeType: String,
    val bitrate: Int,
    val qualityLabel: String = "",
    val codec: String = "",
    val sampleRate: Int = 48000,
    val isVideo: Boolean = false,
    val width: Int = 0,
    val height: Int = 0,
    val contentLength: Long = 0L,
    val sourceName: String = "YouTube Music",
    val userAgent: String = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36",
    val referer: String? = null,
    val isVideoOnly: Boolean = false
) {
    val isHls: Boolean
        get() = mimeType.contains("mpegurl", ignoreCase = true) || url.contains(".m3u8", ignoreCase = true)

    val qualityBadge: String
        get() {
            val kbps = if (bitrate > 0) "${bitrate / 1000} kbps" else ""
            return if (isVideo) {
                listOfNotNull(
                    qualityLabel.takeIf { it.isNotBlank() },
                    codec.uppercase().takeIf { it.isNotBlank() }
                ).joinToString(" • ").ifBlank { if (isHls) "HLS Video" else "Video Stream" }
            } else {
                listOfNotNull(
                    codec.uppercase().takeIf { it.isNotBlank() } ?: "AUDIO",
                    kbps.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
            }
        }
}

data class StreamResult(
    val videoId: String,
    val audioStream: StreamFormat?,
    val videoStream: StreamFormat?,
    val fallbackAudioStreams: List<StreamFormat> = emptyList(),
    val pairedAudioForVideo: StreamFormat? = audioStream,
    val durationSec: Long = 0L,
    val title: String = "",
    val author: String = "",
    val thumbnailUrl: String = "",
    val sourceClient: String = "InnerTube",
    val resolvedAtMs: Long = System.currentTimeMillis()
)

data class StreamDiagnosticEntry(
    val timestampMs: Long = System.currentTimeMillis(),
    val trackId: String,
    val trackTitle: String,
    val stage: String,
    val source: String,
    val httpCode: Int? = null,
    val detail: String,
    val isSuccess: Boolean
)

data class WordTimestamp(
    val startMs: Long,
    val text: String
)

data class LyricLine(
    val timeMs: Long,
    val text: String,
    val words: List<WordTimestamp> = emptyList(),
    val romanized: String? = null,
    val translation: String? = null
)

data class LyricsData(
    val trackId: String,
    val syncedLines: List<LyricLine> = emptyList(),
    val plainLyrics: String = "",
    val source: String = "LRCLIB",
    val isSynced: Boolean = syncedLines.isNotEmpty()
)

data class EqPreset(
    val id: String,
    val name: String,
    val category: String,
    val bands15: List<Float>,
    val bassBoost: Float = 0f,
    val virtualizer: Float = 0f
)

sealed class DownloadStatus {
    data object Idle : DownloadStatus()
    data object Queued : DownloadStatus()
    data class Downloading(val progress: Float) : DownloadStatus()
    data class Paused(val progress: Float) : DownloadStatus()
    data object Completed : DownloadStatus()
    data class Failed(val reason: String) : DownloadStatus()
}

enum class EqBandMode(val label: String, val indices: List<Int>) {
    BAND_5("5-Band", listOf(2, 5, 8, 11, 13)),
    BAND_10("10-Band", listOf(1, 2, 3, 5, 6, 8, 9, 11, 12, 14)),
    BAND_15("15-Band", (0 until 15).toList())
}

object EqPresetCodec {
    private fun esc(s: String): String = s.replace("\\", "\\\\").replace("|", "\\p").replace("\n", "\\n")
    private fun unesc(s: String): String = s.replace("\\n", "\n").replace("\\p", "|").replace("\\\\", "\\")

    fun encode(presets: List<EqPreset>): String =
        presets.joinToString("\n") { p ->
            val bands = List(15) { idx -> p.bands15.getOrElse(idx) { 0f }.coerceIn(-12f, 12f) }
                .joinToString(",")
            listOf(
                esc(p.id),
                esc(p.name),
                esc(p.category),
                p.bassBoost.coerceIn(0f, 1f).toString(),
                p.virtualizer.coerceIn(0f, 1f).toString(),
                bands
            ).joinToString("|")
        }

    fun decode(raw: String): List<EqPreset> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 6) return@mapNotNull null
                val id = unesc(parts[0]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val name = unesc(parts[1]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val category = unesc(parts[2]).ifBlank { "Custom" }
                val bass = parts[3].toFloatOrNull()?.coerceIn(0f, 1f) ?: 0f
                val virt = parts[4].toFloatOrNull()?.coerceIn(0f, 1f) ?: 0f
                val bTokens = parts[5].split(",")
                val bands = List(15) { idx -> bTokens.getOrNull(idx)?.toFloatOrNull()?.coerceIn(-12f, 12f) ?: 0f }
                EqPreset(id = id, name = name, category = category, bands15 = bands, bassBoost = bass, virtualizer = virt)
            }
            .toList()
    }
}

enum class AudioQuality(val label: String, val targetBitrate: Int) {
    DATA_SAVER("Data Saver (64 kbps)", 64_000),
    STANDARD("Standard (128 kbps)", 128_000),
    HIGH("High (256 kbps)", 256_000),
    LOSSLESS_PREF("Hi-Res / 320k Preferred", 512_000)
}

enum class VideoQuality(val label: String, val maxHeight: Int) {
    AUTO("Auto", 720),
    LOW("360p", 360),
    MEDIUM("480p", 480),
    HD("720p HD", 720),
    FULL_HD("1080p Full HD", 1080)
}

enum class StreamSourcePriority(val label: String, val description: String) {
    AUTO("Auto (Best Available)", "InnerTube + Piped + Invidious + Saavn 320k"),
    SAAVN_FIRST("Saavn 320k First", "Fast unblocked AAC 320 kbps for songs, YT for video"),
    YOUTUBE_FIRST("YouTube InnerTube", "Direct YouTube Music extraction first"),
    PIPED_FIRST("Piped Mirrors", "Proxy streams through public Piped instances"),
    INVIDIOUS_FIRST("Invidious Mirrors", "Proxy streams through Invidious API instances")
}

enum class DacDriverMode(val label: String, val description: String) {
    ANDROID_MIXER("Standard Android AudioTrack", "Compatible with all speakers & Bluetooth"),
    BIT_PERFECT_MIXER("Android Bit-Perfect Mixer", "Requests native sample rate (Android 14+)"),
    USBDEVFS_EXCLUSIVE("usbdevfs Direct USB DAC", "Exclusive direct mode for supported USB DACs")
}

enum class BufferPreset(val label: String, val maxBufferMs: Int, val minBufferMs: Int, val playBufferMs: Int = 1_500) {
    SMALL("Low Latency (15s)", 15_000, 5_000, 1_000),
    NORMAL("Balanced (30s)", 30_000, 10_000, 1_500),
    LARGE("Smooth (60s)", 60_000, 15_000, 2_000),
    AUDIOPHILE("Audiophile (120s)", 120_000, 25_000, 2_500)
}

enum class LyricsProviderMode(val label: String) {
    LRCLIB_AUTO("LRCLIB Auto (Synced + Plain)"),
    LRCLIB_SYNCED("Synced LRC Only"),
    OFFLINE_FIRST("Offline .lrc First")
}

enum class LyricsAnimationStyle(val label: String, val description: String) {
    WAVE("Wave", "Springy wave glow across active words"),
    CLASSIC("Classic", "Crisp centered fade highlight"),
    HALO("Halo", "Soft ambient sky-blue aura spotlight")
}

enum class ThemeMode(val label: String) {
    DARK("Midnight Glass"),
    OLED("OLED Black"),
    LIGHT("Sky Daylight"),
    SYSTEM("Follow System")
}

enum class NavbarStyle(val label: String) {
    LIQUID_GLASS("Liquid Glass Pill"),
    CLASSIC_M3("Classic Bar"),
    COMPACT("Compact Floating")
}

enum class MiniPlayerTimelineStyle(val label: String) {
    SLIM_BAR("Slim Bar"),
    GLOWING_WAVE("Glowing Wave"),
    SEGMENTED("Segmented"),
    MINIMAL("Minimal")
}

enum class PlayerVisualStyle(val label: String) {
    IMMERSIVE("Immersive Glass"),
    VINYL_ORBIT("Vinyl Orbit"),
    STUDIO_FLAT("Studio Crisp")
}

enum class HapticStrength(val label: String, val amplitude: Int) {
    SUBTLE("Subtle", 55),
    MEDIUM("Medium", 110),
    STRONG("Strong", 180)
}

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "English"),
    TA("ta", "தமிழ் (Tamil)"),
    HI("hi", "हिन्दी (Hindi)"),
    TE("te", "తెలుగు (Telugu)"),
    ML("ml", "മലയാളം (Malayalam)"),
    KN("kn", "ಕನ್ನಡ (Kannada)"),
    BN("bn", "বাংলা (Bengali)"),
    MR("mr", "मराठी (Marathi)"),
    GU("gu", "ગુજરાતી (Gujarati)"),
    PA("pa", "ਪੰਜਾਬੀ (Punjabi)"),
    OR("or", "ଓଡ଼ିଆ (Odia)"),
    AS("as", "অসমীয়া (Assamese)"),
    UR("ur", "اردو (Urdu)")
}

enum class StatsRange(val label: String, val days: Int?) {
    WEEK("7 Days", 7),
    MONTH("30 Days", 30),
    ALL("All Time", null)
}

enum class IntegrationStatus(val label: String) {
    UNCONFIGURED("Not set"),
    VALIDATING("Checking…"),
    VERIFIED("Verified"),
    REJECTED("Key rejected")
}

enum class AccentPreset(
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val containerHex: Long
) {
    SKY_BLUE("Sky Blue", 0xFF38BDF8, 0xFF7DD3FC, 0xFF0C4A6E),
    WARM_MONET("Monet Champagne", 0xFFE8D5B7, 0xFFF3E4CC, 0xFF33291E),
    LIME_PULSE("Lime Pulse", 0xFFC9FB00, 0xFFD9FF4D, 0xFF2B3600),
    ICE_CYAN("Ice Cyan", 0xFF22D3EE, 0xFF67E8F9, 0xFF164E63),
    OCEAN_AZURE("Ocean Azure", 0xFF0EA5E9, 0xFF38BDF8, 0xFF075985),
    GLACIAL_BLUE("Glacial Blue", 0xFF60A5FA, 0xFF93C5FD, 0xFF1E3A8A)
}

/**
 * Complete 20-font picker matching LastWave-Native v5.5.0.
 */
enum class AppFontOption(val id: String, val label: String, val description: String) {
    GOOGLE_SANS_FLEX("google_sans_flex", "Google Sans Flex", "Adaptive geometric flagship"),
    SYSTEM_DEFAULT("system_default", "System Default", "Device native typeface"),
    INTER("inter", "Inter", "Crisp studio UI"),
    PLUS_JAKARTA_SANS("plus_jakarta_sans", "Plus Jakarta Sans", "Clean geometric default"),
    DM_SANS("dm_sans", "DM Sans", "Balanced editorial"),
    MANROPE("manrope", "Manrope", "Soft audiophile clarity"),
    OUTFIT("outfit", "Outfit", "Modern expressive round"),
    SPACE_GROTESK("space_grotesk", "Space Grotesk", "Futuristic tech display"),
    RED_HAT_DISPLAY("red_hat_display", "Red Hat Display", "Sharp architectural sans"),
    RUBIK("rubik", "Rubik", "Rounded friendly neo-grotesk"),
    WORK_SANS("work_sans", "Work Sans", "Clean screen readability"),
    IBM_PLEX_SANS("ibm_plex_sans", "IBM Plex Sans", "Technical humanist clarity"),
    MONTSERRAT("montserrat", "Montserrat", "Bold poster geometry"),
    NUNITO("nunito", "Nunito", "Warm rounded terminals"),
    QUICKSAND("quicksand", "Quicksand", "Airy minimalist curves"),
    RALAWAY("raleway", "Raleway", "Sleek editorial display"),
    BRICOLAGE_GROTESQUE("bricolage_grotesque", "Bricolage Grotesque", "Playful expressive contrast"),
    FRAUNCES("fraunces", "Fraunces", "Soft optical serif"),
    PLAYFAIR_DISPLAY("playfair_display", "Playfair Display", "Classic serif elegance"),
    SPACE_MONO("space_mono", "Space Mono", "Precision retro monospace")
}

enum class PlaybackMode {
    AUDIO,
    VIDEO
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

data class ListeningStats(
    val totalPlays: Int = 0,
    val totalMinutes: Long = 0L,
    val uniqueArtists: Int = 0,
    val uniqueTracks: Int = 0,
    val topArtists: List<Pair<String, Int>> = emptyList(),
    val topAlbums: List<Pair<String, Int>> = emptyList(),
    val topTracks: List<Pair<TrackItem, Int>> = emptyList(),
    val weekdayCounts: List<Int> = List(7) { 0 },
    val activeDaysCount: Int = 0,
    val streakDays: Int = 0,
    val musicPersonality: String = "Wave Explorer",
    val musicAge: Int = 22
)

data class SourceHealth(
    val name: String,
    val isOnline: Boolean,
    val latencyMs: Long,
    val detail: String
)

data class PlayerPreferences(
    // Appearance
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.SKY_BLUE,
    val fontOption: AppFontOption = AppFontOption.PLUS_JAKARTA_SANS,
    val navbarStyle: NavbarStyle = NavbarStyle.LIQUID_GLASS,
    val glassIntensity: Float = 0.72f,
    val dynamicArtTint: Boolean = true,
    val showSignalPathBanner: Boolean = true,
    val compactTrackCards: Boolean = false,
    // Player & MiniPlayer
    val playerVisualStyle: PlayerVisualStyle = PlayerVisualStyle.IMMERSIVE,
    val miniPlayerTimelineStyle: MiniPlayerTimelineStyle = MiniPlayerTimelineStyle.GLOWING_WAVE,
    val miniPlayerSwipeSkip: Boolean = true,
    val miniPlayerSwipeDismiss: Boolean = true,
    val canvasArtworkLoop: Boolean = true,
    val keepScreenOnPlayer: Boolean = true,
    val pauseOnHeadsetDisconnect: Boolean = true,
    // Playback & Audio
    val audioQuality: AudioQuality = AudioQuality.HIGH,
    val videoQuality: VideoQuality = VideoQuality.HD,
    val streamSourcePriority: StreamSourcePriority = StreamSourcePriority.AUTO,
    val bitPerfectEnabled: Boolean = false,
    val dacDriverMode: DacDriverMode = DacDriverMode.ANDROID_MIXER,
    val bufferPreset: BufferPreset = BufferPreset.NORMAL,
    val crossfadeSeconds: Int = 4,
    val gaplessPlayback: Boolean = true,
    val normalizeVolume: Boolean = true,
    val skipSilence: Boolean = false,
    val stopOnTaskClear: Boolean = false,
    val playbackPitch: Float = 1.0f,
    // Lyrics
    val lyricsProviderMode: LyricsProviderMode = LyricsProviderMode.LRCLIB_AUTO,
    val lyricsAnimationStyle: LyricsAnimationStyle = LyricsAnimationStyle.WAVE,
    val karaokeWordSync: Boolean = true,
    val showRomanization: Boolean = true,
    val showTranslation: Boolean = true,
    val autoSaveLyrics: Boolean = true,
    val blurInactiveLyrics: Boolean = true,
    val contributeLyricsEnabled: Boolean = false,
    val lyricSyncOffsetMs: Long = 0L,
    val lyricFontScale: Float = 1.0f,
    // Music Haptics (disabled by default matching LastWave v5.5.0)
    val musicHapticsEnabled: Boolean = false,
    val uiHapticsEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    // Equalizer & Amplification
    val eqEnabled: Boolean = false,
    val eqBandMode: EqBandMode = EqBandMode.BAND_10,
    val activeEqPresetId: String = "flat",
    val eqBands15: List<Float> = List(15) { 0f },
    val customEqPresetsJson: String = "",
    val bassBoost: Float = 0.15f,
    val trebleBoost: Float = 0f,
    val stereoBalance: Float = 0f,
    val virtualizer: Float = 0.25f,
    val loudnessBoost: Float = 0.25f,
    // Addons & Integrations
    val customAddonUrl: String = "",
    val lastFmUsername: String = "",
    val lastFmScrobbleEnabled: Boolean = false,
    val listenBrainzToken: String = "",
    val listenBrainzEnabled: Boolean = false,
    val discordRpcEnabled: Boolean = false,
    // Notifications & Privacy
    val wavyNotificationEnabled: Boolean = true,
    val localOnlyPrivacyMode: Boolean = false,
    val disableDiagnosticLogs: Boolean = false,
    // Vivo Origin Island & Permissions Onboarding
    val originIslandEnabled: Boolean = true,
    val originIslandShowWaveform: Boolean = true,
    val onboardingPermissionsCompleted: Boolean = false,
    // Experimental
    val gpuBlurEnabled: Boolean = true,
    val earlyLyricsAnimations: Boolean = true,
    val infiniteRadioRefill: Boolean = true,
    val aggressivePrecache: Boolean = false,
    // Live Animated Background (40 curated themes)
    val liveBgEnabled: Boolean = true,
    val liveBgThemeId: String = "default_liquid_wave",
    val liveBgOpacity: Float = 0.65f,
    // Profile & Update Preferences (v1.8.0)
    val profileName: String = "SkyWave Listener",
    val profileHandle: String = "@skywave",
    val profileBadge: String = "SKYWAVE PRO",
    val profileAvatarUri: String = "",
    val skippedUpdateVersionCode: Int = -1,
    // Language & Local SAF
    val appLanguage: AppLanguage = AppLanguage.EN,
    val localMusicTreeUri: String = ""
)

data class MoodCategory(
    val title: String,
    val query: String,
    val accentHex: Long
)

val DEFAULT_MOOD_CATEGORIES = listOf(
    MoodCategory("Pop", "top pop hit songs", 0xFF38BDF8),
    MoodCategory("Rock", "rock anthems classic modern hits", 0xFF0EA5E9),
    MoodCategory("Hip-Hop", "hip hop rap hits", 0xFF0284C7),
    MoodCategory("Lo-Fi", "chill lofi beats relax", 0xFF22D3EE),
    MoodCategory("Electronic", "electronic edm festival hits", 0xFF06B6D4),
    MoodCategory("Indie", "indie alternative fresh songs", 0xFF60A5FA),
    MoodCategory("R&B", "rnb soul smooth songs", 0xFF818CF8),
    MoodCategory("Bollywood", "latest hindi bollywood hits", 0xFF0EA5E9),
    MoodCategory("Jazz", "smooth jazz instrumental lounge", 0xFF38BDF8),
    MoodCategory("Metal", "heavy metal rock workout hits", 0xFF334155),
    MoodCategory("Acoustic", "unplugged acoustic covers", 0xFF7DD3FC),
    MoodCategory("Chill", "chill vibes relax music", 0xFF22D3EE),
    MoodCategory("Anime", "anime ost openings jpop hits", 0xFFA78BFA),
    MoodCategory("Classical", "modern piano classical", 0xFF60A5FA),
    MoodCategory("Synthwave", "synthwave retro night drive", 0xFF0369A1)
)

val BUILT_IN_EQ_PRESETS = listOf(
    EqPreset("flat", "Flat", "Studio", List(15) { 0f }, 0f, 0f),
    EqPreset(
        "sky_spatial", "Sky Spatial", "Signature",
        listOf(3f, 2.5f, 1.5f, 0.5f, -0.5f, 0f, 1f, 2f, 3f, 3.5f, 4f, 3.5f, 3f, 4f, 4.5f),
        0.3f, 0.6f
    ),
    EqPreset(
        "harman", "Harman Target", "AutoEQ",
        listOf(4f, 3.5f, 2.5f, 1f, 0f, -1f, -0.5f, 0.5f, 1.5f, 2.5f, 3f, 2.5f, 2f, 1f, 0.5f),
        0.25f, 0.2f
    ),
    EqPreset(
        "bass_boost", "Deep Bass", "Studio",
        listOf(7f, 6.5f, 5.5f, 4f, 2.5f, 1f, 0f, 0f, 0f, 0.5f, 1f, 1f, 0.5f, 0f, 0f),
        0.7f, 0.15f
    ),
    EqPreset(
        "vocal", "Vocal Clarity", "Studio",
        listOf(-2f, -1.5f, -1f, 0f, 1f, 2.5f, 3.5f, 4.5f, 4.5f, 3.5f, 2.5f, 1.5f, 1f, 0f, -0.5f),
        0.05f, 0.2f
    ),
    EqPreset(
        "sony_xm5", "WH-1000XM5", "AutoEQ",
        listOf(-2f, -2.5f, -3f, -2f, -0.5f, 0.5f, 1f, 1.5f, 2.5f, 3.5f, 4f, 3.5f, 3f, 2.5f, 2f),
        0.1f, 0.25f
    ),
    EqPreset(
        "airpods_pro", "AirPods Pro 2", "AutoEQ",
        listOf(2f, 1.5f, 1f, 0f, -0.5f, 0f, 1f, 1.5f, 2f, 2.5f, 3f, 2.5f, 1.5f, 1f, 0.5f),
        0.15f, 0.35f
    ),
    EqPreset(
        "hd600", "Sennheiser HD600", "AutoEQ",
        listOf(5.5f, 4.5f, 3f, 1.5f, 0.5f, 0f, -0.5f, -1f, -0.5f, 0.5f, 1.5f, 2f, 1.5f, 1f, 0.5f),
        0.35f, 0.2f
    ),
    EqPreset(
        "electronic", "Electronic", "Genre",
        listOf(5.5f, 5f, 4f, 2f, 0f, -1f, -0.5f, 1f, 2.5f, 3.5f, 4f, 4.5f, 4f, 3.5f, 3f),
        0.55f, 0.45f
    ),
    EqPreset(
        "rock", "Rock", "Genre",
        listOf(4f, 3.5f, 2.5f, 1f, -1f, -1.5f, -0.5f, 1f, 2.5f, 3.5f, 4f, 3.5f, 3f, 2f, 1.5f),
        0.35f, 0.25f
    ),
    EqPreset(
        "acoustic", "Acoustic", "Genre",
        listOf(2.5f, 2f, 1f, 0.5f, 1f, 1.5f, 2f, 2.5f, 2.5f, 3f, 3.5f, 3f, 2.5f, 2f, 1.5f),
        0.1f, 0.3f
    ),
    EqPreset(
        "late_night", "Late Night", "Mood",
        listOf(3f, 2.5f, 2f, 1f, 0.5f, 0f, -0.5f, -1f, -1.5f, -1.5f, -1f, -0.5f, 0f, 0f, 0f),
        0.2f, 0.1f
    )
)

val EQ_FREQUENCIES_15 = listOf(
    "25", "40", "63", "100", "160", "250", "400", "630",
    "1k", "1.6k", "2.5k", "4k", "6.3k", "10k", "16k"
)

fun formatDuration(seconds: Long): String {
    if (seconds <= 0L) return "0:00"
    val mins = seconds / 60
    val secs = seconds % 60
    val hours = mins / 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, mins % 60, secs)
    } else {
        String.format("%d:%02d", mins, secs)
    }
}

fun formatDurationMs(ms: Long): String = formatDuration((ms / 1000L).coerceAtLeast(0L))
