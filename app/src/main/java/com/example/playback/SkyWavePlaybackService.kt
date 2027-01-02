package com.example.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.example.model.BufferPreset
import com.example.model.TrackItem
import com.example.vivo.OriginIslandManager
import com.example.vivo.VivoOriginHelper
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Process-wide single ExoPlayer + SimpleCache host shared between PlayerController and
 * SkyWavePlaybackService so lock-screen playback, swipe-away survival, PlayerView video
 * rendering, MergingMediaSource audio/video sync, and MediaSession notifications all share
 * ONE real playback engine.
 */
@OptIn(UnstableApi::class)
object SkyWaveMediaEngine {
    @Volatile
    var activeUserAgent: String =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36"

    @Volatile
    var activeReferer: String? = null

    private val headerRegistry = com.example.data.remote.StreamResolver.Companion.HeaderRegistry()

    fun registerStreamHeaders(url: String?, userAgent: String, referer: String?) {
        headerRegistry.register(url, userAgent, referer)
    }

    fun clearStreamHeaders() {
        headerRegistry.clear()
        activeReferer = null
    }

    @Volatile
    var stopOnTaskClear: Boolean = true

    @Volatile
    var hasSeenAppTask: Boolean = false

    fun markTaskVisible() {
        hasSeenAppTask = true
    }

    @Volatile
    var currentTrackProvider: (() -> TrackItem?)? = null

    @Volatile
    var isLikedProvider: ((String) -> Boolean)? = null

    @Volatile
    var onToggleLikeRequested: ((String) -> Unit)? = null

    @Volatile
    var onStopCloseRequested: (() -> Unit)? = null

    @Volatile
    var onSaveLastPlaybackRequested: (() -> Unit)? = null

    private var simpleCache: SimpleCache? = null
    private var cachedHttpClient: OkHttpClient? = null
    private var activeService: SkyWavePlaybackService? = null
    private var sharedPlayer: ExoPlayer? = null
    private var currentBufferPreset: BufferPreset = BufferPreset.NORMAL
    private val stereoBalanceProcessor = StereoBalanceAudioProcessor()

    fun setStereoBalance(balance: Float) {
        stereoBalanceProcessor.setBalance(balance)
    }

    fun registerService(service: SkyWavePlaybackService?) {
        activeService = service
    }

    fun getOrCreateCache(context: Context): SimpleCache {
        simpleCache?.let { return it }
        synchronized(this) {
            simpleCache?.let { return it }
            val cacheDir = File(context.applicationContext.cacheDir, "skywave_media_cache")
            val evictor = LeastRecentlyUsedCacheEvictor(256L * 1024L * 1024L) // 256 MB LRU
            val dbProvider = StandaloneDatabaseProvider(context.applicationContext)
            return SimpleCache(cacheDir, evictor, dbProvider).also { simpleCache = it }
        }
    }

    fun getOkHttpClient(): OkHttpClient {
        cachedHttpClient?.let { return it }
        synchronized(this) {
            cachedHttpClient?.let { return it }
            return OkHttpClient.Builder()
                .connectionPool(okhttp3.ConnectionPool(10, 5, TimeUnit.MINUTES))
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(12, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .retryOnConnectionFailure(true)
                .addInterceptor { chain ->
                    val origReq = chain.request()
                    val resolved = headerRegistry.resolve(
                        requestUrl = origReq.url.toString(),
                        fallbackUserAgent = activeUserAgent,
                        fallbackReferer = activeReferer
                    )
                    val reqBuilder = origReq.newBuilder()
                        .header("User-Agent", resolved.userAgent)
                        .header("Accept", "*/*")
                        .header("Accept-Encoding", "identity")
                        .removeHeader("Connection")
                    val ref = resolved.referer
                    if (!ref.isNullOrBlank()) {
                        reqBuilder.header("Referer", ref)
                        val origin = runCatching {
                            val u = java.net.URI(ref)
                            if (u.scheme != null && u.host != null) "${u.scheme}://${u.host}" else null
                        }.getOrNull()
                        if (!origin.isNullOrBlank()) reqBuilder.header("Origin", origin)
                        else reqBuilder.removeHeader("Origin")
                    } else {
                        // CRITICAL: never leak stale Referer/Origin headers onto googlevideo.com clients!
                        reqBuilder.removeHeader("Referer")
                        reqBuilder.removeHeader("Origin")
                    }
                    val built = reqBuilder.build()
                    var resp = chain.proceed(built)
                    // Retry once on transient gateway/timeout codes (NEVER on 403/404/416 so ExoPlayer rotates fast!)
                    if (resp.code in setOf(502, 503, 504)) {
                        resp.close()
                        resp = chain.proceed(built)
                    }
                    resp
                }
                .build()
                .also { cachedHttpClient = it }
        }
    }

    fun buildDataSourceFactory(context: Context, useCache: Boolean = true): DataSource.Factory {
        val okHttpFactory = OkHttpDataSource.Factory(getOkHttpClient())
        val upstream = DefaultDataSource.Factory(context.applicationContext, okHttpFactory)
        if (!useCache) return upstream
        return try {
            CacheDataSource.Factory()
                .setCache(getOrCreateCache(context))
                .setUpstreamDataSourceFactory(upstream)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        } catch (_: Throwable) {
            upstream
        }
    }

    fun getOrCreatePlayer(
        context: Context,
        bufferPreset: BufferPreset = currentBufferPreset,
        handleNoisy: Boolean = true
    ): ExoPlayer {
        sharedPlayer?.let { return it }
        synchronized(this) {
            sharedPlayer?.let { return it }
            currentBufferPreset = bufferPreset
            return buildPlayer(context.applicationContext, bufferPreset, handleNoisy).also {
                sharedPlayer = it
            }
        }
    }

    fun rebuildPlayer(
        context: Context,
        bufferPreset: BufferPreset,
        handleNoisy: Boolean
    ): ExoPlayer {
        val appCtx = context.applicationContext
        val oldPlayer = sharedPlayer
        val wasPlaying = oldPlayer?.let { it.isPlaying || it.playWhenReady } ?: false
        val posMs = oldPlayer?.currentPosition?.coerceAtLeast(0L) ?: 0L
        val activeItem = oldPlayer?.currentMediaItem

        currentBufferPreset = bufferPreset
        val newPlayer = buildPlayer(appCtx, bufferPreset, handleNoisy)
        sharedPlayer = newPlayer

        activeService?.rebindPlayer(newPlayer)

        if (activeItem != null) {
            newPlayer.setMediaItem(activeItem, posMs)
            newPlayer.prepare()
            newPlayer.playWhenReady = wasPlaying
        }

        oldPlayer?.release()
        return newPlayer
    }

    private fun buildPlayer(
        context: Context,
        bufferPreset: BufferPreset,
        handleNoisy: Boolean
    ): ExoPlayer {
        val dataSourceFactory = buildDataSourceFactory(context, useCache = true)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                bufferPreset.minBufferMs.coerceAtMost(15_000),
                bufferPreset.maxBufferMs.coerceAtMost(35_000),
                450, // Ultra-fast instant start!
                900  // Snappy rebuffer recovery!
            )
            .build()

        val renderersFactory = object : androidx.media3.exoplayer.DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                ctx: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): androidx.media3.exoplayer.audio.AudioSink {
                return androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(ctx)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(stereoBalanceProcessor))
                    .build()
            }
        }

        return ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttrs, true)
            .setLoadControl(loadControl)
            .setHandleAudioBecomingNoisy(handleNoisy)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
    }

    fun ensureServiceStarted(context: Context) {
        val appCtx = context.applicationContext
        val intent = Intent(appCtx, SkyWavePlaybackService::class.java)
        try {
            appCtx.startService(intent)
        } catch (_: Throwable) {
            try {
                intent.putExtra(SkyWavePlaybackService.EXTRA_STARTED_FOREGROUND, true)
                ContextCompat.startForegroundService(appCtx, intent)
            } catch (_: Throwable) {
                // Safe fallback: ExoPlayer still plays audio while foregrounded in-app
            }
        }
    }

    fun notifyLikeStateChanged(isLiked: Boolean) {
        activeService?.refreshCustomNotificationButtons(isLiked)
    }

    fun stopServiceAndDismiss(context: Context) {
        OriginIslandManager.dismiss(context.applicationContext)
        activeService?.stopForegroundAndSelf()
    }

    fun releasePlayerForTaskRemoval() {
        runCatching {
            sharedPlayer?.let { p ->
                p.setWakeMode(C.WAKE_MODE_NONE)
                p.playWhenReady = false
                p.pause()
                p.stop()
                p.clearMediaItems()
                p.release()
            }
        }
        sharedPlayer = null
    }

    /**
     * Checks whether the foreground task has been removed and triggers full stop + notification removal.
     * Ensures zero zombie audio when Vivo OriginOS / MIUI / OneUI fires onDestroy() directly for stopWithTask="true".
     */
    fun getSharedPlayerOrNull(): ExoPlayer? = sharedPlayer

    fun releaseAll() {
        runCatching { sharedPlayer?.release() }
        sharedPlayer = null
        runCatching { simpleCache?.release() }
        simpleCache = null
    }
}

class SkyWavePlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var currentLikedState: Boolean = false
    @Volatile
    private var isStoppingForTaskRemoval: Boolean = false
    private val taskWatchHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val taskWatchRunnable = object : Runnable {
        override fun run() {
            if (isStoppingForTaskRemoval) return
            runCatching {
                val am = getSystemService(android.app.ActivityManager::class.java)
                val tasks = am?.appTasks
                if (!tasks.isNullOrEmpty()) {
                    SkyWaveMediaEngine.markTaskVisible()
                } else if (SkyWaveMediaEngine.hasSeenAppTask) {
                    // Universal fallback for ALL Android OEMs (Vivo OriginOS, Xiaomi HyperOS,
                    // Samsung OneUI, ColorOS, Pixel): app task was swiped from Recent Apps!
                    // Home button & Lock Screen keep the task in appTasks, so background play stays intact.
                    android.util.Log.i("SkyWaveService", "Task removed detected via appTasks watcher — stopping playback!")
                    performFullTeardown(releasePlayer = true, killProcess = true)
                    return
                }
            }
            taskWatchHandler.postDelayed(this, 1500L)
        }
    }

    private val sessionCallback = @OptIn(UnstableApi::class)
    object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val baseCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(COMMAND_TOGGLE_LIKE)
                .add(COMMAND_STOP_CLOSE)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(baseCommands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                ACTION_TOGGLE_LIKE -> {
                    val trackId = session.player.currentMediaItem?.mediaId
                        ?: SkyWaveMediaEngine.currentTrackProvider?.invoke()?.id
                    if (!trackId.isNullOrBlank()) {
                        val prev = SkyWaveMediaEngine.isLikedProvider?.invoke(trackId) ?: currentLikedState
                        SkyWaveMediaEngine.onToggleLikeRequested?.invoke(trackId)
                        currentLikedState = !prev
                        refreshCustomNotificationButtons(currentLikedState)
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_STOP_CLOSE -> {
                    stopForegroundAndSelf()
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }
    }

    private val servicePlayerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val track = SkyWaveMediaEngine.currentTrackProvider?.invoke()
            val player = mediaSession?.player
            if (player != null) {
                OriginIslandManager.update(
                    context = this@SkyWavePlaybackService,
                    track = track,
                    isPlaying = isPlaying,
                    positionMs = player.currentPosition.coerceAtLeast(0L),
                    durationMs = player.duration.takeIf { it > 0L && it != C.TIME_UNSET }
                        ?: (track?.durationSec ?: 0L) * 1000L,
                    isLiked = track?.let { SkyWaveMediaEngine.isLikedProvider?.invoke(it.id) } ?: false
                )
            }
            com.example.widget.SkyWaveWidgetsHelper.updateEveryWidget(this@SkyWavePlaybackService)
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            val track = SkyWaveMediaEngine.currentTrackProvider?.invoke()
            currentLikedState = track?.let { SkyWaveMediaEngine.isLikedProvider?.invoke(it.id) } ?: false
            refreshCustomNotificationButtons(currentLikedState)
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        try {
            ensureNotificationChannel()
            OriginIslandManager.ensureChannel(this)
            SkyWaveMediaEngine.registerService(this)

            val player = SkyWaveMediaEngine.getOrCreatePlayer(this)
            player.addListener(servicePlayerListener)

            val sessionActivityIntent = createNowPlayingPendingIntent(this)

            mediaSession = MediaSession.Builder(this, player)
                .setSessionActivity(sessionActivityIntent)
                .setCallback(sessionCallback)
                .setCustomLayout(buildCustomButtons(currentLikedState))
                .build()

            val delegateProvider = DefaultMediaNotificationProvider.Builder(this)
                .setNotificationId(NOTIFICATION_ID)
                .setChannelId(CHANNEL_ID)
                .setChannelName(R.string.channel_playback_name)
                .build()
                .apply {
                    setSmallIcon(R.drawable.ic_stat_skywave)
                }

            val enrichedProvider = object : MediaNotification.Provider {
                override fun createNotification(
                    mediaSession: MediaSession,
                    customLayout: ImmutableList<CommandButton>,
                    actionFactory: MediaNotification.ActionFactory,
                    onNotificationChangedCallback: MediaNotification.Provider.Callback
                ): MediaNotification {
                    val base = delegateProvider.createNotification(
                        mediaSession,
                        customLayout,
                        actionFactory,
                        onNotificationChangedCallback
                    )
                    runCatching {
                        enrichNotificationWithOriginIsland(base.notification, mediaSession.player)
                    }
                    return base
                }

                override fun handleCustomCommand(
                    session: MediaSession,
                    action: String,
                    extras: Bundle
                ): Boolean {
                    return runCatching {
                        delegateProvider.handleCustomCommand(session, action, extras)
                    }.getOrDefault(false)
                }

                override fun getNotificationChannelInfo(): MediaNotification.Provider.NotificationChannelInfo {
                    return delegateProvider.notificationChannelInfo
                }
            }

            setMediaNotificationProvider(enrichedProvider)
            // Start universal task-removal watcher (safe for Home / Lock Screen & cold widget starts)
            taskWatchHandler.removeCallbacks(taskWatchRunnable)
            taskWatchHandler.postDelayed(taskWatchRunnable, 2000L)
        } catch (t: Throwable) {
            android.util.Log.e("SkyWaveService", "Playback service init error", t)
        }
    }

    @OptIn(UnstableApi::class)
    fun rebindPlayer(newPlayer: ExoPlayer) {
        val session = mediaSession ?: return
        session.player.removeListener(servicePlayerListener)
        newPlayer.addListener(servicePlayerListener)
        session.player = newPlayer
    }

    @OptIn(UnstableApi::class)
    fun refreshCustomNotificationButtons(isLiked: Boolean) {
        currentLikedState = isLiked
        runCatching {
            mediaSession?.setCustomLayout(buildCustomButtons(isLiked))
        }
    }

    @OptIn(UnstableApi::class)
    private fun buildCustomButtons(isLiked: Boolean): List<CommandButton> {
        val likeButton = CommandButton.Builder()
            .setSessionCommand(COMMAND_TOGGLE_LIKE)
            .setDisplayName(getString(if (isLiked) R.string.action_unlike else R.string.action_like))
            .setIconResId(
                if (isLiked) android.R.drawable.btn_star_big_on
                else android.R.drawable.btn_star_big_off
            )
            .build()

        val closeButton = CommandButton.Builder()
            .setSessionCommand(COMMAND_STOP_CLOSE)
            .setDisplayName(getString(R.string.action_stop_close))
            .setIconResId(android.R.drawable.ic_menu_close_clear_cancel)
            .build()

        return listOf(likeButton, closeButton)
    }

    private fun enrichNotificationWithOriginIsland(notification: Notification, player: Player) {
        val metadata = player.mediaMetadata
        val title = metadata.title?.toString().orEmpty().ifBlank { getString(R.string.app_name) }
        val artist = metadata.artist?.toString().orEmpty().ifBlank { "SkyWave Audio" }
        val isPlaying = player.isPlaying
        val posMs = player.currentPosition.coerceAtLeast(0L)
        val durMs = player.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
        val progressPercent = if (durMs > 0L) ((posMs.toFloat() / durMs.toFloat()) * 100f).toInt().coerceIn(0, 100) else 0

        notification.visibility = Notification.VISIBILITY_PUBLIC
        notification.color = 0xFF0EA5E9.toInt()
        if (isPlaying) {
            notification.flags = notification.flags or Notification.FLAG_ONGOING_EVENT
        }

        if (OriginIslandManager.islandEnabled) {
            notification.extras.putString("android.substName", getString(R.string.app_name))
            notification.extras.putInt("vivo.summaryIconRes", R.drawable.ic_stat_skywave)
            notification.extras.putBoolean("vivo.isLiveCapsule", true)
            notification.extras.putBoolean("vivo.media.capsule.enabled", true)
            notification.extras.putString("vivo.media.capsule.title", title)
            notification.extras.putString("vivo.media.capsule.subtitle", artist)
            notification.extras.putBoolean("vivo.media.capsule.playing", isPlaying)
            notification.extras.putBoolean("vivo.media.capsule.waveform", OriginIslandManager.showWaveform && isPlaying)
            notification.extras.putInt("vivo.media.capsule.progress", progressPercent)
            notification.extras.putLong("vivo.media.capsule.positionMs", posMs)
            notification.extras.putLong("vivo.media.capsule.durationMs", durMs)
            notification.extras.putBoolean("android.requestPromotedOngoing", isPlaying)
            notification.extras.putBoolean("android.colorized", true)
        }
    }

    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        if (isStoppingForTaskRemoval) return
        try {
            super.onUpdateNotification(session, startInForegroundRequired)
        } catch (t: Throwable) {
            // Prevents ForegroundServiceStartNotAllowedException / RemoteServiceException /
            // OEM Vivo OriginOS notification restrictions from killing the entire app process.
            android.util.Log.e("SkyWaveService", "Suppressed media notification error", t)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Only post the stub foreground notification when explicitly started via
        // startForegroundService() so regular in-app startService() lets Media3 promote
        // smoothly with its real MediaStyle notification without colliding on NOTIFICATION_ID.
        val startedForeground = intent?.getBooleanExtra(EXTRA_STARTED_FOREGROUND, false) == true
        if (startedForeground) {
            try {
                ensureNotificationChannel()
                val stub = androidx.core.app.NotificationCompat.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_skywave)
                    .setContentTitle(
                        SkyWaveMediaEngine.currentTrackProvider?.invoke()?.title
                            ?: getString(R.string.app_name)
                    )
                    .setContentText(
                        SkyWaveMediaEngine.currentTrackProvider?.invoke()?.artist
                            ?: "Preparing playback…"
                    )
                    .setOngoing(false)
                    .setSilent(true)
                    .setVisibility(androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC)
                    .setContentIntent(createNowPlayingPendingIntent(this))
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        stub,
                        android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, stub)
                }
            } catch (_: Throwable) {
                // Ignore OEM/background FGS restriction; Media3 promotes once audio plays.
            }
        }
        // Return START_NOT_STICKY so Android / Vivo / Xiaomi / Samsung NEVER auto-restarts playback after swipe-away!
        try {
            super.onStartCommand(intent, flags, startId)
        } catch (_: Throwable) {
            // Keep START_NOT_STICKY even if Media3 start fails
        }
        return START_NOT_STICKY
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // PERMANENT FULL TEARDOWN when swiped from Recent Apps / Taskbar.
        // Home button & Lock Screen do NOT trigger onTaskRemoved(), so normal background playback stays intact!
        performFullTeardown(releasePlayer = true, killProcess = true)
    }

    private fun performFullTeardown(releasePlayer: Boolean, killProcess: Boolean) {
        if (isStoppingForTaskRemoval) return
        isStoppingForTaskRemoval = true
        taskWatchHandler.removeCallbacksAndMessages(null)

        // 1. Save exact last track + millisecond position BEFORE stopping so reopening resumes right here!
        runCatching { SkyWaveMediaEngine.onSaveLastPlaybackRequested?.invoke() }

        // 2. Detach listener FIRST so no callback re-posts notifications or Origin Island capsules during teardown
        runCatching { mediaSession?.player?.removeListener(servicePlayerListener) }
        runCatching { SkyWaveMediaEngine.getSharedPlayerOrNull()?.removeListener(servicePlayerListener) }

        // 2. Stop & clear PlayerController state/jobs/audioEffects FIRST while ExoPlayer instance is still valid
        runCatching { SkyWaveMediaEngine.onStopCloseRequested?.invoke() }

        // 3. Explicitly pause, stop, clear media items (and release ExoPlayer on task removal / destroy)
        runCatching {
            mediaSession?.player?.let { p ->
                (p as? ExoPlayer)?.setWakeMode(C.WAKE_MODE_NONE)
                p.playWhenReady = false
                p.pause()
                p.stop()
                p.clearMediaItems()
            }
        }
        if (releasePlayer) {
            runCatching { SkyWaveMediaEngine.releasePlayerForTaskRemoval() }
        }

        // 4. Stop ambient soundscapes, abandon audio focus & clear Origin Island / widgets
        runCatching { com.example.playback.AmbientSoundscapeEngine.stopAll() }
        runCatching { abandonAudioFocusSafely() }
        runCatching { OriginIslandManager.dismiss(this) }
        runCatching { com.example.widget.SkyWaveWidgetsHelper.updateEveryWidget(this) }

        // 5. Release MediaSession so system media controls & lock screen card disappear immediately
        runCatching {
            mediaSession?.release()
            mediaSession = null
        }

        // 6. Remove foreground notification & cancel all app notifications
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        runCatching {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.cancel(NOTIFICATION_ID)
            nm?.cancelAll()
        }

        // 7. Unregister service and stopSelf() cleanly
        runCatching { SkyWaveMediaEngine.registerService(null) }
        runCatching { stopSelf() }

        // 8. On aggressive OEM ROMs (Vivo OriginOS / ColorOS / MIUI), terminate PID cleanly on swipe-away
        // so zero lingering "Running Services" entry or audio thread survives.
        if (killProcess) {
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                runCatching { android.os.Process.killProcess(android.os.Process.myPid()) }
            }, 180L)
        }
    }

    private fun abandonAudioFocusSafely() {
        val am = getSystemService(android.media.AudioManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN)
                .build()
            am.abandonAudioFocusRequest(req)
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(null)
        }
    }

    fun stopForegroundAndSelf() {
        // Notification close button: pause/stop/clear & dismiss notification without releasing the live
        // in-app ExoPlayer so the user can pick another song later without restarting the app.
        runCatching { SkyWaveMediaEngine.onStopCloseRequested?.invoke() }
        runCatching {
            mediaSession?.player?.let { p ->
                (p as? ExoPlayer)?.setWakeMode(C.WAKE_MODE_NONE)
                p.playWhenReady = false
                p.pause()
                p.stop()
                p.clearMediaItems()
            }
        }
        runCatching { com.example.playback.AmbientSoundscapeEngine.stopAll() }
        runCatching { abandonAudioFocusSafely() }
        runCatching { OriginIslandManager.dismiss(this) }
        runCatching { com.example.widget.SkyWaveWidgetsHelper.updateEveryWidget(this) }
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        runCatching { getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID) }
        runCatching { stopSelf() }
    }

    override fun onDestroy() {
        // Guarantee full cleanup if OEM ROM invokes onDestroy() directly for stopWithTask="true"
        // (Home button & Lock Screen keep the foreground service alive and do NOT call onDestroy()).
        performFullTeardown(releasePlayer = true, killProcess = false)
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_playback_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_playback_desc)
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "skywave_playback_channel"
        const val NOTIFICATION_ID = 4201
        const val EXTRA_OPEN_NOW_PLAYING = "extra_open_now_playing"
        const val EXTRA_STARTED_FOREGROUND = "extra_started_foreground"
        const val ACTION_TOGGLE_LIKE = "com.example.skywave.ACTION_TOGGLE_LIKE"
        const val ACTION_STOP_CLOSE = "com.example.skywave.ACTION_STOP_CLOSE"

        private val COMMAND_TOGGLE_LIKE = SessionCommand(ACTION_TOGGLE_LIKE, Bundle.EMPTY)
        private val COMMAND_STOP_CLOSE = SessionCommand(ACTION_STOP_CLOSE, Bundle.EMPTY)

        fun createNowPlayingPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_NOW_PLAYING, true)
            }
            return PendingIntent.getActivity(
                context,
                1001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
