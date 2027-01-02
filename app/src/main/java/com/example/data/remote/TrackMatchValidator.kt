package com.example.data.remote

import kotlin.math.abs

/**
 * Strict track similarity validator preventing fallback sources (JioSaavn / Official Video
 * search / Piped) from ever playing a completely different song under the requested title.
 */
object TrackMatchValidator {

    private val NOISE_WORDS = setOf(
        "official", "video", "audio", "lyric", "lyrics", "lyrical", "song", "songs",
        "full", "hd", "4k", "mv", "visualizer", "remastered", "remaster", "version",
        "ft", "feat", "featuring", "with", "from", "the", "a", "an", "and", "of",
        "in", "on", "to", "prod", "by", "music", "original", "hq", "topic"
    )

    fun normalizeTokens(raw: String): Set<String> {
        return raw.lowercase()
            .replace(Regex("\\[[^\\]]*\\]|\\([^)]*\\)"), " ")
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.length >= 2 && it !in NOISE_WORDS }
            .toSet()
    }

    /**
     * Returns a similarity score in [0.0 .. 1.0].
     * A candidate is accepted only if score >= threshold (default 0.45 for titles).
     */
    fun scoreCandidate(
        requestedTitle: String,
        requestedArtist: String,
        candidateTitle: String,
        candidateArtist: String = "",
        requestedDurationSec: Long = 0L,
        candidateDurationSec: Long = 0L
    ): Double {
        val reqT = normalizeTokens(requestedTitle)
        val candT = normalizeTokens(candidateTitle)
        if (reqT.isEmpty() || candT.isEmpty()) return 0.0

        val exactNormReq = reqT.joinToString(" ")
        val exactNormCand = candT.joinToString(" ")
        val titleScore = when {
            exactNormReq == exactNormCand -> 1.0
            exactNormCand.contains(exactNormReq) || exactNormReq.contains(exactNormCand) -> {
                val minLen = minOf(exactNormReq.length, exactNormCand.length).toDouble()
                val maxLen = maxOf(exactNormReq.length, exactNormCand.length).toDouble().coerceAtLeast(1.0)
                0.72 + 0.28 * (minLen / maxLen)
            }
            else -> {
                val inter = reqT.intersect(candT).size.toDouble()
                val union = reqT.union(candT).size.toDouble().coerceAtLeast(1.0)
                inter / union
            }
        }

        // Artist bonus / mild penalty when both are known
        val reqA = normalizeTokens(requestedArtist)
        val candA = normalizeTokens(candidateArtist)
        val artistAdj = if (reqA.isNotEmpty() && candA.isNotEmpty()) {
            val inter = reqA.intersect(candA).size
            if (inter > 0) 0.16 else -0.10
        } else 0.0

        // Duration sanity penalty when both durations are known (>35s mismatch is suspicious)
        val durAdj = if (requestedDurationSec > 20L && candidateDurationSec > 20L) {
            val diff = abs(requestedDurationSec - candidateDurationSec)
            when {
                diff <= 8L -> 0.08
                diff <= 25L -> 0.02
                diff > 60L -> -0.25
                else -> -0.08
            }
        } else 0.0

        return (titleScore + artistAdj + durAdj).coerceIn(0.0, 1.0)
    }

    fun isConfidentMatch(
        requestedTitle: String,
        requestedArtist: String,
        candidateTitle: String,
        candidateArtist: String = "",
        requestedDurationSec: Long = 0L,
        candidateDurationSec: Long = 0L,
        minScore: Double = 0.45
    ): Boolean {
        val reqT = normalizeTokens(requestedTitle)
        val candT = normalizeTokens(candidateTitle)
        // Must share at least one meaningful title word to prevent unrelated matches
        if (reqT.isNotEmpty() && candT.isNotEmpty() && reqT.intersect(candT).isEmpty()) {
            return false
        }
        return scoreCandidate(
            requestedTitle = requestedTitle,
            requestedArtist = requestedArtist,
            candidateTitle = candidateTitle,
            candidateArtist = candidateArtist,
            requestedDurationSec = requestedDurationSec,
            candidateDurationSec = candidateDurationSec
        ) >= minScore
    }
}
