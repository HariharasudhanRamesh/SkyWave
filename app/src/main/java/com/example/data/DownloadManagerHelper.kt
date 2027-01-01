package com.example.data

import android.content.Context
import android.widget.Toast
import com.example.data.local.DownloadedTrackEntity
import com.example.data.local.SkyWaveDao
import com.example.data.remote.InnerTubeClient
import com.example.data.remote.LrcLibClient
import com.example.model.AudioQuality
import com.example.model.DownloadStatus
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
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Offline downloader storing audio (.m4a/.webm/.mp3) or video (.mp4) streams and synced .lrc
 * lyrics inside app-private storage (zero broad storage permissions required).
 * Supports real instant cancellation (aborts blocking OkHttp Call + cleans .part files) and deletion.
 */
class DownloadManagerHelper(
    private val context: Context,
    private val innerTubeClient: InnerTubeClient,
    private val lrcLibClient: LrcLibClient,
    private val dao: SkyWaveDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeCalls = ConcurrentHashMap<String, Call>()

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
        if (activeJobs.containsKey(track.id)) return
        updateStatus(track.id, DownloadStatus.Downloading(0.03f))
        _activeTracks.update { it + (track.id to track.copy(isVideo = downloadVideo)) }
        SkyWaveNotificationHelper.notifyDownloadProgress(context, track, 3, downloadVideo)

        var tempFile: File? = null
        val job = scope.launch {
            try {
                val streamRes = innerTubeClient.resolveStream(
                    videoId = track.id,
                    titleHint = track.title,
                    artistHint = track.artist,
                    preferVideo = downloadVideo,
                    audioQuality = audioQuality,
                    videoQuality = videoQuality
                ).getOrThrow()

                val chosenStream = if (downloadVideo && streamRes.videoStream != null) {
                    streamRes.videoStream
                } else {
                    streamRes.audioStream ?: streamRes.videoStream
                } ?: error("No downloadable stream available")

                val isSavedAsVideo = chosenStream.isVideo
                val ext = when {
                    isSavedAsVideo && chosenStream.mimeType.contains("webm") -> "webm"
                    isSavedAsVideo -> "mp4"
                    chosenStream.mimeType.contains("webm") -> "webm"
                    chosenStream.mimeType.contains("mpeg") -> "mp3"
                    else -> "m4a"
                }
                val targetFile = File(downloadsDir, "${track.id}.$ext")
                val partFile = File(downloadsDir, "${track.id}.$ext.part")
                tempFile = partFile

                val req = Request.Builder()
                    .url(chosenStream.url)
                    .header("User-Agent", chosenStream.userAgent)
                    .apply { if (!chosenStream.referer.isNullOrBlank()) header("Referer", chosenStream.referer) }
                    .build()

                val call = innerTubeClient.okHttpClient.newCall(req)
                activeCalls[track.id] = call

                call.execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body ?: error("Empty response")
                    val total = body.contentLength().takeIf { it > 0 } ?: chosenStream.contentLength
                    var readTotal = 0L
                    var lastEmit = 0L
                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                if (!isActive) throw CancellationException("Download cancelled")
                                val n = input.read(buf)
                                if (n == -1) break
                                output.write(buf, 0, n)
                                readTotal += n
                                val now = System.currentTimeMillis()
                                if (total > 0L && (now - lastEmit > 120L || readTotal == total)) {
                                    lastEmit = now
                                    val p = (readTotal.toFloat() / total.toFloat()).coerceIn(0.03f, 0.96f)
                                    updateStatus(track.id, DownloadStatus.Downloading(p))
                                    SkyWaveNotificationHelper.notifyDownloadProgress(context, track, (p * 100).toInt(), isSavedAsVideo)
                                }
                            }
                        }
                    }
                }

                if (!isActive) throw CancellationException("Download cancelled")
                if (partFile.exists()) {
                    if (targetFile.exists()) targetFile.delete()
                    partFile.renameTo(targetFile)
                }

                var savedLrcPath: String? = null
                if (saveLyrics && isActive) {
                    val lrcData = runCatching {
                        lrcLibClient.fetchLyrics(
                            trackId = track.id,
                            title = track.title,
                            artist = track.artist,
                            album = track.album,
                            durationSec = track.durationSec
                        )
                    }.getOrNull()
                    if (lrcData != null) {
                        val lrcFile = File(lyricsDir, "${track.id}.lrc")
                        lrcFile.writeText(lrcLibClient.toLrcString(lrcData))
                        savedLrcPath = lrcFile.absolutePath
                    }
                }

                val badge = if (isSavedAsVideo) {
                    "VIDEO • ${chosenStream.qualityLabel.ifBlank { chosenStream.qualityBadge }}"
                } else {
                    chosenStream.qualityBadge
                }
                dao.upsertDownload(
                    DownloadedTrackEntity(
                        id = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        thumbnailUrl = track.thumbnailUrl,
                        durationSec = if (streamRes.durationSec > 0L) streamRes.durationSec else track.durationSec,
                        isVideo = isSavedAsVideo,
                        localFilePath = targetFile.absolutePath,
                        localLyricsPath = savedLrcPath,
                        fileSizeBytes = targetFile.length(),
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
                runCatching { tempFile?.delete() }
                cleanupPartialFiles(track.id)
                updateStatus(track.id, DownloadStatus.Idle)
            } catch (e: Exception) {
                runCatching { tempFile?.delete() }
                cleanupPartialFiles(track.id)
                if (activeJobs[track.id]?.isCancelled == true) {
                    updateStatus(track.id, DownloadStatus.Idle)
                } else {
                    updateStatus(track.id, DownloadStatus.Failed(e.message ?: "Download failed"))
                    SkyWaveNotificationHelper.notifyDownloadFailed(context, track, e.message ?: "Error")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            context,
                            "Download failed: ${e.localizedMessage ?: "error"}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } finally {
                activeCalls.remove(track.id)
                activeJobs.remove(track.id)
                _activeTracks.update { it - track.id }
            }
        }
        activeJobs[track.id] = job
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

    fun cancelDownload(trackId: String) {
        // Abort blocking OkHttp socket call FIRST so the download halts instantaneously!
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
