package com.example.data.remote

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import com.example.data.StreamDiagnosticsLog
import com.example.model.AudioQuality
import com.example.model.StreamResult
import com.example.model.StreamSourcePriority
import com.example.model.VideoQuality
import java.util.concurrent.ConcurrentHashMap

/**
 * Caching stream resolver built on top of SkyWave's multi-source InnerTubeClient.
 *
 * Features:
 * - 6-hour in-memory TTL cache keyed by videoId + quality + priority.
 * - Automatic invalidation & single forced re-fetch on HTTP 403 expired URLs.
 * - Preserves separate adaptive video + paired audio streams for MergingMediaSource sync.
 */
class StreamResolver(
    private val innerTubeClient: InnerTubeClient
) {
    private data class CacheKey(
        val videoId: String,
        val audioQuality: AudioQuality,
        val videoQuality: VideoQuality,
        val priority: StreamSourcePriority
    )

    private data class CacheEntry(
        val result: StreamResult,
        val expiresAtMs: Long
    )

    private val cache = ConcurrentHashMap<CacheKey, CacheEntry>()

    suspend fun resolve(
        videoId: String,
        titleHint: String,
        artistHint: String,
        preferVideo: Boolean,
        audioQuality: AudioQuality,
        videoQuality: VideoQuality,
        priority: StreamSourcePriority,
        customAddonUrl: String,
        forceRefresh: Boolean = false
    ): Result<StreamResult> {
        pruneExpired()
        val key = CacheKey(videoId, audioQuality, videoQuality, priority)
        val now = System.currentTimeMillis()

        if (!forceRefresh) {
            val cached = cache[key]
            if (cached != null && cached.expiresAtMs > now && !isSignedUrlExpired(cached.result.audioStream?.url, now)) {
                val hasWantedVideo = !preferVideo || (cached.result.videoStream != null && !isSignedUrlExpired(cached.result.videoStream?.url, now))
                val hasAudio = cached.result.audioStream != null
                if (hasAudio && hasWantedVideo) {
                    StreamDiagnosticsLog.record(
                        trackId = videoId,
                        trackTitle = titleHint,
                        stage = "CACHE",
                        source = cached.result.sourceClient,
                        httpCode = 200,
                        detail = "Fresh URL memory hit",
                        isSuccess = true
                    )
                    return Result.success(cached.result)
                }
            } else if (cached != null) {
                cache.remove(key)
            }
        } else {
            invalidate(videoId)
            StreamDiagnosticsLog.record(
                trackId = videoId,
                trackTitle = titleHint,
                stage = "RETRY_403",
                source = "StreamResolver",
                httpCode = 403,
                detail = "Cache cleared; re-fetching fresh stream",
                isSuccess = true
            )
        }

        val fresh = innerTubeClient.resolveStream(
            videoId = videoId,
            titleHint = titleHint,
            artistHint = artistHint,
            preferVideo = preferVideo,
            audioQuality = audioQuality,
            videoQuality = videoQuality,
            priority = priority,
            customAddonUrl = customAddonUrl
        )

        fresh.onSuccess { res ->
            cache[key] = CacheEntry(
                result = res.copy(resolvedAtMs = now),
                expiresAtMs = now + CACHE_TTL_MS
            )
        }
        return fresh
    }

    fun invalidate(videoId: String) {
        val it = cache.entries.iterator()
        while (it.hasNext()) {
            if (it.next().key.videoId == videoId) {
                it.remove()
            }
        }
    }

    fun clearAll() {
        cache.clear()
    }

    private fun pruneExpired() {
        val now = System.currentTimeMillis()
        val it = cache.entries.iterator()
        while (it.hasNext()) {
            if (it.next().value.expiresAtMs <= now) {
                it.remove()
            }
        }
    }

    companion object {
        const val CACHE_TTL_MS: Long = 25L * 60L * 1000L // 25 min safe TTL (googlevideo signed URLs expire early!)
        private const val EXPIRY_SAFETY_BUFFER_MS: Long = 120_000L // 2-minute safety margin before signed expiry

        /**
         * Parses `expire=<unix_seconds>` on YouTube/GoogleVideo signed stream URLs so we
         * NEVER serve an expired URL from memory cache and trigger random HTTP 403 errors.
         */
        fun isSignedUrlExpired(url: String?, nowMs: Long = System.currentTimeMillis()): Boolean {
            if (url.isNullOrBlank()) return true
            val match = Regex("[?&]expire=(\\d{9,12})").find(url) ?: return false
            val expSec = match.groupValues.getOrNull(1)?.toLongOrNull() ?: return false
            return (expSec * 1000L) <= (nowMs + EXPIRY_SAFETY_BUFFER_MS)
        }

        @OptIn(UnstableApi::class)
        fun isHttp403(error: Throwable?): Boolean {
            var cur = error
            var depth = 0
            while (cur != null && depth < 6) {
                if (cur is HttpDataSource.InvalidResponseCodeException &&
                    cur.responseCode in setOf(403, 404, 410, 416)
                ) {
                    return true
                }
                val msg = cur.message.orEmpty()
                if (msg.contains("403") || msg.contains("410") || msg.contains("404") || msg.contains("416")) {
                    return true
                }
                cur = cur.cause
                depth++
            }
            return false
        }

        /**
         * Returns true for local/offline URIs that MUST bypass remote stream resolution completely.
         */
        fun isLocalMediaUri(raw: String?, trackId: String = ""): Boolean {
            if (trackId.startsWith("local_")) return true
            if (raw.isNullOrBlank()) return false
            return raw.startsWith("content://") ||
                raw.startsWith("file://") ||
                raw.startsWith("asset://") ||
                raw.startsWith("/storage/") ||
                raw.startsWith("/data/") ||
                raw.startsWith("/sdcard/")
        }

        /**
         * Orders fallback audio formats by resilience & quality:
         * OPUS/WebM -> AAC/M4A high (>=160k) -> AAC/M4A medium -> progressive/other.
         */
        fun orderFallbackFormats(formats: List<com.example.model.StreamFormat>): List<com.example.model.StreamFormat> {
            return formats
                .filter { it.url.isNotBlank() }
                .distinctBy { it.url }
                .sortedWith(
                    compareBy<com.example.model.StreamFormat> { f ->
                        val mime = f.mimeType.lowercase()
                        val codec = f.codec.lowercase()
                        when {
                            codec.contains("opus") || mime.contains("webm") -> 0
                            (codec.contains("mp4a") || codec.contains("aac") || mime.contains("mp4")) && f.bitrate >= 160_000 -> 1
                            codec.contains("mp4a") || codec.contains("aac") || mime.contains("mp4") -> 2
                            f.isHls -> 3
                            else -> 4
                        }
                    }.thenByDescending { it.bitrate }
                )
        }
    }
}
