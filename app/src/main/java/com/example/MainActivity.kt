package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AuthState
import com.example.playback.SkyWavePlaybackService
import com.example.ui.SkyWaveAppRoot
import com.example.ui.SkyWaveViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.SplashIntroScreen
import com.example.ui.theme.SkyWaveTheme
import com.example.ui.theme.rememberArtworkDominantColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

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
            val authState by app.authRepository.authState.collectAsStateWithLifecycle(initialValue = AuthState())
            val deepLinkCount by openNowPlayingTrigger.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            var showSplash by rememberSaveable { mutableStateOf(true) }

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
                val stage = when {
                    showSplash -> "splash"
                    !authState.isSignedIn && !authState.guestSkipped -> "auth"
                    else -> "home"
                }
                Crossfade(
                    targetState = stage,
                    animationSpec = tween(durationMillis = 360),
                    label = "root_stage"
                ) { active ->
                    when (active) {
                        "splash" -> SplashIntroScreen(onFinished = { showSplash = false })
                        "auth" -> AuthScreen(
                            supabaseClient = app.supabaseClient,
                            onAuthenticated = { session ->
                                scope.launch { app.authRepository.saveSession(session) }
                            },
                            onContinueAsGuest = {
                                scope.launch { app.authRepository.markGuestSkipped() }
                            }
                        )
                        else -> SkyWaveAppRoot(
                            viewModel = viewModel,
                            openNowPlayingTrigger = deepLinkCount
                        )
                    }
                }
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
