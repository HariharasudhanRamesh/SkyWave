package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.playback.SkyWavePlaybackService
import com.example.ui.SkyWaveAppRoot
import com.example.ui.SkyWaveViewModel
import com.example.ui.theme.SkyWaveTheme
import com.example.ui.theme.rememberArtworkDominantColor
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val openNowPlayingTrigger = MutableStateFlow(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLink(intent)

        val app = application as SkyWaveApp
        val viewModel = ViewModelProvider(this, SkyWaveViewModel.Factory(app))[SkyWaveViewModel::class.java]

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val playerState by viewModel.playerState.collectAsStateWithLifecycle()
            val deepLinkCount by openNowPlayingTrigger.collectAsStateWithLifecycle()
            val dynamicArtColor = rememberArtworkDominantColor(
                imageUrl = playerState.currentTrack?.highResThumbnail,
                enabled = prefs.dynamicArtTint
            )
            SkyWaveTheme(
                themeMode = prefs.themeMode,
                accentPreset = prefs.accentPreset,
                fontOption = prefs.fontOption,
                glassIntensity = prefs.glassIntensity,
                dynamicArtColor = dynamicArtColor,
                gpuBlurEnabled = prefs.gpuBlurEnabled,
                appLanguage = prefs.appLanguage
            ) {
                SkyWaveAppRoot(
                    viewModel = viewModel,
                    openNowPlayingTrigger = deepLinkCount
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        if (intent?.getBooleanExtra(SkyWavePlaybackService.EXTRA_OPEN_NOW_PLAYING, false) == true) {
            intent.removeExtra(SkyWavePlaybackService.EXTRA_OPEN_NOW_PLAYING)
            openNowPlayingTrigger.value += 1
        }
    }
}
