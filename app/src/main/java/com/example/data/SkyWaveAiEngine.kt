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

    enum class AiReplyLang(val label: String, val speechTag: String?) {
        ENGLISH("English", null),
        TAMIL("தமிழ்", "ta-IN"),
        TANGLISH("Tanglish", "ta-IN"),
        HINDI("हिन्दी", "hi-IN"),
        HINGLISH("Hinglish", "hi-IN"),
        TELUGU("తెలుగు", "te-IN"),
        MALAYALAM("മലയാളം", "ml-IN"),
        KANNADA("ಕನ್ನಡ", "kn-IN")
    }

    enum class AiActionType {
        AUTO_FIX_APP,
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
        val actions: List<AiQuickAction> = emptyList(),
        val detectedLang: AiReplyLang = AiReplyLang.ENGLISH
    )

    private val TANGLISH_WORDS = setOf(
        "paatu", "paadal", "enna", "iruku", "irukku", "pannu", "pannungo", "sollu",
        "sollunga", "vanakkam", "epdi", "illa", "illai", "romba", "nalla", "keka",
        "kelu", "seri", "aama", "pothum", "venum", "thaa", "kodu", "podu", "inga",
        "anga", "pogudhu", "varala", "paaru", "machan", "bro", "thala", "machi",
        "panna", "aagudhu", "varudhu", "veliya", "ullara", "pottu", "sari"
    )
    private val HINGLISH_WORDS = setOf(
        "gaana", "gane", "batao", "karo", "nahi", "kya", "mera", "meri", "acha",
        "accha", "bajao", "chal", "bhai", "yaar", "kaise", "hai", "hain", "suno",
        "sunao", "chahiye", "theek", "thik", "dedo", "abhi", "bahut"
    )

    /**
     * Automatically detects the user's spoken or typed language (Unicode scripts + Tanglish/Hinglish)
     * so SkyWave AI replies naturally in the EXACT same language.
     */
    fun detectUserLanguage(text: String): AiReplyLang {
        if (text.isBlank()) return AiReplyLang.ENGLISH
        if (text.any { it in '\u0B80'..'\u0BFF' }) return AiReplyLang.TAMIL
        if (text.any { it in '\u0900'..'\u097F' }) return AiReplyLang.HINDI
        if (text.any { it in '\u0C00'..'\u0C7F' }) return AiReplyLang.TELUGU
        if (text.any { it in '\u0D00'..'\u0D7F' }) return AiReplyLang.MALAYALAM
        if (text.any { it in '\u0C80'..'\u0CFF' }) return AiReplyLang.KANNADA

        val tokens = text.lowercase(Locale.ROOT).split(Regex("[^a-z]+")).filter { it.isNotBlank() }
        val tanglishHits = tokens.count { it in TANGLISH_WORDS }
        val hinglishHits = tokens.count { it in HINGLISH_WORDS }
        return when {
            tanglishHits >= 1 && tanglishHits >= hinglishHits -> AiReplyLang.TANGLISH
            hinglishHits >= 1 -> AiReplyLang.HINGLISH
            else -> AiReplyLang.ENGLISH
        }
    }

    /**
     * Answers ANY user question offline-instantly inside SkyWave AI Assistant in the user's
     * auto-detected language, and exposes real 1-tap self-healing AUTO_FIX_APP repair actions!
     */
    fun answerQuestion(rawQuestion: String, ctx: AiAppContext): AiAnswer {
        val q = rawQuestion.trim()
        val low = q.lowercase(Locale.ROOT)
        val lang = detectUserLanguage(q)
        val insights = computeInsights(ctx.stats)
        val moodMatch = AiMoodPreset.entries.firstOrNull { preset ->
            preset.keywords.any { low.contains(it) } || low.contains(preset.title.lowercase(Locale.ROOT))
        }

        val isBugOrStreamFix = low.contains("stream") || low.contains("buffer") || low.contains("error") ||
            low.contains("bug") || low.contains("403") || low.contains("issue") || low.contains("not playing") ||
            low.contains("stuck") || low.contains("fix") || low.contains("reload") || low.contains("lag") ||
            low.contains("slow") || low.contains("crash") || low.contains("resolve") || low.contains("sari") ||
            low.contains("பக்") || low.contains("எரர்") || low.contains("சரி") || low.contains("ஸ்ட்ரீம்") ||
            low.contains("இஸ்யூ") || low.contains("பாட்டு வரல") || low.contains("ओके") || low.contains("ठीक") ||
            low.contains("बग") || low.contains("एरर")

        if (isBugOrStreamFix) {
            val reply = when (lang) {
                AiReplyLang.TAMIL -> "கவலைப்படாதீங்க! நான் இப்போதே Self-Heal பழுதுநீக்கத்தை இயக்குகிறேன்: பழைய stream cache-ஐ நீக்கி, audio DSP/focus-ஐ reset செய்து, InnerTube config-ஐ refresh பண்ணி, புதிய HD stream-ஐ உடனே load செய்கிறேன்."
                AiReplyLang.TANGLISH -> "Tension venam! Naan ippo Auto-Fix run panren: stale stream cache clear panni, retry counters & audio focus reset panni, fresh HD stream load panren."
                AiReplyLang.HINDI -> "फ़िक्र मत कीजिए! मैं अभी Auto-Fix चला रहा हूँ: पुराना stream cache साफ़ कर रहा हूँ, audio focus रीसेट कर रहा हूँ और नया HD stream लोड कर रहा हूँ।"
                AiReplyLang.HINGLISH -> "Tension mat lo! Main abhi Auto-Fix chala raha hoon: stale stream cache clear karke, audio focus reset karke fresh HD stream load karta hoon."
                AiReplyLang.TELUGU -> "చింతించకండి! నేను ఇప్పుడే Auto-Fix నడుపుతున్నాను: పాత stream cache క్లియర్ చేసి, audio focus రీసెట్ చేసి కొత్త HD stream లోడ్ చేస్తున్నాను."
                AiReplyLang.MALAYALAM -> "വിഷമിക്കേണ്ട! ഞാൻ ഇപ്പോൾ തന്നെ Auto-Fix ചെയ്യാം: പഴയ stream cache ക്ലിയർ ചെയ്ത്, audio focus റീസെറ്റ് ചെയ്ത് പുതിയ HD stream ലോഡ് ചെയ്യുന്നു."
                AiReplyLang.KANNADA -> "ಚಿಂತಿಸಬೇಡಿ! ನಾನು ಈಗಲೇ Auto-Fix ನಡೆಸುತ್ತೇನೆ: ಹಳೆಯ stream cache ಕ್ಲಿಯರ್ ಮಾಡಿ, ಹೊಸ HD stream ಲೋಡ್ ಮಾಡುತ್ತೇನೆ."
                AiReplyLang.ENGLISH -> "Running SkyWave Self-Heal right now! I'm clearing stale stream caches, resetting retry counters, re-syncing audio focus/EQ, refreshing live InnerTube config, and forcing a fresh HD stream."
            }
            return AiAnswer(
                text = reply,
                actions = listOf(
                    AiQuickAction("Auto-Fix Now", AiActionType.AUTO_FIX_APP),
                    AiQuickAction("Reload Stream", AiActionType.RELOAD_STREAM)
                ),
                detectedLang = lang
            )
        }

        if (low.isBlank()) {
            return AiAnswer(
                text = "Ask me anything by typing or tapping the Mic! I auto-detect Tamil, Tanglish, Hindi, Telugu, Malayalam, Kannada & English and can auto-fix app issues.",
                actions = listOf(
                    AiQuickAction("Auto-Fix App", AiActionType.AUTO_FIX_APP),
                    AiQuickAction("My Stats", AiActionType.OPEN_STATS),
                    AiQuickAction("Late Night Mix", AiActionType.GENERATE_MOOD, AiMoodPreset.LATE_NIGHT.name)
                ),
                detectedLang = lang
            )
        }

        return when {
            low.contains("swipe") || low.contains("recent") || low.contains("resume") || low.contains("background") || low.contains("stop") || low.contains("வெளிய") -> {
                val msg = when (lang) {
                    AiReplyLang.TAMIL -> "Recent Apps-லிருந்து தள்ளினால் 1.5 நொடியில் பாட்டும் notification-உம் முழுமையாக நிற்கும். மீண்டும் SkyWave-ஐ திறந்தால், நீங்கள் விட்ட அதே பாடலும் அதே நொடியும் தானாகத் தொடங்கும்!"
                    AiReplyLang.TANGLISH -> "Recent Apps-la irundhu thallina 1.5s-la paatum notification-um stop aagum. Thirumba app open panna, vitta adhe paatu adhe second-la auto resume aagum!"
                    else -> "Swiping SkyWave from Recent Apps stops audio & notifications within 1.5s on all Android phones. When you reopen SkyWave, your exact last track automatically resumes right where you left off!"
                }
                AiAnswer(msg, listOf(AiQuickAction("Auto-Fix App", AiActionType.AUTO_FIX_APP)), lang)
            }

            low.contains("backup") || low.contains("cloud") || low.contains("restore") || low.contains("supabase") || low.contains("uninstall") || low.contains("sync") -> {
                val msg = when (lang) {
                    AiReplyLang.TAMIL -> "உங்க profile photo, ${ctx.likedCount} liked பாடல்கள், ${ctx.playlistCount} playlists, ${ctx.stats.totalPlays} plays, searches மற்றும் EQ அனைத்தும் Supabase Cloud-ல் தானாக backup ஆகும்!"
                    else -> "Your profile photo, ${ctx.likedCount} liked songs, ${ctx.playlistCount} playlists, ${ctx.stats.totalPlays} plays, searches & EQ auto-sync to Supabase Cloud and auto-restore after reinstall or on a new phone!"
                }
                AiAnswer(msg, listOf(AiQuickAction("Open Cloud Backup", AiActionType.OPEN_BACKUP)), lang)
            }

            low.contains("widget") || low.contains("home screen") || low.contains("shortcut") || low.contains("விட்ஜெட்") -> AiAnswer(
                text = if (lang == AiReplyLang.TAMIL) "Widgets Studio-வில் 10 அழகான thumbnail previews கொண்ட Home Screen widgets உள்ளன. கீழே தட்டி உடனே pin செய்யுங்கள்!"
                else "SkyWave includes 10 Android Home Screen widgets with live artwork previews inside Widgets Studio. Tap below to pin any widget!",
                actions = listOf(AiQuickAction("Open Widgets Studio", AiActionType.OPEN_WIDGETS)),
                detectedLang = lang
            )

            low.contains("lyric") || low.contains("sing") || low.contains("வரிகள்") -> {
                val track = ctx.currentTrack
                val msg = when {
                    track != null && lang == AiReplyLang.TAMIL -> "\"${track.title}\" பாடலுக்கு synced lyrics தயார்! கீழே தட்டி நேரடியாகத் திறக்கலாம்."
                    track != null -> "Synced live lyrics are ready for \"${track.title}\" by ${track.artist}. Tap any line to jump straight there!"
                    else -> "Play any song and tap Lyrics to view real-time synced lyrics from LRCLIB."
                }
                AiAnswer(msg, listOf(AiQuickAction("Open Lyrics", AiActionType.OPEN_LYRICS)), lang)
            }

            low.contains("eq") || low.contains("bass") || low.contains("loud") || low.contains("volume") || low.contains("sound") || low.contains("audio") -> AiAnswer(
                text = if (lang == AiReplyLang.TAMIL) "15-band Equalizer, Bass Boost, Treble, Stereo Balance மற்றும் +9 dB Loudness Amplifier உள்ளது. கீழே தட்டி மாற்றுங்கள்!"
                else "SkyWave features a 5/10/15-band EQ, Bass Boost, Treble Shelf, Stereo Balance (L/R), Virtualizer & +9 dB Amplifier.",
                actions = listOf(AiQuickAction("Open 15-Band EQ", AiActionType.OPEN_EQ)),
                detectedLang = lang
            )

            low.contains("stat") || low.contains("top") || low.contains("wrapped") || low.contains("artist") || low.contains("genre") || low.contains("insight") || low.contains("history") || low.contains("ஸ்டாட்") -> {
                val topArtist = ctx.stats.topArtists.firstOrNull()?.first ?: "None yet"
                val topGenre = insights.topGenres.firstOrNull()?.name ?: "Mixed"
                val topSong = ctx.stats.topTracks.firstOrNull()?.first?.title ?: "None yet"
                val msg = when (lang) {
                    AiReplyLang.TAMIL -> "உங்கள் Live SkyWave Stats:\n• மொத்த Plays: ${ctx.stats.totalPlays} (${ctx.stats.totalMinutes} நிமிடங்கள்)\n• டாப் Artist: $topArtist (${insights.artistLoyaltyPct}%)\n• டாப் பாடல்: $topSong\n• டாப் Genre: $topGenre • Peak: ${insights.peakDayLabel}"
                    AiReplyLang.TANGLISH -> "Unga Live Stats:\n• Total Plays: ${ctx.stats.totalPlays} (${ctx.stats.totalMinutes} min)\n• Top Artist: $topArtist (${insights.artistLoyaltyPct}%)\n• Top Song: $topSong\n• Top Genre: $topGenre • Peak: ${insights.peakDayLabel}"
                    else -> "Your Live SkyWave Stats:\n• Total Plays: ${ctx.stats.totalPlays} (${ctx.stats.totalMinutes} min)\n• Top Artist: $topArtist (${insights.artistLoyaltyPct}% loyalty)\n• Top Song: $topSong\n• Top Genre: $topGenre • Discovery: ${insights.discoveryScore}/100 • Peak: ${insights.peakDayLabel}"
                }
                AiAnswer(
                    msg,
                    listOf(
                        AiQuickAction("Open Full Stats", AiActionType.OPEN_STATS),
                        AiQuickAction("Play $topArtist Hits", AiActionType.SEARCH_QUERY, "$topArtist hits")
                    ),
                    lang
                )
            }

            low.contains("this song") || low.contains("current") || low.contains("playing") || low.contains("about") || low.contains("who sang") || low.contains("என்ன பாட்டு") -> {
                val track = ctx.currentTrack
                if (track != null) {
                    val qualityInfo = ctx.streamQualityLabel.ifBlank { "Adaptive HD" }
                    val msg = when (lang) {
                        AiReplyLang.TAMIL -> "தற்போது ஓடும் பாடல்: \"${track.title}\"\nகலைஞர்: ${track.artist.ifBlank { "Unknown" }}\nQuality: $qualityInfo • Queue: ${ctx.queueCount}"
                        AiReplyLang.TANGLISH -> "Ippo odura paatu: \"${track.title}\"\nArtist: ${track.artist.ifBlank { "Unknown" }}\nQuality: $qualityInfo • Queue: ${ctx.queueCount}"
                        else -> "Now Playing: \"${track.title}\" by ${track.artist.ifBlank { "Unknown" }} • Quality: $qualityInfo • Queue: ${ctx.queueCount} tracks."
                    }
                    AiAnswer(
                        msg,
                        listOf(
                            AiQuickAction("More by ${track.artist.take(14)}", AiActionType.SEARCH_QUERY, "${track.artist} hits"),
                            AiQuickAction("Open Lyrics", AiActionType.OPEN_LYRICS),
                            AiQuickAction("Auto-Fix Stream", AiActionType.AUTO_FIX_APP)
                        ),
                        lang
                    )
                } else {
                    AiAnswer(
                        if (lang == AiReplyLang.TAMIL) "இப்போது எந்தப் பாடலும் ஓடவில்லை. கீழே உள்ள ஒரு mood-ஐத் தேர்ந்தெடுங்கள்!"
                        else "Nothing is playing right now. Pick a mood or ask me for any song!",
                        listOf(
                            AiQuickAction("Trending ${ctx.primaryLanguage}", AiActionType.SEARCH_QUERY, "latest ${ctx.primaryLanguage} trending hits"),
                            AiQuickAction("Chill Mix", AiActionType.GENERATE_MOOD, AiMoodPreset.RAINY_CHILL.name)
                        ),
                        lang
                    )
                }
            }

            moodMatch != null -> {
                val smartQ = buildMoodPlaylistQuery(moodMatch, ctx.primaryLanguage)
                val msg = when (lang) {
                    AiReplyLang.TAMIL -> "${moodMatch.emoji} அருமை — ${moodMatch.title}! உங்க history + YouTube Music கலந்து உடனே ஒரு playable playlist உருவாக்கித் தருகிறேன்."
                    AiReplyLang.TANGLISH -> "${moodMatch.emoji} Super vibe — ${moodMatch.title}! Ippo unga history + live YouTube Music mix panni playlist ready panniduren."
                    AiReplyLang.HINDI -> "${moodMatch.emoji} बढ़िया — ${moodMatch.title}! मैं आपके history और YouTube Music को मिलाकर तुरंत एक playlist बना सकता हूँ।"
                    else -> "${moodMatch.emoji} Got it — ${moodMatch.title} vibe! I can instantly build a playable \"${moodMatch.title}\" playlist mixing your history, likes & live ${ctx.primaryLanguage} hits."
                }
                AiAnswer(
                    msg,
                    listOf(
                        AiQuickAction("Generate ${moodMatch.title}", AiActionType.GENERATE_MOOD, moodMatch.name),
                        AiQuickAction("Search Hits", AiActionType.SEARCH_QUERY, smartQ)
                    ),
                    lang
                )
            }

            low.contains("hi") || low.contains("hello") || low.contains("hey") || low.contains("vanakkam") || low.contains("வணக்கம்") || low.contains("नमस्ते") -> {
                val msg = when (lang) {
                    AiReplyLang.TAMIL -> "வணக்கம்! நான் SkyWave AI. பேசலாம் அல்லது டைப் செய்யலாம் — நான் உங்கள் மொழியிலேயே பதில் தருவேன், ஆப்பில் எதாவது பக்/ஸ்ட்ரீம் எரர் இருந்தால் உடனே Auto-Fix செய்வேன்!"
                    AiReplyLang.TANGLISH -> "Vanakkam! Naan SkyWave AI. Voice-la pesunga illa type pannunga — unga language-laye reply panren, app bug/stream error irundha udane Auto-Fix panren!"
                    AiReplyLang.HINDI -> "नमस्ते! मैं SkyWave AI हूँ। बोलकर या टाइप करके पूछिए — मैं आपकी ही भाषा में जवाब दूँगा और कोई भी बग/स्ट्रीम समस्या तुरंत Auto-Fix करूँगा!"
                    else -> "Hi! I'm SkyWave AI. Speak with the Mic or type in Tamil, Tanglish, Hindi, Telugu, Malayalam, Kannada or English — I reply in your language and auto-fix app bugs!"
                }
                AiAnswer(
                    msg,
                    listOf(
                        AiQuickAction("Auto-Fix App", AiActionType.AUTO_FIX_APP),
                        AiQuickAction("My Stats", AiActionType.OPEN_STATS),
                        AiQuickAction("Focus Mix", AiActionType.GENERATE_MOOD, AiMoodPreset.DEEP_FOCUS.name)
                    ),
                    lang
                )
            }

            else -> {
                val interpreted = interpretSmartSearch(q, ctx.primaryLanguage)
                val queryOut = interpreted.optimizedQuery.ifBlank { q }
                val msg = when (lang) {
                    AiReplyLang.TAMIL -> "\"$queryOut\"-ஐ YouTube Music-ல் உடனே தேடலாம், அல்லது ஏதாவது பக் இருந்தால் Auto-Fix செய்யலாம்!"
                    AiReplyLang.TANGLISH -> "\"$queryOut\" YouTube Music-la udane search pannalam, illa app bug/error irundha Auto-Fix pannalam!"
                    AiReplyLang.HINDI -> "मैं \"$queryOut\" को तुरंत YouTube Music पर खोज सकता हूँ, या कोई भी समस्या Auto-Fix कर सकता हूँ!"
                    else -> "I can search YouTube Music right away for \"$queryOut\", generate a custom mood playlist, or run Auto-Fix for any issue!"
                }
                AiAnswer(
                    msg,
                    listOf(
                        AiQuickAction("Search \"$queryOut\"", AiActionType.SEARCH_QUERY, queryOut),
                        AiQuickAction("Auto-Fix App", AiActionType.AUTO_FIX_APP),
                        AiQuickAction("Feel-Good Mix", AiActionType.GENERATE_MOOD, AiMoodPreset.FEEL_GOOD.name)
                    ),
                    lang
                )
            }
        }
    }
}
