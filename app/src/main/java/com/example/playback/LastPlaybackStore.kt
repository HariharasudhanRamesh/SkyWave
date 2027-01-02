package com.example.playback

import android.content.Context
import com.example.model.MediaItemType
import com.example.model.PlaybackMode
import com.example.model.TrackItem
import java.net.URLDecoder
import java.net.URLEncoder

data class SavedPlaybackSession(
    val track: TrackItem,
    val positionMs: Long,
    val mode: PlaybackMode,
    val savedAtMs: Long
)

/**
 * Lightweight pure-Kotlin SharedPreferences store persisting the exact last playing song &
 * millisecond position so when the user swipes SkyWave away from Recent Apps (stopping all
 * background audio immediately) and later REOPENS SkyWave, playback resumes cleanly from
 * where they left off!
 *
 * Uses URL-encoded key=value framing (zero org.json dependency; 100% JVM-testable & fast).
 */
object LastPlaybackStore {
    private const val PREFS_NAME = "skywave_last_session"
    private const val KEY_DATA = "last_session_kv"

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")
    private fun dec(v: String): String = runCatching { URLDecoder.decode(v, "UTF-8") }.getOrDefault(v)

    fun encode(session: SavedPlaybackSession): String = listOf(
        "id=${enc(session.track.id)}",
        "title=${enc(session.track.title)}",
        "artist=${enc(session.track.artist)}",
        "album=${enc(session.track.album)}",
        "thumb=${enc(session.track.thumbnailUrl)}",
        "dur=${session.track.durationSec}",
        "vid=${session.track.isVideo}",
        "local=${enc(session.track.localPath.orEmpty())}",
        "pos=${session.positionMs.coerceAtLeast(0L)}",
        "mode=${session.mode.name}",
        "ts=${session.savedAtMs}"
    ).joinToString("&")

    fun decode(raw: String?): SavedPlaybackSession? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val map = raw.split("&").mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else pair.substring(0, idx) to dec(pair.substring(idx + 1))
            }.toMap()
            val id = map["id"]?.ifBlank { null } ?: return null
            val isVid = map["vid"]?.toBooleanStrictOrNull() ?: false
            val local = map["local"]?.takeIf { it.isNotBlank() }
            SavedPlaybackSession(
                track = TrackItem(
                    id = id,
                    title = map["title"].orEmpty(),
                    artist = map["artist"].orEmpty(),
                    album = map["album"].orEmpty(),
                    thumbnailUrl = map["thumb"].orEmpty(),
                    durationSec = map["dur"]?.toLongOrNull() ?: 0L,
                    isVideo = isVid,
                    type = if (isVid) MediaItemType.VIDEO else MediaItemType.SONG,
                    localPath = local
                ),
                positionMs = (map["pos"]?.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                mode = runCatching { PlaybackMode.valueOf(map["mode"].orEmpty()) }.getOrDefault(PlaybackMode.AUDIO),
                savedAtMs = map["ts"]?.toLongOrNull() ?: 0L
            )
        }.getOrNull()
    }

    fun save(context: Context, track: TrackItem, positionMs: Long, mode: PlaybackMode) {
        if (track.id.isBlank() || track.isLive) return
        val payload = encode(
            SavedPlaybackSession(
                track = track,
                positionMs = positionMs.coerceAtLeast(0L),
                mode = mode,
                savedAtMs = System.currentTimeMillis()
            )
        )
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DATA, payload)
                .apply()
        }
    }

    fun read(context: Context): SavedPlaybackSession? {
        val raw = runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_DATA, null)
        }.getOrNull()
        return decode(raw)
    }
}
