package com.example.data

import android.content.Context
import com.example.model.ListeningStats
import com.example.model.TrackItem
import java.util.Calendar
import java.util.Locale

data class PersonalizedProfile(
    val greeting: String,
    val vibeTitle: String,
    val topArtist: String,
    val topArtistSharePct: Int,
    val primaryLanguage: String,
    val recommendedMoodChips: List<String>,
    val dynamicQuery: String,
    val jumpBackTrackTitle: String,
    val jumpBackTrackArtist: String
)

/**
 * Per-user on-device analytics & personalization engine for SkyWave v4.2.0.
 * Analyzes each user's real Room listening history, play counts, likes, and time of day
 * to tailor Home Feed greeting/recommendations, Stats insights, and Home Screen Widgets.
 * Persists a lightweight snapshot to SharedPreferences so widgets render real data even cold.
 */
object PersonalizationEngine {
    private const val PREFS = "skywave_personal_cache"
    private const val K_PLAYS = "total_plays"
    private const val K_MINUTES = "total_minutes"
    private const val K_STREAK = "streak_days"
    private const val K_TOP_ARTIST = "top_artist"
    private const val K_TOP_TRACK = "top_track"
    private const val K_TOP_TRACK_ARTIST = "top_track_artist"
    private const val K_VIBE = "vibe_title"
    private const val K_LANG = "primary_lang"

    fun analyze(
        profileName: String,
        stats: ListeningStats,
        history: List<TrackItem>,
        liked: List<TrackItem>
    ): PersonalizedProfile {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val cleanName = profileName.trim().ifBlank { "Listener" }
        val greeting = when (hour) {
            in 5..11 -> "Good morning, $cleanName"
            in 12..16 -> "Good afternoon, $cleanName"
            in 17..21 -> "Good evening, $cleanName"
            else -> "Late night, $cleanName"
        }
        val vibeTitle = when (hour) {
            in 5..11 -> "Morning Energizer"
            in 12..16 -> "Afternoon Focus"
            in 17..21 -> "Evening Unwinder"
            else -> "Late-Night Voyager"
        }

        val topArtistEntry = stats.topArtists.firstOrNull()
        val topArtist = topArtistEntry?.first?.takeIf { it.isNotBlank() && it != "Unknown" } ?: "Your Mix"
        val sharePct = if (stats.totalPlays > 0 && topArtistEntry != null) {
            ((topArtistEntry.second.toFloat() / stats.totalPlays.toFloat()) * 100f).toInt().coerceIn(1, 100)
        } else 0

        val poolText = (history.take(30) + liked.take(20))
            .joinToString(" ") { "${it.title} ${it.artist} ${it.album}" }
            .lowercase(Locale.ROOT)

        val langScores = mapOf(
            "Tamil" to listOf("tamil", "anirudh", "ar rahman", "yuvan", "ilayaraja", "gv prakash", "harris", "kollywood", "paal dabba", "sai abhyankkar"),
            "Hindi" to listOf("hindi", "arijit", "pritam", "bollywood", "shreya", "sonu", "neha", "atif", "jubin", "vishal"),
            "Telugu" to listOf("telugu", "dsp", "thaman", "sid sriram", "tollywood", "keeravani", "anup"),
            "Malayalam" to listOf("malayalam", "sushin", "hesham", "mollywood", "vineeth", "shaan"),
            "English" to listOf("weeknd", "taylor", "drake", "billie", "ed sheeran", "coldplay", "bruno", "pop", "synthwave")
        )
        val primaryLang = langScores.maxByOrNull { (_, keys) ->
            keys.count { k -> poolText.contains(k) }
        }?.takeIf { (_, keys) -> keys.any { poolText.contains(it) } }?.key ?: "Tamil"

        val dynamicQuery = if (topArtist != "Your Mix") {
            "$topArtist $primaryLang hit songs"
        } else {
            "latest $primaryLang trending hits"
        }

        val moodChips = buildList {
            if (topArtist != "Your Mix") add(topArtist)
            add("$primaryLang Hits")
            add(
                when (hour) {
                    in 5..11 -> "Workout"
                    in 12..16 -> "Focus / Study"
                    in 17..21 -> "Chill"
                    else -> "Late Night Drive"
                }
            )
            stats.topArtists.drop(1).take(2).forEach { (artist, _) ->
                if (artist.isNotBlank() && artist != "Unknown") add(artist)
            }
        }.distinct().take(4)

        val topTrack = stats.topTracks.firstOrNull()?.first ?: history.firstOrNull()
        return PersonalizedProfile(
            greeting = greeting,
            vibeTitle = vibeTitle,
            topArtist = topArtist,
            topArtistSharePct = sharePct,
            primaryLanguage = primaryLang,
            recommendedMoodChips = moodChips,
            dynamicQuery = dynamicQuery,
            jumpBackTrackTitle = topTrack?.title?.ifBlank { "Surprise Mix" } ?: "Surprise Mix",
            jumpBackTrackArtist = topTrack?.artist?.ifBlank { "Tap to play your mix" } ?: "Tap to play your mix"
        )
    }

    @Volatile
    private var lastSnapshotSignature: String = ""

    fun persistSnapshot(context: Context, stats: ListeningStats, profile: PersonalizedProfile): Boolean {
        val sig = "${stats.totalPlays}|${stats.totalMinutes}|${stats.streakDays}|${profile.topArtist}|${profile.jumpBackTrackTitle}|${profile.vibeTitle}|${profile.primaryLanguage}"
        if (sig == lastSnapshotSignature) return false
        lastSnapshotSignature = sig
        runCatching {
            val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            sp.edit()
                .putInt(K_PLAYS, stats.totalPlays)
                .putLong(K_MINUTES, stats.totalMinutes)
                .putInt(K_STREAK, stats.streakDays)
                .putString(K_TOP_ARTIST, profile.topArtist)
                .putString(K_TOP_TRACK, profile.jumpBackTrackTitle)
                .putString(K_TOP_TRACK_ARTIST, profile.jumpBackTrackArtist)
                .putString(K_VIBE, profile.vibeTitle)
                .putString(K_LANG, profile.primaryLanguage)
                .apply()
        }
        return true
    }

    data class Snapshot(
        val totalPlays: Int,
        val totalMinutes: Long,
        val streakDays: Int,
        val topArtist: String,
        val topTrack: String,
        val topTrackArtist: String,
        val vibeTitle: String,
        val primaryLanguage: String
    )

    fun readSnapshot(context: Context): Snapshot {
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Snapshot(
            totalPlays = sp.getInt(K_PLAYS, 0),
            totalMinutes = sp.getLong(K_MINUTES, 0L),
            streakDays = sp.getInt(K_STREAK, 0),
            topArtist = sp.getString(K_TOP_ARTIST, "Play to analyze").orEmpty(),
            topTrack = sp.getString(K_TOP_TRACK, "Surprise Mix").orEmpty(),
            topTrackArtist = sp.getString(K_TOP_TRACK_ARTIST, "Tap to shuffle").orEmpty(),
            vibeTitle = sp.getString(K_VIBE, "SkyWave Studio").orEmpty(),
            primaryLanguage = sp.getString(K_LANG, "Tamil").orEmpty()
        )
    }
}
