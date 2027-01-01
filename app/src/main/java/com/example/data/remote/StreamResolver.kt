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
            if (cached != null && cached.expiresAtMs > now) {
                val hasWantedVideo = !preferVideo || cached.result.videoStream != null
                val hasAudio = cached.result.audioStream != null
                if (hasAudio && hasWantedVideo) {
                    StreamDiagnosticsLog.record(
                        trackId = videoId,
                        trackTitle = titleHint,
                        stage = "CACHE",
                        source = cached.result.sourceClient,
                        httpCode = 200,
                        detail = "6h memory hit",
                        isSuccess = true
                    )
                    return Result.success(cached.result)
                }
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
        const val CACHE_TTL_MS: Long = 6L * 60L * 60L * 1000L // 6 hours

        @OptIn(UnstableApi::class)
        fun isHttp403(error: Throwable?): Boolean {
            var cur = error
            var depth = 0
            while (cur != null && depth < 6) {
                if (cur is HttpDataSource.InvalidResponseCodeException && (cur.responseCode == 403 || cur.responseCode == 410)) {
                    return true
                }
                val msg = cur.message.orEmpty()
                if (msg.contains("403") || msg.contains("410")) {
                    return true
                }
                cur = cur.cause
                depth++
            }
            return false
        }
    }
}
