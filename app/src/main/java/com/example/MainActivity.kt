package com.example

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.model.PlaybackMode
import com.example.ui.components.LocalIsInPip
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
    private val openTabTrigger = MutableStateFlow<String?>(null)
    private val sharedPlaylistUrlFlow = MutableStateFlow<String?>(null)
    private val isInPipMode = MutableStateFlow(false)

    @OptIn(UnstableApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        com.example.playback.SkyWaveMediaEngine.markTaskVisible()
        handleDeepLink(intent)

        val app = application as SkyWaveApp
        val viewModel = ViewModelProvider(this, SkyWaveViewModel.Factory(app))[SkyWaveViewModel::class.java]

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val playerState by viewModel.playerState.collectAsStateWithLifecycle()
            val authState by app.authRepository.authState.collectAsStateWithLifecycle(initialValue = AuthState())
            val deepLinkCount by openNowPlayingTrigger.collectAsStateWithLifecycle()
            val requestedTab by openTabTrigger.collectAsStateWithLifecycle()
            val sharedPlaylistUrl by sharedPlaylistUrlFlow.collectAsStateWithLifecycle()
            val inPip by isInPipMode.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            var showSplash by rememberSaveable { mutableStateOf(true) }

            // Auto-update Android 12+ PiP params so swiping home shrinks straight into full-bleed 16:9 video!
            androidx.compose.runtime.LaunchedEffect(playerState.playbackMode, playerState.isPlaying, playerState.hasVideoStream) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching {
                        val canAutoPip = playerState.playbackMode == PlaybackMode.VIDEO && playerState.isPlaying
                        val params = PictureInPictureParams.Builder()
                            .setAspectRatio(Rational(16, 9))
                            .setSeamlessResizeEnabled(true)
                            .setAutoEnterEnabled(canAutoPip)
                            .build()
                        setPictureInPictureParams(params)
                    }
                }
            }

            // YouTube Premium-style PiP: Render ONLY full-bleed edge-to-edge Video with zero UI chrome!
            if (inPip && (playerState.playbackMode == PlaybackMode.VIDEO || playerState.hasVideoStream)) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = app.playerController.exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        update = { pv ->
                            if (pv.player !== app.playerController.exoPlayer) {
                                pv.player = app.playerController.exoPlayer
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                return@setContent
            }

            val dynamicArtColor = rememberArtworkDominantColor(
                imageUrl = playerState.currentTrack?.highResThumbnail,
                enabled = prefs.dynamicArtTint
            )
            CompositionLocalProvider(LocalIsInPip provides inPip) {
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
                        showSplash || !authState.isLoaded -> "splash"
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
                                openNowPlayingTrigger = deepLinkCount,
                                openTabRoute = requestedTab,
                                onTabRouteConsumed = { openTabTrigger.value = null },
                                sharedPlaylistUrl = sharedPlaylistUrl,
                                onSharedPlaylistUrlConsumed = { sharedPlaylistUrlFlow.value = null }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        com.example.playback.SkyWaveMediaEngine.markTaskVisible()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode.value = isInPictureInPictureMode
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            val app = application as? SkyWaveApp ?: return
            val st = app.playerController.state.value
            if (st.playbackMode == PlaybackMode.VIDEO && st.isPlaying && st.currentTrack != null) {
                runCatching {
                    val params = PictureInPictureParams.Builder()
                        .setAspectRatio(Rational(16, 9))
                        .build()
                    enterPictureInPictureMode(params)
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
        // Handle Android Share Intent for YouTube / Spotify playlist links
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val urlMatch = Regex("https?://\\S+").find(sharedText)?.value
            if (urlMatch != null && (urlMatch.contains("list=") || urlMatch.contains("spotify.com/playlist/"))) {
                sharedPlaylistUrlFlow.value = urlMatch
                openTabTrigger.value = "library"
                return
            }
        }
        val data = intent?.data ?: return
        if (data.scheme == "skywave" && (data.host == "tab" || data.host == "action")) {
            openTabTrigger.value = data.path?.trimStart('/')
            return
        }
        if (data.scheme == "skywave" && data.host == "auth-callback") {
            val params = com.example.data.remote.SupabaseClient.parseDeepLinkAuthParams(
                encodedFragment = data.encodedFragment,
                encodedQuery = data.encodedQuery
            )
            val errDesc = params["error_description"] ?: params["error"]
            if (!errDesc.isNullOrBlank()) {
                android.widget.Toast.makeText(this, "Sign-in link error: $errDesc", android.widget.Toast.LENGTH_LONG).show()
                return
            }
            val accessToken = params["access_token"].orEmpty()
            val refreshToken = params["refresh_token"].orEmpty()
            if (accessToken.isNotBlank()) {
                val app = application as SkyWaveApp
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    var userRes = app.supabaseClient.fetchUserFromToken(accessToken)
                    if (userRes.isFailure) {
                        kotlinx.coroutines.delay(500L)
                        userRes = app.supabaseClient.fetchUserFromToken(accessToken)
                    }
                    userRes.onSuccess { (uid, email) ->
                        app.authRepository.saveSession(
                            com.example.data.remote.SupabaseAuthSession(
                                accessToken = accessToken,
                                refreshToken = refreshToken,
                                userId = uid,
                                email = email
                            )
                        )
                    }.onFailure {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            android.widget.Toast.makeText(
                                this@MainActivity,
                                "Could not verify sign-in session. Please sign in manually.",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
        }
    }
}
