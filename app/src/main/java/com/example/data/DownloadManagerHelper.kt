package com.example.data

import android.content.Context
import android.widget.Toast
import com.example.data.local.DownloadedTrackEntity
import com.example.data.local.SkyWaveDao
import com.example.data.remote.InnerTubeClient
import com.example.data.remote.LrcLibClient
import com.example.data.remote.NewPipeBridge
import com.example.model.AudioQuality
import com.example.model.DownloadStatus
import com.example.model.StreamFormat
import com.example.model.TrackItem
import com.example.model.VideoQuality
import com.example.ui.components.SkyWaveNotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Anti-403 Multi-Source Offline Downloader storing audio (.m4a/.webm/.mp3) or video (.mp4)
 * streams and synced .lrc lyrics inside app-private storage.
 *
 * Key HTTP 403 Eliminations (v2.5.0):
 * - Chunked HTTP Range requests (1 MB blocks) matching YouTube CDN / ExoPlayer behavior.
 * - Full browser-compatible headers: User-Agent, Accept, Accept-Encoding: identity,
 *   Connection: keep-alive, Referer & derived Origin.
 * - Automatic multi-source fallback chain on HTTP 403 / 410 / 416 / 429 / 5xx:
 *   1. Primary resolved stream
 *   2. All fallbackAudioStreams from InnerTubeClient
 *   3. Fresh NewPipeExtractor v0.27.3 stream re-extraction
 *   4. Direct JioSaavn 320 kbps AAC CDN fallback (immune to YouTube 403!)
 * - Clean instant cancellation (aborts active OkHttp Call + cleans .part files).
 */
data class DownloadStorageInfo(
    val totalBytes: Long,
    val audioBytes: Long,
    val videoBytes: Long,
    val lyricsBytes: Long,
    val partialTempBytes: Long,
    val fileCount: Int
)

class DownloadManagerHelper(
    private val context: Context,
    private val innerTubeClient: InnerTubeClient,
    private val lrcLibClient: LrcLibClient,
    private val dao: SkyWaveDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val pausedIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val pendingQueue = java.util.concurrent.ConcurrentLinkedQueue<() -> Unit>()
    private val maxConcurrentDownloads = 2

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val _statusMap = MutableStateFlow<Map<String, DownloadStatus>>(emptyMap())
    val statusMap: StateFlow<Map<String, DownloadStatus>> = _statusMap.asStateFlow()

    private val _activeTracks = MutableStateFlow<Map<String, TrackItem>>(emptyMap())
    val activeTracks: StateFlow<Map<String, TrackItem>> = _activeTracks.asStateFlow()

    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply { mkdirs() }

    private val lyricsDir: File
        get() = File(context.filesDir, "lyrics").apply { mkdirs() }

    fun downloadTrack(
        track: TrackItem,
        audioQuality: AudioQuality = AudioQuality.HIGH,
        saveLyrics: Boolean = true,
        downloadVideo: Boolean = track.isVideo,
        videoQuality: VideoQuality = VideoQuality.HD
    ) {
        if (track.isLive) {
            Toast.makeText(context, "Live broadcasts cannot be downloaded offline", Toast.LENGTH_SHORT).show()
            return
        }
        if (activeJobs.containsKey(track.id)) return
        pausedIds.remove(track.id)
        _activeTracks.update { it + (track.id to track.copy(isVideo = downloadVideo)) }
        if (activeJobs.size >= maxConcurrentDownloads) {
            updateStatus(track.id, DownloadStatus.Queued)
            pendingQueue.add { downloadTrack(track, audioQuality, saveLyrics, downloadVideo, videoQuality) }
            return
        }
        updateStatus(track.id, DownloadStatus.Downloading(0.03f))
        SkyWaveNotificationHelper.notifyDownloadProgress(context, track, 3, downloadVideo)

        var tempFile: File? = null
        val job = scope.launch {
            try {
                // Build ordered anti-403 multi-source candidate list
                val candidates = mutableListOf<StreamFormat>()
                var resolvedDurationSec = track.durationSec

                // Layer 1: InnerTubeClient resolveStream + all its fallbackAudioStreams
                val primaryRes = innerTubeClient.resolveStream(
                    videoId = track.id,
                    titleHint = track.title,
                    artistHint = track.artist,
                    preferVideo = downloadVideo,
                    audioQuality = audioQuality,
                    videoQuality = videoQuality
                ).getOrNull()

                if (primaryRes != null) {
                    if (primaryRes.durationSec > 0L) resolvedDurationSec = primaryRes.durationSec
                    if (downloadVideo) {
                        primaryRes.videoStream?.let { candidates.add(it) }
                    } else {
                        primaryRes.audioStream?.let { candidates.add(it) }
                        candidates.addAll(primaryRes.fallbackAudioStreams)
                    }
                }

                // Layer 2: Fresh NewPipeExtractor v0.27.3 extraction for YouTube videos
                if (!track.id.startsWith("saavn_") && !track.id.startsWith("local_")) {
                    val npRes = runCatching {
                        NewPipeBridge.extractStreams(
                            okHttpClient = innerTubeClient.okHttpClient,
                            videoId = track.id,
                            audioQuality = audioQuality,
                            videoQuality = videoQuality,
                            titleHint = track.title
                        )
                    }.getOrNull()
                    if (npRes != null) {
                        if (npRes.durationSec > 0L) resolvedDurationSec = maxOf(resolvedDurationSec, npRes.durationSec)
                        if (downloadVideo) {
                            npRes.videoStream?.let { candidates.add(it) }
                        } else {
                            npRes.audioStream?.let { candidates.add(it) }
                            candidates.addAll(npRes.fallbackAudioStreams)
                        }
                    }
                }

                // Layer 3: Direct JioSaavn 320 kbps AAC CDN fallback (Audio mode - immune to YouTube 403!)
                if (!downloadVideo || candidates.isEmpty()) {
                    val saavnById = if (track.id.startsWith("saavn_")) {
                        innerTubeClient.resolveSaavnById(track.id.removePrefix("saavn_"), audioQuality)
                    } else null
                    val saavnByQuery = if (saavnById == null && track.title.isNotBlank()) {
                        innerTubeClient.resolveSaavnByQuery("${track.title} ${track.artist}".trim(), audioQuality)
                            ?: innerTubeClient.resolveSaavnByQuery(track.title.substringBefore("(").substringBefore("|").substringBefore("-").trim(), audioQuality)
                    } else null
                    (saavnById ?: saavnByQuery)?.let { candidates.add(it) }
                    if (downloadVideo && candidates.isEmpty()) {
                        primaryRes?.audioStream?.let { candidates.add(it) }
                    }
                }

                // Deduplicate preserving order, drop HLS manifests (not single-file downloadable)
                val uniqueCandidates = candidates
                    .filter { it.url.startsWith("https://") && !it.isHls }
                    .distinctBy { it.url }

                if (uniqueCandidates.isEmpty()) {
                    error("No downloadable stream available for this track")
                }

                var succeededStream: StreamFormat? = null
                var finalTargetFile: File? = null
                var lastErrorMsg = "HTTP 403"

                for ((idx, candidate) in uniqueCandidates.withIndex()) {
                    if (!isActive) throw CancellationException("Download cancelled")

                    val isSavedAsVideo = candidate.isVideo
                    val ext = when {
                        isSavedAsVideo && candidate.mimeType.contains("webm") -> "webm"
                        isSavedAsVideo -> "mp4"
                        candidate.mimeType.contains("webm") -> "webm"
                        candidate.mimeType.contains("mpeg") -> "mp3"
                        else -> "m4a"
                    }
                    val targetFile = File(downloadsDir, "${track.id}.$ext")
                    val partFile = File(downloadsDir, "${track.id}.$ext.part")
                    tempFile = partFile
                    // Preserve partial bytes ONLY on first candidate (resume of same stream), delete stale .part on fallback switch
                    if (idx > 0) runCatching { if (partFile.exists()) partFile.delete() }

                    StreamDiagnosticsLog.record(
                        trackId = track.id,
                        trackTitle = track.title,
                        stage = if (idx == 0) "DL_TRY" else "DL_FALLBACK",
                        source = candidate.sourceName,
                        detail = "Attempt ${idx + 1}/${uniqueCandidates.size} (${candidate.qualityBadge})",
                        isSuccess = true
                    )

                    val attempt = downloadChunkedWithRange(
                        track = track,
                        stream = candidate,
                        partFile = partFile,
                        isSavedAsVideo = isSavedAsVideo
                    )

                    if (attempt.isSuccess) {
                        if (partFile.exists() && partFile.length() > 4096L) {
                            if (targetFile.exists()) targetFile.delete()
                            partFile.renameTo(targetFile)
                            succeededStream = candidate
                            finalTargetFile = targetFile
                            StreamDiagnosticsLog.record(
                                trackId = track.id,
                                trackTitle = track.title,
                                stage = "DL_OK",
                                source = candidate.sourceName,
                                httpCode = 200,
                                detail = String.format("Saved %.2f MB", targetFile.length() / (1024.0 * 1024.0)),
                                isSuccess = true
                            )
                            break
                        } else {
                            lastErrorMsg = "Empty file received"
                            runCatching { partFile.delete() }
                        }
                    } else {
                        val err = attempt.exceptionOrNull()
                        if (err is CancellationException) throw err
                        lastErrorMsg = err?.message ?: "HTTP 403"
                        runCatching { partFile.delete() }
                        StreamDiagnosticsLog.record(
                            trackId = track.id,
                            trackTitle = track.title,
                            stage = "DL_RETRY",
                            source = candidate.sourceName,
                            detail = "Failed ($lastErrorMsg), switching source...",
                            isSuccess = false
                        )
                    }
                }

                // Final safety net: if every candidate returned 403, try a fresh JioSaavn audio lookup
                if (succeededStream == null || finalTargetFile == null) {
                    val lastChance = if (track.title.isNotBlank()) {
                        innerTubeClient.resolveSaavnByQuery(track.title.trim(), audioQuality)
                    } else null
                    if (lastChance != null && uniqueCandidates.none { it.url == lastChance.url }) {
                        val targetFile = File(downloadsDir, "${track.id}.m4a")
                        val partFile = File(downloadsDir, "${track.id}.m4a.part")
                        tempFile = partFile
                        val finalTry = downloadChunkedWithRange(track, lastChance, partFile, false)
                        if (finalTry.isSuccess && partFile.length() > 4096L) {
                            if (targetFile.exists()) targetFile.delete()
                            partFile.renameTo(targetFile)
                            succeededStream = lastChance
                            finalTargetFile = targetFile
                        }
                    }
                }

                val savedStream = succeededStream ?: error(lastErrorMsg)
                val savedFile = finalTargetFile ?: error(lastErrorMsg)
                val isSavedAsVideo = savedStream.isVideo

                var savedLrcPath: String? = null
                if (saveLyrics && isActive) {
                    val lrcData = runCatching {
                        lrcLibClient.fetchLyrics(
                            trackId = track.id,
                            title = track.title,
                            artist = track.artist,
                            album = track.album,
                            durationSec = resolvedDurationSec
                        )
                    }.getOrNull()
                    if (lrcData != null) {
                        val lrcFile = File(lyricsDir, "${track.id}.lrc")
                        lrcFile.writeText(lrcLibClient.toLrcString(lrcData))
                        savedLrcPath = lrcFile.absolutePath
                    }
                }

                val badge = if (isSavedAsVideo) {
                    "VIDEO • ${savedStream.qualityLabel.ifBlank { savedStream.qualityBadge }}"
                } else {
                    savedStream.qualityBadge
                }
                dao.upsertDownload(
                    DownloadedTrackEntity(
                        id = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        thumbnailUrl = track.thumbnailUrl,
                        durationSec = if (resolvedDurationSec > 0L) resolvedDurationSec else track.durationSec,
                        isVideo = isSavedAsVideo,
                        localFilePath = savedFile.absolutePath,
                        localLyricsPath = savedLrcPath,
                        fileSizeBytes = savedFile.length(),
                        qualityBadge = badge
                    )
                )
                updateStatus(track.id, DownloadStatus.Completed)
                SkyWaveNotificationHelper.notifyDownloadCompleted(context, track, isSavedAsVideo)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        "Saved \"${track.title}\" ${if (isSavedAsVideo) "(Video)" else "(Audio)"} offline",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (_: CancellationException) {
                if (pausedIds.contains(track.id)) {
                    // Preserve partial .part bytes for seamless HTTP Range Resume
                    val prev = (_statusMap.value[track.id] as? DownloadStatus.Downloading)?.progress ?: 0f
                    updateStatus(track.id, DownloadStatus.Paused(prev))
                } else {
                    runCatching { tempFile?.delete() }
                    cleanupPartialFiles(track.id)
                    updateStatus(track.id, DownloadStatus.Idle)
                }
            } catch (e: Exception) {
                runCatching { tempFile?.delete() }
                cleanupPartialFiles(track.id)
                if (activeJobs[track.id]?.isCancelled == true) {
                    updateStatus(track.id, DownloadStatus.Idle)
                } else {
                    val friendly = if (e.message?.contains("403") == true) {
                        "All sources blocked (403). Try again in a moment."
                    } else {
                        e.message ?: "Download failed"
                    }
                    updateStatus(track.id, DownloadStatus.Failed(friendly))
                    SkyWaveNotificationHelper.notifyDownloadFailed(context, track, friendly)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Download failed: $friendly", Toast.LENGTH_SHORT).show()
                    }
                }
            } finally {
                activeCalls.remove(track.id)
                activeJobs.remove(track.id)
                if (!pausedIds.contains(track.id)) {
                    _activeTracks.update { it - track.id }
                }
                drainQueue()
            }
        }
        activeJobs[track.id] = job
    }

    /**
     * Downloads a stream using 1 MB HTTP Range chunks (defeats YouTube CDN HTTP 403 / throttling
     * on bare full-file GET requests). Falls back seamlessly when server responds 200 OK instead of 206.
     */
    private fun downloadChunkedWithRange(
        track: TrackItem,
        stream: StreamFormat,
        partFile: File,
        isSavedAsVideo: Boolean
    ): Result<Long> = runCatching {
        val origin = stream.referer?.takeIf { it.isNotBlank() }?.let { ref ->
            runCatching {
                val u = URI(ref)
                if (u.scheme != null && u.host != null) "${u.scheme}://${u.host}" else null
            }.getOrNull()
        }

        val chunkBytes = 1024L * 1024L // 1 MB chunks
        var existingBytes = if (partFile.exists() && partFile.length() > 0L) partFile.length() else 0L
        var offset = existingBytes
        var totalLength = stream.contentLength.takeIf { it > 0L } ?: -1L
        var lastEmit = 0L

        var output = FileOutputStream(partFile, existingBytes > 0L)
        try {
            while (true) {
                if (activeJobs[track.id]?.isCancelled == true) throw CancellationException("Download cancelled")
                val endByte = if (totalLength > 0L) {
                    (offset + chunkBytes - 1L).coerceAtMost(totalLength - 1L)
                } else {
                    offset + chunkBytes - 1L
                }

                val reqBuilder = Request.Builder()
                    .url(stream.url)
                    .header("User-Agent", stream.userAgent)
                    .header("Accept", "*/*")
                    .header("Accept-Encoding", "identity")
                    .header("Connection", "keep-alive")
                    .header("Range", "bytes=$offset-$endByte")
                if (!stream.referer.isNullOrBlank()) {
                    reqBuilder.header("Referer", stream.referer)
                }
                if (!origin.isNullOrBlank()) {
                    reqBuilder.header("Origin", origin)
                }

                val call = downloadClient.newCall(reqBuilder.build())
                activeCalls[track.id] = call

                var serverSentFullBody = false
                var readThisChunk = 0L

                call.execute().use { resp ->
                    val code = resp.code
                    // If first chunk rejects Range header with 416/400, do a single header-rich GET
                    if (offset == 0L && (code == 416 || code == 400)) {
                        val plainReq = Request.Builder()
                            .url(stream.url)
                            .header("User-Agent", stream.userAgent)
                            .header("Accept", "*/*")
                            .header("Accept-Encoding", "identity")
                            .header("Connection", "keep-alive")
                            .apply {
                                if (!stream.referer.isNullOrBlank()) header("Referer", stream.referer)
                                if (!origin.isNullOrBlank()) header("Origin", origin)
                            }
                            .build()
                        val plainCall = downloadClient.newCall(plainReq)
                        activeCalls[track.id] = plainCall
                        plainCall.execute().use { pResp ->
                            if (!pResp.isSuccessful) error("HTTP ${pResp.code}")
                            val pBody = pResp.body ?: error("Empty response")
                            val pTotal = pBody.contentLength().takeIf { it > 0L } ?: totalLength
                            pBody.byteStream().use { input ->
                                val buf = ByteArray(16 * 1024)
                                while (true) {
                                    if (activeJobs[track.id]?.isCancelled == true) throw CancellationException("Download cancelled")
                                    val n = input.read(buf)
                                    if (n == -1) break
                                    output.write(buf, 0, n)
                                    offset += n
                                    val now = System.currentTimeMillis()
                                    if (pTotal > 0L && (now - lastEmit > 120L || offset == pTotal)) {
                                        lastEmit = now
                                        val p = (offset.toFloat() / pTotal.toFloat()).coerceIn(0.03f, 0.96f)
                                        updateStatus(track.id, DownloadStatus.Downloading(p))
                                        SkyWaveNotificationHelper.notifyDownloadProgress(context, track, (p * 100).toInt(), isSavedAsVideo)
                                    }
                                }
                            }
                        }
                        return@runCatching offset
                    }

                    // 416 after we already wrote bytes means EOF reached cleanly
                    if (offset > 0L && code == 416) {
                        return@runCatching offset
                    }

                    if (!resp.isSuccessful) {
                        error("HTTP $code")
                    }

                    if (code == 200) {
                        serverSentFullBody = true
                        if (existingBytes > 0L) {
                            // Server ignored Range header during resume -> restart cleanly to prevent corrupt concatenation!
                            output.close()
                            output = FileOutputStream(partFile, false)
                            existingBytes = 0L
                            offset = 0L
                        }
                        val cl = resp.body?.contentLength() ?: -1L
                        if (cl > 0L) totalLength = cl
                    } else if (code == 206) {
                        val contentRange = resp.header("Content-Range")
                        val parsedTotal = contentRange?.substringAfterLast("/")?.trim()?.toLongOrNull()
                        if (parsedTotal != null && parsedTotal > 0L) {
                            totalLength = parsedTotal
                        }
                    }

                    val body = resp.body ?: error("Empty response")
                    body.byteStream().use { input ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            if (activeJobs[track.id]?.isCancelled == true) throw CancellationException("Download cancelled")
                            val n = input.read(buf)
                            if (n == -1) break
                            output.write(buf, 0, n)
                            offset += n
                            readThisChunk += n
                            val now = System.currentTimeMillis()
                            if (totalLength > 0L && (now - lastEmit > 120L || offset >= totalLength)) {
                                lastEmit = now
                                val p = (offset.toFloat() / totalLength.toFloat()).coerceIn(0.03f, 0.96f)
                                updateStatus(track.id, DownloadStatus.Downloading(p))
                                SkyWaveNotificationHelper.notifyDownloadProgress(context, track, (p * 100).toInt(), isSavedAsVideo)
                            }
                        }
                    }
                }

                if (serverSentFullBody) break
                if (readThisChunk == 0L) break
                if (totalLength > 0L && offset >= totalLength) break
            }
        } finally {
            runCatching { output.close() }
        }
        offset
    }

    fun downloadCollection(
        tracks: List<TrackItem>,
        audioQuality: AudioQuality,
        saveLyrics: Boolean
    ) {
        tracks.forEach { t ->
            downloadTrack(t, audioQuality, saveLyrics, downloadVideo = t.isVideo)
        }
    }

    fun pauseDownload(trackId: String) {
        if (!activeJobs.containsKey(trackId)) return
        pausedIds.add(trackId)
        val prev = (_statusMap.value[trackId] as? DownloadStatus.Downloading)?.progress ?: 0f
        updateStatus(trackId, DownloadStatus.Paused(prev))
        activeCalls.remove(trackId)?.cancel()
        activeJobs.remove(trackId)?.cancel()
        Toast.makeText(context, "Download paused", Toast.LENGTH_SHORT).show()
    }

    fun resumeDownload(
        track: TrackItem,
        audioQuality: AudioQuality = AudioQuality.HIGH,
        saveLyrics: Boolean = true,
        videoQuality: VideoQuality = VideoQuality.HD
    ) {
        pausedIds.remove(track.id)
        downloadTrack(track, audioQuality, saveLyrics, downloadVideo = track.isVideo, videoQuality = videoQuality)
    }

    fun retryFailed(
        track: TrackItem,
        audioQuality: AudioQuality = AudioQuality.HIGH,
        saveLyrics: Boolean = true,
        videoQuality: VideoQuality = VideoQuality.HD
    ) {
        cleanupPartialFiles(track.id)
        updateStatus(track.id, DownloadStatus.Idle)
        downloadTrack(track, audioQuality, saveLyrics, downloadVideo = track.isVideo, videoQuality = videoQuality)
    }

    private fun drainQueue() {
        while (activeJobs.size < maxConcurrentDownloads) {
            val next = pendingQueue.poll() ?: break
            next()
        }
    }

    fun computeStorageInfo(): DownloadStorageInfo {
        var audioBytes = 0L
        var videoBytes = 0L
        var tempBytes = 0L
        var count = 0
        downloadsDir.listFiles()?.forEach { f ->
            val len = f.length()
            when {
                f.name.endsWith(".part") -> tempBytes += len
                f.name.endsWith(".mp4") -> { videoBytes += len; count++ }
                else -> { audioBytes += len; count++ }
            }
        }
        var lyricsBytes = 0L
        lyricsDir.listFiles()?.forEach { lyricsBytes += it.length() }
        return DownloadStorageInfo(
            totalBytes = audioBytes + videoBytes + lyricsBytes + tempBytes,
            audioBytes = audioBytes,
            videoBytes = videoBytes,
            lyricsBytes = lyricsBytes,
            partialTempBytes = tempBytes,
            fileCount = count
        )
    }

    fun cleanupOrphanPartFiles(): Int {
        var removed = 0
        downloadsDir.listFiles()?.forEach { f ->
            if (f.name.endsWith(".part")) {
                val id = f.name.substringBefore('.')
                if (!activeJobs.containsKey(id) && !pausedIds.contains(id)) {
                    if (runCatching { f.delete() }.getOrDefault(false)) removed++
                }
            }
        }
        return removed
    }

    fun cancelDownload(trackId: String) {
        pausedIds.remove(trackId)
        val cancelledTitle = _activeTracks.value[trackId]?.title
        activeCalls.remove(trackId)?.cancel()
        activeJobs.remove(trackId)?.cancel()
        _activeTracks.update { it - trackId }
        updateStatus(trackId, DownloadStatus.Idle)
        SkyWaveNotificationHelper.notifyDownloadCancelled(context, trackId, cancelledTitle)
        scope.launch { cleanupPartialFiles(trackId) }
        Toast.makeText(context, "Download cancelled", Toast.LENGTH_SHORT).show()
    }

    fun cancelAllActive() {
        pendingQueue.clear()
        pausedIds.clear()
        val ids = (activeJobs.keys + activeCalls.keys).toSet()
        ids.forEach { id ->
            activeCalls.remove(id)?.cancel()
            activeJobs.remove(id)?.cancel()
            updateStatus(id, DownloadStatus.Idle)
        }
        _activeTracks.value = emptyMap()
        scope.launch { ids.forEach { cleanupPartialFiles(it) } }
        if (ids.isNotEmpty()) {
            Toast.makeText(context, "Cancelled ${ids.size} download(s)", Toast.LENGTH_SHORT).show()
        }
    }

    fun cancelCollection(tracks: List<TrackItem>) {
        tracks.forEach { cancelDownload(it.id) }
    }

    fun deleteDownload(entity: DownloadedTrackEntity) {
        scope.launch {
            runCatching { File(entity.localFilePath).delete() }
            entity.localLyricsPath?.let { runCatching { File(it).delete() } }
            dao.deleteDownload(entity.id)
            updateStatus(entity.id, DownloadStatus.Idle)
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Removed \"${entity.title}\" from Downloads", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun clearAllDownloads(entities: List<DownloadedTrackEntity>) {
        cancelAllActive()
        scope.launch {
            entities.forEach { e ->
                runCatching { File(e.localFilePath).delete() }
                e.localLyricsPath?.let { runCatching { File(it).delete() } }
                dao.deleteDownload(e.id)
            }
            _statusMap.value = emptyMap()
        }
    }

    private fun cleanupPartialFiles(trackId: String) {
        runCatching {
            downloadsDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("$trackId.") && file.name.endsWith(".part")) {
                    file.delete()
                }
            }
        }
    }

    private fun updateStatus(trackId: String, status: DownloadStatus) {
        _statusMap.update { it + (trackId to status) }
    }
}
