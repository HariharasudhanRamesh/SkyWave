package com.example.data.remote

import com.example.data.StreamDiagnosticsLog
import com.example.model.AudioQuality
import com.example.model.StreamFormat
import com.example.model.StreamResult
import com.example.model.VideoQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.util.concurrent.atomic.AtomicBoolean

/**
 * OkHttp-backed NewPipeExtractor v0.27.3 bridge for resilient YouTube stream extraction.
 * Acts as a live signature-deciphering fallback alongside SkyWave's multi-client InnerTube engine.
 */
object NewPipeBridge {
    private val initialized = AtomicBoolean(false)
    private const val DEFAULT_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    fun ensureInitialized(okHttpClient: OkHttpClient) {
        if (initialized.compareAndSet(false, true)) {
            runCatching {
                NewPipe.init(OkHttpNewPipeDownloader(okHttpClient), Localization.DEFAULT)
            }.onFailure {
                initialized.set(false)
            }
        }
    }

    suspend fun extractStreams(
        okHttpClient: OkHttpClient,
        videoId: String,
        audioQuality: AudioQuality,
        videoQuality: VideoQuality,
        titleHint: String = ""
    ): StreamResult? = withContext(Dispatchers.IO) {
        runCatching {
            ensureInitialized(okHttpClient)
            val url = "https://www.youtube.com/watch?v=$videoId"
            val info = StreamInfo.getInfo(ServiceList.YouTube, url)

            val audioFormats = info.audioStreams.mapNotNull { s ->
                val sUrl = s.content?.takeIf { it.startsWith("https://") } ?: return@mapNotNull null
                StreamFormat(
                    url = sUrl,
                    mimeType = s.format?.mimeType ?: "audio/mp4",
                    bitrate = s.averageBitrate.coerceAtLeast(0) * 1000,
                    qualityLabel = "${s.averageBitrate}kbps",
                    codec = s.codec?.substringBefore(".")?.uppercase() ?: "OPUS",
                    isVideo = false,
                    sourceName = "NewPipeExtractor",
                    userAgent = DEFAULT_UA
                )
            }

            val muxedVideos = info.videoStreams.mapNotNull { s ->
                val sUrl = s.content?.takeIf { it.startsWith("https://") } ?: return@mapNotNull null
                val h = Regex("\\d+").find(s.resolution.orEmpty())?.value?.toIntOrNull() ?: 0
                StreamFormat(
                    url = sUrl,
                    mimeType = s.format?.mimeType ?: "video/mp4",
                    bitrate = s.bitrate.coerceAtLeast(0),
                    qualityLabel = s.resolution.orEmpty(),
                    codec = s.codec?.substringBefore(".")?.uppercase() ?: "H264",
                    isVideo = true,
                    height = h,
                    sourceName = "NewPipeExtractor",
                    userAgent = DEFAULT_UA,
                    isVideoOnly = false
                )
            }

            val adaptiveVideos = info.videoOnlyStreams.mapNotNull { s ->
                val sUrl = s.content?.takeIf { it.startsWith("https://") } ?: return@mapNotNull null
                val h = Regex("\\d+").find(s.resolution.orEmpty())?.value?.toIntOrNull() ?: 0
                StreamFormat(
                    url = sUrl,
                    mimeType = s.format?.mimeType ?: "video/mp4",
                    bitrate = s.bitrate.coerceAtLeast(0),
                    qualityLabel = s.resolution.orEmpty(),
                    codec = s.codec?.substringBefore(".")?.uppercase() ?: "H264",
                    isVideo = true,
                    height = h,
                    sourceName = "NewPipeExtractor HD",
                    userAgent = DEFAULT_UA,
                    isVideoOnly = true
                )
            }

            val bestAudio = when (audioQuality) {
                AudioQuality.DATA_SAVER -> audioFormats.minByOrNull { it.bitrate }
                AudioQuality.STANDARD -> audioFormats.minByOrNull { kotlin.math.abs(it.bitrate - 128_000) }
                else -> audioFormats.maxByOrNull { it.bitrate }
            }

            val bestVideo = (muxedVideos.filter { it.height in 1..videoQuality.maxHeight }.maxByOrNull { it.height })
                ?: (if (bestAudio != null) adaptiveVideos.filter { it.height in 1..videoQuality.maxHeight }.maxByOrNull { it.height } else null)
                ?: muxedVideos.firstOrNull()
                ?: info.hlsUrl?.takeIf { it.startsWith("https://") }?.let {
                    StreamFormat(it, "application/x-mpegURL", 0, "HLS Auto", "HLS", isVideo = true, sourceName = "NewPipe HLS", userAgent = DEFAULT_UA)
                }

            if (bestAudio == null && bestVideo == null) return@runCatching null

            StreamDiagnosticsLog.record(
                trackId = videoId,
                trackTitle = titleHint,
                stage = "NEWPIPE",
                source = "NewPipe v0.27.3",
                httpCode = 200,
                detail = "a=${audioFormats.size} v=${muxedVideos.size}/${adaptiveVideos.size}",
                isSuccess = true
            )

            StreamResult(
                videoId = videoId,
                audioStream = bestAudio,
                videoStream = bestVideo,
                fallbackAudioStreams = listOfNotNull(bestAudio),
                pairedAudioForVideo = if (bestVideo?.isVideoOnly == true) bestAudio else null,
                durationSec = info.duration.coerceAtLeast(0L),
                title = info.name.orEmpty(),
                author = info.uploaderName.orEmpty(),
                sourceClient = "NewPipeExtractor v0.27.3",
                resolvedAtMs = System.currentTimeMillis()
            )
        }.onFailure { err ->
            StreamDiagnosticsLog.record(
                trackId = videoId,
                trackTitle = titleHint,
                stage = "NEWPIPE",
                source = "NewPipe v0.27.3",
                detail = err.localizedMessage?.take(70) ?: "Extraction failed",
                isSuccess = false
            )
        }.getOrNull()
    }

    private class OkHttpNewPipeDownloader(
        private val client: OkHttpClient
    ) : Downloader() {
        override fun execute(request: org.schabi.newpipe.extractor.downloader.Request): Response {
            val reqBuilder = Request.Builder()
                .url(request.url())
                .header("User-Agent", DEFAULT_UA)
            request.headers().forEach { (k, values) ->
                values.forEach { v -> reqBuilder.addHeader(k, v) }
            }
            val bodyBytes = request.dataToSend()
            val method = request.httpMethod()
            when {
                method.equals("POST", true) -> reqBuilder.post((bodyBytes ?: ByteArray(0)).toRequestBody(null))
                method.equals("HEAD", true) -> reqBuilder.head()
                else -> reqBuilder.get()
            }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val respBody = resp.body?.string().orEmpty()
                val headers = mutableMapOf<String, MutableList<String>>()
                for (i in 0 until resp.headers.size) {
                    val name = resp.headers.name(i)
                    val value = resp.headers.value(i)
                    headers.getOrPut(name) { mutableListOf() }.add(value)
                }
                return Response(
                    resp.code,
                    resp.message,
                    headers,
                    respBody,
                    resp.request.url.toString()
                )
            }
        }
    }
}
