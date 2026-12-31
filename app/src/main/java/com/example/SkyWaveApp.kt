package com.example

import android.app.Application
import com.example.data.BackupHelper
import com.example.data.DownloadManagerHelper
import com.example.data.local.AuthRepository
import com.example.data.local.PreferencesRepository
import com.example.data.local.SkyWaveDatabase
import com.example.data.remote.InnerTubeClient
import com.example.data.remote.LrcLibClient
import com.example.data.remote.SupabaseClient
import com.example.playback.PlayerController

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
    }

    override fun onTerminate() {
        playerController.release()
        super.onTerminate()
    }
}
