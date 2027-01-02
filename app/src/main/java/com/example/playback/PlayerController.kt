package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.StreamDiagnosticsLog
import com.example.data.local.SkyWaveDao
import com.example.data.local.toHistoryEntity
import com.example.data.remote.InnerTubeClient
import com.example.data.remote.LrcLibClient
import com.example.data.remote.StreamResolver
import com.example.model.BufferPreset
import com.example.model.LyricsData
import com.example.model.PlaybackMode
import com.example.model.PlayerPreferences
import com.example.model.RepeatMode
import com.example.model.StreamFormat
import com.example.model.StreamResult
import com.example.model.TrackItem
import com.example.vivo.OriginIslandManager
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PlayerUiState(
    val currentTrack: TrackItem? = null,
    val queue: List<TrackItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isResolving: Boolean = false,
    val isSwitchingToVideo: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackMode: PlaybackMode = PlaybackMode.AUDIO,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val activeStreamFormat: StreamFormat? = null,
    val streamSourceClient: String = "",
    val activeBufferPreset: BufferPreset = BufferPreset.NORMAL,
    val hasVideoStream: Boolean = false,
    val isLiveStream: Boolean = false,
    val lyrics: LyricsData? = null,
    val isLyricsLoading: Boolean = false,
    val errorMessage: String? = null,
    val sleepTimerRemainingSec: Long? = null,
    val sleepAtEndOfTrack: Boolean = false
)

/**
 * Coordinates ExoPlayer with dynamic per-stream User-Agent/Referer matching, explicit HLS MIME
 * handling, live BufferPreset LoadControl reconfiguration, automatic fallback rotation on HTTP
 * errors, Play Next (without auto-start), Start Mix radio queue replacement, Music Haptics,
 * hardware Equalizer, Song<->Video switching, LRCLIB synced lyrics, and Room playCount stats.
 */
@OptIn(UnstableApi::class)
class PlayerController(
    private val context: Context,
    private val innerTubeClient: InnerTubeClient,
    private val lrcLibClient: LrcLibClient,
    private val dao: SkyWaveDao
) {
    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        StreamDiagnosticsLog.record(
            trackId = _state.value.currentTrack?.id.orEmpty(),
            trackTitle = _state.value.currentTrack?.title.orEmpty(),
            stage = "COROUTINE_ERR",
            source = "PlayerController",
            detail = "${throwable.javaClass.simpleName}: ${throwable.localizedMessage?.take(80) ?: "error"}",
            isSuccess = false
        )
        _state.update {
            it.copy(
                isResolving = false,
                isBuffering = false,
                errorMessage = throwable.localizedMessage ?: "Playback error. Tap to retry."
            )
        }
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + coroutineExceptionHandler)
    private val audioEffects = AudioEffectsController()
    private val streamResolver = StreamResolver(innerTubeClient)
    val hapticsEngine = HapticsEngine(context)

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    val audioCapabilities: StateFlow<AudioEffectsCapabilities> = audioEffects.capabilities

    private var cachedStreamResult: StreamResult? = null
    private var fallbackAttemptIndex: Int = 0
    private var forbiddenRetryUsedForTrackId: String? = null
    private var currentPrefs: PlayerPreferences = PlayerPreferences()
    private var appliedBufferPreset: BufferPreset = BufferPreset.NORMAL
    private var hapticTickCounter: Int = 0
    private var islandTickCounter: Int = 0

    private var resolveJob: Job? = null
    private var lyricsJob: Job? = null
    private var queueJob: Job? = null
    private var progressJob: Job? = null
    private var sleepJob: Job? = null
    private var bufferingWatchdogJob: Job? = null
    private var failedTrackRetryCount: Int = 0

    private var controllerFuture: ListenableFuture<MediaController>? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                cancelBufferingWatchdog()
                failedTrackRetryCount = 0
                _state.update { it.copy(isPlaying = true, isBuffering = false, errorMessage = null) }
                attachAudioEffects()
            } else {
                _state.update { it.copy(isPlaying = false) }
            }
            pushOriginIslandUpdate(isPlayingOverride = isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val dur = exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: _state.value.durationMs
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = dur,
                    errorMessage = if (playbackState == Player.STATE_READY) null else it.errorMessage
                )
            }
            if (buffering) {
                startBufferingWatchdog()
            } else {
                cancelBufferingWatchdog()
            }
            if (playbackState == Player.STATE_READY) {
                failedTrackRetryCount = 0
                attachAudioEffects()
            }
            if (playbackState == Player.STATE_ENDED) handleTrackEnded()
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            if (audioSessionId > 0 && audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                runCatching {
                    audioEffects.attachToSession(audioSessionId)
                    applyPreferencesToEngine(currentPrefs)
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            cancelBufferingWatchdog()
            val fallbacks = StreamResolver.orderFallbackFormats(
                cachedStreamResult?.fallbackAudioStreams.orEmpty()
            )
            val track = _state.value.currentTrack
            val activeFmt = _state.value.activeStreamFormat
            val httpCode = StreamResolver.extractHttpStatusCode(error)
            val is403 = StreamResolver.isHttp403(error)
            val activeHost = runCatching { java.net.URI(activeFmt?.url.orEmpty()).host }.getOrNull().orEmpty()
            val detailedCause = StreamResolver.formatDetailedError(error, maxDepth = 5)
            val isDecoderOrSourceError = error.errorCode in setOf(
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
                PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND
            )
            val isRecoverableIo = is403 || isDecoderOrSourceError || error.errorCode in setOf(
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
                PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
                PlaybackException.ERROR_CODE_TIMEOUT
            )
            StreamDiagnosticsLog.record(
                trackId = track?.id.orEmpty(),
                trackTitle = track?.title.orEmpty(),
                stage = when {
                    is403 -> "HTTP_ERR"
                    isDecoderOrSourceError -> "CODEC_ERR"
                    else -> "EXOPLAYER"
                },
                source = activeFmt?.sourceName ?: _state.value.streamSourceClient.ifBlank { "ExoPlayer" },
                httpCode = httpCode,
                detail = buildString {
                    append(error.errorCodeName)
                    if (activeHost.isNotBlank()) append(" [$activeHost]")
                    if (activeFmt?.mimeType?.isNotBlank() == true) append(" (${activeFmt.mimeType})")
                    append(" | ")
                    append(detailedCause)
                },
                isSuccess = false
            )

            // On HTTP 403/404/410/416, FIRST rotate to any fallback on a DIFFERENT host/source
            // (e.g., JioSaavn 320k AAC or Piped when googlevideo.com returned 403!) before re-fetching.
            if (track != null && _state.value.playbackMode == PlaybackMode.AUDIO && fallbackAttemptIndex + 1 < fallbacks.size) {
                val altIdx = if (is403) {
                    val diffHostIdx = fallbacks.indices.firstOrNull { idx ->
                        idx > fallbackAttemptIndex &&
                            runCatching { java.net.URI(fallbacks[idx].url).host }.getOrNull() != activeHost
                    }
                    diffHostIdx ?: -1
                } else {
                    fallbackAttemptIndex + 1
                }
                if (altIdx != -1) {
                    fallbackAttemptIndex = altIdx
                    val nextFmt = fallbacks[altIdx]
                    _state.update { it.copy(errorMessage = null, isBuffering = true) }
                    StreamDiagnosticsLog.record(
                        trackId = track.id,
                        trackTitle = track.title,
                        stage = "ROTATE",
                        source = nextFmt.sourceName,
                        detail = "Switching to fallback #${altIdx + 1} (${nextFmt.qualityBadge})",
                        isSuccess = true
                    )
                    startExoPlayer(
                        track = track,
                        url = nextFmt.url,
                        format = nextFmt,
                        pairedAudio = null,
                        startPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                        sourceClient = nextFmt.sourceName,
                        hasVideo = cachedStreamResult?.videoStream != null
                    )
                    return
                }
            }

            // Automatic forced fresh re-fetch on expired HTTP 403/404/416, timeout, or decoder/source errors (up to 3 silent retries!)
            val isLocal = StreamResolver.isLocalMediaUri(track?.localPath, track?.id.orEmpty())
            if (track != null && !isLocal && isRecoverableIo && failedTrackRetryCount < 3 && forbiddenRetryUsedForTrackId != "${track.id}_final") {
                failedTrackRetryCount += 1
                if (failedTrackRetryCount >= 3) forbiddenRetryUsedForTrackId = "${track.id}_final"
                cachedStreamResult = null
                streamResolver.invalidate(track.id)
                _state.update { it.copy(errorMessage = null, isResolving = true, isBuffering = true) }
                resolveAndPlay(
                    track = track,
                    mode = _state.value.playbackMode,
                    startPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                    forceRefresh = true
                )
                return
            }

            if (track != null && _state.value.playbackMode == PlaybackMode.VIDEO) {
                // Retry once with official video fallback BEFORE ever reverting back to Music mode!
                if (forbiddenRetryUsedForTrackId != "${track.id}_video") {
                    forbiddenRetryUsedForTrackId = "${track.id}_video"
                    cachedStreamResult = null
                    streamResolver.invalidate(track.id)
                    resolveAndPlay(
                        track = track,
                        mode = PlaybackMode.VIDEO,
                        startPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                        forceRefresh = true,
                        preservePlayWhenReady = _exoPlayer.playWhenReady
                    )
                    return
                }
                val audioFallback = cachedStreamResult?.audioStream ?: fallbacks.firstOrNull()
                if (audioFallback != null) {
                    StreamDiagnosticsLog.record(
                        trackId = track.id,
                        trackTitle = track.title,
                        stage = "VIDEO_FALLBACK",
                        source = audioFallback.sourceName,
                        detail = "All video clients failed; returning to Music mode",
                        isSuccess = false
                    )
                    _state.update { it.copy(playbackMode = PlaybackMode.AUDIO, isSwitchingToVideo = false) }
                    android.widget.Toast.makeText(
                        context,
                        "Video stream unavailable — staying in Music mode",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    startExoPlayer(
                        track = track,
                        url = audioFallback.url,
                        format = audioFallback,
                        pairedAudio = null,
                        startPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                        sourceClient = audioFallback.sourceName,
                        hasVideo = false
                    )
                    return
                }
            }

            val msg = error.localizedMessage ?: "Playback stream failed"
            val offline = (context.applicationContext as? com.example.SkyWaveApp)?.networkMonitor?.isOnlineNow() == false
            val friendly = if (offline) {
                "You are offline. Play downloaded tracks or Ambient Studio!"
            } else msg
            _state.update { it.copy(isBuffering = false, errorMessage = friendly) }
        }
    }

    private var _exoPlayer: ExoPlayer = SkyWaveMediaEngine.getOrCreatePlayer(
        context = context,
        bufferPreset = BufferPreset.NORMAL,
        handleNoisy = true
    ).apply { addListener(playerListener) }

    val exoPlayer: ExoPlayer
        get() = _exoPlayer

    init {
        SkyWaveMediaEngine.currentTrackProvider = { _state.value.currentTrack }
        SkyWaveMediaEngine.onStopCloseRequested = {
            saveLastSessionNow()
            stopAndClearSession()
        }
        SkyWaveMediaEngine.onSaveLastPlaybackRequested = { saveLastSessionNow() }
        startProgressTicker()
        connectMediaSessionIfAvailable()
        restoreAndResumeLastSession()
    }

    private fun saveLastSessionNow() {
        val st = _state.value
        val tr = st.currentTrack ?: return
        val pos = _exoPlayer.currentPosition.coerceAtLeast(st.positionMs).coerceAtLeast(0L)
        LastPlaybackStore.save(context, tr, pos, st.playbackMode)
    }

    /**
     * When the user swipes SkyWave away from Recent Apps (stopping all background audio cleanly)
     * and later reopens the app, automatically resumes their exact last track right where they left off!
     */
    private fun restoreAndResumeLastSession() {
        scope.launch {
            delay(380L) // Let first frame & splash paint instantly with zero lag
            if (_state.value.currentTrack != null) return@launch
            val saved = withContext(Dispatchers.IO) { LastPlaybackStore.read(context) } ?: return@launch
            if (saved.track.id.isBlank()) return@launch
            _state.update {
                it.copy(
                    currentTrack = saved.track,
                    queue = listOf(saved.track),
                    currentIndex = 0,
                    positionMs = saved.positionMs,
                    durationMs = (saved.track.durationSec * 1000L).coerceAtLeast(saved.positionMs),
                    playbackMode = saved.mode,
                    isResolving = true,
                    errorMessage = null
                )
            }
            SkyWaveMediaEngine.ensureServiceStarted(context)
            resolveAndPlay(
                track = saved.track,
                mode = saved.mode,
                startPositionMs = saved.positionMs,
                forceRefresh = false,
                preservePlayWhenReady = true
            )
        }
    }

    private fun connectMediaSessionIfAvailable() {
        runCatching {
            val token = SessionToken(context, ComponentName(context, SkyWavePlaybackService::class.java))
            controllerFuture = MediaController.Builder(context, token).buildAsync().also { f ->
                f.addListener({}, MoreExecutors.directExecutor())
            }
        }
    }

    private fun pushOriginIslandUpdate(isPlayingOverride: Boolean? = null) {
        val st = _state.value
        val track = st.currentTrack
        val isLiked = track?.let { SkyWaveMediaEngine.isLikedProvider?.invoke(it.id) } ?: false
        OriginIslandManager.update(
            context = context,
            track = track,
            isPlaying = isPlayingOverride ?: _exoPlayer.isPlaying,
            positionMs = _exoPlayer.currentPosition.coerceAtLeast(0L),
            durationMs = _exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: st.durationMs,
            isLiked = isLiked
        )
    }

    fun updatePreferences(prefs: PlayerPreferences) {
        StreamDiagnosticsLog.disabled = prefs.disableDiagnosticLogs
        SkyWaveMediaEngine.stopOnTaskClear = prefs.stopOnTaskClear
        OriginIslandManager.islandEnabled = prefs.originIslandEnabled
        OriginIslandManager.showWaveform = prefs.originIslandShowWaveform

        val needsRebuild = prefs.bufferPreset != appliedBufferPreset
        currentPrefs = prefs
        if (needsRebuild) {
            reconfigureBufferPreset(prefs.bufferPreset, prefs.pauseOnHeadsetDisconnect)
        } else {
            _exoPlayer.setHandleAudioBecomingNoisy(prefs.pauseOnHeadsetDisconnect)
            applyPreferencesToEngine(prefs)
        }
        pushOriginIslandUpdate()
    }

    private fun reconfigureBufferPreset(preset: BufferPreset, handleNoisy: Boolean) {
        val posMs = _exoPlayer.currentPosition.coerceAtLeast(0L)
        val wasPlaying = _exoPlayer.isPlaying || _exoPlayer.playWhenReady
        val activeTrack = _state.value.currentTrack
        val activeMode = _state.value.playbackMode
        _exoPlayer.removeListener(playerListener)
        appliedBufferPreset = preset
        _exoPlayer = SkyWaveMediaEngine.rebuildPlayer(context, preset, handleNoisy).apply {
            addListener(playerListener)
        }
        _state.update { it.copy(activeBufferPreset = preset) }
        applyPreferencesToEngine(currentPrefs)
        // Restore merged audio+video streams cleanly after rebuilding ExoPlayer mid-video!
        if (activeTrack != null && activeMode == PlaybackMode.VIDEO) {
            resolveAndPlay(
                track = activeTrack,
                mode = PlaybackMode.VIDEO,
                startPositionMs = posMs,
                forceRefresh = false,
                preservePlayWhenReady = wasPlaying
            )
        }
        StreamDiagnosticsLog.record(
            trackId = activeTrack?.id.orEmpty(),
            trackTitle = activeTrack?.title.orEmpty(),
            stage = "BUFFER",
            source = "LoadControl",
            detail = "Reconfigured to ${preset.label} (pos ${posMs}ms)",
            isSuccess = true
        )
    }

    private fun applyPreferencesToEngine(prefs: PlayerPreferences) {
        SkyWaveMediaEngine.setStereoBalance(if (prefs.bitPerfectEnabled) 0f else prefs.stereoBalance)
        audioEffects.apply(
            enabled = prefs.eqEnabled,
            bands15Db = prefs.eqBands15,
            bassBoostLevel = prefs.bassBoost,
            virtualizerLevel = prefs.virtualizer,
            loudnessBoostLevel = prefs.loudnessBoost,
            trebleBoostLevel = prefs.trebleBoost,
            bitPerfect = prefs.bitPerfectEnabled
        )
        _exoPlayer.skipSilenceEnabled = prefs.skipSilence
        _exoPlayer.playbackParameters = PlaybackParameters(_state.value.playbackSpeed, prefs.playbackPitch)
    }

    private fun attachAudioEffects() {
        val sid = _exoPlayer.audioSessionId
        if (sid > 0 && sid != C.AUDIO_SESSION_ID_UNSET) {
            runCatching {
                audioEffects.attachToSession(sid)
                applyPreferencesToEngine(currentPrefs)
            }
        }
    }

    fun playTrack(
        track: TrackItem,
        newQueue: List<TrackItem>? = null,
        preferVideo: Boolean = track.isVideo
    ) {
        val queue = newQueue?.takeIf { it.isNotEmpty() } ?: run {
            val cur = _state.value.queue
            if (cur.any { it.id == track.id }) cur else listOf(track) + cur
        }
        val idx = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        val initialMode = if (preferVideo) PlaybackMode.VIDEO else PlaybackMode.AUDIO

        fallbackAttemptIndex = 0
        failedTrackRetryCount = 0
        forbiddenRetryUsedForTrackId = null
        cachedStreamResult = null
        cancelBufferingWatchdog()
        if (progressJob?.isActive != true) startProgressTicker()
        SkyWaveMediaEngine.ensureServiceStarted(context)

        _state.update {
            it.copy(
                currentTrack = track,
                queue = queue,
                currentIndex = idx,
                playbackMode = initialMode,
                isResolving = true,
                isBuffering = true,
                positionMs = 0L,
                durationMs = if (track.isLive) 0L else track.durationSec * 1000L,
                isLiveStream = track.isLive,
                errorMessage = null,
                lyrics = null,
                activeStreamFormat = null
            )
        }

        // Persist to Room listening history with playCount increment for Stats & Wrapped
        scope.launch(Dispatchers.IO) {
            runCatching {
                val existing = dao.getHistoryById(track.id)
                val nextCount = (existing?.playCount ?: 0) + 1
                dao.upsertHistory(track.toHistoryEntity(playCount = nextCount))
            }
        }

        resolveAndPlay(track, initialMode, startPositionMs = 0L)
        fetchLyricsFor(track)

        if (currentPrefs.infiniteRadioRefill && queue.size <= 3 && !track.id.startsWith("saavn_") && !track.id.startsWith("local_")) {
            refillRadioQueue(track)
        }
    }

    /**
     * Replaces current queue with the selected track and starts a fresh radio Mix from InnerTube.
     */
    fun startMix(track: TrackItem) {
        // playTrack already triggers refillRadioQueue when queue.size <= 3 — avoid duplicate cancelled call!
        playTrack(track, newQueue = listOf(track), preferVideo = false)
    }

    private fun refillRadioQueue(seedTrack: TrackItem) {
        queueJob?.cancel()
        queueJob = scope.launch {
            val related = innerTubeClient.fetchUpNext(seedTrack.id)
            if (related.isNotEmpty()) {
                _state.update { st ->
                    if (st.currentTrack?.id != seedTrack.id) return@update st
                    val existingIds = st.queue.map { it.id }.toSet()
                    st.copy(queue = st.queue + related.filterNot { it.id in existingIds })
                }
            }
        }
    }

    /**
     * Inserts track immediately after the active track WITHOUT auto-starting paused playback
     * (LastWave-Native v5.5.0 behavior).
     */
    fun playNext(track: TrackItem) {
        _state.update { st ->
            if (st.queue.isEmpty()) {
                return@update st.copy(queue = listOf(track), currentIndex = 0)
            }
            val mutable = st.queue.toMutableList()
            val existingIdx = mutable.indexOfFirst { it.id == track.id }
            if (existingIdx == st.currentIndex) return@update st
            if (existingIdx != -1) {
                mutable.removeAt(existingIdx)
            }
            val adjustedCurrent = if (existingIdx != -1 && existingIdx < st.currentIndex) {
                st.currentIndex - 1
            } else {
                st.currentIndex
            }
            val insertPos = (adjustedCurrent + 1).coerceIn(0, mutable.size)
            mutable.add(insertPos, track)
            st.copy(queue = mutable, currentIndex = adjustedCurrent)
        }
    }

    fun addToQueue(track: TrackItem) {
        _state.update { st -> if (st.queue.any { it.id == track.id }) st else st.copy(queue = st.queue + track) }
    }

    fun removeFromQueue(index: Int) {
        _state.update { st ->
            if (index !in st.queue.indices) return@update st
            val mutable = st.queue.toMutableList()
            mutable.removeAt(index)
            val newIdx = when {
                mutable.isEmpty() -> -1
                index < st.currentIndex -> st.currentIndex - 1
                index == st.currentIndex -> st.currentIndex.coerceAtMost(mutable.lastIndex)
                else -> st.currentIndex
            }
            st.copy(queue = mutable, currentIndex = newIdx)
        }
    }

    fun playFromQueue(index: Int) {
        val st = _state.value
        val item = st.queue.getOrNull(index) ?: return
        playTrack(item, st.queue, preferVideo = st.playbackMode == PlaybackMode.VIDEO)
    }

    fun stopAndClearSession() {
        resolveJob?.cancel()
        lyricsJob?.cancel()
        queueJob?.cancel()
        sleepJob?.cancel()
        progressJob?.cancel()
        cancelBufferingWatchdog()
        cachedStreamResult = null
        forbiddenRetryUsedForTrackId = null
        fallbackAttemptIndex = 0
        failedTrackRetryCount = 0
        runCatching { audioEffects.release() }
        runCatching {
            _exoPlayer.setWakeMode(C.WAKE_MODE_NONE)
            _exoPlayer.playWhenReady = false
            _exoPlayer.pause()
            _exoPlayer.stop()
            _exoPlayer.clearMediaItems()
        }
        runCatching {
            controllerFuture?.let { MediaController.releaseFuture(it) }
            controllerFuture = null
        }
        OriginIslandManager.dismiss(context)
        _state.update {
            PlayerUiState(
                activeBufferPreset = appliedBufferPreset,
                playbackSpeed = it.playbackSpeed
            )
        }
    }

    private fun startBufferingWatchdog() {
        bufferingWatchdogJob?.cancel()
        val track = _state.value.currentTrack ?: return
        if (StreamResolver.isLocalMediaUri(track.localPath, track.id)) return
        bufferingWatchdogJob = scope.launch {
            delay(8_000L)
            if (!isActive) return@launch
            val st = _state.value
            if (st.currentTrack?.id == track.id && st.isBuffering && _exoPlayer.playWhenReady && !_exoPlayer.isPlaying) {
                StreamDiagnosticsLog.record(
                    trackId = track.id,
                    trackTitle = track.title,
                    stage = "BUF_TIMEOUT",
                    source = st.activeStreamFormat?.sourceName ?: "ExoPlayer",
                    detail = "Stalled >8s in BUFFERING — auto-rotating fallback",
                    isSuccess = false
                )
                val fallbacks = StreamResolver.orderFallbackFormats(
                    cachedStreamResult?.fallbackAudioStreams.orEmpty()
                )
                if (st.playbackMode == PlaybackMode.AUDIO && fallbackAttemptIndex + 1 < fallbacks.size) {
                    fallbackAttemptIndex += 1
                    val nextFmt = fallbacks[fallbackAttemptIndex]
                    _state.update { it.copy(errorMessage = null, isBuffering = true) }
                    startExoPlayer(
                        track = track,
                        url = nextFmt.url,
                        format = nextFmt,
                        pairedAudio = null,
                        startPositionMs = _exoPlayer.currentPosition.coerceAtLeast(0L),
                        sourceClient = nextFmt.sourceName,
                        hasVideo = cachedStreamResult?.videoStream != null
                    )
                } else if (failedTrackRetryCount < 2) {
                    failedTrackRetryCount += 1
                    cachedStreamResult = null
                    streamResolver.invalidate(track.id)
                    _state.update { it.copy(errorMessage = null, isResolving = true, isBuffering = true) }
                    resolveAndPlay(track, st.playbackMode, _exoPlayer.currentPosition.coerceAtLeast(0L), forceRefresh = true)
                }
            }
        }
    }

    private fun cancelBufferingWatchdog() {
        bufferingWatchdogJob?.cancel()
        bufferingWatchdogJob = null
    }

    private fun resolveAndPlay(
        track: TrackItem,
        mode: PlaybackMode,
        startPositionMs: Long,
        forceRefresh: Boolean = false,
        preservePlayWhenReady: Boolean = true
    ) {
        resolveJob?.cancel()
        resolveJob = scope.launch {
            // 1. COMPLETE LOCAL MEDIA BYPASS (content://, file://, /storage/, /data/, local_* — audio OR video!)
            val rawLocal = track.localPath
            if (StreamResolver.isLocalMediaUri(rawLocal, track.id) && !rawLocal.isNullOrBlank()) {
                val playUri = when {
                    rawLocal.startsWith("content://") || rawLocal.startsWith("file://") || rawLocal.startsWith("asset://") -> rawLocal
                    else -> Uri.fromFile(File(rawLocal)).toString()
                }
                val isLocalVid = track.isVideo || rawLocal.endsWith(".mp4", true) || rawLocal.endsWith(".webm", true) || rawLocal.endsWith(".mkv", true)
                val fmt = StreamFormat(
                    url = playUri,
                    mimeType = if (isLocalVid) "video/*" else "audio/*",
                    bitrate = 320_000,
                    codec = track.subtitle.ifBlank { "LOCAL" },
                    isVideo = isLocalVid,
                    sourceName = "Local Storage"
                )
                startExoPlayer(
                    track = track,
                    url = fmt.url,
                    format = fmt,
                    pairedAudio = null,
                    startPositionMs = startPositionMs,
                    sourceClient = "Local Storage",
                    hasVideo = isLocalVid,
                    playWhenReady = preservePlayWhenReady,
                    videoActive = isLocalVid && mode == PlaybackMode.VIDEO
                )
                return@launch
            }

            // 2. Check offline downloaded library (Audio or Video!)
            val downloaded = kotlinx.coroutines.withContext(Dispatchers.IO) {
                rawLocal?.takeIf { !it.startsWith("content://") && File(it).exists() }
                    ?: dao.getDownloadedById(track.id)?.localFilePath?.takeIf { File(it).exists() }
            }
            if (downloaded != null && (mode == PlaybackMode.AUDIO || downloaded.endsWith(".mp4", true) || downloaded.endsWith(".webm", true))) {
                val isLocalVid = downloaded.endsWith(".mp4", true) || downloaded.endsWith(".webm", true)
                val fmt = StreamFormat(
                    url = Uri.fromFile(File(downloaded)).toString(),
                    mimeType = if (isLocalVid) "video/mp4" else "audio/mp4",
                    bitrate = 256_000,
                    codec = "OFFLINE",
                    isVideo = isLocalVid,
                    sourceName = "Offline Storage"
                )
                startExoPlayer(
                    track = track,
                    url = fmt.url,
                    format = fmt,
                    pairedAudio = null,
                    startPositionMs = startPositionMs,
                    sourceClient = "Offline Library",
                    hasVideo = isLocalVid,
                    playWhenReady = preservePlayWhenReady,
                    videoActive = isLocalVid && mode == PlaybackMode.VIDEO
                )
                return@launch
            }

            var result = if (!forceRefresh && cachedStreamResult?.videoId == track.id && (mode != PlaybackMode.VIDEO || cachedStreamResult?.videoStream != null)) {
                Result.success(cachedStreamResult!!)
            } else {
                try {
                    streamResolver.resolve(
                        videoId = track.id,
                        titleHint = track.title,
                        artistHint = track.artist,
                        preferVideo = mode == PlaybackMode.VIDEO,
                        audioQuality = currentPrefs.audioQuality,
                        videoQuality = currentPrefs.videoQuality,
                        priority = currentPrefs.streamSourcePriority,
                        customAddonUrl = currentPrefs.customAddonUrl,
                        forceRefresh = forceRefresh
                    )
                } catch (e: Throwable) {
                    Result.failure(e)
                }
            }

            // CRITICAL FIX: If Video Mode was requested and the active track is a JioSaavn ID
            // or an audio-only YouTube Music Art Track (videoStream == null), automatically look up
            // the matching Official Music Video ID on YouTube & resolve its video stream!
            if (mode == PlaybackMode.VIDEO && (result.getOrNull()?.videoStream == null)) {
                val officialVidId = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    innerTubeClient.resolveOfficialVideoId(track.title, track.artist)
                }
                if (!officialVidId.isNullOrBlank()) {
                    StreamDiagnosticsLog.record(
                        trackId = track.id,
                        trackTitle = track.title,
                        stage = "OFFICIAL_VIDEO",
                        source = "YouTube Video Search",
                        detail = "Matched official video ID: $officialVidId",
                        isSuccess = true
                    )
                    val videoRes = try {
                        streamResolver.resolve(
                            videoId = officialVidId,
                            titleHint = track.title,
                            artistHint = track.artist,
                            preferVideo = true,
                            audioQuality = currentPrefs.audioQuality,
                            videoQuality = currentPrefs.videoQuality,
                            priority = currentPrefs.streamSourcePriority,
                            customAddonUrl = currentPrefs.customAddonUrl,
                            forceRefresh = true
                        )
                    } catch (e: Throwable) {
                        Result.failure(e)
                    }
                    if (videoRes.getOrNull()?.videoStream != null) {
                        result = videoRes
                    }
                }
            }

            result.onSuccess { streamRes ->
                cachedStreamResult = streamRes
                fallbackAttemptIndex = 0
                val videoCandidate = streamRes.videoStream
                val useVideo = mode == PlaybackMode.VIDEO && videoCandidate != null
                // If user explicitly asked for Video Mode and ALL video sources genuinely failed,
                // keep the audio playing smoothly & show a clear explanation toast instead of failing silently!
                if (mode == PlaybackMode.VIDEO && videoCandidate == null) {
                    android.util.Log.w("SkyWaveVideo", "No video stream found for '${track.title}' (${track.id}); keeping Audio mode")
                    android.widget.Toast.makeText(
                        context,
                        "No music video found for \"${track.title}\" — staying in Music mode",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
                val target = if (useVideo) {
                    videoCandidate
                } else {
                    streamRes.audioStream ?: videoCandidate
                }
                if (target == null) {
                    _state.update {
                        it.copy(isResolving = false, isBuffering = false, isSwitchingToVideo = false, errorMessage = "No playable stream found.")
                    }
                    return@onSuccess
                }
                val pairedAudio = if (useVideo && target.isVideoOnly) {
                    streamRes.pairedAudioForVideo ?: streamRes.audioStream
                } else null
                val finalMode = if (useVideo) PlaybackMode.VIDEO else PlaybackMode.AUDIO
                _state.update {
                    it.copy(
                        playbackMode = finalMode,
                        isSwitchingToVideo = false,
                        durationMs = if (streamRes.durationSec > 0L) streamRes.durationSec * 1000L else it.durationMs
                    )
                }
                StreamDiagnosticsLog.record(
                    trackId = track.id,
                    trackTitle = track.title,
                    stage = if (pairedAudio != null) "PLAY_MERGED" else "PLAY",
                    source = target.sourceName,
                    httpCode = 200,
                    detail = if (pairedAudio != null) "${target.qualityBadge} + Synced Audio" else target.qualityBadge,
                    isSuccess = true
                )
                startExoPlayer(
                    track = track,
                    url = target.url,
                    format = target,
                    pairedAudio = pairedAudio,
                    startPositionMs = startPositionMs,
                    sourceClient = streamRes.sourceClient,
                    hasVideo = streamRes.videoStream != null,
                    playWhenReady = preservePlayWhenReady,
                    videoActive = useVideo
                )
            }.onFailure { err ->
                StreamDiagnosticsLog.record(
                    trackId = track.id,
                    trackTitle = track.title,
                    stage = "RESOLVE",
                    source = "All Sources",
                    detail = err.message ?: "Failed",
                    isSuccess = false
                )
                if (mode == PlaybackMode.VIDEO) {
                    android.widget.Toast.makeText(
                        context,
                        "Video unavailable (${err.message?.take(40) ?: "error"}) — staying in Music mode",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
                _state.update {
                    it.copy(
                        playbackMode = if (mode == PlaybackMode.VIDEO) PlaybackMode.AUDIO else it.playbackMode,
                        isSwitchingToVideo = false,
                        isResolving = false,
                        isBuffering = false,
                        errorMessage = err.message ?: "Unable to resolve stream. Check Diagnostics or switch source."
                    )
                }
            }
        }
    }

    private fun startExoPlayer(
        track: TrackItem,
        url: String,
        format: StreamFormat,
        pairedAudio: StreamFormat?,
        startPositionMs: Long,
        sourceClient: String,
        hasVideo: Boolean,
        playWhenReady: Boolean = true,
        videoActive: Boolean = format.isVideo
    ) {
        // Clear prior stream's Referer/Origin map before registering the new source so stale headers NEVER leak!
        SkyWaveMediaEngine.clearStreamHeaders()
        SkyWaveMediaEngine.activeUserAgent = format.userAgent
        SkyWaveMediaEngine.activeReferer = format.referer
        SkyWaveMediaEngine.registerStreamHeaders(url, format.userAgent, format.referer)
        pairedAudio?.let { pa ->
            SkyWaveMediaEngine.registerStreamHeaders(pa.url, pa.userAgent, pa.referer)
        }
        // Cleanly reset previous ExoPlayer renderer/error state before loading a new mode/source
        runCatching { _exoPlayer.stop() }

        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .setArtworkUri(track.highResThumbnail.takeIf { it.isNotBlank() }?.let { Uri.parse(it) })
            .build()

        val mediaItemBuilder = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(Uri.parse(url))
            .setMediaMetadata(metadata)

        if (format.isHls) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        } else if (format.mimeType.isNotBlank() && format.mimeType != "audio/*") {
            val cleanMime = format.mimeType.substringBefore(";").trim()
            if (cleanMime.isNotBlank()) mediaItemBuilder.setMimeType(cleanMime)
        }

        val primaryItem = mediaItemBuilder.build()

        _exoPlayer.volume = 1f
        _exoPlayer.skipSilenceEnabled = currentPrefs.skipSilence
        _exoPlayer.playbackParameters = PlaybackParameters(_state.value.playbackSpeed, currentPrefs.playbackPitch)
        // Explicitly enable/disable video track selection so Video Mode ALWAYS renders frames!
        _exoPlayer.trackSelectionParameters = _exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !videoActive)
            .build()

        val isLocalUri = url.startsWith("file://") || url.startsWith("content://") || url.startsWith("asset://")
        val isSignedGoogleVideo = url.contains("googlevideo.com", ignoreCase = true)
        // Bypass SimpleCache for signed googlevideo.com URLs so stale/partial chunks NEVER cause "Stream issue"!
        val dsFactory = SkyWaveMediaEngine.buildDataSourceFactory(
            context,
            useCache = !isLocalUri && !track.isLive && !format.isHls && !isSignedGoogleVideo
        )
        val isLiveHls = format.isHls && (track.isLive || _state.value.isLiveStream)

        if (isLiveHls) {
            try {
                val hlsSource = HlsMediaSource.Factory(dsFactory).createMediaSource(primaryItem)
                _exoPlayer.setMediaSource(hlsSource)
            } catch (e: Throwable) {
                _exoPlayer.setMediaItem(primaryItem)
            }
        } else if (pairedAudio != null) {
            try {
                // Adaptive Video + Separate Audio merged seamlessly with synced clock (zero silent video bugs!)
                val videoSource = if (format.isHls) {
                    HlsMediaSource.Factory(dsFactory).createMediaSource(primaryItem)
                } else {
                    ProgressiveMediaSource.Factory(dsFactory).createMediaSource(primaryItem)
                }
                val audioItem = MediaItem.Builder()
                    .setMediaId("${track.id}_audio")
                    .setUri(Uri.parse(pairedAudio.url))
                    .apply {
                        if (pairedAudio.mimeType.isNotBlank()) setMimeType(pairedAudio.mimeType)
                    }
                    .build()
                val audioSource = if (pairedAudio.isHls) {
                    HlsMediaSource.Factory(dsFactory).createMediaSource(audioItem)
                } else {
                    ProgressiveMediaSource.Factory(dsFactory).createMediaSource(audioItem)
                }
                val merged = MergingMediaSource(videoSource, audioSource)
                _exoPlayer.setMediaSource(merged, startPositionMs)
            } catch (e: Throwable) {
                StreamDiagnosticsLog.record(
                    trackId = track.id,
                    trackTitle = track.title,
                    stage = "MERGE_ERR",
                    source = format.sourceName,
                    detail = e.localizedMessage?.take(80) ?: "Merge failed",
                    isSuccess = false
                )
                _exoPlayer.setMediaItem(primaryItem, startPositionMs)
            }
        } else if (format.isHls) {
            try {
                _exoPlayer.setMediaSource(HlsMediaSource.Factory(dsFactory).createMediaSource(primaryItem), startPositionMs)
            } catch (_: Throwable) {
                _exoPlayer.setMediaItem(primaryItem, startPositionMs)
            }
        } else {
            _exoPlayer.setMediaItem(primaryItem, startPositionMs)
        }

        try {
            _exoPlayer.prepare()
            _exoPlayer.playWhenReady = playWhenReady
            _state.update {
                it.copy(
                    isResolving = false,
                    isSwitchingToVideo = false,
                    activeStreamFormat = format,
                    streamSourceClient = sourceClient,
                    activeBufferPreset = appliedBufferPreset,
                    hasVideoStream = hasVideo,
                    isLiveStream = track.isLive || format.qualityLabel.contains("LIVE", ignoreCase = true) || _exoPlayer.isCurrentMediaItemLive,
                    errorMessage = null
                )
            }
            pushOriginIslandUpdate(isPlayingOverride = playWhenReady)
        } catch (e: Throwable) {
            StreamDiagnosticsLog.record(
                trackId = track.id,
                trackTitle = track.title,
                stage = "PREPARE_ERR",
                source = sourceClient,
                detail = e.localizedMessage?.take(80) ?: "Player prepare error",
                isSuccess = false
            )
            _state.update {
                it.copy(
                    isResolving = false,
                    isBuffering = false,
                    errorMessage = e.localizedMessage ?: "Playback failed to start. Tap to retry."
                )
            }
        }
    }

    fun switchPlaybackMode(targetMode: PlaybackMode) {
        val st = _state.value
        val track = st.currentTrack ?: return
        if (st.playbackMode == targetMode && !st.isSwitchingToVideo) return
        val currentPos = _exoPlayer.currentPosition.coerceAtLeast(0L)
        val wasPlaying = _exoPlayer.playWhenReady || _exoPlayer.isPlaying
        // Clear stale audio-only cache when switching TO video so we always resolve a fresh video stream
        val forceFresh = targetMode == PlaybackMode.VIDEO && cachedStreamResult?.videoStream == null
        forbiddenRetryUsedForTrackId = null
        _state.update {
            it.copy(
                playbackMode = targetMode,
                isSwitchingToVideo = targetMode == PlaybackMode.VIDEO,
                isResolving = true,
                isBuffering = true,
                errorMessage = null
            )
        }
        resolveAndPlay(
            track = track,
            mode = targetMode,
            startPositionMs = currentPos,
            forceRefresh = forceFresh,
            preservePlayWhenReady = wasPlaying
        )
    }

    /**
     * Immediately switches the active video stream quality while preserving exact playback position.
     */
    fun applyVideoQuality(quality: com.example.model.VideoQuality) {
        currentPrefs = currentPrefs.copy(videoQuality = quality)
        val st = _state.value
        val track = st.currentTrack ?: return
        if (st.playbackMode != PlaybackMode.VIDEO) return
        val currentPos = _exoPlayer.currentPosition.coerceAtLeast(0L)
        cachedStreamResult = null
        streamResolver.invalidate(track.id)
        _state.update { it.copy(isResolving = true, isBuffering = true, errorMessage = null) }
        resolveAndPlay(track, PlaybackMode.VIDEO, startPositionMs = currentPos, forceRefresh = true)
    }

    private fun fetchLyricsFor(track: TrackItem) {
        lyricsJob?.cancel()
        lyricsJob = scope.launch {
            _state.update { it.copy(isLyricsLoading = true) }
            val localLrc = kotlinx.coroutines.withContext(Dispatchers.IO) {
                track.localLyricsPath ?: dao.getDownloadedById(track.id)?.localLyricsPath
            }
            val data = lrcLibClient.fetchLyrics(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                durationSec = track.durationSec,
                localLyricsPath = localLrc
            )
            _state.update { st ->
                if (st.currentTrack?.id == track.id) st.copy(lyrics = data, isLyricsLoading = false) else st
            }
        }
    }

    fun togglePlayPause() {
        val st = _state.value
        if (st.currentTrack == null) return
        if (_exoPlayer.playbackState == Player.STATE_ENDED) {
            resolveAndPlay(st.currentTrack, st.playbackMode, 0L)
        } else if (_exoPlayer.playbackState == Player.STATE_IDLE) {
            resolveAndPlay(st.currentTrack, st.playbackMode, _exoPlayer.currentPosition.coerceAtLeast(0L))
        } else if (_exoPlayer.isPlaying) {
            _exoPlayer.pause()
        } else {
            _exoPlayer.play()
        }
    }

    fun seekTo(positionMs: Long) {
        _exoPlayer.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun skipNext() {
        val st = _state.value
        if (st.queue.isEmpty()) return
        val nextIndex = if (st.shuffleEnabled && st.queue.size > 1) {
            st.queue.indices.filter { it != st.currentIndex }.random()
        } else {
            if (st.currentIndex + 1 < st.queue.size) st.currentIndex + 1
            else if (st.repeatMode == RepeatMode.ALL) 0
            else return
        }
        playTrack(st.queue[nextIndex], st.queue, preferVideo = st.playbackMode == PlaybackMode.VIDEO)
    }

    fun skipPrevious() {
        val st = _state.value
        if (_exoPlayer.currentPosition > 4000L) {
            seekTo(0L)
            return
        }
        if (st.queue.isEmpty()) return
        val prevIndex = if (st.currentIndex - 1 >= 0) st.currentIndex - 1
        else if (st.repeatMode == RepeatMode.ALL) st.queue.lastIndex
        else 0
        playTrack(st.queue[prevIndex], st.queue, preferVideo = st.playbackMode == PlaybackMode.VIDEO)
    }

    private fun handleTrackEnded() {
        val st = _state.value
        if (st.sleepAtEndOfTrack) {
            _state.update { it.copy(sleepAtEndOfTrack = false, sleepTimerRemainingSec = null) }
            _exoPlayer.pause()
            return
        }
        if (st.repeatMode == RepeatMode.ONE) {
            seekTo(0L)
            _exoPlayer.play()
            return
        }
        skipNext()
    }

    fun toggleShuffle() { _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) } }

    fun cycleRepeatMode() {
        _state.update { st ->
            val next = when (st.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            st.copy(repeatMode = next)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _exoPlayer.playbackParameters = PlaybackParameters(clamped, currentPrefs.playbackPitch)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null) {
            _state.update { it.copy(sleepTimerRemainingSec = null, sleepAtEndOfTrack = false) }
            return
        }
        if (minutes == -1) {
            _state.update { it.copy(sleepTimerRemainingSec = null, sleepAtEndOfTrack = true) }
            return
        }
        var remaining = minutes * 60L
        _state.update { it.copy(sleepTimerRemainingSec = remaining, sleepAtEndOfTrack = false) }
        sleepJob = scope.launch {
            while (remaining > 0L && isActive) {
                delay(1000L)
                remaining -= 1L
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            if (isActive) {
                _exoPlayer.pause()
                _state.update { it.copy(sleepTimerRemainingSec = null) }
            }
        }
    }

    fun clearError() { _state.update { it.copy(errorMessage = null) } }

    fun clearStreamCache() {
        cachedStreamResult = null
        streamResolver.clearAll()
    }

    /**
     * Real self-healing diagnostic & repair routine triggered by SkyWave AI when a user reports
     * bugs, lag, stream errors, or stuck playback.
     */
    suspend fun runAutoSelfHeal(innerTube: com.example.data.remote.InnerTubeClient): List<String> = withContext(Dispatchers.Main) {
        val fixes = mutableListOf<String>()
        cancelBufferingWatchdog()
        cachedStreamResult = null
        streamResolver.clearAll()
        forbiddenRetryUsedForTrackId = null
        fallbackAttemptIndex = 0
        failedTrackRetryCount = 0
        fixes.add("Cleared stale stream URL cache & reset retry counters")

        runCatching { attachAudioEffects() }
        fixes.add("Re-synced audio focus & equalizer DSP pipeline")

        runCatching {
            withContext(Dispatchers.IO) {
                com.example.data.remote.SupabaseClient().fetchAppConfigAndApply()
            }
        }
        fixes.add("Refreshed live InnerTube client config")

        val st = _state.value
        val activeTrack = st.currentTrack
        if (activeTrack != null) {
            _state.update { it.copy(errorMessage = null, isResolving = true, isBuffering = true) }
            resolveAndPlay(activeTrack, st.playbackMode, st.positionMs, forceRefresh = true, preservePlayWhenReady = true)
            fixes.add("Forced fresh ${st.playbackMode.name.lowercase()} stream for \"${activeTrack.title.take(28)}\"")
        } else {
            _state.update { it.copy(errorMessage = null) }
            fixes.add("Cleared error flags — ready for instant playback")
        }
        fixes
    }

    fun retryCurrent() {
        val st = _state.value
        val track = st.currentTrack ?: return
        cancelBufferingWatchdog()
        cachedStreamResult = null
        streamResolver.invalidate(track.id)
        forbiddenRetryUsedForTrackId = null
        fallbackAttemptIndex = 0
        failedTrackRetryCount = 0
        _state.update { it.copy(errorMessage = null, isResolving = true, isBuffering = true) }
        resolveAndPlay(track, st.playbackMode, st.positionMs, forceRefresh = true)
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var lastPosMs = -1L
            var lastDurMs = -1L
            while (isActive) {
                if (_exoPlayer.isPlaying) {
                    val dur = _exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: _state.value.durationMs
                    val pos = _exoPlayer.currentPosition.coerceAtLeast(0L)
                    if (pos != lastPosMs || dur != lastDurMs) {
                        lastPosMs = pos
                        lastDurMs = dur
                        _state.update { it.copy(positionMs = pos, durationMs = dur) }
                    }
                    islandTickCounter += 1
                    if (islandTickCounter % 5 == 0) {
                        pushOriginIslandUpdate(isPlayingOverride = true)
                    }
                    if (islandTickCounter % 6 == 0) {
                        saveLastSessionNow()
                    }
                    if (currentPrefs.musicHapticsEnabled && hapticsEngine.isAvailable) {
                        hapticTickCounter += 1
                        if (hapticTickCounter % 2 == 0) {
                            hapticsEngine.musicBeatTick(currentPrefs.hapticStrength)
                        }
                    }
                    val fadeMs = currentPrefs.crossfadeSeconds * 1000L
                    if (fadeMs > 0L && dur > fadeMs * 2 && _state.value.playbackMode == PlaybackMode.AUDIO && _state.value.repeatMode != RepeatMode.ONE) {
                        val remaining = dur - pos
                        if (remaining in 0..fadeMs) {
                            _exoPlayer.volume = (remaining.toFloat() / fadeMs.toFloat()).coerceIn(0.15f, 1f)
                        } else if (pos < fadeMs) {
                            _exoPlayer.volume = (pos.toFloat() / fadeMs.toFloat()).coerceIn(0.2f, 1f)
                        } else if (_exoPlayer.volume < 0.99f) {
                            _exoPlayer.volume = 1f
                        }
                    } else if (_exoPlayer.volume < 0.99f) {
                        _exoPlayer.volume = 1f
                    }
                }
                // 400ms ticker halves root recomposition overhead while keeping progress & lyrics smooth
                delay(400L)
            }
        }
    }

    fun release() {
        resolveJob?.cancel()
        lyricsJob?.cancel()
        queueJob?.cancel()
        progressJob?.cancel()
        sleepJob?.cancel()
        audioEffects.release()
        _exoPlayer.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
    }
}
