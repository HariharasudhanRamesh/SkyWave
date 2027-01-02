package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppLanguage
import com.example.model.DownloadStatus
import com.example.model.TrackItem
import com.example.BuildConfig
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseReleaseInfo
import com.example.ui.components.AppUpdateAvailableSheet
import com.example.ui.components.FloatingGlassBottomBar
import com.example.ui.components.FloatingMiniPlayer
import com.example.ui.components.OnboardingPermissionSheet
import com.example.ui.components.PlaylistPickerModalSheet
import com.example.ui.components.ProfileModalSheet
import com.example.ui.components.SkyWaveBackdrop
import com.example.ui.components.SkyWaveTab
import com.example.ui.components.TrackActionModalSheet
import com.example.ui.components.UpdateNotificationHelper
import com.example.ui.screens.CollectionDetailScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsCallbacks
import com.example.ui.screens.SettingsCategory
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SkyWaveWrappedDialog
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.LocalSkyWaveGlass
import com.example.ui.theme.LocalSkyWaveStrings
import kotlinx.coroutines.launch

@Composable
fun SkyWaveAppRoot(
    viewModel: SkyWaveViewModel,
    openNowPlayingTrigger: Int = 0,
    openTabRoute: String? = null,
    onTabRouteConsumed: () -> Unit = {},
    sharedPlaylistUrl: String? = null,
    onSharedPlaylistUrlConsumed: () -> Unit = {}
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val likedTracks by viewModel.likedTracks.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val historyTracks by viewModel.historyTracks.collectAsStateWithLifecycle()
    val historyEntities by viewModel.historyEntities.collectAsStateWithLifecycle()
    val listeningStats by viewModel.listeningStats.collectAsStateWithLifecycle()
    val statsRange by viewModel.statsRange.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistMeta by viewModel.playlistMeta.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val downloadStatuses by viewModel.downloadStatuses.collectAsStateWithLifecycle()
    val localTracks by viewModel.localTracks.collectAsStateWithLifecycle()
    val collectionDetail by viewModel.collectionDetail.collectAsStateWithLifecycle()
    val isCollectionLoading by viewModel.isCollectionLoading.collectAsStateWithLifecycle()
    val sourceHealth by viewModel.sourceHealth.collectAsStateWithLifecycle()
    val isCheckingHealth by viewModel.isCheckingHealth.collectAsStateWithLifecycle()
    val diagnosticsLog by viewModel.diagnosticsLog.collectAsStateWithLifecycle()
    val lastFmStatus by viewModel.lastFmStatus.collectAsStateWithLifecycle()
    val listenBrainzStatus by viewModel.listenBrainzStatus.collectAsStateWithLifecycle()
    val strings = LocalSkyWaveStrings.current
    val scope = rememberCoroutineScope()
    val rootContext = androidx.compose.ui.platform.LocalContext.current

    // Per-user analyzed listening profile + live persistence for all 10 Android Home Screen widgets
    val personalizedProfile = remember(prefs.profileName, listeningStats, historyTracks, likedTracks) {
        com.example.data.PersonalizationEngine.analyze(
            profileName = prefs.profileName,
            stats = listeningStats,
            history = historyTracks,
            liked = likedTracks
        )
    }
    LaunchedEffect(personalizedProfile, listeningStats.totalPlays, listeningStats.totalMinutes) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val changed = com.example.data.PersonalizationEngine.persistSnapshot(
                rootContext, listeningStats, personalizedProfile
            )
            if (changed) {
                com.example.widget.SkyWaveWidgetsHelper.updateEveryWidget(rootContext)
            }
        }
    }

    var currentTab by remember { mutableStateOf(SkyWaveTab.HOME) }
    var showFullPlayer by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showWrappedDeck by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showAmbientStudio by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }
    var showAiAssistant by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var settingsInitialCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var showCollection by remember { mutableStateOf(false) }
    var actionTrack by remember { mutableStateOf<TrackItem?>(null) }
    var playlistPickerTrack by remember { mutableStateOf<TrackItem?>(null) }

    // Continuous spring morph progress: 0f = floating Mini-Player, 1f = full Now Playing
    // Always use DampingRatioNoBouncy + coerceIn(0f, 1f) so corner radii can NEVER go negative!
    val playerExpansion = remember { Animatable(0f) }
    LaunchedEffect(showFullPlayer, playerState.currentTrack) {
        val target = if (showFullPlayer && playerState.currentTrack != null) 1f else 0f
        playerExpansion.animateTo(
            targetValue = target,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    // Deep-link from Media Notification / Vivo Origin Island straight into Now Playing
    LaunchedEffect(openNowPlayingTrigger) {
        if (openNowPlayingTrigger > 0 && playerState.currentTrack != null) {
            showSettings = false
            showEqualizer = false
            showFullPlayer = true
        }
    }

    // One-time polite permission onboarding sheet after first install
    var showOnboardingPerms by remember { mutableStateOf(false) }
    LaunchedEffect(prefs.onboardingPermissionsCompleted) {
        if (!prefs.onboardingPermissionsCompleted) {
            kotlinx.coroutines.delay(450L)
            showOnboardingPerms = true
        }
    }

    val localFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) viewModel.setLocalMusicFolder(uri) }

    val importPlaylistLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importPlaylistFile(uri) }

    val downloadsSizeMb = remember(downloads) {
        downloads.sumOf { it.fileSizeBytes } / (1024.0 * 1024.0)
    }

    val settingsCallbacks = remember(viewModel) {
        SettingsCallbacks(
            onThemeModeChange = { viewModel.setThemeMode(it) },
            onAccentChange = { viewModel.setAccentPreset(it) },
            onFontChange = { viewModel.setFontOption(it) },
            onNavbarStyleChange = { viewModel.setNavbarStyle(it) },
            onGlassIntensityChange = { viewModel.setGlassIntensity(it) },
            onDynamicArtTintChange = { viewModel.setDynamicArtTint(it) },
            onSignalPathBannerChange = { viewModel.setSignalPathBanner(it) },
            onCompactCardsChange = { viewModel.setCompactCards(it) },
            onPlayerVisualStyleChange = { viewModel.setPlayerVisualStyle(it) },
            onMiniTimelineStyleChange = { viewModel.setMiniPlayerTimelineStyle(it) },
            onMiniSwipeSkipChange = { viewModel.setMiniPlayerSwipeSkip(it) },
            onMiniSwipeDismissChange = { viewModel.setMiniPlayerSwipeDismiss(it) },
            onCanvasArtworkLoopChange = { viewModel.setCanvasArtworkLoop(it) },
            onKeepScreenOnChange = { viewModel.setKeepScreenOnPlayer(it) },
            onPauseOnHeadsetDisconnectChange = { viewModel.setPauseOnHeadsetDisconnect(it) },
            onAudioQualityChange = { viewModel.setAudioQuality(it) },
            onVideoQualityChange = { viewModel.setVideoQuality(it) },
            onStreamPriorityChange = { viewModel.setStreamPriority(it) },
            onBitPerfectChange = { viewModel.setBitPerfect(it) },
            onDacDriverChange = { viewModel.setDacDriver(it) },
            onBufferPresetChange = { viewModel.setBufferPreset(it) },
            onCrossfadeChange = { viewModel.setCrossfadeSeconds(it) },
            onGaplessChange = { viewModel.setGapless(it) },
            onNormalizeChange = { viewModel.setNormalize(it) },
            onSkipSilenceChange = { viewModel.setSkipSilence(it) },
            onStopOnClearChange = { viewModel.setStopOnTaskClear(it) },
            onPitchChange = { viewModel.setPlaybackPitch(it) },
            onLyricsProviderChange = { viewModel.setLyricsProvider(it) },
            onLyricsAnimationStyleChange = { viewModel.setLyricsAnimationStyle(it) },
            onKaraokeSyncChange = { viewModel.setKaraokeWordSync(it) },
            onAutoSaveLyricsChange = { viewModel.setAutoSaveLyrics(it) },
            onRomanizationChange = { viewModel.setShowRomanization(it) },
            onTranslationChange = { viewModel.setShowTranslation(it) },
            onBlurLyricsChange = { viewModel.setBlurLyrics(it) },
            onContributeLyricsChange = { viewModel.setContributeLyrics(it) },
            onLyricOffsetChange = { viewModel.setLyricOffsetMs(it) },
            onLyricFontScaleChange = { viewModel.setLyricFontScale(it) },
            onMusicHapticsChange = { viewModel.setMusicHaptics(it) },
            onUiHapticsChange = { viewModel.setUiHaptics(it) },
            onHapticStrengthChange = { viewModel.setHapticStrength(it) },
            onTestHapticPulse = { viewModel.testHapticPulse() },
            onCustomAddonUrlSave = { viewModel.setCustomAddonUrl(it) },
            onCheckHealth = { viewModel.checkSourcesHealth() },
            onSaveLastFm = { u, e -> viewModel.setLastFm(u, e) },
            onSaveListenBrainz = { t, e -> viewModel.setListenBrainz(t, e) },
            onDiscordRpcChange = { viewModel.setDiscordRpc(it) },
            onWavyNotificationChange = { viewModel.setWavyNotification(it) },
            onLocalOnlyPrivacyChange = { viewModel.setLocalOnlyPrivacy(it) },
            onDisableDiagnosticLogsChange = { viewModel.setDisableDiagnosticLogs(it) },
            onOriginIslandEnabledChange = { viewModel.setOriginIslandEnabled(it) },
            onOriginIslandWaveformChange = { viewModel.setOriginIslandShowWaveform(it) },
            onGpuBlurChange = { viewModel.setGpuBlur(it) },
            onEarlyLyricsAnimationsChange = { viewModel.setEarlyLyricsAnimations(it) },
            onInfiniteRadioRefillChange = { viewModel.setInfiniteRadioRefill(it) },
            onAggressivePrecacheChange = { viewModel.setAggressivePrecache(it) },
            onLanguageChange = { viewModel.setAppLanguage(it) },
            onPickLocalFolder = { localFolderLauncher.launch(null) },
            onImportPlaylistFile = {
                importPlaylistLauncher.launch(arrayOf("audio/x-mpegurl", "text/csv", "text/plain", "*/*"))
            },
            onExportBackupJson = { viewModel.exportBackupJson(it) },
            onImportBackupJson = { viewModel.importBackupJson(it) },
            onExportM3u8 = { viewModel.exportM3u8(it) },
            onOpenEqualizer = {
                showSettings = false
                showEqualizer = true
            },
            onLiveBgEnabledChange = { viewModel.setLiveBgEnabled(it) },
            onLiveBgThemeChange = { viewModel.setLiveBgThemeId(it) },
            onLiveBgOpacityChange = { viewModel.setLiveBgOpacity(it) },
            onUpdateProfile = { name, handle, badge, avatarUri ->
                viewModel.setProfile(name, handle, badge, avatarUri)
            },
            onClearDownloads = { viewModel.clearAllDownloads() },
            onClearHistory = { viewModel.clearHistory() },
            onClearDiagnostics = { viewModel.clearDiagnostics() },
            onExportDiagnosticsReport = { viewModel.exportDiagnosticsReport() }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 700.dp
        val maxHeightPx = with(LocalDensity.current) { maxHeight.toPx().coerceAtLeast(1f) }
        val bottomOverlayPadding = PaddingValues(
            bottom = when {
                isExpanded && playerState.currentTrack != null -> 96.dp
                isExpanded -> 16.dp
                playerState.currentTrack != null -> 170.dp
                else -> 96.dp
            }
        )
        val p = playerExpansion.value.coerceIn(0f, 1f)

        SkyWaveBackdrop {
            // 40 Curated Hardware-Accelerated Live Animated Backgrounds
            com.example.ui.components.LiveBackgroundCanvas(
                themeId = prefs.liveBgThemeId,
                enabled = prefs.liveBgEnabled,
                opacity = prefs.liveBgOpacity
            )
            // Swipeable HorizontalPager + Silky GPU-Only Scroll-Linked Bottom Bar Collapse (zero relayout!)
            val pagerState = androidx.compose.foundation.pager.rememberPagerState(
                initialPage = currentTab.ordinal,
                pageCount = { SkyWaveTab.entries.size }
            )
            val navCollapsePx = with(LocalDensity.current) { 86.dp.toPx() }
            val navCollapseAnim = remember { Animatable(0f) }
            var navIsCollapsed by remember { mutableStateOf(false) }
            var navAnimJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
            var tabScrollJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
            val animateNavCollapse: (Boolean) -> Unit = { collapse ->
                if (navIsCollapsed != collapse) {
                    navIsCollapsed = collapse
                    navAnimJob?.cancel()
                    navAnimJob = scope.launch {
                        navCollapseAnim.animateTo(
                            targetValue = if (collapse) 1f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessHigh
                            )
                        )
                    }
                }
            }
            val scrollCollapseConnection = remember {
                object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                    override fun onPreScroll(
                        available: androidx.compose.ui.geometry.Offset,
                        source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
                    ): androidx.compose.ui.geometry.Offset {
                        if (available.y < -6f) animateNavCollapse(true)
                        else if (available.y > 6f) animateNavCollapse(false)
                        return androidx.compose.ui.geometry.Offset.Zero
                    }
                }
            }
            val navigateToTab: (SkyWaveTab) -> Unit = { tab ->
                showCollection = false
                currentTab = tab
                animateNavCollapse(false)
                tabScrollJob?.cancel()
                tabScrollJob = scope.launch {
                    val target = tab.ordinal
                    if (pagerState.currentPage != target || pagerState.currentPageOffsetFraction != 0f) {
                        val distance = kotlin.math.abs(pagerState.currentPage - target)
                        if (distance > 1 || pagerState.currentPageOffsetFraction != 0f) {
                            // Snap cleanly when jumping across multiple tabs or recovering from a partial swipe
                            // so intermediate pages never interrupt or stall the transition.
                            pagerState.scrollToPage(target)
                        } else {
                            pagerState.animateScrollToPage(
                                page = target,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                }
            }
            // Sync external tab jumps (e.g. from Profile modal sheet) directly into HorizontalPager
            LaunchedEffect(currentTab) {
                val target = currentTab.ordinal
                if (pagerState.settledPage != target && tabScrollJob?.isActive != true && !pagerState.isScrollInProgress) {
                    pagerState.scrollToPage(target)
                    animateNavCollapse(false)
                }
            }
            // Only sync user-initiated swipes once the pager is completely idle and settled.
            LaunchedEffect(pagerState.settledPage, pagerState.isScrollInProgress) {
                if (!pagerState.isScrollInProgress && tabScrollJob?.isActive != true) {
                    val settled = pagerState.settledPage
                    if (pagerState.currentPageOffsetFraction != 0f) {
                        pagerState.scrollToPage(settled)
                    }
                    val target = SkyWaveTab.entries.getOrNull(settled)
                    if (target != null && target != currentTab) {
                        currentTab = target
                        animateNavCollapse(false)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = LocalSkyWaveGlass.current.glassSurfaceStrong,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(16.dp))
                        SkyWaveTab.entries.forEach { tab ->
                            val label = when (tab) {
                                SkyWaveTab.HOME -> strings.feed
                                SkyWaveTab.STATS -> strings.stats
                                SkyWaveTab.SEARCH -> strings.search
                                SkyWaveTab.LIBRARY -> strings.library
                            }
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .nestedScroll(scrollCollapseConnection)
                ) {
                    androidx.compose.foundation.pager.HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        pageSpacing = 0.dp,
                        contentPadding = PaddingValues(0.dp),
                        flingBehavior = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
                            state = pagerState,
                            pagerSnapDistance = androidx.compose.foundation.pager.PagerSnapDistance.atMost(1)
                        ),
                        key = { SkyWaveTab.entries[it].name },
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        when (SkyWaveTab.entries[page]) {
                            SkyWaveTab.HOME -> HomeScreen(
                                sections = homeState.sections,
                                recentlyPlayed = historyTracks,
                                topTracks = listeningStats.topTracks.map { it.first },
                                stats = listeningStats,
                                selectedMood = homeState.selectedMood,
                                isLoading = homeState.isLoading,
                                errorMessage = homeState.error,
                                currentTrackId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                profileAvatarUri = prefs.profileAvatarUri,
                                bottomPadding = bottomOverlayPadding,
                                compactCards = prefs.compactTrackCards,
                                onMoodSelected = { viewModel.selectHomeMood(it) },
                                onItemClick = { item, list ->
                                    viewModel.openItemOrCollection(
                                        item = item,
                                        contextList = list,
                                        onOpenedCollection = { showCollection = true },
                                        onStartedPlayback = { showFullPlayer = true }
                                    )
                                },
                                onItemMoreClick = { actionTrack = it },
                                onStartMix = {
                                    viewModel.playerController.startMix(it)
                                    showFullPlayer = true
                                },
                                onOpenProfile = { showProfileSheet = true },
                                onOpenWrapped = { showWrappedDeck = true },
                                onOpenEqualizer = { showEqualizer = true },
                                onOpenAmbientStudio = { showAmbientStudio = true },
                                onOpenCommandPalette = { showCommandPalette = true },
                                onOpenAi = { showAiAssistant = true },
                                onSurpriseMix = {
                                    val pool = (likedTracks + historyTracks + homeState.sections.flatMap { it.items }).distinctBy { it.id }
                                    if (pool.isNotEmpty()) {
                                        val shuffled = pool.shuffled()
                                        viewModel.playerController.playTrack(shuffled.first(), shuffled, preferVideo = false)
                                        showFullPlayer = true
                                    }
                                },
                                personalized = personalizedProfile,
                                onPersonalizedChipClick = { chip ->
                                    currentTab = SkyWaveTab.SEARCH
                                    viewModel.submitSearch(chip)
                                },
                                onOpenSettings = {
                                    settingsInitialCategory = null
                                    showSettings = true
                                },
                                onRetry = { viewModel.loadHome(forceRefresh = true) }
                            )

                            SkyWaveTab.STATS -> StatsScreen(
                                stats = listeningStats,
                                selectedRange = statsRange,
                                onSelectRange = { viewModel.setStatsRange(it) },
                                currentTrackId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                bottomPadding = bottomOverlayPadding,
                                onPlayTrack = { track, queue ->
                                    viewModel.playerController.playTrack(track, queue, preferVideo = track.isVideo)
                                    showFullPlayer = true
                                },
                                onOpenSettings = {
                                    settingsInitialCategory = null
                                    showSettings = true
                                },
                                onOpenEqualizer = { showEqualizer = true },
                                personalized = personalizedProfile,
                                recentHistoryRows = historyEntities,
                                onPlayPersonalizedMix = {
                                    val pool = (listeningStats.topTracks.map { it.first } + likedTracks + historyTracks).distinctBy { it.id }
                                    if (pool.isNotEmpty()) {
                                        viewModel.playerController.playTrack(pool.first(), pool.shuffled(), preferVideo = false)
                                        showFullPlayer = true
                                    } else {
                                        currentTab = SkyWaveTab.SEARCH
                                        viewModel.submitSearch(personalizedProfile.dynamicQuery)
                                    }
                                }
                            )

                            SkyWaveTab.SEARCH -> SearchScreen(
                                query = searchState.query,
                                activeFilter = searchState.activeFilter,
                                suggestions = searchState.suggestions,
                                recentSearches = searchState.recentSearches,
                                exploreChips = searchState.exploreChips,
                                results = searchState.results,
                                isSearching = searchState.isSearching,
                                isLoadingMore = searchState.isLoadingMore,
                                canLoadMore = searchState.canLoadMore,
                                errorMessage = searchState.error,
                                currentTrackId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                bottomPadding = bottomOverlayPadding,
                                onQueryChange = { viewModel.onSearchQueryChange(it) },
                                onSearchSubmit = { viewModel.submitSearch(it) },
                                onRemoveRecentSearch = { viewModel.removeRecentSearch(it) },
                                onClearRecentSearches = { viewModel.clearRecentSearches() },
                                onFilterChange = { viewModel.setSearchFilter(it) },
                                onLoadMore = { viewModel.loadMoreSearchResults() },
                                onExploreChipClick = { chip ->
                                    viewModel.openExploreGenreChip(chip) { showCollection = true }
                                },
                                onItemClick = { item, list ->
                                    viewModel.openItemOrCollection(
                                        item = item,
                                        contextList = list,
                                        onOpenedCollection = { showCollection = true },
                                        onStartedPlayback = { showFullPlayer = true }
                                    )
                                },
                                onItemMoreClick = { actionTrack = it }
                            )

                            SkyWaveTab.LIBRARY -> LibraryScreen(
                                likedTracks = likedTracks,
                                downloads = downloads,
                                activeDownloads = activeDownloads,
                                downloadStatuses = downloadStatuses,
                                playlists = playlists,
                                playlistMeta = playlistMeta,
                                historyTracks = historyTracks,
                                localTracks = localTracks,
                                localFolderLinked = prefs.localMusicTreeUri.isNotBlank(),
                                currentTrackId = playerState.currentTrack?.id,
                                isPlaying = playerState.isPlaying,
                                bottomPadding = bottomOverlayPadding,
                                onPlayTrack = { track, queue ->
                                    viewModel.playerController.playTrack(track, queue, preferVideo = track.isVideo)
                                    showFullPlayer = true
                                },
                                onTrackMoreClick = { actionTrack = it },
                                onCreatePlaylist = { viewModel.createPlaylist(it) },
                                onImportPlaylistClick = {
                                    importPlaylistLauncher.launch(arrayOf("audio/x-mpegurl", "text/csv", "text/plain", "*/*"))
                                },
                                onImportPlaylistUrl = { url, onProgress, onResult ->
                                    viewModel.importPlaylistFromUrl(url, onProgress, onResult)
                                },
                                onPickLocalFolderClick = { localFolderLauncher.launch(null) },
                                onOpenPlaylist = { pl ->
                                    viewModel.openLocalPlaylist(pl)
                                    showCollection = true
                                },
                                onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                onSyncPlaylist = { viewModel.syncSavedYoutubePlaylist(it) },
                                sharedImportUrl = sharedPlaylistUrl,
                                onSharedImportUrlConsumed = onSharedPlaylistUrlConsumed,
                                onCancelDownload = { viewModel.cancelDownload(it) },
                                onPauseDownload = { viewModel.pauseDownload(it) },
                                onResumeDownload = { viewModel.resumeDownload(it) },
                                onRetryDownload = { viewModel.retryFailedDownload(it) },
                                onCancelAllDownloads = { viewModel.cancelAllActiveDownloads() },
                                onDeleteDownload = { viewModel.deleteDownload(it) },
                                onClearHistory = { viewModel.clearHistory() },
                                onOpenSettings = {
                                    settingsInitialCategory = null
                                    showSettings = true
                                },
                                onGenerateAiPlaylist = { preset, onResult ->
                                    viewModel.generateAiMoodPlaylist(preset, onResult)
                                }
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showCollection,
                        enter = slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 2 } + fadeIn(),
                        exit = slideOutHorizontally { it / 2 } + fadeOut()
                    ) {
                        var savePlaylistTarget by remember { mutableStateOf<com.example.model.CollectionDetail?>(null) }
                        CollectionDetailScreen(
                            detail = collectionDetail,
                            isLoading = isCollectionLoading,
                            currentTrackId = playerState.currentTrack?.id,
                            isPlaying = playerState.isPlaying,
                            bottomPadding = bottomOverlayPadding,
                            downloadStatuses = downloadStatuses,
                            onBack = {
                                showCollection = false
                                viewModel.closeCollection()
                            },
                            onPlayTrack = { track, list ->
                                viewModel.playerController.playTrack(track, list, preferVideo = track.isVideo)
                                showFullPlayer = true
                            },
                            onShufflePlay = { list ->
                                if (list.isNotEmpty()) {
                                    val shuffled = list.shuffled()
                                    viewModel.playerController.playTrack(shuffled.first(), shuffled)
                                    showFullPlayer = true
                                }
                            },
                            onDownloadAll = { viewModel.downloadAll(it) },
                            onCancelDownloadAll = { viewModel.cancelDownloadAll(it) },
                            onSavePlaylistClick = { detail -> savePlaylistTarget = detail },
                            onTrackMoreClick = { actionTrack = it },
                            onPlayNext = { viewModel.playerController.playNext(it) },
                            onAddToQueue = { viewModel.playerController.addToQueue(it) },
                            onOpenAi = { showAiAssistant = true }
                        )
                        savePlaylistTarget?.let { target ->
                            com.example.ui.components.SaveYouTubePlaylistDialog(
                                detail = target,
                                existingPlaylists = playlists,
                                onSaveNew = { name, onProg, onDone ->
                                    viewModel.saveCollectionAsNewPlaylist(target, name, onProg, onDone)
                                },
                                onMergeIntoExisting = { ids, onProg, onDone ->
                                    viewModel.mergeCollectionIntoPlaylists(target, ids, onProg, onDone)
                                },
                                onDismiss = { savePlaylistTarget = null }
                            )
                        }
                    }

                    LaunchedEffect(openTabRoute) {
                        when (openTabRoute) {
                            "search" -> { navigateToTab(SkyWaveTab.SEARCH); onTabRouteConsumed() }
                            "library" -> { navigateToTab(SkyWaveTab.LIBRARY); onTabRouteConsumed() }
                            "stats" -> { navigateToTab(SkyWaveTab.STATS); onTabRouteConsumed() }
                            "feed", "home" -> { navigateToTab(SkyWaveTab.HOME); onTabRouteConsumed() }
                            "ambient" -> { showAmbientStudio = true; onTabRouteConsumed() }
                            "palette" -> { showCommandPalette = true; onTabRouteConsumed() }
                            "eq" -> { showEqualizer = true; onTabRouteConsumed() }
                            "shuffle" -> {
                                val pool = (likedTracks + historyTracks + homeState.sections.flatMap { it.items }).distinctBy { it.id }
                                if (pool.isNotEmpty()) {
                                    val shuffled = pool.shuffled()
                                    viewModel.playerController.playTrack(shuffled.first(), shuffled, preferVideo = false)
                                    showFullPlayer = true
                                } else {
                                    showAmbientStudio = true
                                }
                                onTabRouteConsumed()
                            }
                        }
                    }

                    // Live Offline Connectivity Liquid Glass Pill Banner with 1-Tap Retry
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !networkStatus.isOnline,
                        enter = fadeIn() + slideInVertically { -it },
                        exit = fadeOut() + slideOutVertically { -it },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    ) {
                        com.example.ui.components.LiquidGlassCard(
                            shape = RoundedCornerShape(50),
                            strong = true,
                            onClick = { viewModel.retryConnectivity() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Offline • Saved tracks ready • Tap to retry",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                    ),
                                    color = Color(0xFFFDE68A)
                                )
                            }
                        }
                    }

                    // Floating Liquid Glass Mini-Player + Sliding Iridescent Bottom Bar (GPU-only zero-jank dock!)
                    val navCollapse = navCollapseAnim.value.coerceIn(0f, 1f)
                    val livePagerPos = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                        .coerceIn(0f, (SkyWaveTab.entries.size - 1).toFloat())

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = (1f - p * 1.6f).coerceIn(0f, 1f)
                                translationY = p * 90f
                            }
                    ) {
                        if (playerState.currentTrack != null && p < 0.96f) {
                            FloatingMiniPlayer(
                                playerState = playerState,
                                onOpenPlayer = { showFullPlayer = true },
                                onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                                onSkipNext = { viewModel.playerController.skipNext() },
                                onSkipPrevious = { viewModel.playerController.skipPrevious() },
                                onDismiss = { viewModel.playerController.stopAndClearSession() },
                                timelineStyle = prefs.miniPlayerTimelineStyle,
                                swipeSkipEnabled = prefs.miniPlayerSwipeSkip,
                                swipeDismissEnabled = prefs.miniPlayerSwipeDismiss,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 14.dp)
                                    .padding(bottom = if (isExpanded) 12.dp else 80.dp)
                                    .then(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                                    .graphicsLayer {
                                        if (!isExpanded) {
                                            translationY = navCollapse * (navCollapsePx * 0.84f)
                                        }
                                    }
                            )
                        }
                        if (!isExpanded) {
                            FloatingGlassBottomBar(
                                currentTab = currentTab,
                                navbarStyle = prefs.navbarStyle,
                                pagerPosition = livePagerPos,
                                onSelectTab = navigateToTab,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .graphicsLayer {
                                        translationY = navCollapse * (navCollapsePx + 24f)
                                        alpha = (1f - navCollapse * 1.15f).coerceIn(0f, 1f)
                                    }
                            )
                        }
                    }
                }
            }
        }

        // Continuous Spring Morph Scrim + Full Now Playing Sheet (with interactive drag-down collapse!)
        if (playerState.currentTrack != null && p > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (p * 0.58f).coerceIn(0f, 1f)))
            )
            val cornerDp = ((1f - p) * 28f).coerceAtLeast(0f).dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = ((1f - p) * maxHeightPx * 0.88f).coerceAtLeast(0f)
                        val sc = (0.93f + 0.07f * p).coerceIn(0.9f, 1f)
                        scaleX = sc
                        scaleY = sc
                        alpha = (p * 1.4f).coerceIn(0f, 1f)
                    }
                    .clip(RoundedCornerShape(topStart = cornerDp.coerceAtLeast(0.dp), topEnd = cornerDp.coerceAtLeast(0.dp)))
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                val expand = playerExpansion.value > 0.72f
                                showFullPlayer = expand
                                scope.launch {
                                    playerExpansion.animateTo(
                                        if (expand) 1f else 0f,
                                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            },
                            onDragCancel = {
                                scope.launch { playerExpansion.animateTo(if (showFullPlayer) 1f else 0f, spring()) }
                            },
                            onVerticalDrag = { _, dragAmount ->
                                val delta = -dragAmount / (maxHeightPx * 0.7f)
                                val next = (playerExpansion.value + delta).coerceIn(0f, 1f)
                                scope.launch { playerExpansion.snapTo(next) }
                            }
                        )
                    }
            ) {
                val trackId = playerState.currentTrack?.id
                val isDownloaded = trackId != null && downloads.any { it.id == trackId }
                val dlStatus = if (isDownloaded) DownloadStatus.Completed
                else trackId?.let { downloadStatuses[it] } ?: DownloadStatus.Idle

                NowPlayingSheet(
                    playerState = playerState,
                    exoPlayer = viewModel.playerController.exoPlayer,
                    prefs = prefs,
                    isLiked = trackId != null && trackId in likedIds,
                    downloadStatus = dlStatus,
                    onCollapse = { showFullPlayer = false },
                    onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                    onSeekTo = { viewModel.playerController.seekTo(it) },
                    onSkipNext = { viewModel.playerController.skipNext() },
                    onSkipPrevious = { viewModel.playerController.skipPrevious() },
                    onToggleShuffle = { viewModel.playerController.toggleShuffle() },
                    onCycleRepeat = { viewModel.playerController.cycleRepeatMode() },
                    onSwitchMode = { viewModel.switchPlaybackMode(it) },
                    onToggleLike = { viewModel.toggleLike(it) },
                    onDownloadClick = { viewModel.downloadTrack(it) },
                    onDeleteDownloadClick = { viewModel.deleteDownloadById(it.id) },
                    onAddToPlaylistClick = { playlistPickerTrack = it },
                    onSaveQueueAsPlaylist = { name, tracks -> viewModel.saveQueueAsPlaylist(name, tracks) },
                    onOpenMoreSheet = { track -> actionTrack = track },
                    onOpenEqualizer = { showEqualizer = true },
                    onPlayFromQueue = { viewModel.playerController.playFromQueue(it) },
                    onRemoveFromQueue = { viewModel.playerController.removeFromQueue(it) },
                    onSetSleepTimer = { viewModel.playerController.setSleepTimerMinutes(it) },
                    onSetPlaybackSpeed = { viewModel.playerController.setPlaybackSpeed(it) },
                    onLyricFontScaleChange = { viewModel.setLyricFontScale(it) },
                    onLyricOffsetChange = { viewModel.setLyricOffsetMs(it) },
                    onLyricStyleChange = { viewModel.setLyricsAnimationStyle(it) },
                    onStartMix = { viewModel.playerController.startMix(it) },
                    onVideoQualityChange = { viewModel.setVideoQuality(it) },
                    onOpenDiagnostics = {
                        showFullPlayer = false
                        settingsInitialCategory = SettingsCategory.DIAGNOSTICS
                        showSettings = true
                    },
                    playCount = historyEntities.firstOrNull { it.id == trackId }?.playCount ?: 0,
                    onOpenAi = { showAiAssistant = true },
                    onRetryStream = { viewModel.playerController.retryCurrent() }
                )
            }
        }

        // Equalizer Fast Spring Sheet
        AnimatedVisibility(
            visible = showEqualizer,
            enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)) { it } + fadeIn(),
            exit = slideOutVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)) { it } + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            ) {
                val audioCapabilities by viewModel.playerController.audioCapabilities.collectAsStateWithLifecycle()
                EqualizerScreen(
                    prefs = prefs,
                    activeStream = playerState.activeStreamFormat,
                    sourceClient = playerState.streamSourceClient,
                    capabilities = audioCapabilities,
                    onBack = { showEqualizer = false },
                    onToggleEq = { viewModel.setEqEnabled(it) },
                    onBandModeChange = { viewModel.setEqBandMode(it) },
                    onSelectPreset = { viewModel.applyEqPreset(it) },
                    onSaveCustomPreset = { viewModel.saveCustomEqPreset(it) },
                    onDeleteCustomPreset = { viewModel.deleteCustomEqPreset(it) },
                    onBandChange = { idx, db -> viewModel.setEqBand(idx, db) },
                    onBassChange = { viewModel.setBassBoost(it) },
                    onTrebleChange = { viewModel.setTrebleBoost(it) },
                    onStereoBalanceChange = { viewModel.setStereoBalance(it) },
                    onVirtualizerChange = { viewModel.setVirtualizer(it) },
                    onLoudnessBoostChange = { viewModel.setLoudnessBoost(it) },
                    onCrossfadeChange = { viewModel.setCrossfadeSeconds(it) },
                    onGaplessChange = { viewModel.setGapless(it) },
                    onNormalizeChange = { viewModel.setNormalize(it) }
                )
            }
        }

        // Settings Liquid Glass Fast Spring Sheet (all 12 LastWave categories)
        AnimatedVisibility(
            visible = showSettings,
            enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)) { it } + fadeIn(),
            exit = slideOutVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)) { it } + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.52f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                SettingsScreen(
                    prefs = prefs,
                    downloadsCount = downloads.size,
                    downloadsSizeMb = downloadsSizeMb,
                    localTracksCount = localTracks.size,
                    sourceHealth = sourceHealth,
                    isCheckingHealth = isCheckingHealth,
                    activeStream = playerState.activeStreamFormat,
                    sourceClient = playerState.streamSourceClient,
                    diagnosticsLog = diagnosticsLog,
                    lastFmStatus = lastFmStatus,
                    listenBrainzStatus = listenBrainzStatus,
                    hapticsStatus = viewModel.hapticsStatusSummary(),
                    initialCategory = settingsInitialCategory,
                    callbacks = settingsCallbacks,
                    onBack = {
                        showSettings = false
                        settingsInitialCategory = null
                    },
                    activeTrack = playerState.currentTrack,
                    onQuickSearch = { q ->
                        showSettings = false
                        settingsInitialCategory = null
                        currentTab = SkyWaveTab.SEARCH
                        viewModel.submitSearch(q)
                    },
                    onSetPlaybackSpeed = { viewModel.playerController.setPlaybackSpeed(it) },
                    onSetSleepTimer = { viewModel.playerController.setSleepTimerMinutes(it) },
                    onClearStreamCache = { viewModel.playerController.clearStreamCache() },
                    onQuickTab = { tab ->
                        showSettings = false
                        settingsInitialCategory = null
                        currentTab = tab
                    },
                    onOpenAmbientStudio = {
                        showSettings = false
                        settingsInitialCategory = null
                        showAmbientStudio = true
                    },
                    onOpenCommandPalette = {
                        showSettings = false
                        settingsInitialCategory = null
                        showCommandPalette = true
                    },
                    networkStatus = networkStatus
                )
            }
        }

        // Offline Ambient & Focus Studio Sheet (14 HQ Soundscapes + 12 HD Video Wallpapers)
        AnimatedVisibility(
            visible = showAmbientStudio,
            enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)) { it } + fadeIn(),
            exit = slideOutVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)) { it } + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                com.example.ui.screens.AmbientStudioScreen(
                    liveBgEnabled = prefs.liveBgEnabled,
                    liveBgThemeId = prefs.liveBgThemeId,
                    onSelectVideoWallpaper = { wpId ->
                        viewModel.setLiveBgEnabled(true)
                        viewModel.setLiveBgThemeId(wpId)
                    },
                    onBack = { showAmbientStudio = false }
                )
            }
        }
    }

    if (showCommandPalette) {
        com.example.ui.components.CommandPaletteModal(
            onOpenAmbientStudio = { showAmbientStudio = true },
            onOpenEqualizer = { showEqualizer = true },
            onOpenSettings = { settingsInitialCategory = null; showSettings = true },
            onNavigateTab = { tab -> currentTab = tab },
            onSurpriseMix = {
                val pool = (likedTracks + historyTracks + homeState.sections.flatMap { it.items }).distinctBy { it.id }
                if (pool.isNotEmpty()) {
                    val shuffled = pool.shuffled()
                    viewModel.playerController.playTrack(shuffled.first(), shuffled, preferVideo = false)
                    showFullPlayer = true
                }
            },
            onSelectVideoWallpaper = { wpId ->
                viewModel.setLiveBgEnabled(true)
                viewModel.setLiveBgThemeId(wpId)
            },
            onSetSleepTimer = { viewModel.playerController.setSleepTimerMinutes(it) },
            onSetSpeed = { viewModel.playerController.setPlaybackSpeed(it) },
            onClearCache = { viewModel.playerController.clearStreamCache() },
            onDismiss = { showCommandPalette = false }
        )
    }

    if (showAiAssistant) {
        val aiToastCtx = androidx.compose.ui.platform.LocalContext.current
        val aiCtx = remember(
            playerState.currentTrack,
            playerState.queue.size,
            playerState.activeStreamFormat,
            collectionDetail,
            likedTracks.size,
            playlists.size,
            downloads.size,
            listeningStats,
            personalizedProfile.primaryLanguage
        ) {
            com.example.data.SkyWaveAiEngine.AiAppContext(
                currentTrack = playerState.currentTrack,
                activePlaylistTitle = if (showCollection) collectionDetail?.title.orEmpty() else "",
                activePlaylistCount = if (showCollection) collectionDetail?.tracks?.size ?: 0 else 0,
                queueCount = playerState.queue.size,
                likedCount = likedTracks.size,
                playlistCount = playlists.size,
                downloadCount = downloads.size,
                streamQualityLabel = playerState.activeStreamFormat?.qualityBadge.orEmpty(),
                stats = listeningStats,
                primaryLanguage = personalizedProfile.primaryLanguage
            )
        }
        com.example.ui.components.SkyWaveAiAssistantSheet(
            appContext = aiCtx,
            onRunAutoFix = {
                viewModel.runAutoSelfHeal()
            },
            onAction = { act ->
                when (act.type) {
                    com.example.data.SkyWaveAiEngine.AiActionType.AUTO_FIX_APP -> Unit
                    com.example.data.SkyWaveAiEngine.AiActionType.RELOAD_STREAM -> {
                        showAiAssistant = false
                        viewModel.playerController.retryCurrent()
                        android.widget.Toast.makeText(aiToastCtx, "Reloading fresh HD stream…", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    com.example.data.SkyWaveAiEngine.AiActionType.OPEN_EQ -> {
                        showAiAssistant = false
                        showEqualizer = true
                    }
                    com.example.data.SkyWaveAiEngine.AiActionType.OPEN_STATS -> {
                        showAiAssistant = false
                        showFullPlayer = false
                        currentTab = SkyWaveTab.STATS
                    }
                    com.example.data.SkyWaveAiEngine.AiActionType.OPEN_WIDGETS -> {
                        showAiAssistant = false
                        showFullPlayer = false
                        settingsInitialCategory = SettingsCategory.WIDGETS_STUDIO
                        showSettings = true
                    }
                    com.example.data.SkyWaveAiEngine.AiActionType.OPEN_BACKUP -> {
                        showAiAssistant = false
                        showFullPlayer = false
                        settingsInitialCategory = SettingsCategory.BACKUP
                        showSettings = true
                    }
                    com.example.data.SkyWaveAiEngine.AiActionType.OPEN_LYRICS -> {
                        showAiAssistant = false
                        if (playerState.currentTrack != null) showFullPlayer = true
                    }
                    com.example.data.SkyWaveAiEngine.AiActionType.SEARCH_QUERY -> {
                        showAiAssistant = false
                        showFullPlayer = false
                        currentTab = SkyWaveTab.SEARCH
                        viewModel.submitSearch(act.payload)
                    }
                    com.example.data.SkyWaveAiEngine.AiActionType.GENERATE_MOOD -> {
                        val preset = runCatching { com.example.data.AiMoodPreset.valueOf(act.payload) }.getOrNull()
                        if (preset != null) {
                            showAiAssistant = false
                            android.widget.Toast.makeText(aiToastCtx, "Creating ${preset.title} AI playlist…", android.widget.Toast.LENGTH_SHORT).show()
                            viewModel.generateAiMoodPlaylist(preset) { res ->
                                res.onFailure { err ->
                                    android.widget.Toast.makeText(aiToastCtx, err.message ?: "Failed", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }
            },
            onDismiss = { showAiAssistant = false }
        )
    }

    // Home Top-Right Profile Avatar Sheet (with custom user photo picker!)
    if (showProfileSheet) {
        ProfileModalSheet(
            stats = listeningStats,
            downloadsCount = downloads.size,
            localCount = localTracks.size,
            currentLanguage = prefs.appLanguage,
            profileName = prefs.profileName,
            profileHandle = prefs.profileHandle,
            profileBadge = prefs.profileBadge,
            profileAvatarUri = prefs.profileAvatarUri,
            onUpdateAvatar = { uri ->
                viewModel.setProfile(prefs.profileName, prefs.profileHandle, prefs.profileBadge, uri)
            },
            onDismiss = { showProfileSheet = false },
            onOpenWrapped = { showWrappedDeck = true },
            onOpenStats = { currentTab = SkyWaveTab.STATS },
            onOpenEqualizer = { showEqualizer = true },
            onOpenLibrary = { currentTab = SkyWaveTab.LIBRARY },
            onToggleLanguage = {
                val next = if (prefs.appLanguage == AppLanguage.EN) AppLanguage.TA else AppLanguage.EN
                viewModel.setAppLanguage(next)
            },
            onOpenSettings = {
                settingsInitialCategory = null
                showSettings = true
            }
        )
    }

    // Global 7-Slide Animated Story Wrapped Deck (auto-plays #1 song + Share with Song + WhatsApp Status!)
    if (showWrappedDeck) {
        val topId = listeningStats.topTracks.firstOrNull()?.first?.id
        val topLocalPath = topId?.let { id -> downloads.firstOrNull { it.id == id }?.localFilePath }
        SkyWaveWrappedDialog(
            stats = listeningStats,
            rangeLabel = statsRange.label,
            isPlaying = playerState.isPlaying,
            currentTrackId = playerState.currentTrack?.id,
            topTrackLocalAudioPath = topLocalPath,
            onPlayTopTrack = { top ->
                viewModel.playerController.playTrack(top, listeningStats.topTracks.map { it.first }, preferVideo = false)
            },
            onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
            onDismiss = { showWrappedDeck = false }
        )
    }

    // Liquid Glass Track Action Modal Sheet
    actionTrack?.let { track ->
        TrackActionModalSheet(
            track = track,
            isLiked = track.id in likedIds,
            isDownloaded = downloads.any { it.id == track.id },
            downloadStatus = downloadStatuses[track.id] ?: if (downloads.any { it.id == track.id }) DownloadStatus.Completed else DownloadStatus.Idle,
            onDismiss = { actionTrack = null },
            onStartMix = {
                viewModel.playerController.startMix(track)
                showFullPlayer = true
            },
            onPlayNext = { viewModel.playerController.playNext(track) },
            onWatchVideo = {
                viewModel.playerController.playTrack(track, preferVideo = true)
                showFullPlayer = true
            },
            onAddToQueue = { viewModel.playerController.addToQueue(track) },
            onToggleLike = { viewModel.toggleLike(track) },
            onDownload = { viewModel.downloadTrack(track, forceVideo = false) },
            onDownloadVideo = { viewModel.downloadTrack(track, forceVideo = true) },
            onCancelDownload = { viewModel.cancelDownload(track.id) },
            onDeleteDownload = { viewModel.deleteDownloadById(track.id) },
            onAddToPlaylist = {
                playlistPickerTrack = track
                actionTrack = null
            }
        )
    }

    // Liquid Glass Playlist Picker Modal Sheet
    playlistPickerTrack?.let { track ->
        PlaylistPickerModalSheet(
            playlists = playlists,
            onPick = { playlistId -> viewModel.addTrackToPlaylist(playlistId, track) },
            onDismiss = { playlistPickerTrack = null }
        )
    }

    // First-Launch Permissions Onboarding Sheet (Notifications + Vivo/Android Battery)
    if (showOnboardingPerms && !prefs.onboardingPermissionsCompleted) {
        OnboardingPermissionSheet(
            onComplete = {
                showOnboardingPerms = false
                viewModel.setOnboardingPermissionsCompleted(true)
            }
        )
    }

    // Automatic In-App Update Checker & Push Notification Alert (Supabase + GitHub Releases fallback)
    val updateContext = androidx.compose.ui.platform.LocalContext.current
    var availableUpdate by remember { mutableStateOf<SupabaseReleaseInfo?>(null) }
    var lastCrashReport by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        // Surface any crash captured on the previous session so users can copy the exact stack trace
        runCatching {
            val crashFile = java.io.File(updateContext.filesDir, "last_crash.txt")
            if (crashFile.exists() && crashFile.length() > 0L) {
                lastCrashReport = crashFile.readText().take(4000)
            }
        }
        kotlinx.coroutines.delay(1500L) // Keep startup frame completely jank-free
        val supabase = SupabaseClient()
        supabase.fetchLatestAppReleaseWithFallback(flavor = "vivoOrigin").onSuccess { release ->
            if (release != null &&
                release.versionCode > BuildConfig.VERSION_CODE &&
                release.versionCode != UpdateNotificationHelper.dismissedVersionCode &&
                release.versionCode != prefs.skippedUpdateVersionCode &&
                release.downloadUrl.isNotBlank()
            ) {
                availableUpdate = release
                UpdateNotificationHelper.showUpdateNotification(updateContext, release)
            }
        }
    }
    lastCrashReport?.let { report ->
        com.example.ui.components.LiquidGlassDialog(
            onDismiss = {
                runCatching { java.io.File(updateContext.filesDir, "last_crash.txt").delete() }
                lastCrashReport = null
            }
        ) {
            Text(
                "Previous Crash Details",
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold
                ),
                color = Color.White
            )
            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .height(220.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = report,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCFE8FF)
                )
            }
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End
            ) {
                androidx.compose.material3.TextButton(
                    onClick = {
                        runCatching { java.io.File(updateContext.filesDir, "last_crash.txt").delete() }
                        lastCrashReport = null
                    }
                ) { Text("Dismiss", color = Color(0xFFBAE6FD)) }
                androidx.compose.material3.TextButton(
                    onClick = {
                        com.example.os.AndroidOsHub.copyText(updateContext, "SkyWave Crash Log", report, "Crash log copied")
                    }
                ) { Text("Copy", color = Color(0xFF7DD3FC), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
            }
        }
    }
    availableUpdate?.let { release ->
        AppUpdateAvailableSheet(
            release = release,
            onDismiss = { availableUpdate = null },
            onSkipVersion = { code -> viewModel.setSkippedUpdateVersionCode(code) }
        )
    }
}
