package com.example.data.remote

import com.example.model.LyricLine
import com.example.model.LyricsData
import com.example.model.WordTimestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Real LRCLIB synced lyrics client (same lyrics source as LastWave-Native).
 * Supports standard LRC [mm:ss.xx] timestamps and enhanced word-level <mm:ss.xx> sync.
 */
class LrcLibClient(
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val baseUrl = "https://lrclib.net/api"

    suspend fun fetchLyrics(
        trackId: String,
        title: String,
        artist: String,
        album: String = "",
        durationSec: Long = 0L,
        localLyricsPath: String? = null
    ): LyricsData? = withContext(Dispatchers.IO) {
        // 1. Check saved local .lrc file first for offline tracks
        if (!localLyricsPath.isNullOrBlank()) {
            val file = File(localLyricsPath)
            if (file.exists()) {
                val raw = runCatching { file.readText() }.getOrNull()
                if (!raw.isNullOrBlank()) {
                    val parsed = parseLrc(raw)
                    return@withContext LyricsData(
                        trackId = trackId,
                        syncedLines = parsed,
                        plainLyrics = if (parsed.isEmpty()) raw else parsed.joinToString("\n") { it.text },
                        source = "Offline LRC"
                    )
                }
            }
        }

        val cleanTitle = cleanTrackTitle(title)
        val cleanArtist = artist.substringBefore(",").substringBefore("&").substringBefore(" feat.").trim()

        // 2. Exact lookup on LRCLIB
        val exact = tryExactGet(cleanTitle, cleanArtist, album, durationSec)
        if (exact != null) return@withContext parseLyricsObject(trackId, exact)

        // 3. Fallback fuzzy search on LRCLIB
        val searched = trySearch("$cleanTitle $cleanArtist")
            ?: trySearch(cleanTitle)
        if (searched != null) return@withContext parseLyricsObject(trackId, searched)

        null
    }

    private fun tryExactGet(
        title: String,
        artist: String,
        album: String,
        durationSec: Long
    ): JSONObject? = runCatching {
        val sb = StringBuilder("$baseUrl/get?track_name=${enc(title)}&artist_name=${enc(artist)}")
        if (album.isNotBlank()) sb.append("&album_name=${enc(album)}")
        if (durationSec > 0L) sb.append("&duration=$durationSec")
        val req = Request.Builder()
            .url(sb.toString())
            .header("User-Agent", "SkyWave/1.0 (Android)")
            .build()
        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val body = resp.body?.string() ?: return@use null
            JSONObject(body)
        }
    }.getOrNull()

    private fun trySearch(query: String): JSONObject? = runCatching {
        val req = Request.Builder()
            .url("$baseUrl/search?q=${enc(query)}")
            .header("User-Agent", "SkyWave/1.0 (Android)")
            .build()
        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val body = resp.body?.string() ?: return@use null
            val arr = JSONArray(body)
            var bestPlain: JSONObject? = null
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("syncedLyrics").isNotBlank()) return@use obj
                if (bestPlain == null && obj.optString("plainLyrics").isNotBlank()) {
                    bestPlain = obj
                }
            }
            bestPlain
        }
    }.getOrNull()

    private fun parseLyricsObject(trackId: String, obj: JSONObject): LyricsData? {
        val syncedRaw = obj.optString("syncedLyrics")
        val plainRaw = obj.optString("plainLyrics")
        val syncedLines = if (syncedRaw.isNotBlank()) parseLrc(syncedRaw) else emptyList()
        if (syncedLines.isEmpty() && plainRaw.isBlank()) return null
        return LyricsData(
            trackId = trackId,
            syncedLines = syncedLines,
            plainLyrics = plainRaw,
            source = "LRCLIB"
        )
    }

    fun toLrcString(data: LyricsData): String {
        if (data.syncedLines.isNotEmpty()) {
            return data.syncedLines.joinToString("\n") { line ->
                val min = (line.timeMs / 60000L)
                val sec = (line.timeMs % 60000L) / 1000L
                val cs = (line.timeMs % 1000L) / 10L
                String.format("[%02d:%02d.%02d]%s", min, sec, cs, line.text)
            }
        }
        return data.plainLyrics
    }

    companion object {
        private val LINE_TAG_REGEX = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
        private val WORD_TAG_REGEX = Regex("<(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?>([^<]*)")

        fun parseLrc(raw: String): List<LyricLine> {
            val result = mutableListOf<LyricLine>()
            raw.lines().forEach { line ->
                val matches = LINE_TAG_REGEX.findAll(line).toList()
                if (matches.isEmpty()) return@forEach
                val afterTags = line.substring(matches.last().range.last + 1).trim()
                val wordMatches = WORD_TAG_REGEX.findAll(afterTags).toList()
                val words = wordMatches.map { m ->
                    WordTimestamp(
                        startMs = toMillis(m.groupValues[1], m.groupValues[2], m.groupValues[3]),
                        text = m.groupValues[4]
                    )
                }.filter { it.text.isNotBlank() }

                val cleanText = if (wordMatches.isNotEmpty()) {
                    afterTags.replace(WORD_TAG_REGEX, "$4").replace(Regex("\\s+"), " ").trim()
                } else {
                    afterTags
                }
                if (cleanText.isBlank()) return@forEach

                matches.forEach { m ->
                    val ts = toMillis(m.groupValues[1], m.groupValues[2], m.groupValues[3])
                    result.add(LyricLine(timeMs = ts, text = cleanText, words = words))
                }
            }
            return result.sortedBy { it.timeMs }
        }

        private fun toMillis(minStr: String, secStr: String, fracStr: String): Long {
            val min = minStr.toLongOrNull() ?: 0L
            val sec = secStr.toLongOrNull() ?: 0L
            val frac = when (fracStr.length) {
                0 -> 0L
                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                else -> fracStr.take(3).toLongOrNull() ?: 0L
            }
            return (min * 60_000L) + (sec * 1000L) + frac
        }

        private fun cleanTrackTitle(title: String): String {
            return title
                .replace(Regex("\\s*\\((Official|Lyric|Audio|Video|HD|4K|Visualizer|From)[^)]*\\)", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s*\\[(Official|Lyric|Audio|Video|HD|4K|Visualizer|From)[^]]*]", RegexOption.IGNORE_CASE), "")
                .trim()
        }

        private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")
    }
}
