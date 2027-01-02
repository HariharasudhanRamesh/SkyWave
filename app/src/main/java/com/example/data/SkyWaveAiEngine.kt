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
}
