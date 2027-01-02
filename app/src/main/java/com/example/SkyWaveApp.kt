package com.example

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.BackupHelper
import com.example.data.CloudSyncManager
import com.example.data.DownloadManagerHelper
import com.example.data.NetworkConnectivityMonitor
import com.example.data.local.AuthRepository
import com.example.data.local.PreferencesRepository
import com.example.data.local.SkyWaveDatabase
import com.example.data.remote.InnerTubeClient
import com.example.data.remote.LrcLibClient
import com.example.data.remote.NewPipeBridge
import com.example.data.remote.SupabaseClient
import com.example.os.AndroidOsHub
import com.example.playback.PlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SkyWaveApp : Application(), ImageLoaderFactory {
    lateinit var innerTubeClient: InnerTubeClient
        private set
    lateinit var lrcLibClient: LrcLibClient
        private set
    lateinit var supabaseClient: SupabaseClient
        private set
    lateinit var database: SkyWaveDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var authRepository: AuthRepository
        private set
    lateinit var downloadManager: DownloadManagerHelper
        private set
    lateinit var backupHelper: BackupHelper
        private set
    lateinit var cloudSyncManager: CloudSyncManager
        private set
    lateinit var playerController: PlayerController
        private set
    lateinit var networkMonitor: NetworkConnectivityMonitor
        private set

    override fun newImageLoader(): ImageLoader {
        // 2027 Ultra-Fast Low-Data Coil ImageLoader: 28% RAM cache + 128 MB disk cache + RGB_565 + 90ms fade
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.28)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "skywave_image_cache"))
                    .maxSizeBytes(128L * 1024L * 1024L)
                    .build()
            }
            .okHttpClient { innerTubeClient.okHttpClient }
            .crossfade(90)
            .allowRgb565(true)
            .respectCacheHeaders(false)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        installCrashLogger()
        networkMonitor = NetworkConnectivityMonitor(this).apply { start() }
        val httpCacheDir = File(cacheDir, "skywave_http_cache")
        innerTubeClient = InnerTubeClient(
            okHttpClient = InnerTubeClient.buildOptimizedClient(httpCacheDir)
        )
        lrcLibClient = LrcLibClient()
        supabaseClient = SupabaseClient()
        database = SkyWaveDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        authRepository = AuthRepository(this)
        downloadManager = DownloadManagerHelper(
            context = this,
            innerTubeClient = innerTubeClient,
            lrcLibClient = lrcLibClient,
            dao = database.skyWaveDao()
        )
        backupHelper = BackupHelper(database.skyWaveDao())
        cloudSyncManager = CloudSyncManager(
            context = this,
            supabaseClient = supabaseClient,
            authRepository = authRepository,
            dao = database.skyWaveDao(),
            prefsRepo = preferencesRepository
        ).apply { start() }
        playerController = PlayerController(
            context = this,
            innerTubeClient = innerTubeClient,
            lrcLibClient = lrcLibClient,
            dao = database.skyWaveDao()
        )
        // Asynchronously fetch remote InnerTube config, warm NewPipeExtractor & register dynamic shortcuts
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { AndroidOsHub.registerDynamicShortcuts(this@SkyWaveApp) }
            runCatching { NewPipeBridge.ensureInitialized(innerTubeClient.okHttpClient) }
            runCatching { supabaseClient.fetchAppConfigAndApply() }
        }
    }

    override fun onTerminate() {
        networkMonitor.stop()
        playerController.release()
        super.onTerminate()
    }

    private fun installCrashLogger() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val report = buildString {
                    appendLine("SkyWave Crash Report ($ts)")
                    appendLine("Thread: ${thread.name}")
                    appendLine("Exception: ${throwable.javaClass.name}: ${throwable.message}")
                    appendLine(Log.getStackTraceString(throwable))
                }
                Log.e("SkyWaveCrash", report)
                File(filesDir, "last_crash.txt").writeText(report)
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
}
