package com.example.data

import com.example.data.local.HistoryTrackEntity
import com.example.model.ListeningStats
import com.example.model.TrackItem
import java.util.Locale
import kotlin.math.roundToInt

enum class AiMoodPreset(
    val title: String,
    val emoji: String,
    val searchSuffix: String,
    val keywords: List<String>,
    val accentHex: Long
) {
    DEEP_FOCUS("Deep Focus", "🎧", "instrumental lofi study focus", listOf("lofi", "focus", "study", "instrumental", "ambient", "piano", "calm", "peace"), 0xFF38BDF8),
    WORKOUT("Beast Workout", "⚡", "gym workout high energy bass", listOf("gym", "workout", "mass", "kuthu", "trap", "energy", "bass", "power", "beast", "rap", "bgm"), 0xFFF97316),
    LATE_NIGHT("Late Night Drive", "🌙", "late night drive chill melody", listOf("night", "drive", "slow", "reverb", "midnight", "moon", "dream", "vibe", "chill"), 0xFF818CF8),
    RAINY_CHILL("Rainy Chill", "🌧️", "rainy day acoustic soothing", listOf("rain", "mazhai", "barish", "acoustic", "unplugged", "soothing", "soft", "breeze"), 0xFF22D3EE),
    FEEL_GOOD("Feel-Good Morning", "☀️", "happy upbeat morning positive vibes", listOf("happy", "morning", "feel good", "positive", "smile", "sun", "fresh", "joy"), 0xFFFBBF24),
    HEARTBREAK("Heartbreak Soul", "💔", "sad emotional soulful breakup", listOf("sad", "soup", "breakup", "heart", "miss", "alone", "pain", "tears", "emotional"), 0xFFF43F5E),
    PARTY("Party Energy", "🔥", "party dance dj remix hits", listOf("party", "dance", "dj", "remix", "club", "beat", "viral", "hit"), 0xFFEC4899),
    PEACE("Devotional Peace", "🕊️", "peaceful devotional divine spiritual", listOf("devotional", "god", "shiva", "krishna", "murugan", "mantra", "bhajan", "prayer", "peaceful"), 0xFF10B981)
}

data class AiSearchInterpretation(
    val originalQuery: String,
    val optimizedQuery: String,
    val detectedMood: AiMoodPreset?,
    val detectedLanguage: String?,
    val isLyricsHint: Boolean,
    val badgeText: String
)

data class AiGenreShare(
    val name: String,
    val plays: Int,
    val sharePct: Int
)

data class AiListeningInsights(
    val artistLoyaltyPct: Int,
    val discoveryScore: Int,
    val avgPlaysPerTrack: Double,
    val peakDayLabel: String,
    val topGenres: List<AiGenreShare>,
    val bingeTrackTitle: String,
    val bingeTrackPlays: Int,
    val summaryLine: String
)

/**
 * Lightweight, privacy-first, zero-API-key on-device AI engine for SkyWave v4.5.0.
 * Powers:
 *  - Smart mood / activity / lyrics-snippet search expansion
 *  - Smart mood playlist generation (mixing local history/likes + live catalog query)
 *  - Intelligent "Next Up" recommendation scoring with recency & anti-duplicate decay
 *  - Last.fm-style genre inference, loyalty %, discovery score & track summaries
 */
object SkyWaveAiEngine {

    private val DAY_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    private val LANGUAGE_KEYWORDS: Map<String, List<String>> = mapOf(
        "Tamil" to listOf("tamil", "kollywood", "anirudh", "ar rahman", "yuvan", "ilayaraja", "gv prakash", "harris", "paal dabba", "sai abhyankkar", "vijay", "dhanush", "santhosh narayanan"),
        "Hindi" to listOf("hindi", "bollywood", "arijit", "pritam", "shreya", "sonu", "atif", "jubin", "vishal", "neha", "kumaar", "badshah", "rahman"),
        "Telugu" to listOf("telugu", "tollywood", "dsp", "thaman", "sid sriram", "keeravani", "anup", "ram miriyala"),
        "Malayalam" to listOf("malayalam", "mollywood", "sushin", "hesham", "vineeth", "shaan", "jakes"),
        "Kannada" to listOf("kannada", "sandalwood", "charan raj", "arjun janya", "sanjith"),
        "Punjabi" to listOf("punjabi", "diljit", "ap dhillon", "karan aujla", "sidhu", "shubh"),
        "English" to listOf("english", "pop", "weeknd", "taylor", "drake", "billie", "ed sheeran", "coldplay", "bruno", "synthwave")
    )

    private val GENRE_RULES: Map<String, List<String>> = mapOf(
        "Kollywood" to listOf("tamil", "kollywood", "anirudh", "yuvan", "harris", "ilayaraja", "paal dabba", "gv prakash", "sai abhyankkar"),
        "Bollywood" to listOf("hindi", "bollywood", "arijit", "pritam", "shreya", "atif", "jubin", "sonu"),
        "Tollywood" to listOf("telugu", "tollywood", "dsp", "thaman", "sid sriram", "keeravani"),
        "Mollywood" to listOf("malayalam", "mollywood", "sushin", "hesham", "vineeth"),
        "Lo-Fi & Chill" to listOf("lofi", "lo-fi", "chill", "slowed", "reverb", "rain", "ambient", "acoustic", "calm", "soft"),
        "Hip-Hop & Trap" to listOf("rap", "hip hop", "hip-hop", "trap", "drill", "freestyle", "beats", "phonk"),
        "Mass & Dance" to listOf("kuthu", "mass", "party", "dj", "remix", "dance", "club", "bass", "workout", "gym"),
        "Melody & Soul" to listOf("melody", "love", "romantic", "sad", "heartbreak", "unplugged", "duet", "ballad"),
        "Pop & Global" to listOf("pop", "weeknd", "taylor", "drake", "billie", "coldplay", "synthwave", "english")
    )

    /**
     * Interprets natural-language searches (mood, vibe, activity, or lyric snippet)
     * and returns an optimized catalog query + human-readable badge when AI adds value.
     */
    fun interpretSmartSearch(query: String, fallbackLanguage: String = "Tamil"): AiSearchInterpretation {
        val raw = query.trim()
        val low = raw.lowercase(Locale.ROOT)
        val detectedMood = AiMoodPreset.entries.firstOrNull { preset ->
            preset.keywords.any { kw -> low.contains(kw) }
        }
        val detectedLang = LANGUAGE_KEYWORDS.entries.firstOrNull { (_, kws) ->
            kws.any { kw -> low.contains(kw) }
        }?.key
        val wordCount = raw.split(Regex("\\s+")).count { it.isNotBlank() }
        val isLyricsHint = raw.contains("\"") || raw.startsWith("lyrics", ignoreCase = true) || wordCount >= 5

        val optimized = when {
            isLyricsHint && raw.startsWith("lyrics:", ignoreCase = true) ->
                raw.substringAfter(":").trim() + " song lyrics"
            detectedMood != null && wordCount <= 4 && !low.contains("song") && !low.contains("hits") ->
                "${detectedLang ?: fallbackLanguage} ${detectedMood.searchSuffix}".trim()
            else -> raw
        }

        val badge = when {
            isLyricsHint -> "AI Lyric Match"
            detectedMood != null && detectedLang != null -> "AI Vibe: ${detectedMood.title} • $detectedLang"
            detectedMood != null -> "AI Vibe: ${detectedMood.title}"
            else -> ""
        }
        return AiSearchInterpretation(
            originalQuery = raw,
            optimizedQuery = optimized,
            detectedMood = detectedMood,
            detectedLanguage = detectedLang,
            isLyricsHint = isLyricsHint,
            badgeText = badge
        )
    }

    /**
     * Builds the optimal live catalog query + locally matched tracks for a Mood Playlist.
     */
    fun buildMoodPlaylistQuery(preset: AiMoodPreset, primaryLanguage: String): String {
        val lang = primaryLanguage.ifBlank { "Tamil" }
        return "$lang ${preset.searchSuffix} playlist"
    }

    fun filterLocalTracksForMood(
        preset: AiMoodPreset,
        history: List<TrackItem>,
        liked: List<TrackItem>,
        maxTracks: Int = 12
    ): List<TrackItem> {
        val pool = (liked + history).distinctBy { it.id }
        val scored = pool.mapNotNull { track ->
            val text = "${track.title} ${track.artist} ${track.album}".lowercase(Locale.ROOT)
            val hits = preset.keywords.count { text.contains(it) }
            if (hits > 0) track to hits else null
        }.sortedByDescending { it.second }
        return scored.map { it.first }.take(maxTracks)
    }

    /**
     * Intelligent "Next Up" / Autoplay ranker based on artist affinity, play frequency & likes.
     */
    fun recommendNextUp(
        current: TrackItem?,
        history: List<TrackItem>,
        liked: List<TrackItem>,
        excludeIds: Set<String> = emptySet(),
        limit: Int = 10
    ): List<TrackItem> {
        val likedIds = liked.map { it.id }.toSet()
        val artistCounts = history.groupingBy { it.artist.trim().lowercase(Locale.ROOT) }.eachCount()
        val currentArtist = current?.artist?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val excluded = if (current != null) excludeIds + current.id else excludeIds
        val candidates = (liked + history)
            .distinctBy { it.id }
            .filter { it.id.isNotBlank() && it.id !in excluded }

        return candidates.sortedByDescending { t ->
            val aKey = t.artist.trim().lowercase(Locale.ROOT)
            var score = (artistCounts[aKey] ?: 0) * 3
            if (currentArtist.isNotEmpty() && aKey == currentArtist) score += 8
            if (t.id in likedIds) score += 5
            if (!t.isVideo) score += 1
            score
        }.take(limit)
    }

    /**
     * Computes Last.fm-style listening insights & inferred genre shares from real Room history.
     */
    fun computeInsights(
        stats: ListeningStats,
        historyRows: List<HistoryTrackEntity> = emptyList()
    ): AiListeningInsights {
        val totalPlays = stats.totalPlays.coerceAtLeast(0)
        val topArtistPlays = stats.topArtists.firstOrNull()?.second ?: 0
        val loyaltyPct = if (totalPlays > 0) {
            ((topArtistPlays.toDouble() / totalPlays.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else 0

        val uniqueTracks = stats.uniqueTracks.coerceAtLeast(0)
        val discoveryScore = if (totalPlays > 0) {
            (((uniqueTracks.toDouble() / totalPlays.toDouble()) * 85.0) + (stats.uniqueArtists.coerceAtMost(20) * 0.75))
                .roundToInt().coerceIn(1, 100)
        } else 0

        val avgPlays = if (uniqueTracks > 0) {
            (totalPlays.toDouble() / uniqueTracks.toDouble())
        } else 0.0

        val peakIdx = stats.weekdayCounts.indices.maxByOrNull { stats.weekdayCounts[it] } ?: 0
        val peakDay = if ((stats.weekdayCounts.getOrNull(peakIdx) ?: 0) > 0) {
            DAY_LABELS.getOrElse(peakIdx) { "Fri" }
        } else "—"

        // Infer genre breakdown from real played track metadata weighted by playCount
        val genreCounts = mutableMapOf<String, Int>()
        val sourceTracks = if (historyRows.isNotEmpty()) {
            historyRows.map { Triple("${it.title} ${it.artist} ${it.album}", it.playCount.coerceAtLeast(1), it.title) }
        } else {
            stats.topTracks.map { (t, plays) -> Triple("${t.title} ${t.artist} ${t.album}", plays.coerceAtLeast(1), t.title) }
        }
        sourceTracks.forEach { (rawText, plays, _) ->
            val low = rawText.lowercase(Locale.ROOT)
            val matched = GENRE_RULES.entries.firstOrNull { (_, kws) -> kws.any { low.contains(it) } }?.key
                ?: "Mixed / Eclectic"
            genreCounts[matched] = (genreCounts[matched] ?: 0) + plays
        }
        val genreSum = genreCounts.values.sum().coerceAtLeast(1)
        val topGenres = genreCounts.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { (name, count) ->
                AiGenreShare(
                    name = name,
                    plays = count,
                    sharePct = ((count.toDouble() / genreSum.toDouble()) * 100.0).roundToInt().coerceIn(1, 100)
                )
            }

        val binge = stats.topTracks.firstOrNull()
        val summary = when {
            totalPlays == 0 -> "Play a few tracks to unlock AI listening insights & genre breakdown."
            loyaltyPct >= 45 -> "Loyal fan (${loyaltyPct}% top artist) • Most active on $peakDay"
            discoveryScore >= 75 -> "Explorer mode ($discoveryScore/100 discovery) • Peak day $peakDay"
            else -> "Balanced listener • Avg ${String.format(Locale.US, "%.1f", avgPlays)}× per track • Peak $peakDay"
        }

        return AiListeningInsights(
            artistLoyaltyPct = loyaltyPct,
            discoveryScore = discoveryScore,
            avgPlaysPerTrack = avgPlays,
            peakDayLabel = peakDay,
            topGenres = topGenres,
            bingeTrackTitle = binge?.first?.title.orEmpty(),
            bingeTrackPlays = binge?.second ?: 0,
            summaryLine = summary
        )
    }

    /**
     * Generates a concise 1-line Apple-Music-style track summary badge for Now Playing.
     */
    fun summarizeTrack(
        track: TrackItem,
        playCount: Int,
        isLiked: Boolean,
        hasSyncedLyrics: Boolean
    ): String {
        val text = "${track.title} ${track.artist} ${track.album}".lowercase(Locale.ROOT)
        val genre = GENRE_RULES.entries.firstOrNull { (_, kws) -> kws.any { text.contains(it) } }?.key
        val parts = buildList {
            if (playCount > 1) add("Played ${playCount}×")
            else if (playCount == 1) add("First spin")
            else add("New discovery")
            if (isLiked) add("Liked")
            if (genre != null) add(genre)
            if (hasSyncedLyrics) add("Synced Lyrics")
        }
        return parts.joinToString(" • ")
    }

    /**
     * Formats Last.fm-style relative scrobble timestamps ("Just now", "4m ago", "2h ago", "3d ago").
     */
    fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        if (timestampMs <= 0L) return ""
        val diffSec = ((nowMs - timestampMs) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> "Just now"
            diffSec < 3600L -> "${diffSec / 60L}m ago"
            diffSec < 86_400L -> "${diffSec / 3600L}h ago"
            diffSec < 172_800L -> "Yesterday"
            else -> "${diffSec / 86_400L}d ago"
        }
    }

    enum class AiActionType {
        RELOAD_STREAM,
        OPEN_EQ,
        OPEN_STATS,
        OPEN_WIDGETS,
        OPEN_BACKUP,
        OPEN_LYRICS,
        SEARCH_QUERY,
        GENERATE_MOOD
    }

    data class AiQuickAction(
        val label: String,
        val type: AiActionType,
        val payload: String = ""
    )

    data class AiAppContext(
        val currentTrack: TrackItem? = null,
        val activePlaylistTitle: String = "",
        val activePlaylistCount: Int = 0,
        val queueCount: Int = 0,
        val likedCount: Int = 0,
        val playlistCount: Int = 0,
        val downloadCount: Int = 0,
        val streamQualityLabel: String = "",
        val stats: ListeningStats = ListeningStats(),
        val primaryLanguage: String = "Tamil"
    )

    data class AiAnswer(
        val text: String,
        val actions: List<AiQuickAction> = emptyList()
    )

    /**
     * Answers ANY user question offline-instantly inside SkyWave AI Assistant
     * using real live playback, library, stats, playlist, and troubleshooting context.
     */
    fun answerQuestion(rawQuestion: String, ctx: AiAppContext): AiAnswer {
        val q = rawQuestion.trim()
        val low = q.lowercase(Locale.ROOT)
        val insights = computeInsights(ctx.stats)
        val moodMatch = AiMoodPreset.entries.firstOrNull { preset ->
            preset.keywords.any { low.contains(it) } || low.contains(preset.title.lowercase(Locale.ROOT))
        }

        return when {
            low.isBlank() -> AiAnswer(
                text = "Ask me anything about your music, current song, playlists, stats, streaming fixes, cloud backup, widgets, or tell me your mood!",
                actions = listOf(
                    AiQuickAction("My Stats", AiActionType.OPEN_STATS),
                    AiQuickAction("Fix Stream", AiActionType.RELOAD_STREAM),
                    AiQuickAction("Late Night Mix", AiActionType.GENERATE_MOOD, AiMoodPreset.LATE_NIGHT.name)
                )
            )

            low.contains("stream") || low.contains("buffer") || low.contains("error") || low.contains("403") ||
                low.contains("issue") || low.contains("not playing") || low.contains("stuck") || low.contains("fix") ||
                low.contains("reload") || low.contains("lag") -> AiAnswer(
                text = "SkyWave v4.5.2 automatically checks signed URL expiry (25m safe cache), retries up to 3 times on HTTP 403/410/timeout, and rotates codecs (OPUS → AAC → HLS). Tap below to force a clean fresh stream URL right now!",
                actions = listOf(
                    AiQuickAction("Reload Fresh Stream", AiActionType.RELOAD_STREAM),
                    AiQuickAction("Open EQ / Audio", AiActionType.OPEN_EQ)
                )
            )

            low.contains("swipe") || low.contains("recent") || low.contains("background") || low.contains("stop") || low.contains("kill") -> AiAnswer(
                text = "SkyWave uses stopWithTask=\"true\", full onTaskRemoved() + onDestroy() cleanup, AND a 1.5s appTasks watcher. Pressing Home or Locking the screen keeps music playing smoothly, while swiping SkyWave away from Recent Apps stops playback and clears notifications immediately on Vivo OriginOS and all Android phones.",
                actions = listOf(
                    AiQuickAction("Open Widgets", AiActionType.OPEN_WIDGETS)
                )
            )

            low.contains("backup") || low.contains("cloud") || low.contains("restore") || low.contains("supabase") || low.contains("uninstall") || low.contains("sync") -> AiAnswer(
                text = "Your profile photo, liked songs (${ctx.likedCount}), playlists (${ctx.playlistCount}), history (${ctx.stats.totalPlays} plays), searches, and EQ settings auto-sync to your RLS-protected Supabase Cloud account. Reinstall or switch phones, sign in with the same email, and everything restores automatically!",
                actions = listOf(
                    AiQuickAction("Open Cloud Backup", AiActionType.OPEN_BACKUP)
                )
            )

            low.contains("widget") || low.contains("home screen") || low.contains("shortcut") -> AiAnswer(
                text = "SkyWave includes 10 real Android Home Screen widgets with live visual previews inside Widgets Studio (Player, Large Card, Mini Pill, Search, Moods, Stats, Ambient, Dock, Jump Back, EQ & Sleep). Tap below to open and pin any widget in 1 tap!",
                actions = listOf(
                    AiQuickAction("Open Widgets Studio", AiActionType.OPEN_WIDGETS)
                )
            )

            low.contains("lyric") || low.contains("sing") -> {
                val track = ctx.currentTrack
                AiAnswer(
                    text = if (track != null) {
                        "I can open synced live lyrics for \"${track.title}\" by ${track.artist}. Use the -0.25s / +0.25s sync buttons or tap any lyric line to jump straight there!"
                    } else {
                        "Play any song and tap Lyrics to view real-time synced lyrics from LRCLIB with glow highlight, blur depth & adjustable sync offset."
                    },
                    actions = listOf(AiQuickAction("Open Lyrics", AiActionType.OPEN_LYRICS))
                )
            }

            low.contains("eq") || low.contains("bass") || low.contains("loud") || low.contains("volume") || low.contains("sound") || low.contains("audio") -> AiAnswer(
                text = "SkyWave has a 5/10/15-band Equalizer, Bass Boost, Treble Shelf, Stereo Balance (L/R), Spatial Virtualizer, and up to +9 dB Loudness Amplifier. Open EQ to tune or save your custom preset!",
                actions = listOf(AiQuickAction("Open 15-Band EQ", AiActionType.OPEN_EQ))
            )

            low.contains("stat") || low.contains("top") || low.contains("wrapped") || low.contains("artist") || low.contains("genre") || low.contains("insight") || low.contains("history") -> {
                val topArtist = ctx.stats.topArtists.firstOrNull()?.first ?: "None yet"
                val topGenre = insights.topGenres.firstOrNull()?.name ?: "Mixed"
                val topSong = ctx.stats.topTracks.firstOrNull()?.first?.title ?: "None yet"
                AiAnswer(
                    text = "Your Live SkyWave Stats:\n• Total Plays: ${ctx.stats.totalPlays} (${ctx.stats.totalMinutes} min)\n• Top Artist: $topArtist (${insights.artistLoyaltyPct}% loyalty)\n• Top Song: $topSong\n• Top Genre: $topGenre\n• Discovery Score: ${insights.discoveryScore}/100 • Peak Day: ${insights.peakDayLabel}\n• ${ctx.likedCount} liked • ${ctx.playlistCount} playlists • ${ctx.downloadCount} offline",
                    actions = listOf(
                        AiQuickAction("Open Full Stats", AiActionType.OPEN_STATS),
                        AiQuickAction("Play $topArtist Hits", AiActionType.SEARCH_QUERY, "$topArtist hits")
                    )
                )
            }

            low.contains("this song") || low.contains("current") || low.contains("playing") || low.contains("about") || low.contains("who sang") -> {
                val track = ctx.currentTrack
                if (track != null) {
                    val qualityInfo = ctx.streamQualityLabel.ifBlank { "Adaptive HD" }
                    AiAnswer(
                        text = "Now Playing: \"${track.title}\"\nArtist: ${track.artist.ifBlank { "Unknown" }}\nAlbum: ${track.album.ifBlank { "Single / Live" }}\nQuality: $qualityInfo • Queue: ${ctx.queueCount} tracks\nTip: Swipe left/right on the artwork or video card to skip tracks, or use A–B Loop to repeat your favorite part!",
                        actions = listOf(
                            AiQuickAction("More by ${track.artist.take(16)}", AiActionType.SEARCH_QUERY, "${track.artist} best songs"),
                            AiQuickAction("Open Lyrics", AiActionType.OPEN_LYRICS),
                            AiQuickAction("Reload Stream", AiActionType.RELOAD_STREAM)
                        )
                    )
                } else {
                    AiAnswer(
                        text = "Nothing is playing right now. Tap a mood below or search any song, artist, or vibe to start!",
                        actions = listOf(
                            AiQuickAction("Trending ${ctx.primaryLanguage}", AiActionType.SEARCH_QUERY, "latest ${ctx.primaryLanguage} trending hits"),
                            AiQuickAction("Create Chill Mix", AiActionType.GENERATE_MOOD, AiMoodPreset.RAINY_CHILL.name)
                        )
                    )
                }
            }

            low.contains("playlist") && ctx.activePlaylistTitle.isNotBlank() -> AiAnswer(
                text = "Viewing \"${ctx.activePlaylistTitle}\" (${ctx.activePlaylistCount} tracks). Tip: Tap the target icon next to Play to jump to the active or spotlight song, tap the Lock icon to unlock ↑/↓ track reordering, swipe right on any row for Play Next, or swipe left to queue!",
                actions = listOf(
                    AiQuickAction("Similar Mix", AiActionType.SEARCH_QUERY, "${ctx.activePlaylistTitle} similar songs"),
                    AiQuickAction("AI Mood Mix", AiActionType.GENERATE_MOOD, AiMoodPreset.FEEL_GOOD.name)
                )
            )

            moodMatch != null -> {
                val smartQ = buildMoodPlaylistQuery(moodMatch, ctx.primaryLanguage)
                AiAnswer(
                    text = "${moodMatch.emoji} Got it — ${moodMatch.title} vibe! I can instantly generate a playable \"${moodMatch.title}\" playlist mixing your listening history, likes & live ${ctx.primaryLanguage} tracks, or search fresh hits right now.",
                    actions = listOf(
                        AiQuickAction("Generate ${moodMatch.title}", AiActionType.GENERATE_MOOD, moodMatch.name),
                        AiQuickAction("Search Hits", AiActionType.SEARCH_QUERY, smartQ)
                    )
                )
            }

            low.contains("hi") || low.contains("hello") || low.contains("hey") || low.contains("vanakkam") -> AiAnswer(
                text = "Vanakkam! I'm SkyWave AI. Ask me about the current song, your stats & top genres, mood playlists, streaming fixes, widgets, cloud backup, or search any song/artist/lyric!",
                actions = listOf(
                    AiQuickAction("My Stats", AiActionType.OPEN_STATS),
                    AiQuickAction("Workout Mix", AiActionType.GENERATE_MOOD, AiMoodPreset.WORKOUT.name),
                    AiQuickAction("Focus Mix", AiActionType.GENERATE_MOOD, AiMoodPreset.DEEP_FOCUS.name)
                )
            )

            else -> {
                val interpreted = interpretSmartSearch(q, ctx.primaryLanguage)
                val queryOut = interpreted.optimizedQuery.ifBlank { q }
                val note = if (interpreted.badgeText.isNotBlank()) " (${interpreted.badgeText})" else ""
                AiAnswer(
                    text = "I can search YouTube Music right away for \"$queryOut\"$note, build a custom mood playlist, or help with playback, EQ, widgets & cloud backup. Pick an action below!",
                    actions = listOf(
                        AiQuickAction("Search \"$queryOut\"", AiActionType.SEARCH_QUERY, queryOut),
                        AiQuickAction("Create Feel-Good Mix", AiActionType.GENERATE_MOOD, AiMoodPreset.FEEL_GOOD.name),
                        AiQuickAction("Reload Stream", AiActionType.RELOAD_STREAM)
                    )
                )
            }
        }
    }
}
