package com.example.playback

import com.example.model.LyricsData
import com.example.model.TrackItem
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class BestPartResult(
    val positionMs: Long,
    val lyricPreview: String?,
    val reason: String
)

/**
 * Analyzes a song's synced lyrics (LRCLIB) to locate the most iconic / popular chorus hook
 * or first strong vocal entry. Falls back cleanly to a smart intro-skip estimate when synced
 * lyrics are unavailable. Results are cached per trackId for instant zero-lag jumps.
 */
object BestPartAnalyzer {
    private val cache = ConcurrentHashMap<String, BestPartResult>()

    private val trivialWords = setOf(
        "oh", "ooh", "yeah", "yea", "la", "na", "hmm", "mm", "hey", "ah", "aah", "uh", "yo"
    )

    fun analyze(
        track: TrackItem,
        lyrics: LyricsData?,
        durationMs: Long
    ): BestPartResult {
        val cacheKey = "${track.id}_${lyrics?.syncedLines?.size ?: 0}"
        cache[cacheKey]?.let { return it }

        val safeDuration = durationMs.takeIf { it > 10_000L }
            ?: (track.durationSec.takeIf { it > 10L }?.times(1000L) ?: 180_000L)

        val result = if (lyrics != null && lyrics.syncedLines.isNotEmpty()) {
            analyzeFromSyncedLyrics(lyrics, safeDuration)
        } else {
            estimateFromDuration(safeDuration)
        }

        cache[cacheKey] = result
        return result
    }

    private fun normalizeLine(raw: String): String {
        val cleaned = raw.lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned
    }

    private fun isMeaningfulLine(norm: String): Boolean {
        if (norm.length < 8) return false
        val tokens = norm.split(" ").filter { it.isNotBlank() }
        if (tokens.size < 2) return false
        if (tokens.all { it in trivialWords }) return false
        return true
    }

    private fun analyzeFromSyncedLyrics(lyrics: LyricsData, durationMs: Long): BestPartResult {
        val lines = lyrics.syncedLines.filter { it.timeMs >= 0L && it.text.isNotBlank() }
        if (lines.isEmpty()) return estimateFromDuration(durationMs)

        // Group normalized lines to detect the repeated chorus / hook (most popular part of the song!)
        val counts = mutableMapOf<String, Int>()
        val firstOccurrenceMs = mutableMapOf<String, Long>()
        val originalPreview = mutableMapOf<String, String>()

        for (line in lines) {
            val norm = normalizeLine(line.text)
            if (!isMeaningfulLine(norm)) continue
            counts[norm] = (counts[norm] ?: 0) + 1
            if (line.timeMs >= 8_000L && line.timeMs <= durationMs - 15_000L) {
                firstOccurrenceMs.putIfAbsent(norm, line.timeMs)
            } else if (!firstOccurrenceMs.containsKey(norm)) {
                firstOccurrenceMs[norm] = line.timeMs
            }
            originalPreview.putIfAbsent(norm, line.text.trim())
        }

        // Prefer lines repeated >= 2 times, scoring by repetition count + sweet-spot position (20%–55% of song)
        val bestChorus = counts.entries
            .filter { it.value >= 2 }
            .maxByOrNull { (norm, count) ->
                val ts = firstOccurrenceMs[norm] ?: 0L
                val frac = ts.toFloat() / durationMs.toFloat().coerceAtLeast(1f)
                val positionBonus = if (frac in 0.14f..0.55f) 1.5f else if (frac in 0.08f..0.70f) 0.5f else 0f
                count * 2.0f + positionBonus
            }

        if (bestChorus != null) {
            val ts = (firstOccurrenceMs[bestChorus.key] ?: 0L).coerceIn(0L, (durationMs - 10_000L).coerceAtLeast(0L))
            val preview = originalPreview[bestChorus.key]
            return BestPartResult(
                positionMs = ts,
                lyricPreview = preview,
                reason = "Chorus hook (${bestChorus.value}×)"
            )
        }

        // Fallback: jump to the first strong vocal lyric line after instrumental intro
        val vocalStart = lines.firstOrNull { line ->
            line.timeMs >= 4_000L && isMeaningfulLine(normalizeLine(line.text))
        } ?: lines.first()

        return BestPartResult(
            positionMs = vocalStart.timeMs.coerceIn(0L, (durationMs - 10_000L).coerceAtLeast(0L)),
            lyricPreview = vocalStart.text.trim(),
            reason = "Vocals start"
        )
    }

    private fun estimateFromDuration(durationMs: Long): BestPartResult {
        val target = if (durationMs <= 30_000L) {
            (durationMs * 0.27f).toLong().coerceIn(0L, (durationMs - 2_000L).coerceAtLeast(0L))
        } else {
            val safeMax = (durationMs - 20_000L).coerceAtLeast(0L)
            val safeMin = 14_000L
                .coerceAtMost((durationMs * 0.4f).toLong())
                .coerceAtLeast(0L)
                .coerceAtMost(safeMax)
            (durationMs * 0.27f).toLong().coerceIn(safeMin, safeMax)
        }
        return BestPartResult(
            positionMs = target,
            lyricPreview = null,
            reason = "Estimated drop"
        )
    }
}
