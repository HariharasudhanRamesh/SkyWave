package com.example.data

import android.content.Context
import com.example.data.local.DownloadedTrackEntity
import com.example.data.local.SkyWaveDao
import com.example.data.remote.InnerTubeClient
import com.example.data.remote.LrcLibClient
import com.example.model.AudioQuality
import com.example.model.DownloadStatus
import com.example.model.TrackItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

/**
 * Offline downloader storing audio streams and synced .lrc lyrics inside app-private storage
 * (zero broad storage permissions required). Supports single-track and whole-album downloads.
 */
class DownloadManagerHelper(
    private val context: Context,
    private val innerTubeClient: InnerTubeClient,
    private val lrcLibClient: LrcLibClient,
    private val dao: SkyWaveDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = mutableMapOf<String, Job>()

    private val _statusMap = MutableStateFlow<Map<String, DownloadStatus>>(emptyMap())
    val statusMap: StateFlow<Map<String, DownloadStatus>> = _statusMap.asStateFlow()

    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply { mkdirs() }

    private val lyricsDir: File
        get() = File(context.filesDir, "lyrics").apply { mkdirs() }

    fun downloadTrack(
        track: TrackItem,
        audioQuality: AudioQuality = AudioQuality.HIGH,
        saveLyrics: Boolean = true
    ) {
        if (activeJobs.containsKey(track.id)) return
        updateStatus(track.id, DownloadStatus.Downloading(0.05f))

        val job = scope.launch {
            try {
                val streamRes = innerTubeClient.resolveStream(
                    videoId = track.id,
                    titleHint = track.title,
                    artistHint = track.artist,
                    audioQuality = audioQuality
                ).getOrThrow()
                val audio = streamRes.audioStream ?: streamRes.videoStream
                    ?: error("No downloadable audio stream")

                val ext = when {
                    audio.mimeType.contains("webm") -> "webm"
                    audio.mimeType.contains("mpeg") -> "mp3"
                    else -> "m4a"
                }
                val targetFile = File(downloadsDir, "${track.id}.$ext")
                val tempFile = File(downloadsDir, "${track.id}.$ext.part")

                val req = Request.Builder()
                    .url(audio.url)
                    .header("User-Agent", audio.userAgent)
                    .apply { if (!audio.referer.isNullOrBlank()) header("Referer", audio.referer) }
                    .build()

                innerTubeClient.okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body ?: error("Empty response")
                    val total = body.contentLength().takeIf { it > 0 } ?: audio.contentLength
                    var readTotal = 0L
                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buf = ByteArray(16 * 1024)
                            var n: Int
                            while (input.read(buf).also { n = it } != -1) {
                                output.write(buf, 0, n)
                                readTotal += n
                                if (total > 0L) {
                                    val p = (readTotal.toFloat() / total.toFloat()).coerceIn(0.05f, 0.96f)
                                    updateStatus(track.id, DownloadStatus.Downloading(p))
                                }
                            }
                        }
                    }
                }
                if (tempFile.exists()) {
                    if (targetFile.exists()) targetFile.delete()
                    tempFile.renameTo(targetFile)
                }

                // Save synced .lrc lyrics alongside offline media (LastWave v5.5.0 feature)
                var savedLrcPath: String? = null
                if (saveLyrics) {
                    val lrcData = lrcLibClient.fetchLyrics(
                        trackId = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        durationSec = track.durationSec
                    )
                    if (lrcData != null) {
                        val lrcFile = File(lyricsDir, "${track.id}.lrc")
                        lrcFile.writeText(lrcLibClient.toLrcString(lrcData))
                        savedLrcPath = lrcFile.absolutePath
                    }
                }

                dao.upsertDownload(
                    DownloadedTrackEntity(
                        id = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        thumbnailUrl = track.thumbnailUrl,
                        durationSec = if (streamRes.durationSec > 0L) streamRes.durationSec else track.durationSec,
                        isVideo = track.isVideo,
                        localFilePath = targetFile.absolutePath,
                        localLyricsPath = savedLrcPath,
                        fileSizeBytes = targetFile.length(),
                        qualityBadge = audio.qualityBadge
                    )
                )
                updateStatus(track.id, DownloadStatus.Completed)
            } catch (_: CancellationException) {
                updateStatus(track.id, DownloadStatus.Idle)
            } catch (e: Exception) {
                updateStatus(track.id, DownloadStatus.Failed(e.message ?: "Download failed"))
            } finally {
                activeJobs.remove(track.id)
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
            downloadTrack(t, audioQuality, saveLyrics)
        }
    }

    fun cancelDownload(trackId: String) {
        activeJobs[trackId]?.cancel()
        activeJobs.remove(trackId)
        updateStatus(trackId, DownloadStatus.Idle)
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
        }
    }

    fun clearAllDownloads(entities: List<DownloadedTrackEntity>) {
        scope.launch {
            entities.forEach { e ->
                runCatching { File(e.localFilePath).delete() }
                e.localLyricsPath?.let { runCatching { File(it).delete() } }
                dao.deleteDownload(e.id)
            }
            _statusMap.value = emptyMap()
        }
    }

    private fun updateStatus(trackId: String, status: DownloadStatus) {
        _statusMap.update { it + (trackId to status) }
    }
}
