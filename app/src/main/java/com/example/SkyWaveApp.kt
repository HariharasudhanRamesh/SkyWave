package com.example

import android.app.Application
import android.util.Log
import com.example.data.BackupHelper
import com.example.data.DownloadManagerHelper
import com.example.data.local.AuthRepository
import com.example.data.local.PreferencesRepository
import com.example.data.local.SkyWaveDatabase
import com.example.data.remote.InnerTubeClient
import com.example.data.remote.LrcLibClient
import com.example.data.remote.NewPipeBridge
import com.example.data.remote.SupabaseClient
import com.example.playback.PlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SkyWaveApp : Application() {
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
    lateinit var playerController: PlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        installCrashLogger()
        innerTubeClient = InnerTubeClient()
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
        playerController = PlayerController(
            context = this,
            innerTubeClient = innerTubeClient,
            lrcLibClient = lrcLibClient,
            dao = database.skyWaveDao()
        )
        // Asynchronously fetch remote InnerTube client config & warm NewPipeExtractor without blocking frame 1
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { NewPipeBridge.ensureInitialized(innerTubeClient.okHttpClient) }
            runCatching { supabaseClient.fetchAppConfigAndApply() }
        }
    }

    override fun onTerminate() {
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
